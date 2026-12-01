package com.example.data.catalog

import com.example.core.TimeUtils
import com.example.data.model.Announcement
import com.example.data.model.Conversation
import com.example.data.model.ConversationParticipantProfile
import com.example.data.model.DirectMessage
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.GroupMessage
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MediaComment
import com.example.data.model.MediaPost
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.NotificationItem
import com.example.data.model.MysteryPackRevealResult
import com.example.data.model.PkBattle
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.RoomDailyTaskMilestoneSnapshot
import com.example.data.model.RoomTaskAuditLog
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardHistoryEntry
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import com.example.data.model.UserMissionProgress
import com.example.data.model.WalletAccount
import com.example.data.model.WalletTransaction
import com.example.data.domain.RoomDailyTaskEngine
import com.google.firebase.Timestamp

/**
 * In-memory preview fixtures used strictly when [com.example.BuildConfig.DEBUG] is true
 * and the developer explicitly enters Debug Guest Access from [com.example.ui.screens.AuthScreen].
 * Never writes to Firebase or bypasses production authentication.
 */
object DebugGuestPreviewData {
    const val GUEST_UID = "debug_guest_hiraya"

    fun createGuestAccount(): UserAccount = UserAccount(
        uid = GUEST_UID,
        email = "guest.debug@hiraya.local",
        username = "hiraya_guest",
        usernameLower = "hiraya_guest",
        displayName = "HIRAYA Guest (Debug)",
        bigoId = "90000001",
        bigoIdLower = "90000001",
        profilePicture = "",
        coverPhoto = "drawable://hiraya_home_bg",
        bio = "Debug-only local Guest preview session for testing internal HIRAYA screens.",
        familyRole = "Member",
        accountStatus = "approved",
        vipLevel = 2,
        userLevel = 12,
        xp = 1240,
        isVerifiedBadge = true,
        isCreatorBadge = true,
        country = "Philippines",
        city = "Metro Manila",
        familyName = ""
    )

    fun sampleMembers(): List<MemberDirectoryProfile> = listOf(
        MemberDirectoryProfile(
            uid = "debug_mia",
            username = "mia_hiraya",
            usernameLower = "mia_hiraya",
            displayName = "Mia Reyes",
            bigoId = "100250026",
            bigoIdLower = "100250026",
            profilePicture = "",
            coverPhoto = "drawable://hiraya_hero_banner_1",
            bio = "Acoustic & Chill Official HIRAYA Host.",
            familyRole = "Owner",
            isOnline = true,
            vipLevel = 6,
            userLevel = 42,
            xp = 18000,
            isVerifiedBadge = true,
            isCreatorBadge = true,
            country = "Philippines",
            city = "Metro Manila",
            familyName = ""
        ),
        MemberDirectoryProfile(
            uid = "debug_liam",
            username = "liam_live",
            usernameLower = "liam_live",
            displayName = "Liam Cruz",
            bigoId = "100140882",
            bigoIdLower = "100140882",
            profilePicture = "",
            coverPhoto = "drawable://hiraya_hero_banner_2",
            bio = "Late-night Q&A & Multi-guest Talk Show Host.",
            familyRole = "Admin",
            isOnline = true,
            vipLevel = 5,
            userLevel = 38,
            xp = 14200,
            isVerifiedBadge = true,
            isCreatorBadge = true,
            country = "Philippines",
            city = "Quezon City",
            familyName = ""
        ),
        MemberDirectoryProfile(
            uid = "debug_marco",
            username = "marco_gg",
            usernameLower = "marco_gg",
            displayName = "Marco Santos",
            bigoId = "100391405",
            bigoIdLower = "100391405",
            profilePicture = "",
            coverPhoto = "drawable://hiraya_hero_banner_3",
            bio = "Competitive mobile gaming & ranked squads.",
            familyRole = "Creator",
            isOnline = true,
            vipLevel = 4,
            userLevel = 29,
            xp = 8400,
            isVerifiedBadge = true,
            isCreatorBadge = true,
            country = "Philippines",
            city = "Cebu City",
            familyName = ""
        ),
        MemberDirectoryProfile(
            uid = "debug_chloe",
            username = "chloe_sing",
            usernameLower = "chloe_sing",
            displayName = "Chloe Tan",
            bigoId = "782614935",
            bigoIdLower = "782614935",
            profilePicture = "",
            coverPhoto = "drawable://hiraya_hero_banner_4",
            bio = "Karaoke lounge host & PK event coordinator.",
            familyRole = "Manager",
            isOnline = true,
            vipLevel = 4,
            userLevel = 31,
            xp = 9500,
            isVerifiedBadge = true,
            isCreatorBadge = true,
            country = "Singapore",
            city = "Singapore",
            familyName = ""
        ),
        MemberDirectoryProfile(
            uid = "debug_noah",
            username = "noah_music",
            usernameLower = "noah_music",
            displayName = "Noah Lim",
            bigoId = "100720041",
            bigoIdLower = "100720041",
            profilePicture = "",
            bio = "Official Host · Music & Talk.",
            familyRole = "Member",
            isOnline = false,
            vipLevel = 2,
            userLevel = 19,
            xp = 3600,
            isCreatorBadge = true,
            country = "Philippines",
            city = "Makati",
            familyName = ""
        )
    )

    fun sampleLiveRooms(): List<LiveRoom> {
        val now = Timestamp.now()
        return listOf(
            LiveRoom(
                id = "debug_room_solo_1",
                title = "Manila Sunset Acoustic & Chill",
                roomType = "standard_live",
                hostUid = "debug_mia",
                hostName = "Mia Reyes",
                hostAvatar = "",
                hostBigoId = "100250026",
                maxSeats = 0,
                coverUrl = "drawable://hiraya_hero_banner_1",
                category = "Music",
                activeEventTitle = "Lucky Star Festival",
                setupConfig = LiveRoomSetupConfig(
                    themeId = "hiraya_royal",
                    backgroundId = "home_bg",
                    announcement = "Welcome to HIRAYA Debug Preview Stage!"
                ),
                diamondScore = 4280,
                heatScore = 980,
                heartCount = 342,
                peakViewers = 84,
                createdAt = now,
                updatedAt = now
            ),
            LiveRoom(
                id = "debug_room_multi_2",
                title = "Late Night Tambayan & Q&A",
                roomType = "multi_guest",
                hostUid = "debug_liam",
                hostName = "Liam Cruz",
                hostAvatar = "",
                hostBigoId = "100140882",
                maxSeats = 5,
                lockedSeats = emptyList(),
                coverUrl = "drawable://hiraya_hero_banner_2",
                category = "Chat",
                setupConfig = LiveRoomSetupConfig(
                    themeId = "hiraya_royal",
                    backgroundId = "home_bg",
                    multiGuestLayout = "asymmetric",
                    announcement = "Tap any open seat to test multi-guest join!"
                ),
                diamondScore = 2650,
                heatScore = 760,
                heartCount = 215,
                peakViewers = 52,
                createdAt = now,
                updatedAt = now
            ),
            LiveRoom(
                id = "debug_room_voice_3",
                title = "Boses ng HIRAYA Karaoke Lounge",
                roomType = "voice",
                hostUid = "debug_chloe",
                hostName = "Chloe Tan",
                hostAvatar = "",
                hostBigoId = "782614935",
                maxSeats = 9,
                coverUrl = "drawable://hiraya_hero_banner_3",
                category = "Music",
                activeEventTitle = "",
                setupConfig = LiveRoomSetupConfig(
                    themeId = "hiraya_royal",
                    backgroundId = "home_bg",
                    audioLayout = "audio_9_standard",
                    micDecorId = "crown",
                    voiceWaveId = "gold_halo"
                ),
                diamondScore = 1890,
                heatScore = 620,
                heartCount = 190,
                peakViewers = 41,
                createdAt = now,
                updatedAt = now
            ),
            LiveRoom(
                id = "debug_room_game_4",
                title = "MLBB Ranked Grind · Open Lobby",
                roomType = "game_live",
                hostUid = "debug_marco",
                hostName = "Marco Santos",
                hostAvatar = "",
                hostBigoId = "100391405",
                maxSeats = 0,
                coverUrl = "drawable://hiraya_hero_banner_4",
                category = "Gaming",
                setupConfig = LiveRoomSetupConfig(
                    themeId = "hiraya_royal",
                    backgroundId = "home_bg",
                    selectedGame = "Mobile Legends: Bang Bang"
                ),
                diamondScore = 1120,
                heatScore = 510,
                heartCount = 148,
                peakViewers = 36,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun sampleSeatsByRoom(): Map<String, List<LiveRoomSeat>> {
        val now = Timestamp.now()
        return mapOf(
            "debug_room_multi_2" to listOf(
                LiveRoomSeat(
                    id = "0",
                    roomId = "debug_room_multi_2",
                    seatIndex = 0,
                    uid = "debug_marco",
                    username = "marco_gg",
                    displayName = "Marco Santos",
                    avatarUrl = "",
                    bigoId = "100391405",
                    familyRole = "Creator",
                    isCameraOn = false,
                    isMicOn = true,
                    joinedAt = now
                ),
                LiveRoomSeat(
                    id = "1",
                    roomId = "debug_room_multi_2",
                    seatIndex = 1,
                    uid = "debug_noah",
                    username = "noah_music",
                    displayName = "Noah Lim",
                    avatarUrl = "",
                    bigoId = "100720041",
                    familyRole = "Member",
                    isCameraOn = false,
                    isMicOn = false,
                    joinedAt = now
                )
            ),
            "debug_room_voice_3" to listOf(
                LiveRoomSeat(
                    id = "0",
                    roomId = "debug_room_voice_3",
                    seatIndex = 0,
                    uid = "debug_mia",
                    username = "mia_hiraya",
                    displayName = "Mia Reyes",
                    avatarUrl = "",
                    bigoId = "100250026",
                    familyRole = "Owner",
                    isCameraOn = false,
                    isMicOn = true,
                    joinedAt = now
                )
            )
        )
    }

    fun sampleRoomMessagesByRoom(): Map<String, List<LiveRoomMessage>> {
        val now = Timestamp.now()
        return sampleLiveRooms().associate { room ->
            room.id to listOf(
                LiveRoomMessage(
                    id = "${room.id}_msg_1",
                    roomId = room.id,
                    senderUid = room.hostUid,
                    senderName = room.hostName,
                    senderAvatar = room.hostAvatar,
                    senderRole = "Host",
                    text = "Welcome to ${room.title}! (Debug preview)",
                    type = "chat",
                    createdAt = now
                )
            )
        }
    }

    fun sampleViewersFor(roomId: String): List<LiveRoomViewer> = listOf(
        LiveRoomViewer(
            uid = GUEST_UID,
            roomId = roomId,
            username = "hiraya_guest",
            displayName = "HIRAYA Guest (Debug)",
            avatarUrl = "",
            bigoId = "90000001",
            familyRole = "Member",
            userLevel = 12,
            vipLevel = 2,
            isVerifiedBadge = true
        ),
        LiveRoomViewer(
            uid = "debug_chloe",
            roomId = roomId,
            username = "chloe_sing",
            displayName = "Chloe Tan",
            avatarUrl = "",
            bigoId = "782614935",
            familyRole = "Manager",
            userLevel = 31,
            vipLevel = 4,
            isVerifiedBadge = true
        )
    )

    fun sampleDailyTaskFor(room: LiveRoom?): RoomDailyTaskDoc = RoomDailyTaskDoc(
        dateKey = TimeUtils.getManilaDateKey(),
        roomId = room?.id.orEmpty(),
        hostUid = room?.hostUid.orEmpty(),
        beansReceived = 640,
        uniqueGiversCount = 4,
        uniqueGuestsCount = 3,
        heartCount = room?.heartCount ?: 120
    )

    fun sampleFollows(): List<FollowRelation> = listOf(
        FollowRelation("f1", GUEST_UID, "debug_mia"),
        FollowRelation("f2", GUEST_UID, "debug_liam"),
        FollowRelation("f3", "debug_mia", GUEST_UID),
        FollowRelation("f4", GUEST_UID, "debug_chloe"),
        FollowRelation("f5", "debug_chloe", GUEST_UID),
        FollowRelation("f6", GUEST_UID, "debug_marco")
    )

    fun sampleMediaPosts(): List<MediaPost> {
        val now = Timestamp.now()
        return listOf(
            MediaPost(
                id = "debug_post_1",
                authorUid = "debug_mia",
                authorUsername = "mia_hiraya",
                authorDisplayName = "Mia Reyes",
                authorAvatar = "",
                authorRole = "Owner",
                caption = "Lucky Star Festival kicks off tonight! Catch our featured creators live on stage.",
                imageUrl = "drawable://hiraya_hero_banner_1",
                reactions = mapOf(
                    "debug_liam" to "heart",
                    "debug_marco" to "crown",
                    "debug_chloe" to "fire"
                ),
                commentCount = 1,
                createdAt = now
            ),
            MediaPost(
                id = "debug_post_2",
                authorUid = "debug_liam",
                authorUsername = "liam_live",
                authorDisplayName = "Liam Cruz",
                authorAvatar = "",
                authorRole = "Admin",
                caption = "Warming up for tonight's Boses ng HIRAYA acoustic session. Drop your song requests!",
                imageUrl = "drawable://hiraya_hero_banner_3",
                reactions = mapOf("debug_mia" to "clap"),
                commentCount = 0,
                createdAt = now
            )
        )
    }

    fun samplePostComments(): Map<String, List<MediaComment>> = mapOf(
        "debug_post_1" to listOf(
            MediaComment(
                id = "debug_comment_1",
                postId = "debug_post_1",
                authorUid = "debug_chloe",
                authorUsername = "chloe_sing",
                authorDisplayName = "Chloe Tan",
                authorAvatar = "",
                authorRole = "Manager",
                text = "See everyone on the main stage at 8 PM PHT!",
                createdAt = Timestamp.now()
            )
        )
    )

    fun sampleGroupMessages(): List<GroupMessage> = listOf(
        GroupMessage(
            id = "debug_gm_1",
            senderUid = "debug_mia",
            senderUsername = "mia_hiraya",
            senderDisplayName = "Mia Reyes",
            senderAvatar = "",
            senderRole = "Owner",
            text = "Welcome to HIRAYA Community Chat! You are browsing in Debug Guest preview mode.",
            createdAt = Timestamp.now()
        ),
        GroupMessage(
            id = "debug_gm_2",
            senderUid = "debug_liam",
            senderUsername = "liam_live",
            senderDisplayName = "Liam Cruz",
            senderAvatar = "",
            senderRole = "Admin",
            text = "All multi-guest & voice rooms are open for UI testing.",
            createdAt = Timestamp.now()
        )
    )

    fun sampleConversations(): Pair<List<Conversation>, Map<String, List<DirectMessage>>> {
        val convId = listOf(GUEST_UID, "debug_mia").sorted().joinToString("_")
        val now = Timestamp.now()
        val conv = Conversation(
            id = convId,
            participantUids = listOf(GUEST_UID, "debug_mia"),
            participantProfiles = mapOf(
                GUEST_UID to ConversationParticipantProfile(
                    uid = GUEST_UID,
                    username = "hiraya_guest",
                    displayName = "HIRAYA Guest (Debug)",
                    avatar = "",
                    role = "Member"
                ),
                "debug_mia" to ConversationParticipantProfile(
                    uid = "debug_mia",
                    username = "mia_hiraya",
                    displayName = "Mia Reyes",
                    avatar = "",
                    role = "Owner"
                )
            ),
            lastMessage = "Welcome to HIRAYA! Enjoy testing the internal screens.",
            lastSenderUid = "debug_mia",
            unreadCounts = mapOf(GUEST_UID to 1),
            createdAt = now,
            updatedAt = now
        )
        val msgs = listOf(
            DirectMessage(
                id = "debug_dm_1",
                participantUids = listOf(GUEST_UID, "debug_mia"),
                senderUid = "debug_mia",
                text = "Welcome to HIRAYA! Enjoy testing the internal screens.",
                createdAt = now
            )
        )
        return listOf(conv) to mapOf(convId to msgs)
    }

    fun sampleAnnouncements(): List<Announcement> = listOf(
        Announcement(
            id = "debug_ann_1",
            title = "Debug Guest Access Active",
            body = "You are previewing HIRAYA offline/in-memory without Google Sign-In. Actions stay local to this session.",
            category = "system",
            pinned = true,
            authorUid = "debug_mia",
            authorName = "Mia Reyes",
            authorRole = "Owner",
            createdAt = Timestamp.now()
        )
    )

    fun sampleNotifications(): List<NotificationItem> = listOf(
        NotificationItem(
            id = "debug_notif_1",
            recipientUid = GUEST_UID,
            senderUid = "debug_mia",
            type = "live_start",
            title = "Mia Reyes is LIVE now!",
            body = "Manila Sunset Acoustic & Chill",
            linkSection = "live",
            linkTargetId = "debug_room_solo_1",
            read = false,
            createdAt = Timestamp.now()
        )
    )

    fun sampleWallet(): WalletAccount = WalletAccount(
        uid = GUEST_UID,
        diamondBalance = 5000,
        earningsDiamonds = 1200,
        totalRecharged = 5000,
        totalSpent = 350,
        updatedAtIso = TimeUtils.nowIso()
    )

    fun sampleWalletTransactions(): List<WalletTransaction> = listOf(
        WalletTransaction(
            id = "debug_tx_1",
            uid = GUEST_UID,
            type = "recharge",
            amountDiamonds = 5000,
            amountPhp = 2000,
            title = "Debug Preview Balance",
            createdAtIso = TimeUtils.nowIso()
        )
    )

    fun sampleGiftTransactions(): List<GiftTransaction> = listOf(
        GiftTransaction(
            id = "debug_gift_1",
            senderUid = GUEST_UID,
            senderName = "HIRAYA Guest (Debug)",
            receiverUid = "debug_mia",
            receiverName = "Mia Reyes",
            roomId = "debug_room_solo_1",
            giftId = "gift_crown",
            giftName = "HIRAYA Crown",
            giftIcon = "\uD83D\uDC51",
            diamondCost = 700,
            creatorShare = 500,
            status = "completed",
            txType = "gift",
            createdAtIso = TimeUtils.nowIso()
        )
    )

    fun sampleUserMissions(): List<UserMissionProgress> = listOf(
        UserMissionProgress(
            id = "${GUEST_UID}_daily_live_watch",
            uid = GUEST_UID,
            missionId = "daily_live_watch",
            progress = 30,
            claimed = false,
            rewardXp = 120
        ),
        UserMissionProgress(
            id = "${GUEST_UID}_daily_send_gifts",
            uid = GUEST_UID,
            missionId = "daily_send_gifts",
            progress = 1,
            claimed = false,
            rewardXp = 250
        )
    )

    fun samplePkBattles(): List<PkBattle> = listOf(
        PkBattle(
            id = "debug_pk_1",
            challengerRoomId = "debug_room_solo_1",
            challengerUid = "debug_mia",
            challengerName = "Mia Reyes",
            challengerAvatar = "",
            challengerScore = 2400,
            opponentRoomId = "debug_room_multi_2",
            opponentUid = "debug_liam",
            opponentName = "Liam Cruz",
            opponentAvatar = "",
            opponentScore = 2150,
            status = "active",
            durationSec = 180,
            startedAtMs = System.currentTimeMillis() - 45_000L,
            endsAtMs = System.currentTimeMillis() + 135_000L
        )
    )

    fun sampleRoomTaskConfig(): RoomDailyTaskConfig = RoomDailyTaskConfig()

    fun sampleRoomTaskCyclesByRoom(): Map<String, List<RoomDailyTaskCycle>> {
        val nowMs = System.currentTimeMillis()
        val window = RoomDailyTaskEngine.computeCycleWindow(nowMs = nowMs)
        val prevWindow = RoomDailyTaskEngine.computeCycleWindow(nowMs = nowMs - 86_400_000L)
        val multiRoom = sampleLiveRooms().first { it.id == "debug_room_multi_2" }
        val voiceRoom = sampleLiveRooms().first { it.id == "debug_room_voice_3" }

        val multiToday = RoomDailyTaskCycle(
            roomId = multiRoom.id,
            dateKey = window.dateKey,
            hostUid = multiRoom.hostUid,
            roomType = multiRoom.roomType,
            totalPoints = 1480,
            beansPoints = 1475,
            micPoints = 2,
            giverPoints = 3,
            beansReceived = 1475,
            uniqueGiversCount = 3,
            uniqueGuestsCount = 2,
            heartCount = 215,
            currentLevel = 1,
            completedMilestones = listOf(1),
            milestoneStates = mapOf(
                "1" to RoomDailyTaskMilestoneSnapshot(
                    level = 1,
                    threshold = 1_000,
                    completed = true,
                    completedAtMs = nowMs - 1_800_000L,
                    eligibleContributorUids = listOf(GUEST_UID, "debug_marco", "debug_chloe")
                ),
                "2" to RoomDailyTaskMilestoneSnapshot(
                    level = 2,
                    threshold = 5_000,
                    completed = false
                )
            ),
            regularTaskProgress = mapOf(
                "task_beans_500" to 1475,
                "task_mic_3" to 2,
                "task_givers_5" to 3
            ),
            regularTaskCompletions = mapOf(
                "task_beans_500" to 1,
                "task_mic_3" to 0,
                "task_givers_5" to 1
            ),
            cycleStartAtMs = window.cycleStartAtMs,
            cycleEndAtMs = window.cycleEndAtMs,
            expiresAtMs = window.expiresAtMs,
            updatedAtMs = nowMs
        )

        val multiPrev = RoomDailyTaskCycle(
            roomId = multiRoom.id,
            dateKey = prevWindow.dateKey,
            hostUid = multiRoom.hostUid,
            roomType = multiRoom.roomType,
            totalPoints = 5420,
            beansPoints = 5412,
            micPoints = 4,
            giverPoints = 4,
            beansReceived = 5412,
            uniqueGiversCount = 4,
            uniqueGuestsCount = 4,
            heartCount = 410,
            currentLevel = 2,
            completedMilestones = listOf(1, 2),
            milestoneStates = mapOf(
                "1" to RoomDailyTaskMilestoneSnapshot(
                    level = 1,
                    threshold = 1_000,
                    completed = true,
                    completedAtMs = nowMs - 90_000_000L,
                    eligibleContributorUids = listOf(GUEST_UID, "debug_marco")
                ),
                "2" to RoomDailyTaskMilestoneSnapshot(
                    level = 2,
                    threshold = 5_000,
                    completed = true,
                    completedAtMs = nowMs - 88_000_000L,
                    eligibleContributorUids = listOf(GUEST_UID, "debug_marco")
                )
            ),
            cycleStartAtMs = prevWindow.cycleStartAtMs,
            cycleEndAtMs = prevWindow.cycleEndAtMs,
            expiresAtMs = nowMs + 36_000_000L,
            updatedAtMs = nowMs - 87_000_000L
        )

        val voiceToday = RoomDailyTaskCycle(
            roomId = voiceRoom.id,
            dateKey = window.dateKey,
            hostUid = voiceRoom.hostUid,
            roomType = voiceRoom.roomType,
            totalPoints = 820,
            beansPoints = 816,
            micPoints = 2,
            giverPoints = 2,
            beansReceived = 816,
            uniqueGiversCount = 2,
            uniqueGuestsCount = 2,
            heartCount = 190,
            currentLevel = 0,
            regularTaskProgress = mapOf(
                "task_beans_500" to 816,
                "task_mic_3" to 2,
                "task_givers_5" to 2
            ),
            regularTaskCompletions = mapOf(
                "task_beans_500" to 1,
                "task_mic_3" to 0,
                "task_givers_5" to 0
            ),
            cycleStartAtMs = window.cycleStartAtMs,
            cycleEndAtMs = window.cycleEndAtMs,
            expiresAtMs = window.expiresAtMs,
            updatedAtMs = nowMs
        )

        return mapOf(
            multiRoom.id to listOf(multiToday, multiPrev),
            voiceRoom.id to listOf(voiceToday)
        )
    }

    fun sampleRoomContributorsByRoom(): Map<String, List<RoomDailyTaskContributor>> {
        val nowMs = System.currentTimeMillis()
        val dateKey = RoomDailyTaskEngine.computeCycleWindow(nowMs = nowMs).dateKey
        return mapOf(
            "debug_room_multi_2" to listOf(
                RoomDailyTaskContributor(
                    uid = GUEST_UID,
                    roomId = "debug_room_multi_2",
                    dateKey = dateKey,
                    displayName = "HIRAYA Guest (Debug)",
                    beansSent = 850,
                    beansPoints = 850,
                    micPoints = 1,
                    giverPoints = 1,
                    totalPoints = 852,
                    joinedMic = true,
                    sentGift = true,
                    lastContributionAtMs = nowMs - 300_000L
                ),
                RoomDailyTaskContributor(
                    uid = "debug_marco",
                    roomId = "debug_room_multi_2",
                    dateKey = dateKey,
                    displayName = "Marco Santos",
                    beansSent = 425,
                    beansPoints = 425,
                    micPoints = 1,
                    giverPoints = 1,
                    totalPoints = 427,
                    joinedMic = true,
                    sentGift = true,
                    lastContributionAtMs = nowMs - 600_000L
                ),
                RoomDailyTaskContributor(
                    uid = "debug_chloe",
                    roomId = "debug_room_multi_2",
                    dateKey = dateKey,
                    displayName = "Chloe Tan",
                    beansSent = 200,
                    beansPoints = 200,
                    micPoints = 0,
                    giverPoints = 1,
                    totalPoints = 201,
                    joinedMic = false,
                    sentGift = true,
                    lastContributionAtMs = nowMs - 900_000L
                )
            ),
            "debug_room_voice_3" to listOf(
                RoomDailyTaskContributor(
                    uid = "debug_mia",
                    roomId = "debug_room_voice_3",
                    dateKey = dateKey,
                    displayName = "Mia Reyes",
                    beansSent = 616,
                    beansPoints = 616,
                    micPoints = 1,
                    giverPoints = 1,
                    totalPoints = 618,
                    joinedMic = true,
                    sentGift = true,
                    lastContributionAtMs = nowMs - 400_000L
                ),
                RoomDailyTaskContributor(
                    uid = GUEST_UID,
                    roomId = "debug_room_voice_3",
                    dateKey = dateKey,
                    displayName = "HIRAYA Guest (Debug)",
                    beansSent = 200,
                    beansPoints = 200,
                    micPoints = 1,
                    giverPoints = 1,
                    totalPoints = 202,
                    joinedMic = true,
                    sentGift = true,
                    lastContributionAtMs = nowMs - 500_000L
                )
            )
        )
    }

    fun sampleInventory(): List<UserInventoryItem> {
        val nowMs = System.currentTimeMillis()
        return listOf(
            UserInventoryItem(
                id = "heat_torch_free",
                uid = GUEST_UID,
                itemId = "heat_torch_free",
                name = "Free Heat Torch",
                itemType = RoomTaskRewardTypes.FREE_HEAT_GIFT,
                rarity = RoomTaskRarity.COMMON,
                icon = "\uD83D\uDD25",
                quantity = 3,
                isEquipped = false,
                isTemporary = false,
                sourceLabel = "Room Daily Task Starter",
                acquiredAtMs = nowMs - 86_400_000L,
                updatedAtMs = nowMs - 86_400_000L
            ),
            UserInventoryItem(
                id = "frame_violet_halo",
                uid = GUEST_UID,
                itemId = "frame_violet_halo",
                name = "Violet Halo Frame",
                itemType = RoomTaskRewardTypes.AVATAR_FRAME,
                rarity = RoomTaskRarity.EPIC,
                icon = "\uD83C\uDF1F",
                quantity = 1,
                isEquipped = true,
                isTemporary = true,
                expiresAtMs = nowMs + 48 * 3_600_000L,
                sourceLabel = "Lv.1 Bronze Mystery Pack",
                acquiredAtMs = nowMs - 3_600_000L,
                updatedAtMs = nowMs - 3_600_000L
            )
        )
    }

    fun sampleRewardHistory(): List<RoomTaskRewardHistoryEntry> = listOf(
        RoomTaskRewardHistoryEntry(
            id = "hist_preview_1",
            uid = GUEST_UID,
            roomId = "debug_room_multi_2",
            roomTitle = "Late Night Tambayan & Q&A",
            dateKey = RoomDailyTaskEngine.computeCycleWindow().dateKey,
            claimKind = "contributor_milestone",
            milestoneLevel = 1,
            rewardTitle = "Violet Halo Frame (48h)",
            rewardType = RoomTaskRewardTypes.AVATAR_FRAME,
            rarity = RoomTaskRarity.EPIC,
            mysteryPackTier = "bronze",
            quantity = 1,
            claimedAtMs = System.currentTimeMillis() - 3_600_000L
        )
    )

    fun sampleAuditLogs(): List<RoomTaskAuditLog> = listOf(
        RoomTaskAuditLog(
            id = "rtlog_preview_1",
            action = "config_update",
            roomId = "",
            dateKey = "",
            reason = "Initialized HIRAYA Room Daily Task defaults (Asia/Manila 00:00 reset)",
            actorUid = "debug_mia",
            actorName = "Mia Reyes",
            createdAtMs = System.currentTimeMillis() - 7_200_000L
        )
    )

    fun sampleRankingSnapshots(): List<com.example.data.model.RankingSnapshot> {
        val nowMs = System.currentTimeMillis()
        val prevDay = TimeUtils.previousUtcRankingWindow("daily", nowMs)
        val prevWeek = TimeUtils.previousUtcRankingWindow("weekly", nowMs)
        val prevMonth = TimeUtils.previousUtcRankingWindow("monthly", nowMs)
        val roomWinners = listOf(
            com.example.data.model.RankingHistoryWinner(
                rank = 1,
                entryType = "room",
                uid = "debug_mia",
                username = "mia_hiraya",
                displayName = "Manila Sunset Acoustic & Chill",
                roomId = "debug_room_solo_1",
                roomName = "Manila Sunset Acoustic & Chill",
                roomThumbnail = "drawable://hiraya_hero_banner_1",
                hostUid = "debug_mia",
                hostName = "Mia Reyes",
                score = 845
            ),
            com.example.data.model.RankingHistoryWinner(
                rank = 2,
                entryType = "room",
                uid = "debug_liam",
                username = "liam_live",
                displayName = "Late Night Tambayan & Q&A",
                roomId = "debug_room_multi_2",
                roomName = "Late Night Tambayan & Q&A",
                roomThumbnail = "drawable://hiraya_hero_banner_2",
                hostUid = "debug_liam",
                hostName = "Liam Cruz",
                score = 720
            ),
            com.example.data.model.RankingHistoryWinner(
                rank = 3,
                entryType = "room",
                uid = "debug_chloe",
                username = "chloe_sing",
                displayName = "Boses ng HIRAYA Karaoke Lounge",
                roomId = "debug_room_voice_3",
                roomName = "Boses ng HIRAYA Karaoke Lounge",
                roomThumbnail = "drawable://hiraya_hero_banner_3",
                hostUid = "debug_chloe",
                hostName = "Chloe Tan",
                score = 610
            )
        )
        val richWinners = listOf(
            com.example.data.model.RankingHistoryWinner(
                rank = 1,
                entryType = "user",
                uid = GUEST_UID,
                username = "hiraya_guest",
                displayName = "HIRAYA Guest (Debug)",
                score = 1850,
                diamondsSpent = 1850
            ),
            com.example.data.model.RankingHistoryWinner(
                rank = 2,
                entryType = "user",
                uid = "debug_marco",
                username = "marco_gg",
                displayName = "Marco Santos",
                score = 1200,
                diamondsSpent = 1200
            )
        )
        return listOf(
            com.example.data.model.RankingSnapshot(
                id = "room_daily_${prevDay.periodKey}",
                periodDocId = "room_daily_${prevDay.periodKey}",
                category = "room",
                period = "daily",
                periodKey = prevDay.periodKey,
                periodLabel = prevDay.dateRangeLabel,
                startsAtMs = prevDay.startsAtMs,
                endsAtMs = prevDay.endsAtMs,
                winners = roomWinners,
                allEntries = roomWinners + com.example.data.model.RankingHistoryWinner(
                    rank = 4,
                    entryType = "room",
                    uid = "debug_marco",
                    username = "marco_gg",
                    displayName = "MLBB Ranked Grind · Open Lobby",
                    roomId = "debug_room_game_4",
                    roomName = "MLBB Ranked Grind · Open Lobby",
                    roomThumbnail = "drawable://hiraya_hero_banner_4",
                    hostUid = "debug_marco",
                    hostName = "Marco Santos",
                    score = 485
                ),
                totalParticipants = 4,
                totalScore = 2660,
                finalizedAtIso = TimeUtils.nowIso()
            ),
            com.example.data.model.RankingSnapshot(
                id = "popularity_weekly_${prevWeek.periodKey}",
                periodDocId = "popularity_weekly_${prevWeek.periodKey}",
                category = "popularity",
                period = "weekly",
                periodKey = prevWeek.periodKey,
                periodLabel = prevWeek.dateRangeLabel,
                startsAtMs = prevWeek.startsAtMs,
                endsAtMs = prevWeek.endsAtMs,
                winners = roomWinners.map { it.copy(displayName = it.hostName) },
                allEntries = (roomWinners + com.example.data.model.RankingHistoryWinner(
                    rank = 4,
                    entryType = "room",
                    uid = "debug_marco",
                    username = "marco_gg",
                    displayName = "Marco Santos",
                    roomId = "debug_room_game_4",
                    roomName = "MLBB Ranked Grind · Open Lobby",
                    roomThumbnail = "drawable://hiraya_hero_banner_4",
                    hostUid = "debug_marco",
                    hostName = "Marco Santos",
                    score = 485
                )).map { it.copy(displayName = it.hostName) },
                totalParticipants = 4,
                totalScore = 2660,
                finalizedAtIso = TimeUtils.nowIso()
            ),
            com.example.data.model.RankingSnapshot(
                id = "rich_monthly_${prevMonth.periodKey}",
                periodDocId = "rich_monthly_${prevMonth.periodKey}",
                category = "rich",
                period = "monthly",
                periodKey = prevMonth.periodKey,
                periodLabel = prevMonth.dateRangeLabel,
                startsAtMs = prevMonth.startsAtMs,
                endsAtMs = prevMonth.endsAtMs,
                winners = richWinners,
                allEntries = richWinners,
                totalParticipants = 2,
                totalScore = 3050,
                finalizedAtIso = TimeUtils.nowIso()
            )
        )
    }

    fun sampleRankingBadges(): List<com.example.data.model.RankingBadge> {
        val nowMs = System.currentTimeMillis()
        val prevMonth = TimeUtils.previousUtcRankingWindow("monthly", nowMs)
        return listOf(
            com.example.data.model.RankingBadge(
                id = "badge_rich_monthly_${prevMonth.periodKey}_$GUEST_UID",
                uid = GUEST_UID,
                badgeKey = "rich_champion_top1",
                label = "Top 1 Global Rich Rank",
                category = "rich",
                period = "monthly",
                periodKey = prevMonth.periodKey,
                rank = 1,
                isPermanent = false,
                expiresAtMs = nowMs + 7 * 86_400_000L,
                awardedAtIso = TimeUtils.nowIso()
            )
        )
    }
}

