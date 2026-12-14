
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldPath, FieldValue, getFirestore, type Query, type QueryDocumentSnapshot } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import * as logger from "firebase-functions/logger";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { HttpsError, onCall } from "firebase-functions/v2/https";

initializeApp();

const db = getFirestore();

async function sendFcmToUser(
  uid: string,
  title: string,
  body: string,
  data: Record<string, string>
): Promise<void> {
  const userSnap = await db.collection("users").doc(uid).get();
  const fcmToken = userSnap.get("fcmToken");
  if (typeof fcmToken !== "string" || fcmToken.trim().length === 0) {
    return;
  }
  await getMessaging()
    .send({
      token: fcmToken,
      notification: { title, body },
      data,
      android: { priority: "high" },
    })
    .catch((err) => {
      logger.warn("FCM push delivery skipped", { uid, message: String(err) });
    });
}

export const onTruckListingCreatedNotifyMatches = onDocumentCreated(
  {
    document: "truck_listings/{listingId}",
    database: "(default)",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    if (!data || data.status !== "active") return;

    const ownerId = String(data.ownerId ?? "");
    const depCity = (data.departureCity ?? {}) as Record<string, unknown>;
    const destCity = (data.destinationCity ?? {}) as Record<string, unknown>;
    const depId = String(depCity.id ?? "");
    const destId = String(destCity.id ?? "");
    if (!depId || !destId) return;
    const depAr = String(depCity.nameAr ?? depId);
    const destAr = String(destCity.nameAr ?? destId);
    const depFr = String(depCity.nameFr ?? depId);
    const destFr = String(destCity.nameFr ?? destId);

    const matchingCargoSnap = await db
      .collection("cargo_requests")
      .where("status", "==", "active")
      .where("pickupCity.id", "==", depId)
      .where("destinationCity.id", "==", destId)
      .limit(20)
      .get();

    const notifiedOwners = new Set<string>();
    for (const cargoDoc of matchingCargoSnap.docs) {
      const cargoOwnerId = String(cargoDoc.get("ownerId") ?? "");
      if (!cargoOwnerId || cargoOwnerId === ownerId || notifiedOwners.has(cargoOwnerId)) {
        continue;
      }
      notifiedOwners.add(cargoOwnerId);

      const notifRef = db
        .collection("users")
        .doc(cargoOwnerId)
        .collection("notifications")
        .doc(`match_truck_${snap.id}_${cargoDoc.id}`);

      await notifRef.set({
        type: "NEW_MATCHING_TRUCK",
        titleAr: "شاحنة جديدة على مسارك",
        titleFr: "Nouveau camion disponible sur votre trajet",
        bodyAr: `تتوفر شاحنة من ${depAr} إلى ${destAr}.`,
        bodyFr: `Un camion est disponible de ${depFr} vers ${destFr}.`,
        relatedListingId: snap.id,
        relatedCategory: "truck",
        read: false,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

      await sendFcmToUser(
        cargoOwnerId,
        "RetourCargo",
        `Camion disponible: ${depFr} → ${destFr}`,
        { listingId: snap.id, category: "truck" }
      );
    }
  }
);

export const onCargoRequestCreatedNotifyMatches = onDocumentCreated(
  {
    document: "cargo_requests/{requestId}",
    database: "(default)",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    if (!data || data.status !== "active") return;

    const ownerId = String(data.ownerId ?? "");
    const pickupCity = (data.pickupCity ?? {}) as Record<string, unknown>;
    const destCity = (data.destinationCity ?? {}) as Record<string, unknown>;
    const pickupId = String(pickupCity.id ?? "");
    const destId = String(destCity.id ?? "");
    if (!pickupId || !destId) return;
    const pickupAr = String(pickupCity.nameAr ?? pickupId);
    const destAr = String(destCity.nameAr ?? destId);
    const pickupFr = String(pickupCity.nameFr ?? pickupId);
    const destFr = String(destCity.nameFr ?? destId);

    const matchingTrucksSnap = await db
      .collection("truck_listings")
      .where("status", "==", "active")
      .where("departureCity.id", "==", pickupId)
      .where("destinationCity.id", "==", destId)
      .limit(20)
      .get();

    const notifiedDrivers = new Set<string>();
    for (const truckDoc of matchingTrucksSnap.docs) {
      const truckOwnerId = String(truckDoc.get("ownerId") ?? "");
      if (!truckOwnerId || truckOwnerId === ownerId || notifiedDrivers.has(truckOwnerId)) {
        continue;
      }
      notifiedDrivers.add(truckOwnerId);

      const notifRef = db
        .collection("users")
        .doc(truckOwnerId)
        .collection("notifications")
        .doc(`match_cargo_${snap.id}_${truckDoc.id}`);

      await notifRef.set({
        type: "NEW_MATCHING_CARGO",
        titleAr: "طلب شحن جديد لمسارك",
        titleFr: "Nouvelle demande de fret sur votre trajet",
        bodyAr: `طلب نقل بضاعة من ${pickupAr} إلى ${destAr}.`,
        bodyFr: `Demande de fret de ${pickupFr} vers ${destFr}.`,
        relatedListingId: snap.id,
        relatedCategory: "cargo",
        read: false,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

      await sendFcmToUser(
        truckOwnerId,
        "RetourCargo",
        `Nouvelle demande de fret: ${pickupFr} → ${destFr}`,
        { listingId: snap.id, category: "cargo" }
      );
    }
  }
);

export const onReportCreatedEscalate = onDocumentCreated(
  {
    document: "reports/{reportId}",
    database: "(default)",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    const listingId = String(data?.listingId ?? "");
    if (!listingId) return;

    const existingReports = await db
      .collection("reports")
      .where("listingId", "==", listingId)
      .limit(5)
      .get();

    if (existingReports.size >= 3) {
      const category = String(data?.category ?? "truck").toLowerCase();
      const targetCol = category === "cargo" ? "cargo_requests" : "truck_listings";
      await db
        .collection(targetCol)
        .doc(listingId)
        .set(
          {
            moderationFlagged: true,
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
      logger.warn("Listing flagged after multiple user reports", {
        listingId,
        reportCount: existingReports.size,
      });
    }
  }
);

async function requireAdminCaller(request: { auth?: { uid?: string; token?: Record<string, unknown> } }): Promise<string> {
  const callerUid = request.auth?.uid;
  if (!callerUid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const adminDoc = await db.collection("admins").doc(callerUid).get();
  const isClaimAdmin = request.auth?.token?.admin === true;
  if (!adminDoc.exists && !isClaimAdmin) {
    throw new HttpsError("permission-denied", "Admin privileges required.");
  }
  return callerUid;
}

async function deleteMatchingDocuments(
  query: Query
): Promise<void> {
  while (true) {
    const snapshot = await query.limit(400).get();
    if (snapshot.empty) return;
    const batch = db.batch();
    snapshot.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
    if (snapshot.size < 400) return;
  }
}

export const deleteUserAccountCascade = onCall(
  { timeoutSeconds: 540, memory: "512MiB" },
  async (request) => {
    const uid = request.auth?.uid;
    if (!uid) {
      throw new HttpsError("unauthenticated", "Authentication required.");
    }

    try {
      const userRef = db.collection("users").doc(uid);

      // Remove all user-scoped documents.
      for (const sub of ["favorites", "blocked_users", "notifications"]) {
        await deleteMatchingDocuments(userRef.collection(sub));
      }

      // Remove content owned by this account.
      for (const collectionName of ["truck_listings", "cargo_requests"]) {
        await deleteMatchingDocuments(
          db.collection(collectionName).where("ownerId", "==", uid)
        );
      }

      // Reviews contain the author's name and/or identify the reviewed account.
      await deleteMatchingDocuments(
        db.collection("reviews").where("authorId", "==", uid)
      );
      await deleteMatchingDocuments(
        db.collection("reviews").where("targetUserId", "==", uid)
      );

      // Reports submitted by this account contain user-linked moderation data.
      await deleteMatchingDocuments(
        db.collection("reports").where("reporterId", "==", uid)
      );

      // Remove installation-account activity and publishing-limit records linked to this account.
      await db.collection("listing_publish_limits").doc(uid).delete();
      await deleteMatchingDocuments(
        db.collection("installation_account_activity").where("userId", "==", uid)
      );

      // Keep shared custom cities available, but remove the creator association.
      const cities = await db.collection("cities").where("createdBy", "==", uid).get();
      for (let offset = 0; offset < cities.docs.length; offset += 400) {
        const batch = db.batch();
        cities.docs.slice(offset, offset + 400).forEach((doc) => {
          batch.update(doc.ref, { createdBy: "deleted_account" });
        });
        await batch.commit();
      }

      // Delete the profile only after its subcollections and related records.
      await userRef.delete();

      // Authentication deletion is last so failed data cleanup can be retried.
      await getAuth().deleteUser(uid);
      return { deleted: true };
    } catch (error) {
      logger.error("Account deletion failed", { uid, error: String(error) });
      throw new HttpsError("internal", "Account deletion could not be completed. Please retry.");
    }
  }
);

export const adminSetAccountStatus = onCall(async (request) => {
  await requireAdminCaller(request);

  const targetUserId = String(request.data?.targetUserId ?? "").trim();
  const status = String(request.data?.status ?? "").trim();
  if (!targetUserId || (status !== "ACTIVE" && status !== "SUSPENDED")) {
    throw new HttpsError("invalid-argument", "Invalid targetUserId or status.");
  }

  await db.collection("users").doc(targetUserId).update({
    status,
    updatedAt: FieldValue.serverTimestamp(),
  });
  return { updated: true, targetUserId, status };
});

export const adminSetVerificationStatus = onCall(async (request) => {
  await requireAdminCaller(request);

  const targetUserId = String(request.data?.targetUserId ?? "").trim();
  const verificationStatus = String(request.data?.verificationStatus ?? "").trim();
  if (!/^[a-zA-Z0-9_-]{1,128}$/.test(targetUserId) ||
      !["UNVERIFIED", "PENDING", "VERIFIED", "REJECTED"].includes(verificationStatus)) {
    throw new HttpsError("invalid-argument", "Invalid targetUserId or verificationStatus.");
  }

  const userRef = db.collection("users").doc(targetUserId);
  const userSnap = await userRef.get();
  if (!userSnap.exists) {
    throw new HttpsError("not-found", "User account not found.");
  }

  await userRef.update({
    verificationStatus,
    verificationReviewedAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  return { updated: true, targetUserId, verificationStatus };
});

export const adminModerateListing = onCall(async (request) => {
  await requireAdminCaller(request);

  const listingId = String(request.data?.listingId ?? "").trim();
  const category = String(request.data?.category ?? "").trim().toLowerCase();
  const status = String(request.data?.status ?? "cancelled").trim().toLowerCase();
  if (!listingId || (category !== "truck" && category !== "cargo")) {
    throw new HttpsError("invalid-argument", "Invalid listingId or category.");
  }
  if (!["active", "completed", "expired", "cancelled"].includes(status)) {
    throw new HttpsError("invalid-argument", "Invalid listing status.");
  }

  const col = category === "truck" ? "truck_listings" : "cargo_requests";
  await db.collection(col).doc(listingId).update({
    status,
    updatedAt: FieldValue.serverTimestamp(),
  });
  return { updated: true, listingId, category, status };
});

export const adminResolveReport = onCall(async (request) => {
  await requireAdminCaller(request);

  const reportId = String(request.data?.reportId ?? "").trim();
  const status = String(request.data?.status ?? "").trim().toLowerCase();
  if (!reportId || !["reviewed", "resolved", "dismissed"].includes(status)) {
    throw new HttpsError("invalid-argument", "Invalid reportId or status.");
  }

  await db.collection("reports").doc(reportId).update({
    status,
    updatedAt: FieldValue.serverTimestamp(),
  });
  return { updated: true, reportId, status };
});

/**
 * Moves active listings to EXPIRED after their advertised service date has passed.
 * Truck listings expire after travelDateIso; cargo requests expire after
 * preferredDeliveryDateIso. Documents remain in the owner's history.
 */
export const expirePastDueListings = onSchedule(
  {
    schedule: "15 0 * * *",
    timeZone: "Africa/Casablanca",
  },
  async () => {
    const parts = new Intl.DateTimeFormat("en-CA", {
      timeZone: "Africa/Casablanca",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).formatToParts(new Date());
    const dateParts = new Map(parts.map((part) => [part.type, part.value]));
    const todayIso = `${dateParts.get("year")}-${dateParts.get("month")}-${dateParts.get("day")}`;

    const expireCollection = async (
      collectionName: "truck_listings" | "cargo_requests",
      dateField: "travelDateIso" | "preferredDeliveryDateIso"
    ): Promise<number> => {
      let cursor: QueryDocumentSnapshot | undefined;
      let expiredCount = 0;
      const pageSize = 400;

      while (true) {
        let query = db.collection(collectionName)
          .where("status", "==", "active")
          .orderBy(FieldPath.documentId())
          .limit(pageSize);
        if (cursor) query = query.startAfter(cursor);

        const page = await query.get();
        if (page.empty) break;

        const batch = db.batch();
        let pageExpired = 0;
        for (const document of page.docs) {
          const dueDate = document.get(dateField);
          if (
            typeof dueDate === "string" &&
            /^\d{4}-\d{2}-\d{2}$/.test(dueDate) &&
            dueDate < todayIso
          ) {
            batch.update(document.ref, {
              status: "expired",
              updatedAt: FieldValue.serverTimestamp(),
            });
            pageExpired += 1;
          }
        }

        if (pageExpired > 0) {
          await batch.commit();
          expiredCount += pageExpired;
        }

        cursor = page.docs[page.docs.length - 1];
        if (page.size < pageSize) break;
      }

      logger.info("Past-due listings processed", {
        collectionName,
        dateField,
        todayIso,
        expiredCount,
      });
      return expiredCount;
    };

    const [expiredTrucks, expiredCargo] = await Promise.all([
      expireCollection("truck_listings", "travelDateIso"),
      expireCollection("cargo_requests", "preferredDeliveryDateIso"),
    ]);

    logger.info("Automatic listing expiry completed", {
      todayIso,
      expiredTrucks,
      expiredCargo,
      totalExpired: expiredTrucks + expiredCargo,
    });
  }
);

const LISTING_LIMIT_MS = 24 * 60 * 60 * 1000;

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function isValidListingId(value: unknown): value is string {
  return typeof value === "string" &&
    value.length >= 1 && value.length <= 128 &&
    /^[a-zA-Z0-9_-]+$/.test(value);
}

function isValidCityPayload(value: unknown): value is Record<string, unknown> {
  if (!isRecord(value)) return false;
  const allowed = ["id", "nameAr", "nameFr", "regionAr", "regionFr", "custom"];
  return Object.keys(value).every((key) => allowed.includes(key)) &&
    typeof value.id === "string" && value.id.length >= 1 && value.id.length <= 80 &&
    typeof value.nameAr === "string" && value.nameAr.length >= 1 && value.nameAr.length <= 80 &&
    typeof value.nameFr === "string" && value.nameFr.length >= 1 && value.nameFr.length <= 80 &&
    (!("regionAr" in value) || (typeof value.regionAr === "string" && value.regionAr.length <= 100)) &&
    (!("regionFr" in value) || (typeof value.regionFr === "string" && value.regionFr.length <= 100)) &&
    (!("custom" in value) || typeof value.custom === "boolean");
}

function isValidIsoDatePayload(value: unknown): value is string {
  return typeof value === "string" && /^\d{4}-\d{2}-\d{2}$/.test(value);
}

function isValidMoroccanPhonePayload(value: unknown): value is string {
  return typeof value === "string" && value.length >= 10 && value.length <= 25 &&
    /^(\+212|00212|0)[ \-]?[5-7]([ \-]?[0-9]){8}$/.test(value);
}

function validateNewListing(category: string, value: unknown, uid: string): Record<string, unknown> {
  if (!isRecord(value)) {
    throw new HttpsError("invalid-argument", "بيانات الإعلان غير صالحة.");
  }

  const commonRequired = ["ownerId", "phoneNumber", "status"];
  const truckAllowed = [
    ...commonRequired, "departureCity", "destinationCity", "travelDateIso", "truckType",
    "availableCapacityTons", "acceptedCargoTypes", "availableSpaceDescription",
    "askingPriceMad", "priceNegotiable", "additionalInfoAr", "additionalInfoFr",
    "driverName", "companyName",
  ];
  const cargoAllowed = [
    ...commonRequired, "pickupCity", "destinationCity", "cargoType", "cargoDescriptionAr",
    "cargoDescriptionFr", "weightValue", "weightUnit", "dimensionsOrVolume",
    "preferredPickupDateIso", "preferredDeliveryDateIso", "budgetMad",
    "priceNegotiable", "ownerName", "companyName",
  ];
  const allowed = category === "truck" ? truckAllowed : cargoAllowed;
  if (!Object.keys(value).every((key) => allowed.includes(key))) {
    throw new HttpsError("invalid-argument", "تحتوي بيانات الإعلان على حقول غير مسموح بها.");
  }
  if (value.ownerId !== uid || value.status !== "active" || !isValidMoroccanPhonePayload(value.phoneNumber)) {
    throw new HttpsError("invalid-argument", "بيانات صاحب الإعلان أو رقم الهاتف غير صالحة.");
  }

  const priceValid = value.priceNegotiable === true ||
    (value.priceNegotiable === false &&
      (category === "truck" ? value.askingPriceMad : value.budgetMad) !== undefined);
  if (typeof value.priceNegotiable !== "boolean" || !priceValid) {
    throw new HttpsError("invalid-argument", "يرجى التحقق من إعداد السعر.");
  }
  const optionalTextValid = (key: string, max: number): boolean =>
    !(key in value) || (typeof value[key] === "string" && (value[key] as string).length <= max);
  if (!optionalTextValid("companyName", 120)) {
    throw new HttpsError("invalid-argument", "اسم الشركة طويل جداً.");
  }

  if (category === "truck") {
    const truckTypes = ["small_delivery", "medium_truck", "large_truck", "semi_trailer", "refrigerated", "flatbed", "other"];
    const cargoTypes = ["pallets", "food", "agricultural", "construction", "furniture", "textiles", "industrial", "general", "other"];
    if (
      !isValidCityPayload(value.departureCity) || !isValidCityPayload(value.destinationCity) ||
      value.departureCity.id === value.destinationCity.id ||
      !isValidIsoDatePayload(value.travelDateIso) ||
      typeof value.truckType !== "string" || !truckTypes.includes(value.truckType) ||
      typeof value.availableCapacityTons !== "number" || value.availableCapacityTons <= 0 || value.availableCapacityTons > 80 ||
      !Array.isArray(value.acceptedCargoTypes) || value.acceptedCargoTypes.length < 1 || value.acceptedCargoTypes.length > 10 ||
      !value.acceptedCargoTypes.every((item) => typeof item === "string" && cargoTypes.includes(item)) ||
      typeof value.driverName !== "string" || value.driverName.length < 1 || value.driverName.length > 100 ||
      !optionalTextValid("availableSpaceDescription", 300) ||
      !optionalTextValid("additionalInfoAr", 1000) || !optionalTextValid("additionalInfoFr", 1000) ||
      (value.askingPriceMad !== undefined &&
        (typeof value.askingPriceMad !== "number" || !Number.isInteger(value.askingPriceMad) || value.askingPriceMad <= 0 || value.askingPriceMad > 1000000))
    ) {
      throw new HttpsError("invalid-argument", "يرجى التحقق من معلومات الشاحنة والحمولة والمدن.");
    }
  } else {
    const cargoTypes = ["pallets", "food", "agricultural", "construction", "furniture", "textiles", "industrial", "general", "other"];
    if (
      !isValidCityPayload(value.pickupCity) || !isValidCityPayload(value.destinationCity) ||
      value.pickupCity.id === value.destinationCity.id ||
      typeof value.cargoType !== "string" || !cargoTypes.includes(value.cargoType) ||
      typeof value.cargoDescriptionAr !== "string" || value.cargoDescriptionAr.length > 1000 ||
      typeof value.cargoDescriptionFr !== "string" || value.cargoDescriptionFr.length > 1000 ||
      typeof value.weightValue !== "number" || value.weightValue <= 0 || value.weightValue > 80000 ||
      (value.weightUnit !== "tons" && value.weightUnit !== "kg") ||
      typeof value.dimensionsOrVolume !== "string" || value.dimensionsOrVolume.length > 200 ||
      !isValidIsoDatePayload(value.preferredPickupDateIso) ||
      !isValidIsoDatePayload(value.preferredDeliveryDateIso) ||
      value.preferredDeliveryDateIso < value.preferredPickupDateIso ||
      typeof value.ownerName !== "string" || value.ownerName.length < 1 || value.ownerName.length > 100 ||
      (value.budgetMad !== undefined &&
        (typeof value.budgetMad !== "number" || !Number.isInteger(value.budgetMad) || value.budgetMad <= 0 || value.budgetMad > 1000000))
    ) {
      throw new HttpsError("invalid-argument", "يرجى التحقق من معلومات البضاعة والوزن والمدن والتواريخ.");
    }
  }

  const clean = { ...value };
  delete clean.ownerId;
  delete clean.status;
  delete clean.createdAt;
  delete clean.updatedAt;
  return clean;
}

/**
 * Creates a truck listing or cargo request atomically with one shared
 * rolling 24-hour publishing limit for ordinary accounts.
 */
export const publishListing = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const category = String(request.data?.category ?? "").trim().toLowerCase();
  const listingId = request.data?.listingId;
  if ((category !== "truck" && category !== "cargo") || !isValidListingId(listingId)) {
    throw new HttpsError("invalid-argument", "نوع الإعلان أو معرّفه غير صالح.");
  }

  const listingData = validateNewListing(category, request.data?.listingData, uid);
  const installationId = request.data?.installationId;
  const validInstallationId = typeof installationId === "string" &&
    /^[a-zA-Z0-9_-]{10,160}$/.test(installationId);
  const userRef = db.collection("users").doc(uid);
  const limitRef = db.collection("listing_publish_limits").doc(uid);
  const collectionName = category === "truck" ? "truck_listings" : "cargo_requests";
  const listingRef = db.collection(collectionName).doc(listingId);

  return db.runTransaction(async (transaction) => {
    const [userSnap, limitSnap, listingSnap] = await Promise.all([
      transaction.get(userRef),
      transaction.get(limitRef),
      transaction.get(listingRef),
    ]);

    if (!userSnap.exists || userSnap.get("status") !== "ACTIVE") {
      throw new HttpsError("permission-denied", "هذا الحساب غير مؤهل للنشر حالياً.");
    }
    if (listingSnap.exists) {
      throw new HttpsError("already-exists", "معرّف الإعلان مستخدم مسبقاً.");
    }

    const verified = userSnap.get("verificationStatus") === "VERIFIED";
    const now = Date.now();
    const lastPublishedAt = limitSnap.get("lastPublishedAt");
    if (!verified && lastPublishedAt && typeof lastPublishedAt.toMillis === "function") {
      const nextAllowedAt = lastPublishedAt.toMillis() + LISTING_LIMIT_MS;
      if (now < nextAllowedAt) {
        throw new HttpsError("resource-exhausted", "يمكنك نشر إعلان جديد بعد انتهاء 24 ساعة من آخر نشر.", {
          nextAllowedAt,
          remainingMs: nextAllowedAt - now,
        });
      }
    }

    const serverNow = new Date(now);
    transaction.create(listingRef, {
      ...listingData,
      ownerId: uid,
      status: "active",
      createdAt: serverNow,
      updatedAt: serverNow,
    });
    transaction.set(limitRef, {
      lastPublishedAt: serverNow,
      lastListingId: listingId,
      lastCategory: category,
      verifiedAtPublish: verified,
      updatedAt: serverNow,
    }, { merge: true });

    if (validInstallationId) {
      const activityRef = db.collection("installation_account_activity")
        .doc(`${installationId}_${uid}`);
      transaction.set(activityRef, {
        installationId,
        userId: uid,
        lastSeenAt: serverNow,
        lastPublishAt: serverNow,
        lastListingId: listingId,
        lastCategory: category,
      }, { merge: true });
    }

    return { published: true, listingId, category, verified };
  });
});

