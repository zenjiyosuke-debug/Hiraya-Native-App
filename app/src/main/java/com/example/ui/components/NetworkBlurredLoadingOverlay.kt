package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppConnectionState
import com.example.core.GiftTransactionRecord
import com.example.core.LocalRealtimeConnectionSnapshot
import com.example.core.ManualRefreshState
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkPhase
import com.example.core.RealtimeConnectionSnapshot
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid

/**
 * Applies a hardware-accelerated Gaussian blur on Android 12+ (API 31+) only while [active] is
 * true, adding zero rendering cost when internet is fast and pages render continuously.
 */
fun Modifier.hirayaLoadingBlur(
    active: Boolean,
    radius: Dp = 18.dp
): Modifier = if (active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
} else {
    this
}

/**
 * Lightweight dark-luxury shimmer skeleton used for slow-loading remote avatars, profile photos,
 * and room covers on weak connections. Bounded externally by [AdaptiveImageLoadingPolicy].
 */
private val SkeletonShimmerColors = listOf(
    HirayaSurfaceElevated,
    Color(0xFF3A3550),
    HirayaSurfaceElevated
)

@Composable
fun HirayaSkeletonShimmer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    val transition = rememberInfiniteTransition(label = "hiraya_skeleton_shimmer")
    val shimmerOffsetState = transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hiraya_skeleton_offset"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val offset = shimmerOffsetState.value
                drawRect(
                    brush = Brush.linearGradient(
                        colors = SkeletonShimmerColors,
                        start = Offset(offset * 260f, 0f),
                        end = Offset((offset + 1f) * 260f, 260f)
                    )
                )
            }
    )
}

/**
 * Minimal translucent frosted veil shown ONLY when a real network load/stream is pending over an
 * unstable, offline, or slow connection. Fast & stable connections never display this overlay.
 */
@Composable
fun NetworkBlurredLoadingOverlay(
    visible: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    coverImageUrlOrKey: String = "",
    scrimColors: List<Color> = listOf(
        Color(0xB8181426),
        Color(0xCC120F1D),
        Color(0xD60D0B16)
    ),
    showSpinner: Boolean = true,
    testTag: String = "network_blurred_loading_overlay"
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(scrimColors))
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            if (coverImageUrlOrKey.isNotBlank()) {
                HirayaImage(
                    urlOrKey = coverImageUrlOrKey,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.36f)
                        .hirayaLoadingBlur(active = true, radius = 26.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.46f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showSpinner) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White.copy(alpha = 0.92f),
                            trackColor = Color.White.copy(alpha = 0.20f)
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.94f)
                    )
                }
            }
        }
    }
}

/**
 * Full-area offline / back-online recovery view rendered in place of online lists/streams when
 * internet access is lost (or just restored awaiting a controlled manual Refresh). Static app
 * navigation chrome stays visible and interactive outside this component.
 */
@Composable
fun ConnectionLostStateView(
    networkState: NetworkAppState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    containerTestTag: String = "offline_state_view",
    refreshButtonTestTag: String = "offline_refresh_button",
    secondaryButtonTestTag: String = "offline_secondary_button"
) {
    val isRestored = networkState.isRestoredAwaitingRefresh
    val refreshState = networkState.refreshState
    val isRefreshing = refreshState.isInProgress
    val noInternetOnTransport = networkState.tier == NetworkConnectivityTier.OFFLINE_NO_INTERNET

    val title = titleOverride ?: when {
        isRestored -> stringResource(R.string.network_back_online_title)
        noInternetOnTransport -> stringResource(R.string.network_no_internet_access_title)
        else -> stringResource(R.string.network_connection_lost_title)
    }
    val subtitle = subtitleOverride ?: when {
        isRestored -> stringResource(R.string.network_back_online_subtitle)
        noInternetOnTransport -> stringResource(R.string.network_no_internet_access_subtitle)
        else -> stringResource(R.string.network_connection_lost_subtitle)
    }
    val buttonLabel = when (refreshState) {
        is ManualRefreshState.Checking -> stringResource(R.string.network_checking_connection)
        is ManualRefreshState.Reloading -> stringResource(R.string.network_reloading)
        else -> stringResource(R.string.network_refresh_button)
    }
    val feedbackText = when (refreshState) {
        is ManualRefreshState.FailedOffline -> refreshState.message
        is ManualRefreshState.FailedError -> refreshState.message
        is ManualRefreshState.Succeeded -> refreshState.message
        else -> null
    }
    val feedbackColor = when (refreshState) {
        is ManualRefreshState.Succeeded -> HirayaEmerald
        is ManualRefreshState.FailedOffline, is ManualRefreshState.FailedError -> Color(0xFFFCA5A5)
        else -> HirayaTextSecondary
    }
    val accentColor = if (isRestored) HirayaEmerald else HirayaChampagneGold

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag(containerTestTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = HirayaSurface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRestored) Icons.Rounded.CloudDone else Icons.Rounded.SignalWifiOff,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = HirayaTextSecondary,
                        lineHeight = 18.sp
                    ),
                    textAlign = TextAlign.Center
                )
                if (!feedbackText.isNullOrBlank()) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = feedbackColor,
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("offline_feedback_message")
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = HirayaVoid,
                        disabledContainerColor = accentColor.copy(alpha = 0.55f),
                        disabledContentColor = HirayaVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(refreshButtonTestTag)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = HirayaVoid
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                    }
                    Text(
                        text = buttonLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(secondaryButtonTestTag)
                    ) {
                        Text(
                            text = secondaryActionLabel,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact inline offline / restored recovery banner for screens like Profile where static local
 * navigation actions (Settings, Wallet, Diagnostics, Logout) remain accessible right below.
 */
@Composable
fun ConnectionLostBannerCard(
    networkState: NetworkAppState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "profile_offline_banner",
    refreshTestTag: String = "profile_offline_refresh_button"
) {
    val isRestored = networkState.isRestoredAwaitingRefresh
    val refreshState = networkState.refreshState
    val isRefreshing = refreshState.isInProgress
    val accent = if (isRestored) HirayaEmerald else HirayaChampagneGold
    val title = if (isRestored) {
        stringResource(R.string.network_back_online_title)
    } else {
        stringResource(R.string.network_connection_lost_title)
    }
    val message = when (refreshState) {
        is ManualRefreshState.FailedOffline -> refreshState.message
        is ManualRefreshState.FailedError -> refreshState.message
        is ManualRefreshState.Succeeded -> refreshState.message
        else -> if (isRestored) {
            stringResource(R.string.network_back_online_short)
        } else {
            stringResource(R.string.network_offline_profile_hint)
        }
    }

    Surface(
        color = HirayaSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isRestored) Icons.Rounded.CloudDone else Icons.Rounded.SignalWifiOff,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (refreshState is ManualRefreshState.FailedOffline) Color(0xFFFCA5A5) else HirayaTextSecondary,
                        fontSize = 11.5.sp
                    )
                )
            }
            Surface(
                color = accent,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = !isRefreshing, onClick = onRefresh)
                    .testTag(refreshTestTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = HirayaVoid
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = HirayaVoid,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = if (isRefreshing) "..." else stringResource(R.string.network_refresh_button),
                        color = HirayaVoid,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

/**
 * Recovery overlay inside a Live Room when LiveKit connection fails or times out while online.
 * Provides a guarded Retry action and Leave action without freezing or showing a black screen.
 */
@Composable
fun LiveRoomConnectionFailureOverlay(
    message: String,
    isRetrying: Boolean,
    onRetry: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xDC2A2248),
                        Color(0xE81C1832),
                        Color(0xF2121022)
                    )
                )
            )
            .padding(24.dp)
            .testTag("live_connection_failure_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = HirayaSurface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, HirayaChampagneGold.copy(alpha = 0.40f)),
            modifier = Modifier
                .widthIn(max = 350.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(HirayaChampagneGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = stringResource(R.string.live_connection_failed_title),
                        tint = HirayaChampagneGold,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.live_connection_failed_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message.ifBlank { stringResource(R.string.live_connection_failed_default) },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = HirayaTextSecondary,
                        lineHeight = 18.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    enabled = !isRetrying,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HirayaChampagneGold,
                        contentColor = HirayaVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("live_retry_connect_button")
                ) {
                    if (isRetrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = HirayaVoid
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                    }
                    Text(
                        text = if (isRetrying) stringResource(R.string.live_retrying_button) else stringResource(R.string.live_retry_button),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                OutlinedButton(
                    onClick = onLeave,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("live_error_leave_button")
                ) {
                    Text(
                        text = stringResource(R.string.live_leave_button),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

/**
 * Subtle, non-blocking top status pill used during progressive degradation:
 * - [NetworkPhase.CONNECTION_LOST_GRACE_PERIOD]: informs user internet dropped while keeping
 *   previously rendered content visible & scrollable (online actions remain paused).
 * - [NetworkPhase.RECONNECTING]: displays compact progress while verifying real reachability.
 * - [NetworkAppState.showBackOnlineBanner]: displays brief emerald confirmation on recovery.
 * - [NetworkPhase.WEAK_CONNECTION]: optionally displays compact weak-signal cue (e.g. inside Live).
 */
@Composable
fun NetworkGraceStatusBanner(
    networkState: NetworkAppState,
    modifier: Modifier = Modifier,
    showWeakConnectionPill: Boolean = false,
    connectionSnapshot: RealtimeConnectionSnapshot = LocalRealtimeConnectionSnapshot.current,
    onRefreshStaleStates: (() -> Unit)? = null,
    testTag: String = "network_grace_banner"
) {
    // One-shot staleness decay so an aged slow-server or degraded-LiveKit pill never remains
    // pinned while idle inside a Live Room with zero synthetic polling traffic.
    val slowRefMs = maxOf(
        connectionSnapshot.apiHealth.lastUpdatedAtMs,
        connectionSnapshot.apiHealth.slowSinceAtMs
    )
    LaunchedEffect(connectionSnapshot.isServerSlow, slowRefMs, onRefreshStaleStates) {
        if (!connectionSnapshot.isServerSlow || onRefreshStaleStates == null || slowRefMs <= 0L) {
            return@LaunchedEffect
        }
        val elapsed = (System.currentTimeMillis() - slowRefMs).coerceAtLeast(0L)
        val remaining = com.example.core.RealtimeConnectionManager.SLOW_SERVER_STALE_WINDOW_MS - elapsed
        if (remaining > 0L) {
            kotlinx.coroutines.delay(remaining + 250L)
        }
        onRefreshStaleStates()
    }
    val lkRefMs = connectionSnapshot.liveKitHealth.lastUpdatedAtMs
    LaunchedEffect(connectionSnapshot.isLiveKitDegraded, lkRefMs, onRefreshStaleStates) {
        if (!connectionSnapshot.isLiveKitDegraded || onRefreshStaleStates == null || lkRefMs <= 0L) {
            return@LaunchedEffect
        }
        val elapsed = (System.currentTimeMillis() - lkRefMs).coerceAtLeast(0L)
        val remaining = com.example.core.RealtimeConnectionManager.LIVEKIT_DEGRADED_STALE_WINDOW_MS - elapsed
        if (remaining > 0L) {
            kotlinx.coroutines.delay(remaining + 250L)
        }
        onRefreshStaleStates()
    }

    val nowMs = System.currentTimeMillis()
    val isServerSlowFresh = connectionSnapshot.isServerSlow &&
        (slowRefMs <= 0L || (nowMs - slowRefMs) < com.example.core.RealtimeConnectionManager.SLOW_SERVER_STALE_WINDOW_MS)
    val isLiveKitDegradedFresh = connectionSnapshot.isLiveKitDegraded &&
        (lkRefMs <= 0L || (nowMs - lkRefMs) < com.example.core.RealtimeConnectionManager.LIVEKIT_DEGRADED_STALE_WINDOW_MS)

    val label: String? = when {
        networkState.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD ->
            stringResource(R.string.network_grace_connection_lost_pill)
        networkState.phase == NetworkPhase.RECONNECTING ->
            stringResource(R.string.network_reconnecting_pill)
        networkState.showBackOnlineBanner && networkState.hasInternetAccess ->
            stringResource(R.string.network_back_online_pill)
        networkState.hasInternetAccess && connectionSnapshot.overallState == AppConnectionState.SERVER_UNAVAILABLE ->
            stringResource(R.string.network_server_unavailable_pill)
        showWeakConnectionPill && networkState.phase == NetworkPhase.WEAK_CONNECTION ->
            stringResource(R.string.network_weak_connection_pill)
        showWeakConnectionPill && networkState.hasInternetAccess && isLiveKitDegradedFresh ->
            stringResource(R.string.network_livekit_degraded_pill)
        showWeakConnectionPill && networkState.hasInternetAccess && isServerSlowFresh ->
            stringResource(R.string.network_slow_server_pill)
        else -> null
    }
    val accent: Color = when {
        networkState.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD -> HirayaChampagneGold
        networkState.phase == NetworkPhase.RECONNECTING -> Color(0xFF93C5FD)
        networkState.showBackOnlineBanner && networkState.hasInternetAccess -> HirayaEmerald
        connectionSnapshot.overallState == AppConnectionState.SERVER_UNAVAILABLE -> Color(0xFFFCA5A5)
        else -> Color(0xFFFBBF24)
    }

    AnimatedVisibility(
        visible = label != null,
        enter = fadeIn(animationSpec = tween(160)),
        exit = fadeOut(animationSpec = tween(180)),
        modifier = modifier
    ) {
        if (label != null) {
            Surface(
                color = HirayaVoid.copy(alpha = 0.88f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.testTag(testTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        networkState.phase == NetworkPhase.RECONNECTING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.8.dp,
                                color = accent
                            )
                        }
                        networkState.showBackOnlineBanner && networkState.hasInternetAccess -> {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        networkState.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD -> {
                            Icon(
                                imageVector = Icons.Rounded.SignalWifiOff,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Reconciliation alert banner rendered when a diamond gift transaction times out or loses
 * connectivity mid-flight (`PENDING_UNKNOWN`), allowing explicit server status verification
 * instead of unsafe duplicate submission.
 */
@Composable
fun PendingGiftReconciliationBar(
    record: GiftTransactionRecord,
    canCheckNow: Boolean,
    onCheckStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xEE2B1E12),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HirayaChampagneGold.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_gift_reconciliation_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = stringResource(R.string.gift_pending_reconcile_title),
                tint = HirayaChampagneGold,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gift_pending_reconcile_title),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${record.giftIcon} ${record.giftName} x${record.quantity} (${record.totalDiamonds} 💎) · ${stringResource(R.string.gift_pending_reconcile_subtitle)}",
                    color = HirayaTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
            Surface(
                color = if (canCheckNow) HirayaChampagneGold else HirayaSurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = canCheckNow) { onCheckStatus(record.idempotencyKey) }
                    .testTag("gift_check_status_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.gift_check_status_button),
                        color = if (canCheckNow) HirayaVoid else HirayaTextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

