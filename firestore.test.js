const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_enwan_1";
const BOB_UID = "bob_enwan_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt) {
  return {
    userId: uid,
    displayName: "Alex Volt",
    email: "alex@enwan.app",
    biologicalSex: "MASCULINO",
    ageYears: 26,
    heightCm: 175,
    currentWeightKg: 72.5,
    bmiValue: 23.7,
    goal: "GANAR_MASA",
    experienceLevel: "INTERMEDIO",
    environment: "CASA",
    homeEquipment: ["PESO_CORPORAL", "MANCUERNAS"],
    gymRadiusMeters: 80,
    sessionDurationMinutes: 45,
    weeklyTargetDays: 4,
    coachPersonality: "EQUILIBRADO",
    coachExigencyLevel: 5,
    healthDisclaimerAccepted: true,
    healthDisclaimerAcceptedAtMillis: Date.now() - 5000,
    voltPoints: 100,
    nutritionInterestOptIn: true,
    onboardingCompleted: true,
    createdAt,
    updatedAt: createdAt,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write EnWan collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, new Date(Date.now() - 1000)))
  );
});

test("Owner can create and partially update profile, coach settings, gym coords, streak, workout summary, weight log, and nutrition interest", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      environment: "GIMNASIO",
      gymLatitude: 19.4326,
      gymLongitude: -99.1332,
      coachPersonality: "MODO_SARGENTO",
      coachExigencyLevel: 9,
      sessionDurationMinutes: 60,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / invalid coachPersonality / immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coachExigencyLevel: 15,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("streak_state").doc("current").set({
      userId: ALICE_UID,
      currentStreakDays: 1,
      longestStreakDays: 1,
      shieldsAvailable: 1,
      lastWorkoutEpochDay: 20400,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workout_summaries").doc("sess_1").set({
      userId: ALICE_UID,
      routineTitle: "Fuerza Explosiva",
      durationMinutes: 38,
      totalVolumeKg: 1480.0,
      completedSets: 4,
      voltPointsEarned: 113,
      completedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weight_logs").doc("w_1").set({
      userId: ALICE_UID,
      weightKg: 72.5,
      note: "En ayunas",
      recordedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nutrition_interest").doc("status").set({
      userId: ALICE_UID,
      interested: true,
      focusArea: "GANAR_MASA",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workout_summaries").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("weight_logs").get());
});

test("Cross-user access and invalid bounds are strictly denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
  });

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workout_summaries").get());
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      ...validProfilePayload(BOB_UID, created),
    })
  );
});
