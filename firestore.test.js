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
const TODAY = "2026-12-20";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users cannot read or write any Level Up collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      date: TODAY,
      title: "Sneak",
      category: "Career",
      xp: 20,
      done: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update user profile; cross-user and tampered payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalXp: 0,
      lastActiveDate: TODAY,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 30,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative XP forbidden
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field forbidden
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp forbidden
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 50,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access forbidden
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totalXp: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage daily missions with schema and immutability enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      date: TODAY,
      title: "Complete important work task",
      category: "Career",
      xp: 30,
      done: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching repository query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").where("date", "==", TODAY).get()
  );

  // Partial toggle/edit succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      done: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable date change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      date: "2026-12-21",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad").set({
      date: TODAY,
      title: "Bad category",
      category: "UnknownArea",
      xp: 20,
      done: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId `id` inside payload body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_id").set({
      id: "task_id",
      date: TODAY,
      title: "Has id field",
      category: "Career",
      xp: 20,
      done: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());
});

test("Owner can manage habits, history, and journals; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Habit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      name: "Exercise",
      category: "Fitness",
      lastCompletedDate: "",
      streakCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      lastCompletedDate: TODAY,
      streakCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // History
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc(TODAY).set({
      date: TODAY,
      score: 75,
      completed: 3,
      total: 4,
      xpEarned: 90,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject completed > total
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("2026-12-19").set({
      date: "2026-12-19",
      score: 100,
      completed: 5,
      total: 4,
      xpEarned: 90,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Journal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journals").doc(TODAY).set({
      date: TODAY,
      achieved: "Shipped the dashboard!",
      improve: "Sleep earlier",
      tomorrow: "Focus on deep work",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject mismatched dateId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("journals").doc("2026-12-18").set({
      date: TODAY,
      achieved: "Mismatch",
      improve: "",
      tomorrow: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});
