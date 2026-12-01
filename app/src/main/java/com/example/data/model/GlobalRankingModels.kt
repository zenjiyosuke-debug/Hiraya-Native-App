package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

enum class GlobalRankCategory(val id: String, val label: String) {
    ROOM("room", "Room Rank"),
    POPULARITY("popularity", "Popularity Rank"),
    RICH("rich", "Rich Rank");

    companion object {
        fun fromId(raw: String?): GlobalRankCategory = when (raw?.trim()?.lowercase()) {
            "room" -> ROOM
            "popularity" -> POPULARITY
            "rich" -> RICH
            else -> ROOM
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RoomRankWeights(
    val viewerEngagement: Double = 0.30,
    val retentionWatchTime: Double = 0.25,
    val giftActivity: Double = 0.25,
    val uniqueViewers: Double = 0.15,
    val liveConsistency: Double = 0.05,
    val maxSingleSenderShareRatio: Double = 0.45,
    val spamInteractionCapPerMinute: Int = 18,
    val minQualifiedWatchSeconds: Int = 60
)

@Keep
@IgnoreExtraProperties
data class PopularityRankWeights(
    val retentionWatchTime: Double = 0.35,
    val engagementRate: Double = 0.25,
    val uniqueValidViewers: Double = 0.20,
    val trendingMomentum: Double = 0.10,
    val giftActivity: Double = 0.10,
    val minTrendingScore: Int = 45,
    val minMomentumDeltaRatio: Double = 0.12
)

@Keep
@IgnoreExtraProperties
data class DiscoveryWeights(
    val popularityWeight: Double = 0.42,
    val retentionWeight: Double = 0.20,
    val categoryAffinityWeight: Double = 0.14,
    val followBoost: Double = 0.12,
    val freshnessBoost: Double = 0.08,
    val diversityNewHostBoost: Double = 0.08,
    val fairExposureRotationMinutes: Int = 15,
    val explorationSlotInterval: Int = 4,
    val explorationSlotQuota: Int = 2
)

@Keep
@IgnoreExtraProperties
data class RankingRulesConfig(
    val id: String = "global",
    val timezone: String = "UTC",
    val roomRankWeights: RoomRankWeights = RoomRankWeights(),
    val popularityWeights: PopularityRankWeights = PopularityRankWeights(),
    val discoveryWeights: DiscoveryWeights = DiscoveryWeights(),
    val updatedAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class RankingPeriodDoc(
    val id: String = "",
    val category: String = GlobalRankCategory.ROOM.id,
    val period: String = RankingPeriod.DAILY.value,
    val periodKey: String = "",
    val startsAtMs: Long = 0L,
    val endsAtMs: Long = 0L,
    val status: String = "active",
    val finalizedAtIso: String = "",
    val updatedAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class RankingScoreBreakdown(
    val engagementPoints: Int = 0,
    val retentionWatchPoints: Int = 0,
    val giftActivityPoints: Int = 0,
    val uniqueViewersPoints: Int = 0,
    val consistencyOrMomentumPoints: Int = 0,
    val antiCheatDampingFactor: Double = 1.0,
    val viewerDiversityScore: Double = 1.0,
    val roomQualityScore: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class GlobalRankEntry(
    val id: String = "",
    val periodDocId: String = "",
    val category: String = GlobalRankCategory.ROOM.id,
    val period: String = RankingPeriod.DAILY.value,
    val periodKey: String = "",
    val roomId: String = "",
    val entryType: String = "room", // "room" or "user"
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val roomName: String = "",
    val roomThumbnail: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val roomIsActive: Boolean = true,
    val uniqueViewers: Int = 0,
    val qualifiedWatchMinutes: Int = 0,
    val engagementActions: Int = 0,
    val userLevel: Int = 1,
    val vipLevel: Int = 0,
    val supporterTier: String = "",
    val score: Int = 0,
    val beansEarned: Int = 0,
    val diamondsSpent: Int = 0,
    val giftCount: Int = 0,
    val rank: Int = 0,
    val previousRank: Int = 0,
    val movement: String = "same", // "up", "down", "new", "same"
    val rankDelta: Int = 0,
    val isTrending: Boolean = false,
    val momentumScore: Double = 0.0,
    val breakdown: RankingScoreBreakdown = RankingScoreBreakdown(),
    val updatedAtIso: String = "",
    val room: LiveRoom? = null
)

@Keep
@IgnoreExtraProperties
data class RankingHistoryWinner(
    val rank: Int = 1,
    val entryType: String = "room",
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val roomThumbnail: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val score: Int = 0,
    val beansEarned: Int = 0,
    val diamondsSpent: Int = 0
)

@Keep
@IgnoreExtraProperties
data class RankingSnapshot(
    val id: String = "",
    val periodDocId: String = "",
    val category: String = GlobalRankCategory.ROOM.id,
    val period: String = RankingPeriod.DAILY.value,
    val periodKey: String = "",
    val periodLabel: String = "",
    val startsAtMs: Long = 0L,
    val endsAtMs: Long = 0L,
    val winners: List<RankingHistoryWinner> = emptyList(),
    val allEntries: List<RankingHistoryWinner> = emptyList(),
    val totalParticipants: Int = 0,
    val totalScore: Int = 0,
    val finalizedAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class RankingBadge(
    val id: String = "",
    val uid: String = "",
    val badgeKey: String = "",
    val label: String = "",
    val category: String = GlobalRankCategory.ROOM.id,
    val period: String = RankingPeriod.DAILY.value,
    val periodKey: String = "",
    val rank: Int = 1,
    val isPermanent: Boolean = false,
    val expiresAtMs: Long = 0L,
    val awardedAtIso: String = ""
) {
    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        isPermanent || expiresAtMs <= 0L || expiresAtMs > nowMs
}

@Keep
@IgnoreExtraProperties
data class RankingAuditLog(
    val id: String = "",
    val action: String = "",
    val category: String = GlobalRankCategory.ROOM.id,
    val period: String = RankingPeriod.DAILY.value,
    val periodKey: String = "",
    val targetId: String = "",
    val txId: String = "",
    val deltaScore: Int = 0,
    val reason: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val createdAtIso: String = ""
)

data class RankingSyncState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isFromCache: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedMs: Long = 0L
)

data class RoomTelemetrySnapshot(
    val roomId: String,
    val qualifiedWatchMinutes: Int = 0,
    val averageWatchMinutesPerViewer: Double = 0.0,
    val uniqueQualifiedViewers: Int = 0,
    val genuineInteractions: Int = 0,
    val suspiciousInteractionBursts: Int = 0,
    val previousWindowScore: Int = 0,
    val recentMomentumRatio: Double = 0.0
)

data class AntiCheatSignal(
    val targetId: String,
    val signalType: String, // "tap_burst", "viewer_churn", "whale_concentration"
    val severity: String, // "low", "medium", "flagged_for_review"
    val dampingMultiplier: Double,
    val autoBanned: Boolean = false,
    val reason: String
)

data class DiscoveryRecommendationItem(
    val room: LiveRoom,
    val discoveryScore: Double,
    val popularityScore: Int,
    val rankPosition: Int? = null,
    val isTrending: Boolean = false,
    val isExplorationSlot: Boolean = false,
    val isFollowingHost: Boolean = false,
    val reasonTag: String = "",
    val viewerDiversityScore: Double = 1.0,
    val roomQualityScore: Double = 0.0
)
