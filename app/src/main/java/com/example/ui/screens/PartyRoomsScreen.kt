package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid

@Composable
fun PartyRoomsScreen(
    liveRooms: List<LiveRoom>,
    onEnterRoom: (LiveRoom) -> Unit,
    onStartPartyRoom: (LiveRoomType) -> Unit
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0=All Party, 1=Voice, 2=Multi-Guest/Video

    val partyRooms = remember(liveRooms, modeTab) {
        val base = liveRooms.filter { it.typeEnum.isParty || it.maxSeats > 0 }
        when (modeTab) {
            1 -> base.filter { it.typeEnum == LiveRoomType.VOICE }
            2 -> base.filter { it.typeEnum == LiveRoomType.MULTI_GUEST || it.typeEnum == LiveRoomType.VIDEO }
            else -> base
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonBorderCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = HirayaGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HIRAYA Party & Voice Lounge", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Up to 12 interactive seats · Theme backgrounds & mic rings",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HirayaGradientButton(
                            text = "Start Voice Party",
                            onClick = { onStartPartyRoom(LiveRoomType.VOICE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("party_start_voice_button")
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clickable { onStartPartyRoom(LiveRoomType.MULTI_GUEST) }
                                .testTag("party_start_multiguest_button"),
                            color = HirayaSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.6f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Multi-Guest Stage",
                                    style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All Party", "Voice Rooms", "Multi-Guest").forEachIndexed { idx, label ->
                    val selected = modeTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { modeTab = idx },
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) Color.White else HirayaTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        if (partyRooms.isEmpty()) {
            item {
                NeonBorderCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = HirayaViolet, modifier = Modifier.size(40.dp))
                        Text("No active party rooms right now", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap Start Voice Party or Multi-Guest Stage above to open a room for the family.",
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                        )
                    }
                }
            }
        } else {
            items(partyRooms, key = { it.id }) { room ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEnterRoom(room) }
                        .testTag("party_room_${room.id}"),
                    color = HirayaSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HirayaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(HirayaSurface, Color(0xFF211738))
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HirayaAvatar(
                            imageUrl = room.hostAvatar,
                            displayName = room.hostName,
                            size = 56.dp,
                            isOnline = true
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiveBadge(room.typeEnum.label.uppercase())
                                Text(
                                    text = "${room.maxSeats} Seats",
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold)
                                )
                            }
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Host: ${room.hostName} · Heat ${room.heatScore}",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Join Party",
                            tint = HirayaMagenta
                        )
                    }
                }
            }
        }
    }
}
