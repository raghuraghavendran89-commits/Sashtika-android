const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_01";
const BOB_UID = "bob_owner_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any Sashtika collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = pastTime();

  await assertFails(unauth.collection(`users/${ALICE_UID}/properties`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/rentInvoices`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/workOrders`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/utilityBills`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/propertyChecks`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/tenantNotices`).get());

  await assertFails(
    unauth.collection(`users/${ALICE_UID}/properties`).doc("unit_a204").set({
      userId: ALICE_UID,
      unitCode: "A-204",
      propertyName: "Sashtika Heights",
      tenantName: "Ananya Rao",
      tenantPhone: "+91 9876543210",
      tenantEmail: "ananya@example.com",
      monthlyRent: 24000,
      securityDeposit: 72000,
      occupancyStatus: "OCCUPIED",
      leaseStart: "2026-01-01",
      leaseEnd: "2026-12-31",
      leaseSigned: true,
      keysHandedOver: 2,
      moveChecklistNotes: "All fixtures verified",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's records", async () => {
  const created = pastTime(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection(`users/${ALICE_UID}/properties`).doc("unit_101").set({
      userId: ALICE_UID,
      unitCode: "A-101",
      propertyName: "Sashtika Residences",
      tenantName: "Vikram Sethi",
      tenantPhone: "9811122233",
      tenantEmail: "vikram@example.com",
      monthlyRent: 18500,
      securityDeposit: 50000,
      occupancyStatus: "OCCUPIED",
      leaseStart: "2026-02-01",
      leaseEnd: "2027-01-31",
      leaseSigned: true,
      keysHandedOver: 2,
      moveChecklistNotes: "Handover complete",
      createdAt: created,
      updatedAt: created,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection(`users/${ALICE_UID}/properties`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/properties`).doc("unit_101").get());
  await assertFails(
    bob.collection(`users/${ALICE_UID}/properties`).doc("unit_101").update({
      tenantName: "Hijacked",
      updatedAt: pastTime(),
    })
  );
  await assertFails(bob.collection(`users/${ALICE_UID}/properties`).doc("unit_101").delete());
  await assertFails(
    bob.collection(`users/${ALICE_UID}/tenantNotices`).doc("n1").set({
      userId: ALICE_UID,
      audienceUnit: "All Units",
      title: "Fake",
      category: "ANNOUNCEMENT",
      message: "Unauthorized",
      channel: "PORTAL",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("PropertyUnit: valid create & partial lease/key update succeed; ghost/id/future fields fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(15000);
  const propRef = alice.collection(`users/${ALICE_UID}/properties`).doc("prop_a204");

  await assertSucceeds(
    propRef.set({
      userId: ALICE_UID,
      unitCode: "A-204",
      propertyName: "Sashtika Heights",
      tenantName: "Ananya Rao",
      tenantPhone: "+91 9876543210",
      tenantEmail: "ananya@example.com",
      monthlyRent: 24500.5,
      securityDeposit: 75000,
      occupancyStatus: "OCCUPIED",
      leaseStart: "2026-01-01",
      leaseEnd: "2026-12-31",
      leaseSigned: false,
      keysHandedOver: 2,
      moveChecklistNotes: "Move-in pending signature",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List own properties succeeds even cleanly
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/properties`).get());

  // Partial update of leaseSigned & keysHandedOver
  await assertSucceeds(
    propRef.update({
      leaseSigned: true,
      keysHandedOver: 3,
      moveChecklistNotes: "Signed digitally, 3 keys handed over",
      updatedAt: pastTime(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    propRef.update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Reject ghost field & @DocumentId 'id' inside payload
  await assertFails(
    alice.collection(`users/${ALICE_UID}/properties`).doc("prop_bad").set({
      id: "prop_bad",
      userId: ALICE_UID,
      unitCode: "B-101",
      propertyName: "Sashtika",
      tenantName: "",
      tenantPhone: "",
      tenantEmail: "",
      monthlyRent: 1000,
      securityDeposit: 2000,
      occupancyStatus: "VACANT",
      leaseStart: "",
      leaseEnd: "",
      leaseSigned: false,
      keysHandedOver: 0,
      moveChecklistNotes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection(`users/${ALICE_UID}/properties`).doc("prop_future").set({
      userId: ALICE_UID,
      unitCode: "B-102",
      propertyName: "Sashtika",
      tenantName: "",
      tenantPhone: "",
      tenantEmail: "",
      monthlyRent: 1000,
      securityDeposit: 2000,
      occupancyStatus: "VACANT",
      leaseStart: "",
      leaseEnd: "",
      leaseSigned: false,
      keysHandedOver: 0,
      moveChecklistNotes: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});

test("RentInvoice: pending -> paid succeeds and locks status thereafter", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(15000);
  const invRef = alice.collection(`users/${ALICE_UID}/rentInvoices`).doc("inv_dec_a204");

  await assertSucceeds(
    invRef.set({
      userId: ALICE_UID,
      unitCode: "A-204",
      tenantName: "Ananya Rao",
      billingMonth: "Dec 2026",
      amount: 24500,
      dueDate: "2026-12-05",
      status: "PENDING",
      paymentMethod: "",
      notes: "Monthly rent",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mark PAID
  await assertSucceeds(
    invRef.update({
      status: "PAID",
      paymentMethod: "Bank Transfer",
      notes: "Settled via NEFT",
      updatedAt: pastTime(2000),
    })
  );

  // Terminal state lock: cannot revert PAID -> PENDING or change amount
  await assertFails(
    invRef.update({
      status: "PENDING",
      amount: 100,
      updatedAt: pastTime(1000),
    })
  );

  // Notes update still allowed
  await assertSucceeds(
    invRef.update({
      notes: "Receipt #R-204 emailed",
      updatedAt: pastTime(500),
    })
  );
});

test("WorkOrder, UtilityBill, PropertyCheck, TenantNotice: Kotlin payloads & terminal locks", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(20000);

  const woRef = alice.collection(`users/${ALICE_UID}/workOrders`).doc("wo_01");
  await assertSucceeds(
    woRef.set({
      userId: ALICE_UID,
      unitCode: "A-204",
      title: "Kitchen sink leak",
      category: "PLUMBING",
      priority: "HIGH",
      vendorName: "RapidFix Plumbing",
      estimatedCost: 1450,
      status: "OPEN",
      notes: "Reported by tenant",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    woRef.update({
      status: "COMPLETED",
      estimatedCost: 1600,
      notes: "Replaced washer",
      updatedAt: pastTime(2000),
    })
  );
  await assertFails(
    woRef.update({
      status: "OPEN",
      updatedAt: pastTime(1000),
    })
  );

  const utilRef = alice.collection(`users/${ALICE_UID}/utilityBills`).doc("util_01");
  await assertSucceeds(
    utilRef.set({
      userId: ALICE_UID,
      unitCode: "A-204",
      utilityType: "ELECTRICITY",
      billingPeriod: "Dec 2026",
      previousReading: 1200,
      currentReading: 1345.5,
      ratePerUnit: 8.5,
      totalAmount: 1236.75,
      status: "BILLED",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    utilRef.update({
      status: "PAID",
      updatedAt: pastTime(1500),
    })
  );
  await assertFails(
    utilRef.update({
      status: "UNBILLED",
      updatedAt: pastTime(1000),
    })
  );

  const checkRef = alice.collection(`users/${ALICE_UID}/propertyChecks`).doc("chk_01");
  await assertSucceeds(
    checkRef.set({
      userId: ALICE_UID,
      unitCode: "A-204",
      checkType: "ROUTINE",
      inspectorName: "Rohan Verma",
      passedItems: 8,
      totalItems: 10,
      status: "ACTION_NEEDED",
      findings: "Balcony railing touch-up needed",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    checkRef.update({
      passedItems: 10,
      status: "PASSED",
      findings: "All items cleared",
      updatedAt: pastTime(1200),
    })
  );
  await assertFails(
    checkRef.update({
      status: "SCHEDULED",
      updatedAt: pastTime(500),
    })
  );

  const noticeRef = alice.collection(`users/${ALICE_UID}/tenantNotices`).doc("not_01");
  await assertSucceeds(
    noticeRef.set({
      userId: ALICE_UID,
      audienceUnit: "All Units",
      title: "Water Tank Cleaning",
      category: "ANNOUNCEMENT",
      message: "Scheduled maintenance Sunday 9 AM - 11 AM.",
      channel: "PORTAL",
      createdAt: created,
      updatedAt: created,
    })
  );
});
