package com.example.core

import android.app.ActivityManager
import android.content.Context

enum class DeviceTier {
    LOW,
    MID,
    HIGH
}

object DevicePerformance {
    @Volatile
    private var cachedTier: DeviceTier? = null

    fun tier(context: Context): DeviceTier {
        cachedTier?.let { return it }
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val totalRamBytes = runCatching {
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            info.totalMem
        }.getOrDefault(0L)
        val cores = Runtime.getRuntime().availableProcessors()

        val computed = when {
            isLowRam || (totalRamBytes in 1L..3_600_000_000L) || cores <= 4 -> DeviceTier.LOW
            totalRamBytes in 3_600_000_001L..6_200_000_000L || cores <= 6 -> DeviceTier.MID
            else -> DeviceTier.HIGH
        }
        cachedTier = computed
        return computed
    }

    fun isLowEndDevice(context: Context): Boolean = tier(context) == DeviceTier.LOW
}
