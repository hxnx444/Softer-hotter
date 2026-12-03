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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated access is denied across user profiles and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("journalEntries").doc("j1").set({
      date: "2026-12-02",
      entryType: "DAILY",
      content: "Private",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user access is strictly blocked for reads and writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hannah",
      initialized: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journalEntries").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("h1").set({
      title: "Hijack",
      category: "Health",
      frequency: "Daily",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quranProgress").get());
});

test("User profile, habits, salah, planner, journal, AI studio, AURA, and chapters succeed with valid Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // User Profile create + partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hannah",
      locationName: "Alexandria, Egypt",
      latitude: 31.2001,
      longitude: 29.9187,
      challengeStartDate: "2026-12-02",
      challengeEndDate: "2027-02-14",
      challengeDurationDays: 75,
      initialized: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      locationName: "Cairo, Egypt",
      updatedAt: updated,
    })
  );
  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Habits & HabitLogs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      title: "Drink 2L Water",
      description: "Hydration",
      category: "Health",
      frequency: "Daily",
      active: true,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("2026-12-02_habit_1").set({
      date: "2026-12-02",
      habitId: "habit_1",
      completed: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Salah Log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("salahLogs").doc("2026-12-02").set({
      date: "2026-12-02",
      fajr: true,
      dhuhr: true,
      asr: false,
      maghrib: false,
      isha: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Quran Progress create + update + invalid bounds rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quranProgress").doc("tracker").set({
      dailyPagesGoal: 4,
      pagesReadToday: 2,
      totalPagesRead: 25,
      currentSurah: "Al-Baqarah",
      currentAyah: 142,
      currentJuz: 2,
      lastReadDate: "2026-12-02",
      completedDaysCount: 5,
      notes: "Quiet morning tilawah",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quranProgress").doc("tracker").update({
      pagesReadToday: 4,
      totalPagesRead: 27,
      completedDaysCount: 6,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quranProgress").doc("quran_bad_goal").set({
      dailyPagesGoal: 0,
      pagesReadToday: 1,
      totalPagesRead: 1,
      currentSurah: "Al-Fatihah",
      currentAyah: 1,
      currentJuz: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quranProgress").doc("quran_bad_ayah").set({
      dailyPagesGoal: 4,
      pagesReadToday: 1,
      totalPagesRead: 1,
      currentSurah: "Al-Fatihah",
      currentAyah: 0,
      currentJuz: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Planner Task
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plannerTasks").doc("task_1").set({
      weekStartDate: "2026-11-30",
      dayIndex: 2,
      title: "Finish Python linear algebra module",
      completed: false,
      priority: true,
      source: "manual",
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Journal Entry
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journalEntries").doc("j_1").set({
      date: "2026-12-02",
      entryType: "DAILY",
      title: "Day 1 of Foundation Era",
      content: "Calm start today.",
      mood: "Calm",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Money & AURA validation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moneyTransactions").doc("tx_1").set({
      kind: "SAVING",
      amount: 500,
      currency: "EGP",
      category: "Emergency Fund",
      date: "2026-12-02",
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("auraItems").doc("aura_1").set({
      section: "PRODUCT",
      validationStage: "EXPERIMENT",
      title: "Notion Arabic Digital Planner",
      details: "Testing demand with zero upfront investment.",
      requiresApproval: true,
      approvedByHuman: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp & oversized title
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_bad").set({
      title: "Future tamper",
      category: "Health",
      frequency: "Daily",
      active: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quickCaptures").doc("qc_bad").set({
      content: "Test",
      captureType: "Idea",
      status: "INVALID_STATUS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mimi Settings, Memories, Threads & CheckIn dailyIntention
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mimiSettings").doc("preferences").set({
      allowHabits: true,
      allowWorkouts: true,
      allowSelfCare: true,
      allowSalah: true,
      allowPlanner: true,
      allowStudy: true,
      allowChallenge: true,
      allowJournal: false,
      allowGoals: true,
      dailyFeaturesEnabled: true,
      morningCheckInEnabled: true,
      eveningReflectionEnabled: true,
      weeklySummaryEnabled: true,
      gentleRemindersEnabled: false,
      morningReminderHour: 8,
      morningReminderMinute: 30,
      eveningReminderHour: 21,
      eveningReminderMinute: 0,
      preferredResponseLength: "CONCISE",
      activeMode: "BESTIE",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mimiMemories").doc("mem_1").set({
      category: "GOAL",
      content: "Finish AI engineering foundations without burning out",
      source: "USER",
      approved: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mimiThreads").doc("thread_1").set({
      title: "Morning Reset",
      mode: "BESTIE",
      preview: "Let's take today gently.",
      messagesJson: "[]",
      messageCount: 1,
      lastMessageAtMs: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mimiCheckIns").doc("2026-12-02").set({
      date: "2026-12-02",
      mood: "Calm",
      energy: "Medium",
      preferredDayType: "Balanced",
      dailyIntention: "Protect peace and finish 1h Python.",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject invalid mode or empty memory content
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mimiThreads").doc("thread_bad").set({
      title: "Bad Mode",
      mode: "UNKNOWN_MODE",
      messagesJson: "[]",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mimiMemories").doc("mem_bad").set({
      category: "GOAL",
      content: "",
      source: "USER",
      approved: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});
