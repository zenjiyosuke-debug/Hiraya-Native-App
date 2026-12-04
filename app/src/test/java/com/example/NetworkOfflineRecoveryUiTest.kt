package com.example

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.LiveKitStatus
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.ManualRefreshState
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkKind
import com.example.core.NetworkSignalInfo
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryTab
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.data.model.UserAccount
import com.example.data.model.WalletAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.screens.DiscoveryHomeScreen
import com.example.ui.screens.LiveStageScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.HirayaTheme
import org.junit.Assert.assertEquals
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

/**
 * Robolectric Compose UI tests exercising offline hiding, automatic restoration messaging,
 * manual Refresh feedback, repeated refresh tap prevention, weak-internet avatar skeleton,
 * slow Live Room joining, and LiveKit connection failure + Retry flows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM],
    application = HirayaApplication::class,
    qualifiers = "w412dp-h915dp-xxhdpi"
)
class NetworkOfflineRecoveryUiTest {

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

    private val testAccount = UserAccount(
        uid = "viewer_001",
        username = "aria_viewer",
        displayName = "Aria Santos",
        bigoId = "HY-1001",
        profilePicture = "https://example.invalid/avatar-aria.jpg"
    )

    private val sampleRoom = LiveRoom(
        id = "room_manila_1",
        title = "Manila Acoustic Night",
        roomType = LiveRoomType.STANDARD_LIVE.value,
        hostUid = "host_999",
        hostName = "Kai Rivera",
        hostAvatar = "https://example.invalid/host-kai.jpg",
        hostBigoId = "HY-9001",
        maxSeats = 0,
        isActive = true,
        category = "Music"
    )

    private fun onlineState(reloadGen: Long = 0L) = NetworkAppState(
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        signalInfo = NetworkSignalInfo(NetworkKind.WIFI, "Wi-Fi", 4, "Excellent", "4/4 bars"),
        hasTransport = true,
        hasInternetAccess = true,
        wasDisconnected = reloadGen > 0L,
        requiresManualRefreshAfterRestore = false,
        reloadGeneration = reloadGen
    )

    private fun offlineState(refreshState: ManualRefreshState = ManualRefreshState.Idle) = NetworkAppState(
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        signalInfo = NetworkSignalInfo(NetworkKind.OFFLINE, "Offline", 0, "Offline", "No active connection"),
        hasTransport = false,
        hasInternetAccess = false,
        wasDisconnected = true,
        requiresManualRefreshAfterRestore = true,
        refreshState = refreshState
    )

    private fun restoredAwaitingRefreshState() = NetworkAppState(
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        signalInfo = NetworkSignalInfo(NetworkKind.WIFI, "Wi-Fi", 4, "Excellent", "4/4 bars"),
        hasTransport = true,
        hasInternetAccess = true,
        wasDisconnected = true,
        requiresManualRefreshAfterRestore = true,
        refreshState = ManualRefreshState.Idle
    )

    private fun weakState() = NetworkAppState(
        tier = NetworkConnectivityTier.ONLINE_WEAK,
        signalInfo = NetworkSignalInfo(NetworkKind.CELLULAR, "4G LTE", 1, "Weak", "1/4 bars"),
        hasTransport = true,
        hasInternetAccess = true,
        wasDisconnected = false,
        requiresManualRefreshAfterRestore = false
    )

    @Test
    fun discover_internetLost_hidesLiveRoomsAndKeepsStaticFabVisible_thenRestoresOnManualRefresh() {
        var netState by mutableStateOf(onlineState())
        var refreshTaps = 0

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
                    LocalIsGuestPreviewSession provides false
                ) {
                    DiscoveryHomeScreen(
                        account = testAccount,
                        activeTab = DiscoveryTab.POPULAR,
                        activeCategory = DiscoveryCategory.ALL,
                        selectedCountry = "ALL",
                        selectedCity = "Metro Manila",
                        liveRooms = listOf(sampleRoom),
                        members = emptyList(),
                        follows = emptyList(),
                        onSelectTab = {},
                        onSelectCategory = {},
                        onSelectCountry = {},
                        onSelectCity = {},
                        onDetectGpsLocation = { _, _ -> },
                        onEnterRoom = {},
                        onOpenLiveSetup = {},
                        onOpenEvents = {},
                        isLoadingRooms = false,
                        isLocalGuestSession = false,
                        onRefreshNetwork = {
                            refreshTaps++
                            if (netState.isOffline) {
                                netState = offlineState(
                                    ManualRefreshState.FailedOffline("No internet connection. Please check your network and try again.")
                                )
                            } else {
                                netState = onlineState(reloadGen = netState.reloadGeneration + 1L)
                            }
                        }
                    )
                }
            }
        }

        // Initially online -> room card visible
        composeRule.onNodeWithText("Manila Acoustic Night").assertIsDisplayed()
        composeRule.onNodeWithTag("go_live_fab").assertIsDisplayed()

        // 1. Internet lost while inside Discover -> room hidden immediately, offline state shown, FAB preserved
        netState = offlineState()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Manila Acoustic Night").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("offline_state_view").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_refresh_button").assertIsDisplayed()
        composeRule.onNodeWithTag("go_live_fab").assertIsDisplayed()

        // 2. Refresh while offline -> shows short message, keeps rooms hidden
        composeRule.onNodeWithTag("offline_refresh_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, refreshTaps)
        composeRule.onNodeWithTag("offline_feedback_message").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Manila Acoustic Night").fetchSemanticsNodes().isEmpty())

        // 3. Internet restored while staying inside app -> shows Back Online, waits for manual Refresh
        netState = restoredAwaitingRefreshState()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Back Online").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Manila Acoustic Night").fetchSemanticsNodes().isEmpty())

        // 4. Refresh after reconnection -> restores live room card cleanly
        composeRule.onNodeWithTag("offline_refresh_button").performClick()
        composeRule.waitForIdle()
        assertEquals(2, refreshTaps)
        composeRule.onNodeWithText("Manila Acoustic Night").assertIsDisplayed()
    }

    @Test
    fun refreshButton_disabledWhileRefreshInProgress_preventsDuplicateTaps() {
        var taps = 0
        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides offlineState(ManualRefreshState.Checking),
                    LocalIsGuestPreviewSession provides false
                ) {
                    DiscoveryHomeScreen(
                        account = testAccount,
                        activeTab = DiscoveryTab.POPULAR,
                        activeCategory = DiscoveryCategory.ALL,
                        selectedCountry = "ALL",
                        selectedCity = "Metro Manila",
                        liveRooms = emptyList(),
                        members = emptyList(),
                        follows = emptyList(),
                        onSelectTab = {},
                        onSelectCategory = {},
                        onSelectCountry = {},
                        onSelectCity = {},
                        onDetectGpsLocation = { _, _ -> },
                        onEnterRoom = {},
                        onOpenLiveSetup = {},
                        onOpenEvents = {},
                        isLoadingRooms = false,
                        isLocalGuestSession = false,
                        onRefreshNetwork = { taps++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("offline_refresh_button")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, taps)
    }

    @Test
    fun liveStage_internetLost_andLiveKitFailureRetry_andSlowJoinCover() {
        var netState by mutableStateOf(weakState())
        var lkStatus by mutableStateOf(LiveKitStatus.CONNECTING)
        var lkMsg by mutableStateOf<String?>(null)
        var retryCalls = 0
        var refreshCalls = 0

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
                    LocalIsGuestPreviewSession provides false
                ) {
                    LiveStageScreen(
                        room = sampleRoom,
                        account = testAccount,
                        isConnectedToCurrentRoom = false,
                        isLocalGuestSession = false,
                        seats = emptyList(),
                        viewers = emptyList(),
                        messages = emptyList(),
                        seatRequests = emptyList(),
                        dailyTask = null,
                        otherLiveRooms = emptyList(),
                        pkBattles = emptyList(),
                        walletBalance = 100,
                        liveKitStatus = lkStatus,
                        liveKitMessage = lkMsg,
                        liveKitTracks = emptyMap(),
                        activeSpeakerUids = emptySet(),
                        youtubeResults = emptyList(),
                        isSearchingYoutube = false,
                        onInitLiveKitRenderer = { _, _ -> false },
                        onConnectLiveKit = { _, _, _, _, _ -> },
                        onRetryLiveKit = { _, _, _, _, _ -> retryCalls++ },
                        onRefreshNetwork = { refreshCalls++ },
                        onSyncLiveKitControls = { _, _, _ -> },
                        onSwitchLiveKitCamera = {},
                        onSearchYouTube = {},
                        onStartYouTube = { _, _ -> },
                        onStopYouTube = {},
                        onMinimize = {},
                        onLeave = {},
                        onEndRoom = {},
                        onJoinSeat = { _, _, _ -> },
                        onLeaveSeat = { _, _ -> },
                        onToggleSeatMedia = { _, _, _, _ -> },
                        onToggleSeatLock = { _, _ -> },
                        onRequestSeat = { _, _ -> },
                        onSendChat = { _, _ -> },
                        onSendGift = { _, _, _, _, _ -> },
                        onCreatePkChallenge = { _, _ -> },
                        onRespondPk = { _, _ -> },
                        onEndPk = {},
                        onOpenRecharge = {},
                        onRecordWatchMinute = {}
                    )
                }
            }
        }

        // Scenario: Slow Live Room joining on weak connection shows joining cover & keeps exit button
        composeRule.onNodeWithTag("live_cold_loading_cover").assertIsDisplayed()
        composeRule.onNodeWithTag("live_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("live_minimize_button").assertIsDisplayed()

        // Scenario: LiveKit connection failure -> shows failure overlay and Retry invokes callback
        netState = onlineState()
        lkStatus = LiveKitStatus.ERROR
        lkMsg = "Live connection timed out. Check your connection and tap Retry."
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_connection_failure_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("live_retry_connect_button").assertIsDisplayed().performClick()
        assertEquals(1, retryCalls)

        // Scenario: Internet lost while inside Live -> shows offline state + keeps exit/minimize visible
        netState = offlineState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_offline_state_view").assertIsDisplayed()
        composeRule.onNodeWithTag("live_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("live_offline_refresh_button").assertIsDisplayed().performClick()
        assertEquals(1, refreshCalls)
    }

    @Test
    fun avatar_weakInternetShowsSkeleton_offlineHidesRemoteAvatarAndOnlineDot() {
        var netState by mutableStateOf(offlineState())

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
                    LocalIsGuestPreviewSession provides false
                ) {
                    HirayaAvatar(
                        imageUrl = "https://example.invalid/slow-avatar.jpg",
                        displayName = "Aria Santos",
                        size = 56.dp,
                        isOnline = true
                    )
                }
            }
        }

        // Offline: remote avatar replaced by neutral placeholder and online dot suppressed
        composeRule.onNodeWithTag("avatar_offline_placeholder").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_online_dot").assertDoesNotExist()

        // Weak internet: online dot shown and remote avatar enters loading/monogram without hiding as offline
        netState = weakState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("avatar_online_dot").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_offline_placeholder").assertDoesNotExist()
    }

    @Test
    fun profile_offlineShowsBannerHidesOnlineDotAndKeepsStaticActions() {
        var refreshed = false
        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides offlineState(),
                    LocalIsGuestPreviewSession provides false
                ) {
                    ProfileScreen(
                        account = testAccount,
                        wallet = WalletAccount(diamondBalance = 500),
                        follows = emptyList(),
                        myPosts = emptyList(),
                        myRooms = listOf(sampleRoom),
                        myGifts = emptyList(),
                        onOpenWallet = {},
                        onOpenEvents = {},
                        onOpenSettings = {},
                        onOpenAdmin = {},
                        onEnterRoom = {},
                        isLocalGuestSession = false,
                        onRefreshNetwork = { refreshed = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("profile_offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_online_dot").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_sign_out_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_offline_refresh_button").performClick()
        assertTrue(refreshed)
    }
}
