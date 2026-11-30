package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.ImageUtils
import com.example.core.LiveKitRoomController
import com.example.core.LocationHelper
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.Announcement
import com.example.data.model.Conversation
import com.example.data.model.DiamondPackage
import com.example.data.model.DirectMessage
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryTab
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.GroupMessage
import com.example.data.model.HirayaEvent
import com.example.data.model.LeadershipRosterEntry
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveRoomYouTubeState
import com.example.data.model.LiveSeatRequest
import com.example.data.model.MediaComment
import com.example.data.model.MediaPost
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.MissionItem
import com.example.data.model.ModerationQueueItem
import com.example.data.model.ModerationReport
import com.example.data.model.NotificationItem
import com.example.data.model.PkBattle
import com.example.data.model.PlatformSettings
import com.example.data.model.RechargeOrder
import com.example.data.model.ReportAppeal
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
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
import com.example.ui.components.HirayaMainTab
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer(application.applicationContext)

    private val authRepo = container.authRepository
    private val communityRepo = container.communityRepository
    private val liveRepo = container.discoveryLiveRepository
    private val economyRepo = container.economyRepository
    private val moderationRepo = container.aiModerationRepository
    private val adminRepo = container.adminRepository
    private val mediaUploadRepo = container.mediaUploadRepository
    val liveKitController: LiveKitRoomController = container.liveKitController

    private var silentSignInJob: Job? = null
    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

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

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _minimizedRoomId = MutableStateFlow<String?>(null)
    val minimizedRoomId: StateFlow<String?> = _minimizedRoomId.asStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _selectedPostForComments = MutableStateFlow<String?>(null)
    val selectedPostForComments: StateFlow<String?> = _selectedPostForComments.asStateFlow()

    private val _pendingRoomNavigationId = MutableStateFlow<String?>(null)
    val pendingRoomNavigationId: StateFlow<String?> = _pendingRoomNavigationId.asStateFlow()

    private val _watchMinutesToday = MutableStateFlow(0)
    val watchMinutesToday: StateFlow<Int> = _watchMinutesToday.asStateFlow()

    private val _diamondPackages = MutableStateFlow(HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES)
    val diamondPackages: StateFlow<List<DiamondPackage>> = _diamondPackages.asStateFlow()

    private val _youtubeResults = MutableStateFlow<List<YouTubeSearchResult>>(emptyList())
    val youtubeResults: StateFlow<List<YouTubeSearchResult>> = _youtubeResults.asStateFlow()

    private val _isSearchingYoutube = MutableStateFlow(false)
    val isSearchingYoutube: StateFlow<Boolean> = _isSearchingYoutube.asStateFlow()

    val accountState: StateFlow<AccountStreamState> = authRepo.observeAuthUser()
        .flatMapLatest { user ->
            if (user == null) {
                Log.i(AuthRepository.DIAG_TAG, "[Stage 8] observeAuthUser emitted null -> AccountStreamState.Unauthenticated")
                flowOf(AccountStreamState.Unauthenticated)
            } else {
                Log.i(AuthRepository.DIAG_TAG, "[Stage 6] observeAuthUser emitted uid=${user.uid} -> starting observeAccount")
                authRepo.observeAccount(user.uid)
            }
        }
        .onEach { state ->
            when (state) {
                AccountStreamState.Loading ->
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Loading")
                AccountStreamState.Unauthenticated ->
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Unauthenticated (AuthScreen)")
                is AccountStreamState.NeedsProfile ->
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> NeedsProfile(uid=${state.firebaseUser.uid})")
                is AccountStreamState.Ready ->
                    Log.i(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Ready(uid=${state.account.uid}, username=${state.account.username})")
                is AccountStreamState.Error ->
                    Log.e(AuthRepository.DIAG_TAG, "[Stage 8] Navigation state -> Error(msg=${state.message})")
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccountStreamState.Loading)

    private val readyAccountFlow = accountState.map { (it as? AccountStreamState.Ready)?.account }

    val currentAccount: StateFlow<UserAccount?> = readyAccountFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        observeRealtimePhoneAlerts()
    }

    private fun observeRealtimePhoneAlerts() {
        viewModelScope.launch {
            readyAccountFlow
                .distinctUntilChangedBy { it?.uid }
                .collectLatest { acc ->
                    if (acc == null) return@collectLatest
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
                                    rooms.forEach { seenRoomIds.add(it.id) }
                                    seededRooms = true
                                    return@collect
                                }

                                val nowMs = System.currentTimeMillis()
                                rooms.forEach { room ->
                                    if (seenRoomIds.add(room.id) &&
                                        room.hostUid != acc.uid &&
                                        room.hostUid in followingUids &&
                                        (room.createdAt == null || nowMs - room.createdAt.toDate().time < 5 * 60_000L)
                                    ) {
                                        alertedRoomIds.add(room.id)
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
                                if (!seededNotifs) {
                                    list.forEach { seenNotifIds.add(it.id) }
                                    seededNotifs = true
                                    return@collect
                                }
                                val prefs = currentAccount.value?.notificationPrefs ?: acc.notificationPrefs
                                list.forEach { item ->
                                    if (!seenNotifIds.add(item.id) || item.read) return@forEach
                                    if (item.type == "live_start" && item.linkTargetId in alertedRoomIds) {
                                        return@forEach
                                    }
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
                    }
                }
        }
    }

    val liveRooms: StateFlow<List<LiveRoom>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else liveRepo.observeActiveLiveRooms() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val members: StateFlow<List<MemberDirectoryProfile>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeApprovedMembers() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val follows: StateFlow<List<FollowRelation>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeFollows() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<HirayaEvent>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else economyRepo.observeEvents() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leadershipRoster: StateFlow<List<LeadershipRosterEntry>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeLeadershipRoster() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaPosts: StateFlow<List<MediaPost>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeMediaPosts() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val postComments: StateFlow<List<MediaComment>> = _selectedPostForComments
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else communityRepo.observeMediaComments(postId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groupMessages: StateFlow<List<GroupMessage>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeGroupMessages() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<Conversation>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeConversations(acc.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val directMessages: StateFlow<List<DirectMessage>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else _selectedConversationId.flatMapLatest { convId ->
                if (convId.isNullOrBlank()) flowOf(emptyList())
                else communityRepo.observeDirectMessages(convId, acc.uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<Announcement>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeAnnouncements() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else communityRepo.observeNotifications(acc.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallet: StateFlow<WalletAccount> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(WalletAccount()) else economyRepo.observeMyWallet(acc.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletAccount())

    val walletTransactions: StateFlow<List<WalletTransaction>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else economyRepo.observeWalletTransactions(acc.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rechargeOrders: StateFlow<List<RechargeOrder>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else economyRepo.observeRechargeOrders(acc.uid, acc.roleEnum.isAdminRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val withdrawalRequests: StateFlow<List<WithdrawalRequest>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else economyRepo.observeWithdrawalRequests(acc.uid, acc.roleEnum.isAdminRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val giftTransactions: StateFlow<List<GiftTransaction>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else economyRepo.observeGiftTransactions() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userMissions: StateFlow<List<UserMissionProgress>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else economyRepo.observeUserMissions(acc.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pkBattles: StateFlow<List<PkBattle>> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(emptyList()) else liveRepo.observePkBattles() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ModerationReport>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else adminRepo.observeReports(acc.uid, acc.roleEnum.isAdminRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moderationQueue: StateFlow<List<ModerationQueueItem>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else adminRepo.observeModerationQueue(acc.roleEnum.isAdminRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWarnings: StateFlow<List<UserWarning>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else adminRepo.observeUserWarnings(acc.uid, acc.roleEnum.isAdminRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportAppeals: StateFlow<List<ReportAppeal>> = readyAccountFlow
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList())
            else adminRepo.observeReportAppeals(acc.uid, acc.roleEnum.isAdminRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformSettings: StateFlow<PlatformSettings> = readyAccountFlow
        .flatMapLatest { acc -> if (acc == null) flowOf(PlatformSettings()) else adminRepo.observePlatformSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlatformSettings())

    // Active / Minimized Live Room streams
    private val inspectedRoomIdFlow = MutableStateFlow<String?>(null)

    val activeRoom: StateFlow<LiveRoom?> = _activeRoomId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(null) else liveRepo.observeRoom(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeRoomSeats: StateFlow<List<LiveRoomSeat>> = _activeRoomId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeSeats(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomViewers: StateFlow<List<LiveRoomViewer>> = _activeRoomId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeViewers(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomMessages: StateFlow<List<LiveRoomMessage>> = _activeRoomId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeRoomMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomSeatRequests: StateFlow<List<LiveSeatRequest>> = _activeRoomId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeSeatRequests(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomDailyTask: StateFlow<RoomDailyTaskDoc?> = _activeRoomId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(null) else liveRepo.observeRoomDailyTask(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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
        _statusMessage.value = message
        _statusIsError.value = isError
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

    fun completeProfile(
        displayName: String,
        username: String,
        bigoId: String,
        avatarUri: Uri?,
        bio: String,
        country: String,
        city: String
    ) {
        viewModelScope.launch {
            Log.i(AuthRepository.DIAG_TAG, "[Stage 7] MainViewModel.completeProfile started (username=$username, hasAvatar=${avatarUri != null})")
            _isBusy.value = true
            val avatarDataUrl = if (avatarUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = avatarUri,
                    folder = "hiraya/avatars",
                    maxWidth = 420,
                    maxHeight = 420,
                    maxDataUrlLength = ImageUtils.MAX_AVATAR_LEN
                ).getOrElse { err ->
                    Log.e(AuthRepository.DIAG_TAG, "[Stage 7] Avatar upload/compression failed: class=${err.javaClass.name}, msg=${err.message}", err)
                    _isBusy.value = false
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
                city = city
            ).onSuccess {
                Log.i(AuthRepository.DIAG_TAG, "[Stage 7] MainViewModel.completeProfile succeeded: uid=${it.uid}, username=${it.username}")
                showBanner("Welcome to HIRAYA, ${it.displayName}!", isError = false)
            }.onFailure { err ->
                Log.e(AuthRepository.DIAG_TAG, "[Stage 7] MainViewModel.completeProfile failed: class=${err.javaClass.name}, msg=${err.message}", err)
                showBanner(err.message ?: "Profile creation failed (${err.javaClass.simpleName}).", isError = true)
            }
            _isBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            liveKitController.disconnect()
            _activeRoomId.value = null
            _minimizedRoomId.value = null
            _selectedConversationId.value = null
            authRepo.signOut()
        }
    }

    fun syncFcmTokenOnLaunch(pushEnabled: Boolean? = null) {
        val uid = currentAccount.value?.uid ?: return
        viewModelScope.launch {
            authRepo.syncFcmToken(uid, pushEnabled)
        }
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        val uid = currentAccount.value?.uid ?: return
        viewModelScope.launch {
            authRepo.syncFcmToken(uid, pushEnabled = enabled)
                .onSuccess {
                    showBanner(
                        if (enabled) "Push notifications enabled." else "Push notifications paused.",
                        isError = false
                    )
                }
                .onFailure { showBanner(it.message ?: "Unable to update push setting.", isError = true) }
        }
    }

    fun handleNotificationIntent(linkSection: String?, linkTargetId: String?) {
        if (linkSection.isNullOrBlank()) return
        when (linkSection) {
            "messages" -> {
                _activeTab.value = HirayaMainTab.CHATS
                if (!linkTargetId.isNullOrBlank()) {
                    _selectedConversationId.value = linkTargetId
                }
            }
            "live" -> {
                _activeTab.value = HirayaMainTab.LIVE
                if (!linkTargetId.isNullOrBlank()) {
                    enterRoom(linkTargetId)
                    _pendingRoomNavigationId.value = linkTargetId
                }
            }
            "feed" -> _activeTab.value = HirayaMainTab.FEED
            "profile" -> _activeTab.value = HirayaMainTab.ME
        }
    }

    fun consumePendingRoomNavigation() {
        _pendingRoomNavigationId.value = null
    }

    fun detectCurrentCity() {
        viewModelScope.launch {
            LocationHelper.detectCurrentCity(getApplication())
                .onSuccess { loc ->
                    _selectedCity.value = loc.city
                    showBanner("Location updated: ${loc.city}", isError = false)
                }
                .onFailure {
                    showBanner("Could not detect GPS location. Choose a city below.", isError = true)
                }
        }
    }

    fun enterRoom(roomId: String) {
        val acc = currentAccount.value ?: return
        _activeRoomId.value = roomId
        _minimizedRoomId.value = null
        inspectedRoomIdFlow.value = roomId
        viewModelScope.launch {
            liveRepo.joinViewer(roomId, acc)
        }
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
            _activeRoomId.value = min
            _minimizedRoomId.value = null
        }
    }

    fun leaveActiveOrMinimizedRoom() {
        val roomId = _activeRoomId.value ?: _minimizedRoomId.value
        val uid = currentAccount.value?.uid
        liveKitController.disconnect()
        _activeRoomId.value = null
        _minimizedRoomId.value = null
        if (!roomId.isNullOrBlank() && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                val seat = activeRoomSeats.value.firstOrNull { it.uid == uid }
                if (seat != null) {
                    liveRepo.leaveSeat(roomId, seat.seatIndex)
                }
                liveRepo.leaveViewer(roomId, uid)
            }
        }
    }

    fun connectLiveKitForRoom(
        room: LiveRoom,
        canPublish: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean
    ) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            liveKitController.connectToRoom(
                roomId = room.id,
                hostUid = room.hostUid,
                localUid = acc.uid,
                canPublish = canPublish,
                cameraEnabled = cameraEnabled,
                micEnabled = micEnabled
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

    fun createLiveRoom(
        title: String,
        roomType: LiveRoomType,
        maxSeats: Int,
        accessMode: String,
        category: String,
        coverUri: Uri?,
        setupConfig: LiveRoomSetupConfig,
        onRoomCreated: (String) -> Unit
    ) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val coverDataUrl = if (coverUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = coverUri,
                    folder = "hiraya/covers",
                    maxWidth = 720,
                    maxHeight = 720,
                    maxDataUrlLength = ImageUtils.MAX_COVER_LEN
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Cover image is too large.", isError = true)
                    return@launch
                }
            } else {
                ""
            }

            liveRepo.createLiveRoom(
                account = acc,
                title = title,
                roomType = roomType,
                maxSeats = maxSeats,
                accessMode = accessMode,
                category = category,
                coverUrl = coverDataUrl,
                setupConfig = setupConfig
            ).onSuccess { roomId ->
                enterRoom(roomId)
                onRoomCreated(roomId)
            }.onFailure { err ->
                showBanner(err.message ?: "Unable to start room.", isError = true)
            }
            _isBusy.value = false
        }
    }

    fun endLiveRoom(roomId: String) {
        viewModelScope.launch {
            liveKitController.disconnect()
            liveRepo.endLiveRoom(roomId)
                .onSuccess {
                    if (_activeRoomId.value == roomId) _activeRoomId.value = null
                    if (_minimizedRoomId.value == roomId) _minimizedRoomId.value = null
                    showBanner("Live room ended.", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Failed to end room.", isError = true) }
        }
    }

    fun searchYouTubeVideos(query: String) {
        viewModelScope.launch {
            _isSearchingYoutube.value = true
            liveRepo.searchYouTubeVideos(query)
                .onSuccess { _youtubeResults.value = it }
                .onFailure { showBanner(it.message ?: "YouTube search failed.", isError = true) }
            _isSearchingYoutube.value = false
        }
    }

    fun startRoomYouTubeVideo(roomId: String, video: YouTubeSearchResult) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            val state = LiveRoomYouTubeState(
                videoId = video.videoId,
                title = video.title,
                channelTitle = video.channelTitle,
                thumbnailUrl = video.thumbnailUrl,
                startedByUid = acc.uid,
                isPlaying = true,
                startedAtMs = System.currentTimeMillis()
            )
            liveRepo.updateRoomYouTubeVideo(roomId, state)
                .onSuccess { showBanner("Watch Together: ${video.title}", isError = false) }
                .onFailure { showBanner(it.message ?: "Unable to start YouTube playback.", isError = true) }
        }
    }

    fun stopRoomYouTubeVideo(roomId: String) {
        viewModelScope.launch {
            liveRepo.updateRoomYouTubeVideo(roomId, null)
                .onFailure { showBanner(it.message ?: "Unable to stop YouTube playback.", isError = true) }
        }
    }

    fun joinSeat(room: LiveRoom, seatIndex: Int, withCamera: Boolean) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            liveRepo.joinSeat(room, seatIndex, acc, isCameraOn = withCamera, isMicOn = true)
                .onSuccess { liveRepo.removeSeatRequest(room.id, acc.uid) }
                .onFailure { showBanner(it.message ?: "Unable to take seat.", isError = true) }
        }
    }

    fun leaveSeat(roomId: String, seatIndex: Int) {
        viewModelScope.launch {
            liveRepo.leaveSeat(roomId, seatIndex)
                .onFailure { showBanner(it.message ?: "Unable to leave seat.", isError = true) }
        }
    }

    fun toggleSeatMedia(roomId: String, seat: LiveRoomSeat, cameraOn: Boolean, micOn: Boolean) {
        viewModelScope.launch {
            liveRepo.toggleSeatMedia(roomId, seat.seatIndex, cameraOn, micOn)
                .onFailure { showBanner(it.message ?: "Unable to update media.", isError = true) }
        }
    }

    fun toggleSeatLock(room: LiveRoom, seatIndex: Int) {
        viewModelScope.launch {
            liveRepo.toggleSeatLock(room, seatIndex)
                .onFailure { showBanner(it.message ?: "Unable to lock/unlock seat.", isError = true) }
        }
    }

    fun requestSeat(roomId: String, mode: String) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            liveRepo.requestSeat(roomId, acc, mode)
                .onSuccess { showBanner("Seat request sent to host!", isError = false) }
                .onFailure { showBanner(it.message ?: "Unable to send seat request.", isError = true) }
        }
    }

    fun sendRoomChat(roomId: String, text: String) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            liveRepo.sendRoomMessage(roomId, acc, text)
                .onFailure { showBanner(it.message ?: "Could not send message.", isError = true) }
        }
    }

    fun recordRoomWatchMinute() {
        val uid = currentAccount.value?.uid ?: return
        economyRepo.recordWatchMinute(uid)
        _watchMinutesToday.value = economyRepo.getWatchMinutesToday(uid)
    }

    fun refreshWatchMinutes() {
        val uid = currentAccount.value?.uid ?: return
        _watchMinutesToday.value = economyRepo.getWatchMinutesToday(uid)
    }

    fun createPkChallenge(challengerRoomId: String, opponentRoom: LiveRoom) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            liveRepo.createPkChallenge(acc, challengerRoomId, opponentRoom)
                .onSuccess { showBanner("PK Battle challenge sent to ${opponentRoom.hostName}!", isError = false) }
                .onFailure { showBanner(it.message ?: "Could not send PK challenge.", isError = true) }
        }
    }

    fun respondToPkBattle(battle: PkBattle, accept: Boolean) {
        viewModelScope.launch {
            liveRepo.respondToPkBattle(battle, accept)
                .onSuccess {
                    showBanner(if (accept) "PK Battle started!" else "PK challenge declined.", isError = false)
                }
                .onFailure { showBanner(it.message ?: "PK update failed.", isError = true) }
        }
    }

    fun endPkBattle(battle: PkBattle) {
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
        viewModelScope.launch {
            _isBusy.value = true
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
                    folder = "hiraya/posts",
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
                    folder = "hiraya/videos"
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
        viewModelScope.launch {
            communityRepo.toggleMediaReaction(post, key)
                .onFailure { showBanner(it.message ?: "Failed to react.", isError = true) }
        }
    }

    fun openPostComments(postId: String?) {
        _selectedPostForComments.value = postId
    }

    fun addMediaComment(postId: String, text: String) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            communityRepo.addMediaComment(postId, acc, text)
                .onFailure { showBanner(it.message ?: "Could not post comment.", isError = true) }
        }
    }

    fun deleteMediaPost(postId: String) {
        viewModelScope.launch {
            communityRepo.deleteMediaPost(postId)
                .onSuccess { showBanner("Post deleted.", isError = false) }
                .onFailure { showBanner(it.message ?: "Delete failed.", isError = true) }
        }
    }

    fun sendGroupMessage(text: String, imageUri: Uri?, replyTo: GroupMessage?, onSent: () -> Unit = {}) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val dataUrl = if (imageUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = imageUri,
                    folder = "hiraya/group_chat",
                    maxWidth = 720,
                    maxHeight = 720,
                    maxDataUrlLength = ImageUtils.MAX_FEED_IMAGE_LEN
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Image invalid.", isError = true)
                    return@launch
                }
            } else {
                ""
            }
            communityRepo.sendGroupMessage(acc, text, dataUrl, replyTo)
                .onSuccess { onSent() }
                .onFailure { showBanner(it.message ?: "Message failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun softDeleteGroupMessage(messageId: String) {
        viewModelScope.launch {
            communityRepo.softDeleteGroupMessage(messageId)
                .onFailure { showBanner(it.message ?: "Delete failed.", isError = true) }
        }
    }

    fun selectConversation(conversation: Conversation?) {
        _selectedConversationId.value = conversation?.id
        if (conversation != null) {
            viewModelScope.launch {
                communityRepo.markConversationRead(conversation)
            }
        }
    }

    fun openConversationWithMember(peer: MemberDirectoryProfile) {
        val uid = currentAccount.value?.uid ?: return
        val convId = communityRepo.deterministicConversationId(uid, peer.uid)
        _selectedConversationId.value = convId
        _activeTab.value = HirayaMainTab.CHATS
    }

    fun sendDirectMessage(
        peer: MemberDirectoryProfile,
        text: String,
        imageUri: Uri?,
        onSent: () -> Unit = {}
    ) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val dataUrl = if (imageUri != null) {
                mediaUploadRepo.uploadImageOrCompressFallback(
                    uri = imageUri,
                    folder = "hiraya/direct_messages",
                    maxWidth = 720,
                    maxHeight = 720,
                    maxDataUrlLength = ImageUtils.MAX_FEED_IMAGE_LEN
                ).getOrElse {
                    _isBusy.value = false
                    showBanner(it.message ?: "Image invalid.", isError = true)
                    return@launch
                }
            } else {
                ""
            }
            communityRepo.sendDirectMessage(acc, peer, text, dataUrl)
                .onSuccess { convId ->
                    _selectedConversationId.value = convId
                    onSent()
                }
                .onFailure { showBanner(it.message ?: "Failed to send DM.", isError = true) }
            _isBusy.value = false
        }
    }

    fun toggleFollow(targetUid: String) {
        val acc = currentAccount.value ?: return
        viewModelScope.launch {
            communityRepo.toggleFollow(targetUid, acc)
                .onSuccess { followed ->
                    showBanner(if (followed) "Following creator!" else "Unfollowed.", isError = false)
                }
                .onFailure { showBanner(it.message ?: "Follow action failed.", isError = true) }
        }
    }

    fun markNotificationRead(id: String) {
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
                showBanner("Profile & settings saved!", isError = false)
            }.onFailure { err ->
                showBanner(err.message ?: "Failed to update profile.", isError = true)
            }
            _isBusy.value = false
        }
    }

    fun refreshDiamondPackages() {
        viewModelScope.launch {
            economyRepo.fetchDiamondPackages()
                .onSuccess { _diamondPackages.value = it }
        }
    }

    fun startPaymongoCheckout(packageId: String, onCheckoutUrl: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            economyRepo.startPaymongoCheckout(packageId)
                .onSuccess { url -> onCheckoutUrl(url) }
                .onFailure { showBanner(it.message ?: "PayMongo checkout unavailable.", isError = true) }
            _isBusy.value = false
        }
    }

    fun verifyPaymongoOrder(order: RechargeOrder) {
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
        viewModelScope.launch {
            economyRepo.sendVirtualGift(receiverUid, gift, quantity, roomId, pkBattleId)
                .onSuccess { showBanner(it, isError = false) }
                .onFailure { showBanner(it.message ?: "Gift could not be sent.", isError = true) }
        }
    }

    fun claimMissionReward(mission: MissionItem) {
        viewModelScope.launch {
            economyRepo.claimMissionReward(mission)
                .onSuccess { showBanner(it, isError = false) }
                .onFailure { showBanner(it.message ?: "Mission claim failed.", isError = true) }
        }
    }

    fun requestWithdrawal(diamonds: Int, gcashNumber: String, accountName: String) {
        val acc = currentAccount.value ?: return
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

    override fun onCleared() {
        super.onCleared()
        liveKitController.disconnect()
    }
}
