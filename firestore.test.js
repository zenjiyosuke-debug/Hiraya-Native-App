const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const appletCfg = JSON.parse(fs.readFileSync("./firebase-applet-config.json", "utf8"));
const PROJECT_ID = process.env.GCP_PROJECT || appletCfg.projectId || "demo-no-project";
const DB_ID = appletCfg.firestoreDatabaseId || "ai-studio-hirayaapp-f3b5719f-6782-46ca-aecc-7359a1575f2e";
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

test("Server-provisioned profile + own profile update + query parity + admin moderation (client create blocked)", async () => {
  const aliceCtx = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  });
  const aliceDb = getDb(aliceCtx);
  const ts = serverTimestamp(aliceDb);

  // Direct client-side 5-doc profile creation MUST be denied (server-only via Admin SDK)
  const blockedClientBatch = aliceDb.batch();
  blockedClientBatch.set(aliceDb.collection("usernames").doc("alice_live"), {
    uid: ALICE_UID,
    username: "alice_live",
    createdAt: ts,
  });
  blockedClientBatch.set(aliceDb.collection("bigoIds").doc("100888999"), {
    uid: ALICE_UID,
    bigoId: "100888999",
    createdAt: ts,
    updatedAt: ts,
  });
  blockedClientBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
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
  blockedClientBatch.set(aliceDb.collection("memberDirectory").doc(ALICE_UID), {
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
  blockedClientBatch.set(aliceDb.collection("wallets").doc(ALICE_UID), {
    uid: ALICE_UID,
    diamondBalance: 0,
    earningsDiamonds: 0,
    totalRecharged: 0,
    totalSpent: 0,
  });
  await assertFails(blockedClientBatch.commit());

  // Seed account via Admin SDK simulation (withSecurityRulesDisabled)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminSeedDb = getDb(ctx);
    const seedTs = serverTimestamp(adminSeedDb);
    const seedBatch = adminSeedDb.batch();
    seedBatch.set(adminSeedDb.collection("usernames").doc("alice_live"), {
      uid: ALICE_UID,
      username: "alice_live",
      createdAt: seedTs,
    });
    seedBatch.set(adminSeedDb.collection("bigoIds").doc("100888999"), {
      uid: ALICE_UID,
      bigoId: "100888999",
      createdAt: seedTs,
      updatedAt: seedTs,
    });
    seedBatch.set(adminSeedDb.collection("users").doc(ALICE_UID), {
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
      createdAt: seedTs,
      updatedAt: seedTs,
      lastActive: seedTs,
    });
    seedBatch.set(adminSeedDb.collection("memberDirectory").doc(ALICE_UID), {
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
      createdAt: seedTs,
      updatedAt: seedTs,
      lastActive: seedTs,
    });
    seedBatch.set(adminSeedDb.collection("wallets").doc(ALICE_UID), {
      uid: ALICE_UID,
      diamondBalance: 0,
      earningsDiamonds: 0,
      totalRecharged: 0,
      totalSpent: 0,
    });
    await seedBatch.commit();
  });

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

  // Non-atomic spoofed move without deleting source seat fails
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).collection("seats").doc("2").set({
      roomId,
      seatIndex: 2,
      uid: BOB_UID,
      username: "bob",
      displayName: "Display bob",
      avatarUrl: "",
      bigoId: "100333444",
      familyRole: "Member",
      isCameraOn: true,
      isMicOn: true,
      networkStatus: "stable",
      movedFromSeatIndex: 0,
      joinedAt: bobTs,
      updatedAt: bobTs,
    })
  );

  // Seated guest can atomically move from seat 0 to unlocked seat 2
  const moveBatch = bobDb.batch();
  moveBatch.delete(bobDb.collection("liveRooms").doc(roomId).collection("seats").doc("0"));
  moveBatch.set(bobDb.collection("liveRooms").doc(roomId).collection("seats").doc("2"), {
    roomId,
    seatIndex: 2,
    uid: BOB_UID,
    username: "bob",
    displayName: "Display bob",
    avatarUrl: "",
    bigoId: "100333444",
    familyRole: "Member",
    isCameraOn: true,
    isMicOn: true,
    networkStatus: "stable",
    movedFromSeatIndex: 0,
    joinedAt: bobTs,
    updatedAt: bobTs,
  });
  await assertSucceeds(moveBatch.commit());
});

test("Room Daily Tasks: gift/mic contributions, milestone claims, inventory grants, and punishment locks", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");
  const LURKER_UID = "lurker_hiraya_003";
  await seedApprovedUser(LURKER_UID, "lurker", "100555666");

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const lurkerDb = getDb(testEnv.authenticatedContext(LURKER_UID));
  const adminDb = getDb(
    testEnv.authenticatedContext("admin_hiraya_001", {
      email: "markanthonydelmundo20@gmail.com",
      email_verified: true,
    })
  );

  const roomId = "room_tasks_01";
  const dateKey = "2026-11-30";
  const aliceTs = serverTimestamp(aliceDb);
  const bobTs = serverTimestamp(bobDb);
  const adminTs = serverTimestamp(adminDb);

  // Host creates eligible multi_guest room
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).set({
      id: roomId,
      title: "Daily Task Stage",
      roomType: "multi_guest",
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

  const cycleRef = (db) => db.collection("liveRooms").doc(roomId).collection("daily_tasks").doc(dateKey);

  // Bob sends a gift worth 1,000 Beans -> +1,000 beansPoints +1 giverPoint = 1,001 totalPoints (Level 1 unlocked)
  const giftBatch = bobDb.batch();
  giftBatch.set(cycleRef(bobDb).collection("eventMarkers").doc("gift_tx_001"), {
    eventKey: "gift_tx_001",
    actorUid: BOB_UID,
    dateKey,
    updatedAt: bobTs,
  });
  giftBatch.set(cycleRef(bobDb).collection("givers").doc(BOB_UID), {
    uid: BOB_UID,
    dateKey,
    updatedAt: bobTs,
  });
  giftBatch.set(cycleRef(bobDb).collection("contributors").doc(BOB_UID), {
    uid: BOB_UID,
    roomId,
    dateKey,
    displayName: "Display bob",
    avatarUrl: "",
    beansSent: 1000,
    beansPoints: 1000,
    micPoints: 0,
    giverPoints: 1,
    totalPoints: 1001,
    joinedMic: false,
    sentGift: true,
    isHost: false,
    lastContributionAtMs: 1750000000000,
    updatedAt: bobTs,
  });
  giftBatch.set(cycleRef(bobDb), {
    roomId,
    dateKey,
    hostUid: ALICE_UID,
    roomType: "multi_guest",
    totalPoints: 1001,
    beansPoints: 1000,
    micPoints: 0,
    giverPoints: 1,
    beans_received: 1000,
    unique_givers_count: 1,
    unique_guests_count: 0,
    heart_count: 0,
    currentLevel: 1,
    completedMilestones: [1],
    milestoneStates: {
      "1": {
        level: 1,
        threshold: 1000,
        completed: true,
        completedAtMs: 1750000000000,
        eligibleContributorUids: [BOB_UID],
        ownerClaimed: false,
        ownerClaimedAtMs: 0,
      },
    },
    regularTaskProgress: { task_beans_500: 1000 },
    regularTaskCompletions: { task_beans_500: 1 },
    isDisabledByPunishment: false,
    punishmentReason: "",
    hostRewardClaimed: false,
    participantClaimsCount: 0,
    cycleStartAtMs: 1749945600000,
    cycleEndAtMs: 1750032000000,
    expiresAtMs: 0,
    updatedAtMs: 1750000000000,
    updatedAt: bobTs,
  });
  await assertSucceeds(giftBatch.commit());

  // Duplicate gift eventMarker fails
  await assertFails(
    cycleRef(bobDb).collection("eventMarkers").doc("gift_tx_001").set({
      eventKey: "gift_tx_001",
      actorUid: BOB_UID,
      dateKey,
      updatedAt: bobTs,
    })
  );

  // Host cannot create a guest mic participation marker for themselves
  await assertFails(
    cycleRef(aliceDb).collection("guests").doc(ALICE_UID).set({
      uid: ALICE_UID,
      dateKey,
      micActivated: true,
      updatedAt: aliceTs,
    })
  );

  // Bob records mic participation marker once; duplicate fails
  await assertSucceeds(
    cycleRef(bobDb).collection("guests").doc(BOB_UID).set({
      uid: BOB_UID,
      dateKey,
      micActivated: true,
      updatedAt: bobTs,
    })
  );
  await assertFails(
    cycleRef(bobDb).collection("guests").doc(BOB_UID).set({
      uid: BOB_UID,
      dateKey,
      micActivated: true,
      updatedAt: bobTs,
    })
  );

  // Non-contributor lurker cannot claim Level 1 contributor reward
  await assertFails(
    cycleRef(lurkerDb).collection("claims").doc(`contrib_lv1_${LURKER_UID}`).set({
      id: `contrib_lv1_${LURKER_UID}`,
      uid: LURKER_UID,
      roomId,
      dateKey,
      claimKind: "contributor_milestone",
      milestoneLevel: 1,
      taskId: "",
      occurrence: 1,
      rewardType: "free_heat_gift",
      rewardId: "heat_torch_free",
      rewardTitle: "Free Heat Torch x2",
      rewardQty: 2,
      claimedAtMs: 1750000005000,
      updatedAt: serverTimestamp(lurkerDb),
    })
  );

  // Eligible contributor Bob claims Level 1 + stores inventory + reward history atomically
  const bobClaimId = `contrib_lv1_${BOB_UID}`;
  const bobClaimBatch = bobDb.batch();
  bobClaimBatch.set(cycleRef(bobDb).collection("claims").doc(bobClaimId), {
    id: bobClaimId,
    uid: BOB_UID,
    roomId,
    dateKey,
    claimKind: "contributor_milestone",
    milestoneLevel: 1,
    taskId: "",
    occurrence: 1,
    rewardType: "free_heat_gift",
    rewardId: "heat_torch_free",
    rewardTitle: "Free Heat Torch x2",
    rewardQty: 2,
    claimedAtMs: 1750000005000,
    updatedAt: bobTs,
  });
  bobClaimBatch.set(bobDb.collection("users").doc(BOB_UID).collection("inventory").doc("heat_torch_free"), {
    id: "heat_torch_free",
    uid: BOB_UID,
    itemId: "heat_torch_free",
    name: "Free Heat Torch x2",
    itemType: "free_heat_gift",
    rarity: "Common",
    icon: "🔥",
    quantity: 2,
    isEquipped: false,
    isTemporary: false,
    expiresAtMs: 0,
    sourceRoomId: roomId,
    sourceDateKey: dateKey,
    lastClaimId: bobClaimId,
    sourceLabel: "Lv.1 Daily Task Stage",
    acquiredAtMs: 1750000005000,
    updatedAtMs: 1750000005000,
  });
  bobClaimBatch.set(bobDb.collection("roomTaskRewardHistory").doc(`hist_${roomId}_${dateKey}_${bobClaimId}`), {
    id: `hist_${roomId}_${dateKey}_${bobClaimId}`,
    uid: BOB_UID,
    roomId,
    roomTitle: "Daily Task Stage",
    dateKey,
    claimKind: "contributor_milestone",
    milestoneLevel: 1,
    taskId: "",
    rewardTitle: "Free Heat Torch x2",
    rewardType: "free_heat_gift",
    rarity: "Common",
    mysteryPackTier: "bronze",
    quantity: 2,
    claimedAtMs: 1750000005000,
  });
  await assertSucceeds(bobClaimBatch.commit());

  // Bob cannot claim owner bonus
  await assertFails(
    cycleRef(bobDb).collection("claims").doc(`owner_lv1_${BOB_UID}`).set({
      id: `owner_lv1_${BOB_UID}`,
      uid: BOB_UID,
      roomId,
      dateKey,
      claimKind: "owner_milestone",
      milestoneLevel: 1,
      taskId: "",
      occurrence: 1,
      rewardType: "medal",
      rewardId: "medal_host_spark",
      rewardTitle: "Host Heat Crown (12h)",
      rewardQty: 1,
      claimedAtMs: 1750000006000,
      updatedAt: bobTs,
    })
  );

  // Room owner Alice claims owner milestone bonus once
  await assertSucceeds(
    cycleRef(aliceDb).collection("claims").doc(`owner_lv1_${ALICE_UID}`).set({
      id: `owner_lv1_${ALICE_UID}`,
      uid: ALICE_UID,
      roomId,
      dateKey,
      claimKind: "owner_milestone",
      milestoneLevel: 1,
      taskId: "",
      occurrence: 1,
      rewardType: "medal",
      rewardId: "medal_host_spark",
      rewardTitle: "Host Heat Crown (12h)",
      rewardQty: 1,
      claimedAtMs: 1750000007000,
      updatedAt: aliceTs,
    })
  );

  // Admin writes global config & audit log; non-admin cannot write config or audit log
  await assertFails(bobDb.collection("roomTaskConfig").doc("global").set({ id: "global", isEnabled: false }));
  await assertSucceeds(
    adminDb.collection("roomTaskConfig").doc("global").set({
      id: "global",
      isEnabled: true,
      postThresholdWindowPolicy: "grace_window",
      postThresholdGraceMinutes: 5,
      updatedAtMs: 1750000008000,
      updatedByUid: "admin_hiraya_001",
    })
  );

  // Admin disables cycle by punishment & writes immutable audit log
  const adminBatch = adminDb.batch();
  adminBatch.update(cycleRef(adminDb), {
    isDisabledByPunishment: true,
    punishmentReason: "Policy violation",
    updatedAtMs: 1750000009000,
    updatedAt: adminTs,
  });
  adminBatch.set(adminDb.collection("roomTaskAuditLogs").doc("rtlog_001"), {
    id: "rtlog_001",
    action: "cycle_disable",
    roomId,
    dateKey,
    targetUid: ALICE_UID,
    txId: "",
    deltaBeans: 0,
    deltaPoints: 0,
    reason: "Policy violation",
    actorUid: "admin_hiraya_001",
    actorName: "Admin",
    createdAtMs: 1750000009000,
  });
  await assertSucceeds(adminBatch.commit());

  // Regular task claims blocked when cycle is disabled by punishment
  await assertFails(
    cycleRef(bobDb).collection("claims").doc(`task_task_beans_500_1_${BOB_UID}`).set({
      id: `task_task_beans_500_1_${BOB_UID}`,
      uid: BOB_UID,
      roomId,
      dateKey,
      claimKind: "regular_task",
      milestoneLevel: 0,
      taskId: "task_beans_500",
      occurrence: 1,
      rewardType: "free_heat_gift",
      rewardId: "heat_flare_free",
      rewardTitle: "Free Heat Flare x2",
      rewardQty: 2,
      claimedAtMs: 1750000010000,
      updatedAt: bobTs,
    })
  );
});

test("Global Rankings: server-authoritative collections block client writes while allowing approved reads", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const adminDb = getDb(
    testEnv.authenticatedContext("admin_hiraya_001", {
      email: "markanthonydelmundo20@gmail.com",
      email_verified: true,
    })
  );

  // Seed server-written ranking docs bypassing rules
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = getDb(ctx);
    await db.collection("rankingRulesConfig").doc("global").set({
      id: "global",
      timezone: "UTC",
      updatedAtIso: "2026-11-30T00:00:00.000Z",
    });
    await db.collection("rankingPeriods").doc("room_daily_2026-11-30").set({
      id: "room_daily_2026-11-30",
      category: "room",
      period: "daily",
      periodKey: "2026-11-30",
      startsAtMs: 1764460800000,
      endsAtMs: 1764547200000,
      status: "active",
      updatedAtIso: "2026-11-30T00:00:00.000Z",
    });
    await db.collection("rankingEntries").doc("room_daily_2026-11-30_r1").set({
      id: "room_daily_2026-11-30_r1",
      periodDocId: "room_daily_2026-11-30",
      category: "room",
      period: "daily",
      periodKey: "2026-11-30",
      roomId: "r1",
      uid: ALICE_UID,
      displayName: "Alice Stage",
      score: 840,
      rank: 1,
      movement: "up",
      updatedAtIso: "2026-11-30T01:00:00.000Z",
    });
    await db.collection("rankingSnapshots").doc("room_daily_2026-11-29").set({
      id: "room_daily_2026-11-29",
      periodDocId: "room_daily_2026-11-29",
      category: "room",
      period: "daily",
      periodKey: "2026-11-29",
      periodLabel: "Nov 29, 2026 UTC",
      startsAtMs: 1764374400000,
      endsAtMs: 1764460800000,
      winners: [{ rank: 1, uid: ALICE_UID, displayName: "Alice Stage", score: 910 }],
      finalizedAtIso: "2026-11-30T00:00:05.000Z",
    });
  });

  // Approved members can read global ranking docs
  await assertSucceeds(bobDb.collection("rankingRulesConfig").doc("global").get());
  await assertSucceeds(bobDb.collection("rankingPeriods").get());
  await assertSucceeds(bobDb.collection("rankingEntries").get());
  await assertSucceeds(bobDb.collection("rankingSnapshots").get());

  // Neither regular members nor admins can forge client-side ranking entries, snapshots, configs, or ledger rows
  for (const db of [bobDb, adminDb]) {
    await assertFails(db.collection("rankingRulesConfig").doc("global").update({ timezone: "Asia/Manila" }));
    await assertFails(db.collection("rankingPeriods").doc("room_daily_fake").set({ id: "room_daily_fake" }));
    await assertFails(db.collection("rankingEntries").doc("room_daily_2026-11-30_r1").update({ score: 999999 }));
    await assertFails(db.collection("rankingContributions").doc("contrib_fake").set({ id: "contrib_fake", uid: BOB_UID }));
    await assertFails(db.collection("rankingSnapshots").doc("room_daily_2026-11-29").delete());
    await assertFails(db.collection("rankingBadges").doc("badge_fake").set({ id: "badge_fake", uid: BOB_UID }));
    await assertFails(db.collection("rankingAuditLogs").doc("audit_fake").set({ id: "audit_fake" }));
  }

  // Host cannot tamper with diamondScore, heat_score, or heartCount directly on liveRooms
  const aliceTs = serverTimestamp(aliceDb);
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc("rank_guard_room").set({
      id: "rank_guard_room",
      title: "Fair Play Room",
      roomType: "multi_guest",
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
      category: "Music",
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

  await assertFails(
    aliceDb.collection("liveRooms").doc("rank_guard_room").update({
      diamondScore: 50000,
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(
    aliceDb.collection("liveRooms").doc("rank_guard_room").update({
      heat_score: 99999,
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(
    aliceDb.collection("liveRooms").doc("rank_guard_room").update({
      heartCount: 99999,
      updatedAt: serverTimestamp(aliceDb),
    })
  );
});

test("liveRooms security: auth, hostUid anti-impersonation, muted/suspended/legacy users, moderator & admin controls", async () => {
  const NO_PROFILE_UID = "no_profile_001";
  const SUSPENDED_UID = "suspended_001";
  const MUTED_UID = "muted_001";
  const LEGACY_UID = "legacy_user_001";

  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = getDb(ctx);
    const ts = serverTimestamp(db);
    await db.collection("users").doc(SUSPENDED_UID).set({
      uid: SUSPENDED_UID,
      email: "suspended@example.com",
      username: "suspended_u",
      usernameLower: "suspended_u",
      displayName: "Suspended User",
      bigoId: "100555111",
      bigoIdLower: "100555111",
      profilePicture: "",
      coverPhoto: "",
      bio: "",
      familyRole: "Member",
      accountStatus: "suspended",
      isMuted: false,
      socialLinks: {},
      notificationPrefs: { groupChat: true, directMessages: true, announcements: true, pushEnabled: false },
      fcmTokens: [],
      blockedUids: [],
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
    await db.collection("users").doc(MUTED_UID).set({
      uid: MUTED_UID,
      email: "muted@example.com",
      username: "muted_u",
      usernameLower: "muted_u",
      displayName: "Muted User",
      bigoId: "100555222",
      bigoIdLower: "100555222",
      profilePicture: "",
      coverPhoto: "",
      bio: "",
      familyRole: "Member",
      accountStatus: "approved",
      isMuted: true,
      socialLinks: {},
      notificationPrefs: { groupChat: true, directMessages: true, announcements: true, pushEnabled: false },
      fcmTokens: [],
      blockedUids: [],
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
    // Legacy profile without accountStatus field (or pending before instant-activation)
    await db.collection("users").doc(LEGACY_UID).set({
      uid: LEGACY_UID,
      email: "legacy@example.com",
      username: "legacy_u",
      usernameLower: "legacy_u",
      displayName: "Legacy Creator",
      bigoId: "100555333",
      bigoIdLower: "100555333",
      profilePicture: "",
      coverPhoto: "",
      bio: "",
      familyRole: "Member",
      isMuted: false,
      socialLinks: {},
      notificationPrefs: { groupChat: true, directMessages: true, announcements: true, pushEnabled: false },
      fcmTokens: [],
      blockedUids: [],
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
  });

  const unauthDb = getDb(testEnv.unauthenticatedContext());
  const noProfileDb = getDb(testEnv.authenticatedContext(NO_PROFILE_UID));
  const suspendedDb = getDb(testEnv.authenticatedContext(SUSPENDED_UID));
  const mutedDb = getDb(testEnv.authenticatedContext(MUTED_UID));
  const legacyDb = getDb(testEnv.authenticatedContext(LEGACY_UID));
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const adminDb = getDb(
    testEnv.authenticatedContext("admin_hiraya_001", {
      email: "markanthonydelmundo20@gmail.com",
      email_verified: true,
    })
  );

  const buildRoom = (db, roomId, hostUid, hostName = "Host") => {
    const ts = serverTimestamp(db);
    return {
      id: roomId,
      title: "Zenji HIRAYA Stage",
      roomType: "multi_guest",
      hostUid,
      hostName,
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
        themeId: "hiraya_royal",
        backgroundId: "home_bg",
        multiGuestLayout: "asymmetric",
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
      createdAt: ts,
      updatedAt: ts,
    };
  };

  // Unauthenticated, no-profile, suspended, and muted users cannot create liveRooms
  await assertFails(unauthDb.collection("liveRooms").doc("room_unauth_1").set(buildRoom(unauthDb, "room_unauth_1", ALICE_UID)));
  await assertFails(noProfileDb.collection("liveRooms").doc("room_noprof_1").set(buildRoom(noProfileDb, "room_noprof_1", NO_PROFILE_UID)));
  await assertFails(suspendedDb.collection("liveRooms").doc("room_susp_1").set(buildRoom(suspendedDb, "room_susp_1", SUSPENDED_UID)));
  await assertFails(mutedDb.collection("liveRooms").doc("room_muted_1").set(buildRoom(mutedDb, "room_muted_1", MUTED_UID)));

  // Legacy user without accountStatus field CAN create and read liveRooms
  await assertSucceeds(legacyDb.collection("liveRooms").doc("room_legacy_1").set(buildRoom(legacyDb, "room_legacy_1", LEGACY_UID, "Legacy Creator")));
  await assertSucceeds(legacyDb.collection("liveRooms").where("isActive", "==", true).get());

  // Cross-user host impersonation blocked
  await assertFails(bobDb.collection("liveRooms").doc("room_spoof_1").set(buildRoom(bobDb, "room_spoof_1", ALICE_UID, "Bob")));

  // Future timestamp tampering blocked
  const futurePayload = buildRoom(aliceDb, "room_future_1", ALICE_UID, "Alice");
  futurePayload.createdAt = new Date(Date.now() + 120000);
  futurePayload.updatedAt = new Date(Date.now() + 120000);
  await assertFails(aliceDb.collection("liveRooms").doc("room_future_1").set(futurePayload));

  // Alice creates a room cleanly, then assigns Bob as a room moderator
  const roomId = "room_CtHH4t8A_1796131536045";
  await assertSucceeds(aliceDb.collection("liveRooms").doc(roomId).set(buildRoom(aliceDb, roomId, ALICE_UID, "Zenji")));

  // Non-host/non-mod Bob cannot modify or delete Alice's room
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).update({
      title: "Hijacked Room",
      updatedAt: serverTimestamp(bobDb),
    })
  );
  await assertFails(bobDb.collection("liveRooms").doc(roomId).delete());

  // Host adds Bob to adminIds
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).update({
      adminIds: [BOB_UID],
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Room moderator Bob CAN update maxSeats and lockedSeats, CANNOT change title or isActive
  await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).update({
      maxSeats: 8,
      lockedSeats: [2, 3],
      updatedAt: serverTimestamp(bobDb),
    })
  );
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).update({
      isActive: false,
      updatedAt: serverTimestamp(bobDb),
    })
  );

  // Global admin CAN end/restrict and delete any room, and can also create a full-featured room
  await assertSucceeds(
    adminDb.collection("liveRooms").doc(roomId).update({
      isRestricted: true,
      isActive: false,
      updatedAt: serverTimestamp(adminDb),
    })
  );
  await assertSucceeds(adminDb.collection("liveRooms").doc(roomId).delete());

  // Full setupConfig payload (announcement, hashtags, selectedGame, invitation mode, coverUrl) succeeds
  const fullRoomId = "room_full_setup_001";
  const fullRoom = buildRoom(aliceDb, fullRoomId, ALICE_UID, "Zenji");
  fullRoom.coverUrl = "https://res.cloudinary.com/demo/image/upload/sample.jpg";
  fullRoom.setupConfig = {
    themeId: "hiraya_royal",
    backgroundId: "home_bg",
    multiGuestLayout: "equal",
    audioLayout: "audio_9_pyramid",
    micDecorId: "crown",
    voiceWaveId: "gold_crown_halo",
    seatJoinMode: "invitation",
    announcement: "Welcome ka-HIRAYA! Drop a gift & chill.",
    hashtags: ["#HIRAYA", "#Music"],
    selectedGame: "Mobile Legends: Bang Bang",
  };
  await assertSucceeds(aliceDb.collection("liveRooms").doc(fullRoomId).set(fullRoom));
});

test("Atomic virtual gift transactions: valid wallet transfer + room score succeeds, tampering fails", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const aliceTs = serverTimestamp(aliceDb);

  // Seed sender Alice wallet with 100 diamonds, receiver Bob wallet with 0, and active room
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = getDb(ctx);
    await db.collection("wallets").doc(ALICE_UID).set({
      uid: ALICE_UID,
      diamondBalance: 100,
      earningsDiamonds: 0,
      totalRecharged: 100,
      totalSpent: 0,
      lastTxId: "",
      updatedAtIso: "2026-12-01T00:00:00.000Z",
    });
    await db.collection("wallets").doc(BOB_UID).set({
      uid: BOB_UID,
      diamondBalance: 0,
      earningsDiamonds: 0,
      totalRecharged: 0,
      totalSpent: 0,
      lastTxId: "",
      updatedAtIso: "2026-12-01T00:00:00.000Z",
    });
    await db.collection("liveRooms").doc("gift_room_01").set({
      id: "gift_room_01",
      title: "Gift Test Stage",
      roomType: "multi_guest",
      hostUid: BOB_UID,
      hostName: "Display bob",
      hostAvatar: "",
      hostBigoId: "100333444",
      maxSeats: 5,
      lockedSeats: [],
      accessMode: "public",
      isRestricted: false,
      isActive: true,
      coverUrl: "",
      category: "Chat",
      diamondScore: 0,
      heat_score: 0,
      heartCount: 0,
      peakViewers: 1,
      adminIds: [],
      hostNetworkStatus: "stable",
      createdAt: aliceTs,
      updatedAt: aliceTs,
    });
  });

  // 1. Valid atomic gift batch from Alice to Bob (25 diamonds cost, 18 creatorShare)
  const txId = "gift_tx_valid_001";
  const nowIso = "2026-12-01T01:00:00.000Z";
  const validBatch = aliceDb.batch();
  validBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    diamondBalance: 75,
    totalSpent: 25,
    lastTxId: txId,
    updatedAtIso: nowIso,
  });
  validBatch.update(aliceDb.collection("wallets").doc(BOB_UID), {
    earningsDiamonds: 18,
    lastTxId: txId,
    updatedAtIso: nowIso,
  });
  validBatch.set(aliceDb.collection("giftTransactions").doc(txId), {
    id: txId,
    senderUid: ALICE_UID,
    senderName: "Display alice",
    receiverUid: BOB_UID,
    receiverName: "Display bob",
    roomId: "gift_room_01",
    giftId: "gift_heart",
    giftName: "Kilig Heart",
    giftIcon: "💜",
    diamondCost: 25,
    creatorShare: 18,
    status: "completed",
    txType: "gift",
    createdAtIso: nowIso,
  });
  validBatch.set(aliceDb.collection("walletTransactions").doc(`wtx_out_${txId}`), {
    id: `wtx_out_${txId}`,
    uid: ALICE_UID,
    type: "gift_sent",
    amountDiamonds: -25,
    title: "Sent Kilig Heart x1 to Display bob",
    referenceId: txId,
    createdAtIso: nowIso,
  });
  validBatch.set(aliceDb.collection("walletTransactions").doc(`wtx_in_${txId}`), {
    id: `wtx_in_${txId}`,
    uid: BOB_UID,
    type: "gift_received",
    amountDiamonds: 18,
    title: "Received Kilig Heart x1 from Display alice",
    referenceId: txId,
    createdAtIso: nowIso,
  });
  validBatch.update(aliceDb.collection("liveRooms").doc("gift_room_01"), {
    diamondScore: 25,
    heat_score: 25,
    lastGiftTxId: txId,
    updatedAt: aliceTs,
  });
  validBatch.set(aliceDb.collection("liveRooms").doc("gift_room_01").collection("messages").doc(`gmsg_${txId}`), {
    roomId: "gift_room_01",
    senderUid: ALICE_UID,
    senderName: "Display alice",
    senderAvatar: "",
    senderRole: "Member",
    text: "sent 1x Kilig Heart!",
    type: "gift",
    giftId: "gift_heart",
    giftIcon: "💜",
    createdAt: aliceTs,
  });
  await assertSucceeds(validBatch.commit());

  // 2. Legacy receiver without pre-existing wallet doc succeeds on create
  const LEGACY_RECV = "legacy_recv_001";
  await seedApprovedUser(LEGACY_RECV, "legacyrecv", "100777888");
  const txId2 = "gift_tx_valid_002";
  const legacyBatch = aliceDb.batch();
  legacyBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    diamondBalance: 65,
    totalSpent: 35,
    lastTxId: txId2,
    updatedAtIso: nowIso,
  });
  legacyBatch.set(aliceDb.collection("wallets").doc(LEGACY_RECV), {
    uid: LEGACY_RECV,
    diamondBalance: 0,
    earningsDiamonds: 7,
    totalRecharged: 0,
    totalSpent: 0,
    lastTxId: txId2,
    updatedAtIso: nowIso,
  });
  legacyBatch.set(aliceDb.collection("giftTransactions").doc(txId2), {
    id: txId2,
    senderUid: ALICE_UID,
    senderName: "Display alice",
    receiverUid: LEGACY_RECV,
    receiverName: "Display legacyrecv",
    roomId: "",
    giftId: "gift_rose",
    giftName: "Pinoy Rose",
    giftIcon: "🌹",
    diamondCost: 10,
    creatorShare: 7,
    status: "completed",
    txType: "gift",
    createdAtIso: nowIso,
  });
  legacyBatch.set(aliceDb.collection("walletTransactions").doc(`wtx_out_${txId2}`), {
    id: `wtx_out_${txId2}`,
    uid: ALICE_UID,
    type: "gift_sent",
    amountDiamonds: -10,
    title: "Sent Pinoy Rose x1 to Display legacyrecv",
    referenceId: txId2,
    createdAtIso: nowIso,
  });
  legacyBatch.set(aliceDb.collection("walletTransactions").doc(`wtx_in_${txId2}`), {
    id: `wtx_in_${txId2}`,
    uid: LEGACY_RECV,
    type: "gift_received",
    amountDiamonds: 7,
    title: "Received Pinoy Rose x1 from Display alice",
    referenceId: txId2,
    createdAtIso: nowIso,
  });
  await assertSucceeds(legacyBatch.commit());

  // 3. Forged giftTransaction without wallet debit MUST fail
  await assertFails(
    bobDb.collection("giftTransactions").doc("gift_forged_001").set({
      id: "gift_forged_001",
      senderUid: BOB_UID,
      senderName: "Display bob",
      receiverUid: ALICE_UID,
      receiverName: "Display alice",
      roomId: "gift_room_01",
      giftId: "gift_crown",
      giftName: "HIRAYA Crown",
      giftIcon: "👑",
      diamondCost: 700,
      creatorShare: 500,
      status: "completed",
      txType: "gift",
      createdAtIso: nowIso,
    })
  );

  // 4. Sender trying to inflate own diamondBalance or skip debit MUST fail
  const cheatBatch = aliceDb.batch();
  cheatBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    diamondBalance: 5000,
    totalSpent: 35,
    lastTxId: "gift_cheat_001",
    updatedAtIso: nowIso,
  });
  cheatBatch.update(aliceDb.collection("wallets").doc(BOB_UID), {
    earningsDiamonds: 25,
    lastTxId: "gift_cheat_001",
    updatedAtIso: nowIso,
  });
  cheatBatch.set(aliceDb.collection("giftTransactions").doc("gift_cheat_001"), {
    id: "gift_cheat_001",
    senderUid: ALICE_UID,
    senderName: "Display alice",
    receiverUid: BOB_UID,
    receiverName: "Display bob",
    roomId: "",
    giftId: "gift_rose",
    giftName: "Pinoy Rose",
    giftIcon: "🌹",
    diamondCost: 10,
    creatorShare: 7,
    status: "completed",
    txType: "gift",
    createdAtIso: nowIso,
  });
  await assertFails(cheatBatch.commit());

  // 5. Bob cannot read Alice's wallet
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());
});

test("Seat reactions: host and seated guests broadcast in real time while unseated viewers and spoofed writes fail", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");
  const VIEWER_UID = "viewer_hiraya_004";
  await seedApprovedUser(VIEWER_UID, "viewer", "100999000");

  const unauthDb = getDb(testEnv.unauthenticatedContext());
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const viewerDb = getDb(testEnv.authenticatedContext(VIEWER_UID));

  const roomId = "room_seat_emoji_01";
  const aliceTs = serverTimestamp(aliceDb);
  const bobTs = serverTimestamp(bobDb);

  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).set({
      id: roomId,
      title: "Emoji Stage",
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

  // Bob takes seat 2
  await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).collection("seats").doc("2").set({
      roomId,
      seatIndex: 2,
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

  // Host Alice triggers seat reaction on host cell (seatIndex -1) and updates it
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(ALICE_UID).set({
      uid: ALICE_UID,
      roomId,
      seatIndex: -1,
      emojiId: "partying_face",
      displayName: "Display alice",
      nonce: 1001,
      updatedAt: aliceTs,
    })
  );
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(ALICE_UID).update({
      emojiId: "heart_face",
      nonce: 1002,
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  for (const [idx, emojiId] of [
    "triumph",
    "rage",
    "yawn",
    "giggle",
    "zipper_face",
    "raised_eyebrow",
    "peeking",
  ].entries()) {
    await assertSucceeds(
      aliceDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(ALICE_UID).set({
        uid: ALICE_UID,
        roomId,
        seatIndex: -1,
        emojiId,
        displayName: "Display alice",
        nonce: 1003 + idx,
        updatedAt: serverTimestamp(aliceDb),
      })
    );
  }

  // Seated guest Bob triggers seat reaction on seat 2
  await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(BOB_UID).set({
      uid: BOB_UID,
      roomId,
      seatIndex: 2,
      emojiId: "joy",
      displayName: "Display bob",
      nonce: 2001,
      updatedAt: bobTs,
    })
  );

  // Viewer in room can list/read seat reactions in real time
  await assertSucceeds(
    viewerDb.collection("liveRooms").doc(roomId).collection("seatReactions").get()
  );

  // Unauthenticated users cannot read seat reactions
  await assertFails(
    unauthDb.collection("liveRooms").doc(roomId).collection("seatReactions").get()
  );

  // Unseated viewer cannot trigger a seat reaction on seat 1 or host seat -1
  await assertFails(
    viewerDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(VIEWER_UID).set({
      uid: VIEWER_UID,
      roomId,
      seatIndex: 1,
      emojiId: "grin",
      displayName: "Display viewer",
      nonce: 3001,
      updatedAt: serverTimestamp(viewerDb),
    })
  );
  await assertFails(
    viewerDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(VIEWER_UID).set({
      uid: VIEWER_UID,
      roomId,
      seatIndex: -1,
      emojiId: "grin",
      displayName: "Display viewer",
      nonce: 3002,
      updatedAt: serverTimestamp(viewerDb),
    })
  );

  // Seated guest Bob cannot forge a reaction on another seat (seat 3) or invalid emojiId or ghost field
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(BOB_UID).set({
      uid: BOB_UID,
      roomId,
      seatIndex: 3,
      emojiId: "joy",
      displayName: "Display bob",
      nonce: 2002,
      updatedAt: serverTimestamp(bobDb),
    })
  );
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(BOB_UID).set({
      uid: BOB_UID,
      roomId,
      seatIndex: 2,
      emojiId: "unknown_emoji",
      displayName: "Display bob",
      nonce: 2003,
      updatedAt: serverTimestamp(bobDb),
    })
  );
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).collection("seatReactions").doc(BOB_UID).set({
      uid: BOB_UID,
      roomId,
      seatIndex: 2,
      emojiId: "joy",
      displayName: "Display bob",
      nonce: 2004,
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("YouTube watch-party sync is strictly host-only and guest seat leave removes seat doc", async () => {
  await seedApprovedUser(ALICE_UID, "alice", "100111222");
  await seedApprovedUser(BOB_UID, "bob", "100333444");

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));

  const roomId = "room_yt_host_only_01";
  const aliceTs = serverTimestamp(aliceDb);
  const bobTs = serverTimestamp(bobDb);

  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).set({
      id: roomId,
      title: "Music Lounge",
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
      category: "Music",
      diamondScore: 0,
      heat_score: 0,
      heartCount: 0,
      peakViewers: 1,
      adminIds: [BOB_UID],
      hostNetworkStatus: "stable",
      createdAt: aliceTs,
      updatedAt: aliceTs,
    })
  );

  // Host starts YouTube video with positionMs & updatedAtMs
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).update({
      youtubeVideo: {
        videoId: "dQw4w9WgXcQ",
        title: "Test Track",
        channelTitle: "Hiraya Music",
        thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
        startedByUid: ALICE_UID,
        isPlaying: true,
        startedAtMs: 1700000000000,
        positionMs: 0,
        updatedAtMs: 1700000000000,
      },
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Host updates real-time playback positionMs & pause state
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).update({
      youtubeVideo: {
        videoId: "dQw4w9WgXcQ",
        title: "Test Track",
        channelTitle: "Hiraya Music",
        thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
        startedByUid: ALICE_UID,
        isPlaying: false,
        startedAtMs: 1700000000000,
        positionMs: 64000,
        updatedAtMs: 1700000064000,
      },
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Even a room admin / seated guest Bob CANNOT modify or stop YouTube playback
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).update({
      youtubeVideo: {
        videoId: "dQw4w9WgXcQ",
        title: "Test Track",
        channelTitle: "Hiraya Music",
        thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
        startedByUid: ALICE_UID,
        isPlaying: true,
        startedAtMs: 1700000000000,
        positionMs: 120000,
        updatedAtMs: 1700000120000,
      },
      updatedAt: serverTimestamp(bobDb),
    })
  );
  await assertFails(
    bobDb.collection("liveRooms").doc(roomId).update({
      youtubeVideo: null,
      updatedAt: serverTimestamp(bobDb),
    })
  );

  // Host clears YouTube video cleanly
  await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).update({
      youtubeVideo: null,
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Invalid videoId format is rejected even for host
  await assertFails(
    aliceDb.collection("liveRooms").doc(roomId).update({
      youtubeVideo: {
        videoId: "bad",
        title: "Test Track",
        channelTitle: "",
        thumbnailUrl: "",
        startedByUid: ALICE_UID,
        isPlaying: true,
        startedAtMs: 1700000000000,
        positionMs: 0,
        updatedAtMs: 1700000000000,
      },
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Bootstrapped admin without a users/{uid} doc can create a room and update youtubeVideo
  const bootAdminUid = "boot_admin_yt_01";
  const bootAdminDb = getDb(
    testEnv.authenticatedContext(bootAdminUid, {
      email: "markanthonydelmundo20@gmail.com",
      email_verified: true,
    })
  );
  const bootRoomId = "room_boot_yt_01";
  const bootTs = serverTimestamp(bootAdminDb);
  await assertSucceeds(
    bootAdminDb.collection("liveRooms").doc(bootRoomId).set({
      id: bootRoomId,
      title: "Admin Music Stage",
      roomType: "multi_guest",
      hostUid: bootAdminUid,
      hostName: "Owner Admin",
      hostAvatar: "",
      hostBigoId: "100001",
      maxSeats: 8,
      lockedSeats: [],
      accessMode: "public",
      isRestricted: false,
      isActive: true,
      coverUrl: "",
      category: "Music",
      diamondScore: 0,
      heat_score: 0,
      heartCount: 0,
      peakViewers: 1,
      adminIds: [],
      hostNetworkStatus: "stable",
      createdAt: bootTs,
      updatedAt: bootTs,
    })
  );
  await assertSucceeds(
    bootAdminDb.collection("liveRooms").doc(bootRoomId).update({
      youtubeVideo: {
        videoId: "dQw4w9WgXcQ",
        title: "Admin Pick",
        channelTitle: "",
        thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
        startedByUid: bootAdminUid,
        isPlaying: true,
        startedAtMs: 1700000000000,
        positionMs: 0,
        updatedAtMs: 1700000000000,
      },
      updatedAt: serverTimestamp(bootAdminDb),
    })
  );

  // Bob takes seat 1 and leaves -> query by uid succeeds & seat deletion succeeds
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
      isCameraOn: true,
      isMicOn: true,
      networkStatus: "stable",
      joinedAt: bobTs,
      updatedAt: bobTs,
    })
  );
  const bobSeatsSnap = await assertSucceeds(
    bobDb.collection("liveRooms").doc(roomId).collection("seats").where("uid", "==", BOB_UID).get()
  );
  assert.equal(bobSeatsSnap.size, 1);
  await assertSucceeds(bobSeatsSnap.docs[0].ref.delete());
  const afterLeaveSnap = await assertSucceeds(
    aliceDb.collection("liveRooms").doc(roomId).collection("seats").where("uid", "==", BOB_UID).get()
  );
  assert.equal(afterLeaveSnap.size, 0);
});

test("HIRAYA identity security hardening: all 7 audit gaps denied, permanent IDs locked, PII isolated", async () => {
  const unauthDb = getDb(testEnv.unauthenticatedContext());
  const aliceCtx = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice.signup@example.com",
    email_verified: true,
  });
  const bobCtx = testEnv.authenticatedContext(BOB_UID, {
    email: "bob.signup@example.com",
    email_verified: true,
  });
  const unverifiedCtx = testEnv.authenticatedContext("unverified_user_003", {
    email: "unverified@example.com",
    email_verified: false,
  });
  const adminCtx = testEnv.authenticatedContext("admin_hiraya_001", {
    email: "markanthonydelmundo20@gmail.com",
    email_verified: true,
  });

  const aliceDb = getDb(aliceCtx);
  const bobDb = getDb(bobCtx);
  const unverifiedDb = getDb(unverifiedCtx);
  const adminDb = getDb(adminCtx);

  const hryId = "HRY-48291037";
  const hryKey = hryId.toLowerCase();

  // Helper to construct a full user payload
  const buildUserDoc = (uid, email, username, bigoId, hirayaId, ts, extra = {}) => ({
    uid,
    email,
    username,
    usernameLower: username.toLowerCase(),
    displayName: "Test Member",
    bigoId,
    bigoIdLower: bigoId.toLowerCase(),
    ...(hirayaId ? { hirayaId } : {}),
    profilePicture: "",
    coverPhoto: "",
    bio: "Official HIRAYA community member.",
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
    gender: "Female",
    birthdate: "2000-05-14",
    age: 26,
    privacyPrefs: { showOnlineStatus: true, allowDmsFromEveryone: true, showGiftsReceived: true },
    createdAt: ts,
    updatedAt: ts,
    lastActive: ts,
    ...extra,
  });

  const buildDirDoc = (uid, username, bigoId, hirayaId, ts, extra = {}) => ({
    uid,
    username,
    usernameLower: username.toLowerCase(),
    displayName: "Test Member",
    bigoId,
    bigoIdLower: bigoId.toLowerCase(),
    ...(hirayaId ? { hirayaId } : {}),
    profilePicture: "",
    coverPhoto: "",
    bio: "Official HIRAYA community member.",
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
    gender: "Female",
    age: 26,
    createdAt: ts,
    updatedAt: ts,
    lastActive: ts,
    ...extra,
  });

  // Seed Alice via trusted backend simulation (Admin SDK)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const seedDb = getDb(ctx);
    const seedTs = serverTimestamp(seedDb);
    const seedBatch = seedDb.batch();
    seedBatch.set(seedDb.collection("usernames").doc("alice_hiraya"), {
      uid: ALICE_UID,
      username: "alice_hiraya",
      createdAt: seedTs,
    });
    seedBatch.set(seedDb.collection("bigoIds").doc(hryKey), {
      uid: ALICE_UID,
      bigoId: hryId,
      createdAt: seedTs,
      updatedAt: seedTs,
    });
    seedBatch.set(
      seedDb.collection("users").doc(ALICE_UID),
      buildUserDoc(ALICE_UID, "alice.signup@example.com", "alice_hiraya", hryId, hryId, seedTs, {
        displayName: "Alice Santos",
      })
    );
    seedBatch.set(
      seedDb.collection("memberDirectory").doc(ALICE_UID),
      buildDirDoc(ALICE_UID, "alice_hiraya", hryId, hryId, seedTs, {
        displayName: "Alice Santos",
      })
    );
    seedBatch.set(seedDb.collection("wallets").doc(ALICE_UID), {
      uid: ALICE_UID,
      diamondBalance: 0,
      earningsDiamonds: 0,
      totalRecharged: 0,
      totalSpent: 0,
    });
    await seedBatch.commit();
  });

  // -----------------------------------------------------------------------
  // GAP 2: Client-chosen vanity IDs (HRY-88888888) and custom IDs MUST FAIL
  // -----------------------------------------------------------------------
  const bobTs = serverTimestamp(bobDb);
  const vanityBatch = bobDb.batch();
  vanityBatch.set(bobDb.collection("usernames").doc("bob_vanity"), {
    uid: BOB_UID,
    username: "bob_vanity",
    createdAt: bobTs,
  });
  vanityBatch.set(bobDb.collection("bigoIds").doc("hry-88888888"), {
    uid: BOB_UID,
    bigoId: "HRY-88888888",
    createdAt: bobTs,
    updatedAt: bobTs,
  });
  vanityBatch.set(
    bobDb.collection("users").doc(BOB_UID),
    buildUserDoc(BOB_UID, "bob.signup@example.com", "bob_vanity", "HRY-88888888", "HRY-88888888", bobTs)
  );
  vanityBatch.set(
    bobDb.collection("memberDirectory").doc(BOB_UID),
    buildDirDoc(BOB_UID, "bob_vanity", "HRY-88888888", "HRY-88888888", bobTs)
  );
  await assertFails(vanityBatch.commit());

  // Custom non-HRY ID direct client signup MUST FAIL
  const customBatch = bobDb.batch();
  customBatch.set(bobDb.collection("usernames").doc("bob_custom"), {
    uid: BOB_UID,
    username: "bob_custom",
    createdAt: bobTs,
  });
  customBatch.set(bobDb.collection("bigoIds").doc("custom_vip_id"), {
    uid: BOB_UID,
    bigoId: "custom_vip_id",
    createdAt: bobTs,
    updatedAt: bobTs,
  });
  customBatch.set(
    bobDb.collection("users").doc(BOB_UID),
    buildUserDoc(BOB_UID, "bob.signup@example.com", "bob_custom", "custom_vip_id", null, bobTs)
  );
  customBatch.set(
    bobDb.collection("memberDirectory").doc(BOB_UID),
    buildDirDoc(BOB_UID, "bob_custom", "custom_vip_id", null, bobTs)
  );
  await assertFails(customBatch.commit());

  // Individual users/{uid} client create MUST FAIL (even if Admin or verified)
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      buildUserDoc(BOB_UID, "bob.signup@example.com", "bob_direct", "HRY-77123456", "HRY-77123456", bobTs)
    )
  );
  await assertFails(
    adminDb.collection("users").doc(BOB_UID).set(
      buildUserDoc(BOB_UID, "bob.signup@example.com", "bob_admin", "HRY-77123456", "HRY-77123456", serverTimestamp(adminDb))
    )
  );

  // -----------------------------------------------------------------------
  // GAP 5: Unverified email/password user profile creation MUST FAIL
  // -----------------------------------------------------------------------
  const unvTs = serverTimestamp(unverifiedDb);
  const unvBatch = unverifiedDb.batch();
  unvBatch.set(unverifiedDb.collection("usernames").doc("unv_user"), {
    uid: "unverified_user_003",
    username: "unv_user",
    createdAt: unvTs,
  });
  unvBatch.set(unverifiedDb.collection("bigoIds").doc("hry-55551234"), {
    uid: "unverified_user_003",
    bigoId: "HRY-55551234",
    createdAt: unvTs,
    updatedAt: unvTs,
  });
  unvBatch.set(
    unverifiedDb.collection("users").doc("unverified_user_003"),
    buildUserDoc("unverified_user_003", "unverified@example.com", "unv_user", "HRY-55551234", "HRY-55551234", unvTs)
  );
  unvBatch.set(
    unverifiedDb.collection("memberDirectory").doc("unverified_user_003"),
    buildDirDoc("unverified_user_003", "unv_user", "HRY-55551234", "HRY-55551234", unvTs)
  );
  await assertFails(unvBatch.commit());

  // -----------------------------------------------------------------------
  // GAP 1: Existing user squatting arbitrary HIRAYA IDs or usernames MUST FAIL
  // -----------------------------------------------------------------------
  const aliceTs = serverTimestamp(aliceDb);
  await assertFails(
    aliceDb.collection("bigoIds").doc("hry-00000001").set({
      uid: ALICE_UID,
      bigoId: "HRY-00000001",
      createdAt: aliceTs,
      updatedAt: aliceTs,
    })
  );
  // Duplicate HIRAYA ID reservation by Bob MUST FAIL
  await assertFails(
    bobDb.collection("bigoIds").doc(hryKey).set({
      uid: BOB_UID,
      bigoId: hryId,
      createdAt: bobTs,
      updatedAt: bobTs,
    })
  );
  // Bootstrapped admin client creating arbitrary bigoIds MUST FAIL (server-only Admin SDK)
  await assertFails(
    adminDb.collection("bigoIds").doc("hry-00000002").set({
      uid: BOB_UID,
      bigoId: "HRY-00000002",
      createdAt: serverTimestamp(adminDb),
      updatedAt: serverTimestamp(adminDb),
    })
  );
  // Existing user squatting an extra username without updating own users/{uid}.usernameLower MUST FAIL
  await assertFails(
    aliceDb.collection("usernames").doc("squatted_handle").set({
      uid: ALICE_UID,
      username: "squatted_handle",
      createdAt: aliceTs,
    })
  );
  // Unprofiled user reserving a username directly MUST FAIL
  await assertFails(
    bobDb.collection("usernames").doc("bob_squat").set({
      uid: BOB_UID,
      username: "bob_squat",
      createdAt: bobTs,
    })
  );
  // Existing user deleting their own active username lock without switching MUST FAIL
  await assertFails(aliceDb.collection("usernames").doc("alice_hiraya").delete());

  // -----------------------------------------------------------------------
  // GAP 3: memberDirectory HIRAYA ID spoofing on create OR update MUST FAIL
  // -----------------------------------------------------------------------
  await assertFails(
    bobDb.collection("memberDirectory").doc(BOB_UID).set(
      buildDirDoc(BOB_UID, "bob_spoof", hryId, hryId, bobTs)
    )
  );
  await assertFails(
    aliceDb.collection("memberDirectory").doc(ALICE_UID).update({
      hirayaId: "HRY-99999999",
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(
    aliceDb.collection("memberDirectory").doc(ALICE_UID).update({
      bigoId: "HRY-99999999",
      bigoIdLower: "hry-99999999",
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(
    adminDb.collection("memberDirectory").doc(ALICE_UID).update({
      hirayaId: "HRY-99999999",
      updatedAt: serverTimestamp(adminDb),
    })
  );
  await assertFails(
    adminDb.collection("memberDirectory").doc(ALICE_UID).update({
      bigoId: "HRY-99999999",
      bigoIdLower: "hry-99999999",
      updatedAt: serverTimestamp(adminDb),
    })
  );

  // -----------------------------------------------------------------------
  // GAP 4: Unauthenticated probing of usernames and bigoIds MUST FAIL
  // -----------------------------------------------------------------------
  await assertFails(unauthDb.collection("usernames").doc("alice_hiraya").get());
  await assertFails(unauthDb.collection("bigoIds").doc(hryKey).get());
  await assertFails(unauthDb.collection("usernames").get());
  await assertFails(unauthDb.collection("bigoIds").get());
  // Authenticated single-doc get succeeds; list still denied
  await assertSucceeds(aliceDb.collection("usernames").doc("alice_hiraya").get());
  await assertSucceeds(aliceDb.collection("bigoIds").doc(hryKey).get());
  await assertFails(aliceDb.collection("usernames").get());
  await assertFails(aliceDb.collection("bigoIds").get());

  // -----------------------------------------------------------------------
  // GAP 7: Permanent identity fields & birthdate immutable for owner AND admin
  // -----------------------------------------------------------------------
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      hirayaId: "HRY-99999999",
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bigoId: "HRY-99999999",
      bigoIdLower: "hry-99999999",
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      birthdate: "1995-01-01",
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  // Admin also CANNOT modify hirayaId, bigoId, bigoIdLower, or birthdate (prevents divergence)
  const adminDivergeBatch = adminDb.batch();
  adminDivergeBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    bigoId: "HRY-11112222",
    bigoIdLower: "hry-11112222",
    updatedAt: serverTimestamp(adminDb),
  });
  adminDivergeBatch.update(adminDb.collection("memberDirectory").doc(ALICE_UID), {
    bigoId: "HRY-11112222",
    bigoIdLower: "hry-11112222",
    updatedAt: serverTimestamp(adminDb),
  });
  await assertFails(adminDivergeBatch.commit());

  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      hirayaId: "HRY-11112222",
      updatedAt: serverTimestamp(adminDb),
    })
  );
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      birthdate: "1995-01-01",
      updatedAt: serverTimestamp(adminDb),
    })
  );

  // Cross-user read of Alice's private users/{uid} (with birthdate/email) MUST FAIL
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Adding a password field on update MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      password: "should_never_be_stored",
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Storing birthdate inside public memberDirectory MUST FAIL (zero PII)
  await assertFails(
    aliceDb.collection("memberDirectory").doc(ALICE_UID).update({
      birthdate: "2000-05-14",
      updatedAt: serverTimestamp(aliceDb),
    })
  );

  // Positive check: Owner CAN still update displayName + gender normally (syncing memberDirectory)
  const validEdit = aliceDb.batch();
  validEdit.update(aliceDb.collection("users").doc(ALICE_UID), {
    displayName: "Alice S.",
    gender: "Prefer not to say",
    updatedAt: serverTimestamp(aliceDb),
    lastActive: serverTimestamp(aliceDb),
  });
  validEdit.update(aliceDb.collection("memberDirectory").doc(ALICE_UID), {
    displayName: "Alice S.",
    gender: "Prefer not to say",
    updatedAt: serverTimestamp(aliceDb),
    lastActive: serverTimestamp(aliceDb),
  });
  await assertSucceeds(validEdit.commit());

  // Public memberDirectory read contains zero birthdate/email/password
  const dirSnap = await assertSucceeds(aliceDb.collection("memberDirectory").doc(ALICE_UID).get());
  const dirData = dirSnap.data();
  assert.equal(dirData.hirayaId, hryId);
  assert.equal(dirData.birthdate, undefined);
  assert.equal(dirData.email, undefined);
  assert.equal(dirData.password, undefined);

  // -----------------------------------------------------------------------
  // GAP 6: Permanent bigoIds reservation CANNOT be updated or deleted by anyone (including admin)
  // -----------------------------------------------------------------------
  await assertFails(
    aliceDb.collection("bigoIds").doc(hryKey).update({
      uid: BOB_UID,
      updatedAt: serverTimestamp(aliceDb),
    })
  );
  await assertFails(aliceDb.collection("bigoIds").doc(hryKey).delete());
  await assertFails(bobDb.collection("bigoIds").doc(hryKey).delete());
  await assertFails(adminDb.collection("bigoIds").doc(hryKey).delete());

  // Even after admin deletes users/{uid}, bigoIds/{hryKey} stays locked permanently (no ID reuse)
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(adminDb.collection("bigoIds").doc(hryKey).delete());
  await assertFails(
    bobDb.collection("bigoIds").doc(hryKey).set({
      uid: BOB_UID,
      bigoId: hryId,
      createdAt: serverTimestamp(bobDb),
      updatedAt: serverTimestamp(bobDb),
    })
  );
});

test("Legacy pre-update accounts remain compatible after security hardening", async () => {
  const LEGACY_UID = "legacy_member_001";
  const legacyCtx = testEnv.authenticatedContext(LEGACY_UID, {
    email: "legacy@example.com",
    email_verified: true,
  });
  const adminCtx = testEnv.authenticatedContext("admin_hiraya_001", {
    email: "markanthonydelmundo20@gmail.com",
    email_verified: true,
  });
  const legacyDb = getDb(legacyCtx);
  const adminDb = getDb(adminCtx);

  // Seed legacy user WITHOUT hirayaId and WITHOUT birthdate
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = getDb(ctx);
    const ts = serverTimestamp(db);
    await db.collection("usernames").doc("legacy_one").set({
      uid: LEGACY_UID,
      username: "legacy_one",
      createdAt: ts,
    });
    await db.collection("bigoIds").doc("legacy_bigo_99").set({
      uid: LEGACY_UID,
      bigoId: "legacy_bigo_99",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(LEGACY_UID).set({
      uid: LEGACY_UID,
      email: "legacy@example.com",
      username: "legacy_one",
      usernameLower: "legacy_one",
      displayName: "Legacy Creator",
      bigoId: "legacy_bigo_99",
      bigoIdLower: "legacy_bigo_99",
      profilePicture: "",
      coverPhoto: "",
      bio: "OG member",
      familyRole: "Member",
      accountStatus: "approved",
      isMuted: false,
      socialLinks: {},
      notificationPrefs: { groupChat: true, directMessages: true, announcements: true, pushEnabled: false },
      fcmTokens: [],
      blockedUids: [],
      vipLevel: 1,
      userLevel: 5,
      xp: 250,
      isVerifiedBadge: false,
      isCreatorBadge: false,
      country: "Philippines",
      city: "Cebu",
      familyName: "HIRAYA",
      privacyPrefs: { showOnlineStatus: true, allowDmsFromEveryone: true, showGiftsReceived: true },
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
    await db.collection("memberDirectory").doc(LEGACY_UID).set({
      uid: LEGACY_UID,
      username: "legacy_one",
      usernameLower: "legacy_one",
      displayName: "Legacy Creator",
      bigoId: "legacy_bigo_99",
      bigoIdLower: "legacy_bigo_99",
      profilePicture: "",
      coverPhoto: "",
      bio: "OG member",
      familyRole: "Member",
      accountStatus: "approved",
      isMuted: false,
      socialLinks: {},
      isOnline: true,
      vipLevel: 1,
      userLevel: 5,
      xp: 250,
      isVerifiedBadge: false,
      isCreatorBadge: false,
      country: "Philippines",
      city: "Cebu",
      familyName: "HIRAYA",
      createdAt: ts,
      updatedAt: ts,
      lastActive: ts,
    });
  });

  // 1. Owner reads own legacy profile
  const ownSnap = await assertSucceeds(legacyDb.collection("users").doc(LEGACY_UID).get());
  assert.equal(ownSnap.data().bigoId, "legacy_bigo_99");
  assert.equal(ownSnap.data().hirayaId, undefined);

  // 2. Owner executes full profile edit batch (synced to memberDirectory)
  const ts1 = serverTimestamp(legacyDb);
  const fullEdit = legacyDb.batch();
  fullEdit.update(legacyDb.collection("users").doc(LEGACY_UID), {
    displayName: "Legacy Creator PH",
    bio: "Still live on HIRAYA!",
    country: "Philippines",
    city: "Davao",
    socialLinks: { instagram: "legacy_ph", tiktok: "legacy_tt" },
    notificationPrefs: { groupChat: true, directMessages: false, announcements: true, pushEnabled: true },
    privacyPrefs: { showOnlineStatus: false, allowDmsFromEveryone: true, showGiftsReceived: true },
    updatedAt: ts1,
    lastActive: ts1,
  });
  fullEdit.update(legacyDb.collection("memberDirectory").doc(LEGACY_UID), {
    displayName: "Legacy Creator PH",
    bio: "Still live on HIRAYA!",
    country: "Philippines",
    city: "Davao",
    socialLinks: { instagram: "legacy_ph", tiktok: "legacy_tt" },
    updatedAt: ts1,
    lastActive: ts1,
  });
  await assertSucceeds(fullEdit.commit());

  // 3. Owner syncs fcmTokens on users/{uid}
  const ts2 = serverTimestamp(legacyDb);
  await assertSucceeds(
    legacyDb.collection("users").doc(LEGACY_UID).update({
      fcmTokens: ["fcm_token_sample_1234567890"],
      updatedAt: ts2,
    })
  );

  // 4. Owner updates online presence on memberDirectory/{uid}
  const ts3 = serverTimestamp(legacyDb);
  await assertSucceeds(
    legacyDb.collection("memberDirectory").doc(LEGACY_UID).update({
      isOnline: false,
      lastActive: ts3,
      updatedAt: ts3,
    })
  );

  // 5. Owner performs atomic @username change (delete old lock, reserve new lock, update users + memberDirectory)
  const ts4 = serverTimestamp(legacyDb);
  const renameBatch = legacyDb.batch();
  renameBatch.delete(legacyDb.collection("usernames").doc("legacy_one"));
  renameBatch.set(legacyDb.collection("usernames").doc("legacy_renamed"), {
    uid: LEGACY_UID,
    username: "legacy_renamed",
    createdAt: ts4,
  });
  renameBatch.update(legacyDb.collection("users").doc(LEGACY_UID), {
    username: "legacy_renamed",
    usernameLower: "legacy_renamed",
    updatedAt: ts4,
    lastActive: ts4,
  });
  renameBatch.update(legacyDb.collection("memberDirectory").doc(LEGACY_UID), {
    username: "legacy_renamed",
    usernameLower: "legacy_renamed",
    updatedAt: ts4,
    lastActive: ts4,
  });
  await assertSucceeds(renameBatch.commit());

  // 6. Bootstrapped admin moderates legacy account normally (AdminRepository.adminUpdateMember fields)
  const adminTs = serverTimestamp(adminDb);
  const modBatch = adminDb.batch();
  modBatch.update(adminDb.collection("users").doc(LEGACY_UID), {
    accountStatus: "approved",
    familyRole: "Manager",
    isMuted: false,
    isVerifiedBadge: true,
    isCreatorBadge: true,
    updatedAt: adminTs,
  });
  modBatch.update(adminDb.collection("memberDirectory").doc(LEGACY_UID), {
    accountStatus: "approved",
    familyRole: "Manager",
    isMuted: false,
    isVerifiedBadge: true,
    isCreatorBadge: true,
    updatedAt: adminTs,
  });
  await assertSucceeds(modBatch.commit());

  // 7. Legacy owner CANNOT backfill arbitrary hirayaId, add birthdate, change bigoId, or delete bigoIds lock
  await assertFails(
    legacyDb.collection("users").doc(LEGACY_UID).update({
      hirayaId: "HRY-77777777",
      updatedAt: serverTimestamp(legacyDb),
    })
  );
  await assertFails(
    legacyDb.collection("users").doc(LEGACY_UID).update({
      birthdate: "1998-03-10",
      updatedAt: serverTimestamp(legacyDb),
    })
  );
  await assertFails(
    legacyDb.collection("users").doc(LEGACY_UID).update({
      bigoId: "new_legacy_id",
      bigoIdLower: "new_legacy_id",
      updatedAt: serverTimestamp(legacyDb),
    })
  );
  await assertFails(legacyDb.collection("bigoIds").doc("legacy_bigo_99").delete());
});

