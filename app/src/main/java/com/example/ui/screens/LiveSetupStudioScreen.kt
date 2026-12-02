package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.core.PermissionUtils
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.HirayaEvent
import com.example.data.model.HostInitialLiveMedia
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomType
import com.example.data.model.UserAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaLiveCtaCyanDeep
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaRose
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft

private enum class StudioToolSheet {
    SEATS,
    THEME,
    BEAUTY,
    MAGIC,
    SETTINGS,
    MIXER,
    ANNOUNCEMENT,
    EVENTS,
    GAMES,
    CREATOR_CENTER
}

private val DEFAULT_LIVE_HASHTAGS = listOf(
    "Single",
    "LFTop1",
    "LateNight",
    "MusicJam",
    "Philippines",
    "ChillVibes",
    "Friends",
    "Squad"
)

private val SETUP_CATEGORY_CHIPS = listOf(
    "Chat" to "Just Chatting",
    "Dating" to "Dating",
    "Games" to "Gaming",
    "Interests" to "Interests",
    "Emotional" to "Emotional"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveSetupStudioScreen(
    account: UserAccount,
    initialRoomType: LiveRoomType,
    isBusy: Boolean,
    events: List<HirayaEvent> = HirayaCatalogs.DEFAULT_EVENTS,
    onBack: () -> Unit,
    onGoLive: (
        title: String,
        roomType: LiveRoomType,
        maxSeats: Int,
        accessMode: String,
        category: String,
        coverUri: Uri?,
        setupConfig: LiveRoomSetupConfig,
        initialMedia: HostInitialLiveMedia
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedType by remember {
        mutableStateOf(
            when (initialRoomType) {
                LiveRoomType.VIDEO, LiveRoomType.MULTI_GUEST -> LiveRoomType.MULTI_GUEST
                LiveRoomType.CAMERA, LiveRoomType.STANDARD_LIVE -> LiveRoomType.STANDARD_LIVE
                else -> initialRoomType
            }
        )
    }
    var title by remember {
        mutableStateOf(
            if (initialRoomType == LiveRoomType.STANDARD_LIVE || initialRoomType == LiveRoomType.CAMERA) ""
            else "${account.displayName}'s HIRAYA Stage"
        )
    }
    var hasEditedTitle by remember { mutableStateOf(false) }
    var isLiveToolsExpanded by remember { mutableStateOf(false) }
    var seatCount by remember {
        mutableIntStateOf(
            when (initialRoomType) {
                LiveRoomType.MULTI_GUEST, LiveRoomType.VIDEO -> 3
                LiveRoomType.VOICE -> 8
                else -> initialRoomType.defaultMaxSeats.takeIf { it > 0 } ?: 5
            }
        )
    }
    var multiGuestLayout by remember { mutableStateOf("asymmetric") }
    var audioLayout by remember { mutableStateOf("audio_9_standard") }
    var accessMode by remember { mutableStateOf("public") }
    var seatJoinMode by remember { mutableStateOf("open") }
    var category by remember { mutableStateOf("Emotional") }
    var themeId by remember { mutableStateOf("mysterious") }
    var backgroundId by remember { mutableStateOf("theme_mysterious") }
    var partnerSeatStyle by remember { mutableStateOf("none") }
    var micDecorId by remember { mutableStateOf("heart") }
    var voiceWaveId by remember { mutableStateOf("violet_pulse") }
    var selectedGame by remember { mutableStateOf(HirayaCatalogs.GAMES_LIST.first()) }
    var announcement by remember { mutableStateOf("") }
    var selectedHashtags by remember { mutableStateOf(listOf("Philippines")) }
    var hashtagsExpanded by remember { mutableStateOf(false) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }

    var previewCamOn by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var filterId by remember { mutableStateOf("none") }
    var fillLightMode by remember { mutableStateOf("off") }
    var effectId by remember { mutableStateOf("none") }
    var gamePlatform by remember { mutableStateOf("phone") }
    var themeSheetTab by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<StudioToolSheet?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(PermissionUtils.hasPermission(context, Manifest.permission.CAMERA))
    }
    var hasAudioPermission by remember {
        mutableStateOf(PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO))
    }
    var deniedCameraExplicitly by remember { mutableStateOf(false) }
    var deniedAudioExplicitly by remember { mutableStateOf(false) }
    var promptedInitialMedia by remember { mutableStateOf(false) }
    var showMissingMicDialog by remember { mutableStateOf(false) }
    var showMissingCamDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val camNow = PermissionUtils.hasPermission(context, Manifest.permission.CAMERA)
                val micNow = PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO)
                hasCameraPermission = camNow
                hasAudioPermission = micNow
                if (camNow) deniedCameraExplicitly = false
                if (micNow) deniedAudioExplicitly = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            deniedCameraExplicitly = false
            previewCamOn = true
        } else {
            deniedCameraExplicitly = true
        }
    }

    val initialMediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val camNow = result[Manifest.permission.CAMERA]
            ?: PermissionUtils.hasPermission(context, Manifest.permission.CAMERA)
        val micNow = result[Manifest.permission.RECORD_AUDIO]
            ?: PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO)
        hasCameraPermission = camNow
        hasAudioPermission = micNow
        if (!camNow && result.containsKey(Manifest.permission.CAMERA)) deniedCameraExplicitly = true
        if (!micNow && result.containsKey(Manifest.permission.RECORD_AUDIO)) deniedAudioExplicitly = true
    }

    LaunchedEffect(selectedType) {
        if (!promptedInitialMedia) {
            promptedInitialMedia = true
            val missing = buildList {
                if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
                if (!selectedType.isVoiceOnly && !hasCameraPermission) add(Manifest.permission.CAMERA)
            }
            if (missing.isNotEmpty()) {
                initialMediaPermLauncher.launch(missing.toTypedArray())
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) coverUri = uri }

    val launchStart = {
        val seats = when (selectedType) {
            LiveRoomType.STANDARD_LIVE, LiveRoomType.CAMERA, LiveRoomType.GAME_LIVE -> 0
            LiveRoomType.VOICE -> if (seatCount >= 11) 11 else 8
            else -> seatCount.coerceIn(3, 11)
        }
        val finalTitle = title.trim().ifBlank { "${account.displayName}'s HIRAYA Stage" }
        val resolvedBg = backgroundId.ifBlank {
            HirayaCatalogs.LIVE_THEMES.firstOrNull { it.id == themeId }?.drawableKey ?: "home_bg"
        }
        onGoLive(
            finalTitle,
            selectedType,
            seats,
            accessMode,
            if (selectedType == LiveRoomType.GAME_LIVE) "Gaming" else category,
            coverUri,
            LiveRoomSetupConfig(
                themeId = themeId,
                backgroundId = resolvedBg,
                multiGuestLayout = multiGuestLayout,
                audioLayout = audioLayout,
                micDecorId = micDecorId,
                voiceWaveId = voiceWaveId,
                seatJoinMode = seatJoinMode,
                announcement = announcement.trim(),
                hashtags = if (selectedType == LiveRoomType.STANDARD_LIVE) selectedHashtags else emptyList(),
                selectedGame = if (selectedType == LiveRoomType.GAME_LIVE) selectedGame else ""
            ).withThemeAndPartner(themeId, partnerSeatStyle),
            HostInitialLiveMedia(
                cameraEnabled = previewCamOn && hasCameraPermission && !selectedType.isVoiceOnly,
                micEnabled = hasAudioPermission,
                useFrontCamera = useFrontCamera,
                filterId = filterId,
                fillLightMode = fillLightMode,
                effectId = effectId
            )
        )
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val camGranted = result[Manifest.permission.CAMERA]
            ?: PermissionUtils.hasPermission(context, Manifest.permission.CAMERA)
        val micGranted = result[Manifest.permission.RECORD_AUDIO]
            ?: PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO)
        hasCameraPermission = camGranted
        hasAudioPermission = micGranted
        if (!camGranted && result.containsKey(Manifest.permission.CAMERA)) deniedCameraExplicitly = true
        if (!micGranted && result.containsKey(Manifest.permission.RECORD_AUDIO)) deniedAudioExplicitly = true

        when {
            !micGranted -> showMissingMicDialog = true
            !selectedType.isVoiceOnly && !camGranted -> showMissingCamDialog = true
            else -> launchStart()
        }
    }

    val activeEvents = remember(events) {
        events.filter { it.active }.ifEmpty { HirayaCatalogs.DEFAULT_EVENTS }
    }
    var selectedEventTitle by remember(activeEvents) {
        mutableStateOf(activeEvents.firstOrNull()?.title ?: "Lucky Star Festival")
    }

    val isSoloLiveMode = selectedType == LiveRoomType.STANDARD_LIVE || selectedType == LiveRoomType.CAMERA

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0E091A))) {
        // 1. FULLSCREEN ADAPTIVE HIRAYA BACKGROUND STAGE
        if (isSoloLiveMode) {
            LiveCameraPreviewSurface(
                useFrontCamera = useFrontCamera,
                cameraEnabled = previewCamOn,
                hasCameraPermission = hasCameraPermission,
                filterId = filterId,
                fillLightMode = fillLightMode,
                effectId = effectId,
                onRequestCameraPermission = {
                    if (deniedCameraExplicitly) PermissionUtils.openAppSettings(context)
                    else camPermLauncher.launch(Manifest.permission.CAMERA)
                },
                modifier = Modifier.fillMaxSize()
            )
            // Subtle top & bottom scrims matching reference Solo LIVE screenshots
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
            )
        } else {
            if (coverUri != null) {
                AsyncImage(
                    model = coverUri,
                    contentDescription = "Stage backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                HirayaImage(
                    urlOrKey = backgroundId.ifBlank { themeId.ifBlank { "home_bg" } },
                    contentDescription = "Stage backdrop",
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0E091A).copy(alpha = 0.45f),
                                Color(0xFF0E091A).copy(alpha = 0.25f),
                                Color(0xFF0A0614).copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            if (selectedType != LiveRoomType.GAME_LIVE && effectId != "none") {
                StageEffectOverlayLayer(effectId = effectId, modifier = Modifier.fillMaxSize())
            }

            // Bottom vignette gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.88f))))
            )
        }

        // 2. FOREGROUND STUDIO STRUCTURE (Top overlay, center stage preview, bottom dock)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.statusBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Top)
                    )
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(top = 6.dp, bottom = 4.dp)
        ) {
            // Top bar: clean right-aligned X close icon matching reference video
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("live_setup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Live Setup",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (isSoloLiveMode) {
                // Solo LIVE translucent top card matching screenshot (`Change cover` + `Add a title to chat` + bottom line)
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    .testTag("setup_cover_picker")
                            ) {
                                if (coverUri != null) {
                                    AsyncImage(
                                        model = coverUri,
                                        contentDescription = "Room Cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    HirayaImage(
                                        urlOrKey = account.profilePicture.ifBlank { themeId },
                                        contentDescription = "Room Cover",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.56f))
                                        .padding(horizontal = 3.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Change cover",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 4.dp)
                            ) {
                                BasicTextField(
                                    value = title,
                                    onValueChange = {
                                        if (it.length <= 60) {
                                            title = it
                                            hasEditedTitle = true
                                        }
                                    },
                                    maxLines = 2,
                                    cursorBrush = SolidColor(HirayaLiveCtaCyan),
                                    textStyle = TextStyle(
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    decorationBox = { inner ->
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            if (title.isEmpty()) {
                                                Text(
                                                    text = "Add a title to chat",
                                                    color = Color.White.copy(alpha = 0.56f),
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_room_title")
                                )
                            }

                            if (accessMode == "private") {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Private room",
                                    tint = HirayaGold,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f), thickness = 0.8.dp)
                    }
                }

                // Open fullscreen camera stage area
                Spacer(Modifier.weight(1f))
            } else {
            // Room Setup Header Row (Cover + Title + Announcement)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Square Cover Upload Thumbnail
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                        .clickable {
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("setup_cover_picker")
                ) {
                    if (coverUri != null) {
                        AsyncImage(
                            model = coverUri,
                            contentDescription = "Room Cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        HirayaImage(
                            urlOrKey = account.profilePicture.ifBlank { themeId },
                            contentDescription = "Room Cover",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.58f))
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Change cover",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Title Input + Mode-Specific Sub-row
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BasicTextField(
                            value = title,
                            onValueChange = {
                                if (it.length <= 60) {
                                    title = it
                                    hasEditedTitle = true
                                }
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(HirayaLiveCtaCyan),
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (title.isEmpty()) {
                                        Text(
                                            "Enter a catchy room title...",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_room_title")
                        )
                        if (accessMode == "private") {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Private room",
                                tint = HirayaGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    when (selectedType) {
                        LiveRoomType.MULTI_GUEST, LiveRoomType.VOICE -> {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { activeSheet = StudioToolSheet.ANNOUNCEMENT }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = "Announcement",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = announcement.ifBlank { "Announcement" },
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        LiveRoomType.GAME_LIVE -> {
                            Surface(
                                color = Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable { activeSheet = StudioToolSheet.GAMES }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = HirayaLiveCtaCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = selectedGame.ifBlank { "Choose games" },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 5 Category Icon Cards Row matching reference video (Chat, Dating, Games, Interests, Emotional)
            if (selectedType != LiveRoomType.GAME_LIVE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SETUP_CATEGORY_CHIPS.forEach { (label, value) ->
                        val isSelected = category.equals(label, true) || category.equals(value, true)
                        Surface(
                            color = if (isSelected) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.3.dp else 0.5.dp,
                                color = if (isSelected) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clickable { category = label }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                val (catIcon, catTint) = when (label) {
                                    "Chat" -> Icons.Rounded.SentimentSatisfiedAlt to Color(0xFFFBBF24)
                                    "Dating" -> Icons.Rounded.Favorite to Color(0xFFF472B6)
                                    "Games" -> Icons.Rounded.SportsEsports to Color(0xFFA78BFA)
                                    "Interests" -> Icons.Rounded.Star to Color(0xFFFACC15)
                                    else -> Icons.Rounded.Favorite to Color(0xFFFB7185)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(catTint.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = catIcon,
                                        contentDescription = label,
                                        tint = catTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // 3. CENTER MODE-ADAPTIVE STAGE PREVIEW (full-width edge-to-edge for Multi-guest LIVE)
            val isMultiGuestPreview = selectedType == LiveRoomType.MULTI_GUEST || selectedType == LiveRoomType.VIDEO
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (isMultiGuestPreview) Modifier else Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ),
                contentAlignment = if (isMultiGuestPreview) Alignment.TopCenter else Alignment.Center
            ) {
                when (selectedType) {
                    LiveRoomType.MULTI_GUEST, LiveRoomType.VIDEO -> {
                        MultiGuestSetupStagePreview(
                            account = account,
                            guestSeatCount = seatCount.coerceIn(3, 11),
                            layoutVariant = multiGuestLayout,
                            micDecorId = micDecorId,
                            voiceWaveId = voiceWaveId,
                            accessMode = accessMode,
                            previewCamOn = previewCamOn,
                            useFrontCamera = useFrontCamera,
                            hasCameraPermission = hasCameraPermission,
                            filterId = filterId,
                            fillLightMode = fillLightMode,
                            effectId = effectId,
                            onToggleCam = {
                                if (!hasCameraPermission) {
                                    if (deniedCameraExplicitly) PermissionUtils.openAppSettings(context)
                                    else camPermLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    previewCamOn = !previewCamOn
                                }
                            },
                            onFlipCam = { useFrontCamera = !useFrontCamera },
                            onTapEmptySeat = { activeSheet = StudioToolSheet.SEATS },
                            onRequestCamPerm = {
                                if (deniedCameraExplicitly) PermissionUtils.openAppSettings(context)
                                else camPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        )
                    }
                    LiveRoomType.VOICE -> {
                        AudioSetupStagePreview(
                            account = account,
                            guestSlots = if (seatCount >= 11) 11 else 8,
                            audioLayout = audioLayout,
                            micDecorId = micDecorId,
                            voiceWaveId = voiceWaveId,
                            partnerSeatStyle = partnerSeatStyle,
                            onTapSlot = { activeSheet = StudioToolSheet.SEATS }
                        )
                    }
                    LiveRoomType.GAME_LIVE -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Phone | PC Segmented Toggle matching Web Game Live (`01:06`)
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        Triple("phone", "Phone", Icons.Rounded.PhoneAndroid),
                                        Triple("pc", "PC", Icons.Rounded.Computer)
                                    ).forEach { (id, label, icon) ->
                                        val selected = gamePlatform == id
                                        Surface(
                                            color = if (selected) HirayaLiveCtaCyan else Color.Transparent,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.clickable { gamePlatform = id }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    tint = if (selected) Color(0xFF04131A) else Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color(0xFF04131A) else Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.36f),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            color = HirayaLiveCtaCyan.copy(alpha = 0.14f),
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.4f)),
                                            modifier = Modifier.size(60.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SportsEsports,
                                                    contentDescription = null,
                                                    tint = HirayaLiveCtaCyan,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = selectedGame,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "After the live starts, viewers will see the screen of your ${if (gamePlatform == "phone") "phone" else "PC"}.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color.White.copy(alpha = 0.80f),
                                                textAlign = TextAlign.Center
                                            )
                                        )
                                    }
                                }

                                // Corner Camera PiP Preview
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                ) {
                                    LiveCameraPreviewSurface(
                                        useFrontCamera = useFrontCamera,
                                        cameraEnabled = previewCamOn,
                                        hasCameraPermission = hasCameraPermission,
                                        filterId = filterId,
                                        fillLightMode = fillLightMode,
                                        onRequestCameraPermission = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = { useFrontCamera = !useFrontCamera },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cameraswitch,
                                            contentDescription = "Flip PiP camera",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
            }

            // Permission status strip if Camera or Mic is still disabled
            val needsCam = !selectedType.isVoiceOnly && !hasCameraPermission
            val needsMic = !hasAudioPermission
            if (needsCam || needsMic) {
                val permText = when {
                    needsCam && needsMic -> "Camera & Mic permissions are needed to preview and broadcast live."
                    needsMic -> "Microphone permission is needed to broadcast your audio."
                    else -> "Camera permission is off. Tap Allow to preview your camera."
                }
                val permBtnText = if ((needsCam && deniedCameraExplicitly) || (needsMic && deniedAudioExplicitly)) {
                    "Settings"
                } else {
                    "Allow"
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = permText,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            color = HirayaLiveCtaCyan,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                if ((needsCam && deniedCameraExplicitly) || (needsMic && deniedAudioExplicitly)) {
                                    PermissionUtils.openAppSettings(context)
                                } else {
                                    val req = buildList {
                                        if (needsMic) add(Manifest.permission.RECORD_AUDIO)
                                        if (needsCam) add(Manifest.permission.CAMERA)
                                    }
                                    initialMediaPermLauncher.launch(req.toTypedArray())
                                }
                            }
                        ) {
                            Text(
                                text = permBtnText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF04131A),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 4. BOTTOM STUDIO TOOLBAR + CYAN GO LIVE CTA + 4-MODE DOCK
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isSoloLiveMode) {
                    SoloLiveBottomToolbar(
                        expanded = isLiveToolsExpanded,
                        cameraOn = previewCamOn && hasCameraPermission,
                        fillLightOn = fillLightMode != "off",
                        hasBeautyOrFilter = filterId != "none",
                        hasMagic = effectId != "none",
                        onFlipCamera = { useFrontCamera = !useFrontCamera },
                        onOpenBeauty = { activeSheet = StudioToolSheet.BEAUTY },
                        onOpenMagic = { activeSheet = StudioToolSheet.MAGIC },
                        onOpenCreatorCenter = { activeSheet = StudioToolSheet.CREATOR_CENTER },
                        onToggleExpand = { isLiveToolsExpanded = !isLiveToolsExpanded },
                        onToggleCamera = {
                            if (!hasCameraPermission) {
                                if (deniedCameraExplicitly) PermissionUtils.openAppSettings(context)
                                else camPermLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                previewCamOn = !previewCamOn
                            }
                        },
                        onCycleFillLight = {
                            fillLightMode = when (fillLightMode) {
                                "off" -> "soft"
                                "soft" -> "warm"
                                else -> "off"
                            }
                        },
                        onOpenRoomIntro = { activeSheet = StudioToolSheet.ANNOUNCEMENT },
                        onShare = {
                            val shareText = "Join ${account.displayName} live on HIRAYA! ${title.trim().ifBlank { "Watch now!" }}"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "Share Live"))
                            }
                        },
                        onOpenSettings = { activeSheet = StudioToolSheet.SETTINGS }
                    )
                } else {
                    // Mode-Adaptive 5-Icon Studio Toolbar
                    StudioBottomToolbarRow(
                        selectedType = selectedType,
                        hasBeautyOrFilter = filterId != "none" || fillLightMode != "off",
                        hasMagic = effectId != "none",
                        onFlipCamera = { useFrontCamera = !useFrontCamera },
                        onOpenSheet = { activeSheet = it }
                    )
                }

                // Primary Cyan Pill CTA: Go LIVE
                Box(modifier = Modifier.padding(horizontal = if (isSoloLiveMode) 22.dp else 28.dp)) {
                    Button(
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
                        enabled = !isBusy,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_broadcast_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF24F0E9), Color(0xFF17DDD6)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isBusy) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Starting LIVE...",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp
                                    )
                                }
                            } else {
                                Text(
                                    "Go LIVE",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                        }
                    }
                }

                // Bottom 4-Tab Live Mode Switcher Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    val dockTabs = listOf(
                        LiveRoomType.MULTI_GUEST to "Multi-guest LIVE",
                        LiveRoomType.STANDARD_LIVE to "LIVE",
                        LiveRoomType.VOICE to "Audio LIVE",
                        LiveRoomType.GAME_LIVE to "Game LIVE"
                    )
                    dockTabs.forEach { (type, label) ->
                        val isActive = selectedType == type
                        Column(
                            modifier = Modifier
                                .clickable {
                                    selectedType = type
                                    if (!hasEditedTitle) {
                                        title = if (type == LiveRoomType.STANDARD_LIVE || type == LiveRoomType.CAMERA) "" else "${account.displayName}'s HIRAYA Stage"
                                    }
                                    if (type.defaultMaxSeats > 0) {
                                        seatCount = when (type) {
                                            LiveRoomType.MULTI_GUEST -> if (seatCount in setOf(3, 5, 8, 11)) seatCount else 3
                                            LiveRoomType.VOICE -> if (seatCount >= 11) 11 else 8
                                            else -> type.defaultMaxSeats
                                        }
                                    }
                                }
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                                .testTag("setup_type_${type.value}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = if (isActive) 15.5.sp else 13.5.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) Color.White else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMissingMicDialog) {
        AlertDialog(
            onDismissRequest = { showMissingMicDialog = false },
            containerColor = HirayaSurface,
            title = { Text("Microphone Required", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "HIRAYA needs Microphone access so viewers can hear you when you Go LIVE.",
                    color = HirayaTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMissingMicDialog = false
                        PermissionUtils.openAppSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HirayaLiveCtaCyan)
                ) {
                    Text("Open Settings", color = Color(0xFF04131A), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMissingMicDialog = false
                        val perms = buildList {
                            add(Manifest.permission.RECORD_AUDIO)
                            if (!selectedType.isVoiceOnly && !hasCameraPermission) {
                                add(Manifest.permission.CAMERA)
                            }
                        }
                        mediaPermLauncher.launch(perms.toTypedArray())
                    }
                ) {
                    Text("Try Again", color = HirayaGold)
                }
            }
        )
    }

    if (showMissingCamDialog) {
        AlertDialog(
            onDismissRequest = { showMissingCamDialog = false },
            containerColor = HirayaSurface,
            title = { Text("Camera Permission Off", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Camera access is turned off. Enable Camera in Settings to stream video, or switch to Audio LIVE.",
                    color = HirayaTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMissingCamDialog = false
                        PermissionUtils.openAppSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HirayaLiveCtaCyan)
                ) {
                    Text("Open Settings", color = Color(0xFF04131A), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showMissingCamDialog = false
                            selectedType = LiveRoomType.VOICE
                            seatCount = 8
                        }
                    ) {
                        Text("Audio LIVE", color = HirayaGold)
                    }
                    TextButton(
                        onClick = {
                            showMissingCamDialog = false
                            launchStart()
                        }
                    ) {
                        Text("Cam Off", color = Color.White)
                    }
                }
            }
        )
    }

    // STUDIO TOOL BOTTOM SHEETS
    activeSheet?.let { sheet ->
        val isWhiteSheet = sheet == StudioToolSheet.SEATS || sheet == StudioToolSheet.THEME || sheet == StudioToolSheet.SETTINGS
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = if (isWhiteSheet) Color.White else HirayaSurface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            dragHandle = if (sheet == StudioToolSheet.SEATS) null else {
                {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 4.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isWhiteSheet) Color(0xFFD1D5DB) else Color.White.copy(alpha = 0.28f))
                    )
                }
            }
        ) {
            SyncImmersiveDialogWindow()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (sheet == StudioToolSheet.THEME) Modifier else Modifier.verticalScroll(rememberScrollState())
                    )
                    .padding(horizontal = 16.dp)
                    .padding(top = if (sheet == StudioToolSheet.SEATS) 14.dp else 4.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheet) {
                    StudioToolSheet.SEATS -> {
                        // Exact "Number of Seats" white sheet: 9 & 12 for Audio LIVE; 4, 6, 9, 12 for Multi-guest
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.size(32.dp))
                            Text(
                                text = "Number of Seats",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF18181B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { activeSheet = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Number of Seats",
                                    tint = Color(0xFF18181B),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        val seatOptions = if (selectedType == LiveRoomType.VOICE) {
                            listOf(9 to 8, 12 to 11)
                        } else {
                            listOf(4 to 3, 6 to 5, 9 to 8, 12 to 11)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            seatOptions.forEach { (totalBoxes, guests) ->
                                val selected = if (selectedType == LiveRoomType.VOICE) {
                                    (if (seatCount >= 11) 11 else 8) == guests
                                } else {
                                    seatCount == guests
                                }
                                val accentCyan = Color(0xFF14D7E2)
                                val contentTint = if (selected) Color(0xFF0E9AA3) else Color(0xFF3F3F46)
                                ClickBouncePresetBox(
                                    onClick = { seatCount = guests },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("setup_seat_count_$totalBoxes")
                                ) {
                                    Surface(
                                        color = if (selected) accentCyan.copy(alpha = 0.08f) else Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) accentCyan else Color(0xFFE5E7EB)
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StudioSeatsArmchairIcon(
                                                tint = if (selected) accentCyan else Color(0xFF52525B),
                                                strokeDp = 1.5.dp,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = "$totalBoxes",
                                                color = if (selected) Color(0xFF18181B) else contentTint,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.THEME -> {
                        // White "Room theme" sheet matching reference video (`Theme`, `Layout`, `Background`, `Mic Decor`, `Voice Waves`, `Partner Seat`)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Room theme",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF18181B)
                            )
                            IconButton(onClick = { activeSheet = null }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFF18181B))
                            }
                        }

                        val tabs = if (selectedType == LiveRoomType.VOICE ||
                            selectedType == LiveRoomType.MULTI_GUEST ||
                            selectedType == LiveRoomType.VIDEO
                        ) {
                            listOf("Theme", "Layout", "Background", "Mic Decor", "Voice Waves", "Partner Seat")
                        } else {
                            listOf("Theme", "Background", "Mic Decor", "Voice Waves")
                        }
                        val safeTabIndex = themeSheetTab.coerceIn(0, tabs.lastIndex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            tabs.forEachIndexed { idx, label ->
                                val active = safeTabIndex == idx
                                Text(
                                    text = label,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color(0xFF18181B) else Color(0xFF9CA3AF),
                                    modifier = Modifier
                                        .clickable { themeSheetTab = idx }
                                        .padding(vertical = 4.dp)
                                        .testTag("room_theme_tab_${label.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

                        when (tabs[safeTabIndex]) {
                            "Theme" -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 240.dp, max = 360.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    gridItems(HirayaCatalogs.LIVE_THEMES, key = { it.id }) { preset ->
                                        val selected = themeId == preset.id && coverUri == null
                                        ClickBouncePresetBox(
                                            onClick = {
                                                coverUri = null
                                                themeId = preset.id
                                                backgroundId = preset.drawableKey
                                                micDecorId = preset.defaultMicDecorId
                                                audioLayout = preset.defaultAudioLayout
                                                voiceWaveId = preset.defaultVoiceWaveId
                                                partnerSeatStyle = preset.defaultPartnerSeatStyle
                                            }
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(1.65f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(
                                                            width = if (selected) 2.dp else 1.dp,
                                                            color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                ) {
                                                    HirayaImage(
                                                        urlOrKey = preset.drawableKey,
                                                        contentDescription = preset.name,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(Color.Black.copy(alpha = 0.22f))
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        MicDecorSlotIcon(
                                                            decorId = preset.defaultMicDecorId,
                                                            isLocked = false,
                                                            size = 34.dp
                                                        )
                                                        MicWaveAvatarRing(
                                                            voiceWaveId = preset.defaultVoiceWaveId,
                                                            isSpeaking = false,
                                                            size = 44.dp,
                                                            animated = false
                                                        ) {
                                                            HirayaAvatar(
                                                                imageUrl = account.profilePicture,
                                                                displayName = account.displayName,
                                                                size = 34.dp,
                                                                showRing = false
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = preset.name,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) Color(0xFF18181B) else Color(0xFF6B7280),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            "Layout" -> {
                                if (selectedType == LiveRoomType.VOICE) {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(2),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 220.dp, max = 320.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        gridItems(HirayaCatalogs.VOICE_LAYOUTS, key = { it.first }) { (layoutId, label) ->
                                            val selected = audioLayout == layoutId
                                            ClickBouncePresetBox(
                                                onClick = { audioLayout = layoutId }
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(1.45f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color(0xFF1A1430))
                                                            .border(
                                                                width = if (selected) 2.dp else 1.dp,
                                                                color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                                shape = RoundedCornerShape(10.dp)
                                                            )
                                                            .padding(10.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        AudioLayoutMiniSchematic(
                                                            layoutId = layoutId,
                                                            partnerStyle = partnerSeatStyle,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (selected) Color(0xFF18181B) else Color(0xFF6B7280),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        listOf(
                                            "asymmetric" to "Asymmetric (1+5)",
                                            "equal" to "Equal Grid"
                                        ).forEach { (id, label) ->
                                            val selected = multiGuestLayout == id
                                            ClickBouncePresetBox(
                                                onClick = { multiGuestLayout = id },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        color = Color(0xFF1A1430),
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(
                                                            width = if (selected) 2.dp else 1.dp,
                                                            color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB)
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(92.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                            Icon(
                                                                imageVector = if (id == "asymmetric") Icons.Rounded.Dashboard else Icons.Rounded.GridView,
                                                                contentDescription = label,
                                                                tint = if (selected) Color(0xFF14D7E2) else Color.White.copy(alpha = 0.85f),
                                                                modifier = Modifier.size(30.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (selected) Color(0xFF18181B) else Color(0xFF6B7280),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "Background" -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 240.dp, max = 360.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item(key = "customize_bg") {
                                        ClickBouncePresetBox(
                                            onClick = {
                                                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.76f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFF3F4F6))
                                                .border(
                                                    width = if (coverUri != null) 2.dp else 1.dp,
                                                    color = if (coverUri != null) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                    shape = RoundedCornerShape(10.dp)
                                                ),
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "Customize background",
                                                        tint = Color(0xFF4B5563),
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Text(
                                                        text = "customize",
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF4B5563)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    gridItems(HirayaCatalogs.LIVE_THEMES, key = { "bg_${it.id}" }) { preset ->
                                        val selected = backgroundId == preset.drawableKey && coverUri == null
                                        ClickBouncePresetBox(
                                            onClick = {
                                                coverUri = null
                                                backgroundId = preset.drawableKey
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.76f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                HirayaImage(
                                                    urlOrKey = preset.drawableKey,
                                                    contentDescription = preset.name,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    color = Color(0xFF14D7E2),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = preset.name,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "Mic Decor" -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    HirayaCatalogs.MIC_DECORS.forEach { (id, label) ->
                                        val selected = micDecorId == id
                                        ClickBouncePresetBox(
                                            onClick = { micDecorId = id },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(116.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        when (id) {
                                                            "plus" -> listOf(Color(0xFF4F46E5), Color(0xFF06B6D4))
                                                            "sofa" -> listOf(Color(0xFF28123D), Color(0xFF180828))
                                                            else -> listOf(Color(0xFF154E77), Color(0xFF2372A8))
                                                        }
                                                    )
                                                )
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    MicDecorSlotIcon(decorId = id, isLocked = false, size = 48.dp)
                                                    Text(
                                                        text = label,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White.copy(alpha = 0.92f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "Partner Seat" -> {
                                val partnerOptions = listOf(
                                    "none" to "Off",
                                    "pink_heart" to "Pink Heartbeat",
                                    "white_ecg" to "White ECG"
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    partnerOptions.forEach { (styleId, label) ->
                                        val selected = partnerSeatStyle == styleId
                                        ClickBouncePresetBox(
                                            onClick = {
                                                partnerSeatStyle = styleId
                                                if (styleId != "none" &&
                                                    audioLayout != "audio_9_pyramid" &&
                                                    audioLayout != "audio_9_circle"
                                                ) {
                                                    audioLayout = "audio_9_pyramid"
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(116.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF1E173B), Color(0xFF120C26))
                                                    )
                                                )
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Spacer(Modifier.height(4.dp))
                                                if (styleId == "none") {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Block,
                                                            contentDescription = "Off",
                                                            tint = Color.White.copy(alpha = 0.72f),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.22f))
                                                                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                                        )
                                                        PartnerHeartbeatConnector(
                                                            style = styleId,
                                                            modifier = Modifier.width(26.dp).height(18.dp)
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.16f))
                                                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White.copy(alpha = 0.92f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(4),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 180.dp, max = 300.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    gridItems(HirayaCatalogs.VOICE_WAVES, key = { it.first }) { (id, label) ->
                                        val selected = voiceWaveId == id
                                        ClickBouncePresetBox(
                                            onClick = { voiceWaveId = id }
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(0.92f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color(0xFF1C1635))
                                                        .border(
                                                            width = if (selected) 2.dp else 1.dp,
                                                            color = if (selected) Color(0xFF14D7E2) else Color(0xFFE5E7EB),
                                                            shape = RoundedCornerShape(10.dp)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    MicWaveAvatarRing(
                                                        voiceWaveId = id,
                                                        isSpeaking = selected,
                                                        size = 56.dp,
                                                        animated = selected
                                                    ) {
                                                        HirayaAvatar(
                                                            imageUrl = account.profilePicture,
                                                            displayName = account.displayName,
                                                            size = 42.dp,
                                                            showRing = false
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = label,
                                                    fontSize = 10.sp,
                                                    color = if (selected) Color(0xFF18181B) else Color(0xFF6B7280),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.BEAUTY -> {
                        Text("Camera Beauty & Filter", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LIVE_BEAUTY_FILTERS, key = { it.id }) { preset ->
                                val selected = filterId == preset.id
                                ClickBouncePresetBox(onClick = { filterId = preset.id }) {
                                    Surface(
                                        color = if (selected) HirayaViolet else HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.accentHex)
                                            )
                                            Text(preset.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                        Text("Fill Light Rim", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("off" to "Off", "soft" to "Soft White", "warm" to "Warm Halo").forEach { (mode, label) ->
                                val selected = fillLightMode == mode
                                ClickBouncePresetBox(
                                    onClick = { fillLightMode = mode },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = if (selected) HirayaViolet else HirayaInnerPanel,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.MAGIC -> {
                        Text("Stage Magic Effects", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LIVE_MAGIC_EFFECTS, key = { it.id }) { eff ->
                                val selected = effectId == eff.id
                                ClickBouncePresetBox(onClick = { effectId = eff.id }) {
                                    Surface(
                                        color = if (selected) HirayaViolet else HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder)
                                    ) {
                                        Text(
                                            text = eff.label,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.MIXER -> {
                        Text("Audio Mixer & Voice Aura", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        Text("Mic Speaking Aura Ring", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        HirayaCatalogs.VOICE_WAVES.forEach { (id, label) ->
                            val selected = voiceWaveId == id
                            ClickBouncePresetBox(
                                onClick = { voiceWaveId = id },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = HirayaLiveCtaCyan, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.ANNOUNCEMENT, StudioToolSheet.SETTINGS -> {
                        val textPrimary = if (isWhiteSheet) Color(0xFF18181B) else Color.White
                        val textSecondary = if (isWhiteSheet) Color(0xFF6B7280) else HirayaGold
                        val chipBg = if (isWhiteSheet) Color(0xFFF3F4F6) else HirayaInnerPanel
                        val chipBorder = if (isWhiteSheet) Color(0xFFE5E7EB) else HirayaBorder
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.size(32.dp))
                            Text(
                                text = if (sheet == StudioToolSheet.ANNOUNCEMENT) "Announcement" else "Settings",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { activeSheet = null }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = textPrimary)
                            }
                        }
                        if (sheet == StudioToolSheet.SETTINGS) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Flip", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                                Switch(
                                    checked = !useFrontCamera,
                                    onCheckedChange = { useFrontCamera = !useFrontCamera }
                                )
                            }
                            HorizontalDivider(color = Color(0xFFE5E7EB))
                        }
                        OutlinedTextField(
                            value = announcement,
                            onValueChange = { if (it.length <= 280) announcement = it },
                            label = { Text("Room Welcome Notice") },
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                cursorColor = Color(0xFF14D7E2),
                                focusedBorderColor = Color(0xFF14D7E2),
                                unfocusedBorderColor = chipBorder,
                                focusedLabelColor = Color(0xFF0E9AA3),
                                unfocusedLabelColor = textSecondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Access Mode", style = MaterialTheme.typography.labelMedium.copy(color = textSecondary))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("public" to "Public Stage", "private" to "Private (Approval)").forEach { (mode, label) ->
                                val selected = accessMode == mode
                                Surface(
                                    color = if (selected) Color(0xFF14D7E2).copy(alpha = 0.12f) else chipBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, if (selected) Color(0xFF14D7E2) else chipBorder),
                                    modifier = Modifier.weight(1f).clickable { accessMode = mode }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        if (selectedType == LiveRoomType.MULTI_GUEST || selectedType == LiveRoomType.VOICE) {
                            Text("Guest Seat Join Mode", style = MaterialTheme.typography.labelMedium.copy(color = textSecondary))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("open" to "Open Mode", "invitation" to "Invitation Mode").forEach { (mode, label) ->
                                    val selected = seatJoinMode == mode
                                    Surface(
                                        color = if (selected) Color(0xFF14D7E2).copy(alpha = 0.12f) else chipBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.2.dp, if (selected) Color(0xFF14D7E2) else chipBorder),
                                        modifier = Modifier.weight(1f).clickable { seatJoinMode = mode }
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                            Text(label, color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.EVENTS -> {
                        Text("Featured HIRAYA Events", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        activeEvents.forEach { ev ->
                            val selected = selectedEventTitle == ev.title
                            Surface(
                                color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedEventTitle = ev.title
                                    activeSheet = null
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ev.title, color = HirayaGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(ev.subtitle, color = HirayaTextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    StudioToolSheet.GAMES -> {
                        Text("Choose Game", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        HirayaCatalogs.GAMES_LIST.forEach { game ->
                            val selected = selectedGame == game
                            Surface(
                                color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedGame = game
                                    activeSheet = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(game, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = HirayaLiveCtaCyan, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    StudioToolSheet.CREATOR_CENTER -> {
                        Text("Creator Center", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HirayaBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Lv.${account.userLevel}", color = HirayaGold, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    Text("Host Level", color = HirayaTextSecondary, fontSize = 11.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${account.xp}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    Text("Creator XP", color = HirayaTextSecondary, fontSize = 11.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("VIP ${account.vipLevel}", color = HirayaLiveCtaCyan, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    Text("Tier", color = HirayaTextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                        Text("Live Category", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SETUP_CATEGORY_CHIPS.forEach { (label, _) ->
                                val selected = category.equals(label, true)
                                Surface(
                                    color = if (selected) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.clickable { category = label }
                                ) {
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Text("Active Event Spotlight", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        activeEvents.take(2).forEach { ev ->
                            Surface(
                                color = HirayaInnerPanel,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaBorder),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedEventTitle = ev.title
                                    activeSheet = null
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(ev.title, color = HirayaGold, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(ev.subtitle, color = HirayaTextSecondary, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiGuestSetupStagePreview(
    account: UserAccount,
    guestSeatCount: Int,
    layoutVariant: String,
    micDecorId: String,
    voiceWaveId: String,
    accessMode: String,
    previewCamOn: Boolean,
    useFrontCamera: Boolean,
    hasCameraPermission: Boolean,
    filterId: String,
    fillLightMode: String,
    effectId: String,
    onToggleCam: () -> Unit,
    onFlipCam: () -> Unit,
    onTapEmptySeat: () -> Unit,
    onRequestCamPerm: () -> Unit
) {
    val totalBoxes = when {
        guestSeatCount <= 3 -> 4
        guestSeatCount <= 5 -> 6
        guestSeatCount <= 8 -> 9
        else -> 12
    }
    val seatIconSize = when (totalBoxes) {
        4 -> 52.dp
        6 -> 40.dp
        9 -> 40.dp
        else -> 34.dp
    }
    val gridCols = when (totalBoxes) {
        4 -> 2
        6, 9 -> 3
        else -> 4
    }
    val gridRows = if (totalBoxes == 4) 2 else 3

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val idealGridHeight = maxWidth * (gridRows.toFloat() / gridCols.toFloat())
        val gridHeight = minOf(idealGridHeight, maxHeight).coerceAtLeast(160.dp)
        val gridWidth = gridHeight * (gridCols.toFloat() / gridRows.toFloat())

        if (totalBoxes == 6 && layoutVariant != "grid") {
            // Exact 6-box layout: 2x2 Host square on top-left + 2 1x1 squares stacked right + 3 1x1 squares bottom
            Column(
                modifier = Modifier
                    .width(gridWidth)
                    .height(gridHeight)
                    .clipToBounds()
                    .background(Color(0xFF1A0F2E).copy(alpha = 0.22f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(2f)
                ) {
                    SetupHostPreviewTile(
                        account = account,
                        voiceWaveId = voiceWaveId,
                        accessMode = accessMode,
                        previewCamOn = previewCamOn,
                        useFrontCamera = useFrontCamera,
                        hasCameraPermission = hasCameraPermission,
                        filterId = filterId,
                        fillLightMode = fillLightMode,
                        effectId = effectId,
                        onToggleCam = onToggleCam,
                        onFlipCam = onFlipCam,
                        onRequestCamPerm = onRequestCamPerm,
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        SetupEmptySeatTile(
                            micDecorId = micDecorId,
                            iconSize = seatIconSize,
                            onTap = onTapEmptySeat,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        SetupEmptySeatTile(
                            micDecorId = micDecorId,
                            iconSize = seatIconSize,
                            onTap = onTapEmptySeat,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    repeat(3) {
                        SetupEmptySeatTile(
                            micDecorId = micDecorId,
                            iconSize = seatIconSize,
                            onTap = onTapEmptySeat,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        } else {
            // 4-box (2x2), 9-box (3x3), or 12-box (4x3) square-tile grids
            Column(
                modifier = Modifier
                    .width(gridWidth)
                    .height(gridHeight)
                    .clipToBounds()
                    .background(Color(0xFF1A0F2E).copy(alpha = 0.22f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f))
            ) {
                for (r in 0 until gridRows) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until gridCols) {
                            val idx = r * gridCols + c
                            if (idx == 0) {
                                SetupHostPreviewTile(
                                    account = account,
                                    voiceWaveId = voiceWaveId,
                                    accessMode = accessMode,
                                    previewCamOn = previewCamOn,
                                    useFrontCamera = useFrontCamera,
                                    hasCameraPermission = hasCameraPermission,
                                    filterId = filterId,
                                    fillLightMode = fillLightMode,
                                    effectId = effectId,
                                    onToggleCam = onToggleCam,
                                    onFlipCam = onFlipCam,
                                    onRequestCamPerm = onRequestCamPerm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            } else {
                                SetupEmptySeatTile(
                                    micDecorId = micDecorId,
                                    iconSize = seatIconSize,
                                    onTap = onTapEmptySeat,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupHostPreviewTile(
    account: UserAccount,
    voiceWaveId: String,
    accessMode: String,
    previewCamOn: Boolean,
    useFrontCamera: Boolean,
    hasCameraPermission: Boolean,
    filterId: String,
    fillLightMode: String,
    effectId: String,
    onToggleCam: () -> Unit,
    onFlipCam: () -> Unit,
    onRequestCamPerm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RectangleShape)
            .clipToBounds()
            .background(Color.Black.copy(alpha = 0.35f))
            .border(0.5.dp, Color.White.copy(alpha = 0.16f))
            .clickable {
                if (!hasCameraPermission) onRequestCamPerm() else onToggleCam()
            }
    ) {
        if (previewCamOn && hasCameraPermission) {
            LiveCameraPreviewSurface(
                useFrontCamera = useFrontCamera,
                cameraEnabled = true,
                hasCameraPermission = true,
                filterId = filterId,
                fillLightMode = fillLightMode,
                effectId = effectId,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                MicWaveAvatarRing(
                    voiceWaveId = voiceWaveId,
                    isSpeaking = false,
                    size = 48.dp,
                    animated = false
                ) {
                    HirayaAvatar(
                        imageUrl = account.profilePicture,
                        displayName = account.displayName,
                        size = 42.dp,
                        showRing = false
                    )
                }
            }
        }

        if (accessMode == "private") {
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
            ) {
                Text(
                    text = "Private",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HirayaGold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupEmptySeatTile(
    micDecorId: String,
    iconSize: Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.5.dp, Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        MicDecorSlotIcon(
            decorId = micDecorId,
            isLocked = false,
            size = iconSize
        )
    }
}

@Composable
private fun AudioSetupStagePreview(
    account: UserAccount,
    guestSlots: Int,
    audioLayout: String,
    micDecorId: String,
    voiceWaveId: String,
    partnerSeatStyle: String,
    onTapSlot: () -> Unit
) {
    val isTwelve = guestSlots > 8
    val slotSize = if (isTwelve) 38.dp else 44.dp
    val waveAnimated = voiceWaveId != "none"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isTwelve) 16.dp else 20.dp)
    ) {
        when (audioLayout) {
            "audio_9_pyramid" -> {
                // Partner Stage: Host + PartnerConnector + Seat 0; then Row 2 (5 cols); Row 3 (2 centered or 5 cols)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    AudioHostAvatarCell(
                        account = account,
                        voiceWaveId = voiceWaveId,
                        avatarSize = 54.dp,
                        ringSize = 68.dp,
                        animated = waveAnimated
                    )
                    PartnerHeartbeatConnector(
                        style = partnerSeatStyle,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    AudioSlotPreviewItem(
                        micDecorId = micDecorId,
                        slotSize = 50.dp,
                        onTap = onTapSlot
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { _ ->
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    }
                }
                if (isTwelve) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (6..10).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    }
                }
            }
            "audio_9_circle" -> {
                // Heart / Diamond Partner Formation
                Row(
                    horizontalArrangement = Arrangement.spacedBy(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AudioHostAvatarCell(
                            account = account,
                            voiceWaveId = voiceWaveId,
                            avatarSize = 46.dp,
                            ringSize = 58.dp,
                            animated = waveAnimated
                        )
                        PartnerHeartbeatConnector(
                            style = partnerSeatStyle,
                            modifier = Modifier.width(28.dp).height(18.dp)
                        )
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    }
                    AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                }
                if (isTwelve) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (5..8).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (5..7).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                }
            }
            "audio_12_classic" -> {
                // Center Spotlight: Host alone on top; then 2 rows of guests below
                AudioHostAvatarCell(
                    account = account,
                    voiceWaveId = voiceWaveId,
                    avatarSize = 60.dp,
                    ringSize = 76.dp,
                    animated = waveAnimated
                )
                if (isTwelve) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (0..5).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (6..10).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (0..3).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (4..7).forEach { _ ->
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        }
                    }
                }
            }
            else -> {
                // Standard Grid: 9 total = 5 + 4 (left-aligned with 5th Spacer); 12 total = 6 + 6
                val cols = if (isTwelve) 6 else 5
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudioHostAvatarCell(
                        account = account,
                        voiceWaveId = voiceWaveId,
                        avatarSize = if (isTwelve) 40.dp else 46.dp,
                        ringSize = if (isTwelve) 52.dp else 58.dp,
                        animated = waveAnimated
                    )
                    repeat(cols - 1) {
                        AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val secondRowSeats = guestSlots - (cols - 1)
                    repeat(cols) { colIdx ->
                        if (colIdx < secondRowSeats) {
                            AudioSlotPreviewItem(micDecorId = micDecorId, slotSize = slotSize, onTap = onTapSlot)
                        } else {
                            Spacer(Modifier.size(slotSize))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioHostAvatarCell(
    account: UserAccount,
    voiceWaveId: String,
    avatarSize: Dp,
    ringSize: Dp,
    animated: Boolean
) {
    MicWaveAvatarRing(
        voiceWaveId = voiceWaveId,
        isSpeaking = animated,
        size = ringSize,
        animated = animated
    ) {
        HirayaAvatar(
            imageUrl = account.profilePicture,
            displayName = account.displayName,
            size = avatarSize,
            showRing = false
        )
    }
}

@Composable
private fun AudioSlotPreviewItem(
    micDecorId: String,
    slotSize: Dp,
    onTap: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(slotSize)
            .clip(CircleShape)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        MicDecorSlotIcon(decorId = micDecorId, isLocked = false, size = slotSize)
    }
}

@Composable
private fun AudioLayoutMiniSchematic(
    layoutId: String,
    partnerStyle: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val hostColor = Color(0xFF14D7E2)
        val dotColor = Color.White.copy(alpha = 0.72f)
        val bondColor = if (partnerStyle == "pink_heart") Color(0xFFF472B6) else Color.White.copy(alpha = 0.85f)
        val rHost = (h * 0.12f).coerceAtLeast(4.dp.toPx())
        val rSeat = (h * 0.085f).coerceAtLeast(2.8.dp.toPx())

        when (layoutId) {
            "audio_9_pyramid" -> {
                val hostC = Offset(w * 0.38f, h * 0.22f)
                val partnerC = Offset(w * 0.62f, h * 0.22f)
                drawLine(bondColor, hostC, partnerC, strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(hostColor, rHost, hostC)
                drawCircle(dotColor, rSeat, partnerC)
                for (i in 0 until 5) {
                    val x = w * (0.14f + i * 0.18f)
                    drawCircle(dotColor, rSeat, Offset(x, h * 0.54f))
                }
                drawCircle(dotColor, rSeat, Offset(w * 0.40f, h * 0.82f))
                drawCircle(dotColor, rSeat, Offset(w * 0.60f, h * 0.82f))
            }
            "audio_9_circle" -> {
                drawCircle(dotColor, rSeat, Offset(w * 0.34f, h * 0.20f))
                drawCircle(dotColor, rSeat, Offset(w * 0.66f, h * 0.20f))
                drawCircle(dotColor, rSeat, Offset(w * 0.14f, h * 0.50f))
                val hostC = Offset(w * 0.39f, h * 0.50f)
                val partnerC = Offset(w * 0.61f, h * 0.50f)
                drawLine(bondColor, hostC, partnerC, strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(hostColor, rHost * 0.9f, hostC)
                drawCircle(dotColor, rSeat, partnerC)
                drawCircle(dotColor, rSeat, Offset(w * 0.86f, h * 0.50f))
                drawCircle(dotColor, rSeat, Offset(w * 0.28f, h * 0.82f))
                drawCircle(dotColor, rSeat, Offset(w * 0.50f, h * 0.82f))
                drawCircle(dotColor, rSeat, Offset(w * 0.72f, h * 0.82f))
            }
            "audio_12_classic" -> {
                drawCircle(hostColor, rHost * 1.05f, Offset(w * 0.50f, h * 0.22f))
                for (i in 0 until 4) {
                    drawCircle(dotColor, rSeat, Offset(w * (0.20f + i * 0.20f), h * 0.54f))
                    drawCircle(dotColor, rSeat, Offset(w * (0.20f + i * 0.20f), h * 0.82f))
                }
            }
            else -> {
                drawCircle(hostColor, rHost * 0.92f, Offset(w * 0.14f, h * 0.34f))
                for (i in 1 until 5) {
                    drawCircle(dotColor, rSeat, Offset(w * (0.14f + i * 0.18f), h * 0.34f))
                }
                for (i in 0 until 4) {
                    drawCircle(dotColor, rSeat, Offset(w * (0.14f + i * 0.18f), h * 0.68f))
                }
            }
        }
    }
}

@Composable
private fun StudioBottomToolbarRow(
    selectedType: LiveRoomType,
    hasBeautyOrFilter: Boolean,
    hasMagic: Boolean,
    onFlipCamera: () -> Unit,
    onOpenSheet: (StudioToolSheet) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        when (selectedType) {
            LiveRoomType.MULTI_GUEST, LiveRoomType.VIDEO -> {
                StudioCustomToolbarItem("Seats", { StudioSeatsArmchairIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.SEATS)
                }
                StudioCustomToolbarItem("Theme", { StudioThemeShirtIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.THEME)
                }
                StudioCustomToolbarItem("Beauty", { StudioBeautyFaceIcon(modifier = Modifier.size(24.dp)) }, hasBeautyOrFilter) {
                    onOpenSheet(StudioToolSheet.BEAUTY)
                }
                StudioCustomToolbarItem("Magic", { StudioMagicWandIcon(modifier = Modifier.size(24.dp)) }, hasMagic) {
                    onOpenSheet(StudioToolSheet.MAGIC)
                }
                StudioCustomToolbarItem("Settings", { StudioSettingsGearIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.SETTINGS)
                }
            }
            LiveRoomType.STANDARD_LIVE, LiveRoomType.CAMERA -> {
                StudioToolbarItem(Icons.Rounded.Cameraswitch, "Flip", onClick = onFlipCamera)
                StudioCustomToolbarItem("Beauty", { StudioBeautyFaceIcon(modifier = Modifier.size(24.dp)) }, hasBeautyOrFilter) {
                    onOpenSheet(StudioToolSheet.BEAUTY)
                }
                StudioCustomToolbarItem("Magic", { StudioMagicWandIcon(modifier = Modifier.size(24.dp)) }, hasMagic) {
                    onOpenSheet(StudioToolSheet.MAGIC)
                }
                StudioToolbarItem(Icons.Rounded.EmojiEvents, "Events") { onOpenSheet(StudioToolSheet.EVENTS) }
                StudioCustomToolbarItem("Settings", { StudioSettingsGearIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.SETTINGS)
                }
            }
            LiveRoomType.VOICE -> {
                StudioCustomToolbarItem("Seats", { StudioSeatsArmchairIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.SEATS)
                }
                StudioCustomToolbarItem("Theme", { StudioThemeShirtIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.THEME)
                }
                StudioCustomToolbarItem("Mixer", { StudioMixerSlidersIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.MIXER)
                }
                StudioCustomToolbarItem("Creator Center", { SoloLiveCreatorCenterIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.CREATOR_CENTER)
                }
                StudioCustomToolbarItem("Settings", { StudioSettingsGearIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.SETTINGS)
                }
            }
            LiveRoomType.GAME_LIVE -> {
                StudioToolbarItem(Icons.Rounded.SportsEsports, "Games") { onOpenSheet(StudioToolSheet.GAMES) }
                StudioToolbarItem(Icons.Rounded.EmojiEvents, "Events") { onOpenSheet(StudioToolSheet.EVENTS) }
                StudioCustomToolbarItem("Beauty", { StudioBeautyFaceIcon(modifier = Modifier.size(24.dp)) }, hasBeautyOrFilter) {
                    onOpenSheet(StudioToolSheet.BEAUTY)
                }
                StudioToolbarItem(Icons.Rounded.Cameraswitch, "Flip", onClick = onFlipCamera)
                StudioCustomToolbarItem("Settings", { StudioSettingsGearIcon(modifier = Modifier.size(24.dp)) }) {
                    onOpenSheet(StudioToolSheet.SETTINGS)
                }
            }
        }
    }
}

@Composable
private fun StudioCustomToolbarItem(
    label: String,
    iconContent: @Composable () -> Unit,
    showDot: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box {
            iconContent()
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(HirayaLiveCtaCyan)
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1
        )
    }
}

@Composable
private fun StudioToolbarItem(
    icon: ImageVector,
    label: String,
    showDot: Boolean = false,
    onClick: () -> Unit
) {
    StudioCustomToolbarItem(
        label = label,
        iconContent = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.size(24.dp)
            )
        },
        showDot = showDot,
        onClick = onClick
    )
}

@Composable
internal fun StudioSeatsArmchairIcon(
    tint: Color = Color.White,
    strokeDp: Dp = 1.8.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = strokeDp.toPx()

        val outline = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            lineTo(w * 0.22f, h * 0.27f)
            quadraticTo(w * 0.22f, h * 0.16f, w * 0.34f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.16f)
            quadraticTo(w * 0.78f, h * 0.16f, w * 0.78f, h * 0.27f)
            lineTo(w * 0.78f, h * 0.44f)
            quadraticTo(w * 0.89f, h * 0.44f, w * 0.89f, h * 0.56f)
            lineTo(w * 0.89f, h * 0.67f)
            quadraticTo(w * 0.89f, h * 0.76f, w * 0.78f, h * 0.76f)
            lineTo(w * 0.22f, h * 0.76f)
            quadraticTo(w * 0.11f, h * 0.76f, w * 0.11f, h * 0.67f)
            lineTo(w * 0.11f, h * 0.56f)
            quadraticTo(w * 0.11f, h * 0.44f, w * 0.22f, h * 0.44f)
            close()
        }
        drawPath(
            path = outline,
            color = tint,
            style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        // Seat cushion line
        drawLine(
            color = tint,
            start = Offset(w * 0.26f, h * 0.60f),
            end = Offset(w * 0.74f, h * 0.60f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Legs
        drawLine(
            color = tint,
            start = Offset(w * 0.24f, h * 0.76f),
            end = Offset(w * 0.21f, h * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.76f, h * 0.76f),
            end = Offset(w * 0.79f, h * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun StudioThemeShirtIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        val shirt = Path().apply {
            moveTo(w * 0.36f, h * 0.16f)
            quadraticTo(w * 0.50f, h * 0.28f, w * 0.64f, h * 0.16f)
            lineTo(w * 0.90f, h * 0.28f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.72f, h * 0.46f)
            lineTo(w * 0.72f, h * 0.85f)
            lineTo(w * 0.28f, h * 0.85f)
            lineTo(w * 0.28f, h * 0.46f)
            lineTo(w * 0.18f, h * 0.50f)
            lineTo(w * 0.10f, h * 0.28f)
            close()
        }
        drawPath(
            path = shirt,
            color = tint,
            style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun StudioBeautyFaceIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Stylized face oval
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.20f),
            size = Size(w * 0.62f, h * 0.68f),
            style = Stroke(width = stroke)
        )
        // Soft fringe/hair arc
        val hair = Path().apply {
            moveTo(w * 0.22f, h * 0.42f)
            quadraticTo(w * 0.44f, h * 0.26f, w * 0.68f, h * 0.36f)
        }
        drawPath(
            path = hair,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Sparkle star top-right
        val sx = w * 0.80f
        val sy = h * 0.22f
        val r = w * 0.10f
        drawLine(tint, Offset(sx - r, sy), Offset(sx + r, sy), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(sx, sy - r), Offset(sx, sy + r), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    }
}

@Composable
private fun StudioMagicWandIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Wand shaft
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.84f),
            end = Offset(w * 0.56f, h * 0.46f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // 4-point star at tip
        val cx = w * 0.64f
        val cy = h * 0.38f
        val r = w * 0.22f
        val rIn = w * 0.07f
        val star = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + rIn, cy - rIn)
            lineTo(cx + r, cy)
            lineTo(cx + rIn, cy + rIn)
            lineTo(cx, cy + r)
            lineTo(cx - rIn, cy + rIn)
            lineTo(cx - r, cy)
            lineTo(cx - rIn, cy - rIn)
            close()
        }
        drawPath(
            path = star,
            color = tint,
            style = Stroke(width = stroke * 0.9f, join = StrokeJoin.Round)
        )
        // Accent sparkle dots
        drawCircle(tint, radius = 1.5.dp.toPx(), center = Offset(w * 0.28f, h * 0.24f))
        drawCircle(tint, radius = 1.3.dp.toPx(), center = Offset(w * 0.82f, h * 0.64f))
    }
}

@Composable
private fun StudioMixerSlidersIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()
        val knobR = w * 0.085f
        val cols = listOf(0.24f to 0.34f, 0.50f to 0.64f, 0.76f to 0.42f)
        cols.forEach { (xFrac, knobFrac) ->
            val x = w * xFrac
            val ky = h * knobFrac
            drawLine(
                color = tint,
                start = Offset(x, h * 0.16f),
                end = Offset(x, (ky - knobR).coerceAtLeast(h * 0.16f)),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(x, (ky + knobR).coerceAtMost(h * 0.84f)),
                end = Offset(x, h * 0.84f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = tint,
                radius = knobR,
                center = Offset(x, ky),
                style = Stroke(width = stroke)
            )
        }
    }
}

@Composable
private fun StudioSettingsGearIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()
        val cx = w * 0.50f
        val cy = h * 0.50f

        // Center ring
        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )
        // Outer gear body
        drawCircle(
            color = tint,
            radius = w * 0.30f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )
        // 8 crisp gear teeth
        for (i in 0 until 8) {
            val angle = i * (Math.PI / 4.0)
            val cosA = kotlin.math.cos(angle).toFloat()
            val sinA = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = tint,
                start = Offset(cx + cosA * (w * 0.30f), cy + sinA * (h * 0.30f)),
                end = Offset(cx + cosA * (w * 0.42f), cy + sinA * (h * 0.42f)),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SoloLiveBottomToolbar(
    expanded: Boolean,
    cameraOn: Boolean,
    fillLightOn: Boolean,
    hasBeautyOrFilter: Boolean,
    hasMagic: Boolean,
    onFlipCamera: () -> Unit,
    onOpenBeauty: () -> Unit,
    onOpenMagic: () -> Unit,
    onOpenCreatorCenter: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleCamera: () -> Unit,
    onCycleFillLight: () -> Unit,
    onOpenRoomIntro: () -> Unit,
    onShare: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Flip | Beauty | Magic | Creator Center | Expand/Collapse
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            SoloLiveToolbarCell(
                label = "Flip",
                onClick = onFlipCamera,
                modifier = Modifier.weight(1f)
            ) {
                SoloLiveFlipIcon(modifier = Modifier.size(26.dp))
            }
            SoloLiveToolbarCell(
                label = "Beauty",
                showDot = hasBeautyOrFilter,
                onClick = onOpenBeauty,
                modifier = Modifier.weight(1f)
            ) {
                StudioBeautyFaceIcon(modifier = Modifier.size(26.dp))
            }
            SoloLiveToolbarCell(
                label = "Magic",
                showDot = hasMagic,
                onClick = onOpenMagic,
                modifier = Modifier.weight(1f)
            ) {
                StudioMagicWandIcon(modifier = Modifier.size(26.dp))
            }
            SoloLiveToolbarCell(
                label = "Creator\nCenter",
                onClick = onOpenCreatorCenter,
                modifier = Modifier.weight(1f)
            ) {
                SoloLiveCreatorCenterIcon(modifier = Modifier.size(26.dp))
            }
            SoloLiveToolbarCell(
                label = if (expanded) "Collapse" else "Expand",
                onClick = onToggleExpand,
                modifier = Modifier.weight(1f)
            ) {
                SoloLiveExpandCollapseIcon(expanded = expanded, modifier = Modifier.size(26.dp))
            }
        }

        // Row 2 (Expandable): Camera | Fill Light | Room Intro | Share | Settings
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                SoloLiveToolbarCell(
                    label = "Camera",
                    showDot = cameraOn,
                    onClick = onToggleCamera,
                    modifier = Modifier.weight(1f)
                ) {
                    SoloLiveCameraIcon(cameraOn = cameraOn, modifier = Modifier.size(26.dp))
                }
                SoloLiveToolbarCell(
                    label = "Fill Light",
                    showDot = fillLightOn,
                    onClick = onCycleFillLight,
                    modifier = Modifier.weight(1f)
                ) {
                    SoloLiveFillLightIcon(fillLightOn = fillLightOn, modifier = Modifier.size(26.dp))
                }
                SoloLiveToolbarCell(
                    label = "Room Intro",
                    onClick = onOpenRoomIntro,
                    modifier = Modifier.weight(1f)
                ) {
                    SoloLiveRoomIntroIcon(modifier = Modifier.size(26.dp))
                }
                SoloLiveToolbarCell(
                    label = "Share",
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                ) {
                    SoloLiveShareIcon(modifier = Modifier.size(26.dp))
                }
                SoloLiveToolbarCell(
                    label = "Settings",
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    StudioSettingsGearIcon(modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}

@Composable
private fun SoloLiveToolbarCell(
    label: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box {
            iconContent()
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(HirayaLiveCtaCyan)
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Normal,
            color = Color.White.copy(alpha = 0.92f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SoloLiveFlipIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Camera body frame
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.12f, h * 0.12f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )
        // Top shutter notch
        drawLine(
            color = tint,
            start = Offset(w * 0.36f, h * 0.24f),
            end = Offset(w * 0.42f, h * 0.15f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.15f),
            end = Offset(w * 0.58f, h * 0.15f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.58f, h * 0.15f),
            end = Offset(w * 0.64f, h * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Circular flip arrows inside
        drawArc(
            color = tint,
            startAngle = 205f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.33f, h * 0.35f),
            size = Size(w * 0.34f, h * 0.32f),
            style = Stroke(width = stroke * 0.88f, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = 25f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.33f, h * 0.35f),
            size = Size(w * 0.34f, h * 0.32f),
            style = Stroke(width = stroke * 0.88f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun SoloLiveCreatorCenterIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Monitor screen
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.72f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.10f, h * 0.10f),
            style = Stroke(width = stroke)
        )
        // Trend line inside monitor
        val chart = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.38f)
            lineTo(w * 0.54f, h * 0.46f)
            lineTo(w * 0.70f, h * 0.32f)
        }
        drawPath(
            path = chart,
            color = tint,
            style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Stand
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.70f),
            end = Offset(w * 0.50f, h * 0.83f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.83f),
            end = Offset(w * 0.66f, h * 0.83f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun SoloLiveExpandCollapseIcon(
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SoloLiveCameraIcon(
    cameraOn: Boolean,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.28f),
            size = Size(w * 0.72f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.12f, h * 0.12f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = tint,
            radius = w * 0.12f,
            center = Offset(w * 0.50f, h * 0.52f),
            style = Stroke(width = stroke * 0.9f)
        )
        if (!cameraOn) {
            drawLine(
                color = tint,
                start = Offset(w * 0.20f, h * 0.20f),
                end = Offset(w * 0.80f, h * 0.82f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SoloLiveFillLightIcon(
    fillLightOn: Boolean,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()
        val bulbColor = if (fillLightOn) HirayaGold else tint

        // Bulb head
        drawArc(
            color = bulbColor,
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(w * 0.26f, h * 0.18f),
            size = Size(w * 0.48f, h * 0.48f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Base lines
        drawLine(
            color = bulbColor,
            start = Offset(w * 0.39f, h * 0.68f),
            end = Offset(w * 0.61f, h * 0.68f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = bulbColor,
            start = Offset(w * 0.42f, h * 0.79f),
            end = Offset(w * 0.58f, h * 0.79f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        if (!fillLightOn) {
            drawLine(
                color = tint,
                start = Offset(w * 0.22f, h * 0.20f),
                end = Offset(w * 0.78f, h * 0.82f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SoloLiveRoomIntroIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Pentagonal room badge outline
        val house = Path().apply {
            moveTo(w * 0.18f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.40f)
            lineTo(w * 0.82f, h * 0.80f)
            lineTo(w * 0.18f, h * 0.80f)
            close()
        }
        drawPath(
            path = house,
            color = tint,
            style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        // Inner pencil/intro lines
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.50f),
            end = Offset(w * 0.66f, h * 0.50f),
            strokeWidth = stroke * 0.88f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.64f),
            end = Offset(w * 0.56f, h * 0.64f),
            strokeWidth = stroke * 0.88f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun SoloLiveShareIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        val arrow = Path().apply {
            moveTo(w * 0.18f, h * 0.76f)
            quadraticTo(w * 0.24f, h * 0.42f, w * 0.56f, h * 0.42f)
            lineTo(w * 0.56f, h * 0.24f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.76f)
            lineTo(w * 0.56f, h * 0.58f)
            quadraticTo(w * 0.34f, h * 0.58f, w * 0.18f, h * 0.76f)
            close()
        }
        drawPath(
            path = arrow,
            color = tint,
            style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }
}
