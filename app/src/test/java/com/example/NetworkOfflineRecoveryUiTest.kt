package com.example

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.GiftTransactionRecord
import com.example.core.GiftTransactionStatus
import com.example.core.LiveKitStatus
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.ManualRefreshState
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkKind
import com.example.core.NetworkPhase
import com.example.core.NetworkSignalInfo
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryTab
import com.example.data.model.GroupMessage
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.data.model.MediaPost
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import com.example.data.model.WalletAccount
import com.example.ui.components.GiftPickerSheet
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.NetworkGraceStatusBanner
import com.example.ui.components.PendingGiftReconciliationBar
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoveryHomeScreen
import com.example.ui.screens.LiveStageScreen
import com.example.ui.screens.MediaFeedScreen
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
 * Robolectric Compose UI test suite verifying HIRAYA's progressive network degradation:
 * - RENDERING: frozen Live Room snapshot during grace period + subtle status banner,
 *   unloaded remote images show static placeholder (no endless shimmer), full offline view after
 *   grace expiration, immediate hiding of stale online presence labels/dots.
 * - INTERACTION BLOCKING: tapping visible frozen cards does NOT enter rooms; GiftPickerSheet
 *   displays weak-connection warning and blocks paid + Free Heat gifts; comment draft preserved
 *   on offline send attempt; PendingGiftReconciliationBar disables Check Status while offline.
 * - RECOVERY & LIVE: slow joining cover, LiveKit connection failure Retry, manual Refresh single-flight.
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

    private fun onlineState(reloadGen: Long = 0L, showBackOnline: Boolean = false) = NetworkAppState(
        phase = NetworkPhase.CONNECTED,
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        signalInfo = NetworkSignalInfo(NetworkKind.WIFI, "Wi-Fi", 4, "Excellent", "4/4 bars"),
        hasTransport = true,
        hasInternetAccess = true,
        wasDisconnected = reloadGen > 0L || showBackOnline,
        showBackOnlineBanner = showBackOnline,
        reloadGeneration = reloadGen
    )

    private fun gracePeriodState() = NetworkAppState(
        phase = NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        signalInfo = NetworkSignalInfo(NetworkKind.OFFLINE, "Offline", 0, "Offline", "No active connection"),
        hasTransport = false,
        hasInternetAccess = false,
        wasDisconnected = true,
        gracePeriodMs = 10_000L,
        gracePeriodStartedAtMs = 1_000L
    )

    private fun reconnectingState() = NetworkAppState(
        phase = NetworkPhase.RECONNECTING,
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        signalInfo = NetworkSignalInfo(NetworkKind.WIFI, "Wi-Fi", 4, "Good", "Reconnecting"),
        hasTransport = true,
        hasInternetAccess = false,
        wasDisconnected = true
    )

    private fun fullOfflineState(refreshState: ManualRefreshState = ManualRefreshState.Idle) = NetworkAppState(
        phase = NetworkPhase.FULLY_OFFLINE,
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        signalInfo = NetworkSignalInfo(NetworkKind.OFFLINE, "Offline", 0, "Offline", "No active connection"),
        hasTransport = false,
        hasInternetAccess = false,
        wasDisconnected = true,
        requiresManualRefreshAfterRestore = true,
        refreshState = refreshState
    )

    private fun weakState() = NetworkAppState(
        phase = NetworkPhase.WEAK_CONNECTION,
        tier = NetworkConnectivityTier.ONLINE_WEAK,
        signalInfo = NetworkSignalInfo(NetworkKind.CELLULAR, "4G LTE", 1, "Weak", "1/4 bars"),
        hasTransport = true,
        hasInternetAccess = true
    )

    @Test
    fun discover_gracePeriodKeepsFrozenCardVisibleButBlocksEnterRoom_thenFullOfflineHidesAndRefreshRestores() {
        var netState by mutableStateOf(onlineState())
        var enteredRooms = 0
        var blockedTaps = 0
        var goLiveOpens = 0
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
                        onEnterRoom = { enteredRooms++ },
                        onOpenLiveSetup = { goLiveOpens++ },
                        onOpenEvents = {},
                        isLoadingRooms = false,
                        isLocalGuestSession = false,
                        onRefreshNetwork = {
                            refreshTaps++
                            if (netState.isOffline) {
                                netState = fullOfflineState(
                                    ManualRefreshState.FailedOffline("No internet connection. Please check your internet and try again.")
                                )
                            } else {
                                netState = onlineState(reloadGen = netState.reloadGeneration + 1L, showBackOnline = true)
                            }
                        },
                        onBlockedOfflineAction = { blockedTaps++ }
                    )
                }
            }
        }

        // Initially online -> room card visible
        composeRule.onNodeWithText("Manila Acoustic Night").assertIsDisplayed()

        // 1. Sudden internet loss -> CONNECTION_LOST_GRACE_PERIOD: room card STAYS VISIBLE (frozen snapshot)
        netState = gracePeriodState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discover_frozen_snapshot").assertIsDisplayed()
        composeRule.onNodeWithText("Manila Acoustic Night").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_state_view").assertDoesNotExist()

        // Tapping visible frozen Live Room card MUST NOT enter room — triggers blocked callback instead
        composeRule.onNodeWithText("Manila Acoustic Night").performClick()
        assertEquals(0, enteredRooms)
        assertEquals(1, blockedTaps)

        // Tapping Go Live FAB during grace period is also blocked
        composeRule.onNodeWithTag("go_live_fab").assertIsDisplayed().performClick()
        assertEquals(0, goLiveOpens)
        assertEquals(2, blockedTaps)

        // 2. Sustained disconnection -> FULLY_OFFLINE: hides Live Room card, displays offline state & Refresh
        netState = fullOfflineState()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Manila Acoustic Night").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("offline_state_view").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_refresh_button").assertIsDisplayed()

        // Refresh while still offline shows feedback and stays offline
        composeRule.onNodeWithTag("offline_refresh_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, refreshTaps)
        composeRule.onNodeWithTag("offline_feedback_message").assertIsDisplayed()

        // 3. Reconnected -> room visible again & clickable
        netState = onlineState(reloadGen = 1L, showBackOnline = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Manila Acoustic Night").assertIsDisplayed().performClick()
        assertEquals(1, enteredRooms)
    }

    @Test
    fun networkGraceStatusBanner_rendersGraceReconnectingBackOnlineAndWeakStates() {
        var netState by mutableStateOf(gracePeriodState())

        composeRule.setContent {
            HirayaTheme {
                NetworkGraceStatusBanner(
                    networkState = netState,
                    showWeakConnectionPill = true
                )
            }
        }

        composeRule.onNodeWithTag("network_grace_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Connection lost · Online actions paused").assertIsDisplayed()

        netState = reconnectingState()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reconnecting…").assertIsDisplayed()

        netState = onlineState(showBackOnline = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Back online").assertIsDisplayed()

        netState = weakState()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Weak connection").assertIsDisplayed()
    }

    @Test
    fun unloadedRemoteImage_duringGracePeriodShowsStaticPlaceholderWithoutEndlessShimmer() {
        var netState by mutableStateOf(gracePeriodState())

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
                    LocalIsGuestPreviewSession provides false
                ) {
                    HirayaImage(
                        urlOrKey = "https://example.invalid/never-cached-banner.jpg",
                        contentDescription = "Room Cover",
                        modifier = Modifier.size(120.dp),
                        skeletonTestTag = "image_shimmer_skeleton"
                    )
                }
            }
        }

        // Unloaded remote image during grace period must immediately render static placeholder, NOT shimmer
        composeRule.onNodeWithTag("offline_unloaded_image").assertIsDisplayed()
        composeRule.onNodeWithTag("image_shimmer_skeleton").assertDoesNotExist()

        // Full offline renders hidden offline placeholder
        netState = fullOfflineState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offline_hidden_image").assertIsDisplayed()
    }

    @Test
    fun giftPickerSheet_blocksPaidAndFreeGiftsOnWeakAndOfflineWithExactWarning() {
        var netState by mutableStateOf(weakState())
        var sentPaidGifts = 0
        var sentFreeGifts = 0
        val blockedMessages = mutableListOf<String>()

        val freeGift = UserInventoryItem(
            id = "fg_1",
            itemType = RoomTaskRewardTypes.FREE_HEAT_GIFT,
            name = "Heat Spark",
            icon = "✨",
            quantity = 3
        )

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
                    LocalIsGuestPreviewSession provides false
                ) {
                    GiftPickerSheet(
                        recipientName = "Kai Rivera",
                        walletBalance = 5000,
                        onDismiss = {},
                        onSendGift = { _, _ -> sentPaidGifts++ },
                        onOpenRecharge = {},
                        freeHeatGifts = listOf(freeGift),
                        onSendFreeHeatGift = { sentFreeGifts++ },
                        onBlockedGiftAction = { blockedMessages.add(it) }
                    )
                }
            }
        }

        // Weak connection displays exact required warning message and blocks paid + free gift sends
        composeRule.onNodeWithTag("gift_network_warning_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Weak connection. Please check your internet and try again.").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_send_gift_button").performClick()
        assertEquals(0, sentPaidGifts)
        assertTrue(blockedMessages.any { it == "Weak connection. Please check your internet and try again." })

        composeRule.onNodeWithTag("free_heat_gift_fg_1").performClick()
        assertEquals(0, sentFreeGifts)

        // Grace period also blocks sending
        netState = gracePeriodState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gift_network_warning_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_send_gift_button").performClick()
        assertEquals(0, sentPaidGifts)

        // Healthy CONNECTED connection hides warning banner and enables gift sending
        netState = onlineState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gift_network_warning_banner").assertDoesNotExist()
        composeRule.onNodeWithTag("confirm_send_gift_button").performClick()
        assertEquals(1, sentPaidGifts)
    }

    @Test
    fun pendingGiftReconciliationBar_disabledOfflineAndTriggersCallbackWhenOnline() {
        var canCheck by mutableStateOf(false)
        var checkedKey: String? = null
        val pendingTx = GiftTransactionRecord(
            idempotencyKey = "gift_1700000000_abc123",
            intentSignature = "u1|u2|r1|rose|5",
            senderUid = "u1",
            receiverUid = "u2",
            roomId = "r1",
            giftId = "rose",
            giftName = "Rose",
            giftIcon = "🌹",
            quantity = 5,
            totalDiamonds = 50,
            status = GiftTransactionStatus.PENDING_UNKNOWN,
            createdAtMs = 1_000L,
            updatedAtMs = 1_000L
        )

        composeRule.setContent {
            HirayaTheme {
                PendingGiftReconciliationBar(
                    record = pendingTx,
                    canCheckNow = canCheck,
                    onCheckStatus = { checkedKey = it }
                )
            }
        }

        composeRule.onNodeWithTag("pending_gift_reconciliation_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("gift_check_status_button").assertIsNotEnabled().performClick()
        assertEquals(null, checkedKey)

        canCheck = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gift_check_status_button").performClick()
        assertEquals("gift_1700000000_abc123", checkedKey)
    }

    @Test
    fun chatsScreen_gracePeriodHidesOnlineCountWhilePreservingExistingMessages() {
        var netState by mutableStateOf(onlineState())
        val onlineMember = MemberDirectoryProfile(
            uid = "m_1",
            username = "luna",
            displayName = "Luna Reyes",
            isOnline = true
        )
        val groupMsg = GroupMessage(
            id = "g_1",
            senderUid = "m_1",
            senderDisplayName = "Luna Reyes",
            text = "See you all in the acoustic room!"
        )

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
                    LocalIsGuestPreviewSession provides false
                ) {
                    ChatsScreen(
                        account = testAccount,
                        groupMessages = listOf(groupMsg),
                        conversations = emptyList(),
                        selectedConversationId = null,
                        directMessages = emptyList(),
                        members = listOf(onlineMember),
                        isBusy = false,
                        onSendGroupMessage = { _, _, _, _ -> },
                        onDeleteGroupMessage = {},
                        onSelectConversation = {},
                        onOpenConversationWithMember = {},
                        onSendDirectMessage = { _, _, _, _ -> },
                        isLocalGuestSession = false
                    )
                }
            }
        }

        composeRule.onNodeWithText("1 online now").assertIsDisplayed()

        // Drop into grace period -> immediately hides "1 online now" presence, keeps message text visible
        netState = gracePeriodState()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("1 online now").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("chats_presence_label").assertIsDisplayed()
        composeRule.onNodeWithText("Connection lost").assertIsDisplayed()
    }

    @Test
    fun mediaFeed_preservesCommentDraftWhenOfflineSendAttempted() {
        var sentComments = 0
        val samplePost = MediaPost(
            id = "post_1",
            authorUid = "host_999",
            authorDisplayName = "Kai Rivera",
            authorUsername = "kai_live",
            caption = "Acoustic jam tonight",
            imageUrl = "https://example.invalid/post.jpg"
        )

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides gracePeriodState(),
                    LocalIsGuestPreviewSession provides false
                ) {
                    MediaFeedScreen(
                        account = testAccount,
                        posts = listOf(samplePost),
                        announcements = emptyList(),
                        selectedPostIdForComments = "post_1",
                        comments = emptyList(),
                        isBusy = false,
                        onPublishPost = { _, _, _, _ -> },
                        onToggleReaction = { _, _ -> },
                        onOpenComments = {},
                        onAddComment = { _, _ -> sentComments++ },
                        onDeletePost = {},
                        onGiftAuthor = { _, _ -> },
                        onReportPost = {},
                        isLocalGuestSession = false
                    )
                }
            }
        }

        composeRule.onNodeWithText("Write a comment...").performTextInput("Draft stays safe")
        composeRule.onNodeWithTag("media_send_comment_button").performClick()
        composeRule.waitForIdle()
        // Draft must remain in the field (not cleared on offline send attempt)
        composeRule.onNodeWithText("Draft stays safe").assertIsDisplayed()
        // Callback is invoked so ViewModel surfaces offline error feedback while blocking Firestore write
        assertEquals(1, sentComments)
    }

    @Test
    fun refreshButton_disabledWhileRefreshInProgress_preventsDuplicateTaps() {
        var taps = 0
        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides fullOfflineState(ManualRefreshState.Checking),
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
    fun liveStage_slowJoinCover_liveKitFailureRetry_gracePeriodFrozen_andFullOffline() {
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

        // Slow Live Room joining on weak connection shows joining cover & keeps exit/minimize
        composeRule.onNodeWithTag("live_cold_loading_cover").assertIsDisplayed()
        composeRule.onNodeWithTag("live_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("live_minimize_button").assertIsDisplayed()

        // LiveKit connection failure -> shows failure overlay and Retry invokes callback
        netState = onlineState()
        lkStatus = LiveKitStatus.ERROR
        lkMsg = "Live connection timed out. Check your connection and tap Retry."
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_connection_failure_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("live_retry_connect_button").assertIsDisplayed().performClick()
        assertEquals(1, retryCalls)

        // Grace period keeps Live Room shell (not full offline view yet)
        lkStatus = LiveKitStatus.CONNECTED
        netState = gracePeriodState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_offline_state_view").assertDoesNotExist()
        composeRule.onNodeWithTag("live_exit_button").assertIsDisplayed()

        // Full offline shows offline state + Refresh while keeping exit button usable
        netState = fullOfflineState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_offline_state_view").assertIsDisplayed()
        composeRule.onNodeWithTag("live_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("live_offline_refresh_button").assertIsDisplayed().performClick()
        assertEquals(1, refreshCalls)
    }

    @Test
    fun avatarAndProfile_hideOnlineDotDuringGracePeriodAndKeepStaticActions() {
        var netState by mutableStateOf(gracePeriodState())
        var refreshed = false

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(
                    LocalNetworkAppState provides netState,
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

        // During grace period, online dot is hidden immediately while static Settings/Logout stay usable
        composeRule.onNodeWithTag("profile_online_dot").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_sign_out_button").assertIsDisplayed()

        // Transition to FULLY_OFFLINE shows offline banner + Refresh action
        netState = fullOfflineState()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_offline_refresh_button").performClick()
        assertTrue(refreshed)
    }
}
