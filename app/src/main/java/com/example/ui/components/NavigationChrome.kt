package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.TimeUtils
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.NotificationItem
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaLiveRed
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid

enum class HirayaMainTab(val label: String, val icon: ImageVector) {
    LIVE("Live", Icons.Rounded.LiveTv),
    PARTY("Party", Icons.Rounded.Groups),
    FEED("Feed", Icons.Rounded.AutoAwesome),
    CHATS("Chats", Icons.Rounded.ChatBubble),
    ME("Me", Icons.Rounded.Person)
}

@Composable
fun HirayaTopBar(
    diamonds: Int,
    unreadNotifications: Int,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = HirayaVoid.copy(alpha = 0.94f),
        border = BorderStroke(0.5.dp, HirayaBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HirayaLogoWordmark(fontSizeSp = 20)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiamondPill(
                    amount = diamonds,
                    onClick = onOpenWallet,
                    modifier = Modifier.testTag("topbar_wallet_pill")
                )
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search creators and rooms",
                        tint = HirayaTextPrimary
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = HirayaLiveRed) {
                                    Text(
                                        text = if (unreadNotifications > 99) "99+" else unreadNotifications.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifications",
                            tint = HirayaTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HirayaBottomNavBar(
    activeTab: HirayaMainTab,
    unreadChatsCount: Int,
    onSelectTab: (HirayaMainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = HirayaObsidian.copy(alpha = 0.98f),
        border = BorderStroke(0.5.dp, HirayaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            HirayaMainTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                if (tab == HirayaMainTab.FEED) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    Brush.linearGradient(listOf(HirayaViolet, HirayaMagenta, HirayaGold))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF392363), Color(0xFF531E49)))
                                }
                            )
                            .border(1.5.dp, HirayaGold.copy(alpha = 0.7f), CircleShape)
                            .clickable { onSelectTab(tab) }
                            .testTag("bottom_nav_feed"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Feed & Hub",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("bottom_nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (tab == HirayaMainTab.CHATS && unreadChatsCount > 0) {
                                    Badge(containerColor = HirayaLiveRed) {
                                        Text(
                                            text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                            color = Color.White,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) HirayaVioletSoft else HirayaTextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) HirayaVioletSoft else HirayaTextMuted
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HirayaNavRail(
    activeTab: HirayaMainTab,
    unreadChatsCount: Int,
    onSelectTab: (HirayaMainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = HirayaObsidian,
        contentColor = HirayaTextPrimary
    ) {
        Spacer(Modifier.height(12.dp))
        HirayaMainTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == activeTab,
                onClick = { onSelectTab(tab) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (tab == HirayaMainTab.CHATS && unreadChatsCount > 0) {
                                Badge(containerColor = HirayaLiveRed) {
                                    Text(unreadChatsCount.toString(), color = Color.White, fontSize = 9.sp)
                                }
                            }
                        }
                    ) {
                        Icon(tab.icon, contentDescription = tab.label)
                    }
                },
                label = { Text(tab.label) }
            )
        }
    }
}

@Composable
fun MinimizedRoomPipBar(
    room: LiveRoom,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clickable(onClick = onRestore)
            .testTag("minimized_room_pip"),
        color = Color(0xFF23173D),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HirayaViolet.copy(alpha = 0.7f)),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HirayaAvatar(
                imageUrl = room.hostAvatar,
                displayName = room.hostName,
                size = 38.dp,
                isOnline = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiveBadge()
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Tap to return to ${room.hostName}'s room",
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Leave minimized room", tint = HirayaTextSecondary)
            }
        }
    }
}

@Composable
fun SearchOverlayDialog(
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    onDismiss: () -> Unit,
    onSelectRoom: (LiveRoom) -> Unit,
    onSelectMember: (MemberDirectoryProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val cleanQuery = query.trim().lowercase()

    val matchedRooms = remember(cleanQuery, liveRooms) {
        if (cleanQuery.isBlank()) liveRooms.take(6)
        else liveRooms.filter {
            it.title.lowercase().contains(cleanQuery) ||
                it.hostName.lowercase().contains(cleanQuery) ||
                it.hostBigoId.lowercase().contains(cleanQuery)
        }.take(12)
    }

    val matchedMembers = remember(cleanQuery, members) {
        if (cleanQuery.isBlank()) members.take(8)
        else members.filter {
            it.displayName.lowercase().contains(cleanQuery) ||
                it.username.lowercase().contains(cleanQuery) ||
                it.bigoId.lowercase().contains(cleanQuery)
        }.take(20)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = HirayaObsidian,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, HirayaBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Search HIRAYA", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close search")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search creators, @username, rooms, ID...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_overlay_input")
                )

                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (matchedRooms.isNotEmpty()) {
                        item {
                            Text(
                                text = "Live & Party Rooms",
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold)
                            )
                        }
                        items(matchedRooms, key = { "room_${it.id}" }) { room ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onSelectRoom(room)
                                    },
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HirayaAvatar(room.hostAvatar, room.hostName, size = 40.dp, isOnline = true)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(room.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "${room.hostName} · ${room.typeEnum.label}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                    LiveBadge()
                                }
                            }
                        }
                    }

                    if (matchedMembers.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "HIRAYA Members",
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaVioletSoft)
                            )
                        }
                        items(matchedMembers, key = { "mem_${it.uid}" }) { m ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onSelectMember(m)
                                    },
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HirayaAvatar(m.profilePicture, m.displayName, size = 40.dp, role = m.familyRole, isOnline = m.isOnline)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "@${m.username} · ID ${m.bigoId}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                    RoleBadge(role = m.familyRole)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    notifications: List<NotificationItem>,
    onDismiss: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Notifications", style = MaterialTheme.typography.titleLarge)
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "You're all caught up on HIRAYA alerts.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNotificationClick(item) },
                            color = if (item.read) HirayaSurface else HirayaSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (item.read) HirayaBorder else HirayaViolet.copy(alpha = 0.6f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = TimeUtils.formatRelativeTime(item.createdAt),
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                    )
                                }
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
