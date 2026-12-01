package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

object RoomTaskRewardTypes {
    const val FREE_HEAT_GIFT = "free_heat_gift"
    const val MYSTERY_PACK = "mystery_pack"
    const val AVATAR_FRAME = "avatar_frame"
    const val PENDANT = "pendant"
    const val ENTRANCE_EFFECT = "entrance_effect"
    const val CHAT_BUBBLE = "chat_bubble"
    const val MEDAL = "medal"
    const val PROFILE_DECOR = "profile_decor"
    const val ROOM_THEME = "room_theme"
    const val TEMP_PRIVILEGE = "temp_privilege"

    val EQUIPABLE_TYPES = setOf(
        AVATAR_FRAME,
        PENDANT,
        ENTRANCE_EFFECT,
        CHAT_BUBBLE,
        MEDAL,
        PROFILE_DECOR,
        ROOM_THEME,
        TEMP_PRIVILEGE
    )
}

object RoomTaskRarity {
    const val COMMON = "Common"
    const val RARE = "Rare"
    const val EPIC = "Epic"
    const val LEGENDARY = "Legendary"
    const val MYTHIC = "Mythic"
}

@Keep
@IgnoreExtraProperties
data class MysteryPackPoolItem(
    val id: String = "",
    val name: String = "",
    val rarity: String = RoomTaskRarity.COMMON,
    val weight: Int = 100,
    val itemType: String = RoomTaskRewardTypes.FREE_HEAT_GIFT,
    val itemId: String = "",
    val quantity: Int = 1,
    val durationHours: Int = 0,
    val icon: String = "\uD83D\uDD25"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "rarity" to rarity,
        "weight" to weight,
        "itemType" to itemType,
        "itemId" to itemId,
        "quantity" to quantity,
        "durationHours" to durationHours,
        "icon" to icon
    )
}

@Keep
@IgnoreExtraProperties
data class RoomTaskMilestoneConfig(
    val level: Int = 1,
    val threshold: Int = 1000,
    val title: String = "Level 1",
    val contributorRewardTitle: String = "",
    val contributorRewardType: String = RoomTaskRewardTypes.FREE_HEAT_GIFT,
    val contributorRewardId: String = "",
    val contributorRewardQty: Int = 1,
    val contributorDurationHours: Int = 0,
    val mysteryPackTier: String = "",
    val ownerBonusTitle: String = "",
    val ownerBonusType: String = RoomTaskRewardTypes.AVATAR_FRAME,
    val ownerBonusId: String = "",
    val ownerBonusQty: Int = 1,
    val ownerBonusDurationHours: Int = 24,
    val ownerBonusMysteryTier: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "level" to level,
        "threshold" to threshold,
        "title" to title,
        "contributorRewardTitle" to contributorRewardTitle,
        "contributorRewardType" to contributorRewardType,
        "contributorRewardId" to contributorRewardId,
        "contributorRewardQty" to contributorRewardQty,
        "contributorDurationHours" to contributorDurationHours,
        "mysteryPackTier" to mysteryPackTier,
        "ownerBonusTitle" to ownerBonusTitle,
        "ownerBonusType" to ownerBonusType,
        "ownerBonusId" to ownerBonusId,
        "ownerBonusQty" to ownerBonusQty,
        "ownerBonusDurationHours" to ownerBonusDurationHours,
        "ownerBonusMysteryTier" to ownerBonusMysteryTier
    )
}

@Keep
@IgnoreExtraProperties
data class RoomRegularTaskDef(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "beans",
    val frequency: String = "once_per_cycle", // once_per_cycle | recurring
    val targetCount: Int = 1,
    val maxCompletions: Int = 1,
    val bonusPoints: Int = 0,
    val rewardTitle: String = "",
    val rewardType: String = RoomTaskRewardTypes.FREE_HEAT_GIFT,
    val rewardId: String = "",
    val rewardQty: Int = 1,
    val rewardDurationHours: Int = 0,
    @get:PropertyName("isEnabled") @PropertyName("isEnabled")
    val isEnabled: Boolean = true
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "description" to description,
        "category" to category,
        "frequency" to frequency,
        "targetCount" to targetCount,
        "maxCompletions" to maxCompletions,
        "bonusPoints" to bonusPoints,
        "rewardTitle" to rewardTitle,
        "rewardType" to rewardType,
        "rewardId" to rewardId,
        "rewardQty" to rewardQty,
        "rewardDurationHours" to rewardDurationHours,
        "isEnabled" to isEnabled
    )
}

@Keep
@IgnoreExtraProperties
data class RoomDailyTaskConfig(
    val id: String = "global",
    @get:PropertyName("isEnabled") @PropertyName("isEnabled")
    val isEnabled: Boolean = true,
    val eligibleRoomTypes: List<String> = listOf("multi_guest", "voice", "video"),
    val timezoneId: String = "Asia/Manila",
    val resetHour: Int = 0,
    val resetMinute: Int = 0,
    val claimWindowHours: Int = 48,
    val pointsPerBean: Int = 1,
    val micPointPerUniqueUid: Int = 1,
    val giverPointPerUniqueUid: Int = 1,
    @get:PropertyName("excludeHostFromMic") @PropertyName("excludeHostFromMic")
    val excludeHostFromMic: Boolean = true,
    val postThresholdWindowPolicy: String = "grace_window", // snapshot_at_unlock | grace_window | same_cycle
    val postThresholdGraceMinutes: Int = 5,
    val milestones: List<RoomTaskMilestoneConfig> = DEFAULT_MILESTONES,
    val regularTasks: List<RoomRegularTaskDef> = DEFAULT_REGULAR_TASKS,
    val mysteryPackPools: Map<String, List<MysteryPackPoolItem>> = DEFAULT_MYSTERY_POOLS,
    val updatedAtMs: Long = 0L,
    val updatedByUid: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "isEnabled" to isEnabled,
        "eligibleRoomTypes" to eligibleRoomTypes,
        "timezoneId" to timezoneId,
        "resetHour" to resetHour,
        "resetMinute" to resetMinute,
        "claimWindowHours" to claimWindowHours,
        "pointsPerBean" to pointsPerBean,
        "micPointPerUniqueUid" to micPointPerUniqueUid,
        "giverPointPerUniqueUid" to giverPointPerUniqueUid,
        "excludeHostFromMic" to excludeHostFromMic,
        "postThresholdWindowPolicy" to postThresholdWindowPolicy,
        "postThresholdGraceMinutes" to postThresholdGraceMinutes,
        "milestones" to milestones.map { it.toMap() },
        "regularTasks" to regularTasks.map { it.toMap() },
        "mysteryPackPools" to mysteryPackPools.mapValues { (_, list) -> list.map { it.toMap() } },
        "updatedAtMs" to updatedAtMs,
        "updatedByUid" to updatedByUid
    )

    companion object {
        val DEFAULT_MILESTONES = listOf(
            RoomTaskMilestoneConfig(
                level = 1,
                threshold = 1_000,
                title = "Spark Stage",
                contributorRewardTitle = "2x Free Heat Torch + Bronze Pack",
                contributorRewardType = RoomTaskRewardTypes.MYSTERY_PACK,
                contributorRewardId = "pack_bronze",
                contributorRewardQty = 1,
                mysteryPackTier = "bronze",
                ownerBonusTitle = "Host Heat Crown (12h)",
                ownerBonusType = RoomTaskRewardTypes.MEDAL,
                ownerBonusId = "medal_host_spark",
                ownerBonusQty = 1,
                ownerBonusDurationHours = 12
            ),
            RoomTaskMilestoneConfig(
                level = 2,
                threshold = 5_000,
                title = "Neon Rising",
                contributorRewardTitle = "Neon Pulse Frame (24h)",
                contributorRewardType = RoomTaskRewardTypes.AVATAR_FRAME,
                contributorRewardId = "frame_neon_pulse",
                contributorRewardQty = 1,
                contributorDurationHours = 24,
                ownerBonusTitle = "Host Silver Mystery Pack",
                ownerBonusType = RoomTaskRewardTypes.MYSTERY_PACK,
                ownerBonusId = "pack_silver",
                ownerBonusQty = 1,
                ownerBonusMysteryTier = "silver"
            ),
            RoomTaskMilestoneConfig(
                level = 3,
                threshold = 10_000,
                title = "Starlight Surge",
                contributorRewardTitle = "Silver Mystery Pack",
                contributorRewardType = RoomTaskRewardTypes.MYSTERY_PACK,
                contributorRewardId = "pack_silver",
                contributorRewardQty = 1,
                mysteryPackTier = "silver",
                ownerBonusTitle = "Starlight Stage Bubble (48h)",
                ownerBonusType = RoomTaskRewardTypes.CHAT_BUBBLE,
                ownerBonusId = "bubble_starlight",
                ownerBonusQty = 1,
                ownerBonusDurationHours = 48
            ),
            RoomTaskMilestoneConfig(
                level = 4,
                threshold = 30_000,
                title = "Crown Fever",
                contributorRewardTitle = "Gold Mystery Pack",
                contributorRewardType = RoomTaskRewardTypes.MYSTERY_PACK,
                contributorRewardId = "pack_gold",
                contributorRewardQty = 1,
                mysteryPackTier = "gold",
                ownerBonusTitle = "Crown Host Pendant (72h)",
                ownerBonusType = RoomTaskRewardTypes.PENDANT,
                ownerBonusId = "pendant_crown_host",
                ownerBonusQty = 1,
                ownerBonusDurationHours = 72
            ),
            RoomTaskMilestoneConfig(
                level = 5,
                threshold = 50_000,
                title = "Royal Constellation",
                contributorRewardTitle = "Royal Mystery Pack",
                contributorRewardType = RoomTaskRewardTypes.MYSTERY_PACK,
                contributorRewardId = "pack_royal",
                contributorRewardQty = 1,
                mysteryPackTier = "royal",
                ownerBonusTitle = "Royal Entrance Aura (72h)",
                ownerBonusType = RoomTaskRewardTypes.ENTRANCE_EFFECT,
                ownerBonusId = "entry_royal_aura",
                ownerBonusQty = 1,
                ownerBonusDurationHours = 72
            ),
            RoomTaskMilestoneConfig(
                level = 6,
                threshold = 100_000,
                title = "Mythic Zenith",
                contributorRewardTitle = "Mythic Mystery Pack",
                contributorRewardType = RoomTaskRewardTypes.MYSTERY_PACK,
                contributorRewardId = "pack_mythic",
                contributorRewardQty = 1,
                mysteryPackTier = "mythic",
                ownerBonusTitle = "Mythic Host Sovereign Pack",
                ownerBonusType = RoomTaskRewardTypes.MYSTERY_PACK,
                ownerBonusId = "pack_mythic",
                ownerBonusQty = 1,
                ownerBonusMysteryTier = "mythic"
            )
        )

        val DEFAULT_REGULAR_TASKS = listOf(
            RoomRegularTaskDef(
                id = "task_beans_500",
                title = "Heat Wave Gift Support",
                description = "Room receives 500 Beans today",
                category = "beans",
                frequency = "once_per_cycle",
                targetCount = 500,
                maxCompletions = 1,
                bonusPoints = 100,
                rewardTitle = "Free Heat Flare x2",
                rewardType = RoomTaskRewardTypes.FREE_HEAT_GIFT,
                rewardId = "heat_flare_free",
                rewardQty = 2
            ),
            RoomRegularTaskDef(
                id = "task_mic_3",
                title = "Stage Voices Assemble",
                description = "3 unique guests join with active mic",
                category = "mic",
                frequency = "once_per_cycle",
                targetCount = 3,
                maxCompletions = 1,
                bonusPoints = 75,
                rewardTitle = "Mic Spark Medal (24h)",
                rewardType = RoomTaskRewardTypes.MEDAL,
                rewardId = "medal_mic_spark",
                rewardQty = 1,
                rewardDurationHours = 24
            ),
            RoomRegularTaskDef(
                id = "task_givers_5",
                title = "Supporter Rally (Recurring)",
                description = "Every 3 unique givers unlock a Free Heat Cheer (up to 3x/day)",
                category = "givers",
                frequency = "recurring",
                targetCount = 3,
                maxCompletions = 3,
                bonusPoints = 50,
                rewardTitle = "Free Heat Cheer x1",
                rewardType = RoomTaskRewardTypes.FREE_HEAT_GIFT,
                rewardId = "heat_cheer_free",
                rewardQty = 1
            )
        )

        val DEFAULT_MYSTERY_POOLS: Map<String, List<MysteryPackPoolItem>> = mapOf(
            "bronze" to listOf(
                MysteryPackPoolItem("br_heat", "Free Heat Torch x2", RoomTaskRarity.COMMON, 55, RoomTaskRewardTypes.FREE_HEAT_GIFT, "heat_torch_free", 2, 0, "\uD83D\uDD25"),
                MysteryPackPoolItem("br_bubble", "Twilight Chat Bubble (24h)", RoomTaskRarity.RARE, 30, RoomTaskRewardTypes.CHAT_BUBBLE, "bubble_twilight", 1, 24, "\uD83D\uDCAC"),
                MysteryPackPoolItem("br_frame", "Violet Halo Frame (48h)", RoomTaskRarity.EPIC, 15, RoomTaskRewardTypes.AVATAR_FRAME, "frame_violet_halo", 1, 48, "\uD83C\uDF1F")
            ),
            "silver" to listOf(
                MysteryPackPoolItem("sv_heat", "Free Heat Flare x3", RoomTaskRarity.COMMON, 45, RoomTaskRewardTypes.FREE_HEAT_GIFT, "heat_flare_free", 3, 0, "\uD83D\uDD25"),
                MysteryPackPoolItem("sv_medal", "HIRAYA Supporter Medal (48h)", RoomTaskRarity.RARE, 30, RoomTaskRewardTypes.MEDAL, "medal_hiraya_supporter", 1, 48, "\uD83C\uDFC5"),
                MysteryPackPoolItem("sv_frame", "Cyan Prism Frame (72h)", RoomTaskRarity.EPIC, 20, RoomTaskRewardTypes.AVATAR_FRAME, "frame_cyan_prism", 1, 72, "\uD83D\uDC8E"),
                MysteryPackPoolItem("sv_entry", "Neon Comet Entrance (48h)", RoomTaskRarity.LEGENDARY, 5, RoomTaskRewardTypes.ENTRANCE_EFFECT, "entry_neon_comet", 1, 48, "\u2604\uFE0F")
            ),
            "gold" to listOf(
                MysteryPackPoolItem("gd_heat", "Free Golden Heat x5", RoomTaskRarity.COMMON, 35, RoomTaskRewardTypes.FREE_HEAT_GIFT, "heat_gold_free", 5, 0, "\uD83D\uDD25"),
                MysteryPackPoolItem("gd_bubble", "Gilded Royal Bubble (72h)", RoomTaskRarity.RARE, 30, RoomTaskRewardTypes.CHAT_BUBBLE, "bubble_gilded_royal", 1, 72, "\uD83D\uDC51"),
                MysteryPackPoolItem("gd_pendant", "Solstice Pendant (72h)", RoomTaskRarity.EPIC, 23, RoomTaskRewardTypes.PENDANT, "pendant_solstice", 1, 72, "\uD83E\uDE99"),
                MysteryPackPoolItem("gd_frame", "Solaris Crown Frame (7d)", RoomTaskRarity.LEGENDARY, 12, RoomTaskRewardTypes.AVATAR_FRAME, "frame_solaris_crown", 1, 168, "\uD83D\uDC51")
            ),
            "royal" to listOf(
                MysteryPackPoolItem("ry_heat", "Free Royal Heat x8", RoomTaskRarity.RARE, 35, RoomTaskRewardTypes.FREE_HEAT_GIFT, "heat_royal_free", 8, 0, "\uD83D\uDD25"),
                MysteryPackPoolItem("ry_entry", "Imperial Aurora Entrance (7d)", RoomTaskRarity.EPIC, 35, RoomTaskRewardTypes.ENTRANCE_EFFECT, "entry_imperial_aurora", 1, 168, "\u2728"),
                MysteryPackPoolItem("ry_frame", "Astral Sovereign Frame (7d)", RoomTaskRarity.LEGENDARY, 22, RoomTaskRewardTypes.AVATAR_FRAME, "frame_astral_sovereign", 1, 168, "\uD83D\uDC51"),
                MysteryPackPoolItem("ry_priv", "VIP Stage Priority Pass (7d)", RoomTaskRarity.MYTHIC, 8, RoomTaskRewardTypes.TEMP_PRIVILEGE, "priv_vip_stage", 1, 168, "\uD83C\uDFAB")
            ),
            "mythic" to listOf(
                MysteryPackPoolItem("my_heat", "Free Mythic Heat x12", RoomTaskRarity.EPIC, 30, RoomTaskRewardTypes.FREE_HEAT_GIFT, "heat_mythic_free", 12, 0, "\uD83D\uDD25"),
                MysteryPackPoolItem("my_bubble", "Celestial Dragon Bubble (14d)", RoomTaskRarity.LEGENDARY, 35, RoomTaskRewardTypes.CHAT_BUBBLE, "bubble_celestial", 1, 336, "\uD83D\uDC09"),
                MysteryPackPoolItem("my_frame", "HIRAYA Mythic Halo Frame (14d)", RoomTaskRarity.MYTHIC, 25, RoomTaskRewardTypes.AVATAR_FRAME, "frame_mythic_halo", 1, 336, "\uD83D\uDC51"),
                MysteryPackPoolItem("my_theme", "Obsidian Sovereign Room Theme (14d)", RoomTaskRarity.MYTHIC, 10, RoomTaskRewardTypes.ROOM_THEME, "theme_obsidian_sovereign", 1, 336, "\uD83C\uDFF0")
            )
        )
    }
}

@Keep
@IgnoreExtraProperties
data class RoomDailyTaskMilestoneSnapshot(
    val level: Int = 1,
    val threshold: Int = 1000,
    val completed: Boolean = false,
    val completedAtMs: Long = 0L,
    val eligibleContributorUids: List<String> = emptyList(),
    val ownerClaimed: Boolean = false,
    val ownerClaimedAtMs: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "level" to level,
        "threshold" to threshold,
        "completed" to completed,
        "completedAtMs" to completedAtMs,
        "eligibleContributorUids" to eligibleContributorUids,
        "ownerClaimed" to ownerClaimed,
        "ownerClaimedAtMs" to ownerClaimedAtMs
    )
}

@Keep
@IgnoreExtraProperties
data class RoomDailyTaskCycle(
    val roomId: String = "",
    val dateKey: String = "",
    val hostUid: String = "",
    val roomType: String = "multi_guest",
    val totalPoints: Int = 0,
    val beansPoints: Int = 0,
    val micPoints: Int = 0,
    val giverPoints: Int = 0,
    @get:PropertyName("beans_received") @PropertyName("beans_received")
    val beansReceived: Int = 0,
    @get:PropertyName("unique_givers_count") @PropertyName("unique_givers_count")
    val uniqueGiversCount: Int = 0,
    @get:PropertyName("unique_guests_count") @PropertyName("unique_guests_count")
    val uniqueGuestsCount: Int = 0,
    @get:PropertyName("heart_count") @PropertyName("heart_count")
    val heartCount: Int = 0,
    val currentLevel: Int = 0,
    val completedMilestones: List<Int> = emptyList(),
    val milestoneStates: Map<String, RoomDailyTaskMilestoneSnapshot> = emptyMap(),
    val regularTaskProgress: Map<String, Int> = emptyMap(),
    val regularTaskCompletions: Map<String, Int> = emptyMap(),
    @get:PropertyName("isDisabledByPunishment") @PropertyName("isDisabledByPunishment")
    val isDisabledByPunishment: Boolean = false,
    val punishmentReason: String = "",
    val hostRewardClaimed: Boolean = false,
    val participantClaimsCount: Int = 0,
    val cycleStartAtMs: Long = 0L,
    val cycleEndAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    fun isClaimWindowOpen(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMs <= 0L || nowMs <= expiresAtMs

    fun toLegacyDoc(): RoomDailyTaskDoc = RoomDailyTaskDoc(
        dateKey = dateKey,
        roomId = roomId,
        hostUid = hostUid,
        beansReceived = beansReceived,
        uniqueGiversCount = uniqueGiversCount,
        uniqueGuestsCount = uniqueGuestsCount,
        heartCount = heartCount,
        hostRewardClaimed = hostRewardClaimed,
        participantClaimsCount = participantClaimsCount
    )
}

@Keep
@IgnoreExtraProperties
data class RoomDailyTaskContributor(
    val uid: String = "",
    val roomId: String = "",
    val dateKey: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val beansSent: Int = 0,
    val beansPoints: Int = 0,
    val micPoints: Int = 0,
    val giverPoints: Int = 0,
    val totalPoints: Int = 0,
    val joinedMic: Boolean = false,
    val sentGift: Boolean = false,
    @get:PropertyName("isHost") @PropertyName("isHost")
    val isHost: Boolean = false,
    val lastContributionAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class MysteryPackRevealResult(
    val packTier: String = "bronze",
    val packTitle: String = "Mystery Gift Pack",
    val wonItemId: String = "",
    val wonItemName: String = "",
    val wonItemType: String = RoomTaskRewardTypes.FREE_HEAT_GIFT,
    val rarity: String = RoomTaskRarity.COMMON,
    val quantity: Int = 1,
    val durationHours: Int = 0,
    val icon: String = "\uD83C\uDF81",
    val rolledAtMs: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "packTier" to packTier,
        "packTitle" to packTitle,
        "wonItemId" to wonItemId,
        "wonItemName" to wonItemName,
        "wonItemType" to wonItemType,
        "rarity" to rarity,
        "quantity" to quantity,
        "durationHours" to durationHours,
        "icon" to icon,
        "rolledAtMs" to rolledAtMs
    )
}

@Keep
@IgnoreExtraProperties
data class RoomDailyTaskClaim(
    val id: String = "",
    val uid: String = "",
    val roomId: String = "",
    val dateKey: String = "",
    val claimKind: String = "contributor_milestone", // contributor_milestone | owner_milestone | regular_task
    val milestoneLevel: Int = 0,
    val taskId: String = "",
    val occurrence: Int = 1,
    val rewardType: String = "",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val rewardQty: Int = 1,
    val mysteryPackResult: MysteryPackRevealResult? = null,
    val claimedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class UserInventoryItem(
    val id: String = "",
    val uid: String = "",
    val itemId: String = "",
    val name: String = "",
    val itemType: String = RoomTaskRewardTypes.FREE_HEAT_GIFT,
    val rarity: String = RoomTaskRarity.COMMON,
    val icon: String = "\uD83C\uDF81",
    val quantity: Int = 1,
    @get:PropertyName("isEquipped") @PropertyName("isEquipped")
    val isEquipped: Boolean = false,
    @get:PropertyName("isTemporary") @PropertyName("isTemporary")
    val isTemporary: Boolean = false,
    val expiresAtMs: Long = 0L,
    val sourceRoomId: String = "",
    val sourceDateKey: String = "",
    val lastClaimId: String = "",
    val sourceLabel: String = "",
    val acquiredAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        isTemporary && expiresAtMs > 0L && nowMs >= expiresAtMs
}

@Keep
@IgnoreExtraProperties
data class RoomTaskRewardHistoryEntry(
    val id: String = "",
    val uid: String = "",
    val roomId: String = "",
    val roomTitle: String = "",
    val dateKey: String = "",
    val claimKind: String = "contributor_milestone",
    val milestoneLevel: Int = 0,
    val taskId: String = "",
    val rewardTitle: String = "",
    val rewardType: String = "",
    val rarity: String = RoomTaskRarity.COMMON,
    val mysteryPackTier: String = "",
    val quantity: Int = 1,
    val claimedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class RoomTaskAuditLog(
    val id: String = "",
    val action: String = "", // gift_reverse | cycle_disable | cycle_enable | config_update
    val roomId: String = "",
    val dateKey: String = "",
    val targetUid: String = "",
    val txId: String = "",
    val deltaBeans: Int = 0,
    val deltaPoints: Int = 0,
    val reason: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val createdAtMs: Long = 0L
)

data class MilestoneCelebrationEvent(
    val roomId: String,
    val dateKey: String,
    val level: Int,
    val title: String,
    val totalPoints: Int,
    val timestampMs: Long = System.currentTimeMillis()
)
