package com.example

import android.app.Application
import android.os.Process
import androidx.core.content.res.ResourcesCompat
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.ImageRequest
import com.example.core.AppContainer
import com.example.core.DevicePerformance
import com.example.service.HirayaFirebaseMessagingService
import com.google.firebase.FirebaseApp
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class HirayaApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        startBackgroundWarmUp()
    }

    private fun startBackgroundWarmUp() {
        val app = this
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
            runCatching {
                if (FirebaseApp.getApps(app).isEmpty()) {
                    FirebaseApp.initializeApp(app)
                }
            }
            runCatching { HirayaFirebaseMessagingService.ensureChannel(app) }
            // Warm up font Typefaces off the main thread before Compose Typography initializes
            listOf(
                R.font.plus_jakarta_sans,
                R.font.playfair_display,
                R.font.cinzel,
                R.font.jetbrains_mono,
                R.font.caveat
            ).forEach { fontRes ->
                runCatching { ResourcesCompat.getFont(app, fontRes) }
            }
            // Pre-decode discovery backdrop into Coil MemoryCache off the main thread
            runCatching {
                Coil.imageLoader(app).enqueue(
                    ImageRequest.Builder(app)
                        .data(R.drawable.img_discover_bg)
                        .memoryCacheKey("discover_bg_1080")
                        .size(1080)
                        .allowHardware(true)
                        .build()
                )
            }
            // Pre-initialize FirebaseAuth, Firestore persistence, OkHttp, and core repositories off-main-thread
            runCatching { AppContainer.getOrCreate(app) }
            // Pre-load key Compose & screen classes so ART verification does not stall Frame 1
            val loader = app.classLoader
            listOf(
                "com.example.ComposeAppHost",
                "com.example.ui.MainViewModel",
                "com.example.ui.AppNavigationKt",
                "com.example.ui.screens.AuthScreensKt",
                "com.example.ui.screens.DiscoveryHomeScreenKt",
                "com.example.ui.theme.ThemeKt",
                "com.example.ui.theme.TypeKt"
            ).forEach { name ->
                runCatching { Class.forName(name, false, loader) }
            }
            executor.shutdown()
        }
    }

    override fun newImageLoader(): ImageLoader {
        val lowEnd = DevicePerformance.isLowEndDevice(this)
        val imageHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(6, 3, TimeUnit.MINUTES))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .allowRgb565(lowEnd)
            .allowHardware(true)
            .crossfade(false)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowEnd) 0.14 else 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("hiraya_image_cache"))
                    .maxSizeBytes(if (lowEnd) 28L * 1024 * 1024 else 64L * 1024 * 1024)
                    .build()
            }
            .build()
    }
}
