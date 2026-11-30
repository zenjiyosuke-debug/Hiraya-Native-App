package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.LiveKitStatus
import com.example.core.rememberNetworkSignalInfo
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveRoomYouTubeState
import com.example.data.model.LiveSeatRequest
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.PkBattle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.UserAccount
import com.example.data.model.VirtualGiftItem
import com.example.data.repository.YouTubeSearchResult
import com.example.ui.components.GiftPickerSheet
import com.example.ui.components.HirayaImage
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaPkBlue
import com.example.ui.theme.HirayaPkPink
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVoid
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

@Composable
fun LiveStageScreen(
    room: LiveRoom,
    account: UserAccount,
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
    remoteMutedAudioUids: Set<String> = emptySet(),
    youtubeResults: List<YouTubeSearchResult>,
    isSearchingYoutube: Boolean,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    onConnectLiveKit: (LiveRoom, Boolean, Boolean, Boolean) -> Unit,
    onSyncLiveKitControls: (Boolean, Boolean, Boolean) -> Unit,
    onSwitchLiveKitCamera: () -> Unit,
    onSearchYouTube: (String) -> Unit,
    onStartYouTube: (String, YouTubeSearchResult) -> Unit,
    onStopYouTube: (String) -> Unit,
    onMinimize: () -> Unit,
    onLeave: () -> Unit,
    onEndRoom: (String) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onLeaveSeat: (String, Int) -> Unit,
    onToggleSeatMedia: (String, LiveRoomSeat, Boolean, Boolean) -> Unit,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onRequestSeat: (String, String) -> Unit,
    onSendChat: (String, String) -> Unit,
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
    onApproveSeatRequest: (LiveRoom, LiveSeatRequest) -> Unit = { _, _ -> },
    onDeclineSeatRequest: (String, LiveSeatRequest) -> Unit = { _, _ -> },
    onNavigateToRoom: (LiveRoom) -> Unit = {},
    isFollowingHost: Boolean = false,
    onToggleFollowHost: () -> Unit = {}
) {
    BackHandler(onBack = onMinimize)

    val context = LocalContext.current
    val isHost = room.hostUid == account.uid
    val isRoomAdmin = account.uid in room.adminIds
    val canManageSeats = isHost || isRoomAdmin
    val canManageYouTube = isHost || isRoomAdmin
    val mySeat = seats.firstOrNull { it.uid == account.uid }
    val canPublishLive = isHost || mySeat != null
    val firstOpenSeatIndex = remember(room.maxSeats, room.lockedSeats, seats) {
        (0 until room.maxSeats).firstOrNull { idx ->
            idx !in room.lockedSeats && seats.none { it.seatIndex == idx }
        }
    }

    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraEnabled by remember { mutableStateOf(!room.typeEnum.isVoiceOnly) }
    var micEnabled by remember { mutableStateOf(true) }
    var filterId by remember { mutableStateOf("none") }
    var fillLightMode by remember { mutableStateOf("off") }
    var effectId by remember { mutableStateOf("none") }
    var activeStickerEmoji by remember { mutableStateOf<String?>(null) }
    var stickerBurstNonce by remember { mutableIntStateOf(0) }
    var heartBurstNonce by remember { mutableIntStateOf(0) }
    var localHeartBonus by remember(room.id) { mutableIntStateOf(0) }

    var chatInput by remember { mutableStateOf("") }
    var isComposerExpanded by remember { mutableStateOf(false) }

    var showGiftSheet by remember { mutableStateOf(false) }
    var giftTargetUid by remember(room.id) { mutableStateOf(room.hostUid) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showTasksSheet by remember { mutableStateOf(false) }
    var tasksSheetInitialTab by remember { mutableIntStateOf(1) }
    var showPkDialog by remember { mutableStateOf(false) }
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
    var isFullscreenStage by remember { mutableStateOf(false) }
    var youtubeQuery by remember { mutableStateOf("") }
    var bannerGiftMessage by remember { mutableStateOf<LiveRoomMessage?>(null) }
    var showAutoJoinPrompt by remember(room.id) { mutableStateOf(false) }
    var dismissedAutoJoinPrompt by remember(room.id) { mutableStateOf(false) }
    var pendingSeatJoinIndex by remember(room.id) { mutableStateOf<Int?>(null) }
    var pendingCameraEnable by remember(room.id) { mutableStateOf(false) }
    var promptedCamForApprovedSeat by remember(room.id) { mutableStateOf(false) }
    val signalInfo = rememberNetworkSignalInfo()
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

    val actualHostMicEnabled = if (isHost) micEnabled else (room.hostUid !in remoteMutedAudioUids)
    val actualHostCameraEnabled = if (isHost) cameraEnabled else (liveKitTracks[room.hostUid] != null)

    val spawnSurpriseEdgeHearts: () -> Unit = {
        val palette = listOf(
            HirayaPkPink,
            HirayaMagenta,
            HirayaVioletBright,
            HirayaGold,
            Color(0xFFFB7185),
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
        while (floatingHearts.size > 64) {
            floatingHearts.removeAt(0)
        }
    }

    val spawnHeartAt: (Float, Float) -> Unit = { nx, ny ->
        if (!isHost) {
            val palette = listOf(
                HirayaPkPink,
                HirayaMagenta,
                HirayaVioletBright,
                HirayaGold,
                Color(0xFFFB7185)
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
            if (floatingHearts.size > 64) {
                floatingHearts.removeAt(0)
            }
            heartBurstNonce += 1
            localHeartBonus += 1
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

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        val pendingIdx = pendingSeatJoinIndex
        if (pendingIdx != null) {
            pendingSeatJoinIndex = null
            val targetIdx = if (pendingIdx >= 0) pendingIdx else firstOpenSeatIndex
            if (targetIdx != null) {
                val enableCam = granted && !room.typeEnum.isVoiceOnly
                cameraEnabled = enableCam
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
            val wantsCam = mySeat.isCameraOn && !room.typeEnum.isVoiceOnly
            cameraEnabled = wantsCam
            micEnabled = mySeat.isMicOn
            if (wantsCam && !hasCameraPermission && !promptedCamForApprovedSeat) {
                promptedCamForApprovedSeat = true
                pendingCameraEnable = true
                camPermLauncher.launch(Manifest.permission.CAMERA)
            }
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
                showAutoJoinPrompt = true
            }
        } else {
            showAutoJoinPrompt = false
        }
    }

    LaunchedEffect(room.id, isHost, mySeat?.seatIndex, canPublishLive) {
        onConnectLiveKit(
            room,
            canPublishLive,
            !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission,
            micEnabled
        )
    }

    LaunchedEffect(canPublishLive, cameraEnabled, micEnabled, hasCameraPermission) {
        onSyncLiveKitControls(
            canPublishLive,
            !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission,
            micEnabled
        )
    }

    val latestGiftMsg = remember(messages) { messages.lastOrNull { it.type == "gift" } }
    LaunchedEffect(latestGiftMsg?.id) {
        if (latestGiftMsg != null) {
            bannerGiftMessage = latestGiftMsg
            delay(3600L)
            bannerGiftMessage = null
        }
    }

    LaunchedEffect(stickerBurstNonce) {
        if (stickerBurstNonce > 0 && activeStickerEmoji != null) {
            delay(2200L)
            activeStickerEmoji = null
        }
    }

    val activePk = pkBattles.firstOrNull {
        it.status in setOf("pending", "active") && (
            it.id == room.pkBattleId ||
                it.challengerRoomId == room.id ||
                it.opponentRoomId == room.id
            )
    }

    val topSupporters = remember(room.id, giftTransactions, members, viewers) {
        computeRoomSupporters(room.id, giftTransactions, members, viewers)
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

    val joinSeatWithPermissionCheck: (Int) -> Unit = { seatIdx ->
        if (room.isInvitationMode && !canManageSeats) {
            onRequestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video")
        } else if (!room.typeEnum.isVoiceOnly && !hasCameraPermission) {
            pendingSeatJoinIndex = seatIdx
            camPermLauncher.launch(Manifest.permission.CAMERA)
        } else {
            val enableCam = !room.typeEnum.isVoiceOnly
            cameraEnabled = enableCam
            onJoinSeat(room, seatIdx, enableCam)
        }
    }

    val toggleMicAction = {
        val nextMic = !micEnabled
        micEnabled = nextMic
        if (mySeat != null) {
            onToggleSeatMedia(room.id, mySeat, cameraEnabled, nextMic)
        }
    }

    val toggleCameraAction = {
        if (!hasCameraPermission) {
            pendingCameraEnable = true
            camPermLauncher.launch(Manifest.permission.CAMERA)
        } else {
            val nextCam = !cameraEnabled
            cameraEnabled = nextCam
            if (mySeat != null) {
                onToggleSeatMedia(room.id, mySeat, nextCam, micEnabled)
            }
        }
    }

    val flipCameraAction = {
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
        !showPkDialog &&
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
            .background(HirayaVoid)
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
            // 1. Stage Backdrop / Host LiveKit Video / CameraX Preview Fallback
            val themeKey = room.setupConfig?.themeId ?: "twilight"
            HirayaImage(
                urlOrKey = room.coverUrl.ifBlank { themeKey },
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x660B0618), Color(0x380B0618), Color(0xBF080412))
                        )
                    )
            )

            val hostVideoTrack = liveKitTracks[room.hostUid]
            if (!room.typeEnum.isVoiceOnly && room.maxSeats == 0 && hostVideoTrack != null && liveKitStatus == LiveKitStatus.CONNECTED) {
                LiveKitVideoRendererView(
                    track = hostVideoTrack,
                    onInitRenderer = onInitLiveKitRenderer,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Transparent, Color.Black.copy(0.84f))))
                )
            } else if (
                room.maxSeats == 0 &&
                (isHost || mySeat?.isCameraOn == true) &&
                !room.typeEnum.isVoiceOnly &&
                cameraEnabled &&
                hasCameraPermission &&
                liveKitStatus == LiveKitStatus.FALLBACK_LOCAL
            ) {
                LiveCameraPreviewSurface(
                    useFrontCamera = useFrontCamera,
                    cameraEnabled = cameraEnabled,
                    hasCameraPermission = hasCameraPermission,
                    filterId = filterId,
                    fillLightMode = fillLightMode,
                    effectId = "none",
                    onRequestCameraPermission = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Transparent, Color.Black.copy(0.84f))))
                )
            }

            // Stage Effects + Tap Sticker Overlay Layer
            if (effectId != "none" || !activeStickerEmoji.isNullOrBlank()) {
                StageEffectOverlayLayer(
                    effectId = effectId,
                    activeStickerEmoji = activeStickerEmoji,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. Foreground Live Stage Overlay (Stage + Anchored Chat/Input Overlay above keyboard)
            val chatMaxHeight = when {
                isTypingActive -> (screenHeight * 0.28f).coerceIn(160.dp, 225.dp)
                room.maxSeats > 0 -> (screenHeight * 0.33f).coerceIn(185.dp, 275.dp)
                else -> (screenHeight * 0.44f).coerceIn(240.dp, 355.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactLiveHostHeader(
                    room = room,
                    isHost = isHost,
                    isFollowingHost = isFollowingHost,
                    isHostSpeaking = room.hostUid in activeSpeakerUids,
                    hostVerified = hostMember?.isVerifiedBadge == true,
                    hostBigoId = room.hostBigoId.ifBlank { hostMember?.bigoId.orEmpty() },
                    viewers = viewers,
                    seatedGuestCount = seats.size,
                    giftTransactions = giftTransactions,
                    topSupporters = topSupporters,
                    dailyTask = dailyTask,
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

                // Gift Celebration Pill
                AnimatedVisibility(
                    visible = bannerGiftMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    bannerGiftMessage?.let { giftMsg ->
                        Surface(
                            color = Color(0xEB51175B),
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

                // Synchronized Watch-Together YouTube Player Card
                room.youtubeVideo?.takeIf { it.videoId.isNotBlank() }?.let { yt ->
                    Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                        YouTubeWatchTogetherCard(
                            yt = yt,
                            canManage = canManageYouTube,
                            onStop = { onStopYouTube(room.id) }
                        )
                    }
                }

                // Active or Pending PK Scoreboard
                if (activePk != null) {
                    Surface(
                        color = Color.Black.copy(0.65f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HirayaGold.copy(0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (activePk.status == "pending") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "PK Challenge: ${activePk.challengerName} vs ${activePk.opponentName}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (activePk.opponentUid == account.uid) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(onClick = { onRespondPk(activePk, true) }) { Text("Accept") }
                                            OutlinedButton(onClick = { onRespondPk(activePk, false) }) { Text("Decline") }
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${activePk.challengerName}: ${activePk.challengerScore}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaPkBlue)
                                    )
                                    Text("PK LIVE", style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                                    Text(
                                        "${activePk.opponentName}: ${activePk.opponentScore}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaPkPink)
                                    )
                                }
                                val total = (activePk.challengerScore + activePk.opponentScore).coerceAtLeast(1)
                                LinearProgressIndicator(
                                    progress = { activePk.challengerScore.toFloat() / total.toFloat() },
                                    color = HirayaPkBlue,
                                    trackColor = HirayaPkPink,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                if (isHost) {
                                    TextButton(
                                        onClick = { onEndPk(activePk) },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Finish PK", color = HirayaGold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-Guest / Voice Seat Grid when maxSeats > 0
                if (room.maxSeats > 0) {
                    StageMultiGuestGrid(
                        room = room,
                        account = account,
                        isHost = isHost,
                        seats = seats,
                        giftTransactions = giftTransactions,
                        liveKitStatus = liveKitStatus,
                        liveKitTracks = liveKitTracks,
                        activeSpeakerUids = activeSpeakerUids,
                        hostCameraEnabled = actualHostCameraEnabled,
                        hostMicEnabled = actualHostMicEnabled,
                        localCameraEnabled = cameraEnabled,
                        hasCameraPermission = hasCameraPermission,
                        useFrontCamera = useFrontCamera,
                        filterId = filterId,
                        fillLightMode = fillLightMode,
                        hostLevel = hostMember?.userLevel ?: account.userLevel,
                        onInitLiveKitRenderer = onInitLiveKitRenderer,
                        onToggleSeatLock = onToggleSeatLock,
                        onJoinSeat = { _, seatIdx, _ -> joinSeatWithPermissionCheck(seatIdx) },
                        onLeaveSeat = onLeaveSeat,
                        onTapOwnSeat = { showOwnSeatControlSheet = true },
                        onTapGuestForGift = { seat ->
                            giftTargetUid = seat.uid
                            showGiftSheet = true
                        },
                        modifier = if (room.typeEnum.isVoiceOnly) Modifier.padding(horizontal = 10.dp) else Modifier
                    )
                }
            }

            // Floating Overlays (Wi-Fi Signal Status Card & LiveKit Error/Status Text) - never shifts the seat grid
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 82.dp, start = 12.dp, end = 12.dp),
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
                        color = Color(0xEB1B0A2B),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, HirayaCrimson.copy(alpha = 0.55f)),
                        shadowElevation = 6.dp,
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
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.size(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss stream notice",
                                tint = HirayaTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // 4-Second Open Mode Auto-Join Video/Voice Prompt Overlay
            AnimatedVisibility(
                visible = showAutoJoinPrompt && !isTypingActive && firstOpenSeatIndex != null && !room.isInvitationMode && mySeat == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                val isVoiceRoom = room.typeEnum.isVoiceOnly
                Surface(
                    color = Color(0xEB180B33),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.2.dp, HirayaLiveCtaCyan.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .testTag("live_open_join_prompt")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = HirayaViolet.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.65f)),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVoiceRoom) Icons.Rounded.Mic else Icons.Rounded.Videocam,
                                    contentDescription = if (isVoiceRoom) "Join Voice Room" else "Join Video Room",
                                    tint = HirayaLiveCtaCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isVoiceRoom) "Join Voice Room?" else "Join Video Room?",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Seat #${(firstOpenSeatIndex ?: 0) + 1} is open right now. Would you like to join on stage?",
                            fontSize = 12.sp,
                            color = HirayaTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showAutoJoinPrompt = false
                                    dismissedAutoJoinPrompt = true
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("live_reject_join_seat_button")
                            ) {
                                Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Button(
                                onClick = {
                                    showAutoJoinPrompt = false
                                    firstOpenSeatIndex?.let { joinSeatWithPermissionCheck(it) }
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HirayaLiveCtaCyan,
                                    contentColor = Color(0xFF04131A)
                                ),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .testTag("live_accept_join_seat_button")
                            ) {
                                Text(
                                    text = if (isVoiceRoom) "Join Voice Room" else "Join Video Room",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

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
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        LiveChatMessageList(
                            room = room,
                            messages = messages,
                            viewers = viewers,
                            members = members,
                            topSupporters = topSupporters,
                            chatScroll = chatScroll,
                            modifier = Modifier
                                .widthIn(max = 248.dp)
                                .height(chatMaxHeight)
                        )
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

                    if (!isComposerExpanded) {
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

                Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                    LiveBottomInputToolbar(
                        room = room,
                        isHost = isHost,
                        isRoomAdmin = isRoomAdmin,
                        isSeatedGuest = mySeat != null,
                        micEnabled = micEnabled,
                        cameraEnabled = cameraEnabled,
                        hasCameraPermission = hasCameraPermission,
                        chatInput = chatInput,
                        isComposerExpanded = isComposerExpanded,
                        pendingRequestsCount = seatRequests.size,
                        onChatInputChange = { chatInput = it },
                        onExpandComposer = { isComposerExpanded = it },
                        onSendChat = {
                            if (chatInput.isNotBlank()) {
                                onSendChat(room.id, chatInput)
                                chatInput = ""
                            }
                        },
                        onToggleMic = toggleMicAction,
                        onToggleCamera = toggleCameraAction,
                        onFlipCamera = flipCameraAction,
                        onOpenStickers = { showStickersSheet = true },
                        onOpenMenu = { showMenuSheet = true },
                        onOpenSeatsOrRequests = { showRequestsSheet = true },
                        onOpenPk = { showPkDialog = true },
                        onJoinSeatRequest = {
                            if (room.isInvitationMode) {
                                onRequestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video")
                            } else if (firstOpenSeatIndex != null) {
                                joinSeatWithPermissionCheck(firstOpenSeatIndex)
                            } else {
                                showRequestsSheet = true
                            }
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

            // Full-Stage Consecutive Floating Hearts Layer (spawned when tapping empty right side)
            LiveFloatingHeartsOverlay(
                hearts = floatingHearts,
                onHeartFinished = { finishedId ->
                    floatingHearts.removeAll { it.id == finishedId }
                },
                modifier = Modifier.fillMaxSize()
            )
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
            onSelectRecipient = { giftTargetUid = it }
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
            hasActiveBeautyOrEffect = filterId != "none" || fillLightMode != "off" || effectId != "none",
            onDismiss = { showMenuSheet = false },
            onToggleMic = toggleMicAction,
            onToggleCamera = toggleCameraAction,
            onFlipCamera = flipCameraAction,
            onOpenSeats = { showRequestsSheet = true },
            onOpenCustomize = { showCustomizeSheet = true },
            onOpenStickers = { showStickersSheet = true },
            onOpenPk = { showPkDialog = true },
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
            onPickSticker = { sticker ->
                activeStickerEmoji = sticker.emoji
                stickerBurstNonce += 1
                onSendChat(room.id, "${sticker.emoji} ${sticker.label}")
            }
        )
    }

    if (showCustomizeSheet) {
        RoomStageCustomizeSheet(
            isVoiceOnly = room.typeEnum.isVoiceOnly,
            filterId = filterId,
            fillLightMode = fillLightMode,
            effectId = effectId,
            onSelectFilter = { filterId = it },
            onSelectFillLight = { fillLightMode = it },
            onSelectEffect = { effectId = it },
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
                if (room.isInvitationMode) {
                    onRequestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video")
                } else if (firstOpenSeatIndex != null) {
                    joinSeatWithPermissionCheck(firstOpenSeatIndex)
                } else {
                    showRequestsSheet = true
                }
            },
            onNavigateToRoom = { targetRoom ->
                showTasksSheet = false
                onNavigateToRoom(targetRoom)
            },
            onDismiss = { showTasksSheet = false }
        )
    }

    if (showPkDialog) {
        LivePkChallengeDialog(
            currentRoomId = room.id,
            currentUid = account.uid,
            otherLiveRooms = otherLiveRooms,
            onChallenge = { target ->
                showPkDialog = false
                onCreatePkChallenge(room.id, target)
            },
            onDismiss = { showPkDialog = false }
        )
    }

    if (showYouTubeSheet) {
        LiveYouTubeSearchSheet(
            room = room,
            youtubeQuery = youtubeQuery,
            youtubeResults = youtubeResults,
            isSearchingYoutube = isSearchingYoutube,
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
            containerColor = Color(0xFF1A0D30),
            titleContentColor = Color.White,
            textContentColor = HirayaTextSecondary,
            title = {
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
                    border = BorderStroke(1.dp, HirayaBorder),
                    modifier = Modifier.testTag("cancel_exit_live_button")
                ) {
                    Text(
                        text = if (isHost) "Stay Live" else "Stay",
                        color = Color.White,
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
    Box(modifier = modifier.background(HirayaVoid)) {
        val themeKey = room.setupConfig?.themeId ?: "twilight"
        HirayaImage(
            urlOrKey = room.coverUrl.ifBlank { themeKey },
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x8A080414), Color(0x45080414), Color(0xCC060310))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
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

                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = burst.tint,
                        modifier = Modifier
                            .offset {
                                val halfPx = with(density) { (burst.sizeDp / 2f).dp.toPx() }
                                IntOffset(
                                    x = (curX - halfPx).roundToInt(),
                                    y = (curY - halfPx).roundToInt()
                                )
                            }
                            .size(burst.sizeDp.dp)
                            .graphicsLayer(
                                scaleX = popScale,
                                scaleY = popScale,
                                rotationZ = tiltDeg
                            )
                            .alpha(alphaVal)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiveKitVideoRendererView(
    track: VideoTrack,
    onInitRenderer: (TextureViewRenderer) -> Boolean,
    modifier: Modifier = Modifier
) {
    var rendererRef by remember { mutableStateOf<TextureViewRenderer?>(null) }

    DisposableEffect(track, rendererRef) {
        val renderer = rendererRef
        if (renderer != null) {
            runCatching { track.addRenderer(renderer) }
        }
        onDispose {
            if (renderer != null) {
                runCatching { track.removeRenderer(renderer) }
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureViewRenderer(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                onInitRenderer(this)
                rendererRef = this
            }
        },
        modifier = modifier
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeWatchTogetherCard(
    yt: LiveRoomYouTubeState,
    canManage: Boolean,
    onStop: () -> Unit
) {
    val safeVideoId = remember(yt.videoId) {
        yt.videoId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(11)
    }
    if (safeVideoId.isBlank()) return

    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HirayaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Color(0xFFFF6B81), modifier = Modifier.size(16.dp))
                    Text(
                        text = yt.title.ifBlank { "YouTube Watch Together" },
                        style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (canManage) {
                    IconButton(onClick = onStop, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Stop YouTube", tint = HirayaTextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            val embedHtml = remember(safeVideoId) {
                """
                <!DOCTYPE html>
                <html>
                  <body style="margin:0;padding:0;background:#000;">
                    <iframe
                      width="100%"
                      height="100%"
                      style="border:0;position:fixed;inset:0;width:100%;height:100%;"
                      src="https://www.youtube.com/embed/$safeVideoId?autoplay=1&playsinline=1&rel=0"
                      allow="autoplay; encrypted-media; picture-in-picture"
                      allowfullscreen>
                    </iframe>
                  </body>
                </html>
                """.trimIndent()
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "utf-8", null)
                        tag = safeVideoId
                    }
                },
                update = { webView ->
                    if (webView.tag != safeVideoId) {
                        webView.tag = safeVideoId
                        webView.loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "utf-8", null)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            )
        }
    }
}
