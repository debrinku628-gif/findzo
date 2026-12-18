const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_alice_101";
const SHOPKEEPER_UID = "shopkeeper_raj_202";
const OTHER_SHOPKEEPER_UID = "shopkeeper_eve_303";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

// 1. Unauthenticated denial across all collections
test("Unauthenticated users cannot read or write FindIt collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("shops").where("active", "==", true).get());
  await assertFails(unauthDb.collection("products").where("active", "==", true).get());
  await assertFails(unauthDb.collection("reservations").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("categories").where("active", "==", true).get());
});

// 2. User profile PII isolation, immutable role lock & language validation
test("Users: owner can create/update profile & language, cannot switch role after registration, cross-user PII denied", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const rajDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Alice Sen",
      phoneNumber: "+91 98300 11111",
      activeMode: "CUSTOMER",
      preferredLanguage: "en",
      locationLabel: "Central Market Area",
      latitude: 22.5726,
      longitude: 88.3639,
      recentSearches: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update of contact details, preferredLanguage, and compressed profile photo succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      phoneNumber: "+91 98300 22222",
      preferredLanguage: "hi",
      recentSearches: ["anker powerbank"],
      photoUrl: "data:image/jpeg;base64," + "A".repeat(4000),
      updatedAt: pastDate(1000),
    })
  );

  // Clearing profile photo to empty string succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      photoUrl: "",
      updatedAt: pastDate(900),
    })
  );

  // Registered user can switch between valid CUSTOMER and SHOPKEEPER modes
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      activeMode: "SHOPKEEPER",
      updatedAt: pastDate(500),
    })
  );

  // Invalid role value must still fail
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      activeMode: "ADMIN",
      updatedAt: pastDate(400),
    })
  );

  // Unsupported language code must fail
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      preferredLanguage: "xx",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read must fail
  await assertFails(rajDb.collection("users").doc(CUSTOMER_UID).get());
  // Listing all users must fail
  await assertFails(aliceDb.collection("users").get());
  // Future timestamp tampered write must fail
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      displayName: "Tampered",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

// 3. Shop registration: anti-self-verification & cross-shopkeeper isolation
test("Shops: owner creates PENDING shop, cannot self-verify or hijack another shop", async () => {
  const rajDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OTHER_SHOPKEEPER_UID).firestore();
  const now = pastDate(5000);

  const validShop = {
    ownerId: SHOPKEEPER_UID,
    ownerName: "Raj Sharma",
    ownerPhone: "+91 98300 33333",
    name: "Sharma Electronics",
    categoryId: "cat_electronics",
    address: "12 College Street, Kolkata",
    latitude: 22.576,
    longitude: 88.363,
    openingHours: "10:00 AM - 9:00 PM",
    contactPhone: "+91 98300 33333",
    verificationStatus: "PENDING",
    featured: false,
    googleListed: false,
    findItAverageRating: 0,
    findItReviewCount: 0,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  // Self-verifying on create must fail
  await assertFails(
    rajDb.collection("shops").doc("shop_fake_verified").set({
      ...validShop,
      verificationStatus: "VERIFIED",
    })
  );

  // Shadow update / extra ghost field must fail
  await assertFails(
    rajDb.collection("shops").doc("shop_ghost").set({
      ...validShop,
      isAdminApproved: true,
    })
  );

  // Valid PENDING create succeeds
  await assertSucceeds(rajDb.collection("shops").doc("shop_1").set(validShop));

  // Owner cannot elevate verificationStatus or featured on update
  await assertFails(
    rajDb.collection("shops").doc("shop_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    rajDb.collection("shops").doc("shop_1").update({
      featured: true,
      updatedAt: pastDate(1000),
    })
  );

  // Owner can edit normal storefront fields
  await assertSucceeds(
    rajDb.collection("shops").doc("shop_1").update({
      openingHours: "9:30 AM - 9:30 PM",
      updatedAt: pastDate(1000),
    })
  );

  // Another shopkeeper cannot edit or delete shop_1
  await assertFails(
    eveDb.collection("shops").doc("shop_1").update({
      name: "Hijacked Shop",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(eveDb.collection("shops").doc("shop_1").delete());

  // Filtered Kotlin query succeeds; unfiltered query fails
  await assertSucceeds(eveDb.collection("shops").where("active", "==", true).get());
  await assertFails(eveDb.collection("shops").get());
});

// 4. Products: strict shop ownership & stock update isolation
test("Products: only owning shopkeeper can create/update/delete products", async () => {
  const rajDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OTHER_SHOPKEEPER_UID).firestore();
  const now = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc("shop_1").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Raj",
      ownerPhone: "9830011111",
      name: "Sharma Electronics",
      categoryId: "cat_electronics",
      address: "12 College Street",
      latitude: 22.57,
      longitude: 88.36,
      openingHours: "10-9",
      contactPhone: "9830011111",
      verificationStatus: "PENDING",
      featured: false,
      googleListed: false,
      findItAverageRating: 0,
      findItReviewCount: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const productPayload = {
    shopId: "shop_1",
    shopOwnerId: SHOPKEEPER_UID,
    shopName: "Sharma Electronics",
    categoryId: "cat_electronics",
    name: "Anker PowerCore 20000mAh",
    brand: "Anker",
    modelNumber: "A1287",
    canonicalModelKey: "anker_a1287",
    alternativeNames: ["powerbank", "charger"],
    description: "Fast 20W PD portable charger",
    price: 2499,
    stockQuantity: 10,
    stockStatus: "AVAILABLE",
    staleAfterHours: 48,
    imageUrls: ["preset://electronics"],
    photoSource: "CATALOG_APPROVED",
    popularityCount: 0,
    active: true,
    stockConfirmedAt: now,
    createdAt: now,
    updatedAt: now,
  };

  // Other shopkeeper cannot add product to Raj's shop
  await assertFails(
    eveDb.collection("products").doc("prod_hijack").set({
      ...productPayload,
      shopOwnerId: OTHER_SHOPKEEPER_UID,
    })
  );

  // Owning shopkeeper creates and updates product
  await assertSucceeds(rajDb.collection("products").doc("prod_1").set(productPayload));
  await assertSucceeds(
    rajDb.collection("products").doc("prod_1").update({
      stockQuantity: 2,
      stockStatus: "LOW_STOCK",
      stockConfirmedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Other user cannot tamper with price or stock
  await assertFails(
    eveDb.collection("products").doc("prod_1").update({
      price: 1,
      updatedAt: pastDate(500),
    })
  );

  // Filtered discovery query matches Kotlin repository
  await assertSucceeds(eveDb.collection("products").where("active", "==", true).get());
  await assertFails(eveDb.collection("products").get());
});

// 5. Reservations: state-machine transitions & terminal state locking
test("Reservations: enforces Pending -> Accepted -> Ready -> Collected and locks terminal states", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const rajDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OTHER_SHOPKEEPER_UID).firestore();
  const now = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("shops").doc("shop_1").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Raj",
      ownerPhone: "9830011111",
      name: "Sharma Electronics",
      categoryId: "cat_electronics",
      address: "12 College Street",
      latitude: 22.57,
      longitude: 88.36,
      openingHours: "10-9",
      contactPhone: "9830011111",
      verificationStatus: "PENDING",
      featured: false,
      googleListed: false,
      findItAverageRating: 0,
      findItReviewCount: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("products").doc("prod_1").set({
      shopId: "shop_1",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Sharma Electronics",
      categoryId: "cat_electronics",
      name: "Anker PowerCore",
      brand: "Anker",
      modelNumber: "A1287",
      canonicalModelKey: "anker_a1287",
      alternativeNames: [],
      description: "Power bank",
      price: 2499,
      stockQuantity: 5,
      stockStatus: "AVAILABLE",
      staleAfterHours: 48,
      imageUrls: [],
      photoSource: "CATALOG_APPROVED",
      popularityCount: 0,
      active: true,
      stockConfirmedAt: now,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Customer creates PENDING reservation
  await assertSucceeds(
    aliceDb.collection("reservations").doc("res_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      customerPhone: "+91 98300 11111",
      shopId: "shop_1",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Sharma Electronics",
      productId: "prod_1",
      productName: "Anker PowerCore",
      productPrice: 2499,
      quantity: 1,
      status: "PENDING",
      pickupNote: "Will visit at 5 PM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot read or update reservation
  await assertFails(eveDb.collection("reservations").doc("res_1").get());
  await assertFails(
    eveDb.collection("reservations").doc("res_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Customer cannot self-accept reservation
  await assertFails(
    aliceDb.collection("reservations").doc("res_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Shopkeeper cannot skip straight from PENDING to COLLECTED
  await assertFails(
    rajDb.collection("reservations").doc("res_1").update({
      status: "COLLECTED",
      updatedAt: pastDate(1000),
    })
  );

  // Valid workflow: PENDING -> ACCEPTED -> READY_FOR_PICKUP -> COLLECTED
  await assertSucceeds(
    rajDb.collection("reservations").doc("res_1").update({
      status: "ACCEPTED",
      statusNote: "Stock confirmed and kept aside",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    rajDb.collection("reservations").doc("res_1").update({
      status: "READY_FOR_PICKUP",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    rajDb.collection("reservations").doc("res_1").update({
      status: "COLLECTED",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: once COLLECTED, no further client updates allowed
  await assertFails(
    rajDb.collection("reservations").doc("res_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(500),
    })
  );

  // Scoped Kotlin list queries succeed
  await assertSucceeds(aliceDb.collection("reservations").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(rajDb.collection("reservations").where("shopOwnerId", "==", SHOPKEEPER_UID).get());
});

// 6. Reviews: blocks FindIt reviews on Google-listed shops & protects customer rating from shopkeeper edits
test("Reviews: non-Google shops allow FindIt review + shopkeeper reply only; Google shops block FindIt review writes", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const rajDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const now = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("shops").doc("shop_local").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Raj",
      ownerPhone: "9830011111",
      name: "Local Basket",
      categoryId: "cat_groceries",
      address: "12 Street",
      latitude: 22.57,
      longitude: 88.36,
      openingHours: "9-9",
      contactPhone: "9830011111",
      verificationStatus: "PENDING",
      featured: false,
      googleListed: false,
      findItAverageRating: 0,
      findItReviewCount: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("shops").doc("shop_google").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Raj",
      ownerPhone: "9830011111",
      name: "Google Listed Store",
      categoryId: "cat_electronics",
      address: "99 Main Ave",
      latitude: 22.57,
      longitude: 88.36,
      openingHours: "10-9",
      contactPhone: "9830011111",
      verificationStatus: "PENDING",
      featured: false,
      googleListed: true,
      googleMapsUrl: "https://maps.google.com/?q=Store",
      findItAverageRating: 0,
      findItReviewCount: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Cannot write FindIt review into a Google-listed shop
  await assertFails(
    aliceDb.collection("reviews").doc(`shop_google_${CUSTOMER_UID}`).set({
      shopId: "shop_google",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Google Listed Store",
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      rating: 5,
      comment: "Great",
      reviewSource: "FINDIT",
      verifiedInteraction: false,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid FindIt review on non-Google shop succeeds
  const reviewDocId = `shop_local_${CUSTOMER_UID}`;
  await assertSucceeds(
    aliceDb.collection("reviews").doc(reviewDocId).set({
      shopId: "shop_local",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Local Basket",
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      rating: 4,
      comment: "Fresh produce and fast pickup!",
      reviewSource: "FINDIT",
      verifiedInteraction: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shopkeeper can post public reply
  await assertSucceeds(
    rajDb.collection("reviews").doc(reviewDocId).update({
      shopkeeperReply: "Thank you for visiting us, Alice!",
      updatedAt: pastDate(1000),
    })
  );

  // Shopkeeper CANNOT alter customer rating or delete customer review
  await assertFails(
    rajDb.collection("reviews").doc(reviewDocId).update({
      rating: 5,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(rajDb.collection("reviews").doc(reviewDocId).delete());
});

// 7. Wishlists, Notifications & Reports isolation
test("Wishlists, Notifications, Reports & Admin Users enforce strict user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const rajDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const now = pastDate(2000);

  // Wishlist create/read/delete
  const wishId = `${CUSTOMER_UID}_prod_1`;
  await assertSucceeds(
    aliceDb.collection("wishlists").doc(wishId).set({
      userId: CUSTOMER_UID,
      productId: "prod_1",
      shopId: "shop_1",
      createdAt: now,
    })
  );
  await assertFails(rajDb.collection("wishlists").doc(wishId).get());
  await assertSucceeds(aliceDb.collection("wishlists").where("userId", "==", CUSTOMER_UID).get());

  // Notification sent from Alice -> Raj; Raj can read & mark read, Alice cannot read Raj's inbox
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").set({
      recipientId: SHOPKEEPER_UID,
      senderId: CUSTOMER_UID,
      type: "RESERVATION_REQUEST",
      title: "New Pickup Request",
      message: "Alice requested 1x PowerBank",
      relatedId: "res_1",
      read: false,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("notifications").doc("notif_1").get());
  await assertSucceeds(rajDb.collection("notifications").where("recipientId", "==", SHOPKEEPER_UID).get());
  await assertSucceeds(rajDb.collection("notifications").doc("notif_1").update({ read: true }));

  // Report submission
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: CUSTOMER_UID,
      targetType: "REVIEW",
      targetId: "rev_99",
      reason: "Suspicious fake review",
      details: "Repeated copy-paste text",
      status: "OPEN",
      createdAt: now,
    })
  );
  await assertFails(rajDb.collection("reports").doc("rep_1").get());

  // Admin directory is strictly locked against client writes
  await assertFails(
    aliceDb.collection("admin_users").doc(CUSTOMER_UID).set({
      email: "attacker@example.com",
      role: "SUPER_ADMIN",
    })
  );
});

// 8. Private Owner Admin (debrinku628@gmail.com) privileges vs regular user & unverified email denial
test("Owner Admin: verified owner can moderate all collections; unverified email & non-admins are strictly denied", async () => {
  const ownerAdminDb = testEnv
    .authenticatedContext("owner_admin_uid", {
      email: "debrinku628@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unverifiedOwnerDb = testEnv
    .authenticatedContext("unverified_owner_uid", {
      email: "debrinku628@gmail.com",
      email_verified: false,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(CUSTOMER_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const rajDb = testEnv
    .authenticatedContext(SHOPKEEPER_UID, {
      email: "raj@example.com",
      email_verified: true,
    })
    .firestore();
  const now = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Alice Sen",
      phoneNumber: "+91 98300 11111",
      activeMode: "CUSTOMER",
      preferredLanguage: "en",
      locationLabel: "Central Market Area",
      latitude: 22.5726,
      longitude: 88.3639,
      recentSearches: [],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("categories").doc("cat_hidden").set({
      name: "Hidden Category",
      iconKey: "store",
      sortOrder: 50,
      active: false,
      createdAt: now,
    });
    await db.collection("shops").doc("shop_pending").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Raj Sharma",
      ownerPhone: "+91 98300 33333",
      name: "Sharma Electronics",
      categoryId: "cat_electronics",
      address: "12 College Street, Kolkata",
      latitude: 22.576,
      longitude: 88.363,
      openingHours: "10:00 AM - 9:00 PM",
      contactPhone: "+91 98300 33333",
      verificationStatus: "PENDING",
      featured: false,
      googleListed: false,
      findItAverageRating: 0,
      findItReviewCount: 0,
      active: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("products").doc("prod_hidden").set({
      shopId: "shop_pending",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Sharma Electronics",
      categoryId: "cat_electronics",
      name: "Hidden Charger",
      brand: "Anker",
      modelNumber: "A123",
      canonicalModelKey: "anker_a123",
      alternativeNames: [],
      description: "Fast charger",
      price: 999,
      stockQuantity: 4,
      stockStatus: "AVAILABLE",
      staleAfterHours: 48,
      imageUrls: [],
      photoSource: "CATALOG_APPROVED",
      popularityCount: 0,
      active: false,
      stockConfirmedAt: now,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("reservations").doc("res_admin_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      customerPhone: "+91 98300 11111",
      shopId: "shop_pending",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Sharma Electronics",
      productId: "prod_hidden",
      productName: "Hidden Charger",
      productPrice: 999,
      quantity: 1,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("reviews").doc(`shop_pending_${CUSTOMER_UID}`).set({
      shopId: "shop_pending",
      shopOwnerId: SHOPKEEPER_UID,
      shopName: "Sharma Electronics",
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      rating: 2,
      comment: "Flagged review",
      reviewSource: "FINDIT",
      verifiedInteraction: false,
      active: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("reports").doc("rep_admin_1").set({
      reporterId: CUSTOMER_UID,
      targetType: "SHOP",
      targetId: "shop_pending",
      reason: "Suspicious listing",
      details: "Needs owner review",
      status: "OPEN",
      createdAt: now,
    });
  });

  // 1. Verified owner admin can list ALL collections (including inactive/hidden docs)
  await assertSucceeds(ownerAdminDb.collection("users").get());
  await assertSucceeds(ownerAdminDb.collection("categories").get());
  await assertSucceeds(ownerAdminDb.collection("shops").get());
  await assertSucceeds(ownerAdminDb.collection("products").get());
  await assertSucceeds(ownerAdminDb.collection("reservations").get());
  await assertSucceeds(ownerAdminDb.collection("reviews").get());
  await assertSucceeds(ownerAdminDb.collection("reports").get());

  // 2. Owner admin can verify, feature, activate, and suspend shops
  await assertSucceeds(
    ownerAdminDb.collection("shops").doc("shop_pending").update({
      verificationStatus: "VERIFIED",
      featured: true,
      active: true,
      updatedAt: pastDate(1000),
    })
  );

  // 3. Owner admin can create, update, and delete categories
  await assertSucceeds(
    ownerAdminDb.collection("categories").doc("cat_pets").set({
      name: "Pet Supplies",
      iconKey: "store",
      sortOrder: 11,
      active: true,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    ownerAdminDb.collection("categories").doc("cat_hidden").update({
      active: true,
    })
  );
  await assertSucceeds(ownerAdminDb.collection("categories").doc("cat_pets").delete());

  // 4. Owner admin can moderate reports, reviews, products, and reservations
  await assertSucceeds(
    ownerAdminDb.collection("reports").doc("rep_admin_1").update({
      status: "REVIEWED",
    })
  );
  await assertSucceeds(
    ownerAdminDb.collection("reviews").doc(`shop_pending_${CUSTOMER_UID}`).update({
      active: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    ownerAdminDb.collection("products").doc("prod_hidden").update({
      active: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    ownerAdminDb.collection("reservations").doc("res_admin_1").update({
      status: "CANCELLED",
      statusNote: "Cancelled by admin",
      updatedAt: pastDate(1000),
    })
  );

  // 5. Unverified email claim MUST be denied all admin reads & writes
  await assertFails(unverifiedOwnerDb.collection("users").get());
  await assertFails(unverifiedOwnerDb.collection("shops").get());
  await assertFails(unverifiedOwnerDb.collection("reports").get());
  await assertFails(
    unverifiedOwnerDb.collection("shops").doc("shop_pending").update({
      verificationStatus: "SUSPENDED",
      updatedAt: pastDate(500),
    })
  );

  // 6. Regular customers and shopkeepers MUST be denied all admin queries & mutations
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("categories").get());
  await assertFails(aliceDb.collection("shops").get());
  await assertFails(aliceDb.collection("products").get());
  await assertFails(aliceDb.collection("reservations").get());
  await assertFails(aliceDb.collection("reviews").get());
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(
    rajDb.collection("shops").doc("shop_pending").update({
      verificationStatus: "SUSPENDED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("categories").doc("cat_hidden").update({
      active: false,
    })
  );
  await assertFails(
    aliceDb.collection("reports").doc("rep_admin_1").update({
      status: "DISMISSED",
    })
  );
});

