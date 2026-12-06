package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.NetworkLoadingPolicy
import com.example.core.TimeUtils
import com.example.core.rememberDebouncedBlurredLoading
import com.example.data.model.Announcement
import com.example.data.model.MediaComment
import com.example.data.model.MediaPost
import com.example.data.model.MediaReactionKey
import com.example.data.model.UserAccount
import com.example.ui.components.ConnectionLostStateView
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.stableModalBottomSheetWindowInsets
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.components.stableStatusBarsPadding
import com.example.ui.components.HirayaImage
import com.example.ui.components.NetworkBlurredLoadingOverlay
import com.example.ui.components.RoleBadge
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.components.hirayaLoadingBlur
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import kotlinx.coroutines.delay

private val MediaVoid = Color(0xFF171B2B)
private val MediaCardSurface = Color(0xFF1F2437)
private val MediaChipSurface = Color(0xFF262C42)
private val MediaNavPillBg = Color(0xFF1F2437)
private val MediaLeaveBg = Color(0xFF1D2235)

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
    onReportPost: (MediaPost) -> Unit,
    onLeaveMedia: () -> Unit = {},
    isLoadingPosts: Boolean = false,
    isLocalGuestSession: Boolean = false,
    onRefreshNetwork: () -> Unit = {},
    postListState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
) {
    BackHandler(onBack = onLeaveMedia)

    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = Post, 1 = Video
    var showComposerSheet by remember { mutableStateOf(false) }
    var showAnnouncementsSheet by remember { mutableStateOf(false) }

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

    val videoPosts = remember(posts) {
        posts.filter {
            it.videoUrl.startsWith("https://") || it.videoUrl.startsWith("http://")
        }
    }

    val networkState = LocalNetworkAppState.current
    val signalInfo = networkState.signalInfo
    val hideOnlineContent = !isLocalGuestSession && networkState.isContentHiddenForOffline
    val showFeedBlurredLoading = rememberDebouncedBlurredLoading(
        isPendingNetworkWork = isLoadingPosts && !hideOnlineContent,
        hasLocalContentReady = posts.isNotEmpty(),
        signalInfo = signalInfo,
        isLocalOrOfflinePreview = isLocalGuestSession,
        key = "media_feed_posts"
    )
    val feedLoadingLabel = remember(signalInfo) {
        NetworkLoadingPolicy.loadingStatusLabel(signalInfo)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (sectionIndex == 1 && !hideOnlineContent) Color.Black else MediaVoid)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hirayaLoadingBlur(showFeedBlurredLoading)
        ) {
        if (hideOnlineContent) {
            HirayaAppBackdrop()
            ConnectionLostStateView(
                networkState = networkState,
                onRefresh = onRefreshNetwork,
                modifier = Modifier.padding(top = 64.dp)
            )
        } else if (sectionIndex == 0) {
            HirayaAppBackdrop()
            // Post Feed
            LazyColumn(
                state = postListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 74.dp,
                    bottom = 32.dp,
                    start = 12.dp,
                    end = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (announcements.isNotEmpty()) {
                    val latest = announcements.first()
                    item(key = "announcement_strip") {
                        Surface(
                            color = MediaCardSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAnnouncementsSheet = true }
                                .testTag("feed_announcements_strip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = Color(0xFF14110A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = latest.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${announcements.size} announcement${if (announcements.size == 1) "" else "s"} · Tap to view",
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold)
                                    )
                                }
                            }
                        }
                    }
                }

                if (posts.isEmpty()) {
                    item(key = "empty_posts") {
                        Surface(
                            color = MediaCardSurface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = HirayaGold,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "Share your first HIRAYA moment",
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
                                )
                                Text(
                                    "Tap the + button above to post a photo, video, or stage update.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }
                } else {
                    items(posts, key = { it.id }, contentType = { "media_post_card" }) { post ->
                        MediaPostCardItem(
                            post = post,
                            account = account,
                            onToggleReaction = onToggleReaction,
                            onOpenComments = onOpenComments,
                            onDeletePost = onDeletePost,
                            onGiftAuthor = onGiftAuthor,
                            onReportPost = onReportPost
                        )
                    }
                }
            }
        } else {
            // Fullscreen Vertical Video Reel Feed
            if (videoPosts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    HirayaAppBackdrop()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 320.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = HirayaGold,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            "No video reels yet",
                            style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                        )
                        Text(
                            "Upload a short clip from the + button to start the HIRAYA vertical reel.",
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                        )
                        HirayaGradientButton(
                            text = "Upload Video",
                            onClick = {
                                showComposerSheet = true
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                        )
                    }
                }
            } else {
                val pagerState = rememberPagerState(pageCount = { videoPosts.size })
                var muted by remember { mutableStateOf(false) }

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { page ->
                    val post = videoPosts[page]
                    val isCurrentPage = pagerState.settledPage == page
                    VideoReelPage(
                        post = post,
                        account = account,
                        isPlayingPage = isCurrentPage,
                        muted = muted,
                        onToggleMute = { muted = !muted },
                        onToggleLike = { onToggleReaction(post, MediaReactionKey.HEART.key) },
                        onOpenComments = { onOpenComments(post.id) },
                        onGiftAuthor = { onGiftAuthor(post.authorUid, post.authorDisplayName) },
                        onDeletePost = { onDeletePost(post.id) },
                        isLocalGuestSession = isLocalGuestSession
                    )
                }
            }
        }
        }

        // Blurred loading overlay stays BEHIND top navigation bar so Leave & Post/Video stay interactive.
        NetworkBlurredLoadingOverlay(
            visible = showFeedBlurredLoading,
            label = feedLoadingLabel,
            scrimColors = listOf(
                Color(0xA6171B2B),
                Color(0xC2121522),
                Color(0xD40C0E18)
            ),
            testTag = "media_feed_loading_overlay"
        )

        // Top Header Bar: Leave Icon | Post & Video Capsule | Create Post + Button
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = if (sectionIndex == 1) 0.78f else 0.56f),
                            Color.Black.copy(alpha = if (sectionIndex == 1) 0.35f else 0.22f),
                            Color.Transparent
                        )
                    )
                )
                .stableStatusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onLeaveMedia,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MediaLeaveBg.copy(alpha = 0.92f))
                        .testTag("media_leave_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Leave Media",
                        tint = Color(0xFFE9D5FF),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Centered 2-Tab Pill: Post | Video
                Surface(
                    color = MediaNavPillBg.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Post", "Video").forEachIndexed { idx, label ->
                            val selected = sectionIndex == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        if (selected) {
                                            Modifier.background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFF3C35F), Color(0xFFC58A2A))
                                                )
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { sectionIndex = idx }
                                    .padding(horizontal = 18.dp, vertical = 7.dp)
                                    .testTag("feed_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) Color(0xFF14110A) else Color(0xFFCBBFA9),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Right Create Post + Circular Button (keep Video reel header clean: <- | Post/Video | +)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (sectionIndex == 0 && announcements.isNotEmpty()) {
                        IconButton(
                            onClick = { showAnnouncementsSheet = true },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MediaLeaveBg.copy(alpha = 0.9f))
                                .testTag("feed_announcements_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = "Announcements",
                                tint = HirayaGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(HirayaViolet, Color(0xFFDB2777), HirayaAmber)
                                )
                            )
                            .clickable {
                                showComposerSheet = true
                                if (sectionIndex == 1 && pickedVideo == null && pickedImage == null) {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                            }
                            .testTag("feed_open_composer_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Create post",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Create Post Bottom Sheet
    if (showComposerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showComposerSheet = false },
            containerColor = MediaCardSurface,
            contentWindowInsets = { stableModalBottomSheetWindowInsets() }
        ) {
            SyncImmersiveDialogWindow()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Create Post",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color(0xFFF4F0FD),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Protected by AI Moderation",
                            tint = HirayaGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { showComposerSheet = false },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MediaChipSurface)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFD8CCF4), modifier = Modifier.size(16.dp))
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HirayaAvatar(
                        imageUrl = account.profilePicture,
                        displayName = account.displayName,
                        size = 38.dp,
                        role = account.familyRole
                    )
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = {
                            Text(
                                "What's on your mind, ${account.displayName}?",
                                color = Color(0xFF9F8EC7)
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MediaChipSurface,
                            unfocusedContainerColor = MediaChipSurface,
                            focusedBorderColor = HirayaViolet,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Color(0xFFF4F0FD),
                            unfocusedTextColor = Color(0xFFF4F0FD)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feed_post_input")
                    )
                }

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
                                .size(28.dp)
                                .background(HirayaCrimson, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                if (pickedVideo != null) {
                    Surface(
                        color = MediaChipSurface,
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
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { pickedVideo = null }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove video", tint = Color.White, modifier = Modifier.size(16.dp))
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
                        color = MediaChipSurface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(18.dp))
                            Text("Photo", style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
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
                        color = MediaChipSurface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(18.dp))
                            Text("Video", style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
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
                                showComposerSheet = false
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

    // Announcements Bottom Sheet (preserves Community Hub announcements)
    if (showAnnouncementsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAnnouncementsSheet = false },
            containerColor = MediaCardSurface,
            contentWindowInsets = { stableModalBottomSheetWindowInsets() }
        ) {
            SyncImmersiveDialogWindow()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "HIRAYA Community Announcements",
                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(announcements, key = { it.id }, contentType = { "announcement_row" }) { ann ->
                        Surface(
                            color = MediaVoid,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (ann.pinned) {
                                        Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = HirayaGold, modifier = Modifier.size(15.dp))
                                    }
                                    Surface(color = MediaChipSurface, shape = RoundedCornerShape(999.dp)) {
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
                                Text(ann.title, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                                Text(ann.body, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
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
    }

    // Comments Bottom Sheet
    if (!selectedPostIdForComments.isNullOrBlank()) {
        ModalBottomSheet(
            onDismissRequest = { onOpenComments(null) },
            containerColor = MediaCardSurface,
            contentWindowInsets = { stableModalBottomSheetWindowInsets() }
        ) {
            SyncImmersiveDialogWindow()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Comments", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comments.isEmpty()) {
                        item(key = "comments_empty", contentType = "comments_empty") {
                            Text(
                                "No comments yet. Be the first to reply!",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                            )
                        }
                    } else {
                        items(comments, key = { it.id }, contentType = { "media_comment_row" }) { c ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                HirayaAvatar(c.authorAvatar, c.authorDisplayName, size = 34.dp, role = c.authorRole)
                                Column {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(c.authorDisplayName, style = MaterialTheme.typography.labelLarge.copy(color = Color.White))
                                        Text(TimeUtils.formatRelativeTime(c.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                                    }
                                    Text(c.text, style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary))
                                }
                            }
                        }
                    }
                }
                MediaCommentComposerBar(
                    postId = selectedPostIdForComments,
                    isMuted = account.isMuted,
                    canClearOnSubmit = isLocalGuestSession || networkState.canExecuteOnlineAction,
                    onAddComment = onAddComment
                )
            }
        }
    }
}

/**
 * Isolates comment typing inside its own recomposition scope so keystrokes do not recompose the
 * comments LazyColumn or parent MediaFeedScreen.
 */
@Composable
private fun MediaCommentComposerBar(
    postId: String,
    isMuted: Boolean,
    canClearOnSubmit: Boolean,
    onAddComment: (String, String) -> Unit
) {
    var commentText by androidx.compose.runtime.saveable.rememberSaveable(postId) { mutableStateOf("") }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = commentText,
            onValueChange = { commentText = it },
            placeholder = { Text("Write a comment...", color = Color(0xFF9F8EC7)) },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MediaChipSurface,
                unfocusedContainerColor = MediaChipSurface,
                focusedBorderColor = HirayaViolet,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Color(0xFFF3EEFD),
                unfocusedTextColor = Color(0xFFF3EEFD)
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("media_comment_input")
        )
        IconButton(
            onClick = {
                val draft = commentText
                if (canClearOnSubmit) {
                    onAddComment(postId, draft)
                    commentText = ""
                } else {
                    // Invoke callback so ViewModel displays offline feedback WITHOUT clearing draft text.
                    onAddComment(postId, draft)
                }
            },
            enabled = commentText.isNotBlank() && !isMuted,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .testTag("media_send_comment_button")
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                )
        ) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send comment", tint = Color(0xFF14110A), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MediaPostCardItem(
    post: MediaPost,
    account: UserAccount,
    onToggleReaction: (MediaPost, String) -> Unit,
    onOpenComments: (String?) -> Unit,
    onDeletePost: (String) -> Unit,
    onGiftAuthor: (uid: String, name: String) -> Unit,
    onReportPost: (MediaPost) -> Unit
) {
    val canDelete = post.authorUid == account.uid || account.roleEnum.isAdminRole
    val myReaction = post.reactions[account.uid]

    Surface(
        color = MediaCardSurface,
        shape = RoundedCornerShape(18.dp),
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
                HirayaAvatar(post.authorAvatar, post.authorDisplayName, size = 40.dp, role = post.authorRole)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(post.authorDisplayName, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                        RoleBadge(post.authorRole)
                    }
                    Text(
                        "@${post.authorUsername} · ${TimeUtils.formatRelativeTime(post.createdAt)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9F8EC7))
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onReportPost(post) },
                        color = MediaChipSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = "Report post",
                                tint = Color(0xFF9F8EC7),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        Surface(
                            onClick = { onDeletePost(post.id) },
                            color = Color(0xFF34182B),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete post",
                                    tint = HirayaCrimson,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (post.caption.isNotBlank()) {
                Text(post.caption, style = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFFF4F0FD)))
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

            val totalLikes = post.reactions.size
            val isHearted = myReaction == MediaReactionKey.HEART.key
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    Surface(
                    onClick = { onToggleReaction(post, MediaReactionKey.HEART.key) },
                    color = if (isHearted) Color(0xFF282012) else MediaChipSurface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isHearted) HirayaGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isHearted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like post",
                            tint = if (isHearted) HirayaGold else Color(0xFFD6CEC0),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (totalLikes > 0) "$totalLikes" else "Like",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isHearted) Color.White else Color(0xFFD8CCF4),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        )
                    }
                }

                Surface(
                    onClick = { onOpenComments(post.id) },
                    color = MediaChipSurface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("feed_comments_button_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = Color(0xFFD8CCF4),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (post.commentCount > 0) "${post.commentCount}" else "Comment",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFFD8CCF4),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        )
                    }
                }

                if (post.authorUid != account.uid) {
                    Surface(
                        onClick = { onGiftAuthor(post.authorUid, post.authorDisplayName) },
                        color = Color(0xFF2D2136),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Rounded.CardGiftcard,
                                contentDescription = "Send Gift",
                                tint = HirayaGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Gift",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = HirayaGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoReelPage(
    post: MediaPost,
    account: UserAccount,
    isPlayingPage: Boolean,
    muted: Boolean,
    onToggleMute: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onGiftAuthor: () -> Unit,
    onDeletePost: () -> Unit,
    isLocalGuestSession: Boolean = false
) {
    val context = LocalContext.current
    val signalInfo = LocalNetworkAppState.current.signalInfo
    val player = remember(post.id, post.videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(post.videoUrl))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }
    var userPaused by remember(post.id) { mutableStateOf(false) }
    var showCenterControls by remember(post.id) { mutableStateOf(false) }
    var playbackState by remember(post.id) { mutableIntStateOf(player.playbackState) }
    var hasRenderedFirstFrame by remember(post.id) { mutableStateOf(false) }

    val videoNetState = LocalNetworkAppState.current
    val videoIsGuest = LocalIsGuestPreviewSession.current
    val allowVideoStreaming = videoIsGuest || videoNetState.canExecuteOnlineAction
    LaunchedEffect(isPlayingPage, userPaused, allowVideoStreaming) {
        player.playWhenReady = isPlayingPage && !userPaused && allowVideoStreaming
    }
    LaunchedEffect(muted) {
        player.volume = if (muted) 0f else 1f
    }
    LaunchedEffect(showCenterControls) {
        if (showCenterControls) {
            delay(2200L)
            showCenterControls = false
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    val isVideoBuffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
    val showReelBlurredLoading = rememberDebouncedBlurredLoading(
        isPendingNetworkWork = isPlayingPage && !userPaused && (isVideoBuffering || !hasRenderedFirstFrame || signalInfo.isOffline),
        hasLocalContentReady = hasRenderedFirstFrame && !isVideoBuffering && !signalInfo.isOffline,
        signalInfo = signalInfo,
        isLocalOrOfflinePreview = isLocalGuestSession,
        key = post.id
    )
    val reelLoadingLabel = remember(signalInfo) {
        NetworkLoadingPolicy.loadingStatusLabel(signalInfo)
    }

    val likeCount = remember(post.reactions) {
        post.reactions.values.count { it == MediaReactionKey.HEART.key }
    }
    val isLiked = post.reactions[account.uid] == MediaReactionKey.HEART.key
    val canDelete = post.authorUid == account.uid || account.roleEnum.isAdminRole

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showCenterControls = !showCenterControls
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = false
                    this.player = player
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
            },
            modifier = Modifier
                .fillMaxSize()
                .hirayaLoadingBlur(showReelBlurredLoading, radius = 22.dp)
        )

        NetworkBlurredLoadingOverlay(
            visible = showReelBlurredLoading,
            label = reelLoadingLabel,
            coverImageUrlOrKey = if (hasRenderedFirstFrame) "" else post.imageUrl.ifBlank { post.authorAvatar },
            scrimColors = listOf(
                Color(0x990D0E16),
                Color(0xB3090A10),
                Color(0xC805060A)
            ),
            testTag = "video_reel_loading_overlay_${post.id}"
        )

        // Center Controls Cluster (-10s, Play/Pause, +10s)
        AnimatedVisibility(
            visible = showCenterControls || userPaused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        showCenterControls = true
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(26.dp))
                }

                IconButton(
                    onClick = {
                        userPaused = !userPaused
                        showCenterControls = true
                    },
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                ) {
                    Icon(
                        imageVector = if (userPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (userPaused) "Play" else "Pause",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val dur = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                        player.seekTo((player.currentPosition + 10_000L).coerceAtMost(dur))
                        showCenterControls = true
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
        }

        // Bottom Scrim
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(210.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // Bottom-Left Creator Info & Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .stableNavigationBarsPadding()
                .padding(start = 14.dp, end = 86.dp, bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HirayaAvatar(
                    imageUrl = post.authorAvatar,
                    displayName = post.authorDisplayName,
                    size = 38.dp,
                    role = post.authorRole
                )
                Column {
                    Text(
                        text = post.authorDisplayName,
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "@${post.authorUsername}",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.78f))
                    )
                }
            }
            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right-Side Action Rail (Like, Comment, Gift, Mute, Delete)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .stableNavigationBarsPadding()
                .padding(end = 12.dp, bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isLiked) HirayaGold.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.48f))
                        .clickable { onToggleLike() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like video",
                        tint = if (isLiked) Color(0xFF14110A) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(likeCount.toString(), style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .clickable { onOpenComments() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(post.commentCount.toString(), style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
            }

            if (post.authorUid != account.uid) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(HirayaViolet, Color(0xFFDB2777), HirayaAmber))
                            )
                            .clickable { onGiftAuthor() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Send Gift",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text("Gift", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable { onToggleMute() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = if (muted) "Unmute" else "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (canDelete) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .clickable { onDeletePost() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete video",
                        tint = HirayaCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Compact Bottom Video Scrubber Bar (owns 250ms position polling so AndroidView & action rail don't recompose 4x/sec)
        VideoReelScrubberBar(
            postId = post.id,
            player = player,
            isPlayingPage = isPlayingPage,
            userPaused = userPaused,
            allowVideoStreaming = allowVideoStreaming,
            onTogglePlayPause = { userPaused = !userPaused },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .stableNavigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun VideoReelScrubberBar(
    postId: String,
    player: ExoPlayer,
    isPlayingPage: Boolean,
    userPaused: Boolean,
    allowVideoStreaming: Boolean,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    var positionMs by remember(postId) { mutableIntStateOf(0) }
    var durationMs by remember(postId) { mutableIntStateOf(0) }

    LaunchedEffect(player, isPlayingPage, userPaused, allowVideoStreaming) {
        positionMs = player.currentPosition.coerceAtLeast(0L).toInt()
        durationMs = player.duration.takeIf { it > 0L }?.toInt() ?: 0
        if (!isPlayingPage || userPaused || !allowVideoStreaming) return@LaunchedEffect
        while (true) {
            delay(250L)
            positionMs = player.currentPosition.coerceAtLeast(0L).toInt()
            durationMs = player.duration.takeIf { it > 0L }?.toInt() ?: 0
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = if (userPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = if (userPaused) "Play video" else "Pause video",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = formatReelSeconds(positionMs / 1000),
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.5.sp
            )
        )
        val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
            progress = { progress },
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.28f),
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
        )
        Text(
            text = formatReelSeconds(durationMs / 1000),
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.5.sp
            )
        )
    }
}

private fun formatReelSeconds(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format("%d:%02d", mins, secs)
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
