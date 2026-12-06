package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.DevicePerformance
import com.example.core.LiveKitStatus
import com.example.core.LiveRoomStageCoordinator
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.LocalRealtimeConnectionSnapshot
import com.example.core.NetworkLoadingPolicy
import com.example.core.PermissionUtils
import com.example.core.RealtimeConnectionManager
import com.example.core.StartupDiagnostics
import com.example.core.StartupStage
import com.example.core.rememberDebouncedBlurredLoading
import com.example.data.domain.GlobalRankingEngine
import com.example.data.model.DiscoveryTab
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import com.example.data.repository.AccountStreamState
import androidx.compose.ui.graphics.Color
import com.example.ui.components.ConnectionLostStateView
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
import com.example.ui.components.NetworkBlurredLoadingOverlay
import com.example.ui.components.NetworkGraceStatusBanner
import com.example.ui.components.NotificationCenterSheet
import com.example.ui.components.PendingGiftReconciliationBar
import com.example.ui.components.ReportDialog
import com.example.ui.components.SearchOverlayDialog
import com.example.ui.components.StartupDiagnosticsDialog
import com.example.ui.components.StatusBanner
import com.example.ui.navigation.HirayaNavigationTransitions
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CompleteProfileScreen
import com.example.ui.screens.DiscoveryHomeScreen
import com.example.ui.screens.EmailVerificationPendingScreen
import com.example.ui.screens.EventsMissionsScreen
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class LiveSetupRoute(val roomType: String = "standard_live")

@Serializable
data class LiveStageRoute(
    val roomId: String,
    val isFreshBroadcast: Boolean = false
)

@Serializable
object WalletRoute

@Serializable
object EventsRoute

@Serializable
object SettingsRoute

@Serializable
object AdminRoute

private sealed interface AccountShellTarget {
    data object Loading : AccountShellTarget
    data object Unauthenticated : AccountShellTarget
    data class NeedsEmailVerification(val uid: String) : AccountShellTarget
    data class NeedsProfile(val uid: String) : AccountShellTarget
    data class Error(val message: String) : AccountShellTarget
    data class Ready(val uid: String) : AccountShellTarget
}

@Composable
fun HirayaAppRoot(
    viewModel: MainViewModel,
    introFinished: Boolean = true
) {
    val context = LocalContext.current
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val isSigningIn by viewModel.isSigningIn.collectAsStateWithLifecycle()
    val isSigningUp by viewModel.isSigningUp.collectAsStateWithLifecycle()
    val isResettingPassword by viewModel.isResettingPassword.collectAsStateWithLifecycle()
    val isCheckingVerification by viewModel.isCheckingVerification.collectAsStateWithLifecycle()
    val resendCooldownSeconds by viewModel.resendCooldownSeconds.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val statusIsError by viewModel.statusIsError.collectAsStateWithLifecycle()

    var cachedReadyAccount by remember { mutableStateOf<UserAccount?>(null) }
    var cachedNeedsProfileUser by remember { mutableStateOf<com.google.firebase.auth.FirebaseUser?>(null) }
    var cachedNeedsVerifyUser by remember { mutableStateOf<com.google.firebase.auth.FirebaseUser?>(null) }
    SideEffect {
        when (val s = accountState) {
            is AccountStreamState.Ready -> {
                cachedReadyAccount = s.account
                cachedNeedsVerifyUser = null
            }
            is AccountStreamState.NeedsEmailVerification -> cachedNeedsVerifyUser = s.firebaseUser
            is AccountStreamState.NeedsProfile -> {
                cachedNeedsProfileUser = s.firebaseUser
                cachedNeedsVerifyUser = null
            }
            AccountStreamState.Unauthenticated -> {
                cachedReadyAccount = null
                cachedNeedsProfileUser = null
                cachedNeedsVerifyUser = null
            }
            else -> Unit
        }
    }

    val shellTarget = when (val s = accountState) {
        AccountStreamState.Loading -> AccountShellTarget.Loading
        AccountStreamState.Unauthenticated -> AccountShellTarget.Unauthenticated
        is AccountStreamState.NeedsEmailVerification ->
            AccountShellTarget.NeedsEmailVerification(s.firebaseUser.uid)
        is AccountStreamState.NeedsProfile -> AccountShellTarget.NeedsProfile(s.firebaseUser.uid)
        is AccountStreamState.Error -> AccountShellTarget.Error(s.message)
        is AccountStreamState.Ready -> AccountShellTarget.Ready(s.account.uid)
    }

    LaunchedEffect(Unit) {
        StartupDiagnostics.recordStageCompleted(StartupStage.NAVIGATION_ROOT_RENDERED, context = context)
    }

    LaunchedEffect(shellTarget) {
        if (shellTarget == AccountShellTarget.Loading) {
            delay(8_000L)
            StartupDiagnostics.recordNavigationFailure(
                stage = "HirayaAppRoot.LoadingStall",
                detail = "Account stream remained in Loading state > 8000ms",
                context = context
            )
        }
    }

    val hasGoogleClientId = remember(context) {
        runCatching { context.getString(R.string.default_web_client_id).isNotBlank() }
            .getOrDefault(false)
    }

    Crossfade(
        targetState = shellTarget,
        animationSpec = tween(durationMillis = 120),
        label = "hiraya_account_crossfade"
    ) { target ->
        when (target) {
            AccountShellTarget.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = HirayaChampagneGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            AccountShellTarget.Unauthenticated -> {
                LaunchedEffect(Unit) {
                    StartupDiagnostics.recordStageCompleted(StartupStage.AUTH_SCREEN_READY, context = context)
                }
                AuthScreen(
                    isSigningIn = isSigningIn,
                    isSigningUp = isSigningUp,
                    isResettingPassword = isResettingPassword,
                    statusMessage = statusMessage,
                    statusIsError = statusIsError,
                    onDismissBanner = viewModel::clearBanner,
                    onEmailSignIn = viewModel::signInWithEmail,
                    onEmailSignUp = viewModel::signUpWithEmail,
                    onSendPasswordReset = viewModel::sendPasswordReset,
                    showGoogleSignIn = hasGoogleClientId,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onAttemptSilentSignIn = { viewModel.attemptSilentSignIn(context) },
                    attemptSilentSignInOnEnter = introFinished,
                    onDebugGuestSignIn = viewModel::enterDebugGuestMode
                )
            }

            is AccountShellTarget.NeedsEmailVerification -> {
                val fbUser = (accountState as? AccountStreamState.NeedsEmailVerification)
                    ?.firebaseUser
                    ?.takeIf { it.uid == target.uid }
                    ?: cachedNeedsVerifyUser?.takeIf { it.uid == target.uid }
                EmailVerificationPendingScreen(
                    email = fbUser?.email.orEmpty(),
                    isChecking = isCheckingVerification,
                    resendCooldownSeconds = resendCooldownSeconds,
                    statusMessage = statusMessage,
                    statusIsError = statusIsError,
                    onDismissBanner = viewModel::clearBanner,
                    onCheckVerified = viewModel::checkEmailVerificationAndContinue,
                    onResendEmail = viewModel::resendVerificationEmail,
                    onSignOut = viewModel::signOut
                )
            }

            is AccountShellTarget.NeedsProfile -> {
                val fbUser = (accountState as? AccountStreamState.NeedsProfile)
                    ?.firebaseUser
                    ?.takeIf { it.uid == target.uid }
                    ?: cachedNeedsProfileUser?.takeIf { it.uid == target.uid }
                if (fbUser != null) {
                    val draft = remember(fbUser.uid) { viewModel.readPendingSignupDraft(fbUser.uid) }
                    CompleteProfileScreen(
                        firebaseUser = fbUser,
                        isBusy = isBusy,
                        statusMessage = statusMessage,
                        statusIsError = statusIsError,
                        onDismissBanner = viewModel::clearBanner,
                        onSubmitProfile = viewModel::completeProfile,
                        onSignOut = viewModel::signOut,
                        pendingDraft = draft
                    )
                } else {
                    LaunchedEffect(target.uid) {
                        StartupDiagnostics.recordNavigationFailure(
                            stage = "HirayaAppRoot.NeedsProfile",
                            detail = "Missing FirebaseUser for uid=${target.uid}",
                            context = context
                        )
                    }
                }
            }

            is AccountShellTarget.Error -> {
                var showDiagnosticsDialog by remember { mutableStateOf(false) }
                LaunchedEffect(target.message) {
                    StartupDiagnostics.recordNavigationFailure(
                        stage = "HirayaAppRoot.AccountError",
                        detail = target.message,
                        context = context
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Text("Account Sync Error", style = MaterialTheme.typography.titleLarge.copy(color = HirayaChampagneGold))
                        Text(
                            text = target.message,
                            style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        HirayaGradientButton(
                            text = "Sign Out & Retry",
                            onClick = viewModel::signOut,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showDiagnosticsDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("error_export_diagnostics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = HirayaChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.startup_diagnostics_open_button))
                        }
                    }
                    if (showDiagnosticsDialog) {
                        StartupDiagnosticsDialog(onDismiss = { showDiagnosticsDialog = false })
                    }
                }
            }

            is AccountShellTarget.Ready -> {
                val resolvedAccount = (accountState as? AccountStreamState.Ready)
                    ?.account
                    ?.takeIf { it.uid == target.uid }
                    ?: cachedReadyAccount?.takeIf { it.uid == target.uid }
                if (resolvedAccount != null) {
                    LaunchedEffect(resolvedAccount.uid) {
                        StartupDiagnostics.recordStageCompleted(
                            StartupStage.MAIN_SHELL_READY,
                            detail = "uid=${resolvedAccount.uid}",
                            context = context
                        )
                    }
                    key(target.uid) {
                        AuthenticatedAppShell(
                            account = resolvedAccount,
                            viewModel = viewModel
                        )
                    }
                } else {
                    LaunchedEffect(target.uid) {
                        StartupDiagnostics.recordNavigationFailure(
                            stage = "HirayaAppRoot.Ready",
                            detail = "Missing UserAccount for uid=${target.uid}",
                            context = context
                        )
                    }
                }
            }
        }
    }
}

private class NavGuardEntry(
    val guard: com.example.ui.navigation.RapidNavigationGuard = com.example.ui.navigation.RapidNavigationGuard(),
    var isNavigatingViaGuard: Boolean = false
)

private val navGuards = java.util.WeakHashMap<NavHostController, NavGuardEntry>()

internal fun NavHostController.safeNavigate(
    route: Any,
    sourceTag: String,
    builder: NavOptionsBuilder.() -> Unit = {}
) {
    val entry = navGuards.getOrPut(this) {
        val created = NavGuardEntry()
        addOnDestinationChangedListener { _, _, _ ->
            if (!created.isNavigatingViaGuard) {
                created.guard.reset()
            }
        }
        created
    }
    if (!entry.guard.shouldAllow(route, android.os.SystemClock.elapsedRealtime())) {
        return
    }
    entry.isNavigatingViaGuard = true
    try {
        navigate(route, builder)
    } catch (err: Throwable) {
        entry.guard.reset()
        StartupDiagnostics.recordNavigationFailure(
            stage = "navController.navigate($sourceTag)",
            detail = "Failed navigating to ${route::class.simpleName}",
            throwable = err
        )
    } finally {
        entry.isNavigatingViaGuard = false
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
        com.example.ui.components.FullscreenInsetsPolicy.shouldKeepImmersiveRoute(
            isLiveSetup = dest?.hasRoute<LiveSetupRoute>() == true,
            isLiveStage = dest?.hasRoute<LiveStageRoute>() == true,
            isHome = dest?.hasRoute<HomeRoute>() == true,
            isFeedTab = activeTab == HirayaMainTab.FEED
        )
    }
    ImmersiveFullscreenController(enabled = isImmersiveLiveRoute)
    val liveRooms by viewModel.liveRooms.collectAsStateWithLifecycle()
    val hasLoadedLiveRooms by viewModel.hasLoadedLiveRooms.collectAsStateWithLifecycle()
    val isLocalGuestSession = viewModel.isGuestPreviewSession
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val isOfflineContentHidden = !isLocalGuestSession && networkState.isContentHiddenForOffline
    val canExecuteOnline = isLocalGuestSession || networkState.canExecuteOnlineAction
    val pendingGiftTransactions by viewModel.pendingUnknownGiftTransactions.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val follows by viewModel.follows.collectAsStateWithLifecycle()

    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val minimizedRoomId by viewModel.minimizedRoomId.collectAsStateWithLifecycle()
    val mysteryPackReveal by viewModel.mysteryPackReveal.collectAsStateWithLifecycle()

    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val statusIsError by viewModel.statusIsError.collectAsStateWithLifecycle()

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
            navController.safeNavigate(LiveStageRoute(roomId), "pendingRoomNavigation") {
                launchSingleTop = true
            }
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
    LaunchedEffect(minimizedRoomId, liveRooms, isOfflineContentHidden) {
        if (isOfflineContentHidden) return@LaunchedEffect
        val minId = minimizedRoomId
        if (!minId.isNullOrBlank() && liveRooms.none { it.id == minId && it.isActive }) {
            delay(500L)
            if (!isOfflineContentHidden && liveRooms.none { it.id == minId && it.isActive }) {
                val serverCheck = viewModel.refreshRoomFromServer(minId)
                val serverRoom = serverCheck.getOrNull()
                if (serverCheck.isSuccess && (serverRoom == null || !serverRoom.isActive)) {
                    viewModel.handleObservedRoomEnded(minId)
                }
            }
        }
    }

    val deviceTier = remember(context) { DevicePerformance.tier(context) }
    val pushDurationMs = remember(deviceTier) { HirayaNavigationTransitions.pushDurationMs(deviceTier) }
    val tabDurationMs = remember(deviceTier) { HirayaNavigationTransitions.tabDurationMs(deviceTier) }

    // Preserve exact vertical scroll position when switching between top-level tabs or returning from sub-screens
    val popularListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val partyListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val feedPostListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val chatsHubListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val profileListState = androidx.compose.foundation.lazy.rememberLazyListState()

    val connectionSnapshot by viewModel.connectionSnapshot.collectAsStateWithLifecycle()

    CompositionLocalProvider(
        LocalImmersiveFullscreen provides isImmersiveLiveRoute,
        LocalNetworkAppState provides networkState,
        LocalRealtimeConnectionSnapshot provides connectionSnapshot,
        LocalIsGuestPreviewSession provides isLocalGuestSession
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            enterTransition = { HirayaNavigationTransitions.pushEnter(pushDurationMs) },
            exitTransition = { HirayaNavigationTransitions.pushExit(pushDurationMs) },
            popEnterTransition = { HirayaNavigationTransitions.popEnter(pushDurationMs) },
            popExitTransition = { HirayaNavigationTransitions.popExit(pushDurationMs) }
        ) {
            composable<HomeRoute> {
                val discoveryTab by viewModel.discoveryTab.collectAsStateWithLifecycle()
                val discoveryCategory by viewModel.discoveryCategory.collectAsStateWithLifecycle()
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
                            containerColor = if (isDiscoveryHome && !isFeaturedDiscoveryMode) Color(0xFF141216) else Color.Black,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                                    .consumeWindowInsets(innerPadding)
                            ) {
                                AnimatedContent(
                                    targetState = activeTab,
                                    transitionSpec = {
                                        HirayaNavigationTransitions.tabContentTransform(
                                            scope = this,
                                            indexOf = { it.ordinal },
                                            durationMs = tabDurationMs
                                        )
                                    },
                                    label = "hiraya_home_tab_slide",
                                    modifier = Modifier.fillMaxSize()
                                ) { currentTab ->
                                when (currentTab) {
                                    HirayaMainTab.LIVE -> {
                                        val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
                                        val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
                                        val detectedCountryLabel by viewModel.detectedCountryLabel.collectAsStateWithLifecycle()
                                        val isDetectingLocation by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
                                        val locationErrorKind by viewModel.locationErrorKind.collectAsStateWithLifecycle()
                                        val discoveryRecommendations by viewModel.discoveryRecommendations.collectAsStateWithLifecycle()
                                        DiscoveryHomeScreen(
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
                                                    navController.safeNavigate(LiveStageRoute(room.id), "discoveryEnterRoom") {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            },
                                            onOpenLiveSetup = {
                                                if (canExecuteOnline) {
                                                    navController.safeNavigate(LiveSetupRoute(), "discoveryLiveSetup") {
                                                        launchSingleTop = true
                                                    }
                                                } else {
                                                    viewModel.notifyBlockedOfflineAction()
                                                }
                                            },
                                            onOpenEvents = {
                                                if (canExecuteOnline) {
                                                    navController.safeNavigate(EventsRoute, "discoveryEvents")
                                                } else {
                                                    viewModel.notifyBlockedOfflineAction()
                                                }
                                            },
                                            showInlineTabs = useRail,
                                            nonFeaturedTopPadding = topChromeHeightDp,
                                            discoveryRecommendations = discoveryRecommendations,
                                            isLoadingRooms = !hasLoadedLiveRooms,
                                            isLocalGuestSession = isLocalGuestSession,
                                            onRefreshNetwork = { viewModel.refreshNetworkContent() },
                                            onBlockedOfflineAction = { viewModel.notifyBlockedOfflineAction() },
                                            popularListState = popularListState
                                        )
                                    }

                                    HirayaMainTab.PARTY -> {
                                        val discoveryRecommendations by viewModel.discoveryRecommendations.collectAsStateWithLifecycle()
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(top = topChromeHeightDp)
                                        ) {
                                            PartyRoomsScreen(
                                                liveRooms = liveRooms,
                                                discoveryRecommendations = discoveryRecommendations,
                                                onEnterRoom = { room ->
                                                    if (viewModel.enterRoom(room.id)) {
                                                        navController.safeNavigate(LiveStageRoute(room.id), "partyEnterRoom") {
                                                            launchSingleTop = true
                                                        }
                                                    }
                                                },
                                                onStartPartyRoom = { t ->
                                                    if (canExecuteOnline) {
                                                        navController.safeNavigate(LiveSetupRoute(t.value), "partyStartRoom") {
                                                            launchSingleTop = true
                                                        }
                                                    } else {
                                                        viewModel.notifyBlockedOfflineAction()
                                                    }
                                                },
                                                isLoadingRooms = !hasLoadedLiveRooms,
                                                isLocalGuestSession = isLocalGuestSession,
                                                onRefreshNetwork = { viewModel.refreshNetworkContent() },
                                                onBlockedOfflineAction = { viewModel.notifyBlockedOfflineAction() },
                                                listState = partyListState
                                            )
                                        }
                                    }

                                    HirayaMainTab.FEED -> {
                                        val mediaPosts by viewModel.mediaPosts.collectAsStateWithLifecycle()
                                        val hasLoadedMediaPosts by viewModel.hasLoadedMediaPosts.collectAsStateWithLifecycle()
                                        val announcements by viewModel.announcements.collectAsStateWithLifecycle()
                                        val selectedPostForComments by viewModel.selectedPostForComments.collectAsStateWithLifecycle()
                                        val postComments by viewModel.postComments.collectAsStateWithLifecycle()
                                        val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
                                        MediaFeedScreen(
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
                                                if (canExecuteOnline) {
                                                    reportTarget = Triple(
                                                        post.authorUid,
                                                        post.authorDisplayName,
                                                        "post" to post.id
                                                    )
                                                } else {
                                                    viewModel.notifyBlockedOfflineAction()
                                                }
                                            },
                                            onLeaveMedia = { viewModel.selectTab(HirayaMainTab.LIVE) },
                                            isLoadingPosts = !hasLoadedMediaPosts,
                                            isLocalGuestSession = isLocalGuestSession,
                                            onRefreshNetwork = { viewModel.refreshNetworkContent() },
                                            postListState = feedPostListState
                                        )
                                    }

                                    HirayaMainTab.CHATS -> {
                                        val groupMessages by viewModel.groupMessages.collectAsStateWithLifecycle()
                                        val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
                                        val directMessages by viewModel.directMessages.collectAsStateWithLifecycle()
                                        val isSendingChat by viewModel.isSendingChat.collectAsStateWithLifecycle()
                                        val outgoingMessages by viewModel.outgoingMessageRecords.collectAsStateWithLifecycle()
                                        Box(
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
                                                onSendDirectMessage = viewModel::sendDirectMessage,
                                                isLocalGuestSession = isLocalGuestSession,
                                                onRefreshNetwork = { viewModel.refreshNetworkContent() },
                                                outgoingMessages = outgoingMessages,
                                                onRetryGroupMessage = viewModel::retryOutgoingGroupMessage,
                                                onRetryDirectMessage = viewModel::retryOutgoingDirectMessage,
                                                onDismissOutgoingMessage = viewModel::dismissOutgoingMessage,
                                                hubListState = chatsHubListState
                                            )
                                        }
                                    }

                                    HirayaMainTab.ME -> {
                                        val mediaPosts by viewModel.mediaPosts.collectAsStateWithLifecycle()
                                        val giftTransactions by viewModel.giftTransactions.collectAsStateWithLifecycle()
                                        val userInventory by viewModel.userInventory.collectAsStateWithLifecycle()
                                        val roomTaskRewardHistory by viewModel.roomTaskRewardHistory.collectAsStateWithLifecycle()
                                        val userRankingBadges by viewModel.userRankingBadges.collectAsStateWithLifecycle()
                                        val rankingRulesConfig by viewModel.rankingRulesConfig.collectAsStateWithLifecycle()
                                        val serverRankingEntries by viewModel.serverRankingEntries.collectAsStateWithLifecycle()
                                        val roomTelemetryByRoom by viewModel.roomTelemetryByRoom.collectAsStateWithLifecycle()
                                        Box(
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
                                            val myPosts = remember(mediaPosts, account.uid) {
                                                mediaPosts.filter { it.authorUid == account.uid }
                                            }
                                            val myRooms = remember(liveRooms, account.uid) {
                                                liveRooms.filter { it.hostUid == account.uid }
                                            }
                                            val myGifts = remember(giftTransactions, account.uid) {
                                                giftTransactions.filter {
                                                    it.receiverUid == account.uid || it.senderUid == account.uid
                                                }
                                            }
                                            ProfileScreen(
                                                account = account,
                                                wallet = wallet,
                                                follows = follows,
                                                myPosts = myPosts,
                                                myRooms = myRooms,
                                                myGifts = myGifts,
                                                onOpenWallet = { navController.safeNavigate(WalletRoute, "profileWallet") },
                                                 onOpenEvents = {
                                                     if (canExecuteOnline) {
                                                         navController.safeNavigate(EventsRoute, "profileEvents")
                                                     } else {
                                                         viewModel.notifyBlockedOfflineAction()
                                                     }
                                                 },
                                                onOpenSettings = { navController.safeNavigate(SettingsRoute, "profileSettings") },
                                                onOpenAdmin = { navController.safeNavigate(AdminRoute, "profileAdmin") },
                                                onEnterRoom = { room ->
                                                    if (viewModel.enterRoom(room.id)) {
                                                        navController.safeNavigate(LiveStageRoute(room.id), "profileEnterRoom") {
                                                            launchSingleTop = true
                                                        }
                                                    }
                                                },
                                                onOpenMessages = { viewModel.selectTab(HirayaMainTab.CHATS) },
                                                onSignOut = viewModel::signOut,
                                                inventory = userInventory,
                                                rewardHistory = roomTaskRewardHistory,
                                                rankingBadges = userRankingBadges,
                                                rankingStandings = myStandings,
                                                onEquipInventoryItem = viewModel::equipInventoryItem,
                                                isLocalGuestSession = isLocalGuestSession,
                                                onRefreshNetwork = { viewModel.refreshNetworkContent() },
                                                listState = profileListState
                                            )
                                        }
                                    }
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
                                            onOpenWallet = { navController.safeNavigate(WalletRoute, "topBarWallet") },
                                            isDiscoveryHome = isDiscoveryHome,
                                            isFeaturedMode = isFeaturedDiscoveryMode,
                                            useRail = useRail,
                                            activeDiscoveryTab = discoveryTab,
                                            onSelectDiscoveryTab = viewModel::selectDiscoveryTab,
                                            onOpenEvents = {
                                                if (canExecuteOnline) {
                                                    navController.safeNavigate(EventsRoute, "topBarEvents")
                                                } else {
                                                    viewModel.notifyBlockedOfflineAction()
                                                }
                                            },
                                            activeCategory = discoveryCategory,
                                            onSelectCategory = viewModel::selectDiscoveryCategory
                                        )
                                    }
                                    if (!isLocalGuestSession && !isOfflineContentHidden) {
                                        NetworkGraceStatusBanner(
                                            networkState = networkState,
                                            onRefreshStaleStates = viewModel::refreshStaleConnectionStates,
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .padding(
                                                    top = if (isFeedFullscreen) 50.dp else 4.dp,
                                                    bottom = 2.dp
                                                )
                                        )
                                    }
                                    pendingGiftTransactions.firstOrNull()?.let { pendingTx ->
                                        if (!isLocalGuestSession) {
                                            PendingGiftReconciliationBar(
                                                record = pendingTx,
                                                canCheckNow = canExecuteOnline,
                                                onCheckStatus = viewModel::reconcilePendingGiftTransaction,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                            )
                                        }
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
                                    if (minimizedRoom != null && !isFeedFullscreen && !isOfflineContentHidden) {
                                        MinimizedRoomPipBar(
                                            room = minimizedRoom,
                                            onRestore = {
                                                viewModel.restoreMinimizedRoom()
                                                navController.safeNavigate(LiveStageRoute(minimizedRoom.id), "restoreMinimizedRoom") {
                                                    launchSingleTop = true
                                                }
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

            composable<LiveSetupRoute>(
                exitTransition = {
                    val toLiveStage = targetState.destination.hasRoute<LiveStageRoute>()
                    if (toLiveStage) {
                        HirayaNavigationTransitions.setupToLiveStageExit()
                    } else {
                        HirayaNavigationTransitions.pushExit(pushDurationMs)
                    }
                }
            ) { entry ->
                val args = entry.toRoute<LiveSetupRoute>()
                val initialType = LiveRoomType.fromString(args.roomType)
                val isStartingLive by viewModel.isStartingLive.collectAsStateWithLifecycle()
                val events by viewModel.events.collectAsStateWithLifecycle()
                LaunchedEffect(Unit) {
                    viewModel.prewarmLiveStage()
                }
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
                            navController.safeNavigate(
                                LiveStageRoute(roomId = roomId, isFreshBroadcast = true),
                                "goLiveCreated"
                            ) {
                                popUpTo<LiveSetupRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable<LiveStageRoute>(
                enterTransition = {
                    val isRoomToRoom = initialState.destination.hasRoute<LiveStageRoute>() &&
                        targetState.destination.hasRoute<LiveStageRoute>()
                    val isFromSetup = initialState.destination.hasRoute<LiveSetupRoute>()
                    HirayaNavigationTransitions.liveStageEnter(
                        isLiveStageToLiveStage = isRoomToRoom,
                        durationMs = pushDurationMs,
                        isFromSetup = isFromSetup
                    )
                },
                exitTransition = {
                    val isRoomToRoom = initialState.destination.hasRoute<LiveStageRoute>() &&
                        targetState.destination.hasRoute<LiveStageRoute>()
                    HirayaNavigationTransitions.liveStageExit(isRoomToRoom, pushDurationMs)
                },
                popEnterTransition = {
                    val isRoomToRoom = initialState.destination.hasRoute<LiveStageRoute>() &&
                        targetState.destination.hasRoute<LiveStageRoute>()
                    HirayaNavigationTransitions.liveStagePopEnter(isRoomToRoom, pushDurationMs)
                },
                popExitTransition = {
                    val isRoomToRoom = initialState.destination.hasRoute<LiveStageRoute>() &&
                        targetState.destination.hasRoute<LiveStageRoute>()
                    HirayaNavigationTransitions.liveStagePopExit(isRoomToRoom, pushDurationMs)
                }
            ) { entry ->
                val args = entry.toRoute<LiveStageRoute>()
                val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
                var retryNonce by remember(args.roomId) { mutableIntStateOf(0) }
                val room = activeRoom?.takeIf { it.id == args.roomId }
                    ?: liveRooms.firstOrNull { it.id == args.roomId }
                var lastKnownRoom by remember(args.roomId) { mutableStateOf<LiveRoom?>(null) }
                if (room != null && room.id == args.roomId) {
                    lastKnownRoom = room
                }
                val effectiveRoom = room ?: lastKnownRoom.takeIf { isOfflineContentHidden }
                var hasObservedActiveRoom by remember(args.roomId, retryNonce) { mutableStateOf(false) }
                var timedOutLoading by remember(args.roomId, retryNonce) { mutableStateOf(false) }
                var confirmedEnded by remember(args.roomId, retryNonce) { mutableStateOf(false) }

                LaunchedEffect(args.roomId, retryNonce, networkState.reloadGeneration, isOfflineContentHidden) {
                    if (viewModel.activeRoomId.value != args.roomId) {
                        val entered = viewModel.enterRoom(args.roomId)
                        if (!entered) {
                            navController.popBackStack()
                            return@LaunchedEffect
                        }
                    }
                    if (isOfflineContentHidden) return@LaunchedEffect
                    // Host just created & confirmed this room moments ago; avoid an immediate
                    // redundant server round-trip during initial Go Live transition.
                    if (args.isFreshBroadcast && retryNonce == 0 && room != null && room.isActive) {
                        return@LaunchedEffect
                    }
                    val initialRes = viewModel.refreshRoomFromServer(args.roomId)
                    val initialRoom = initialRes.getOrNull()
                    if (initialRes.isSuccess && (initialRoom == null || !initialRoom.isActive)) {
                        confirmedEnded = true
                    }
                }

                LaunchedEffect(room?.id, room?.isActive) {
                    if (room?.isActive == true) {
                        hasObservedActiveRoom = true
                        timedOutLoading = false
                        confirmedEnded = false
                    } else if (room != null && !room.isActive) {
                        confirmedEnded = true
                    }
                }

                LaunchedEffect(args.roomId, room == null, hasObservedActiveRoom, retryNonce, isOfflineContentHidden, networkState.reloadGeneration) {
                    if (isOfflineContentHidden) {
                        timedOutLoading = false
                        return@LaunchedEffect
                    }
                    if (room == null) {
                        // Response-driven verification with single-flight fetch deduplication and
                        // capped exponential backoff only on transient failure (no stacked blind delays).
                        val maxAttempts = if (hasObservedActiveRoom) 2 else 3
                        var resolved = false
                        for (attempt in 0 until maxAttempts) {
                            if (attempt > 0) {
                                delay(
                                    RealtimeConnectionManager.computeBackoffDelayMs(
                                        attempt = attempt - 1,
                                        baseMs = 750L,
                                        maxMs = 3_000L
                                    )
                                )
                            }
                            val check = viewModel.refreshRoomFromServer(args.roomId)
                            if (check.isSuccess) {
                                val serverRoom = check.getOrNull()
                                if (serverRoom == null || !serverRoom.isActive) {
                                    confirmedEnded = true
                                }
                                resolved = true
                                break
                            }
                        }
                        if (!resolved) {
                            timedOutLoading = true
                        }
                    }
                }
                val roomEnded = !isOfflineContentHidden && (
                    confirmedEnded ||
                        (room != null && !room.isActive) ||
                        (timedOutLoading && room == null)
                    )

                LaunchedEffect(args.roomId, confirmedEnded, room?.isActive, isOfflineContentHidden) {
                    if (!isOfflineContentHidden && (confirmedEnded || (room != null && !room.isActive))) {
                        viewModel.handleObservedRoomEnded(args.roomId)
                    }
                }

                if (effectiveRoom == null && !roomEnded) {
                    val roomLookupSignal = networkState.signalInfo
                    val showLookupBlurredLoading = rememberDebouncedBlurredLoading(
                        isPendingNetworkWork = !isOfflineContentHidden,
                        hasLocalContentReady = false,
                        signalInfo = roomLookupSignal,
                        isLocalOrOfflinePreview = false,
                        key = "room_lookup_${args.roomId}_$retryNonce"
                    )
                    BackHandler {
                        viewModel.leaveActiveOrMinimizedRoom()
                        navController.popBackStack()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF7D5EC6),
                                        Color(0xFF5A5CB2),
                                        Color(0xFF3E4B8E),
                                        Color(0xFF28305E)
                                    )
                                )
                            )
                    ) {
                        if (isOfflineContentHidden) {
                            ConnectionLostStateView(
                                networkState = networkState,
                                onRefresh = { viewModel.refreshNetworkContent(args.roomId) },
                                secondaryActionLabel = "Leave Room",
                                onSecondaryAction = {
                                    viewModel.leaveActiveOrMinimizedRoom()
                                    navController.popBackStack()
                                },
                                containerTestTag = "live_offline_state_view",
                                refreshButtonTestTag = "live_offline_refresh_button"
                            )
                        } else {
                            NetworkBlurredLoadingOverlay(
                                visible = showLookupBlurredLoading,
                                label = if (roomLookupSignal.isUnstable) {
                                    NetworkLoadingPolicy.loadingStatusLabel(roomLookupSignal)
                                } else {
                                    "Joining live room..."
                                },
                                scrimColors = listOf(
                                    Color(0xB37D5EC6),
                                    Color(0xC84E4E9B),
                                    Color(0xDC262D5A)
                                ),
                                testTag = "live_room_lookup_loading_overlay"
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 8.dp, end = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.34f),
                                shape = CircleShape,
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable {
                                        viewModel.leaveActiveOrMinimizedRoom()
                                        navController.popBackStack()
                                    }
                                    .testTag("live_loading_close_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close live room",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (roomEnded || effectiveRoom == null) {
                    val isConnectionTimeout = room == null && !confirmedEnded
                    BackHandler {
                        viewModel.leaveActiveOrMinimizedRoom()
                        navController.popBackStack()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color(0xFF111114),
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
                                    text = if (isConnectionTimeout) "Connection Timed Out" else "Live Broadcast Ended",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = when {
                                        room != null && room.hostName.isNotBlank() ->
                                            "${room.hostName} has ended this live broadcast."
                                        isConnectionTimeout ->
                                            "Could not load the live room right now. Check your connection and retry."
                                        else ->
                                            "This live broadcast has ended."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HirayaTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                if (isConnectionTimeout) {
                                    HirayaGradientButton(
                                        text = "Retry Connection",
                                        onClick = {
                                            timedOutLoading = false
                                            confirmedEnded = false
                                            retryNonce++
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                    )
                                    TextButton(
                                        onClick = {
                                            viewModel.leaveActiveOrMinimizedRoom()
                                            navController.popBackStack()
                                        }
                                    ) {
                                        Text("Return to Discovery", color = HirayaTextSecondary)
                                    }
                                } else {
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
                    }
                } else {
                    val activeRoomSeats by viewModel.activeRoomSeats.collectAsStateWithLifecycle()
                    val activeRoomViewers by viewModel.activeRoomViewers.collectAsStateWithLifecycle()
                    val activeRoomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
                    val activeRoomSeatRequests by viewModel.activeRoomSeatRequests.collectAsStateWithLifecycle()
                    val activeRoomSeatReactions by viewModel.activeRoomSeatReactions.collectAsStateWithLifecycle()
                    val activeRoomMediaStates by viewModel.activeRoomMediaStates.collectAsStateWithLifecycle()
                    val activeRoomDailyTask by viewModel.activeRoomDailyTask.collectAsStateWithLifecycle()
                    val pkBattles by viewModel.pkBattles.collectAsStateWithLifecycle()
                    val hostInitialMediaByRoom by viewModel.hostInitialMediaByRoom.collectAsStateWithLifecycle()
                    val liveKitConnectedRoomId by viewModel.liveKitController.activeRoomId.collectAsStateWithLifecycle()
                    val liveKitStatus by viewModel.liveKitController.status.collectAsStateWithLifecycle()
                    val liveKitMessage by viewModel.liveKitController.statusMessage.collectAsStateWithLifecycle()
                    val rawLiveKitTracks by viewModel.liveKitController.videoTracksByUid.collectAsStateWithLifecycle()
                    val liveKitReconnectGen by viewModel.liveKitController.reconnectionGeneration.collectAsStateWithLifecycle()
                    val activeSpeakerUids by viewModel.liveKitController.activeSpeakerUids.collectAsStateWithLifecycle()
                    val subscribedAudioUids by viewModel.liveKitController.subscribedAudioUids.collectAsStateWithLifecycle()
                    val remoteMutedAudioUids by viewModel.liveKitController.remoteMutedAudioUids.collectAsStateWithLifecycle()
                    val isAcquiringLocalCamera by viewModel.liveKitController.isAcquiringLocalCamera.collectAsStateWithLifecycle()
                    val youtubeResults by viewModel.youtubeResults.collectAsStateWithLifecycle()
                    val isSearchingYoutube by viewModel.isSearchingYoutube.collectAsStateWithLifecycle()
                    val youtubeError by viewModel.youtubeError.collectAsStateWithLifecycle()
                    val giftTransactions by viewModel.giftTransactions.collectAsStateWithLifecycle()
                    val events by viewModel.events.collectAsStateWithLifecycle()
                    val roomTaskConfig by viewModel.roomTaskConfig.collectAsStateWithLifecycle()
                    val activeRoomTaskCycle by viewModel.activeRoomTaskCycle.collectAsStateWithLifecycle()
                    val activeRoomHistoricalCycles by viewModel.activeRoomHistoricalCycles.collectAsStateWithLifecycle()
                    val activeRoomTaskContributors by viewModel.activeRoomTaskContributors.collectAsStateWithLifecycle()
                    val activeRoomUserClaims by viewModel.activeRoomUserClaims.collectAsStateWithLifecycle()
                    val userInventory by viewModel.userInventory.collectAsStateWithLifecycle()
                    val roomTaskRewardHistory by viewModel.roomTaskRewardHistory.collectAsStateWithLifecycle()
                    val milestoneCelebration by viewModel.milestoneCelebration.collectAsStateWithLifecycle()
                    val rankingRulesConfig by viewModel.rankingRulesConfig.collectAsStateWithLifecycle()
                    val serverRankingEntries by viewModel.serverRankingEntries.collectAsStateWithLifecycle()
                    val rankingSnapshots by viewModel.rankingSnapshots.collectAsStateWithLifecycle()
                    val rankingSyncState by viewModel.rankingSyncState.collectAsStateWithLifecycle()
                    val roomTelemetryByRoom by viewModel.roomTelemetryByRoom.collectAsStateWithLifecycle()
                    val liveRoomJoinProgress by viewModel.liveRoomJoinProgress.collectAsStateWithLifecycle()
                    val outgoingMessages by viewModel.outgoingMessageRecords.collectAsStateWithLifecycle()
                    val isFollowingHost = remember(follows, account.uid, effectiveRoom.hostUid) {
                        follows.any { it.followerUid == account.uid && it.targetUid == effectiveRoom.hostUid }
                    }
                    val scopedLiveKitTracks = remember(args.roomId, liveKitConnectedRoomId, rawLiveKitTracks, isOfflineContentHidden) {
                        if (isOfflineContentHidden) {
                            emptyMap()
                        } else {
                            LiveRoomStageCoordinator.resolveRoomScopedTracks(
                                expectedRoomId = args.roomId,
                                connectedRoomId = liveKitConnectedRoomId,
                                rawTracks = rawLiveKitTracks
                            )
                        }
                    }
                    val scopedMediaStates = remember(args.roomId, activeRoomMediaStates, isOfflineContentHidden) {
                        if (isOfflineContentHidden) {
                            emptyMap()
                        } else {
                            activeRoomMediaStates.filterValues { it.roomId == args.roomId }
                        }
                    }
                    val isLiveKitConnectedToRoom = liveKitStatus == LiveKitStatus.CONNECTED &&
                        liveKitConnectedRoomId == args.roomId
                    val scopedRoomSeats = remember(
                        args.roomId,
                        effectiveRoom.hostUid,
                        effectiveRoom.maxSeats,
                        effectiveRoom.typeEnum,
                        activeRoomSeats,
                        scopedMediaStates,
                        scopedLiveKitTracks,
                        subscribedAudioUids,
                        remoteMutedAudioUids,
                        isLiveKitConnectedToRoom,
                        isOfflineContentHidden
                    ) {
                        if (isOfflineContentHidden) {
                            emptyList()
                        } else {
                            val baseSeats = LiveRoomStageCoordinator.resolveRoomScopedSeats(
                                roomId = args.roomId,
                                activeSeats = activeRoomSeats,
                                cachedSeats = viewModel.getCachedSeatsForRoom(args.roomId)
                            )
                            LiveRoomStageCoordinator.mergeSeatsWithLiveKitMedia(
                                roomId = args.roomId,
                                hostUid = effectiveRoom.hostUid,
                                maxSeats = effectiveRoom.maxSeats,
                                isVoiceOnly = effectiveRoom.typeEnum.isVoiceOnly,
                                firestoreSeats = baseSeats,
                                mediaStatesByUid = scopedMediaStates,
                                activeVideoTrackUids = scopedLiveKitTracks.keys,
                                subscribedAudioUids = subscribedAudioUids,
                                remoteMutedAudioUids = remoteMutedAudioUids,
                                liveKitConnected = isLiveKitConnectedToRoom
                            )
                        }
                    }
                    val scopedRoomViewers = remember(args.roomId, activeRoomViewers, isOfflineContentHidden) {
                        if (isOfflineContentHidden) emptyList()
                        else LiveRoomStageCoordinator.resolveRoomScopedViewers(args.roomId, activeRoomViewers)
                    }
                    val scopedRoomMessages = remember(args.roomId, activeRoomMessages, isOfflineContentHidden) {
                        if (isOfflineContentHidden) emptyList()
                        else LiveRoomStageCoordinator.resolveRoomScopedMessages(args.roomId, activeRoomMessages)
                    }
                    val scopedSeatRequests = remember(args.roomId, activeRoomSeatRequests, isOfflineContentHidden) {
                        if (isOfflineContentHidden) emptyList()
                        else LiveRoomStageCoordinator.resolveRoomScopedSeatRequests(args.roomId, activeRoomSeatRequests)
                    }
                    val scopedSeatReactions = remember(args.roomId, activeRoomSeatReactions, isOfflineContentHidden) {
                        if (isOfflineContentHidden) emptyList()
                        else LiveRoomStageCoordinator.resolveRoomScopedSeatReactions(args.roomId, activeRoomSeatReactions)
                    }
                    val isWarmReentry = remember(args.roomId) {
                        val alreadyVisited = viewModel.hasVisitedRoom(args.roomId)
                        viewModel.markRoomVisited(args.roomId)
                        alreadyVisited || (!args.isFreshBroadcast && viewModel.liveKitController.activeRoomId.value == args.roomId)
                    }
                    val onInitLiveKitRenderer = remember(viewModel) {
                        viewModel.liveKitController::initRenderer
                    }
                    LiveStageScreen(
                        room = effectiveRoom,
                        account = account,
                        isWarmReentry = isWarmReentry,
                        isFreshBroadcast = args.isFreshBroadcast,
                        isConnectedToCurrentRoom = liveKitConnectedRoomId == args.roomId,
                        isLocalGuestSession = isLocalGuestSession,
                        seats = scopedRoomSeats,
                        viewers = scopedRoomViewers,
                        messages = scopedRoomMessages,
                        seatRequests = scopedSeatRequests,
                        dailyTask = activeRoomDailyTask,
                        otherLiveRooms = liveRooms,
                        pkBattles = pkBattles,
                        walletBalance = wallet.diamondBalance,
                        isFollowingHost = isFollowingHost,
                        onToggleFollowHost = { viewModel.toggleFollow(effectiveRoom.hostUid) },
                        initialHostMedia = hostInitialMediaByRoom[effectiveRoom.id],
                        liveKitStatus = liveKitStatus,
                        liveKitMessage = liveKitMessage,
                        liveKitTracks = scopedLiveKitTracks,
                        activeSpeakerUids = activeSpeakerUids,
                        subscribedAudioUids = subscribedAudioUids,
                        remoteMutedAudioUids = remoteMutedAudioUids,
                        isAcquiringLocalCamera = isAcquiringLocalCamera,
                        liveMediaStatesByUid = scopedMediaStates,
                        onPublishHostMediaState = viewModel::publishHostMediaState,
                        youtubeResults = youtubeResults,
                        isSearchingYoutube = isSearchingYoutube,
                        youtubeError = youtubeError,
                        reconnectionGeneration = liveKitReconnectGen,
                        onInitLiveKitRenderer = onInitLiveKitRenderer,
                        onCameraFirstFrameRendered = viewModel::markLiveKitFirstFrameRendered,
                        onConnectLiveKit = viewModel::connectLiveKitForRoom,
                        onRetryLiveKit = viewModel::retryLiveKitConnection,
                        onRefreshNetwork = { viewModel.refreshNetworkContent(args.roomId) },
                        onSyncLiveKitControls = viewModel::syncLiveKitControls,
                        onSwitchLiveKitCamera = viewModel::switchLiveKitCamera,
                        onSearchYouTube = viewModel::searchYouTubeVideos,
                        onStartYouTube = viewModel::startRoomYouTubeVideo,
                        onSyncYouTubePlayback = viewModel::syncRoomYouTubePlayback,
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
                        onSendChatConfirmed = { rId, txt, onSent ->
                            viewModel.sendRoomChatWithCallback(rId, txt, onSent = onSent)
                        },
                        onBlockedOfflineAction = { msg -> viewModel.notifyBlockedOfflineAction(msg) },
                        seatReactions = scopedSeatReactions,
                        onSendSeatEmoji = { preset -> viewModel.sendSeatReaction(effectiveRoom, preset.id) },
                        onSendGift = viewModel::sendVirtualGift,
                        onCreatePkChallenge = viewModel::createPkChallenge,
                        onRespondPk = viewModel::respondToPkBattle,
                        onEndPk = viewModel::endPkBattle,
                        onOpenRecharge = { navController.safeNavigate(WalletRoute, "liveStageRecharge") },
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
                                navController.safeNavigate(LiveStageRoute(target.id), "liveStageSwipeRoom") {
                                    popUpTo(LiveStageRoute(effectiveRoom.id)) { inclusive = true }
                                    launchSingleTop = true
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
                            viewModel.claimContributorMilestoneReward(effectiveRoom, cycle, ms)
                        },
                        onClaimOwnerBonus = { cycle, ms ->
                            viewModel.claimOwnerMilestoneBonus(effectiveRoom, cycle, ms)
                        },
                        onClaimRegularTask = { cycle, task, occ ->
                            viewModel.claimRegularTaskReward(effectiveRoom, cycle, task, occ)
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
                        onInspectMember = { m -> inspectedMember = m },
                        liveRoomJoinProgress = liveRoomJoinProgress,
                        outgoingMessages = outgoingMessages,
                        onRetryOutgoingRoomMessage = viewModel::retryOutgoingRoomMessage,
                        onDismissOutgoingMessage = viewModel::dismissOutgoingMessage
                    )
                }
            }

            composable<WalletRoute> {
                val diamondPackages by viewModel.diamondPackages.collectAsStateWithLifecycle()
                val walletTransactions by viewModel.walletTransactions.collectAsStateWithLifecycle()
                val rechargeOrders by viewModel.rechargeOrders.collectAsStateWithLifecycle()
                val withdrawalRequests by viewModel.withdrawalRequests.collectAsStateWithLifecycle()
                val platformSettings by viewModel.platformSettings.collectAsStateWithLifecycle()
                val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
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
                val events by viewModel.events.collectAsStateWithLifecycle()
                val userMissions by viewModel.userMissions.collectAsStateWithLifecycle()
                val giftTransactions by viewModel.giftTransactions.collectAsStateWithLifecycle()
                val watchMinutesToday by viewModel.watchMinutesToday.collectAsStateWithLifecycle()
                val rankingRulesConfig by viewModel.rankingRulesConfig.collectAsStateWithLifecycle()
                val serverRankingEntries by viewModel.serverRankingEntries.collectAsStateWithLifecycle()
                val rankingSnapshots by viewModel.rankingSnapshots.collectAsStateWithLifecycle()
                val rankingSyncState by viewModel.rankingSyncState.collectAsStateWithLifecycle()
                val roomTelemetryByRoom by viewModel.roomTelemetryByRoom.collectAsStateWithLifecycle()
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
                            navController.safeNavigate(LiveStageRoute(room.id), "eventsEnterRoom") {
                                launchSingleTop = true
                            }
                        }
                    },
                    onInspectMember = { m ->
                        if (canExecuteOnline) inspectedMember = m
                        else viewModel.notifyBlockedOfflineAction()
                    }
                )
            }

            composable<SettingsRoute> {
                val userWarnings by viewModel.userWarnings.collectAsStateWithLifecycle()
                val reportAppeals by viewModel.reportAppeals.collectAsStateWithLifecycle()
                val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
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
                val reports by viewModel.reports.collectAsStateWithLifecycle()
                val moderationQueue by viewModel.moderationQueue.collectAsStateWithLifecycle()
                val announcements by viewModel.announcements.collectAsStateWithLifecycle()
                val roomTaskConfig by viewModel.roomTaskConfig.collectAsStateWithLifecycle()
                val roomTaskAuditLogs by viewModel.roomTaskAuditLogs.collectAsStateWithLifecycle()
                val rankingRulesConfig by viewModel.rankingRulesConfig.collectAsStateWithLifecycle()
                val activeRankingPeriods by viewModel.activeRankingPeriods.collectAsStateWithLifecycle()
                val rankingAuditLogs by viewModel.rankingAuditLogs.collectAsStateWithLifecycle()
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

        if (currentBackStackEntry?.destination?.hasRoute<HomeRoute>() != true) {
            val isOnLiveStage = currentBackStackEntry?.destination?.hasRoute<LiveStageRoute>() == true
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 54.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isLocalGuestSession && !isOfflineContentHidden) {
                    NetworkGraceStatusBanner(
                        networkState = networkState,
                        showWeakConnectionPill = isOnLiveStage,
                        onRefreshStaleStates = viewModel::refreshStaleConnectionStates,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                pendingGiftTransactions.firstOrNull()?.let { pendingTx ->
                    if (!isLocalGuestSession) {
                        PendingGiftReconciliationBar(
                            record = pendingTx,
                            canCheckNow = canExecuteOnline,
                            onCheckStatus = viewModel::reconcilePendingGiftTransaction,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                if (!statusMessage.isNullOrBlank()) {
                    StatusBanner(
                        message = statusMessage,
                        isError = statusIsError,
                        onDismiss = viewModel::clearBanner
                    )
                }
            }
        }
    }

    if (showSearch) {
        SearchOverlayDialog(
            liveRooms = liveRooms,
            members = members,
            onDismiss = { showSearch = false },
            onSelectRoom = { room ->
                if (viewModel.enterRoom(room.id)) {
                    navController.navigate(LiveStageRoute(room.id)) {
                        launchSingleTop = true
                    }
                }
            },
            onSelectMember = { m ->
                if (canExecuteOnline) inspectedMember = m
                else viewModel.notifyBlockedOfflineAction()
            }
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
                                navController.navigate(LiveStageRoute(n.linkTargetId)) {
                                    launchSingleTop = true
                                }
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
        val giftTransactions by viewModel.giftTransactions.collectAsStateWithLifecycle()
        val roomTelemetryByRoom by viewModel.roomTelemetryByRoom.collectAsStateWithLifecycle()
        val rankingRulesConfig by viewModel.rankingRulesConfig.collectAsStateWithLifecycle()
        val serverRankingEntries by viewModel.serverRankingEntries.collectAsStateWithLifecycle()
        val isFollowing = follows.any { it.followerUid == account.uid && it.targetUid == m.uid }
        val followerCount = follows.count { it.targetUid == m.uid }
        val memberStandings by produceState<List<GlobalRankEntry>>(
            initialValue = emptyList(),
            m.uid,
            liveRooms,
            giftTransactions,
            members,
            roomTelemetryByRoom,
            rankingRulesConfig,
            serverRankingEntries
        ) {
            value = withContext(Dispatchers.Default) {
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
            },
            onBlockedGiftAction = { msg ->
                viewModel.notifyBlockedOfflineAction(msg)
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
