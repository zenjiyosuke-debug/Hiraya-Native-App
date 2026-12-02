package com.example.ui.screens

import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.repository.AuthRepository
import com.example.ui.components.NeonCorners
import com.example.ui.components.StatusBanner
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSkyBlueDeep
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.PlayfairDisplayFamily
import com.google.firebase.auth.FirebaseUser

@Composable
fun HirayaLaunchSplashScreen(
    modifier: Modifier = Modifier,
    showProgress: Boolean = true,
    durationMillis: Int = 3_200
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(showProgress, durationMillis) {
        if (showProgress) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis.coerceAtLeast(800), easing = LinearEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF292826))
            .testTag("launch_splash_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_launch_splash),
            contentDescription = "HIRAYA — Live Connect Shine",
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        )

        if (showProgress) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 22.dp)
                    .fillMaxWidth(0.36f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFD69F3A), Color(0xFFFFF2C8))
                            )
                        )
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun rememberPrebufferedPromoPlayer(
    onFirstFrameRendered: () -> Unit,
    onFinishedOrError: () -> Unit
): ExoPlayer {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFirstFrame by rememberUpdatedState(onFirstFrameRendered)
    val currentOnFinish by rememberUpdatedState(onFinishedOrError)

    val promoUri = remember(context.packageName) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.promo_intro}")
    }
    val exoPlayer = remember(promoUri) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            setMediaItem(MediaItem.fromUri(promoUri))
            repeatMode = Player.REPEAT_MODE_OFF
            volume = 1f
            playWhenReady = false
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                currentOnFirstFrame()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    currentOnFirstFrame()
                } else if (playbackState == Player.STATE_ENDED) {
                    currentOnFinish()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(AuthRepository.DIAG_TAG, "Promo video playback error: ${error.message}")
                currentOnFinish()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> {
                    if (exoPlayer.playWhenReady) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return exoPlayer
}

@OptIn(UnstableApi::class)
@Composable
fun HirayaPromoVideoScreen(
    exoPlayer: ExoPlayer,
    showSkipButton: Boolean,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSkip by rememberUpdatedState(onSkip)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0A0C))
            .testTag("promo_video_screen")
    ) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.view_promo_player, null, false) as PlayerView).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showSkipButton) {
            // Small Skip icon button on the top-right corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 10.dp, end = 12.dp)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(role = Role.Button, onClickLabel = "Skip intro video") {
                        currentOnSkip()
                    }
                    .testTag("promo_video_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0x88141216),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.75.dp, Color(0x8CE7C067))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Skip",
                            color = Color(0xFFFFF4DC),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Skip",
                            tint = Color(0xFFF5CA69),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onAttemptSilentSignIn: () -> Unit,
    attemptSilentSignInOnEnter: Boolean = true,
    showDebugGuestButton: Boolean = BuildConfig.DEBUG,
    onDebugGuestSignIn: () -> Unit = {}
) {
    LaunchedEffect(attemptSilentSignInOnEnter) {
        if (attemptSilentSignInOnEnter) {
            Log.i(AuthRepository.DIAG_TAG, "[Stage 8] AuthScreen entered; triggering silent sign-in check")
            onAttemptSilentSignIn()
        }
    }
    LaunchedEffect(statusMessage, statusIsError, isSigningIn) {
        if (!statusMessage.isNullOrBlank()) {
            Log.i(
                AuthRepository.DIAG_TAG,
                "[Stage 8] AuthScreen banner: isError=$statusIsError, isSigningIn=$isSigningIn, message=$statusMessage"
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
    ) {
        AuthAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper HIRAYA princess & pink-blue aurora hero seamlessly blending into #171B2B
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .aspectRatio(16f / 9.2f)
                    .clipToBounds()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_header_art_1796155524328),
                    contentDescription = "HIRAYA — Live Connect Shine",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to HirayaVoid.copy(alpha = 0.25f),
                                0.20f to Color.Transparent,
                                0.65f to Color.Transparent,
                                0.88f to HirayaVoid.copy(alpha = 0.78f),
                                1.0f to HirayaVoid
                            )
                        )
                )
            }

            // Overlapping Glowing Crown Emblem + Italic Champagne-Gold Branding + Plain Tagline
            Column(
                modifier = Modifier
                    .offset(y = (-42).dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HirayaCrownBadge()

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "HIRAYA",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        fontSize = 38.sp,
                        lineHeight = 40.sp,
                        letterSpacing = 1.8.sp,
                        brush = Brush.verticalGradient(
                            0.0f to Color(0xFFFFF7D6),
                            0.34f to Color(0xFFF9DF8B),
                            0.66f to HirayaChampagneGold,
                            1.0f to HirayaGoldDeep
                        )
                    )
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "LIVE · CONNECT · SHINE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFFF8F5FF),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.4.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }

            // Dark #221E32 Login Card with Purple Border + Gold-Crown Hairline Divider
            Column(
                modifier = Modifier
                    .offset(y = (-24).dp)
                    .fillMaxWidth()
                    .widthIn(max = 396.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusBanner(
                    message = statusMessage,
                    isError = statusIsError,
                    onDismiss = onDismissBanner
                )

                Surface(
                    color = HirayaSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = HirayaBorder
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Welcome Back to the Stage",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Bold,
                                    color = HirayaChampagneGold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Sign in with your Google account to join live rooms, parties, and creator gifts.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = HirayaTextSecondary,
                                    fontSize = 12.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                        }

                        Button(
                            onClick = {
                                Log.i(AuthRepository.DIAG_TAG, "[Stage 1] Continue with Google button tapped")
                                onGoogleSignIn()
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = HirayaTextPrimary,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = HirayaTextSecondary
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                HirayaPinkDeep,
                                                HirayaSkyBlueDeep
                                            )
                                        ),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSigningIn) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = HirayaChampagneGold
                                        )
                                        Text(
                                            text = "Connecting Google...",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = HirayaTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_google_logo),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = "Continue with Google",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (showDebugGuestButton && BuildConfig.DEBUG) {
                            OutlinedButton(
                                onClick = {
                                    Log.i(AuthRepository.DIAG_TAG, "[DebugGuest] Continue as Guest (Debug) tapped")
                                    onDebugGuestSignIn()
                                },
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("debug_guest_sign_in_button"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = HirayaChampagneGold.copy(alpha = 0.55f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = HirayaVoid.copy(alpha = 0.55f),
                                    contentColor = HirayaChampagneGold
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = HirayaChampagneGold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.continue_guest_debug),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = HirayaChampagneGold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            Text(
                                text = stringResource(R.string.debug_guest_hint),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaTextSecondary.copy(alpha = 0.78f),
                                    fontSize = 10.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Bottom Gold-Crown Hairline Divider
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, HirayaChampagneGold.copy(alpha = 0.8f))
                                )
                            )
                    )
                    Spacer(Modifier.width(12.dp))
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        val crown = Path().apply {
                            moveTo(w * 0.12f, h * 0.30f)
                            lineTo(w * 0.32f, h * 0.56f)
                            lineTo(w * 0.50f, h * 0.16f)
                            lineTo(w * 0.68f, h * 0.56f)
                            lineTo(w * 0.88f, h * 0.30f)
                            lineTo(w * 0.78f, h * 0.78f)
                            lineTo(w * 0.22f, h * 0.78f)
                            close()
                        }
                        drawPath(path = crown, color = HirayaChampagneGold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(HirayaChampagneGold.copy(alpha = 0.8f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthAmbientBackground() {
    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle ambient radial glows on dark navy stage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to HirayaVoid,
                        0.48f to HirayaSurface,
                        1.0f to HirayaVoid
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(HirayaPink.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(540f, 360f),
                        radius = 780f
                    )
                )
        )

        // Bottom soft pink & muted sky blue decorative waves
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val w = size.width
            val h = size.height

            val fillWave = Path().apply {
                moveTo(0f, h * 0.63f)
                cubicTo(w * 0.23f, h * 0.36f, w * 0.43f, h * 0.86f, w * 0.70f, h * 0.54f)
                cubicTo(w * 0.85f, h * 0.35f, w * 0.93f, h * 0.52f, w, h * 0.42f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = fillWave,
                color = HirayaSkyBlue.copy(alpha = 0.12f)
            )

            val strokeWave1 = Path().apply {
                moveTo(0f, h * 0.63f)
                cubicTo(w * 0.23f, h * 0.36f, w * 0.43f, h * 0.86f, w * 0.70f, h * 0.54f)
                cubicTo(w * 0.85f, h * 0.35f, w * 0.93f, h * 0.52f, w, h * 0.42f)
            }
            drawPath(
                path = strokeWave1,
                brush = Brush.horizontalGradient(
                    listOf(
                        HirayaPink.copy(alpha = 0f),
                        HirayaPink.copy(alpha = 0.45f),
                        HirayaSkyBlue.copy(alpha = 0f)
                    )
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            val strokeWave2 = Path().apply {
                moveTo(0f, h * 0.79f)
                cubicTo(w * 0.27f, h * 0.60f, w * 0.52f, h * 0.94f, w * 0.77f, h * 0.67f)
                cubicTo(w * 0.88f, h * 0.56f, w * 0.95f, h * 0.65f, w, h * 0.60f)
            }
            drawPath(
                path = strokeWave2,
                brush = Brush.horizontalGradient(
                    listOf(
                        HirayaSkyBlue.copy(alpha = 0f),
                        HirayaSkyBlue.copy(alpha = 0.38f),
                        HirayaPink.copy(alpha = 0f)
                    )
                ),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun HirayaCrownBadge() {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        HirayaSurfaceElevated.copy(alpha = 0.96f),
                        HirayaVoid.copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = 1.25.dp,
                color = HirayaPinkSoft.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(30.dp, 26.dp)) {
            val sx = size.width / 36f
            val sy = size.height / 30f
            val crownPath = Path().apply {
                moveTo(4.5f * sx, 9f * sy)
                lineTo(11.5f * sx, 16f * sy)
                lineTo(18f * sx, 6f * sy)
                lineTo(24.5f * sx, 16f * sy)
                lineTo(31.5f * sx, 9f * sy)
                lineTo(28f * sx, 22f * sy)
                lineTo(8f * sx, 22f * sy)
                close()
            }
            drawPath(
                path = crownPath,
                color = HirayaGoldLight,
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
            )
            drawLine(
                color = HirayaGoldLight,
                start = Offset(8.5f * sx, 25.5f * sy),
                end = Offset(27.5f * sx, 25.5f * sy),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun CompleteProfileScreen(
    firebaseUser: FirebaseUser,
    isBusy: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onDismissBanner: () -> Unit,
    onSubmitProfile: (
        displayName: String,
        username: String,
        bigoId: String,
        avatarUri: Uri?,
        bio: String,
        country: String,
        city: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    LaunchedEffect(firebaseUser.uid) {
        Log.i(
            AuthRepository.DIAG_TAG,
            "[Stage 8] CompleteProfileScreen entered for uid=${firebaseUser.uid}, email=${firebaseUser.email}"
        )
    }
    val defaultName = firebaseUser.displayName?.take(40).orEmpty()
    val rawEmailUser = firebaseUser.email
        ?.substringBefore("@")
        ?.lowercase()
        ?.replace(Regex("[^a-z0-9_.]"), "")
        ?.take(24)
        .orEmpty()
    val defaultUser = when {
        rawEmailUser.length >= 3 -> rawEmailUser
        rawEmailUser.isNotEmpty() -> "hiraya_$rawEmailUser".take(24)
        else -> "hiraya_member"
    }

    var displayName by remember(firebaseUser.uid) { mutableStateOf(defaultName) }
    var username by remember(firebaseUser.uid) { mutableStateOf(defaultUser) }
    var avatarUri by remember(firebaseUser.uid) { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) avatarUri = uri
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = HirayaInnerPanel,
        unfocusedContainerColor = HirayaInnerPanel,
        focusedBorderColor = HirayaPink,
        unfocusedBorderColor = HirayaBorder,
        focusedTextColor = HirayaTextPrimary,
        unfocusedTextColor = HirayaTextPrimary,
        cursorColor = HirayaChampagneGold,
        focusedPlaceholderColor = HirayaTextSecondary.copy(alpha = 0.6f),
        unfocusedPlaceholderColor = HirayaTextSecondary.copy(alpha = 0.6f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = HirayaSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 448.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                NeonCorners(
                    goldTone = true,
                    modifier = Modifier.matchParentSize()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header + Top-Right Sign Out Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "HIRAYA · COMPLETE PROFILE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaSkyBlue,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.8.sp
                                )
                            )
                            Text(
                                text = "Finish Your HIRAYA Account",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    brush = Brush.verticalGradient(
                                        0.0f to Color(0xFFFFF7D6),
                                        0.35f to Color(0xFFF9DF8B),
                                        0.70f to HirayaChampagneGold,
                                        1.0f to HirayaGoldDeep
                                    )
                                )
                            )
                            Text(
                                text = firebaseUser.email ?: "Google User",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = HirayaTextSecondary,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            onClick = onSignOut,
                            color = HirayaSurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("onboarding_sign_out_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign Out",
                                    tint = Color(0xFFFECACA),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Sign Out",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color(0xFFFECACA),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }

                    StatusBanner(statusMessage, statusIsError, onDismissBanner)

                    // Compact Avatar Picker Row
                    Surface(
                        color = HirayaInnerPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("onboarding_pick_avatar")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(HirayaSurfaceElevated)
                                    .border(1.dp, HirayaChampagneGold.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarUri != null) {
                                    AsyncImage(
                                        model = avatarUri,
                                        contentDescription = "Avatar preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Upload profile avatar",
                                        tint = HirayaChampagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (avatarUri != null) {
                                    "Change Profile Photo"
                                } else {
                                    "Add Profile Photo (Optional)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = HirayaChampagneGold,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                )
                            )
                        }
                    }

                    // Display Name *
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Display Name *",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = HirayaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            placeholder = { Text("Your HIRAYA Display Name", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = HirayaChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_display_name")
                        )
                    }

                    // Custom Username * + Auto-generated User ID helper
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Custom Username *",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = HirayaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { input ->
                                username = input.lowercase().filter { c ->
                                    c.isLetterOrDigit() || c == '_' || c == '.'
                                }
                            },
                            placeholder = { Text("e.g. queen_miyu", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_username")
                        )
                        Text(
                            text = "Your unique User ID will be generated automatically (numbers only).",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = HirayaTextSecondary,
                                fontSize = 11.sp
                            )
                        )
                    }

                    // Complete & Enter HIRAYA CTA Pill
                    Button(
                        onClick = {
                            onSubmitProfile(
                                displayName,
                                username,
                                "",
                                avatarUri,
                                "Official HIRAYA community member.",
                                "Philippines",
                                "Metro Manila"
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_submit_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            HirayaPinkDeep,
                                            HirayaSkyBlueDeep
                                        )
                                    ),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (isBusy) "Creating Profile..." else "Complete & Enter HIRAYA",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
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
