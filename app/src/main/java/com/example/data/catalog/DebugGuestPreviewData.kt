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
import com.example.data.model.PkBattle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.UserAccount
import com.example.data.model.UserMissionProgress
import com.example.data.model.WalletAccount
import com.example.data.model.WalletTransaction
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
        coverPhoto = "drawable://hiraya_hero_banner_1",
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
                    themeId = "twilight",
                    backgroundId = "theme_twilight",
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
                    themeId = "harmony",
                    backgroundId = "theme_harmony",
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
                    themeId = "sing",
                    backgroundId = "theme_sing",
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
                    themeId = "olympic_games",
                    backgroundId = "theme_olympic_games",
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
}
