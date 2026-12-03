package com.example

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    companion object {
        private const val TAG = "HirayaLaunch"
        private const val COMPOSE_HOST_CLASS = "com.example.ComposeAppHost"
        private const val TARGET_COLD_SPLASH_TOTAL_MS = 3_100L
        private const val WARM_SPLASH_DURATION_MS = 2_800L

        @Volatile
        private var introCompletedInProcess = false
    }

    @Volatile
    private var immersiveFullscreenLocked: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var surfaceReady: Boolean = false
    private var videoWidth: Int = 0
    private var videoHeight: Int = 0
    private var currentVolume: Float = 1f

    private var splashProgressAnimator: ObjectAnimator? = null
    private var audioFadeAnimator: ValueAnimator? = null
    private var composeMounted = false
    private var videoPrepared = false
    private var videoStarted = false
    private var firstVideoFrameRendered = false
    private var splashRevealStarted = false
    private var videoExiting = false

    private var composeHostContainer: ViewGroup? = null
    private var promoVideoContainer: ViewGroup? = null
    private var promoSurfaceView: SurfaceView? = null
    private var promoSkipButton: View? = null
    private var splashOverlayContainer: View? = null
    private var pendingVideoRunnable: Runnable? = null
    private var firstFrameFallbackRunnable: Runnable? = null
    private var preloadClassesRunnable: Runnable? = null
    private var preMountComposeRunnable: Runnable? = null

    fun setImmersiveFullscreenLocked(locked: Boolean) {
        immersiveFullscreenLocked = locked
        applySystemBars(window, window.decorView, locked)
    }

    private fun applySystemBars(win: Window, view: View, enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(win, view)
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                win.attributes = win.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                win.attributes = win.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val activityCreateElapsedMs = SystemClock.elapsedRealtime()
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

        // Pure Android framework views only -> zero Compose / Media3 / Firebase classloading before Frame 1
        setContentView(R.layout.activity_main_intro)

        val rootContainer = findViewById<View>(R.id.root_intro_container)
        val composeContainer = findViewById<ViewGroup>(R.id.compose_host_container)
        val videoContainer = findViewById<ViewGroup>(R.id.promo_video_container)
        val surfaceView = findViewById<SurfaceView>(R.id.promo_surface_view)
        val skipButton = findViewById<View>(R.id.promo_skip_button)
        val splashOverlay = findViewById<View>(R.id.splash_overlay_container)
        val progressTrack = findViewById<FrameLayout>(R.id.splash_progress_track)
        val progressFill = findViewById<View>(R.id.splash_progress_fill)

        composeHostContainer = composeContainer
        promoVideoContainer = videoContainer
        promoSurfaceView = surfaceView
        promoSkipButton = skipButton
        splashOverlayContainer = splashOverlay

        if (savedInstanceState != null && introCompletedInProcess) {
            videoExiting = true
            splashOverlay.visibility = View.GONE
            videoContainer.visibility = View.GONE
            composeContainer.alpha = 1f
            composeContainer.visibility = View.VISIBLE
            mountComposeHost(introFinished = true)
            return
        }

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

        videoContainer.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
                updateSurfaceCenterCropLayout()
            }
        }

        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                surfaceReady = true
                runCatching { mediaPlayer?.setDisplay(holder) }
                updateSurfaceCenterCropLayout()
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                updateSurfaceCenterCropLayout()
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                surfaceReady = false
                runCatching { mediaPlayer?.setDisplay(null) }
            }
        })

        // Measure elapsed time from true process cold-start so slow cold boots do not wait another 3.5s
        val rawProcessElapsed = (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()).coerceAtLeast(0L)
        val isColdStart = rawProcessElapsed in 0L..12_000L
        val targetWaitAfterCreateMs = if (isColdStart) {
            (TARGET_COLD_SPLASH_TOTAL_MS - rawProcessElapsed).coerceIn(550L, 2_900L)
        } else {
            WARM_SPLASH_DURATION_MS
        }
        val initialScale = if (isColdStart) {
            (rawProcessElapsed.toFloat() / TARGET_COLD_SPLASH_TOTAL_MS.toFloat()).coerceIn(0.08f, 0.72f)
        } else {
            0.08f
        }

        progressTrack.post {
            progressFill.pivotX = 0f
            progressFill.scaleX = initialScale
            splashProgressAnimator = ObjectAnimator.ofFloat(progressFill, View.SCALE_X, initialScale, 1f).apply {
                duration = (targetWaitAfterCreateMs - 60L).coerceAtLeast(450L)
                interpolator = LinearInterpolator()
                start()
            }
        }

        skipButton.setOnClickListener {
            beginVideoExit()
        }

        // Prepare native hardware-overlay video right after Frame 1 paints
        splashOverlay.post {
            if (isFinishing || isDestroyed) return@post

            preparePromoMediaPlayer()

            val checkAndPlayRunnable = object : Runnable {
                override fun run() {
                    if (isFinishing || isDestroyed || videoStarted || videoExiting) return
                    val waitSinceCreate = SystemClock.elapsedRealtime() - activityCreateElapsedMs
                    if ((videoPrepared && surfaceReady) || waitSinceCreate >= targetWaitAfterCreateMs + 600L) {
                        transitionSplashToVideo()
                    } else {
                        mainHandler.postDelayed(this, 32L)
                    }
                }
            }
            pendingVideoRunnable = checkAndPlayRunnable

            val postCreateElapsed = (SystemClock.elapsedRealtime() - activityCreateElapsedMs).coerceAtLeast(0L)
            val delayMs = (targetWaitAfterCreateMs - postCreateElapsed).coerceIn(450L, targetWaitAfterCreateMs)
            mainHandler.postDelayed(checkAndPlayRunnable, delayMs)
        }
    }

    private fun preparePromoMediaPlayer() {
        try {
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setScreenOnWhilePlaying(true)
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            resources.openRawResourceFd(R.raw.promo_intro).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            promoSurfaceView?.holder?.let { holder ->
                if (surfaceReady && holder.surface?.isValid == true) {
                    runCatching { mp.setDisplay(holder) }
                }
            }
            mp.isLooping = false
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoWidth = w
                    videoHeight = h
                    updateSurfaceCenterCropLayout()
                }
            }
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && !firstVideoFrameRendered) {
                    firstVideoFrameRendered = true
                    if (videoStarted && !splashRevealStarted && !videoExiting) {
                        revealVideoFromSplash()
                    }
                }
                false
            }
            mp.setOnPreparedListener { preparedPlayer ->
                videoPrepared = true
                if (preparedPlayer.videoWidth > 0 && preparedPlayer.videoHeight > 0) {
                    videoWidth = preparedPlayer.videoWidth
                    videoHeight = preparedPlayer.videoHeight
                    updateSurfaceCenterCropLayout()
                }
                if (videoStarted && !videoExiting) {
                    startMediaPlayback(preparedPlayer)
                }
            }
            mp.setOnCompletionListener {
                beginVideoExit()
            }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "Promo MediaPlayer error what=$what extra=$extra")
                beginVideoExit()
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "Failed preparing promo MediaPlayer", e)
            beginVideoExit()
        }
    }

    private fun updateSurfaceCenterCropLayout() {
        val container = promoVideoContainer ?: return
        val sv = promoSurfaceView ?: return
        val vw = container.width
        val vh = container.height
        if (vw <= 0 || vh <= 0 || videoWidth <= 0 || videoHeight <= 0) return

        val viewRatio = vw.toFloat() / vh.toFloat()
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val targetW: Int
        val targetH: Int
        if (videoRatio > viewRatio) {
            targetH = vh
            targetW = (vh * videoRatio).roundToInt()
        } else {
            targetW = vw
            targetH = (vw / videoRatio).roundToInt()
        }

        val lp = (sv.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(targetW, targetH, Gravity.CENTER)
        if (lp.width != targetW || lp.height != targetH || lp.gravity != Gravity.CENTER) {
            lp.width = targetW
            lp.height = targetH
            lp.gravity = Gravity.CENTER
            sv.layoutParams = lp
        }
    }

    private fun startMediaPlayback(mp: MediaPlayer) {
        if (!videoPrepared || videoExiting) return
        runCatching {
            currentVolume = 1f
            mp.setVolume(1f, 1f)
            if (!mp.isPlaying) {
                mp.start()
            }
        }.onFailure {
            Log.w(TAG, "Failed starting promo video", it)
            beginVideoExit()
        }
    }

    private fun preloadHeavyClassesInBackground() {
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
            val loader = classLoader
            listOf(
                COMPOSE_HOST_CLASS,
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
            executor.shutdown()
        }
    }

    private fun transitionSplashToVideo() {
        if (videoStarted || videoExiting || isFinishing || isDestroyed) return
        videoStarted = true

        val mp = mediaPlayer
        if (mp != null && videoPrepared) {
            startMediaPlayback(mp)
        } else {
            beginVideoExit()
            return
        }

        if (firstVideoFrameRendered) {
            revealVideoFromSplash()
        } else {
            val fallback = Runnable {
                if (!splashRevealStarted && !videoExiting && !isFinishing && !isDestroyed) {
                    revealVideoFromSplash()
                }
            }
            firstFrameFallbackRunnable = fallback
            mainHandler.postDelayed(fallback, 110L)
        }
    }

    private fun revealVideoFromSplash() {
        if (splashRevealStarted || videoExiting || isFinishing || isDestroyed) return
        splashRevealStarted = true
        firstFrameFallbackRunnable?.let { mainHandler.removeCallbacks(it) }

        promoSkipButton?.let { skip ->
            skip.alpha = 0f
            skip.visibility = View.VISIBLE
            skip.animate()
                .alpha(1f)
                .setDuration(260L)
                .setStartDelay(120L)
                .start()
        }

        val splashOverlay = splashOverlayContainer
        if (splashOverlay != null) {
            splashOverlay.animate()
                .alpha(0f)
                .scaleX(1.02f)
                .scaleY(1.02f)
                .setDuration(380L)
                .setInterpolator(PathInterpolator(0.22f, 1f, 0.36f, 1f))
                .withEndAction {
                    splashOverlay.visibility = View.GONE
                }
                .start()
        }

        // Warm up classes gently well after splash dissolve so Frame 1-30 of video never stall
        val preloadTask = Runnable {
            if (!videoExiting && !isFinishing && !isDestroyed) {
                preloadHeavyClassesInBackground()
            }
        }
        preloadClassesRunnable = preloadTask
        mainHandler.postDelayed(preloadTask, 1_600L)

        // Pre-mount Compose silently offscreen ~3s before video ends so video-to-app crossfade is instant
        val preMountTask = Runnable {
            if (!videoExiting && !isFinishing && !isDestroyed && !composeMounted) {
                composeHostContainer?.apply {
                    alpha = 0f
                    visibility = View.INVISIBLE
                }
                mountComposeHost(introFinished = false)
            }
        }
        preMountComposeRunnable = preMountTask
        mainHandler.postDelayed(preMountTask, 6_600L)
    }

    private fun mountComposeHost(introFinished: Boolean) {
        if (composeMounted || isFinishing || isDestroyed) return
        val container = composeHostContainer ?: return
        composeMounted = true
        runCatching {
            val hostClass = Class.forName(COMPOSE_HOST_CLASS)
            val method = hostClass.getMethod(
                "mount",
                ComponentActivity::class.java,
                ViewGroup::class.java,
                Intent::class.java,
                Boolean::class.javaPrimitiveType
            )
            method.invoke(null, this, container, intent, introFinished)
        }.onFailure { err ->
            Log.e(TAG, "Failed mounting ComposeAppHost", err)
        }
    }

    private fun notifyComposeIntroFinished() {
        runCatching {
            val hostClass = Class.forName(COMPOSE_HOST_CLASS)
            val method = hostClass.getMethod("setIntroFinished", Boolean::class.javaPrimitiveType)
            method.invoke(null, true)
        }.onFailure { err ->
            Log.w(TAG, "Failed updating ComposeAppHost intro state", err)
        }
    }

    private fun beginVideoExit() {
        if (videoExiting || isFinishing || isDestroyed) return
        videoExiting = true
        pendingVideoRunnable?.let { mainHandler.removeCallbacks(it) }
        firstFrameFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        preloadClassesRunnable?.let { mainHandler.removeCallbacks(it) }
        preMountComposeRunnable?.let { mainHandler.removeCallbacks(it) }

        promoSkipButton?.isEnabled = false
        promoSkipButton?.animate()?.alpha(0f)?.setDuration(150L)?.start()

        val mp = mediaPlayer
        if (mp != null && videoPrepared) {
            audioFadeAnimator?.cancel()
            audioFadeAnimator = ValueAnimator.ofFloat(currentVolume, 0f).apply {
                duration = 280L
                addUpdateListener { anim ->
                    val vol = anim.animatedValue as Float
                    currentVolume = vol
                    runCatching { mediaPlayer?.setVolume(vol, vol) }
                }
                start()
            }
        }

        val composeContainer = composeHostContainer
        if (composeContainer != null) {
            if (!composeMounted) {
                composeContainer.alpha = 0f
                composeContainer.visibility = View.VISIBLE
                mountComposeHost(introFinished = false)
            } else {
                composeContainer.alpha = 0f
                composeContainer.visibility = View.VISIBLE
            }
            composeContainer.post {
                if (isFinishing || isDestroyed) return@post
                composeContainer.animate()
                    .alpha(1f)
                    .setDuration(380L)
                    .setInterpolator(PathInterpolator(0.22f, 1f, 0.36f, 1f))
                    .withEndAction {
                        promoVideoContainer?.visibility = View.GONE
                        splashOverlayContainer?.visibility = View.GONE
                        releasePromoMediaPlayer()
                        introCompletedInProcess = true
                        notifyComposeIntroFinished()
                    }
                    .start()
            }
        } else {
            promoVideoContainer?.visibility = View.GONE
            splashOverlayContainer?.visibility = View.GONE
            releasePromoMediaPlayer()
            introCompletedInProcess = true
            notifyComposeIntroFinished()
        }
    }

    private fun releasePromoMediaPlayer() {
        audioFadeAnimator?.cancel()
        audioFadeAnimator = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.setDisplay(null) }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        videoPrepared = false
    }

    override fun onPause() {
        super.onPause()
        mediaPlayer?.let { mp ->
            if (videoPrepared && !videoExiting) {
                runCatching {
                    if (mp.isPlaying) mp.pause()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        volumeControlStream = AudioManager.STREAM_MUSIC
        if (videoStarted && !videoExiting && videoPrepared) {
            mediaPlayer?.let { mp ->
                runCatching {
                    if (!mp.isPlaying) mp.start()
                }
            }
        }
        if (immersiveFullscreenLocked) {
            applySystemBars(window, window.decorView, true)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && immersiveFullscreenLocked) {
            applySystemBars(window, window.decorView, true)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (composeMounted) {
            runCatching {
                val hostClass = Class.forName(COMPOSE_HOST_CLASS)
                val method = hostClass.getMethod("onNewIntent", Intent::class.java)
                method.invoke(null, intent)
            }
        }
    }

    override fun onDestroy() {
        pendingVideoRunnable?.let { mainHandler.removeCallbacks(it) }
        firstFrameFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        preloadClassesRunnable?.let { mainHandler.removeCallbacks(it) }
        preMountComposeRunnable?.let { mainHandler.removeCallbacks(it) }
        splashProgressAnimator?.cancel()
        releasePromoMediaPlayer()
        super.onDestroy()
    }
}
