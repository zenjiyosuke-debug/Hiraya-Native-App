package com.example

import com.example.core.TimeUtils
import com.example.data.domain.GlobalRankingEngine
import com.example.data.domain.LiveDiscoveryEngine
import com.example.data.model.DiscoveryCategory
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingScoreBreakdown
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.WalletAccount
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class GlobalRankingSystemTest {

    // 2025-06-15T12:00:00.000Z — comfortably inside a single UTC day, week, and month
    private val fixedNowMs = 1_749_988_800_000L
    private val defaultRules = RankingRulesConfig()

    private fun isoAt(ms: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(ms))
    }

    private fun activeRoom(
        id: String,
        hostUid: String,
        hostName: String,
        title: String,
        isActive: Boolean = true,
        peakViewers: Int = 12,
        heartCount: Int = 80,
        heatScore: Int = 120,
        diamondScore: Int = 0,
        category: String = "Music",
        createdMinutesAgo: Long = 20L
    ): LiveRoom = LiveRoom(
        id = id,
        title = title,
        roomType = "standard_live",
        hostUid = hostUid,
        hostName = hostName,
        hostAvatar = "avatar_$hostUid",
        coverUrl = "cover_$id",
        isActive = isActive,
        category = category,
        diamondScore = diamondScore,
        heatScore = heatScore,
        heartCount = heartCount,
        peakViewers = peakViewers,
        setupConfig = LiveRoomSetupConfig(announcement = "Welcome to $title"),
        createdAt = Timestamp(Date(fixedNowMs - createdMinutesAgo * 60_000L))
    )

    private fun gift(
        id: String,
        senderUid: String,
        senderName: String,
        receiverUid: String,
        receiverName: String,
        roomId: String,
        diamondCost: Int,
        creatorShare: Int,
        status: String = "completed",
        txType: String = "gift",
        offsetMs: Long = -60_000L
    ): GiftTransaction = GiftTransaction(
        id = id,
        senderUid = senderUid,
        senderName = senderName,
        receiverUid = receiverUid,
        receiverName = receiverName,
        roomId = roomId,
        giftId = "gift_crown",
        giftName = "HIRAYA Crown",
        diamondCost = diamondCost,
        creatorShare = creatorShare,
        status = status,
        txType = txType,
        createdAtIso = isoAt(fixedNowMs + offsetMs)
    )

    @Test
    fun `01 only three global ranking categories exist and no regional category resolves`() {
        val categories = GlobalRankCategory.entries
        assertEquals(3, categories.size)
        assertEquals(
            listOf(GlobalRankCategory.ROOM, GlobalRankCategory.POPULARITY, GlobalRankCategory.RICH),
            categories
        )
        assertEquals(GlobalRankCategory.ROOM, GlobalRankCategory.fromId("room"))
        assertEquals(GlobalRankCategory.POPULARITY, GlobalRankCategory.fromId("popularity"))
        assertEquals(GlobalRankCategory.RICH, GlobalRankCategory.fromId("rich"))
        assertEquals(GlobalRankCategory.ROOM, GlobalRankCategory.fromId("region_room"))
        assertEquals(GlobalRankCategory.ROOM, GlobalRankCategory.fromId("country"))
        assertEquals(GlobalRankCategory.ROOM, GlobalRankCategory.fromId("ncr"))
    }

    @Test
    fun `01b global ranking periods support only Hours, Daily, and Weekly without Monthly`() {
        val periods = RankingPeriod.entries
        assertEquals(3, periods.size)
        assertEquals(listOf(RankingPeriod.HOURLY, RankingPeriod.DAILY, RankingPeriod.WEEKLY), periods)
        assertEquals(listOf("hourly", "daily", "weekly"), periods.map { it.value })
        assertEquals(listOf("Hours", "Daily", "Weekly"), periods.map { it.label })
        assertFalse(periods.any { it.value == "monthly" || it.label.equals("Monthly", ignoreCase = true) })
    }

    @Test
    fun `01c utc ranking windows format hourly, daily, and iso weekly keys in UTC`() {
        // 2025-06-15T12:25:00.000Z
        val midDayMs = fixedNowMs + 25 * 60_000L
        val hourly = TimeUtils.computeUtcRankingWindow(RankingPeriod.HOURLY.value, midDayMs)
        assertEquals("hourly", hourly.periodValue)
        assertEquals("2025-06-15-12", hourly.periodKey)
        assertEquals(fixedNowMs, hourly.startsAtMs)
        assertEquals(fixedNowMs + 3_600_000L, hourly.endsAtMs)

        val daily = TimeUtils.computeUtcRankingWindow(RankingPeriod.DAILY.value, midDayMs)
        assertEquals("daily", daily.periodValue)
        assertEquals("2025-06-15", daily.periodKey)

        val weekly = TimeUtils.computeUtcRankingWindow(RankingPeriod.WEEKLY.value, midDayMs)
        assertEquals("weekly", weekly.periodValue)
        assertEquals("2025-W24", weekly.periodKey)

        // ISO week-year boundary: 2024-12-30T20:00:00Z (UTC) belongs to 2025-W01
        val isoBoundaryFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val boundaryMs = isoBoundaryFmt.parse("2024-12-30T20:00:00Z")!!.time
        assertEquals("2024-12-30-20", TimeUtils.computeUtcRankingWindow("hourly", boundaryMs).periodKey)
        assertEquals("2024-12-30", TimeUtils.computeUtcRankingWindow("daily", boundaryMs).periodKey)
        assertEquals("2025-W01", TimeUtils.computeUtcRankingWindow("weekly", boundaryMs).periodKey)
    }

    @Test
    fun `02 room rank uses exact actual Beans earned in each room and preserves ended rooms in period`() {
        val room1 = activeRoom(
            id = "room_1",
            hostUid = "h1",
            hostName = "Luna",
            title = "Midnight Acoustic",
            isActive = true,
            peakViewers = 24,
            heartCount = 240
        )
        val room2Ended = activeRoom(
            id = "room_2",
            hostUid = "h2",
            hostName = "Marco",
            title = "Earlier Stream",
            isActive = false,
            peakViewers = 5,
            heartCount = 10
        )
        val gifts = listOf(
            // Room 1: 500 + 350 = 850 Beans
            gift("tx_1", "u_a", "Alice", "h1", "Luna", "room_1", diamondCost = 700, creatorShare = 500),
            gift("tx_2", "u_b", "Bob", "h1", "Luna", "room_1", diamondCost = 500, creatorShare = 350),
            // Room 2 (ended earlier today): 1050 Beans
            gift("tx_3", "u_a", "Alice", "h2", "Marco", "room_2", diamondCost = 1500, creatorShare = 1050),
            // Direct profile gift (no roomId) must NOT count in Room Rank
            gift("tx_4", "u_a", "Alice", "h1", "Luna", "", diamondCost = 700, creatorShare = 500)
        )

        val entries = GlobalRankingEngine.computeRoomRankEntries(
            rooms = listOf(room1, room2Ended),
            giftTransactions = gifts,
            rules = defaultRules,
            period = RankingPeriod.DAILY,
            nowMs = fixedNowMs
        )

        assertEquals(2, entries.size)
        assertEquals("room_2", entries[0].roomId)
        assertEquals(1050, entries[0].score)
        assertEquals(1050, entries[0].beansEarned)
        assertFalse(entries[0].roomIsActive)

        assertEquals("room_1", entries[1].roomId)
        assertEquals(850, entries[1].score)
        assertEquals(850, entries[1].beansEarned)
        assertTrue(entries[1].roomIsActive)
        assertEquals("Midnight Acoustic", entries[1].roomName)
        assertEquals("Luna", entries[1].hostName)
        assertEquals("cover_room_1", entries[1].roomThumbnail)
    }

    @Test
    fun `03 scores never decay over time within the same ranking period`() {
        val room = activeRoom(
            id = "room_stable",
            hostUid = "h1",
            hostName = "Luna",
            title = "Stable Stage",
            createdMinutesAgo = 5L
        )
        val gifts = listOf(
            gift("tx_1", "u_a", "Alice", "h1", "Luna", "room_stable", diamondCost = 700, creatorShare = 500)
        )
        val fourHoursLaterMs = fixedNowMs + 4L * 3_600_000L

        val roomNow = GlobalRankingEngine.computeRoomRankEntries(listOf(room), gifts, nowMs = fixedNowMs)
        val roomLater = GlobalRankingEngine.computeRoomRankEntries(listOf(room), gifts, nowMs = fourHoursLaterMs)
        assertEquals(500, roomNow.first().score)
        assertEquals(roomNow.first().score, roomLater.first().score)

        val popNow = GlobalRankingEngine.computePopularityRankEntries(listOf(room), gifts, nowMs = fixedNowMs)
        val popLater = GlobalRankingEngine.computePopularityRankEntries(listOf(room), gifts, nowMs = fourHoursLaterMs)
        assertEquals(500, popNow.first().score)
        assertEquals(popNow.first().score, popLater.first().score)
    }

    @Test
    fun `04 popularity rank aggregates host total actual Beans earned across rooms and gifts`() {
        val h1RoomA = activeRoom(id = "r_h1_a", hostUid = "h1", hostName = "Host One", title = "Morning", isActive = false)
        val h1RoomB = activeRoom(id = "r_h1_b", hostUid = "h1", hostName = "Host One", title = "Night", isActive = true)
        val h2Room = activeRoom(id = "r_h2", hostUid = "h2", hostName = "Host Two", title = "Afternoon", isActive = true)

        val gifts = listOf(
            // Host 1 earned 500 in Room A + 700 in Room B + 100 direct = 1300 Beans total
            gift("tx_h1_1", "u1", "Fan1", "h1", "Host One", "r_h1_a", diamondCost = 700, creatorShare = 500),
            gift("tx_h1_2", "u2", "Fan2", "h1", "Host One", "r_h1_b", diamondCost = 1000, creatorShare = 700),
            gift("tx_h1_3", "u3", "Fan3", "h1", "Host One", "", diamondCost = 140, creatorShare = 100),
            // Host 2 earned 900 in Room 2
            gift("tx_h2_1", "u1", "Fan1", "h2", "Host Two", "r_h2", diamondCost = 1280, creatorShare = 900)
        )

        val popEntries = GlobalRankingEngine.computePopularityRankEntries(
            rooms = listOf(h1RoomA, h1RoomB, h2Room),
            giftTransactions = gifts,
            period = RankingPeriod.DAILY,
            nowMs = fixedNowMs
        )

        assertEquals(2, popEntries.size)
        assertEquals("h1", popEntries[0].uid)
        assertEquals("host", popEntries[0].entryType)
        assertEquals(1300, popEntries[0].score)
        assertEquals(1300, popEntries[0].beansEarned)
        assertEquals("r_h1_b", popEntries[0].roomId)
        assertTrue(popEntries[0].roomIsActive)

        assertEquals("h2", popEntries[1].uid)
        assertEquals(900, popEntries[1].score)
        assertEquals(900, popEntries[1].beansEarned)
    }

    @Test
    fun `05 higher room and popularity ranks boost discover visibility with accurate top badges and deduplication`() {
        val rooms = (1..6).map { i ->
            activeRoom(
                id = "room_$i",
                hostUid = "host_$i",
                hostName = "Creator $i",
                title = "Stage $i",
                peakViewers = if (i == 1) 40 else 10,
                heartCount = 100,
                createdMinutesAgo = if (i == 6) 5L else 40L
            )
        }
        // Include a duplicate room entry to ensure Discover never emits duplicates
        val roomsWithDuplicate = rooms + rooms.first()

        val members = rooms.associate { r ->
            r.hostUid to MemberDirectoryProfile(
                uid = r.hostUid,
                username = "user_${r.hostUid}",
                displayName = r.hostName,
                userLevel = if (r.hostUid == "host_6") 4 else 45
            )
        }
        val gifts = listOf(
            gift("tx_top", "u_vip", "VIP", "host_1", "Creator 1", "room_1", diamondCost = 5000, creatorShare = 3500),
            gift("tx_mid", "u_fan", "Fan", "host_2", "Creator 2", "room_2", diamondCost = 700, creatorShare = 500),
            gift("tx_third", "u_sup", "Supporter", "host_4", "Creator 4", "room_4", diamondCost = 300, creatorShare = 200)
        )
        val telemetry = mapOf(
            "room_6" to RoomTelemetrySnapshot(
                roomId = "room_6",
                qualifiedWatchMinutes = 8,
                uniqueQualifiedViewers = 8,
                genuineInteractions = 24
            )
        )

        val feed = LiveDiscoveryEngine.rankDiscoveryFeed(
            rooms = roomsWithDuplicate,
            currentUid = "viewer_me",
            followedHostUids = setOf("host_3"),
            preferredCategories = setOf("Music"),
            activeCategory = DiscoveryCategory.ALL,
            giftTransactions = gifts,
            telemetryByRoom = telemetry,
            memberByUid = members,
            rules = defaultRules,
            nowMs = fixedNowMs
        )

        assertEquals(6, feed.size)
        assertEquals(6, feed.map { it.room.id }.toSet().size)

        val byId = feed.associateBy { it.room.id }
        // Only the 3 rooms with verified Beans earned in the active UTC daily period carry Top 1-3 rank positions
        assertEquals(1, byId["room_1"]?.rankPosition)
        assertEquals(3500, byId["room_1"]?.popularityScore)
        assertEquals(2, byId["room_2"]?.rankPosition)
        assertEquals(500, byId["room_2"]?.popularityScore)
        assertEquals(3, byId["room_4"]?.rankPosition)
        assertEquals(200, byId["room_4"]?.popularityScore)

        // Unranked/emerging rooms never get fabricated Top 1-3 badges or Beans
        assertEquals(null, byId["room_3"]?.rankPosition)
        assertEquals(0, byId["room_3"]?.popularityScore)
        assertEquals(null, byId["room_5"]?.rankPosition)
        assertEquals(null, byId["room_6"]?.rankPosition)

        // Top 3 ranked rooms appear within top positions and score higher than unranked peers of same affinity
        val top3Indices = listOf("room_1", "room_2", "room_4").map { id -> feed.indexOfFirst { it.room.id == id } }
        assertTrue(top3Indices.all { it in 0..4 })
        assertTrue(byId["room_1"]!!.discoveryScore > byId["room_5"]!!.discoveryScore)
    }

    @Test
    fun `06 transaction integrity enforces deduplication, period bounds, and reversal exclusion`() {
        val window = TimeUtils.computeUtcRankingWindow("daily", fixedNowMs)
        val txs = listOf(
            gift("tx_1", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 700, creatorShare = 500, status = "completed"),
            gift("tx_1", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 700, creatorShare = 500, status = "completed"), // duplicate tx.id
            gift("tx_2", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 200, creatorShare = 140, status = "failed"),
            gift("tx_3", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 300, creatorShare = 210, status = "refunded"),
            gift("tx_4", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 400, creatorShare = 280, status = "canceled"),
            gift("tx_5", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 600, creatorShare = 420, status = "reversed"),
            gift("tx_6", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 700, creatorShare = 500, status = "pending"),
            gift(
                "tx_old",
                "u_a",
                "Alice",
                "h1",
                "Host1",
                "room_1",
                diamondCost = 999,
                creatorShare = 700,
                status = "completed",
                offsetMs = -(fixedNowMs - window.startsAtMs) - 3_600_000L // prior UTC day
            ),
            gift("tx_b1", "u_b", "Bob", "h1", "Host1", "room_1", diamondCost = 1000, creatorShare = 700, status = "completed")
        )
        val members = mapOf(
            "u_a" to MemberDirectoryProfile(uid = "u_a", username = "alice_vip", displayName = "Alice"),
            "u_b" to MemberDirectoryProfile(uid = "u_b", username = "bob_patron", displayName = "Bob")
        )

        val richEntries = GlobalRankingEngine.computeRichRankEntries(
            giftTransactions = txs,
            memberByUid = members,
            period = RankingPeriod.DAILY,
            nowMs = fixedNowMs
        )
        assertEquals(2, richEntries.size)
        assertEquals("u_b", richEntries[0].uid)
        assertEquals(1000, richEntries[0].diamondsSpent)
        assertEquals(1000, richEntries[0].score)
        assertEquals("u_a", richEntries[1].uid)
        assertEquals(700, richEntries[1].diamondsSpent)
        assertEquals(1, richEntries[1].giftCount)

        // Room and Popularity both sum ONLY the two valid completed in-window gifts: 500 + 700 = 1200 Beans
        val roomEntries = GlobalRankingEngine.computeRoomRankEntries(emptyList(), txs, period = RankingPeriod.DAILY, nowMs = fixedNowMs)
        assertEquals(1200, roomEntries.single().score)

        val popEntries = GlobalRankingEngine.computePopularityRankEntries(emptyList(), txs, period = RankingPeriod.DAILY, nowMs = fixedNowMs)
        assertEquals(1200, popEntries.single().score)

        // Prior day gift IS included in Weekly when in the same UTC week, and excluded in Hourly
        val weeklyRoom = GlobalRankingEngine.computeRoomRankEntries(emptyList(), txs, period = RankingPeriod.WEEKLY, nowMs = fixedNowMs)
        assertEquals(1900, weeklyRoom.single().score)

        val hourlyRoom = GlobalRankingEngine.computeRoomRankEntries(emptyList(), txs, period = RankingPeriod.HOURLY, nowMs = fixedNowMs)
        assertTrue(hourlyRoom.isEmpty()) // tx_1 and tx_b1 are at -60s (11:59 UTC, previous hour window)

        val inHourGift = listOf(
            gift("tx_h1", "u_a", "Alice", "h1", "Host1", "room_1", diamondCost = 500, creatorShare = 350, offsetMs = 5_000L)
        )
        val inHourRoom = GlobalRankingEngine.computeRoomRankEntries(emptyList(), inHourGift, period = RankingPeriod.HOURLY, nowMs = fixedNowMs + 10_000L)
        assertEquals(350, inHourRoom.single().score)
    }

    @Test
    fun `07 wallet balances and withdrawals never reduce ranking contributions`() {
        val room = activeRoom(id = "room_w", hostUid = "h1", hostName = "Luna", title = "Wallet Isolation")
        val txs = listOf(
            gift("tx_w1", "u_a", "Alice", "h1", "Luna", "room_w", diamondCost = 1500, creatorShare = 1050)
        )
        // Simulate host withdrawing all Beans from wallet (earningsDiamonds drops to 0)
        val hostWalletBefore = WalletAccount(uid = "h1", diamondBalance = 500, earningsDiamonds = 1050)
        val hostWalletAfterWithdrawal = hostWalletBefore.copy(earningsDiamonds = 0)
        assertEquals(0, hostWalletAfterWithdrawal.earningsDiamonds)

        val roomRank = GlobalRankingEngine.computeRoomRankEntries(listOf(room), txs, nowMs = fixedNowMs)
        val popRank = GlobalRankingEngine.computePopularityRankEntries(listOf(room), txs, nowMs = fixedNowMs)
        val richRank = GlobalRankingEngine.computeRichRankEntries(txs, nowMs = fixedNowMs)

        // Rankings remain strictly tied to period gift transactions, unaffected by wallet withdrawals
        assertEquals(1050, roomRank.single().score)
        assertEquals(1050, popRank.single().score)
        assertEquals(1500, richRank.single().score)
    }

    @Test
    fun `08 period finalization and legacy PTS server fallback work accurately`() {
        val rooms = (1..4).map { idx ->
            activeRoom(id = "r_$idx", hostUid = "h_$idx", hostName = "Host $idx", title = "Room $idx")
        }
        val txs = (1..4).map { idx ->
            gift(
                id = "tx_$idx",
                senderUid = "u_$idx",
                senderName = "Fan $idx",
                receiverUid = "h_$idx",
                receiverName = "Host $idx",
                roomId = "r_$idx",
                diamondCost = (5 - idx) * 100,
                creatorShare = (5 - idx) * 70
            )
        }
        val window = TimeUtils.computeUtcRankingWindow("daily", fixedNowMs)
        val entries = GlobalRankingEngine.computeRoomRankEntries(
            rooms = rooms,
            giftTransactions = txs,
            period = RankingPeriod.DAILY,
            nowMs = fixedNowMs
        )

        // Legacy PTS server entry should be overridden by computed Beans-based fallback
        val legacyPtsServer = listOf(
            GlobalRankEntry(
                id = "legacy_1",
                category = GlobalRankCategory.ROOM.id,
                period = "daily",
                periodKey = window.periodKey,
                roomId = "r_1",
                score = 812,
                beansEarned = 0,
                breakdown = RankingScoreBreakdown(engagementPoints = 250, retentionWatchPoints = 210)
            )
        )
        val merged = GlobalRankingEngine.mergeWithServerEntries(
            serverEntries = legacyPtsServer,
            computedFallback = entries,
            roomsById = rooms.associateBy { it.id }
        )
        assertEquals(280, merged.first().score)
        assertEquals(280, merged.first().beansEarned)

        val snapshot = GlobalRankingEngine.finalizePeriodSnapshot(
            category = GlobalRankCategory.ROOM,
            period = RankingPeriod.DAILY,
            window = window,
            finalEntries = merged,
            finalizedAtMs = window.endsAtMs
        )
        assertEquals(3, snapshot.winners.size)
        assertEquals(4, snapshot.allEntries.size)
        assertEquals(280, snapshot.winners.first().beansEarned)
        assertEquals(merged.sumOf { it.score }, snapshot.totalScore)
        assertNotNull(snapshot.finalizedAtIso)
        assertFalse(snapshot.finalizedAtIso.isBlank())
    }

    @Test
    fun `09 qualified viewer check requires minimum watch duration when timestamps exist`() {
        val shortViewer = LiveRoomViewer(
            uid = "v_short",
            joinedAt = Timestamp(Date(fixedNowMs - 20_000L)),
            lastSeenAt = Timestamp(Date(fixedNowMs))
        )
        val qualifiedViewer = LiveRoomViewer(
            uid = "v_good",
            joinedAt = Timestamp(Date(fixedNowMs - 90_000L)),
            lastSeenAt = Timestamp(Date(fixedNowMs))
        )
        assertFalse(GlobalRankingEngine.isQualifiedViewer(shortViewer, minWatchSeconds = 60))
        assertTrue(GlobalRankingEngine.isQualifiedViewer(qualifiedViewer, minWatchSeconds = 60))
    }

    @Test
    fun `10 fair feed rotation prevents top-slot monopoly and rotates emerging hosts across buckets`() {
        val rooms = (1..8).map { i ->
            activeRoom(
                id = "room_$i",
                hostUid = "host_$i",
                hostName = "Creator $i",
                title = "Stage $i",
                peakViewers = if (i <= 3) 45 - i * 3 else 12,
                heartCount = 120,
                createdMinutesAgo = if (i >= 6) 8L else 50L
            )
        }
        val members = rooms.associate { r ->
            val idx = r.id.removePrefix("room_").toInt()
            r.hostUid to MemberDirectoryProfile(
                uid = r.hostUid,
                username = "user_${r.hostUid}",
                displayName = r.hostName,
                userLevel = if (idx >= 5) 5 else 50
            )
        }
        val gifts = listOf(
            gift("tx_1", "u_1", "Fan 1", "host_1", "Creator 1", "room_1", diamondCost = 6000, creatorShare = 4200),
            gift("tx_2", "u_2", "Fan 2", "host_2", "Creator 2", "room_2", diamondCost = 3500, creatorShare = 2450),
            gift("tx_3", "u_3", "Fan 3", "host_3", "Creator 3", "room_3", diamondCost = 1500, creatorShare = 1050),
            gift("tx_4", "u_4", "Fan 4", "host_4", "Creator 4", "room_4", diamondCost = 500, creatorShare = 350)
        )

        val bucketMs = defaultRules.discoveryWeights.fairExposureRotationMinutes * 60_000L
        val slot0Ids = mutableSetOf<String>()
        val rotatedUpperIds = mutableSetOf<String>()
        var totalRankedTop3Visibility = 0
        var totalEmergingTop3Visibility = 0

        for (step in 0..5) {
            val feed = LiveDiscoveryEngine.rankDiscoveryFeed(
                rooms = rooms,
                currentUid = "viewer_me",
                followedHostUids = emptySet(),
                preferredCategories = setOf("Music"),
                activeCategory = DiscoveryCategory.ALL,
                giftTransactions = gifts,
                memberByUid = members,
                rules = defaultRules,
                nowMs = fixedNowMs + step * bucketMs
            )
            assertEquals(8, feed.size)
            slot0Ids.add(feed.first().room.id)
            // Fair rotation places emerging/lower-ranked rooms into visible upper Discover slots (e.g. slot index 3)
            feed.filter { it.isExplorationSlot }.forEach { rotatedUpperIds.add(it.room.id) }
            assertTrue(feed.any { it.isExplorationSlot && (it.rankPosition == null || it.rankPosition > 3) })

            feed.take(3).forEach { item ->
                if (item.rankPosition in 1..3) totalRankedTop3Visibility++ else totalEmergingTop3Visibility++
            }
        }

        // Top slot #0 is NOT permanently monopolized by one host across all rotation windows
        assertTrue(slot0Ids.size >= 2)
        // Multiple lower-ranked/new/emerging hosts rotate through fair Discover slots over time
        assertTrue(rotatedUpperIds.size >= 2)
        // Higher-ranked streams still command the majority of top visibility overall
        assertTrue(totalRankedTop3Visibility > totalEmergingTop3Visibility)
    }

    @Test
    fun `11 legacy PTS and expired period server entries are rejected in Discover`() {
        val rooms = listOf(
            activeRoom(id = "room_a", hostUid = "host_a", hostName = "Host A", title = "Stream A", heatScore = 9999),
            activeRoom(id = "room_b", hostUid = "host_b", hostName = "Host B", title = "Stream B", heatScore = 5000)
        )
        val todayWindow = TimeUtils.computeUtcRankingWindow("daily", fixedNowMs)
        val priorWindow = TimeUtils.previousUtcRankingWindow("daily", fixedNowMs)

        val invalidServerPop = listOf(
            // Legacy PTS entry with 0 Beans earned
            GlobalRankEntry(
                id = "legacy_pts",
                category = GlobalRankCategory.POPULARITY.id,
                period = "daily",
                periodKey = todayWindow.periodKey,
                roomId = "room_a",
                hostUid = "host_a",
                score = 950,
                beansEarned = 0,
                rank = 1
            ),
            // Expired prior-day entry
            GlobalRankEntry(
                id = "old_day",
                category = GlobalRankCategory.POPULARITY.id,
                period = "daily",
                periodKey = priorWindow.periodKey,
                roomId = "room_b",
                hostUid = "host_b",
                score = 1200,
                beansEarned = 1200,
                rank = 1
            )
        )
        val validServerRoom = listOf(
            GlobalRankEntry(
                id = "room_valid",
                category = GlobalRankCategory.ROOM.id,
                period = "daily",
                periodKey = todayWindow.periodKey,
                roomId = "room_b",
                hostUid = "host_b",
                score = 800,
                beansEarned = 800,
                rank = 1
            )
        )

        val feed = LiveDiscoveryEngine.rankDiscoveryFeed(
            rooms = rooms,
            currentUid = "viewer_me",
            followedHostUids = emptySet(),
            preferredCategories = emptySet(),
            activeCategory = DiscoveryCategory.ALL,
            serverPopularityEntries = invalidServerPop,
            serverRoomEntries = validServerRoom,
            nowMs = fixedNowMs
        )

        val byId = feed.associateBy { it.room.id }
        // Legacy PTS and prior-day entries are ignored -> room_a gets no rank or fabricated Beans
        assertEquals(0, byId["room_a"]?.popularityScore)
        assertEquals(null, byId["room_a"]?.rankPosition)

        // Valid Room Rank entry from today's UTC period gives room_b verified Beans & Top 1 rank
        assertEquals(800, byId["room_b"]?.popularityScore)
        assertEquals(1, byId["room_b"]?.rankPosition)
        assertEquals("room_b", feed.first().room.id)
    }
}
