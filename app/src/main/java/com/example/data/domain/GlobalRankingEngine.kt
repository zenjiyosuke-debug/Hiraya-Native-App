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
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure, server-parity Global Ranking & Anti-Cheat Engine for HIRAYA.
 *
 * Enforces:
 * 1. ONLY 3 Global Categories: Room Rank, Popularity Rank, Rich Rank (zero regional splits).
 * 2. Room Rank belongs to the live room, stops accumulating when inactive, uses normalized &
 *    capped multi-signal weights (30/25/25/15/5) without using Beans as currency.
 * 3. Popularity Rank uses weighted signals (35/25/20/10/10) with genuine velocity-backed trending.
 * 4. Rich Rank sums ONLY verified "completed" GiftTransactions (Diamonds consumed) inside the
 *    authoritative UTC window, deduplicated by tx.id.
 * 5. Anti-cheat flags & dampens burst/churn anomalies without auto-banning on a single signal.
 */
object GlobalRankingEngine {

    private val EXCLUDED_TX_STATUSES = setOf(
        "failed", "canceled", "cancelled", "refunded", "reversed", "pending", "test", "void"
    )

    fun isVerifiedCompletedGift(tx: GiftTransaction): Boolean {
        if (tx.id.isBlank() || tx.senderUid.isBlank()) return false
        if (tx.diamondCost <= 0) return false
        val status = tx.status.trim().lowercase()
        if (status in EXCLUDED_TX_STATUSES) return false
        if (status != "completed") return false
        val type = tx.txType.trim().lowercase()
        if (type == "test" || type == "refund" || type == "reversal") return false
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
            // Only credit transactions strictly inside the UTC window
            if (ts > 0L && (ts < window.startsAtMs || ts >= window.endsAtMs)) continue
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

        // 1. Tap / interaction spam burst check
        val durationMin = computeActiveDurationMinutes(room).coerceAtLeast(1)
        val interactionsPerMin = (room.heartCount + (telemetry?.genuineInteractions ?: 0)).toDouble() / durationMin
        if (interactionsPerMin > weights.spamInteractionCapPerMinute * 2.5 || (telemetry?.suspiciousInteractionBursts ?: 0) > 0) {
            signals.add(
                AntiCheatSignal(
                    targetId = room.id,
                    signalType = "tap_burst",
                    severity = "flagged_for_review",
                    dampingMultiplier = 0.72,
                    autoBanned = false,
                    reason = "Interaction rate (${interactionsPerMin.roundToInt()}/min) exceeded burst threshold; damped instead of auto-banning."
                )
            )
        }

        // 2. Single-sender gift concentration check (prevents single-whale monopoly)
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
                        dampingMultiplier = 0.85,
                        autoBanned = false,
                        reason = "Single sender accounts for ${(share * 100).roundToInt()}% of gift volume; concentration damping applied."
                    )
                )
            }
        }

        // 3. Rapid viewer join/leave bot churn check
        val qualifiedCount = viewers.count { isQualifiedViewer(it, weights.minQualifiedWatchSeconds) }
        if (viewers.size >= 10 && qualifiedCount * 3 < viewers.size) {
            signals.add(
                AntiCheatSignal(
                    targetId = room.id,
                    signalType = "viewer_churn",
                    severity = "flagged_for_review",
                    dampingMultiplier = 0.80,
                    autoBanned = false,
                    reason = "High unqualified join/leave ratio (${qualifiedCount}/${viewers.size}); unverified joins excluded."
                )
            )
        }

        return signals
    }

    fun isQualifiedViewer(viewer: LiveRoomViewer, minWatchSeconds: Int = 60): Boolean {
        val joined = viewer.joinedAt?.toDate()?.time ?: 0L
        val lastSeen = viewer.lastSeenAt?.toDate()?.time ?: 0L
        if (joined <= 0L || lastSeen <= 0L) {
            // Live room documents without explicit timestamps still require a valid user id
            return viewer.uid.isNotBlank()
        }
        return (lastSeen - joined) >= minWatchSeconds * 1000L
    }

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
        includeInactiveFrozen: Boolean = false
    ): List<GlobalRankEntry> {
        val window = TimeUtils.computeUtcRankingWindow(period.value, nowMs)
        val verifiedGifts = deduplicateVerifiedPeriodGifts(giftTransactions, window)
        val giftsByRoom = verifiedGifts.filter { it.roomId.isNotBlank() }.groupBy { it.roomId }
        val w = rules.roomRankWeights

        val candidateRooms = rooms
            .distinctBy { it.id }
            .filter { includeInactiveFrozen || it.isActive }

        val scored = candidateRooms.mapNotNull { room ->
            // Inactive rooms do NOT accumulate new live room ranking points
            if (!room.isActive && !includeInactiveFrozen) return@mapNotNull null

            val roomGifts = giftsByRoom[room.id].orEmpty()
            val roomViewers = viewersByRoom[room.id].orEmpty()
            val telemetry = telemetryByRoom[room.id]
            val antiCheat = evaluateAntiCheatSignals(room, roomGifts, roomViewers, telemetry, w)
            val damping = antiCheat.fold(1.0) { acc, sig -> acc * sig.dampingMultiplier }.coerceIn(0.45, 1.0)

            // 1) Genuine viewer engagement (30%): capped heart/chat interactions normalized cleanly
            val rawEngagement = (
                room.heartCount.coerceAtLeast(0).coerceAtMost(2500) +
                    (telemetry?.genuineInteractions ?: (room.heatScore / 4)).coerceAtMost(2500)
                ).coerceAtLeast(0)
            val engagementNorm = normalizeSignal(rawEngagement.toDouble(), scale = 80.0, maxUnits = 1000.0)

            // 2) Viewer retention & qualified watch time (25%)
            val qualifiedWatchMins = telemetry?.qualifiedWatchMinutes
                ?: (maxOf(room.peakViewers, roomViewers.size) * computeActiveDurationMinutes(room).coerceAtMost(45) / 3)
            val avgWatchBonus = (telemetry?.averageWatchMinutesPerViewer ?: 4.0) * 15.0
            val retentionNorm = normalizeSignal(qualifiedWatchMins + avgWatchBonus, scale = 40.0, maxUnits = 1000.0)

            // 3) Valid gift activity (25%) - NOT raw Beans; sender-diversity weighted & diamond-normalized
            val giftScoreRaw = computeDiversityWeightedGiftActivity(
                roomGifts = roomGifts,
                fallbackRoomDiamonds = if (room.isActive && roomGifts.isEmpty()) room.diamondScore else 0,
                maxSingleSenderShare = w.maxSingleSenderShareRatio
            )
            val giftNorm = normalizeSignal(giftScoreRaw, scale = 150.0, maxUnits = 1000.0)

            // 4) Unique active viewers (15%)
            val validViewerCount = maxOf(
                roomViewers.count { isQualifiedViewer(it, w.minQualifiedWatchSeconds) },
                telemetry?.uniqueQualifiedViewers ?: 0,
                if (room.isActive) room.peakViewers else 0
            )
            val viewersNorm = normalizeSignal(validViewerCount.toDouble(), scale = 12.0, maxUnits = 1000.0)

            // 5) Consistent live activity (5%)
            val activeDurationMins = computeActiveDurationMinutes(room, nowMs).coerceIn(1, 360)
            val consistencyNorm = normalizeSignal(activeDurationMins.toDouble(), scale = 30.0, maxUnits = 1000.0)

            val engPts = (engagementNorm * w.viewerEngagement).roundToInt()
            val retPts = (retentionNorm * w.retentionWatchTime).roundToInt()
            val giftPts = (giftNorm * w.giftActivity).roundToInt()
            val viewPts = (viewersNorm * w.uniqueViewers).roundToInt()
            val consPts = (consistencyNorm * w.liveConsistency).roundToInt()

            val totalScore = ((engPts + retPts + giftPts + viewPts + consPts) * damping).roundToInt().coerceAtLeast(0)
            if (totalScore <= 0 && !room.isActive) return@mapNotNull null

            val hostMember = memberByUid[room.hostUid]
            val prevRank = previousRanksByRoomId[room.id] ?: 0
            GlobalRankEntry(
                id = "${GlobalRankCategory.ROOM.id}_${period.value}_${window.periodKey}_${room.id}",
                periodDocId = "${GlobalRankCategory.ROOM.id}_${period.value}_${window.periodKey}",
                category = GlobalRankCategory.ROOM.id,
                period = period.value,
                periodKey = window.periodKey,
                roomId = room.id,
                entryType = "room",
                uid = room.hostUid,
                username = hostMember?.username.orEmpty(),
                displayName = room.title.ifBlank { "${room.hostName}'s Live" },
                avatarUrl = room.hostAvatar.ifBlank { hostMember?.profilePicture.orEmpty() },
                roomName = room.title.ifBlank { "${room.hostName}'s Live" },
                roomThumbnail = room.coverUrl.ifBlank { room.hostAvatar },
                hostUid = room.hostUid,
                hostName = room.hostName.ifBlank { hostMember?.displayName ?: "Creator" },
                roomIsActive = room.isActive,
                uniqueViewers = validViewerCount,
                qualifiedWatchMinutes = qualifiedWatchMins,
                engagementActions = rawEngagement,
                userLevel = hostMember?.userLevel ?: 1,
                vipLevel = hostMember?.vipLevel ?: 0,
                score = totalScore,
                giftCount = roomGifts.size,
                previousRank = prevRank,
                breakdown = RankingScoreBreakdown(
                    engagementPoints = engPts,
                    retentionWatchPoints = retPts,
                    giftActivityPoints = giftPts,
                    uniqueViewersPoints = viewPts,
                    consistencyOrMomentumPoints = consPts,
                    antiCheatDampingFactor = damping
                ),
                updatedAtIso = TimeUtils.nowIso(),
                room = room
            )
        }

        return assignRanksAndMovement(scored, previousRanksByRoomId)
    }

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
        val giftsByRoom = verifiedGifts.filter { it.roomId.isNotBlank() }.groupBy { it.roomId }
        val w = rules.popularityWeights

        val activeRooms = rooms.distinctBy { it.id }.filter { it.isActive }
        val scored = activeRooms.map { room ->
            val roomGifts = giftsByRoom[room.id].orEmpty()
            val roomViewers = viewersByRoom[room.id].orEmpty()
            val telemetry = telemetryByRoom[room.id]
            val antiCheat = evaluateAntiCheatSignals(room, roomGifts, roomViewers, telemetry, rules.roomRankWeights)
            val damping = antiCheat.fold(1.0) { acc, sig -> acc * sig.dampingMultiplier }.coerceIn(0.45, 1.0)

            val validViewers = maxOf(
                roomViewers.count { isQualifiedViewer(it, rules.roomRankWeights.minQualifiedWatchSeconds) },
                telemetry?.uniqueQualifiedViewers ?: 0,
                room.peakViewers
            ).coerceAtLeast(1)

            // 1) Viewer retention & qualified watch time (35%)
            val watchMinutes = telemetry?.qualifiedWatchMinutes
                ?: (validViewers * computeActiveDurationMinutes(room, nowMs).coerceAtMost(45) / 3)
            val retentionNorm = normalizeSignal(watchMinutes + validViewers * 2.5, scale = 35.0, maxUnits = 1000.0)

            // 2) Genuine engagement rate (25%)
            val interactions = (room.heartCount + (telemetry?.genuineInteractions ?: (room.heatScore / 5))).coerceAtLeast(0)
            val engagementRate = (interactions.toDouble() / validViewers.toDouble()).coerceIn(0.0, 50.0)
            val engagementNorm = normalizeSignal(engagementRate * 20.0 + sqrt(interactions.toDouble()) * 5.0, scale = 40.0, maxUnits = 1000.0)

            // 3) Unique valid viewers (20%)
            val viewerNorm = normalizeSignal(validViewers.toDouble(), scale = 12.0, maxUnits = 1000.0)

            // 4) Trending momentum (10%) - purely velocity/delta derived, zero fake labels
            val momentumRatio = telemetry?.recentMomentumRatio ?: computeVelocityRatio(room, roomGifts, nowMs)
            val momentumNorm = (momentumRatio * 420.0).coerceIn(0.0, 1000.0)

            // 5) Valid gift activity (10%) - strictly capped influence, not Diamonds received
            val giftDiversity = computeDiversityWeightedGiftActivity(
                roomGifts = roomGifts,
                fallbackRoomDiamonds = if (roomGifts.isEmpty()) room.diamondScore else 0,
                maxSingleSenderShare = rules.roomRankWeights.maxSingleSenderShareRatio
            )
            val giftNorm = normalizeSignal(giftDiversity, scale = 180.0, maxUnits = 1000.0)

            val retPts = (retentionNorm * w.retentionWatchTime).roundToInt()
            val engPts = (engagementNorm * w.engagementRate).roundToInt()
            val viewPts = (viewerNorm * w.uniqueValidViewers).roundToInt()
            val momPts = (momentumNorm * w.trendingMomentum).roundToInt()
            val giftPts = (giftNorm * w.giftActivity).roundToInt()

            val totalScore = ((retPts + engPts + viewPts + momPts + giftPts) * damping).roundToInt().coerceAtLeast(0)
            val isRealTrending = totalScore >= w.minTrendingScore && momentumRatio >= w.minMomentumDeltaRatio

            val hostMember = memberByUid[room.hostUid]
            GlobalRankEntry(
                id = "${GlobalRankCategory.POPULARITY.id}_${period.value}_${window.periodKey}_${room.id}",
                periodDocId = "${GlobalRankCategory.POPULARITY.id}_${period.value}_${window.periodKey}",
                category = GlobalRankCategory.POPULARITY.id,
                period = period.value,
                periodKey = window.periodKey,
                roomId = room.id,
                entryType = "room",
                uid = room.hostUid,
                username = hostMember?.username.orEmpty(),
                displayName = room.hostName.ifBlank { hostMember?.displayName ?: "Creator" },
                avatarUrl = room.hostAvatar.ifBlank { hostMember?.profilePicture.orEmpty() },
                roomName = room.title.ifBlank { "${room.hostName}'s Live" },
                roomThumbnail = room.coverUrl.ifBlank { room.hostAvatar },
                hostUid = room.hostUid,
                hostName = room.hostName.ifBlank { hostMember?.displayName ?: "Creator" },
                roomIsActive = room.isActive,
                uniqueViewers = validViewers,
                qualifiedWatchMinutes = watchMinutes,
                engagementActions = interactions,
                userLevel = hostMember?.userLevel ?: 1,
                vipLevel = hostMember?.vipLevel ?: 0,
                score = totalScore,
                giftCount = roomGifts.size,
                previousRank = previousRanksByRoomId[room.id] ?: 0,
                isTrending = isRealTrending,
                momentumScore = momentumRatio,
                breakdown = RankingScoreBreakdown(
                    engagementPoints = engPts,
                    retentionWatchPoints = retPts,
                    giftActivityPoints = giftPts,
                    uniqueViewersPoints = viewPts,
                    consistencyOrMomentumPoints = momPts,
                    antiCheatDampingFactor = damping
                ),
                updatedAtIso = TimeUtils.nowIso(),
                room = room
            )
        }

        return assignRanksAndMovement(scored, previousRanksByRoomId)
    }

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
     * Merges server-computed Firestore/BackendBridge entries for the active UTC period with local
     * real-time fallback computation only when server docs aren't populated yet.
     */
    fun mergeWithServerEntries(
        serverEntries: List<GlobalRankEntry>,
        computedFallback: List<GlobalRankEntry>,
        roomsById: Map<String, LiveRoom>
    ): List<GlobalRankEntry> {
        if (serverEntries.isEmpty()) return computedFallback
        return serverEntries
            .sortedWith(compareBy<GlobalRankEntry> { it.rank.takeIf { r -> r > 0 } ?: Int.MAX_VALUE }.thenByDescending { it.score })
            .mapIndexed { idx, entry ->
                val resolvedRank = if (entry.rank > 0) entry.rank else idx + 1
                entry.copy(
                    rank = resolvedRank,
                    room = entry.room ?: roomsById[entry.roomId]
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
            compareBy<GlobalRankEntry> { if (it.rank > 0) it.rank else Int.MAX_VALUE }
                .thenByDescending { it.score }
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
                    .thenByDescending { it.uniqueViewers }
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

    private fun computeDiversityWeightedGiftActivity(
        roomGifts: List<GiftTransaction>,
        fallbackRoomDiamonds: Int,
        maxSingleSenderShare: Double
    ): Double {
        if (roomGifts.isEmpty()) {
            return (fallbackRoomDiamonds.coerceAtLeast(0) * 0.70)
        }
        val bySender = roomGifts.groupBy { it.senderUid }
        val total = roomGifts.sumOf { it.diamondCost }.coerceAtLeast(1)
        val capPerSender = (total * maxSingleSenderShare).coerceAtLeast(250.0)
        val dampedVolume = bySender.values.sumOf { txs ->
            txs.sumOf { it.diamondCost }.toDouble().coerceAtMost(capPerSender)
        }
        val uniqueGiverBonus = bySender.size * 65.0
        return dampedVolume + uniqueGiverBonus
    }

    private fun computeActiveDurationMinutes(room: LiveRoom, nowMs: Long = System.currentTimeMillis()): Int {
        val created = room.createdAt?.toDate()?.time ?: return 12
        return (((nowMs - created) / 60_000L).toInt()).coerceAtLeast(1)
    }

    private fun computeVelocityRatio(
        room: LiveRoom,
        roomGifts: List<GiftTransaction>,
        nowMs: Long
    ): Double {
        val ageMins = computeActiveDurationMinutes(room, nowMs)
        val recentGifts = roomGifts.count { tx ->
            val ts = TimeUtils.parseIsoMillis(tx.createdAtIso)
            ts > 0L && (nowMs - ts) <= 15 * 60_000L
        }
        val viewerRate = room.peakViewers.toDouble() / ageMins.coerceAtLeast(1).toDouble()
        val heatRate = room.heatScore.toDouble() / (ageMins.coerceAtLeast(5) * 40.0)
        return ((recentGifts * 0.12) + (viewerRate * 0.08) + (heatRate * 0.15)).coerceIn(0.0, 1.5)
    }

    private fun normalizeSignal(raw: Double, scale: Double, maxUnits: Double): Double {
        if (raw <= 0.0) return 0.0
        val logScaled = ln(1.0 + (raw / scale.coerceAtLeast(1.0))) / ln(1.0 + 30.0)
        return (logScaled * maxUnits).coerceIn(0.0, maxUnits)
    }

    private fun resolveSupporterTier(diamondsSpent: Int): String = when {
        diamondsSpent >= 25_000 -> "Royal Patron"
        diamondsSpent >= 10_000 -> "Diamond Noble"
        diamondsSpent >= 2_500 -> "Gold Supporter"
        diamondsSpent >= 500 -> "Rising Patron"
        else -> "Supporter"
    }
}
