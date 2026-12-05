package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.TimeUtils
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.GroupMessage
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import com.example.ui.components.ConnectionLostStateView
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.RoleBadge
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSkyBlueDeep
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid

@Composable
fun ChatsScreen(
    account: UserAccount,
    groupMessages: List<GroupMessage>,
    conversations: List<Conversation>,
    selectedConversationId: String?,
    directMessages: List<DirectMessage>,
    members: List<MemberDirectoryProfile>,
    isBusy: Boolean,
    onSendGroupMessage: (text: String, imageUri: Uri?, replyTo: GroupMessage?, onSent: () -> Unit) -> Unit,
    onDeleteGroupMessage: (String) -> Unit,
    onSelectConversation: (Conversation?) -> Unit,
    onOpenConversationWithMember: (MemberDirectoryProfile) -> Unit,
    onSendDirectMessage: (peer: MemberDirectoryProfile, text: String, imageUri: Uri?, onSent: () -> Unit) -> Unit,
    isLocalGuestSession: Boolean = LocalIsGuestPreviewSession.current,
    onRefreshNetwork: () -> Unit = {}
) {
    val networkState = LocalNetworkAppState.current
    val hideOnlineContent = !isLocalGuestSession && networkState.isContentHiddenForOffline
    val canExecuteOnline = isLocalGuestSession || networkState.canExecuteOnlineAction
    // Default to unified CHATS / Direct Messages hub (mode = 1) matching web walkthrough
    var mode by remember { mutableIntStateOf(1) }
    LaunchedEffect(selectedConversationId) {
        if (!selectedConversationId.isNullOrBlank()) mode = 1
    }

    val onlineCount = remember(members, canExecuteOnline) {
        if (!canExecuteOnline) 0 else members.count { it.isOnline }.coerceAtLeast(1)
    }
    val unreadDmCount = remember(conversations, account.uid, hideOnlineContent) {
        if (hideOnlineContent) 0 else conversations.sumOf { it.unreadCounts[account.uid] ?: 0 }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HirayaAppBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
        // Unified Messenger Header Card matching Web UnifiedChatsSection
        Surface(
            color = Color(0xFF0E0E12),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0x2AE7C067)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFFFF4D2), Color(0xFFF3C35F), Color(0xFFC58A2A))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = Color(0xFF14110A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HIRAYA Messages",
                                style = TextStyle(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0xFFFFF7D6), Color(0xFFF5CA69), Color(0xFFD49635))
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = if (!canExecuteOnline) HirayaTextMuted else HirayaEmerald,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = when {
                                        !canExecuteOnline && networkState.isReconnecting -> "Reconnecting…"
                                        !canExecuteOnline && networkState.isInGracePeriod -> "Connection lost"
                                        hideOnlineContent -> if (networkState.isRestoredAwaitingRefresh) "Back online · Tap refresh" else "Offline"
                                        else -> "$onlineCount online now"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (!canExecuteOnline) HirayaTextMuted else HirayaEmerald,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    ),
                                    modifier = Modifier.testTag("chats_presence_label")
                                )
                            }
                        }
                    }
                }

                // Capsule Pill Switcher: Group Chat | Direct Messages
                Surface(
                    color = Color(0xFF050507),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color(0x26E7C067)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf("Group Chat", "Direct Messages")
                        tabs.forEachIndexed { idx, label ->
                            val selected = mode == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        if (selected) {
                                            Modifier.background(
                                                Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        if (idx == 1) onSelectConversation(null)
                                        mode = idx
                                    }
                                    .padding(vertical = 8.dp, horizontal = 10.dp)
                                    .testTag("chats_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (idx == 0) Icons.Rounded.Forum else Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (idx == 1 && unreadDmCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFFE7B54F))
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (unreadDmCount > 99) "99+" else unreadDmCount.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color(0xFF14110A),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hideOnlineContent) {
            ConnectionLostStateView(
                networkState = networkState,
                onRefresh = onRefreshNetwork,
                modifier = Modifier.weight(1f)
            )
        } else if (mode == 0) {
            GroupChatPanel(
                account = account,
                messages = groupMessages,
                onlineCount = onlineCount,
                isBusy = isBusy,
                onBackToHub = { mode = 1 },
                onSend = onSendGroupMessage,
                onDelete = onDeleteGroupMessage,
                modifier = Modifier.weight(1f)
            )
        } else {
            DirectMessagesPanel(
                account = account,
                conversations = conversations,
                selectedConversationId = selectedConversationId,
                directMessages = directMessages,
                members = members,
                onlineCount = onlineCount,
                isBusy = isBusy,
                onOpenGroupChat = { mode = 0 },
                onSelectConversation = onSelectConversation,
                onOpenConversationWithMember = onOpenConversationWithMember,
                onSendDirectMessage = onSendDirectMessage,
                modifier = Modifier.weight(1f)
            )
        }
    }
    }
}

@Composable
private fun GroupChatPanel(
    account: UserAccount,
    messages: List<GroupMessage>,
    onlineCount: Int,
    isBusy: Boolean,
    onBackToHub: () -> Unit,
    onSend: (String, Uri?, GroupMessage?, () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHub)
    var input by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var replyTo by remember { mutableStateOf<GroupMessage?>(null) }
    val listState = rememberLazyListState()

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) imageUri = uri }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Sub-header with Back to Chats Hub
        Surface(
            color = Color(0xFF0E0E12),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBackToHub, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Chats",
                        tint = Color.White
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = HirayaGold,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HIRAYA Community Chat",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$onlineCount members active now",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = HirayaEmerald,
                            fontSize = 10.sp
                        )
                    )
                }
                Surface(
                    color = HirayaGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "GROUP",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HirayaGoldLight
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderUid == account.uid
                val canDelete = !msg.isDeleted && (isMine || account.roleEnum.isAdminRole)
                Surface(
                    color = if (isMine) Color(0xFF17140E) else Color(0xFF101014),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isMine) HirayaGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HirayaAvatar(msg.senderAvatar, msg.senderDisplayName, size = 32.dp, role = msg.senderRole)
                            Text(msg.senderDisplayName, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                            RoleBadge(msg.senderRole)
                            Spacer(Modifier.weight(1f))
                            Text(TimeUtils.formatRelativeTime(msg.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                            if (!msg.isDeleted) {
                                IconButton(onClick = { replyTo = msg }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Reply, contentDescription = "Reply", tint = HirayaTextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (canDelete) {
                                IconButton(onClick = { onDelete(msg.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = HirayaCrimson, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (msg.replyToSender.isNotBlank()) {
                            Surface(
                                color = Color(0xFF16161B),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Replying to ${msg.replyToSender}: ${msg.replyToText}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaGoldLight),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (msg.text.isNotBlank()) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (msg.isDeleted) HirayaTextMuted else HirayaTextPrimary
                                )
                            )
                        }

                        if (!msg.isDeleted && msg.imageUrl.isNotBlank()) {
                            HirayaImage(
                                urlOrKey = msg.imageUrl,
                                contentDescription = "Chat image",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }

        if (replyTo != null) {
            Surface(color = HirayaSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Replying to ${replyTo!!.senderDisplayName}",
                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold)
                    )
                    IconButton(onClick = { replyTo = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", tint = HirayaTextSecondary)
                    }
                }
            }
        }

        if (imageUri != null) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                IconButton(
                    onClick = { imageUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                        .background(Color.Black.copy(0.7f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }

        Surface(
            color = Color(0xFF08080A),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF16161B))
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach image", tint = HirayaGold, modifier = Modifier.size(20.dp))
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            if (account.isMuted) "You are muted" else "Message HIRAYA community...",
                            color = HirayaTextMuted
                        )
                    },
                    enabled = !account.isMuted,
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF16161B),
                        unfocusedContainerColor = Color(0xFF101014),
                        focusedBorderColor = HirayaGold,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        focusedTextColor = HirayaTextPrimary,
                        unfocusedTextColor = HirayaTextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("group_chat_input")
                )
                IconButton(
                    onClick = {
                        onSend(input, imageUri, replyTo) {
                            input = ""
                            imageUri = null
                            replyTo = null
                        }
                    },
                    enabled = !isBusy && !account.isMuted && (input.isNotBlank() || imageUri != null),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                        )
                        .testTag("group_chat_send_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color(0xFF14110A),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color(0xFF14110A))
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectMessagesPanel(
    account: UserAccount,
    conversations: List<Conversation>,
    selectedConversationId: String?,
    directMessages: List<DirectMessage>,
    members: List<MemberDirectoryProfile>,
    onlineCount: Int,
    isBusy: Boolean,
    onOpenGroupChat: () -> Unit,
    onSelectConversation: (Conversation?) -> Unit,
    onOpenConversationWithMember: (MemberDirectoryProfile) -> Unit,
    onSendDirectMessage: (MemberDirectoryProfile, String, Uri?, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNewDmDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val activeConv = conversations.firstOrNull { it.id == selectedConversationId }
    val peerProfile = remember(selectedConversationId, activeConv, members) {
        if (selectedConversationId.isNullOrBlank()) null
        else {
            val parts = selectedConversationId.split("_")
            val otherUid = parts.firstOrNull { it != account.uid }.orEmpty()
            members.firstOrNull { it.uid == otherUid }
                ?: activeConv?.participantProfiles?.get(otherUid)?.let { p ->
                    MemberDirectoryProfile(
                        uid = p.uid,
                        username = p.username,
                        displayName = p.displayName,
                        profilePicture = p.avatar,
                        familyRole = p.role
                    )
                }
        }
    }

    if (selectedConversationId != null && peerProfile != null) {
        BackHandler { onSelectConversation(null) }
        var dmInput by remember { mutableStateOf("") }
        var dmImage by remember { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) dmImage = uri }
        val listState = rememberLazyListState()

        LaunchedEffect(directMessages.size) {
            if (directMessages.isNotEmpty()) listState.animateScrollToItem(directMessages.lastIndex)
        }

        Column(modifier = modifier.fillMaxWidth()) {
            Surface(
                color = Color(0xFF0E0E12),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { onSelectConversation(null) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to conversations", tint = Color.White)
                    }
                    HirayaAvatar(peerProfile.profilePicture, peerProfile.displayName, size = 38.dp, role = peerProfile.familyRole, isOnline = peerProfile.isOnline)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(peerProfile.displayName, style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                        Text("@${peerProfile.username}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp, 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(directMessages, key = { it.id }) { m ->
                    val mine = m.senderUid == account.uid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (mine) Color(0xFF17140E) else Color(0xFF101014),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (mine) HirayaGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (m.text.isNotBlank()) {
                                    Text(m.text, style = MaterialTheme.typography.bodyMedium.copy(color = Color.White))
                                }
                                if (m.imageUrl.isNotBlank()) {
                                    HirayaImage(
                                        urlOrKey = m.imageUrl,
                                        contentDescription = "DM Photo",
                                        modifier = Modifier
                                            .size(180.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Text(
                                    TimeUtils.formatRelativeTime(m.createdAt),
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                )
                            }
                        }
                    }
                }
            }

            if (dmImage != null) {
                Surface(
                    color = HirayaSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_attachment_preview")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box {
                            AsyncImage(
                                model = dmImage,
                                contentDescription = "DM photo attachment preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            IconButton(
                                onClick = { dmImage = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                                    .background(Color.Black.copy(0.75f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove attached photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = "Photo ready — tap Send",
                            style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Surface(
                color = Color(0xFF08080A),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF16161B))
                            .testTag("dm_attach_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach photo", tint = HirayaGold, modifier = Modifier.size(20.dp))
                    }
                    OutlinedTextField(
                        value = dmInput,
                        onValueChange = { dmInput = it },
                        placeholder = { Text("Message ${peerProfile.displayName}...", color = HirayaTextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF16161B),
                            unfocusedContainerColor = Color(0xFF101014),
                            focusedBorderColor = HirayaGold,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedTextColor = HirayaTextPrimary,
                            unfocusedTextColor = HirayaTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dm_input")
                    )
                    IconButton(
                        onClick = {
                            onSendDirectMessage(peerProfile, dmInput, dmImage) {
                                dmInput = ""
                                dmImage = null
                            }
                        },
                        enabled = !isBusy && (dmInput.isNotBlank() || dmImage != null),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A))))
                            .testTag("dm_send_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color(0xFF14110A),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send DM", tint = Color(0xFF14110A))
                        }
                    }
                }
            }
        }
    } else {
        // Unified CHATS Hub matching Web screenshot (`00:32–00:34`)
        val filteredMembers = remember(members, searchQuery, account.uid) {
            val others = members.filter { it.uid != account.uid }
            val q = searchQuery.trim()
            if (q.isBlank()) others
            else others.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.username.contains(q, ignoreCase = true) ||
                    it.familyRole.contains(q, ignoreCase = true)
            }
        }
        val filteredConversations = remember(conversations, searchQuery, account.uid) {
            val q = searchQuery.trim()
            if (q.isBlank()) conversations
            else conversations.filter { conv ->
                val peerUid = conv.participantUids.firstOrNull { it != account.uid }.orEmpty()
                val profile = conv.participantProfiles[peerUid]
                (profile?.displayName?.contains(q, ignoreCase = true) == true) ||
                    (profile?.username?.contains(q, ignoreCase = true) == true) ||
                    conv.lastMessage.contains(q, ignoreCase = true)
            }
        }

        Surface(
            color = Color(0xFF0E0E12),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0x28E7C067)),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 84.dp)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: CHATS + Private lock badge + New button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CHATS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFF16161B),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = HirayaGold,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Private",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaTextSecondary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            Surface(
                                onClick = { showNewDmDialog = true },
                                color = HirayaGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("new_dm_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddComment,
                                        contentDescription = "New Message",
                                        tint = HirayaGold,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "New",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Search HIRAYA members bar
                item {
                    Surface(
                        color = Color(0xFF15151A),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = HirayaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                cursorBrush = SolidColor(HirayaGold),
                                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                decorationBox = { inner ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search HIRAYA members...",
                                                color = HirayaTextMuted,
                                                fontSize = 13.sp
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (searchQuery.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = HirayaTextSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }
                    }
                }

                // Horizontal Quick Online Avatar Strip
                if (filteredMembers.isNotEmpty()) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredMembers.sortedByDescending { it.isOnline }.take(15), key = { "strip_${it.uid}" }) { member ->
                                Column(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .clickable { onOpenConversationWithMember(member) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    HirayaAvatar(
                                        imageUrl = member.profilePicture,
                                        displayName = member.displayName,
                                        size = 48.dp,
                                        role = member.familyRole,
                                        isOnline = member.isOnline
                                    )
                                    Text(
                                        text = member.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaTextSecondary,
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Pinned HIRAYA Community Chat Card
                item {
                    Surface(
                        onClick = onOpenGroupChat,
                        color = Color(0xFF15130E),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(listOf(Color(0xFFF5CA69), Color(0xFFC58A2A)))
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(Color(0xFFFFF4D2), Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "HIRAYA Community Chat",
                                    tint = Color(0xFF14110A),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "HIRAYA Community Chat",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$onlineCount members active now · Tap to open",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = HirayaTextSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = HirayaGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "GROUP",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HirayaGoldLight
                                )
                            }
                        }
                    }
                }

                // Recent Conversations (if any)
                if (filteredConversations.isNotEmpty()) {
                    item {
                        Text(
                            text = "RECENT CONVERSATIONS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = HirayaTextMuted,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            )
                        )
                    }
                    items(filteredConversations, key = { "conv_${it.id}" }) { conv ->
                        val peerUid = conv.participantUids.firstOrNull { it != account.uid }.orEmpty()
                        val profile = conv.participantProfiles[peerUid]
                        val unread = conv.unreadCounts[account.uid] ?: 0
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectConversation(conv) },
                            color = Color(0xFF131317),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (unread > 0) HirayaGold else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HirayaAvatar(
                                    imageUrl = profile?.avatar.orEmpty(),
                                    displayName = profile?.displayName ?: "Member",
                                    size = 42.dp,
                                    role = profile?.role ?: "Member"
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile?.displayName ?: "HIRAYA Member",
                                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = conv.lastMessage.ifBlank { "Tap to view messages" },
                                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (unread > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFFE7B54F))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = unread.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color(0xFF14110A),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // All HIRAYA Members Section
                item {
                    Text(
                        text = "ALL HIRAYA MEMBERS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = HirayaTextMuted,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 10.sp
                        )
                    )
                }

                items(filteredMembers, key = { "member_${it.uid}" }) { member ->
                    Surface(
                        onClick = { onOpenConversationWithMember(member) },
                        color = Color(0xFF131317),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HirayaAvatar(
                                imageUrl = member.profilePicture,
                                displayName = member.displayName,
                                size = 42.dp,
                                role = member.familyRole,
                                isOnline = member.isOnline
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    RoleBadge(member.familyRole)
                                }
                                Text(
                                    text = "@${member.username} · ${if (member.isOnline) "Active now" else "Offline"}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (member.isOnline) HirayaEmerald else HirayaTextSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Message ${member.displayName}",
                                tint = HirayaGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewDmDialog) {
        val candidates = members.filter { it.uid != account.uid }
        AlertDialog(
            onDismissRequest = { showNewDmDialog = false },
            containerColor = Color(0xFF0E0E12),
            title = {
                SyncImmersiveDialogWindow()
                Text("Start Direct Message", color = Color.White)
            },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(candidates, key = { it.uid }) { m ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showNewDmDialog = false
                                    onOpenConversationWithMember(m)
                                },
                            color = Color(0xFF16161B),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HirayaAvatar(m.profilePicture, m.displayName, size = 38.dp, role = m.familyRole, isOnline = m.isOnline)
                                Column {
                                    Text(m.displayName, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                                    Text("@${m.username}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewDmDialog = false }) { Text("Close", color = HirayaGold) }
            }
        )
    }
}
