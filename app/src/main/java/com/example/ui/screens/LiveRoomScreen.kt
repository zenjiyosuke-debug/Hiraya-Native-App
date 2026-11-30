package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.LiveKitStatus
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
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaPkBlue
import com.example.ui.theme.HirayaPkPink
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay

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
    onNavigateToRoom: (LiveRoom) -> Unit = {}
) {
    BackHandler(onBack = onMinimize)

    val context = LocalContext.current
    val isHost = room.hostUid == account.uid
    val canManageYouTube = isHost || account.uid in room.adminIds
    val mySeat = seats.firstOrNull { it.uid == account.uid }
    val canPublishLive = isHost || mySeat != null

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
    var showViewersSheet by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showTasksSheet by remember { mutableStateOf(false) }
    var showPkDialog by remember { mutableStateOf(false) }
    var showYouTubeSheet by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showStickersSheet by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var activeRankingTab by remember { mutableStateOf<LiveRankTab?>(null) }
    var inspectedEvent by remember { mutableStateOf<HirayaEvent?>(null) }
    var isFullscreenStage by remember { mutableStateOf(false) }
    var youtubeQuery by remember { mutableStateOf("") }
    var bannerGiftMessage by remember { mutableStateOf<LiveRoomMessage?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(room.id) {
        while (true) {
            delay(60_000L)
            onRecordWatchMinute()
        }
    }

    LaunchedEffect(room.id, isHost, mySeat?.seatIndex) {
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
        it.id == room.pkBattleId || (it.status in setOf("pending", "active") && (it.challengerRoomId == room.id || it.opponentRoomId == room.id))
    }

    val topSupporters = remember(room.id, giftTransactions, members, viewers) {
        computeRoomSupporters(room.id, giftTransactions, members, viewers)
    }
    val hostMember = remember(members, room.hostUid) {
        members.firstOrNull { it.uid == room.hostUid }
    }

    val chatScroll = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            chatScroll.animateScrollToItem(messages.lastIndex)
        }
    }

    val toggleMicAction = {
        micEnabled = !micEnabled
        if (mySeat != null) {
            onToggleSeatMedia(room.id, mySeat, cameraEnabled, micEnabled)
        }
    }

    val toggleCameraAction = {
        if (!hasCameraPermission) {
            camPermLauncher.launch(Manifest.permission.CAMERA)
        } else {
            cameraEnabled = !cameraEnabled
            if (mySeat != null) {
                onToggleSeatMedia(room.id, mySeat, cameraEnabled, micEnabled)
            }
        }
    }

    val flipCameraAction = {
        useFrontCamera = !useFrontCamera
        if (liveKitStatus == LiveKitStatus.CONNECTED) {
            onSwitchLiveKitCamera()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(HirayaVoid)) {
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

        // 2. Foreground Live Stage Overlay Column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactLiveHostHeader(
                room = room,
                isHost = isHost,
                isHostSpeaking = room.hostUid in activeSpeakerUids,
                hostVerified = hostMember?.isVerifiedBadge == true,
                viewers = viewers,
                topSupporters = topSupporters,
                dailyTask = dailyTask,
                localHeartBonus = localHeartBonus,
                liveKitStatus = liveKitStatus,
                isFullscreen = isFullscreenStage,
                onToggleFullscreen = { isFullscreenStage = !isFullscreenStage },
                onOpenMenu = { showMenuSheet = true },
                onOpenRanking = { activeRankingTab = LiveRankTab.ROOM },
                onOpenRichRank = { activeRankingTab = LiveRankTab.RICH },
                onOpenTasks = { showTasksSheet = true },
                onOpenViewers = { showViewersSheet = true },
                onMinimize = onMinimize,
                onCloseOrExit = { if (isHost) onEndRoom(room.id) else onLeave() }
            )

            if (!liveKitMessage.isNullOrBlank() && liveKitStatus != LiveKitStatus.CONNECTED) {
                Text(
                    text = liveKitMessage,
                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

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
                    liveKitStatus = liveKitStatus,
                    liveKitTracks = liveKitTracks,
                    activeSpeakerUids = activeSpeakerUids,
                    hostCameraEnabled = cameraEnabled,
                    hostMicEnabled = micEnabled,
                    hasCameraPermission = hasCameraPermission,
                    useFrontCamera = useFrontCamera,
                    filterId = filterId,
                    fillLightMode = fillLightMode,
                    hostLevel = hostMember?.userLevel ?: account.userLevel,
                    onInitLiveKitRenderer = onInitLiveKitRenderer,
                    onToggleSeatLock = onToggleSeatLock,
                    onJoinSeat = onJoinSeat,
                    onLeaveSeat = onLeaveSeat,
                    modifier = if (room.typeEnum.isVoiceOnly) Modifier.padding(horizontal = 10.dp) else Modifier
                )
            } else {
                Spacer(Modifier.weight(0.55f))
            }

            // Lower Split: Chat Feed (Left) + Hearts & Mini Event Card (Right)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveChatMessageList(
                    room = room,
                    messages = messages,
                    viewers = viewers,
                    members = members,
                    topSupporters = topSupporters,
                    chatScroll = chatScroll,
                    modifier = Modifier.weight(1f)
                )

                if (!isComposerExpanded) {
                    val isPartyStage = room.typeEnum == LiveRoomType.MULTI_GUEST || room.typeEnum == LiveRoomType.VOICE
                    LiveRightFloatingRail(
                        isHost = isHost,
                        heartBurstNonce = heartBurstNonce,
                        events = events,
                        showEventCard = !isPartyStage,
                        onTapHeart = {
                            heartBurstNonce += 1
                            localHeartBonus += 1
                        },
                        onTapEvent = { inspectedEvent = it }
                    )
                }
            }

            // Collapsed Say Hi... or Expanded Composer Toolbar
            Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                LiveBottomInputToolbar(
                    room = room,
                    isHost = isHost,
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
                        onRequestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video")
                    },
                    onOpenGift = { showGiftSheet = true }
                )
            }
        }
    }

    // MODALS & SHEETS
    if (showGiftSheet) {
        GiftPickerSheet(
            recipientName = room.hostName,
            walletBalance = walletBalance,
            onDismiss = { showGiftSheet = false },
            onSendGift = { gift, qty ->
                showGiftSheet = false
                onSendGift(room.hostUid, gift, qty, room.id, room.pkBattleId)
            },
            onOpenRecharge = {
                showGiftSheet = false
                onMinimize()
                onOpenRecharge()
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
            onDismiss = { activeRankingTab = null },
            onNavigateToRoom = onNavigateToRoom,
            onOpenGift = { showGiftSheet = true }
        )
    }

    if (showMenuSheet) {
        ThreeLineMenuBottomSheet(
            room = room,
            isHost = isHost,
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
            onOpenTasks = { showTasksSheet = true },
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
            seats = seats,
            seatRequests = seatRequests,
            onToggleSeatLock = onToggleSeatLock,
            onUpdateSeatCount = onUpdateSeatCount,
            onDismiss = { showRequestsSheet = false }
        )
    }

    if (showTasksSheet) {
        LiveDailyTasksSheet(room = room, dailyTask = dailyTask, onDismiss = { showTasksSheet = false })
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
