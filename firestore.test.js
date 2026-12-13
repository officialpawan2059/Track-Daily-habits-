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

test("Unauthenticated user cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("habits")
      .doc("h1")
      .set({
        userId: ALICE_UID,
        title: "Workout",
        habitType: "GOOD",
        unit: "sessions",
        dailyTarget: 1,
        category: "Fitness",
        active: true,
        sortOrder: 0,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("User settings: owner create, partial update, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      resetHour: 1,
      language: "HI",
      starterSeeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      resetHour: 0,
      language: "HINGLISH",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid resetHour (>4)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      resetHour: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      resetHour: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Habits: Kotlin create, update, list, delete, and @DocumentId id rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const habitsCol = aliceDb.collection("users").doc(ALICE_UID).collection("habits");

  await assertSucceeds(
    habitsCol.doc("habit_drink").set({
      userId: ALICE_UID,
      title: "Drinking",
      habitType: "BAD",
      unit: "drinks",
      dailyTarget: 0,
      category: "Lifestyle",
      active: true,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(habitsCol.get());

  // Partial update preserving createdAt
  await assertSucceeds(
    habitsCol.doc("habit_drink").update({
      dailyTarget: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    habitsCol.doc("habit_drink").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' key inside payload
  await assertFails(
    habitsCol.doc("habit_extra").set({
      id: "habit_extra",
      userId: ALICE_UID,
      title: "Workout",
      habitType: "GOOD",
      unit: "sessions",
      dailyTarget: 1,
      category: "Fitness",
      active: true,
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation on subcollection
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_drink").delete()
  );
});

test("HabitLogs: create, increment update, date/count validation, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const logsCol = aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs");

  await assertSucceeds(
    logsCol.doc("2026-12-12_habit_drink").set({
      userId: ALICE_UID,
      habitId: "habit_drink",
      logicalDate: "2026-12-12",
      count: 90,
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update adding 180ml -> 270ml, then another 360ml -> 630ml
  await assertSucceeds(
    logsCol.doc("2026-12-12_habit_drink").update({
      count: 270,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    logsCol.doc("2026-12-12_habit_drink").update({
      count: 630,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // List query filtered by logicalDate >= weekStart
  await assertSucceeds(
    logsCol.where("logicalDate", ">=", "2026-12-01").get()
  );

  // Reject negative count or count > 10000
  await assertFails(
    logsCol.doc("2026-12-12_habit_drink").update({
      count: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    logsCol.doc("2026-12-12_habit_drink").update({
      count: 10001,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable logicalDate mutation
  await assertFails(
    logsCol.doc("2026-12-12_habit_drink").update({
      logicalDate: "2026-12-13",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    logsCol.doc("2026-12-12_habit_bad_ts").set({
      userId: ALICE_UID,
      habitId: "habit_drink",
      logicalDate: "2026-12-12",
      count: 1,
      note: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user list fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habitLogs").get()
  );
});

test("WeeklyReviews: create, update, and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const reviewsCol = aliceDb.collection("users").doc(ALICE_UID).collection("weeklyReviews");
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    reviewsCol.doc("2026-12-07").set({
      userId: ALICE_UID,
      weekStart: "2026-12-07",
      weekEnd: "2026-12-13",
      status: "GREEN",
      headline: "Strong momentum this week!",
      summaryText: "You hit your workout target 5 days and kept drinking low.",
      highlights: ["5 workouts completed", "Drinks down by 2 vs last week"],
      actionTip: "Keep your morning water routine going.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(reviewsCol.get());

  await assertSucceeds(
    reviewsCol.doc("2026-12-07").update({
      status: "RED",
      headline: "Drinks spiked on the weekend",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    reviewsCol.doc("2026-12-07").update({
      status: "YELLOW",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
