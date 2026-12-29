const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_kamal";
const ADMIN_EMAIL = "kamalsahu82431@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext(verified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: verified,
  });
}

function userContext(uid, email = "user@example.com") {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function pastDate(msAgo = 5000) {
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

test("Unauthenticated users cannot read or write any business collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("branches").get());
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("customers").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("transactions").get());
  await assertFails(db.collection("audit_logs").get());
  await assertFails(
    db.collection("products").doc("p1").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      sku: "CAN20",
      name: "20L Water Can",
      nameHi: "20 लीटर पानी कैन",
      category: "CAN_20L",
      unitLabel: "कैन",
      priceInr: 40,
      depositInr: 150,
      packSize: 1,
      returnable: true,
      stockQty: 50,
      lowStockThreshold: 10,
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Email spoofing attack: unverified admin email is rejected", async () => {
  const spoofDb = adminContext(false).firestore();
  await assertFails(
    spoofDb.collection("branches").doc("dhuma-main").set({
      ownerId: ADMIN_UID,
      code: "DHUMA01",
      name: "Srajan Mineral Water Dhuma",
      nameHi: "सृजन मिनरल वाटर धूमा",
      city: "Dhuma",
      state: "Madhya Pradesh",
      address: "Main Road, Dhuma",
      phone: "9876543210",
      timezone: "Asia/Kolkata",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: prevents self-assigning ADMIN role and cross-user PII reads", async () => {
  const aliceDb = userContext(ALICE_UID, "alice@example.com").firestore();
  const bobDb = userContext(BOB_UID, "bob@example.com").firestore();
  const now = pastDate();

  // Self-privilege escalation blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      branchId: "dhuma-main",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid CUSTOMER profile creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice Sharma",
      email: "alice@example.com",
      role: "CUSTOMER",
      branchId: "dhuma-main",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot escalate role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "9876501234",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user PII read and list blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Verified Admin: atomic branch + product + customer + order + immutable ledger & audit logs", async () => {
  const db = adminContext(true).firestore();
  const created = pastDate(10000);

  // Seed branch + product atomically via batch (mirrors Kotlin bootstrapDhumaBranch)
  const batch = db.batch();
  batch.set(db.collection("branches").doc("dhuma-main"), {
    ownerId: ADMIN_UID,
    code: "DHUMA01",
    name: "Srajan Mineral Water Dhuma",
    nameHi: "सृजन मिनरल वाटर धूमा",
    city: "Dhuma",
    state: "Madhya Pradesh",
    address: "Main Road, Dhuma, Seoni, MP",
    phone: "9876543210",
    timezone: "Asia/Kolkata",
    active: true,
    createdAt: created,
    updatedAt: created,
  });
  batch.set(db.collection("products").doc("can-20l"), {
    ownerId: ADMIN_UID,
    branchId: "dhuma-main",
    sku: "DROP-20L",
    name: "20 Litre Water Can",
    nameHi: "20 लीटर पानी कैन",
    category: "CAN_20L",
    unitLabel: "कैन",
    priceInr: 40,
    depositInr: 150,
    packSize: 1,
    returnable: true,
    stockQty: 120,
    lowStockThreshold: 20,
    active: true,
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // Shadow/ghost field blocked
  await assertFails(
    db.collection("products").doc("can-ghost").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      sku: "DROP-BAD",
      name: "Bad",
      nameHi: "गलत",
      category: "OTHER",
      unitLabel: "पीस",
      priceInr: 10,
      depositInr: 0,
      packSize: 1,
      returnable: false,
      stockQty: 1,
      lowStockThreshold: 1,
      active: true,
      isVerified: true, // Ghost field
      createdAt: created,
      updatedAt: created,
    })
  );

  // @DocumentId `id` key in body rejected
  await assertFails(
    db.collection("products").doc("can-id").set({
      id: "can-id",
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      sku: "DROP-ID",
      name: "ID Test",
      nameHi: "आईडी टेस्ट",
      category: "OTHER",
      unitLabel: "पीस",
      priceInr: 10,
      depositInr: 0,
      packSize: 1,
      returnable: false,
      stockQty: 1,
      lowStockThreshold: 1,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    db.collection("customers").doc("cust-future").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      name: "Future User",
      phone: "9876543210",
      address: "Dhuma",
      area: "Bazar",
      customerType: "HOUSEHOLD",
      outstandingBalanceInr: 0,
      emptyCansHeld: 0,
      monthlyBilling: false,
      active: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid customer + order + inventory
  await assertSucceeds(
    db.collection("customers").doc("cust-1").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      name: "रमेश किराना स्टोर",
      phone: "9893001122",
      address: "मेन बाजार, धूमा",
      area: "बाजार",
      customerType: "SHOP",
      outstandingBalanceInr: 450,
      emptyCansHeld: 6,
      monthlyBilling: true,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.collection("orders").doc("ord-1").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      orderNumber: "DRP-2026-001",
      customerId: "cust-1",
      customerName: "रमेश किराना स्टोर",
      productId: "can-20l",
      productNameHi: "20 लीटर पानी कैन",
      quantity: 5,
      unitPriceInr: 40,
      totalAmountInr: 200,
      paymentMode: "COD",
      paymentStatus: "PENDING",
      status: "PLACED",
      emptyCansReturned: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial order status update succeeds
  await assertSucceeds(
    db.collection("orders").doc("ord-1").update({
      status: "DELIVERED",
      paymentStatus: "PAID",
      updatedAt: pastDate(500),
    })
  );

  // Immutable field mutation rejected
  await assertFails(
    db.collection("orders").doc("ord-1").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Inventory item create + partial qty update
  await assertSucceeds(
    db.collection("inventory").doc("inv-caps").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      name: "20L Can Caps",
      nameHi: "20L कैन ढक्कन",
      itemType: "CAP",
      unit: "पीस",
      quantity: 500,
      lowStockThreshold: 100,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Financial transaction is STRICTLY IMMUTABLE & idempotencyKey == doc ID
  await assertSucceeds(
    db.collection("transactions").doc("sale-ord-1-001").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      txnType: "SALE",
      amountInr: 200,
      paymentMode: "CASH",
      referenceId: "ord-1",
      idempotencyKey: "sale-ord-1-001",
      description: "ऑर्डर DRP-2026-001 नकद भुगतान",
      createdAt: created,
    })
  );
  await assertFails(db.collection("transactions").doc("sale-ord-1-001").update({ amountInr: 500 }));
  await assertFails(db.collection("transactions").doc("sale-ord-1-001").delete());
  await assertFails(
    db.collection("transactions").doc("wrong-id").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      txnType: "SALE",
      amountInr: 100,
      paymentMode: "CASH",
      referenceId: "ord-1",
      idempotencyKey: "different-key",
      description: "Mismatch key test",
      createdAt: created,
    })
  );
  // Post-delivery tampering blocked
  await assertFails(db.collection("orders").doc("ord-1").update({ totalAmountInr: 999, quantity: 99, updatedAt: pastDate(100) }));

  // Audit log is STRICTLY IMMUTABLE
  await assertSucceeds(
    db.collection("audit_logs").doc("log-1").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      branchId: "dhuma-main",
      action: "PRODUCT_SEED",
      targetCollection: "products",
      targetId: "can-20l",
      summary: "धूमा मुख्य शाखा के उत्पाद जोड़े गए",
      createdAt: created,
    })
  );
  await assertFails(db.collection("audit_logs").doc("log-1").update({ summary: "Tampered" }));
  await assertFails(db.collection("audit_logs").doc("log-1").delete());

  // Admin queries matching Kotlin repositories succeed
  await assertSucceeds(db.collection("branches").get());
  await assertSucceeds(db.collection("products").get());
  await assertSucceeds(db.collection("customers").get());
  await assertSucceeds(db.collection("orders").get());
  await assertSucceeds(db.collection("inventory").get());
  await assertSucceeds(db.collection("transactions").get());
  await assertSucceeds(db.collection("audit_logs").get());
});

test("Non-admin users cannot read admin-owned business records or write catalog", async () => {
  const adminDb = adminContext(true).firestore();
  const aliceDb = userContext(ALICE_UID, "alice@example.com").firestore();
  const now = pastDate();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const raw = ctx.firestore();
    await raw.collection("branches").doc("dhuma-main").set({
      ownerId: ADMIN_UID,
      code: "DHUMA01",
      name: "Srajan Mineral Water Dhuma",
      nameHi: "सृजन मिनरल वाटर धूमा",
      city: "Dhuma",
      state: "Madhya Pradesh",
      address: "Dhuma",
      phone: "9876543210",
      timezone: "Asia/Kolkata",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await raw.collection("customers").doc("cust-priv").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      name: "Private Customer",
      phone: "9999999999",
      address: "Dhuma",
      area: "Ward 1",
      customerType: "HOUSEHOLD",
      outstandingBalanceInr: 1200,
      emptyCansHeld: 3,
      monthlyBilling: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unfiltered list queries rejected for non-admin
  await assertFails(aliceDb.collection("branches").get());
  await assertFails(aliceDb.collection("customers").get());
  await assertFails(aliceDb.collection("customers").doc("cust-priv").get());

  // Scoped owner query succeeds with empty results for alice
  await assertSucceeds(aliceDb.collection("products").where("ownerId", "==", ALICE_UID).get());

  // Non-admin cannot create audit logs or products
  await assertFails(
    aliceDb.collection("audit_logs").doc("fake").set({
      actorUid: ALICE_UID,
      actorEmail: "alice@example.com",
      branchId: "dhuma-main",
      action: "TAMPER",
      targetCollection: "products",
      targetId: "p1",
      summary: "Attempted tamper",
      createdAt: now,
    })
  );

  // Admin can still read private customer
  await assertSucceeds(adminDb.collection("customers").doc("cust-priv").get());
});

test("AI chat history is strictly isolated per user and immutable", async () => {
  const aliceDb = userContext(ALICE_UID, "alice@example.com").firestore();
  const bobDb = userContext(BOB_UID, "bob@example.com").firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("ai_chats").doc(ALICE_UID).collection("messages").doc("msg-1").set({
      role: "user",
      text: "आज कितनी बिक्री हुई?",
      createdAt: now,
    })
  );

  // Bob cannot read, list, create, or delete Alice's AI chat
  await assertFails(bobDb.collection("ai_chats").doc(ALICE_UID).collection("messages").get());
  await assertFails(
    bobDb.collection("ai_chats").doc(ALICE_UID).collection("messages").doc("msg-1").get()
  );
  await assertFails(
    bobDb.collection("ai_chats").doc(ALICE_UID).collection("messages").doc("msg-1").delete()
  );

  // Update disallowed even for owner
  await assertFails(
    aliceDb.collection("ai_chats").doc(ALICE_UID).collection("messages").doc("msg-1").update({
      text: "Edited",
    })
  );

  // Owner can list & delete own message
  await assertSucceeds(aliceDb.collection("ai_chats").doc(ALICE_UID).collection("messages").get());
  await assertSucceeds(
    aliceDb.collection("ai_chats").doc(ALICE_UID).collection("messages").doc("msg-1").delete()
  );
});

test("Delivery staff, immutable production logs, and isolated customer requests", async () => {
  const adminDb = adminContext(true).firestore();
  const aliceDb = userContext(ALICE_UID, "alice@example.com").firestore();
  const bobDb = userContext(BOB_UID, "bob@example.com").firestore();
  const now = pastDate();

  // Setup branch + product first
  await adminDb.collection("branches").doc("dhuma-main").set({
    ownerId: ADMIN_UID,
    code: "DHUMA01",
    name: "Srajan Mineral Water Dhuma",
    nameHi: "सृजन मिनरल वाटर धूमा",
    city: "Dhuma",
    state: "Madhya Pradesh",
    address: "Dhuma",
    phone: "9876543210",
    timezone: "Asia/Kolkata",
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  await adminDb.collection("products").doc("can-20l").set({
    ownerId: ADMIN_UID,
    branchId: "dhuma-main",
    sku: "DRP-CAN20",
    name: "20L Can",
    nameHi: "20 लीटर वाटर कैन",
    category: "CAN_20L",
    unitLabel: "कैन",
    priceInr: 40,
    depositInr: 150,
    packSize: 1,
    returnable: true,
    stockQty: 100,
    lowStockThreshold: 20,
    active: true,
    createdAt: now,
    updatedAt: now,
  });

  // Admin creates delivery staff with hashed PIN
  await assertSucceeds(
    adminDb.collection("delivery_staff").doc("staff-1").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      name: "राजू यादव",
      phone: "9876501122",
      vehicleNumber: "MP22-G-1234",
      pinHash: "0123456789abcdef0123456789abcdef0123456789ab",
      pinSalt: "randomSaltBase64Value123",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("delivery_staff").get());

  // Admin creates immutable production log
  await assertSucceeds(
    adminDb.collection("production_logs").doc("prod-1").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      productId: "can-20l",
      productNameHi: "20 लीटर वाटर कैन",
      producedQty: 150,
      wastageQty: 3,
      batchCode: "B-2026-1222",
      note: "सुबह की शिफ्ट",
      createdAt: now,
    })
  );
  await assertFails(adminDb.collection("production_logs").doc("prod-1").update({ producedQty: 999 }));
  await assertFails(adminDb.collection("production_logs").doc("prod-1").delete());

  // Customer request strictly isolated to owner
  await assertSucceeds(
    aliceDb.collection("customer_requests").doc(ALICE_UID).collection("items").doc("req-1").set({
      customerName: "अनिता वर्मा",
      phone: "9893112233",
      productNameHi: "20 लीटर वाटर कैन",
      quantity: 3,
      address: "वार्ड 4, धूमा",
      paymentPreference: "COD",
      status: "REQUESTED",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("customer_requests").doc(ALICE_UID).collection("items").get());
  await assertSucceeds(adminDb.collection("customer_requests").doc(ALICE_UID).collection("items").get());
  // Customer cannot self-confirm own request, only cancel
  await assertFails(
    aliceDb.collection("customer_requests").doc(ALICE_UID).collection("items").doc("req-1").update({ status: "CONFIRMED" })
  );
  await assertSucceeds(
    aliceDb.collection("customer_requests").doc(ALICE_UID).collection("items").doc("req-1").update({ status: "CANCELLED" })
  );
  // Unsafe imageUrl scheme rejected
  await assertFails(
    adminDb.collection("products").doc("bad-img").set({
      ownerId: ADMIN_UID,
      branchId: "dhuma-main",
      sku: "DRP-BADIMG",
      name: "Bad URL",
      nameHi: "गलत लिंक",
      category: "OTHER",
      unitLabel: "पीस",
      priceInr: 10,
      depositInr: 0,
      packSize: 1,
      returnable: false,
      stockQty: 1,
      lowStockThreshold: 1,
      imageUrl: "javascript:alert(1)",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

