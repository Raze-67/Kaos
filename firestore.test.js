const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kaos_1";
const BOB_UID = "bob_kaos_2";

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

test("Unauthenticated user cannot read or write players, rooms, or announcements", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("players").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rooms").where("status", "==", "waiting").get());
  await assertFails(unauthDb.collection("announcements").where("type", "==", "neves_skin").get());
  await assertFails(
    unauthDb.collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "سالم",
      selectedCharacterId: "inventor",
      nevesSkinUnlocked: false,
      goldenCharacters: [],
      totalWins: 0,
      totalCorrectAnswers: 0,
      totalMatches: 0,
      totalEliminations: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Player profile: owner CRUD succeeds, cross-user access and invalid fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "فارس الهلال",
      selectedCharacterId: "falcon",
      nevesSkinUnlocked: false,
      goldenCharacters: [],
      totalWins: 0,
      totalCorrectAnswers: 0,
      totalMatches: 0,
      totalEliminations: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update on mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      totalWins: 2,
      nevesSkinUnlocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field fails
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write fail
  await assertFails(bobDb.collection("players").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("players").doc(ALICE_UID).update({
      totalWins: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rooms: host creates and configures, player joins, filtered queries succeed, unfiltered fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("KAOS-4829").set({
      roomCode: "KAOS-4829",
      hostId: ALICE_UID,
      hostName: "عبدالله",
      status: "waiting",
      subjects: ["التوحيد", "الرياضيات"],
      term: "الترم الأول",
      maxPlayers: 8,
      memberUids: [ALICE_UID],
      memberProfiles: [`${ALICE_UID}|عبدالله|falcon|false`],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered queries match allow list
  await assertSucceeds(bobDb.collection("rooms").where("status", "==", "waiting").get());
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());

  // Unfiltered list query fails
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("KAOS-4829").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberProfiles: [
        `${ALICE_UID}|عبدالله|falcon|false`,
        `${BOB_UID}|سعد|inventor|false`,
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-host Bob cannot change subjects or start match
  await assertFails(
    bobDb.collection("rooms").doc("KAOS-4829").update({
      status: "playing",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Host Alice starts match
  await assertSucceeds(
    aliceDb.collection("rooms").doc("KAOS-4829").update({
      status: "playing",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Member finishes match with winnerName
  await assertSucceeds(
    bobDb.collection("rooms").doc("KAOS-4829").update({
      status: "finished",
      winnerName: "سعد",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock prevents updates after finished
  await assertFails(
    aliceDb.collection("rooms").doc("KAOS-4829").update({
      status: "waiting",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Announcements: authenticated create & filtered read succeed; update/delete fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("announcements").doc("ann_1").set({
      userId: ALICE_UID,
      playerName: "فارس الهلال",
      message: "اللاعب فارس الهلال حصل على سكن نيفيز الذهبي!",
      type: "neves_skin",
      createdAt: past,
    })
  );

  await assertSucceeds(bobDb.collection("announcements").where("type", "==", "neves_skin").get());
  await assertFails(bobDb.collection("announcements").get());
  await assertFails(aliceDb.collection("announcements").doc("ann_1").delete());
});
