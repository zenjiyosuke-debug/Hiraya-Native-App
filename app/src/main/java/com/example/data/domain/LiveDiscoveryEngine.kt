package com.example.data.domain

import com.example.core.TimeUtils
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryRecommendationItem
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RoomTelemetrySnapshot
import kotlin.math.abs
import kotlin.math.ln

/**
 * Balanced, Rank-Integrated Live Discovery Engine.
 *
 * Connects verified Beans-based Room Rank and Popularity Rank (UTC period-scoped) to Discover
 * visibility while preventing permanent top-host monopoly via:
 * - Balanced multi-signal scoring: Verified Room & Popularity Beans + Rank Tier + Live Activity & Retention +
 *   Viewer Category Affinity + Follows + Freshness + Emerging/New-Host Opportunity + Time-Bucket Rotation
 * - Anti-monopoly & Fair Feed Rotation: Periodic top-slot rotation and time-bucketed fair exposure
 *   slots so lower-ranked, new, and emerging hosts rotate into visible Discover positions without
 *   fabricating Top 1-3 badges or Beans.
 */
object LiveDiscoveryEngine {

    fun rankDiscoveryFeed(
        rooms: List<LiveRoom>,
        currentUid: String,
        followedHostUids: Set<String>,
        preferredCategories: Set<String>,
        activeCategory: DiscoveryCategory,
        giftTransactions: List<GiftTransaction> = emptyList(),
        viewersByRoom: Map<String, List<LiveRoomViewer>> = emptyMap(),
        telemetryByRoom: Map<String, RoomTelemetrySnapshot> = emptyMap(),
        memberByUid: Map<String, MemberDirectoryProfile> = emptyMap(),
        rules: RankingRulesConfig = RankingRulesConfig(),
        serverPopularityEntries: List<GlobalRankEntry> = emptyList(),
        serverRoomEntries: List<GlobalRankEntry> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): List<DiscoveryRecommendationItem> {
        val activeRooms = rooms.distinctBy { it.id }.filter { it.isActive }
        if (activeRooms.isEmpty()) return emptyList()

        val dailyWindow = TimeUtils.computeUtcRankingWindow(RankingPeriod.DAILY.value, nowMs)

        val computedPopularity = GlobalRankingEngine.computePopularityRankEntries(
            rooms = activeRooms,
            giftTransactions = giftTransactions,
            viewersByRoom = viewersByRoom,
            telemetryByRoom = telemetryByRoom,
            memberByUid = memberByUid,
            rules = rules,
            period = RankingPeriod.DAILY,
            nowMs = nowMs
        )
        val computedPopByHost = computedPopularity.associateBy { it.hostUid.ifBlank { it.uid } }
        val computedPopByRoom = computedPopularity.filter { it.roomId.isNotBlank() }.associateBy { it.roomId }

        val computedRooms = GlobalRankingEngine.computeRoomRankEntries(
            rooms = activeRooms,
            giftTransactions = giftTransactions,
            viewersByRoom = viewersByRoom,
            telemetryByRoom = telemetryByRoom,
            memberByUid = memberByUid,
            rules = rules,
            period = RankingPeriod.DAILY,
            nowMs = nowMs
        )
        val computedRoomById = computedRooms.filter { it.roomId.isNotBlank() }.associateBy { it.roomId }

        // Only accept verified Beans-earned server entries matching the active UTC Daily period
        val validServerPop = serverPopularityEntries.filter {
            it.category == GlobalRankCategory.POPULARITY.id &&
                it.period == RankingPeriod.DAILY.value &&
                (it.periodKey.isBlank() || it.periodKey == dailyWindow.periodKey) &&
                it.beansEarned > 0
        }
        val serverPopByHost = validServerPop
            .filter { it.hostUid.isNotBlank() || it.uid.isNotBlank() }
            .associateBy { it.hostUid.ifBlank { it.uid } }
        val serverPopByRoom = validServerPop
            .filter { it.roomId.isNotBlank() }
            .associateBy { it.roomId }

        val validServerRoom = serverRoomEntries.filter {
            it.category == GlobalRankCategory.ROOM.id &&
                it.period == RankingPeriod.DAILY.value &&
                (it.periodKey.isBlank() || it.periodKey == dailyWindow.periodKey) &&
                it.beansEarned > 0 &&
                it.roomId.isNotBlank()
        }
        val serverRoomById = validServerRoom.associateBy { it.roomId }

        val primaryRoomIdByHost = activeRooms
            .groupBy { it.hostUid }
            .mapValues { (_, hostRooms) -> hostRooms.first().id }

        val w = rules.discoveryWeights
        val rotationBucket = (nowMs / (w.fairExposureRotationMinutes.coerceAtLeast(1) * 60_000L))

        val scored = activeRooms.map { room ->
            val isPrimaryHostRoom = primaryRoomIdByHost[room.hostUid] == room.id
            val computedPopEntry = computedPopByRoom[room.id]
                ?: computedPopByHost[room.hostUid]?.takeIf { it.roomId.isBlank() && isPrimaryHostRoom }
            val serverPopEntry = serverPopByRoom[room.id]
                ?: serverPopByHost[room.hostUid]?.takeIf {
                    it.roomId.isBlank() && isPrimaryHostRoom
                }

            val computedPopBeans = computedPopEntry?.beansEarned ?: 0
            val serverPopBeans = serverPopEntry?.beansEarned ?: 0
            val popBeans = maxOf(serverPopBeans, computedPopBeans)
            val popRank = if (popBeans > 0) {
                if (computedPopBeans > serverPopBeans) {
                    computedPopEntry?.rank?.takeIf { it > 0 }
                } else {
                    serverPopEntry?.rank?.takeIf { it > 0 } ?: computedPopEntry?.rank?.takeIf { it > 0 }
                }
            } else {
                null
            }

            val computedRoomEntry = computedRoomById[room.id]
            val serverRoomEntry = serverRoomById[room.id]
            val computedRoomBeans = computedRoomEntry?.beansEarned ?: 0
            val serverRoomBeans = serverRoomEntry?.beansEarned ?: 0
            val roomBeans = maxOf(serverRoomBeans, computedRoomBeans)
            val roomRank = if (roomBeans > 0) {
                if (computedRoomBeans > serverRoomBeans) {
                    computedRoomEntry?.rank?.takeIf { it > 0 }
                } else {
                    serverRoomEntry?.rank?.takeIf { it > 0 } ?: computedRoomEntry?.rank?.takeIf { it > 0 }
                }
            } else {
                null
            }

            val effectiveBeans = maxOf(popBeans, roomBeans)
            val effectiveRank = if (effectiveBeans > 0) {
                listOfNotNull(roomRank, popRank).minOrNull()
            } else {
                null
            }
            val isTrending = effectiveBeans > 0 && (
                (serverPopEntry?.isTrending == true) ||
                    (computedPopEntry?.isTrending == true) ||
                    (serverRoomEntry?.isTrending == true)
                )

            // Smooth log-normalization for verified Beans earned (0 -> 0, 500 -> ~35, 10k -> ~77, 50k+ -> 100)
            val popNorm = logNorm(popBeans, scale = 50.0, maxRatio = 1000.0)
            val roomNorm = logNorm(roomBeans, scale = 50.0, maxRatio = 1000.0)
            val combinedRankNorm = when {
                popNorm > 0.0 && roomNorm > 0.0 -> (popNorm * 0.55) + (roomNorm * 0.45)
                else -> maxOf(popNorm, roomNorm)
            }
            val rankTierBonus = when (effectiveRank) {
                1 -> 20.0
                2 -> 15.0
                3 -> 11.0
                in 4..10 -> 6.0
                null -> 0.0
                else -> 3.0
            }

            val telemetry = telemetryByRoom[room.id]
            val qualifiedMinutes = telemetry?.qualifiedWatchMinutes
                ?: maxOf(0, room.peakViewers * 2)
            val retentionNorm = logNorm(qualifiedMinutes, scale = 8.0, maxRatio = 40.0)
            val genuineHearts = if ((telemetry?.suspiciousInteractionBursts ?: 0) > 0) {
                minOf(room.heartCount, 30)
            } else {
                maxOf(room.heartCount, telemetry?.genuineInteractions ?: 0)
            }
            val engagementNorm = logNorm(genuineHearts + (room.peakViewers * 4), scale = 25.0, maxRatio = 80.0)
            val liveActivityNorm = (retentionNorm * 0.65) + (engagementNorm * 0.35)

            val viewerDiversity = computedRoomEntry?.breakdown?.viewerDiversityScore
                ?: computedPopEntry?.breakdown?.viewerDiversityScore
                ?: serverRoomEntry?.breakdown?.viewerDiversityScore
                ?: serverPopEntry?.breakdown?.viewerDiversityScore
                ?: 0.5
            val roomQuality = computedRoomEntry?.breakdown?.roomQualityScore
                ?: computedPopEntry?.breakdown?.roomQualityScore
                ?: if (room.title.isNotBlank() && (room.coverUrl.isNotBlank() || room.hostAvatar.isNotBlank())) 70.0 else 40.0

            val catMatchesActive = activeCategory == DiscoveryCategory.ALL ||
                room.category.equals(activeCategory.label, ignoreCase = true)
            val catMatchesPref = preferredCategories.any { it.equals(room.category, ignoreCase = true) }
            val affinityNorm = when {
                catMatchesPref && catMatchesActive -> 100.0
                catMatchesPref || catMatchesActive -> 65.0
                else -> 15.0
            }

            val isFollowing = room.hostUid in followedHostUids
            val followNorm = if (isFollowing) 100.0 else 0.0

            val ageMinutes = ((nowMs - (room.createdAt?.toDate()?.time ?: nowMs)) / 60_000L).coerceAtLeast(0L)
            val freshnessNorm = when {
                ageMinutes <= 20L -> 100.0
                ageMinutes <= 60L -> 70.0
                ageMinutes <= 180L -> 40.0
                else -> 15.0
            }

            val hostLevel = memberByUid[room.hostUid]?.userLevel ?: 1
            val isNewOrRisingHost = hostLevel <= 20 ||
                (room.peakViewers in 1..25 && ((computedPopEntry?.qualifiedWatchMinutes ?: telemetry?.qualifiedWatchMinutes ?: 0) >= 2))
            val isLowerRankedOrUnranked = effectiveRank == null || effectiveRank > 3
            val diversityNewHostNorm = when {
                isNewOrRisingHost -> 100.0
                isLowerRankedOrUnranked -> 60.0
                else -> 20.0
            }

            // Deterministic time-bucket rotation jitter prevents permanent top-slot lock-in
            val jitterSpan = if (effectiveRank != null && effectiveRank <= 3) 4 else 6
            val rotationJitter = ((abs((room.id + "_" + rotationBucket).hashCode()) % (jitterSpan * 2 + 1)) - jitterSpan).toDouble()

            val discoveryScore =
                (combinedRankNorm * w.popularityWeight) +
                    rankTierBonus +
                    (liveActivityNorm * w.retentionWeight) +
                    (affinityNorm * w.categoryAffinityWeight) +
                    (followNorm * w.followBoost) +
                    (freshnessNorm * w.freshnessBoost) +
                    (diversityNewHostNorm * w.diversityNewHostBoost) +
                    (roomQuality * 0.06) +
                    (viewerDiversity * 8.0) +
                    rotationJitter

            val reasonTag = when {
                isFollowing -> "Following"
                isTrending -> "Trending"
                isNewOrRisingHost && freshnessNorm >= 70.0 -> "Rising Host"
                else -> ""
            }

            DiscoveryRecommendationItem(
                room = room,
                discoveryScore = discoveryScore,
                popularityScore = effectiveBeans,
                rankPosition = effectiveRank,
                isTrending = isTrending,
                isExplorationSlot = false,
                isFollowingHost = isFollowing,
                reasonTag = reasonTag,
                viewerDiversityScore = viewerDiversity,
                roomQualityScore = roomQuality
            )
        }

        val sortedPrimary = scored
            .distinctBy { it.room.id }
            .sortedWith(
                compareByDescending<DiscoveryRecommendationItem> { it.discoveryScore }
                    .thenByDescending { it.popularityScore }
                    .thenBy { it.rankPosition ?: Int.MAX_VALUE }
                    .thenByDescending { it.room.peakViewers }
            )

        return applyFairFeedRotation(
            ordered = sortedPrimary,
            currentUid = currentUid,
            rotationBucket = rotationBucket,
            interval = w.explorationSlotInterval.coerceAtLeast(3),
            maxFairSlots = w.explorationSlotQuota.coerceAtLeast(1)
        )
    }

    private fun applyFairFeedRotation(
        ordered: List<DiscoveryRecommendationItem>,
        currentUid: String,
        rotationBucket: Long,
        interval: Int,
        maxFairSlots: Int
    ): List<DiscoveryRecommendationItem> {
        if (ordered.size <= 2) return ordered

        val working = ordered.toMutableList()

        // Anti-monopoly top-slot wave: 1 out of every 3 rotation buckets, let runner-up lead slot 0
        if (working.size >= 3 && (rotationBucket % 3L) == 2L && working[0].rankPosition == 1) {
            val runnerUpIdx = working.indexOfFirst { idxItem ->
                idxItem.room.id != working[0].room.id &&
                    idxItem.room.isActive &&
                    (idxItem.rankPosition in 2..3 || idxItem.isFollowingHost || idxItem.reasonTag == "Rising Host")
            }
            if (runnerUpIdx > 0) {
                val displaced = working[0]
                working[0] = working[runnerUpIdx]
                working[runnerUpIdx] = displaced
            }
        }

        if (working.size <= interval) return working

        val pool = working
            .drop(interval - 1)
            .filter { item ->
                item.room.hostUid != currentUid &&
                    item.room.isActive &&
                    (item.rankPosition == null || item.rankPosition > 3)
            }
        if (pool.isEmpty()) return working

        // Rotate deterministically through emerging/lower-ranked candidates so everyone gets turns
        val startOffset = (abs(rotationBucket) % pool.size.toLong()).toInt()
        val rotatedCandidates = buildList {
            for (i in pool.indices) {
                if (size >= maxFairSlots) break
                add(pool[(startOffset + i) % pool.size])
            }
        }
        val candidateIds = rotatedCandidates.map { it.room.id }.toSet()
        val remaining = working.filterNot { it.room.id in candidateIds }

        val result = ArrayList<DiscoveryRecommendationItem>(working.size)
        var remIdx = 0
        var candIdx = 0
        while (remIdx < remaining.size || candIdx < rotatedCandidates.size) {
            val oneBasedPos = result.size + 1
            if (candIdx < rotatedCandidates.size && oneBasedPos % interval == 0) {
                result.add(rotatedCandidates[candIdx].copy(isExplorationSlot = true))
                candIdx++
            } else if (remIdx < remaining.size) {
                result.add(remaining[remIdx])
                remIdx++
            } else {
                result.add(rotatedCandidates[candIdx].copy(isExplorationSlot = true))
                candIdx++
            }
        }
        return result.distinctBy { it.room.id }
    }

    private fun logNorm(value: Int, scale: Double, maxRatio: Double): Double {
        if (value <= 0) return 0.0
        return ((ln(1.0 + value.toDouble() / scale) / ln(1.0 + maxRatio)) * 100.0).coerceIn(0.0, 100.0)
    }
}
