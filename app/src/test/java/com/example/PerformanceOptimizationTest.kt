package com.example

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.DevicePerformance
import com.example.core.DeviceTier
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.NetworkAppState
import com.example.core.StartupDiagnostics
import com.example.core.TimeUtils
import com.example.data.domain.RoomDailyTaskEngine
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.HomeRoute
import com.example.ui.WalletRoute
import com.example.ui.components.GiftPickerSheet
import com.example.ui.components.HirayaSkeletonShimmer
import com.example.ui.components.SearchOverlayDialog
import com.example.ui.navigation.RapidNavigationGuard
import com.example.ui.safeNavigate
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.MicWaveAvatarRing
import com.example.ui.screens.PartyRoomsScreen
import com.example.ui.theme.HirayaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM],
    application = HirayaApplication::class,
    qualifiers = "w412dp-h915dp-xxhdpi"
)
class PerformanceOptimizationTest {

    private val composeRule = createComposeRule()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(object : TestWatcher() {
            override fun starting(description: Description?) {
                val app = ApplicationProvider.getApplicationContext<Application>()
                val activityInfo = ActivityInfo().apply {
                    packageName = app.packageName
                    name = ComponentActivity::class.java.name
                }
                shadowOf(app.packageManager).addOrUpdateActivity(activityInfo)
            }
        })
        .around(composeRule)

    @Test
    fun rapidNavigationGuard_allowsFirstAndDistinctImmediately_blocksSameRouteDoubleTap() {
        val guard = RapidNavigationGuard(windowMs = 320L)

        // First tap executes with 0 ms delay
        assertTrue(guard.shouldAllow("wallet", nowMs = 1_000L))
        // Rapid duplicate tap to identical route inside window is suppressed
        assertFalse(guard.shouldAllow("wallet", nowMs = 1_050L))
        assertFalse(guard.shouldAllow("wallet", nowMs = 1_319L))
        // Distinct destination inside window executes immediately (0 ms delay)
        assertTrue(guard.shouldAllow("events", nowMs = 1_120L))
        // Duplicate of new destination is suppressed inside its window
        assertFalse(guard.shouldAllow("events", nowMs = 1_200L))
        // Same destination once window elapses is allowed again
        assertTrue(guard.shouldAllow("events", nowMs = 1_440L))
        // Explicit reset allows immediate retry after failure
        guard.reset()
        assertTrue(guard.shouldAllow("events", nowMs = 1_441L))
    }

    @Test
    fun devicePerformance_adaptiveCoilMemoryAndHighRefreshRateSelection() {
        assertEquals(0.14, DevicePerformance.recommendedCoilMemoryPercent(DeviceTier.LOW), 0.0001)
        assertEquals(0.20, DevicePerformance.recommendedCoilMemoryPercent(DeviceTier.MID), 0.0001)
        assertEquals(0.25, DevicePerformance.recommendedCoilMemoryPercent(DeviceTier.HIGH), 0.0001)

        // LOW tier stays near 60 Hz even on a 120 Hz display
        assertEquals(
            60f,
            DevicePerformance.selectPreferredRefreshRate(DeviceTier.LOW, listOf(60f, 90f, 120f))
        )
        // MID/HIGH tiers unlock up to 120 Hz while capping >120 Hz modes
        assertEquals(
            120f,
            DevicePerformance.selectPreferredRefreshRate(DeviceTier.HIGH, listOf(60f, 90f, 120f, 144f))
        )
        assertEquals(
            90f,
            DevicePerformance.selectPreferredRefreshRate(DeviceTier.MID, listOf(60f, 90f))
        )
        // Standard 60 Hz-only display needs no override
        assertNull(DevicePerformance.selectPreferredRefreshRate(DeviceTier.HIGH, listOf(60f)))
        // Empty / invalid modes degrade safely
        assertNull(DevicePerformance.selectPreferredRefreshRate(DeviceTier.HIGH, emptyList()))
        assertNull(DevicePerformance.selectPreferredRefreshRate(DeviceTier.HIGH, listOf(Float.NaN, 0f)))
    }

    @Test
    fun threadLocalDateFormatters_areThreadSafeAndFasterThanPerCallAllocation() {
        val sampleEpochMs = 1_765_000_123_456L
        val expectedIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(sampleEpochMs))
        val expectedDmy = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(sampleEpochMs))

        assertEquals(expectedIso, StartupDiagnostics.formatUtcIso(sampleEpochMs))
        assertEquals(expectedDmy, TimeUtils.formatDayMonthYear(sampleEpochMs))

        // Concurrent correctness across 8 threads
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (0 until 8).map { worker ->
                Callable {
                    val tz = if (worker % 2 == 0) "Asia/Manila" else "UTC"
                    repeat(250) { i ->
                        val ts = sampleEpochMs + i * 1_000L
                        val iso = StartupDiagnostics.formatUtcIso(ts)
                        assertTrue("ISO format invalid: $iso", iso.endsWith("Z") && iso.length == 24)
                        val dmy = TimeUtils.formatDayMonthYear(ts)
                        assertEquals(10, dmy.length)
                        val win = RoomDailyTaskEngine.computeCycleWindow(nowMs = ts, timezoneId = tz)
                        assertEquals(10, win.dateKey.length)
                    }
                    true
                }
            }
            pool.invokeAll(tasks).forEach { assertTrue(it.get()) }
        } finally {
            pool.shutdownNow()
        }

        // Measured JVM micro-benchmark (10,000 iterations after warmup)
        val iterations = 10_000
        repeat(500) {
            StartupDiagnostics.formatUtcIso(sampleEpochMs + it)
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(sampleEpochMs + it))
        }
        val baselineStartNs = System.nanoTime()
        var baselineLen = 0
        for (i in 0 until iterations) {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            baselineLen += sdf.format(Date(sampleEpochMs + i)).length
        }
        val baselineMs = (System.nanoTime() - baselineStartNs) / 1_000_000.0

        val optimizedStartNs = System.nanoTime()
        var optimizedLen = 0
        for (i in 0 until iterations) {
            optimizedLen += StartupDiagnostics.formatUtcIso(sampleEpochMs + i).length
        }
        val optimizedMs = (System.nanoTime() - optimizedStartNs) / 1_000_000.0

        assertEquals(baselineLen, optimizedLen)
        println(
            String.format(
                Locale.US,
                "BENCHMARK_FORMAT_UTC_ISO iterations=%d baseline_ms=%.2f optimized_ms=%.2f speedup=%.2fx",
                iterations,
                baselineMs,
                optimizedMs,
                if (optimizedMs > 0.0) baselineMs / optimizedMs else 0.0
            )
        )
        assertTrue(
            "Expected ThreadLocal formatter (${optimizedMs}ms) to be faster than per-call allocation (${baselineMs}ms)",
            optimizedMs < baselineMs
        )
    }

    @Test
    fun micWaveAvatarRing_speakingAnimation_doesNotRecomposeAvatarContentAcrossFrames() {
        val avatarRecompositions = AtomicInteger(0)
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            HirayaTheme {
                MicWaveAvatarRing(
                    voiceWaveId = "gold_halo",
                    isSpeaking = true,
                    size = 64.dp,
                    animated = true
                ) {
                    SideEffect { avatarRecompositions.incrementAndGet() }
                    Box(modifier = Modifier.size(48.dp).testTag("speaker_avatar_child"))
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        val initialCount = avatarRecompositions.get()
        assertEquals(1, initialCount)

        // Advance through 20 animation frames (~320 ms) + long cycle offsets
        repeat(20) {
            composeRule.mainClock.advanceTimeBy(16L)
        }
        composeRule.mainClock.advanceTimeBy(680L)
        composeRule.mainClock.advanceTimeBy(1_500L)

        println("BENCHMARK_MIC_WAVE_RECOMPOSITIONS initial=$initialCount after_20_frames=${avatarRecompositions.get()}")
        assertEquals(
            "Speaking wave animation must stay in draw phase with 0 extra child recompositions",
            initialCount,
            avatarRecompositions.get()
        )
    }

    @Test
    fun hirayaSkeletonShimmer_animatesInDrawPhase_withoutRecomposingParentScope() {
        val parentRecompositions = AtomicInteger(0)
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            HirayaTheme {
                SideEffect { parentRecompositions.incrementAndGet() }
                HirayaSkeletonShimmer(
                    modifier = Modifier.size(120.dp, 24.dp).testTag("perf_shimmer")
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        val initialCount = parentRecompositions.get()
        assertEquals(1, initialCount)

        repeat(15) {
            composeRule.mainClock.advanceTimeBy(64L)
        }
        assertEquals(initialCount, parentRecompositions.get())
    }

    @Test
    fun searchOverlayDialog_typingIsInstant_andFiltersAccuratelyAfterDebounce() {
        val rooms = listOf(
            LiveRoom(id = "r1", title = "Luna Late Night Acoustic", hostUid = "u1", hostName = "Luna", hostBigoId = "1001"),
            LiveRoom(id = "r2", title = "Marco Gaming Arena", hostUid = "u2", hostName = "Marco", hostBigoId = "2002")
        )
        val members = listOf(
            MemberDirectoryProfile(uid = "u1", username = "luna_ph", displayName = "Luna Reyes", bigoId = "1001"),
            MemberDirectoryProfile(uid = "u2", username = "marco_gg", displayName = "Marco Cruz", bigoId = "2002")
        )

        composeRule.setContent {
            HirayaTheme {
                SearchOverlayDialog(
                    liveRooms = rooms,
                    members = members,
                    onDismiss = {},
                    onSelectRoom = {},
                    onSelectMember = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Rapid typing shows immediately in the text field
        composeRule.onNodeWithTag("search_overlay_input").performTextInput("luna")
        composeRule.onNodeWithTag("search_overlay_input").assertTextContains("luna")

        // Advance past the 100 ms debounce window and verify accurate case-insensitive matches
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Luna Late Night Acoustic").assertIsDisplayed()
        composeRule.onNodeWithText("Luna Reyes").assertIsDisplayed()
        composeRule.onNodeWithText("Marco Gaming Arena").assertDoesNotExist()

        // Clearing back to blank restores full results immediately
        composeRule.onNodeWithTag("search_overlay_input").performTextClearance()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Marco Gaming Arena").assertIsDisplayed()
    }

    @Test
    fun chatsScreen_dmTyping_isolatesKeystrokesAndSendsCleanly() {
        val hostRecompositions = AtomicInteger(0)
        var lastSentText = ""
        val me = UserAccount(uid = "me", username = "me_user", displayName = "Me User")
        val peer = MemberDirectoryProfile(uid = "peer", username = "aria", displayName = "Aria Santos", isOnline = true)
        val convId = "me_peer"
        val messages = (1..6).map { idx ->
            DirectMessage(
                id = "dm_$idx",
                senderUid = if (idx % 2 == 0) "me" else "peer",
                text = "Sample thread message #$idx"
            )
        }

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides NetworkAppState(),
                    LocalIsGuestPreviewSession provides true
                ) {
                    SideEffect { hostRecompositions.incrementAndGet() }
                    ChatsScreen(
                        account = me,
                        groupMessages = emptyList(),
                        conversations = listOf(Conversation(id = convId, participantUids = listOf("me", "peer"))),
                        selectedConversationId = convId,
                        directMessages = messages,
                        members = listOf(peer),
                        isBusy = false,
                        onSendGroupMessage = { _, _, _, _ -> },
                        onDeleteGroupMessage = {},
                        onSelectConversation = {},
                        onOpenConversationWithMember = {},
                        onSendDirectMessage = { _, text, _, onSent ->
                            lastSentText = text
                            onSent()
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val initialHostCount = hostRecompositions.get()

        // Type characters one-by-one into the DM composer
        val phrase = "HelloAria!"
        for (ch in phrase) {
            composeRule.onNodeWithTag("dm_input").performTextInput(ch.toString())
        }
        composeRule.waitForIdle()

        println("BENCHMARK_DM_TYPING_HOST_RECOMPOSITIONS initial=$initialHostCount after_10_chars=${hostRecompositions.get()}")
        assertEquals(initialHostCount, hostRecompositions.get())
        composeRule.onNodeWithTag("dm_input").assertTextContains(phrase)

        // Send executes immediately and clears composer draft
        composeRule.onNodeWithTag("dm_send_button").performClick()
        composeRule.waitForIdle()
        assertEquals(phrase, lastSentText)
    }

    @Test
    fun partyTabListState_scrollPositionPreservedAcrossAnimatedTabSwitch() {
        val rooms = (1..20).map { i ->
            LiveRoom(
                id = "voice_$i",
                title = "Night Lounge #$i",
                hostUid = "host_$i",
                hostName = "Host $i",
                roomType = LiveRoomType.VOICE.value,
                isActive = true,
                heatScore = 100 - i
            )
        }
        var activeTab by mutableIntStateOf(0)
        var capturedListState: LazyListState? = null

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides NetworkAppState(),
                    LocalIsGuestPreviewSession provides true
                ) {
                    val partyListState = rememberLazyListState()
                    capturedListState = partyListState
                    AnimatedContent(targetState = activeTab, label = "test_tab_switch") { tab ->
                        if (tab == 0) {
                            PartyRoomsScreen(
                                liveRooms = rooms,
                                onEnterRoom = {},
                                onStartPartyRoom = {},
                                isLocalGuestSession = true,
                                listState = partyListState
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Text("Other Tab")
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Scroll down inside Party tab
        composeRule.runOnIdle {
            runBlocking { capturedListState!!.scrollToItem(8) }
        }
        composeRule.waitForIdle()
        val scrolledIndex = capturedListState!!.firstVisibleItemIndex
        assertTrue("Expected scrolled index >= 6, got $scrolledIndex", scrolledIndex >= 6)

        // Switch away to another tab and settle animation
        activeTab = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Other Tab").assertIsDisplayed()

        // Switch back to Party tab and confirm scroll offset is intact
        activeTab = 0
        composeRule.waitForIdle()
        assertEquals(scrolledIndex, capturedListState!!.firstVisibleItemIndex)
    }

    @Test
    fun formatDayMonthYear_updatesWhenDefaultTimezoneChanges() {
        val originalTz = TimeZone.getDefault()
        // 2026-12-06T22:00:00Z -> 06/12/2026 in UTC, 07/12/2026 in Asia/Manila (UTC+8)
        val crossDayUtcMs = 1_796_594_400_000L
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals("06/12/2026", TimeUtils.formatDayMonthYear(crossDayUtcMs))

            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Manila"))
            assertEquals("07/12/2026", TimeUtils.formatDayMonthYear(crossDayUtcMs))

            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals("06/12/2026", TimeUtils.formatDayMonthYear(crossDayUtcMs))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun safeNavigate_allowsImmediateReentryAfterPopBackStack_whileStillBlockingDoubleTap() {
        var controller: NavHostController? = null
        composeRule.setContent {
            val nav = rememberNavController()
            controller = nav
            NavHost(navController = nav, startDestination = HomeRoute) {
                composable<HomeRoute> { Text("Home") }
                composable<WalletRoute> { Text("Wallet") }
            }
        }
        composeRule.waitForIdle()

        val nav = controller!!
        composeRule.runOnIdle {
            // Rapid double-tap on identical route must only push once
            nav.safeNavigate(WalletRoute, "test_tap_1")
            nav.safeNavigate(WalletRoute, "test_tap_2")
            assertTrue(nav.currentDestination?.hasRoute<WalletRoute>() == true)

            // Single pop must return directly to HomeRoute (proving second tap was suppressed)
            assertTrue(nav.popBackStack())
            assertTrue(nav.currentDestination?.hasRoute<HomeRoute>() == true)

            // Immediate legitimate re-entry inside 320 ms window after pop must succeed
            nav.safeNavigate(WalletRoute, "test_reenter_after_pop")
            assertTrue(
                "Expected immediate re-navigation to WalletRoute after popBackStack() to succeed",
                nav.currentDestination?.hasRoute<WalletRoute>() == true
            )
        }
    }

    @Test
    fun giftPickerSheet_duplicateRecipientUids_doNotCrashLazyRowKeys() {
        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides NetworkAppState(),
                    LocalIsGuestPreviewSession provides true
                ) {
                    GiftPickerSheet(
                        recipientName = "Luna (Host)",
                        walletBalance = 500,
                        onDismiss = {},
                        onSendGift = { _, _ -> },
                        onOpenRecharge = {},
                        recipients = listOf(
                            "u_host" to "Luna (Host)",
                            "u_host" to "Luna (#1)",
                            "u_guest" to "Marco (#2)"
                        ),
                        initialRecipientUid = "u_host"
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Luna (Host)").assertIsDisplayed()
        composeRule.onNodeWithText("Luna (#1)").assertIsDisplayed()
        composeRule.onNodeWithText("Marco (#2)").assertIsDisplayed()
    }
}
