package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.core.TimeUtils
import com.example.data.model.Announcement
import com.example.data.model.MediaComment
import com.example.data.model.MediaPost
import com.example.data.model.MediaReactionKey
import com.example.data.model.UserAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.RoleBadge
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaFeedScreen(
    account: UserAccount,
    posts: List<MediaPost>,
    announcements: List<Announcement>,
    selectedPostIdForComments: String?,
    comments: List<MediaComment>,
    isBusy: Boolean,
    onPublishPost: (caption: String, imageUri: Uri?, videoUri: Uri?, onDone: () -> Unit) -> Unit,
    onToggleReaction: (MediaPost, String) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onGiftAuthor: (uid: String, name: String) -> Unit,
    onReportPost: (MediaPost) -> Unit
) {
    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = Feed, 1 = Community Hub
    var caption by remember { mutableStateOf("") }
    var pickedImage by remember { mutableStateOf<Uri?>(null) }
    var pickedVideo by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedImage = uri
            pickedVideo = null
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedVideo = uri
            pickedImage = null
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Media Feed", "Community Hub").forEachIndexed { idx, label ->
                    val selected = sectionIndex == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clickable { sectionIndex = idx }
                            .testTag("feed_tab_$idx"),
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) Color.White else HirayaTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        if (sectionIndex == 0) {
            // Post Composer with Gemini AI Logic Safety Check
            item {
                NeonBorderCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HirayaAvatar(account.profilePicture, account.displayName, size = 38.dp, role = account.familyRole)
                            Text("Share a HIRAYA Moment", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Protected by Gemini AI Moderation",
                                tint = HirayaGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            placeholder = { Text("What's happening on stage today, ka-HIRAYA?") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("feed_post_input")
                        )

                        if (pickedImage != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                AsyncImage(
                                    model = pickedImage,
                                    contentDescription = "Selected post photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { pickedImage = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .background(Color.Black.copy(0.6f), RoundedCornerShape(999.dp))
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = Color.White)
                                }
                            }
                        }

                        if (pickedVideo != null) {
                            Surface(
                                color = HirayaVoid,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaGold.copy(0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = HirayaGold)
                                    Text(
                                        text = "Video selected for Cloudinary upload",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { pickedVideo = null }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove video", tint = Color.White)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable {
                                        picker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("feed_pick_photo_button"),
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(18.dp))
                                    Text("Photo", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable {
                                        videoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    }
                                    .testTag("feed_pick_video_button"),
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(18.dp))
                                    Text("Video", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            HirayaGradientButton(
                                text = "Post",
                                isLoading = isBusy,
                                enabled = !account.isMuted && (caption.isNotBlank() || pickedImage != null || pickedVideo != null),
                                onClick = {
                                    onPublishPost(caption, pickedImage, pickedVideo) {
                                        caption = ""
                                        pickedImage = null
                                        pickedVideo = null
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("feed_publish_button")
                            )
                        }
                    }
                }
            }

            items(posts, key = { it.id }) { post ->
                val canDelete = post.authorUid == account.uid || account.roleEnum.isAdminRole
                val myReaction = post.reactions[account.uid]

                Surface(
                    color = HirayaSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HirayaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HirayaAvatar(post.authorAvatar, post.authorDisplayName, size = 42.dp, role = post.authorRole)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(post.authorDisplayName, style = MaterialTheme.typography.titleSmall)
                                    RoleBadge(post.authorRole)
                                }
                                Text(
                                    "@${post.authorUsername} · ${TimeUtils.formatRelativeTime(post.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                                )
                            }
                            if (canDelete) {
                                IconButton(onClick = { onDeletePost(post.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete post", tint = HirayaCrimson)
                                }
                            } else {
                                IconButton(onClick = { onReportPost(post) }) {
                                    Icon(Icons.Rounded.Flag, contentDescription = "Report post", tint = HirayaTextMuted)
                                }
                            }
                        }

                        if (post.caption.isNotBlank()) {
                            Text(post.caption, style = MaterialTheme.typography.bodyLarge)
                        }

                        if (post.imageUrl.isNotBlank()) {
                            HirayaImage(
                                urlOrKey = post.imageUrl,
                                contentDescription = "Post photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }

                        if (post.videoUrl.startsWith("https://") || post.videoUrl.startsWith("http://")) {
                            HirayaVideoPlayer(
                                videoUrl = post.videoUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaReactionKey.entries.forEach { reaction ->
                                val count = post.reactions.values.count { it == reaction.key }
                                val active = myReaction == reaction.key
                                Surface(
                                    modifier = Modifier
                                        .clickable { onToggleReaction(post, reaction.key) },
                                    color = if (active) Color(0xFF331D58) else HirayaVoid,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (active) HirayaGold else HirayaBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(reaction.emoji)
                                        if (count > 0) {
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextPrimary)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            IconButton(
                                onClick = { onOpenComments(post.id) },
                                modifier = Modifier.testTag("feed_comments_button_${post.id}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Comments", tint = HirayaTextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(post.commentCount.toString(), style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            if (post.authorUid != account.uid) {
                                IconButton(
                                    onClick = { onGiftAuthor(post.authorUid, post.authorDisplayName) }
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = "Send Gift", tint = HirayaGold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Community Hub Announcements
            if (announcements.isEmpty()) {
                item {
                    NeonBorderCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(36.dp))
                            Text("No announcements yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Leadership updates, event schedules, and PK notices will appear here.",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                            )
                        }
                    }
                }
            } else {
                items(announcements, key = { it.id }) { ann ->
                    NeonBorderCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (ann.pinned) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = HirayaGold, modifier = Modifier.size(16.dp))
                                }
                                Surface(
                                    color = Color(0xFF2B1C4A),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = ann.category.uppercase(),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = TimeUtils.formatRelativeTime(ann.createdAt),
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                )
                            }
                            Text(ann.title, style = MaterialTheme.typography.titleMedium)
                            Text(ann.body, style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary))
                            Text(
                                text = "Posted by ${ann.authorName} · ${ann.authorRole}",
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                            )
                        }
                    }
                }
            }
        }
    }

    if (!selectedPostIdForComments.isNullOrBlank()) {
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { onOpenComments(null) },
            containerColor = HirayaObsidian
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Comments", style = MaterialTheme.typography.titleLarge)
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comments.isEmpty()) {
                        item {
                            Text(
                                "No comments yet. Be the first to reply!",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { c ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                HirayaAvatar(c.authorAvatar, c.authorDisplayName, size = 34.dp, role = c.authorRole)
                                Column {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(c.authorDisplayName, style = MaterialTheme.typography.labelLarge)
                                        Text(TimeUtils.formatRelativeTime(c.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                                    }
                                    Text(c.text, style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary))
                                }
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Write a comment...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddComment(selectedPostIdForComments, commentText)
                            commentText = ""
                        },
                        enabled = commentText.isNotBlank() && !account.isMuted
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send comment")
                    }
                }
            }
        }
    }
}

@Composable
private fun HirayaVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            prepare()
            playWhenReady = false
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                useController = true
                this.player = player
            }
        },
        update = { view ->
            if (view.player !== player) view.player = player
        },
        modifier = modifier
    )
}
