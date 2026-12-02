package com.example

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.core.configureAppCheck
import com.example.data.repository.AuthRepository
import com.example.service.HirayaFirebaseMessagingService
import com.example.ui.HirayaAppRoot
import com.example.ui.MainViewModel
import com.example.ui.components.applyImmersiveSystemBars
import com.example.ui.theme.HirayaTheme
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    companion object {
        @Volatile
        private var introCompletedInProcess = false
    }

    private var mainViewModelRef: MainViewModel? = null
    @Volatile
    private var immersiveFullscreenLocked: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var promoPlayer: ExoPlayer? = null
    private var splashProgressAnimator: ValueAnimator? = null
    private var audioFadeAnimator: ValueAnimator? = null
    private var composeMounted = false
    private var videoStarted = false
    private var videoExiting = false
    private var videoFirstFrameReady = false
    private var introFinishedState by mutableStateOf(false)

    private var composeAppView: ComposeView? = null
    private var promoVideoContainer: View? = null
    private var promoSkipButton: View? = null
    private var splashOverlayContainer: View? = null
    private var pendingVideoRunnable: Runnable? = null

    fun setImmersiveFullscreenLocked(locked: Boolean) {
        immersiveFullscreenLocked = locked
        applyImmersiveSystemBars(window, window.decorView, locked)
    }

    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val launchStartElapsedMs = SystemClock.elapsedRealtime()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        if (savedInstanceState != null && introCompletedInProcess) {
            introFinishedState = true
            configureAppCheck(this, intent)
            HirayaFirebaseMessagingService.ensureChannel(this)
            setContent {
                HirayaTheme {
                    val vm: MainViewModel = viewModel()
                    mainViewModelRef = vm
                    LaunchedEffect(vm) {
                        val section = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
                        val target = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
                        vm.handleNotificationIntent(section, target)
                    }
                    HirayaAppRoot(
                        viewModel = vm,
                        introFinished = true
                    )
                }
            }
            return
        }

        // Pure Zygote View layout first -> Frame 1 draws fullscreen immediately (< 50ms)
        setContentView(R.layout.activity_main_intro)

        val rootContainer = findViewById<View>(R.id.root_intro_container)
        val composeView = findViewById<ComposeView>(R.id.compose_app_view).also {
            it.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }
        val videoContainer = findViewById<View>(R.id.promo_video_container)
        val playerView = findViewById<PlayerView>(R.id.promo_player_view)
        val skipButton = findViewById<View>(R.id.promo_skip_button)
        val splashOverlay = findViewById<View>(R.id.splash_overlay_container)
        val progressTrack = findViewById<FrameLayout>(R.id.splash_progress_track)
        val progressFill = findViewById<View>(R.id.splash_progress_fill)

        composeAppView = composeView
        promoVideoContainer = videoContainer
        promoSkipButton = skipButton
        splashOverlayContainer = splashOverlay

        val density = resources.displayMetrics.density
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            (skipButton.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                lp.topMargin = sysBars.top + (10f * density).toInt()
                skipButton.layoutParams = lp
            }
            (progressTrack.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                lp.bottomMargin = sysBars.bottom + (24f * density).toInt()
                progressTrack.layoutParams = lp
            }
            insets
        }
        ViewCompat.requestApplyInsets(rootContainer)

        progressTrack.post {
            val targetWidth = progressTrack.width.coerceAtLeast((136f * density).toInt())
            val startWidth = (10f * density).toInt().coerceAtMost(targetWidth)
            splashProgressAnimator = ValueAnimator.ofInt(startWidth, targetWidth).apply {
                duration = 3_100L
                interpolator = LinearInterpolator()
                addUpdateListener { anim ->
                    val lp = progressFill.layoutParams
                    lp.width = anim.animatedValue as Int
                    progressFill.layoutParams = lp
                }
                start()
            }
        }

        skipButton.setOnClickListener {
            beginVideoExit()
        }

        // Initialize player & pre-verify heavy classes right AFTER Frame 1 has painted
        splashOverlay.post {
            if (isFinishing || isDestroyed) return@post

            preloadHeavyClassesInBackground()

            playerView.useController = false
            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            playerView.setShutterBackgroundColor(AndroidColor.TRANSPARENT)

            val promoUri = Uri.parse("android.resource://$packageName/${R.raw.promo_intro}")
            val player = ExoPlayer.Builder(this).build().apply {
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
                addListener(object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        videoFirstFrameReady = true
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            videoFirstFrameReady = true
                        } else if (playbackState == Player.STATE_ENDED) {
                            beginVideoExit()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Log.w(AuthRepository.DIAG_TAG, "Promo video playback error: ${error.message}")
                        beginVideoExit()
                    }
                })
                prepare()
            }
            promoPlayer = player
            playerView.player = player

            val checkAndPlayRunnable = object : Runnable {
                override fun run() {
                    if (isFinishing || isDestroyed || videoStarted || videoExiting) return
                    val totalElapsed = SystemClock.elapsedRealtime() - launchStartElapsedMs
                    if (videoFirstFrameReady || totalElapsed >= 3_800L) {
                        transitionSplashToVideo()
                    } else {
                        mainHandler.postDelayed(this, 40L)
                    }
                }
            }
            pendingVideoRunnable = checkAndPlayRunnable

            val elapsed = (SystemClock.elapsedRealtime() - launchStartElapsedMs).coerceAtLeast(0L)
            val delayMs = (3_200L - elapsed).coerceIn(1_600L, 3_200L)
            mainHandler.postDelayed(checkAndPlayRunnable, delayMs)
        }
    }

    private fun preloadHeavyClassesInBackground() {
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            runCatching {
                val loader = classLoader
                listOf(
                    "com.example.ui.MainViewModel",
                    "com.example.ui.AppNavigationKt",
                    "com.example.ui.screens.AuthScreensKt",
                    "com.example.ui.screens.DiscoveryHomeScreenKt",
                    "com.example.ui.theme.ThemeKt",
                    "com.example.ui.theme.TypeKt",
                    "com.google.firebase.auth.FirebaseAuth",
                    "com.google.firebase.firestore.FirebaseFirestore"
                ).forEach { name ->
                    runCatching { Class.forName(name, false, loader) }
                }
            }
            executor.shutdown()
        }
    }

    private fun transitionSplashToVideo() {
        if (videoStarted || videoExiting || isFinishing || isDestroyed) return
        videoStarted = true

        promoPlayer?.play()
        promoSkipButton?.let { skip ->
            skip.alpha = 0f
            skip.visibility = View.VISIBLE
            skip.animate()
                .alpha(1f)
                .setDuration(280L)
                .setStartDelay(180L)
                .start()
        }

        val splashOverlay = splashOverlayContainer ?: return
        splashOverlay.animate()
            .alpha(0f)
            .scaleX(1.03f)
            .scaleY(1.03f)
            .setDuration(520L)
            .setInterpolator(PathInterpolator(0.4f, 0f, 0.2f, 1f))
            .withEndAction {
                splashOverlay.visibility = View.GONE
                mountComposeLayer()
            }
            .start()
    }

    private fun mountComposeLayer() {
        if (composeMounted || isFinishing || isDestroyed) return
        composeMounted = true
        val composeView = composeAppView ?: return

        configureAppCheck(this, intent)
        HirayaFirebaseMessagingService.ensureChannel(this)

        composeView.setContent {
            HirayaTheme {
                val vm: MainViewModel = viewModel()
                mainViewModelRef = vm
                LaunchedEffect(vm) {
                    val section = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
                    val target = intent?.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
                    vm.handleNotificationIntent(section, target)
                }
                HirayaAppRoot(
                    viewModel = vm,
                    introFinished = introFinishedState
                )
            }
        }
    }

    private fun beginVideoExit() {
        if (videoExiting || isFinishing || isDestroyed) return
        videoExiting = true
        pendingVideoRunnable?.let { mainHandler.removeCallbacks(it) }

        if (!composeMounted) {
            mountComposeLayer()
        }
        promoSkipButton?.isEnabled = false
        promoSkipButton?.animate()?.alpha(0f)?.setDuration(180L)?.start()

        val player = promoPlayer
        if (player != null) {
            audioFadeAnimator?.cancel()
            audioFadeAnimator = ValueAnimator.ofFloat(player.volume, 0f).apply {
                duration = 300L
                addUpdateListener { anim ->
                    promoPlayer?.volume = anim.animatedValue as Float
                }
                start()
            }
        }

        val container = promoVideoContainer
        if (container != null) {
            container.animate()
                .alpha(0f)
                .scaleX(0.985f)
                .scaleY(0.985f)
                .setDuration(480L)
                .setInterpolator(PathInterpolator(0.4f, 0f, 0.2f, 1f))
                .withEndAction {
                    container.visibility = View.GONE
                    splashOverlayContainer?.visibility = View.GONE
                    releasePromoPlayer()
                    introCompletedInProcess = true
                    introFinishedState = true
                }
                .start()
        } else {
            releasePromoPlayer()
            introCompletedInProcess = true
            introFinishedState = true
        }
    }

    private fun releasePromoPlayer() {
        audioFadeAnimator?.cancel()
        audioFadeAnimator = null
        promoPlayer?.let { p ->
            p.pause()
            p.release()
        }
        promoPlayer = null
    }

    override fun onPause() {
        super.onPause()
        promoPlayer?.pause()
    }

    override fun onResume() {
        super.onResume()
        volumeControlStream = AudioManager.STREAM_MUSIC
        if (videoStarted && !videoExiting) {
            promoPlayer?.play()
        }
        if (immersiveFullscreenLocked) {
            applyImmersiveSystemBars(window, window.decorView, true)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && immersiveFullscreenLocked) {
            applyImmersiveSystemBars(window, window.decorView, true)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val section = intent.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_SECTION)
        val target = intent.getStringExtra(HirayaFirebaseMessagingService.EXTRA_LINK_TARGET_ID)
        mainViewModelRef?.handleNotificationIntent(section, target)
    }

    override fun onDestroy() {
        pendingVideoRunnable?.let { mainHandler.removeCallbacks(it) }
        splashProgressAnimator?.cancel()
        releasePromoPlayer()
        super.onDestroy()
    }
}
