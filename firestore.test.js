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

test("Unauthenticated user cannot read or write articles or sources", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/articles`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/sources`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/runs`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/reports`).get());
});

test("Owner can create, list, bookmark-update, and delete valid Article", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const articleRef = db.collection(`users/${ALICE_UID}/articles`).doc("art_001");

  await assertSucceeds(
    articleRef.set({
      userId: ALICE_UID,
      url: "https://www.navalnews.com/example-frigate",
      normalizedUrl: "navalnews.com/example-frigate",
      titleFr: "Nouvelle frégate en Méditerranée occidentale",
      titleAr: "فرقاطة جديدة في غرب المتوسط",
      summaryFr: "Synthèse navale opérationnelle.",
      summaryAr: "ملخص بحري عملياتي.",
      sourceName: "Naval News",
      volume: "VOL_04",
      language: "EN",
      reliability: "A",
      verification: "VERIFIED",
      country: "Maroc",
      region: "Méditerranée",
      category: "Défense navale",
      briefingWindow: "12:00",
      breaking: false,
      bookmarked: false,
      publishedAtMs: Date.now() - 60000,
      latitude: 35.9,
      longitude: -5.5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(db.collection(`users/${ALICE_UID}/articles`).get());

  await assertSucceeds(
    articleRef.update({
      bookmarked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow/ghost field
  await assertFails(
    articleRef.update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    articleRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(articleRef.delete());
});

test("Cross-user read and write denied for articles and sources", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection(`users/${BOB_UID}/articles`).doc("bob_art").set({
      userId: BOB_UID,
      url: "https://gcaptain.com/report",
      normalizedUrl: "gcaptain.com/report",
      titleFr: "Rapport maritime",
      titleAr: "تقرير بحري",
      summaryFr: "Résumé",
      summaryAr: "ملخص",
      sourceName: "gCaptain",
      volume: "VOL_03",
      language: "EN",
      reliability: "B",
      verification: "PENDING",
      publishedAtMs: Date.now() - 10000,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/articles`).doc("bob_art").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/articles`).get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/articles`).doc("bob_art").update({
      bookmarked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage sources, runs, and reports with future timestamp rejected", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/sources`).doc("src_1").set({
      userId: ALICE_UID,
      name: "Naval News",
      url: "https://www.navalnews.com",
      rssUrl: "https://www.navalnews.com/feed/",
      platform: "WEB_RSS",
      volume: "VOL_04",
      country: "International",
      region: "Global",
      language: "EN",
      reliability: "A",
      priority: "P1",
      enabled: true,
      lastStatus: "OK",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection(`users/${ALICE_UID}/runs`).doc("run_bad").set({
      userId: ALICE_UID,
      windowLabel: "12:00",
      fetchedCount: 10,
      keptCount: 4,
      failedSources: 0,
      startedAtMs: Date.now(),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/reports`).doc("rep_1").set({
      userId: ALICE_UID,
      title: "POINT DE PRESSE DES ACTUALITÉS MARINES",
      windowLabel: "12:00",
      articleCount: 6,
      volumesIncluded: "VOL_00,VOL_01,VOL_02,VOL_03,VOL_04",
      fileName: "point_de_presse_marines.pdf",
      generatedAtMs: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );
});
