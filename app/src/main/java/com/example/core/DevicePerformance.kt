package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock

enum class DeviceTier {
    LOW,
    MID,
    HIGH
}

object DevicePerformance {
    private const val THERMAL_CACHE_TTL_MS = 5_000L

    @Volatile
    private var cachedHardwareTier: DeviceTier? = null

    @Volatile
    private var lastThermalSampleMs: Long = 0L

    @Volatile
    private var cachedThermalTier: DeviceTier? = null

    internal fun classifyHardwareTier(
        isLowRamDevice: Boolean,
        totalRamBytes: Long,
        memoryClassMb: Int,
        cpuCores: Int,
        is64BitAbi: Boolean
    ): DeviceTier = when {
        isLowRamDevice ||
            (totalRamBytes in 1L..4_400_000_000L) ||
            (memoryClassMb in 1..192) ||
            cpuCores <= 4 -> DeviceTier.LOW
        (totalRamBytes in 4_400_000_001L..6_600_000_000L) ||
            (memoryClassMb in 193..256) ||
            cpuCores <= 6 ||
            !is64BitAbi -> DeviceTier.MID
        else -> DeviceTier.HIGH
    }

    internal fun applyThermalAdjustment(
        baseTier: DeviceTier,
        thermalStatus: Int
    ): DeviceTier = when {
        thermalStatus >= PowerManager.THERMAL_STATUS_CRITICAL -> DeviceTier.LOW
        thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> when (baseTier) {
            DeviceTier.HIGH -> DeviceTier.MID
            DeviceTier.MID, DeviceTier.LOW -> DeviceTier.LOW
        }
        else -> baseTier
    }

    fun hardwareTier(context: Context): DeviceTier {
        cachedHardwareTier?.let { return it }
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val memoryClassMb = am?.memoryClass ?: 0
        val totalRamBytes = runCatching {
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            info.totalMem
        }.getOrDefault(0L)
        val cores = Runtime.getRuntime().availableProcessors()
        val is64BitAbi = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()

        val computed = classifyHardwareTier(
            isLowRamDevice = isLowRam,
            totalRamBytes = totalRamBytes,
            memoryClassMb = memoryClassMb,
            cpuCores = cores,
            is64BitAbi = is64BitAbi
        )
        cachedHardwareTier = computed
        return computed
    }

    fun tier(context: Context): DeviceTier {
        val baseTier = hardwareTier(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || baseTier == DeviceTier.LOW) {
            return baseTier
        }
        val now = SystemClock.elapsedRealtime()
        val existing = cachedThermalTier
        if (existing != null && (now - lastThermalSampleMs) < THERMAL_CACHE_TTL_MS) {
            return existing
        }
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return baseTier
        val status = runCatching { pm.currentThermalStatus }
            .getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        val adjusted = applyThermalAdjustment(baseTier, status)
        cachedThermalTier = adjusted
        lastThermalSampleMs = now
        return adjusted
    }

    fun isLowEndDevice(context: Context): Boolean = tier(context) == DeviceTier.LOW
}
