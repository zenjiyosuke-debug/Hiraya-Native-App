package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.core.LiveKitStatus
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveRoomYouTubeState
import com.example.data.model.LiveSeatRequest
import com.example.data.model.PkBattle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.UserAccount
import com.example.data.model.VirtualGiftItem
import com.example.data.repository.YouTubeSearchResult
import com.example.ui.components.GiftPickerSheet
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaPkBlue
import com.example.ui.theme.HirayaPkPink
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay

@Composable
fun LiveSetupStudioScreen(
    account: UserAccount,
    initialRoomType: LiveRoomType,
    isBusy: Boolean,
    onBack: () -> Unit,
    onGoLive: (
        title: String,
        roomType: LiveRoomType,
        maxSeats: Int,
        accessMode: String,
        category: String,
        coverUri: Uri?,
        setupConfig: LiveRoomSetupConfig
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(initialRoomType) }
    var title by remember { mutableStateOf("${account.displayName}'s HIRAYA Stage") }
    var seatCount by remember { mutableIntStateOf(initialRoomType.defaultMaxSeats.coerceAtLeast(6)) }
    var accessMode by remember { mutableStateOf("public") }
    var category by remember { mutableStateOf("Chat") }
    var themeId by remember { mutableStateOf("twilight") }
    var audioLayout by remember { mutableStateOf("audio_9_standard") }
    var micDecorId by remember { mutableStateOf("plus") }
    var voiceWaveId by remember { mutableStateOf("violet_pulse") }
    var selectedGame by remember { mutableStateOf(HirayaCatalogs.GAMES_LIST.first()) }
    var announcement by remember { mutableStateOf("Welcome ka-HIRAYA! Drop a gift & chill.") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) coverUri = uri }

    val launchStart = {
        val seats = when (selectedType) {
            LiveRoomType.STANDARD_LIVE, LiveRoomType.CAMERA, LiveRoomType.GAME_LIVE -> 0
            else -> seatCount.coerceIn(4, 12)
        }
        onGoLive(
            title,
            selectedType,
            seats,
            accessMode,
            if (selectedType == LiveRoomType.GAME_LIVE) "Gaming" else category,
            coverUri,
            LiveRoomSetupConfig(
                themeId = themeId,
                backgroundId = "theme_$themeId",
                multiGuestLayout = if (selectedType == LiveRoomType.MULTI_GUEST) "asymmetric" else "equal",
                audioLayout = audioLayout,
                micDecorId = micDecorId,
                voiceWaveId = voiceWaveId,
                announcement = announcement,
                selectedGame = if (selectedType == LiveRoomType.GAME_LIVE) selectedGame else ""
            )
        )
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        launchStart()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("live_setup_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = HirayaTextPrimary)
            }
            Text("Go Live Studio", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Room Format", style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(
                    LiveRoomType.STANDARD_LIVE,
                    LiveRoomType.MULTI_GUEST,
                    LiveRoomType.VOICE,
                    LiveRoomType.VIDEO,
                    LiveRoomType.GAME_LIVE
                )
                items(options) { t ->
                    val selected = t == selectedType
                    Surface(
                        modifier = Modifier
                            .height(42.dp)
                            .clickable {
                                selectedType = t
                                if (t.defaultMaxSeats > 0) seatCount = t.defaultMaxSeats
                            }
                            .testTag("setup_type_${t.value}"),
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(t.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Room Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_room_title")
            )

            OutlinedTextField(
                value = announcement,
                onValueChange = { announcement = it },
                label = { Text("Room Welcome / Notice") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Cover photo picker
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clickable {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("setup_cover_picker"),
                color = HirayaSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HirayaBorder)
            ) {
                if (coverUri != null) {
                    AsyncImage(
                        model = coverUri,
                        contentDescription = "Room Cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = HirayaGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Optional Custom Cover Photo", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (selectedType.isParty) {
                Text("Seat Capacity", style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 9, 12).forEach { count ->
                        val selected = seatCount == count
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clickable { seatCount = count },
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$count Seats", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (selectedType == LiveRoomType.GAME_LIVE) {
                Text("Featured Game", style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HirayaCatalogs.GAMES_LIST) { g ->
                        val selected = selectedGame == g
                        Surface(
                            modifier = Modifier.clickable { selectedGame = g },
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp), tint = HirayaGold)
                                Text(g, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Text("Stage Theme", style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(HirayaCatalogs.LIVE_THEMES, key = { it.id }) { preset ->
                    val selected = themeId == preset.id
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .clickable { themeId = preset.id },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HirayaImage(
                            urlOrKey = preset.drawableKey,
                            contentDescription = preset.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) HirayaGold else HirayaBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) HirayaGold else HirayaTextSecondary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("public" to "Public Stage", "private" to "Private Room").forEach { (mode, label) ->
                    val selected = accessMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clickable { accessMode = mode },
                        color = if (selected) Color(0xFF2E1E4F) else HirayaSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        Surface(
            color = HirayaObsidian,
            border = BorderStroke(0.5.dp, HirayaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            HirayaGradientButton(
                text = "Start Live Broadcast",
                isLoading = isBusy,
                onClick = {
                    val needed = mutableListOf<String>()
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        needed += Manifest.permission.RECORD_AUDIO
                    }
                    if (!selectedType.isVoiceOnly &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                    ) {
                        needed += Manifest.permission.CAMERA
                    }
                    if (needed.isNotEmpty()) {
                        mediaPermLauncher.launch(needed.toTypedArray())
                    } else {
                        launchStart()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("start_broadcast_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    onRecordWatchMinute: () -> Unit
) {
    BackHandler(onBack = onMinimize)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isHost = room.hostUid == account.uid
    val canManageYouTube = isHost || account.uid in room.adminIds
    val mySeat = seats.firstOrNull { it.uid == account.uid }
    val canPublishLive = isHost || mySeat != null

    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraEnabled by remember { mutableStateOf(!room.typeEnum.isVoiceOnly) }
    var micEnabled by remember { mutableStateOf(true) }
    var chatInput by remember { mutableStateOf("") }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showTasksSheet by remember { mutableStateOf(false) }
    var showPkDialog by remember { mutableStateOf(false) }
    var showYouTubeSheet by remember { mutableStateOf(false) }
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

    val activePk = pkBattles.firstOrNull {
        it.id == room.pkBattleId || (it.status in setOf("pending", "active") && (it.challengerRoomId == room.id || it.opponentRoomId == room.id))
    }

    val chatScroll = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            chatScroll.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(HirayaVoid)) {
        // Stage background theme or cover
        val themeKey = room.setupConfig?.themeId ?: "twilight"
        HirayaImage(
            urlOrKey = themeKey,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Black.copy(0.75f))))
        )

        val hostVideoTrack = liveKitTracks[room.hostUid]
        if (!room.typeEnum.isVoiceOnly && hostVideoTrack != null && liveKitStatus == LiveKitStatus.CONNECTED) {
            LiveKitVideoRendererView(
                track = hostVideoTrack,
                onInitRenderer = onInitLiveKitRenderer,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(0.42f), Color.Transparent, Color.Black.copy(0.85f))))
            )
        } else if ((isHost || mySeat?.isCameraOn == true) && !room.typeEnum.isVoiceOnly && cameraEnabled && hasCameraPermission && liveKitStatus == LiveKitStatus.FALLBACK_LOCAL) {
            // CameraX fallback when LiveKit backend is not configured
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(room.id) {
                onDispose {
                    runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Transparent, Color.Black.copy(0.85f))))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Stage Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HirayaBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HirayaAvatar(room.hostAvatar, room.hostName, size = 34.dp, isOnline = true)
                        Column {
                            Text(
                                text = room.hostName,
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                                maxLines = 1
                            )
                            Text(
                                text = "\uD83D\uDC8E ${room.diamondScore} · \uD83D\uDD25 ${room.heatScore}",
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        modifier = Modifier.clickable { showViewersSheet = true },
                        color = Color.Black.copy(0.55f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.People, contentDescription = "Viewers", tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(viewers.size.coerceAtLeast(1).toString(), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.Black.copy(0.55f), CircleShape)
                            .testTag("live_minimize_button")
                    ) {
                        Icon(Icons.Rounded.Minimize, contentDescription = "Minimize Room", tint = Color.White)
                    }

                    IconButton(
                        onClick = { if (isHost) onEndRoom(room.id) else onLeave() },
                        modifier = Modifier
                            .size(40.dp)
                            .background(HirayaCrimson.copy(0.8f), CircleShape)
                            .testTag("live_exit_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isHost) "End Room" else "Leave Room", tint = Color.White)
                    }
                }
            }

            // Room title + quick action pills + LiveKit indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveBadge(room.typeEnum.label.uppercase())
                    Surface(
                        color = when (liveKitStatus) {
                            LiveKitStatus.CONNECTED -> HirayaEmerald.copy(alpha = 0.22f)
                            LiveKitStatus.CONNECTING -> HirayaGold.copy(alpha = 0.22f)
                            LiveKitStatus.ERROR -> HirayaCrimson.copy(alpha = 0.22f)
                            else -> Color.Black.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            0.75.dp,
                            when (liveKitStatus) {
                                LiveKitStatus.CONNECTED -> HirayaEmerald
                                LiveKitStatus.CONNECTING -> HirayaGold
                                LiveKitStatus.ERROR -> HirayaCrimson
                                else -> HirayaBorder
                            }
                        )
                    ) {
                        Text(
                            text = when (liveKitStatus) {
                                LiveKitStatus.CONNECTED -> "LiveKit HD"
                                LiveKitStatus.CONNECTING -> "Syncing..."
                                LiveKitStatus.FALLBACK_LOCAL -> "Local Stage"
                                LiveKitStatus.ERROR -> "Reconnecting"
                                LiveKitStatus.IDLE -> "Stage"
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = when (liveKitStatus) {
                                    LiveKitStatus.CONNECTED -> HirayaEmerald
                                    LiveKitStatus.CONNECTING -> HirayaGold
                                    else -> Color.White
                                }
                            )
                        )
                    }
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (canManageYouTube) {
                        Surface(
                            modifier = Modifier
                                .clickable { showYouTubeSheet = true }
                                .testTag("live_youtube_button"),
                            color = Color(0xFF45121B),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch Together", tint = Color(0xFFFF6B81), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("YouTube", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.clickable { showTasksSheet = true },
                        color = Color(0xFF281948),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tasks", style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                        }
                    }
                    if (isHost) {
                        Surface(
                            modifier = Modifier.clickable { showPkDialog = true },
                            color = Color(0xFF42152E),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PK", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                            }
                        }
                    }
                }
            }

            if (!liveKitMessage.isNullOrBlank() && liveKitStatus != LiveKitStatus.CONNECTED) {
                Text(
                    text = liveKitMessage,
                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Gift Celebration Overlay Banner
            AnimatedVisibility(
                visible = bannerGiftMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                bannerGiftMessage?.let { giftMsg ->
                    Surface(
                        color = Color(0xFF51175B).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HirayaGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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

            // Watch Together Synchronized YouTube Player Card
            room.youtubeVideo?.takeIf { it.videoId.isNotBlank() }?.let { yt ->
                YouTubeWatchTogetherCard(
                    yt = yt,
                    canManage = canManageYouTube,
                    onStop = { onStopYouTube(room.id) }
                )
            }

            // Active or Pending PK Scoreboard
            if (activePk != null) {
                Surface(
                    color = Color.Black.copy(0.65f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(0.55f)),
                    modifier = Modifier.fillMaxWidth()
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

            // Multi-Guest / Voice Seat Grid if maxSeats > 0 (0-indexed to match Firestore rules)
            if (room.maxSeats > 0) {
                val cols = if (room.maxSeats >= 9) 4 else 3
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (room.maxSeats >= 9) 250.dp else 185.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((0 until room.maxSeats).toList()) { seatIdx ->
                        val occupant = seats.firstOrNull { it.seatIndex == seatIdx }
                        val isLocked = seatIdx in room.lockedSeats
                        val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
                        val guestTrack = occupant?.uid?.let { liveKitTracks[it] }
                        Surface(
                            modifier = Modifier
                                .aspectRatio(0.95f)
                                .clickable {
                                    when {
                                        isHost -> onToggleSeatLock(room, seatIdx)
                                        occupant?.uid == account.uid -> onLeaveSeat(room.id, seatIdx)
                                        occupant == null && !isLocked -> onJoinSeat(room, seatIdx, !room.typeEnum.isVoiceOnly)
                                    }
                                },
                            color = Color.Black.copy(alpha = 0.48f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSpeaking) 2.dp else 1.dp,
                                color = when {
                                    isSpeaking -> HirayaEmerald
                                    occupant != null -> HirayaVioletSoft
                                    isLocked -> HirayaCrimson.copy(alpha = 0.5f)
                                    else -> HirayaBorder
                                }
                            )
                        ) {
                            if (occupant != null && !room.typeEnum.isVoiceOnly && occupant.isCameraOn && guestTrack != null && liveKitStatus == LiveKitStatus.CONNECTED) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    LiveKitVideoRendererView(
                                        track = guestTrack,
                                        onInitRenderer = onInitLiveKitRenderer,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = occupant.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (occupant.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                            contentDescription = null,
                                            tint = if (occupant.isMicOn) HirayaEmerald else HirayaCrimson,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (occupant != null) {
                                        HirayaAvatar(
                                            imageUrl = occupant.avatarUrl,
                                            displayName = occupant.displayName,
                                            size = 44.dp,
                                            isOnline = occupant.isMicOn || isSpeaking
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = occupant.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = if (occupant.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                            contentDescription = null,
                                            tint = if (occupant.isMicOn) HirayaEmerald else HirayaCrimson,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = if (isLocked) HirayaCrimson else HirayaGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (isLocked) "Locked" else "Seat ${seatIdx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(0.55f))
            }

            // Live Room Chat Stream
            LazyColumn(
                state = chatScroll,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Surface(
                        color = if (msg.type == "gift") Color(0xFF471A49).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (msg.type == "gift") HirayaGold else HirayaVioletSoft
                                )
                            )
                            Text(
                                text = "${msg.giftIcon} ${msg.text}".trim(),
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White)
                            )
                        }
                    }
                }
            }

            // Bottom Stage Control Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    placeholder = { Text("Say something...", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_chat_input")
                )

                IconButton(
                    onClick = {
                        if (chatInput.isNotBlank()) {
                            onSendChat(room.id, chatInput)
                            chatInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(HirayaViolet, CircleShape)
                        .testTag("live_send_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send chat", tint = Color.White)
                }

                if (isHost || mySeat != null) {
                    IconButton(
                        onClick = {
                            micEnabled = !micEnabled
                            if (mySeat != null) {
                                onToggleSeatMedia(room.id, mySeat, cameraEnabled, micEnabled)
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .background(Color.Black.copy(0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = "Toggle Mic",
                            tint = if (micEnabled) HirayaEmerald else HirayaCrimson
                        )
                    }
                    if (!room.typeEnum.isVoiceOnly) {
                        IconButton(
                            onClick = {
                                if (!hasCameraPermission) {
                                    camPermLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    cameraEnabled = !cameraEnabled
                                    if (mySeat != null) {
                                        onToggleSeatMedia(room.id, mySeat, cameraEnabled, micEnabled)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "Toggle Camera",
                                tint = if (cameraEnabled) Color.White else HirayaCrimson
                            )
                        }
                        if (cameraEnabled && hasCameraPermission) {
                            IconButton(
                                onClick = {
                                    useFrontCamera = !useFrontCamera
                                    if (liveKitStatus == LiveKitStatus.CONNECTED) {
                                        onSwitchLiveKitCamera()
                                    }
                                },
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(Color.Black.copy(0.6f), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Cameraswitch, contentDescription = "Flip camera", tint = Color.White)
                            }
                        }
                    }
                    if (isHost && room.maxSeats > 0) {
                        IconButton(
                            onClick = { showRequestsSheet = true },
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(0.6f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Seat Requests", tint = HirayaGold)
                        }
                    }
                } else {
                    if (room.maxSeats > 0) {
                        Button(
                            onClick = { onRequestSeat(room.id, if (room.typeEnum.isVoiceOnly) "voice" else "video") },
                            colors = ButtonDefaults.buttonColors(containerColor = HirayaSurface)
                        ) {
                            Text("Join", fontSize = 12.sp)
                        }
                    }
                    IconButton(
                        onClick = { showGiftSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Brush.linearGradient(listOf(HirayaGold, HirayaMagenta)), CircleShape)
                            .testTag("live_gift_button")
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = "Send Gift", tint = Color.White)
                    }
                }
            }
        }
    }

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

    if (showViewersSheet) {
        ModalBottomSheet(onDismissRequest = { showViewersSheet = false }, containerColor = HirayaObsidian) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Room Viewers (${viewers.size})", style = MaterialTheme.typography.titleLarge)
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(viewers, key = { it.uid }) { v ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HirayaAvatar(v.avatarUrl, v.displayName, size = 40.dp, role = v.familyRole, isOnline = true)
                            Column {
                                Text(v.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("Lv.${v.userLevel} · VIP ${v.vipLevel}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRequestsSheet) {
        ModalBottomSheet(onDismissRequest = { showRequestsSheet = false }, containerColor = HirayaObsidian) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Seat Requests (${seatRequests.size})", style = MaterialTheme.typography.titleLarge)
                if (seatRequests.isEmpty()) {
                    Text("No pending guest requests.", style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted))
                } else {
                    seatRequests.forEach { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HirayaAvatar(req.avatarUrl, req.displayName, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("Requested ${req.requestMode} seat", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showTasksSheet) {
        ModalBottomSheet(onDismissRequest = { showTasksSheet = false }, containerColor = HirayaObsidian) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Daily Room Tasks", style = MaterialTheme.typography.titleLarge)
                val task = dailyTask ?: RoomDailyTaskDoc(roomId = room.id)
                NeonBorderCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Beans Received Today: ${task.beansReceived}", style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold))
                        Text("Unique Givers: ${task.uniqueGiversCount}", style = MaterialTheme.typography.bodySmall)
                        Text("Unique Guests: ${task.uniqueGuestsCount}", style = MaterialTheme.typography.bodySmall)
                        Text("Hearts Sent: ${task.heartCount}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showPkDialog) {
        val candidates = otherLiveRooms.filter { it.id != room.id && it.hostUid != account.uid }
        AlertDialog(
            onDismissRequest = { showPkDialog = false },
            containerColor = HirayaObsidian,
            title = { Text("Challenge Room to PK Battle") },
            text = {
                if (candidates.isEmpty()) {
                    Text("No other live rooms are currently open to challenge.")
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.id }) { target ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showPkDialog = false
                                        onCreatePkChallenge(room.id, target)
                                    },
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HirayaAvatar(target.hostAvatar, target.hostName, size = 36.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(target.hostName, style = MaterialTheme.typography.titleSmall)
                                        Text(target.title, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary), maxLines = 1)
                                    }
                                    Text("Challenge", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPkDialog = false }) { Text("Close") }
            }
        )
    }

    if (showYouTubeSheet) {
        ModalBottomSheet(onDismissRequest = { showYouTubeSheet = false }, containerColor = HirayaObsidian) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Watch Together (YouTube)", style = MaterialTheme.typography.titleLarge)
                    if (room.youtubeVideo != null) {
                        TextButton(onClick = {
                            onStopYouTube(room.id)
                            showYouTubeSheet = false
                        }) {
                            Text("Stop Current", color = HirayaCrimson)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = youtubeQuery,
                        onValueChange = { youtubeQuery = it },
                        placeholder = { Text("Search music videos, karaoke, OPM...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("youtube_search_input")
                    )
                    IconButton(
                        onClick = {
                            if (youtubeQuery.isNotBlank()) onSearchYouTube(youtubeQuery)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(HirayaViolet, CircleShape)
                            .testTag("youtube_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search YouTube", tint = Color.White)
                    }
                }

                if (isSearchingYoutube) {
                    Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = HirayaGold)
                    }
                } else if (youtubeResults.isEmpty()) {
                    Text(
                        "Search YouTube to play a synchronized video for everyone in this room.",
                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(youtubeResults, key = { it.videoId }) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onStartYouTube(room.id, item)
                                        showYouTubeSheet = false
                                    },
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(88.dp)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.channelTitle,
                                            style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary),
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = "Play", tint = HirayaGold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LiveKitVideoRendererView(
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
