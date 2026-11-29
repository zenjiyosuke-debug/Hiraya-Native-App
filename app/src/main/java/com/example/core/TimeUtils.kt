package com.example.core

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.sqrt

object TimeUtils {
    private val manilaTz: TimeZone = TimeZone.getTimeZone("Asia/Manila")

    fun getManilaDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = manilaTz }
        return fmt.format(Date(nowMs))
    }

    fun getDailyMissionStartMs(nowMs: Long = System.currentTimeMillis()): Long {
        val offset = manilaTz.getOffset(nowMs).toLong()
        val manilaLocal = nowMs + offset
        val dayMs = 86_400_000L
        return (manilaLocal / dayMs) * dayMs - offset
    }

    fun getWeeklyMissionStartMs(nowMs: Long = System.currentTimeMillis()): Long {
        return nowMs - 7L * 86_400_000L
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        if (timestamp == null) return "Just now"
        return formatRelativeMillis(timestamp.toDate().time)
    }

    fun parseIsoMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val clean = iso.substringBefore(".").removeSuffix("Z")
            fmt.parse(clean)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun formatRelativeIso(iso: String): String {
        val parsedMs = parseIsoMillis(iso)
        if (parsedMs <= 0L) return iso.take(10)
        return formatRelativeMillis(parsedMs)
    }

    fun formatRelativeMillis(millis: Long): String {
        val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
        val sec = diff / 1000L
        val min = sec / 60L
        val hr = min / 60L
        val day = hr / 24L
        return when {
            sec < 60 -> "Just now"
            min < 60 -> "${min}m ago"
            hr < 24 -> "${hr}h ago"
            day < 7 -> "${day}d ago"
            else -> SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
        }
    }

    fun formatDuration(seconds: Long): String {
        val s = seconds.coerceAtLeast(0L)
        val h = s / 3600
        val m = (s % 3600) / 60
        val rem = s % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, rem)
        } else {
            String.format(Locale.US, "%02d:%02d", m, rem)
        }
    }

    fun computeLevelFromXp(xp: Int): Int {
        if (xp <= 0) return 1
        return (1 + floor(sqrt(xp / 100.0)).toInt()).coerceIn(1, 999)
    }

    fun nowIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }
}
