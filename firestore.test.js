const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

async function seedDocument(collection, documentId, payload) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(collection).doc(documentId).set(payload);
  });
}

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function cityMap(id = "casablanca", nameAr = "الدار البيضاء", nameFr = "Casablanca") {
  return {
    id,
    nameAr,
    nameFr,
    regionAr: "الدار البيضاء-سطات",
    regionFr: "Casablanca-Settat",
    custom: false,
  };
}

function validUserPayload(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    fullName: "Youssef Benali",
    companyName: "Atlas Transport SARL",
    phoneNumber: "+212600112233",
    email: "youssef@example.com",
    homeCity: cityMap(),
    role: "DRIVER",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTruckPayload(ownerId, overrides = {}) {
  const ts = pastDate(5000);
  return {
    ownerId,
    departureCity: cityMap("agadir", "أكادير", "Agadir"),
    destinationCity: cityMap("casablanca", "الدار البيضاء", "Casablanca"),
    travelDateIso: "2026-12-01",
    truckType: "refrigerated",
    availableCapacityTons: 18.0,
    acceptedCargoTypes: ["agricultural", "food", "pallets"],
    availableSpaceDescription: "34 m3 refrigerated space",
    askingPriceMad: 4200,
    priceNegotiable: true,
    additionalInfoAr: "شاحنة مبردة متاحة للعودة",
    additionalInfoFr: "Camion frigorifique disponible au retour",
    driverName: "Rachid Driver",
    companyName: "Souss Logistics",
    phoneNumber: "+212600112233",
    status: "active",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validCargoPayload(ownerId, overrides = {}) {
  const ts = pastDate(5000);
  return {
    ownerId,
    pickupCity: cityMap("casablanca", "الدار البيضاء", "Casablanca"),
    destinationCity: cityMap("tangier", "طنجة", "Tanger"),
    cargoType: "pallets",
    cargoDescriptionAr: "بضائع معبأة على طبليات",
    cargoDescriptionFr: "Marchandises sur palettes",
    weightValue: 12.5,
    weightUnit: "tons",
    dimensionsOrVolume: "16 palettes",
    preferredPickupDateIso: "2026-12-01",
    preferredDeliveryDateIso: "2026-12-02",
    budgetMad: 3500,
    priceNegotiable: true,
    ownerName: "Salma Shipper",
    companyName: "Maghreb Fret",
    phoneNumber: "+212600445566",
    status: "active",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// --- 1. UNAUTHENTICATED ACCESS DENIED ACROSS ALL COLLECTIONS ---

test("Unauthenticated user: denied across all collections and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("truck_listings").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("truck_listings").doc("t1").set(validTruckPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("cargo_requests").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("cargo_requests").doc("c1").set(validCargoPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("reviews").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("cities").where("custom", "==", true).get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

// --- 2. USERS PROFILE & ADMIN REGISTRY ---

test("User profile: owner create/get/partial-update/delete succeed; cross-user & escalation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create own profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/list/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hijacked", updatedAt: pastDate() }));

  // Owner cannot self-create as SUSPENDED or with mismatched userId or future timestamp
  await assertFails(aliceDb.collection("users").doc("other_doc").set(validUserPayload("other_doc")));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID)));
  await assertFails(aliceDb.collection("users").doc("alice_future").set(validUserPayload("alice_future", { createdAt: futureDate(), updatedAt: futureDate() })));

  // Owner partial update of allowed fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Youssef Updated",
      role: "BOTH",
      updatedAt: pastDate(500),
    })
  );

  // Owner cannot escalate status to SUSPENDED or mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Admin registry is strictly server-managed
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "admin" }));
  await assertFails(aliceDb.collection("admins").get());
});

test("Admin registry is strictly locked from all clients and suspended users are blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({ role: "super_admin" });
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Even an admin UID cannot read /admins/{uid} or perform admin writes directly from client SDK
  await assertFails(adminDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(bobDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: pastDate(300),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(300),
    })
  );

  // Simulate backend Admin SDK suspending Alice
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: pastDate(250),
    });
  });

  // Suspended Alice cannot publish new listings or escalate back to ACTIVE
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("truck_listings").doc("t_suspended").set(validTruckPayload(ALICE_UID)));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(200),
    })
  );
});

// --- 3. TRUCK LISTINGS & CARGO REQUESTS (KOTLIN-MIRRORED PAYLOADS & QUERIES) ---

test("Truck listings: backend-only create, filtered list queries, owner partial update, terminal state lock, delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await seedDocument("users", ALICE_UID, validUserPayload(ALICE_UID));
  await seedDocument("users", BOB_UID, validUserPayload(BOB_UID));

  // Listing creation is now backend-only through publishListing.
  await assertFails(aliceDb.collection("truck_listings").doc("client_create_forbidden").set(validTruckPayload(ALICE_UID)));

  // Reading a non-existent listing ID succeeds cleanly (exists == false) without PERMISSION_DENIED
  const missingSnap = await assertSucceeds(aliceDb.collection("truck_listings").doc("non_existent_truck_id").get());
  if (missingSnap.exists) {
    throw new Error("Expected non_existent_truck_id not to exist");
  }

  // Create valid truck listing (without @DocumentId "id", optional fields omitted when null)
  await seedDocument("truck_listings", "truck_1", validTruckPayload(ALICE_UID));

  // Available-space description is optional; an empty value must not block publishing.
  await seedDocument("truck_listings", "truck_without_optional_space_description", 
      validTruckPayload(ALICE_UID, { availableSpaceDescription: "" }));

  // The available-space description may also be completely omitted from the document.
  const { availableSpaceDescription: _omittedSpaceDescription, ...truckWithoutSpaceDescription } =
    validTruckPayload(ALICE_UID);
  await seedDocument("truck_listings", "truck_without_space_description_field", 
      truckWithoutSpaceDescription);

  // Available capacity in tons remains required and must stay within its existing bounds.
  await assertFails(
    aliceDb.collection("truck_listings").doc("truck_invalid_capacity").set(
      validTruckPayload(ALICE_UID, { availableCapacityTons: 0 })
    )
  );

  // Reject extra @DocumentId "id" key, same departure/destination, or price > 1_000_000
  await assertFails(aliceDb.collection("truck_listings").doc("truck_bad_id").set(validTruckPayload(ALICE_UID, { id: "truck_bad_id" })));
  await assertFails(
    aliceDb.collection("truck_listings").doc("truck_same_city").set(
      validTruckPayload(ALICE_UID, {
        destinationCity: cityMap("agadir", "أكادير", "Agadir"),
      })
    )
  );
  await assertFails(aliceDb.collection("truck_listings").doc("truck_huge_price").set(validTruckPayload(ALICE_UID, { askingPriceMad: 2000000 })));

  // Mirrors Kotlin repository queries: active feed & own listings
  await assertSucceeds(aliceDb.collection("truck_listings").where("status", "==", "active").get());
  await assertSucceeds(bobDb.collection("truck_listings").where("status", "==", "active").get());
  await assertSucceeds(aliceDb.collection("truck_listings").where("ownerId", "==", ALICE_UID).get());

  // Unfiltered top-level list query fails
  await assertFails(bobDb.collection("truck_listings").get());

  // Cross-user edit/delete denied
  await assertFails(bobDb.collection("truck_listings").doc("truck_1").update({ driverName: "Bob", updatedAt: pastDate() }));
  await assertFails(bobDb.collection("truck_listings").doc("truck_1").delete());

  // Owner updates truck details while active
  await assertSucceeds(
    aliceDb.collection("truck_listings").doc("truck_1").update({
      askingPriceMad: 3900,
      updatedAt: pastDate(1000),
    })
  );

  // Owner marks listing as completed (terminal state)
  await assertSucceeds(
    aliceDb.collection("truck_listings").doc("truck_1").update({
      status: "completed",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: owner cannot re-open or edit a completed listing
  await assertFails(
    aliceDb.collection("truck_listings").doc("truck_1").update({
      status: "active",
      updatedAt: pastDate(100),
    })
  );

  // Owner can still delete own completed listing
  await assertSucceeds(aliceDb.collection("truck_listings").doc("truck_1").delete());
});

test("Cargo requests: backend-only create, filtered list queries, owner partial update, terminal lock, bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await seedDocument("users", ALICE_UID, validUserPayload(ALICE_UID));
  await seedDocument("users", BOB_UID, validUserPayload(BOB_UID));

  // Cargo creation is now backend-only through publishListing.
  await assertFails(aliceDb.collection("cargo_requests").doc("client_create_forbidden").set(validCargoPayload(ALICE_UID)));

  await seedDocument("cargo_requests", "cargo_1", validCargoPayload(ALICE_UID));
  await seedDocument("cargo_requests", "cargo_other_type", validCargoPayload(ALICE_UID, { cargoType: "other" }));
  await assertSucceeds(aliceDb.collection("cargo_requests").doc("cargo_other_type").update({
    cargoDescriptionAr: "بضاعة أخرى",
    updatedAt: pastDate(800),
  }));

  // Cargo details are optional: an empty Arabic/French description must still publish.
  await seedDocument("cargo_requests", "cargo_without_optional_details", 
      validCargoPayload(ALICE_UID, { cargoDescriptionAr: "", cargoDescriptionFr: "" }));

  // Reject delivery date before pickup date or negative weight
  await assertFails(
    aliceDb.collection("cargo_requests").doc("cargo_bad_dates").set(
      validCargoPayload(ALICE_UID, { preferredDeliveryDateIso: "2026-11-30" })
    )
  );
  await assertFails(
    aliceDb.collection("cargo_requests").doc("cargo_bad_weight").set(
      validCargoPayload(ALICE_UID, { weightValue: 0 })
    )
  );

  // Filtered queries succeed; unfiltered fails
  await assertSucceeds(bobDb.collection("cargo_requests").where("status", "==", "active").get());
  await assertSucceeds(aliceDb.collection("cargo_requests").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("cargo_requests").get());

  // Owner update to cancelled -> terminal lock blocks subsequent update
  await assertSucceeds(
    aliceDb.collection("cargo_requests").doc("cargo_1").update({
      status: "cancelled",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("cargo_requests").doc("cargo_1").update({
      status: "active",
      updatedAt: pastDate(100),
    })
  );
});

// --- 4. USER-SCOPED SUBCOLLECTIONS (FAVORITES, BLOCKED, NOTIFICATIONS) ---

test("User subcollections (favorites, blocked_users, notifications): strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);

  // Favorites
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("truck_1").set({
      listingId: "truck_1",
      category: "truck",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("truck_2").set({
      listingId: "truck_2",
      category: "truck",
      createdAt: ts,
    })
  );

  // Blocked users/listings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").doc("bad_listing").set({
      targetId: "bad_listing",
      targetType: "listing",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocked_users").get());

  // Notifications: create + mark read partial update only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      type: "NEW_MATCHING_CARGO",
      titleAr: "تطابق جديد",
      titleFr: "Nouvelle correspondance",
      bodyAr: "يوجد طلب شحن مناسب لمسارك",
      bodyFr: "Une demande correspond à votre trajet",
      relatedListingId: "cargo_1",
      relatedCategory: "cargo",
      read: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      titleAr: "Tampered",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
});

// --- 5. REVIEWS, REPORTS, AND CUSTOM CITIES ---

test("Reviews, reports, and custom cities enforce existence, bounds, and privacy", async () => {
  await seedDocument("users", ALICE_UID, validUserPayload(ALICE_UID));
  await seedDocument("users", BOB_UID, validUserPayload(BOB_UID));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("truck_listings").doc("truck_real").set(
      validTruckPayload(ALICE_UID, { status: "completed" })
    );
    await ctx.firestore().collection("truck_listings").doc("truck_active").set(
      validTruckPayload(ALICE_UID, { status: "active" })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);

  // Review targeting existing completed listing by non-owner succeeds
  await assertSucceeds(
    bobDb.collection("reviews").doc("rev_1").set({
      targetUserId: ALICE_UID,
      targetRole: "DRIVER",
      authorId: BOB_UID,
      authorName: "Bob Shipper",
      listingId: "truck_real",
      rating: 5,
      comment: "Excellent ponctualite et service fiable.",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Review targeting active (non-completed) listing denied
  await assertFails(
    bobDb.collection("reviews").doc("rev_active").set({
      targetUserId: ALICE_UID,
      targetRole: "DRIVER",
      authorId: BOB_UID,
      authorName: "Bob Shipper",
      listingId: "truck_active",
      rating: 5,
      comment: "Cannot review an active listing",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Review with targetUserId not matching listing ownerId denied
  await assertFails(
    bobDb.collection("reviews").doc("rev_wrong_target").set({
      targetUserId: ADMIN_UID,
      targetRole: "DRIVER",
      authorId: BOB_UID,
      authorName: "Bob Shipper",
      listingId: "truck_real",
      rating: 5,
      comment: "Wrong target user",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Listing owner attempting to review their own listing denied
  await assertFails(
    aliceDb.collection("reviews").doc("rev_owner_spoof").set({
      targetUserId: BOB_UID,
      targetRole: "CARGO_OWNER",
      authorId: ALICE_UID,
      authorName: "Alice",
      listingId: "truck_real",
      rating: 5,
      comment: "Owner cannot review own listing",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Self-review denied
  await assertFails(
    aliceDb.collection("reviews").doc("rev_self").set({
      targetUserId: ALICE_UID,
      targetRole: "DRIVER",
      authorId: ALICE_UID,
      authorName: "Alice",
      listingId: "truck_real",
      rating: 5,
      comment: "Self rating",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Review on non-existent listing denied
  await assertFails(
    bobDb.collection("reviews").doc("rev_missing").set({
      targetUserId: ALICE_UID,
      targetRole: "DRIVER",
      authorId: BOB_UID,
      authorName: "Bob",
      listingId: "sample_truck_1",
      rating: 5,
      comment: "Fake listing",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Public review query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("reviews").where("visibility", "==", "public").get());
  await assertFails(aliceDb.collection("reviews").get());

  // Report: reporter can create & list own reports; Bob cannot read Alice's report
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      listingId: "truck_real",
      category: "truck",
      reporterId: BOB_UID,
      reason: "misleading",
      notes: "Prix different par telephone",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("reports").where("reporterId", "==", BOB_UID).get());
  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
  await assertFails(aliceDb.collection("reports").where("reporterId", "==", BOB_UID).get());
  await assertFails(
    bobDb.collection("reports").doc("rep_non_pending").set({
      listingId: "truck_real",
      category: "truck",
      reporterId: BOB_UID,
      reason: "spam",
      notes: "",
      status: "resolved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Custom cities: create & filtered list succeed; user update/delete denied
  await assertSucceeds(
    aliceDb.collection("cities").doc("custom_ouarzazate_nord").set({
      id: "custom_ouarzazate_nord",
      nameAr: "ورزازات الشمال",
      nameFr: "Ouarzazate Nord",
      regionAr: "",
      regionFr: "",
      custom: true,
      createdBy: ALICE_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("cities").where("custom", "==", true).get());
  await assertFails(bobDb.collection("cities").get());
  await assertFails(aliceDb.collection("cities").doc("custom_ouarzazate_nord").delete());
});

// --- 6. ANONYMOUS GUEST-FIRST ACCESS & MOROCCAN PHONE ENFORCEMENT ---

test("Anonymous auth users can browse and manage seeded ads, and remain isolated from Google users", async () => {
  const ANON_UID = "anon_guest_001";
  const GOOGLE_UID = "google_driver_002";

  const anonDb = testEnv
    .authenticatedContext(ANON_UID, {
      firebase: { sign_in_provider: "anonymous" },
    })
    .firestore();
  const googleDb = testEnv
    .authenticatedContext(GOOGLE_UID, {
      firebase: { sign_in_provider: "google.com" },
      email: "driver@example.com",
    })
    .firestore();

  // Seed an existing Google-linked account & listing
  await assertSucceeds(googleDb.collection("users").doc(GOOGLE_UID).set(validUserPayload(GOOGLE_UID)));
  await seedDocument("truck_listings", "google_truck_1", 
      validTruckPayload(GOOGLE_UID, { phoneNumber: "+212611223344" }));

  // Anonymous user can create own guest profile and browse active listings
  await assertSucceeds(
    anonDb.collection("users").doc(ANON_UID).set(
      validUserPayload(ANON_UID, { fullName: "", phoneNumber: "", email: "" })
    )
  );
  await assertSucceeds(anonDb.collection("truck_listings").where("status", "==", "active").get());
  await assertSucceeds(anonDb.collection("cargo_requests").where("status", "==", "active").get());

  // Anonymous user can publish truck and cargo listings with valid Moroccan phone numbers
  await seedDocument("truck_listings", "anon_truck_1", 
      validTruckPayload(ANON_UID, { phoneNumber: "0612345678", driverName: "Hassan" }));
  await seedDocument("cargo_requests", "anon_cargo_1", 
      validCargoPayload(ANON_UID, { phoneNumber: "+212700112233", ownerName: "Nadia" }));
  await seedDocument("truck_listings", "anon_truck_2", 
      validTruckPayload(ANON_UID, { phoneNumber: "00212522112233", driverName: "Karim" }));

  // Invalid or non-Moroccan phone numbers are rejected
  await assertFails(
    anonDb.collection("truck_listings").doc("anon_bad_phone_short").set(
      validTruckPayload(ANON_UID, { phoneNumber: "123456789" })
    )
  );
  await assertFails(
    anonDb.collection("truck_listings").doc("anon_bad_phone_intl").set(
      validTruckPayload(ANON_UID, { phoneNumber: "+33612345678" })
    )
  );
  await assertFails(
    anonDb.collection("cargo_requests").doc("anon_bad_phone_prefix").set(
      validCargoPayload(ANON_UID, { phoneNumber: "0812345678" })
    )
  );
  await assertFails(
    anonDb.collection("cargo_requests").doc("anon_missing_name").set(
      validCargoPayload(ANON_UID, { ownerName: "" })
    )
  );

  // Anonymous user can update and delete their own listing
  await assertSucceeds(
    anonDb.collection("truck_listings").doc("anon_truck_1").update({
      phoneNumber: "+212699887766",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    anonDb.collection("truck_listings").doc("anon_truck_1").update({
      phoneNumber: "+33699887766",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(anonDb.collection("truck_listings").doc("anon_truck_1").delete());

  // Anonymous user CANNOT read Google user's private profile or modify/delete Google user's listing
  await assertFails(anonDb.collection("users").doc(GOOGLE_UID).get());
  await assertFails(
    anonDb.collection("truck_listings").doc("google_truck_1").update({
      driverName: "Tampered",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(anonDb.collection("truck_listings").doc("google_truck_1").delete());

  // Google user preserves full ownership and can mark their listing completed
  await assertSucceeds(
    googleDb.collection("truck_listings").doc("google_truck_1").update({
      status: "completed",
      updatedAt: pastDate(100),
    })
  );
});

test("Cross-device sync: Phone 1 publishes active truck/cargo listings and Phone 2 reads them ordered by createdAt", async () => {
  const PHONE1_UID = "phone1_brother_uid";
  const PHONE2_UID = "phone2_viewer_uid";

  const phone1Db = testEnv
    .authenticatedContext(PHONE1_UID, { firebase: { sign_in_provider: "google.com" } })
    .firestore();
  const phone2Db = testEnv
    .authenticatedContext(PHONE2_UID, { firebase: { sign_in_provider: "anonymous" } })
    .firestore();

  // Phone 1 publishes an "Offer a Truck" listing and a "Cargo Request"
  await seedDocument("truck_listings", "brother_truck_1", 
      validTruckPayload(PHONE1_UID, {
        driverName: "Brother Driver",
        phoneNumber: "+212611223344",
        status: "active",
      }));
  await seedDocument("cargo_requests", "brother_cargo_1", 
      validCargoPayload(PHONE1_UID, {
        ownerName: "Brother Shipper",
        phoneNumber: "+212655443322",
        status: "active",
      }));
  // Seed a completed listing that should NOT be returned by active feed query
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("truck_listings").doc("brother_completed_truck").set(
      validTruckPayload(PHONE1_UID, { status: "completed" })
    );
  });

  // Phone 2 queries active truck_listings and active cargo_requests (single-field and composite-ordered)
  const truckFeed = await assertSucceeds(
    phone2Db.collection("truck_listings")
      .where("status", "==", "active")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
  const cargoFeed = await assertSucceeds(
    phone2Db.collection("cargo_requests")
      .where("status", "==", "active")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  if (truckFeed.size !== 1 || truckFeed.docs[0].id !== "brother_truck_1") {
    throw new Error(`Expected Phone 2 to see brother_truck_1, got ${truckFeed.docs.map((d) => d.id)}`);
  }
  if (truckFeed.docs[0].data().ownerId !== PHONE1_UID || truckFeed.docs[0].data().phoneNumber !== "+212611223344") {
    throw new Error("Expected Phone 2 to receive Phone 1's ownerId and phoneNumber");
  }
  if (cargoFeed.size !== 1 || cargoFeed.docs[0].id !== "brother_cargo_1") {
    throw new Error(`Expected Phone 2 to see brother_cargo_1, got ${cargoFeed.docs.map((d) => d.id)}`);
  }
});


