package com.example.data.domain

import com.example.data.model.LiveRoom
import com.example.data.model.MysteryPackPoolItem
import com.example.data.model.MysteryPackRevealResult
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskMilestoneSnapshot
import com.example.data.model.RoomRegularTaskDef
import com.example.data.model.RoomTaskMilestoneConfig
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.UserAccount
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val cycleDateKeyFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
}

data class CycleWindow(
    val dateKey: String,
    val cycleStartAtMs: Long,
    val cycleEndAtMs: Long,
    val expiresAtMs: Long,
    val countdownMs: Long
)

data class GiftContributionOutcome(
    val cycle: RoomDailyTaskCycle,
    val contributor: RoomDailyTaskContributor,
    val addedPoints: Int,
    val newlyUnlockedLevels: List<Int>,
    val isNewUniqueGiver: Boolean
)

data class MicContributionOutcome(
    val cycle: RoomDailyTaskCycle,
    val contributor: RoomDailyTaskContributor,
    val awarded: Boolean,
    val reason: String,
    val newlyUnlockedLevels: List<Int>
)

data class ClaimValidationResult(
    val allowed: Boolean,
    val reason: String = "",
    val deterministicClaimId: String = ""
)

object RoomDailyTaskEngine {

    private val secureRng = SecureRandom()

    private val INVALID_GIFT_STATUSES = setOf(
        "failed", "canceled", "cancelled", "reversed", "fraudulent", "pending"
    )

    fun computeCycleWindow(
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "Asia/Manila",
        resetHour: Int = 0,
        resetMinute: Int = 0,
        claimWindowHours: Int = 48
    ): CycleWindow {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { "Asia/Manila" })
        val cal = Calendar.getInstance(tz, Locale.US).apply { timeInMillis = nowMs }

        val anchorToday = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, resetHour.coerceIn(0, 23))
            set(Calendar.MINUTE, resetMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val cycleStartCal = if (cal.timeInMillis >= anchorToday.timeInMillis) {
            anchorToday
        } else {
            (anchorToday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        }

        val cycleEndCal = (cycleStartCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }

        val fmt = (cycleDateKeyFmt.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)).apply {
            if (timeZone.id != tz.id) timeZone = tz
        }
        val dateKey = fmt.format(Date(cycleStartCal.timeInMillis))
        val cycleStartAtMs = cycleStartCal.timeInMillis
        val cycleEndAtMs = cycleEndCal.timeInMillis
        val expiresAtMs = cycleEndAtMs + claimWindowHours.coerceAtLeast(1) * 3_600_000L
        val countdownMs = (cycleEndAtMs - nowMs).coerceAtLeast(0L)

        return CycleWindow(
            dateKey = dateKey,
            cycleStartAtMs = cycleStartAtMs,
            cycleEndAtMs = cycleEndAtMs,
            expiresAtMs = expiresAtMs,
            countdownMs = countdownMs
        )
    }

    fun isRoomEligible(room: LiveRoom, config: RoomDailyTaskConfig): Boolean {
        if (!config.isEnabled) return false
        if (room.isRestricted) return false
        return room.roomType in config.eligibleRoomTypes
    }

    fun isPunishmentActive(
        room: LiveRoom?,
        cycle: RoomDailyTaskCycle?,
        hostAccount: UserAccount? = null
    ): Boolean {
        if (cycle?.isDisabledByPunishment == true) return true
        if (room?.isRestricted == true) return true
        if (hostAccount?.isMuted == true) return true
        if (hostAccount?.accountStatus in setOf("suspended", "rejected")) return true
        return false
    }

    fun newEmptyCycle(
        roomId: String,
        hostUid: String,
        roomType: String,
        window: CycleWindow,
        isDisabledByPunishment: Boolean = false,
        punishmentReason: String = ""
    ): RoomDailyTaskCycle = RoomDailyTaskCycle(
        roomId = roomId,
        dateKey = window.dateKey,
        hostUid = hostUid,
        roomType = roomType,
        totalPoints = 0,
        beansPoints = 0,
        micPoints = 0,
        giverPoints = 0,
        beansReceived = 0,
        uniqueGiversCount = 0,
        uniqueGuestsCount = 0,
        heartCount = 0,
        currentLevel = 0,
        completedMilestones = emptyList(),
        milestoneStates = emptyMap(),
        regularTaskProgress = emptyMap(),
        regularTaskCompletions = emptyMap(),
        isDisabledByPunishment = isDisabledByPunishment,
        punishmentReason = punishmentReason,
        cycleStartAtMs = window.cycleStartAtMs,
        cycleEndAtMs = window.cycleEndAtMs,
        expiresAtMs = window.expiresAtMs,
        updatedAtMs = System.currentTimeMillis()
    )

    fun effectiveBeansFromGift(diamondCost: Int, creatorShare: Int): Int {
        return when {
            creatorShare > 0 -> creatorShare
            diamondCost > 0 -> diamondCost
            else -> 0
        }
    }

    fun applyGiftContribution(
        cycle: RoomDailyTaskCycle,
        existingContributor: RoomDailyTaskContributor?,
        existingContributors: List<RoomDailyTaskContributor>,
        senderUid: String,
        senderName: String,
        senderAvatar: String,
        diamondCost: Int,
        creatorShare: Int,
        txStatus: String,
        config: RoomDailyTaskConfig,
        nowMs: Long = System.currentTimeMillis()
    ): Result<GiftContributionOutcome> {
        if (cycle.isDisabledByPunishment) {
            return Result.failure(IllegalStateException("Room daily tasks disabled due to active restriction."))
        }
        if (senderUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Sender UID required."))
        }
        val normalizedStatus = txStatus.trim().lowercase(Locale.US)
        if (normalizedStatus in INVALID_GIFT_STATUSES || normalizedStatus != "completed") {
            return Result.failure(IllegalStateException("Gift transaction status '$txStatus' is not eligible for daily task points."))
        }
        val beans = effectiveBeansFromGift(diamondCost = diamondCost, creatorShare = creatorShare)
        if (beans <= 0) {
            return Result.failure(IllegalArgumentException("Zero or negative bean value cannot earn points."))
        }

        val baseContributor = existingContributor ?: RoomDailyTaskContributor(
            uid = senderUid,
            roomId = cycle.roomId,
            dateKey = cycle.dateKey,
            displayName = senderName.ifBlank { "Supporter" },
            avatarUrl = senderAvatar,
            isHost = senderUid == cycle.hostUid
        )

        val addedBeansPoints = beans * config.pointsPerBean.coerceAtLeast(1)
        val isNewGiver = !baseContributor.sentGift
        val addedGiverPoints = if (isNewGiver) config.giverPointPerUniqueUid.coerceAtLeast(1) else 0

        val updatedContributor = baseContributor.copy(
            displayName = senderName.ifBlank { baseContributor.displayName },
            avatarUrl = senderAvatar.ifBlank { baseContributor.avatarUrl },
            beansSent = baseContributor.beansSent + beans,
            beansPoints = baseContributor.beansPoints + addedBeansPoints,
            giverPoints = baseContributor.giverPoints + addedGiverPoints,
            totalPoints = baseContributor.beansPoints + addedBeansPoints + baseContributor.micPoints + baseContributor.giverPoints + addedGiverPoints,
            sentGift = true,
            lastContributionAtMs = nowMs
        )

        val nextBeansReceived = cycle.beansReceived + beans
        val nextBeansPoints = cycle.beansPoints + addedBeansPoints
        val nextUniqueGivers = cycle.uniqueGiversCount + if (isNewGiver) 1 else 0
        val nextGiverPoints = cycle.giverPoints + addedGiverPoints
        val nextTotalPoints = nextBeansPoints + cycle.micPoints + nextGiverPoints

        val mergedContributors = (existingContributors.filterNot { it.uid == senderUid } + updatedContributor)
            .filter { it.totalPoints > 0 }
        val eligibleUids = mergedContributors.map { it.uid }.distinct()

        val (nextSnapshots, newlyUnlocked, nextCurrentLevel) = evaluateMilestones(
            existingStates = cycle.milestoneStates,
            milestones = config.milestones,
            newTotalPoints = nextTotalPoints,
            eligibleUids = eligibleUids,
            nowMs = nowMs,
            postThresholdWindowPolicy = config.postThresholdWindowPolicy,
            postThresholdGraceMinutes = config.postThresholdGraceMinutes
        )

        val (nextRegProgress, nextRegCompletions) = updateRegularTasksProgress(
            tasks = config.regularTasks,
            currentProgress = cycle.regularTaskProgress,
            currentCompletions = cycle.regularTaskCompletions,
            beansTotal = nextBeansReceived,
            micTotal = cycle.uniqueGuestsCount,
            giversTotal = nextUniqueGivers
        )

        val updatedCycle = cycle.copy(
            beansReceived = nextBeansReceived,
            beansPoints = nextBeansPoints,
            uniqueGiversCount = nextUniqueGivers,
            giverPoints = nextGiverPoints,
            totalPoints = nextTotalPoints,
            currentLevel = nextCurrentLevel,
            completedMilestones = nextSnapshots.values.filter { it.completed }.map { it.level }.sorted(),
            milestoneStates = nextSnapshots,
            regularTaskProgress = nextRegProgress,
            regularTaskCompletions = nextRegCompletions,
            updatedAtMs = nowMs
        )

        return Result.success(
            GiftContributionOutcome(
                cycle = updatedCycle,
                contributor = updatedContributor,
                addedPoints = addedBeansPoints + addedGiverPoints,
                newlyUnlockedLevels = newlyUnlocked,
                isNewUniqueGiver = isNewGiver
            )
        )
    }

    fun applyMicParticipation(
        cycle: RoomDailyTaskCycle,
        existingContributor: RoomDailyTaskContributor?,
        existingContributors: List<RoomDailyTaskContributor>,
        uid: String,
        displayName: String,
        avatarUrl: String,
        isHost: Boolean,
        micActivated: Boolean,
        config: RoomDailyTaskConfig,
        nowMs: Long = System.currentTimeMillis()
    ): MicContributionOutcome {
        if (cycle.isDisabledByPunishment) {
            val c = existingContributor ?: RoomDailyTaskContributor(uid = uid, roomId = cycle.roomId, dateKey = cycle.dateKey, isHost = isHost)
            return MicContributionOutcome(cycle, c, awarded = false, reason = "punishment_disabled", newlyUnlockedLevels = emptyList())
        }
        if (uid.isBlank()) {
            val c = existingContributor ?: RoomDailyTaskContributor(uid = uid, roomId = cycle.roomId, dateKey = cycle.dateKey, isHost = isHost)
            return MicContributionOutcome(cycle, c, awarded = false, reason = "invalid_uid", newlyUnlockedLevels = emptyList())
        }
        if (!micActivated) {
            val c = existingContributor ?: RoomDailyTaskContributor(uid = uid, roomId = cycle.roomId, dateKey = cycle.dateKey, displayName = displayName, avatarUrl = avatarUrl, isHost = isHost)
            return MicContributionOutcome(cycle, c, awarded = false, reason = "mic_not_activated", newlyUnlockedLevels = emptyList())
        }
        if (config.excludeHostFromMic && (isHost || uid == cycle.hostUid)) {
            val c = existingContributor ?: RoomDailyTaskContributor(uid = uid, roomId = cycle.roomId, dateKey = cycle.dateKey, displayName = displayName, avatarUrl = avatarUrl, isHost = true)
            return MicContributionOutcome(cycle, c, awarded = false, reason = "host_excluded_from_mic_point", newlyUnlockedLevels = emptyList())
        }
        val baseContributor = existingContributor ?: RoomDailyTaskContributor(
            uid = uid,
            roomId = cycle.roomId,
            dateKey = cycle.dateKey,
            displayName = displayName.ifBlank { "Guest" },
            avatarUrl = avatarUrl,
            isHost = false
        )
        if (baseContributor.joinedMic) {
            return MicContributionOutcome(cycle, baseContributor, awarded = false, reason = "already_counted_in_cycle", newlyUnlockedLevels = emptyList())
        }

        val addedMicPoints = config.micPointPerUniqueUid.coerceAtLeast(1)
        val updatedContributor = baseContributor.copy(
            displayName = displayName.ifBlank { baseContributor.displayName },
            avatarUrl = avatarUrl.ifBlank { baseContributor.avatarUrl },
            micPoints = baseContributor.micPoints + addedMicPoints,
            totalPoints = baseContributor.beansPoints + baseContributor.micPoints + addedMicPoints + baseContributor.giverPoints,
            joinedMic = true,
            lastContributionAtMs = nowMs
        )

        val nextGuests = cycle.uniqueGuestsCount + 1
        val nextMicPoints = cycle.micPoints + addedMicPoints
        val nextTotalPoints = cycle.beansPoints + nextMicPoints + cycle.giverPoints

        val mergedContributors = (existingContributors.filterNot { it.uid == uid } + updatedContributor)
            .filter { it.totalPoints > 0 }
        val eligibleUids = mergedContributors.map { it.uid }.distinct()

        val (nextSnapshots, newlyUnlocked, nextCurrentLevel) = evaluateMilestones(
            existingStates = cycle.milestoneStates,
            milestones = config.milestones,
            newTotalPoints = nextTotalPoints,
            eligibleUids = eligibleUids,
            nowMs = nowMs,
            postThresholdWindowPolicy = config.postThresholdWindowPolicy,
            postThresholdGraceMinutes = config.postThresholdGraceMinutes
        )

        val (nextRegProgress, nextRegCompletions) = updateRegularTasksProgress(
            tasks = config.regularTasks,
            currentProgress = cycle.regularTaskProgress,
            currentCompletions = cycle.regularTaskCompletions,
            beansTotal = cycle.beansReceived,
            micTotal = nextGuests,
            giversTotal = cycle.uniqueGiversCount
        )

        val updatedCycle = cycle.copy(
            uniqueGuestsCount = nextGuests,
            micPoints = nextMicPoints,
            totalPoints = nextTotalPoints,
            currentLevel = nextCurrentLevel,
            completedMilestones = nextSnapshots.values.filter { it.completed }.map { it.level }.sorted(),
            milestoneStates = nextSnapshots,
            regularTaskProgress = nextRegProgress,
            regularTaskCompletions = nextRegCompletions,
            updatedAtMs = nowMs
        )

        return MicContributionOutcome(
            cycle = updatedCycle,
            contributor = updatedContributor,
            awarded = true,
            reason = "awarded",
            newlyUnlockedLevels = newlyUnlocked
        )
    }

    fun evaluateMilestones(
        existingStates: Map<String, RoomDailyTaskMilestoneSnapshot>,
        milestones: List<RoomTaskMilestoneConfig>,
        newTotalPoints: Int,
        eligibleUids: List<String>,
        nowMs: Long,
        postThresholdWindowPolicy: String = "grace_window",
        postThresholdGraceMinutes: Int = 5
    ): Triple<Map<String, RoomDailyTaskMilestoneSnapshot>, List<Int>, Int> {
        val nextMap = existingStates.toMutableMap()
        val newlyUnlocked = mutableListOf<Int>()
        var highestCompleted = 0
        val policy = postThresholdWindowPolicy.trim().lowercase(Locale.US)
        val graceMs = postThresholdGraceMinutes.coerceAtLeast(0) * 60_000L

        milestones.sortedBy { it.level }.forEach { cfg ->
            val key = cfg.level.toString()
            val prev = nextMap[key]
            val alreadyDone = prev?.completed == true
            if (alreadyDone && prev != null) {
                highestCompleted = maxOf(highestCompleted, cfg.level)
                val shouldExtendEligibility = when (policy) {
                    "same_cycle" -> true
                    "grace_window" -> prev.completedAtMs <= 0L || (nowMs - prev.completedAtMs) <= graceMs
                    else -> false // snapshot_at_unlock
                }
                if (shouldExtendEligibility) {
                    val mergedEligible = (prev.eligibleContributorUids + eligibleUids).distinct()
                    if (mergedEligible.size != prev.eligibleContributorUids.size) {
                        nextMap[key] = prev.copy(eligibleContributorUids = mergedEligible)
                    }
                }
            } else if (newTotalPoints >= cfg.threshold) {
                newlyUnlocked.add(cfg.level)
                highestCompleted = maxOf(highestCompleted, cfg.level)
                nextMap[key] = RoomDailyTaskMilestoneSnapshot(
                    level = cfg.level,
                    threshold = cfg.threshold,
                    completed = true,
                    completedAtMs = nowMs,
                    eligibleContributorUids = eligibleUids.distinct(),
                    ownerClaimed = prev?.ownerClaimed ?: false,
                    ownerClaimedAtMs = prev?.ownerClaimedAtMs ?: 0L
                )
            } else if (prev == null) {
                nextMap[key] = RoomDailyTaskMilestoneSnapshot(
                    level = cfg.level,
                    threshold = cfg.threshold,
                    completed = false
                )
            }
        }
        return Triple(nextMap, newlyUnlocked, highestCompleted)
    }

    private fun updateRegularTasksProgress(
        tasks: List<RoomRegularTaskDef>,
        currentProgress: Map<String, Int>,
        currentCompletions: Map<String, Int>,
        beansTotal: Int,
        micTotal: Int,
        giversTotal: Int
    ): Pair<Map<String, Int>, Map<String, Int>> {
        val nextProgress = currentProgress.toMutableMap()
        val nextCompletions = currentCompletions.toMutableMap()
        tasks.filter { it.isEnabled }.forEach { task ->
            val rawValue = when (task.category) {
                "beans" -> beansTotal
                "mic" -> micTotal
                "givers" -> giversTotal
                else -> currentProgress[task.id] ?: 0
            }
            nextProgress[task.id] = rawValue
            val target = task.targetCount.coerceAtLeast(1)
            val cap = if (task.frequency == "recurring") task.maxCompletions.coerceAtLeast(1) else 1
            val earnedOccurrences = (rawValue / target).coerceIn(0, cap)
            nextCompletions[task.id] = maxOf(nextCompletions[task.id] ?: 0, earnedOccurrences)
        }
        return nextProgress to nextCompletions
    }

    fun contributorClaimId(level: Int, uid: String): String = "contrib_lv${level}_${uid}"
    fun ownerClaimId(level: Int, uid: String): String = "owner_lv${level}_${uid}"
    fun regularTaskClaimId(taskId: String, occurrence: Int, uid: String): String =
        "task_${taskId}_${occurrence}_${uid}"

    fun validateContributorClaim(
        cycle: RoomDailyTaskCycle,
        level: Int,
        uid: String,
        alreadyClaimedIds: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): ClaimValidationResult {
        if (cycle.isDisabledByPunishment) {
            return ClaimValidationResult(false, "Rewards blocked: room task cycle disabled due to restriction.")
        }
        if (cycle.expiresAtMs > 0L && nowMs > cycle.expiresAtMs) {
            return ClaimValidationResult(false, "Claim window has expired for this daily cycle.")
        }
        val snap = cycle.milestoneStates[level.toString()]
            ?: return ClaimValidationResult(false, "Milestone Level $level has not been reached yet.")
        if (!snap.completed) {
            return ClaimValidationResult(false, "Milestone Level $level is not completed yet.")
        }
        if (uid !in snap.eligibleContributorUids) {
            return ClaimValidationResult(false, "Only contributors active before Milestone Level $level unlocked can claim this reward.")
        }
        val claimId = contributorClaimId(level, uid)
        if (claimId in alreadyClaimedIds) {
            return ClaimValidationResult(false, "You already claimed Milestone Level $level.")
        }
        return ClaimValidationResult(true, deterministicClaimId = claimId)
    }

    fun validateOwnerClaim(
        cycle: RoomDailyTaskCycle,
        level: Int,
        uid: String,
        alreadyClaimedIds: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): ClaimValidationResult {
        if (cycle.isDisabledByPunishment) {
            return ClaimValidationResult(false, "Owner bonus blocked: room task cycle disabled due to restriction.")
        }
        if (uid != cycle.hostUid) {
            return ClaimValidationResult(false, "Only the room owner can claim host milestone bonuses.")
        }
        if (cycle.expiresAtMs > 0L && nowMs > cycle.expiresAtMs) {
            return ClaimValidationResult(false, "Owner claim window has expired.")
        }
        val snap = cycle.milestoneStates[level.toString()]
            ?: return ClaimValidationResult(false, "Milestone Level $level has not been reached yet.")
        if (!snap.completed) {
            return ClaimValidationResult(false, "Milestone Level $level is not completed yet.")
        }
        val claimId = ownerClaimId(level, uid)
        if (snap.ownerClaimed || claimId in alreadyClaimedIds) {
            return ClaimValidationResult(false, "Owner bonus for Level $level was already claimed.")
        }
        return ClaimValidationResult(true, deterministicClaimId = claimId)
    }

    fun validateRegularTaskClaim(
        cycle: RoomDailyTaskCycle,
        task: RoomRegularTaskDef,
        uid: String,
        contributorPoints: Int,
        alreadyClaimedIds: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<ClaimValidationResult, Int> {
        if (cycle.isDisabledByPunishment) {
            return ClaimValidationResult(false, "Tasks disabled due to active room restriction.") to 0
        }
        if (!task.isEnabled) {
            return ClaimValidationResult(false, "This task is currently disabled.") to 0
        }
        if (cycle.expiresAtMs > 0L && nowMs > cycle.expiresAtMs) {
            return ClaimValidationResult(false, "Task claim window expired.") to 0
        }
        if (contributorPoints <= 0 && uid != cycle.hostUid) {
            return ClaimValidationResult(false, "Contribute at least 1 point in this room cycle to claim.") to 0
        }
        val unlockedCount = cycle.regularTaskCompletions[task.id] ?: 0
        val cap = if (task.frequency == "recurring") task.maxCompletions.coerceAtLeast(1) else 1
        for (occ in 1..minOf(unlockedCount, cap)) {
            val cid = regularTaskClaimId(task.id, occ, uid)
            if (cid !in alreadyClaimedIds) {
                return ClaimValidationResult(true, deterministicClaimId = cid) to occ
            }
        }
        return ClaimValidationResult(false, if (unlockedCount == 0) "Task target not reached yet." else "All completions claimed.") to 0
    }

    fun reverseGiftContribution(
        cycle: RoomDailyTaskCycle,
        contributor: RoomDailyTaskContributor?,
        beansToDeduct: Int,
        milestones: List<RoomTaskMilestoneConfig>,
        pointsPerBean: Int = 1,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<RoomDailyTaskCycle, RoomDailyTaskContributor?> {
        val safeBeans = beansToDeduct.coerceAtLeast(0)
        val safePointsDelta = safeBeans * pointsPerBean.coerceAtLeast(1)
        val nextBeansReceived = (cycle.beansReceived - safeBeans).coerceAtLeast(0)
        val nextBeansPoints = (cycle.beansPoints - safePointsDelta).coerceAtLeast(0)
        val nextTotalPoints = nextBeansPoints + cycle.micPoints + cycle.giverPoints
        val nextLevel = milestones
            .filter { nextTotalPoints >= it.threshold }
            .maxOfOrNull { it.level } ?: 0

        val updatedContributor = contributor?.let { c ->
            val nextCBeans = (c.beansSent - safeBeans).coerceAtLeast(0)
            val nextCPoints = (c.beansPoints - safePointsDelta).coerceAtLeast(0)
            val nextCTotal = nextCPoints + c.micPoints + c.giverPoints
            c.copy(
                beansSent = nextCBeans,
                beansPoints = nextCPoints,
                totalPoints = nextCTotal,
                lastContributionAtMs = nowMs
            )
        }

        val removeUidFromEligibility = updatedContributor != null && updatedContributor.totalPoints <= 0
        val nextMilestoneStates = cycle.milestoneStates.mapValues { (_, snap) ->
            val rolledBack = snap.completed && nextTotalPoints < snap.threshold
            val filteredEligible = if (removeUidFromEligibility) {
                snap.eligibleContributorUids.filterNot { it == updatedContributor!!.uid }
            } else {
                snap.eligibleContributorUids
            }
            if (rolledBack) {
                snap.copy(
                    completed = false,
                    completedAtMs = 0L,
                    eligibleContributorUids = filteredEligible
                )
            } else {
                snap.copy(eligibleContributorUids = filteredEligible)
            }
        }
        val nextCompletedMilestones = nextMilestoneStates.values
            .filter { it.completed }
            .map { it.level }
            .sorted()

        val updatedCycle = cycle.copy(
            beansReceived = nextBeansReceived,
            beansPoints = nextBeansPoints,
            totalPoints = nextTotalPoints,
            currentLevel = nextLevel,
            completedMilestones = nextCompletedMilestones,
            milestoneStates = nextMilestoneStates,
            updatedAtMs = nowMs
        )
        return updatedCycle to updatedContributor
    }

    fun rollMysteryPack(
        tier: String,
        pools: Map<String, List<MysteryPackPoolItem>>,
        nowMs: Long = System.currentTimeMillis(),
        randomRoll: () -> Double = { secureRng.nextDouble() }
    ): MysteryPackRevealResult {
        val normalizedTier = tier.trim().lowercase(Locale.US).ifBlank { "bronze" }
        val pool = pools[normalizedTier]?.filter { it.weight > 0 }
            ?: RoomDailyTaskConfig.DEFAULT_MYSTERY_POOLS[normalizedTier]
            ?: RoomDailyTaskConfig.DEFAULT_MYSTERY_POOLS["bronze"]!!

        val totalWeight = pool.sumOf { it.weight }.coerceAtLeast(1)
        val pickTarget = (randomRoll().coerceIn(0.0, 0.999999) * totalWeight).toInt()
        var cumulative = 0
        var chosen = pool.last()
        for (item in pool) {
            cumulative += item.weight
            if (pickTarget < cumulative) {
                chosen = item
                break
            }
        }
        val tierTitle = "${normalizedTier.replaceFirstChar { it.uppercase() }} Mystery Pack"
        return MysteryPackRevealResult(
            packTier = normalizedTier,
            packTitle = tierTitle,
            wonItemId = chosen.itemId.ifBlank { chosen.id },
            wonItemName = chosen.name,
            wonItemType = chosen.itemType,
            rarity = chosen.rarity.ifBlank { RoomTaskRarity.COMMON },
            quantity = chosen.quantity.coerceAtLeast(1),
            durationHours = chosen.durationHours.coerceAtLeast(0),
            icon = chosen.icon.ifBlank { "\uD83C\uDF81" },
            rolledAtMs = nowMs
        )
    }

    fun nextMilestone(
        cycle: RoomDailyTaskCycle,
        config: RoomDailyTaskConfig
    ): RoomTaskMilestoneConfig? {
        return config.milestones
            .sortedBy { it.threshold }
            .firstOrNull { cycle.totalPoints < it.threshold }
    }

    fun progressFractionToNext(
        cycle: RoomDailyTaskCycle,
        config: RoomDailyTaskConfig
    ): Float {
        val sorted = config.milestones.sortedBy { it.threshold }
        if (sorted.isEmpty()) return 1f
        val next = sorted.firstOrNull { cycle.totalPoints < it.threshold } ?: return 1f
        val prevThreshold = sorted.lastOrNull { it.threshold <= cycle.totalPoints }?.threshold ?: 0
        val span = (next.threshold - prevThreshold).coerceAtLeast(1)
        return ((cycle.totalPoints - prevThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}
