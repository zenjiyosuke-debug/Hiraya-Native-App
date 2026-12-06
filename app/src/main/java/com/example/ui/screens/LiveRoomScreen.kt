package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.core.AppContainer
import com.example.core.CameraFrameSnapshotCache
import com.example.core.CameraPipelineConfig
import com.example.core.DevicePerformance
import com.example.core.LiveKitStatus
import com.example.core.LiveRoomJoinProgress
import com.example.core.LiveRoomRenderPhase
import com.example.core.LiveRoomStageCoordinator
import com.example.core.LocalNetworkAppState
import com.example.core.MessageChannelType
import com.example.core.MessageDeliveryStatus
import com.example.core.NetworkLoadingPolicy
import com.example.core.OutgoingMessageRecord
import com.example.core.PermissionUtils
import com.example.core.VideoFpsSampleTracker
import com.example.ui.components.ConnectionLostStateView
import com.example.ui.components.LiveRoomConnectionFailureOverlay
import com.example.ui.components.NetworkBlurredLoadingOverlay
import com.example.data.catalog.HirayaCatalogs
import com.example.data.catalog.HirayaDrawables
import com.example.data.model.BeautyAdjustState
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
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
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.PkBattle
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingSnapshot
import com.example.data.model.RankingSyncState
import com.example.data.model.RoomDailyTaskClaim
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.RoomRegularTaskDef
import com.example.data.model.RoomTaskMilestoneConfig
import com.example.data.model.RoomTaskRewardHistoryEntry
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import com.example.data.model.VirtualGiftItem
import com.example.data.repository.YouTubeSearchResult
import com.example.ui.components.GiftPickerSheet
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.SeatAnimatedEmojiPreset
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.components.immersiveDialogProperties
import com.example.ui.components.stableImmersiveImePadding
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.components.stableStatusAndCutoutTopPadding
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaPkBlue
import com.example.ui.theme.HirayaPkPink
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import livekit.org.webrtc.RendererCommon
import livekit.org.webrtc.VideoSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.net.InetAddress
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class FloatingHeartBurst(
    val id: Long,
    val startXFraction: Float,
    val startYFraction: Float,
    val tint: Color,
    val sizeDp: Float,
    val swayAmplitudeDp: Float,
    val swayDirection: Float,
    val inwardDriftDp: Float = 0f,
    val delayMs: Int = 0
)

private suspend fun playSeatJoinNotificationSound(context: Context) {
    withContext(Dispatchers.Main) {
        val playedRingtone = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val ringtone = uri?.let { RingtoneManager.getRingtone(context.applicationContext, it) }
            if (ringtone != null) {
                ringtone.play()
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!playedRingtone) {
            val toneGen = runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 78).apply {
                    startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                }
            }.getOrNull()
            if (toneGen != null) {
                delay(240L)
                runCatching { toneGen.release() }
            }
        }
    }
}

internal object HirayaYouTubeWarmer {
    private val warmed = java.util.concurrent.atomic.AtomicBoolean(false)
    private val warmerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun prewarm(appContext: Context) {
        if (!warmed.compareAndSet(false, true)) return
        val safeContext = appContext.applicationContext
        warmerScope.launch {
            runCatching {
                val container = AppContainer.getOrCreate(safeContext)
                if (!container.networkMonitor.currentState.canLoadNewRemoteContent) {
                    warmed.set(false)
                    return@launch
                }
                kotlinx.coroutines.coroutineScope {
                    listOf(
                        "www.youtube-nocookie.com",
                        "www.youtube.com",
                        "www.googleapis.com",
                        "s.ytimg.com",
                        "i.ytimg.com",
                        "googlevideo.com"
                    ).forEach { host ->
                        launch {
                            runCatching { InetAddress.getAllByName(host) }
                        }
                    }
                }
                val client = container
                    .newSharedHttpClientBuilder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(6, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder()
                    .url("https://www.youtube.com/iframe_api")
                    .head()
                    .build()
                client.newCall(req).execute().close()
            }
        }
    }
}

@Composable
fun LiveStageScreen(
    room: LiveRoom,
    account: UserAccount,
    isWarmReentry: Boolean = false,
    isFreshBroadcast: Boolean = false,
    isConnectedToCurrentRoom: Boolean = true,
    isLocalGuestSession: Boolean = false,
    seats: List<LiveRoomSeat>,
    viewers: List<LiveRoomViewer>,
    messages: List<LiveRoomMessage>,
    seatRequests: List<LiveSeatRequest>,
    dailyTask: RoomDailyTaskDoc?,
    otherLiveRooms: List<LiveRoom>,
    pkBattles: List<PkBattle>,
    walletBalance: Int,
    liveKitStatus: LiveKitStatus,
    liveKitMessage: String?,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    subscribedAudioUids: Set<String> = emptySet(),
    remoteMutedAudioUids: Set<String> = emptySet(),
    isAcquiringLocalCamera: Boolean = false,
    liveMediaStatesByUid: Map<String, LiveParticipantMediaState> = emptyMap(),
    onPublishHostMediaState: (LiveRoom, Boolean, Boolean) -> Unit = { _, _, _ -> },
    youtubeResults: List<YouTubeSearchResult>,
    isSearchingYoutube: Boolean,
    youtubeError: String? = null,
    reconnectionGeneration: Long = 0L,
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onCameraFirstFrameRendered: (roomId: String, uid: String) -> Unit = { _, _ -> },
    onConnectLiveKit: (LiveRoom, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRetryLiveKit: (LiveRoom, Boolean, Boolean, Boolean, Boolean) -> Unit = onConnectLiveKit,
    onRefreshNetwork: () -> Unit = {},
    onSyncLiveKitControls: (Boolean, Boolean, Boolean) -> Unit,
    onSwitchLiveKitCamera: () -> Unit,
    onSearchYouTube: (String) -> Unit,
    onStartYouTube: (String, YouTubeSearchResult) -> Unit,
    onSyncYouTubePlayback: (String, Boolean, Long) -> Unit = { _, _, _ -> },
    onStopYouTube: (String) -> Unit,
    onMinimize: () -> Unit,
    onLeave: () -> Unit,
    onEndRoom: (String) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onMoveSeat: (LiveRoom, Int, Int, Boolean, Boolean) -> Unit = { _, _, _, _, _ -> },
    onLeaveSeat: (String, Int) -> Unit,
    onToggleSeatMedia: (String, LiveRoomSeat, Boolean, Boolean) -> Unit,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onRequestSeat: (String, String) -> Unit,
    onSendChat: (String, String) -> Unit,
    onSendChatConfirmed: ((roomId: String, text: String, onSent: () -> Unit) -> Unit)? = null,
    onBlockedOfflineAction: ((String?) -> Unit)? = null,
    seatReactions: List<LiveSeatReaction> = emptyList(),
    onSendSeatEmoji: (SeatAnimatedEmojiPreset) -> Unit = {},
    onSendGift: (receiverUid: String, VirtualGiftItem, Int, String, String) -> Unit,
    onCreatePkChallenge: (String, LiveRoom) -> Unit,
    onRespondPk: (PkBattle, Boolean) -> Unit,
    onEndPk: (PkBattle) -> Unit,
    onOpenRecharge: () -> Unit,
    onRecordWatchMinute: () -> Unit,
    members: List<MemberDirectoryProfile> = emptyList(),
    giftTransactions: List<GiftTransaction> = emptyList(),
    events: List<HirayaEvent> = HirayaCatalogs.DEFAULT_EVENTS,
    onUpdateSeatCount: (LiveRoom, Int) -> Unit = { _, _ -> },
    onUpdateSeatJoinMode: (LiveRoom, String) -> Unit = { _, _ -> },
    onUpdateRoomSetup: (LiveRoom, LiveRoomSetupConfig) -> Unit = { _, _ -> },
    onApproveSeatRequest: (LiveRoom, LiveSeatRequest) -> Unit = { _, _ -> },
    onDeclineSeatRequest: (String, LiveSeatRequest) -> Unit = { _, _ -> },
    onNavigateToRoom: (LiveRoom) -> Unit = {},
    isFollowingHost: Boolean = false,
    onToggleFollowHost: () -> Unit = {},
    initialHostMedia: HostInitialLiveMedia? = null,
    taskConfig: RoomDailyTaskConfig = RoomDailyTaskConfig(),
    taskCycle: RoomDailyTaskCycle? = null,
    historicalCycles: List<RoomDailyTaskCycle> = emptyList(),
    taskContributors: List<RoomDailyTaskContributor> = emptyList(),
    userTaskClaims: List<RoomDailyTaskClaim> = emptyList(),
    userInventory: List<UserInventoryItem> = emptyList(),
    rewardHistory: List<RoomTaskRewardHistoryEntry> = emptyList(),
    milestoneCelebrationLevel: Int? = null,
    onDismissMilestoneCelebration: () -> Unit = {},
    onClaimContributorMilestone: (RoomDailyTaskCycle, RoomTaskMilestoneConfig) -> Unit = { _, _ -> },
    onClaimOwnerBonus: (RoomDailyTaskCycle, RoomTaskMilestoneConfig) -> Unit = { _, _ -> },
    onClaimRegularTask: (RoomDailyTaskCycle, RoomRegularTaskDef, Int) -> Unit = { _, _, _ -> },
    onLoadMoreContributors: () -> Unit = {},
    onSendFreeHeatGift: (LiveRoom, UserInventoryItem) -> Unit = { _, _ -> },
    rankingRulesConfig: RankingRulesConfig = RankingRulesConfig(),
    serverRankingEntries: List<GlobalRankEntry> = emptyList(),
    rankingSnapshots: List<RankingSnapshot> = emptyList(),
    rankingSyncState: RankingSyncState = RankingSyncState(),
    roomTelemetryByRoom: Map<String, RoomTelemetrySnapshot> = emptyMap(),
    onRefreshGlobalRankings: (GlobalRankCategory, RankingPeriod) -> Unit = { _, _ -> },
    onRecordHeartInteraction: (String) -> Unit = {},
    onInspectMember: (MemberDirectoryProfile) -> Unit = {},
    liveRoomJoinProgress: LiveRoomJoinProgress = LiveRoomJoinProgress(),
    outgoingMessages: List<OutgoingMessageRecord> = emptyList(),
    onRetryOutgoingRoomMessage: ((OutgoingMessageRecord) -> Unit)? = null,
    onDismissOutgoingMessage: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onMinimize)

    LaunchedEffect(milestoneCelebrationLevel) {
        if (milestoneCelebrationLevel != null) {
            delay(4500L)
            onDismissMilestoneCelebration()
        }
    }

    val context = LocalContext.current
    val isHost = room.hostUid == account.uid
    val isRoomAdmin = account.uid in room.adminIds
    val canManageSeats = isHost || isRoomAdmin
    val canManageYouTube = isHost
    val mySeat = remember(seats, account.uid) { seats.firstOrNull { it.uid == account.uid } }
    val canPublishLive = isHost || mySeat != null
    val firstOpenSeatIndex = remember(room.maxSeats, room.lockedSeats, seats) {
        (0 until room.maxSeats).firstOrNull { idx ->
            idx !in room.lockedSeats && seats.none { it.seatIndex == idx }
        }
    }

    var userModifiedMedia by remember(room.id) { mutableStateOf(false) }
    var lastLocalMediaToggleAtMs by remember(room.id) { mutableLongStateOf(0L) }
    var lastSyncedSeatIndex by remember(room.id) { mutableStateOf(mySeat?.seatIndex) }
    var useFrontCamera by remember(room.id) {
        mutableStateOf(if (isHost) (initialHostMedia?.useFrontCamera ?: true) else true)
    }
    var cameraEnabled by remember(room.id) {
        mutableStateOf(
            when {
                isHost -> !room.typeEnum.isVoiceOnly && (initialHostMedia?.cameraEnabled ?: true)
                mySeat != null -> !room.typeEnum.isVoiceOnly && mySeat.isCameraOn
                else -> !room.typeEnum.isVoiceOnly
            }
        )
    }
    var micEnabled by remember(room.id) {
        mutableStateOf(
            when {
                isHost -> initialHostMedia?.micEnabled ?: true
                mySeat != null -> mySeat.isMicOn
                else -> true
            }
        )
    }
    var filterId by remember(room.id) {
        mutableStateOf(if (isHost) (initialHostMedia?.filterId ?: "none") else "none")
    }
    var beautyAdjust by remember(room.id) {
        mutableStateOf(
            if (isHost) {
                initialHostMedia?.beautyAdjust ?: resolveBeautyPreset(filterId).defaultAdjustState()
            } else {
                BeautyAdjustState()
            }
        )
    }
    var fillLightMode by remember(room.id) {
        mutableStateOf(if (isHost) (initialHostMedia?.fillLightMode ?: "off") else "off")
    }
    var effectId by remember(room.id) {
        mutableStateOf(if (isHost) (initialHostMedia?.effectId ?: "none") else "none")
    }
    LaunchedEffect(room.id, isHost, initialHostMedia) {
        if (isHost && initialHostMedia != null && !userModifiedMedia) {
            useFrontCamera = initialHostMedia.useFrontCamera
            cameraEnabled = !room.typeEnum.isVoiceOnly && initialHostMedia.cameraEnabled
            micEnabled = initialHostMedia.micEnabled
            filterId = initialHostMedia.filterId
            fillLightMode = initialHostMedia.fillLightMode
            effectId = initialHostMedia.effectId
            beautyAdjust = initialHostMedia.beautyAdjust
        }
    }
    var heartBurstNonce by remember { mutableIntStateOf(0) }
    var localHeartBonus by remember(room.id) { mutableIntStateOf(0) }

    var isComposerExpanded by remember { mutableStateOf(false) }

    var showGiftSheet by remember { mutableStateOf(false) }
    var giftTargetUid by remember(room.id) { mutableStateOf(room.hostUid) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showTasksSheet by remember { mutableStateOf(false) }
    var tasksSheetInitialTab by remember { mutableIntStateOf(1) }
    var showYouTubeSheet by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showStickersSheet by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showOwnSeatControlSheet by remember(room.id) { mutableStateOf(false) }
    var showSignalPopover by remember(room.id) { mutableStateOf(false) }
    var showExitConfirmDialog by remember(room.id) { mutableStateOf(false) }
    BackHandler(enabled = showExitConfirmDialog) {
        showExitConfirmDialog = false
    }
    var dismissedLiveKitMsg by remember(room.id, liveKitMessage) { mutableStateOf(false) }
    var activeRankingTab by remember { mutableStateOf<LiveRankTab?>(null) }
    var inspectedEvent by remember { mutableStateOf<HirayaEvent?>(null) }
    var isFullscreenStage by remember { mutableStateOf(true) }
    var youtubeQuery by remember { mutableStateOf("") }
    var bannerGiftMessage by remember { mutableStateOf<LiveRoomMessage?>(null) }
    var showAutoJoinPrompt by remember(room.id) { mutableStateOf(false) }
    var dismissedAutoJoinPrompt by remember(room.id) { mutableStateOf(false) }
    BackHandler(enabled = showAutoJoinPrompt) {
        showAutoJoinPrompt = false
        dismissedAutoJoinPrompt = true
    }
    var promptTargetSeatIndex by remember(room.id) { mutableStateOf<Int?>(null) }
    var pendingSeatJoinIndex by remember(room.id) { mutableStateOf<Int?>(null) }
    var pendingSeatJoinWithVideo by remember(room.id) { mutableStateOf(true) }
    var pendingCameraEnable by remember(room.id) { mutableStateOf(false) }
    var pendingMicEnable by remember(room.id) { mutableStateOf(false) }
    var promptedCamForApprovedSeat by remember(room.id) { mutableStateOf(false) }
    var promptedAudioForPublish by remember(room.id) { mutableStateOf(false) }
    val networkState = LocalNetworkAppState.current
    val signalInfo = networkState.signalInfo
    val hideOnlineContent = !isLocalGuestSession && networkState.isContentHiddenForOffline
    val canExecuteOnline = isLocalGuestSession || networkState.canExecuteOnlineAction
    val floatingHearts = remember(room.id) { mutableStateListOf<FloatingHeartBurst>() }
    var nextHeartBurstId by remember { mutableLongStateOf(1L) }
    var heartComboTaps by remember(room.id) { mutableIntStateOf(0) }
    var lastHeartTapMs by remember(room.id) { mutableLongStateOf(0L) }
    val heartTapTarget = 12
    val heartTapProgress = (heartComboTaps.toFloat() / heartTapTarget.toFloat()).coerceIn(0f, 1f)

    LaunchedEffect(lastHeartTapMs, heartComboTaps) {
        if (heartComboTaps <= 0) return@LaunchedEffect
        if (heartComboTaps >= heartTapTarget) {
            delay(460L)
            heartComboTaps = 0
        } else {
            delay(2300L)
            while (heartComboTaps > 0) {
                heartComboTaps = (heartComboTaps - 1).coerceAtLeast(0)
                delay(85L)
            }
        }
    }

    val spawnSurpriseEdgeHearts: () -> Unit = {
        val palette = listOf(
            HirayaCrimson,
            HirayaGold,
            HirayaGoldLight,
            Color(0xFFF59E0B),
            HirayaLiveCtaCyan
        )
        repeat(16) { index ->
            val isLeftEdge = index % 2 == 0
            val sideStep = index / 2
            val startX = if (isLeftEdge) {
                0.035f + (sideStep % 3) * 0.025f
            } else {
                0.965f - (sideStep % 3) * 0.025f
            }
            val startY = (0.34f + sideStep * 0.062f).coerceIn(0.30f, 0.84f)
            val burst = FloatingHeartBurst(
                id = nextHeartBurstId++,
                startXFraction = startX,
                startYFraction = startY,
                tint = palette[(index + sideStep) % palette.size],
                sizeDp = 26f + ((index * 5) % 12).toFloat(),
                swayAmplitudeDp = 14f + ((index * 3) % 10).toFloat(),
                swayDirection = if (isLeftEdge) 1f else -1f,
                inwardDriftDp = if (isLeftEdge) (34f + sideStep * 4f) else -(34f + sideStep * 4f),
                delayMs = (sideStep * 42).coerceAtMost(320)
            )
            floatingHearts.add(burst)
        }
        while (floatingHearts.size > 28) {
            floatingHearts.removeAt(0)
        }
    }

    val spawnHeartAt: (Float, Float) -> Unit = { nx, ny ->
        if (!canExecuteOnline) {
            onBlockedOfflineAction?.invoke(null)
        } else if (!isHost) {
            val palette = listOf(
                HirayaCrimson,
                HirayaGold,
                HirayaGoldLight,
                Color(0xFFF59E0B),
                HirayaLiveCtaCyan
            )
            val idx = (nextHeartBurstId % palette.size).toInt()
            val burst = FloatingHeartBurst(
                id = nextHeartBurstId++,
                startXFraction = nx.coerceIn(0.45f, 0.94f),
                startYFraction = ny.coerceIn(0.28f, 0.88f),
                tint = palette[idx],
                sizeDp = 24f + ((nextHeartBurstId * 7L) % 10L).toFloat(),
                swayAmplitudeDp = 12f + ((nextHeartBurstId * 5L) % 14L).toFloat(),
                swayDirection = if (nextHeartBurstId % 2L == 0L) 1f else -1f
            )
            floatingHearts.add(burst)
            if (floatingHearts.size > 28) {
                floatingHearts.removeAt(0)
            }
            heartBurstNonce += 1
            localHeartBonus += 1
            onRecordHeartInteraction(room.id)
            lastHeartTapMs = System.currentTimeMillis()
            val nextTaps = heartComboTaps + 1
            if (nextTaps >= heartTapTarget) {
                heartComboTaps = heartTapTarget
                spawnSurpriseEdgeHearts()
            } else {
                heartComboTaps = nextTaps
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(PermissionUtils.hasPermission(context, Manifest.permission.CAMERA))
    }
    var hasAudioPermission by remember {
        mutableStateOf(PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO))
    }
    val hostLiveMediaState = liveMediaStatesByUid[room.hostUid]
    val myLiveMediaState = liveMediaStatesByUid[account.uid]
    val actualHostMicEnabled = if (isHost) {
        micEnabled && hasAudioPermission
    } else {
        when {
            liveKitStatus == LiveKitStatus.CONNECTED && room.hostUid in subscribedAudioUids -> true
            hostLiveMediaState != null -> hostLiveMediaState.isMicOn
            else -> room.hostUid !in remoteMutedAudioUids
        }
    }
    val actualHostCameraEnabled = if (isHost) {
        cameraEnabled
    } else {
        liveKitTracks[room.hostUid] != null || (hostLiveMediaState?.isCameraOn == true && !room.typeEnum.isVoiceOnly)
    }
    var localMicSpeaking by remember(room.id) { mutableStateOf(false) }

    LaunchedEffect(room.id, canPublishLive, micEnabled, hasAudioPermission, liveKitStatus) {
        val useLocalMicFallback = liveKitStatus == LiveKitStatus.FALLBACK_LOCAL ||
            liveKitStatus == LiveKitStatus.ERROR
        if (!canPublishLive || !micEnabled || !hasAudioPermission || !useLocalMicFallback) {
            localMicSpeaking = false
            return@LaunchedEffect
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            localMicSpeaking = false
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 16_000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull()
            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder?.release() }
                localMicSpeaking = false
                return@withContext
            }
            val buffer = ShortArray(minBuf / 2)
            var lastActiveMs = 0L
            try {
                recorder.startRecording()
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sumSq += s * s
                        }
                        val rms = kotlin.math.sqrt(sumSq / read)
                        val now = System.currentTimeMillis()
                        if (rms > 260.0) {
                            lastActiveMs = now
                            if (!localMicSpeaking) {
                                withContext(Dispatchers.Main) { localMicSpeaking = true }
                            }
                        } else if (now - lastActiveMs > 240L) {
                            if (localMicSpeaking) {
                                withContext(Dispatchers.Main) { localMicSpeaking = false }
                            }
                        }
                    } else {
                        delay(50L)
                    }
                }
            } catch (_: Throwable) {
                withContext(Dispatchers.Main) { localMicSpeaking = false }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                withContext(Dispatchers.Main) { localMicSpeaking = false }
            }
        }
    }

    val effectiveActiveSpeakerUids = remember(
        activeSpeakerUids,
        localMicSpeaking,
        account.uid,
        canPublishLive,
        micEnabled,
        hasAudioPermission,
        actualHostMicEnabled,
        room.hostUid,
        remoteMutedAudioUids
    ) {
        buildSet {
            activeSpeakerUids.forEach { uid ->
                if (uid == room.hostUid) {
                    if (actualHostMicEnabled) add(uid)
                } else if (uid !in remoteMutedAudioUids) {
                    add(uid)
                }
            }
            if (localMicSpeaking && canPublishLive && micEnabled && hasAudioPermission) {
                add(account.uid)
            }
            if (!micEnabled || !hasAudioPermission) {
                remove(account.uid)
            }
        }
    }
    var deniedCameraInDialog by remember { mutableStateOf(false) }
    var deniedAudioInDialog by remember { mutableStateOf(false) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val latestLiveKitStatus = androidx.compose.runtime.rememberUpdatedState(liveKitStatus)
    val latestCanExecuteOnline = androidx.compose.runtime.rememberUpdatedState(networkState.canExecuteOnlineAction)
    val latestRoomForResume = androidx.compose.runtime.rememberUpdatedState(room)
    val latestCanPublishForResume = androidx.compose.runtime.rememberUpdatedState(canPublishLive)
    val latestCamEnabledForResume = androidx.compose.runtime.rememberUpdatedState(cameraEnabled)
    val latestMicEnabledForResume = androidx.compose.runtime.rememberUpdatedState(micEnabled)
    val latestFrontCamForResume = androidx.compose.runtime.rememberUpdatedState(useFrontCamera)
    val latestRetryLiveKit = androidx.compose.runtime.rememberUpdatedState(onRetryLiveKit)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val camNow = PermissionUtils.hasPermission(context, Manifest.permission.CAMERA)
                val micNow = PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO)
                hasCameraPermission = camNow
                hasAudioPermission = micNow
                if (camNow) deniedCameraInDialog = false
                if (micNow) deniedAudioInDialog = false
                if (camNow && micNow) permissionNotice = null
                // Recover cleanly if the WebRTC session dropped while backgrounded without interrupting active streams
                if (!isLocalGuestSession &&
                    latestLiveKitStatus.value == LiveKitStatus.ERROR &&
                    latestCanExecuteOnline.value
                ) {
                    val activeRoom = latestRoomForResume.value
                    latestRetryLiveKit.value.invoke(
                        activeRoom,
                        latestCanPublishForResume.value,
                        !activeRoom.typeEnum.isVoiceOnly && latestCamEnabledForResume.value && camNow,
                        latestMicEnabledForResume.value && micNow,
                        latestFrontCamForResume.value
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            deniedAudioInDialog = false
            permissionNotice = null
            if (pendingMicEnable) {
                pendingMicEnable = false
                micEnabled = true
                if (mySeat != null) {
                    onToggleSeatMedia(room.id, mySeat, cameraEnabled, true)
                }
            }
        } else {
            pendingMicEnable = false
            micEnabled = false
            deniedAudioInDialog = true
            permissionNotice = "Microphone permission is off. Allow Mic in Settings to speak live."
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            deniedCameraInDialog = false
            permissionNotice = null
        } else {
            deniedCameraInDialog = true
            permissionNotice = "Camera permission is off. Allow Camera in Settings to broadcast video."
        }
        val pendingIdx = pendingSeatJoinIndex
        if (pendingIdx != null) {
            pendingSeatJoinIndex = null
            val targetIdx = if (pendingIdx >= 0) pendingIdx else firstOpenSeatIndex
            if (targetIdx != null) {
                val enableCam = pendingSeatJoinWithVideo && granted && !room.typeEnum.isVoiceOnly
                cameraEnabled = enableCam
                micEnabled = hasAudioPermission
                onJoinSeat(room, targetIdx, enableCam)
            }
        } else if (pendingCameraEnable) {
            pendingCameraEnable = false
            if (granted) {
                cameraEnabled = true
                if (mySeat != null) {
                    onToggleSeatMedia(room.id, mySeat, true, micEnabled)
                }
            }
        }
    }

    val joinModePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA]
            ?: PermissionUtils.hasPermission(context, Manifest.permission.CAMERA)
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO]
            ?: PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO)

        if (results[Manifest.permission.CAMERA] == false) deniedCameraInDialog = true
        if (results[Manifest.permission.RECORD_AUDIO] == false) deniedAudioInDialog = true
        if (!hasAudioPermission) {
            permissionNotice = "Microphone permission is off. Allow Mic in Settings to speak on stage."
        } else if (pendingSeatJoinWithVideo && !room.typeEnum.isVoiceOnly && !hasCameraPermission) {
            permissionNotice = "Camera permission is off. Joined with audio; enable Camera in Settings anytime."
        } else {
            permissionNotice = null
        }

        val pendingIdx = pendingSeatJoinIndex
        if (pendingIdx != null) {
            pendingSeatJoinIndex = null
            val targetIdx = if (pendingIdx >= 0) pendingIdx else firstOpenSeatIndex
            if (targetIdx != null) {
                val enableCam = pendingSeatJoinWithVideo && hasCameraPermission && !room.typeEnum.isVoiceOnly
                cameraEnabled = enableCam
                micEnabled = hasAudioPermission
                onJoinSeat(room, targetIdx, enableCam)
            }
        }
    }

    LaunchedEffect(room.id) {
        while (true) {
            delay(60_000L)
            onRecordWatchMinute()
        }
    }

    val initiallySeated = remember(room.id) {
        !isHost && seats.any { it.uid == account.uid }
    }
    var wasSeated by remember(room.id) { mutableStateOf(initiallySeated) }

    LaunchedEffect(room.id, isHost, mySeat?.seatIndex) {
        val isNowSeated = !isHost && mySeat != null
        if (isNowSeated && !wasSeated) {
            playSeatJoinNotificationSound(context)
        }
        wasSeated = isNowSeated
    }

    LaunchedEffect(mySeat?.seatIndex, mySeat?.isCameraOn, mySeat?.isMicOn) {
        if (mySeat != null) {
            val seatChanged = lastSyncedSeatIndex != mySeat.seatIndex
            lastSyncedSeatIndex = mySeat.seatIndex
            val withinLocalToggleWindow = !seatChanged &&
                (System.currentTimeMillis() - lastLocalMediaToggleAtMs) < 1_800L
            if (!withinLocalToggleWindow) {
                val wantsCam = mySeat.isCameraOn && !room.typeEnum.isVoiceOnly
                cameraEnabled = wantsCam
                micEnabled = mySeat.isMicOn
                if (!wantsCam) {
                    CameraFrameSnapshotCache.clearLocal(account.uid)
                }
                if (wantsCam && !hasCameraPermission && !promptedCamForApprovedSeat) {
                    promptedCamForApprovedSeat = true
                    pendingCameraEnable = true
                    camPermLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        } else {
            lastSyncedSeatIndex = null
            if (!isHost) {
                CameraFrameSnapshotCache.clearLocal(account.uid)
            }
        }
    }

    LaunchedEffect(myLiveMediaState?.nonce, myLiveMediaState?.isHostOverride) {
        val overrideState = myLiveMediaState ?: return@LaunchedEffect
        if (!isHost && overrideState.isHostOverride && overrideState.roomId == room.id && mySeat != null) {
            lastLocalMediaToggleAtMs = 0L
            val nextCam = overrideState.isCameraOn && !room.typeEnum.isVoiceOnly
            cameraEnabled = nextCam
            micEnabled = overrideState.isMicOn
            if (!nextCam) {
                CameraFrameSnapshotCache.clearLocal(account.uid)
            }
        }
    }

    LaunchedEffect(cameraEnabled, account.uid) {
        if (!cameraEnabled) {
            CameraFrameSnapshotCache.clearLocal(account.uid)
        }
    }

    LaunchedEffect(
        room.id,
        room.maxSeats,
        room.isInvitationMode,
        isHost,
        mySeat?.seatIndex,
        firstOpenSeatIndex,
        dismissedAutoJoinPrompt
    ) {
        if (
            room.maxSeats > 0 &&
            !room.isInvitationMode &&
            !isHost &&
            mySeat == null &&
            firstOpenSeatIndex != null &&
            !dismissedAutoJoinPrompt
        ) {
            delay(4_000L)
            if (
                mySeat == null &&
                firstOpenSeatIndex != null &&
                !room.isInvitationMode &&
                !dismissedAutoJoinPrompt
            ) {
                promptTargetSeatIndex = firstOpenSeatIndex
                showAutoJoinPrompt = true
            }
        } else if (mySeat != null) {
            showAutoJoinPrompt = false
        }
    }

    LaunchedEffect(room.id, canPublishLive, hasAudioPermission) {
        if (canPublishLive && !hasAudioPermission && !promptedAudioForPublish) {
            promptedAudioForPublish = true
            pendingMicEnable = micEnabled
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(room.id, isHost, cameraEnabled, hasCameraPermission) {
        if (isHost && !room.typeEnum.isVoiceOnly && cameraEnabled && !hasCameraPermission && !promptedCamForApprovedSeat) {
            promptedCamForApprovedSeat = true
            pendingCameraEnable = true
            camPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val deviceTier = remember(context) { DevicePerformance.tier(context) }
    val isFastNetwork = signalInfo.isFastAndStable || isLocalGuestSession
    val renderBudget = remember(deviceTier, room.typeEnum.isVoiceOnly, isWarmReentry, isFastNetwork) {
        LiveRoomStageCoordinator.renderBudgetFor(
            tier = deviceTier,
            isVoiceOnly = room.typeEnum.isVoiceOnly,
            isWarmReentry = isWarmReentry,
            isFastNetwork = isFastNetwork
        )
    }
    val shouldRunBroadcastCountdown = isHost && isFreshBroadcast
    var goLiveCountdownStep by remember(room.id, shouldRunBroadcastCountdown) {
        mutableIntStateOf(if (shouldRunBroadcastCountdown) 4 else 0)
    }
    // Priority 1 & 2 start immediately on Frame 1 so Go Live keeps camera preview seamless with zero dark gap
    var renderPhase by remember(room.id) {
        mutableStateOf(LiveRoomRenderPhase.ACTIVE_CAMERAS)
    }
    var anyCameraFirstFrameArrived by remember(room.id) { mutableStateOf(false) }
    val handleCameraFirstFrame = remember(room.id, onCameraFirstFrameRendered) {
        { uid: String ->
            anyCameraFirstFrameArrived = true
            onCameraFirstFrameRendered(room.id, uid)
        }
    }
    val hostExplicitlyCameraOff = !isHost && hostLiveMediaState?.isCameraOn == false

    // Track whether the room is genuinely waiting on a remote LiveKit connection or initial video track.
    val isWaitingForLiveKitMedia = !isHost &&
        !isLocalGuestSession &&
        (
            signalInfo.isOffline ||
                (
                    liveKitStatus != LiveKitStatus.FALLBACK_LOCAL &&
                        liveKitStatus != LiveKitStatus.IDLE &&
                        (
                            liveKitStatus != LiveKitStatus.CONNECTED ||
                                !isConnectedToCurrentRoom ||
                                (!room.typeEnum.isVoiceOnly && !hostExplicitlyCameraOff && liveKitTracks.isEmpty() && !anyCameraFirstFrameArrived)
                            )
                    )
            )

    var loadingGraceElapsed by remember(room.id) { mutableStateOf(false) }
    LaunchedEffect(room.id, isWaitingForLiveKitMedia, signalInfo.loadingOverlayGraceMs) {
        if (!isWaitingForLiveKitMedia) {
            loadingGraceElapsed = false
            return@LaunchedEffect
        }
        val graceMs = NetworkLoadingPolicy.graceDelayMs(signalInfo)
        if (graceMs <= 0L) {
            loadingGraceElapsed = true
        } else {
            loadingGraceElapsed = false
            delay(graceMs)
            loadingGraceElapsed = true
        }
    }

    // Once CONNECTED to a video room with zero remote tracks, wait briefly before concluding the
    // host intentionally turned their camera off so viewers are never trapped behind a blur veil.
    var hostCameraOffSettled by remember(room.id) { mutableStateOf(false) }
    LaunchedEffect(
        room.id,
        room.typeEnum.isVoiceOnly,
        liveKitStatus,
        isConnectedToCurrentRoom,
        liveKitTracks.isNotEmpty(),
        anyCameraFirstFrameArrived,
        signalInfo.isUnstable
    ) {
        if (room.typeEnum.isVoiceOnly || liveKitTracks.isNotEmpty() || anyCameraFirstFrameArrived) {
            hostCameraOffSettled = false
            return@LaunchedEffect
        }
        if (liveKitStatus == LiveKitStatus.CONNECTED && isConnectedToCurrentRoom) {
            hostCameraOffSettled = false
            delay(LiveRoomStageCoordinator.hostCameraOffSettleMs(signalInfo))
            hostCameraOffSettled = true
        } else {
            hostCameraOffSettled = false
        }
    }

    // Reconnect LiveKit once per verified network recovery (automatic grace-period/offline
    // restoration via reconnectionGeneration OR manual Refresh via reloadGeneration).
    val recoveryToken = networkState.reloadGeneration + networkState.reconnectionGeneration
    var lastHandledRecoveryToken by remember(room.id) { mutableLongStateOf(recoveryToken) }
    LaunchedEffect(room.id, recoveryToken, canExecuteOnline, hideOnlineContent, isLocalGuestSession) {
        if (isLocalGuestSession || hideOnlineContent || !canExecuteOnline) return@LaunchedEffect
        if (recoveryToken > lastHandledRecoveryToken) {
            lastHandledRecoveryToken = recoveryToken
            if (liveKitStatus != LiveKitStatus.CONNECTED || !isConnectedToCurrentRoom) {
                onRetryLiveKit(
                    room,
                    canPublishLive,
                    !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission,
                    micEnabled && hasAudioPermission,
                    useFrontCamera
                )
            }
        }
    }

    val showLiveKitFailureOverlay = !hideOnlineContent &&
        !isLocalGuestSession &&
        !isHost &&
        liveKitStatus == LiveKitStatus.ERROR

    val showColdLoadingCover = !hideOnlineContent &&
        !showLiveKitFailureOverlay &&
        LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
            isHost = isHost,
            isVoiceOnly = room.typeEnum.isVoiceOnly,
            isLocalGuestSession = isLocalGuestSession,
            liveKitStatus = liveKitStatus,
            isConnectedToCurrentRoom = isConnectedToCurrentRoom,
            signalInfo = signalInfo,
            hasAnyVideoTrack = liveKitTracks.isNotEmpty(),
            hasFirstCameraFrame = anyCameraFirstFrameArrived,
            graceWindowElapsed = loadingGraceElapsed,
            hostCameraOffSettled = hostCameraOffSettled,
            hostExplicitlyCameraOff = hostExplicitlyCameraOff
        )

    LaunchedEffect(room.id, renderBudget, shouldRunBroadcastCountdown) {
        // Yield Frame 1 so base gradient + top-right buttons + active camera renderer attach immediately
        withFrameNanos { }
        if (shouldRunBroadcastCountdown) {
            // Host Go LIVE cadence: camera already live on Frame 1 -> 3 (circles + bar) -> 2 (wallpaper + notice) -> 1 (full chrome) -> Live
            renderPhase = LiveRoomRenderPhase.ACTIVE_CAMERAS
            delay(180L)
            goLiveCountdownStep = 3
            renderPhase = LiveRoomRenderPhase.COMPLETE_SEAT_GRID
            delay(820L)
            goLiveCountdownStep = 2
            renderPhase = LiveRoomRenderPhase.SECONDARY_UI
            delay(820L)
            goLiveCountdownStep = 1
            delay(820L)
            goLiveCountdownStep = 0
            return@LaunchedEffect
        }
        if (renderBudget.seatGridDelayMs > 0L) {
            delay(renderBudget.seatGridDelayMs)
        }
        if (!renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)) {
            renderPhase = LiveRoomRenderPhase.COMPLETE_SEAT_GRID
        }
        val secondaryDelay = if (!anyCameraFirstFrameArrived) {
            renderBudget.secondaryUiMaxDelayMs
        } else {
            renderBudget.wallpaperFadeDelayMs.coerceAtMost(90L)
        }
        if (secondaryDelay > 0L) {
            delay(secondaryDelay)
        }
        if (!renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)) {
            renderPhase = LiveRoomRenderPhase.SECONDARY_UI
        }
    }

    LaunchedEffect(room.id, anyCameraFirstFrameArrived, renderPhase, shouldRunBroadcastCountdown) {
        if (!shouldRunBroadcastCountdown && anyCameraFirstFrameArrived && renderPhase == LiveRoomRenderPhase.COMPLETE_SEAT_GRID) {
            val fastDelay = renderBudget.wallpaperFadeDelayMs.coerceAtMost(75L)
            if (fastDelay > 0L) delay(fastDelay)
            if (!renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)) {
                renderPhase = LiveRoomRenderPhase.SECONDARY_UI
            }
        }
    }
    val isWallpaperReady = LiveRoomStageCoordinator.isWallpaperReadyForPhase(
        phase = renderPhase,
        isFreshHostBroadcast = shouldRunBroadcastCountdown,
        countdownStep = goLiveCountdownStep
    )

    val currentYouTubeId = room.youtubeVideo?.videoId.orEmpty()
    // Defer WebView prewarm off Frame 1 so it never blocks camera attachment, audio, or navigation slide
    LaunchedEffect(room.id, currentYouTubeId.isNotBlank(), renderPhase) {
        if (currentYouTubeId.isNotBlank()) {
            if (renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)) {
                HirayaYouTubeWarmer.prewarm(context.applicationContext)
            }
        } else if (renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)) {
            delay(renderBudget.youtubePrewarmDelayMs)
            HirayaYouTubeWarmer.prewarm(context.applicationContext)
        }
    }

    LaunchedEffect(room.id, isHost, canPublishLive, hideOnlineContent) {
        if (hideOnlineContent) return@LaunchedEffect
        onConnectLiveKit(
            room,
            canPublishLive,
            !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission,
            micEnabled && hasAudioPermission,
            useFrontCamera
        )
    }

    // Deduplicated media-control sync (merged previous dual LaunchedEffects to avoid double-sync on entry)
    val lastSyncedMediaTuple = remember(room.id) { arrayOfNulls<String>(1) }
    LaunchedEffect(
        room.id,
        liveKitStatus,
        canPublishLive,
        cameraEnabled,
        micEnabled,
        hasCameraPermission,
        hasAudioPermission,
        currentYouTubeId
    ) {
        val wantCam = !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission
        val wantMic = micEnabled && hasAudioPermission
        val syncKey = "$liveKitStatus|$canPublishLive|$wantCam|$wantMic|$currentYouTubeId"
        if (lastSyncedMediaTuple[0] == syncKey) return@LaunchedEffect
        lastSyncedMediaTuple[0] = syncKey
        if (liveKitStatus == LiveKitStatus.CONNECTED) {
            onSyncLiveKitControls(canPublishLive, wantCam, wantMic)
        }
    }

    val latestGiftMsg = remember(messages) { messages.lastOrNull { it.type == "gift" } }
    LaunchedEffect(latestGiftMsg?.id) {
        if (latestGiftMsg != null) {
            bannerGiftMessage = latestGiftMsg
            delay(3600L)
            bannerGiftMessage = null
        }
    }

    val roomEnteredAtMs = remember(room.id) { System.currentTimeMillis() }
    val consumedReactionKeys = remember(room.id) { mutableSetOf<String>() }
    val visibleSeatReactionsByUid = remember(room.id) { mutableStateMapOf<String, LiveSeatReaction>() }
    val reactionScope = rememberCoroutineScope()

    LaunchedEffect(room.id, seatReactions) {
        seatReactions.forEach { reaction ->
            val key = "${reaction.uid}:${reaction.nonce}:${reaction.emojiId}"
            val tsMs = reaction.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            if (tsMs >= roomEnteredAtMs - 5_000L && consumedReactionKeys.add(key)) {
                reactionScope.launch {
                    visibleSeatReactionsByUid[reaction.uid] = reaction
                    delay(3_800L)
                    if (visibleSeatReactionsByUid[reaction.uid]?.nonce == reaction.nonce) {
                        visibleSeatReactionsByUid.remove(reaction.uid)
                    }
                }
            }
        }
    }

    val activePk = pkBattles.firstOrNull {
        it.status in setOf("pending", "active") && (
            it.id == room.pkBattleId ||
                it.challengerRoomId == room.id ||
                it.opponentRoomId == room.id
            )
    }

    val isSecondaryUiReady = renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)
    val roomGiftTransactions by produceState<List<GiftTransaction>>(
        initialValue = emptyList(),
        key1 = room.id,
        key2 = isSecondaryUiReady,
        key3 = giftTransactions
    ) {
        value = if (!isSecondaryUiReady || giftTransactions.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                giftTransactions.filter { it.roomId == room.id }
            }
        }
    }
    val seatReactionsSnapshot by remember(room.id) {
        derivedStateOf {
            if (visibleSeatReactionsByUid.isEmpty()) emptyMap() else visibleSeatReactionsByUid.toMap()
        }
    }
    val topSupporters by produceState<List<TopRoomSupporter>>(
        initialValue = emptyList(),
        room.id,
        isSecondaryUiReady,
        roomGiftTransactions,
        members,
        viewers
    ) {
        value = if (!isSecondaryUiReady) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                computeRoomSupporters(room.id, roomGiftTransactions, members, viewers)
            }
        }
    }
    val hostMember = remember(members, room.hostUid) {
        members.firstOrNull { it.uid == room.hostUid }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isTypingActive = isComposerExpanded || isImeVisible

    BackHandler(enabled = isComposerExpanded || isImeVisible) {
        isComposerExpanded = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val chatScroll = rememberLazyListState()
    LaunchedEffect(messages.size, isComposerExpanded, isImeVisible) {
        if (messages.isNotEmpty()) {
            chatScroll.animateScrollToItem(messages.lastIndex)
        }
    }

    val joinSeatWithMode: (Int, Boolean) -> Unit = { seatIdx, withVideo ->
        if (room.isInvitationMode && !canManageSeats) {
            onRequestSeat(room.id, if (withVideo && !room.typeEnum.isVoiceOnly) "video" else "voice")
        } else {
            val needCamera = withVideo && !room.typeEnum.isVoiceOnly && !hasCameraPermission
            val needAudio = !hasAudioPermission
            if (needCamera || needAudio) {
                pendingSeatJoinIndex = seatIdx
                pendingSeatJoinWithVideo = withVideo
                val perms = buildList {
                    if (needCamera) add(Manifest.permission.CAMERA)
                    if (needAudio) add(Manifest.permission.RECORD_AUDIO)
                }.toTypedArray()
                joinModePermLauncher.launch(perms)
            } else {
                val enableCam = withVideo && !room.typeEnum.isVoiceOnly
                cameraEnabled = enableCam
                micEnabled = true
                onJoinSeat(room, seatIdx, enableCam)
            }
        }
    }

    val openJoinModePromptOrRequest: (Int?) -> Unit = { preferredSeatIdx ->
        val currentSeat = mySeat
        if (!isHost && currentSeat != null && preferredSeatIdx != null) {
            if (preferredSeatIdx != currentSeat.seatIndex) {
                onMoveSeat(
                    room,
                    currentSeat.seatIndex,
                    preferredSeatIdx,
                    if (room.typeEnum.isVoiceOnly) false else cameraEnabled,
                    micEnabled
                )
            }
        } else {
            val targetIdx = preferredSeatIdx ?: firstOpenSeatIndex
            if (room.isInvitationMode) {
                onRequestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video")
            } else if (targetIdx != null) {
                promptTargetSeatIndex = targetIdx
                showAutoJoinPrompt = true
            } else {
                showRequestsSheet = true
            }
        }
    }

    val toggleMicAction = {
        userModifiedMedia = true
        lastLocalMediaToggleAtMs = System.currentTimeMillis()
        val nextMic = !micEnabled
        if (nextMic && !hasAudioPermission) {
            if (deniedAudioInDialog) {
                PermissionUtils.openAppSettings(context)
            } else {
                pendingMicEnable = true
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            micEnabled = nextMic
            if (isHost) {
                onPublishHostMediaState(room, cameraEnabled, nextMic)
            } else if (mySeat != null) {
                onToggleSeatMedia(room.id, mySeat, cameraEnabled, nextMic)
            }
        }
    }

    val toggleCameraAction = {
        userModifiedMedia = true
        lastLocalMediaToggleAtMs = System.currentTimeMillis()
        if (!hasCameraPermission) {
            if (deniedCameraInDialog) {
                PermissionUtils.openAppSettings(context)
            } else {
                pendingCameraEnable = true
                camPermLauncher.launch(Manifest.permission.CAMERA)
            }
        } else {
            val nextCam = !cameraEnabled
            cameraEnabled = nextCam
            if (!nextCam) {
                CameraFrameSnapshotCache.clearLocal(account.uid)
            }
            if (isHost) {
                onPublishHostMediaState(room, nextCam, micEnabled)
            } else if (mySeat != null) {
                onToggleSeatMedia(room.id, mySeat, nextCam, micEnabled)
            }
        }
    }

    val flipCameraAction = {
        userModifiedMedia = true
        useFrontCamera = !useFrontCamera
        if (liveKitStatus == LiveKitStatus.CONNECTED) {
            onSwitchLiveKitCamera()
        }
    }

    val switchableRooms = remember(otherLiveRooms, room) {
        val active = otherLiveRooms.filter { it.isActive }
        if (active.any { it.id == room.id }) active else listOf(room) + active
    }
    val currentRoomIndex = remember(switchableRooms, room.id) {
        switchableRooms.indexOfFirst { it.id == room.id }.coerceAtLeast(0)
    }
    val canSwipeRooms = !isHost &&
        mySeat == null &&
        !isTypingActive &&
        switchableRooms.size > 1 &&
        !showSignalPopover &&
        !showExitConfirmDialog &&
        !showGiftSheet &&
        !showMenuSheet &&
        !showRequestsSheet &&
        !showViewersSheet &&
        !showTasksSheet &&
        !showStickersSheet &&
        !showCustomizeSheet &&
        !showOwnSeatControlSheet &&
        activeRankingTab == null &&
        !showYouTubeSheet &&
        inspectedEvent == null

    val scope = rememberCoroutineScope()
    val dragOffsetY = remember(room.id) { Animatable(0f) }
    var isTransitioningRoom by remember(room.id) { mutableStateOf(false) }

    LaunchedEffect(isTransitioningRoom) {
        if (isTransitioningRoom) {
            delay(450L)
            isTransitioningRoom = false
            dragOffsetY.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenHeight = maxHeight
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val swipeThresholdPx = (containerHeightPx * 0.20f)
            .coerceIn(with(density) { 84.dp.toPx() }, with(density) { 175.dp.toPx() })
        val currentDragPx = dragOffsetY.value
        val incomingRoom = remember(canSwipeRooms, currentDragPx, currentRoomIndex, switchableRooms) {
            when {
                !canSwipeRooms || abs(currentDragPx) <= 1f -> null
                currentDragPx < 0f -> switchableRooms[(currentRoomIndex + 1) % switchableRooms.size]
                else -> switchableRooms[(currentRoomIndex - 1 + switchableRooms.size) % switchableRooms.size]
            }?.takeIf { it.id != room.id }
        }

        // Adjacent Live Room Preview sliding in smoothly as user drags vertically
        if (incomingRoom != null) {
            val incomingTranslationY = if (currentDragPx < 0f) {
                containerHeightPx + currentDragPx
            } else {
                -containerHeightPx + currentDragPx
            }
            AdjacentLiveRoomPreviewCard(
                room = incomingRoom,
                directionLabel = if (currentDragPx < 0f) "Next Live" else "Previous Live",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = incomingTranslationY }
            )
        }

        // Current Live Room Container (tracks finger 1:1 during vertical drag)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = currentDragPx }
                .pointerInput(room.id, isHost, isTypingActive) {
                    detectTapGestures { offset ->
                        if (!isHost && !isTypingActive && size.width > 0 && size.height > 0 && offset.x >= size.width * 0.42f) {
                            spawnHeartAt(offset.x / size.width.toFloat(), offset.y / size.height.toFloat())
                        }
                    }
                }
                .pointerInput(room.id, canSwipeRooms, currentRoomIndex, switchableRooms.size, containerHeightPx) {
                    if (!canSwipeRooms) return@pointerInput
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                            scope.launch { dragOffsetY.stop() }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (isTransitioningRoom) return@detectVerticalDragGestures
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val nextOffset = (dragOffsetY.value + dragAmount)
                                .coerceIn(-containerHeightPx * 0.94f, containerHeightPx * 0.94f)
                            scope.launch { dragOffsetY.snapTo(nextOffset) }
                        },
                        onDragCancel = {
                            if (!isTransitioningRoom) {
                                scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        },
                        onDragEnd = {
                            if (isTransitioningRoom) return@detectVerticalDragGestures
                            val velocityY = velocityTracker.calculateVelocity().y
                            val curOffset = dragOffsetY.value
                            val shouldGoNext = curOffset <= -swipeThresholdPx || (velocityY < -720f && curOffset < -24f)
                            val shouldGoPrev = curOffset >= swipeThresholdPx || (velocityY > 720f && curOffset > 24f)
                            scope.launch {
                                when {
                                    shouldGoNext -> {
                                        val next = switchableRooms[(currentRoomIndex + 1) % switchableRooms.size]
                                        if (next.id != room.id) {
                                            isTransitioningRoom = true
                                            dragOffsetY.animateTo(
                                                targetValue = -containerHeightPx,
                                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                            )
                                            onNavigateToRoom(next)
                                        } else {
                                            dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                        }
                                    }
                                    shouldGoPrev -> {
                                        val prev = switchableRooms[(currentRoomIndex - 1 + switchableRooms.size) % switchableRooms.size]
                                        if (prev.id != room.id) {
                                            isTransitioningRoom = true
                                            dragOffsetY.animateTo(
                                                targetValue = containerHeightPx,
                                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                            )
                                            onNavigateToRoom(prev)
                                        } else {
                                            dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                        }
                                    }
                                    else -> {
                                        dragOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
        ) {
            // 1. Instant GPU Stage Base Gradient (zero bitmap decode on Frame 1) + Deferred Theme Wallpaper
            val stageBgKey = HirayaDrawables.resolveStageBackgroundKey(room)
            val baseStageGradient = remember {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF7D5EC6),
                        Color(0xFF5A5CB2),
                        Color(0xFF3E4B8E),
                        Color(0xFF28305E)
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseStageGradient)
            )
            val wallpaperAlphaState = animateFloatAsState(
                targetValue = if (isWallpaperReady) 1f else 0f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "stage_wallpaper_alpha"
            )
            val showWallpaperLayer by remember(isWallpaperReady) {
                derivedStateOf { isWallpaperReady || wallpaperAlphaState.value > 0.01f }
            }
            if (showWallpaperLayer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = wallpaperAlphaState.value }
                ) {
                    HirayaImage(
                        urlOrKey = stageBgKey,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.20f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                }
            }

            val hostVideoTrack = liveKitTracks[room.hostUid]
            val showSoloLiveKitVideo = !hideOnlineContent &&
                !showLiveKitFailureOverlay &&
                !room.typeEnum.isVoiceOnly &&
                room.maxSeats == 0 &&
                hostVideoTrack != null &&
                (!isHost || cameraEnabled) &&
                (liveKitStatus == LiveKitStatus.CONNECTED || liveKitStatus == LiveKitStatus.CONNECTING)
            val soloCameraShouldHoldFrame = room.maxSeats == 0 &&
                !hideOnlineContent &&
                !showLiveKitFailureOverlay &&
                !room.typeEnum.isVoiceOnly &&
                ((isHost && cameraEnabled && hasCameraPermission) || (!isHost && actualHostCameraEnabled))
            val soloCachedFrame = if (soloCameraShouldHoldFrame && !showSoloLiveKitVideo) {
                CameraFrameSnapshotCache.getForParticipant(room.hostUid, fallbackToLocal = isHost)
            } else {
                null
            }
            if (showSoloLiveKitVideo && hostVideoTrack != null) {
                androidx.compose.runtime.key(room.id, room.hostUid) {
                    LiveKitVideoRendererView(
                        track = hostVideoTrack,
                        mirror = CameraPipelineConfig.SHOULD_MIRROR_LIVEKIT_LOCAL_VIDEO,
                        filterId = if (isHost) filterId else "none",
                        beautyAdjust = if (isHost) beautyAdjust else BeautyAdjustState(),
                        fillLightMode = if (isHost) fillLightMode else "off",
                        participantUid = room.hostUid,
                        isLocalParticipant = isHost,
                        reconnectionGeneration = reconnectionGeneration,
                        onInitRenderer = onInitLiveKitRenderer,
                        onFirstFrameRendered = handleCameraFirstFrame,
                        placeholder = {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HirayaImage(
                                    urlOrKey = stageBgKey,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    HirayaAvatar(
                                        imageUrl = room.hostAvatar,
                                        displayName = room.hostName,
                                        size = 86.dp,
                                        showRing = true
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Transparent, Color.Black.copy(0.84f))))
                )
            } else if (
                room.maxSeats == 0 &&
                LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
                    isVoiceOnly = room.typeEnum.isVoiceOnly,
                    isLocalPublisher = isHost || mySeat != null,
                    localCameraEnabled = cameraEnabled,
                    hasCameraPermission = hasCameraPermission,
                    hasLiveKitTrack = showSoloLiveKitVideo,
                    isAcquiringLocalCamera = isAcquiringLocalCamera,
                    liveKitStatus = liveKitStatus
                )
            ) {
                LiveCameraPreviewSurface(
                    useFrontCamera = useFrontCamera,
                    cameraEnabled = cameraEnabled,
                    hasCameraPermission = hasCameraPermission,
                    filterId = filterId,
                    fillLightMode = fillLightMode,
                    effectId = "none",
                    beautyAdjust = beautyAdjust,
                    snapshotKey = room.hostUid.ifBlank { CameraFrameSnapshotCache.LOCAL_KEY },
                    onRequestCameraPermission = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Transparent, Color.Black.copy(0.84f))))
                )
            } else if (soloCachedFrame != null) {
                CachedCameraFrameLayer(
                    frame = soloCachedFrame,
                    filterId = if (isHost) filterId else "none",
                    beautyAdjust = if (isHost) beautyAdjust else BeautyAdjustState(),
                    fillLightMode = if (isHost) fillLightMode else "off",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Transparent, Color.Black.copy(0.84f))))
                )
            }

            // Stage Effects Layer
            if (effectId != "none") {
                StageEffectOverlayLayer(
                    effectId = effectId,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. Foreground Live Stage Overlay (Stage + Anchored Chat/Input Overlay above keyboard)
            val isYouTubeOpen = !room.youtubeVideo?.videoId.isNullOrBlank()
            val chatMaxHeight = when {
                isTypingActive -> (screenHeight * 0.28f).coerceIn(160.dp, 225.dp)
                isYouTubeOpen && room.maxSeats > 5 -> (screenHeight * 0.29f).coerceIn(165.dp, 250.dp)
                isYouTubeOpen && room.maxSeats > 0 -> (screenHeight * 0.34f).coerceIn(190.dp, 285.dp)
                room.maxSeats > 0 -> (screenHeight * 0.37f).coerceIn(205.dp, 305.dp)
                else -> (screenHeight * 0.46f).coerceIn(250.dp, 370.dp)
            }
            val isToolbarReady = !showColdLoadingCover && renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)
            val bottomToolbarAlphaState = animateFloatAsState(
                targetValue = if (isToolbarReady) 1f else 0f,
                animationSpec = tween(durationMillis = if (isFastNetwork) 110 else 180, easing = FastOutSlowInEasing),
                label = "staged_bottom_toolbar_alpha"
            )
            val secondaryUiAlphaState = animateFloatAsState(
                targetValue = if (!showColdLoadingCover && isSecondaryUiReady) 1f else 0f,
                animationSpec = tween(durationMillis = if (isFastNetwork) 110 else 200, easing = FastOutSlowInEasing),
                label = "staged_secondary_ui_alpha"
            )

            // Connection-driven recovery & blurred loading overlays (sit BEHIND top-right utility buttons).
            val stageLoadingLabel = remember(signalInfo, liveKitStatus, liveRoomJoinProgress, room.id) {
                val stageForRoom = liveRoomJoinProgress.takeIf { it.roomId == room.id }?.stage
                when {
                    stageForRoom != null && stageForRoom.isInProgress && !signalInfo.isOffline ->
                        stageForRoom.label
                    liveKitStatus == LiveKitStatus.CONNECTING && !signalInfo.isUnstable ->
                        "Joining live room..."
                    else -> NetworkLoadingPolicy.loadingStatusLabel(
                        signalInfo = signalInfo,
                        isReconnecting = liveKitStatus == LiveKitStatus.ERROR
                    )
                }
            }
            if (hideOnlineContent) {
                ConnectionLostStateView(
                    networkState = networkState,
                    onRefresh = onRefreshNetwork,
                    secondaryActionLabel = "Leave Room",
                    onSecondaryAction = onLeave,
                    containerTestTag = "live_offline_state_view",
                    refreshButtonTestTag = "live_offline_refresh_button"
                )
            } else if (showLiveKitFailureOverlay) {
                LiveRoomConnectionFailureOverlay(
                    message = liveKitMessage.orEmpty(),
                    isRetrying = false,
                    onRetry = {
                        onRetryLiveKit(
                            room,
                            canPublishLive,
                            !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission,
                            micEnabled && hasAudioPermission,
                            useFrontCamera
                        )
                    },
                    onLeave = onLeave
                )
            } else {
                NetworkBlurredLoadingOverlay(
                    visible = showColdLoadingCover,
                    label = stageLoadingLabel,
                    coverImageUrlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                    scrimColors = listOf(
                        Color(0xD87D5EC6),
                        Color(0xE04E4E9B),
                        Color(0xEC262D5A)
                    ),
                    testTag = "live_cold_loading_cover"
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .stableStatusAndCutoutTopPadding()
                    .stableNavigationBarsPadding()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactLiveHostHeader(
                    room = room,
                    isHost = isHost,
                    renderPhase = if (hideOnlineContent || showLiveKitFailureOverlay || showColdLoadingCover) {
                        LiveRoomRenderPhase.SHELL_AND_MEDIA
                    } else {
                        renderPhase
                    },
                    isFollowingHost = isFollowingHost,
                    isHostSpeaking = room.hostUid in effectiveActiveSpeakerUids,
                        hostVerified = hostMember?.isVerifiedBadge == true,
                        hostBigoId = room.hostBigoId.ifBlank { hostMember?.bigoId.orEmpty() },
                        viewers = viewers,
                        seatedGuestCount = seats.size,
                        giftTransactions = roomGiftTransactions,
                        topSupporters = topSupporters,
                        dailyTask = dailyTask,
                        taskCycle = taskCycle,
                        taskConfig = taskConfig,
                        currentUid = account.uid,
                        claimedIds = userTaskClaims.map { it.id }.toSet(),
                        localHeartBonus = localHeartBonus,
                        heartTapProgress = heartTapProgress,
                        liveKitStatus = liveKitStatus,
                        isFullscreen = isFullscreenStage,
                        onToggleFullscreen = { isFullscreenStage = !isFullscreenStage },
                        onToggleSignalPopover = { showSignalPopover = !showSignalPopover },
                        onToggleFollowHost = onToggleFollowHost,
                        onOpenMenu = { showMenuSheet = true },
                        onOpenRanking = { tab -> activeRankingTab = tab },
                        onOpenRichRank = { activeRankingTab = LiveRankTab.RICH },
                        onOpenTasks = {
                            tasksSheetInitialTab = 1
                            showTasksSheet = true
                        },
                        onOpenTasksTab = { tabIdx ->
                            tasksSheetInitialTab = tabIdx
                            showTasksSheet = true
                        },
                        onOpenViewers = { showViewersSheet = true },
                    onMinimize = onMinimize,
                    onCloseOrExit = { showExitConfirmDialog = true }
                )

                if (!hideOnlineContent && !showLiveKitFailureOverlay) {
                // Permission Notice Banner when Camera or Mic is denied while publishing
                AnimatedVisibility(
                    visible = !permissionNotice.isNullOrBlank() && canPublishLive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Surface(
                        color = Color(0xD91A0D2E),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = permissionNotice.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White,
                                    fontSize = 11.5.sp
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = HirayaLiveCtaCyan,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable { PermissionUtils.openAppSettings(context) }
                            ) {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(
                                onClick = { permissionNotice = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss permission alert",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Gift Celebration Pill (Priority 4 — secondary UI)
                AnimatedVisibility(
                    visible = isSecondaryUiReady && bannerGiftMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    bannerGiftMessage?.let { giftMsg ->
                        Surface(
                            color = Color(0xEB1A140A),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HirayaGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(giftMsg.giftIcon.ifBlank { "\uD83C\uDF81" }, fontSize = 18.sp)
                                Text(
                                    text = "${giftMsg.senderName} ${giftMsg.text}",
                                    style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Milestone Completion Celebration Pill (Priority 4 — secondary UI)
                AnimatedVisibility(
                    visible = isSecondaryUiReady && milestoneCelebrationLevel != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    milestoneCelebrationLevel?.let { unlockedLevel ->
                        val msCfg = taskConfig.milestones.firstOrNull { it.level == unlockedLevel }
                        Surface(
                            onClick = {
                                onDismissMilestoneCelebration()
                                tasksSheetInitialTab = 1
                                showTasksSheet = true
                            },
                            color = HirayaObsidian.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.5.dp, HirayaCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("milestone_celebration_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("\uD83C\uDF89", fontSize = 16.sp)
                                    Text(
                                        text = "Milestone Lv.$unlockedLevel Unlocked! ${msCfg?.title.orEmpty()} — Tap to claim",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = HirayaCyan,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Claim",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                        }
                    }
                }

                val onGridJoinSeat = remember(room.id) {
                    { _: LiveRoom, seatIdx: Int, _: Boolean -> openJoinModePromptOrRequest(seatIdx) }
                }
                val onGridTapOwnSeat = remember(room.id) {
                    { _: LiveRoomSeat -> showOwnSeatControlSheet = true }
                }
                val onGridTapGuestForGift = remember(room.id) {
                    { seat: LiveRoomSeat ->
                        giftTargetUid = seat.uid
                        showGiftSheet = true
                    }
                }
                val activeYouTube = room.youtubeVideo?.takeIf { it.videoId.isNotBlank() }
                if (activeYouTube != null) {
                    // Edge-to-edge YouTube Watch-Together + flush 4/6/9/12 seat grid directly below
                    Column(modifier = Modifier.fillMaxWidth()) {
                        YouTubeWatchTogetherCard(
                            yt = activeYouTube,
                            canManage = canManageYouTube,
                            onOpenPlaylist = { showYouTubeSheet = true },
                            onSyncPlayback = { playing, posMs ->
                                onSyncYouTubePlayback(room.id, playing, posMs)
                            },
                            onStop = { onStopYouTube(room.id) }
                        )
                        if (room.maxSeats > 0) {
                            StageMultiGuestGrid(
                                room = room,
                                account = account,
                                isHost = isHost,
                                seats = seats,
                                seatReactionsByUid = seatReactionsSnapshot,
                                giftTransactions = roomGiftTransactions,
                                liveKitStatus = liveKitStatus,
                                liveKitTracks = liveKitTracks,
                                activeSpeakerUids = effectiveActiveSpeakerUids,
                                subscribedAudioUids = subscribedAudioUids,
                                remoteMutedAudioUids = remoteMutedAudioUids,
                                isAcquiringLocalCamera = isAcquiringLocalCamera,
                                liveMediaStatesByUid = liveMediaStatesByUid,
                                hostCameraEnabled = actualHostCameraEnabled,
                                hostMicEnabled = actualHostMicEnabled,
                                localCameraEnabled = cameraEnabled,
                                localMicEnabled = micEnabled,
                                hasCameraPermission = hasCameraPermission,
                                hasAudioPermission = hasAudioPermission,
                                useFrontCamera = useFrontCamera,
                                filterId = filterId,
                                beautyAdjust = beautyAdjust,
                                fillLightMode = fillLightMode,
                                hostLevel = hostMember?.userLevel ?: account.userLevel,
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                onToggleSeatLock = onToggleSeatLock,
                                onJoinSeat = onGridJoinSeat,
                                onLeaveSeat = onLeaveSeat,
                                onTapOwnSeat = onGridTapOwnSeat,
                                onTapGuestForGift = onGridTapGuestForGift,
                                isYouTubeOpen = true,
                                renderPhase = if (showColdLoadingCover) LiveRoomRenderPhase.SHELL_AND_MEDIA else renderPhase,
                                reconnectionGeneration = reconnectionGeneration,
                                onCameraFirstFrameRendered = handleCameraFirstFrame
                            )
                        }
                    }
                } else if (room.maxSeats > 0) {
                    // Multi-Guest / Voice Seat Grid when maxSeats > 0 (normal non-YouTube stage)
                    if (room.typeEnum.isVoiceOnly) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                        ) {
                            val desiredBottom = if (isTypingActive) 24.dp else (chatMaxHeight * 0.54f) + 52.dp
                            val safeBottom = desiredBottom.coerceAtMost((maxHeight - 245.dp).coerceAtLeast(0.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = safeBottom),
                                contentAlignment = Alignment.Center
                            ) {
                                StageMultiGuestGrid(
                                    room = room,
                                    account = account,
                                    isHost = isHost,
                                    seats = seats,
                                    seatReactionsByUid = seatReactionsSnapshot,
                                    giftTransactions = roomGiftTransactions,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = effectiveActiveSpeakerUids,
                                    subscribedAudioUids = subscribedAudioUids,
                                    remoteMutedAudioUids = remoteMutedAudioUids,
                                    isAcquiringLocalCamera = isAcquiringLocalCamera,
                                    liveMediaStatesByUid = liveMediaStatesByUid,
                                    hostCameraEnabled = actualHostCameraEnabled,
                                    hostMicEnabled = actualHostMicEnabled,
                                    localCameraEnabled = cameraEnabled,
                                    localMicEnabled = micEnabled,
                                    hasCameraPermission = hasCameraPermission,
                                    hasAudioPermission = hasAudioPermission,
                                    useFrontCamera = useFrontCamera,
                                    filterId = filterId,
                                    beautyAdjust = beautyAdjust,
                                    fillLightMode = fillLightMode,
                                    hostLevel = hostMember?.userLevel ?: account.userLevel,
                                    onInitLiveKitRenderer = onInitLiveKitRenderer,
                                    onToggleSeatLock = onToggleSeatLock,
                                    onJoinSeat = onGridJoinSeat,
                                    onLeaveSeat = onLeaveSeat,
                                    onTapOwnSeat = onGridTapOwnSeat,
                                    onTapGuestForGift = onGridTapGuestForGift,
                                    renderPhase = if (showColdLoadingCover) LiveRoomRenderPhase.SHELL_AND_MEDIA else renderPhase,
                                    reconnectionGeneration = reconnectionGeneration,
                                    onCameraFirstFrameRendered = handleCameraFirstFrame
                                )
                            }
                        }
                    } else {
                        StageMultiGuestGrid(
                            room = room,
                            account = account,
                            isHost = isHost,
                            seats = seats,
                            seatReactionsByUid = seatReactionsSnapshot,
                            giftTransactions = roomGiftTransactions,
                            liveKitStatus = liveKitStatus,
                            liveKitTracks = liveKitTracks,
                            activeSpeakerUids = effectiveActiveSpeakerUids,
                            subscribedAudioUids = subscribedAudioUids,
                            remoteMutedAudioUids = remoteMutedAudioUids,
                            isAcquiringLocalCamera = isAcquiringLocalCamera,
                            liveMediaStatesByUid = liveMediaStatesByUid,
                            hostCameraEnabled = actualHostCameraEnabled,
                            hostMicEnabled = actualHostMicEnabled,
                            localCameraEnabled = cameraEnabled,
                            localMicEnabled = micEnabled,
                            hasCameraPermission = hasCameraPermission,
                            hasAudioPermission = hasAudioPermission,
                            useFrontCamera = useFrontCamera,
                            filterId = filterId,
                            beautyAdjust = beautyAdjust,
                            fillLightMode = fillLightMode,
                            hostLevel = hostMember?.userLevel ?: account.userLevel,
                            onInitLiveKitRenderer = onInitLiveKitRenderer,
                            onToggleSeatLock = onToggleSeatLock,
                            onJoinSeat = onGridJoinSeat,
                            onLeaveSeat = onLeaveSeat,
                            onTapOwnSeat = onGridTapOwnSeat,
                            onTapGuestForGift = onGridTapGuestForGift,
                            renderPhase = if (showColdLoadingCover) LiveRoomRenderPhase.SHELL_AND_MEDIA else renderPhase,
                            reconnectionGeneration = reconnectionGeneration,
                            onCameraFirstFrameRendered = handleCameraFirstFrame
                        )
                    }
                }
                }
            }

            // Floating Overlays (Wi-Fi Signal Status Card & LiveKit Error/Status Text) - never shifts the seat grid
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .stableStatusAndCutoutTopPadding()
                    .padding(top = 76.dp, start = 12.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(
                    visible = showSignalPopover,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LiveSignalStatusOverlayCard(
                        signalInfo = signalInfo,
                        liveKitStatus = liveKitStatus,
                        onDismiss = { showSignalPopover = false }
                    )
                }

                AnimatedVisibility(
                    visible = !liveKitMessage.isNullOrBlank() &&
                        liveKitStatus != LiveKitStatus.CONNECTED &&
                        !dismissedLiveKitMsg,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = Color(0xCC120A22),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dismissedLiveKitMsg = true }
                            .testTag("livekit_status_overlay")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = liveKitMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.92f)),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.size(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss stream notice",
                                tint = Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (!hideOnlineContent && !showLiveKitFailureOverlay) {
            // Anchored Chat Bubbles + Input Bar rising together directly above the keyboard
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(
                        if (isTypingActive) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0x99080414),
                                        Color(0xDE080414)
                                    )
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .stableImmersiveImePadding()
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .graphicsLayer { alpha = secondaryUiAlphaState.value },
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (isSecondaryUiReady) {
                            val pendingRoomMessages = remember(outgoingMessages, room.id) {
                                outgoingMessages.filter {
                                    it.channelType == MessageChannelType.LIVE_ROOM &&
                                        it.targetId == room.id &&
                                        (it.status == MessageDeliveryStatus.SENDING || it.status == MessageDeliveryStatus.FAILED)
                                }.takeLast(3)
                            }
                            Column(
                                modifier = Modifier.widthIn(max = 288.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LiveChatMessageList(
                                    room = room,
                                    messages = messages,
                                    viewers = viewers,
                                    members = members,
                                    topSupporters = topSupporters,
                                    chatScroll = chatScroll,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(chatMaxHeight)
                                )
                                pendingRoomMessages.forEach { rec ->
                                    val isFailed = rec.status == MessageDeliveryStatus.FAILED
                                    Surface(
                                        color = if (isFailed) Color(0xCC4A1020) else Color(0x99120A22),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            0.6.dp,
                                            if (isFailed) HirayaCrimson.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("live_outgoing_msg_${rec.clientMessageId}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = rec.text,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color.White.copy(alpha = if (isFailed) 0.96f else 0.78f)
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isFailed) {
                                                if (onRetryOutgoingRoomMessage != null) {
                                                    Text(
                                                        text = stringResource(R.string.message_failed_retry),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = Color(0xFFFCA5A5),
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 10.sp
                                                        ),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable { onRetryOutgoingRoomMessage(rec) }
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                            .testTag("live_retry_msg_${rec.clientMessageId}")
                                                    )
                                                }
                                                if (onDismissOutgoingMessage != null) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = stringResource(R.string.message_dismiss_action),
                                                        tint = Color.White.copy(alpha = 0.7f),
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clickable { onDismissOutgoingMessage(rec.clientMessageId) }
                                                            .testTag("live_dismiss_msg_${rec.clientMessageId}")
                                                    )
                                                }
                                            } else {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(11.dp),
                                                    strokeWidth = 1.6.dp,
                                                    color = Color.White.copy(alpha = 0.8f)
                                                )
                                                Text(
                                                    text = stringResource(R.string.message_sending_label),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = Color.White.copy(alpha = 0.7f),
                                                        fontSize = 10.sp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .widthIn(max = 288.dp)
                                    .height(chatMaxHeight)
                            )
                        }
                        // Empty right-side tap zone beside chat bubbles -> spawns consecutive animated hearts (viewers/guests only)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(chatMaxHeight)
                                .pointerInput(room.id, isHost, isTypingActive) {
                                    detectTapGestures { offset ->
                                        if (!isHost && !isTypingActive && size.width > 0 && size.height > 0) {
                                            val nx = 0.56f + (offset.x / size.width.toFloat()) * 0.28f
                                            val ny = 0.45f + (offset.y / size.height.toFloat()) * 0.36f
                                            spawnHeartAt(nx, ny)
                                        }
                                    }
                                }
                        )
                    }

                    if (!isComposerExpanded && isSecondaryUiReady) {
                        val isPartyStage = room.typeEnum == LiveRoomType.MULTI_GUEST || room.typeEnum == LiveRoomType.VOICE
                        LiveRightFloatingRail(
                            isHost = isHost,
                            heartBurstNonce = heartBurstNonce,
                            events = events,
                            showEventCard = !isPartyStage,
                            onTapHeart = { spawnHeartAt(0.86f, 0.72f) },
                            onTapEvent = { inspectedEvent = it }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .graphicsLayer { alpha = bottomToolbarAlphaState.value }
                ) {
                    LiveBottomInputToolbarSlot(
                        room = room,
                        isHost = isHost,
                        isRoomAdmin = isRoomAdmin,
                        isSeatedGuest = mySeat != null,
                        micEnabled = micEnabled,
                        cameraEnabled = cameraEnabled,
                        hasCameraPermission = hasCameraPermission,
                        isComposerExpanded = isComposerExpanded,
                        pendingRequestsCount = seatRequests.size,
                        canExecuteOnline = canExecuteOnline,
                        hasRetryHandler = onRetryOutgoingRoomMessage != null,
                        onExpandComposer = { isComposerExpanded = it },
                        onBlockedOfflineAction = onBlockedOfflineAction,
                        onSendChat = onSendChat,
                        onSendChatConfirmed = onSendChatConfirmed,
                        onToggleMic = toggleMicAction,
                        onToggleCamera = toggleCameraAction,
                        onFlipCamera = flipCameraAction,
                        onOpenStickers = {
                            if (canExecuteOnline) showStickersSheet = true
                            else onBlockedOfflineAction?.invoke(null)
                        },
                        onOpenMenu = { showMenuSheet = true },
                        onOpenSeatsOrRequests = { showRequestsSheet = true },
                        onJoinSeatRequest = {
                            if (canExecuteOnline) openJoinModePromptOrRequest(null)
                            else onBlockedOfflineAction?.invoke(null)
                        },
                        onOpenGift = {
                            giftTargetUid = if (isHost) {
                                seats.firstOrNull { it.uid != account.uid }?.uid ?: room.hostUid
                            } else {
                                room.hostUid
                            }
                            showGiftSheet = true
                        }
                    )
                }
            }
            }

            // Full-Stage Consecutive Floating Hearts Layer (Priority 4 — secondary UI)
            if (!hideOnlineContent && !showLiveKitFailureOverlay && isSecondaryUiReady && floatingHearts.isNotEmpty()) {
                LiveFloatingHeartsOverlay(
                    hearts = floatingHearts,
                    onHeartFinished = { finishedId ->
                        floatingHearts.removeAll { it.id == finishedId }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Host Go LIVE 3 - 2 - 1 Broadcast Countdown Overlay (non-blocking; media publishes concurrently)
            AnimatedVisibility(
                visible = shouldRunBroadcastCountdown && goLiveCountdownStep in 1..3,
                enter = fadeIn(animationSpec = tween(140)),
                exit = fadeOut(animationSpec = tween(180)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                AnimatedContent(
                    targetState = goLiveCountdownStep.coerceIn(1, 3),
                    transitionSpec = {
                        (scaleIn(
                            initialScale = 1.24f,
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) + fadeIn(tween(150))) togetherWith (scaleOut(
                            targetScale = 0.84f,
                            animationSpec = tween(160, easing = FastOutSlowInEasing)
                        ) + fadeOut(tween(140)))
                    },
                    label = "host_go_live_countdown"
                ) { digit ->
                    Text(
                        text = digit.toString(),
                        fontSize = 86.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        style = MaterialTheme.typography.displayLarge.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.36f),
                                offset = Offset(0f, 4f),
                                blurRadius = 16f
                            )
                        ),
                        modifier = Modifier.testTag("live_go_live_countdown")
                    )
                }
            }

            // Open Mode Join Video Room / Join Voice Room / Reject Card (rendered ABOVE chat & toolbar)
            val resolvedJoinSeatIdx = promptTargetSeatIndex ?: firstOpenSeatIndex
            AnimatedVisibility(
                visible = !hideOnlineContent && !showLiveKitFailureOverlay && showAutoJoinPrompt && !isTypingActive && resolvedJoinSeatIdx != null && !room.isInvitationMode && mySeat == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                val isVoiceRoom = room.typeEnum.isVoiceOnly
                val topicName = room.title.ifBlank { room.hostName }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* absorb background taps while prompt is active */ }
                        .stableNavigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .testTag("live_open_join_prompt"),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(24.dp),
                            shadowElevation = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {}
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = {
                                        showAutoJoinPrompt = false
                                        dismissedAutoJoinPrompt = true
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 8.dp)
                                        .testTag("live_reject_join_seat_button")
                                ) {
                                    Text(
                                        text = "Reject",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF64748B)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 46.dp, bottom = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = room.hostName,
                                        fontSize = 17.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = buildAnnotatedString {
                                            append("Join the ")
                                            withStyle(SpanStyle(color = Color(0xFF06B6D4), fontWeight = FontWeight.Medium)) {
                                                append(topicName)
                                            }
                                            append(" topic")
                                        },
                                        fontSize = 14.5.sp,
                                        color = Color(0xFF334155),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(20.dp))

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (!isVoiceRoom) {
                                            Button(
                                                onClick = {
                                                    showAutoJoinPrompt = false
                                                    resolvedJoinSeatIdx?.let { joinSeatWithMode(it, true) }
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = HirayaLiveCtaCyan,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("live_accept_join_seat_button")
                                            ) {
                                                Text(
                                                    text = "Join Video Room",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                showAutoJoinPrompt = false
                                                resolvedJoinSeatIdx?.let { joinSeatWithMode(it, false) }
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            border = if (isVoiceRoom) null else BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (isVoiceRoom) HirayaLiveCtaCyan else Color.White,
                                                contentColor = if (isVoiceRoom) Color.White else Color(0xFF0F172A)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("live_accept_join_voice_button")
                                        ) {
                                            Text(
                                                text = "Join Voice Room",
                                                fontSize = 16.sp,
                                                fontWeight = if (isVoiceRoom) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Protruding Host Circular Avatar overlapping top edge of white card
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.5.dp, Color.White, CircleShape)
                                .padding(2.dp)
                                .border(1.5.dp, HirayaLiveCtaCyan, CircleShape)
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = 64.dp,
                                showRing = false
                            )
                        }
                    }
                }
            }
        }
    }

    // MODALS & SHEETS
    if (showGiftSheet) {
        val giftRecipients = remember(room.hostUid, room.hostName, seats, account.uid) {
            buildList {
                if (room.hostUid != account.uid) {
                    add(room.hostUid to "${room.hostName.substringBefore(" ")} (Host)")
                }
                seats.filter { it.uid != account.uid }.forEach { s ->
                    add(s.uid to "${s.displayName.substringBefore(" ")} (#${s.seatIndex + 1})")
                }
            }
        }
        val activeTargetUid = giftRecipients.firstOrNull { it.first == giftTargetUid }?.first
            ?: giftRecipients.firstOrNull()?.first
            ?: room.hostUid
        val activeTargetName = giftRecipients.firstOrNull { it.first == activeTargetUid }?.second ?: room.hostName

        GiftPickerSheet(
            recipientName = activeTargetName,
            walletBalance = walletBalance,
            onDismiss = { showGiftSheet = false },
            onSendGift = { gift, qty ->
                showGiftSheet = false
                onSendGift(activeTargetUid, gift, qty, room.id, room.pkBattleId)
            },
            onOpenRecharge = {
                showGiftSheet = false
                onMinimize()
                onOpenRecharge()
            },
            recipients = giftRecipients,
            initialRecipientUid = activeTargetUid,
            onSelectRecipient = { giftTargetUid = it },
            freeHeatGifts = userInventory.filter { it.itemType == RoomTaskRewardTypes.FREE_HEAT_GIFT },
            onSendFreeHeatGift = { item ->
                showGiftSheet = false
                onSendFreeHeatGift(room, item)
            },
            onBlockedGiftAction = { msg ->
                onBlockedOfflineAction?.invoke(msg)
            }
        )
    }

    activeRankingTab?.let { tab ->
        LiveRankingBottomSheet(
            initialTab = tab,
            currentRoom = room,
            account = account,
            liveRooms = otherLiveRooms,
            members = members,
            giftTransactions = giftTransactions,
            viewers = viewers,
            roomTelemetry = roomTelemetryByRoom,
            rulesConfig = rankingRulesConfig,
            serverEntries = serverRankingEntries,
            rankingSnapshots = rankingSnapshots,
            syncState = rankingSyncState,
            onRefreshRankings = onRefreshGlobalRankings,
            onInspectMember = onInspectMember,
            onDismiss = { activeRankingTab = null },
            onNavigateToRoom = onNavigateToRoom,
            onOpenGift = { showGiftSheet = true }
        )
    }

    if (showMenuSheet) {
        ThreeLineMenuBottomSheet(
            room = room,
            isHost = isHost,
            isRoomAdmin = isRoomAdmin,
            isSeatedGuest = mySeat != null,
            canManageYouTube = canManageYouTube,
            micEnabled = micEnabled,
            cameraEnabled = cameraEnabled,
            pendingRequestsCount = seatRequests.size,
            hasActiveBeautyOrEffect = filterId != "none" || beautyAdjust.hasAnyAdjustment || fillLightMode != "off" || effectId != "none",
            onDismiss = { showMenuSheet = false },
            onToggleMic = toggleMicAction,
            onToggleCamera = toggleCameraAction,
            onFlipCamera = flipCameraAction,
            onOpenSeats = { showRequestsSheet = true },
            onOpenCustomize = { showCustomizeSheet = true },
            onOpenStickers = { showStickersSheet = true },
            onOpenYouTube = { showYouTubeSheet = true },
            onOpenTasks = {
                tasksSheetInitialTab = 1
                showTasksSheet = true
            },
            onOpenRankings = { activeRankingTab = LiveRankTab.ROOM },
            onOpenViewers = { showViewersSheet = true },
            onMinimize = onMinimize
        )
    }

    if (showStickersSheet) {
        LiveStickersBottomSheet(
            onDismiss = { showStickersSheet = false },
            onPickSeatEmoji = onSendSeatEmoji
        )
    }

    if (showCustomizeSheet) {
        RoomStageCustomizeSheet(
            isHost = isHost,
            room = room,
            isVoiceOnly = room.typeEnum.isVoiceOnly,
            filterId = filterId,
            beautyAdjust = beautyAdjust,
            fillLightMode = fillLightMode,
            effectId = effectId,
            onSelectFilter = { filterId = it },
            onUpdateBeautyAdjust = { beautyAdjust = it },
            onSelectFillLight = { fillLightMode = it },
            onSelectEffect = { effectId = it },
            onUpdateRoomSetup = onUpdateRoomSetup,
            onDismiss = { showCustomizeSheet = false }
        )
    }

    if (showViewersSheet) {
        LiveViewersSheet(viewers = viewers, onDismiss = { showViewersSheet = false })
    }

    if (showRequestsSheet) {
        LiveSeatRequestsSheet(
            room = room,
            isHost = isHost,
            canManageSeats = canManageSeats,
            seats = seats,
            seatRequests = seatRequests,
            onToggleSeatLock = onToggleSeatLock,
            onUpdateSeatCount = onUpdateSeatCount,
            onUpdateSeatJoinMode = onUpdateSeatJoinMode,
            onApproveSeatRequest = onApproveSeatRequest,
            onDeclineSeatRequest = onDeclineSeatRequest,
            onDismiss = { showRequestsSheet = false }
        )
    }

    if (showTasksSheet) {
        LiveDailyTasksSheet(
            room = room,
            dailyTask = dailyTask,
            initialTab = tasksSheetInitialTab,
            seatsCount = seats.size,
            giftTransactions = giftTransactions,
            otherLiveRooms = otherLiveRooms,
            isHost = isHost,
            isSeatedGuest = mySeat != null,
            account = account,
            taskConfig = taskConfig,
            taskCycle = taskCycle,
            historicalCycles = historicalCycles,
            contributors = taskContributors,
            userClaims = userTaskClaims,
            rewardHistory = rewardHistory,
            onOpenGift = {
                showTasksSheet = false
                giftTargetUid = if (isHost) {
                    seats.firstOrNull { it.uid != account.uid }?.uid ?: room.hostUid
                } else {
                    room.hostUid
                }
                showGiftSheet = true
            },
            onJoinSeat = {
                showTasksSheet = false
                openJoinModePromptOrRequest(null)
            },
            onNavigateToRoom = { targetRoom ->
                showTasksSheet = false
                onNavigateToRoom(targetRoom)
            },
            onClaimContributorMilestone = onClaimContributorMilestone,
            onClaimOwnerBonus = onClaimOwnerBonus,
            onClaimRegularTask = onClaimRegularTask,
            onLoadMoreContributors = onLoadMoreContributors,
            onDismiss = { showTasksSheet = false }
        )
    }

    if (showYouTubeSheet) {
        LiveYouTubeSearchSheet(
            room = room,
            youtubeQuery = youtubeQuery,
            youtubeResults = youtubeResults,
            isSearchingYoutube = isSearchingYoutube,
            youtubeError = youtubeError,
            onQueryChange = { youtubeQuery = it },
            onSearch = onSearchYouTube,
            onStartYouTube = { item -> onStartYouTube(room.id, item) },
            onStopYouTube = { onStopYouTube(room.id) },
            onDismiss = { showYouTubeSheet = false }
        )
    }

    inspectedEvent?.let { ev ->
        LiveEventInfoSheet(event = ev, onDismiss = { inspectedEvent = null })
    }

    if (showOwnSeatControlSheet && mySeat != null) {
        GuestSeatSelfControlSheet(
            room = room,
            seat = mySeat,
            micEnabled = micEnabled,
            cameraEnabled = cameraEnabled,
            hasCameraPermission = hasCameraPermission,
            onDismiss = { showOwnSeatControlSheet = false },
            onToggleMic = toggleMicAction,
            onToggleCamera = toggleCameraAction,
            onFlipCamera = flipCameraAction,
            onLeaveSeat = {
                showOwnSeatControlSheet = false
                onLeaveSeat(room.id, mySeat.seatIndex)
            }
        )
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            properties = immersiveDialogProperties(),
            containerColor = Color.White,
            titleContentColor = Color(0xFF0F172A),
            textContentColor = Color(0xFF475569),
            title = {
                SyncImmersiveDialogWindow()
                Text(
                    text = if (isHost) "End Live Stream?" else "Leave Live Room?",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = when {
                        isHost -> "Are you sure you want to end your live stream now? All viewers and guests on stage will be disconnected."
                        mySeat != null -> "Are you sure you want to leave your seat and exit ${room.hostName.ifBlank { "this" }}'s live room?"
                        else -> "Are you sure you want to exit ${room.hostName.ifBlank { "this" }}'s live room?"
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        if (isHost) onEndRoom(room.id) else onLeave()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HirayaCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_exit_live_button")
                ) {
                    Text(
                        text = if (isHost) "End Live" else "Leave",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showExitConfirmDialog = false },
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.testTag("cancel_exit_live_button")
                ) {
                    Text(
                        text = if (isHost) "Stay Live" else "Stay",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun AdjacentLiveRoomPreviewCard(
    room: LiveRoom,
    directionLabel: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(Color.Black)) {
        val stageBgKey = HirayaDrawables.resolveStageBackgroundKey(room)
        HirayaImage(
            urlOrKey = stageBgKey,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x6E080414), Color(0x38080414), Color(0xBD060310))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .stableStatusAndCutoutTopPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = Color(0x9E0E0720),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HirayaImage(
                        urlOrKey = room.hostAvatar.ifBlank { room.coverUrl },
                        contentDescription = room.hostName,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.widthIn(max = 175.dp)) {
                        Text(
                            text = room.hostName.ifBlank { "Host" },
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = room.title.ifBlank { room.typeEnum.label },
                            color = HirayaTextSecondary,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                color = Color(0xBD180B33),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.72f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = HirayaLiveCtaCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$directionLabel · ${room.peakViewers.coerceAtLeast(1)}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveFloatingHeartsOverlay(
    hearts: List<FloatingHeartBurst>,
    onHeartFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (hearts.isEmpty()) return
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val riseDistancePx = with(density) { 210.dp.toPx() }

        hearts.forEach { burst ->
            androidx.compose.runtime.key(burst.id) {
                val progress = remember { Animatable(0f) }
                LaunchedEffect(burst.id) {
                    if (burst.delayMs > 0) {
                        delay(burst.delayMs.toLong())
                    }
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1550, easing = LinearEasing)
                    )
                    onHeartFinished(burst.id)
                }
                val t = progress.value
                if (t > 0f) {
                    val startX = widthPx * burst.startXFraction
                    val startY = heightPx * burst.startYFraction
                    val swayPx = with(density) {
                        (sin(t * 6.2831855f * 1.35f) * burst.swayAmplitudeDp * burst.swayDirection).dp.toPx()
                    }
                    val inwardPx = with(density) { burst.inwardDriftDp.dp.toPx() }
                    val riseCurve = FastOutSlowInEasing.transform(t)
                    val curX = startX + swayPx + (inwardPx * riseCurve)
                    val curY = startY - (riseDistancePx * riseCurve)
                    val popScale = when {
                        t < 0.16f -> 0.45f + (t / 0.16f) * 0.72f
                        t < 0.34f -> 1.17f - ((t - 0.16f) / 0.18f) * 0.19f
                        else -> 0.98f - ((t - 0.34f) * 0.16f)
                    }.coerceIn(0.4f, 1.25f)
                    val alphaVal = when {
                        t < 0.12f -> t / 0.12f
                        t > 0.62f -> 1f - ((t - 0.62f) / 0.38f)
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val tiltDeg = sin(t * 6.2831855f) * 14f * burst.swayDirection

                    val halfPx = with(density) { (burst.sizeDp / 2f).dp.toPx() }
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = burst.tint,
                        modifier = Modifier
                            .size(burst.sizeDp.dp)
                            .graphicsLayer {
                                translationX = curX - halfPx
                                translationY = curY - halfPx
                                scaleX = popScale
                                scaleY = popScale
                                rotationZ = tiltDeg
                                alpha = alphaVal
                            }
                    )
                }
            }
        }
    }
}

private class AttachedTrackHolder(
    var track: VideoTrack? = null,
    var mirror: Boolean? = null,
    var scalingType: RendererCommon.ScalingType? = null,
    var frameWidth: Int = 0,
    var frameHeight: Int = 0,
    var frameRotation: Int = 0,
    var fpsSink: VideoSink? = null,
    var fpsSinkTrack: VideoTrack? = null,
    var reportedGeneration: Long = -1L,
    var lastReconnectGen: Long = 0L
)

@Composable
internal fun LiveKitVideoRendererView(
    track: VideoTrack,
    mirror: Boolean = false,
    filterId: String = "none",
    beautyAdjust: BeautyAdjustState = BeautyAdjustState(),
    fillLightMode: String = "off",
    participantUid: String = "",
    isLocalParticipant: Boolean = false,
    reconnectionGeneration: Long = 0L,
    onInitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onFirstFrameRendered: ((String) -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var rendererRef by remember { mutableStateOf<TextureViewRenderer?>(null) }
    var rendererInitialized by remember { mutableStateOf(false) }
    // Keep rendered state across track swaps on the same participant renderer to prevent black/spinner flicker
    var firstFrameRendered by remember { mutableStateOf(false) }
    val cachedBridgeFrame = remember(participantUid, isLocalParticipant) {
        CameraFrameSnapshotCache.getForParticipant(
            uid = participantUid,
            fallbackToLocal = isLocalParticipant
        )
    }
    val attachedHolder = remember { AttachedTrackHolder() }
    val fpsTracker = remember { VideoFpsSampleTracker() }
    val latestParticipantUid = androidx.compose.runtime.rememberUpdatedState(participantUid)
    val latestIsLocal = androidx.compose.runtime.rememberUpdatedState(isLocalParticipant)
    val latestOnFirstFrame = androidx.compose.runtime.rememberUpdatedState(onFirstFrameRendered)
    val latestReconnectGen = androidx.compose.runtime.rememberUpdatedState(reconnectionGeneration)
    val applyOptimalScaling = remember(attachedHolder) {
        { target: TextureViewRenderer ->
            val desired = CameraPipelineConfig.resolveRendererScalingType(
                viewWidth = target.width,
                viewHeight = target.height,
                frameWidth = attachedHolder.frameWidth,
                frameHeight = attachedHolder.frameHeight,
                frameRotation = attachedHolder.frameRotation
            )
            if (attachedHolder.scalingType != desired) {
                runCatching { target.setScalingType(desired) }
                attachedHolder.scalingType = desired
            }
        }
    }
    val effectiveMirror = CameraPipelineConfig.resolveLiveKitMirror(isLocalParticipant) && mirror
    val latestEffectiveMirror = androidx.compose.runtime.rememberUpdatedState(effectiveMirror)
    val notifyFirstFrame = androidx.compose.runtime.rememberUpdatedState {
        mainHandler.post {
            rendererRef?.let { r ->
                runCatching { r.setMirror(latestEffectiveMirror.value) }
                attachedHolder.mirror = latestEffectiveMirror.value
            }
            firstFrameRendered = true
            val gen = latestReconnectGen.value
            if (attachedHolder.reportedGeneration != gen) {
                attachedHolder.reportedGeneration = gen
                latestOnFirstFrame.value?.invoke(latestParticipantUid.value)
            }
        }
    }
    val rendererEvents = remember {
        object : RendererCommon.RendererEvents {
            override fun onFirstFrameRendered() {
                notifyFirstFrame.value.invoke()
            }

            override fun onFrameResolutionChanged(videoWidth: Int, videoHeight: Int, rotation: Int) {
                attachedHolder.frameWidth = videoWidth
                attachedHolder.frameHeight = videoHeight
                attachedHolder.frameRotation = rotation
                mainHandler.post {
                    rendererRef?.let { r ->
                        // Re-assert non-mirrored transform after lens switchCamera() resolution changes
                        runCatching { r.setMirror(latestEffectiveMirror.value) }
                        attachedHolder.mirror = latestEffectiveMirror.value
                        applyOptimalScaling(r)
                    }
                }
            }
        }
    }
    val beautyRenderEffect = rememberBeautyComposeRenderEffect(filterId = filterId, beautyAdjust = beautyAdjust)

    LaunchedEffect(track, rendererInitialized, reconnectionGeneration) {
        if (rendererInitialized && !firstFrameRendered) {
            delay(180L)
            if (attachedHolder.track === track) {
                firstFrameRendered = true
                if (attachedHolder.reportedGeneration != reconnectionGeneration) {
                    attachedHolder.reportedGeneration = reconnectionGeneration
                    latestOnFirstFrame.value?.invoke(latestParticipantUid.value)
                }
            }
        }
    }

    DisposableEffect(track, rendererRef, rendererInitialized, reconnectionGeneration) {
        val renderer = rendererRef
        var attachedTrack: VideoTrack? = null
        if (renderer != null && rendererInitialized) {
            val reconnected = attachedHolder.lastReconnectGen != reconnectionGeneration
            attachedHolder.lastReconnectGen = reconnectionGeneration
            attachedHolder.track?.let { prev ->
                if (prev !== track || reconnected) {
                    runCatching { prev.removeRenderer(renderer) }
                    attachedHolder.track = null
                }
            }
            attachedHolder.fpsSink?.let { prevSink ->
                val prevSinkTrack = attachedHolder.fpsSinkTrack
                if (prevSinkTrack !== track || reconnected) {
                    runCatching { prevSinkTrack?.removeRenderer(prevSink) }
                    attachedHolder.fpsSink = null
                    attachedHolder.fpsSinkTrack = null
                }
            }
            runCatching { renderer.setMirror(effectiveMirror) }
            attachedHolder.mirror = effectiveMirror
            runCatching { renderer.setEnableHardwareScaler(true) }
            applyOptimalScaling(renderer)
            if (attachedHolder.track !== track) {
                runCatching {
                    track.addRenderer(renderer)
                    attachedTrack = track
                    attachedHolder.track = track
                }
            } else {
                attachedTrack = track
            }
            if (attachedHolder.fpsSink == null) {
                fpsTracker.reset()
                val sink = VideoSink {
                    val sample = fpsTracker.onFrame()
                    if (sample != null) {
                        val uidKey = latestParticipantUid.value.ifBlank {
                            if (latestIsLocal.value) CameraFrameSnapshotCache.LOCAL_KEY else ""
                        }
                        if (uidKey.isNotBlank()) {
                            CameraPipelineConfig.recordRenderedFps(uidKey, sample)
                        }
                    }
                }
                runCatching {
                    track.addRenderer(sink)
                    attachedHolder.fpsSink = sink
                    attachedHolder.fpsSinkTrack = track
                }
            }
            if (renderer.isAttachedToWindow) {
                renderer.post {
                    if (renderer.isAttachedToWindow && attachedHolder.track === track) {
                        applyOptimalScaling(renderer)
                        runCatching { renderer.requestLayout() }
                    }
                }
            }
        }
        onDispose {
            if (renderer != null && firstFrameRendered) {
                val uidKey = latestParticipantUid.value.ifBlank {
                    if (latestIsLocal.value) CameraFrameSnapshotCache.LOCAL_KEY else ""
                }
                if (uidKey.isNotBlank()) {
                    runCatching {
                        CameraFrameSnapshotCache.putBitmap(
                            key = uidKey,
                            source = renderer.bitmap,
                            flipHorizontal = CameraPipelineConfig.shouldFlipLiveKitSnapshot(),
                            alsoStoreAsLocal = latestIsLocal.value
                        )
                    }
                }
            }
            attachedHolder.fpsSink?.let { sink ->
                runCatching { (attachedHolder.fpsSinkTrack ?: attachedTrack)?.removeRenderer(sink) }
                attachedHolder.fpsSink = null
                attachedHolder.fpsSinkTrack = null
            }
            val activeAttached = attachedTrack ?: attachedHolder.track
            if (renderer != null && activeAttached != null) {
                runCatching { activeAttached.removeRenderer(renderer) }
                if (attachedHolder.track === activeAttached) {
                    attachedHolder.track = null
                }
            }
        }
    }

    val androidViewModifier = if (beautyRenderEffect != null) {
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .graphicsLayer {
                renderEffect = beautyRenderEffect
            }
    } else {
        Modifier
            .fillMaxSize()
            .clipToBounds()
    }

    Box(modifier = modifier.clipToBounds()) {
        AndroidView(
            factory = { ctx ->
                val renderer = TextureViewRenderer(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    rendererInitialized = onInitRenderer(this, rendererEvents)
                    runCatching { setMirror(effectiveMirror) }
                    attachedHolder.mirror = effectiveMirror
                    runCatching { setEnableHardwareScaler(true) }
                    applyOptimalScaling(this)
                    addOnLayoutChangeListener { v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                        if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
                            (v as? TextureViewRenderer)?.let { applyOptimalScaling(it) }
                        }
                    }
                    addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                        override fun onViewAttachedToWindow(v: View) {
                            v.post {
                                (v as? TextureViewRenderer)?.let { r ->
                                    runCatching { r.setMirror(latestEffectiveMirror.value) }
                                    attachedHolder.mirror = latestEffectiveMirror.value
                                    applyOptimalScaling(r)
                                }
                                runCatching { v.requestLayout() }
                            }
                        }

                        override fun onViewDetachedFromWindow(v: View) = Unit
                    })
                    rendererRef = this
                }
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    clipChildren = true
                    clipToPadding = true
                    clipToOutline = true
                    addView(renderer)
                }
            },
            update = { container ->
                val renderer = (container as? FrameLayout)?.getChildAt(0) as? TextureViewRenderer
                if (renderer != null) {
                    if (attachedHolder.mirror != effectiveMirror) {
                        runCatching { renderer.setMirror(effectiveMirror) }
                        attachedHolder.mirror = effectiveMirror
                    }
                    applyOptimalScaling(renderer)
                }
            },
            onRelease = { container ->
                val uidKey = latestParticipantUid.value.ifBlank {
                    if (latestIsLocal.value) CameraFrameSnapshotCache.LOCAL_KEY else ""
                }
                val renderer = (container as? FrameLayout)?.getChildAt(0) as? TextureViewRenderer
                if (renderer != null) {
                    if (firstFrameRendered && uidKey.isNotBlank()) {
                        runCatching {
                            CameraFrameSnapshotCache.putBitmap(
                                key = uidKey,
                                source = renderer.bitmap,
                                flipHorizontal = false,
                                alsoStoreAsLocal = latestIsLocal.value
                            )
                        }
                    }
                    attachedHolder.fpsSink?.let { sink ->
                        runCatching { attachedHolder.fpsSinkTrack?.removeRenderer(sink) }
                    }
                    attachedHolder.track?.let { activeAttached ->
                        runCatching { activeAttached.removeRenderer(renderer) }
                    }
                    runCatching { renderer.release() }
                }
                if (uidKey.isNotBlank()) {
                    CameraPipelineConfig.clearRenderedFps(uidKey)
                }
                mainHandler.removeCallbacksAndMessages(null)
                attachedHolder.fpsSink = null
                attachedHolder.fpsSinkTrack = null
                attachedHolder.track = null
                attachedHolder.mirror = null
                attachedHolder.scalingType = null
                attachedHolder.reportedGeneration = -1L
                attachedHolder.lastReconnectGen = 0L
                rendererRef = null
                rendererInitialized = false
                firstFrameRendered = false
            },
            modifier = androidViewModifier
        )
        if (filterId != "none" || beautyAdjust.hasAnyAdjustment || fillLightMode != "off") {
            LiveBeautyFilterVisualLayer(
                filterId = filterId,
                beautyAdjust = beautyAdjust,
                fillLightMode = fillLightMode,
                modifier = Modifier.fillMaxSize()
            )
        }
        AnimatedVisibility(
            visible = !firstFrameRendered && (cachedBridgeFrame != null || placeholder != null),
            enter = EnterTransition.None,
            exit = fadeOut(tween(110)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (cachedBridgeFrame != null) {
                CachedCameraFrameLayer(
                    frame = cachedBridgeFrame,
                    filterId = filterId,
                    beautyAdjust = beautyAdjust,
                    fillLightMode = fillLightMode,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                placeholder?.invoke()
            }
        }
    }
}

private class HirayaYouTubeBridge(
    private val onReady: () -> Unit,
    private val onProgress: (posSec: Float, durationSec: Float, playerState: Int, playing: Boolean, muted: Boolean, volume: Int) -> Unit,
    private val onError: (errorCode: Int) -> Unit
) {
    @JavascriptInterface
    fun onPlayerReady() {
        onReady()
    }

    @JavascriptInterface
    fun postState(posSec: Float, durationSec: Float, playerState: Int, playing: Boolean, muted: Boolean, volume: Int) {
        onProgress(posSec, durationSec, playerState, playing, muted, volume)
    }

    @JavascriptInterface
    fun onPlayerError(errorCode: Int) {
        onError(errorCode)
    }
}

private fun formatYouTubeTime(totalSeconds: Float): String {
    val safeSec = totalSeconds.toInt().coerceAtLeast(0)
    val mins = safeSec / 60
    val secs = safeSec % 60
    return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
}

internal object HirayaYouTubeEmbedProxy {
    @Volatile
    private var sharedClient: OkHttpClient? = null

    private fun getClient(appContext: Context): OkHttpClient {
        sharedClient?.let { return it }
        return synchronized(this) {
            sharedClient ?: AppContainer.getOrCreate(appContext)
                .newSharedHttpClientBuilder()
                .connectTimeout(3_500L, TimeUnit.MILLISECONDS)
                .readTimeout(4_500L, TimeUnit.MILLISECONDS)
                .followRedirects(true)
                .build()
                .also { sharedClient = it }
        }
    }

    internal const val HIDE_YOUTUBE_CHROME_CSS = """
        .ytp-chrome-top,
        .ytp-chrome-top-buttons,
        .ytp-title,
        .ytp-title-text,
        .ytp-title-link,
        .ytp-title-channel,
        .ytp-title-channel-logo,
        .ytp-title-expanded-overlay,
        .ytp-watch-later-button,
        .ytp-share-button,
        .ytp-copylink-button,
        .ytp-overflow-button,
        .ytp-show-cards-title,
        .ytp-cards-button,
        .ytp-cards-teaser,
        .ytp-watermark,
        a.ytp-watermark,
        .ytp-watermark-small,
        .ytp-watermark-button,
        .ytp-youtube-button,
        .ytp-impression-link,
        a.ytp-impression-link,
        a[href*="youtube.com/watch"],
        a[href*="youtu.be"],
        button[aria-label*="Copy" i],
        button[aria-label*="Share" i],
        a[aria-label*="YouTube" i],
        button[aria-label*="YouTube" i],
        .ytp-paid-content-overlay,
        .ytp-chrome-bottom,
        .ytp-chrome-controls,
        .ytm-chrome-top,
        .ytm-chrome-controls,
        .player-controls-top,
        .player-controls-bottom,
        .ytm-autonav-bar,
        .ytm-endscreen-overlay,
        .ytp-gradient-top,
        .ytp-gradient-bottom,
        .ytp-progress-bar-container,
        .ytp-large-play-button,
        .ytp-cued-thumbnail-overlay,
        .ytp-cued-thumbnail-overlay-image,
        .ytp-pause-overlay,
        .ytp-pause-overlay-container,
        .ytp-scroll-min,
        .ytp-suggestions,
        .ytp-videowall-still,
        .ytp-endscreen-content,
        .html5-endscreen,
        .ytp-ce-element,
        .ytp-upnext,
        .ytp-bezel,
        .ytp-bezel-text-wrapper,
        .ytp-doubletap-ui-legacy,
        .ytp-tooltip,
        .ytp-contextmenu,
        .ytp-popup,
        .ytp-caption-window-container,
        .ytp-caption-window-bottom,
        .ytp-caption-window-top,
        .caption-window,
        .captions-text,
        .ytp-caption-segment,
        .ytp-subtitles-button,
        .iv-branding,
        .annotation,
        .ytp-spinner {
            display: none !important;
            opacity: 0 !important;
            visibility: hidden !important;
            width: 0 !important;
            height: 0 !important;
            max-width: 0 !important;
            max-height: 0 !important;
            overflow: hidden !important;
            pointer-events: none !important;
        }
        video::cue {
            opacity: 0 !important;
            color: transparent !important;
            background: transparent !important;
        }
        html, body {
            margin: 0 !important;
            padding: 0 !important;
            width: 100% !important;
            height: 100% !important;
            background: #000 !important;
            overflow: hidden !important;
        }
        #player,
        #movie_player,
        .html5-video-player,
        .html5-video-container {
            display: block !important;
            opacity: 1 !important;
            visibility: visible !important;
            width: 100% !important;
            height: 100% !important;
            max-width: none !important;
            max-height: none !important;
            background: #000 !important;
        }
        .html5-video-container {
            position: relative !important;
            z-index: 1 !important;
        }
        video,
        video.html5-main-video {
            display: block !important;
            opacity: 1 !important;
            visibility: visible !important;
            position: absolute !important;
            top: 0 !important;
            left: 0 !important;
            width: 100% !important;
            height: 100% !important;
            max-width: none !important;
            max-height: none !important;
            object-fit: contain !important;
        }
    """

    internal data class HtmlInjectionResult(
        val html: String,
        val chosenNonce: String?,
        val styleHasUnsafeInline: Boolean
    )

    internal fun injectCleanCssIntoHtml(html: String, cspHeader: String): HtmlInjectionResult {
        val styleNonceFromCsp = Regex("style-src[^;]*'nonce-([A-Za-z0-9+/=_-]+)'")
            .find(cspHeader)?.groupValues?.getOrNull(1)
        val styleNonceFromHtml = Regex(
            "<style[^>]*\\bnonce=[\"']([A-Za-z0-9+/=_-]+)[\"']",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)
        val scriptNonceFromHtml = Regex(
            "<script[^>]*\\bnonce=[\"']([A-Za-z0-9+/=_-]+)[\"']",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)
        val styleHasUnsafeInline = Regex("style-src[^;]*'unsafe-inline'")
            .containsMatchIn(cspHeader)
        val chosenNonce = styleNonceFromCsp
            ?: styleNonceFromHtml
            ?: if (!styleHasUnsafeInline) scriptNonceFromHtml else null
        val nonceAttr = if (!chosenNonce.isNullOrBlank()) """ nonce="$chosenNonce"""" else ""
        val styleTag = """<style id="hiraya-clean-yt-css"$nonceAttr>$HIDE_YOUTUBE_CHROME_CSS</style>"""

        val headEnd = html.indexOf("</head>", ignoreCase = true)
        val modifiedHtml = if (headEnd >= 0) {
            html.substring(0, headEnd) + styleTag + html.substring(headEnd)
        } else {
            styleTag + html
        }
        return HtmlInjectionResult(
            html = modifiedHtml,
            chosenNonce = chosenNonce,
            styleHasUnsafeInline = styleHasUnsafeInline
        )
    }

    fun maybeInterceptEmbedHtml(
        appContext: Context,
        request: WebResourceRequest?,
        fallbackReferer: String,
        fallbackUserAgent: String? = null
    ): WebResourceResponse? {
        if (request == null || !request.method.equals("GET", ignoreCase = true)) return null
        val uri = request.url ?: return null
        val host = uri.host.orEmpty().lowercase(Locale.ROOT)
        val path = uri.path.orEmpty()
        val isEmbedHost = host == "www.youtube-nocookie.com" ||
            host == "www.youtube.com" ||
            host == "youtube.com"
        if (!isEmbedHost || !path.startsWith("/embed/")) return null

        val url = uri.toString()
        val cleanOrigin = fallbackReferer.trimEnd('/')
        return runCatching {
            val reqBuilder = Request.Builder().url(url).get()
            var hasReferer = false
            var hasOrigin = false
            var hasUserAgent = false
            request.requestHeaders?.forEach { (key, value) ->
                val lower = key.lowercase(Locale.ROOT)
                if (lower != "accept-encoding" &&
                    lower != "host" &&
                    lower != "content-length" &&
                    lower != "connection"
                ) {
                    if (lower == "referer") hasReferer = true
                    if (lower == "origin") hasOrigin = true
                    if (lower == "user-agent") hasUserAgent = true
                    reqBuilder.header(key, value)
                }
            }
            if (!hasReferer && fallbackReferer.isNotBlank()) {
                reqBuilder.header("Referer", fallbackReferer)
            }
            if (!hasOrigin && cleanOrigin.isNotBlank()) {
                reqBuilder.header("Origin", cleanOrigin)
            }
            if (!hasUserAgent && !fallbackUserAgent.isNullOrBlank()) {
                reqBuilder.header("User-Agent", fallbackUserAgent)
            }
            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            if (!cookie.isNullOrBlank()) {
                reqBuilder.header("Cookie", cookie)
            }

            getClient(appContext).newCall(reqBuilder.build()).execute().use { resp ->
                val contentType = resp.header("Content-Type").orEmpty()
                if (!resp.isSuccessful || !contentType.contains("text/html", ignoreCase = true)) {
                    return@runCatching null
                }
                val html = resp.body?.string().orEmpty()
                if (html.isBlank()) return@runCatching null

                val cspHeader = resp.headers("Content-Security-Policy").joinToString("; ")
                val injection = injectCleanCssIntoHtml(html, cspHeader)
                val modifiedHtml = injection.html
                val chosenNonce = injection.chosenNonce
                val styleHasUnsafeInline = injection.styleHasUnsafeInline

                val responseHeaders = linkedMapOf<String, String>()
                val cm = runCatching { CookieManager.getInstance() }.getOrNull()
                for (i in 0 until resp.headers.size) {
                    val name = resp.headers.name(i)
                    val value = resp.headers.value(i)
                    val lower = name.lowercase(Locale.ROOT)
                    when (lower) {
                        "set-cookie" -> runCatching { cm?.setCookie(url, value) }
                        "content-encoding",
                        "content-length",
                        "transfer-encoding",
                        "x-frame-options",
                        "connection" -> Unit
                        "content-security-policy" -> {
                            val patchedCsp = if (chosenNonce.isNullOrBlank() && !styleHasUnsafeInline) {
                                if (value.contains("style-src", ignoreCase = true)) {
                                    value.replace(
                                        Regex("style-src\\b", RegexOption.IGNORE_CASE),
                                        "style-src 'unsafe-inline'"
                                    )
                                } else {
                                    "$value; style-src 'self' 'unsafe-inline' https: data:"
                                }
                            } else {
                                value
                            }
                            responseHeaders[name] = responseHeaders[name]?.let { "$it, $patchedCsp" } ?: patchedCsp
                        }
                        else -> responseHeaders[name] = value
                    }
                }

                WebResourceResponse(
                    "text/html",
                    "utf-8",
                    resp.code,
                    resp.message.ifBlank { "OK" },
                    responseHeaders,
                    ByteArrayInputStream(modifiedHtml.toByteArray(Charsets.UTF_8))
                )
            }
        }.getOrNull()
    }
}

internal fun buildYouTubeEmbedHtml(
    videoId: String,
    startSec: Int,
    shouldPlay: Boolean,
    appOrigin: String,
    embedHost: String = "https://www.youtube-nocookie.com"
): String {
    val autoplayFlag = if (shouldPlay) 1 else 0
    val cleanEmbedHost = embedHost.trimEnd('/')
    return """
        <!DOCTYPE html>
        <html>
          <head>
            <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
            <link rel="dns-prefetch" href="https://www.youtube-nocookie.com"/>
            <link rel="preconnect" href="https://www.youtube-nocookie.com" crossorigin/>
            <link rel="dns-prefetch" href="https://www.youtube.com"/>
            <link rel="preconnect" href="https://www.youtube.com" crossorigin/>
            <link rel="dns-prefetch" href="https://s.ytimg.com"/>
            <link rel="preconnect" href="https://s.ytimg.com" crossorigin/>
            <link rel="dns-prefetch" href="https://i.ytimg.com"/>
            <link rel="preconnect" href="https://i.ytimg.com" crossorigin/>
            <link rel="dns-prefetch" href="https://googlevideo.com"/>
            <link rel="preconnect" href="https://googlevideo.com" crossorigin/>
            <style>
              html, body {
                margin: 0;
                padding: 0;
                width: 100%;
                height: 100%;
                background: #000;
                overflow: hidden;
              }
              #yt-player {
                position: fixed;
                top: 0;
                left: 0;
                right: 0;
                bottom: 0;
                width: 100%;
                height: 100%;
                border: 0;
                pointer-events: none;
              }
            </style>
          </head>
          <body>
            <iframe
              id="yt-player"
              src="$cleanEmbedHost/embed/$videoId?enablejsapi=1&autoplay=$autoplayFlag&start=$startSec&controls=0&modestbranding=1&rel=0&iv_load_policy=3&cc_load_policy=0&hl=en&fs=0&disablekb=1&playsinline=1&origin=$appOrigin&widget_referrer=$appOrigin"
              referrerpolicy="strict-origin-when-cross-origin"
              allow="autoplay; encrypted-media; picture-in-picture"
              frameborder="0">
            </iframe>
            <script>
              var ytPlayer = null;
              var playerInitialized = false;
              window.hirayaLoop = true;
              window.hirayaDesiredPlay = $shouldPlay;
              window.hirayaInitialStart = $startSec;
              var snapshotTimer = null;
              var fastPollActive = true;
              function pushSnapshot() {
                if (!ytPlayer || typeof ytPlayer.getCurrentTime !== 'function') return;
                try {
                  var pos = ytPlayer.getCurrentTime() || 0;
                  var dur = ytPlayer.getDuration() || 0;
                  var state = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                  var playing = (state === 1 || state === 3);
                  var muted = typeof ytPlayer.isMuted === 'function' ? ytPlayer.isMuted() : false;
                  var vol = typeof ytPlayer.getVolume === 'function' ? Math.round(ytPlayer.getVolume()) : 80;
                  if (state === 1 && fastPollActive) {
                    fastPollActive = false;
                    restartPoll(250);
                  }
                  if (window.AndroidYtBridge) {
                    window.AndroidYtBridge.postState(pos, dur, state, playing, muted, vol);
                  }
                } catch (e) {}
              }
              function stopPoll() {
                if (snapshotTimer) {
                  clearInterval(snapshotTimer);
                  snapshotTimer = null;
                }
              }
              function restartPoll(ms) {
                stopPoll();
                snapshotTimer = setInterval(pushSnapshot, ms);
              }
              restartPoll(110);
              function disableCaptions(player) {
                try {
                  if (player && typeof player.unloadModule === 'function') {
                    player.unloadModule('captions');
                    player.unloadModule('cc');
                  }
                  if (player && typeof player.setOption === 'function') {
                    player.setOption('captions', 'track', {});
                    player.setOption('cc', 'track', {});
                  }
                } catch (err) {}
              }
              function initHirayaYtPlayer() {
                if (playerInitialized || !window.YT || typeof window.YT.Player !== 'function') return;
                playerInitialized = true;
                ytPlayer = new YT.Player('yt-player', {
                  events: {
                    onReady: function(e) {
                      try {
                        e.target.setVolume(80);
                        disableCaptions(e.target);
                        var st = typeof e.target.getPlayerState === 'function' ? e.target.getPlayerState() : -1;
                        var cur = typeof e.target.getCurrentTime === 'function' ? (e.target.getCurrentTime() || 0) : 0;
                        if (window.hirayaInitialStart > 0 && Math.abs(cur - window.hirayaInitialStart) > 2.5) {
                          e.target.seekTo(window.hirayaInitialStart, true);
                        }
                        if (window.hirayaDesiredPlay && st !== 1 && st !== 3) {
                          e.target.playVideo();
                          setTimeout(function() {
                            try {
                              if (!window.hirayaDesiredPlay || !ytPlayer) return;
                              var st2 = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                              if (st2 !== 1 && st2 !== 3) {
                                ytPlayer.playVideo();
                              }
                            } catch (err2) {}
                          }, 450);
                        } else if (!window.hirayaDesiredPlay && (st === 1 || st === 3)) {
                          e.target.pauseVideo();
                        }
                      } catch (err) {}
                      if (window.AndroidYtBridge && window.AndroidYtBridge.onPlayerReady) {
                        window.AndroidYtBridge.onPlayerReady();
                      }
                      pushSnapshot();
                    },
                    onApiChange: function(e) {
                      disableCaptions(e.target);
                    },
                    onStateChange: function(e) {
                      if (e.data === 1 || e.data === 3) {
                        disableCaptions(e.target);
                        restartPoll(e.data === 1 ? 250 : 110);
                      } else if (e.data === 2 || e.data === 0) {
                        stopPoll();
                      }
                      if (e.data === 0 && window.hirayaLoop && window.hirayaDesiredPlay) {
                        try {
                          e.target.seekTo(0, true);
                          e.target.playVideo();
                        } catch (err) {}
                      }
                      pushSnapshot();
                    },
                    onError: function(e) {
                      stopPoll();
                      if (window.AndroidYtBridge && window.AndroidYtBridge.onPlayerError) {
                        window.AndroidYtBridge.onPlayerError(typeof e.data === 'number' ? e.data : -1);
                      }
                    }
                  }
                });
              }
              window.onYouTubeIframeAPIReady = initHirayaYtPlayer;
              if (window.YT && typeof window.YT.Player === 'function') {
                initHirayaYtPlayer();
              }
              window.hirayaLoadVideo = function(videoId, startSec, shouldPlay) {
                window.hirayaDesiredPlay = !!shouldPlay;
                window.hirayaInitialStart = Math.max(0, startSec || 0);
                fastPollActive = true;
                restartPoll(110);
                if (!ytPlayer || typeof ytPlayer.loadVideoById !== 'function') return false;
                try {
                  if (shouldPlay) {
                    ytPlayer.loadVideoById({ videoId: videoId, startSeconds: window.hirayaInitialStart });
                  } else {
                    ytPlayer.cueVideoById({ videoId: videoId, startSeconds: window.hirayaInitialStart });
                  }
                  setTimeout(pushSnapshot, 60);
                  return true;
                } catch (err) {
                  return false;
                }
              };
              window.hirayaTogglePlay = function() {
                if (!ytPlayer || typeof ytPlayer.getPlayerState !== 'function') return;
                var st = ytPlayer.getPlayerState();
                if (st === 1) {
                  window.hirayaDesiredPlay = false;
                  ytPlayer.pauseVideo();
                } else {
                  window.hirayaDesiredPlay = true;
                  ytPlayer.playVideo();
                }
                setTimeout(pushSnapshot, 60);
              };
              window.hirayaSeekTo = function(sec) {
                if (!ytPlayer || typeof ytPlayer.seekTo !== 'function') return;
                ytPlayer.seekTo(Math.max(0, sec), true);
                setTimeout(pushSnapshot, 60);
              };
              window.hirayaSyncState = function(shouldPlay, targetSec) {
                window.hirayaDesiredPlay = !!shouldPlay;
                if (!ytPlayer || typeof ytPlayer.getPlayerState !== 'function') return;
                var st = ytPlayer.getPlayerState();
                var cur = ytPlayer.getCurrentTime ? (ytPlayer.getCurrentTime() || 0) : 0;
                if (typeof targetSec === 'number' && targetSec >= 0 && Math.abs(cur - targetSec) > 3.0) {
                  ytPlayer.seekTo(targetSec, true);
                }
                if (shouldPlay && st !== 1 && st !== 3) {
                  ytPlayer.playVideo();
                } else if (!shouldPlay && (st === 1 || st === 3)) {
                  ytPlayer.pauseVideo();
                }
                setTimeout(pushSnapshot, 60);
              };
              window.hirayaSetMuted = function(mute) {
                if (!ytPlayer) return;
                if (mute) ytPlayer.mute();
                else ytPlayer.unMute();
                setTimeout(pushSnapshot, 50);
              };
              window.hirayaSetVolume = function(vol) {
                if (!ytPlayer) return;
                var v = Math.max(0, Math.min(100, Math.round(vol)));
                try {
                  if (v <= 0) {
                    ytPlayer.mute();
                  } else {
                    if (typeof ytPlayer.isMuted === 'function' && ytPlayer.isMuted()) {
                      ytPlayer.unMute();
                    }
                    ytPlayer.setVolume(v);
                  }
                } catch (err) {}
                setTimeout(pushSnapshot, 50);
              };
              window.hirayaSetLoop = function(loop) {
                window.hirayaLoop = !!loop;
              };
              window.addEventListener('pagehide', stopPoll);
              window.addEventListener('beforeunload', stopPoll);
            </script>
            <script src="https://www.youtube.com/iframe_api" async onerror="window.AndroidYtBridge&&window.AndroidYtBridge.onPlayerError&&window.AndroidYtBridge.onPlayerError(-3)"></script>
          </body>
        </html>
    """.trimIndent()
}

private fun destroyWebViewSafely(webView: WebView?) {
    if (webView == null) return
    runCatching {
        webView.onPause()
        webView.stopLoading()
        webView.removeJavascriptInterface("AndroidYtBridge")
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeAllViews()
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun YouTubeWatchTogetherCard(
    yt: LiveRoomYouTubeState,
    canManage: Boolean,
    onOpenPlaylist: () -> Unit,
    onSyncPlayback: (Boolean, Long) -> Unit = { _, _ -> },
    onStop: () -> Unit
) {
    val safeVideoId = remember(yt.videoId) {
        yt.videoId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(11)
    }
    if (safeVideoId.isBlank()) return

    val context = LocalContext.current
    val connectionManager = remember(context) { AppContainer.getOrCreate(context).connectionManager }
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val appOrigin = remember(context.packageName) { "https://${context.packageName}" }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewInstanceKey by remember { mutableIntStateOf(0) }
    var useStandardYoutubeHost by remember { mutableStateOf(false) }
    var renderCrashRecoveryCount by remember(safeVideoId) { mutableIntStateOf(0) }
    var isWebViewDestroyed by remember(webViewInstanceKey, useStandardYoutubeHost) { mutableStateOf(false) }
    var isPlayerBridgeReady by remember { mutableStateOf(false) }
    var showHud by remember(safeVideoId, canManage) { mutableStateOf(canManage) }
    var interactionNonce by remember(safeVideoId) { mutableIntStateOf(0) }
    var isPlaying by remember(safeVideoId) { mutableStateOf(yt.isPlaying) }
    var isUserPausedOverlay by remember(safeVideoId) { mutableStateOf(!yt.isPlaying) }
    var playerState by remember(safeVideoId) { mutableIntStateOf(-1) }
    var hasStartedPlaying by remember(safeVideoId) { mutableStateOf(false) }
    var playerErrorCode by remember(safeVideoId) { mutableStateOf<Int?>(null) }
    val playbackAttemptStartNs = remember(safeVideoId, webViewInstanceKey, useStandardYoutubeHost) {
        System.nanoTime()
    }
    val activeEmbedHost = if (useStandardYoutubeHost) {
        "https://www.youtube.com"
    } else {
        "https://www.youtube-nocookie.com"
    }
    var isMuted by remember(safeVideoId) { mutableStateOf(false) }
    var volumeLevel by remember(safeVideoId) { mutableIntStateOf(80) }
    var isLooping by remember(safeVideoId) { mutableStateOf(true) }
    var currentPosSec by remember(safeVideoId) {
        val base = (yt.positionMs / 1000f).coerceAtLeast(0f)
        val elapsed = if (yt.isPlaying && yt.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - yt.updatedAtMs).coerceIn(0L, 86_400_000L) / 1000f)
        } else 0f
        mutableFloatStateOf(base + elapsed)
    }
    var durationSec by remember(safeVideoId) { mutableFloatStateOf(0f) }
    var dragSeekFraction by remember { mutableStateOf<Float?>(null) }

    val initialStartSec = remember(safeVideoId) {
        val base = (yt.positionMs / 1000f).coerceAtLeast(0f)
        val elapsed = if (yt.isPlaying && yt.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - yt.updatedAtMs).coerceIn(0L, 86_400_000L) / 1000f)
        } else 0f
        (base + elapsed).toInt().coerceAtLeast(0)
    }

    DisposableEffect(lifecycleOwner, webViewRef, isWebViewDestroyed) {
        val observer = LifecycleEventObserver { _, event ->
            val activeWebView = if (!isWebViewDestroyed) webViewRef else null
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    runCatching { activeWebView?.onResume() }
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    runCatching { activeWebView?.onPause() }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(showHud, interactionNonce, isPlaying, hasStartedPlaying, canManage) {
        if (showHud && ((hasStartedPlaying && isPlaying) || !canManage)) {
            delay(3_000L)
            showHud = false
        }
    }

    // Host real-time heartbeat sync while playing so late joiners land at accurate timestamp
    LaunchedEffect(canManage, safeVideoId, isPlaying) {
        if (!canManage || !isPlaying) return@LaunchedEffect
        while (true) {
            delay(6_000L)
            if (isPlaying && playerState == 1) {
                onSyncPlayback(true, (currentPosSec * 1000f).toLong().coerceAtLeast(0L))
            }
        }
    }

    // Viewer / Guest real-time sync to host's authoritative YouTube state
    LaunchedEffect(canManage, safeVideoId, yt.isPlaying, yt.positionMs, yt.updatedAtMs, isPlayerBridgeReady) {
        if (canManage) return@LaunchedEffect
        val baseSec = (yt.positionMs / 1000f).coerceAtLeast(0f)
        val elapsedSec = if (yt.isPlaying && yt.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - yt.updatedAtMs).coerceIn(0L, 86_400_000L) / 1000f)
        } else 0f
        val targetSec = (baseSec + elapsedSec).coerceAtLeast(0f)
        isPlaying = yt.isPlaying
        isUserPausedOverlay = !yt.isPlaying
        if (isPlayerBridgeReady && !isWebViewDestroyed) {
            runCatching {
                webViewRef?.evaluateJavascript(
                    "window.hirayaSyncState && window.hirayaSyncState(${yt.isPlaying}, $targetSec);",
                    null
                )
            }
        }
    }

    LaunchedEffect(safeVideoId, webViewInstanceKey, useStandardYoutubeHost) {
        if (yt.isPlaying) {
            connectionManager.updateYouTubePlaybackState(
                state = com.example.core.YouTubeServiceState.PLAYBACK_LOADING
            )
        }
    }

    // Watchdog prevents infinite black loading spinner when youtube-nocookie.com or iframe_api stalls
    LaunchedEffect(
        safeVideoId,
        webViewInstanceKey,
        useStandardYoutubeHost,
        isPlaying,
        hasStartedPlaying,
        playerErrorCode
    ) {
        if (!isPlaying || hasStartedPlaying || playerErrorCode != null) return@LaunchedEffect
        val watchdogMs = if (!useStandardYoutubeHost) 8_500L else 10_000L
        delay(watchdogMs)
        if (isPlaying && !hasStartedPlaying && playerErrorCode == null) {
            if (!useStandardYoutubeHost) {
                Log.w("HirayaYouTube", "YouTube embed startup stalled after ${watchdogMs}ms on nocookie host; switching to standard host (videoId=$safeVideoId)")
                isPlayerBridgeReady = false
                playerState = -1
                useStandardYoutubeHost = true
            } else {
                Log.w("HirayaYouTube", "YouTube embed startup timed out after ${watchdogMs}ms (videoId=$safeVideoId)")
                playerErrorCode = -2
                connectionManager.updateYouTubePlaybackState(
                    state = com.example.core.YouTubeServiceState.PROVIDER_ERROR,
                    errorReason = "playback_startup_timeout"
                )
            }
        }
    }

    val latestOnReady = androidx.compose.runtime.rememberUpdatedState {
        mainHandler.post { isPlayerBridgeReady = true }
    }
    val latestOnProgress = androidx.compose.runtime.rememberUpdatedState {
            pos: Float, dur: Float, st: Int, playing: Boolean, muted: Boolean, vol: Int ->
        mainHandler.post {
            if (playerState != st) {
                playerState = st
            }
            if (st == 1) {
                if (!hasStartedPlaying) {
                    hasStartedPlaying = true
                    val startupMs = ((System.nanoTime() - playbackAttemptStartNs) / 1_000_000L).coerceAtLeast(0L)
                    connectionManager.updateYouTubePlaybackState(
                        state = com.example.core.YouTubeServiceState.PLAYBACK_READY,
                        startupMs = startupMs
                    )
                    com.example.core.PerformanceMetricTracker.record(
                        category = "YOUTUBE",
                        name = "playback_first_frame",
                        durationMs = startupMs,
                        detail = "host=${if (useStandardYoutubeHost) "standard" else "nocookie"}",
                        context = context
                    )
                }
                if (playerErrorCode != null) playerErrorCode = null
            } else if (st == 3 && !hasStartedPlaying && playerErrorCode == null) {
                connectionManager.updateYouTubePlaybackState(
                    state = com.example.core.YouTubeServiceState.PLAYBACK_LOADING
                )
            }
            if (dragSeekFraction == null && canManage) {
                val clamped = pos.coerceAtLeast(0f)
                if (abs(currentPosSec - clamped) >= 0.4f) {
                    currentPosSec = clamped
                }
            }
            if (dur > 0f && abs(durationSec - dur) >= 0.5f) {
                durationSec = dur
            }
            if (canManage) {
                if (isPlaying != playing) isPlaying = playing
                if (!playing && st == 2 && !isUserPausedOverlay) {
                    isUserPausedOverlay = true
                } else if (st == 1 && isUserPausedOverlay) {
                    isUserPausedOverlay = false
                }
            }
            if (isMuted != muted) isMuted = muted
            if (!muted && vol in 0..100 && volumeLevel != vol) {
                volumeLevel = vol
            }
        }
    }
    val latestOnError = androidx.compose.runtime.rememberUpdatedState { code: Int ->
        mainHandler.post {
            if (!useStandardYoutubeHost && code in setOf(150, 152, 153, -1, -3)) {
                Log.w("HirayaYouTube", "Retrying YouTube embed with standard host after error $code (videoId=$safeVideoId)")
                playerErrorCode = null
                hasStartedPlaying = false
                playerState = -1
                isPlayerBridgeReady = false
                useStandardYoutubeHost = true
            } else {
                playerErrorCode = code
                connectionManager.updateYouTubePlaybackState(
                    state = com.example.core.YouTubeServiceState.PROVIDER_ERROR,
                    errorReason = "player_error_$code"
                )
            }
        }
    }

    val bridge = remember {
        HirayaYouTubeBridge(
            onReady = { latestOnReady.value.invoke() },
            onProgress = { pos, dur, st, playing, muted, vol ->
                latestOnProgress.value.invoke(pos, dur, st, playing, muted, vol)
            },
            onError = { code -> latestOnError.value.invoke(code) }
        )
    }

    fun runJs(script: String) {
        interactionNonce += 1
        if (!isWebViewDestroyed) {
            runCatching { webViewRef?.evaluateJavascript(script, null) }
        }
    }

    // Clean black loading surface before frame 1 or on error; paused frames stay visible cleanly without thumbnail overlay
    val showCleanCover = !hasStartedPlaying || playerState == 0 || playerErrorCode != null
    val isMidPlayBuffering = hasStartedPlaying && !isUserPausedOverlay && playerState == 3 && playerErrorCode == null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(Color.Black)
            .clipToBounds()
    ) {
        // Reuse the warmed Chromium WebView + YT.Player across video switches via window.hirayaLoadVideo()
        key(webViewInstanceKey, useStandardYoutubeHost) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        setLayerType(View.LAYER_TYPE_NONE, null)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                        }
                        runCatching { CookieManager.getInstance().setAcceptThirdPartyCookies(this, true) }
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowContentAccess = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.loadsImagesAutomatically = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        val capturedUserAgent = runCatching { settings.userAgentString }.getOrNull()
                        addJavascriptInterface(bridge, "AndroidYtBridge")
                        webChromeClient = object : WebChromeClient() {
                            private val blankPoster: android.graphics.Bitmap by lazy {
                                android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
                            }

                            override fun getDefaultVideoPoster(): android.graphics.Bitmap = blankPoster

                            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                if (consoleMessage != null &&
                                    (consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR ||
                                        consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.WARNING)
                                ) {
                                    Log.w(
                                        "HirayaYouTube",
                                        "WebView console [${consoleMessage.messageLevel()}]: ${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                                    )
                                }
                                return super.onConsoleMessage(consoleMessage)
                            }
                        }
                        val appCtx = ctx.applicationContext
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                return HirayaYouTubeEmbedProxy.maybeInterceptEmbedHtml(
                                    appContext = appCtx,
                                    request = request,
                                    fallbackReferer = "$appOrigin/",
                                    fallbackUserAgent = capturedUserAgent
                                ) ?: super.shouldInterceptRequest(view, request)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString().orEmpty()
                                return !(url.startsWith(appOrigin) ||
                                    url.startsWith("https://www.youtube-nocookie.com/embed/") ||
                                    url.startsWith("https://www.youtube.com/embed/"))
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                val urlStr = request?.url?.toString().orEmpty()
                                val isCriticalEmbed = request?.isForMainFrame == true ||
                                    urlStr.contains("/iframe_api", ignoreCase = true) ||
                                    urlStr.contains("youtube-nocookie.com/embed/", ignoreCase = true) ||
                                    urlStr.contains("youtube.com/embed/", ignoreCase = true)
                                if (isCriticalEmbed) {
                                    Log.e(
                                        "HirayaYouTube",
                                        "WebView embed error ${error?.errorCode}: ${error?.description} (${request?.url})"
                                    )
                                    latestOnError.value.invoke(-3)
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                val crashed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    detail?.didCrash() == true
                                } else {
                                    true
                                }
                                Log.e("HirayaYouTube", "WebView render process gone (didCrash=$crashed)")
                                isWebViewDestroyed = true
                                if (webViewRef === view) {
                                    webViewRef = null
                                }
                                destroyWebViewSafely(view)
                                mainHandler.post {
                                    isPlayerBridgeReady = false
                                    if (renderCrashRecoveryCount < 1) {
                                        renderCrashRecoveryCount += 1
                                        playerErrorCode = null
                                        hasStartedPlaying = false
                                        playerState = -1
                                        webViewInstanceKey += 1
                                    } else {
                                        playerErrorCode = -1
                                    }
                                }
                                return true
                            }
                        }
                        onResume()
                        loadDataWithBaseURL(
                            appOrigin,
                            buildYouTubeEmbedHtml(safeVideoId, initialStartSec, yt.isPlaying, appOrigin, activeEmbedHost),
                            "text/html",
                            "utf-8",
                            null
                        )
                        tag = safeVideoId
                        isWebViewDestroyed = false
                        webViewRef = this
                    }
                },
                update = { webView ->
                    if (isWebViewDestroyed) return@AndroidView
                    webViewRef = webView
                    if (webView.tag != safeVideoId) {
                        webView.tag = safeVideoId
                        if (isPlayerBridgeReady) {
                            runCatching {
                                webView.evaluateJavascript(
                                    "window.hirayaLoadVideo && window.hirayaLoadVideo('$safeVideoId', $initialStartSec, ${yt.isPlaying});",
                                    null
                                )
                            }
                        } else {
                            webView.loadDataWithBaseURL(
                                appOrigin,
                                buildYouTubeEmbedHtml(safeVideoId, initialStartSec, yt.isPlaying, appOrigin, activeEmbedHost),
                                "text/html",
                                "utf-8",
                                null
                            )
                        }
                    }
                },
                onRelease = { webView ->
                    isWebViewDestroyed = true
                    if (webViewRef === webView) {
                        webViewRef = null
                    }
                    isPlayerBridgeReady = false
                    mainHandler.removeCallbacksAndMessages(null)
                    destroyWebViewSafely(webView)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Clean black loading / error state matching Bigo Live (no static thumbnail cover)
        AnimatedVisibility(
            visible = showCleanCover,
            enter = EnterTransition.None,
            exit = fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                if (playerErrorCode != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (playerErrorCode) {
                                101, 150, 152, 153 -> "This video cannot be embedded here. Try another video."
                                2, 5, 100 -> "This video is unavailable or cannot be played."
                                -1 -> "Video player interrupted. Reload to continue."
                                -2 -> "Video is taking too long to start. Reload or try another video."
                                -3 -> "Unable to reach YouTube player. Check connection or reload."
                                else -> "Unable to load video (error $playerErrorCode)."
                            },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    renderCrashRecoveryCount = 0
                                    playerErrorCode = null
                                    hasStartedPlaying = false
                                    playerState = -1
                                    isPlayerBridgeReady = false
                                    webViewInstanceKey += 1
                                },
                                color = HirayaViolet,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Reload Player",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            if (canManage) {
                                Surface(
                                    onClick = onOpenPlaylist,
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "Choose Another Video",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (!hasStartedPlaying && isPlaying) {
                    CircularProgressIndicator(
                        color = Color.White.copy(alpha = 0.88f),
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(28.dp)
                    )
                }
            }
        }

        if (isMidPlayBuffering) {
            CircularProgressIndicator(
                color = Color.White.copy(alpha = 0.88f),
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(26.dp)
            )
        }

        // Full-frame transparent shield: blocks native YouTube clicks & toggles clean HUD
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(safeVideoId) {
                    detectTapGestures {
                        showHud = !showHud
                        if (showHud) interactionNonce += 1
                    }
                }
        )

        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (canManage) {
                // Host-only full YouTube controls with clean dark translucent icon/pill HUD
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.86f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = yt.title.ifBlank { "Watch Together" },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                interactionNonce += 1
                                onOpenPlaylist()
                            },
                            color = Color.Black.copy(alpha = 0.42f),
                            shape = CircleShape,
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("youtube_hud_playlist")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    contentDescription = "YouTube playlist",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onStop,
                            color = Color.Black.copy(alpha = 0.42f),
                            shape = CircleShape,
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("youtube_hud_stop")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = "Close YouTube player",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    // Host center playback controls: -10s, Play/Pause, +10s
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Surface(
                            onClick = {
                                val targetSec = (currentPosSec - 10f).coerceAtLeast(0f)
                                currentPosSec = targetSec
                                runJs("window.hirayaSeekTo && window.hirayaSeekTo($targetSec);")
                                onSyncPlayback(isPlaying, (targetSec * 1000f).toLong().coerceAtLeast(0L))
                            },
                            color = Color.Black.copy(alpha = 0.44f),
                            shape = CircleShape,
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FastRewind,
                                    contentDescription = "Rewind 10 seconds",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                val nextPlaying = !isPlaying
                                isPlaying = nextPlaying
                                isUserPausedOverlay = !nextPlaying
                                runJs("window.hirayaTogglePlay && window.hirayaTogglePlay();")
                                onSyncPlayback(nextPlaying, (currentPosSec * 1000f).toLong().coerceAtLeast(0L))
                            },
                            color = Color.Black.copy(alpha = 0.52f),
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause video" else "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                val maxSec = if (durationSec > 0f) durationSec else (currentPosSec + 30f)
                                val targetSec = (currentPosSec + 10f).coerceAtMost(maxSec)
                                currentPosSec = targetSec
                                runJs("window.hirayaSeekTo && window.hirayaSeekTo($targetSec);")
                                onSyncPlayback(isPlaying, (targetSec * 1000f).toLong().coerceAtLeast(0L))
                            },
                            color = Color.Black.copy(alpha = 0.44f),
                            shape = CircleShape,
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FastForward,
                                    contentDescription = "Forward 10 seconds",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Bottom scrim + mm:ss / mm:ss + loop + volume + cyan interactive seekbar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val activeFraction = dragSeekFraction ?: if (durationSec > 0f) {
                            (currentPosSec / durationSec).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val displayPos = if (dragSeekFraction != null && durationSec > 0f) {
                            dragSeekFraction!! * durationSec
                        } else {
                            currentPosSec
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatYouTubeTime(displayPos)} / ${formatYouTubeTime(durationSec)}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        val nextLoop = !isLooping
                                        isLooping = nextLoop
                                        runJs("window.hirayaSetLoop && window.hirayaSetLoop($nextLoop);")
                                    },
                                    color = Color.Black.copy(alpha = 0.42f),
                                    shape = CircleShape,
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Repeat,
                                            contentDescription = if (isLooping) "Loop enabled" else "Loop disabled",
                                            tint = if (isLooping) Color(0xFF24F0E9) else Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        val nextMuted = !isMuted
                                        isMuted = nextMuted
                                        runJs("window.hirayaSetMuted && window.hirayaSetMuted($nextMuted);")
                                    },
                                    color = Color.Black.copy(alpha = 0.42f),
                                    shape = CircleShape,
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isMuted || volumeLevel <= 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (isMuted) "Unmute YouTube" else "Mute YouTube",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .pointerInput(durationSec) {
                                    if (durationSec <= 0f) return@pointerInput
                                    detectTapGestures { offset ->
                                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val targetSec = frac * durationSec
                                        currentPosSec = targetSec
                                        runJs("window.hirayaSeekTo && window.hirayaSeekTo($targetSec);")
                                        onSyncPlayback(isPlaying, (targetSec * 1000f).toLong().coerceAtLeast(0L))
                                    }
                                }
                                .pointerInput(durationSec) {
                                    if (durationSec <= 0f) return@pointerInput
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            interactionNonce += 1
                                            dragSeekFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            interactionNonce += 1
                                            dragSeekFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        },
                                        onDragEnd = {
                                            val frac = dragSeekFraction
                                            dragSeekFraction = null
                                            if (frac != null) {
                                                val targetSec = frac * durationSec
                                                currentPosSec = targetSec
                                                runJs("window.hirayaSeekTo && window.hirayaSeekTo($targetSec);")
                                                onSyncPlayback(isPlaying, (targetSec * 1000f).toLong().coerceAtLeast(0L))
                                            }
                                        },
                                        onDragCancel = {
                                            dragSeekFraction = null
                                        }
                                    )
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val barWidth = maxWidth
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.34f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(activeFraction.coerceIn(0f, 1f))
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF24F0E9))
                            )
                            val thumbOffsetDp = (barWidth - 9.dp) * activeFraction.coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .offset(x = thumbOffsetDp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }
            } else {
                // Guest / Viewer: ONLY an adjustable dark translucent volume control (mute/unmute + 0..100 slider)
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                            .testTag("youtube_guest_volume_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val nextMuted = !isMuted
                                    isMuted = nextMuted
                                    val nextVol = if (nextMuted) 0 else volumeLevel.coerceAtLeast(40)
                                    if (!nextMuted) volumeLevel = nextVol
                                    runJs("window.hirayaSetVolume && window.hirayaSetVolume($nextVol);")
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("youtube_guest_volume_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted || volumeLevel <= 0) {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (isMuted || volumeLevel <= 0) "Unmute YouTube" else "Mute YouTube",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Slider(
                                value = if (isMuted) 0f else volumeLevel.toFloat(),
                                onValueChange = { raw ->
                                    val clamped = raw.roundToInt().coerceIn(0, 100)
                                    volumeLevel = clamped
                                    isMuted = clamped <= 0
                                    interactionNonce += 1
                                    runJs("window.hirayaSetVolume && window.hirayaSetVolume($clamped);")
                                },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color(0xFF24F0E9),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(28.dp)
                                    .testTag("youtube_guest_volume_slider")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Isolates live-chat draft keystrokes in its own narrow recomposition scope so typing does not
 * recompose camera preview, seats, chat LazyColumn, supporters header, or stage overlays.
 */
@Composable
private fun LiveBottomInputToolbarSlot(
    room: LiveRoom,
    isHost: Boolean,
    isRoomAdmin: Boolean,
    isSeatedGuest: Boolean,
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    isComposerExpanded: Boolean,
    pendingRequestsCount: Int,
    canExecuteOnline: Boolean,
    hasRetryHandler: Boolean,
    onExpandComposer: (Boolean) -> Unit,
    onBlockedOfflineAction: ((String?) -> Unit)?,
    onSendChat: (String, String) -> Unit,
    onSendChatConfirmed: ((String, String, () -> Unit) -> Unit)?,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenStickers: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSeatsOrRequests: () -> Unit,
    onJoinSeatRequest: () -> Unit,
    onOpenGift: () -> Unit
) {
    var chatInput by androidx.compose.runtime.saveable.rememberSaveable(room.id) { mutableStateOf("") }
    LiveBottomInputToolbar(
        room = room,
        isHost = isHost,
        isRoomAdmin = isRoomAdmin,
        isSeatedGuest = isSeatedGuest,
        micEnabled = micEnabled,
        cameraEnabled = cameraEnabled,
        hasCameraPermission = hasCameraPermission,
        chatInput = chatInput,
        isComposerExpanded = isComposerExpanded,
        pendingRequestsCount = pendingRequestsCount,
        onChatInputChange = { chatInput = it },
        onExpandComposer = onExpandComposer,
        onSendChat = {
            val draft = chatInput
            if (draft.isNotBlank()) {
                if (!canExecuteOnline) {
                    // Preserve unsent draft while offline / reconnecting
                    onBlockedOfflineAction?.invoke(null)
                } else if (hasRetryHandler && onSendChatConfirmed != null) {
                    // Clear immediately for instant optimistic UX; failed sends stay retryable inline
                    chatInput = ""
                    onSendChatConfirmed(room.id, draft) {}
                } else if (onSendChatConfirmed != null) {
                    onSendChatConfirmed(room.id, draft) {
                        if (chatInput == draft) chatInput = ""
                    }
                } else {
                    onSendChat(room.id, draft)
                    chatInput = ""
                }
            }
        },
        onToggleMic = onToggleMic,
        onToggleCamera = onToggleCamera,
        onFlipCamera = onFlipCamera,
        onOpenStickers = onOpenStickers,
        onOpenMenu = onOpenMenu,
        onOpenSeatsOrRequests = onOpenSeatsOrRequests,
        onJoinSeatRequest = onJoinSeatRequest,
        onOpenGift = onOpenGift
    )
}

