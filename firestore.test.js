const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserStats(uid, ts) {
  return {
    userId: uid,
    displayName: "Ayşe Yılmaz",
    totalXp: 120,
    totalQuizzes: 2,
    totalAnswered: 10,
    totalCorrect: 8,
    streakDays: 3,
    lastActiveDate: "2026-12-29",
    categoryCorrect: { history: 4, science: 4 },
    categoryAnswered: { history: 5, science: 5 },
    wrongQuestionIds: ["q_history_3", "q_science_5"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validQuizResult(ts) {
  return {
    categoryId: "history",
    difficulty: "medium",
    mode: "standard",
    score: 80,
    correctCount: 4,
    totalQuestions: 5,
    xpEarned: 60,
    createdAt: ts,
  };
}

function validBookmark(ts) {
  return {
    kind: "fact",
    sourceId: "fact_history_1",
    title: "Göbeklitepe'nin Yaşı",
    summary: "Şanlıurfa'daki Göbeklitepe yaklaşık 12.000 yıl öncesine tarihlenir.",
    categoryId: "history",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserStats(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("quiz_results").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
});

test("Owner can create and partially update UserStats while rejecting invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserStats(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt and userId, including monetization fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 200,
      totalQuizzes: 3,
      totalAnswered: 15,
      totalCorrect: 12,
      coins: 150,
      proUnlocked: true,
      adsWatched: 2,
      updatedAt: updated,
    })
  );

  // Reject negative coin balance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: -10,
      updatedAt: updated,
    })
  );

  // Reject non-boolean proUnlocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      proUnlocked: "yes",
      updatedAt: updated,
    })
  );

  // Reject listing top-level users collection
  await assertFails(aliceDb.collection("users").get());

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject totalCorrect > totalAnswered
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalCorrect: 999,
      updatedAt: updated,
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks reading or mutating another user's docs", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validUserStats(BOB_UID, ts));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("bookmarks")
      .doc("fact_history_1")
      .set(validBookmark(ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hack", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").get()
  );
});

test("Quiz results enforce schema, immutability, and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 1000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("quiz_results");

  await assertSucceeds(col.doc("res_1").set(validQuizResult(ts)));
  await assertSucceeds(col.orderBy("createdAt", "desc").limit(20).get());

  // Reject @DocumentId `id` field inside payload
  await assertFails(col.doc("res_2").set({ ...validQuizResult(ts), id: "res_2" }));

  // Reject update on quiz results (immutable audit log)
  await assertFails(col.doc("res_1").update({ score: 100 }));

  // Reject impossible score / correctCount
  await assertFails(col.doc("res_3").set({ ...validQuizResult(ts), score: 120 }));
  await assertFails(col.doc("res_4").set({ ...validQuizResult(ts), correctCount: 9 }));
});

test("Bookmarks support create, list, partial update, and delete with strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks");

  // Empty list query succeeds
  await assertSucceeds(col.get());

  await assertSucceeds(col.doc("fact_history_1").set(validBookmark(created)));
  await assertSucceeds(
    col.doc("fact_history_1").update({
      title: "Göbeklitepe (Güncellendi)",
      summary: "İnsanlık tarihinin bilinen en eski anıtsal tapınak kompleksi.",
      categoryId: "history",
      updatedAt: updated,
    })
  );

  // Reject mutating kind or sourceId
  await assertFails(
    col.doc("fact_history_1").update({
      kind: "custom",
      updatedAt: updated,
    })
  );

  // Reject invalid category
  await assertFails(
    col.doc("bad_cat").set({ ...validBookmark(created), categoryId: "mixed" })
  );

  await assertSucceeds(col.doc("fact_history_1").delete());
});
