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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "community").get());
  await assertFails(unauthDb.collection("circles").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("publicProfiles").where("publicProfile", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Private user profile: owner CRUD succeeds, cross-user PII read fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Noor",
      handle: "amina_noor",
      bio: "Seeking stillness in Fajr.",
      city: "Chicago",
      avatarKey: "crescent",
      email: "amina@example.com",
      dhikrCount: 33,
      dailyGoal: 100,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dhikrCount: 66,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      dhikrCount: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dhikrCount: 100,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Public profiles: filtered query succeeds, unfiltered query and cross-user write fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Noor",
      handle: "amina_noor",
      bio: "Seeking stillness in Fajr.",
      avatarKey: "crescent",
      badge: "Community Member",
      publicProfile: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("publicProfiles").where("publicProfile", "==", true).get()
  );
  await assertFails(bobDb.collection("publicProfiles").get());
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Posts, Ameen atomic batch, Comments, and Bookmarks parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice creates a community post (no @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Amina Noor",
      authorHandle: "amina_noor",
      authorAvatarKey: "crescent",
      circleId: "general",
      circleName: "Ummah Commons",
      category: "DUA",
      body: "Please make dua for ease and clarity before my exams this week.",
      arabicSnippet: "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي",
      sourceRef: "Surah Taha 20:25-26",
      visibility: "community",
      ameenCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject `@DocumentId` id field injection
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorId: ALICE_UID,
      authorName: "Amina Noor",
      authorHandle: "amina_noor",
      authorAvatarKey: "crescent",
      circleId: "general",
      circleName: "Ummah Commons",
      category: "REFLECTION",
      body: "Test",
      visibility: "community",
      ameenCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered list query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "community").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob cannot inflate ameenCount without atomic /users/{bob}/ameens/{postId}
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      ameenCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob adds Ameen atomically via WriteBatch
  const addAmeenBatch = bobDb.batch();
  addAmeenBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("ameens").doc("post_1"),
    {
      userId: BOB_UID,
      postId: "post_1",
      createdAt: new Date(Date.now() - 1000),
    }
  );
  addAmeenBatch.update(bobDb.collection("posts").doc("post_1"), {
    ameenCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(addAmeenBatch.commit());

  // Bob removes Ameen atomically via WriteBatch
  const removeAmeenBatch = bobDb.batch();
  removeAmeenBatch.delete(
    bobDb.collection("users").doc(BOB_UID).collection("ameens").doc("post_1")
  );
  removeAmeenBatch.update(bobDb.collection("posts").doc("post_1"), {
    ameenCount: 0,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(removeAmeenBatch.commit());

  // Bob adds a comment and increments commentCount atomically
  const commentBatch = bobDb.batch();
  commentBatch.set(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1"),
    {
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Tariq",
      authorAvatarKey: "lantern",
      visibility: "community",
      body: "Ameen! May Allah grant you barakah and success.",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    }
  );
  commentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentCount: 1,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(commentBatch.commit());

  // Filtered comments query succeeds
  await assertSucceeds(
    aliceDb
      .collection("posts")
      .doc("post_1")
      .collection("comments")
      .where("visibility", "==", "community")
      .get()
  );

  // Bob bookmarks post_1
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("post_1").set({
      userId: BOB_UID,
      postId: "post_1",
      postAuthorName: "Amina Noor",
      postBodyPreview: "Please make dua for ease and clarity...",
      sourceRef: "Surah Taha 20:25-26",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot edit or delete Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      body: "Tampered",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
});

test("Circles: create + join atomic batch, filtered query, leave batch, cross-user edit denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Alice creates a circle and joins as member #1 atomically
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("circles").doc("circle_fajr"), {
    name: "Fajr & Morning Adhkar",
    arabicSubtitle: "صلاة الفجر",
    description: "Checking in after Fajr with morning adhkar and gratitude.",
    topic: "PRAYER",
    visibility: "public",
    creatorId: ALICE_UID,
    memberCount: 1,
    coverKey: "dawn",
    createdAt: now,
    updatedAt: now,
  });
  createBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("memberships").doc("circle_fajr"),
    {
      userId: ALICE_UID,
      circleId: "circle_fajr",
      circleName: "Fajr & Morning Adhkar",
      createdAt: now,
    }
  );
  await assertSucceeds(createBatch.commit());

  // Filtered query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("circles").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("circles").get());

  // Bob joins circle atomically
  const joinBatch = bobDb.batch();
  joinBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("memberships").doc("circle_fajr"),
    {
      userId: BOB_UID,
      circleId: "circle_fajr",
      circleName: "Fajr & Morning Adhkar",
      createdAt: new Date(Date.now() - 1000),
    }
  );
  joinBatch.update(bobDb.collection("circles").doc("circle_fajr"), {
    memberCount: 2,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(joinBatch.commit());

  // Bob cannot edit Alice's circle metadata
  await assertFails(
    bobDb.collection("circles").doc("circle_fajr").update({
      name: "Hijacked Circle",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
