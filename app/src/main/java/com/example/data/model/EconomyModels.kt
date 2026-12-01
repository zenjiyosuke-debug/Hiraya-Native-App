package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class WalletAccount(
    val uid: String = "",
    val diamondBalance: Int = 0,
    val earningsDiamonds: Int = 0,
    val totalRecharged: Int = 0,
    val totalSpent: Int = 0,
    val lastTxId: String = "",
    val updatedAtIso: String = ""
)

data class DiamondPackage(
    val id: String,
    val label: String,
    val diamonds: Int,
    val bonusDiamonds: Int = 0,
    val amountPhp: Int,
    val amountCentavos: Int,
    val badge: String? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    val id: String = "",
    val uid: String = "",
    val type: String = "recharge",
    val amountDiamonds: Int = 0,
    val amountPhp: Int? = null,
    val title: String = "Wallet Transaction",
    val referenceId: String = "",
    val createdAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class RechargeOrder(
    val id: String = "",
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val packageId: String = "",
    val diamonds: Int = 0,
    val amountPhp: Int = 0,
    val amountCentavos: Int = 0,
    val paymongoSessionId: String = "",
    val paymongoPaymentId: String = "",
    val paymentMethod: String = "gcash",
    val status: String = "pending",
    val createdAtIso: String = "",
    val paidAtIso: String = "",
    val updatedAtIso: String = ""
)

data class VirtualGiftItem(
    val id: String,
    val name: String,
    val icon: String,
    val diamonds: Int,
    val creatorShare: Int,
    val tier: String,
    val animationType: String
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val receiverUid: String = "",
    val receiverName: String = "",
    val roomId: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftIcon: String = "",
    val diamondCost: Int = 0,
    val creatorShare: Int = 0,
    val status: String = "",
    val txType: String = "",
    val createdAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    val id: String = "",
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val diamonds: Int = 0,
    val phpEstimate: Int = 0,
    val gcashNumber: String = "",
    val accountName: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    val createdAtIso: String = "",
    val updatedAtIso: String = ""
)

data class MissionItem(
    val id: String,
    val title: String,
    val description: String,
    val rewardDiamonds: Int,
    val rewardXp: Int,
    val targetCount: Int,
    val category: String
)

@Keep
@IgnoreExtraProperties
data class UserMissionProgress(
    val id: String = "",
    val uid: String = "",
    val missionId: String = "",
    val progress: Int = 0,
    val claimed: Boolean = false,
    val rewardXp: Int = 0,
    val claimedAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class HirayaEvent(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "Event",
    val endsAtLabel: String = "",
    val rewardHighlight: String = "",
    val active: Boolean = true,
    val bannerUrl: String = "",
    val bannerUrls: List<String> = emptyList()
)

enum class RankingPeriod(val value: String, val label: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MONTHLY("monthly", "Monthly")
}

data class LeaderboardEntry(
    val rank: Int,
    val uid: String,
    val displayName: String,
    val avatarUrl: String,
    val score: Int,
    val secondaryLabel: String = "",
    val roomId: String = ""
)

@Keep
@IgnoreExtraProperties
data class ModerationQueueItem(
    val id: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val contextType: String = "post",
    val contentText: String = "",
    val decision: String = "review",
    val reason: String = "",
    val status: String = "pending_review",
    val reviewedByUid: String = "",
    val createdAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserWarning(
    val id: String = "",
    val targetUid: String = "",
    val issuedByUid: String = "",
    val issuedByName: String = "",
    val reason: String = "",
    val level: String = "warning",
    val createdAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class ReportAppeal(
    val id: String = "",
    val uid: String = "",
    val username: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "open",
    val adminNote: String = "",
    val createdAtIso: String = "",
    val updatedAtIso: String = ""
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    val id: String = "global",
    val maintenanceMode: Boolean = false,
    val allowNewRegistrations: Boolean = true,
    val minWithdrawalDiamonds: Int = 500,
    val diamondToPhpRate: Double = 0.45,
    val featuredBannerMessage: String = ""
)

data class ModerationAnalysisResult(
    val configured: Boolean,
    val decision: String,
    val blocked: Boolean,
    val confidence: Double,
    val reason: String
)
