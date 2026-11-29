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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validUserPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alice",
    preferredLanguage: "ar",
    themeMode: "dark",
    digestHourUtc: 8,
    instantPushEnabled: true,
    subscriptionTier: "free",
    radarLimit: 2,
    createdAt: now,
    updatedAt: now,
  };
}

function validRadarPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "MacBook Pro Deal",
    rawPrompt: "Alert me when MacBook Pro M4 drops under $1500",
    compiledQuery: "MacBook Pro M4 price drop under 1500",
    includeCriteria: "price under $1500, official store",
    excludeCriteria: "refurbished, accessories, cases",
    category: "deals",
    targetLanguage: "ar",
    cadenceHours: 24,
    priorityMode: "digest",
    active: true,
    matchCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any Blexyon data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("radars").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("alerts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("digests").get());
});

test("User profile: owner can create free profile and update preferences, but CANNOT escalate subscriptionTier or radarLimit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create valid free profile
  await assertSucceeds(userRef.set(validUserPayload(ALICE_UID)));

  // Reject creating profile directly as pro/max
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID),
      subscriptionTier: "max",
      radarLimit: 50,
    })
  );

  // Update allowed preference fields
  await assertSucceeds(
    userRef.update({
      preferredLanguage: "en",
      themeMode: "light",
      digestHourUtc: 14,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject updating subscriptionTier or radarLimit
  await assertFails(
    userRef.update({
      subscriptionTier: "pro",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    userRef.update({
      radarLimit: 15,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject ghost fields
  await assertFails(
    userRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's profile, radars, alerts, or digests", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("radars").doc("r_bob").set(validRadarPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("radars").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("radars").doc("r_bob").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("radars").doc("r_bob").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("alerts").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("digests").get());
});

test("Radars: owner can create, list, update allowed fields, and delete; rejects invalid @DocumentId id key, exaMonitorId spoofing, free-tier bypass, and matchCount spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const radarsCol = aliceDb.collection("users").doc(ALICE_UID).collection("radars");

  await assertSucceeds(radarsCol.doc("radar_1").set(validRadarPayload(ALICE_UID)));
  await assertSucceeds(radarsCol.get());

  // Partial update preserving createdAt and matchCount
  await assertSucceeds(
    radarsCol.doc("radar_1").update({
      active: false,
      title: "Updated Radar Title",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject free-tier user trying to set 1h cadence or instant priority directly
  await assertFails(
    radarsCol.doc("radar_1").update({
      cadenceHours: 1,
      updatedAt: new Date(Date.now() - 450),
    })
  );
  await assertFails(
    radarsCol.doc("radar_free_bypass").set({
      ...validRadarPayload(ALICE_UID),
      priorityMode: "instant",
    })
  );

  // Reject client injecting server-only exaMonitorId
  await assertFails(
    radarsCol.doc("radar_monitor_spoof").set({
      ...validRadarPayload(ALICE_UID),
      exaMonitorId: "mon_fake_123",
    })
  );

  // Reject tampering with matchCount
  await assertFails(
    radarsCol.doc("radar_1").update({
      matchCount: 99,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject tampering with createdAt
  await assertFails(
    radarsCol.doc("radar_1").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject injecting @DocumentId `id` field
  await assertFails(
    radarsCol.doc("radar_2").set({
      id: "radar_2",
      ...validRadarPayload(ALICE_UID),
    })
  );

  // Reject future timestamp
  await assertFails(
    radarsCol.doc("radar_3").set({
      ...validRadarPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(radarsCol.doc("radar_1").delete());
});

test("Alerts & Digests: client CANNOT create or forge content, can ONLY update read/saved or delete own alerts", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").set({
      userId: ALICE_UID,
      radarId: "radar_1",
      radarTitle: "MacBook Pro Deal",
      eventClusterId: "cluster_1",
      titleTranslated: "خصم MacBook Pro M4",
      summaryTranslated: "انخفض السعر إلى 1449 دولاراً.",
      whyItMatched: "السعر أقل من 1500 دولار من متجر رسمي.",
      extractedKeyValue: "$1,449",
      matchScore: 96,
      earlySignal: true,
      sourcesCount: 3,
      primaryUrl: "https://example.com/deal",
      read: false,
      saved: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("digests").doc("2026-11-25").set({
      userId: ALICE_UID,
      dateKey: "2026-11-25",
      headline: "نشرة اليوم الذكية",
      summaryBody: "تم التقاط 3 إشارات مهمة اليوم.",
      highlightsCount: 3,
      createdAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const alertsCol = aliceDb.collection("users").doc(ALICE_UID).collection("alerts");
  const digestsCol = aliceDb.collection("users").doc(ALICE_UID).collection("digests");

  // Read & list allowed for owner
  await assertSucceeds(alertsCol.get());
  await assertSucceeds(digestsCol.get());

  // Client CANNOT create fake alerts or digests
  await assertFails(
    alertsCol.doc("fake_alert").set({
      userId: ALICE_UID,
      radarId: "radar_1",
      radarTitle: "Fake",
      eventClusterId: "c1",
      titleTranslated: "Fake",
      summaryTranslated: "Fake",
      whyItMatched: "Fake",
      extractedKeyValue: "$1",
      matchScore: 100,
      earlySignal: true,
      sourcesCount: 1,
      primaryUrl: "https://example.com",
      read: false,
      saved: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    digestsCol.doc("fake_digest").set({
      userId: ALICE_UID,
      dateKey: "2026-11-25",
      headline: "Fake",
      summaryBody: "Fake",
      highlightsCount: 1,
      createdAt: now,
    })
  );

  // Client CAN update read & saved on alert
  await assertSucceeds(
    alertsCol.doc("alert_1").update({
      read: true,
      saved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Client CANNOT forge matchScore or summaryTranslated on alert
  await assertFails(
    alertsCol.doc("alert_1").update({
      matchScore: 100,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Client CANNOT update digest
  await assertFails(
    digestsCol.doc("2026-11-25").update({
      headline: "Tampered",
    })
  );

  // Owner CAN delete alert and digest
  await assertSucceeds(alertsCol.doc("alert_1").delete());
  await assertSucceeds(digestsCol.doc("2026-11-25").delete());
});
