package com.example

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Surface
import android.view.TextureView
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

class MainActivity : ComponentActivity() {
    companion object {
        private const val TAG = "HirayaLaunch"
        private const val COMPOSE_HOST_CLASS = "com.example.ComposeAppHost"

        @Volatile
        private var introCompletedInProcess = false
    }

    @Volatile
    private var immersiveFullscreenLocked: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var videoWidth: Int = 0
    private var videoHeight: Int = 0
    private var currentVolume: Float = 1f

    private var splashProgressAnimator: ValueAnimator? = null
    private var audioFadeAnimator: ValueAnimator? = null
    private var composeMounted = false
    private var videoPrepared = false
    private var videoStarted = false
    private var videoExiting = false

    private var composeHostContainer: ViewGroup? = null
    private var promoVideoContainer: View? = null
    private var promoTextureView: TextureView? = null
    private var promoSkipButton: View? = null
    private var splashOverlayContainer: View? = null
    private var pendingVideoRunnable: Runnable? = null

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

        // Pure Android framework views only -> zero Compose / Media3 / Firebase classloading before Frame 1
        setContentView(R.layout.activity_main_intro)

        val rootContainer = findViewById<View>(R.id.root_intro_container)
        val composeContainer = findViewById<ViewGroup>(R.id.compose_host_container)
        val videoContainer = findViewById<View>(R.id.promo_video_container)
        val textureView = findViewById<TextureView>(R.id.promo_texture_view)
        val skipButton = findViewById<View>(R.id.promo_skip_button)
        val splashOverlay = findViewById<View>(R.id.splash_overlay_container)
        val progressTrack = findViewById<FrameLayout>(R.id.splash_progress_track)
        val progressFill = findViewById<View>(R.id.splash_progress_fill)

        composeHostContainer = composeContainer
        promoVideoContainer = videoContainer
        promoTextureView = textureView
        promoSkipButton = skipButton
        splashOverlayContainer = splashOverlay

        if (savedInstanceState != null && introCompletedInProcess) {
            videoExiting = true
            splashOverlay.visibility = View.GONE
            videoContainer.visibility = View.GONE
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

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                videoSurface?.release()
                val surface = Surface(surfaceTexture)
                videoSurface = surface
                mediaPlayer?.setSurface(surface)
                updateTextureCenterCropTransform()
            }

            override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                updateTextureCenterCropTransform()
            }

            override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                mediaPlayer?.setSurface(null)
                videoSurface?.release()
                videoSurface = null
                return true
            }

            override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
        }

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

        // Start native video preparation and background DEX warm-up right AFTER Frame 1 renders
        splashOverlay.post {
            if (isFinishing || isDestroyed) return@post

            preloadHeavyClassesInBackground()
            preparePromoMediaPlayer()

            val checkAndPlayRunnable = object : Runnable {
                override fun run() {
                    if (isFinishing || isDestroyed || videoStarted || videoExiting) return
                    val totalElapsed = SystemClock.elapsedRealtime() - launchStartElapsedMs
                    if ((videoPrepared && videoSurface != null) || totalElapsed >= 3_800L) {
                        transitionSplashToVideo()
                    } else {
                        mainHandler.postDelayed(this, 40L)
                    }
                }
            }
            pendingVideoRunnable = checkAndPlayRunnable

            val elapsed = (SystemClock.elapsedRealtime() - launchStartElapsedMs).coerceAtLeast(0L)
            val delayMs = (3_200L - elapsed).coerceIn(1_500L, 3_200L)
            mainHandler.postDelayed(checkAndPlayRunnable, delayMs)
        }
    }

    private fun preparePromoMediaPlayer() {
        try {
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            resources.openRawResourceFd(R.raw.promo_intro).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            promoTextureView?.let { tv ->
                if (tv.isAvailable && tv.surfaceTexture != null) {
                    videoSurface?.release()
                    val surface = Surface(tv.surfaceTexture)
                    videoSurface = surface
                    mp.setSurface(surface)
                }
            }
            mp.isLooping = false
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoWidth = w
                    videoHeight = h
                    updateTextureCenterCropTransform()
                }
            }
            mp.setOnPreparedListener { preparedPlayer ->
                videoPrepared = true
                if (preparedPlayer.videoWidth > 0 && preparedPlayer.videoHeight > 0) {
                    videoWidth = preparedPlayer.videoWidth
                    videoHeight = preparedPlayer.videoHeight
                    updateTextureCenterCropTransform()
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

    private fun updateTextureCenterCropTransform() {
        val tv = promoTextureView ?: return
        val vw = tv.width
        val vh = tv.height
        if (vw <= 0 || vh <= 0 || videoWidth <= 0 || videoHeight <= 0) return

        val viewRatio = vw.toFloat() / vh.toFloat()
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, vw / 2f, vh / 2f)
        }
        tv.setTransform(matrix)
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
        }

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
                mountComposeHost(introFinished = false)
            }
            .start()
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

        if (!composeMounted) {
            mountComposeHost(introFinished = false)
        }

        promoSkipButton?.isEnabled = false
        promoSkipButton?.animate()?.alpha(0f)?.setDuration(180L)?.start()

        val mp = mediaPlayer
        if (mp != null && videoPrepared) {
            audioFadeAnimator?.cancel()
            audioFadeAnimator = ValueAnimator.ofFloat(currentVolume, 0f).apply {
                duration = 300L
                addUpdateListener { anim ->
                    val vol = anim.animatedValue as Float
                    currentVolume = vol
                    runCatching { mediaPlayer?.setVolume(vol, vol) }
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
                    releasePromoMediaPlayer()
                    introCompletedInProcess = true
                    notifyComposeIntroFinished()
                }
                .start()
        } else {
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
            runCatching { mp.setSurface(null) }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        videoSurface?.release()
        videoSurface = null
        videoPrepared = false
    }

    override fun onPause() {
        super.onPause()
        mediaPlayer?.let { mp ->
            if (videoPrepared) {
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
        splashProgressAnimator?.cancel()
        releasePromoMediaPlayer()
        super.onDestroy()
    }
}
