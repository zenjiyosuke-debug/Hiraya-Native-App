const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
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


