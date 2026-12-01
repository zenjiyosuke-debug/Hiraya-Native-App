package com.example.data.domain

import com.example.core.TimeUtils
import com.example.data.model.AntiCheatSignal
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RankingHistoryWinner
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingScoreBreakdown
import com.example.data.model.RankingSnapshot
import com.example.data.model.RoomRankWeights
import com.example.data.model.RoomTelemetrySnapshot
import kotlin.math.roundToInt

/**
 * Pure, server-parity Global Ranking Engine for HIRAYA.
 *
 * Enforces:
 * 1. ONLY 3 Global Categories: Room Rank, Popularity Rank, Rich Rank (zero regional splits).
 * 2. Room Rank: Total actual Beans earned from valid gifts received inside that livestream room
 *    during the selected UTC ranking period. No arbitrary PTS, no score decay, no wallet coupling.
 * 3. Popularity Rank: Host's total actual Beans earned from valid gifts during the selected UTC
 *    ranking period. Integrated with Live/Discover visibility. No arbitrary PTS, no score decay,
 *    no wallet coupling.
 * 4. Rich Rank: Actual Diamonds spent sending valid gifts during the selected UTC ranking period.
 * 5. Transaction Integrity: Deduplicated by tx.id, strict UTC period windowing, excludes failed/
 *    refunded/reversed/canceled/pending/test transactions, never alters wallet balances.
 */
object GlobalRankingEngine {

    private val EXCLUDED_TX_STATUSES = setOf(
        "failed", "canceled", "cancelled", "refunded", "reversed", "pending", "test", "void"
    )

    private val EXCLUDED_TX_TYPES = setOf(
        "test", "refund", "reversal", "reversed", "void", "chargeback"
    )

    fun effectiveBeansEarned(tx: GiftTransaction): Int = when {
        tx.creatorShare > 0 -> tx.creatorShare
        tx.diamondCost > 0 -> tx.diamondCost
        else -> 0
    }

    fun isVerifiedCompletedGift(tx: GiftTransaction): Boolean {
        if (tx.id.isBlank() || tx.senderUid.isBlank()) return false
        if (tx.diamondCost <= 0 || tx.creatorShare < 0) return false
        val status = tx.status.trim().lowercase()
        if (status in EXCLUDED_TX_STATUSES) return false
        if (status != "completed") return false
        val type = tx.txType.trim().lowercase()
        if (type in EXCLUDED_TX_TYPES) return false
        return true
    }

    fun deduplicateVerifiedPeriodGifts(
        transactions: List<GiftTransaction>,
        window: TimeUtils.UtcPeriodWindow
    ): List<GiftTransaction> {
        val seen = HashSet<String>(transactions.size)
        val out = ArrayList<GiftTransaction>()
        for (tx in transactions) {
            if (!isVerifiedCompletedGift(tx)) continue
            if (!seen.add(tx.id)) continue
            val ts = TimeUtils.parseIsoMillis(tx.createdAtIso)
            // Require a valid timestamp strictly inside the UTC period window
            if (ts <= 0L || ts < window.startsAtMs || ts >= window.endsAtMs) continue
            out.add(tx)
        }
        return out
    }

    fun evaluateAntiCheatSignals(
        room: LiveRoom,
        periodGifts: List<GiftTransaction>,
        viewers: List<LiveRoomViewer>,
        telemetry: RoomTelemetrySnapshot?,
        weights: RoomRankWeights
    ): List<AntiCheatSignal> {
        val signals = mutableListOf<AntiCheatSignal>()

        val durationMin = computeActiveDurationMinutes(room).coerceAtLeast(1)
        val interactionsPerMin = (room.heartCount + (telemetry?.genuineInteractions ?: 0)).toDouble() / durationMin
        if (interactionsPerMin > weights.spamInteractionCapPerMinute * 2.5 || (telemetry?.suspiciousInteractionBursts ?: 0) > 0) {
            signals.add(
                AntiCheatSignal(
                    targetId = room.id,
                    signalType = "tap_burst",
                    severity = "flagged_for_review",
                    dampingMultiplier = 1.0,
                    autoBanned = false,
                    reason = "Interaction rate (${interactionsPerMin.roundToInt()}/min) flagged for review; earned Beans preserved."
                )
            )
        }

        if (periodGifts.size >= 2) {
            val totalDiamonds = periodGifts.sumOf { it.diamondCost }.coerceAtLeast(1)
            val topSenderDiamonds = periodGifts.groupBy { it.senderUid }.maxOfOrNull { (_, txs) -> txs.sumOf { it.diamondCost } } ?: 0
            val share = topSenderDiamonds.toDouble() / totalDiamonds.toDouble()
            if (share > weights.maxSingleSenderShareRatio && totalDiamonds >= 500) {
                signals.add(
                    AntiCheatSignal(
                        targetId = room.id,
                        signalType = "whale_concentration",
                        severity = "medium",
                        dampingMultiplier = 1.0,
                        autoBanned = false,
                        reason = "Single sender accounts for ${(share * 100).roundToInt()}% of gift volume (audit notice)."
                    )
                )
            }
        }

        val qualifiedCount = viewers.count { isQualifiedViewer(it, weights.minQualifiedWatchSeconds) }
        if (viewers.size >= 10 && qualifiedCount * 3 < viewers.size) {
            signals.add(
                AntiCheatSignal(
                    targetId = room.id,
                    signalType = "viewer_churn",
                    severity = "flagged_for_review",
                    dampingMultiplier = 1.0,
                    autoBanned = false,
                    reason = "High unqualified join/leave ratio ($qualifiedCount/${viewers.size}); unverified joins excluded from viewer counts."
                )
            )
        }

        return signals
    }

    fun isQualifiedViewer(viewer: LiveRoomViewer, minWatchSeconds: Int = 60): Boolean {
        val joined = viewer.joinedAt?.toDate()?.time ?: 0L
        val lastSeen = viewer.lastSeenAt?.toDate()?.time ?: 0L
        if (joined <= 0L || lastSeen <= 0L) {
            return viewer.uid.isNotBlank()
        }
        return (lastSeen - joined) >= minWatchSeconds * 1000L
    }

    /**
     * Room Rank: Total actual Beans earned from valid gifts received inside each livestream room
     * during the selected UTC period. No decay, no wallet balance linkage, no arbitrary PTS.
     */
    fun computeRoomRankEntries(
        rooms: List<LiveRoom>,
        giftTransactions: List<GiftTransaction>,
        viewersByRoom: Map<String, List<LiveRoomViewer>> = emptyMap(),
        telemetryByRoom: Map<String, RoomTelemetrySnapshot> = emptyMap(),
        memberByUid: Map<String, MemberDirectoryProfile> = emptyMap(),
        rules: RankingRulesConfig = RankingRulesConfig(),
        period: RankingPeriod = RankingPeriod.DAILY,
        nowMs: Long = System.currentTimeMillis(),
        previousRanksByRoomId: Map<String, Int> = emptyMap(),
        @Suppress("UNUSED_PARAMETER") includeInactiveFrozen: Boolean = false
    ): List<GlobalRankEntry> {
        val window = TimeUtils.computeUtcRankingWindow(period.value, nowMs)
        val verifiedGifts = deduplicateVerifiedPeriodGifts(giftTransactions, window)
        val giftsByRoom = verifiedGifts
            .filter { it.roomId.isNotBlank() }
            .groupBy { it.roomId }

        if (giftsByRoom.isEmpty()) return emptyList()

        val roomsById = rooms.distinctBy { it.id }.associateBy { it.id }
        val w = rules.roomRankWeights

        val scored = giftsByRoom.mapNotNull { (roomId, roomGifts) ->
            val beansEarned = roomGifts.sumOf { effectiveBeansEarned(it) }
            if (beansEarned <= 0) return@mapNotNull null

            val room = roomsById[roomId]
            val roomViewers = viewersByRoom[roomId].orEmpty()
            val telemetry = telemetryByRoom[roomId]
            val diamondsVolume = roomGifts.sumOf { it.diamondCost }

            val hostUid = room?.hostUid?.ifBlank { null }
                ?: roomGifts.firstOrNull { it.receiverUid.isNotBlank() }?.receiverUid.orEmpty()
            val hostMember = memberByUid[hostUid]
            val hostName = room?.hostName?.ifBlank { null }
                ?: hostMember?.displayName?.ifBlank { null }
                ?: roomGifts.firstOrNull { it.receiverName.isNotBlank() }?.receiverName
                ?: "Creator"
            val roomName = room?.title?.ifBlank { null } ?: "$hostName's Live"
            val avatarUrl = room?.hostAvatar?.ifBlank { null }
                ?: hostMember?.profilePicture.orEmpty()
            val roomThumbnail = room?.coverUrl?.ifBlank { null } ?: avatarUrl
            val isActive = room?.isActive == true

            val validViewerCount = if (room != null) {
                maxOf(
                    roomViewers.count { isQualifiedViewer(it, w.minQualifiedWatchSeconds) },
                    telemetry?.uniqueQualifiedViewers ?: 0,
                    if (room.isActive) room.peakViewers else 0
                )
            } else {
                telemetry?.uniqueQualifiedViewers ?: 0
            }
            val qualifiedWatchMins = telemetry?.qualifiedWatchMinutes ?: 0
            val viewerDiversity = computeViewerDiversityScore(roomGifts, validViewerCount.coerceAtLeast(1))
            val roomQuality = if (room != null) computeRoomQualityScore(room, validViewerCount, 1.0) else 50.0

            GlobalRankEntry(
                id = "${GlobalRankCategory.ROOM.id}_${period.value}_${window.periodKey}_$roomId",
                periodDocId = "${GlobalRankCategory.ROOM.id}_${period.value}_${window.periodKey}",
                category = GlobalRankCategory.ROOM.id,
                period = period.value,
                periodKey = window.periodKey,
                roomId = roomId,
                entryType = "room",
                uid = hostUid,
                username = hostMember?.username.orEmpty(),
                displayName = roomName,
                avatarUrl = avatarUrl,
                roomName = roomName,
                roomThumbnail = roomThumbnail,
                hostUid = hostUid,
                hostName = hostName,
                roomIsActive = isActive,
                uniqueViewers = validViewerCount,
                qualifiedWatchMinutes = qualifiedWatchMins,
                engagementActions = room?.heartCount ?: 0,
                userLevel = hostMember?.userLevel ?: 1,
                vipLevel = hostMember?.vipLevel ?: 0,
                score = beansEarned,
                beansEarned = beansEarned,
                diamondsSpent = diamondsVolume,
                giftCount = roomGifts.size,
                previousRank = previousRanksByRoomId[roomId] ?: 0,
                breakdown = RankingScoreBreakdown(
                    giftActivityPoints = beansEarned,
                    antiCheatDampingFactor = 1.0,
                    viewerDiversityScore = viewerDiversity,
                    roomQualityScore = roomQuality
                ),
                updatedAtIso = TimeUtils.nowIso(),
                room = room
            )
        }

        return assignRanksAndMovement(scored, previousRanksByRoomId, keyByRoom = true)
    }

    /**
     * Popularity Rank: Host's total actual Beans earned from valid gifts during the selected UTC
     * ranking period. Integrated with Live/Discover visibility; no decay, no wallet coupling, no arbitrary PTS.
     */
    fun computePopularityRankEntries(
        rooms: List<LiveRoom>,
        giftTransactions: List<GiftTransaction>,
        viewersByRoom: Map<String, List<LiveRoomViewer>> = emptyMap(),
        telemetryByRoom: Map<String, RoomTelemetrySnapshot> = emptyMap(),
        memberByUid: Map<String, MemberDirectoryProfile> = emptyMap(),
        rules: RankingRulesConfig = RankingRulesConfig(),
        period: RankingPeriod = RankingPeriod.DAILY,
        nowMs: Long = System.currentTimeMillis(),
        previousRanksByRoomId: Map<String, Int> = emptyMap()
    ): List<GlobalRankEntry> {
        val window = TimeUtils.computeUtcRankingWindow(period.value, nowMs)
        val verifiedGifts = deduplicateVerifiedPeriodGifts(giftTransactions, window)
        if (verifiedGifts.isEmpty()) return emptyList()

        val distinctRooms = rooms.distinctBy { it.id }
        val roomsById = distinctRooms.associateBy { it.id }
        val activeRoomByHostUid = distinctRooms
            .filter { it.isActive && it.hostUid.isNotBlank() }
            .associateBy { it.hostUid }
        val anyRoomByHostUid = distinctRooms
            .filter { it.hostUid.isNotBlank() }
            .associateBy { it.hostUid }

        val giftsByHost = verifiedGifts
            .mapNotNull { tx ->
                val resolvedHostUid = tx.receiverUid.ifBlank { roomsById[tx.roomId]?.hostUid.orEmpty() }
                if (resolvedHostUid.isBlank()) null else resolvedHostUid to tx
            }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })

        if (giftsByHost.isEmpty()) return emptyList()

        val scored = giftsByHost.mapNotNull { (hostUid, hostGifts) ->
            val beansEarned = hostGifts.sumOf { effectiveBeansEarned(it) }
            if (beansEarned <= 0) return@mapNotNull null

            val activeRoom = activeRoomByHostUid[hostUid]
            val refRoom = activeRoom
                ?: anyRoomByHostUid[hostUid]
                ?: hostGifts.firstNotNullOfOrNull { roomsById[it.roomId] }

            val hostMember = memberByUid[hostUid]
            val hostName = hostMember?.displayName?.ifBlank { null }
                ?: refRoom?.hostName?.ifBlank { null }
                ?: hostGifts.firstOrNull { it.receiverName.isNotBlank() }?.receiverName
                ?: "Creator"
            val avatarUrl = hostMember?.profilePicture?.ifBlank { null }
                ?: refRoom?.hostAvatar.orEmpty()
            val roomId = activeRoom?.id ?: refRoom?.id.orEmpty()
            val roomName = activeRoom?.title?.ifBlank { null }
                ?: refRoom?.title?.ifBlank { null }
                ?: ""
            val roomThumbnail = activeRoom?.coverUrl?.ifBlank { null }
                ?: refRoom?.coverUrl?.ifBlank { null }
                ?: avatarUrl
            val isLiveNow = activeRoom?.isActive == true

            val roomViewers = if (roomId.isNotBlank()) viewersByRoom[roomId].orEmpty() else emptyList()
            val telemetry = if (roomId.isNotBlank()) telemetryByRoom[roomId] else null
            val validViewers = if (activeRoom != null) {
                maxOf(
                    roomViewers.count { isQualifiedViewer(it, rules.roomRankWeights.minQualifiedWatchSeconds) },
                    telemetry?.uniqueQualifiedViewers ?: 0,
                    activeRoom.peakViewers
                )
            } else {
                telemetry?.uniqueQualifiedViewers ?: 0
            }
            val watchMinutes = telemetry?.qualifiedWatchMinutes ?: 0
            val diamondsVolume = hostGifts.sumOf { it.diamondCost }
            val viewerDiversity = computeViewerDiversityScore(hostGifts, validViewers.coerceAtLeast(1))
            val roomQuality = if (refRoom != null) computeRoomQualityScore(refRoom, validViewers, 1.0) else 60.0
            val isTrending = isLiveNow && (hostGifts.size >= 2 || beansEarned >= 500)

            GlobalRankEntry(
                id = "${GlobalRankCategory.POPULARITY.id}_${period.value}_${window.periodKey}_$hostUid",
                periodDocId = "${GlobalRankCategory.POPULARITY.id}_${period.value}_${window.periodKey}",
                category = GlobalRankCategory.POPULARITY.id,
                period = period.value,
                periodKey = window.periodKey,
                roomId = roomId,
                entryType = "host",
                uid = hostUid,
                username = hostMember?.username.orEmpty(),
                displayName = hostName,
                avatarUrl = avatarUrl,
                roomName = roomName,
                roomThumbnail = roomThumbnail,
                hostUid = hostUid,
                hostName = hostName,
                roomIsActive = isLiveNow,
                uniqueViewers = validViewers,
                qualifiedWatchMinutes = watchMinutes,
                engagementActions = activeRoom?.heartCount ?: 0,
                userLevel = hostMember?.userLevel ?: 1,
                vipLevel = hostMember?.vipLevel ?: 0,
                score = beansEarned,
                beansEarned = beansEarned,
                diamondsSpent = diamondsVolume,
                giftCount = hostGifts.size,
                previousRank = previousRanksByRoomId[hostUid] ?: previousRanksByRoomId[roomId] ?: 0,
                isTrending = isTrending,
                momentumScore = 0.0,
                breakdown = RankingScoreBreakdown(
                    giftActivityPoints = beansEarned,
                    antiCheatDampingFactor = 1.0,
                    viewerDiversityScore = viewerDiversity,
                    roomQualityScore = roomQuality
                ),
                updatedAtIso = TimeUtils.nowIso(),
                room = activeRoom
            )
        }

        return assignRanksAndMovement(scored, previousRanksByRoomId, keyByRoom = false)
    }

    /**
     * Rich Rank: Actual Diamonds spent sending valid gifts during the selected UTC ranking period.
     */
    fun computeRichRankEntries(
        giftTransactions: List<GiftTransaction>,
        memberByUid: Map<String, MemberDirectoryProfile> = emptyMap(),
        period: RankingPeriod = RankingPeriod.DAILY,
        nowMs: Long = System.currentTimeMillis(),
        previousRanksByUid: Map<String, Int> = emptyMap()
    ): List<GlobalRankEntry> {
        val window = TimeUtils.computeUtcRankingWindow(period.value, nowMs)
        val verifiedGifts = deduplicateVerifiedPeriodGifts(giftTransactions, window)

        val entries = verifiedGifts
            .groupBy { it.senderUid }
            .map { (senderUid, txs) ->
                val diamondsSpent = txs.sumOf { it.diamondCost }
                val member = memberByUid[senderUid]
                val displayName = member?.displayName?.ifBlank { null }
                    ?: txs.first().senderName.ifBlank { "Supporter" }
                GlobalRankEntry(
                    id = "${GlobalRankCategory.RICH.id}_${period.value}_${window.periodKey}_$senderUid",
                    periodDocId = "${GlobalRankCategory.RICH.id}_${period.value}_${window.periodKey}",
                    category = GlobalRankCategory.RICH.id,
                    period = period.value,
                    periodKey = window.periodKey,
                    roomId = "",
                    entryType = "user",
                    uid = senderUid,
                    username = member?.username.orEmpty(),
                    displayName = displayName,
                    avatarUrl = member?.profilePicture.orEmpty(),
                    userLevel = member?.userLevel ?: 1,
                    vipLevel = member?.vipLevel ?: 0,
                    supporterTier = resolveSupporterTier(diamondsSpent),
                    score = diamondsSpent,
                    beansEarned = 0,
                    diamondsSpent = diamondsSpent,
                    giftCount = txs.size,
                    previousRank = previousRanksByUid[senderUid] ?: 0,
                    updatedAtIso = TimeUtils.nowIso(),
                    room = null
                )
            }

        return assignRanksAndMovement(entries, previousRanksByUid, keyByRoom = false)
    }

    /**
     * Merges server-computed entries with local verified-transaction entries.
     * Preserves accumulated Beans for ended rooms within the active period, and falls back to
     * Beans-based computation if server docs are empty or use legacy arbitrary PTS breakdowns.
     */
    fun mergeWithServerEntries(
        serverEntries: List<GlobalRankEntry>,
        computedFallback: List<GlobalRankEntry>,
        roomsById: Map<String, LiveRoom>
    ): List<GlobalRankEntry> {
        if (serverEntries.isEmpty()) return computedFallback

        val isLegacyPtsServer = serverEntries.any { entry ->
            (entry.category == GlobalRankCategory.ROOM.id || entry.category == GlobalRankCategory.POPULARITY.id) &&
                entry.beansEarned <= 0 &&
                (entry.breakdown.engagementPoints > 0 || entry.breakdown.retentionWatchPoints > 0)
        }
        if (isLegacyPtsServer && computedFallback.isNotEmpty()) {
            return computedFallback
        }

        val activeRoomByHost = roomsById.values.filter { it.isActive && it.hostUid.isNotBlank() }.associateBy { it.hostUid }
        val eligible = serverEntries.filter { it.score > 0 }
        if (eligible.isEmpty()) return computedFallback

        return eligible
            .sortedWith(compareByDescending<GlobalRankEntry> { it.score }.thenBy { it.rank.takeIf { r -> r > 0 } ?: Int.MAX_VALUE })
            .mapIndexed { idx, entry ->
                val resolvedRoom = when (entry.category) {
                    GlobalRankCategory.RICH.id -> null
                    GlobalRankCategory.POPULARITY.id -> {
                        val hostKey = entry.hostUid.ifBlank { entry.uid }
                        activeRoomByHost[hostKey] ?: entry.room ?: roomsById[entry.roomId]
                    }
                    else -> entry.room ?: roomsById[entry.roomId]
                }
                val resolvedActive = when (entry.category) {
                    GlobalRankCategory.RICH.id -> false
                    GlobalRankCategory.POPULARITY.id -> resolvedRoom?.isActive == true
                    else -> resolvedRoom?.isActive ?: entry.roomIsActive
                }
                val resolvedScore = if (entry.beansEarned > 0 && entry.category != GlobalRankCategory.RICH.id) {
                    entry.beansEarned
                } else {
                    entry.score
                }
                entry.copy(
                    rank = idx + 1,
                    score = resolvedScore,
                    roomIsActive = resolvedActive,
                    room = resolvedRoom
                )
            }
    }

    fun finalizePeriodSnapshot(
        category: GlobalRankCategory,
        period: RankingPeriod,
        window: TimeUtils.UtcPeriodWindow,
        finalEntries: List<GlobalRankEntry>,
        finalizedAtMs: Long = System.currentTimeMillis()
    ): RankingSnapshot {
        val ranked = finalEntries.sortedWith(
            compareByDescending<GlobalRankEntry> { it.score }
                .thenBy { if (it.rank > 0) it.rank else Int.MAX_VALUE }
        ).mapIndexed { index, entry ->
            RankingHistoryWinner(
                rank = index + 1,
                entryType = entry.entryType,
                uid = entry.uid,
                username = entry.username,
                displayName = entry.displayName,
                avatarUrl = entry.avatarUrl,
                roomId = entry.roomId,
                roomName = entry.roomName,
                roomThumbnail = entry.roomThumbnail,
                hostUid = entry.hostUid,
                hostName = entry.hostName,
                score = entry.score,
                beansEarned = if (entry.beansEarned > 0) entry.beansEarned else if (category != GlobalRankCategory.RICH) entry.score else 0,
                diamondsSpent = entry.diamondsSpent
            )
        }
        return RankingSnapshot(
            id = "${category.id}_${period.value}_${window.periodKey}",
            periodDocId = "${category.id}_${period.value}_${window.periodKey}",
            category = category.id,
            period = period.value,
            periodKey = window.periodKey,
            periodLabel = window.dateRangeLabel,
            startsAtMs = window.startsAtMs,
            endsAtMs = window.endsAtMs,
            winners = ranked.take(3),
            allEntries = ranked.take(50),
            totalParticipants = ranked.size,
            totalScore = ranked.sumOf { it.score },
            finalizedAtIso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date(finalizedAtMs))
        )
    }

    private fun assignRanksAndMovement(
        entries: List<GlobalRankEntry>,
        previousRanks: Map<String, Int>,
        keyByRoom: Boolean = true
    ): List<GlobalRankEntry> {
        return entries
            .sortedWith(
                compareByDescending<GlobalRankEntry> { it.score }
                    .thenByDescending { it.giftCount }
                    .thenBy { it.id }
            )
            .mapIndexed { idx, entry ->
                val rank = idx + 1
                val lookupKey = if (keyByRoom && entry.roomId.isNotBlank()) entry.roomId else entry.uid
                val prev = previousRanks[lookupKey] ?: entry.previousRank
                val movement = when {
                    prev <= 0 -> "new"
                    rank < prev -> "up"
                    rank > prev -> "down"
                    else -> "same"
                }
                val delta = if (prev > 0) prev - rank else 0
                entry.copy(
                    rank = rank,
                    previousRank = prev,
                    movement = movement,
                    rankDelta = delta
                )
            }
    }

    private fun computeActiveDurationMinutes(room: LiveRoom, nowMs: Long = System.currentTimeMillis()): Int {
        val created = room.createdAt?.toDate()?.time ?: return 12
        return (((nowMs - created) / 60_000L).toInt()).coerceAtLeast(1)
    }

    private fun computeViewerDiversityScore(
        roomGifts: List<GiftTransaction>,
        validViewers: Int
    ): Double {
        val viewerComponent = (validViewers / 10.0).coerceIn(0.2, 1.0)
        if (roomGifts.size < 2) return viewerComponent
        val total = roomGifts.sumOf { it.diamondCost }.coerceAtLeast(1)
        val topSender = roomGifts.groupBy { it.senderUid }.maxOfOrNull { (_, txs) -> txs.sumOf { it.diamondCost } } ?: 0
        val concentration = topSender.toDouble() / total.toDouble()
        val senderDiversity = (1.15 - concentration).coerceIn(0.25, 1.0)
        return ((viewerComponent * 0.5) + (senderDiversity * 0.5)).coerceIn(0.25, 1.0)
    }

    private fun computeRoomQualityScore(
        room: LiveRoom,
        validViewers: Int,
        antiCheatDamping: Double
    ): Double {
        var quality = 30.0
        if (room.title.trim().length >= 4) quality += 18.0
        if (room.coverUrl.isNotBlank() || room.hostAvatar.isNotBlank()) quality += 18.0
        if (room.category.isNotBlank()) quality += 10.0
        if (validViewers >= 3) quality += 14.0 else if (validViewers >= 1) quality += 6.0
        if (!room.setupConfig?.announcement.isNullOrBlank()) quality += 10.0
        return (quality * antiCheatDamping).coerceIn(0.0, 100.0)
    }

    private fun resolveSupporterTier(diamondsSpent: Int): String = when {
        diamondsSpent >= 25_000 -> "Royal Patron"
        diamondsSpent >= 10_000 -> "Diamond Noble"
        diamondsSpent >= 2_500 -> "Gold Supporter"
        diamondsSpent >= 500 -> "Rising Patron"
        else -> "Supporter"
    }
}
