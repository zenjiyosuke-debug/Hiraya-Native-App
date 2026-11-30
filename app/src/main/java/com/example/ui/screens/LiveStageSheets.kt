package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveSeatRequest
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.repository.YouTubeSearchResult
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid

private data class MenuToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val badge: String? = null,
    val testTagName: String? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThreeLineMenuBottomSheet(
    room: LiveRoom,
    isHost: Boolean,
    isSeatedGuest: Boolean,
    canManageYouTube: Boolean,
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    pendingRequestsCount: Int,
    hasActiveBeautyOrEffect: Boolean,
    onDismiss: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenSeats: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenStickers: () -> Unit,
    onOpenPk: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenRankings: () -> Unit,
    onOpenViewers: () -> Unit,
    onMinimize: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val roomTools = buildList {
        if (isHost || isSeatedGuest) {
            add(
                MenuToolItem(
                    id = "mic",
                    label = if (micEnabled) "Mic On" else "Muted",
                    icon = if (micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    active = micEnabled,
                    onClick = { onToggleMic(); onDismiss() }
                )
            )
            if (!room.typeEnum.isVoiceOnly) {
                add(
                    MenuToolItem(
                        id = "cam",
                        label = if (cameraEnabled) "Cam On" else "Cam Off",
                        icon = if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        active = cameraEnabled,
                        onClick = { onToggleCamera(); onDismiss() }
                    )
                )
                if (cameraEnabled) {
                    add(
                        MenuToolItem(
                            id = "flip",
                            label = "Flip Cam",
                            icon = Icons.Rounded.Cameraswitch,
                            onClick = { onFlipCamera(); onDismiss() }
                        )
                    )
                }
            }
        }
        if (room.maxSeats > 0) {
            add(
                MenuToolItem(
                    id = "seats",
                    label = "Seats",
                    icon = Icons.Rounded.Group,
                    badge = if (pendingRequestsCount > 0) "$pendingRequestsCount" else null,
                    onClick = { onDismiss(); onOpenSeats() }
                )
            )
        }
        if (isHost) {
            add(
                MenuToolItem(
                    id = "pk",
                    label = "PK Battle",
                    icon = Icons.Rounded.EmojiEvents,
                    onClick = { onDismiss(); onOpenPk() }
                )
            )
        }
        if (!room.typeEnum.isVoiceOnly) {
            add(
                MenuToolItem(
                    id = "beauty",
                    label = "Filter & FX",
                    icon = Icons.Rounded.AutoFixHigh,
                    active = hasActiveBeautyOrEffect,
                    onClick = { onDismiss(); onOpenCustomize() }
                )
            )
        } else {
            add(
                MenuToolItem(
                    id = "effects",
                    label = "Stage FX",
                    icon = Icons.Rounded.AutoAwesome,
                    active = hasActiveBeautyOrEffect,
                    onClick = { onDismiss(); onOpenCustomize() }
                )
            )
        }
        add(
            MenuToolItem(
                id = "stickers",
                label = "Stickers",
                icon = Icons.Rounded.SentimentSatisfiedAlt,
                onClick = { onDismiss(); onOpenStickers() }
            )
        )
    }

    val otherTools = buildList {
        if (canManageYouTube) {
            add(
                MenuToolItem(
                    id = "youtube",
                    label = "YouTube",
                    icon = Icons.Rounded.PlayCircle,
                    testTagName = "live_youtube_button",
                    onClick = { onDismiss(); onOpenYouTube() }
                )
            )
        }
        add(
            MenuToolItem(
                id = "tasks",
                label = "Daily Tasks",
                icon = Icons.Rounded.Star,
                onClick = { onDismiss(); onOpenTasks() }
            )
        )
        add(
            MenuToolItem(
                id = "rankings",
                label = "Rankings",
                icon = Icons.Rounded.Leaderboard,
                onClick = { onDismiss(); onOpenRankings() }
            )
        )
        add(
            MenuToolItem(
                id = "viewers",
                label = "Viewers",
                icon = Icons.Rounded.People,
                onClick = { onDismiss(); onOpenViewers() }
            )
        )
        add(
            MenuToolItem(
                id = "minimize",
                label = "Minimize",
                icon = Icons.Rounded.Minimize,
                onClick = { onDismiss(); onMinimize() }
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HirayaSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Stage Tools",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = room.title.ifBlank { room.hostName },
                        fontSize = 11.5.sp,
                        color = HirayaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close menu", tint = HirayaTextSecondary)
                }
            }

            MenuToolSection("Room Tools", roomTools)
            MenuToolSection("Other & Stage Tools", otherTools)
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MenuToolSection(
    title: String,
    itemsList: List<MenuToolItem>
) {
    if (itemsList.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = HirayaTextSecondary
        )
        itemsList.chunked(5).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { tool ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = tool.onClick)
                            .then(
                                if (tool.testTagName != null) Modifier.testTag(tool.testTagName) else Modifier
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box {
                            Surface(
                                color = if (tool.active) HirayaViolet.copy(alpha = 0.28f) else HirayaInnerPanel,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (tool.active) HirayaVioletBright else Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = if (tool.active) HirayaVioletSoft else Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            if (!tool.badge.isNullOrBlank()) {
                                Surface(
                                    color = HirayaCrimson,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tool.badge,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = tool.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HirayaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(5 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveStickersBottomSheet(
    onDismiss: () -> Unit,
    onPickSticker: (LiveStickerChoice) -> Unit
) {
    val tabs = listOf(
        "reactions" to "Reactions",
        "cute" to "Cute & Love",
        "party" to "Party & VIP",
        "moods" to "Moods"
    )
    var category by remember { mutableStateOf("reactions") }
    val items = remember(category) { LIVE_STAGE_STICKERS.filter { it.category == category } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = HirayaViolet.copy(alpha = 0.25f),
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(15.dp))
                        }
                    }
                    Column {
                        Text("Stickers", fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Tap a sticker to send it on stage", fontSize = 10.5.sp, color = HirayaTextMuted)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close stickers", tint = HirayaTextSecondary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tabs.forEach { (id, label) ->
                    val active = category == id
                    Column(
                        modifier = Modifier.clickable { category = id },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) Color(0xFFC084FC) else HirayaTextMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color(0xFFC084FC) else Color.Transparent)
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(HirayaVoid)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { sticker ->
                    Surface(
                        color = HirayaSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.clickable {
                            onPickSticker(sticker)
                            onDismiss()
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = sticker.emoji, fontSize = 26.sp)
                            Text(
                                text = sticker.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoomStageCustomizeSheet(
    isVoiceOnly: Boolean,
    filterId: String,
    fillLightMode: String,
    effectId: String,
    onSelectFilter: (String) -> Unit,
    onSelectFillLight: (String) -> Unit,
    onSelectEffect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Stage Filter & Magic Effects", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)

            if (!isVoiceOnly) {
                Text("Color Filter", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LIVE_BEAUTY_FILTERS.forEach { preset ->
                        val active = filterId == preset.id
                        Surface(
                            color = if (active) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (active) HirayaLiveCtaCyan else Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.clickable { onSelectFilter(preset.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(preset.accentHex))
                                Text(preset.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }

                Text("Ring Fill Light", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("off" to "Off", "soft" to "Soft", "warm" to "Warm").forEach { (id, label) ->
                        val active = fillLightMode == id
                        Surface(
                            color = if (active) HirayaViolet else HirayaInnerPanel,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) HirayaVioletBright else Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.weight(1f).clickable { onSelectFillLight(id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Flare, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Text("Stage Effects", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LIVE_MAGIC_EFFECTS.forEach { preset ->
                    val active = effectId == preset.id
                    Surface(
                        color = if (active) HirayaViolet.copy(alpha = 0.28f) else HirayaInnerPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) preset.accentColor else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.clickable { onSelectEffect(preset.id) }
                    ) {
                        Text(
                            text = preset.label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveViewersSheet(
    viewers: List<LiveRoomViewer>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveSeatRequestsSheet(
    room: LiveRoom,
    isHost: Boolean,
    seats: List<LiveRoomSeat>,
    seatRequests: List<LiveSeatRequest>,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onUpdateSeatCount: (LiveRoom, Int) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val activeBoxPreset = when {
        room.maxSeats <= 3 -> 4
        room.maxSeats <= 5 -> 6
        room.maxSeats <= 8 -> 9
        else -> 12
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Seats & Guest Requests (${seatRequests.size})", style = MaterialTheme.typography.titleLarge)

            if (isHost && !room.typeEnum.isVoiceOnly) {
                Text("Seat Box Grid Slots", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 6, 9, 12).forEach { totalBoxes ->
                        val selected = activeBoxPreset == totalBoxes
                        Surface(
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) HirayaLiveCtaCyan else HirayaBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSeatCount(room, totalBoxes) }
                                .testTag("live_seat_count_$totalBoxes")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$totalBoxes Slots",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            if (isHost && room.maxSeats > 0) {
                Text("Seat Locks (Tap to toggle)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0 until room.maxSeats).forEach { idx ->
                        val locked = idx in room.lockedSeats
                        val occupied = seats.any { it.seatIndex == idx }
                        Surface(
                            color = if (locked) Color(0xFF45121B) else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (locked) HirayaCrimson else HirayaBorder),
                            modifier = Modifier.clickable(enabled = !occupied) { onToggleSeatLock(room, idx) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (locked) Color(0xFFFDA4AF) else HirayaEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (occupied) "Seat ${idx + 1} (Busy)" else "Seat ${idx + 1}",
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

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
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveDailyTasksSheet(
    room: LiveRoom,
    dailyTask: RoomDailyTaskDoc?,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(1) } // Default to Daily Task (`01:45–01:54`)
    val task = dailyTask ?: RoomDailyTaskDoc(roomId = room.id)
    val beanTarget = 50
    val beanProgress = (task.beansReceived.toFloat() / beanTarget.toFloat()).coerceIn(0f, 1f)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Tabs matching Web `01:45–01:54`: Showdown | Daily Task | Real-time Heat List
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Showdown", "Daily Task", "Real-time Heat").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        color = if (active) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (active) HirayaLiveCtaCyan else HirayaBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else HirayaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    NeonBorderCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Hourly Showdown", style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold, fontWeight = FontWeight.Bold))
                            Text(
                                text = "Current Room Score: ${room.diamondScore} Diamonds · ${room.heatScore} Heat",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White)
                            )
                            Text(
                                text = "Climb the live stage leaderboard by receiving gifts and active hearts.",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                            )
                        }
                    }
                }
                1 -> {
                    NeonBorderCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daily Milestone",
                                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${task.beansReceived} / $beanTarget Beans",
                                    style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold, fontWeight = FontWeight.Bold)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { beanProgress },
                                color = HirayaLiveCtaCyan,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TaskMetricMini("Givers", task.uniqueGiversCount.toString(), Modifier.weight(1f))
                                TaskMetricMini("Guests", task.uniqueGuestsCount.toString(), Modifier.weight(1f))
                                TaskMetricMini("Hearts", task.heartCount.toString(), Modifier.weight(1f))
                            }
                        }
                    }

                    Text("Weekly Streak (Mon – Sun)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        days.forEachIndexed { idx, day ->
                            val unlocked = idx == 0 && task.beansReceived > 0
                            Surface(
                                color = if (unlocked) HirayaViolet.copy(alpha = 0.35f) else HirayaSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (unlocked) HirayaGold else HirayaBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(day, fontSize = 9.5.sp, color = HirayaTextSecondary, fontWeight = FontWeight.Bold)
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = if (unlocked) HirayaGold else HirayaTextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    NeonBorderCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                                Text("Real-time Heat", style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                            }
                            Text("Room Heat: ${room.heatScore}", style = MaterialTheme.typography.titleMedium.copy(color = HirayaGold, fontWeight = FontWeight.ExtraBold))
                            Text("Category: ${room.category.ifBlank { "Live Room" }}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TaskMetricMini(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = HirayaSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, fontSize = 10.sp, color = HirayaTextMuted)
        }
    }
}

@Composable
internal fun LivePkChallengeDialog(
    currentRoomId: String,
    currentUid: String,
    otherLiveRooms: List<LiveRoom>,
    onChallenge: (LiveRoom) -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = otherLiveRooms.filter { it.id != currentRoomId && it.hostUid != currentUid }
    AlertDialog(
        onDismissRequest = onDismiss,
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
                                .clickable { onChallenge(target) },
                            color = HirayaSurface,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveYouTubeSearchSheet(
    room: LiveRoom,
    youtubeQuery: String,
    youtubeResults: List<YouTubeSearchResult>,
    isSearchingYoutube: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onStartYouTube: (YouTubeSearchResult) -> Unit,
    onStopYouTube: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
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
                    TextButton(onClick = { onStopYouTube(); onDismiss() }) {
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
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search music videos, karaoke, OPM...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("youtube_search_input")
                )
                IconButton(
                    onClick = { if (youtubeQuery.isNotBlank()) onSearch(youtubeQuery) },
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
                                .clickable { onStartYouTube(item); onDismiss() },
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
                                    Text(item.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(item.channelTitle, style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary), maxLines = 1)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveEventInfoSheet(
    event: HirayaEvent,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                HirayaImage(
                    urlOrKey = event.bannerUrl.ifBlank { event.badge },
                    contentDescription = event.title,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(event.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            if (event.subtitle.isNotBlank()) {
                Text(event.subtitle, fontSize = 13.sp, color = HirayaTextSecondary)
            }
            if (event.rewardHighlight.isNotBlank()) {
                Text("Reward: ${event.rewardHighlight}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = HirayaGold)
            }
            if (event.endsAtLabel.isNotBlank()) {
                Text(event.endsAtLabel, fontSize = 11.5.sp, color = HirayaTextMuted)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
