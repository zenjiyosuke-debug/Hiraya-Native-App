package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.AppContainer
import com.example.core.DevicePerformance
import java.util.concurrent.TimeUnit

class HirayaApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
    }

    override fun newImageLoader(): ImageLoader {
        val lowEnd = DevicePerformance.isLowEndDevice(this)
        val imageHttpClient = AppContainer.getOrCreate(this)
            .newSharedHttpClientBuilder()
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
