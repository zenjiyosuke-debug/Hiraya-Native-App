package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.core.AppContainer
import com.example.core.CameraFrameSnapshotCache
import com.example.core.DevicePerformance
import com.example.core.ImageUtils
import com.example.core.StartupDiagnostics
import com.example.core.StartupStage
import java.util.concurrent.TimeUnit

class HirayaApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        StartupDiagnostics.beginSession(this)
        StartupDiagnostics.installUncaughtExceptionHandler(this)
        StartupDiagnostics.recordStageStarted(StartupStage.PROCESS_INIT, context = this)
        super.onCreate()
        StartupDiagnostics.recordStageCompleted(StartupStage.PROCESS_INIT, context = this)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        StartupDiagnostics.recordMemoryTrim(level = level, isLowMemory = false, context = this)
        runCatching { imageLoader.memoryCache?.trimMemory(level) }
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            ImageUtils.trimDecodedCache()
            CameraFrameSnapshotCache.clearRemote()
        }
        if (level >= TRIM_MEMORY_BACKGROUND) {
            ImageUtils.clearDecodedCache()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        StartupDiagnostics.recordMemoryTrim(level = 0, isLowMemory = true, context = this)
        runCatching { imageLoader.memoryCache?.clear() }
        ImageUtils.clearDecodedCache()
        CameraFrameSnapshotCache.clearRemote()
    }

    override fun newImageLoader(): ImageLoader {
        val deviceTier = DevicePerformance.tier(this)
        val lowEnd = deviceTier == com.example.core.DeviceTier.LOW
        val container = AppContainer.getOrCreate(this)
        val imageDispatcher = okhttp3.Dispatcher().apply {
            // Keep concurrency bounded while allowing YouTube thumbnail batches over HTTP/2
            // to load concurrently with visible viewport avatars; off-screen items cancel cleanly.
            maxRequests = if (lowEnd) 12 else 20
            maxRequestsPerHost = if (lowEnd) 5 else 8
        }
        val imageHttpClient = container
            .newSharedHttpClientBuilder()
            .dispatcher(imageDispatcher)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor { chain ->
                val netState = container.networkMonitor.currentState
                if (!netState.canLoadNewRemoteContent) {
                    throw java.io.IOException("Offline or reconnecting: new remote image request blocked")
                }
                val connectSec = com.example.core.AdaptiveImageLoadingPolicy
                    .connectTimeoutSeconds(netState).toInt()
                val readSec = com.example.core.AdaptiveImageLoadingPolicy
                    .readTimeoutSeconds(netState).toInt()
                val adaptiveChain = chain
                    .withConnectTimeout(connectSec, TimeUnit.SECONDS)
                    .withReadTimeout(readSec, TimeUnit.SECONDS)

                var attempt = 0
                var lastError: java.io.IOException? = null
                val maxAttempts = 1 + com.example.core.AdaptiveImageLoadingPolicy.MAX_RETRY_ATTEMPTS
                while (attempt < maxAttempts) {
                    try {
                        val response = adaptiveChain.proceed(adaptiveChain.request())
                        if (response.isSuccessful || response.code in 400..499 || attempt == maxAttempts - 1) {
                            return@addInterceptor response
                        }
                        response.close()
                    } catch (io: java.io.IOException) {
                        lastError = io
                        if (attempt >= maxAttempts - 1 || !container.networkMonitor.currentState.canLoadNewRemoteContent) {
                            throw io
                        }
                    }
                    attempt++
                    val backoffMs = if (container.networkMonitor.currentState.isWeakOrSlow) {
                        com.example.core.AdaptiveImageLoadingPolicy.WEAK_RETRY_BACKOFF_MS
                    } else {
                        200L
                    }
                    try {
                        Thread.sleep(backoffMs)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw lastError ?: java.io.IOException("Image request interrupted")
                    }
                }
                throw lastError ?: java.io.IOException("Image request failed")
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .allowRgb565(lowEnd)
            .allowHardware(true)
            .crossfade(false)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(DevicePerformance.recommendedCoilMemoryPercent(deviceTier))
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
