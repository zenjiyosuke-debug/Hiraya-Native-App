package com.example

import android.os.PowerManager
import com.example.core.DevicePerformance
import com.example.core.DeviceTier
import com.example.core.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage2CoreOptimizationTest {

    @Test
    fun classifyHardwareTier_treats4GbOctaCoreBudgetDeviceAsLow() {
        val tier = DevicePerformance.classifyHardwareTier(
            isLowRamDevice = false,
            totalRamBytes = 3_950_000_000L,
            memoryClassMb = 256,
            cpuCores = 8,
            is64BitAbi = true
        )
        assertEquals(DeviceTier.LOW, tier)
    }

    @Test
    fun classifyHardwareTier_treats6GbOctaCoreDeviceAsMid() {
        val tier = DevicePerformance.classifyHardwareTier(
            isLowRamDevice = false,
            totalRamBytes = 5_800_000_000L,
            memoryClassMb = 256,
            cpuCores = 8,
            is64BitAbi = true
        )
        assertEquals(DeviceTier.MID, tier)
    }

    @Test
    fun classifyHardwareTier_treats8GbOctaCore64BitDeviceAsHigh() {
        val tier = DevicePerformance.classifyHardwareTier(
            isLowRamDevice = false,
            totalRamBytes = 8_000_000_000L,
            memoryClassMb = 512,
            cpuCores = 8,
            is64BitAbi = true
        )
        assertEquals(DeviceTier.HIGH, tier)
    }

    @Test
    fun classifyHardwareTier_respectsLowRamFlagAndSmallHeap() {
        assertEquals(
            DeviceTier.LOW,
            DevicePerformance.classifyHardwareTier(
                isLowRamDevice = true,
                totalRamBytes = 8_000_000_000L,
                memoryClassMb = 512,
                cpuCores = 8,
                is64BitAbi = true
            )
        )
        assertEquals(
            DeviceTier.LOW,
            DevicePerformance.classifyHardwareTier(
                isLowRamDevice = false,
                totalRamBytes = 6_000_000_000L,
                memoryClassMb = 128,
                cpuCores = 8,
                is64BitAbi = true
            )
        )
        assertEquals(
            DeviceTier.MID,
            DevicePerformance.classifyHardwareTier(
                isLowRamDevice = false,
                totalRamBytes = 8_000_000_000L,
                memoryClassMb = 512,
                cpuCores = 8,
                is64BitAbi = false
            )
        )
    }

    @Test
    fun applyThermalAdjustment_stepsDownOnThermalPressure() {
        assertEquals(
            DeviceTier.HIGH,
            DevicePerformance.applyThermalAdjustment(DeviceTier.HIGH, PowerManager.THERMAL_STATUS_NONE)
        )
        assertEquals(
            DeviceTier.MID,
            DevicePerformance.applyThermalAdjustment(DeviceTier.HIGH, PowerManager.THERMAL_STATUS_MODERATE)
        )
        assertEquals(
            DeviceTier.LOW,
            DevicePerformance.applyThermalAdjustment(DeviceTier.MID, PowerManager.THERMAL_STATUS_SEVERE)
        )
        assertEquals(
            DeviceTier.LOW,
            DevicePerformance.applyThermalAdjustment(DeviceTier.HIGH, PowerManager.THERMAL_STATUS_CRITICAL)
        )
    }

    @Test
    fun timeUtils_threadLocalFormattersProduceConsistentUtcAndManilaOutputs() {
        // 2025-06-15T12:00:00.000Z
        val fixedMs = 1_749_988_800_000L
        val iso = TimeUtils.formatIsoMillisUtc(fixedMs)
        assertEquals("2025-06-15T12:00:00.000Z", iso)
        assertEquals(fixedMs, TimeUtils.parseIsoMillis(iso))
        assertEquals("2025-06-15", TimeUtils.getManilaDateKey(fixedMs))

        val hourly = TimeUtils.computeUtcRankingWindow("hourly", fixedMs)
        assertEquals("2025-06-15-12", hourly.periodKey)
        assertTrue(hourly.startsAtMs <= fixedMs && fixedMs < hourly.endsAtMs)

        val daily = TimeUtils.computeUtcRankingWindow("daily", fixedMs)
        assertEquals("2025-06-15", daily.periodKey)
        assertTrue(daily.startsAtMs <= fixedMs && fixedMs < daily.endsAtMs)

        val monthly = TimeUtils.computeUtcRankingWindow("monthly", fixedMs)
        assertEquals("2025-06", monthly.periodKey)
        assertTrue(monthly.startsAtMs <= fixedMs && fixedMs < monthly.endsAtMs)

        val weekly = TimeUtils.computeUtcRankingWindow("weekly", fixedMs)
        assertEquals("2025-W24", weekly.periodKey)
        assertTrue(weekly.startsAtMs <= fixedMs && fixedMs < weekly.endsAtMs)
    }
}
