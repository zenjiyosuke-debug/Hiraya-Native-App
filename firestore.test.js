const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DB_ID = "ai-studio-android-hirayana-e13017f5-46af-4f93-9faa-6d9053554964";
const ALICE_UID = "alice_hiraya_001";
const BOB_UID = "bob_hiraya_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function getDb(context) {
  return context.firestore({ databaseId: DB_ID });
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

function serverTimestamp(db) {
  return db.app.firebase.firestore.FieldValue.serverTimestamp();
}

async function seedApprovedUser(uid, username, bigoId) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = getDb(ctx);
    const ts = serverTimestamp(db);
    await db.collection("users").doc(uid).set({
      uid,
      email: `${username}@example.com`,
      username,
      usernameLower: username.toLowerCase(),
      displayName: `Display ${username}`,
      bigoId,
      bigoIdLower: bigoId.toLowerCase(),
      profilePicture: "",
      coverPhoto: "",
      bio: "HIRAYA creator",
      familyRole: "Member",
      accountStatus: "approved",
      isMuted: false,
      socialLinks: {},
      notificationPrefs: {
        groupChat: true,
        directMessages: true,
        announcements: true,
        pushEnabled: false,
      },
      fcmTokens: [],
      blockedUids: [],
      vipLevel: 0,
      userLevel: 1,
      xp: 0,
      isVerifiedBadge: false,
      isCreatorBadge: false,
      country: "Philippines",
      city: "Metro Manila",
      familyName: "HIRAYA",
      privacyPrefs: {
        showOnlineStatus: true,
        allowDmsFromEveryone: true,
        showGiftsReceived: true,
      },
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
    await db.collection("memberDirectory").doc(uid).set({
      uid,
      username,
      usernameLower: username.toLowerCase(),
      displayName: `Display ${username}`,
      bigoId,
      bigoIdLower: bigoId.toLowerCase(),
      profilePicture: "",
      coverPhoto: "",
      bio: "HIRAYA creator",
      familyRole: "Member",
      accountStatus: "approved",
      isMuted: false,
      socialLinks: {},
      isOnline: true,
      vipLevel: 0,
      userLevel: 1,
      xp: 0,
      isVerifiedBadge: false,
      isCreatorBadge: false,
      country: "Philippines",
      city: "Metro Manila",
      familyName: "HIRAYA",
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
  });
}

test("Unauthenticated users cannot list memberDirectory, liveRooms, or write posts", async () => {
  const unauth = getDb(testEnv.unauthenticatedContext());
  const ts = serverTimestamp(unauth);
  await assertFails(
    unauth.collection("memberDirectory").where("accountStatus", "==", "approved").get()
  );
  await assertFails(unauth.collection("liveRooms").where("isActive", "==", true).get());
  await assertFails(
    unauth.collection("mediaPosts").add({
      authorUid: ALICE_UID,
      authorUsername: "alice",
      authorDisplayName: "Alice",
      authorAvatar: "",
      authorRole: "Member",
      caption: "Hello",
      imageUrl: "",
      reactions: {},
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Kotlin completeProfile batch create + profile update + query parity", async () => {
  const aliceCtx = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  });
  const aliceDb = getDb(aliceCtx);
  const ts = serverTimestamp(aliceDb);

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("usernames").doc("alice_live"), {
    uid: ALICE_UID,
    username: "alice_live",
    createdAt: ts,
  });
  batch.set(aliceDb.collection("bigoIds").doc("100888999"), {
    uid: ALICE_UID,
    bigoId: "100888999",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID), {
    uid: ALICE_UID,
    email: "alice@example.com",
    username: "alice_live",
    usernameLower: "alice_live",
    displayName: "Alice",
    bigoId: "100888999",
    bigoIdLower: "100888999",
    profilePicture: "",
    coverPhoto: "",
    bio: "Hello HIRAYA",
    familyRole: "Member",
    accountStatus: "approved",
    isMuted: false,
    socialLinks: {},
    notificationPrefs: { groupChat: true, directMessages: true, announcements: true, pushEnabled: false },
    fcmTokens: [],
    blockedUids: [],
    vipLevel: 0,
    userLevel: 1,
    xp: 0,
    isVerifiedBadge: false,
    isCreatorBadge: false,
    country: "Philippines",
    city: "Metro Manila",
    familyName: "HIRAYA",
    privacyPrefs: { showOnlineStatus: true, allowDmsFromEveryone: true, showGiftsReceived: true },
    createdAt: ts,
    updatedAt: ts,
    lastActive: ts,
  });
  batch.set(aliceDb.collection("memberDirectory").doc(ALICE_UID), {
    uid: ALICE_UID,
    username: "alice_live",
    usernameLower: "alice_live",
    displayName: "Alice",
    bigoId: "100888999",
    bigoIdLower: "100888999",
    profilePicture: "",
    coverPhoto: "",
    bio: "Hello HIRAYA",
    familyRole: "Member",
    accountStatus: "approved",
    isMuted: false,
    socialLinks: {},
    isOnline: true,
    vipLevel: 0,
    userLevel: 1,
    xp: 0,
    isVerifiedBadge: false,
    isCreatorBadge: false,
    country: "Philippines",
    city: "Metro Manila",
    familyName: "HIRAYA",
    createdAt: ts,
    updatedAt: ts,
    lastActive: ts,
  });
  batch.set(aliceDb.collection("wallets").doc(ALICE_UID), {
    uid: ALICE_UID,
    diamondBalance: 0,
    earningsDiamonds: 0,
    totalRecharged: 0,
    totalSpent: 0,
  });
  await assertSucceeds(batch.commit());

  // Own profile batch update (users + memberDirectory) matches updateOwnProfile()
  const updateBatch = aliceDb.batch();
  updateBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    displayName: "Alice Updated",
    bio: "Updated bio",
    updatedAt: ts,
    lastActive: ts,
  });
  updateBatch.update(aliceDb.collection("memberDirectory").doc(ALICE_UID), {
    displayName: "Alice Updated",
    bio: "Updated bio",
    updatedAt: ts,
    lastActive: ts,
  });
  await assertSucceeds(updateBatch.commit());

  // Cannot escalate own role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      familyRole: "Owner",
      updatedAt: ts,
    })
  );

  // Filtered memberDirectory query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(
    aliceDb.collection("memberDirectory").where("accountStatus", "==", "approved").get()
  );
  await assertFails(aliceDb.collection("memberDirectory").get());

  // Bootstrapped admin batch update (adminUpdateMember) succeeds on users + memberDirectory
  const adminCtx = testEnv.authenticatedContext("admin_hiraya_001", {
    email: "markanthonydelmundo20@gmail.com",
    email_verified: true,
  });
  const adminDb = getDb(adminCtx);
  const adminTs = serverTimestamp(adminDb);
  const adminBatch = adminDb.batch();
  adminBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    accountStatus: "approved",
    familyRole: "Founder",
    isMuted: false,
    isVerifiedBadge: true,
    isCreatorBadge: true,
    updatedAt: adminTs,
  });
  adminBatch.update(adminDb.collection("memberDirectory").doc(ALICE_UID), {
    accountStatus: "approved",
    familyRole: "Founder",
    isMuted: false,
    isVerifiedBadge: true,
    isCreatorBadge: true,
    updatedAt: adminTs,
  });
  await assertSucceeds(adminBatch.commit());
});

test("Authenticated mediaPosts, groupMessages, conversations, and liveRooms match Kotlin payloads", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const aliceTs = serverTimestamp(aliceDb);
  const bobTs = serverTimestamp(bobDb);

  // Media post (no 'id' field allowed)
  await assertSucceeds(
    aliceDb.collection("mediaPosts").add({
      authorUid: ALICE_UID,
      authorUsername: "alice",
      authorDisplayName: "Display alice",
      authorAvatar: "",
      authorRole: "Member",
      caption: "First HIRAYA post",
      imageUrl: "",
      reactions: {},
      commentCount: 0,
      createdAt: aliceTs,
      updatedAt: aliceTs,
    })
  );

  // Group message matches CommunityRepository.sendGroupMessage()
  await assertSucceeds(
    aliceDb.collection("groupMessages").add({
      senderUid: ALICE_UID,
      senderUsername: "alice",
      senderDisplayName: "Display alice",
      senderAvatar: "",
      senderRole: "Member",
      text: "Hello family!",
      imageUrl: "",
      replyToId: "",
      replyToSender: "",
      replyToText: "",
      isDeleted: false,
      createdAt: aliceTs,
      updatedAt: aliceTs,
    })
  );

  // Direct message conversation + message batch matches sendDirectMessage()
  const participants = [ALICE_UID, BOB_UID].sort();
  const convId = `${participants[0]}_${participants[1]}`;
  const dmBatch = aliceDb.batch();
  const convRef = aliceDb.collection("conversations").doc(convId);
  dmBatch.set(convRef, {
    participantUids: participants,
    participantProfiles: {
      [ALICE_UID]: { uid: ALICE_UID, username: "alice", displayName: "Display alice", avatar: "", role: "Member" },
      [BOB_UID]: { uid: BOB_UID, username: "bob", displayName: "Display bob", avatar: "", role: "Member" },
    },
    lastMessage: "Hey Bob!",
    lastSenderUid: ALICE_UID,
    unreadCounts: { [ALICE_UID]: 0, [BOB_UID]: 1 },
    blockedBy: [],
    createdAt: aliceTs,
    updatedAt: aliceTs,
  });
  dmBatch.set(convRef.collection("messages").doc(), {
    participantUids: participants,
    senderUid: ALICE_UID,
    text: "Hey Bob!",
    imageUrl: "",
    isDeleted: false,
    createdAt: aliceTs,
    updatedAt: aliceTs,
  });
  await assertSucceeds(dmBatch.commit());

  // Live room (requires 'id' == roomId)
  const roomId = "room_test_01";
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).set({
      id: roomId,
      title: "Alice Chill Stage",
      roomType: "voice",
      hostUid: ALICE_UID,
      hostName: "Display alice",
      hostAvatar: "",
      hostBigoId: "100111222",
      maxSeats: 9,
      lockedSeats: [],
      accessMode: "public",
      isRestricted: false,
      isActive: true,
      coverUrl: "",
      category: "Chat",
      setupConfig: {
        themeId: "twilight",
        backgroundId: "theme_twilight",
        multiGuestLayout: "equal",
        audioLayout: "audio_9_standard",
        micDecorId: "plus",
        voiceWaveId: "violet_pulse",
      },
      diamondScore: 0,
      heat_score: 0,
      heartCount: 0,
      peakViewers: 1,
      adminIds: [],
      hostNetworkStatus: "stable",
      createdAt: aliceTs,
      updatedAt: aliceTs,
    })
  );

  // Host can toggle seat lock and send room message
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).update({
      lockedSeats: [2],
      updatedAt: aliceTs,
    })
  );
  await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).collection("messages").add({
      roomId,
      senderUid: BOB_UID,
      senderName: "Display bob",
      senderAvatar: "",
      senderRole: "Member",
      text: "Great stream!",
      type: "chat",
      createdAt: bobTs,
    })
  );

  // Bob joins seat 1 (no 'id' key)
  await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).collection("seats").doc("1").set({
      roomId,
      seatIndex: 1,
      uid: BOB_UID,
      username: "bob",
      displayName: "Display bob",
      avatarUrl: "",
      bigoId: "100333444",
      familyRole: "Member",
      isCameraOn: false,
      isMicOn: true,
      networkStatus: "stable",
      joinedAt: bobTs,
      updatedAt: bobTs,
    })
  );

  // Filtered conversations & notifications succeed; unfiltered fail
  await assertSucceeds(
    aliceDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("conversations").get());

  await assertSucceeds(
    aliceDb.collection("notifications").where("recipientUid", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("notifications").get());

  // Creator can send live_start notification to a follower; spoofed senderUid fails
  await assertSucceeds(
    aliceDb.collection("notifications").add({
      recipientUid: BOB_UID,
      senderUid: ALICE_UID,
      type: "live_start",
      title: "Display alice is LIVE now!",
      body: "Alice Chill Stage",
      linkSection: "live",
      linkTargetId: roomId,
      read: false,
      createdAt: aliceTs,
    })
  );
  await assertFails(
    bobDb.collection("notifications").add({
      recipientUid: BOB_UID,
      senderUid: ALICE_UID,
      type: "live_start",
      title: "Spoofed",
      body: "Spoofed live alert",
      linkSection: "live",
      linkTargetId: roomId,
      read: false,
      createdAt: bobTs,
    })
  );

  // Client cannot directly update wallets balance
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({ diamondBalance: 99999 })
  );
});

test("Invitation mode blocks direct guest seat join and allows host or room admin approval", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const aliceTs = serverTimestamp(aliceDb);
  const bobTs = serverTimestamp(bobDb);

  const roomId = "room_invite_01";
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).set({
      id: roomId,
      title: "Invite Multi-Guest",
      roomType: "multi_guest",
      hostUid: ALICE_UID,
      hostName: "Display alice",
      hostAvatar: "",
      hostBigoId: "100111222",
      maxSeats: 5,
      lockedSeats: [],
      accessMode: "public",
      isRestricted: false,
      isActive: true,
      coverUrl: "",
      category: "Chat",
      setupConfig: {
        themeId: "twilight",
        backgroundId: "theme_twilight",
        multiGuestLayout: "asymmetric",
        audioLayout: "audio_9_standard",
        micDecorId: "plus",
        voiceWaveId: "violet_pulse",
        seatJoinMode: "invitation",
      },
      diamondScore: 0,
      heat_score: 0,
      heartCount: 0,
      peakViewers: 1,
      adminIds: [],
      hostNetworkStatus: "stable",
      createdAt: aliceTs,
      updatedAt: aliceTs,
    })
  );

  // Direct guest seat join fails in invitation mode
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).collection("seats").doc("0").set({
      roomId,
      seatIndex: 0,
      uid: BOB_UID,
      username: "bob",
      displayName: "Display bob",
      avatarUrl: "",
      bigoId: "100333444",
      familyRole: "Member",
      isCameraOn: true,
      isMicOn: true,
      networkStatus: "stable",
      joinedAt: bobTs,
      updatedAt: bobTs,
    })
  );

  // Guest submits seat request
  await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).collection("seatRequests").doc(BOB_UID).set({
      uid: BOB_UID,
      roomId,
      username: "bob",
      displayName: "Display bob",
      avatarUrl: "",
      requestMode: "video",
      status: "pending",
      createdAt: bobTs,
    })
  );

  // Host approves request into seat 0 and removes request
  const approveBatch = aliceDb.batch();
  approveBatch.set(aliceDb.collection("liveRooms").doc(roomId).collection("seats").doc("0"), {
    roomId,
    seatIndex: 0,
    uid: BOB_UID,
    username: "bob",
    displayName: "Display bob",
    avatarUrl: "",
    bigoId: "100333444",
    familyRole: "Member",
    isCameraOn: true,
    isMicOn: true,
    networkStatus: "stable",
    joinedAt: aliceTs,
    updatedAt: aliceTs,
  });
  approveBatch.delete(aliceDb.collection("liveRooms").doc(roomId).collection("seatRequests").doc(BOB_UID));
  await assertSucceeds(approveBatch.commit());
});

