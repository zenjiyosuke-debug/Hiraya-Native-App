package com.example.data.domain

import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryRecommendationItem
import com.example.data.model.GiftTransaction
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RoomTelemetrySnapshot
import kotlin.math.abs

/**
 * Fair Exposure & Live Discovery Recommendation Engine.
 *
 * Connects Popularity Rank directly to Live & Discover feeds while preventing top-room monopoly via:
 * - Weighted scoring: Popularity Score + Retention + User Category Affinity + Follow Boost + Freshness + New-Host Boost
 * - Fair Exposure Rotation: Deterministic time-bucket tie-break & exploration slot insertion for qualifying rising hosts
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
        nowMs: Long = System.currentTimeMillis()
    ): List<DiscoveryRecommendationItem> {
        val activeRooms = rooms.distinctBy { it.id }.filter { it.isActive }
        if (activeRooms.isEmpty()) return emptyList()

        val popularityEntries = GlobalRankingEngine.computePopularityRankEntries(
            rooms = activeRooms,
            giftTransactions = giftTransactions,
            viewersByRoom = viewersByRoom,
            telemetryByRoom = telemetryByRoom,
            memberByUid = memberByUid,
            rules = rules,
            nowMs = nowMs
        ).associateBy { it.roomId }

        val w = rules.discoveryWeights
        val rotationBucket = (nowMs / (w.fairExposureRotationMinutes.coerceAtLeast(1) * 60_000L))

        val scored = activeRooms.map { room ->
            val popEntry = popularityEntries[room.id]
            val popScore = popEntry?.score ?: 0
            val popNorm = (popScore / 10.0).coerceIn(0.0, 100.0)

            val retentionNorm = ((popEntry?.breakdown?.retentionWatchPoints ?: 0) / 3.5).coerceIn(0.0, 100.0)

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
            val isNewOrRisingHost = hostLevel <= 20 || (room.peakViewers in 1..25 && (popEntry?.qualifiedWatchMinutes ?: 0) >= 2)
            val diversityNorm = if (isNewOrRisingHost) 100.0 else 25.0

            // Deterministic rotation jitter (+/- 6 pts) so equal-tier streams rotate smoothly without stale lock-in
            val rotationJitter = ((abs((room.id + "_" + rotationBucket).hashCode()) % 13) - 6).toDouble()

            val discoveryScore =
                (popNorm * w.popularityWeight) +
                    (retentionNorm * w.retentionWeight) +
                    (affinityNorm * w.categoryAffinityWeight) +
                    (followNorm * w.followBoost) +
                    (freshnessNorm * w.freshnessBoost) +
                    (diversityNorm * w.diversityNewHostBoost) +
                    rotationJitter

            val reasonTag = when {
                isFollowing -> "Following"
                popEntry?.isTrending == true -> "Trending"
                isNewOrRisingHost && freshnessNorm >= 70.0 -> "Rising Host"
                else -> ""
            }

            DiscoveryRecommendationItem(
                room = room,
                discoveryScore = discoveryScore,
                popularityScore = popScore,
                rankPosition = popEntry?.rank,
                isTrending = popEntry?.isTrending == true,
                isExplorationSlot = false,
                isFollowingHost = isFollowing,
                reasonTag = reasonTag
            )
        }

        val sortedPrimary = scored.sortedByDescending { it.discoveryScore }
        return applyFairExposureSlots(
            ordered = sortedPrimary,
            currentUid = currentUid,
            interval = w.explorationSlotInterval.coerceAtLeast(2),
            maxExplorationSlots = w.explorationSlotQuota.coerceAtLeast(1)
        )
    }

    private fun applyFairExposureSlots(
        ordered: List<DiscoveryRecommendationItem>,
        currentUid: String,
        interval: Int,
        maxExplorationSlots: Int
    ): List<DiscoveryRecommendationItem> {
        if (ordered.size <= interval) return ordered
        val explorationCandidates = ordered
            .drop(interval)
            .filter { item ->
                item.room.hostUid != currentUid &&
                    item.room.isActive &&
                    (item.reasonTag == "Rising Host" || item.room.peakViewers <= 30)
            }
            .take(maxExplorationSlots)

        if (explorationCandidates.isEmpty()) return ordered

        val candidateIds = explorationCandidates.map { it.room.id }.toSet()
        val remaining = ordered.filterNot { it.room.id in candidateIds }.toMutableList()
        val result = mutableListOf<DiscoveryRecommendationItem>()
        var expIdx = 0
        var primaryIdx = 0

        while (primaryIdx < remaining.size || expIdx < explorationCandidates.size) {
            val slotPos = result.size + 1
            if (expIdx < explorationCandidates.size && slotPos % interval == 0) {
                result.add(explorationCandidates[expIdx].copy(isExplorationSlot = true))
                expIdx++
            } else if (primaryIdx < remaining.size) {
                result.add(remaining[primaryIdx])
                primaryIdx++
            } else if (expIdx < explorationCandidates.size) {
                result.add(explorationCandidates[expIdx].copy(isExplorationSlot = true))
                expIdx++
            }
        }
        return result
    }
}
