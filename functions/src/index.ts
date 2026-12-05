
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore, type Query, type DocumentSnapshot } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import * as logger from "firebase-functions/logger";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { Timestamp } from "firebase-admin/firestore";
import { createHash } from "node:crypto";

initializeApp();

const db = getFirestore();

// Keep synchronized with AppFeatureFlags.REQUIRE_PHONE_VERIFICATION in Android.
const REQUIRE_PHONE_VERIFICATION = false;


function antiAbuseHash(value: string): string {
  return createHash("sha256").update(value).digest("hex");
}

function timestampMillis(value: unknown): number {
  return value instanceof Timestamp ? value.toMillis() : 0;
}

function isObviouslyFakeMoroccanPhone(phone: string): boolean {
  if (!/^\\+212[5-7]\\d{8}$/.test(phone)) return true;
  const local = "0" + phone.slice(4);
  const subscriber = local.slice(2);
  return /^(\\d)\\1{7}$/.test(subscriber) ||
    subscriber === "12345678" ||
    subscriber === "87654321";
}

/**
 * All public ad creation goes through this callable. The phone/device counters
 * are server-owned and updated in the same transaction as the listing.
 */
export const publishListingWithAntiAbuse = onCall(
  { timeoutSeconds: 30, memory: "256MiB" },
  async (request) => {
    const uid = request.auth?.uid;
    if (!uid) throw new HttpsError("unauthenticated", "يجب بدء جلسة ضيف قبل النشر.");

    const category = String(request.data?.category ?? "").toLowerCase();
    const listingId = String(request.data?.listingId ?? "");
    const listingData = request.data?.listingData as Record<string, unknown> | undefined;
    if (!["truck", "cargo"].includes(category) ||
        !/^[a-zA-Z0-9_-]{1,128}$/.test(listingId) ||
        !listingData || typeof listingData !== "object" || Array.isArray(listingData)) {
      throw new HttpsError("invalid-argument", "بيانات الإعلان غير صالحة.");
    }

    const phone = String(listingData.phoneNumber ?? "");
    const deviceId = String(listingData.deviceId ?? "");
    if (!/^\\+212[5-7]\\d{8}$/.test(phone) || isObviouslyFakeMoroccanPhone(phone)) {
      throw new HttpsError("invalid-argument", "يرجى إدخال رقم هاتف مغربي صحيح.");
    }
    if (REQUIRE_PHONE_VERIFICATION && request.auth?.token.phone_number !== phone) {
      throw new HttpsError("failed-precondition", "يجب توثيق ملكية رقم الهاتف قبل نشر الإعلان.");
    }
    if (deviceId.length < 8 || deviceId.length > 128) {
      throw new HttpsError("invalid-argument", "تعذر التحقق من معرّف الجهاز. أعد المحاولة.");
    }

    const phoneHash = antiAbuseHash(phone);
    const deviceHash = antiAbuseHash(deviceId);
    const phoneLimitRef = db.collection("publish_limits").doc("phone_" + phoneHash);
    const deviceLimitRef = db.collection("publish_limits").doc("device_" + deviceHash);
    const blockedPhoneRef = db.collection("blocked_phone_numbers").doc(phoneHash);
    const targetCollection = category === "truck" ? "truck_listings" : "cargo_requests";
    const listingRef = db.collection(targetCollection).doc(listingId);
    const truckPhoneQuery = db.collection("truck_listings").where("phoneNumber", "==", phone);
    const cargoPhoneQuery = db.collection("cargo_requests").where("phoneNumber", "==", phone);
    const truckDeviceQuery = db.collection("truck_listings").where("deviceId", "==", deviceId);
    const cargoDeviceQuery = db.collection("cargo_requests").where("deviceId", "==", deviceId);

    const now = Timestamp.now();
    const cutoffMillis = now.toMillis() - 24 * 60 * 60 * 1000;
    const routeStart = category === "truck"
      ? String((listingData.departureCity as Record<string, unknown> | undefined)?.id ?? "")
      : String((listingData.pickupCity as Record<string, unknown> | undefined)?.id ?? "");
    const routeEnd = String((listingData.destinationCity as Record<string, unknown> | undefined)?.id ?? "");
    const routeDate = category === "truck"
      ? String(listingData.travelDateIso ?? "")
      : String(listingData.preferredPickupDateIso ?? "");
    if (!routeStart || !routeEnd || routeStart === routeEnd || !/^\\d{4}-\\d{2}-\\d{2}$/.test(routeDate)) {
      throw new HttpsError("invalid-argument", "يرجى مراجعة مسار الإعلان وتاريخه.");
    }

    await db.runTransaction(async (transaction) => {
      const [
        phoneLimitSnap, deviceLimitSnap, blockedSnap,
        truckPhoneSnap, cargoPhoneSnap, truckDeviceSnap, cargoDeviceSnap
      ] = await Promise.all([
        transaction.get(phoneLimitRef),
        transaction.get(deviceLimitRef),
        transaction.get(blockedPhoneRef),
        transaction.get(truckPhoneQuery),
        transaction.get(cargoPhoneQuery),
        transaction.get(truckDeviceQuery),
        transaction.get(cargoDeviceQuery)
      ]);

      if (blockedSnap.exists) {
        throw new HttpsError("permission-denied", "لا يمكن نشر إعلان بهذا الرقم. يرجى التواصل مع الدعم.");
      }

      const phoneDocs = [...truckPhoneSnap.docs, ...cargoPhoneSnap.docs];
      const deviceDocs = [...truckDeviceSnap.docs, ...cargoDeviceSnap.docs];
      const readEntries = (snapshot: DocumentSnapshot) => {
        const entries = snapshot.get("entries");
        return Array.isArray(entries)
          ? entries.filter((entry): entry is { listingId: string; createdAt: Timestamp } =>
              !!entry && typeof entry.listingId === "string" &&
              entry.createdAt instanceof Timestamp &&
              entry.createdAt.toMillis() >= cutoffMillis)
          : [];
      };
      const phoneEntries = readEntries(phoneLimitSnap);
      const deviceEntries = readEntries(deviceLimitSnap);
      const phoneIds = new Set(phoneEntries.map((entry) => entry.listingId));
      const deviceIds = new Set(deviceEntries.map((entry) => entry.listingId));

      for (const doc of phoneDocs) {
        if (timestampMillis(doc.get("createdAt")) >= cutoffMillis) phoneIds.add(doc.id);
      }
      for (const doc of deviceDocs) {
        if (timestampMillis(doc.get("createdAt")) >= cutoffMillis) deviceIds.add(doc.id);
      }

      const duplicate = phoneDocs.some((doc) => {
        const data = doc.data();
        if (!data || data.status !== "active") return false;
        const start = String(
          ((data.departureCity ?? data.pickupCity) as Record<string, unknown> | undefined)?.id ?? ""
        );
        const end = String((data.destinationCity as Record<string, unknown> | undefined)?.id ?? "");
        const date = String(data.travelDateIso ?? data.preferredPickupDateIso ?? "");
        return start === routeStart && end === routeEnd && date === routeDate;
      });
      if (duplicate) {
        throw new HttpsError("already-exists", "يوجد إعلان نشط مطابق لهذا الرقم والمسار والتاريخ.");
      }
      if (phoneIds.size >= 3) {
        throw new HttpsError("resource-exhausted", "يمكن نشر 3 إعلانات فقط لكل رقم هاتف خلال 24 ساعة.");
      }
      if (deviceIds.size >= 5) {
        throw new HttpsError("resource-exhausted", "تم بلوغ الحد اليومي: 5 إعلانات لكل جهاز خلال 24 ساعة.");
      }

      const newPhoneEntries = [
        ...phoneEntries.filter((entry) => entry.listingId !== listingId),
        { listingId, createdAt: now }
      ];
      const newDeviceEntries = [
        ...deviceEntries.filter((entry) => entry.listingId !== listingId),
        { listingId, createdAt: now }
      ];
      transaction.create(listingRef, {
        ...listingData,
        ownerId: uid,
        phoneNumber: phone,
        deviceId,
        verified: false,
        reportCount: 0,
        status: "active",
        createdAt: now,
        updatedAt: now
      });
      transaction.set(phoneLimitRef, { entries: newPhoneEntries, updatedAt: now });
      transaction.set(deviceLimitRef, { entries: newDeviceEntries, updatedAt: now });
    });

    return { success: true, listingId };
  }
);

export const adminBlockPhoneNumber = onCall(async (request) => {
  await requireAdminCaller(request);
  const rawPhone = String(request.data?.phoneNumber ?? "").replace(/[\\s().-]/g, "");
  const phone = rawPhone.startsWith("06") || rawPhone.startsWith("07") || rawPhone.startsWith("05")
    ? "+212" + rawPhone.slice(1)
    : rawPhone.startsWith("00212") ? "+212" + rawPhone.slice(5) : rawPhone;
  if (!/^\\+212[5-7]\\d{8}$/.test(phone)) {
    throw new HttpsError("invalid-argument", "رقم الهاتف المغربي غير صالح.");
  }
  const phoneHash = antiAbuseHash(phone);
  const phoneRef = db.collection("blocked_phone_numbers").doc(phoneHash);
  const shouldBlock = request.data?.blocked !== false;
  if (!shouldBlock) {
    await phoneRef.delete();
    return { success: true, blocked: false };
  }
  await phoneRef.set({ phoneNumber: phone, blockedAt: FieldValue.serverTimestamp(), blockedBy: request.auth?.uid ?? "" });
  for (const collectionName of ["truck_listings", "cargo_requests"] as const) {
    const matches = await db.collection(collectionName).where("phoneNumber", "==", phone).get();
    for (let offset = 0; offset < matches.docs.length; offset += 400) {
      const batch = db.batch();
      matches.docs.slice(offset, offset + 400).forEach((doc) => {
        batch.update(doc.ref, { status: "hidden", moderationFlagged: true, updatedAt: FieldValue.serverTimestamp() });
      });
      await batch.commit();
    }
  }
  return { success: true, blocked: true };
});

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

type ListingData = Record<string, any>;

function getCityId(value: unknown): string {
  if (!value || typeof value !== "object") return "";
  return String((value as ListingData).id ?? "");
}

function getCityName(value: unknown, lang: "ar" | "fr"): string {
  if (!value || typeof value !== "object") return "";
  const city = value as ListingData;
  return String(city[lang === "ar" ? "nameAr" : "nameFr"] ?? city.id ?? "");
}

function daysApart(a: unknown, b: unknown): number {
  const parse = (value: unknown): number => {
    if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return NaN;
    return Date.parse(value + "T00:00:00Z");
  };
  const left = parse(a);
  const right = parse(b);
  return Number.isFinite(left) && Number.isFinite(right)
    ? Math.abs(left - right) / 86_400_000
    : 999;
}

function compatibleTruckAndCargo(truck: ListingData, cargo: ListingData): boolean {
  const capacity = Number(truck.availableCapacityTons ?? 0);
  const rawWeight = Number(cargo.weightValue ?? 0);
  const weight = String(cargo.weightUnit ?? "tons") === "kg" ? rawWeight / 1000 : rawWeight;
  const accepted = Array.isArray(truck.acceptedCargoTypes)
    ? truck.acceptedCargoTypes.map(String)
    : [];
  const cargoType = String(cargo.cargoType ?? "general");
  const acceptsType = accepted.length === 0 || accepted.includes(cargoType) || accepted.includes("general");
  const datesCompatible = daysApart(truck.travelDateIso, cargo.preferredPickupDateIso) <= 7;
  return capacity >= weight && weight > 0 && acceptsType && datesCompatible;
}

async function createMatchNotification(
  recipientUid: string,
  dedupeId: string,
  type: "NEW_MATCHING_TRUCK" | "NEW_MATCHING_CARGO",
  titleAr: string,
  titleFr: string,
  bodyAr: string,
  bodyFr: string,
  listingId: string,
  category: "truck" | "cargo"
): Promise<void> {
  if (!recipientUid) return;
  const notificationRef = db.collection("users").doc(recipientUid)
    .collection("notifications").doc(dedupeId);
  const existing = await notificationRef.get();
  if (existing.exists) return;

  await notificationRef.set({
    type, titleAr, titleFr, bodyAr, bodyFr,
    relatedListingId: listingId,
    relatedCategory: category,
    read: false,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  await sendFcmToUser(recipientUid, "KORSSA", bodyAr, {
    listingId,
    category,
  });
}

async function matchNewTruck(truckId: string, truck: ListingData): Promise<void> {
  if (truck.status !== "active" || isListingDateExpired(truck, "truck_listings")) return;
  const ownerId = String(truck.ownerId ?? "");
  const fromId = getCityId(truck.departureCity);
  const toId = getCityId(truck.destinationCity);
  if (!ownerId || !fromId || !toId) return;

  const [directCargo, reverseCargo] = await Promise.all([
    db.collection("cargo_requests").where("status", "==", "active")
      .where("pickupCity.id", "==", fromId)
      .where("destinationCity.id", "==", toId).limit(50).get(),
    db.collection("cargo_requests").where("status", "==", "active")
      .where("pickupCity.id", "==", toId)
      .where("destinationCity.id", "==", fromId).limit(50).get(),
  ]);

  for (const doc of directCargo.docs) {
    const cargoOwner = String(doc.get("ownerId") ?? "");
    if (!cargoOwner || cargoOwner === ownerId || isListingDateExpired(doc.data(), "cargo_requests") || !compatibleTruckAndCargo(truck, doc.data())) continue;
    await createMatchNotification(
      cargoOwner, `truck_match_${truckId}_${doc.id}`, "NEW_MATCHING_TRUCK",
      "شاحنة مناسبة لطلبك", "Un camion correspond à votre demande",
      "عُثر على شاحنة قد تناسب طلب نقل بضاعتك.",
      "Un camion pourrait correspondre à votre demande.",
      truckId, "truck"
    );
  }

  for (const doc of reverseCargo.docs) {
    const cargoOwner = String(doc.get("ownerId") ?? "");
    if (!cargoOwner || cargoOwner === ownerId || !compatibleTruckAndCargo(truck, doc.data())) continue;
    const returnRouteAr = `${getCityName(truck.destinationCity, "ar")} إلى ${getCityName(truck.departureCity, "ar")}`;
    const returnRouteFr = `${getCityName(truck.destinationCity, "fr")} vers ${getCityName(truck.departureCity, "fr")}`;

    await createMatchNotification(
      ownerId, `return_cargo_${truckId}_${doc.id}`, "NEW_MATCHING_CARGO",
      "حمولة محتملة لرحلة العودة", "Fret potentiel pour le trajet retour",
      `توجد بضاعة على مسار العودة: ${returnRouteAr}.`,
      `Une marchandise est disponible sur le trajet retour: ${returnRouteFr}.`,
      doc.id, "cargo"
    );
    await createMatchNotification(
      cargoOwner, `return_truck_${truckId}_${doc.id}`, "NEW_MATCHING_TRUCK",
      "شاحنة محتملة لنقل بضاعتك", "Un camion potentiel pour votre marchandise",
      "عُثر على شاحنة قد تناسب مسارك العكسي. تواصل مع صاحبها لتأكيد التفاصيل.",
      "Un camion pourrait convenir à votre trajet retour. Contactez son propriétaire pour confirmer.",
      truckId, "truck"
    );
  }
}

async function matchNewCargo(cargoId: string, cargo: ListingData): Promise<void> {
  if (cargo.status !== "active" || isListingDateExpired(cargo, "cargo_requests")) return;
  const ownerId = String(cargo.ownerId ?? "");
  const fromId = getCityId(cargo.pickupCity);
  const toId = getCityId(cargo.destinationCity);
  if (!ownerId || !fromId || !toId) return;

  const [directTrucks, reverseTrucks] = await Promise.all([
    db.collection("truck_listings").where("status", "==", "active")
      .where("departureCity.id", "==", fromId)
      .where("destinationCity.id", "==", toId).limit(50).get(),
    db.collection("truck_listings").where("status", "==", "active")
      .where("departureCity.id", "==", toId)
      .where("destinationCity.id", "==", fromId).limit(50).get(),
  ]);

  for (const doc of [...directTrucks.docs, ...reverseTrucks.docs]) {
    const truckOwner = String(doc.get("ownerId") ?? "");
    const truck = doc.data();
    if (!truckOwner || truckOwner === ownerId || isListingDateExpired(truck, "truck_listings") || !compatibleTruckAndCargo(truck, cargo)) continue;
    const returnTrip = getCityId(truck.departureCity) === toId;
    const routeAr = `${getCityName(truck.departureCity, "ar")} إلى ${getCityName(truck.destinationCity, "ar")}`;
    const routeFr = `${getCityName(truck.departureCity, "fr")} vers ${getCityName(truck.destinationCity, "fr")}`;

    await createMatchNotification(
      truckOwner, `cargo_match_${cargoId}_${doc.id}`, "NEW_MATCHING_CARGO",
      returnTrip ? "حمولة لرحلة العودة" : "طلب بضاعة مناسب لمسارك",
      returnTrip ? "Fret pour votre trajet retour" : "Demande de fret sur votre trajet",
      `توجد بضاعة على المسار ${routeAr} قد تناسب شاحنتك.`,
      `Une marchandise pourrait convenir sur le trajet ${routeFr}.`,
      cargoId, "cargo"
    );
    await createMatchNotification(
      ownerId, `truck_for_cargo_${cargoId}_${doc.id}`, "NEW_MATCHING_TRUCK",
      "شاحنة محتملة لطلبك", "Un camion potentiel pour votre demande",
      "عُثر على شاحنة قد تناسب طلبك. تواصل مع صاحبها للتأكد من التفاصيل.",
      "Un camion pourrait convenir à votre demande. Contactez son propriétaire.",
      doc.id, "truck"
    );
  }
}

export const onTruckListingCreatedNotifyMatches = onDocumentCreated(
  { document: "truck_listings/{listingId}", database: "(default)" },
  async (event) => {
    const snap = event.data;
    if (snap) await matchNewTruck(snap.id, snap.data());
  }
);

export const onCargoRequestCreatedNotifyMatches = onDocumentCreated(
  { document: "cargo_requests/{requestId}", database: "(default)" },
  async (event) => {
    const snap = event.data;
    if (snap) await matchNewCargo(snap.id, snap.data());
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
      .get();

    // Prefer the locally persisted device ID; fall back to reporter UID for older reports.
    const distinctDevices = new Set(
      existingReports.docs
        .map((report) => String(report.get("deviceId") || report.get("reporterId") || ""))
        .filter((deviceId) => deviceId.length > 0)
    );
    const distinctReportCount = distinctDevices.size;
    const category = String(data?.category ?? "truck").toLowerCase();
    const targetCol = category === "cargo" ? "cargo_requests" : "truck_listings";
    const listingRef = db.collection(targetCol).doc(listingId);
    await listingRef.set(
      { reportCount: distinctReportCount, updatedAt: FieldValue.serverTimestamp() },
      { merge: true }
    );

    if (distinctReportCount >= 3) {
      await listingRef.set(
        {
          moderationFlagged: true,
          status: "hidden",
          reviewQueuedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      logger.warn("Listing hidden and queued for review after reports from distinct devices", {
        listingId,
        reportCount: distinctReportCount,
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


function listingExpiryDate(data: ListingData, collectionName: string): Date | null {
  const raw = collectionName === "truck_listings"
    ? data.travelDateIso
    : (data.preferredDeliveryDateIso || data.preferredPickupDateIso);
  if (typeof raw !== "string" || !/^\\d{4}-\\d{2}-\\d{2}$/.test(raw)) return null;
  const [year, month, day] = raw.split("-").map(Number);
  const date = new Date(Date.UTC(year, month - 1, day));
  if (date.getUTCFullYear() !== year || date.getUTCMonth() !== month - 1 || date.getUTCDate() !== day) return null;
  // Keep the listing available throughout its selected date; expire after midnight UTC.
  return new Date(date.getTime() + 86_400_000);
}

function isListingDateExpired(data: ListingData, collectionName: string, now = new Date()): boolean {
  const expiry = listingExpiryDate(data, collectionName);
  return expiry !== null && expiry.getTime() <= now.getTime();
}

async function expireAndCleanListings(collectionName: "truck_listings" | "cargo_requests"): Promise<{ expired: number; deleted: number; held: number }> {
  const collection = db.collection(collectionName);
  const now = new Date();
  let expired = 0;
  let deleted = 0;
  let held = 0;

  // Mark date-expired active listings first. Cursor pagination avoids loading the collection at once.
  let cursor: FirebaseFirestore.QueryDocumentSnapshot | undefined;
  while (true) {
    let query = collection.where("status", "==", "active").orderBy("__name__").limit(400);
    if (cursor) query = query.startAfter(cursor) as typeof query;
    const page = await query.get();
    if (page.empty) break;
    const batch = db.batch();
    let writes = 0;
    for (const doc of page.docs) {
      if (isListingDateExpired(doc.data(), collectionName, now)) {
        batch.update(doc.ref, {
          status: "expired",
          expiredAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        writes++;
        expired++;
      }
    }
    if (writes) await batch.commit();
    cursor = page.docs[page.docs.length - 1];
    if (page.size < 400) break;
  }

  // Delete only after 30 days, and retain listings with unresolved moderation reports.
  const cutoff = Timestamp.fromDate(new Date(now.getTime() - 30 * 86_400_000));
  let deleteCursor: FirebaseFirestore.QueryDocumentSnapshot | undefined;
  while (true) {
    let query = collection.where("status", "==", "expired")
      .where("expiredAt", "<=", cutoff).orderBy("expiredAt").limit(200);
    if (deleteCursor) query = query.startAfter(deleteCursor) as typeof query;
    const page = await query.get();
    if (page.empty) break;
    const batch = db.batch();
    let writes = 0;
    for (const doc of page.docs) {
      const reports = await db.collection("reports").where("listingId", "==", doc.id).get();
      const hasOpenReport = reports.docs.some((report) =>
        ["pending", "reviewed"].includes(String(report.get("status") ?? "pending").toLowerCase())
      );
      if (hasOpenReport) {
        held++;
        continue;
      }
      batch.delete(doc.ref);
      writes++;
      deleted++;
    }
    if (writes) await batch.commit();
    deleteCursor = page.docs[page.docs.length - 1];
    if (page.size < 200) break;
  }
  return { expired, deleted, held };
}

export const expireAndDeleteOldListings = onSchedule(
  { schedule: "15 2 * * *", timeZone: "Africa/Casablanca", timeoutSeconds: 540, memory: "512MiB" },
  async () => {
    for (const collectionName of ["truck_listings", "cargo_requests"] as const) {
      try {
        const result = await expireAndCleanListings(collectionName);
        logger.info("KORSSA listing expiry cleanup completed", { collectionName, ...result });
      } catch (error) {
        logger.error("KORSSA listing expiry cleanup failed", { collectionName, error: String(error) });
        throw error;
      }
    }
  }
);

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
