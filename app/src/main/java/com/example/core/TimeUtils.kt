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
    private val utcTz: TimeZone = TimeZone.getTimeZone("UTC")

    private val manilaDateFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = manilaTz }
    }

    private val shortMonthDayFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d", Locale.US)
    }

    private val utcIsoParser: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = utcTz }
    }

    private val utcIsoMillisFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = utcTz }
    }

    private val utcHourKeyFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd-HH", Locale.US).apply { timeZone = utcTz }
    }

    private val utcPrettyHourFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d, yyyy · HH:00", Locale.US).apply { timeZone = utcTz }
    }

    private val utcDayFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utcTz }
    }

    private val utcPrettyDayFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d, yyyy", Locale.US).apply { timeZone = utcTz }
    }

    private val utcMonthKeyFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = utcTz }
    }

    private val utcPrettyMonthFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = utcTz }
    }

    private val utcShortMonthDayFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d", Locale.US).apply { timeZone = utcTz }
    }

    private val dayMonthYearFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy", Locale.US)
    }

    fun getManilaDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = manilaDateFmt.get()
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = manilaTz }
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
            val clean = iso.substringBefore(".").removeSuffix("Z")
            utcIsoParser.get()?.parse(clean)?.time ?: 0L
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
            else -> (shortMonthDayFmt.get() ?: SimpleDateFormat("MMM d", Locale.US)).format(Date(millis))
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

    fun formatIsoMillisUtc(millis: Long): String {
        val fmt = utcIsoMillisFmt.get()
            ?: SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = utcTz }
        return fmt.format(Date(millis))
    }

    fun formatDayMonthYear(millis: Long): String {
        val defaultTz = TimeZone.getDefault()
        val fmt = (dayMonthYearFmt.get() ?: SimpleDateFormat("dd/MM/yyyy", Locale.US)).apply {
            if (timeZone.id != defaultTz.id) timeZone = defaultTz
        }
        return fmt.format(Date(millis))
    }

    fun nowIso(): String = formatIsoMillisUtc(System.currentTimeMillis())

    data class UtcPeriodWindow(
        val periodValue: String,
        val periodKey: String,
        val dateRangeLabel: String,
        val startsAtMs: Long,
        val endsAtMs: Long
    )

    fun computeUtcRankingWindow(
        periodValue: String,
        nowMs: Long = System.currentTimeMillis()
    ): UtcPeriodWindow {
        val normalized = periodValue.trim().lowercase(Locale.US)
        val cal = java.util.Calendar.getInstance(utcTz, Locale.US).apply {
            timeInMillis = nowMs
            firstDayOfWeek = java.util.Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            if (normalized != "hourly") {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
            }
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val hourKeyFmt = utcHourKeyFmt.get()
            ?: SimpleDateFormat("yyyy-MM-dd-HH", Locale.US).apply { timeZone = utcTz }
        val prettyHourFmt = utcPrettyHourFmt.get()
            ?: SimpleDateFormat("MMM d, yyyy · HH:00", Locale.US).apply { timeZone = utcTz }
        val dayFmt = utcDayFmt.get()
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utcTz }
        val prettyDayFmt = utcPrettyDayFmt.get()
            ?: SimpleDateFormat("MMM d, yyyy", Locale.US).apply { timeZone = utcTz }
        val monthKeyFmt = utcMonthKeyFmt.get()
            ?: SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = utcTz }
        val prettyMonthFmt = utcPrettyMonthFmt.get()
            ?: SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = utcTz }

        return when (normalized) {
            "hourly" -> {
                val startMs = cal.timeInMillis
                val endCal = (cal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.HOUR_OF_DAY, 1)
                }
                val endMs = endCal.timeInMillis
                val key = hourKeyFmt.format(Date(startMs))
                val label = "${prettyHourFmt.format(Date(startMs))} UTC"
                UtcPeriodWindow("hourly", key, label, startMs, endMs)
            }
            "weekly" -> {
                while (cal.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.MONDAY) {
                    cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
                }
                val startMs = cal.timeInMillis
                val endCal = (cal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.DAY_OF_MONTH, 7)
                }
                val endMs = endCal.timeInMillis
                val weekYear = cal.weekYear
                val weekNum = cal.get(java.util.Calendar.WEEK_OF_YEAR)
                val key = String.format(Locale.US, "%04d-W%02d", weekYear, weekNum)
                val endDisplayCal = (endCal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.MILLISECOND, -1)
                }
                val shortFmt = utcShortMonthDayFmt.get()
                    ?: SimpleDateFormat("MMM d", Locale.US).apply { timeZone = utcTz }
                val label = "${shortFmt.format(Date(startMs))} – ${prettyDayFmt.format(Date(endDisplayCal.timeInMillis))} UTC"
                UtcPeriodWindow("weekly", key, label, startMs, endMs)
            }
            "monthly" -> {
                cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
                val startMs = cal.timeInMillis
                val endCal = (cal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.MONTH, 1)
                }
                val endMs = endCal.timeInMillis
                val key = monthKeyFmt.format(Date(startMs))
                val label = "${prettyMonthFmt.format(Date(startMs))} UTC"
                UtcPeriodWindow("monthly", key, label, startMs, endMs)
            }
            else -> {
                val startMs = cal.timeInMillis
                val endCal = (cal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.DAY_OF_MONTH, 1)
                }
                val endMs = endCal.timeInMillis
                val key = dayFmt.format(Date(startMs))
                val label = "${prettyDayFmt.format(Date(startMs))} UTC"
                UtcPeriodWindow("daily", key, label, startMs, endMs)
            }
        }
    }

    fun previousUtcRankingWindow(
        periodValue: String,
        nowMs: Long = System.currentTimeMillis()
    ): UtcPeriodWindow {
        val current = computeUtcRankingWindow(periodValue, nowMs)
        return computeUtcRankingWindow(periodValue, (current.startsAtMs - 1_000L).coerceAtLeast(0L))
    }

    fun formatUtcResetCountdown(remainingMs: Long): String {
        val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
        val days = totalSec / 86_400L
        val hours = (totalSec % 86_400L) / 3_600L
        val mins = (totalSec % 3_600L) / 60L
        val secs = totalSec % 60L
        return if (days > 0) {
            String.format(Locale.US, "%dd %02dh %02dm", days, hours, mins)
        } else {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        }
    }
}
