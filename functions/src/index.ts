import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import * as logger from "firebase-functions/logger";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";

initializeApp();

const NAMED_DATABASE_ID =
  "ai-studio-android-retourca-e89caf92-426b-4d2b-b10a-bcda2e9da613";
const db = getFirestore(NAMED_DATABASE_ID);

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
    database: NAMED_DATABASE_ID,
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
    database: NAMED_DATABASE_ID,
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
    database: NAMED_DATABASE_ID,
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

export const deleteUserAccountCascade = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const userRef = db.collection("users").doc(uid);
  for (const sub of ["favorites", "blocked_users", "notifications"]) {
    const subDocs = await userRef.collection(sub).get();
    const batch = db.batch();
    subDocs.forEach((doc) => batch.delete(doc.ref));
    if (!subDocs.empty) await batch.commit();
  }

  for (const col of ["truck_listings", "cargo_requests"]) {
    const ownedDocs = await db
      .collection(col)
      .where("ownerId", "==", uid)
      .get();
    const batch = db.batch();
    ownedDocs.forEach((doc) => batch.delete(doc.ref));
    if (!ownedDocs.empty) await batch.commit();
  }

  await userRef.delete().catch(() => undefined);
  await getAuth().deleteUser(uid);
  return { deleted: true };
});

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
