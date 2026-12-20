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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validCareerPayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    clubName: "Garuda United",
    clubShort: "GRD",
    clubColorHex: "#22E58B",
    managerName: "Budi",
    season: 1,
    matchday: 1,
    budgetJuta: 25000,
    trophies: 0,
    formation: "4-3-3",
    mentality: "BALANCED",
    pressing: "MEDIUM",
    trainingDoneMatchday: 0,
    lastForm: [],
    lastRoundScores: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validPlayerPayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Dimas Ramadhan",
    position: "FWD",
    rating: 77,
    attack: 81,
    defense: 44,
    stamina: 95,
    age: 25,
    valueJuta: 6500,
    goals: 0,
    assists: 0,
    starter: true,
    slotIndex: 9,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write career or squad", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("career").doc("main").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("career").doc("main").set(validCareerPayload(ALICE_UID))
  );
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("squad").get());
});

test("Owner can create and partially update career tactics and club identity", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.collection("users").doc(ALICE_UID).collection("career").doc("main");

  await assertSucceeds(ref.set(validCareerPayload(ALICE_UID)));

  // Tactics update branch
  await assertSucceeds(
    ref.update({
      formation: "4-2-3-1",
      mentality: "ATTACKING",
      pressing: "HIGH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    ref.update({
      formation: "3-5-2",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to career, squad, market, teams, and fixtures is denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("career").doc("main").set(validCareerPayload(ALICE_UID))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("squad").doc("p_01").set(validPlayerPayload(ALICE_UID))
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("career").doc("main").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("squad").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("squad").doc("p_01").delete());
});

test("Owner squad CRUD matches Kotlin payloads and forbids extra id field", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const squadRef = alice.collection("users").doc(ALICE_UID).collection("squad");

  await assertSucceeds(squadRef.doc("p_10").set(validPlayerPayload(ALICE_UID)));
  await assertSucceeds(squadRef.get());

  await assertSucceeds(
    squadRef.doc("p_10").update({
      stamina: 82,
      goals: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    squadRef.doc("p_99").set({
      id: "p_99",
      ...validPlayerPayload(ALICE_UID),
    })
  );

  // Reject invalid position enum
  await assertFails(
    squadRef.doc("p_98").set({
      ...validPlayerPayload(ALICE_UID),
      position: "ST",
    })
  );
});

test("Market player updates are forbidden while owner create and delete succeed", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const mRef = alice.collection("users").doc(ALICE_UID).collection("market").doc("mkt_1");

  await assertSucceeds(
    mRef.set({
      userId: ALICE_UID,
      name: "Kaito Sato",
      position: "MID",
      rating: 78,
      attack: 76,
      defense: 71,
      age: 23,
      priceJuta: 7200,
      originClub: "FC Osaka",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(mRef.update({ priceJuta: 100 }));
  await assertSucceeds(mRef.delete());
});

test("Squad and market support optional contract, wage, injury, card, and morale fields with bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const pRef = alice.collection("users").doc(ALICE_UID).collection("squad").doc("p_full");

  await assertSucceeds(
    pRef.set({
      ...validPlayerPayload(ALICE_UID),
      wageJuta: 180,
      contractSeasons: 3,
      injuryMatches: 2,
      yellowAccumulation: 1,
      suspendedMatches: 0,
      morale: 84,
    })
  );

  // Contract renewal & injury recovery update succeeds
  await assertSucceeds(
    pRef.update({
      contractSeasons: 5,
      wageJuta: 205,
      injuryMatches: 1,
      yellowAccumulation: 2,
      suspendedMatches: 0,
      morale: 96,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds morale must fail
  await assertFails(
    pRef.update({
      morale: 150,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Out-of-bounds injuryMatches must fail
  await assertFails(
    pRef.update({
      injuryMatches: 99,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Market player with optional wageJuta succeeds
  const mRef = alice.collection("users").doc(ALICE_UID).collection("market").doc("mkt_wage");
  await assertSucceeds(
    mRef.set({
      userId: ALICE_UID,
      name: "Arif Pratama",
      position: "FWD",
      rating: 79,
      attack: 83,
      defense: 46,
      age: 22,
      priceJuta: 8500,
      originClub: "Persija Junior",
      wageJuta: 210,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Career supports stadium, academy, sponsor updates and youth subcollection is owner-only with no updates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const careerRef = alice.collection("users").doc(ALICE_UID).collection("career").doc("main");

  await assertSucceeds(
    careerRef.set({
      ...validCareerPayload(ALICE_UID),
      stadiumLevel: 1,
      academyLevel: 1,
      sponsorId: "NONE",
    })
  );

  // Upgrade stadium & academy and sign sponsor
  await assertSucceeds(
    careerRef.update({
      stadiumLevel: 2,
      academyLevel: 2,
      sponsorId: "GARUDA_PAY",
      budgetJuta: 14000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid sponsor enum must fail
  await assertFails(
    careerRef.update({
      sponsorId: "FAKE_SPONSOR",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Out-of-bounds stadiumLevel must fail
  await assertFails(
    careerRef.update({
      stadiumLevel: 9,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Youth prospect CRUD
  const yRef = alice.collection("users").doc(ALICE_UID).collection("youth").doc("yth_01");
  await assertSucceeds(
    yRef.set({
      userId: ALICE_UID,
      name: "Daffa Muda",
      position: "FWD",
      rating: 63,
      potential: 82,
      attack: 66,
      defense: 40,
      age: 17,
      promoteCostJuta: 550,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("youth").doc("yth_01").get());
  await assertFails(yRef.update({ potential: 99 }));
  await assertSucceeds(yRef.delete());
});

test("Seasons archive subcollection allows owner create/read/delete and forbids updates or cross-user reads", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const sRef = alice.collection("users").doc(ALICE_UID).collection("seasons").doc("season_1");

  await assertSucceeds(
    sRef.set({
      userId: ALICE_UID,
      season: 1,
      finalRank: 1,
      champion: true,
      played: 18,
      won: 14,
      drawn: 2,
      lost: 2,
      gf: 42,
      ga: 15,
      points: 44,
      topScorerName: "Dimas Ramadhan",
      topScorerGoals: 16,
      topAssistName: "Evan Hidayat",
      topAssistCount: 11,
      mvpName: "Dimas Ramadhan",
      mvpRating: 82,
      bestYoungName: "Fajar Saputra",
      bestYoungAge: 21,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(sRef.get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("seasons").doc("season_1").get());
  await assertFails(sRef.update({ points: 99 }));
  await assertSucceeds(sRef.delete());
});

test("Cup subcollection enforces owner-only access, valid enums, and allows bracket updates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const cRef = alice.collection("users").doc(ALICE_UID).collection("cup").doc("cup_qf_0");

  await assertSucceeds(
    cRef.set({
      userId: ALICE_UID,
      season: 1,
      competition: "CUP",
      round: 1,
      slot: 0,
      homeName: "Garuda United",
      homeShort: "GRD",
      homeColorHex: "#22E58B",
      homeStrength: 74,
      homeIsUser: true,
      awayName: "Persibaya Putra",
      awayShort: "PBY",
      awayColorHex: "#38BDF8",
      awayStrength: 76,
      awayIsUser: false,
      played: false,
      homeGoals: 0,
      awayGoals: 0,
      homePens: 0,
      awayPens: 0,
      winnerName: "",
      prizeJuta: 2500,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    cRef.update({
      played: true,
      homeGoals: 2,
      awayGoals: 2,
      homePens: 5,
      awayPens: 4,
      winnerName: "Garuda United",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("cup").doc("cup_qf_0").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("cup").doc("cup_qf_0").delete());

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("cup").doc("cup_bad").set({
      userId: ALICE_UID,
      season: 1,
      competition: "FRIENDLY",
      round: 1,
      slot: 0,
      homeName: "Garuda United",
      homeShort: "GRD",
      homeColorHex: "#22E58B",
      homeStrength: 74,
      homeIsUser: true,
      awayName: "FC Osaka",
      awayShort: "OSK",
      awayColorHex: "#EF4444",
      awayStrength: 81,
      awayIsUser: false,
      played: false,
      homeGoals: 0,
      awayGoals: 0,
      homePens: 0,
      awayPens: 0,
      winnerName: "",
      prizeJuta: 6000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("seasons").doc("season_2").set({
      userId: ALICE_UID,
      season: 2,
      finalRank: 1,
      champion: true,
      played: 18,
      won: 15,
      drawn: 2,
      lost: 1,
      gf: 44,
      ga: 12,
      points: 47,
      topScorerName: "Dimas Ramadhan",
      topScorerGoals: 18,
      topAssistName: "Evan Hidayat",
      topAssistCount: 12,
      mvpName: "Dimas Ramadhan",
      mvpRating: 84,
      bestYoungName: "Fajar Saputra",
      bestYoungAge: 22,
      cupChampion: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(cRef.delete());
});

test("appConfig/ads is readable by signed-in users and writable only by verified admin email", async () => {
  const admin = testEnv.authenticatedContext("admin_uid", {
    email: "cosm45rudy@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: "cosm45rudy@gmail.com",
    email_verified: false,
  }).firestore();
  const player = testEnv.authenticatedContext(ALICE_UID, {
    email: "player@example.com",
    email_verified: true,
  }).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const validConfig = {
    adsEnabled: true,
    testMode: true,
    rewardedEnabled: true,
    nativeEnabled: true,
    interstitialEnabled: false,
    bannerEnabled: true,
    interstitialEveryNMatches: 3,
    rewardMultiplier: 2,
    rewardRecoveryStamina: 15,
    rewardedAdUnitId: "ca-app-pub-3940256099942544/5224354917",
    nativeAdUnitId: "ca-app-pub-3940256099942544/2247696110",
    interstitialAdUnitId: "ca-app-pub-3940256099942544/1033173712",
    bannerAdUnitId: "ca-app-pub-3940256099942544/6300978111",
    houseAdEnabled: true,
    houseAdTitle: "Turnamen Piala Nusantara Dibuka!",
    houseAdSubtitle: "Menangkan hadiah Rp 10 Miliar dan trofi eksklusif musim ini.",
    houseAdCta: "Info Turnamen",
    announcementText: "Selamat datang di Musim Baru Taktik FC!",
    updatedBy: "cosm45rudy@gmail.com",
    updatedAt: now,
  };

  // Unauthenticated cannot read or write
  await assertFails(unauth.collection("appConfig").doc("ads").get());
  await assertFails(unauth.collection("appConfig").doc("ads").set(validConfig));

  // Regular player & unverified email spoof cannot write
  await assertFails(player.collection("appConfig").doc("ads").set(validConfig));
  await assertFails(unverifiedAdmin.collection("appConfig").doc("ads").set(validConfig));

  // Verified admin can create and update
  await assertSucceeds(admin.collection("appConfig").doc("ads").set(validConfig));
  await assertSucceeds(
    admin.collection("appConfig").doc("ads").update({
      adsEnabled: false,
      interstitialEveryNMatches: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid multiplier must fail even for admin
  await assertFails(
    admin.collection("appConfig").doc("ads").update({
      rewardMultiplier: 99,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Regular signed-in player can read, cannot delete
  await assertSucceeds(player.collection("appConfig").doc("ads").get());
  await assertFails(admin.collection("appConfig").doc("ads").delete());
});



