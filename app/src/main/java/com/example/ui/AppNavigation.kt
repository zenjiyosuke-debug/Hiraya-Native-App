package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.PermissionUtils
import com.example.data.domain.GlobalRankingEngine
import com.example.data.model.DiscoveryTab
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoomType
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import com.example.data.repository.AccountStreamState
import androidx.compose.ui.graphics.Color
import com.example.ui.components.GiftPickerSheet
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaBottomNavBar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaLogoWordmark
import com.example.ui.components.HirayaMainTab
import com.example.ui.components.HirayaNavRail
import com.example.ui.components.HirayaTopBar
import com.example.ui.components.ImmersiveFullscreenController
import com.example.ui.components.LocalImmersiveFullscreen
import com.example.ui.components.MemberProfileBottomSheet
import com.example.ui.components.MinimizedRoomPipBar
import com.example.ui.components.NotificationCenterSheet
import com.example.ui.components.ReportDialog
import com.example.ui.components.SearchOverlayDialog
import com.example.ui.components.StatusBanner
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CompleteProfileScreen
import com.example.ui.screens.DiscoveryHomeScreen
import com.example.ui.screens.EventsMissionsScreen
import com.example.ui.screens.HirayaLaunchSplashScreen
import com.example.ui.screens.HirayaPromoVideoScreen
import com.example.ui.screens.rememberPrebufferedPromoPlayer
import com.example.ui.screens.LiveSetupStudioScreen
import com.example.ui.screens.LiveStageScreen
import com.example.ui.screens.MediaFeedScreen
import com.example.ui.screens.MysteryPackRevealDialog
import com.example.ui.screens.PartyRoomsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class LiveSetupRoute(val roomType: String = "standard_live")

@Serializable
data class LiveStageRoute(val roomId: String)

@Serializable
object WalletRoute

@Serializable
object EventsRoute

@Serializable
object SettingsRoute

@Serializable
object AdminRoute

private enum class LaunchIntroStage {
    SPLASH_IMAGE,
    PROMO_VIDEO,
    APP_READY
}

@Composable
fun HirayaAppRoot(
    viewModel: MainViewModel?,
    launchStartElapsedMs: Long = SystemClock.elapsedRealtime()
) {
    val context = LocalContext.current
    var launchStage by rememberSaveable { mutableStateOf(LaunchIntroStage.SPLASH_IMAGE) }
    var isExitingVideo by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF292826))
    ) {
        // Layer 0: App content (renders during video exit cross-dissolve and after video finishes)
        if (launchStage == LaunchIntroStage.APP_READY || isExitingVideo) {
            val appAlpha by animateFloatAsState(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                label = "app_entry_alpha"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = appAlpha }
            ) {
                if (viewModel == null) {
                    HirayaLaunchSplashScreen(showProgress = false)
                } else {
                    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
                    val isSigningIn by viewModel.isSigningIn.collectAsStateWithLifecycle()
                    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
                    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
                    val statusIsError by viewModel.statusIsError.collectAsStateWithLifecycle()

                    when (val state = accountState) {
                        AccountStreamState.Loading -> {
                            HirayaLaunchSplashScreen(showProgress = false)
                        }

                        AccountStreamState.Unauthenticated -> {
                            AuthScreen(
                                isSigningIn = isSigningIn,
                                statusMessage = statusMessage,
                                statusIsError = statusIsError,
                                onDismissBanner = viewModel::clearBanner,
                                onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                                onAttemptSilentSignIn = { viewModel.attemptSilentSignIn(context) },
                                attemptSilentSignInOnEnter = (launchStage == LaunchIntroStage.APP_READY),
                                onDebugGuestSignIn = viewModel::enterDebugGuestMode
                            )
                        }

                        is AccountStreamState.NeedsProfile -> {
                            CompleteProfileScreen(
                                firebaseUser = state.firebaseUser,
                                isBusy = isBusy,
                                statusMessage = statusMessage,
                                statusIsError = statusIsError,
                                onDismissBanner = viewModel::clearBanner,
                                onSubmitProfile = viewModel::completeProfile,
                                onSignOut = viewModel::signOut
                            )
                        }

                        is AccountStreamState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(HirayaVoid)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.widthIn(max = 420.dp)
                                ) {
                                    Text("Account Sync Error", style = MaterialTheme.typography.titleLarge.copy(color = HirayaChampagneGold))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary),
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                    HirayaGradientButton(
                                        text = "Sign Out & Retry",
                                        onClick = viewModel::signOut,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        is AccountStreamState.Ready -> {
                            key(state.account.uid) {
                                AuthenticatedAppShell(
                                    account = state.account,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }

        // Layer 1 & 2: Pre-buffered TextureView promo video + smooth splash overlay
        if (launchStage != LaunchIntroStage.APP_READY) {
            var videoFirstFrameReady by remember { mutableStateOf(false) }

            val triggerVideoExit = {
                if (!isExitingVideo && launchStage == LaunchIntroStage.PROMO_VIDEO) {
                    isExitingVideo = true
                }
            }

            val exoPlayer = rememberPrebufferedPromoPlayer(
                onFirstFrameRendered = { videoFirstFrameReady = true },
                onFinishedOrError = triggerVideoExit
            )

            // Smoothly fade audio & video into the app when skipping or when video ends
            LaunchedEffect(isExitingVideo) {
                if (isExitingVideo) {
                    val steps = 8
                    val stepDelay = 320L / steps
                    for (i in 1..steps) {
                        exoPlayer.volume = (1f - i.toFloat() / steps).coerceAtLeast(0f)
                        delay(stepDelay)
                    }
                    delay(200L)
                    exoPlayer.pause()
                    launchStage = LaunchIntroStage.APP_READY
                }
            }

            // Target ~3.2s total from activity launch to video start (minimum 1.6s visible splash)
            LaunchedEffect(launchStage) {
                if (launchStage == LaunchIntroStage.SPLASH_IMAGE) {
                    val minComposeMs = 1_600L
                    val targetTotalMs = 3_200L
                    val maxTotalMs = 3_900L
                    val elapsedAtStart = (SystemClock.elapsedRealtime() - launchStartElapsedMs).coerceAtLeast(0L)
                    val waitMs = (targetTotalMs - elapsedAtStart).coerceAtLeast(minComposeMs)
                    delay(waitMs)
                    while (!videoFirstFrameReady &&
                        (SystemClock.elapsedRealtime() - launchStartElapsedMs) < maxTotalMs
                    ) {
                        delay(40L)
                    }
                    exoPlayer.play()
                    launchStage = LaunchIntroStage.PROMO_VIDEO
                }
            }

            val videoAlpha by animateFloatAsState(
                targetValue = if (isExitingVideo) 0f else 1f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                label = "promo_video_alpha"
            )
            val videoScale by animateFloatAsState(
                targetValue = if (isExitingVideo) 0.985f else 1f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                label = "promo_video_scale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = videoAlpha
                        scaleX = videoScale
                        scaleY = videoScale
                    }
            ) {
                HirayaPromoVideoScreen(
                    exoPlayer = exoPlayer,
                    showSkipButton = (launchStage == LaunchIntroStage.PROMO_VIDEO && !isExitingVideo),
                    onSkip = triggerVideoExit
                )
            }

            AnimatedVisibility(
                visible = (launchStage == LaunchIntroStage.SPLASH_IMAGE),
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(durationMillis = 550, easing = FastOutSlowInEasing)) +
                    scaleOut(targetScale = 1.03f, animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing))
            ) {
                HirayaLaunchSplashScreen(
                    showProgress = true,
                    durationMillis = 2_800
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    account: UserAccount,
    viewModel: MainViewModel
) {
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isImmersiveLiveRoute = remember(currentBackStackEntry, activeTab) {
        val dest = currentBackStackEntry?.destination
        dest?.hasRoute<LiveSetupRoute>() == true ||
            dest?.hasRoute<LiveStageRoute>() == true ||
            (dest?.hasRoute<HomeRoute>() == true && activeTab == HirayaMainTab.FEED)
    }
    ImmersiveFullscreenController(enabled = isImmersiveLiveRoute)
    val discoveryTab by viewModel.discoveryTab.collectAsStateWithLifecycle()
    val discoveryCategory by viewModel.discoveryCategory.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val detectedCountryLabel by viewModel.detectedCountryLabel.collectAsStateWithLifecycle()
    val isDetectingLocation by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val locationErrorKind by viewModel.locationErrorKind.collectAsStateWithLifecycle()

    val liveRooms by viewModel.liveRooms.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val pkBattles by viewModel.pkBattles.collectAsStateWithLifecycle()

    val mediaPosts by viewModel.mediaPosts.collectAsStateWithLifecycle()
    val postComments by viewModel.postComments.collectAsStateWithLifecycle()
    val selectedPostForComments by viewModel.selectedPostForComments.collectAsStateWithLifecycle()
    val groupMessages by viewModel.groupMessages.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val directMessages by viewModel.directMessages.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val walletTransactions by viewModel.walletTransactions.collectAsStateWithLifecycle()
    val rechargeOrders by viewModel.rechargeOrders.collectAsStateWithLifecycle()
    val withdrawalRequests by viewModel.withdrawalRequests.collectAsStateWithLifecycle()
    val giftTransactions by viewModel.giftTransactions.collectAsStateWithLifecycle()
    val userMissions by viewModel.userMissions.collectAsStateWithLifecycle()
    val watchMinutesToday by viewModel.watchMinutesToday.collectAsStateWithLifecycle()

    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val moderationQueue by viewModel.moderationQueue.collectAsStateWithLifecycle()
    val userWarnings by viewModel.userWarnings.collectAsStateWithLifecycle()
    val reportAppeals by viewModel.reportAppeals.collectAsStateWithLifecycle()
    val platformSettings by viewModel.platformSettings.collectAsStateWithLifecycle()

    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val minimizedRoomId by viewModel.minimizedRoomId.collectAsStateWithLifecycle()
    val hostInitialMediaByRoom by viewModel.hostInitialMediaByRoom.collectAsStateWithLifecycle()
    val activeRoomSeats by viewModel.activeRoomSeats.collectAsStateWithLifecycle()
    val activeRoomViewers by viewModel.activeRoomViewers.collectAsStateWithLifecycle()
    val activeRoomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val activeRoomSeatRequests by viewModel.activeRoomSeatRequests.collectAsStateWithLifecycle()
    val activeRoomDailyTask by viewModel.activeRoomDailyTask.collectAsStateWithLifecycle()
    val roomTaskConfig by viewModel.roomTaskConfig.collectAsStateWithLifecycle()
    val activeRoomTaskCycle by viewModel.activeRoomTaskCycle.collectAsStateWithLifecycle()
    val activeRoomHistoricalCycles by viewModel.activeRoomHistoricalCycles.collectAsStateWithLifecycle()
    val activeRoomTaskContributors by viewModel.activeRoomTaskContributors.collectAsStateWithLifecycle()
    val activeRoomUserClaims by viewModel.activeRoomUserClaims.collectAsStateWithLifecycle()
    val userInventory by viewModel.userInventory.collectAsStateWithLifecycle()
    val roomTaskRewardHistory by viewModel.roomTaskRewardHistory.collectAsStateWithLifecycle()
    val roomTaskAuditLogs by viewModel.roomTaskAuditLogs.collectAsStateWithLifecycle()
    val milestoneCelebration by viewModel.milestoneCelebration.collectAsStateWithLifecycle()
    val mysteryPackReveal by viewModel.mysteryPackReveal.collectAsStateWithLifecycle()
    val rankingRulesConfig by viewModel.rankingRulesConfig.collectAsStateWithLifecycle()
    val rankingSyncState by viewModel.rankingSyncState.collectAsStateWithLifecycle()
    val activeRankingPeriods by viewModel.activeRankingPeriods.collectAsStateWithLifecycle()
    val userRankingBadges by viewModel.userRankingBadges.collectAsStateWithLifecycle()
    val rankingAuditLogs by viewModel.rankingAuditLogs.collectAsStateWithLifecycle()
    val serverRankingEntries by viewModel.serverRankingEntries.collectAsStateWithLifecycle()
    val rankingSnapshots by viewModel.rankingSnapshots.collectAsStateWithLifecycle()
    val roomTelemetryByRoom by viewModel.roomTelemetryByRoom.collectAsStateWithLifecycle()
    val discoveryRecommendations by viewModel.discoveryRecommendations.collectAsStateWithLifecycle()

    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isStartingLive by viewModel.isStartingLive.collectAsStateWithLifecycle()
    val isSendingChat by viewModel.isSendingChat.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val statusIsError by viewModel.statusIsError.collectAsStateWithLifecycle()

    val diamondPackages by viewModel.diamondPackages.collectAsStateWithLifecycle()
    val youtubeResults by viewModel.youtubeResults.collectAsStateWithLifecycle()
    val isSearchingYoutube by viewModel.isSearchingYoutube.collectAsStateWithLifecycle()
    val youtubeError by viewModel.youtubeError.collectAsStateWithLifecycle()

    val liveKitStatus by viewModel.liveKitController.status.collectAsStateWithLifecycle()
    val liveKitMessage by viewModel.liveKitController.statusMessage.collectAsStateWithLifecycle()
    val liveKitTracks by viewModel.liveKitController.videoTracksByUid.collectAsStateWithLifecycle()
    val activeSpeakerUids by viewModel.liveKitController.activeSpeakerUids.collectAsStateWithLifecycle()
    val remoteMutedAudioUids by viewModel.liveKitController.remoteMutedAudioUids.collectAsStateWithLifecycle()

    val pendingRoomNavigationId by viewModel.pendingRoomNavigationId.collectAsStateWithLifecycle()
    val pendingProfileInspectionUid by viewModel.pendingProfileInspectionUid.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hadOsNotifPermOnCheck by remember(account.uid) {
        mutableStateOf(PermissionUtils.hasNotificationPermission(context))
    }
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hadOsNotifPermOnCheck = granted
        viewModel.syncFcmTokenOnLaunch(granted)
    }

    LaunchedEffect(account.uid) {
        viewModel.refreshWatchMinutes()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = PermissionUtils.hasNotificationPermission(context)
            hadOsNotifPermOnCheck = granted
            viewModel.syncFcmTokenOnLaunch(granted)
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hadOsNotifPermOnCheck = true
            viewModel.syncFcmTokenOnLaunch(true)
        }
    }

    DisposableEffect(lifecycleOwner, account.uid) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setAppInForeground(true)
                Lifecycle.Event.ON_STOP -> viewModel.setAppInForeground(false)
                Lifecycle.Event.ON_RESUME -> {
                    val granted = PermissionUtils.hasNotificationPermission(context)
                    if (granted && !hadOsNotifPermOnCheck) {
                        viewModel.syncFcmTokenOnLaunch(true)
                    }
                    hadOsNotifPermOnCheck = granted
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pendingRoomNavigationId) {
        val roomId = pendingRoomNavigationId
        if (!roomId.isNullOrBlank()) {
            viewModel.consumePendingRoomNavigation()
            navController.navigate(LiveStageRoute(roomId))
        }
    }

    var showSearch by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var inspectedMember by remember { mutableStateOf<MemberDirectoryProfile?>(null) }
    var giftTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // uid to name
    var reportTarget by remember { mutableStateOf<Triple<String, String, Pair<String, String>>?>(null) }
    // Triple(targetUid, targetLabel, targetType to targetId)

    LaunchedEffect(pendingProfileInspectionUid, members) {
        val targetUid = pendingProfileInspectionUid ?: return@LaunchedEffect
        val matched = members.firstOrNull { it.uid == targetUid }
        if (matched != null) {
            inspectedMember = matched
            viewModel.consumePendingProfileInspection()
        }
    }

    val unreadNotifications = remember(notifications) { notifications.count { !it.read } }
    val unreadChats = remember(conversations, account.uid) {
        conversations.sumOf { it.unreadCounts[account.uid] ?: 0 }
    }
    val minimizedRoom = remember(liveRooms, minimizedRoomId) {
        if (minimizedRoomId.isNullOrBlank()) null
        else liveRooms.firstOrNull { it.id == minimizedRoomId && it.isActive }
    }
    LaunchedEffect(minimizedRoomId, liveRooms) {
        val minId = minimizedRoomId
        if (!minId.isNullOrBlank() && liveRooms.none { it.id == minId && it.isActive }) {
            delay(600L)
            if (liveRooms.none { it.id == minId && it.isActive }) {
                viewModel.handleObservedRoomEnded(minId)
            }
        }
    }

    CompositionLocalProvider(LocalImmersiveFullscreen provides isImmersiveLiveRoute) {
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute
        ) {
            composable<HomeRoute> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    val isDiscoveryHome = activeTab == HirayaMainTab.LIVE
                    val isFeedFullscreen = activeTab == HirayaMainTab.FEED
                    val isFeaturedDiscoveryMode = isDiscoveryHome && discoveryTab == DiscoveryTab.FEATURED
                    val hasActivePartyRoom = remember(liveRooms) {
                        liveRooms.any {
                            it.isActive && (
                                it.typeEnum == LiveRoomType.MULTI_GUEST ||
                                    it.typeEnum == LiveRoomType.VOICE
                                )
                        }
                    }
                    val density = LocalDensity.current
                    var topChromeHeightPx by remember { mutableIntStateOf(0) }
                    val topChromeHeightDp = with(density) { topChromeHeightPx.toDp() }

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && !isFeedFullscreen) {
                            HirayaNavRail(
                                activeTab = activeTab,
                                unreadChatsCount = unreadChats,
                                onSelectTab = viewModel::selectTab
                            )
                        }

                        Scaffold(
                            containerColor = if (isDiscoveryHome && !isFeaturedDiscoveryMode) Color(0xFF2E2E30) else HirayaVoid,
                            bottomBar = {
                                if (!useRail && !isFeedFullscreen) {
                                    HirayaBottomNavBar(
                                        activeTab = activeTab,
                                        unreadChatsCount = unreadChats,
                                        onSelectTab = viewModel::selectTab,
                                        isDiscoveryHome = isDiscoveryHome,
                                        isFeaturedMode = isFeaturedDiscoveryMode,
                                        hasActiveLiveRoom = hasActivePartyRoom
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = innerPadding.calculateBottomPadding())
                            ) {
                                when (activeTab) {
                                    HirayaMainTab.LIVE -> DiscoveryHomeScreen(
                                        account = account,
                                        activeTab = discoveryTab,
                                        activeCategory = discoveryCategory,
                                        selectedCountry = selectedCountry,
                                        selectedCity = selectedCity,
                                        detectedCountryLabel = detectedCountryLabel,
                                        isDetectingLocation = isDetectingLocation,
                                        locationErrorKind = locationErrorKind,
                                        liveRooms = liveRooms,
                                        members = members,
                                        follows = follows,
                                        onSelectTab = viewModel::selectDiscoveryTab,
                                        onSelectCategory = viewModel::selectDiscoveryCategory,
                                        onSelectCountry = viewModel::selectCountry,
                                        onSelectCity = viewModel::selectCity,
                                        onDetectGpsLocation = viewModel::detectCurrentCity,
                                        onEnterRoom = { room ->
                                            if (viewModel.enterRoom(room.id)) {
                                                navController.navigate(LiveStageRoute(room.id))
                                            }
                                        },
                                        onOpenLiveSetup = { navController.navigate(LiveSetupRoute()) },
                                        onOpenEvents = { navController.navigate(EventsRoute) },
                                        showInlineTabs = useRail,
                                        nonFeaturedTopPadding = topChromeHeightDp,
                                        discoveryRecommendations = discoveryRecommendations
                                    )

                                    HirayaMainTab.PARTY -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = topChromeHeightDp)
                                    ) {
                                        PartyRoomsScreen(
                                            liveRooms = liveRooms,
                                            discoveryRecommendations = discoveryRecommendations,
                                            onEnterRoom = { room ->
                                                if (viewModel.enterRoom(room.id)) {
                                                    navController.navigate(LiveStageRoute(room.id))
                                                }
                                            },
                                            onStartPartyRoom = { t ->
                                                navController.navigate(LiveSetupRoute(t.value))
                                            }
                                        )
                                    }

                                    HirayaMainTab.FEED -> MediaFeedScreen(
                                        account = account,
                                        posts = mediaPosts,
                                        announcements = announcements,
                                        selectedPostIdForComments = selectedPostForComments,
                                        comments = postComments,
                                        isBusy = isBusy,
                                        onPublishPost = viewModel::createMediaPostWithAiCheck,
                                        onToggleReaction = viewModel::toggleMediaReaction,
                                        onOpenComments = viewModel::openPostComments,
                                        onAddComment = viewModel::addMediaComment,
                                        onDeletePost = viewModel::deleteMediaPost,
                                        onGiftAuthor = { uid, name -> giftTarget = uid to name },
                                        onReportPost = { post ->
                                            reportTarget = Triple(
                                                post.authorUid,
                                                post.authorDisplayName,
                                                "post" to post.id
                                            )
                                        },
                                        onLeaveMedia = { viewModel.selectTab(HirayaMainTab.LIVE) }
                                    )

                                    HirayaMainTab.CHATS -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = topChromeHeightDp)
                                    ) {
                                        ChatsScreen(
                                            account = account,
                                            groupMessages = groupMessages,
                                            conversations = conversations,
                                            selectedConversationId = selectedConversationId,
                                            directMessages = directMessages,
                                            members = members,
                                            isBusy = isSendingChat,
                                            onSendGroupMessage = viewModel::sendGroupMessage,
                                            onDeleteGroupMessage = viewModel::softDeleteGroupMessage,
                                            onSelectConversation = viewModel::selectConversation,
                                            onOpenConversationWithMember = viewModel::openConversationWithMember,
                                            onSendDirectMessage = viewModel::sendDirectMessage
                                        )
                                    }

                                    HirayaMainTab.ME -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = topChromeHeightDp)
                                    ) {
                                        val myStandings = remember(
                                            account.uid,
                                            liveRooms,
                                            giftTransactions,
                                            members,
                                            roomTelemetryByRoom,
                                            rankingRulesConfig,
                                            serverRankingEntries
                                        ) {
                                            val memberMap = members.associateBy { it.uid }
                                            val roomsMap = liveRooms.associateBy { it.id }
                                            val dailyKey = com.example.core.TimeUtils.computeUtcRankingWindow("daily").periodKey
                                            val roomRanks = GlobalRankingEngine.mergeWithServerEntries(
                                                serverRankingEntries.filter {
                                                    it.category == GlobalRankCategory.ROOM.id &&
                                                        it.period == "daily" &&
                                                        (it.periodKey.isBlank() || it.periodKey == dailyKey)
                                                },
                                                GlobalRankingEngine.computeRoomRankEntries(
                                                    rooms = liveRooms,
                                                    giftTransactions = giftTransactions,
                                                    telemetryByRoom = roomTelemetryByRoom,
                                                    memberByUid = memberMap,
                                                    rules = rankingRulesConfig
                                                ),
                                                roomsMap
                                            )
                                            val popRanks = GlobalRankingEngine.mergeWithServerEntries(
                                                serverRankingEntries.filter {
                                                    it.category == GlobalRankCategory.POPULARITY.id &&
                                                        it.period == "daily" &&
                                                        (it.periodKey.isBlank() || it.periodKey == dailyKey)
                                                },
                                                GlobalRankingEngine.computePopularityRankEntries(
                                                    rooms = liveRooms,
                                                    giftTransactions = giftTransactions,
                                                    telemetryByRoom = roomTelemetryByRoom,
                                                    memberByUid = memberMap,
                                                    rules = rankingRulesConfig
                                                ),
                                                roomsMap
                                            )
                                            val richRanks = GlobalRankingEngine.mergeWithServerEntries(
                                                serverRankingEntries.filter {
                                                    it.category == GlobalRankCategory.RICH.id &&
                                                        it.period == "daily" &&
                                                        (it.periodKey.isBlank() || it.periodKey == dailyKey)
                                                },
                                                GlobalRankingEngine.computeRichRankEntries(
                                                    giftTransactions = giftTransactions,
                                                    memberByUid = memberMap
                                                ),
                                                roomsMap
                                            )
                                            listOfNotNull(
                                                roomRanks.firstOrNull { it.hostUid == account.uid },
                                                popRanks.firstOrNull { it.uid == account.uid || it.hostUid == account.uid },
                                                richRanks.firstOrNull { it.uid == account.uid }
                                            )
                                        }
                                        ProfileScreen(
                                            account = account,
                                            wallet = wallet,
                                            follows = follows,
                                            myPosts = mediaPosts.filter { it.authorUid == account.uid },
                                            myRooms = liveRooms.filter { it.hostUid == account.uid },
                                            myGifts = giftTransactions.filter {
                                                it.receiverUid == account.uid || it.senderUid == account.uid
                                            },
                                            onOpenWallet = { navController.navigate(WalletRoute) },
                                            onOpenEvents = { navController.navigate(EventsRoute) },
                                            onOpenSettings = { navController.navigate(SettingsRoute) },
                                            onOpenAdmin = { navController.navigate(AdminRoute) },
                                            onEnterRoom = { room ->
                                                if (viewModel.enterRoom(room.id)) {
                                                    navController.navigate(LiveStageRoute(room.id))
                                                }
                                            },
                                            onOpenMessages = { viewModel.selectTab(HirayaMainTab.CHATS) },
                                            onSignOut = viewModel::signOut,
                                            inventory = userInventory,
                                            rewardHistory = roomTaskRewardHistory,
                                            rankingBadges = userRankingBadges,
                                            rankingStandings = myStandings,
                                            onEquipInventoryItem = viewModel::equipInventoryItem
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .onSizeChanged {
                                            if (!isFeedFullscreen) topChromeHeightPx = it.height
                                        }
                                ) {
                                    if (!isFeedFullscreen) {
                                        HirayaTopBar(
                                            diamonds = wallet.diamondBalance,
                                            unreadNotifications = unreadNotifications,
                                            onOpenSearch = { showSearch = true },
                                            onOpenNotifications = { showNotifications = true },
                                            onOpenWallet = { navController.navigate(WalletRoute) },
                                            isDiscoveryHome = isDiscoveryHome,
                                            isFeaturedMode = isFeaturedDiscoveryMode,
                                            useRail = useRail,
                                            activeDiscoveryTab = discoveryTab,
                                            onSelectDiscoveryTab = viewModel::selectDiscoveryTab,
                                            onOpenEvents = { navController.navigate(EventsRoute) },
                                            activeCategory = discoveryCategory,
                                            onSelectCategory = viewModel::selectDiscoveryCategory
                                        )
                                    }
                                    StatusBanner(
                                        message = statusMessage,
                                        isError = statusIsError,
                                        onDismiss = viewModel::clearBanner,
                                        modifier = Modifier.padding(
                                            start = 12.dp,
                                            end = 12.dp,
                                            top = if (isFeedFullscreen) 58.dp else 4.dp,
                                            bottom = 4.dp
                                        )
                                    )
                                    if (minimizedRoom != null && !isFeedFullscreen) {
                                        MinimizedRoomPipBar(
                                            room = minimizedRoom,
                                            onRestore = {
                                                viewModel.restoreMinimizedRoom()
                                                navController.navigate(LiveStageRoute(minimizedRoom.id))
                                            },
                                            onClose = viewModel::leaveActiveOrMinimizedRoom
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            composable<LiveSetupRoute> { entry ->
                val args = entry.toRoute<LiveSetupRoute>()
                val initialType = LiveRoomType.fromString(args.roomType)
                LiveSetupStudioScreen(
                    account = account,
                    initialRoomType = initialType,
                    isBusy = isStartingLive,
                    events = events,
                    onBack = { navController.popBackStack() },
                    onGoLive = { title, type, maxSeats, access, category, coverUri, setup, initialMedia ->
                        viewModel.createLiveRoom(
                            title = title,
                            roomType = type,
                            maxSeats = maxSeats,
                            accessMode = access,
                            category = category,
                            coverUri = coverUri,
                            setupConfig = setup,
                            initialMedia = initialMedia
                        ) { roomId ->
                            navController.navigate(LiveStageRoute(roomId)) {
                                popUpTo<LiveSetupRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable<LiveStageRoute> { entry ->
                val args = entry.toRoute<LiveStageRoute>()
                LaunchedEffect(args.roomId) {
                    if (activeRoom?.id != args.roomId) {
                        viewModel.enterRoom(args.roomId)
                    }
                }
                val room = activeRoom?.takeIf { it.id == args.roomId }
                    ?: liveRooms.firstOrNull { it.id == args.roomId }
                var hasObservedActiveRoom by remember(args.roomId) { mutableStateOf(false) }
                var timedOutLoading by remember(args.roomId) { mutableStateOf(false) }
                LaunchedEffect(room?.id, room?.isActive) {
                    if (room?.isActive == true) {
                        hasObservedActiveRoom = true
                        timedOutLoading = false
                    }
                }
                LaunchedEffect(args.roomId, room == null) {
                    if (room == null) {
                        delay(3_500L)
                        timedOutLoading = true
                    }
                }
                val roomEnded = (room != null && !room.isActive) ||
                    (hasObservedActiveRoom && room == null) ||
                    (timedOutLoading && room == null)

                LaunchedEffect(args.roomId, roomEnded) {
                    if (roomEnded) {
                        viewModel.handleObservedRoomEnded(args.roomId)
                    }
                }

                if (room == null && !roomEnded) {
                    BackHandler {
                        viewModel.leaveActiveOrMinimizedRoom()
                        navController.popBackStack()
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(HirayaVoid),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = HirayaPink)
                            Text(
                                text = "Connecting to live room...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HirayaTextSecondary
                            )
                        }
                    }
                } else if (roomEnded || room == null) {
                    BackHandler {
                        viewModel.leaveActiveOrMinimizedRoom()
                        navController.popBackStack()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HirayaVoid)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = HirayaSurface,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (room != null) {
                                    HirayaAvatar(
                                        imageUrl = room.hostAvatar,
                                        displayName = room.hostName,
                                        size = 72.dp,
                                        showRing = true
                                    )
                                }
                                Text(
                                    text = "Live Broadcast Ended",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (room != null && room.hostName.isNotBlank()) {
                                        "${room.hostName} has ended this live broadcast."
                                    } else {
                                        "This live broadcast has ended."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HirayaTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                HirayaGradientButton(
                                    text = "Return to Discovery",
                                    onClick = {
                                        viewModel.leaveActiveOrMinimizedRoom()
                                        navController.popBackStack()
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                )
                            }
                        }
                    }
                } else {
                    val isFollowingHost = remember(follows, account.uid, room.hostUid) {
                        follows.any { it.followerUid == account.uid && it.targetUid == room.hostUid }
                    }
                    LiveStageScreen(
                        room = room,
                        account = account,
                        seats = activeRoomSeats,
                        viewers = activeRoomViewers,
                        messages = activeRoomMessages,
                        seatRequests = activeRoomSeatRequests,
                        dailyTask = activeRoomDailyTask,
                        otherLiveRooms = liveRooms,
                        pkBattles = pkBattles,
                        walletBalance = wallet.diamondBalance,
                        isFollowingHost = isFollowingHost,
                        onToggleFollowHost = { viewModel.toggleFollow(room.hostUid) },
                        initialHostMedia = hostInitialMediaByRoom[room.id],
                        liveKitStatus = liveKitStatus,
                        liveKitMessage = liveKitMessage,
                        liveKitTracks = liveKitTracks,
                        activeSpeakerUids = activeSpeakerUids,
                        remoteMutedAudioUids = remoteMutedAudioUids,
                        youtubeResults = youtubeResults,
                        isSearchingYoutube = isSearchingYoutube,
                        youtubeError = youtubeError,
                        onInitLiveKitRenderer = viewModel.liveKitController::initRenderer,
                        onConnectLiveKit = viewModel::connectLiveKitForRoom,
                        onSyncLiveKitControls = viewModel::syncLiveKitControls,
                        onSwitchLiveKitCamera = viewModel::switchLiveKitCamera,
                        onSearchYouTube = viewModel::searchYouTubeVideos,
                        onStartYouTube = viewModel::startRoomYouTubeVideo,
                        onStopYouTube = viewModel::stopRoomYouTubeVideo,
                        onMinimize = {
                            viewModel.minimizeRoom()
                            navController.popBackStack()
                        },
                        onLeave = {
                            viewModel.leaveActiveOrMinimizedRoom()
                            navController.popBackStack()
                        },
                        onEndRoom = { id ->
                            viewModel.endLiveRoom(id)
                            navController.popBackStack()
                        },
                        onJoinSeat = viewModel::joinSeat,
                        onMoveSeat = viewModel::moveSeat,
                        onLeaveSeat = viewModel::leaveSeat,
                        onToggleSeatMedia = viewModel::toggleSeatMedia,
                        onToggleSeatLock = viewModel::toggleSeatLock,
                        onRequestSeat = viewModel::requestSeat,
                        onSendChat = viewModel::sendRoomChat,
                        onSendGift = viewModel::sendVirtualGift,
                        onCreatePkChallenge = viewModel::createPkChallenge,
                        onRespondPk = viewModel::respondToPkBattle,
                        onEndPk = viewModel::endPkBattle,
                        onOpenRecharge = { navController.navigate(WalletRoute) },
                        onRecordWatchMinute = viewModel::recordRoomWatchMinute,
                        members = members,
                        giftTransactions = giftTransactions,
                        events = events,
                        onUpdateSeatCount = viewModel::updateRoomSeatCount,
                        onUpdateSeatJoinMode = viewModel::updateRoomSeatJoinMode,
                        onUpdateRoomSetup = viewModel::updateRoomSetupConfig,
                        onApproveSeatRequest = viewModel::approveSeatRequest,
                        onDeclineSeatRequest = viewModel::declineSeatRequest,
                        onNavigateToRoom = { target ->
                            if (viewModel.enterRoom(target.id)) {
                                navController.navigate(LiveStageRoute(target.id)) {
                                    popUpTo(LiveStageRoute(room.id)) { inclusive = true }
                                }
                            }
                        },
                        taskConfig = roomTaskConfig,
                        taskCycle = activeRoomTaskCycle,
                        historicalCycles = activeRoomHistoricalCycles,
                        taskContributors = activeRoomTaskContributors,
                        userTaskClaims = activeRoomUserClaims,
                        userInventory = userInventory,
                        rewardHistory = roomTaskRewardHistory,
                        milestoneCelebrationLevel = milestoneCelebration,
                        onDismissMilestoneCelebration = viewModel::clearMilestoneCelebration,
                        onClaimContributorMilestone = { cycle, ms ->
                            viewModel.claimContributorMilestoneReward(room, cycle, ms)
                        },
                        onClaimOwnerBonus = { cycle, ms ->
                            viewModel.claimOwnerMilestoneBonus(room, cycle, ms)
                        },
                        onClaimRegularTask = { cycle, task, occ ->
                            viewModel.claimRegularTaskReward(room, cycle, task, occ)
                        },
                        onLoadMoreContributors = viewModel::loadMoreRoomContributors,
                        onSendFreeHeatGift = viewModel::sendFreeHeatGift,
                        rankingRulesConfig = rankingRulesConfig,
                        serverRankingEntries = serverRankingEntries,
                        rankingSnapshots = rankingSnapshots,
                        rankingSyncState = rankingSyncState,
                        roomTelemetryByRoom = roomTelemetryByRoom,
                        onRefreshGlobalRankings = viewModel::refreshGlobalRankings,
                        onRecordHeartInteraction = viewModel::recordRoomHeartInteraction,
                        onInspectMember = { m -> inspectedMember = m }
                    )
                }
            }

            composable<WalletRoute> {
                WalletScreen(
                    account = account,
                    wallet = wallet,
                    diamondPackages = diamondPackages,
                    transactions = walletTransactions,
                    rechargeOrders = rechargeOrders,
                    withdrawalRequests = withdrawalRequests,
                    platformSettings = platformSettings,
                    isServerConfigured = viewModel.container.backendBridge.isConfigured,
                    isBusy = isBusy,
                    onBack = { navController.popBackStack() },
                    onRefreshPackages = viewModel::refreshDiamondPackages,
                    onStartCheckout = viewModel::startPaymongoCheckout,
                    onVerifyOrder = viewModel::verifyPaymongoOrder,
                    onVerifyLatestPending = viewModel::verifyLatestPendingOrder,
                    onSubmitWithdrawal = viewModel::requestWithdrawal
                )
            }

            composable<EventsRoute> {
                EventsMissionsScreen(
                    account = account,
                    events = events,
                    userMissions = userMissions,
                    giftTransactions = giftTransactions,
                    liveRooms = liveRooms,
                    follows = follows,
                    members = members,
                    watchMinutesToday = watchMinutesToday,
                    onBack = { navController.popBackStack() },
                    onClaimMission = viewModel::claimMissionReward,
                    rankingRulesConfig = rankingRulesConfig,
                    serverRankingEntries = serverRankingEntries,
                    rankingSnapshots = rankingSnapshots,
                    rankingSyncState = rankingSyncState,
                    roomTelemetryByRoom = roomTelemetryByRoom,
                    onRefreshGlobalRankings = viewModel::refreshGlobalRankings,
                    onEnterRoom = { room ->
                        if (viewModel.enterRoom(room.id)) {
                            navController.navigate(LiveStageRoute(room.id))
                        }
                    },
                    onInspectMember = { m -> inspectedMember = m }
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    account = account,
                    warnings = userWarnings,
                    appeals = reportAppeals,
                    isBusy = isBusy,
                    onBack = { navController.popBackStack() },
                    onSaveProfile = viewModel::updateOwnProfile,
                    onTogglePushNotifications = viewModel::setPushNotificationsEnabled,
                    onSubmitAppeal = viewModel::submitAppeal,
                    onSignOut = viewModel::signOut
                )
            }

            composable<AdminRoute> {
                AdminDashboardScreen(
                    members = members,
                    liveRooms = liveRooms,
                    reports = reports,
                    moderationQueue = moderationQueue,
                    announcements = announcements,
                    onBack = { navController.popBackStack() },
                    onUpdateMember = viewModel::adminUpdateMember,
                    onEndLiveRoom = viewModel::endLiveRoom,
                    onResolveModeration = viewModel::adminResolveModerationItem,
                    onResolveReport = viewModel::adminUpdateReportStatus,
                    onCreateAnnouncement = viewModel::adminCreateAnnouncement,
                    onDeleteAnnouncement = viewModel::adminDeleteAnnouncement,
                    roomTaskConfig = roomTaskConfig,
                    roomTaskAuditLogs = roomTaskAuditLogs,
                    onSaveRoomTaskConfig = viewModel::adminSaveRoomTaskConfig,
                    onToggleRoomTaskPunishment = viewModel::adminToggleRoomTaskPunishment,
                    onReverseRoomGiftContribution = viewModel::adminReverseRoomGiftContribution,
                    rankingRulesConfig = rankingRulesConfig,
                    activeRankingPeriods = activeRankingPeriods,
                    rankingAuditLogs = rankingAuditLogs
                )
            }
        }

        if (currentBackStackEntry?.destination?.hasRoute<HomeRoute>() != true && !statusMessage.isNullOrBlank()) {
            StatusBanner(
                message = statusMessage,
                isError = statusIsError,
                onDismiss = viewModel::clearBanner,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }

    if (showSearch) {
        SearchOverlayDialog(
            liveRooms = liveRooms,
            members = members,
            onDismiss = { showSearch = false },
            onSelectRoom = { room ->
                if (viewModel.enterRoom(room.id)) {
                    navController.navigate(LiveStageRoute(room.id))
                }
            },
            onSelectMember = { m -> inspectedMember = m }
        )
    }

    if (showNotifications) {
        NotificationCenterSheet(
            notifications = notifications,
            onDismiss = { showNotifications = false },
            onNotificationClick = { n ->
                viewModel.markNotificationRead(n.id)
                showNotifications = false
                when (n.linkSection) {
                    "messages" -> viewModel.handleNotificationIntent("messages", n.linkTargetId)
                    "live" -> {
                        if (n.linkTargetId.isNotBlank()) {
                            if (viewModel.enterRoom(n.linkTargetId)) {
                                navController.navigate(LiveStageRoute(n.linkTargetId))
                            }
                        } else {
                            viewModel.selectTab(HirayaMainTab.LIVE)
                        }
                    }
                    "feed" -> viewModel.selectTab(HirayaMainTab.FEED)
                    "profile" -> viewModel.handleNotificationIntent("profile", n.linkTargetId)
                }
            }
        )
    }

    inspectedMember?.let { m ->
        val isFollowing = follows.any { it.followerUid == account.uid && it.targetUid == m.uid }
        val followerCount = follows.count { it.targetUid == m.uid }
        val memberStandings = remember(
            m.uid,
            liveRooms,
            giftTransactions,
            members,
            roomTelemetryByRoom,
            rankingRulesConfig,
            serverRankingEntries
        ) {
            val memberMap = members.associateBy { it.uid }
            val roomsMap = liveRooms.associateBy { it.id }
            val dailyKey = com.example.core.TimeUtils.computeUtcRankingWindow("daily").periodKey
            val roomRanks = GlobalRankingEngine.mergeWithServerEntries(
                serverRankingEntries.filter {
                    it.category == GlobalRankCategory.ROOM.id &&
                        it.period == "daily" &&
                        (it.periodKey.isBlank() || it.periodKey == dailyKey)
                },
                GlobalRankingEngine.computeRoomRankEntries(
                    rooms = liveRooms,
                    giftTransactions = giftTransactions,
                    telemetryByRoom = roomTelemetryByRoom,
                    memberByUid = memberMap,
                    rules = rankingRulesConfig
                ),
                roomsMap
            )
            val popRanks = GlobalRankingEngine.mergeWithServerEntries(
                serverRankingEntries.filter {
                    it.category == GlobalRankCategory.POPULARITY.id &&
                        it.period == "daily" &&
                        (it.periodKey.isBlank() || it.periodKey == dailyKey)
                },
                GlobalRankingEngine.computePopularityRankEntries(
                    rooms = liveRooms,
                    giftTransactions = giftTransactions,
                    telemetryByRoom = roomTelemetryByRoom,
                    memberByUid = memberMap,
                    rules = rankingRulesConfig
                ),
                roomsMap
            )
            val richRanks = GlobalRankingEngine.mergeWithServerEntries(
                serverRankingEntries.filter {
                    it.category == GlobalRankCategory.RICH.id &&
                        it.period == "daily" &&
                        (it.periodKey.isBlank() || it.periodKey == dailyKey)
                },
                GlobalRankingEngine.computeRichRankEntries(
                    giftTransactions = giftTransactions,
                    memberByUid = memberMap
                ),
                roomsMap
            )
            listOfNotNull(
                roomRanks.firstOrNull { it.hostUid == m.uid },
                popRanks.firstOrNull { it.uid == m.uid || it.hostUid == m.uid },
                richRanks.firstOrNull { it.uid == m.uid }
            )
        }
        MemberProfileBottomSheet(
            member = m,
            isSelf = m.uid == account.uid,
            isFollowing = isFollowing,
            followerCount = followerCount,
            rankingStandings = memberStandings,
            onDismiss = { inspectedMember = null },
            onToggleFollow = { viewModel.toggleFollow(m.uid) },
            onMessage = {
                inspectedMember = null
                if (isImmersiveLiveRoute) {
                    viewModel.minimizeRoom()
                    navController.popBackStack()
                }
                viewModel.openConversationWithMember(m)
            },
            onReport = {
                inspectedMember = null
                reportTarget = Triple(m.uid, m.displayName, "member" to m.uid)
            }
        )
    }

    giftTarget?.let { (uid, name) ->
        GiftPickerSheet(
            recipientName = name,
            walletBalance = wallet.diamondBalance,
            onDismiss = { giftTarget = null },
            onSendGift = { gift, qty ->
                giftTarget = null
                viewModel.sendVirtualGift(uid, gift, qty)
            },
            onOpenRecharge = {
                giftTarget = null
                navController.navigate(WalletRoute)
            }
        )
    }

    reportTarget?.let { (uid, label, typePair) ->
        ReportDialog(
            targetLabel = label,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                reportTarget = null
                viewModel.submitReport(uid, label, typePair.first, typePair.second, reason)
            }
        )
    }

    mysteryPackReveal?.let { reveal ->
        MysteryPackRevealDialog(
            reveal = reveal,
            onDismiss = viewModel::clearMysteryPackReveal
        )
    }
    }
}
