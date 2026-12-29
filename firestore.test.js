const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated users cannot read or write preferences or transactions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        amountCents: 1250,
        category: "Food",
        note: "Lunch",
        dateKey: "2026-12-29",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Owner can create, read, update, and delete transactions mirroring Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const txRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions")
    .doc("tx_1");

  // Empty subcollection list succeeds without referencing existing()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Create matches LedgerRepository.addTransaction payload (NO "id" key)
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      type: "INCOME",
      amountCents: 15000,
      category: "Freelance",
      note: "Logo tweak",
      dateKey: "2026-12-29",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(txRef.get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Partial update preserves userId and createdAt
  await assertSucceeds(
    txRef.update({
      type: "INCOME",
      amountCents: 18000,
      category: "Freelance",
      note: "Logo + banner",
      dateKey: "2026-12-29",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    txRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    txRef.update({
      note: "Tampered",
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid @DocumentId "id" key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_with_id")
      .set({
        id: "tx_with_id",
        userId: ALICE_UID,
        type: "EXPENSE",
        amountCents: 500,
        category: "Food",
        note: "Coffee",
        dateKey: "2026-12-29",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject negative/zero amount, invalid dateKey, and future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_zero")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        amountCents: 0,
        category: "Food",
        note: "",
        dateKey: "2026-12-29",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_bad_date")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        amountCents: 500,
        category: "Food",
        note: "",
        dateKey: "12-29-2026",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_future")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        amountCents: 500,
        category: "Food",
        note: "",
        dateKey: "2026-12-29",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  await assertSucceeds(txRef.delete());
});

test("Users cannot read, list, create, update, or delete another user's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      currencyCode: "USD",
      dailyBudgetCents: 5000,
      dailyEarnGoalCents: 20000,
      createdAt: created,
      updatedAt: created,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("transactions")
      .doc("bob_tx")
      .set({
        userId: BOB_UID,
        type: "EXPENSE",
        amountCents: 2200,
        category: "Bills",
        note: "Internet",
        dateKey: "2026-12-29",
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("transactions").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("transactions")
      .doc("bob_tx")
      .update({ note: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("transactions")
      .doc("bob_tx")
      .delete()
  );
});

test("Owner can manage UserPreferences and invalid currency or negative goals fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const prefRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      currencyCode: "USD",
      dailyBudgetCents: 7500,
      dailyEarnGoalCents: 25000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    prefRef.update({
      currencyCode: "EUR",
      dailyBudgetCents: 6000,
      dailyEarnGoalCents: 20000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    prefRef.update({
      currencyCode: "BTC",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    prefRef.update({
      dailyBudgetCents: -100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
