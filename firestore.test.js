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

function sampleExpense(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    type: "EXPENSE",
    amount: 250000,
    title: "خرید میوه و سبزیجات",
    category: "FOOD",
    dateMillis: Date.now() - 10000,
    jalaliYear: 1405,
    jalaliMonth: 10,
    jalaliDay: 8,
    note: "از فروشگاه محله",
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write transactions or settings", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/transactions/tx_1`).set(sampleExpense())
  );
  await assertFails(unauth.doc(`users/${ALICE_UID}/settings/preferences`).get());
});

test("Owner can create, read, list, partially update, and delete valid transactions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.doc(`users/${ALICE_UID}/transactions/tx_1`);

  await assertSucceeds(ref.set(sampleExpense()));
  await assertSucceeds(ref.get());
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/transactions`).get());

  // Mirror Kotlin query ordered by dateMillis desc
  await assertSucceeds(
    alice
      .collection(`users/${ALICE_UID}/transactions`)
      .orderBy("dateMillis", "desc")
      .get()
  );

  // Valid partial update (createdAt preserved)
  await assertSucceeds(
    ref.update({
      title: "خرید سوپرمارکت",
      amount: 320000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid expense without optional note (Kotlin filterValues { it != null })
  const noNotePayload = sampleExpense();
  delete noNotePayload.note;
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/transactions/tx_2`).set(noNotePayload)
  );

  // Valid delete
  await assertSucceeds(ref.delete());
});

test("Cross-user access to transactions and settings is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .doc(`users/${BOB_UID}/transactions/tx_bob`)
      .set(sampleExpense());
    await ctx.firestore().doc(`users/${BOB_UID}/settings/preferences`).set({
      monthlyBudget: 15000000,
      currency: "تومان",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.doc(`users/${BOB_UID}/transactions/tx_bob`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/transactions`).get());
  await assertFails(
    alice
      .doc(`users/${BOB_UID}/transactions/tx_bob`)
      .update({ amount: 1, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(alice.doc(`users/${BOB_UID}/transactions/tx_bob`).delete());
  await assertFails(alice.doc(`users/${BOB_UID}/settings/preferences`).get());
});

test("Invalid payloads, shadow fields, @DocumentId id key, and immutable createdAt edits are rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/transactions/tx_extra`)
      .set(sampleExpense({ id: "tx_extra" }))
  );

  // Zero / negative amount rejected
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/transactions/tx_zero`)
      .set(sampleExpense({ amount: 0 }))
  );

  // Invalid category rejected
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/transactions/tx_cat`)
      .set(sampleExpense({ category: "CRYPTO" }))
  );

  // Invalid type rejected
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/transactions/tx_type`)
      .set(sampleExpense({ type: "TRANSFER" }))
  );

  // Tampered future timestamp rejected
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/transactions/tx_future`)
      .set(sampleExpense({ createdAt: new Date(Date.now() + 60000) }))
  );

  // Immutable createdAt mutation rejected
  const ref = alice.doc(`users/${ALICE_UID}/transactions/tx_imm`);
  await assertSucceeds(ref.set(sampleExpense()));
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Shadow ghost field rejected
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner can manage preferences settings with strict schema", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.doc(`users/${ALICE_UID}/settings/preferences`);
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    ref.set({
      monthlyBudget: 20000000,
      currency: "تومان",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ref.update({
      monthlyBudget: 25000000,
      currency: "ریال",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Wrong doc ID rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/settings/other`).set({
      monthlyBudget: 1000,
      currency: "تومان",
      createdAt: now,
      updatedAt: now,
    })
  );
});
