const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_alice_123";
const STUDENT_B = "student_bob_456";
const ADMIN_UID = "admin_owner_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Amina Khan",
    email: "amina@school.edu",
    language: "EN",
    country: "Pakistan",
    educationBoard: "Federal Board (FBISE)",
    classGrade: 10,
    academicGroup: "Science",
    themeMode: "SYSTEM",
    voiceSpeed: 1.0,
    learningPoints: 120,
    streakDays: 4,
    totalQuestionsAsked: 10,
    totalMathSolved: 5,
    totalNotesCreated: 3,
    totalTestsTaken: 2,
    totalStudyMinutes: 90,
    lastActiveDate: "2026-12-24",
    parentPinEnabled: false,
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated users cannot read or write student data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_A).get());
  await assertFails(
    db.collection("users").doc(STUDENT_A).set(validProfile(STUDENT_A))
  );
  await assertFails(db.collection("platformConfig").doc("global").get());
});

test("Student can create, read, and update own profile but not unsupported Hindi language", async () => {
  const db = testEnv.authenticatedContext(STUDENT_A).firestore();
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).set(validProfile(STUDENT_A))
  );
  await assertSucceeds(db.collection("users").doc(STUDENT_A).get());
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).update({
      language: "UR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).update({
      language: "AR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Hindi must be rejected
  await assertFails(
    db.collection("users").doc(STUDENT_A).update({
      language: "HI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Future timestamp must be rejected
  await assertFails(
    db.collection("users").doc(STUDENT_A).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks reading/writing another student's profile & subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(STUDENT_B)
      .set(validProfile(STUDENT_B));
  });

  const aliceDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  await assertFails(aliceDb.collection("users").doc(STUDENT_B).get());
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_B).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_B).collection("notes").get()
  );
});

test("Student can manage own notes, conversations, study tasks, and immutable test results", async () => {
  const db = testEnv.authenticatedContext(STUDENT_A).firestore();
  const past = new Date(Date.now() - 5000);

  // Notes (no @DocumentId `id` field)
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).collection("notes").doc("note_1").set({
      userId: STUDENT_A,
      title: "Quadratic Formula Summary",
      category: "Math",
      subject: "Mathematics",
      language: "EN",
      classGrade: 10,
      content: "Formula: x = (-b +/- sqrt(b^2 - 4ac)) / 2a",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    db.collection("users").doc(STUDENT_A).collection("notes").doc("note_bad").set({
      id: "note_bad",
      userId: STUDENT_A,
      title: "Has forbidden id field",
      category: "Math",
      subject: "Mathematics",
      language: "EN",
      classGrade: 10,
      content: "Test",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).collection("notes").get()
  );

  // Conversations
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).collection("conversations").doc("conv_1").set({
      userId: STUDENT_A,
      title: "Newton Second Law",
      subject: "Physics",
      language: "EN",
      mode: "TEACHER",
      prompt: "Explain F=ma with example",
      response: "Force equals mass times acceleration...",
      hasAttachment: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Study Tasks
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).collection("studyTasks").doc("task_1").set({
      userId: STUDENT_A,
      title: "Revise Chapter 3 Algebra",
      subject: "Mathematics",
      dayLabel: "Today",
      timeLabel: "5:00 PM",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).collection("studyTasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Test Results (immutable after creation)
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A).collection("testResults").doc("res_1").set({
      userId: STUDENT_A,
      subject: "Mathematics",
      topic: "Algebra",
      board: "Federal Board (FBISE)",
      classGrade: 10,
      language: "EN",
      difficulty: "Medium",
      totalMarks: 5,
      obtainedMarks: 4,
      percentage: 80.0,
      correctCount: 4,
      incorrectCount: 1,
      timeTakenSeconds: 185,
      weakTopics: ["Factorization"],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    db.collection("users").doc(STUDENT_A).collection("testResults").doc("res_1").update({
      obtainedMarks: 5,
      percentage: 100.0,
    })
  );
});

test("Platform config writable only by verified admin, readable by students", async () => {
  const past = new Date(Date.now() - 2000);
  const studentDb = testEnv.authenticatedContext(STUDENT_A, {
    email: "student@school.edu",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "sameerhijazi0315@gmail.com",
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sameerhijazi0315@gmail.com",
    email_verified: true,
  }).firestore();

  const cfg = {
    announcement: "Board exam revision week starts Monday!",
    schoolOnlyModeEnabled: true,
    freeDailyQuestionLimit: 25,
    premiumPriceLabel: "PKR 499 / month",
    supportedBoardsSummary: "Sindh, Karachi BSEK, Punjab, Federal, KPK, Balochistan, O/A-Level",
    updatedBy: ADMIN_UID,
    updatedAt: past,
  };

  await assertFails(studentDb.collection("platformConfig").doc("global").set(cfg));
  await assertFails(spoofedAdminDb.collection("platformConfig").doc("global").set({ ...cfg, updatedBy: "spoof_1" }));
  await assertSucceeds(verifiedAdminDb.collection("platformConfig").doc("global").set(cfg));
  await assertSucceeds(studentDb.collection("platformConfig").doc("global").get());
  await assertFails(studentDb.collection("platformConfig").get());
});
