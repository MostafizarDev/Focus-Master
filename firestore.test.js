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

const validTask = (uid, ts) => ({
  userId: uid,
  localId: 1,
  title: "2 Style Nest Pattern",
  description: "Office grading",
  category: "OFFICE_WORK",
  priority: "HIGH",
  status: "PENDING",
  mandatory: true,
  deadlineMillis: 1765600000000,
  estimatedMinutes: 120,
  recurrence: "NONE",
  requireManualConfirm: true,
  reminderIntervalMinutes: 30,
  createdAt: ts,
  updatedAt: ts,
});

test("Unauthenticated and unverified-email users are denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const unverifiedDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: false })
    .firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set(validTask(ALICE_UID, ts)));
  await assertFails(unverifiedDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(unverifiedDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set(validTask(ALICE_UID, ts)));
});

test("Owner CRUD works for tasks with optional fields; invalid enum, ghost field, cross-user, and createdAt mutation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set(validTask(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).get());

  // Cross-user read & write & delete denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").delete());

  // Invalid category rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_bad").set({
      ...validTask(ALICE_UID, created),
      category: "HACKED_CAT",
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid update & delete allowed
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      status: "COMPLETED",
      completedAtMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").delete());
});

test("Owner CRUD works for subtasks, daily_logs, schedule_blocks, focus_sessions, blocked_apps, and settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  // Subtask
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/subtasks`).doc("sub_1").set({
      userId: ALICE_UID,
      localId: 1,
      taskId: 1,
      title: "Adanola",
      isDone: false,
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/subtasks`).doc("sub_1").get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/subtasks`).doc("sub_1").delete());

  // Daily log
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/daily_logs`).doc("2026-12-16").set({
      userId: ALICE_UID,
      dateKey: "2026-12-16",
      completedToday: "Finished API integration",
      failedToComplete: "None",
      socialMediaWastedMinutes: 5,
      focusedWorkMinutes: 120,
      improveTomorrow: "Start earlier at 8 AM",
      focusScoreSnapshot: 88,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Schedule block
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/schedule_blocks`).doc("block_1").set({
      userId: ALICE_UID,
      localId: 1,
      startHour: 8,
      startMinute: 0,
      endHour: 17,
      endMinute: 0,
      title: "Office Hours",
      description: "Main work",
      blockType: "WORK",
      isCommitted: true,
      sortOrder: 1,
      alarmEnabled: true,
      completedDateKey: "",
      specificDateKey: "",
      daysOfWeekMask: 127,
      voiceEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/schedule_blocks`).doc("block_bad").set({
      userId: ALICE_UID,
      localId: 2,
      startHour: 25,
      startMinute: 0,
      endHour: 17,
      endMinute: 0,
      title: "Invalid",
      description: "",
      blockType: "WORK",
      isCommitted: true,
      sortOrder: 1,
      alarmEnabled: true,
      completedDateKey: "",
      specificDateKey: "",
      daysOfWeekMask: 127,
      voiceEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Focus session
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/focus_sessions`).doc("session_1").set({
      userId: ALICE_UID,
      localId: 1,
      taskId: 1,
      taskTitle: "Deep Work",
      plannedMinutes: 45,
      actualFocusedSeconds: 2700,
      breakMinutes: 5,
      startedAtMillis: Date.now() - 3600000,
      endedAtMillis: Date.now() - 900000,
      completed: true,
      interrupted: false,
      rewardGranted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Blocked app (sanitized docId without dots)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/blocked_apps`).doc("app_com_google_android_youtube_1a2b").set({
      userId: ALICE_UID,
      packageName: "com.google.android.youtube",
      appLabel: "YouTube",
      categoryLabel: "Video",
      isBlocked: true,
      qualifiesForRewardUnlock: true,
      dailyLimitMinutes: 15,
      blockCount: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Dotted docId rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/blocked_apps`).doc("com.google.android.youtube").get()
  );

  // Settings: only preferences docId allowed
  const settingsPayload = {
    userId: ALICE_UID,
    disciplineMode: "STRICT",
    uiLanguage: "ENGLISH",
    appThemeStyle: "MIDNIGHT_COMMANDER",
    coachLanguage: "BENGALI",
    ttsLanguage: "BENGALI",
    blockingLevel: "MAXIMUM_SUPPORTED",
    proofSystemMode: "MIXED",
    ttsEnabled: true,
    ttsSpeechRate: 1.0,
    ttsVolume: 0.9,
    ttsGenderPreference: "AUTO",
    quietHoursEnabled: true,
    quietHoursStartHour: 23,
    quietHoursEndHour: 6,
    repeatReminderIntervalMinutes: 15,
    dailyFocusGoalMinutes: 180,
    blockingScheduleEnabled: true,
    blockingStartHour: 7,
    blockingEndHour: 23,
    allowEssentialCommunicationApps: true,
    autoMorningBriefingEnabled: true,
    autoSpeakCoachReplies: true,
    offlineCoachOnly: false,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/settings`).doc("preferences").set(settingsPayload));
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("preferences").update({
      disciplineMode: "IRONCLAD",
      dailySocialLimitMinutes: 30,
      ironcladAntiTamperSettings: true,
      ironcladUntilMandatoryDone: true,
      googleDriveAutoBackup: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("preferences").update({
      dailySocialLimitMinutes: 2000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("preferences").update({
      partnerPinHash: "should_never_sync",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/settings`).doc("other").set(settingsPayload));
  await assertFails(bobDb.collection(`users/${ALICE_UID}/settings`).doc("preferences").get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/settings`).doc("preferences").delete());
});
