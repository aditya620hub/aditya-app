const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_01";
const ADMIN_EMAIL = "gunjandevi1490@gmail.com";
const ALICE_UID = "cust_alice_uid";
const BOB_UID = "cust_bob_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("customers").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("payments").get());
  await assertFails(unauth.collection("raw_materials").get());
  await assertFails(unauth.collection("workers").get());
});

test("Spoofed unverified admin email cannot access admin resources", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(
    spoofDb.collection("products").doc("small_pack").set({
      name: "Aradhya Milk Rusk - Small Pack",
      packType: "SMALL",
      hsnCode: "1905",
      packetRate: 10,
      petiRate: 120,
      packetsPerPeti: 12,
      readyStockPackets: 100,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("raw_materials").get());
  await assertFails(spoofDb.collection("workers").get());
});

test("Verified Admin: can manage products, raw materials, workers, and customers", async () => {
  const db = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    db.collection("products").doc("small_pack").set({
      name: "Aradhya Milk Rusk - Small Pack",
      packType: "SMALL",
      hsnCode: "1905",
      packetRate: 10,
      petiRate: 120,
      packetsPerPeti: 12,
      readyStockPackets: 500,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("raw_materials").doc("maida").set({
      name: "Maida",
      unit: "kg",
      currentStock: 1000,
      minThreshold: 200,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("workers").doc("w_1").set({
      name: "Ramesh Yadav",
      role: "Bhatti Karigar",
      mobile: "9876500001",
      wageType: "DAILY",
      wageRate: 500,
      totalEarned: 0,
      totalPaid: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field & @DocumentId 'id' field
  await assertFails(
    db.collection("products").doc("big_pack").set({
      id: "big_pack",
      name: "Aradhya Milk Rusk - Big Pack",
      packType: "BIG",
      hsnCode: "1905",
      packetRate: 40,
      petiRate: 480,
      packetsPerPeti: 12,
      readyStockPackets: 300,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("raw_materials").doc("sugar").set({
      name: "Cheeni",
      unit: "kg",
      currentStock: 200,
      minThreshold: 50,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Customer linking & strict cross-customer isolation", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  // Admin seeds two customers and one link token
  await assertSucceeds(
    adminDb.collection("customers").doc("cust_alice").set({
      customerCode: "SDFP-101",
      shopName: "Gupta Kirana Store",
      mobile: "9876543210",
      address: "Gopalganj Main Road",
      gstinPanAadhar: "10AAAAA0000A1Z5",
      linkPin: "1234",
      linkedUid: "",
      totalPacketsSupplied: 0,
      totalBilledAmount: 0,
      totalPaidAmount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("customer_links").doc("SDFP-101_9876543210_1234").set({
      customerId: "cust_alice",
      customerCode: "SDFP-101",
      shopName: "Gupta Kirana Store",
      mobile: "9876543210",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("customers").doc("cust_bob").set({
      customerCode: "SDFP-102",
      shopName: "Verma Traders",
      mobile: "9876543299",
      address: "Kuchaikote",
      gstinPanAadhar: "",
      linkPin: "5678",
      linkedUid: BOB_UID,
      totalPacketsSupplied: 120,
      totalBilledAmount: 4800,
      totalPaidAmount: 2000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot list customer_links
  await assertFails(aliceDb.collection("customer_links").get());

  // Customer Alice can get her exact link token
  await assertSucceeds(
    aliceDb.collection("customer_links").doc("SDFP-101_9876543210_1234").get()
  );

  // Alice links her account atomically in a batch
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("customers").doc("cust_alice"), {
    linkedUid: ALICE_UID,
    linkedEmail: "alice@example.com",
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID), {
    uid: ALICE_UID,
    email: "alice@example.com",
    displayName: "Alice Gupta",
    role: "customer",
    customerId: "cust_alice",
    customerCode: "SDFP-101",
    shopName: "Gupta Kirana Store",
    mobile: "9876543210",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Bob cannot claim Alice's already-linked customer or read Alice's profile
  await assertFails(
    bobDb.collection("customers").doc("cust_alice").get()
  );
  await assertFails(
    bobDb.collection("customers").doc("cust_alice").update({
      linkedUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot read Bob's customer profile or list unfiltered customers
  await assertFails(aliceDb.collection("customers").doc("cust_bob").get());
  await assertFails(aliceDb.collection("customers").get());
  await assertSucceeds(
    aliceDb.collection("customers").where("linkedUid", "==", ALICE_UID).get()
  );

  // Alice cannot escalate her role to admin
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders, Payments & Admin-only ledger isolation", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const raw = ctx.firestore();
    await raw.collection("customers").doc("cust_alice").set({
      customerCode: "SDFP-101",
      shopName: "Gupta Kirana Store",
      mobile: "9876543210",
      address: "Gopalganj",
      gstinPanAadhar: "",
      linkPin: "1234",
      linkedUid: ALICE_UID,
      totalPacketsSupplied: 0,
      totalBilledAmount: 0,
      totalPaidAmount: 0,
      createdAt: now,
      updatedAt: now,
    });
    await raw.collection("raw_materials").doc("maida").set({
      name: "Maida",
      unit: "kg",
      currentStock: 500,
      minThreshold: 100,
      createdAt: now,
      updatedAt: now,
    });
    await raw.collection("workers").doc("w1").set({
      name: "Suresh",
      role: "Packing",
      mobile: "9999999999",
      wageType: "DAILY",
      wageRate: 450,
      totalEarned: 450,
      totalPaid: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Alice places a valid order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      billNumber: "SDFP-2026-001",
      customerId: "cust_alice",
      customerUid: ALICE_UID,
      customerName: "Gupta Kirana Store",
      customerMobile: "9876543210",
      customerAddress: "Gopalganj",
      customerGstin: "",
      items: [
        {
          productId: "big_pack",
          productName: "Aradhya Milk Rusk - Big Pack",
          packType: "BIG",
          hsnCode: "1905",
          unit: "PETI",
          quantity: 5,
          packetsPerPeti: 12,
          totalPackets: 60,
          rate: 480,
          amount: 2400,
        },
      ],
      totalPackets: 60,
      subtotal: 2400,
      gstEnabled: false,
      gstRatePercent: 0,
      cgstAmount: 0,
      sgstAmount: 0,
      grandTotal: 2400,
      status: "pending",
      vehicleNumber: "",
      notes: "Subah bhejna hai",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot update her own order status to dispatched
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "dispatched",
      vehicleNumber: "BR-28G-1234",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can update status and Gaadi Number
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "dispatched",
      vehicleNumber: "BR-28G-1234",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or query Alice's orders
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("orders").get());
  await assertSucceeds(
    aliceDb.collection("orders").where("customerUid", "==", ALICE_UID).get()
  );

  // Admin records payment for Alice
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").set({
      customerId: "cust_alice",
      customerUid: ALICE_UID,
      customerName: "Gupta Kirana Store",
      amount: 1500,
      mode: "UPI",
      note: "First installment",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can view her payments via filtered query; Bob cannot
  await assertSucceeds(
    aliceDb.collection("payments").where("customerUid", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("payments").doc("pay_1").get());
  await assertFails(
    aliceDb.collection("payments").doc("pay_2").set({
      customerId: "cust_alice",
      customerUid: ALICE_UID,
      customerName: "Gupta Kirana Store",
      amount: 9999,
      mode: "CASH",
      note: "Fake payment",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customers have ZERO access to raw materials or worker ledgers
  await assertFails(aliceDb.collection("raw_materials").get());
  await assertFails(aliceDb.collection("raw_materials").doc("maida").get());
  await assertFails(aliceDb.collection("workers").get());
  await assertFails(aliceDb.collection("workers").doc("w1").get());
});
