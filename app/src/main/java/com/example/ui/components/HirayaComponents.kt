package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import coil.imageLoader
import coil.memory.MemoryCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.core.AdaptiveImageLoadingPolicy
import com.example.core.DevicePerformance
import com.example.core.ImageUtils
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.NetworkPhase
import com.example.core.OnlineActionGuard
import kotlinx.coroutines.delay
import com.example.data.catalog.HirayaDrawables
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.CommunityRole
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserInventoryItem
import com.example.data.model.VirtualGiftItem
import androidx.compose.ui.graphics.StrokeJoin
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveRed
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily

private val BackdropVerticalBrush = Brush.verticalGradient(
    0.0f to Color.Black,
    0.55f to Color(0xFF050507),
    1.0f to Color(0xFF0A0A0D)
)

private val BackdropRadialBrush = Brush.radialGradient(
    colors = listOf(
        HirayaChampagneGold.copy(alpha = 0.05f),
        Color(0xFFC58A2A).copy(alpha = 0.025f),
        Color.Transparent
    ),
    center = Offset(780f, 120f),
    radius = 720f
)

private val PlaceholderSurfaceBrush = Brush.linearGradient(listOf(Color(0xFF141418), Color.Black))
private val RingBrushRoyal = Brush.linearGradient(listOf(Color(0xFFFFF4D2), HirayaChampagneGold, Color(0xFFC58A2A)))
private val RingBrushLeader = Brush.linearGradient(listOf(HirayaGoldLight, HirayaSkyBlue))
private val RingBrushMember = Brush.linearGradient(listOf(Color(0xFF2E2E36), Color(0xFF1C1C22)))

@Composable
fun HirayaAppBackdrop(
    modifier: Modifier = Modifier,
    scrimTopAlpha: Float = 0.72f,
    scrimBottomAlpha: Float = 0.90f
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackdropVerticalBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackdropRadialBrush)
        )
    }
}

@Composable
fun HirayaImage(
    urlOrKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackDrawableRes: Int? = null,
    maxDecodePx: Int = 720,
    crossfade: Boolean = true,
    showSkeletonWhileLoading: Boolean = true,
    skeletonShape: Shape = RoundedCornerShape(0.dp),
    skeletonTestTag: String? = null,
    onRemoteTerminalFailure: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val netState = LocalNetworkAppState.current
    val isGuestPreview = LocalIsGuestPreviewSession.current
    val hideRemote = AdaptiveImageLoadingPolicy.shouldHideRemoteImage(netState, isGuestPreview)
    val allowNewRemoteFetch = AdaptiveImageLoadingPolicy.shouldAllowNewRemoteFetch(netState, isGuestPreview)
    val isLowEnd = remember(context) { DevicePerformance.isLowEndDevice(context) }
    val effectiveCrossfade = crossfade && !isLowEnd && !netState.isWeakOrSlow
    val localRes = remember(urlOrKey) { HirayaDrawables.resolveLocalDrawable(urlOrKey) }
    val isDataUrl = remember(urlOrKey) { urlOrKey.startsWith("data:image/") }
    val isRemoteUrl = remember(urlOrKey) {
        urlOrKey.startsWith("http://") || urlOrKey.startsWith("https://")
    }
    val decodedBytes by produceState<ByteArray?>(
        initialValue = remember(urlOrKey, hideRemote) {
            if (hideRemote && isDataUrl) null else ImageUtils.getCachedDataUrlBytes(urlOrKey)
        },
        key1 = urlOrKey,
        key2 = hideRemote
    ) {
        value = if (!hideRemote && localRes == null && isDataUrl) {
            ImageUtils.decodeDataUrlToBytesAsync(urlOrKey)
        } else {
            null
        }
    }

    when {
        localRes != null -> {
            val request = remember(context, localRes, maxDecodePx) {
                ImageRequest.Builder(context)
                    .data(localRes)
                    .memoryCacheKey("res_${localRes}_$maxDecodePx")
                    .size(maxDecodePx)
                    .allowHardware(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = modifier.background(HirayaSurface),
                contentScale = contentScale
            )
        }
        hideRemote && (isRemoteUrl || isDataUrl) -> {
            // Sustained disconnection (FULLY_OFFLINE): hide remote avatars/covers/photos.
            Box(
                modifier = modifier
                    .background(PlaceholderSurfaceBrush)
                    .testTag("offline_hidden_image")
            )
        }
        decodedBytes != null -> {
            val dataKey = remember(urlOrKey, maxDecodePx) {
                "data_${ImageUtils.dataUrlCacheKey(urlOrKey)}_$maxDecodePx"
            }
            val request = remember(context, decodedBytes, maxDecodePx, effectiveCrossfade, dataKey) {
                ImageRequest.Builder(context)
                    .data(decodedBytes)
                    .memoryCacheKey(dataKey)
                    .size(maxDecodePx)
                    .allowHardware(true)
                    .crossfade(effectiveCrossfade)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        isRemoteUrl -> {
            val effectiveDecodePx = remember(maxDecodePx, netState.isWeakOrSlow) {
                AdaptiveImageLoadingPolicy.effectiveDecodePx(maxDecodePx, netState)
            }
            val fullResKeyString = "url_${urlOrKey}_$maxDecodePx"
            val memoryKeyString = if (effectiveDecodePx == maxDecodePx) fullResKeyString else "url_${urlOrKey}_$effectiveDecodePx"
            // Single memory-cache lookup pass: avoids double-hashing/locking on full-res hits.
            val cacheStatus = remember(context, urlOrKey, fullResKeyString, memoryKeyString, netState.phase) {
                runCatching {
                    val cache = context.imageLoader.memoryCache ?: return@runCatching 0
                    if (cache[MemoryCache.Key(fullResKeyString)] != null) {
                        2 // full-res hit
                    } else if (
                        (memoryKeyString != fullResKeyString && cache[MemoryCache.Key(memoryKeyString)] != null) ||
                        cache[MemoryCache.Key(urlOrKey)] != null
                    ) {
                        1 // scaled or raw-url hit
                    } else {
                        0 // miss
                    }
                }.getOrDefault(0)
            }
            val cachedFullRes = cacheStatus == 2
            val resolvedDecodePx = if (cachedFullRes) maxDecodePx else effectiveDecodePx
            val resolvedMemoryKey = if (cachedFullRes) fullResKeyString else memoryKeyString
            val inMemoryCache = cacheStatus != 0
            var hasRenderedOnce by remember(urlOrKey) { mutableStateOf(inMemoryCache) }
            if (inMemoryCache && !hasRenderedOnce) {
                hasRenderedOnce = true
            }
            // Retry key only updates for NOT-yet-rendered images when connectivity returns,
            // preventing redundant re-downloads of already loaded valid bitmaps.
            val retryGen = if (hasRenderedOnce) 0L else (netState.reloadGeneration + netState.reconnectionGeneration)
            var loadPhase by remember(urlOrKey, retryGen) {
                mutableIntStateOf(if (hasRenderedOnce) 1 else if (!allowNewRemoteFetch) 3 else 0)
            } // 0=loading, 1=success, 2=failed/timedout, 3=unloaded_paused_offline

            LaunchedEffect(allowNewRemoteFetch, hasRenderedOnce) {
                if (!allowNewRemoteFetch && !hasRenderedOnce && loadPhase == 0) {
                    // Internet dropped before this image finished: stop showing shimmer immediately.
                    loadPhase = 3
                } else if (allowNewRemoteFetch && !hasRenderedOnce && loadPhase == 3) {
                    // Internet recovered: resume loading this unloaded image once.
                    loadPhase = 0
                }
            }

            LaunchedEffect(urlOrKey, retryGen, loadPhase, netState.isWeakOrSlow, allowNewRemoteFetch) {
                if (loadPhase == 0 && allowNewRemoteFetch) {
                    delay(AdaptiveImageLoadingPolicy.skeletonTimeoutMs(netState))
                    if (loadPhase == 0) {
                        loadPhase = 2
                        onRemoteTerminalFailure?.invoke()
                    }
                }
            }

            if (!allowNewRemoteFetch && !hasRenderedOnce) {
                // Grace period / reconnecting: do NOT dispatch new network requests and do NOT
                // show endless shimmer skeletons for newly scrolled-into-view unloaded images.
                Box(
                    modifier = modifier
                        .background(PlaceholderSurfaceBrush)
                        .testTag("offline_unloaded_image")
                )
            } else {
                val networkPolicy = if (allowNewRemoteFetch) CachePolicy.ENABLED else CachePolicy.DISABLED
                val request = remember(context, urlOrKey, resolvedDecodePx, resolvedMemoryKey, effectiveCrossfade, retryGen, networkPolicy) {
                    ImageRequest.Builder(context)
                        .data(urlOrKey)
                        .memoryCacheKey(resolvedMemoryKey)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(networkPolicy)
                        .size(resolvedDecodePx)
                        .allowHardware(true)
                        .crossfade(effectiveCrossfade)
                        .build()
                }
                Box(modifier = modifier) {
                    AsyncImage(
                        model = request,
                        contentDescription = contentDescription,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = contentScale,
                        onLoading = { if (!hasRenderedOnce && loadPhase != 1) loadPhase = 0 },
                        onSuccess = {
                            hasRenderedOnce = true
                            loadPhase = 1
                        },
                        onError = {
                            if (!hasRenderedOnce) {
                                loadPhase = if (allowNewRemoteFetch) 2 else 3
                                if (allowNewRemoteFetch) onRemoteTerminalFailure?.invoke()
                            }
                        }
                    )
                    if (loadPhase == 0 && showSkeletonWhileLoading && allowNewRemoteFetch) {
                        HirayaSkeletonShimmer(
                            shape = skeletonShape,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (skeletonTestTag != null) Modifier.testTag(skeletonTestTag) else Modifier)
                        )
                    } else if (loadPhase == 2 && fallbackDrawableRes != null) {
                        val fallbackReq = remember(context, fallbackDrawableRes, effectiveDecodePx) {
                            ImageRequest.Builder(context)
                                .data(fallbackDrawableRes)
                                .memoryCacheKey("res_${fallbackDrawableRes}_$effectiveDecodePx")
                                .size(effectiveDecodePx)
                                .allowHardware(true)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = fallbackReq,
                            contentDescription = contentDescription,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = contentScale
                        )
                    } else if (loadPhase == 2) {
                        Box(modifier = Modifier.fillMaxSize().background(PlaceholderSurfaceBrush))
                    } else if (loadPhase == 3 && !hasRenderedOnce) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(PlaceholderSurfaceBrush)
                                .testTag("offline_unloaded_image")
                        )
                    }
                }
            }
        }
        fallbackDrawableRes != null -> {
            val request = remember(context, fallbackDrawableRes, maxDecodePx) {
                ImageRequest.Builder(context)
                    .data(fallbackDrawableRes)
                    .memoryCacheKey("res_${fallbackDrawableRes}_$maxDecodePx")
                    .size(maxDecodePx)
                    .allowHardware(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = modifier.background(HirayaSurface),
                contentScale = contentScale
            )
        }
        else -> {
            Box(
                modifier = modifier.background(PlaceholderSurfaceBrush)
            )
        }
    }
}

@Composable
fun HirayaAvatar(
    imageUrl: String,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    role: String = "Member",
    isOnline: Boolean = false,
    showRing: Boolean = true,
    shape: Shape = CircleShape
) {
    val netState = LocalNetworkAppState.current
    val isGuestPreview = LocalIsGuestPreviewSession.current
    val hideRemoteAvatar = AdaptiveImageLoadingPolicy.shouldHideRemoteImage(netState, isGuestPreview)
    val showOnlineDot = isOnline && !AdaptiveImageLoadingPolicy.shouldHideOnlineIndicator(netState, isGuestPreview)
    var remoteFailed by remember(imageUrl, netState.reloadGeneration, netState.reconnectionGeneration) { mutableStateOf(false) }

    val roleEnum = CommunityRole.fromString(role)
    val ringBrush = when (roleEnum) {
        CommunityRole.OWNER, CommunityRole.HEAD_FOUNDER -> RingBrushRoyal
        CommunityRole.FOUNDER, CommunityRole.MANAGER -> RingBrushLeader
        else -> RingBrushMember
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (showRing) Modifier.border(2.dp, ringBrush, shape).padding(2.dp)
                    else Modifier
                )
                .clip(shape)
                .background(HirayaSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            val isLocalDrawable = imageUrl.isNotBlank() && HirayaDrawables.resolveLocalDrawable(imageUrl) != null
            val isRemoteOrData = imageUrl.startsWith("http") || imageUrl.startsWith("data:image/")
            val showMedia = isLocalDrawable || (isRemoteOrData && !hideRemoteAvatar && !remoteFailed)
            if (showMedia) {
                HirayaImage(
                    urlOrKey = imageUrl,
                    contentDescription = "$displayName avatar",
                    maxDecodePx = 192,
                    crossfade = false,
                    showSkeletonWhileLoading = true,
                    skeletonShape = shape,
                    skeletonTestTag = "avatar_skeleton",
                    onRemoteTerminalFailure = { remoteFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = displayName.trim().take(1).uppercase().ifBlank { "H" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = CinzelFamily,
                        color = if (hideRemoteAvatar) HirayaTextSecondary else HirayaGold
                    ),
                    modifier = Modifier.testTag(if (hideRemoteAvatar) "avatar_offline_placeholder" else "avatar_monogram")
                )
            }
        }
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.27f).dp.coerceIn(9.dp, 14.dp))
                    .clip(CircleShape)
                    .background(HirayaEmerald)
                    .border(1.5.dp, HirayaObsidian, CircleShape)
                    .testTag("avatar_online_dot")
            )
        }
    }
}

@Composable
fun HirayaLogoWordmark(
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 22,
    vibrantCompact: Boolean = false
) {
    val crownSize = if (vibrantCompact) (fontSizeSp + 10).dp else (fontSizeSp + 13).dp
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (vibrantCompact) 6.dp else 8.dp)
    ) {
        Canvas(modifier = Modifier.size(crownSize, crownSize * 0.84f)) {
            val sx = size.width / 36f
            val sy = size.height / 30f
            val crownStrokeBrush = Brush.verticalGradient(
                0.0f to Color(0xFFFFF4D2),
                0.55f to Color(0xFFF3C35F),
                1.0f to Color(0xFFC58A2A)
            )
            val crownPath = Path().apply {
                moveTo(5f * sx, 10f * sy)
                lineTo(11.5f * sx, 16.5f * sy)
                lineTo(18f * sx, 6.2f * sy)
                lineTo(24.5f * sx, 16.5f * sy)
                lineTo(31f * sx, 10f * sy)
                lineTo(27.5f * sx, 22.8f * sy)
                lineTo(8.5f * sx, 22.8f * sy)
                close()
            }
            val innerCrown = Path().apply {
                moveTo(9.5f * sx, 14.2f * sy)
                lineTo(13.8f * sx, 19.2f * sy)
                lineTo(18f * sx, 11.4f * sy)
                lineTo(22.2f * sx, 19.2f * sy)
                lineTo(26.5f * sx, 14.2f * sy)
            }
            drawPath(
                path = crownPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFF4D2).copy(alpha = 0.25f), Color(0xFFC58A2A).copy(alpha = 0.35f))
                )
            )
            drawPath(
                path = crownPath,
                brush = crownStrokeBrush,
                style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = innerCrown,
                brush = crownStrokeBrush,
                style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawLine(
                brush = Brush.horizontalGradient(listOf(Color(0xFFC58A2A), Color(0xFFF3C35F), Color(0xFFFFF4D2))),
                start = Offset(8.5f * sx, 26.2f * sy),
                end = Offset(27.5f * sx, 26.2f * sy),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Crown tip jewels & 4-point mini sparkles
            drawCircle(Color(0xFFFFF4D2), radius = 1.7f * sx, center = Offset(18f * sx, 5.2f * sy))
            drawCircle(Color(0xFFF3C35F), radius = 1.4f * sx, center = Offset(4.8f * sx, 9.2f * sy))
            drawCircle(Color(0xFFF3C35F), radius = 1.4f * sx, center = Offset(31.2f * sx, 9.2f * sy))
            drawFourPointStar(
                center = Offset(4.5f * sx, 4.8f * sy),
                outerRadius = 2.4f * sx,
                color = Color(0xFFFFF4D2)
            )
            drawFourPointStar(
                center = Offset(24.5f * sx, 4.2f * sy),
                outerRadius = 1.8f * sx,
                color = Color(0xFFF3C35F)
            )
        }
        Box {
            // Arching champagne-gold swoosh ending in a crisp 4-point sparkle star
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val topArc = Path().apply {
                    moveTo(w * 0.04f, h * 0.14f)
                    quadraticTo(w * 0.46f, -h * 0.24f, w * 0.85f, h * 0.04f)
                }
                drawPath(
                    path = topArc,
                    brush = Brush.horizontalGradient(
                        0.0f to Color(0xFFC58A2A).copy(alpha = 0.0f),
                        0.32f to Color(0xFFE7B54F),
                        0.75f to Color(0xFFF5CA69),
                        1.0f to Color(0xFFFFF4D2)
                    ),
                    style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawFourPointStar(
                    center = Offset(w * 0.87f, h * 0.05f),
                    outerRadius = 4.5.dp.toPx(),
                    color = Color(0xFFFFE599)
                )
                val bottomArc = Path().apply {
                    moveTo(-w * 0.04f, h * 0.94f)
                    quadraticTo(w * 0.18f, h * 1.12f, w * 0.44f, h * 1.04f)
                }
                drawPath(
                    path = bottomArc,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFE7B54F).copy(alpha = 0.72f),
                            Color(0xFFFFF4D2).copy(alpha = 0.12f)
                        )
                    ),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "HIRAYA",
                modifier = Modifier.padding(top = 6.dp, bottom = 3.dp),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Black,
                    fontSize = fontSizeSp.sp,
                    letterSpacing = 0.9.sp,
                    brush = Brush.horizontalGradient(
                        0.0f to Color(0xFFFFF6DA),
                        0.38f to Color(0xFFF5CA69),
                        0.72f to Color(0xFFE7B54F),
                        1.0f to Color(0xFFC58A2A)
                    )
                )
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val inner = outerRadius * 0.28f
    val star = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + outerRadius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + outerRadius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - outerRadius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = star, color = color)
}

@Composable
fun RoleBadge(
    role: String,
    modifier: Modifier = Modifier
) {
    val bg: Color
    val fg: Color
    when (role.lowercase()) {
        "owner", "head founder" -> {
            bg = Color(0xFF2E261B)
            fg = HirayaChampagneGold
        }
        "founder", "manager", "head admin", "admin" -> {
            bg = Color(0xFF1F2B42)
            fg = HirayaSkyBlue
        }
        "editor", "bigo host", "official host" -> {
            bg = Color(0xFF282012)
            fg = HirayaGoldLight
        }
        else -> {
            bg = Color(0xFF1D1D24)
            fg = HirayaTextSecondary
        }
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = role.uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CinzelFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            ),
            maxLines = 1
        )
    }
}

private val HirayaSurfaceHighlightFallback = Color(0xFF262C42)

@Composable
fun LiveBadge(text: String = "LIVE", modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = HirayaLiveRed,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
fun DiamondPill(
    amount: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        color = HirayaSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, HirayaBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Diamond,
                contentDescription = "Diamonds",
                tint = HirayaSkyBlue,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = amount.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = HirayaTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun BeanPill(amount: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color(0xFF262119),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, HirayaChampagneGold.copy(alpha = 0.40f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "\uD83E\uDED8", fontSize = 12.sp)
            Text(
                text = "$amount Beans",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = HirayaChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun NeonBorderCard(
    modifier: Modifier = Modifier,
    glowBrush: Brush = Brush.linearGradient(
        listOf(HirayaBorder, HirayaSkyBlue.copy(alpha = 0.25f), HirayaBorder)
    ),
    containerColor: Color = HirayaSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, glowBrush)
    ) {
        Column(content = content)
    }
}

@Composable
fun NeonCorners(
    modifier: Modifier = Modifier,
    goldTone: Boolean = false
) {
    val cornerColor = if (goldTone) {
        Color(0xFFD4AF37).copy(alpha = 0.78f)
    } else {
        Color(0xFFDC2626).copy(alpha = 0.68f)
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val inset = 8.dp.toPx()
        val arm = 11.dp.toPx()
        val strokePx = 1.5.dp.toPx()
        val radius = 4.dp.toPx()
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

        // Top-left bracket
        drawPath(
            path = Path().apply {
                moveTo(inset, inset + arm)
                lineTo(inset, inset + radius)
                quadraticTo(inset, inset, inset + radius, inset)
                lineTo(inset + arm, inset)
            },
            color = cornerColor,
            style = stroke
        )
        // Top-right bracket
        drawPath(
            path = Path().apply {
                moveTo(size.width - inset - arm, inset)
                lineTo(size.width - inset - radius, inset)
                quadraticTo(size.width - inset, inset, size.width - inset, inset + radius)
                lineTo(size.width - inset, inset + arm)
            },
            color = cornerColor,
            style = stroke
        )
        // Bottom-left bracket
        drawPath(
            path = Path().apply {
                moveTo(inset, size.height - inset - arm)
                lineTo(inset, size.height - inset - radius)
                quadraticTo(inset, size.height - inset, inset + radius, size.height - inset)
                lineTo(inset + arm, size.height - inset)
            },
            color = cornerColor,
            style = stroke
        )
        // Bottom-right bracket
        drawPath(
            path = Path().apply {
                moveTo(size.width - inset - arm, size.height - inset)
                lineTo(size.width - inset - radius, size.height - inset)
                quadraticTo(
                    size.width - inset,
                    size.height - inset,
                    size.width - inset,
                    size.height - inset - radius
                )
                lineTo(size.width - inset, size.height - inset - arm)
            },
            color = cornerColor,
            style = stroke
        )
    }
}

@Composable
fun HirayaGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = HirayaSurfaceElevated
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                    } else {
                        Brush.horizontalGradient(listOf(HirayaSurfaceElevated, HirayaSurfaceElevated))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isLoading) "Please wait..." else text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (enabled) Color(0xFF14110A) else HirayaTextMuted,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(HirayaGold, HirayaGoldDeep))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color(0xFF1A1200),
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun StatusBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isError && !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val bg = Color(0xFF3E131D)
        val fg = HirayaCrimson
        Surface(
            color = bg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, fg.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextPrimary),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss banner",
                        tint = HirayaTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftPickerSheet(
    recipientName: String,
    walletBalance: Int,
    onDismiss: () -> Unit,
    onSendGift: (VirtualGiftItem, Int) -> Unit,
    onOpenRecharge: () -> Unit,
    recipients: List<Pair<String, String>> = emptyList(),
    initialRecipientUid: String = "",
    onSelectRecipient: ((String) -> Unit)? = null,
    freeHeatGifts: List<UserInventoryItem> = emptyList(),
    onSendFreeHeatGift: ((UserInventoryItem) -> Unit)? = null,
    onBlockedGiftAction: ((String) -> Unit)? = null
) {
    val networkState = LocalNetworkAppState.current
    val isGuestPreview = LocalIsGuestPreviewSession.current
    val giftPermission = OnlineActionGuard.evaluateGiftAction(networkState, isGuestPreview)
    val giftBlockedReason = giftPermission.blockedMessageOrNull()
    val canSendGiftNow = giftPermission.isAllowed
    var inlineBlockedMessage by remember(networkState.phase) { mutableStateOf<String?>(null) }

    var selectedGift by remember { mutableStateOf(HirayaCatalogs.DEFAULT_VIRTUAL_GIFTS.first()) }
    var quantity by remember { mutableIntStateOf(1) }
    var selectedRecipientUid by remember(initialRecipientUid, recipients) {
        mutableStateOf(
            initialRecipientUid.takeIf { uid -> recipients.any { it.first == uid } }
                ?: recipients.firstOrNull()?.first.orEmpty()
        )
    }
    val activeRecipientName = recipients.firstOrNull { it.first == selectedRecipientUid }?.second ?: recipientName

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Send Gift to $activeRecipientName",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Balance: $walletBalance Diamonds",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF475569))
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenRecharge()
                    },
                    modifier = Modifier.testTag("gift_sheet_recharge_button")
                ) {
                    Text("Recharge", color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
                }
            }

            if (recipients.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        count = recipients.size,
                        key = { idx -> "${recipients[idx].first}_$idx" },
                        contentType = { "gift_recipient_pill" }
                    ) { idx ->
                        val (uid, name) = recipients[idx]
                        val selected = uid == selectedRecipientUid
                        Surface(
                            color = if (selected) Color(0xFFD97706) else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) Color(0xFFD97706) else Color(0xFFE2E8F0)),
                            modifier = Modifier.clickable {
                                selectedRecipientUid = uid
                                onSelectRecipient?.invoke(uid)
                            }
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) Color.White else Color(0xFF334155),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            val usableFreeGifts = remember(freeHeatGifts) {
                freeHeatGifts.filter { it.quantity > 0 && !it.isExpired() }
            }
            if (usableFreeGifts.isNotEmpty() && onSendFreeHeatGift != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Free Heat Bag (From Room Daily Tasks)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFF0284C7),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            count = usableFreeGifts.size,
                            key = { idx -> usableFreeGifts[idx].id },
                            contentType = { "free_heat_gift_pill" }
                        ) { idx ->
                            val item = usableFreeGifts[idx]
                            Surface(
                                onClick = {
                                    if (canSendGiftNow) {
                                        onSendFreeHeatGift(item)
                                    } else {
                                        val msg = giftBlockedReason ?: OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE
                                        inlineBlockedMessage = msg
                                        onBlockedGiftAction?.invoke(msg)
                                    }
                                },
                                color = if (canSendGiftNow) Color(0xFFF0F9FF) else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (canSendGiftNow) Color(0xFF7DD3FC) else Color(0xFFCBD5E1)),
                                modifier = Modifier.testTag("free_heat_gift_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = item.icon.ifBlank { "\uD83D\uDD25" }, fontSize = 18.sp)
                                    Column {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color(0xFF0F172A),
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "x${item.quantity} · Free Send",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color(0xFF0284C7),
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.height(270.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = HirayaCatalogs.DEFAULT_VIRTUAL_GIFTS,
                    key = { it.id },
                    contentType = { "virtual_gift_tile" }
                ) { gift ->
                    val isSelected = selectedGift.id == gift.id
                    Surface(
                        modifier = Modifier
                            .clickable { selectedGift = gift }
                            .testTag("gift_item_${gift.id}"),
                        color = if (isSelected) Color(0xFFFEF3C7) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color(0xFFD97706) else Color(0xFFE2E8F0)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = gift.icon, fontSize = 26.sp)
                            Text(
                                text = gift.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${gift.diamonds} \uD83D\uDC8E",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFFB45309),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1, 5, 10, 99).forEach { q ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { quantity = q },
                        color = if (quantity == q) Color(0xFFD97706) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (quantity == q) Color(0xFFD97706) else Color(0xFFE2E8F0))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "x$q",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (quantity == q) Color.White else Color(0xFF334155),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            val displayedWarning = giftBlockedReason ?: inlineBlockedMessage
            if (!displayedWarning.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_network_warning_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Connection warning",
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = displayedWarning,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF92400E),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            val totalCost = selectedGift.diamonds * quantity
            val sendButtonLabel = when {
                canSendGiftNow -> "Send ${selectedGift.icon} ${selectedGift.name} x$quantity ($totalCost \uD83D\uDC8E)"
                networkState.phase == NetworkPhase.WEAK_CONNECTION -> "Weak Connection · Sending Paused"
                networkState.phase == NetworkPhase.RECONNECTING -> "Reconnecting… · Sending Paused"
                else -> "Offline · Sending Unavailable"
            }
            HirayaGradientButton(
                text = sendButtonLabel,
                onClick = {
                    if (canSendGiftNow) {
                        onSendGift(selectedGift, quantity)
                    } else {
                        val msg = giftBlockedReason ?: OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE
                        inlineBlockedMessage = msg
                        onBlockedGiftAction?.invoke(msg)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_send_gift_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MemberProfileBottomSheet(
    member: MemberDirectoryProfile,
    isSelf: Boolean,
    isFollowing: Boolean,
    followerCount: Int,
    rankingStandings: List<GlobalRankEntry> = emptyList(),
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onMessage: () -> Unit,
    onReport: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HirayaAvatar(
                    imageUrl = member.profilePicture,
                    displayName = member.displayName,
                    size = 72.dp,
                    role = member.familyRole,
                    isOnline = member.isOnline
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = member.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (member.isVerifiedBadge) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified",
                                tint = HirayaGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${member.username} · ID ${member.bigoId}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = HirayaTextSecondary,
                            fontFamily = JetBrainsMonoFamily
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoleBadge(role = member.familyRole)
                        Surface(
                            color = HirayaSurface,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Lv.${member.userLevel} · VIP ${member.vipLevel}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaVioletSoft)
                            )
                        }
                    }
                }
            }

            if (member.bio.isNotBlank()) {
                Text(
                    text = member.bio,
                    style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = HirayaSurface,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(followerCount.toString(), style = MaterialTheme.typography.titleMedium)
                        Text("Followers", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    color = HirayaSurface,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = member.city.ifBlank { member.country },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Region", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                    }
                }
            }

            if (rankingStandings.isNotEmpty()) {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rankingStandings.forEach { entry ->
                        val catLabel = GlobalRankCategory.fromId(entry.category).label
                        Surface(
                            color = HirayaGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "$catLabel #${entry.rank}",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleFollow,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_follow_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) HirayaSurfaceElevated else HirayaViolet
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFollowing) "Following" else "Follow")
                    }
                    OutlinedButton(
                        onClick = onMessage,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_message_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Message")
                    }
                    IconButton(
                        onClick = onReport,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, HirayaBorder, RoundedCornerShape(12.dp))
                            .testTag("sheet_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Report member",
                            tint = HirayaCrimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = immersiveDialogProperties(),
        containerColor = HirayaObsidian,
        title = {
            SyncImmersiveDialogWindow()
            Text("Report $targetLabel")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe the violation so HIRAYA moderators can review it.",
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason) },
                enabled = reason.trim().length >= 3
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
