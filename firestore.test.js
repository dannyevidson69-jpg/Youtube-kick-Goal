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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  await assertFails(unauthDb.collection("streams").where("liveActive", "==", true).get());
  await assertFails(unauthDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles are strictly owner-only and reject shadow fields / future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Striker",
      username: "alice_striker",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Live football creator",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "hijacked", updatedAt: pastDate(500) }));

  // Shadow field denied (privilege escalation)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // @DocumentId `id` field denied on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      username: "bob",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      username: "bob",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Streams support filtered discovery, owner edits, and atomic like toggles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("streams").doc("stream_1").set({
      ownerId: ALICE_UID,
      hostName: "Alice Striker",
      title: "Champions Watchalong",
      category: "Football",
      streamUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
      viewerCount: 120,
      likesCount: 0,
      liveActive: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered discovery succeeds; unfiltered list denied
  await assertSucceeds(bobDb.collection("streams").where("liveActive", "==", true).get());
  await assertFails(bobDb.collection("streams").get());

  // Non-owner cannot change title
  await assertFails(
    bobDb.collection("streams").doc("stream_1").update({
      title: "Tampered",
      updatedAt: pastDate(1000),
    })
  );

  // Atomic like increment paired with creating /likes/{uid}_{streamId}
  const likeId = `${BOB_UID}_stream_1`;
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("likes").doc(likeId), {
    userId: BOB_UID,
    targetId: "stream_1",
    targetType: "stream",
    createdAt: pastDate(1000),
  });
  likeBatch.update(bobDb.collection("streams").doc("stream_1"), {
    likesCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Direct spoofed likesCount increment without /likes doc fails
  await assertFails(
    aliceDb.collection("streams").doc("stream_1").update({
      likesCount: 99,
      updatedAt: pastDate(500),
    })
  );

  // Filtered likes query succeeds; cross-user read fails
  await assertSucceeds(bobDb.collection("likes").where("userId", "==", BOB_UID).get());
  await assertFails(aliceDb.collection("likes").doc(likeId).get());

  // Atomic unlike decrement paired with deleting /likes/{uid}_{streamId}
  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(bobDb.collection("likes").doc(likeId));
  unlikeBatch.update(bobDb.collection("streams").doc("stream_1"), {
    likesCount: 0,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(unlikeBatch.commit());
});

test("Stream live chat messages validate parent stream, author UID, and immutability", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("streams").doc("stream_chat").set({
      ownerId: ALICE_UID,
      hostName: "Alice",
      title: "Live Q&A",
      category: "Live",
      streamUrl: "https://example.com/live.mp4",
      viewerCount: 5,
      likesCount: 0,
      liveActive: true,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid message
  await assertSucceeds(
    bobDb.collection("streams").doc("stream_chat").collection("messages").doc("msg_1").set({
      streamId: "stream_chat",
      userId: BOB_UID,
      senderName: "Bob",
      text: "Great stream!",
      createdAt: pastDate(1000),
    })
  );

  // Filtered list matches Kotlin query
  await assertSucceeds(
    aliceDb.collection("streams").doc("stream_chat").collection("messages").where("streamId", "==", "stream_chat").get()
  );

  // Spoofed author rejected
  await assertFails(
    bobDb.collection("streams").doc("stream_chat").collection("messages").doc("msg_2").set({
      streamId: "stream_chat",
      userId: ALICE_UID,
      senderName: "Fake Alice",
      text: "Spoofed!",
      createdAt: pastDate(1000),
    })
  );

  // Updates forbidden (immutable chat)
  await assertFails(
    bobDb.collection("streams").doc("stream_chat").collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );
});

test("Violation reports enforce Contributor Covenant schema, reporter isolation, and admin-only status transitions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ enabled: true });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const created = pastDate(5000);

  // Valid report filed by Alice
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "stream",
      targetId: "stream_1",
      targetTitle: "Hostile Watchalong",
      category: "harassment",
      description: "Repeated insults directed at viewers during live chat.",
      suggestedRung: 2,
      status: "submitted",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice can list her own reports; Bob cannot read Alice's report
  await assertSucceeds(aliceDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").get());

  // Reporter cannot self-resolve report
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "resolved",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot create report with pre-resolved status or short description
  await assertFails(
    aliceDb.collection("reports").doc("rep_2").set({
      reporterId: ALICE_UID,
      targetType: "video",
      targetId: "vid_1",
      targetTitle: "Bad video",
      category: "harassment",
      description: "too short",
      suggestedRung: 1,
      status: "resolved",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin can update status and moderatorNote
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "under_review",
      moderatorNote: "Investigating live chat transcript.",
      assignedRung: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Admin resolves report (terminal status locks further updates)
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "resolved",
      moderatorNote: "Private warning issued.",
      assignedRung: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    adminDb.collection("reports").doc("rep_1").update({
      status: "under_review",
      updatedAt: pastDate(200),
    })
  );
});

test("Enforcement ladder records are readable only by subject user or admin and writable only by admin", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ enabled: true });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const created = pastDate(5000);

  // Non-admin cannot create enforcement record
  await assertFails(
    aliceDb.collection("enforcement_records").doc("enf_1").set({
      userId: ALICE_UID,
      rung: 1,
      eventSummary: "Fake warning",
      consequence: "None",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin creates valid rung 1 warning for Alice
  await assertSucceeds(
    adminDb.collection("enforcement_records").doc("enf_1").set({
      userId: ALICE_UID,
      rung: 1,
      eventSummary: "Single inappropriate chat comment.",
      consequence: "Private written warning issued.",
      repairSteps: "Acknowledge expectations in chat.",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice can read/list her own record; Bob cannot
  await assertSucceeds(aliceDb.collection("enforcement_records").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("enforcement_records").doc("enf_1").get());
  await assertFails(bobDb.collection("enforcement_records").get());
});
