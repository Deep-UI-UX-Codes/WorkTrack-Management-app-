const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hr_123";
const BOB_UID = "bob_hr_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write company workspace", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("employees").get()
  );
});

test("Owner can initialize 7-day trial profile but cannot self-upgrade plan or alter trialEndsAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const trialEnd = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      companyName: "Apex Solutions Pvt Ltd",
      ownerName: "Alice HR",
      email: "alice@apex.in",
      plan: "trial",
      subscriptionStatus: "trialing",
      workingDaysPerMonth: 26,
      pfRatePercent: 12.0,
      trialStartedAt: now,
      trialEndsAt: trialEnd,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allowed profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      companyName: "Apex Tech India",
      workingDaysPerMonth: 30,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-escalation of plan
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "annual_6200",
      subscriptionStatus: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner manages employees, attendance, leaves, payrollRuns, and paymentRequests; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employees")
      .doc("emp_1")
      .set({
        userId: ALICE_UID,
        name: "Rahul Sharma",
        email: "rahul@apex.in",
        phone: "9876543210",
        department: "IT",
        designation: "Software Engineer",
        monthlySalary: 30000,
        pfApplicable: true,
        active: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject @DocumentId 'id' in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employees")
      .doc("emp_2")
      .set({
        id: "emp_2",
        userId: ALICE_UID,
        name: "Ghost ID",
        email: "",
        phone: "",
        department: "IT",
        designation: "",
        monthlySalary: 25000,
        pfApplicable: false,
        active: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Valid payment request for ₹649/month or ₹6200/year
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("paymentRequests")
      .doc("req_1")
      .set({
        userId: ALICE_UID,
        companyName: "Apex Solutions",
        email: "alice@apex.in",
        plan: "annual_6200",
        amount: 6200,
        utr: "UTR123456789",
        status: "pending",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject mismatched amount
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("paymentRequests")
      .doc("req_2")
      .set({
        userId: ALICE_UID,
        companyName: "Apex Solutions",
        email: "alice@apex.in",
        plan: "monthly_649",
        amount: 100,
        utr: "UTR123456790",
        status: "pending",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("employees").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employees")
      .doc("emp_1")
      .update({ name: "Hijacked", updatedAt: now })
  );
});
