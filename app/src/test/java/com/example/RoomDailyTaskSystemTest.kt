package com.example

import com.example.data.domain.RoomDailyTaskEngine
import com.example.data.model.LiveRoom
import com.example.data.model.MysteryPackPoolItem
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomRegularTaskDef
import com.example.data.model.RoomTaskMilestoneConfig
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class RoomDailyTaskSystemTest {

    private val defaultConfig = RoomDailyTaskConfig()
    private val hostUid = "host_001"
    private val roomId = "room_stage_01"

    private val fixedNow = 1_750_000_000_000L

    private fun baseWindow(nowMs: Long = fixedNow) =
        RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = "Asia/Manila",
            resetHour = 0,
            resetMinute = 0,
            claimWindowHours = 48
        )

    private fun emptyCycle(nowMs: Long = fixedNow): RoomDailyTaskCycle =
        RoomDailyTaskEngine.newEmptyCycle(
            roomId = roomId,
            hostUid = hostUid,
            roomType = "multi_guest",
            window = baseWindow(nowMs)
        )

    // 1. Receiving Beans -> 1 Bean = 1 Daily Task Point
    @Test
    fun `01 gift beans convert 1 to 1 into daily task points`() {
        val cycle = emptyCycle()
        val outcome = RoomDailyTaskEngine.applyGiftContribution(
            cycle = cycle,
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "user_a",
            senderName = "Alice",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = defaultConfig
        ).getOrThrow()

        assertEquals(1000, outcome.cycle.beansReceived)
        assertEquals(1000, outcome.cycle.beansPoints)
        assertEquals(1, outcome.cycle.uniqueGiversCount)
        assertEquals(1, outcome.cycle.giverPoints)
        assertEquals(1001, outcome.cycle.totalPoints)
        assertEquals(1001, outcome.contributor.totalPoints)
        assertTrue(outcome.newlyUnlockedLevels.contains(1))
    }

    // 2. Failed, canceled, reversed, fraudulent, pending gifts earn 0 points
    @Test
    fun `02 invalid gift statuses never award daily task points`() {
        val cycle = emptyCycle()
        listOf("failed", "canceled", "cancelled", "reversed", "fraudulent", "pending").forEach { badStatus ->
            val res = RoomDailyTaskEngine.applyGiftContribution(
                cycle = cycle,
                existingContributor = null,
                existingContributors = emptyList(),
                senderUid = "user_a",
                senderName = "Alice",
                senderAvatar = "",
                diamondCost = 500,
                creatorShare = 500,
                txStatus = badStatus,
                config = defaultConfig
            )
            assertTrue("Expected failure for status $badStatus", res.isFailure)
        }
    }

    // 3. Mic participation awards 1 point per unique guest UID
    @Test
    fun `03 unique guest mic participation awards 1 point`() {
        val cycle = emptyCycle()
        val outcome = RoomDailyTaskEngine.applyMicParticipation(
            cycle = cycle,
            existingContributor = null,
            existingContributors = emptyList(),
            uid = "guest_1",
            displayName = "Guest One",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = defaultConfig
        )
        assertTrue(outcome.awarded)
        assertEquals(1, outcome.cycle.uniqueGuestsCount)
        assertEquals(1, outcome.cycle.micPoints)
        assertEquals(1, outcome.cycle.totalPoints)
        assertTrue(outcome.contributor.joinedMic)
    }

    // 4. Host excluded from mic point when excludeHostFromMic=true, included when false
    @Test
    fun `04 host exclusion from mic point obeys configuration`() {
        val cycle = emptyCycle()
        val excluded = RoomDailyTaskEngine.applyMicParticipation(
            cycle = cycle,
            existingContributor = null,
            existingContributors = emptyList(),
            uid = hostUid,
            displayName = "Host",
            avatarUrl = "",
            isHost = true,
            micActivated = true,
            config = defaultConfig.copy(excludeHostFromMic = true)
        )
        assertFalse(excluded.awarded)
        assertEquals(0, excluded.cycle.micPoints)

        val included = RoomDailyTaskEngine.applyMicParticipation(
            cycle = cycle,
            existingContributor = null,
            existingContributors = emptyList(),
            uid = hostUid,
            displayName = "Host",
            avatarUrl = "",
            isHost = true,
            micActivated = true,
            config = defaultConfig.copy(excludeHostFromMic = false)
        )
        assertTrue(included.awarded)
        assertEquals(1, included.cycle.micPoints)
    }

    // 5. Reconnect / disconnect mic participation deduplicated by permanent UID
    @Test
    fun `05 mic reconnects for same UID never duplicate points`() {
        val cycle0 = emptyCycle()
        val first = RoomDailyTaskEngine.applyMicParticipation(
            cycle = cycle0,
            existingContributor = null,
            existingContributors = emptyList(),
            uid = "guest_1",
            displayName = "Guest One",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = defaultConfig
        )
        val second = RoomDailyTaskEngine.applyMicParticipation(
            cycle = first.cycle,
            existingContributor = first.contributor,
            existingContributors = listOf(first.contributor),
            uid = "guest_1",
            displayName = "Guest One",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = defaultConfig
        )
        assertTrue(first.awarded)
        assertFalse(second.awarded)
        assertEquals("already_counted_in_cycle", second.reason)
        assertEquals(1, second.cycle.uniqueGuestsCount)
        assertEquals(1, second.cycle.micPoints)
    }

    // 6. Unique gift giver counted once per cycle even across 100 gifts
    @Test
    fun `06 unique gift giver earns 1 giver point regardless of gift count`() {
        var cycle = emptyCycle()
        var contrib: RoomDailyTaskContributor? = null
        repeat(100) {
            val out = RoomDailyTaskEngine.applyGiftContribution(
                cycle = cycle,
                existingContributor = contrib,
                existingContributors = listOfNotNull(contrib),
                senderUid = "whale_01",
                senderName = "Whale",
                senderAvatar = "",
                diamondCost = 10,
                creatorShare = 10,
                txStatus = "completed",
                config = defaultConfig
            ).getOrThrow()
            cycle = out.cycle
            contrib = out.contributor
        }
        assertEquals(1000, cycle.beansReceived)
        assertEquals(1000, cycle.beansPoints)
        assertEquals(1, cycle.uniqueGiversCount)
        assertEquals(1, cycle.giverPoints)
        assertEquals(1001, cycle.totalPoints)
    }

    // 7. Combined gift + mic point accumulation & next milestone calculation
    @Test
    fun `07 combined gift and mic points compute progress fraction and next milestone`() {
        val c1 = RoomDailyTaskEngine.applyMicParticipation(
            cycle = emptyCycle(),
            existingContributor = null,
            existingContributors = emptyList(),
            uid = "guest_1",
            displayName = "Guest",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = defaultConfig
        )
        val c2 = RoomDailyTaskEngine.applyGiftContribution(
            cycle = c1.cycle,
            existingContributor = null,
            existingContributors = listOf(c1.contributor),
            senderUid = "giver_1",
            senderName = "Giver",
            senderAvatar = "",
            diamondCost = 2998,
            creatorShare = 2998,
            txStatus = "completed",
            config = defaultConfig
        ).getOrThrow()

        assertEquals(3000, c2.cycle.totalPoints)
        assertEquals(1, c2.cycle.currentLevel)
        assertEquals(2, RoomDailyTaskEngine.nextMilestone(c2.cycle, defaultConfig)?.level)
        // Between 1000 and 5000 => (3000 - 1000) / (5000 - 1000) = 0.5
        assertEquals(0.5f, RoomDailyTaskEngine.progressFractionToNext(c2.cycle, defaultConfig), 0.001f)
    }

    // 8. Multi-level milestone progression up to Level 6 (100,000 pts) & custom thresholds
    @Test
    fun `08 multi level milestone progression unlocks levels 1 through 6`() {
        val out = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "mega_supporter",
            senderName = "Mega",
            senderAvatar = "",
            diamondCost = 100_000,
            creatorShare = 100_000,
            txStatus = "completed",
            config = defaultConfig
        ).getOrThrow()

        assertEquals(6, out.cycle.currentLevel)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), out.cycle.completedMilestones)
        assertNull(RoomDailyTaskEngine.nextMilestone(out.cycle, defaultConfig))
        assertEquals(1f, RoomDailyTaskEngine.progressFractionToNext(out.cycle, defaultConfig), 0.001f)
    }

    // 9. snapshot_at_unlock policy excludes late contributors
    @Test
    fun `09 snapshot_at_unlock prevents late contributors from claiming unlocked milestone`() {
        val cfg = defaultConfig.copy(postThresholdWindowPolicy = "snapshot_at_unlock")
        val now = 1_750_000_000_000L
        val first = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(now),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "early_user",
            senderName = "Early",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = cfg,
            nowMs = now
        ).getOrThrow()

        val late = RoomDailyTaskEngine.applyMicParticipation(
            cycle = first.cycle,
            existingContributor = null,
            existingContributors = listOf(first.contributor),
            uid = "late_user",
            displayName = "Late",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = cfg,
            nowMs = now + 10_000L
        )

        val earlyClaim = RoomDailyTaskEngine.validateContributorClaim(late.cycle, 1, "early_user", emptySet(), now + 20_000L)
        val lateClaim = RoomDailyTaskEngine.validateContributorClaim(late.cycle, 1, "late_user", emptySet(), now + 20_000L)
        assertTrue(earlyClaim.allowed)
        assertFalse(lateClaim.allowed)
    }

    // 10. grace_window policy includes contributors inside grace period and blocks after expiry
    @Test
    fun `10 grace_window allows within grace minutes and blocks after expiry`() {
        val cfg = defaultConfig.copy(postThresholdWindowPolicy = "grace_window", postThresholdGraceMinutes = 5)
        val t0 = 1_750_000_000_000L
        val unlock = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(t0),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "early_user",
            senderName = "Early",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = cfg,
            nowMs = t0
        ).getOrThrow()

        val withinGrace = RoomDailyTaskEngine.applyMicParticipation(
            cycle = unlock.cycle,
            existingContributor = null,
            existingContributors = listOf(unlock.contributor),
            uid = "grace_user",
            displayName = "Grace",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = cfg,
            nowMs = t0 + 120_000L // +2 min
        )
        val afterGrace = RoomDailyTaskEngine.applyMicParticipation(
            cycle = withinGrace.cycle,
            existingContributor = null,
            existingContributors = listOf(unlock.contributor, withinGrace.contributor),
            uid = "too_late_user",
            displayName = "TooLate",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = cfg,
            nowMs = t0 + 600_000L // +10 min
        )

        assertTrue(RoomDailyTaskEngine.validateContributorClaim(afterGrace.cycle, 1, "grace_user", emptySet(), t0 + 600_000L).allowed)
        assertFalse(RoomDailyTaskEngine.validateContributorClaim(afterGrace.cycle, 1, "too_late_user", emptySet(), t0 + 600_000L).allowed)
    }

    // 11. same_cycle policy allows any same-cycle contributor
    @Test
    fun `11 same_cycle policy allows late contributor in same daily cycle`() {
        val cfg = defaultConfig.copy(postThresholdWindowPolicy = "same_cycle")
        val t0 = 1_750_000_000_000L
        val unlock = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(t0),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "early_user",
            senderName = "Early",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = cfg,
            nowMs = t0
        ).getOrThrow()

        val later = RoomDailyTaskEngine.applyMicParticipation(
            cycle = unlock.cycle,
            existingContributor = null,
            existingContributors = listOf(unlock.contributor),
            uid = "same_day_user",
            displayName = "SameDay",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = cfg,
            nowMs = t0 + 3_600_000L
        )
        assertTrue(RoomDailyTaskEngine.validateContributorClaim(later.cycle, 1, "same_day_user", emptySet(), t0 + 3_600_000L).allowed)
    }

    // 12. Non-contributor claim denial
    @Test
    fun `12 non contributor cannot claim completed milestone`() {
        val out = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "user_a",
            senderName = "Alice",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = defaultConfig,
            nowMs = fixedNow
        ).getOrThrow()

        val lurkerClaim = RoomDailyTaskEngine.validateContributorClaim(out.cycle, 1, "lurker_99", emptySet(), nowMs = fixedNow)
        assertFalse(lurkerClaim.allowed)
    }

    // 13. Duplicate claim prevention via deterministic claim IDs
    @Test
    fun `13 duplicate milestone claims are blocked`() {
        val out = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "user_a",
            senderName = "Alice",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = defaultConfig,
            nowMs = fixedNow
        ).getOrThrow()
        val cid = RoomDailyTaskEngine.contributorClaimId(1, "user_a")
        val first = RoomDailyTaskEngine.validateContributorClaim(out.cycle, 1, "user_a", emptySet(), nowMs = fixedNow)
        val dup = RoomDailyTaskEngine.validateContributorClaim(out.cycle, 1, "user_a", setOf(cid), nowMs = fixedNow)
        assertTrue(first.allowed)
        assertFalse(dup.allowed)
    }

    // 14. Room owner special bonus allowed only for hostUid and once per level
    @Test
    fun `14 room owner bonus restricted to hostUid and blocked after claim`() {
        val out = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "user_a",
            senderName = "Alice",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = defaultConfig,
            nowMs = fixedNow
        ).getOrThrow()

        val nonHost = RoomDailyTaskEngine.validateOwnerClaim(out.cycle, 1, "user_a", emptySet(), nowMs = fixedNow)
        val hostAllowed = RoomDailyTaskEngine.validateOwnerClaim(out.cycle, 1, hostUid, emptySet(), nowMs = fixedNow)
        val hostDup = RoomDailyTaskEngine.validateOwnerClaim(
            out.cycle,
            1,
            hostUid,
            setOf(RoomDailyTaskEngine.ownerClaimId(1, hostUid)),
            nowMs = fixedNow
        )

        assertFalse(nonHost.allowed)
        assertTrue(hostAllowed.allowed)
        assertFalse(hostDup.allowed)
    }

    // 15. Mystery Gift Pack weighted selection and rarity drop
    @Test
    fun `15 mystery gift pack selects items across configured weights`() {
        val pools = mapOf(
            "gold" to listOf(
                MysteryPackPoolItem("p1", "Common Torch", RoomTaskRarity.COMMON, 70, RoomTaskRewardTypes.FREE_HEAT_GIFT, "heat_1", 2, 0, "\uD83D\uDD25"),
                MysteryPackPoolItem("p2", "Mythic Crown", RoomTaskRarity.MYTHIC, 30, RoomTaskRewardTypes.AVATAR_FRAME, "frame_1", 1, 168, "\uD83D\uDC51")
            )
        )
        val lowRoll = RoomDailyTaskEngine.rollMysteryPack("gold", pools, nowMs = 1234L) { 0.10 }
        val highRoll = RoomDailyTaskEngine.rollMysteryPack("gold", pools, nowMs = 1234L) { 0.85 }

        assertEquals("Common Torch", lowRoll.wonItemName)
        assertEquals(RoomTaskRarity.COMMON, lowRoll.rarity)
        assertEquals("Mythic Crown", highRoll.wonItemName)
        assertEquals(RoomTaskRarity.MYTHIC, highRoll.rarity)
        assertEquals(168, highRoll.durationHours)
    }

    // 16. Regular & recurring tasks completion caps
    @Test
    fun `16 recurring regular task unlocks up to maxCompletions and prevents over claiming`() {
        var cycle = emptyCycle()
        var contributors = emptyList<RoomDailyTaskContributor>()
        // Add 6 unique gift givers -> targetCount=3, maxCompletions=3 => 2 completions unlocked
        for (i in 1..6) {
            val out = RoomDailyTaskEngine.applyGiftContribution(
                cycle = cycle,
                existingContributor = null,
                existingContributors = contributors,
                senderUid = "giver_$i",
                senderName = "Giver $i",
                senderAvatar = "",
                diamondCost = 10,
                creatorShare = 10,
                txStatus = "completed",
                config = defaultConfig
            ).getOrThrow()
            cycle = out.cycle
            contributors = contributors + out.contributor
        }
        val recurringTask = defaultConfig.regularTasks.first { it.id == "task_givers_5" }
        assertEquals(2, cycle.regularTaskCompletions[recurringTask.id])

        val (res1, occ1) = RoomDailyTaskEngine.validateRegularTaskClaim(cycle, recurringTask, "giver_1", 11, emptySet(), nowMs = fixedNow)
        assertTrue(res1.allowed)
        assertEquals(1, occ1)

        val claimed1 = setOf(RoomDailyTaskEngine.regularTaskClaimId(recurringTask.id, 1, "giver_1"))
        val (res2, occ2) = RoomDailyTaskEngine.validateRegularTaskClaim(cycle, recurringTask, "giver_1", 11, claimed1, nowMs = fixedNow)
        assertTrue(res2.allowed)
        assertEquals(2, occ2)

        val claimed2 = claimed1 + RoomDailyTaskEngine.regularTaskClaimId(recurringTask.id, 2, "giver_1")
        val (res3, _) = RoomDailyTaskEngine.validateRegularTaskClaim(cycle, recurringTask, "giver_1", 11, claimed2, nowMs = fixedNow)
        assertFalse(res3.allowed)
    }

    // 17. Daily reset cycle boundaries & Asia/Manila countdown
    @Test
    fun `17 cycle window rolls cleanly across Asia Manila midnight`() {
        val tz = TimeZone.getTimeZone("Asia/Manila")
        val beforeMidnight = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.NOVEMBER, 30, 23, 59, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val afterMidnight = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 1, 0, 1, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val w1 = RoomDailyTaskEngine.computeCycleWindow(beforeMidnight, "Asia/Manila", 0, 0, 48)
        val w2 = RoomDailyTaskEngine.computeCycleWindow(afterMidnight, "Asia/Manila", 0, 0, 48)

        assertEquals("2026-11-30", w1.dateKey)
        assertEquals(60_000L, w1.countdownMs)
        assertEquals("2026-12-01", w2.dateKey)
        assertTrue(w2.countdownMs > 86_000_000L)
    }

    // 18. Offline historical cycle claim window expiration after claimWindowHours
    @Test
    fun `18 offline claim allowed within claimWindowHours and blocked after expiry`() {
        val t0 = 1_750_000_000_000L
        val out = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(t0),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "user_a",
            senderName = "Alice",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = defaultConfig,
            nowMs = t0
        ).getOrThrow()

        val insideWindow = RoomDailyTaskEngine.validateContributorClaim(
            cycle = out.cycle,
            level = 1,
            uid = "user_a",
            alreadyClaimedIds = emptySet(),
            nowMs = out.cycle.expiresAtMs - 1000L
        )
        val expiredWindow = RoomDailyTaskEngine.validateContributorClaim(
            cycle = out.cycle,
            level = 1,
            uid = "user_a",
            alreadyClaimedIds = emptySet(),
            nowMs = out.cycle.expiresAtMs + 1000L
        )

        assertTrue(insideWindow.allowed)
        assertFalse(expiredWindow.allowed)
    }

    // 19. Punishment disabling blocks points and reward claims
    @Test
    fun `19 punishment restriction blocks contributions and claims`() {
        val disabledCycle = emptyCycle().copy(
            isDisabledByPunishment = true,
            punishmentReason = "Violation"
        )
        val giftRes = RoomDailyTaskEngine.applyGiftContribution(
            cycle = disabledCycle,
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "user_a",
            senderName = "Alice",
            senderAvatar = "",
            diamondCost = 1000,
            creatorShare = 1000,
            txStatus = "completed",
            config = defaultConfig
        )
        val micRes = RoomDailyTaskEngine.applyMicParticipation(
            cycle = disabledCycle,
            existingContributor = null,
            existingContributors = emptyList(),
            uid = "guest_1",
            displayName = "Guest",
            avatarUrl = "",
            isHost = false,
            micActivated = true,
            config = defaultConfig
        )
        val claimRes = RoomDailyTaskEngine.validateContributorClaim(disabledCycle, 1, "user_a", emptySet())
        val hostPunished = RoomDailyTaskEngine.isPunishmentActive(
            room = LiveRoom(id = roomId, isRestricted = false),
            cycle = null,
            hostAccount = UserAccount(uid = hostUid, isMuted = true)
        )

        assertTrue(giftRes.isFailure)
        assertFalse(micRes.awarded)
        assertFalse(claimRes.allowed)
        assertTrue(hostPunished)
    }

    // 20. Admin fraudulent gift reversal deducts points and rolls back milestone
    @Test
    fun `20 admin gift reversal deducts beans points and rolls back unlocked milestone`() {
        val granted = RoomDailyTaskEngine.applyGiftContribution(
            cycle = emptyCycle(),
            existingContributor = null,
            existingContributors = emptyList(),
            senderUid = "fraud_user",
            senderName = "Fraudster",
            senderAvatar = "",
            diamondCost = 1200,
            creatorShare = 1200,
            txStatus = "completed",
            config = defaultConfig
        ).getOrThrow()
        assertEquals(1, granted.cycle.currentLevel)

        val (rolledCycle, rolledContrib) = RoomDailyTaskEngine.reverseGiftContribution(
            cycle = granted.cycle,
            contributor = granted.contributor,
            beansToDeduct = 1200,
            milestones = defaultConfig.milestones,
            pointsPerBean = defaultConfig.pointsPerBean
        )

        assertEquals(0, rolledCycle.beansReceived)
        assertEquals(0, rolledCycle.beansPoints)
        assertEquals(0, rolledCycle.currentLevel)
        assertTrue(rolledCycle.completedMilestones.isEmpty())
        assertNotNull(rolledContrib)
        assertEquals(0, rolledContrib!!.beansSent)
    }

    // 21. Room eligibility & temporary inventory item expiry
    @Test
    fun `21 room eligibility filters room types and inventory item tracks expiration`() {
        val multiGuest = LiveRoom(id = "r1", roomType = "multi_guest", isRestricted = false)
        val voice = LiveRoom(id = "r2", roomType = "voice", isRestricted = false)
        val restricted = LiveRoom(id = "r3", roomType = "multi_guest", isRestricted = true)
        val restrictedCfg = defaultConfig.copy(eligibleRoomTypes = listOf("voice"))

        assertTrue(RoomDailyTaskEngine.isRoomEligible(multiGuest, defaultConfig))
        assertTrue(RoomDailyTaskEngine.isRoomEligible(voice, defaultConfig))
        assertFalse(RoomDailyTaskEngine.isRoomEligible(restricted, defaultConfig))
        assertFalse(RoomDailyTaskEngine.isRoomEligible(multiGuest, restrictedCfg))

        val now = 1_750_000_000_000L
        val activeItem = UserInventoryItem(id = "i1", isTemporary = true, expiresAtMs = now + 60_000L)
        val expiredItem = UserInventoryItem(id = "i2", isTemporary = true, expiresAtMs = now - 1_000L)
        val permanentItem = UserInventoryItem(id = "i3", isTemporary = false, expiresAtMs = 0L)

        assertFalse(activeItem.isExpired(now))
        assertTrue(expiredItem.isExpired(now))
        assertFalse(permanentItem.isExpired(now))
    }
}
