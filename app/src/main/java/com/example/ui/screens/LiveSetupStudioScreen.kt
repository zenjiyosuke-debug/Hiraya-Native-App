package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    GAMES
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
        setupConfig: LiveRoomSetupConfig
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
    var title by remember { mutableStateOf("${account.displayName}'s HIRAYA Stage") }
    var seatCount by remember { mutableIntStateOf(initialRoomType.defaultMaxSeats.takeIf { it > 0 } ?: 6) }
    var multiGuestLayout by remember { mutableStateOf("asymmetric") }
    var audioLayout by remember { mutableStateOf("audio_9_standard") }
    var accessMode by remember { mutableStateOf("public") }
    var seatJoinMode by remember { mutableStateOf("open") }
    var category by remember { mutableStateOf("Chat") }
    var themeId by remember { mutableStateOf("hiraya_royal") }
    var micDecorId by remember { mutableStateOf("plus") }
    var voiceWaveId by remember { mutableStateOf("violet_pulse") }
    var selectedGame by remember { mutableStateOf(HirayaCatalogs.GAMES_LIST.first()) }
    var announcement by remember { mutableStateOf("Welcome ka-HIRAYA! Drop a gift & chill.") }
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
            LiveRoomType.VOICE -> if (audioLayout == "audio_12_classic") 11 else 8
            else -> seatCount.coerceIn(3, 11)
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
                backgroundId = HirayaCatalogs.LIVE_THEMES.firstOrNull { it.id == themeId }?.drawableKey ?: "home_bg",
                multiGuestLayout = multiGuestLayout,
                audioLayout = audioLayout,
                micDecorId = micDecorId,
                voiceWaveId = voiceWaveId,
                seatJoinMode = seatJoinMode,
                announcement = announcement,
                hashtags = if (selectedType == LiveRoomType.STANDARD_LIVE) selectedHashtags else emptyList(),
                selectedGame = if (selectedType == LiveRoomType.GAME_LIVE) selectedGame else ""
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

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0E091A))) {
        // 1. FULLSCREEN ADAPTIVE HIRAYA BACKGROUND STAGE
        if (coverUri != null) {
            AsyncImage(
                model = coverUri,
                contentDescription = "Stage backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            HirayaImage(
                urlOrKey = themeId.ifBlank { "home_bg" },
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
        if (selectedType != LiveRoomType.STANDARD_LIVE &&
            selectedType != LiveRoomType.CAMERA &&
            selectedType != LiveRoomType.GAME_LIVE &&
            effectId != "none"
        ) {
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
            // Top bar with mode indicator / close X
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.clickable { activeSheet = StudioToolSheet.SETTINGS }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (accessMode == "private") HirayaGold else HirayaLiveCtaCyan)
                        )
                        Text(
                            text = if (accessMode == "private") "Private Room" else "Public Stage",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .testTag("live_setup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Live Setup",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Translucent Room Setup Card (Cover + Title + Mode Sub-row)
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Square Cover Upload Thumbnail
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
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
                                .background(Color.Black.copy(alpha = 0.68f))
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Change cover",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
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
                                onValueChange = { if (it.length <= 60) title = it },
                                singleLine = true,
                                cursorBrush = SolidColor(HirayaLiveCtaCyan),
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                decorationBox = { inner ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (title.isEmpty()) {
                                            Text(
                                                "Enter a catchy room title...",
                                                color = Color.White.copy(alpha = 0.5f),
                                                fontSize = 14.sp,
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
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.clickable { activeSheet = StudioToolSheet.ANNOUNCEMENT }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = HirayaLiveCtaCyan,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = announcement.ifBlank { "Announcement" },
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.95f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            LiveRoomType.STANDARD_LIVE, LiveRoomType.CAMERA -> {
                                val visibleTags = if (hashtagsExpanded) DEFAULT_LIVE_HASHTAGS else DEFAULT_LIVE_HASHTAGS.take(2)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    visibleTags.forEach { tag ->
                                        val selected = tag in selectedHashtags
                                        Surface(
                                            color = if (selected) HirayaLiveCtaCyan else Color.White.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.clickable {
                                                selectedHashtags = if (selected) {
                                                    selectedHashtags - tag
                                                } else {
                                                    (selectedHashtags + tag).take(5)
                                                }
                                            }
                                        ) {
                                            Text(
                                                text = "# $tag ${if (selected) "✓" else "+"}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color(0xFF04131A) else Color.White
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.15f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable { hashtagsExpanded = !hashtagsExpanded }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (hashtagsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = "Toggle tags",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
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
            }

            Spacer(Modifier.height(8.dp))

            // 5 Category Chips Row (Solo LIVE, Multi-Guest & Audio LIVE)
            if (selectedType != LiveRoomType.GAME_LIVE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SETUP_CATEGORY_CHIPS.forEach { (label, value) ->
                        val isSelected = category.equals(label, true) || category.equals(value, true)
                        Surface(
                            color = if (isSelected) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.36f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.15f)
                            ),
                            modifier = Modifier.clickable { category = label }
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Active Event Strip (Solo LIVE only)
            if (selectedType != LiveRoomType.GAME_LIVE &&
                selectedType != LiveRoomType.MULTI_GUEST &&
                selectedType != LiveRoomType.VOICE
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.36f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clickable { activeSheet = StudioToolSheet.EVENTS }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = HirayaGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = selectedEventTitle,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = HirayaGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // 3. CENTER MODE-ADAPTIVE STAGE PREVIEW
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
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
                            audioLayout = audioLayout,
                            micDecorId = micDecorId,
                            voiceWaveId = voiceWaveId,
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
                    else -> {
                        // Centered Framed Portrait Camera Preview matching Web Solo LIVE (`00:43`)
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(276.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                        ) {
                            LiveCameraPreviewSurface(
                                useFrontCamera = useFrontCamera,
                                cameraEnabled = previewCamOn,
                                hasCameraPermission = hasCameraPermission,
                                filterId = filterId,
                                fillLightMode = fillLightMode,
                                effectId = effectId,
                                onRequestCameraPermission = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .clickable {
                                            if (!hasCameraPermission) camPermLauncher.launch(Manifest.permission.CAMERA)
                                            else previewCamOn = !previewCamOn
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (previewCamOn && hasCameraPermission) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                        contentDescription = "Toggle camera",
                                        tint = if (previewCamOn && hasCameraPermission) Color.White else HirayaRose,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .clickable { useFrontCamera = !useFrontCamera },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = "Flip camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode-Adaptive 5-Icon Studio Toolbar
                StudioBottomToolbarRow(
                    selectedType = selectedType,
                    hasBeautyOrFilter = filterId != "none" || fillLightMode != "off",
                    hasMagic = effectId != "none",
                    onFlipCamera = { useFrontCamera = !useFrontCamera },
                    onOpenSheet = { activeSheet = it }
                )

                // Primary Cyan Pill CTA: Go LIVE
                Box(modifier = Modifier.padding(horizontal = 24.dp)) {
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
                                    Brush.horizontalGradient(listOf(HirayaLiveCtaCyan, HirayaLiveCtaCyanDeep))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isBusy) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF04131A),
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Starting LIVE...",
                                        color = Color(0xFF04131A),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                }
                            } else {
                                Text(
                                    "Go LIVE",
                                    color = Color(0xFF04131A),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }

                // Bottom 4-Tab Live Mode Switcher Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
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
                                .weight(1f)
                                .clickable {
                                    selectedType = type
                                    if (type.defaultMaxSeats > 0) {
                                        seatCount = when (type) {
                                            LiveRoomType.MULTI_GUEST -> 5
                                            LiveRoomType.VOICE -> 8
                                            else -> type.defaultMaxSeats
                                        }
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .testTag("setup_type_${type.value}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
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
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = HirayaSurface
        ) {
            SyncImmersiveDialogWindow()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheet) {
                    StudioToolSheet.SEATS -> {
                        Text("Seats & Stage Layout", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        if (selectedType == LiveRoomType.VOICE) {
                            Text("Audio Layout", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                            HirayaCatalogs.VOICE_LAYOUTS.forEach { (id, label) ->
                                val selected = audioLayout == id
                                Surface(
                                    color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.fillMaxWidth().clickable { audioLayout = id }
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
                        } else {
                            Text("Total Stage Boxes", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                            val seatOptions = listOf(4 to 3, 6 to 5, 9 to 8, 12 to 11)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                seatOptions.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { (totalBoxes, guests) ->
                                            val selected = seatCount == guests
                                            Surface(
                                                color = if (selected) HirayaViolet else HirayaInnerPanel,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                                modifier = Modifier.weight(1f).clickable { seatCount = guests }
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$totalBoxes (1 Host + $guests)",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.5.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text("Empty Mic Icon", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            HirayaCatalogs.MIC_DECORS.forEach { (id, label) ->
                                val selected = micDecorId == id
                                Surface(
                                    color = if (selected) HirayaViolet.copy(alpha = 0.28f) else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.weight(1f).clickable { micDecorId = id }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MicDecorSlotIcon(decorId = id, isLocked = false, size = 28.dp)
                                        Text(label.split(" ").last(), fontSize = 10.sp, color = Color.White)
                                    }
                                }
                            }
                        }

                        Text("Guest Seat Join Mode", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("open" to "Open Mode", "invitation" to "Invitation Mode").forEach { (mode, label) ->
                                val selected = seatJoinMode == mode
                                Surface(
                                    color = if (selected) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.weight(1f).clickable { seatJoinMode = mode }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    StudioToolSheet.THEME -> {
                        Text("Room Theme & Stage Styling", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        val tabs = listOf("Theme", "Layout", "Background", "Mic Decor", "Voice Waves")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tabs.forEachIndexed { idx, label ->
                                val active = themeSheetTab == idx
                                Surface(
                                    color = if (active) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (active) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.clickable { themeSheetTab = idx }
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else HirayaTextSecondary
                                    )
                                }
                            }
                        }

                        when (themeSheetTab) {
                            0 -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(HirayaCatalogs.LIVE_THEMES, key = { it.id }) { preset ->
                                        val selected = themeId == preset.id && coverUri == null
                                        Column(
                                            modifier = Modifier
                                                .width(96.dp)
                                                .clickable {
                                                    coverUri = null
                                                    themeId = preset.id
                                                },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            HirayaImage(
                                                urlOrKey = preset.drawableKey,
                                                contentDescription = preset.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(120.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = if (selected) 2.dp else 1.dp,
                                                        color = if (selected) HirayaLiveCtaCyan else HirayaBorder,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                            )
                                            Text(
                                                text = preset.name,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) HirayaLiveCtaCyan else HirayaTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            1 -> {
                                if (selectedType == LiveRoomType.VOICE) {
                                    HirayaCatalogs.VOICE_LAYOUTS.forEach { (id, label) ->
                                        val selected = audioLayout == id
                                        Surface(
                                            color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                            modifier = Modifier.fillMaxWidth().clickable { audioLayout = id }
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
                                } else {
                                    listOf(
                                        "asymmetric" to "Hero Host + Grid (Recommended)",
                                        "grid" to "Uniform Stage Grid"
                                    ).forEach { (id, label) ->
                                        val selected = multiGuestLayout == id
                                        Surface(
                                            color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                            modifier = Modifier.fillMaxWidth().clickable { multiGuestLayout = id }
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
                            2 -> {
                                Surface(
                                    color = HirayaInnerPanel,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = HirayaLiveCtaCyan)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Custom Photo Backdrop", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("Pick an image from your gallery for this stage", color = HirayaTextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                            3 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    HirayaCatalogs.MIC_DECORS.forEach { (id, label) ->
                                        val selected = micDecorId == id
                                        Surface(
                                            color = if (selected) HirayaViolet.copy(alpha = 0.28f) else HirayaInnerPanel,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                            modifier = Modifier.weight(1f).clickable { micDecorId = id }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                MicDecorSlotIcon(decorId = id, isLocked = false, size = 30.dp)
                                                Text(label.split(" ").last(), fontSize = 10.sp, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                HirayaCatalogs.VOICE_WAVES.forEach { (id, label) ->
                                    val selected = voiceWaveId == id
                                    Surface(
                                        color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                        modifier = Modifier.fillMaxWidth().clickable { voiceWaveId = id }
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
                    }

                    StudioToolSheet.BEAUTY -> {
                        Text("Camera Beauty & Filter", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LIVE_BEAUTY_FILTERS, key = { it.id }) { preset ->
                                val selected = filterId == preset.id
                                Surface(
                                    color = if (selected) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.clickable { filterId = preset.id }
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
                        Text("Fill Light Rim", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("off" to "Off", "soft" to "Soft White", "warm" to "Warm Halo").forEach { (mode, label) ->
                                val selected = fillLightMode == mode
                                Surface(
                                    color = if (selected) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.weight(1f).clickable { fillLightMode = mode }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                Surface(
                                    color = if (selected) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.clickable { effectId = eff.id }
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

                    StudioToolSheet.MIXER -> {
                        Text("Audio Mixer & Voice Aura", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        Text("Mic Speaking Aura Ring", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        HirayaCatalogs.VOICE_WAVES.forEach { (id, label) ->
                            val selected = voiceWaveId == id
                            Surface(
                                color = if (selected) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                modifier = Modifier.fillMaxWidth().clickable { voiceWaveId = id }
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

                    StudioToolSheet.ANNOUNCEMENT, StudioToolSheet.SETTINGS -> {
                        Text("Room Settings & Welcome Notice", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = announcement,
                            onValueChange = { if (it.length <= 280) announcement = it },
                            label = { Text("Room Welcome Notice") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Access Mode", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("public" to "Public Stage", "private" to "Private (Approval)").forEach { (mode, label) ->
                                val selected = accessMode == mode
                                Surface(
                                    color = if (selected) HirayaViolet else HirayaInnerPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                    modifier = Modifier.weight(1f).clickable { accessMode = mode }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        if (selectedType == LiveRoomType.MULTI_GUEST || selectedType == LiveRoomType.VOICE) {
                            Text("Guest Seat Join Mode", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("open" to "Open Mode", "invitation" to "Invitation Mode").forEach { (mode, label) ->
                                    val selected = seatJoinMode == mode
                                    Surface(
                                        color = if (selected) HirayaViolet else HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (selected) HirayaLiveCtaCyan else HirayaBorder),
                                        modifier = Modifier.weight(1f).clickable { seatJoinMode = mode }
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val gridHeight = minOf(maxWidth * 0.90f, maxHeight).coerceAtLeast(180.dp)
        if (guestSeatCount == 5 && layoutVariant != "grid") {
            // Authentic 1+5 Asymmetric Layout: 2x2 Host on top-left + Seats 1,2 stacked right + 3,4,5 bottom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.26f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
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
                            seatNumber = 1,
                            micDecorId = micDecorId,
                            iconSize = 30.dp,
                            onTap = onTapEmptySeat,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        SetupEmptySeatTile(
                            seatNumber = 2,
                            micDecorId = micDecorId,
                            iconSize = 30.dp,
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
                    (3..5).forEach { seatNum ->
                        SetupEmptySeatTile(
                            seatNumber = seatNum,
                            micDecorId = micDecorId,
                            iconSize = 30.dp,
                            onTap = onTapEmptySeat,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        } else {
            val cols = when {
                guestSeatCount <= 3 -> 2
                guestSeatCount <= 8 -> 3
                else -> 4
            }
            val totalTiles = 1 + guestSeatCount
            val rows = (totalTiles + cols - 1) / cols

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.26f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            ) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            if (idx >= totalTiles) {
                                Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                            } else if (idx == 0) {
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
                                    seatNumber = idx,
                                    micDecorId = micDecorId,
                                    iconSize = if (guestSeatCount >= 8) 26.dp else 32.dp,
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
            .background(Color.Black.copy(alpha = 0.35f))
            .border(0.5.dp, Color.White.copy(alpha = 0.16f))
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
                    isSpeaking = true,
                    size = 48.dp
                ) {
                    HirayaAvatar(
                        imageUrl = account.profilePicture,
                        displayName = account.displayName,
                        size = 44.dp,
                        showRing = false
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (accessMode == "private") "Private" else "Host",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HirayaLiveCtaCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clickable {
                            if (!hasCameraPermission) onRequestCamPerm() else onToggleCam()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (previewCamOn && hasCameraPermission) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = "Toggle cam",
                        tint = if (previewCamOn && hasCameraPermission) Color.White else HirayaRose,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(onClick = onFlipCam),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = "Flip cam",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = account.displayName,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = HirayaLiveCtaCyan,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun SetupEmptySeatTile(
    seatNumber: Int,
    micDecorId: String,
    iconSize: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.5.dp, Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onTap)
    ) {
        Text(
            text = "$seatNumber",
            fontSize = 9.5.sp,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
        )
        Box(modifier = Modifier.align(Alignment.Center)) {
            MicDecorSlotIcon(
                decorId = micDecorId,
                isLocked = false,
                size = iconSize
            )
        }
    }
}

@Composable
private fun AudioSetupStagePreview(
    account: UserAccount,
    audioLayout: String,
    micDecorId: String,
    voiceWaveId: String,
    onTapSlot: () -> Unit
) {
    val guestSlots = if (audioLayout == "audio_12_classic") 11 else 8
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MicWaveAvatarRing(voiceWaveId = voiceWaveId, isSpeaking = true, size = 76.dp) {
                HirayaAvatar(
                    imageUrl = account.profilePicture,
                    displayName = account.displayName,
                    size = 70.dp,
                    showRing = false
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.offset(y = (-8).dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = HirayaLiveCtaCyan, modifier = Modifier.size(11.dp))
                    Text(
                        text = account.displayName.substringBefore(" "),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        if (audioLayout == "audio_9_pyramid") {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                (1..3).forEach { idx -> AudioSlotPreviewItem(idx, micDecorId, onTapSlot) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (4..8).forEach { idx -> AudioSlotPreviewItem(idx, micDecorId, onTapSlot) }
            }
        } else {
            val cols = 4
            val rows = (guestSlots + cols - 1) / cols
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c + 1
                            if (idx <= guestSlots) {
                                AudioSlotPreviewItem(idx, micDecorId, onTapSlot)
                            } else {
                                Spacer(Modifier.size(44.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioSlotPreviewItem(
    number: Int,
    micDecorId: String,
    onTap: () -> Unit
) {
    Column(
        modifier = Modifier.clickable(onClick = onTap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MicDecorSlotIcon(decorId = micDecorId, isLocked = false, size = 44.dp)
        Text(
            text = "Seat $number",
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.72f)
        )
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
                StudioToolbarItem(Icons.Rounded.Group, "Seats") { onOpenSheet(StudioToolSheet.SEATS) }
                StudioToolbarItem(Icons.Rounded.Image, "Theme") { onOpenSheet(StudioToolSheet.THEME) }
                StudioToolbarItem(Icons.Rounded.AutoFixHigh, "Beauty", hasBeautyOrFilter) { onOpenSheet(StudioToolSheet.BEAUTY) }
                StudioToolbarItem(Icons.Rounded.AutoAwesome, "Magic", hasMagic) { onOpenSheet(StudioToolSheet.MAGIC) }
                StudioToolbarItem(Icons.Rounded.Settings, "Settings") { onOpenSheet(StudioToolSheet.SETTINGS) }
            }
            LiveRoomType.STANDARD_LIVE, LiveRoomType.CAMERA -> {
                StudioToolbarItem(Icons.Rounded.Cameraswitch, "Flip", onClick = onFlipCamera)
                StudioToolbarItem(Icons.Rounded.AutoFixHigh, "Beauty", hasBeautyOrFilter) { onOpenSheet(StudioToolSheet.BEAUTY) }
                StudioToolbarItem(Icons.Rounded.AutoAwesome, "Magic", hasMagic) { onOpenSheet(StudioToolSheet.MAGIC) }
                StudioToolbarItem(Icons.Rounded.EmojiEvents, "Events") { onOpenSheet(StudioToolSheet.EVENTS) }
                StudioToolbarItem(Icons.Rounded.Settings, "Settings") { onOpenSheet(StudioToolSheet.SETTINGS) }
            }
            LiveRoomType.VOICE -> {
                StudioToolbarItem(Icons.Rounded.Group, "Seats") { onOpenSheet(StudioToolSheet.SEATS) }
                StudioToolbarItem(Icons.Rounded.Image, "Theme") { onOpenSheet(StudioToolSheet.THEME) }
                StudioToolbarItem(Icons.Rounded.GraphicEq, "Mixer") { onOpenSheet(StudioToolSheet.MIXER) }
                StudioToolbarItem(Icons.Rounded.EmojiEvents, "Events") { onOpenSheet(StudioToolSheet.EVENTS) }
                StudioToolbarItem(Icons.Rounded.Settings, "Settings") { onOpenSheet(StudioToolSheet.SETTINGS) }
            }
            LiveRoomType.GAME_LIVE -> {
                StudioToolbarItem(Icons.Rounded.SportsEsports, "Games") { onOpenSheet(StudioToolSheet.GAMES) }
                StudioToolbarItem(Icons.Rounded.EmojiEvents, "Events") { onOpenSheet(StudioToolSheet.EVENTS) }
                StudioToolbarItem(Icons.Rounded.AutoFixHigh, "Beauty", hasBeautyOrFilter) { onOpenSheet(StudioToolSheet.BEAUTY) }
                StudioToolbarItem(Icons.Rounded.Cameraswitch, "Flip", onClick = onFlipCamera)
                StudioToolbarItem(Icons.Rounded.Settings, "Settings") { onOpenSheet(StudioToolSheet.SETTINGS) }
            }
        }
    }
}

@Composable
private fun StudioToolbarItem(
    icon: ImageVector,
    label: String,
    showDot: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(24.dp)
            )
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
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1
        )
    }
}
