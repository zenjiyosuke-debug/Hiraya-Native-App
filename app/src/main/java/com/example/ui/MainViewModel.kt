package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.ActionPermissionResult
import com.example.core.AppContainer
import com.example.core.AuthGender
import com.example.core.AuthValidation
import com.example.core.CameraPipelineConfig
import com.example.core.DevicePerformance
import com.example.core.GiftExecutionOutcome
import com.example.core.GiftTransactionCoordinator
import com.example.core.GiftTransactionRecord
import com.example.core.GiftTransactionStatus
import com.example.core.ImageUtils
import com.example.core.LiveKitRoomController
import com.example.core.LiveRoomJoinProgress
import com.example.core.LiveRoomStageCoordinator
import com.example.core.LocationDetectionException
import com.example.core.LocationErrorKind
import com.example.core.LocationHelper
import com.example.core.ManualRefreshOutcome
import com.example.core.MessageChannelType
import com.example.core.MessageDeliveryCoordinator
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityMonitor
import com.example.core.NetworkPhase
import com.example.core.OnlineActionGuard
import com.example.core.OutgoingMessageRecord
import com.example.core.PendingSignupDraft
import com.example.core.PermissionUtils
import com.example.core.RealtimeConnectionManager
import com.example.core.RealtimeConnectionSnapshot
import com.example.core.StartupDiagnostics
import com.example.core.StartupStage
import com.example.core.TimeUtils
import com.example.core.VideoPerformanceTelemetry
import com.example.core.VoiceConnectionState
import com.example.data.catalog.DebugGuestPreviewData
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.Announcement
import com.example.data.model.Conversation
import com.example.data.model.ConversationParticipantProfile
import com.example.data.model.DiamondPackage
import com.example.data.model.DirectMessage
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryTab
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.GroupMessage
import com.example.data.model.HirayaEvent
import com.example.data.model.HostInitialLiveMedia
import com.example.data.model.LiveParticipantMediaState
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveRoomYouTubeState
import com.example.data.model.LiveSeatReaction
import com.example.data.model.LiveSeatRequest
import com.example.ui.components.resolveSeatEmojiPreset
import com.example.data.model.MediaComment
import com.example.data.model.MediaPost
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.MissionItem
import com.example.data.model.ModerationQueueItem
import com.example.data.model.ModerationReport
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationPrefs
import com.example.data.domain.GlobalRankingEngine
import com.example.data.domain.LiveDiscoveryEngine
import com.example.data.domain.RoomDailyTaskEngine
import com.example.data.model.DiscoveryRecommendationItem
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.MysteryPackRevealResult
import com.example.data.model.PkBattle
import com.example.data.model.PlatformSettings
import com.example.data.model.PrivacyPrefs
import com.example.data.model.RankingAuditLog
import com.example.data.model.RankingBadge
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingPeriodDoc
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingSnapshot
import com.example.data.model.RankingSyncState
import com.example.data.model.RechargeOrder
import com.example.data.model.ReportAppeal
import com.example.data.model.RoomDailyTaskClaim
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.RoomRegularTaskDef
import com.example.data.model.RoomTaskAuditLog
import com.example.data.model.RoomTaskMilestoneConfig
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardHistoryEntry
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import com.example.data.model.UserMissionProgress
import com.example.data.model.UserWarning
import com.example.data.model.VirtualGiftItem
import com.example.data.model.WalletAccount
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.AccountStreamState
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.YouTubeSearchResult
import com.example.service.HirayaFirebaseMessagingService
import com.example.ui.components.HirayaExploreCountries
import com.example.ui.components.HirayaMainTab
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer.getOrCreate(application.applicationContext)

    private val authRepo = container.authRepository
    private val communityRepo = container.communityRepository
    private val liveRepo = container.discoveryLiveRepository
    private val economyRepo = container.economyRepository
    private val rankingRepo = container.globalRankingRepository
    private val moderationRepo get() = container.aiModerationRepository
    private val adminRepo get() = container.adminRepository
    private val mediaUploadRepo get() = container.mediaUploadRepository
    private val roomDailyTaskRepo get() = container.roomDailyTaskRepository
    private enum class StreamGateMode {
        LIVE_SUBSCRIBED,
        FROZEN_SNAPSHOT,
        CLEARED_FULL_OFFLINE
    }

    private data class NetworkStreamGate(
        val mode: StreamGateMode,
        val reloadGeneration: Long
    )

    val liveKitController: LiveKitRoomController get() = container.liveKitController
    val networkMonitor: NetworkConnectivityMonitor get() = container.networkMonitor
    val networkState: StateFlow<NetworkAppState> = container.networkMonitor.state
    val connectionManager: RealtimeConnectionManager get() = container.connectionManager
    val connectionSnapshot: StateFlow<RealtimeConnectionSnapshot> = container.connectionManager.snapshot
    val videoTelemetry: StateFlow<VideoPerformanceTelemetry> = CameraPipelineConfig.telemetry
    val liveRoomJoinProgress: StateFlow<LiveRoomJoinProgress> get() = liveKitController.joinProgress
    val voiceConnectionState: StateFlow<VoiceConnectionState> get() = liveKitController.voiceState
    val giftTransactionCoordinator: GiftTransactionCoordinator get() = container.giftTransactionCoordinator
    val latestGiftTransaction: StateFlow<GiftTransactionRecord?> = container.giftTransactionCoordinator.latestTransaction
    val pendingUnknownGiftTransactions: StateFlow<List<GiftTransactionRecord>> =
        container.giftTransactionCoordinator.pendingUnknownTransactions
    val messageDeliveryCoordinator: MessageDeliveryCoordinator get() = container.messageDeliveryCoordinator
    val outgoingMessageRecords: StateFlow<List<OutgoingMessageRecord>> =
        container.messageDeliveryCoordinator.recordsFlow

    private val networkGateFlow = networkState
        .map { state ->
            val mode = when (state.phase) {
                NetworkPhase.CONNECTED,
                NetworkPhase.WEAK_CONNECTION -> StreamGateMode.LIVE_SUBSCRIBED
                NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
                NetworkPhase.RECONNECTING -> StreamGateMode.FROZEN_SNAPSHOT
                NetworkPhase.FULLY_OFFLINE -> StreamGateMode.CLEARED_FULL_OFFLINE
            }
            NetworkStreamGate(mode = mode, reloadGeneration = state.reloadGeneration)
        }
        .distinctUntilChanged()

    private fun requireOnlineForAction(acc: UserAccount? = currentAccount.value): Boolean {
        if (isGuestAccount(acc)) return true
        val perm = OnlineActionGuard.evaluateStandardAction(networkState.value, isGuestPreview = false)
        return when (perm) {
            ActionPermissionResult.Allowed -> true
            is ActionPermissionResult.BlockedOffline,
            is ActionPermissionResult.BlockedReconnecting,
            is ActionPermissionResult.BlockedWeakConnection -> {
                showBanner(perm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE, isError = true)
                false
            }
        }
    }

    fun notifyBlockedOfflineAction(customMessage: String? = null) {
        val acc = currentAccount.value
        if (isGuestAccount(acc)) return
        val perm = OnlineActionGuard.evaluateStandardAction(networkState.value, isGuestPreview = false)
        val msg = customMessage?.takeIf { it.isNotBlank() }
            ?: perm.blockedMessageOrNull()
            ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE
        showBanner(msg, isError = true)
    }

    fun reconcilePendingGiftTransaction(idempotencyKey: String) {
        val acc = currentAccount.value
        if (isGuestAccount(acc)) return
        if (!requireOnlineForAction(acc)) return
        viewModelScope.launch {
            val updated = giftTransactionCoordinator.reconcilePendingTransaction(idempotencyKey) { key ->
                economyRepo.reconcileGiftTransaction(key)
            } ?: return@launch
            when (updated.status) {
                GiftTransactionStatus.CONFIRMED_SUCCESS -> Unit
                GiftTransactionStatus.CONFIRMED_FAILURE -> showBanner(updated.message, isError = true)
                GiftTransactionStatus.PENDING_UNKNOWN -> showBanner(updated.message, isError = true)
                GiftTransactionStatus.SUBMITTING -> Unit
            }
        }
    }

    fun dismissLatestGiftTransaction() {
        giftTransactionCoordinator.dismissLatestBanner()
    }

    fun dismissOutgoingMessage(clientMessageId: String) {
        messageDeliveryCoordinator.dismiss(clientMessageId)
    }

    fun retryOutgoingRoomMessage(record: OutgoingMessageRecord) {
        if (record.channelType != MessageChannelType.LIVE_ROOM) return
        sendRoomChatWithCallback(
            roomId = record.targetId,
            text = record.text,
            clientMessageId = record.clientMessageId
        )
    }

    fun retryOutgoingGroupMessage(record: OutgoingMessageRecord) {
        if (record.channelType != MessageChannelType.FAMILY_GROUP) return
        sendGroupMessageWithId(
            text = record.text,
            imageUri = null,
            replyTo = null,
            clientMessageId = record.clientMessageId
        )
    }

    fun retryOutgoingDirectMessage(peer: MemberDirectoryProfile, record: OutgoingMessageRecord) {
        if (record.channelType != MessageChannelType.DIRECT_MESSAGE) return
        sendDirectMessageWithId(
            peer = peer,
            text = record.text,
            imageUri = null,
            clientMessageId = record.clientMessageId
        )
    }

    private var silentSignInJob: Job? = null
    private var resendCooldownJob: Job? = null
    private val autoFinalizedDraftUids = mutableSetOf<String>()
    private val _accountRefreshTick = MutableStateFlow(0)

    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    private val _isSigningUp = MutableStateFlow(false)
    val isSigningUp: StateFlow<Boolean> = _isSigningUp.asStateFlow()

    private val _isResettingPassword = MutableStateFlow(false)
    val isResettingPassword: StateFlow<Boolean> = _isResettingPassword.asStateFlow()

    private val _isCheckingVerification = MutableStateFlow(false)
    val isCheckingVerification: StateFlow<Boolean> = _isCheckingVerification.asStateFlow()

    private val _resendCooldownSeconds = MutableStateFlow(0)
    val resendCooldownSeconds: StateFlow<Int> = _resendCooldownSeconds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isStartingLive = MutableStateFlow(false)
    val isStartingLive: StateFlow<Boolean> = _isStartingLive.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _statusIsError = MutableStateFlow(false)
    val statusIsError: StateFlow<Boolean> = _statusIsError.asStateFlow()

    private val _activeTab = MutableStateFlow(HirayaMainTab.LIVE)
    val activeTab: StateFlow<HirayaMainTab> = _activeTab.asStateFlow()

    private val _discoveryTab = MutableStateFlow(DiscoveryTab.POPULAR)
    val discoveryTab: StateFlow<DiscoveryTab> = _discoveryTab.asStateFlow()

    private val _discoveryCategory = MutableStateFlow(DiscoveryCategory.ALL)
    val discoveryCategory: StateFlow<DiscoveryCategory> = _discoveryCategory.asStateFlow()

    private val _selectedCountry = MutableStateFlow("ALL")
    val selectedCountry: StateFlow<String> = _selectedCountry.asStateFlow()

    private val _selectedCity = MutableStateFlow("Metro Manila")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _detectedCountryLabel = MutableStateFlow("Philippines")
    val detectedCountryLabel: StateFlow<String> = _detectedCountryLabel.asStateFlow()

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    private val _locationErrorKind = MutableStateFlow<LocationErrorKind?>(null)
    val locationErrorKind: StateFlow<LocationErrorKind?> = _locationErrorKind.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _minimizedRoomId = MutableStateFlow<String?>(null)
    val minimizedRoomId: StateFlow<String?> = _minimizedRoomId.asStateFlow()

    private val _optimisticRoom = MutableStateFlow<LiveRoom?>(null)
    private val _localYouTubeByRoom = MutableStateFlow<Map<String, LiveRoomYouTubeState?>>(emptyMap())

    private val _hostInitialMediaByRoom = MutableStateFlow<Map<String, HostInitialLiveMedia>>(emptyMap())
    val hostInitialMediaByRoom: StateFlow<Map<String, HostInitialLiveMedia>> = _hostInitialMediaByRoom.asStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _selectedPostForComments = MutableStateFlow<String?>(null)
    val selectedPostForComments: StateFlow<String?> = _selectedPostForComments.asStateFlow()

    private val _pendingRoomNavigationId = MutableStateFlow<String?>(null)
    val pendingRoomNavigationId: StateFlow<String?> = _pendingRoomNavigationId.asStateFlow()

    private val _pendingProfileInspectionUid = MutableStateFlow<String?>(null)
    val pendingProfileInspectionUid: StateFlow<String?> = _pendingProfileInspectionUid.asStateFlow()

    private val _pendingNotificationDeepLink = MutableStateFlow<Pair<String, String>?>(null)

    private val _isAppInForeground = MutableStateFlow(true)
    private val alertHistoryPrefs by lazy {
        getApplication<Application>().getSharedPreferences("hiraya_alert_history", Context.MODE_PRIVATE)
    }

    private val _watchMinutesToday = MutableStateFlow(0)
    val watchMinutesToday: StateFlow<Int> = _watchMinutesToday.asStateFlow()

    private val _diamondPackages = MutableStateFlow(HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES)
    val diamondPackages: StateFlow<List<DiamondPackage>> = _diamondPackages.asStateFlow()

    private val _youtubeResults = MutableStateFlow<List<YouTubeSearchResult>>(emptyList())
    val youtubeResults: StateFlow<List<YouTubeSearchResult>> = _youtubeResults.asStateFlow()

    private val _isSearchingYoutube = MutableStateFlow(false)
    val isSearchingYoutube: StateFlow<Boolean> = _isSearchingYoutube.asStateFlow()

    private val _youtubeError = MutableStateFlow<String?>(null)
    val youtubeError: StateFlow<String?> = _youtubeError.asStateFlow()

    // Strictly DEBUG-only in-memory Guest Access session state (never active in release builds)
    private val _debugGuestAccount = MutableStateFlow<UserAccount?>(null)
    private val _guestRooms = MutableStateFlow<List<LiveRoom>>(emptyList())
    private val _guestSeatsByRoom = MutableStateFlow<Map<String, List<LiveRoomSeat>>>(emptyMap())
    private val _guestRoomMessagesByRoom = MutableStateFlow<Map<String, List<LiveRoomMessage>>>(emptyMap())
    private val _localSeatReactionsByRoom = MutableStateFlow<Map<String, List<LiveSeatReaction>>>(emptyMap())
    private val lastSeatReactionNonce = AtomicLong(0L)
    private val _localMediaStatesByRoom = MutableStateFlow<Map<String, Map<String, LiveParticipantMediaState>>>(emptyMap())
    private val lastMediaStateNonce = AtomicLong(0L)
    private val _guestMembers = MutableStateFlow<List<MemberDirectoryProfile>>(emptyList())
    private val _guestFollows = MutableStateFlow<List<FollowRelation>>(emptyList())
    private val _guestMediaPosts = MutableStateFlow<List<MediaPost>>(emptyList())
    private val _guestPostComments = MutableStateFlow<Map<String, List<MediaComment>>>(emptyMap())
    private val _guestGroupMessages = MutableStateFlow<List<GroupMessage>>(emptyList())
    private val _guestConversations = MutableStateFlow<List<Conversation>>(emptyList())
    private val _guestDirectMessages = MutableStateFlow<Map<String, List<DirectMessage>>>(emptyMap())
    private val _guestAnnouncements = MutableStateFlow<List<Announcement>>(emptyList())
    private val _guestNotifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    private val _guestWallet = MutableStateFlow(WalletAccount())
    private val _guestWalletTransactions = MutableStateFlow<List<WalletTransaction>>(emptyList())
    private val _guestGiftTransactions = MutableStateFlow<List<GiftTransaction>>(emptyList())
    private val _guestUserMissions = MutableStateFlow<List<UserMissionProgress>>(emptyList())
    private val _guestPkBattles = MutableStateFlow<List<PkBattle>>(emptyList())
    private val _guestRoomTaskConfig = MutableStateFlow(RoomDailyTaskConfig())
    private val _guestRoomTaskCycles = MutableStateFlow<Map<String, List<RoomDailyTaskCycle>>>(emptyMap())
    private val _guestRoomTaskContributors = MutableStateFlow<Map<String, List<RoomDailyTaskContributor>>>(emptyMap())
    private val _guestRoomTaskClaims = MutableStateFlow<Map<String, List<RoomDailyTaskClaim>>>(emptyMap())
    private val _guestInventory = MutableStateFlow<List<UserInventoryItem>>(emptyList())
    private val _guestRewardHistory = MutableStateFlow<List<RoomTaskRewardHistoryEntry>>(emptyList())
    private val _guestAuditLogs = MutableStateFlow<List<RoomTaskAuditLog>>(emptyList())
    private val _guestRankingSnapshots = MutableStateFlow<List<RankingSnapshot>>(emptyList())
    private val _guestRankingBadges = MutableStateFlow<List<RankingBadge>>(emptyList())

    private val _activeRankingSelection = MutableStateFlow(GlobalRankCategory.ROOM to RankingPeriod.DAILY)
    private val discoveryRotationTicker = _isAppInForeground
        .flatMapLatest { inForeground ->
            if (!inForeground) {
                emptyFlow()
            } else {
                flow {
                    while (true) {
                        emit(System.currentTimeMillis())
                        delay(60_000L)
                    }
                }
            }
        }

    private val _contributorsLimit = MutableStateFlow(25)
    private val _milestoneCelebration = MutableStateFlow<Int?>(null)
    val milestoneCelebration: StateFlow<Int?> = _milestoneCelebration.asStateFlow()

    private val _mysteryPackReveal = MutableStateFlow<MysteryPackRevealResult?>(null)
    val mysteryPackReveal: StateFlow<MysteryPackRevealResult?> = _mysteryPackReveal.asStateFlow()

    private val isDebugGuestActive: Boolean
        get() = BuildConfig.DEBUG && _debugGuestAccount.value != null

    val isGuestPreviewSession: Boolean
        get() = isDebugGuestActive

    private val _hasLoadedLiveRooms = MutableStateFlow(false)
    val hasLoadedLiveRooms: StateFlow<Boolean> = _hasLoadedLiveRooms.asStateFlow()

    private val _hasLoadedMediaPosts = MutableStateFlow(false)
    val hasLoadedMediaPosts: StateFlow<Boolean> = _hasLoadedMediaPosts.asStateFlow()

    private fun isGuestAccount(acc: UserAccount?): Boolean =
        BuildConfig.DEBUG && acc?.uid == DebugGuestPreviewData.GUEST_UID

    private var lastObservedReadyUid: String? = null

    val accountState: StateFlow<AccountStreamState> = combine(
        authRepo.observeAuthUser(),
        _debugGuestAccount,
        _accountRefreshTick
    ) { user, debugGuest, _ -> user to debugGuest }
        .flatMapLatest { (user, debugGuest) ->
            when {
                user != null -> {
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 6] observeAuthUser emitted uid=${user.uid} -> starting observeAccount")
                    authRepo.observeAccount(user.uid)
                }
                BuildConfig.DEBUG && debugGuest != null -> {
                    Log.i(AuthRepository.DIAG_TAG, "[DebugGuest] Active in-memory Debug Guest session (uid=${debugGuest.uid})")
                    flowOf(AccountStreamState.Ready(debugGuest))
                }
                else -> {
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] observeAuthUser emitted null -> AccountStreamState.Unauthenticated")
                    flowOf(AccountStreamState.Unauthenticated)
                }
            }
        }
        .onEach { state ->
            when (state) {
                AccountStreamState.Loading ->
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Loading")
                AccountStreamState.Unauthenticated -> {
                    lastObservedReadyUid = null
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Unauthenticated (AuthScreen)")
                    StartupDiagnostics.recordStageCompleted(StartupStage.AUTH_OBSERVER_ACTIVE, detail = "Unauthenticated")
                }
                is AccountStreamState.NeedsEmailVerification -> {
                    lastObservedReadyUid = null
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> NeedsEmailVerification(uid=${state.firebaseUser.uid})")
                    StartupDiagnostics.recordStageCompleted(StartupStage.AUTH_OBSERVER_ACTIVE, detail = "NeedsEmailVerification")
                }
                is AccountStreamState.NeedsProfile -> {
                    lastObservedReadyUid = null
                    val uid = state.firebaseUser.uid
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> NeedsProfile(uid=$uid)")
                    StartupDiagnostics.recordStageCompleted(StartupStage.AUTH_OBSERVER_ACTIVE, detail = "NeedsProfile")
                    val draft = authRepo.readPendingSignupDraft(uid)
                    if (draft != null && !_isBusy.value && autoFinalizedDraftUids.add(uid)) {
                        autoFinalizePendingDraft(state.firebaseUser.email.orEmpty(), draft)
                    }
                }
                is AccountStreamState.Ready -> {
                    val isNewReadySession = lastObservedReadyUid != state.account.uid
                    lastObservedReadyUid = state.account.uid
                    autoFinalizedDraftUids.remove(state.account.uid)
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Ready(uid=${state.account.uid}, username=${state.account.username})")
                    StartupDiagnostics.recordStageCompleted(StartupStage.AUTH_OBSERVER_ACTIVE, detail = "Ready")
                    if (isNewReadySession && _statusIsError.value) {
                        _statusMessage.value = null
                    }
                }
                is AccountStreamState.Error -> {
                    Log.e(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Error(msg=${state.message})")
                    StartupDiagnostics.recordNavigationFailure("MainViewModel.accountState", state.message)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccountStreamState.Loading)

    private val readyAccountFlow = accountState.map { (it as? AccountStreamState.Ready)?.account }

    val currentAccount: StateFlow<UserAccount?> = readyAccountFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @Volatile
    private var dnsWarmedUp = false

    private fun observeNetworkOfflineLiveKitDisconnect() {
        viewModelScope.launch(StartupDiagnostics.coroutineExceptionHandler("MainViewModel.networkOfflineDisconnect", getApplication())) {
            networkState
                .map { it.isFullyOffline }
                .distinctUntilChanged()
                .collect { fullyOffline ->
                    val acc = currentAccount.value
                    // Preserve LiveKit during the short CONNECTION_LOST_GRACE_PERIOD so transient
                    // packet loss or Wi-Fi <-> cellular handoffs recover without tearing down the room.
                    // Disconnect cleanly only once sustained disconnection transitions to FULLY_OFFLINE.
                    if (fullyOffline && !isGuestAccount(acc) && container.isLiveKitInitialized()) {
                        liveKitController.disconnectForOffline()
                    }
                }
        }
    }

    private fun observeSeatPrefetchWarmup() {
        viewModelScope.launch(StartupDiagnostics.coroutineExceptionHandler("MainViewModel.seatPrefetchWarmup", getApplication())) {
            combine(readyAccountFlow, liveRooms) { acc, rooms -> acc to rooms }
                .collect { (acc, rooms) ->
                    if (acc == null || isGuestAccount(acc) || !networkState.value.canLoadNewRemoteContent) return@collect
                    val roomIds = LiveRoomStageCoordinator.selectRoomsForSeatPrefetch(rooms, maxRooms = 6)
                    if (roomIds.isNotEmpty()) {
                        liveRepo.prefetchSeatsForRooms(roomIds)
                    }
                    if (!container.isLiveKitInitialized() &&
                        rooms.any { it.isActive } &&
                        !DevicePerformance.isLowEndDevice(getApplication())
                    ) {
                        launch(Dispatchers.Default) {
                            liveKitController.prewarm()
                        }
                    }
                }
        }
    }

    private fun observeReadyAccountBootstrap() {
        viewModelScope.launch(StartupDiagnostics.coroutineExceptionHandler("MainViewModel.readyAccountBootstrap", getApplication())) {
            readyAccountFlow
                .distinctUntilChangedBy { it?.uid }
                .collect { acc ->
                    if (acc == null) return@collect
                    if (!dnsWarmedUp) {
                        dnsWarmedUp = true
                        launch { container.backendBridge.warmUpDns() }
                    }
                    if (_selectedCity.value == "Metro Manila" && acc.city.isNotBlank()) {
                        _selectedCity.value = acc.city
                    }
                    if (acc.country.isNotBlank()) {
                        _detectedCountryLabel.value = acc.country
                    }
                    val pendingLink = _pendingNotificationDeepLink.value
                    if (pendingLink != null) {
                        _pendingNotificationDeepLink.value = null
                        handleNotificationIntent(pendingLink.first, pendingLink.second)
                    }
                    if (PermissionUtils.hasLocationPermission(getApplication())) {
                        launch {
                            detectCurrentCity(applyCountryFilter = false, silent = true)
                        }
                    }
                }
        }
    }

    private fun observeRealtimePhoneAlerts() {
        viewModelScope.launch(StartupDiagnostics.coroutineExceptionHandler("MainViewModel.realtimePhoneAlerts", getApplication())) {
            readyAccountFlow
                .distinctUntilChangedBy { it?.uid }
                .collectLatest { acc ->
                    if (acc == null || isGuestAccount(acc)) return@collectLatest
                    val prefKey = "last_alert_ms_${acc.uid}"
                    val savedCutoffMs = alertHistoryPrefs.getLong(prefKey, 0L)
                    val nowAtLaunch = System.currentTimeMillis()
                    val startupCutoffMs = maxOf(savedCutoffMs, nowAtLaunch - 120_000L)

                    fun markAlertTimestamp(tsMs: Long) {
                        val next = maxOf(alertHistoryPrefs.getLong(prefKey, 0L), tsMs)
                        alertHistoryPrefs.edit().putLong(prefKey, next).apply()
                    }

                    fun canPopupNow(): Boolean {
                        val prefs = currentAccount.value?.notificationPrefs ?: acc.notificationPrefs
                        return prefs.pushEnabled && PermissionUtils.hasNotificationPermission(getApplication())
                    }

                    val alertedRoomIds = mutableSetOf<String>()
                    coroutineScope {
                        launch {
                            var seededRooms = false
                            val seenRoomIds = mutableSetOf<String>()
                            combine(
                                liveRepo.observeActiveLiveRooms(),
                                communityRepo.observeFollows()
                            ) { rooms, followList ->
                                rooms to followList
                            }.collect { (rooms, followList) ->
                                val followingUids = followList
                                    .asSequence()
                                    .filter { it.followerUid == acc.uid }
                                    .map { it.targetUid }
                                    .toSet()

                                if (!seededRooms) {
                                    var surfacedOnSeed = 0
                                    rooms.forEach { room ->
                                        seenRoomIds.add(room.id)
                                        val createdMs = room.createdAt?.toDate()?.time ?: 0L
                                        if (surfacedOnSeed < 2 &&
                                            canPopupNow() &&
                                            room.hostUid != acc.uid &&
                                            room.hostUid in followingUids &&
                                            createdMs > startupCutoffMs &&
                                            nowAtLaunch - createdMs < 5 * 60_000L
                                        ) {
                                            surfacedOnSeed++
                                            alertedRoomIds.add(room.id)
                                            markAlertTimestamp(createdMs)
                                            HirayaFirebaseMessagingService.showLocalNotification(
                                                context = getApplication(),
                                                title = "${room.hostName.ifBlank { "Creator" }} is LIVE now!",
                                                body = room.title,
                                                linkSection = "live",
                                                linkTargetId = room.id,
                                                notificationId = room.id.hashCode()
                                            )
                                        }
                                    }
                                    seededRooms = true
                                    return@collect
                                }

                                val nowMs = System.currentTimeMillis()
                                rooms.forEach { room ->
                                    val createdMs = room.createdAt?.toDate()?.time ?: nowMs
                                    if (seenRoomIds.add(room.id) &&
                                        canPopupNow() &&
                                        room.hostUid != acc.uid &&
                                        room.hostUid in followingUids &&
                                        (room.createdAt == null || nowMs - createdMs < 5 * 60_000L)
                                    ) {
                                        alertedRoomIds.add(room.id)
                                        markAlertTimestamp(createdMs)
                                        HirayaFirebaseMessagingService.showLocalNotification(
                                            context = getApplication(),
                                            title = "${room.hostName.ifBlank { "Creator" }} is LIVE now!",
                                            body = room.title,
                                            linkSection = "live",
                                            linkTargetId = room.id,
                                            notificationId = room.id.hashCode()
                                        )
                                    }
                                }
                            }
                        }

                        launch {
                            var seededNotifs = false
                            val seenNotifIds = mutableSetOf<String>()
                            communityRepo.observeNotifications(acc.uid).collect { list ->
                                val prefs = currentAccount.value?.notificationPrefs ?: acc.notificationPrefs
                                if (!seededNotifs) {
                                    var surfacedOnSeed = 0
                                    list.forEach { item ->
                                        seenNotifIds.add(item.id)
                                        val createdMs = item.createdAt?.toDate()?.time ?: 0L
                                        val allowed = when (item.type) {
                                            "direct_message" -> prefs.directMessages
                                            "group_chat" -> prefs.groupChat
                                            "announcement" -> prefs.announcements
                                            else -> true
                                        }
                                        if (surfacedOnSeed < 2 &&
                                            !item.read &&
                                            allowed &&
                                            canPopupNow() &&
                                            createdMs > startupCutoffMs &&
                                            !(item.type == "live_start" && item.linkTargetId in alertedRoomIds)
                                        ) {
                                            surfacedOnSeed++
                                            if (item.type == "live_start" && item.linkTargetId.isNotBlank()) {
                                                alertedRoomIds.add(item.linkTargetId)
                                            }
                                            markAlertTimestamp(createdMs)
                                            HirayaFirebaseMessagingService.showLocalNotification(
                                                context = getApplication(),
                                                title = item.title.ifBlank { "HIRAYA Alert" },
                                                body = item.body,
                                                linkSection = item.linkSection,
                                                linkTargetId = item.linkTargetId,
                                                notificationId = item.id.hashCode()
                                            )
                                        }
                                    }
                                    seededNotifs = true
                                    return@collect
                                }
                                list.forEach { item ->
                                    if (!seenNotifIds.add(item.id) || item.read) return@forEach
                                    if (!canPopupNow()) return@forEach
                                    if (item.type == "live_start" && item.linkTargetId in alertedRoomIds) {
                                        return@forEach
                                    }
                                    val viewingSameDm = item.type == "direct_message" &&
                                        _isAppInForeground.value &&
                                        _activeTab.value == HirayaMainTab.CHATS &&
                                        _selectedConversationId.value == item.linkTargetId
                                    if (viewingSameDm) return@forEach

                                    val allowed = when (item.type) {
                                        "direct_message" -> prefs.directMessages
                                        "group_chat" -> prefs.groupChat
                                        "announcement" -> prefs.announcements
                                        else -> true
                                    }
                                    if (!allowed) return@forEach
                                    if (item.type == "live_start" && item.linkTargetId.isNotBlank()) {
                                        alertedRoomIds.add(item.linkTargetId)
                                    }
                                    markAlertTimestamp(item.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                                    HirayaFirebaseMessagingService.showLocalNotification(
                                        context = getApplication(),
                                        title = item.title.ifBlank { "HIRAYA Alert" },
                                        body = item.body,
                                        linkSection = item.linkSection,
                                        linkTargetId = item.linkTargetId,
                                        notificationId = item.id.hashCode()
                                    )
                                }
                            }
                        }

                        launch {
                            var seededGroup = false
                            val seenGroupIds = mutableSetOf<String>()
                            communityRepo.observeGroupMessages().collect { messages ->
                                if (!seededGroup) {
                                    messages.forEach { seenGroupIds.add(it.id) }
                                    seededGroup = true
                                    return@collect
                                }
                                val prefs = currentAccount.value?.notificationPrefs ?: acc.notificationPrefs
                                messages.forEach { msg ->
                                    if (!seenGroupIds.add(msg.id) || msg.isDeleted || msg.senderUid == acc.uid) {
                                        return@forEach
                                    }
                                    if (!canPopupNow() || !prefs.groupChat) return@forEach
                                    val viewingFamilyChat = _isAppInForeground.value &&
                                        _activeTab.value == HirayaMainTab.CHATS &&
                                        _selectedConversationId.value.isNullOrBlank()
                                    if (viewingFamilyChat) return@forEach

                                    val body = msg.text.ifBlank { "Sent a photo in Family Chat" }
                                    markAlertTimestamp(msg.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                                    HirayaFirebaseMessagingService.showLocalNotification(
                                        context = getApplication(),
                                        title = "${msg.senderDisplayName} • Family Chat",
                                        body = body,
                                        linkSection = "messages",
                                        linkTargetId = "",
                                        notificationId = msg.id.hashCode()
                                    )
                                }
                            }
                        }

                        launch {
                            var seededAnn = false
                            val seenAnnIds = mutableSetOf<String>()
                            communityRepo.observeAnnouncements().collect { list ->
                                if (!seededAnn) {
                                    list.forEach { seenAnnIds.add(it.id) }
                                    seededAnn = true
                                    return@collect
                                }
                                val prefs = currentAccount.value?.notificationPrefs ?: acc.notificationPrefs
                                list.forEach { ann ->
                                    if (!seenAnnIds.add(ann.id) || ann.authorUid == acc.uid) return@forEach
                                    if (!canPopupNow() || !prefs.announcements) return@forEach
                                    markAlertTimestamp(ann.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                                    HirayaFirebaseMessagingService.showLocalNotification(
                                        context = getApplication(),
                                        title = "HIRAYA: ${ann.title}",
                                        body = ann.body,
                                        linkSection = "feed",
                                        linkTargetId = ann.id,
                                        notificationId = ann.id.hashCode()
                                    )
                                }
                            }
                        }
                    }
                }
        }
    }

    val liveRooms: StateFlow<List<LiveRoom>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> {
                    _hasLoadedLiveRooms.value = false
                    flowOf(emptyList())
                }
                isGuestAccount(acc) -> {
                    _hasLoadedLiveRooms.value = true
                    _guestRooms
                }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> {
                    // Stop new online updates immediately while keeping the previously rendered list frozen.
                    emptyFlow()
                }
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> {
                    _hasLoadedLiveRooms.value = false
                    flowOf(emptyList())
                }
                else -> {
                    liveRepo.observeActiveLiveRooms().onEach { _hasLoadedLiveRooms.value = true }
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val members: StateFlow<List<MemberDirectoryProfile>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestMembers
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeApprovedMembers()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val follows: StateFlow<List<FollowRelation>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestFollows
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeFollows()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<HirayaEvent>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> flowOf(HirayaCatalogs.DEFAULT_EVENTS)
                else -> economyRepo.observeEvents()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaPosts: StateFlow<List<MediaPost>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> {
                    _hasLoadedMediaPosts.value = false
                    flowOf(emptyList())
                }
                isGuestAccount(acc) -> {
                    _hasLoadedMediaPosts.value = true
                    _guestMediaPosts
                }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> {
                    _hasLoadedMediaPosts.value = false
                    flowOf(emptyList())
                }
                else -> {
                    communityRepo.observeMediaPosts().onEach { _hasLoadedMediaPosts.value = true }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val postComments: StateFlow<List<MediaComment>> = combine(
        readyAccountFlow,
        _selectedPostForComments,
        networkGateFlow
    ) { acc, postId, gate -> Triple(acc, postId, gate) }
        .flatMapLatest { (acc, postId, gate) ->
            when {
                postId.isNullOrBlank() -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestPostComments.map { it[postId].orEmpty() }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeMediaComments(postId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groupMessages: StateFlow<List<GroupMessage>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestGroupMessages
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeGroupMessages()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<Conversation>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestConversations
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeConversations(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val directMessages: StateFlow<List<DirectMessage>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _selectedConversationId.flatMapLatest { convId ->
                    if (convId.isNullOrBlank()) flowOf(emptyList())
                    else _guestDirectMessages.map { it[convId].orEmpty() }
                }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> _selectedConversationId.flatMapLatest { convId ->
                    if (convId.isNullOrBlank()) flowOf(emptyList())
                    else communityRepo.observeDirectMessages(convId, acc.uid)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<Announcement>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestAnnouncements
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeAnnouncements()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = combine(readyAccountFlow, networkGateFlow) { acc, gate ->
        acc to gate
    }
        .flatMapLatest { (acc, gate) ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestNotifications
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> communityRepo.observeNotifications(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallet: StateFlow<WalletAccount> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(WalletAccount())
                isGuestAccount(acc) -> _guestWallet
                else -> economyRepo.observeMyWallet(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletAccount())

    val walletTransactions: StateFlow<List<WalletTransaction>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestWalletTransactions
                else -> economyRepo.observeWalletTransactions(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rechargeOrders: StateFlow<List<RechargeOrder>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> economyRepo.observeRechargeOrders(acc.uid, acc.roleEnum.isAdminRole)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val withdrawalRequests: StateFlow<List<WithdrawalRequest>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> economyRepo.observeWithdrawalRequests(acc.uid, acc.roleEnum.isAdminRole)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val giftTransactions: StateFlow<List<GiftTransaction>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestGiftTransactions
                else -> economyRepo.observeGiftTransactions()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userMissions: StateFlow<List<UserMissionProgress>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestUserMissions
                else -> economyRepo.observeUserMissions(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pkBattles: StateFlow<List<PkBattle>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestPkBattles
                else -> liveRepo.observePkBattles()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ModerationReport>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> adminRepo.observeReports(acc.uid, acc.roleEnum.isAdminRole)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moderationQueue: StateFlow<List<ModerationQueueItem>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> adminRepo.observeModerationQueue(acc.roleEnum.isAdminRole)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWarnings: StateFlow<List<UserWarning>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> adminRepo.observeUserWarnings(acc.uid, acc.roleEnum.isAdminRole)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportAppeals: StateFlow<List<ReportAppeal>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> adminRepo.observeReportAppeals(acc.uid, acc.roleEnum.isAdminRole)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformSettings: StateFlow<PlatformSettings> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(PlatformSettings())
                else -> adminRepo.observePlatformSettings()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlatformSettings())

    // Active / Minimized Live Room streams
    private val inspectedRoomIdFlow = MutableStateFlow<String?>(null)

    val activeRoom: StateFlow<LiveRoom?> = combine(readyAccountFlow, _activeRoomId, networkGateFlow) { acc, id, gate ->
        Triple(acc, id, gate)
    }
        .flatMapLatest { (acc, id, gate) ->
            when {
                id.isNullOrBlank() -> flowOf(null)
                isGuestAccount(acc) -> _guestRooms.map { rooms -> rooms.firstOrNull { it.id == id } }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(null)
                else -> combine(
                    liveRepo.observeRoom(id),
                    _optimisticRoom,
                    _localYouTubeByRoom,
                    liveKitController.youtubeStateByRoom
                ) { remote, optimistic, localYtMap, lkYtMap ->
                    val base = remote ?: optimistic?.takeIf { it.id == id } ?: return@combine null
                    val hasLocalYt = localYtMap.containsKey(id)
                    val hasLiveKitYt = lkYtMap.containsKey(id)
                    val isLocalHost = acc?.uid == base.hostUid
                    val resolvedYt = when {
                        isLocalHost && hasLocalYt -> localYtMap[id]
                        hasLiveKitYt -> lkYtMap[id]
                        hasLocalYt -> localYtMap[id]
                        else -> base.youtubeVideo
                    }
                    if (base.youtubeVideo != resolvedYt) base.copy(youtubeVideo = resolvedYt) else base
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val visitedRoomIds = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

    fun hasVisitedRoom(roomId: String): Boolean =
        roomId.isNotBlank() && visitedRoomIds.contains(roomId)

    fun markRoomVisited(roomId: String) {
        if (roomId.isBlank()) return
        synchronized(visitedRoomIds) {
            if (visitedRoomIds.size >= 48) {
                visitedRoomIds.iterator().let { it.next(); it.remove() }
            }
            visitedRoomIds.add(roomId)
        }
    }

    fun getCachedSeatsForRoom(roomId: String): List<LiveRoomSeat>? {
        val acc = currentAccount.value
        return when {
            isGuestAccount(acc) -> _guestSeatsByRoom.value[roomId]
            networkState.value.isFullyOffline -> emptyList()
            else -> liveRepo.getCachedSeats(roomId)
        }
    }

    private var lastObservedViewersRoomId: String? = null
    private var lastObservedMessagesRoomId: String? = null

    val activeRoomSeats: StateFlow<List<LiveRoomSeat>> = combine(readyAccountFlow, _activeRoomId, networkGateFlow) { acc, id, gate ->
        Triple(acc, id, gate)
    }
        .flatMapLatest { (acc, id, gate) ->
            when {
                id.isNullOrBlank() -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestSeatsByRoom.map { it[id].orEmpty() }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> {
                    val cached = liveRepo.getCachedSeats(id).orEmpty()
                    liveRepo.observeSeats(id)
                        .onStart { emit(cached) }
                        .onEach { seatList ->
                            if (container.isLiveKitInitialized()) {
                                liveKitController.updateRoomSeats(id, seatList)
                            }
                        }
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomViewers: StateFlow<List<LiveRoomViewer>> = combine(readyAccountFlow, _activeRoomId, networkGateFlow) { acc, id, gate ->
        Triple(acc, id, gate)
    }
        .flatMapLatest { (acc, id, gate) ->
            when {
                id.isNullOrBlank() -> {
                    lastObservedViewersRoomId = null
                    flowOf(emptyList())
                }
                isGuestAccount(acc) -> flowOf(DebugGuestPreviewData.sampleViewersFor(id))
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> {
                    val roomChanged = lastObservedViewersRoomId != id
                    lastObservedViewersRoomId = id
                    val stream = liveRepo.observeViewers(id)
                    if (roomChanged) stream.onStart { emit(emptyList()) } else stream
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomMessages: StateFlow<List<LiveRoomMessage>> = combine(readyAccountFlow, _activeRoomId, networkGateFlow) { acc, id, gate ->
        Triple(acc, id, gate)
    }
        .flatMapLatest { (acc, id, gate) ->
            when {
                id.isNullOrBlank() -> {
                    lastObservedMessagesRoomId = null
                    flowOf(emptyList())
                }
                isGuestAccount(acc) -> _guestRoomMessagesByRoom.map { it[id].orEmpty() }
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> {
                    val roomChanged = lastObservedMessagesRoomId != id
                    lastObservedMessagesRoomId = id
                    val stream = liveRepo.observeRoomMessages(id)
                    if (roomChanged) stream.onStart { emit(emptyList()) } else stream
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomSeatRequests: StateFlow<List<LiveSeatRequest>> = combine(readyAccountFlow, _activeRoomId, networkGateFlow) { acc, id, gate ->
        Triple(acc, id, gate)
    }
        .flatMapLatest { (acc, id, gate) ->
            when {
                id.isNullOrBlank() || isGuestAccount(acc) -> flowOf(emptyList())
                gate.mode == StreamGateMode.FROZEN_SNAPSHOT -> emptyFlow()
                gate.mode == StreamGateMode.CLEARED_FULL_OFFLINE -> flowOf(emptyList())
                else -> liveRepo.observeSeatRequests(id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomSeatReactions: StateFlow<List<LiveSeatReaction>> = combine(readyAccountFlow, _activeRoomId) { acc, id -> acc to id }
        .flatMapLatest { (acc, id) ->
            when {
                id.isNullOrBlank() -> flowOf(emptyList())
                isGuestAccount(acc) -> _localSeatReactionsByRoom.map { it[id].orEmpty() }
                else -> combine(
                    _localSeatReactionsByRoom.map { it[id].orEmpty() },
                    liveKitController.seatReactions
                ) { localReactions, remoteReactions ->
                    LiveKitRoomController.mergeSeatReactionLists(
                        roomId = id,
                        localReactions = localReactions,
                        remoteReactions = remoteReactions
                    )
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomMediaStates: StateFlow<Map<String, LiveParticipantMediaState>> = combine(readyAccountFlow, _activeRoomId) { acc, id -> acc to id }
        .flatMapLatest { (acc, id) ->
            when {
                id.isNullOrBlank() -> flowOf(emptyMap())
                isGuestAccount(acc) -> _localMediaStatesByRoom.map { it[id].orEmpty() }
                else -> combine(
                    _localMediaStatesByRoom.map { it[id].orEmpty() },
                    liveKitController.mediaStatesByUid
                ) { localStates, remoteStates ->
                    LiveKitRoomController.mergeMediaStateMaps(
                        roomId = id,
                        localStates = localStates,
                        remoteStates = remoteStates
                    )
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val activeRoomDailyTask: StateFlow<RoomDailyTaskDoc?> = combine(readyAccountFlow, _activeRoomId) { acc, id -> acc to id }
        .flatMapLatest { (acc, id) ->
            when {
                id.isNullOrBlank() -> flowOf(null)
                isGuestAccount(acc) -> _guestRooms.map { rooms ->
                    DebugGuestPreviewData.sampleDailyTaskFor(rooms.firstOrNull { it.id == id })
                }
                else -> liveRepo.observeRoomDailyTask(id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val roomTaskConfig: StateFlow<RoomDailyTaskConfig> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(RoomDailyTaskConfig())
                isGuestAccount(acc) -> _guestRoomTaskConfig
                else -> roomDailyTaskRepo.observeConfig()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoomDailyTaskConfig())

    private val activeRoomCyclesList: StateFlow<List<RoomDailyTaskCycle>> = combine(
        readyAccountFlow,
        _activeRoomId
    ) { acc, roomId -> acc to roomId }
        .flatMapLatest { (acc, roomId) ->
            when {
                acc == null || roomId.isNullOrBlank() -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestRoomTaskCycles.map { it[roomId].orEmpty() }
                else -> roomDailyTaskRepo.observeRoomHistoricalCycles(roomId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomTaskCycle: StateFlow<RoomDailyTaskCycle?> = combine(
        activeRoomCyclesList,
        roomTaskConfig
    ) { cycles, cfg ->
        val todayKey = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = System.currentTimeMillis(),
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        ).dateKey
        cycles.firstOrNull { it.dateKey == todayKey }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeRoomHistoricalCycles: StateFlow<List<RoomDailyTaskCycle>> = combine(
        activeRoomCyclesList,
        roomTaskConfig
    ) { cycles, cfg ->
        val nowMs = System.currentTimeMillis()
        val todayKey = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        ).dateKey
        cycles.filter { it.dateKey != todayKey && it.isClaimWindowOpen(nowMs) }
            .sortedByDescending { it.dateKey }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomTaskContributors: StateFlow<List<RoomDailyTaskContributor>> = combine(
        readyAccountFlow,
        _activeRoomId,
        roomTaskConfig,
        _contributorsLimit
    ) { acc, roomId, cfg, limit ->
        val dateKey = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = System.currentTimeMillis(),
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        ).dateKey
        Triple(acc, roomId, dateKey to limit)
    }.flatMapLatest { (acc, roomId, pair) ->
        val (dateKey, limit) = pair
        when {
            acc == null || roomId.isNullOrBlank() -> flowOf(emptyList())
            isGuestAccount(acc) -> _guestRoomTaskContributors.map { map ->
                map[roomId].orEmpty().sortedByDescending { it.totalPoints }.take(limit)
            }
            else -> roomDailyTaskRepo.observeContributors(roomId, dateKey, limit)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomUserClaims: StateFlow<List<RoomDailyTaskClaim>> = combine(
        readyAccountFlow,
        _activeRoomId,
        roomTaskConfig
    ) { acc, roomId, cfg ->
        val dateKey = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = System.currentTimeMillis(),
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        ).dateKey
        Triple(acc, roomId, dateKey)
    }.flatMapLatest { (acc, roomId, dateKey) ->
        when {
            acc == null || roomId.isNullOrBlank() -> flowOf(emptyList())
            isGuestAccount(acc) -> _guestRoomTaskClaims.map { map ->
                map["$roomId|$dateKey"].orEmpty()
            }
            else -> roomDailyTaskRepo.observeUserClaimsForCycle(roomId, dateKey, acc.uid)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userInventory: StateFlow<List<UserInventoryItem>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestInventory
                else -> roomDailyTaskRepo.observeUserInventory(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roomTaskRewardHistory: StateFlow<List<RoomTaskRewardHistoryEntry>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestRewardHistory
                else -> roomDailyTaskRepo.observeRewardHistory(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roomTaskAuditLogs: StateFlow<List<RoomTaskAuditLog>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestAuditLogs
                acc.roleEnum.isAdminRole -> roomDailyTaskRepo.observeAuditLogs(isAdmin = true)
                else -> flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rankingRulesConfig: StateFlow<RankingRulesConfig> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(RankingRulesConfig())
                else -> rankingRepo.observeRulesConfig()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RankingRulesConfig())

    val rankingSyncState: StateFlow<RankingSyncState> = rankingRepo.syncState

    val activeRankingPeriods: StateFlow<List<RankingPeriodDoc>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> rankingRepo.observeActivePeriods()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userRankingBadges: StateFlow<List<RankingBadge>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestRankingBadges
                else -> rankingRepo.observeUserRankingBadges(acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rankingAuditLogs: StateFlow<List<RankingAuditLog>> = readyAccountFlow
        .flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) || !acc.roleEnum.isAdminRole -> flowOf(emptyList())
                else -> rankingRepo.observeRankingAuditLogs(isAdmin = true)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roomTelemetryByRoom: StateFlow<Map<String, RoomTelemetrySnapshot>> = rankingRepo.roomTelemetry

    val serverRankingEntries: StateFlow<List<GlobalRankEntry>> = combine(
        readyAccountFlow.flatMapLatest { acc ->
            when {
                acc == null || isGuestAccount(acc) -> flowOf(emptyList())
                else -> rankingRepo.observeServerRankingEntries()
            }
        },
        combine(readyAccountFlow, _activeRankingSelection) { acc, sel -> acc to sel }
            .flatMapLatest { (acc, sel) ->
                if (acc == null || isGuestAccount(acc)) {
                    flowOf(emptyList())
                } else {
                    val window = TimeUtils.computeUtcRankingWindow(sel.second.value)
                    rankingRepo.observeScopedRankingEntries(sel.first, sel.second, window.periodKey)
                }
            },
        rankingRepo.backendEntries
    ) { generalEntries, scopedEntries, bridgeEntries ->
        val mergedById = LinkedHashMap<String, GlobalRankEntry>()
        bridgeEntries.forEach { mergedById[it.id] = it }
        scopedEntries.forEach { if (it.id !in mergedById) mergedById[it.id] = it }
        generalEntries.forEach { if (it.id !in mergedById) mergedById[it.id] = it }
        mergedById.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rankingSnapshots: StateFlow<List<RankingSnapshot>> = combine(
        readyAccountFlow.flatMapLatest { acc ->
            when {
                acc == null -> flowOf(emptyList())
                isGuestAccount(acc) -> _guestRankingSnapshots
                else -> rankingRepo.observeRankingSnapshots()
            }
        },
        rankingRepo.backendSnapshots
    ) { firestoreSnaps, bridgeSnaps ->
        val bridgeIds = bridgeSnaps.map { it.id }.toSet()
        (bridgeSnaps + firestoreSnaps.filterNot { it.id in bridgeIds })
            .sortedByDescending { it.endsAtMs }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val discoveryRecommendations: StateFlow<List<DiscoveryRecommendationItem>> = combine(
        combine(liveRooms, readyAccountFlow, follows, _discoveryCategory) { rooms, acc, followList, cat ->
            listOf(rooms, acc, followList, cat)
        },
        combine(giftTransactions, members, rankingRulesConfig, roomTelemetryByRoom) { gifts, mems, rules, telemetry ->
            listOf(gifts, mems, rules, telemetry)
        },
        combine(serverRankingEntries, activeRoomViewers, _activeRoomId, discoveryRotationTicker) { srv, viewers, activeId, tick ->
            listOf(srv, viewers, activeId, tick)
        }
    ) { left, right, extra ->
        @Suppress("UNCHECKED_CAST")
        val rooms = left[0] as List<LiveRoom>
        val acc = left[1] as? UserAccount
        @Suppress("UNCHECKED_CAST")
        val followList = left[2] as List<FollowRelation>
        val activeCategory = left[3] as DiscoveryCategory
        @Suppress("UNCHECKED_CAST")
        val gifts = right[0] as List<GiftTransaction>
        @Suppress("UNCHECKED_CAST")
        val mems = right[1] as List<MemberDirectoryProfile>
        val rules = right[2] as RankingRulesConfig
        @Suppress("UNCHECKED_CAST")
        val telemetry = right[3] as Map<String, RoomTelemetrySnapshot>
        @Suppress("UNCHECKED_CAST")
        val srvEntries = extra[0] as List<GlobalRankEntry>
        @Suppress("UNCHECKED_CAST")
        val currentViewers = extra[1] as List<LiveRoomViewer>
        val currentRoomId = extra[2] as? String
        val tickMs = extra[3] as Long

        val uid = acc?.uid.orEmpty()
        val followedHostUids = followList
            .asSequence()
            .filter { it.followerUid == uid }
            .map { it.targetUid }
            .toSet()
        val preferredCats = buildSet {
            if (activeCategory != DiscoveryCategory.ALL) add(activeCategory.label)
            rooms.filter { it.hostUid in followedHostUids }.forEach {
                if (it.category.isNotBlank()) add(it.category)
            }
        }
        val dailyWindow = TimeUtils.computeUtcRankingWindow(RankingPeriod.DAILY.value, tickMs)
        val serverPopularityDaily = srvEntries.filter {
            it.category == GlobalRankCategory.POPULARITY.id &&
                it.period == RankingPeriod.DAILY.value &&
                (it.periodKey.isBlank() || it.periodKey == dailyWindow.periodKey)
        }
        val serverRoomDaily = srvEntries.filter {
            it.category == GlobalRankCategory.ROOM.id &&
                it.period == RankingPeriod.DAILY.value &&
                (it.periodKey.isBlank() || it.periodKey == dailyWindow.periodKey)
        }
        val viewersByRoom = if (!currentRoomId.isNullOrBlank() && currentViewers.isNotEmpty()) {
            mapOf(currentRoomId to currentViewers)
        } else {
            emptyMap()
        }
        LiveDiscoveryEngine.rankDiscoveryFeed(
            rooms = rooms,
            currentUid = uid,
            followedHostUids = followedHostUids,
            preferredCategories = preferredCats,
            activeCategory = activeCategory,
            giftTransactions = gifts,
            viewersByRoom = viewersByRoom,
            telemetryByRoom = telemetry,
            memberByUid = mems.associateBy { it.uid },
            rules = rules,
            serverPopularityEntries = serverPopularityDaily,
            serverRoomEntries = serverRoomDaily,
            nowMs = tickMs
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        observeRealtimePhoneAlerts()
        observeReadyAccountBootstrap()
        observeSeatPrefetchWarmup()
        observeNetworkOfflineLiveKitDisconnect()
        observeRealtimeConnectionTelemetry()
        StartupDiagnostics.recordStageCompleted(StartupStage.VIEWMODEL_INITIALIZED, context = getApplication())
    }

    private fun observeRealtimeConnectionTelemetry() {
        viewModelScope.launch {
            networkState.collect { state ->
                connectionManager.updateNetworkState(state)
                if (container.isLiveKitInitialized()) {
                    liveKitController.adaptVideoQualityForNetwork(state)
                }
            }
        }
        viewModelScope.launch {
            outgoingMessageRecords.collect { records ->
                connectionManager.updateMessageDeliveryCounts(records)
            }
        }
    }

    /**
     * Controlled single-flight manual Refresh invoked from offline/restored recovery UI.
     * Verifies actual internet accessibility first; ignores duplicate concurrent taps.
     */
    fun refreshNetworkContent(activeRoomId: String? = null) {
        viewModelScope.launch {
            val outcome = networkMonitor.performManualRefresh {
                if (!activeRoomId.isNullOrBlank()) {
                    val roomRes = refreshRoomFromServer(activeRoomId)
                    if (roomRes.isFailure) {
                        val err = roomRes.exceptionOrNull()
                        Log.w("HirayaNetwork", "Manual room refresh failed for $activeRoomId: ${err?.localizedMessage}")
                    }
                }
                Result.success(Unit)
            }
            when (outcome) {
                ManualRefreshOutcome.STILL_OFFLINE -> {
                    showBanner("No internet connection. Please check your network and try again.", isError = true)
                }
                ManualRefreshOutcome.FAILED -> {
                    showBanner("Unable to refresh right now. Please try again.", isError = true)
                }
                ManualRefreshOutcome.RELOADED -> {
                    if (_statusIsError.value) clearBanner()
                }
                ManualRefreshOutcome.IGNORED_IN_PROGRESS -> Unit
            }
        }
    }

    fun selectTab(tab: HirayaMainTab) {
        _activeTab.value = tab
    }

    fun selectDiscoveryTab(tab: DiscoveryTab) {
        _discoveryTab.value = tab
    }

    fun selectDiscoveryCategory(cat: DiscoveryCategory) {
        _discoveryCategory.value = cat
    }

    fun selectCountry(code: String) {
        _selectedCountry.value = code
    }

    fun selectCity(city: String) {
        _selectedCity.value = city
    }

    fun clearBanner() {
        _statusMessage.value = null
    }

    fun showBanner(message: String, isError: Boolean = false) {
        if (!isError) {
            _statusMessage.value = null
            _statusIsError.value = false
            return
        }
        _statusMessage.value = message
        _statusIsError.value = true
    }

    fun signInWithGoogle(activityContext: Context) {
        silentSignInJob?.cancel()
        silentSignInJob = null
        viewModelScope.launch {
            Log.i(AuthRepository.DIAG_TAG, "[Stage 1] MainViewModel.signInWithGoogle invoked (context=${activityContext.javaClass.name})")
            _isSigningIn.value = true
            when (val res = authRepo.signInWithGoogleInteractive(activityContext)) {
                is AuthResult.Success -> {
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 5] MainViewModel.signInWithGoogle -> Success(uid=${res.user.uid}, email=${res.user.email})")
                    showBanner("Signed in with Google!", isError = false)
                }
                is AuthResult.Cancelled -> {
                    val detail = res.reason?.takeIf { it.isNotBlank() } ?: "activity is cancelled by the user."
                    Log.w(AuthRepository.DIAG_TAG, "[Stage 8] MainViewModel.signInWithGoogle -> Cancelled(type=${res.type}, reason=$detail)")
                    showBanner(
                        "Google Sign-In did not complete [${res.type.ifBlank { "TYPE_USER_CANCELED" }}]: $detail " +
                            "If this happened right after selecting your account, verify the APK's SHA-1 matches Firebase Console.",
                        isError = true
                    )
                }
                is AuthResult.Error -> {
                    Log.e(AuthRepository.DIAG_TAG, "[Stage 8] MainViewModel.signInWithGoogle -> Error: ${res.message}")
                    showBanner(res.message, isError = true)
                }
            }
            _isSigningIn.value = false
        }
    }

    fun attemptSilentSignIn(activityContext: Context) {
        if (silentSignInJob?.isActive == true || _isSigningIn.value) return
        silentSignInJob = viewModelScope.launch {
            when (val res = authRepo.attemptSilentGoogleSignIn(activityContext)) {
                is AuthResult.Success ->
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 5-Silent] MainViewModel.attemptSilentSignIn -> Success(uid=${res.user.uid})")
                is AuthResult.Error -> {
                    Log.e(AuthRepository.DIAG_TAG, "[Stage 8-Silent] MainViewModel.attemptSilentSignIn -> Error: ${res.message}")
                    showBanner(res.message, isError = true)
                }
                is AuthResult.Cancelled ->
                    Log.d(AuthRepository.DIAG_TAG, "[Stage 8-Silent] MainViewModel.attemptSilentSignIn -> Cancelled(type=${res.type}, reason=${res.reason})")
                null -> Unit
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (_isSigningIn.value) return
        silentSignInJob?.cancel()
        silentSignInJob = null
        viewModelScope.launch {
            _isSigningIn.value = true
            clearBanner()
            try {
                when (val res = authRepo.signInWithEmail(email, password)) {
                    is AuthResult.Success -> {
                        if (authRepo.requiresEmailVerification(res.user)) {
                            showBanner("Please verify your email address to activate your account.", isError = false)
                        } else {
                            clearBanner()
                        }
                    }
                    is AuthResult.Error -> showBanner(res.message, isError = true)
                    is AuthResult.Cancelled -> showBanner("Sign-in cancelled.", isError = true)
                }
            } finally {
                _isSigningIn.value = false
            }
        }
    }

    fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
        gender: AuthGender,
        birthdateIso: String
    ) {
        if (_isSigningUp.value) return
        silentSignInJob?.cancel()
        silentSignInJob = null
        viewModelScope.launch {
            _isSigningUp.value = true
            clearBanner()
            try {
                when (val res = authRepo.signUpWithEmail(
                    email = email,
                    password = password,
                    displayName = displayName,
                    gender = gender,
                    birthdateIso = birthdateIso
                )) {
                    is AuthResult.Success -> {
                        startResendCooldown(60)
                        showBanner(
                            "Verification link sent to ${res.user.email ?: email.trim()}. Please verify your email to finish setup.",
                            isError = false
                        )
                    }
                    is AuthResult.Error -> showBanner(res.message, isError = true)
                    is AuthResult.Cancelled -> showBanner("Registration cancelled.", isError = true)
                }
            } finally {
                _isSigningUp.value = false
            }
        }
    }

    fun sendPasswordReset(email: String, onResult: (Result<Unit>) -> Unit = {}) {
        if (_isResettingPassword.value) return
        viewModelScope.launch {
            _isResettingPassword.value = true
            try {
                val res = authRepo.sendPasswordResetEmail(email)
                res.onSuccess {
                    showBanner(
                        "If an account exists for that email, a password reset link has been sent.",
                        isError = false
                    )
                }.onFailure { err ->
                    showBanner(err.message ?: "Unable to send password reset email.", isError = true)
                }
                onResult(res)
            } finally {
                _isResettingPassword.value = false
            }
        }
    }

    fun resendVerificationEmail() {
        if (_resendCooldownSeconds.value > 0 || _isCheckingVerification.value) return
        viewModelScope.launch {
            _isCheckingVerification.value = true
            try {
                authRepo.resendVerificationEmail()
                    .onSuccess {
                        if (container.auth.currentUser?.isEmailVerified == true) {
                            _accountRefreshTick.value += 1
                            showBanner("Email verified! Creating your HIRAYA profile…", isError = false)
                        } else {
                            startResendCooldown(60)
                            showBanner("Verification email resent. Check your inbox and spam folder.", isError = false)
                        }
                    }
                    .onFailure { err ->
                        showBanner(err.message ?: "Unable to resend verification email.", isError = true)
                    }
            } finally {
                _isCheckingVerification.value = false
            }
        }
    }

    fun checkEmailVerificationAndContinue() {
        if (_isCheckingVerification.value) return
        viewModelScope.launch {
            _isCheckingVerification.value = true
            try {
                authRepo.reloadAndCheckEmailVerified()
                    .onSuccess { verified ->
                        if (verified) {
                            val currentUser = container.auth.currentUser
                            val draft = currentUser?.uid?.let { authRepo.readPendingSignupDraft(it) }
                            if (currentUser != null && draft != null) {
                                autoFinalizedDraftUids.add(currentUser.uid)
                                val derivedUsername = AuthValidation.deriveUsernameBase(
                                    displayName = draft.displayName,
                                    email = currentUser.email.orEmpty(),
                                    uid = currentUser.uid
                                )
                                val computedAge = AuthValidation.calculateAgeFromIso(draft.birthdateIso)
                                authRepo.completeProfile(
                                    displayName = draft.displayName,
                                    rawUsername = derivedUsername,
                                    gender = draft.gender,
                                    birthdateIso = draft.birthdateIso,
                                    age = computedAge,
                                    allowAutoUsernameSuffix = true
                                ).onSuccess { created ->
                                    showBanner(
                                        "Welcome to HIRAYA, ${created.displayName}! ID: ${created.resolvedHirayaId}",
                                        isError = false
                                    )
                                    _accountRefreshTick.value += 1
                                }.onFailure { err ->
                                    showBanner(
                                        err.message ?: "Email verified! Complete your profile details below.",
                                        isError = true
                                    )
                                    _accountRefreshTick.value += 1
                                }
                            } else {
                                clearBanner()
                                _accountRefreshTick.value += 1
                            }
                        } else {
                            showBanner(
                                "Your email isn't verified yet. Open the link in your inbox, then tap again.",
                                isError = true
                            )
                        }
                    }
                    .onFailure { err ->
                        showBanner(err.message ?: "Unable to check verification status.", isError = true)
                    }
            } finally {
                _isCheckingVerification.value = false
            }
        }
    }

    private fun autoFinalizePendingDraft(email: String, draft: PendingSignupDraft) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val derivedUsername = AuthValidation.deriveUsernameBase(
                    displayName = draft.displayName,
                    email = email,
                    uid = draft.uid
                )
                val computedAge = AuthValidation.calculateAgeFromIso(draft.birthdateIso)
                authRepo.completeProfile(
                    displayName = draft.displayName,
                    rawUsername = derivedUsername,
                    gender = draft.gender,
                    birthdateIso = draft.birthdateIso,
                    age = computedAge,
                    allowAutoUsernameSuffix = true
                ).onSuccess { created ->
                    showBanner(
                        "Welcome to HIRAYA, ${created.displayName}! ID: ${created.resolvedHirayaId}",
                        isError = false
                    )
                }.onFailure { err ->
                    Log.w(AuthRepository.DIAG_TAG, "[Stage 7-Auto] Auto-finalize deferred to CompleteProfileScreen: ${err.message}")
                    showBanner(
                        err.message ?: AuthRepository.REGISTRATION_UNAVAILABLE_MESSAGE,
                        isError = true
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun startResendCooldown(seconds: Int) {
        resendCooldownJob?.cancel()
        resendCooldownJob = viewModelScope.launch {
            for (remaining in seconds downTo 1) {
                _resendCooldownSeconds.value = remaining
                delay(1_000L)
            }
            _resendCooldownSeconds.value = 0
        }
    }

    fun readPendingSignupDraft(uid: String): PendingSignupDraft? =
        authRepo.readPendingSignupDraft(uid)

    fun completeProfile(
        displayName: String,
        username: String,
        bigoId: String,
        avatarUri: Uri?,
        bio: String,
        country: String,
        city: String,
        gender: String = "",
        birthdateIso: String = "",
        age: Int? = null
    ) {
        viewModelScope.launch {
            Log.i(AuthRepository.DIAG_TAG, "[Stage 7] MainViewModel.completeProfile started (username=$username, hasAvatar=${avatarUri != null})")
            _isBusy.value = true
            try {
                val avatarDataUrl = if (avatarUri != null) {
                    mediaUploadRepo.uploadImageOrCompressFallback(
                        uri = avatarUri,
                        folder = "hiraya/avatars",
                        maxWidth = 420,
                        maxHeight = 420,
                        maxDataUrlLength = ImageUtils.MAX_AVATAR_LEN
                    ).getOrElse { err ->
                        Log.e(AuthRepository.DIAG_TAG, "[Stage 7] Avatar upload/compression failed: class=${err.javaClass.name}, msg=${err.message}", err)
                        showBanner(err.message ?: "Avatar image invalid (${err.javaClass.simpleName})", isError = true)
                        return@launch
                    }
                } else {
                    ""
                }

                authRepo.completeProfile(
                    displayName = displayName,
                    rawUsername = username,
                    rawBigoId = bigoId,
                    profilePictureDataUrl = avatarDataUrl,
                    bio = bio,
                    country = country,
                    city = city,
                    gender = gender,
                    birthdateIso = birthdateIso,
                    age = age
                ).onSuccess {
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 7] MainViewModel.completeProfile succeeded: uid=${it.uid}, username=${it.username}, id=${it.resolvedHirayaId}")
                    showBanner("Welcome to HIRAYA, ${it.displayName}!", isError = false)
                }.onFailure { err ->
                    Log.e(AuthRepository.DIAG_TAG, "[Stage 7] MainViewModel.completeProfile failed: class=${err.javaClass.name}, msg=${err.message}", err)
                    showBanner(err.message ?: "Profile creation failed (${err.javaClass.simpleName}).", isError = true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun enterDebugGuestMode() {
        if (!BuildConfig.DEBUG) return
        silentSignInJob?.cancel()
        silentSignInJob = null
        _guestMembers.value = DebugGuestPreviewData.sampleMembers()
        _guestRooms.value = DebugGuestPreviewData.sampleLiveRooms()
        _guestSeatsByRoom.value = DebugGuestPreviewData.sampleSeatsByRoom()
        _guestRoomMessagesByRoom.value = DebugGuestPreviewData.sampleRoomMessagesByRoom()
        _guestFollows.value = DebugGuestPreviewData.sampleFollows()
        _guestMediaPosts.value = DebugGuestPreviewData.sampleMediaPosts()
        _guestPostComments.value = DebugGuestPreviewData.samplePostComments()
        _guestGroupMessages.value = DebugGuestPreviewData.sampleGroupMessages()
        val (convs, dmMap) = DebugGuestPreviewData.sampleConversations()
        _guestConversations.value = convs
        _guestDirectMessages.value = dmMap
        _guestAnnouncements.value = DebugGuestPreviewData.sampleAnnouncements()
        _guestNotifications.value = DebugGuestPreviewData.sampleNotifications()
        _guestWallet.value = DebugGuestPreviewData.sampleWallet()
        _guestWalletTransactions.value = DebugGuestPreviewData.sampleWalletTransactions()
        _guestGiftTransactions.value = DebugGuestPreviewData.sampleGiftTransactions()
        _guestUserMissions.value = DebugGuestPreviewData.sampleUserMissions()
        _guestPkBattles.value = DebugGuestPreviewData.samplePkBattles()
        _guestRoomTaskConfig.value = DebugGuestPreviewData.sampleRoomTaskConfig()
        _guestRoomTaskCycles.value = DebugGuestPreviewData.sampleRoomTaskCyclesByRoom()
        _guestRoomTaskContributors.value = DebugGuestPreviewData.sampleRoomContributorsByRoom()
        _guestRoomTaskClaims.value = emptyMap()
        _guestInventory.value = DebugGuestPreviewData.sampleInventory()
        _guestRewardHistory.value = DebugGuestPreviewData.sampleRewardHistory()
        _guestAuditLogs.value = DebugGuestPreviewData.sampleAuditLogs()
        _guestRankingSnapshots.value = DebugGuestPreviewData.sampleRankingSnapshots()
        _guestRankingBadges.value = DebugGuestPreviewData.sampleRankingBadges()
        _activeTab.value = HirayaMainTab.LIVE
        _debugGuestAccount.value = DebugGuestPreviewData.createGuestAccount()
        showBanner("Debug Guest session active. Previewing internal screens.", isError = false)
    }

    fun signOut() {
        viewModelScope.launch {
            if (container.isLiveKitInitialized()) {
                liveKitController.disconnect()
            }
            _activeRoomId.value = null
            _minimizedRoomId.value = null
            _selectedConversationId.value = null
            _debugGuestAccount.value = null
            _guestRooms.value = emptyList()
            _guestSeatsByRoom.value = emptyMap()
            _guestRoomMessagesByRoom.value = emptyMap()
            _localSeatReactionsByRoom.value = emptyMap()
            _localMediaStatesByRoom.value = emptyMap()
            _localYouTubeByRoom.value = emptyMap()
            _guestMediaPosts.value = emptyList()
            _guestPostComments.value = emptyMap()
            _guestGroupMessages.value = emptyList()
            _guestConversations.value = emptyList()
            _guestDirectMessages.value = emptyMap()
            _guestRoomTaskCycles.value = emptyMap()
            _guestRoomTaskContributors.value = emptyMap()
            _guestRoomTaskClaims.value = emptyMap()
            _guestInventory.value = emptyList()
            _guestRewardHistory.value = emptyList()
            _guestAuditLogs.value = emptyList()
            _guestRankingSnapshots.value = emptyList()
            _guestRankingBadges.value = emptyList()
            _milestoneCelebration.value = null
            _mysteryPackReveal.value = null
            authRepo.signOut()
        }
    }

    fun syncFcmTokenOnLaunch(pushEnabled: Boolean? = null) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) return
        viewModelScope.launch {
            authRepo.syncFcmToken(acc.uid, pushEnabled)
        }
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            _debugGuestAccount.update { current ->
                current?.copy(notificationPrefs = current.notificationPrefs.copy(pushEnabled = enabled))
            }
            showBanner(
                if (enabled) "Push notifications enabled (Debug Guest)." else "Push notifications paused (Debug Guest).",
                isError = false
            )
            return
        }
        viewModelScope.launch {
            authRepo.syncFcmToken(acc.uid, pushEnabled = enabled)
                .onSuccess {
                    showBanner(
                        if (enabled) "Push notifications enabled." else "Push notifications paused.",
                        isError = false
                    )
                }
                .onFailure { showBanner(it.message ?: "Unable to update push setting.", isError = true) }
        }
    }

    fun setAppInForeground(inForeground: Boolean) {
        _isAppInForeground.value = inForeground
    }

    fun handleNotificationIntent(linkSection: String?, linkTargetId: String?) {
        if (linkSection.isNullOrBlank()) return
        if (currentAccount.value == null) {
            _pendingNotificationDeepLink.value = linkSection to linkTargetId.orEmpty()
            return
        }
        when (linkSection) {
            "messages" -> {
                _activeTab.value = HirayaMainTab.CHATS
                _selectedConversationId.value = linkTargetId?.takeIf { it.isNotBlank() }
            }
            "live" -> {
                _activeTab.value = HirayaMainTab.LIVE
                if (!linkTargetId.isNullOrBlank()) {
                    if (enterRoom(linkTargetId)) {
                        _pendingRoomNavigationId.value = linkTargetId
                    }
                }
            }
            "feed" -> _activeTab.value = HirayaMainTab.FEED
            "profile" -> {
                val myUid = currentAccount.value?.uid
                if (!linkTargetId.isNullOrBlank() && linkTargetId != myUid) {
                    _pendingProfileInspectionUid.value = linkTargetId
                } else {
                    _activeTab.value = HirayaMainTab.ME
                }
            }
        }
    }

    fun consumePendingRoomNavigation() {
        _pendingRoomNavigationId.value = null
    }

    fun consumePendingProfileInspection() {
        _pendingProfileInspectionUid.value = null
    }

    fun detectCurrentCity(applyCountryFilter: Boolean = false, silent: Boolean = false) {
        if (_isDetectingLocation.value) return
        viewModelScope.launch {
            _isDetectingLocation.value = true
            try {
                LocationHelper.detectCurrentCity(getApplication(), preferCachedFirst = silent)
                    .onSuccess { loc ->
                        _locationErrorKind.value = null
                        _selectedCity.value = loc.city
                        _detectedCountryLabel.value = loc.country
                        if (applyCountryFilter) {
                            val matchedId = HirayaExploreCountries.resolveOptionId(loc.countryCode, loc.country)
                            _selectedCountry.value = matchedId
                        }
                        val acc = currentAccount.value
                        if (acc != null) {
                            if (isGuestAccount(acc)) {
                                _debugGuestAccount.update {
                                    it?.copy(city = loc.city, country = loc.country)
                                }
                            } else if (acc.city != loc.city || acc.country != loc.country) {
                                launch {
                                    communityRepo.updateUserLocation(loc.city, loc.country)
                                }
                            }
                        }
                        if (!silent) {
                            showBanner(
                                "Location updated: ${loc.city}, ${loc.country}",
                                isError = false
                            )
                        }
                    }
                    .onFailure { err ->
                        val kind = (err as? LocationDetectionException)?.kind ?: LocationErrorKind.UNAVAILABLE
                        _locationErrorKind.value = kind
                        if (!silent) {
                            showBanner(
                                err.message ?: "Could not detect GPS location. Choose a city below.",
                                isError = true
                            )
                        }
                    }
            } finally {
                _isDetectingLocation.value = false
            }
        }
    }

    fun enterRoom(roomId: String): Boolean {
        val acc = currentAccount.value ?: return false
        if (!requireOnlineForAction(acc)) return false
        val activeHostedRoom = liveRooms.value.firstOrNull { it.isActive && it.hostUid == acc.uid }
            ?: activeRoom.value?.takeIf { it.isActive && it.hostUid == acc.uid }
            ?: _optimisticRoom.value?.takeIf { it.isActive && it.hostUid == acc.uid }
        if (activeHostedRoom != null && activeHostedRoom.id != roomId) {
            val isHostedRoomActiveInSession = _activeRoomId.value == activeHostedRoom.id ||
                _minimizedRoomId.value == activeHostedRoom.id
            if (isHostedRoomActiveInSession) {
                showBanner(
                    "You are currently live hosting. End your live stream before joining another live room.",
                    isError = true
                )
                return false
            }
            if (!isGuestAccount(acc)) {
                viewModelScope.launch { liveRepo.endLiveRoom(activeHostedRoom.id) }
            }
        }
        val prevRoomId = _activeRoomId.value
        if (!prevRoomId.isNullOrBlank() && prevRoomId != roomId) {
            _localSeatReactionsByRoom.update { it - prevRoomId }
            _localMediaStatesByRoom.update { it - prevRoomId }
            _localYouTubeByRoom.update { it - prevRoomId }
        }
        val knownRoom = liveRooms.value.firstOrNull { it.id == roomId }
        if (knownRoom != null) {
            _optimisticRoom.value = knownRoom
        } else if (_optimisticRoom.value?.id != roomId) {
            _optimisticRoom.value = null
        }
        _activeRoomId.value = roomId
        _minimizedRoomId.value = null
        _contributorsLimit.value = 25
        _milestoneCelebration.value = null
        inspectedRoomIdFlow.value = roomId
        if (isGuestAccount(acc)) return true
        val initialCachedSeats = liveRepo.getCachedSeats(roomId).orEmpty()
        if (initialCachedSeats.isEmpty()) {
            liveRepo.prefetchSeatsForRooms(listOf(roomId), forceRefresh = true)
        }
        viewModelScope.launch {
            launch(Dispatchers.Default) { liveKitController.prewarm() }
            if (!prevRoomId.isNullOrBlank() && prevRoomId != roomId) {
                launch {
                    withContext(NonCancellable) {
                        liveRepo.removeUserFromAllSeatsInRoom(prevRoomId, acc.uid)
                        liveRepo.leaveViewer(prevRoomId, acc.uid)
                    }
                }
            }
            if (knownRoom != null && _activeRoomId.value == roomId) {
                if (initialCachedSeats.isNotEmpty()) {
                    liveKitController.updateRoomSeats(knownRoom.id, initialCachedSeats)
                }
                val joinPolicy = LiveRoomStageCoordinator.resolveInitialJoinMediaPolicy(
                    room = knownRoom,
                    localUid = acc.uid,
                    cachedSeats = initialCachedSeats,
                    initialHostMedia = _hostInitialMediaByRoom.value[knownRoom.id]
                )
                if (knownRoom.hostUid != acc.uid || joinPolicy.canPublish) {
                    launch {
                        liveKitController.connectToRoom(
                            roomId = knownRoom.id,
                            hostUid = knownRoom.hostUid,
                            localUid = acc.uid,
                            canPublish = joinPolicy.canPublish,
                            cameraEnabled = joinPolicy.cameraEnabled,
                            micEnabled = joinPolicy.micEnabled,
                            useFrontCamera = joinPolicy.useFrontCamera
                        )
                    }
                }
            } else if (knownRoom == null) {
                launch {
                    val fetched = liveRepo.fetchRoomOnceResult(roomId).getOrNull()
                    if (fetched != null) {
                        if (_optimisticRoom.value == null && _activeRoomId.value == roomId) {
                            _optimisticRoom.value = fetched
                        }
                        if (_activeRoomId.value == roomId) {
                            val cachedOrLatestSeats = liveRepo.getCachedSeats(roomId).orEmpty()
                            val joinPolicy = LiveRoomStageCoordinator.resolveInitialJoinMediaPolicy(
                                room = fetched,
                                localUid = acc.uid,
                                cachedSeats = cachedOrLatestSeats,
                                initialHostMedia = _hostInitialMediaByRoom.value[fetched.id]
                            )
                            if (fetched.hostUid != acc.uid || joinPolicy.canPublish) {
                                liveKitController.connectToRoom(
                                    roomId = fetched.id,
                                    hostUid = fetched.hostUid,
                                    localUid = acc.uid,
                                    canPublish = joinPolicy.canPublish,
                                    cameraEnabled = joinPolicy.cameraEnabled,
                                    micEnabled = joinPolicy.micEnabled,
                                    useFrontCamera = joinPolicy.useFrontCamera
                                )
                            }
                        }
                    }
                }
            }
            liveRepo.joinViewer(roomId, acc)
        }
        return true
    }

    suspend fun refreshRoomFromServer(roomId: String): Result<LiveRoom?> {
        if (roomId.isBlank()) return Result.success(null)
        val acc = currentAccount.value
        if (isGuestAccount(acc)) {
            return Result.success(_guestRooms.value.firstOrNull { it.id == roomId })
        }
        val res = liveRepo.fetchRoomOnceResult(roomId)
        res.onSuccess { remote ->
            if (remote != null) {
                _optimisticRoom.value = remote
            }
        }
        return res
    }

    fun minimizeRoom() {
        val current = _activeRoomId.value
        if (!current.isNullOrBlank()) {
            _minimizedRoomId.value = current
            _activeRoomId.value = null
        }
    }

    fun restoreMinimizedRoom() {
        val min = _minimizedRoomId.value
        if (!min.isNullOrBlank()) {
            val knownRoom = liveRooms.value.firstOrNull { it.id == min }
            if (knownRoom != null) {
                _optimisticRoom.value = knownRoom
            }
            _activeRoomId.value = min
            _minimizedRoomId.value = null
            if (!isGuestAccount(currentAccount.value)) {
                liveRepo.prefetchSeatsForRooms(listOf(min), forceRefresh = true)
            }
        }
    }

    fun handleObservedRoomEnded(roomId: String) {
        if (roomId.isBlank()) return
        val acc = currentAccount.value
        val uid = acc?.uid
        if (_activeRoomId.value == roomId || _minimizedRoomId.value == roomId) {
            if (container.isLiveKitInitialized()) {
                liveKitController.disconnect()
            }
        }
        if (_minimizedRoomId.value == roomId) {
            _minimizedRoomId.value = null
        }
        if (_optimisticRoom.value?.id == roomId) {
            _optimisticRoom.value = null
        }
        _localSeatReactionsByRoom.update { it - roomId }
        _localMediaStatesByRoom.update { it - roomId }
        _localYouTubeByRoom.update { it - roomId }
        liveRepo.clearRoomSeatsCache(roomId)
        if (isGuestAccount(acc)) {
            if (!uid.isNullOrBlank()) {
                _guestSeatsByRoom.update { map ->
                    val current = map[roomId].orEmpty().filterNot { it.uid == uid }
                    map + (roomId to current)
                }
            }
            return
        }
        if (!uid.isNullOrBlank()) {
            viewModelScope.launch {
                withContext(NonCancellable) {
                    liveRepo.removeUserFromAllSeatsInRoom(roomId, uid)
                    liveRepo.leaveViewer(roomId, uid)
                }
            }
        }
    }

    fun leaveActiveOrMinimizedRoom() {
        val roomId = _activeRoomId.value ?: _minimizedRoomId.value
        val acc = currentAccount.value
        val uid = acc?.uid
        if (container.isLiveKitInitialized()) {
            liveKitController.disconnect()
        }
        _activeRoomId.value = null
        _minimizedRoomId.value = null
        if (!roomId.isNullOrBlank() && _optimisticRoom.value?.id == roomId) {
            _optimisticRoom.value = null
        }
        if (!roomId.isNullOrBlank()) {
            _localSeatReactionsByRoom.update { it - roomId }
            _localMediaStatesByRoom.update { it - roomId }
            _localYouTubeByRoom.update { it - roomId }
        }
        if (isGuestAccount(acc)) {
            if (!roomId.isNullOrBlank() && !uid.isNullOrBlank()) {
                _guestSeatsByRoom.update { map ->
                    val current = map[roomId].orEmpty().filterNot { it.uid == uid }
                    map + (roomId to current)
                }
            }
            return
        }
        if (!roomId.isNullOrBlank() && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                withContext(NonCancellable) {
                    liveRepo.removeUserFromAllSeatsInRoom(roomId, uid)
                    liveRepo.leaveViewer(roomId, uid)
                }
            }
        }
    }

    fun connectLiveKitForRoom(
        room: LiveRoom,
        canPublish: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        useFrontCamera: Boolean = true
    ) {
        val acc = currentAccount.value ?: return
        if (!isGuestAccount(acc) && !networkState.value.canExecuteOnlineAction) return
        viewModelScope.launch {
            liveKitController.connectToRoom(
                roomId = room.id,
                hostUid = room.hostUid,
                localUid = acc.uid,
                canPublish = canPublish,
                cameraEnabled = cameraEnabled,
                micEnabled = micEnabled,
                useFrontCamera = useFrontCamera,
                forceRetry = false
            )
        }
    }

    fun retryLiveKitConnection(
        room: LiveRoom,
        canPublish: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        useFrontCamera: Boolean = true
    ) {
        val acc = currentAccount.value ?: return
        if (!isGuestAccount(acc) && !networkState.value.canExecuteOnlineAction) {
            notifyBlockedOfflineAction()
            return
        }
        if (liveKitController.isConnectingToRoom(room.id)) return
        viewModelScope.launch {
            liveKitController.connectToRoom(
                roomId = room.id,
                hostUid = room.hostUid,
                localUid = acc.uid,
                canPublish = canPublish,
                cameraEnabled = cameraEnabled,
                micEnabled = micEnabled,
                useFrontCamera = useFrontCamera,
                forceRetry = true
            )
        }
    }

    fun syncLiveKitControls(canPublish: Boolean, cameraEnabled: Boolean, micEnabled: Boolean) {
        viewModelScope.launch {
            liveKitController.syncMediaControls(canPublish, cameraEnabled, micEnabled)
        }
    }

    fun switchLiveKitCamera() {
        liveKitController.switchCamera()
    }

    fun markLiveKitFirstFrameRendered(roomId: String, uid: String) {
        if (container.isLiveKitInitialized()) {
            liveKitController.markFirstFrameRendered(roomId, uid)
        }
    }

    fun createLiveRoom(
        title: String,
        roomType: LiveRoomType,
        maxSeats: Int,
        accessMode: String,
        category: String,
        coverUri: Uri?,
        setupConfig: LiveRoomSetupConfig,
        initialMedia: HostInitialLiveMedia = HostInitialLiveMedia(),
        onRoomCreated: (String) -> Unit
    ) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        if (_isStartingLive.value) return
        viewModelScope.launch {
            com.example.core.PerformanceMetricTracker.beginSpan("go_live_total")
            if (!isGuestAccount(acc)) {
                launch(Dispatchers.Default) { liveKitController.prewarm() }
            }
            _isStartingLive.value = true
            try {
                val coverStartedNs = System.nanoTime()
                val coverDataUrl = if (coverUri != null) {
                    mediaUploadRepo.uploadImageOrCompressFallback(
                        uri = coverUri,
                        folder = "hiraya/live-covers",
                        maxWidth = 720,
                        maxHeight = 720,
                        maxDataUrlLength = ImageUtils.MAX_COVER_LEN
                    ).getOrElse {
                        com.example.core.PerformanceMetricTracker.clearSpan("go_live_total")
                        showBanner(it.message ?: "Cover image is too large.", isError = true)
                        return@launch
                    }.also {
                        val coverMs = ((System.nanoTime() - coverStartedNs) / 1_000_000L).coerceAtLeast(0L)
                        com.example.core.PerformanceMetricTracker.record(
                            category = "GO_LIVE",
                            name = "cover_upload",
                            durationMs = coverMs,
                            context = container.appContext
                        )
                    }
                } else {
                    ""
                }

                if (isGuestAccount(acc)) {
                    val roomId = "debug_guest_room_${System.currentTimeMillis()}"
                    val now = Timestamp.now()
                    val newRoom = LiveRoom(
                        id = roomId,
                        title = title.ifBlank { "${acc.displayName}'s Room" },
                        roomType = roomType.value,
                        hostUid = acc.uid,
                        hostName = acc.displayName,
                        hostAvatar = acc.profilePicture,
                        hostBigoId = acc.bigoId,
                        maxSeats = maxSeats,
                        accessMode = accessMode,
                        isActive = true,
                        coverUrl = coverDataUrl.ifBlank { "drawable://${setupConfig.backgroundId}" },
                        category = category,
                        setupConfig = setupConfig,
                        createdAt = now,
                        updatedAt = now
                    )
                    _guestRooms.update { listOf(newRoom) + it }
                    _hostInitialMediaByRoom.update { it + (roomId to initialMedia) }
                    _guestRoomMessagesByRoom.update { map ->
                        map + (roomId to listOf(
                            LiveRoomMessage(
                                id = "${roomId}_welcome",
                                roomId = roomId,
                                senderUid = acc.uid,
                                senderName = acc.displayName,
                                senderAvatar = acc.profilePicture,
                                senderRole = acc.familyRole,
                                text = "Debug Guest Live Stage started!",
                                type = "system",
                                createdAt = now
                            )
                        ))
                    }
                    enterRoom(roomId)
                    onRoomCreated(roomId)
                    return@launch
                }

                // Close any lingering stale live rooms owned by this host before opening a fresh room
                val staleHostedRoomIds = liveRooms.value
                    .asSequence()
                    .filter { it.isActive && it.hostUid == acc.uid }
                    .map { it.id }
                    .toList()
                if (staleHostedRoomIds.isNotEmpty()) {
                    launch {
                        staleHostedRoomIds.forEach { oldId ->
                            liveRepo.endLiveRoom(oldId)
                        }
                    }
                }

                val knownFollowerUids = follows.value
                    .asSequence()
                    .filter { it.targetUid == acc.uid }
                    .map { it.followerUid }
                    .distinct()
                    .toList()
                liveRepo.createLiveRoom(
                    account = acc,
                    title = title,
                    roomType = roomType,
                    maxSeats = maxSeats,
                    accessMode = accessMode,
                    category = category,
                    coverUrl = coverDataUrl,
                    setupConfig = setupConfig,
                    knownFollowerUids = knownFollowerUids
                ).onSuccess { createdRoom ->
                    _optimisticRoom.value = createdRoom
                    _hostInitialMediaByRoom.update { it + (createdRoom.id to initialMedia) }
                    _activeRoomId.value = createdRoom.id
                    _minimizedRoomId.value = null
                    _contributorsLimit.value = 25
                    _milestoneCelebration.value = null
                    inspectedRoomIdFlow.value = createdRoom.id
                    launch {
                        liveKitController.connectToRoom(
                            roomId = createdRoom.id,
                            hostUid = createdRoom.hostUid,
                            localUid = acc.uid,
                            canPublish = true,
                            cameraEnabled = !createdRoom.typeEnum.isVoiceOnly && initialMedia.cameraEnabled,
                            micEnabled = initialMedia.micEnabled,
                            useFrontCamera = initialMedia.useFrontCamera
                        )
                    }
                    launch { liveRepo.joinViewer(createdRoom.id, acc) }
                    com.example.core.PerformanceMetricTracker.peekSpanElapsedMs("go_live_total")?.let { navMs ->
                        com.example.core.PerformanceMetricTracker.record(
                            category = "GO_LIVE",
                            name = "go_live_navigate",
                            durationMs = navMs,
                            detail = "type=${createdRoom.roomType}",
                            context = container.appContext
                        )
                    }
                    onRoomCreated(createdRoom.id)
                }.onFailure { err ->
                    com.example.core.PerformanceMetricTracker.clearSpan("go_live_total")
                    showBanner(err.message ?: "Unable to start room.", isError = true)
                }
            } finally {
                _isStartingLive.value = false
            }
        }
    }

    fun endLiveRoom(roomId: String) {
        viewModelScope.launch {
            if (container.isLiveKitInitialized()) {
                liveKitController.disconnect()
            }
            if (_optimisticRoom.value?.id == roomId) {
                _optimisticRoom.value = null
            }
            _localSeatReactionsByRoom.update { it - roomId }
            _localMediaStatesByRoom.update { it - roomId }
            _localYouTubeByRoom.update { it - roomId }
            liveRepo.clearRoomSeatsCache(roomId)
            if (isDebugGuestActive) {
                _guestRooms.update { list -> list.filterNot { it.id == roomId } }
                _guestSeatsByRoom.update { it - roomId }
                if (_activeRoomId.value == roomId) _activeRoomId.value = null
                if (_minimizedRoomId.value == roomId) _minimizedRoomId.value = null
                showBanner("Debug Guest room ended.", isError = false)
                return@launch
            }
            liveRepo.endLiveRoom(roomId)
                .onSuccess {
                    if (_activeRoomId.value == roomId) _activeRoomId.value = null
                    if (_minimizedRoomId.value == roomId) _minimizedRoomId.value = null
                    showBanner("Live room ended.", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Failed to end room.", isError = true) }
        }
    }

    fun clearYouTubeError() {
        _youtubeError.value = null
    }

    private var youtubeSearchJob: kotlinx.coroutines.Job? = null
    private val youtubeSearchSeq = java.util.concurrent.atomic.AtomicLong(0L)
    @Volatile
    private var inFlightYouTubeQueryKey: String? = null
    @Volatile
    private var lastSucceededYouTubeQueryKey: String? = null

    fun searchYouTubeVideos(query: String) {
        executeYouTubeSearch(query = query, forceRefresh = false)
    }

    fun refreshYouTubeSearch(query: String) {
        executeYouTubeSearch(query = query, forceRefresh = true)
    }

    private fun executeYouTubeSearch(query: String, forceRefresh: Boolean) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            youtubeSearchJob?.cancel()
            youtubeSearchJob = null
            inFlightYouTubeQueryKey = null
            _isSearchingYoutube.value = false
            _youtubeError.value = if (trimmed.isEmpty()) null else "Enter at least 2 characters to search YouTube."
            return
        }
        val queryKey = trimmed.lowercase(java.util.Locale.ROOT)
        if (!forceRefresh) {
            if (inFlightYouTubeQueryKey == queryKey && youtubeSearchJob?.isActive == true) {
                return
            }
            if (lastSucceededYouTubeQueryKey == queryKey && _youtubeResults.value.isNotEmpty() && _youtubeError.value == null) {
                return
            }
        }
        if (!requireOnlineForAction()) {
            _youtubeError.value = OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE
            return
        }
        youtubeSearchJob?.cancel()
        val seq = youtubeSearchSeq.incrementAndGet()
        inFlightYouTubeQueryKey = queryKey
        _isSearchingYoutube.value = true
        _youtubeError.value = null
        youtubeSearchJob = viewModelScope.launch {
            try {
                val res = liveRepo.searchYouTubeVideos(trimmed, forceRefresh = forceRefresh)
                if (seq != youtubeSearchSeq.get()) return@launch
                res.onSuccess { items ->
                    _youtubeResults.value = items
                    _youtubeError.value = null
                    lastSucceededYouTubeQueryKey = queryKey
                }.onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    // Keep YouTube errors strictly scoped inside the YouTube sheet (no global red banner)
                    _youtubeError.value = err.message ?: "YouTube search failed."
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } finally {
                if (seq == youtubeSearchSeq.get()) {
                    inFlightYouTubeQueryKey = null
                    _isSearchingYoutube.value = false
                }
            }
        }
    }

    fun refreshStaleConnectionStates() {
        container.connectionManager.refreshStaleStates()
    }

    fun startRoomYouTubeVideo(roomId: String, video: YouTubeSearchResult) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        val room = activeRoom.value?.takeIf { it.id == roomId }
            ?: liveRooms.value.firstOrNull { it.id == roomId }
        if (room != null && room.hostUid != acc.uid) {
            showBanner("Only the room host can control YouTube playback.", isError = true)
            return
        }
        val cleanVideoId = video.videoId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(11)
        if (cleanVideoId.length != 11) {
            showBanner("Invalid YouTube video.", isError = true)
            return
        }
        val nowMs = System.currentTimeMillis()
        val state = LiveRoomYouTubeState(
            videoId = cleanVideoId,
            title = video.title.trim().ifBlank { "YouTube Video" }.take(160),
            channelTitle = video.channelTitle.trim().take(100),
            thumbnailUrl = video.thumbnailUrl.trim().take(512),
            startedByUid = acc.uid,
            isPlaying = true,
            startedAtMs = nowMs,
            positionMs = 0L,
            updatedAtMs = nowMs
        )
        if (isGuestAccount(acc)) {
            _guestRooms.update { rooms ->
                rooms.map { if (it.id == roomId) it.copy(youtubeVideo = state) else it }
            }
            showBanner("Watch Together: ${state.title}", isError = false)
            return
        }
        _localYouTubeByRoom.update { it + (roomId to state) }
        viewModelScope.launch {
            liveKitController.publishYouTubeState(roomId, state)
        }
    }

    fun syncRoomYouTubePlayback(roomId: String, isPlaying: Boolean, positionMs: Long) {
        val acc = currentAccount.value ?: return
        val room = activeRoom.value?.takeIf { it.id == roomId }
            ?: liveRooms.value.firstOrNull { it.id == roomId }
            ?: return
        if (room.hostUid != acc.uid) return
        val currentYt = room.youtubeVideo ?: return
        val clampedPos = positionMs.coerceIn(0L, 86_400_000L)
        val nowMs = System.currentTimeMillis()
        if (isGuestAccount(acc)) {
            _guestRooms.update { rooms ->
                rooms.map { r ->
                    if (r.id == roomId && r.youtubeVideo != null) {
                        r.copy(
                            youtubeVideo = r.youtubeVideo.copy(
                                isPlaying = isPlaying,
                                positionMs = clampedPos,
                                updatedAtMs = nowMs
                            )
                        )
                    } else r
                }
            }
            return
        }
        val syncedState = currentYt.copy(
            isPlaying = isPlaying,
            positionMs = clampedPos,
            updatedAtMs = nowMs
        )
        _localYouTubeByRoom.update { it + (roomId to syncedState) }
        viewModelScope.launch {
            liveKitController.publishYouTubeState(roomId, syncedState)
        }
    }

    fun stopRoomYouTubeVideo(roomId: String) {
        val acc = currentAccount.value ?: return
        val room = activeRoom.value?.takeIf { it.id == roomId }
            ?: liveRooms.value.firstOrNull { it.id == roomId }
        if (room != null && room.hostUid != acc.uid) {
            showBanner("Only the room host can close YouTube.", isError = true)
            return
        }
        if (isGuestAccount(acc)) {
            _guestRooms.update { rooms ->
                rooms.map { if (it.id == roomId) it.copy(youtubeVideo = null) else it }
            }
            return
        }
        _localYouTubeByRoom.update { it + (roomId to null) }
        viewModelScope.launch {
            liveKitController.publishYouTubeState(roomId, null)
        }
    }

    fun joinSeat(room: LiveRoom, seatIndex: Int, withCamera: Boolean) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        if (room.isInvitationMode && acc.uid != room.hostUid && acc.uid !in room.adminIds) {
            requestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video")
            return
        }
        if (isGuestAccount(acc)) {
            if (seatIndex in room.lockedSeats) {
                showBanner("Seat ${seatIndex + 1} is locked.", isError = true)
                return
            }
            val newSeat = LiveRoomSeat(
                id = seatIndex.toString(),
                roomId = room.id,
                seatIndex = seatIndex,
                uid = acc.uid,
                username = acc.username,
                displayName = acc.displayName,
                avatarUrl = acc.profilePicture,
                bigoId = acc.bigoId,
                familyRole = acc.familyRole,
                isCameraOn = withCamera,
                isMicOn = true,
                joinedAt = Timestamp.now()
            )
            _guestSeatsByRoom.update { map ->
                val others = map[room.id].orEmpty().filterNot { it.uid == acc.uid || it.seatIndex == seatIndex }
                map + (room.id to (others + newSeat).sortedBy { it.seatIndex })
            }
            recordGuestMicParticipation(room = room, uid = acc.uid, displayName = acc.displayName, avatarUrl = acc.profilePicture)
            return
        }
        val effectiveCam = withCamera && !room.typeEnum.isVoiceOnly
        val prevLocalRoomStates = _localMediaStatesByRoom.value[room.id]
        val optimisticJoinState = LiveParticipantMediaState(
            uid = acc.uid,
            roomId = room.id,
            seatIndex = seatIndex,
            isCameraOn = effectiveCam,
            isMicOn = true,
            displayName = acc.displayName,
            avatarUrl = acc.profilePicture,
            nonce = nextMediaStateNonce(),
            updatedAtMs = System.currentTimeMillis()
        )
        upsertLocalMediaState(optimisticJoinState)
        viewModelScope.launch {
            if (container.isLiveKitInitialized()) {
                launch { liveKitController.publishMediaState(optimisticJoinState) }
            }
            liveRepo.joinSeat(room, seatIndex, acc, isCameraOn = effectiveCam, isMicOn = true)
                .onSuccess {
                    liveRepo.removeSeatRequest(room.id, acc.uid)
                    recordLiveMicContribution(
                        room = room,
                        uid = acc.uid,
                        displayName = acc.displayName,
                        avatarUrl = acc.profilePicture
                    )
                }
                .onFailure { err ->
                    _localMediaStatesByRoom.update { map ->
                        if (prevLocalRoomStates == null) map - room.id else map + (room.id to prevLocalRoomStates)
                    }
                    if (container.isLiveKitInitialized()) {
                        launch {
                            liveKitController.publishMediaState(
                                optimisticJoinState.copy(
                                    seatIndex = LiveKitRoomController.SEAT_INDEX_LEFT,
                                    isCameraOn = false,
                                    isMicOn = false,
                                    nonce = nextMediaStateNonce(),
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                    showBanner(err.message ?: "Unable to take seat.", isError = true)
                }
        }
    }

    fun moveSeat(
        room: LiveRoom,
        fromSeatIndex: Int,
        toSeatIndex: Int,
        isCameraOn: Boolean,
        isMicOn: Boolean
    ) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        if (acc.uid == room.hostUid || fromSeatIndex == toSeatIndex) return
        if (toSeatIndex in room.lockedSeats) {
            showBanner("Seat ${toSeatIndex + 1} is locked.", isError = true)
            return
        }
        if (activeRoomSeats.value.any { it.seatIndex == toSeatIndex }) {
            showBanner("Seat ${toSeatIndex + 1} is already occupied.", isError = true)
            return
        }
        val effectiveCam = isCameraOn && !room.typeEnum.isVoiceOnly
        if (isGuestAccount(acc)) {
            val movedSeat = LiveRoomSeat(
                id = toSeatIndex.toString(),
                roomId = room.id,
                seatIndex = toSeatIndex,
                uid = acc.uid,
                username = acc.username,
                displayName = acc.displayName,
                avatarUrl = acc.profilePicture,
                bigoId = acc.bigoId,
                familyRole = acc.familyRole,
                isCameraOn = effectiveCam,
                isMicOn = isMicOn,
                joinedAt = Timestamp.now()
            )
            _guestSeatsByRoom.update { map ->
                val others = map[room.id].orEmpty().filterNot { it.uid == acc.uid || it.seatIndex == toSeatIndex }
                map + (room.id to (others + movedSeat).sortedBy { it.seatIndex })
            }
            return
        }
        val prevLocalRoomStates = _localMediaStatesByRoom.value[room.id]
        val optimisticMoveState = LiveParticipantMediaState(
            uid = acc.uid,
            roomId = room.id,
            seatIndex = toSeatIndex,
            isCameraOn = effectiveCam,
            isMicOn = isMicOn,
            displayName = acc.displayName,
            avatarUrl = acc.profilePicture,
            nonce = nextMediaStateNonce(),
            updatedAtMs = System.currentTimeMillis()
        )
        upsertLocalMediaState(optimisticMoveState)
        viewModelScope.launch {
            if (container.isLiveKitInitialized()) {
                launch { liveKitController.publishMediaState(optimisticMoveState) }
            }
            liveRepo.moveSeat(
                room = room,
                fromSeatIndex = fromSeatIndex,
                toSeatIndex = toSeatIndex,
                account = acc,
                isCameraOn = effectiveCam,
                isMicOn = isMicOn
            ).onFailure { err ->
                _localMediaStatesByRoom.update { map ->
                    if (prevLocalRoomStates == null) map - room.id else map + (room.id to prevLocalRoomStates)
                }
                if (container.isLiveKitInitialized()) {
                    launch {
                        liveKitController.publishMediaState(
                            optimisticMoveState.copy(
                                seatIndex = fromSeatIndex,
                                nonce = nextMediaStateNonce(),
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                }
                showBanner(err.message ?: "Unable to switch seat.", isError = true)
            }
        }
    }

    fun leaveSeat(roomId: String, seatIndex: Int) {
        if (isDebugGuestActive) {
            _guestSeatsByRoom.update { map ->
                val remaining = map[roomId].orEmpty().filterNot { it.seatIndex == seatIndex }
                map + (roomId to remaining)
            }
            return
        }
        val acc = currentAccount.value
        val departingUid = activeRoomSeats.value
            .firstOrNull { it.roomId == roomId && it.seatIndex == seatIndex }
            ?.uid
            ?.takeIf { it.isNotBlank() }
            ?: acc?.uid
        val leaveState = if (!departingUid.isNullOrBlank()) {
            LiveParticipantMediaState(
                uid = departingUid,
                roomId = roomId,
                seatIndex = LiveKitRoomController.SEAT_INDEX_LEFT,
                isCameraOn = false,
                isMicOn = false,
                nonce = nextMediaStateNonce(),
                updatedAtMs = System.currentTimeMillis(),
                isHostOverride = acc != null && acc.uid != departingUid
            )
        } else {
            null
        }
        val prevLocalRoomStates = _localMediaStatesByRoom.value[roomId]
        if (leaveState != null) {
            upsertLocalMediaState(leaveState)
        }
        viewModelScope.launch {
            if (leaveState != null && container.isLiveKitInitialized()) {
                launch { liveKitController.publishMediaState(leaveState) }
            }
            liveRepo.leaveSeat(roomId, seatIndex)
                .onSuccess {
                    if (leaveState != null) {
                        _localMediaStatesByRoom.update { map ->
                            val roomMap = map[roomId].orEmpty()
                            if (roomMap[leaveState.uid]?.nonce == leaveState.nonce) {
                                val nextRoomMap = roomMap - leaveState.uid
                                if (nextRoomMap.isEmpty()) map - roomId else map + (roomId to nextRoomMap)
                            } else {
                                map
                            }
                        }
                    }
                }
                .onFailure { err ->
                    _localMediaStatesByRoom.update { map ->
                        if (prevLocalRoomStates == null) map - roomId else map + (roomId to prevLocalRoomStates)
                    }
                    showBanner(err.message ?: "Unable to leave seat.", isError = true)
                }
        }
    }

    fun toggleSeatMedia(roomId: String, seat: LiveRoomSeat, cameraOn: Boolean, micOn: Boolean) {
        if (isDebugGuestActive) {
            _guestSeatsByRoom.update { map ->
                val updated = map[roomId].orEmpty().map {
                    if (it.seatIndex == seat.seatIndex) it.copy(isCameraOn = cameraOn, isMicOn = micOn) else it
                }
                map + (roomId to updated)
            }
            if (micOn) {
                val room = _guestRooms.value.firstOrNull { it.id == roomId }
                if (room != null) {
                    recordGuestMicParticipation(room, seat.uid, seat.displayName, seat.avatarUrl)
                }
            }
            return
        }
        val acc = currentAccount.value
        val mediaState = if (seat.uid.isNotBlank()) {
            LiveParticipantMediaState(
                uid = seat.uid,
                roomId = roomId,
                seatIndex = seat.seatIndex,
                isCameraOn = cameraOn,
                isMicOn = micOn,
                displayName = seat.displayName,
                avatarUrl = seat.avatarUrl,
                nonce = nextMediaStateNonce(),
                updatedAtMs = System.currentTimeMillis(),
                isHostOverride = acc != null && acc.uid != seat.uid
            )
        } else {
            null
        }
        if (mediaState != null) {
            upsertLocalMediaState(mediaState)
        }
        viewModelScope.launch {
            if (mediaState != null && container.isLiveKitInitialized()) {
                launch { liveKitController.publishMediaState(mediaState) }
            }
            liveRepo.toggleSeatMedia(roomId, seat.seatIndex, cameraOn, micOn)
                .onSuccess {
                    if (micOn) {
                        val room = activeRoom.value?.takeIf { it.id == roomId }
                            ?: liveRooms.value.firstOrNull { it.id == roomId }
                        if (room != null) {
                            recordLiveMicContribution(room, seat.uid, seat.displayName, seat.avatarUrl)
                        }
                    }
                }
                .onFailure { showBanner(it.message ?: "Unable to update media.", isError = true) }
        }
    }

    fun prewarmLiveStage() {
        viewModelScope.launch {
            launch(Dispatchers.Default) {
                runCatching { liveKitController.prewarm() }
            }
            launch(Dispatchers.IO) {
                runCatching { container.backendBridge.warmUpDns() }
            }
            launch(Dispatchers.IO) {
                runCatching { container.backendBridge.warmUpAuthToken() }
            }
        }
    }

    fun publishHostMediaState(room: LiveRoom, cameraOn: Boolean, micOn: Boolean) {
        val acc = currentAccount.value ?: return
        if (acc.uid != room.hostUid) return
        val effectiveCam = cameraOn && !room.typeEnum.isVoiceOnly
        val state = LiveParticipantMediaState(
            uid = acc.uid,
            roomId = room.id,
            seatIndex = LiveKitRoomController.SEAT_INDEX_HOST,
            isCameraOn = effectiveCam,
            isMicOn = micOn,
            displayName = acc.displayName,
            avatarUrl = acc.profilePicture,
            nonce = nextMediaStateNonce(),
            updatedAtMs = System.currentTimeMillis()
        )
        upsertLocalMediaState(state)
        if (!isGuestAccount(acc) && container.isLiveKitInitialized()) {
            viewModelScope.launch {
                liveKitController.publishMediaState(state)
            }
        }
    }

    private fun upsertLocalMediaState(state: LiveParticipantMediaState) {
        if (state.roomId.isBlank() || state.uid.isBlank()) return
        _localMediaStatesByRoom.update { byRoom ->
            val currentRoomMap = byRoom[state.roomId].orEmpty()
            val updatedRoomMap = if (state.seatIndex == LiveKitRoomController.SEAT_INDEX_LEFT) {
                currentRoomMap + (state.uid to state)
            } else {
                LiveKitRoomController.mergeMediaState(currentRoomMap, state)
            }
            byRoom + (state.roomId to updatedRoomMap)
        }
    }

    fun toggleSeatLock(room: LiveRoom, seatIndex: Int) {
        if (isDebugGuestActive) {
            _guestRooms.update { rooms ->
                rooms.map { r ->
                    if (r.id == room.id) {
                        val nextLocked = if (seatIndex in r.lockedSeats) r.lockedSeats - seatIndex else r.lockedSeats + seatIndex
                        r.copy(lockedSeats = nextLocked)
                    } else r
                }
            }
            return
        }
        viewModelScope.launch {
            liveRepo.toggleSeatLock(room, seatIndex)
                .onFailure { showBanner(it.message ?: "Unable to lock/unlock seat.", isError = true) }
        }
    }

    fun updateRoomSeatCount(room: LiveRoom, totalBoxes: Int) {
        val guestSeats = (totalBoxes - 1).coerceIn(3, 11)
        if (isDebugGuestActive) {
            _guestRooms.update { rooms ->
                rooms.map { r ->
                    if (r.id == room.id) {
                        r.copy(
                            maxSeats = guestSeats,
                            lockedSeats = r.lockedSeats.filter { it < guestSeats }
                        )
                    } else r
                }
            }
            _guestSeatsByRoom.update { map ->
                val current = map[room.id].orEmpty().filter { it.seatIndex < guestSeats }
                map + (room.id to current)
            }
            return
        }
        viewModelScope.launch {
            liveRepo.updateRoomSeatCount(room, guestSeats)
                .onFailure { showBanner(it.message ?: "Unable to update seat grid.", isError = true) }
        }
    }

    fun updateRoomSeatJoinMode(room: LiveRoom, seatJoinMode: String) {
        val normalized = if (seatJoinMode == "invitation") "invitation" else "open"
        if (isDebugGuestActive) {
            _guestRooms.update { rooms ->
                rooms.map { r ->
                    if (r.id == room.id) {
                        val nextCfg = (r.setupConfig ?: LiveRoomSetupConfig()).copy(seatJoinMode = normalized)
                        r.copy(setupConfig = nextCfg)
                    } else r
                }
            }
            showBanner(
                if (normalized == "invitation") "Invitation Mode enabled (Host/Admin approval required)."
                else "Open Mode enabled (Viewers can join open seats directly).",
                isError = false
            )
            return
        }
        viewModelScope.launch {
            liveRepo.updateRoomSeatJoinMode(room, normalized)
                .onSuccess {
                    showBanner(
                        if (normalized == "invitation") "Invitation Mode enabled (Host/Admin approval required)."
                        else "Open Mode enabled (Viewers can join open seats directly).",
                        isError = false
                    )
                }
                .onFailure { showBanner(it.message ?: "Unable to change seat join mode.", isError = true) }
        }
    }

    fun updateRoomSetupConfig(room: LiveRoom, setupConfig: LiveRoomSetupConfig) {
        if (isDebugGuestActive) {
            _guestRooms.update { rooms ->
                rooms.map { r ->
                    if (r.id == room.id) {
                        val updatedCover = if (r.coverUrl.startsWith("drawable://")) {
                            "drawable://${setupConfig.backgroundId}"
                        } else {
                            r.coverUrl
                        }
                        r.copy(setupConfig = setupConfig, coverUrl = updatedCover)
                    } else r
                }
            }
            return
        }
        viewModelScope.launch {
            liveRepo.updateRoomSetupConfig(room, setupConfig)
                .onFailure { showBanner(it.message ?: "Unable to update room theme.", isError = true) }
        }
    }

    fun approveSeatRequest(room: LiveRoom, request: LiveSeatRequest) {
        val acc = currentAccount.value ?: return
        if (acc.uid != room.hostUid && acc.uid !in room.adminIds) {
            showBanner("Only Host or Room Admin can approve seat requests.", isError = true)
            return
        }
        val currentSeats = activeRoomSeats.value
        val existingGuestSeat = currentSeats.firstOrNull { it.uid == request.uid }
        val openSeatIdx = existingGuestSeat?.seatIndex ?: (0 until room.maxSeats).firstOrNull { idx ->
            idx !in room.lockedSeats && currentSeats.none { it.seatIndex == idx }
        }
        if (openSeatIdx == null) {
            showBanner("No unlocked empty seat available.", isError = true)
            return
        }
        val enableCam = request.requestMode == "video" && !room.typeEnum.isVoiceOnly
        if (isGuestAccount(acc)) {
            val newSeat = LiveRoomSeat(
                id = openSeatIdx.toString(),
                roomId = room.id,
                seatIndex = openSeatIdx,
                uid = request.uid,
                username = request.username.ifBlank { "guest" },
                displayName = request.displayName.ifBlank { "Guest" },
                avatarUrl = request.avatarUrl,
                isCameraOn = enableCam,
                isMicOn = true,
                joinedAt = Timestamp.now()
            )
            _guestSeatsByRoom.update { map ->
                val others = map[room.id].orEmpty().filterNot { it.uid == request.uid || it.seatIndex == openSeatIdx }
                map + (room.id to (others + newSeat).sortedBy { it.seatIndex })
            }
            recordGuestMicParticipation(room, request.uid, request.displayName, request.avatarUrl)
            showBanner("Approved ${request.displayName} to Seat ${openSeatIdx + 1}!", isError = false)
            return
        }
        viewModelScope.launch {
            liveRepo.approveSeatRequest(room, request, openSeatIdx, withCamera = enableCam)
                .onSuccess {
                    recordLiveMicContribution(room, request.uid, request.displayName, request.avatarUrl)
                    showBanner("Approved ${request.displayName} to Seat ${openSeatIdx + 1}!", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Unable to approve seat request.", isError = true) }
        }
    }

    fun declineSeatRequest(roomId: String, request: LiveSeatRequest) {
        if (isDebugGuestActive) {
            showBanner("Declined ${request.displayName}'s seat request.", isError = false)
            return
        }
        viewModelScope.launch {
            liveRepo.removeSeatRequest(roomId, request.uid)
            showBanner("Declined ${request.displayName}'s seat request.", isError = false)
        }
    }

    fun requestSeat(roomId: String, mode: String) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            showBanner("Seat request sent (Debug Guest preview)!", isError = false)
            return
        }
        if (!requireOnlineForAction(acc)) return
        viewModelScope.launch {
            liveRepo.requestSeat(roomId, acc, mode)
                .onSuccess { showBanner("Seat request sent! Waiting for Host or Admin approval.", isError = false) }
                .onFailure { showBanner(it.message ?: "Unable to send seat request.", isError = true) }
        }
    }

    fun sendRoomChat(roomId: String, text: String) {
        sendRoomChatWithCallback(roomId = roomId, text = text)
    }

    fun sendRoomChatWithCallback(
        roomId: String,
        text: String,
        clientMessageId: String? = null,
        onSent: () -> Unit = {}
    ) {
        val acc = currentAccount.value ?: return
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        if (isGuestAccount(acc)) {
            val msg = LiveRoomMessage(
                id = "guest_rm_${System.currentTimeMillis()}",
                roomId = roomId,
                senderUid = acc.uid,
                senderName = acc.displayName,
                senderAvatar = acc.profilePicture,
                senderRole = acc.familyRole,
                text = trimmed,
                type = "chat",
                createdAt = Timestamp.now()
            )
            _guestRoomMessagesByRoom.update { map ->
                map + (roomId to (map[roomId].orEmpty() + msg))
            }
            onSent()
            return
        }
        if (!requireOnlineForAction(acc)) return
        val tracking = messageDeliveryCoordinator.beginSend(
            channelType = MessageChannelType.LIVE_ROOM,
            targetId = roomId,
            text = trimmed,
            existingClientMessageId = clientMessageId
        ) ?: return
        viewModelScope.launch {
            liveRepo.sendRoomMessage(roomId, acc, trimmed, clientMessageId = tracking.clientMessageId)
                .onSuccess {
                    messageDeliveryCoordinator.markSent(tracking.clientMessageId)
                    onSent()
                }
                .onFailure { err ->
                    val reason = err.message ?: "Could not send message."
                    messageDeliveryCoordinator.markFailed(tracking.clientMessageId, reason)
                    showBanner(reason, isError = true)
                }
        }
    }

    private fun nextSeatReactionNonce(): Long {
        while (true) {
            val prev = lastSeatReactionNonce.get()
            val next = maxOf(System.currentTimeMillis().coerceAtLeast(1L), prev + 1L)
            if (lastSeatReactionNonce.compareAndSet(prev, next)) return next
        }
    }

    private fun nextMediaStateNonce(): Long {
        while (true) {
            val prev = lastMediaStateNonce.get()
            val next = maxOf(System.currentTimeMillis().coerceAtLeast(1L), prev + 1L)
            if (lastMediaStateNonce.compareAndSet(prev, next)) return next
        }
    }

    fun sendSeatReaction(room: LiveRoom, emojiId: String) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        val preset = resolveSeatEmojiPreset(emojiId) ?: return
        if (room.maxSeats <= 0) {
            showBanner("Seat emojis appear on stage seat boxes in Multi-Guest & Voice rooms.", isError = false)
            return
        }
        val seatIndex = when {
            acc.uid == room.hostUid -> -1
            else -> activeRoomSeats.value.firstOrNull { it.roomId == room.id && it.uid == acc.uid }?.seatIndex
        }
        if (seatIndex == null) {
            showBanner("Join a seat on stage first to pop ${preset.label} on your seat box.", isError = false)
            return
        }
        val fallbackName = if (isGuestAccount(acc)) "Guest" else "Member"
        val reaction = LiveSeatReaction(
            uid = acc.uid,
            roomId = room.id,
            seatIndex = seatIndex,
            emojiId = preset.id,
            displayName = acc.displayName.trim().ifBlank { acc.username.ifBlank { fallbackName } }.take(60),
            nonce = nextSeatReactionNonce(),
            updatedAt = Timestamp.now()
        )
        _localSeatReactionsByRoom.update { map ->
            val others = map[room.id].orEmpty().filterNot { it.uid == acc.uid }
            map + (room.id to (others + reaction))
        }
        if (isGuestAccount(acc)) return
        viewModelScope.launch {
            liveKitController.publishSeatReaction(reaction)
        }
    }

    fun recordRoomWatchMinute() {
        val acc = currentAccount.value ?: return
        val uid = acc.uid
        economyRepo.recordWatchMinute(uid)
        _watchMinutesToday.value = economyRepo.getWatchMinutesToday(uid)
        val roomId = _activeRoomId.value ?: return
        val room = activeRoom.value?.takeIf { it.id == roomId }
            ?: liveRooms.value.firstOrNull { it.id == roomId }
        if (room != null && !room.isActive) return
        viewModelScope.launch {
            rankingRepo.emitWatchMinuteTelemetry(roomId, uid)
            if (!isGuestAccount(acc)) {
                liveRepo.heartbeatViewer(roomId, uid)
            }
        }
    }

    fun recordRoomHeartInteraction(roomId: String) {
        val acc = currentAccount.value ?: return
        if (!isGuestAccount(acc) && !networkState.value.canExecuteOnlineAction) {
            notifyBlockedOfflineAction()
            return
        }
        val room = activeRoom.value?.takeIf { it.id == roomId }
            ?: liveRooms.value.firstOrNull { it.id == roomId }
        if (room != null && !room.isActive) return
        val maxPerMinute = rankingRulesConfig.value.roomRankWeights.spamInteractionCapPerMinute
        viewModelScope.launch {
            rankingRepo.emitHeartInteractionTelemetry(roomId, acc.uid, maxPerMinute)
        }
        if (isGuestAccount(acc)) {
            val bursts = rankingRepo.roomTelemetry.value[roomId]?.suspiciousInteractionBursts ?: 0
            if (bursts == 0) {
                _guestRooms.update { rooms ->
                    rooms.map { if (it.id == roomId && it.isActive) it.copy(heartCount = it.heartCount + 1) else it }
                }
            }
        }
    }

    fun refreshGlobalRankings(category: GlobalRankCategory, period: RankingPeriod) {
        _activeRankingSelection.value = category to period
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) return
        if (!networkState.value.canLoadNewRemoteContent) return
        viewModelScope.launch {
            rankingRepo.refreshFromBackendIfConfigured(category, period)
        }
    }

    fun refreshWatchMinutes() {
        val uid = currentAccount.value?.uid ?: return
        _watchMinutesToday.value = economyRepo.getWatchMinutesToday(uid)
    }

    fun createPkChallenge(challengerRoomId: String, opponentRoom: LiveRoom) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        viewModelScope.launch {
            liveRepo.createPkChallenge(acc, challengerRoomId, opponentRoom)
                .onSuccess {
                    showBanner("PK Battle challenge sent to ${opponentRoom.hostName}!", isError = false)
                    launch {
                        communityRepo.createNotification(
                            recipientUid = opponentRoom.hostUid,
                            type = "pk_battle",
                            title = "PK Battle Challenge",
                            body = "${acc.displayName} invited your stage to a PK Battle!",
                            linkSection = "live",
                            linkTargetId = opponentRoom.id
                        )
                    }
                }
                .onFailure { showBanner(it.message ?: "Could not send PK challenge.", isError = true) }
        }
    }

    fun respondToPkBattle(battle: PkBattle, accept: Boolean) {
        if (!requireOnlineForAction()) return
        viewModelScope.launch {
            liveRepo.respondToPkBattle(battle, accept)
                .onSuccess {
                    showBanner(if (accept) "PK Battle started!" else "PK challenge declined.", isError = false)
                }
                .onFailure { showBanner(it.message ?: "PK update failed.", isError = true) }
        }
    }

    fun endPkBattle(battle: PkBattle) {
        if (!requireOnlineForAction()) return
        viewModelScope.launch {
            liveRepo.endPkBattle(battle)
                .onSuccess { showBanner("PK Battle ended!", isError = false) }
                .onFailure { showBanner(it.message ?: "Failed to finish PK.", isError = true) }
        }
    }

    fun createMediaPostWithAiCheck(
        caption: String,
        imageUri: Uri?,
        videoUri: Uri? = null,
        onSuccess: () -> Unit = {}
    ) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        viewModelScope.launch {
            _isBusy.value = true
            if (isGuestAccount(acc)) {
                val dataUrl = if (imageUri != null) {
                    ImageUtils.compressUriToDataUrl(
                        context = getApplication(),
                        uri = imageUri,
                        maxWidth = 840,
                        maxHeight = 840,
                        maxDataUrlLength = ImageUtils.MAX_FEED_IMAGE_LEN
                    ).getOrElse { "" }
                } else ""
                val post = MediaPost(
                    id = "debug_post_${System.currentTimeMillis()}",
                    authorUid = acc.uid,
                    authorUsername = acc.username,
                    authorDisplayName = acc.displayName,
                    authorAvatar = acc.profilePicture,
                    authorRole = acc.familyRole,
                    caption = caption.trim(),
                    imageUrl = dataUrl,
                    createdAt = Timestamp.now()
                )
                _guestMediaPosts.update { listOf(post) + it }
                _isBusy.value = false
                showBanner("Post added to Debug Guest feed preview!", isError = false)
                onSuccess()
                return@launch
            }
            val bitmap = if (imageUri != null) {
                ImageUtils.decodeBitmapForAi(getApplication(), imageUri)
            } else {
                null
            }
            val moderation = moderationRepo.analyzeContent(
                text = caption,
                imageBitmap = bitmap,
                contextType = "media_post",
                authorName = acc.displayName
            )
            bitmap?.recycle()

            moderation.onFailure { err ->
                _isBusy.value = false
                showBanner(err.message ?: "AI safety check failed. Please retry.", isError = true)
                return@launch
            }
            val verdict = moderation.getOrThrow()
            if (verdict.blocked) {
                _isBusy.value = false
                showBanner("Blocked by HIRAYA safety policy: ${verdict.reason}", isError = true)
                return@launch
            }

            val dataUrl = if (imageUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = imageUri,
                    folder = "hiraya/media",
                    maxWidth = 840,
                    maxHeight = 840,
                    maxDataUrlLength = ImageUtils.MAX_FEED_IMAGE_LEN
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Image too large.", isError = true)
                    return@launch
                }
            } else {
                ""
            }

            val uploadedVideoUrl = if (videoUri != null) {
                mediaUploadRepo.uploadVideo(
                    uri = videoUri,
                    folder = "hiraya/media"
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Video upload failed.", isError = true)
                    return@launch
                }
            } else {
                ""
            }

            communityRepo.createMediaPost(acc, caption, dataUrl, uploadedVideoUrl)
                .onSuccess {
                    showBanner(
                        if (verdict.decision == "review") "Post published and queued for moderator review."
                        else "Post published to HIRAYA Feed!",
                        isError = false
                    )
                    onSuccess()
                }
                .onFailure { err ->
                    showBanner(err.message ?: "Failed to create post.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun toggleMediaReaction(post: MediaPost, key: String) {
        val acc = currentAccount.value
        if (isGuestAccount(acc) && acc != null) {
            _guestMediaPosts.update { posts ->
                posts.map { item ->
                    if (item.id == post.id) {
                        val nextReactions = item.reactions.toMutableMap()
                        if (nextReactions[acc.uid] == key) nextReactions.remove(acc.uid)
                        else nextReactions[acc.uid] = key
                        item.copy(reactions = nextReactions)
                    } else item
                }
            }
            return
        }
        if (!requireOnlineForAction(acc)) return
        viewModelScope.launch {
            communityRepo.toggleMediaReaction(post, key)
                .onFailure { showBanner(it.message ?: "Failed to react.", isError = true) }
        }
    }

    fun openPostComments(postId: String?) {
        if (postId != null && !requireOnlineForAction()) return
        _selectedPostForComments.value = postId
    }

    fun addMediaComment(postId: String, text: String) {
        addMediaCommentWithCallback(postId = postId, text = text)
    }

    fun addMediaCommentWithCallback(
        postId: String,
        text: String,
        clientMessageId: String? = null,
        onSent: () -> Unit = {}
    ) {
        val acc = currentAccount.value ?: return
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        if (isGuestAccount(acc)) {
            val comment = MediaComment(
                id = "debug_c_${System.currentTimeMillis()}",
                postId = postId,
                authorUid = acc.uid,
                authorUsername = acc.username,
                authorDisplayName = acc.displayName,
                authorAvatar = acc.profilePicture,
                authorRole = acc.familyRole,
                text = trimmed,
                createdAt = Timestamp.now()
            )
            _guestPostComments.update { map ->
                map + (postId to (map[postId].orEmpty() + comment))
            }
            _guestMediaPosts.update { posts ->
                posts.map { if (it.id == postId) it.copy(commentCount = it.commentCount + 1) else it }
            }
            onSent()
            return
        }
        if (!requireOnlineForAction(acc)) return
        val tracking = messageDeliveryCoordinator.beginSend(
            channelType = MessageChannelType.POST_COMMENT,
            targetId = postId,
            text = trimmed,
            existingClientMessageId = clientMessageId
        ) ?: return
        viewModelScope.launch {
            communityRepo.addMediaComment(postId, acc, trimmed, clientMessageId = tracking.clientMessageId)
                .onSuccess {
                    messageDeliveryCoordinator.markSent(tracking.clientMessageId)
                    onSent()
                }
                .onFailure { err ->
                    val reason = err.message ?: "Could not post comment."
                    messageDeliveryCoordinator.markFailed(tracking.clientMessageId, reason)
                    showBanner(reason, isError = true)
                }
        }
    }

    fun deleteMediaPost(postId: String) {
        if (isDebugGuestActive) {
            _guestMediaPosts.update { list -> list.filterNot { it.id == postId } }
            showBanner("Post deleted.", isError = false)
            return
        }
        if (!requireOnlineForAction()) return
        viewModelScope.launch {
            communityRepo.deleteMediaPost(postId)
                .onSuccess { showBanner("Post deleted.", isError = false) }
                .onFailure { showBanner(it.message ?: "Delete failed.", isError = true) }
        }
    }

    fun sendGroupMessage(text: String, imageUri: Uri?, replyTo: GroupMessage?, onSent: () -> Unit = {}) {
        sendGroupMessageWithId(text = text, imageUri = imageUri, replyTo = replyTo, clientMessageId = null, onSent = onSent)
    }

    fun sendGroupMessageWithId(
        text: String,
        imageUri: Uri?,
        replyTo: GroupMessage?,
        clientMessageId: String? = null,
        onSent: () -> Unit = {}
    ) {
        val acc = currentAccount.value ?: return
        val hasImageUpload = imageUri != null
        if (hasImageUpload && _isSendingChat.value) return
        if (!isGuestAccount(acc) && !requireOnlineForAction(acc)) return
        viewModelScope.launch {
            if (hasImageUpload) _isSendingChat.value = true
            try {
                if (isGuestAccount(acc)) {
                    val msg = GroupMessage(
                        id = "debug_gm_${System.currentTimeMillis()}",
                        senderUid = acc.uid,
                        senderUsername = acc.username,
                        senderDisplayName = acc.displayName,
                        senderAvatar = acc.profilePicture,
                        senderRole = acc.familyRole,
                        text = text.trim(),
                        replyToId = replyTo?.id.orEmpty(),
                        replyToSender = replyTo?.senderDisplayName.orEmpty(),
                        replyToText = replyTo?.text.orEmpty(),
                        createdAt = Timestamp.now()
                    )
                    _guestGroupMessages.update { it + msg }
                    onSent()
                    return@launch
                }
                val tracking = messageDeliveryCoordinator.beginSend(
                    channelType = MessageChannelType.FAMILY_GROUP,
                    targetId = "family",
                    text = text.trim().ifBlank { "[Photo]" },
                    existingClientMessageId = clientMessageId
                ) ?: return@launch
                val dataUrl = if (imageUri != null) {
                    mediaUploadRepo.uploadImageOrCompressFallback(
                        uri = imageUri,
                        folder = "hiraya/chat",
                        maxWidth = 720,
                        maxHeight = 720,
                        maxDataUrlLength = ImageUtils.MAX_FEED_IMAGE_LEN
                    ).getOrElse {
                        val reason = it.message ?: "Image invalid."
                        messageDeliveryCoordinator.markFailed(tracking.clientMessageId, reason)
                        showBanner(reason, isError = true)
                        return@launch
                    }
                } else {
                    ""
                }
                communityRepo.sendGroupMessage(acc, text, dataUrl, replyTo, clientMessageId = tracking.clientMessageId)
                    .onSuccess {
                        messageDeliveryCoordinator.markSent(tracking.clientMessageId)
                        onSent()
                    }
                    .onFailure { err ->
                        val reason = err.message ?: "Message failed."
                        messageDeliveryCoordinator.markFailed(tracking.clientMessageId, reason)
                        showBanner(reason, isError = true)
                    }
            } finally {
                if (hasImageUpload) _isSendingChat.value = false
            }
        }
    }

    fun softDeleteGroupMessage(messageId: String) {
        if (isDebugGuestActive) {
            _guestGroupMessages.update { list ->
                list.map { if (it.id == messageId) it.copy(isDeleted = true, text = "Message deleted") else it }
            }
            return
        }
        if (!requireOnlineForAction()) return
        viewModelScope.launch {
            communityRepo.softDeleteGroupMessage(messageId)
                .onFailure { showBanner(it.message ?: "Delete failed.", isError = true) }
        }
    }

    fun selectConversation(conversation: Conversation?) {
        _selectedConversationId.value = conversation?.id
        if (conversation != null) {
            val acc = currentAccount.value
            if (isGuestAccount(acc) && acc != null) {
                _guestConversations.update { list ->
                    list.map { c ->
                        if (c.id == conversation.id) {
                            c.copy(unreadCounts = c.unreadCounts + (acc.uid to 0))
                        } else c
                    }
                }
                return
            }
            if (!networkState.value.canExecuteOnlineAction) return
            viewModelScope.launch {
                communityRepo.markConversationRead(conversation)
            }
        }
    }

    fun openConversationWithMember(peer: MemberDirectoryProfile) {
        val acc = currentAccount.value ?: return
        if (!requireOnlineForAction(acc)) return
        val uid = acc.uid
        val convId = communityRepo.deterministicConversationId(uid, peer.uid)
        if (isDebugGuestActive && _guestConversations.value.none { it.id == convId }) {
            val conv = Conversation(
                id = convId,
                participantUids = listOf(acc.uid, peer.uid),
                participantProfiles = mapOf(
                    acc.uid to ConversationParticipantProfile(acc.uid, acc.username, acc.displayName, acc.profilePicture, acc.familyRole),
                    peer.uid to ConversationParticipantProfile(peer.uid, peer.username, peer.displayName, peer.profilePicture, peer.familyRole)
                ),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            _guestConversations.update { listOf(conv) + it }
        }
        _selectedConversationId.value = convId
        _activeTab.value = HirayaMainTab.CHATS
    }

    fun sendDirectMessage(
        peer: MemberDirectoryProfile,
        text: String,
        imageUri: Uri?,
        onSent: () -> Unit = {}
    ) {
        sendDirectMessageWithId(peer = peer, text = text, imageUri = imageUri, clientMessageId = null, onSent = onSent)
    }

    fun sendDirectMessageWithId(
        peer: MemberDirectoryProfile,
        text: String,
        imageUri: Uri?,
        clientMessageId: String? = null,
        onSent: () -> Unit = {}
    ) {
        val acc = currentAccount.value ?: return
        val hasImageUpload = imageUri != null
        if (hasImageUpload && _isSendingChat.value) return
        if (!isGuestAccount(acc) && !requireOnlineForAction(acc)) return
        viewModelScope.launch {
            if (hasImageUpload) _isSendingChat.value = true
            try {
                if (isGuestAccount(acc)) {
                    val convId = communityRepo.deterministicConversationId(acc.uid, peer.uid)
                    val now = Timestamp.now()
                    val dm = DirectMessage(
                        id = "debug_dm_${System.currentTimeMillis()}",
                        participantUids = listOf(acc.uid, peer.uid),
                        senderUid = acc.uid,
                        text = text.trim(),
                        createdAt = now
                    )
                    _guestDirectMessages.update { map ->
                        map + (convId to (map[convId].orEmpty() + dm))
                    }
                    _guestConversations.update { list ->
                        val existing = list.firstOrNull { it.id == convId }
                        val updated = (existing ?: Conversation(
                            id = convId,
                            participantUids = listOf(acc.uid, peer.uid),
                            participantProfiles = mapOf(
                                acc.uid to ConversationParticipantProfile(acc.uid, acc.username, acc.displayName, acc.profilePicture, acc.familyRole),
                                peer.uid to ConversationParticipantProfile(peer.uid, peer.username, peer.displayName, peer.profilePicture, peer.familyRole)
                            ),
                            createdAt = now
                        )).copy(lastMessage = text.trim(), lastSenderUid = acc.uid, updatedAt = now)
                        listOf(updated) + list.filterNot { it.id == convId }
                    }
                    _selectedConversationId.value = convId
                    onSent()
                    return@launch
                }
                val convIdTarget = communityRepo.deterministicConversationId(acc.uid, peer.uid)
                val tracking = messageDeliveryCoordinator.beginSend(
                    channelType = MessageChannelType.DIRECT_MESSAGE,
                    targetId = convIdTarget,
                    text = text.trim().ifBlank { "[Photo]" },
                    existingClientMessageId = clientMessageId
                ) ?: return@launch
                val dataUrl = if (imageUri != null) {
                    mediaUploadRepo.uploadImageOrCompressFallback(
                        uri = imageUri,
                        folder = "hiraya/chat",
                        maxWidth = 720,
                        maxHeight = 720,
                        maxDataUrlLength = ImageUtils.MAX_FEED_IMAGE_LEN
                    ).getOrElse {
                        val reason = it.message ?: "Image invalid."
                        messageDeliveryCoordinator.markFailed(tracking.clientMessageId, reason)
                        showBanner(reason, isError = true)
                        return@launch
                    }
                } else {
                    ""
                }
                communityRepo.sendDirectMessage(acc, peer, text, dataUrl, clientMessageId = tracking.clientMessageId)
                    .onSuccess { convId ->
                        messageDeliveryCoordinator.markSent(tracking.clientMessageId)
                        _selectedConversationId.value = convId
                        onSent()
                    }
                    .onFailure { err ->
                        val reason = err.message ?: "Failed to send DM."
                        messageDeliveryCoordinator.markFailed(tracking.clientMessageId, reason)
                        showBanner(reason, isError = true)
                    }
            } finally {
                if (hasImageUpload) _isSendingChat.value = false
            }
        }
    }

    fun toggleFollow(targetUid: String) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            val already = _guestFollows.value.any { it.followerUid == acc.uid && it.targetUid == targetUid }
            _guestFollows.update { list ->
                if (already) list.filterNot { it.followerUid == acc.uid && it.targetUid == targetUid }
                else list + FollowRelation("debug_f_${System.currentTimeMillis()}", acc.uid, targetUid)
            }
            showBanner(if (!already) "Following creator!" else "Unfollowed.", isError = false)
            return
        }
        if (!requireOnlineForAction(acc)) return
        viewModelScope.launch {
            communityRepo.toggleFollow(targetUid, acc)
                .onSuccess { followed ->
                    showBanner(if (followed) "Following creator!" else "Unfollowed.", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Follow action failed.", isError = true) }
        }
    }

    fun markNotificationRead(id: String) {
        if (isDebugGuestActive) {
            _guestNotifications.update { list -> list.map { if (it.id == id) it.copy(read = true) else it } }
            return
        }
        viewModelScope.launch {
            communityRepo.markNotificationRead(id)
        }
    }

    fun submitReport(
        targetUid: String,
        targetLabel: String,
        targetType: String,
        targetId: String,
        reason: String
    ) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            showBanner("Report previewed (Debug Guest mode).", isError = false)
            return
        }
        viewModelScope.launch {
            communityRepo.submitReport(acc, targetUid, targetLabel, targetType, targetId, reason)
                .onSuccess { showBanner("Report submitted to HIRAYA admins.", isError = false) }
                .onFailure { showBanner(it.message ?: "Report failed.", isError = true) }
        }
    }

    fun updateOwnProfile(
        displayName: String,
        bio: String,
        country: String,
        city: String,
        avatarUri: Uri?,
        coverUri: Uri?,
        socialLinks: SocialLinks,
        showOnlineStatus: Boolean,
        allowDmsFromEveryone: Boolean,
        showGiftsReceived: Boolean,
        notifGroupChat: Boolean,
        notifDms: Boolean,
        notifAnnouncements: Boolean,
        notifPushEnabled: Boolean
    ) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            if (isGuestAccount(acc)) {
                _debugGuestAccount.update { current ->
                    current?.copy(
                        displayName = displayName.ifBlank { current.displayName },
                        bio = bio,
                        country = country,
                        city = city,
                        socialLinks = socialLinks,
                        privacyPrefs = PrivacyPrefs(showOnlineStatus, allowDmsFromEveryone, showGiftsReceived),
                        notificationPrefs = NotificationPrefs(notifGroupChat, notifDms, notifAnnouncements, notifPushEnabled)
                    )
                }
                _isBusy.value = false
                showBanner("Profile & settings saved (Debug Guest)!", isError = false)
                return@launch
            }
            val avatarUrl = if (avatarUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = avatarUri,
                    folder = "hiraya/avatars",
                    maxWidth = 420,
                    maxHeight = 420,
                    maxDataUrlLength = ImageUtils.MAX_AVATAR_LEN
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Avatar too large.", isError = true)
                    return@launch
                }
            } else {
                acc.profilePicture
            }
            val coverUrl = if (coverUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = coverUri,
                    folder = "hiraya/covers",
                    maxWidth = 900,
                    maxHeight = 500,
                    maxDataUrlLength = ImageUtils.MAX_PROFILE_COVER_LEN
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Cover image too large.", isError = true)
                    return@launch
                }
            } else {
                acc.coverPhoto
            }

            communityRepo.updateOwnProfile(
                account = acc,
                displayName = displayName,
                bio = bio,
                country = country,
                city = city,
                profilePicture = avatarUrl,
                coverPhoto = coverUrl,
                socialLinks = socialLinks,
                showOnlineStatus = showOnlineStatus,
                allowDmsFromEveryone = allowDmsFromEveryone,
                showGiftsReceived = showGiftsReceived,
                notifGroupChat = notifGroupChat,
                notifDms = notifDms,
                notifAnnouncements = notifAnnouncements,
                notifPushEnabled = notifPushEnabled
            ).onSuccess {
                val appCtx = getApplication<Application>()
                if (avatarUri != null) {
                    ImageUtils.invalidateImageCache(appCtx, acc.profilePicture)
                    if (avatarUrl != acc.profilePicture) {
                        ImageUtils.invalidateImageCache(appCtx, avatarUrl)
                    }
                }
                if (coverUri != null) {
                    ImageUtils.invalidateImageCache(appCtx, acc.coverPhoto)
                    if (coverUrl != acc.coverPhoto) {
                        ImageUtils.invalidateImageCache(appCtx, coverUrl)
                    }
                }
                showBanner("Profile & settings saved!", isError = false)
            }.onFailure { err ->
                showBanner(err.message ?: "Failed to update profile.", isError = true)
            }
            _isBusy.value = false
        }
    }

    fun refreshDiamondPackages() {
        if (isDebugGuestActive) return
        viewModelScope.launch {
            economyRepo.fetchDiamondPackages()
                .onSuccess { _diamondPackages.value = it }
        }
    }

    fun startPaymongoCheckout(packageId: String, onCheckoutUrl: (String) -> Unit) {
        if (isDebugGuestActive) {
            showBanner("PayMongo checkout requires Google Sign-In.", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            economyRepo.startPaymongoCheckout(packageId)
                .onSuccess { url -> onCheckoutUrl(url) }
                .onFailure { showBanner(it.message ?: "PayMongo checkout unavailable.", isError = true) }
            _isBusy.value = false
        }
    }

    fun verifyPaymongoOrder(order: RechargeOrder) {
        if (isDebugGuestActive) return
        viewModelScope.launch {
            _isBusy.value = true
            economyRepo.verifyPaymongoSession(order.paymongoSessionId, order.id)
                .onSuccess { showBanner(it, isError = false) }
                .onFailure { showBanner(it.message ?: "Verification failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun verifyLatestPendingOrder() {
        val pending = rechargeOrders.value.firstOrNull { it.status == "pending" } ?: return
        verifyPaymongoOrder(pending)
    }

    fun sendVirtualGift(
        receiverUid: String,
        gift: VirtualGiftItem,
        quantity: Int,
        roomId: String = "",
        pkBattleId: String = ""
    ) {
        val acc = currentAccount.value
        if (isGuestAccount(acc) && acc != null) {
            val totalCost = gift.diamonds * quantity.coerceAtLeast(1)
            val currentWallet = _guestWallet.value
            if (currentWallet.diamondBalance < totalCost) {
                showBanner("Insufficient preview diamonds.", isError = true)
                return
            }
            _guestWallet.value = currentWallet.copy(
                diamondBalance = currentWallet.diamondBalance - totalCost,
                totalSpent = currentWallet.totalSpent + totalCost
            )
            val receiverName = _guestMembers.value.firstOrNull { it.uid == receiverUid }?.displayName ?: "Host"
            val tx = GiftTransaction(
                id = "debug_gift_${System.currentTimeMillis()}",
                senderUid = acc.uid,
                senderName = acc.displayName,
                receiverUid = receiverUid,
                receiverName = receiverName,
                roomId = roomId,
                giftId = gift.id,
                giftName = gift.name,
                giftIcon = gift.icon,
                diamondCost = totalCost,
                creatorShare = gift.creatorShare * quantity.coerceAtLeast(1),
                status = "completed",
                txType = "gift",
                createdAtIso = TimeUtils.nowIso()
            )
            _guestGiftTransactions.update { listOf(tx) + it }
            if (roomId.isNotBlank()) {
                _guestRooms.update { rooms ->
                    rooms.map { if (it.id == roomId) it.copy(diamondScore = it.diamondScore + totalCost) else it }
                }
                val giftMsg = LiveRoomMessage(
                    id = "debug_rm_gift_${System.currentTimeMillis()}",
                    roomId = roomId,
                    senderUid = acc.uid,
                    senderName = acc.displayName,
                    senderAvatar = acc.profilePicture,
                    senderRole = acc.familyRole,
                    text = "sent ${quantity}x ${gift.name}!",
                    type = "gift",
                    giftId = gift.id,
                    giftIcon = gift.icon,
                    createdAt = Timestamp.now()
                )
                _guestRoomMessagesByRoom.update { map ->
                    map + (roomId to (map[roomId].orEmpty() + giftMsg))
                }
                val guestRoom = _guestRooms.value.firstOrNull { it.id == roomId }
                if (guestRoom != null) {
                    recordGuestGiftContribution(
                        room = guestRoom,
                        sender = acc,
                        diamondCost = totalCost,
                        creatorShare = tx.creatorShare
                    )
                }
            }
            showBanner("Sent ${quantity}x ${gift.name} (Debug preview)!", isError = false)
            return
        }
        val senderUid = acc?.uid
        if (senderUid.isNullOrBlank()) {
            showBanner("Sign in required to send gifts.", isError = true)
            return
        }
        val safeQty = quantity.coerceIn(1, 999)
        val totalCost = (gift.diamonds * safeQty).coerceAtLeast(1)
        // Strict pre-check before launching coroutine: block offline, grace period, reconnecting,
        // AND weak connections. Never auto-queue or auto-replay blocked gifts after reconnection.
        val giftPerm = OnlineActionGuard.evaluateGiftAction(networkState.value, isGuestPreview = false)
        if (!giftPerm.isAllowed) {
            showBanner(
                giftPerm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE,
                isError = true
            )
            return
        }
        viewModelScope.launch {
            val outcome = giftTransactionCoordinator.submitGift(
                senderUid = senderUid,
                receiverUid = receiverUid,
                roomId = roomId,
                giftId = gift.id,
                giftName = gift.name,
                giftIcon = gift.icon,
                quantity = safeQty,
                totalDiamonds = totalCost,
                isGuestPreview = false
            ) { idempotencyKey ->
                economyRepo.sendVirtualGiftDetailed(
                    receiverUid = receiverUid,
                    gift = gift,
                    quantity = safeQty,
                    roomId = roomId,
                    pkBattleId = pkBattleId,
                    idempotencyKey = idempotencyKey
                ).map { sendRes -> sendRes.txId.ifBlank { idempotencyKey } to sendRes }
            }
            when (outcome) {
                is GiftExecutionOutcome.ConfirmedSuccess -> {
                    val res = outcome.payload
                    showBanner(res.message, isError = false)
                    if (res.status.equals("completed", ignoreCase = true)) {
                        val (_, activePeriod) = _activeRankingSelection.value
                        rankingRepo.refreshFromBackendIfConfigured(GlobalRankCategory.RICH, activePeriod)
                        if (roomId.isNotBlank()) {
                            rankingRepo.refreshFromBackendIfConfigured(GlobalRankCategory.ROOM, activePeriod)
                            rankingRepo.refreshFromBackendIfConfigured(GlobalRankCategory.POPULARITY, activePeriod)
                        }
                    }
                    if (receiverUid != acc.uid) {
                        launch {
                            communityRepo.createNotification(
                                recipientUid = receiverUid,
                                type = "gift",
                                title = "Gift from ${acc.displayName}",
                                body = "Sent ${safeQty}x ${gift.name}!",
                                linkSection = if (roomId.isNotBlank()) "live" else "profile",
                                linkTargetId = if (roomId.isNotBlank()) roomId else acc.uid
                            )
                        }
                    }
                    if (roomId.isNotBlank() && res.status.equals("completed", ignoreCase = true)) {
                        val room = activeRoom.value?.takeIf { it.id == roomId }
                            ?: liveRooms.value.firstOrNull { it.id == roomId }
                        if (room != null) {
                            roomDailyTaskRepo.recordGiftContribution(
                                room = room,
                                sender = acc,
                                txId = res.txId,
                                diamondCost = res.diamondCost,
                                creatorShare = res.creatorShare,
                                txStatus = res.status,
                                config = roomTaskConfig.value
                            ).onSuccess { newlyUnlocked ->
                                newlyUnlocked.maxOrNull()?.let { _milestoneCelebration.value = it }
                            }
                        }
                    }
                }
                is GiftExecutionOutcome.BlockedNetwork -> {
                    showBanner(outcome.message, isError = true)
                }
                is GiftExecutionOutcome.BlockedDuplicateInFlight -> {
                    showBanner("Gift is already being confirmed. Please wait.", isError = false)
                }
                is GiftExecutionOutcome.BlockedPendingReconciliation -> {
                    showBanner(GiftTransactionCoordinator.PENDING_UNKNOWN_MESSAGE, isError = true)
                }
                is GiftExecutionOutcome.PendingUnknown -> {
                    networkMonitor.reportObservedNetworkFailure()
                    showBanner(outcome.message, isError = true)
                }
                is GiftExecutionOutcome.ConfirmedFailure -> {
                    showBanner(outcome.message, isError = true)
                }
            }
        }
    }

    fun claimMissionReward(mission: MissionItem) {
        if (!isDebugGuestActive && !requireOnlineForAction()) return
        if (isDebugGuestActive) {
            val existing = _guestUserMissions.value.firstOrNull { it.missionId == mission.id }
            if (existing?.claimed == true) {
                showBanner("Mission already claimed.", isError = true)
                return
            }
            _guestUserMissions.update { list ->
                val updated = list.filterNot { it.missionId == mission.id } + UserMissionProgress(
                    id = "${DebugGuestPreviewData.GUEST_UID}_${mission.id}",
                    uid = DebugGuestPreviewData.GUEST_UID,
                    missionId = mission.id,
                    progress = mission.targetCount,
                    claimed = true,
                    rewardXp = mission.rewardXp,
                    claimedAtIso = TimeUtils.nowIso()
                )
                updated
            }
            _guestWallet.update { it.copy(diamondBalance = it.diamondBalance + mission.rewardDiamonds) }
            showBanner("Claimed +${mission.rewardDiamonds} diamonds (Debug preview)!", isError = false)
            return
        }
        viewModelScope.launch {
            economyRepo.claimMissionReward(mission)
                .onSuccess { showBanner(it, isError = false) }
                .onFailure { showBanner(it.message ?: "Mission claim failed.", isError = true) }
        }
    }

    fun requestWithdrawal(diamonds: Int, gcashNumber: String, accountName: String) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            showBanner("Creator withdrawals require Google Sign-In.", isError = true)
            return
        }
        val available = wallet.value.earningsDiamonds
        viewModelScope.launch {
            _isBusy.value = true
            economyRepo.requestCreatorWithdrawal(acc, diamonds, gcashNumber, accountName, available)
                .onSuccess { showBanner("Cashout request submitted for review!", isError = false) }
                .onFailure { showBanner(it.message ?: "Cashout request failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun submitAppeal(subject: String, message: String) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            showBanner("Appeals require Google Sign-In.", isError = true)
            return
        }
        viewModelScope.launch {
            adminRepo.submitAppeal(acc, subject, message)
                .onSuccess { showBanner("Appeal submitted!", isError = false) }
                .onFailure { showBanner(it.message ?: "Appeal submission failed.", isError = true) }
        }
    }

    fun adminUpdateMember(
        targetUid: String,
        accountStatus: String,
        familyRole: String,
        isMuted: Boolean,
        isVerifiedBadge: Boolean,
        isCreatorBadge: Boolean
    ) {
        viewModelScope.launch {
            adminRepo.adminUpdateMember(targetUid, accountStatus, familyRole, isMuted, isVerifiedBadge, isCreatorBadge)
                .onSuccess { showBanner("Member updated.", isError = false) }
                .onFailure { showBanner(it.message ?: "Update failed.", isError = true) }
        }
    }

    fun adminCreateAnnouncement(title: String, body: String, category: String, pinned: Boolean) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            adminRepo.adminCreateAnnouncement(acc, title, body, category, pinned)
                .onSuccess { showBanner("Announcement published!", isError = false) }
                .onFailure { showBanner(it.message ?: "Publish failed.", isError = true) }
        }
    }

    fun adminDeleteAnnouncement(id: String) {
        viewModelScope.launch {
            adminRepo.adminDeleteAnnouncement(id)
                .onSuccess { showBanner("Announcement deleted.", isError = false) }
                .onFailure { showBanner(it.message ?: "Delete failed.", isError = true) }
        }
    }

    fun adminUpdateReportStatus(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            adminRepo.adminUpdateReportStatus(reportId, status, note)
                .onSuccess { showBanner("Report updated.", isError = false) }
                .onFailure { showBanner(it.message ?: "Update failed.", isError = true) }
        }
    }

    fun adminResolveModerationItem(itemId: String, status: String) {
        viewModelScope.launch {
            adminRepo.adminResolveModerationItem(itemId, status)
                .onSuccess { showBanner("Moderation item resolved.", isError = false) }
                .onFailure { showBanner(it.message ?: "Update failed.", isError = true) }
        }
    }

    fun adminSaveEvent(event: HirayaEvent) {
        viewModelScope.launch {
            adminRepo.adminSaveEvent(event)
                .onSuccess { showBanner("Event saved!", isError = false) }
                .onFailure { showBanner(it.message ?: "Save failed.", isError = true) }
        }
    }

    // -------------------------------------------------------------------------
    // Room Daily Tasks, Contribution Points, Mystery Packs, Inventory & Admin
    // -------------------------------------------------------------------------
    fun loadMoreRoomContributors() {
        val acc = currentAccount.value
        if (!isGuestAccount(acc) && !networkState.value.canPaginate) {
            notifyBlockedOfflineAction()
            return
        }
        _contributorsLimit.update { (it + 25).coerceAtMost(200) }
    }

    fun clearMilestoneCelebration() {
        _milestoneCelebration.value = null
    }

    fun clearMysteryPackReveal() {
        _mysteryPackReveal.value = null
    }

    private suspend fun recordLiveMicContribution(
        room: LiveRoom,
        uid: String,
        displayName: String,
        avatarUrl: String
    ) {
        roomDailyTaskRepo.recordMicParticipation(
            room = room,
            participantUid = uid,
            displayName = displayName,
            avatarUrl = avatarUrl,
            micActivated = true,
            config = roomTaskConfig.value
        ).onSuccess { newlyUnlocked ->
            newlyUnlocked.maxOrNull()?.let { _milestoneCelebration.value = it }
        }
    }

    private fun recordGuestGiftContribution(
        room: LiveRoom,
        sender: UserAccount,
        diamondCost: Int,
        creatorShare: Int
    ) {
        val cfg = _guestRoomTaskConfig.value
        val nowMs = System.currentTimeMillis()
        val window = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        )
        val currentList = _guestRoomTaskCycles.value[room.id].orEmpty()
        val curCycle = currentList.firstOrNull { it.dateKey == window.dateKey }
            ?: RoomDailyTaskEngine.newEmptyCycle(room.id, room.hostUid, room.roomType, window)
        val curContribs = _guestRoomTaskContributors.value[room.id].orEmpty()
        val existingContrib = curContribs.firstOrNull { it.uid == sender.uid }
        val outcome = RoomDailyTaskEngine.applyGiftContribution(
            cycle = curCycle,
            existingContributor = existingContrib,
            existingContributors = curContribs,
            senderUid = sender.uid,
            senderName = sender.displayName,
            senderAvatar = sender.profilePicture,
            diamondCost = diamondCost,
            creatorShare = creatorShare,
            txStatus = "completed",
            config = cfg,
            nowMs = nowMs
        ).getOrNull() ?: return
        _guestRoomTaskCycles.update { map ->
            val others = currentList.filterNot { it.dateKey == window.dateKey }
            map + (room.id to (listOf(outcome.cycle) + others))
        }
        _guestRoomTaskContributors.update { map ->
            val others = curContribs.filterNot { it.uid == sender.uid }
            map + (room.id to (others + outcome.contributor).sortedByDescending { it.totalPoints })
        }
        outcome.newlyUnlockedLevels.maxOrNull()?.let { _milestoneCelebration.value = it }
    }

    private fun recordGuestMicParticipation(
        room: LiveRoom,
        uid: String,
        displayName: String,
        avatarUrl: String
    ) {
        val cfg = _guestRoomTaskConfig.value
        val nowMs = System.currentTimeMillis()
        val window = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        )
        val currentList = _guestRoomTaskCycles.value[room.id].orEmpty()
        val curCycle = currentList.firstOrNull { it.dateKey == window.dateKey }
            ?: RoomDailyTaskEngine.newEmptyCycle(room.id, room.hostUid, room.roomType, window)
        val curContribs = _guestRoomTaskContributors.value[room.id].orEmpty()
        val existingContrib = curContribs.firstOrNull { it.uid == uid }
        val outcome = RoomDailyTaskEngine.applyMicParticipation(
            cycle = curCycle,
            existingContributor = existingContrib,
            existingContributors = curContribs,
            uid = uid,
            displayName = displayName,
            avatarUrl = avatarUrl,
            isHost = uid == room.hostUid,
            micActivated = true,
            config = cfg,
            nowMs = nowMs
        )
        if (!outcome.awarded) return
        _guestRoomTaskCycles.update { map ->
            val others = currentList.filterNot { it.dateKey == window.dateKey }
            map + (room.id to (listOf(outcome.cycle) + others))
        }
        _guestRoomTaskContributors.update { map ->
            val others = curContribs.filterNot { it.uid == uid }
            map + (room.id to (others + outcome.contributor).sortedByDescending { it.totalPoints })
        }
        outcome.newlyUnlockedLevels.maxOrNull()?.let { _milestoneCelebration.value = it }
    }

    fun claimContributorMilestoneReward(
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        milestone: RoomTaskMilestoneConfig
    ) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            val nowMs = System.currentTimeMillis()
            val claimId = RoomDailyTaskEngine.contributorClaimId(milestone.level, acc.uid)
            val key = "${room.id}|${cycle.dateKey}"
            val alreadyIds = _guestRoomTaskClaims.value[key].orEmpty().map { it.id }.toSet()
            val validation = RoomDailyTaskEngine.validateContributorClaim(cycle, milestone.level, acc.uid, alreadyIds, nowMs)
            if (!validation.allowed) {
                showBanner(validation.reason, isError = true)
                return
            }
            val cfg = _guestRoomTaskConfig.value
            val reveal = if (milestone.contributorRewardType == RoomTaskRewardTypes.MYSTERY_PACK || milestone.mysteryPackTier.isNotBlank()) {
                RoomDailyTaskEngine.rollMysteryPack(
                    tier = milestone.mysteryPackTier.ifBlank { "bronze" },
                    pools = cfg.mysteryPackPools,
                    nowMs = nowMs
                )
            } else null
            val itemId = reveal?.wonItemId ?: milestone.contributorRewardId.ifBlank { "reward_lv${milestone.level}" }
            val itemName = reveal?.wonItemName ?: milestone.contributorRewardTitle
            val itemType = reveal?.wonItemType ?: milestone.contributorRewardType
            val qty = reveal?.quantity ?: milestone.contributorRewardQty.coerceAtLeast(1)
            val claim = RoomDailyTaskClaim(
                id = claimId,
                uid = acc.uid,
                roomId = room.id,
                dateKey = cycle.dateKey,
                claimKind = "contributor_milestone",
                milestoneLevel = milestone.level,
                rewardType = itemType,
                rewardId = itemId,
                rewardTitle = itemName,
                rewardQty = qty,
                mysteryPackResult = reveal,
                claimedAtMs = nowMs
            )
            _guestRoomTaskClaims.update { map -> map + (key to (map[key].orEmpty() + claim)) }
            grantGuestInventoryAndHistory(acc, room, cycle, claim, reveal, milestone.contributorDurationHours, nowMs)
            if (reveal != null) _mysteryPackReveal.value = reveal
            showBanner("Claimed Lv.${milestone.level}: $itemName!", isError = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            roomDailyTaskRepo.claimContributorMilestoneReward(room, cycle, milestone, acc, roomTaskConfig.value)
                .onSuccess { (claim, reveal) ->
                    if (reveal != null) {
                        _mysteryPackReveal.value = reveal
                    }
                    showBanner("Claimed Lv.${milestone.level}: ${claim.rewardTitle}!", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Unable to claim reward.", isError = true) }
            _isBusy.value = false
        }
    }

    fun claimOwnerMilestoneBonus(
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        milestone: RoomTaskMilestoneConfig
    ) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            val nowMs = System.currentTimeMillis()
            val claimId = RoomDailyTaskEngine.ownerClaimId(milestone.level, acc.uid)
            val key = "${room.id}|${cycle.dateKey}"
            val alreadyIds = _guestRoomTaskClaims.value[key].orEmpty().map { it.id }.toSet()
            val validation = RoomDailyTaskEngine.validateOwnerClaim(cycle, milestone.level, acc.uid, alreadyIds, nowMs)
            if (!validation.allowed) {
                showBanner(validation.reason, isError = true)
                return
            }
            val cfg = _guestRoomTaskConfig.value
            val reveal = if (milestone.ownerBonusType == RoomTaskRewardTypes.MYSTERY_PACK || milestone.ownerBonusMysteryTier.isNotBlank()) {
                RoomDailyTaskEngine.rollMysteryPack(
                    tier = milestone.ownerBonusMysteryTier.ifBlank { "silver" },
                    pools = cfg.mysteryPackPools,
                    nowMs = nowMs
                )
            } else null
            val itemId = reveal?.wonItemId ?: milestone.ownerBonusId.ifBlank { "owner_lv${milestone.level}" }
            val itemName = reveal?.wonItemName ?: milestone.ownerBonusTitle
            val itemType = reveal?.wonItemType ?: milestone.ownerBonusType
            val qty = reveal?.quantity ?: milestone.ownerBonusQty.coerceAtLeast(1)
            val claim = RoomDailyTaskClaim(
                id = claimId,
                uid = acc.uid,
                roomId = room.id,
                dateKey = cycle.dateKey,
                claimKind = "owner_milestone",
                milestoneLevel = milestone.level,
                rewardType = itemType,
                rewardId = itemId,
                rewardTitle = itemName,
                rewardQty = qty,
                mysteryPackResult = reveal,
                claimedAtMs = nowMs
            )
            _guestRoomTaskClaims.update { map -> map + (key to (map[key].orEmpty() + claim)) }
            _guestRoomTaskCycles.update { map ->
                val list = map[room.id].orEmpty().map { c ->
                    if (c.dateKey == cycle.dateKey) {
                        val msKey = milestone.level.toString()
                        val prevSnap = c.milestoneStates[msKey] ?: return@map c
                        c.copy(
                            milestoneStates = c.milestoneStates + (msKey to prevSnap.copy(ownerClaimed = true, ownerClaimedAtMs = nowMs)),
                            hostRewardClaimed = true
                        )
                    } else c
                }
                map + (room.id to list)
            }
            grantGuestInventoryAndHistory(acc, room, cycle, claim, reveal, milestone.ownerBonusDurationHours, nowMs)
            if (reveal != null) _mysteryPackReveal.value = reveal
            showBanner("Owner Bonus Claimed: $itemName!", isError = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            roomDailyTaskRepo.claimOwnerMilestoneBonus(room, cycle, milestone, acc, roomTaskConfig.value)
                .onSuccess { (claim, reveal) ->
                    if (reveal != null) _mysteryPackReveal.value = reveal
                    showBanner("Owner Bonus Claimed: ${claim.rewardTitle}!", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Unable to claim owner bonus.", isError = true) }
            _isBusy.value = false
        }
    }

    fun claimRegularTaskReward(
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        task: RoomRegularTaskDef,
        occurrence: Int
    ) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            val nowMs = System.currentTimeMillis()
            val key = "${room.id}|${cycle.dateKey}"
            val alreadyIds = _guestRoomTaskClaims.value[key].orEmpty().map { it.id }.toSet()
            val contribPoints = _guestRoomTaskContributors.value[room.id].orEmpty().firstOrNull { it.uid == acc.uid }?.totalPoints ?: 0
            val (validation, _) = RoomDailyTaskEngine.validateRegularTaskClaim(cycle, task, acc.uid, contribPoints, alreadyIds, nowMs)
            if (!validation.allowed) {
                showBanner(validation.reason, isError = true)
                return
            }
            val claim = RoomDailyTaskClaim(
                id = RoomDailyTaskEngine.regularTaskClaimId(task.id, occurrence, acc.uid),
                uid = acc.uid,
                roomId = room.id,
                dateKey = cycle.dateKey,
                claimKind = "regular_task",
                taskId = task.id,
                occurrence = occurrence,
                rewardType = task.rewardType,
                rewardId = task.rewardId.ifBlank { "task_${task.id}" },
                rewardTitle = task.rewardTitle,
                rewardQty = task.rewardQty,
                claimedAtMs = nowMs
            )
            _guestRoomTaskClaims.update { map -> map + (key to (map[key].orEmpty() + claim)) }
            grantGuestInventoryAndHistory(acc, room, cycle, claim, null, task.rewardDurationHours, nowMs)
            showBanner("Task reward claimed: ${task.rewardTitle}!", isError = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            roomDailyTaskRepo.claimRegularTaskReward(room, cycle, task, occurrence, acc)
                .onSuccess { claim -> showBanner("Task reward claimed: ${claim.rewardTitle}!", isError = false) }
                .onFailure { showBanner(it.message ?: "Unable to claim task reward.", isError = true) }
            _isBusy.value = false
        }
    }

    private fun grantGuestInventoryAndHistory(
        acc: UserAccount,
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        claim: RoomDailyTaskClaim,
        reveal: MysteryPackRevealResult?,
        durationHours: Int,
        nowMs: Long
    ) {
        val docId = claim.rewardId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        val hrs = reveal?.durationHours ?: durationHours
        val isTemp = hrs > 0
        val icon = reveal?.icon ?: when (claim.rewardType) {
            RoomTaskRewardTypes.FREE_HEAT_GIFT -> "\uD83D\uDD25"
            RoomTaskRewardTypes.AVATAR_FRAME -> "\uD83D\uDC51"
            RoomTaskRewardTypes.PENDANT -> "\uD83E\uDE99"
            RoomTaskRewardTypes.ENTRANCE_EFFECT -> "\u2728"
            RoomTaskRewardTypes.MEDAL -> "\uD83C\uDFC5"
            else -> "\uD83C\uDF81"
        }
        val rarity = reveal?.rarity ?: RoomTaskRarity.RARE
        _guestInventory.update { list ->
            val existing = list.firstOrNull { it.id == docId }
            val baseExp = if (existing != null && existing.expiresAtMs > nowMs) existing.expiresAtMs else nowMs
            val updatedItem = UserInventoryItem(
                id = docId,
                uid = acc.uid,
                itemId = claim.rewardId,
                name = claim.rewardTitle,
                itemType = claim.rewardType,
                rarity = rarity,
                icon = icon,
                quantity = (existing?.quantity ?: 0) + claim.rewardQty.coerceAtLeast(1),
                isEquipped = existing?.isEquipped ?: false,
                isTemporary = isTemp,
                expiresAtMs = if (isTemp) baseExp + hrs * 3_600_000L else (existing?.expiresAtMs ?: 0L),
                sourceRoomId = room.id,
                sourceDateKey = cycle.dateKey,
                lastClaimId = claim.id,
                sourceLabel = room.title,
                acquiredAtMs = existing?.acquiredAtMs ?: nowMs,
                updatedAtMs = nowMs
            )
            list.filterNot { it.id == docId } + updatedItem
        }
        _guestRewardHistory.update { list ->
            val entry = RoomTaskRewardHistoryEntry(
                id = "hist_${claim.id}_$nowMs",
                uid = acc.uid,
                roomId = room.id,
                roomTitle = room.title,
                dateKey = cycle.dateKey,
                claimKind = claim.claimKind,
                milestoneLevel = claim.milestoneLevel,
                taskId = claim.taskId,
                rewardTitle = claim.rewardTitle,
                rewardType = claim.rewardType,
                rarity = rarity,
                mysteryPackTier = reveal?.packTier.orEmpty(),
                quantity = claim.rewardQty,
                claimedAtMs = nowMs
            )
            listOf(entry) + list
        }
    }

    fun sendFreeHeatGift(room: LiveRoom, item: UserInventoryItem) {
        val acc = currentAccount.value ?: return
        val cfg = roomTaskConfig.value
        val dateKey = activeRoomTaskCycle.value?.dateKey ?: RoomDailyTaskEngine.computeCycleWindow(
            timezoneId = cfg.timezoneId,
            resetHour = cfg.resetHour,
            resetMinute = cfg.resetMinute,
            claimWindowHours = cfg.claimWindowHours
        ).dateKey
        if (isGuestAccount(acc)) {
            if (item.quantity <= 0) {
                showBanner("No Free Heat Gifts left.", isError = true)
                return
            }
            _guestInventory.update { list ->
                list.map { if (it.id == item.id) it.copy(quantity = (it.quantity - 1).coerceAtLeast(0)) else it }
            }
            val giftMsg = LiveRoomMessage(
                id = "debug_free_heat_${System.currentTimeMillis()}",
                roomId = room.id,
                senderUid = acc.uid,
                senderName = acc.displayName,
                senderAvatar = acc.profilePicture,
                senderRole = acc.familyRole,
                text = "sent Free Heat Gift: ${item.name}!",
                type = "gift",
                giftId = item.itemId,
                giftIcon = item.icon.ifBlank { "\uD83D\uDD25" },
                createdAt = Timestamp.now()
            )
            _guestRoomMessagesByRoom.update { map -> map + (room.id to (map[room.id].orEmpty() + giftMsg)) }
            _guestRoomTaskCycles.update { map ->
                val list = map[room.id].orEmpty().map { c ->
                    if (c.dateKey == dateKey) c.copy(heartCount = c.heartCount + 10) else c
                }
                map + (room.id to list)
            }
            showBanner("${item.icon} Sent ${item.name} (+10 Room Heat)!", isError = false)
            return
        }
        val giftPerm = OnlineActionGuard.evaluateGiftAction(networkState.value, isGuestPreview = false)
        if (!giftPerm.isAllowed) {
            showBanner(giftPerm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE, isError = true)
            return
        }
        viewModelScope.launch {
            roomDailyTaskRepo.consumeFreeHeatGift(room, item, acc, dateKey)
                .onSuccess { showBanner(it, isError = false) }
                .onFailure { showBanner(it.message ?: "Failed to send Free Heat Gift.", isError = true) }
        }
    }

    fun equipInventoryItem(item: UserInventoryItem, equip: Boolean) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            _guestInventory.update { list ->
                list.map {
                    if (it.itemType == item.itemType) it.copy(isEquipped = equip && it.id == item.id)
                    else it
                }
            }
            showBanner(if (equip) "Equipped ${item.name}!" else "Unequipped ${item.name}.", isError = false)
            return
        }
        viewModelScope.launch {
            roomDailyTaskRepo.equipInventoryItem(acc.uid, item, equip)
                .onSuccess { showBanner(if (equip) "Equipped ${item.name}!" else "Unequipped ${item.name}.", isError = false) }
                .onFailure { showBanner(it.message ?: "Unable to update equip state.", isError = true) }
        }
    }

    fun adminSaveRoomTaskConfig(config: RoomDailyTaskConfig, note: String = "Updated rules") {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            _guestRoomTaskConfig.value = config.copy(updatedAtMs = System.currentTimeMillis(), updatedByUid = acc.uid)
            _guestAuditLogs.update {
                listOf(
                    RoomTaskAuditLog(
                        id = "rtlog_${System.currentTimeMillis()}",
                        action = "config_update",
                        reason = note,
                        actorUid = acc.uid,
                        actorName = acc.displayName,
                        createdAtMs = System.currentTimeMillis()
                    )
                ) + it
            }
            showBanner("Room Daily Task rules saved (Debug Guest)!", isError = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            roomDailyTaskRepo.adminSaveConfig(config, acc, note)
                .onSuccess { showBanner("Room Daily Task config saved!", isError = false) }
                .onFailure { showBanner(it.message ?: "Config save failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun adminToggleRoomTaskPunishment(room: LiveRoom, dateKey: String, disabled: Boolean, reason: String) {
        val acc = currentAccount.value ?: return
        if (isGuestAccount(acc)) {
            _guestRoomTaskCycles.update { map ->
                val list = map[room.id].orEmpty().map { c ->
                    if (c.dateKey == dateKey) c.copy(isDisabledByPunishment = disabled, punishmentReason = reason) else c
                }
                map + (room.id to list)
            }
            showBanner(if (disabled) "Room Daily Tasks disabled for ${room.title}" else "Room Daily Tasks re-enabled", isError = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            roomDailyTaskRepo.adminTogglePunishmentDisable(room, dateKey, disabled, reason, acc)
                .onSuccess {
                    showBanner(
                        if (disabled) "Room Daily Tasks disabled for ${room.title}." else "Room Daily Tasks re-enabled.",
                        isError = false
                    )
                }
                .onFailure { showBanner(it.message ?: "Punishment update failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun adminReverseRoomGiftContribution(
        roomId: String,
        dateKey: String,
        targetUid: String,
        txId: String,
        beansToDeduct: Int,
        reason: String
    ) {
        val acc = currentAccount.value ?: return
        val cfg = roomTaskConfig.value
        if (isGuestAccount(acc)) {
            val curList = _guestRoomTaskCycles.value[roomId].orEmpty()
            val targetCycle = curList.firstOrNull { it.dateKey == dateKey } ?: return
            val targetContrib = _guestRoomTaskContributors.value[roomId].orEmpty().firstOrNull { it.uid == targetUid }
            val (nextCycle, nextContrib) = RoomDailyTaskEngine.reverseGiftContribution(
                cycle = targetCycle,
                contributor = targetContrib,
                beansToDeduct = beansToDeduct,
                milestones = cfg.milestones,
                pointsPerBean = cfg.pointsPerBean
            )
            _guestRoomTaskCycles.update { map ->
                map + (roomId to (listOf(nextCycle) + curList.filterNot { it.dateKey == dateKey }))
            }
            if (nextContrib != null) {
                _guestRoomTaskContributors.update { map ->
                    map + (roomId to (_guestRoomTaskContributors.value[roomId].orEmpty().filterNot { it.uid == targetUid } + nextContrib))
                }
            }
            showBanner("Reversed $beansToDeduct Beans contribution (Debug Guest).", isError = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            roomDailyTaskRepo.adminReverseGiftContribution(roomId, dateKey, targetUid, txId, beansToDeduct, reason, cfg, acc)
                .onSuccess { showBanner("Reversed $beansToDeduct Beans & logged audit event.", isError = false) }
                .onFailure { showBanner(it.message ?: "Reversal failed.", isError = true) }
            _isBusy.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (container.isLiveKitInitialized()) {
            liveKitController.disconnect()
        }
    }
}
