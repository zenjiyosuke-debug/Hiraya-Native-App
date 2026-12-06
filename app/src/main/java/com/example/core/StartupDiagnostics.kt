package com.example.core

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.os.Build
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

enum class StartupStage(val order: Int, val label: String) {
    NONE(0, "none"),
    PROCESS_INIT(10, "process_init"),
    ACTIVITY_CREATED(20, "activity_created"),
    SPLASH_SHOWN(30, "splash_shown"),
    MEDIA_PLAYER_PREPARING(40, "media_player_preparing"),
    MEDIA_PLAYER_PREPARED(50, "media_player_prepared"),
    INTRO_VIDEO_STARTED(60, "intro_video_started"),
    BACKGROUND_WARMUP(70, "background_warmup"),
    COMPOSE_PREMOUNT(80, "compose_premount"),
    COMPOSE_MOUNTED(90, "compose_mounted"),
    VIEWMODEL_INITIALIZED(100, "viewmodel_initialized"),
    AUTH_OBSERVER_ACTIVE(110, "auth_observer_active"),
    INTRO_VIDEO_EXITED(120, "intro_video_exited"),
    NAVIGATION_ROOT_RENDERED(130, "navigation_root_rendered"),
    AUTH_SCREEN_READY(140, "auth_screen_ready"),
    MAIN_SHELL_READY(150, "main_shell_ready");

    companion object {
        fun fromName(raw: String?): StartupStage {
            if (raw.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.name == raw || it.label == raw } ?: NONE
        }
    }
}

enum class CrashClassification(val badgeTitle: String) {
    CLEAN_OR_ACTIVE("Healthy / Clean Session"),
    JAVA_KOTLIN_CRASH("Java / Kotlin Exception"),
    NATIVE_CRASH("Native Crash (SIGSEGV / SIGABRT)"),
    NATIVE_SIGNAL_TERMINATION("Native Signal Termination"),
    SYSTEM_LOW_MEMORY_KILL("Low-Memory Kill (LMK)"),
    SUSPECTED_NATIVE_OR_LMK_CRASH("Suspected Native / LMK Crash"),
    ANR_EXIT("Application Not Responding (ANR)"),
    OTHER_ABNORMAL_EXIT("Abnormal Process Termination")
}

data class CrashDiagnosis(
    val classification: CrashClassification,
    val summary: String,
    val isLikelyNativeOrSystemKill: Boolean,
    val exitReasonName: String? = null,
    val signalDescription: String? = null
)

data class DiagnosticSnapshot(
    val currentSessionId: String,
    val currentSessionStartedUtc: String,
    val currentLastStartedStage: StartupStage,
    val currentLastCompletedStage: StartupStage,
    val currentMediaState: String,
    val currentNavigationFailure: String?,
    val previousSessionId: String?,
    val previousSessionStartedUtc: String?,
    val previousLastStartedStage: StartupStage,
    val previousLastCompletedStage: StartupStage,
    val previousDiagnosis: CrashDiagnosis,
    val previousJavaFatalClass: String?,
    val previousJavaFatalMessage: String?,
    val previousJavaFatalThread: String?,
    val previousJavaFatalUtc: String?,
    val previousJavaFatalStack: String?,
    val previousMediaError: String?,
    val previousNavigationFailure: String?,
    val previousExitTombstoneSnippet: String?,
    val recentTraceLines: List<String>,
    val currentBackendDiagnostic: String? = null,
    val previousBackendDiagnostic: String? = null
)

/**
 * Lightweight, Compose-free persistent startup diagnostics & crash attribution store.
 * Designed for Frame-1 safety: hot startup writes dispatch asynchronously on a single FIFO
 * IO thread, while fatal exceptions, foreground/background transitions, and cleanup flush
 * synchronously so sudden native or Java/Kotlin crashes preserve the exact last stage.
 */
object StartupDiagnostics {
    private const val TAG = "HirayaStartupDiag"
    private const val PREFS_NAME = "hiraya_startup_diagnostics"
    private const val DIAG_DIR_NAME = "hiraya_diagnostics"
    private const val TRACE_FILE_NAME = "startup_trace.log"
    private const val TRACE_PREV_FILE_NAME = "startup_trace.prev.log"
    private const val EXPORT_FILE_NAME = "hiraya_startup_diagnostics_report.txt"
    private const val MAX_TRACE_FILE_BYTES = 128 * 1024L
    private const val MAX_STACK_CHARS = 8192

    private const val KEY_CUR_SESSION_ID = "cur_session_id"
    private const val KEY_CUR_STARTED_UTC = "cur_started_utc"
    private const val KEY_CUR_STARTED_EPOCH_MS = "cur_started_epoch_ms"
    private const val KEY_CUR_LAST_STARTED_STAGE = "cur_last_started_stage"
    private const val KEY_CUR_LAST_STARTED_UTC = "cur_last_started_utc"
    private const val KEY_CUR_LAST_COMPLETED_STAGE = "cur_last_completed_stage"
    private const val KEY_CUR_LAST_COMPLETED_UTC = "cur_last_completed_utc"
    private const val KEY_CUR_FOREGROUND_ACTIVE = "cur_foreground_active"
    private const val KEY_CUR_CLEAN_EXIT = "cur_clean_exit"
    private const val KEY_CUR_JAVA_FATAL_CLASS = "cur_java_fatal_class"
    private const val KEY_CUR_JAVA_FATAL_MSG = "cur_java_fatal_msg"
    private const val KEY_CUR_JAVA_FATAL_THREAD = "cur_java_fatal_thread"
    private const val KEY_CUR_JAVA_FATAL_UTC = "cur_java_fatal_utc"
    private const val KEY_CUR_JAVA_FATAL_STACK = "cur_java_fatal_stack"
    private const val KEY_CUR_MEDIA_STATE = "cur_media_state"
    private const val KEY_CUR_MEDIA_ERROR = "cur_media_error"
    private const val KEY_CUR_NAV_FAILURE = "cur_nav_failure"
    private const val KEY_CUR_BACKEND_DIAG = "cur_backend_diag"
    private const val KEY_CUR_LAST_TRIM_LEVEL = "cur_last_trim_level"

    private const val KEY_PREV_SESSION_ID = "prev_session_id"
    private const val KEY_PREV_STARTED_UTC = "prev_started_utc"
    private const val KEY_PREV_LAST_STARTED_STAGE = "prev_last_started_stage"
    private const val KEY_PREV_LAST_COMPLETED_STAGE = "prev_last_completed_stage"
    private const val KEY_PREV_FOREGROUND_ACTIVE = "prev_foreground_active"
    private const val KEY_PREV_CLEAN_EXIT = "prev_clean_exit"
    private const val KEY_PREV_JAVA_FATAL_CLASS = "prev_java_fatal_class"
    private const val KEY_PREV_JAVA_FATAL_MSG = "prev_java_fatal_msg"
    private const val KEY_PREV_JAVA_FATAL_THREAD = "prev_java_fatal_thread"
    private const val KEY_PREV_JAVA_FATAL_UTC = "prev_java_fatal_utc"
    private const val KEY_PREV_JAVA_FATAL_STACK = "prev_java_fatal_stack"
    private const val KEY_PREV_MEDIA_ERROR = "prev_media_error"
    private const val KEY_PREV_NAV_FAILURE = "prev_nav_failure"
    private const val KEY_PREV_BACKEND_DIAG = "prev_backend_diag"
    private const val KEY_PREV_EXIT_REASON = "prev_exit_reason"
    private const val KEY_PREV_EXIT_STATUS = "prev_exit_status"
    private const val KEY_PREV_EXIT_DESCRIPTION = "prev_exit_description"
    private const val KEY_PREV_EXIT_TOMBSTONE = "prev_exit_tombstone"
    private const val KEY_PREV_EXIT_TIMESTAMP = "prev_exit_timestamp"
    private const val KEY_LAST_INSPECTED_EXIT_TS = "last_inspected_exit_ts"

    private val BEARER_REGEX = Regex("(?i)\\bBearer\\s+[A-Za-z0-9._~+/=-]+")
    private val JWT_REGEX = Regex("\\b[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{6,}\\b")
    private val PEM_KEY_REGEX = Regex("-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----[\\s\\S]*?(-----END [A-Z0-9 ]*PRIVATE KEY-----|$)")
    private val SECRET_KV_REGEX = Regex("(?i)(\"?(?:password|passwd|pwd|id_?token|access_?token|refresh_?token|auth_?token|token|secret|api_?key|private_?key|authorization|cookie|set-cookie|profilepicture)\"?\\s*[:=]\\s*)(\"[^\"]*\"|'[^']*'|[^\\s,;}\\]]+)")
    private val DATA_URL_REGEX = Regex("(?i)data:image/[a-z0-9.+-]+;base64,[A-Za-z0-9+/=]+")
    private val EMAIL_REGEX = Regex("[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private val ioLock = Any()
    private val writerExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "hiraya-diag-io").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY + 1
        }
    }
    private val uncaughtInstalled = AtomicBoolean(false)

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var sessionId: String = "uninitialized"

    @Volatile
    private var sessionStartUtc: String = ""

    @Volatile
    private var sessionStartElapsedMs: Long = SystemClock.elapsedRealtime()

    @Volatile
    private var currentStartedStage: StartupStage = StartupStage.NONE

    @Volatile
    private var currentCompletedStage: StartupStage = StartupStage.NONE

    @Volatile
    private var currentMediaState: String = "idle"

    @Volatile
    private var currentNavigationFailure: String? = null

    @Volatile
    private var currentBackendDiagnostic: String? = null

    @Volatile
    private var currentMediaError: String? = null

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun diagDir(context: Context): File {
        return File(context.applicationContext.filesDir, DIAG_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun traceFile(context: Context): File = File(diagDir(context), TRACE_FILE_NAME)

    private fun prevTraceFile(context: Context): File = File(diagDir(context), TRACE_PREV_FILE_NAME)

    fun exportReportFile(context: Context): File = File(diagDir(context), EXPORT_FILE_NAME)

    fun formatUtcIso(epochMs: Long): String = TimeUtils.formatIsoMillisUtc(epochMs)

    private fun processUptimeMs(): Long {
        val elapsed = SystemClock.elapsedRealtime()
        val start = runCatching { Process.getStartElapsedRealtime() }.getOrDefault(elapsed)
        return (elapsed - start).coerceAtLeast(0L)
    }

    private fun sessionDeltaMs(): Long {
        return (SystemClock.elapsedRealtime() - sessionStartElapsedMs).coerceAtLeast(0L)
    }

    private fun formatTraceLine(category: String, message: String, epochMs: Long = System.currentTimeMillis()): String {
        val utc = formatUtcIso(epochMs)
        val procMs = processUptimeMs()
        val sessMs = sessionDeltaMs()
        return "$utc [sess=$sessionId +${sessMs}ms proc=${procMs}ms] [$category] $message"
    }

    private fun appendTraceLineSync(context: Context, line: String) {
        synchronized(ioLock) {
            runCatching {
                val file = traceFile(context)
                if (file.exists() && file.length() > MAX_TRACE_FILE_BYTES) {
                    val backup = prevTraceFile(context)
                    if (backup.exists()) backup.delete()
                    file.renameTo(backup)
                }
                file.appendText("$line\n")
            }
        }
    }

    private fun enqueueTrace(context: Context, line: String) {
        val appCtx = context.applicationContext
        runCatching {
            writerExecutor.execute {
                appendTraceLineSync(appCtx, line)
            }
        }
    }

    fun beginSession(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val nowEpoch = System.currentTimeMillis()
        val nowUtc = formatUtcIso(nowEpoch)
        val newSessionId = UUID.randomUUID().toString().take(8)
        sessionId = newSessionId
        sessionStartUtc = nowUtc
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        currentStartedStage = StartupStage.NONE
        currentCompletedStage = StartupStage.NONE
        currentMediaState = "idle"
        currentNavigationFailure = null
        currentBackendDiagnostic = null
        currentMediaError = null

        val p = prefs(appCtx)
        val oldSessionId = p.getString(KEY_CUR_SESSION_ID, null)
        val editor = p.edit()

        if (!oldSessionId.isNullOrBlank()) {
            editor.putString(KEY_PREV_SESSION_ID, oldSessionId)
            editor.putString(KEY_PREV_STARTED_UTC, p.getString(KEY_CUR_STARTED_UTC, null))
            editor.putString(
                KEY_PREV_LAST_STARTED_STAGE,
                p.getString(KEY_CUR_LAST_STARTED_STAGE, StartupStage.NONE.name)
            )
            editor.putString(
                KEY_PREV_LAST_COMPLETED_STAGE,
                p.getString(KEY_CUR_LAST_COMPLETED_STAGE, StartupStage.NONE.name)
            )
            editor.putBoolean(KEY_PREV_FOREGROUND_ACTIVE, p.getBoolean(KEY_CUR_FOREGROUND_ACTIVE, false))
            editor.putBoolean(KEY_PREV_CLEAN_EXIT, p.getBoolean(KEY_CUR_CLEAN_EXIT, false))
            editor.putString(KEY_PREV_JAVA_FATAL_CLASS, p.getString(KEY_CUR_JAVA_FATAL_CLASS, null))
            editor.putString(KEY_PREV_JAVA_FATAL_MSG, p.getString(KEY_CUR_JAVA_FATAL_MSG, null))
            editor.putString(KEY_PREV_JAVA_FATAL_THREAD, p.getString(KEY_CUR_JAVA_FATAL_THREAD, null))
            editor.putString(KEY_PREV_JAVA_FATAL_UTC, p.getString(KEY_CUR_JAVA_FATAL_UTC, null))
            editor.putString(KEY_PREV_JAVA_FATAL_STACK, p.getString(KEY_CUR_JAVA_FATAL_STACK, null))
            editor.putString(KEY_PREV_MEDIA_ERROR, p.getString(KEY_CUR_MEDIA_ERROR, null))
            editor.putString(KEY_PREV_NAV_FAILURE, p.getString(KEY_CUR_NAV_FAILURE, null))
            editor.putString(KEY_PREV_BACKEND_DIAG, p.getString(KEY_CUR_BACKEND_DIAG, null))

            // Reset OS exit snapshots before checking API 30+ historical reasons
            editor.remove(KEY_PREV_EXIT_REASON)
            editor.remove(KEY_PREV_EXIT_STATUS)
            editor.remove(KEY_PREV_EXIT_DESCRIPTION)
            editor.remove(KEY_PREV_EXIT_TOMBSTONE)
            editor.remove(KEY_PREV_EXIT_TIMESTAMP)
        }

        editor
            .putString(KEY_CUR_SESSION_ID, newSessionId)
            .putString(KEY_CUR_STARTED_UTC, nowUtc)
            .putLong(KEY_CUR_STARTED_EPOCH_MS, nowEpoch)
            .putString(KEY_CUR_LAST_STARTED_STAGE, StartupStage.NONE.name)
            .putString(KEY_CUR_LAST_STARTED_UTC, nowUtc)
            .putString(KEY_CUR_LAST_COMPLETED_STAGE, StartupStage.NONE.name)
            .putString(KEY_CUR_LAST_COMPLETED_UTC, nowUtc)
            .putBoolean(KEY_CUR_FOREGROUND_ACTIVE, false)
            .putBoolean(KEY_CUR_CLEAN_EXIT, false)
            .remove(KEY_CUR_JAVA_FATAL_CLASS)
            .remove(KEY_CUR_JAVA_FATAL_MSG)
            .remove(KEY_CUR_JAVA_FATAL_THREAD)
            .remove(KEY_CUR_JAVA_FATAL_UTC)
            .remove(KEY_CUR_JAVA_FATAL_STACK)
            .putString(KEY_CUR_MEDIA_STATE, "idle")
            .remove(KEY_CUR_MEDIA_ERROR)
            .remove(KEY_CUR_NAV_FAILURE)
            .remove(KEY_CUR_BACKEND_DIAG)
            .remove(KEY_CUR_LAST_TRIM_LEVEL)
            .commit()

        val header = formatTraceLine(
            "SESSION_START",
            "version=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) debug=${BuildConfig.DEBUG} " +
                "sdk=${Build.VERSION.SDK_INT} abi=${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"} " +
                "device=${Build.MANUFACTURER}/${Build.MODEL}",
            nowEpoch
        )
        enqueueTrace(appCtx, header)
        enqueueTrace(appCtx, formatTraceLine("MEMORY", captureMemorySummary(appCtx), nowEpoch))

        // Capture API 30+ ApplicationExitInfo off the main thread
        runCatching {
            writerExecutor.execute {
                inspectHistoricalProcessExitReasons(appCtx)
            }
        }
    }

    fun installUncaughtExceptionHandler(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (!uncaughtInstalled.compareAndSet(false, true)) return
        val existing = Thread.getDefaultUncaughtExceptionHandler()
        previousHandler = existing
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            recordFatalExceptionSync(appCtx, thread, throwable)
            existing?.uncaughtException(thread, throwable)
        }
    }

    fun coroutineExceptionHandler(tag: String, context: Context? = null): CoroutineExceptionHandler {
        return CoroutineExceptionHandler { _, throwable ->
            if (throwable is CancellationException) return@CoroutineExceptionHandler
            val ctx = context?.applicationContext ?: appContextRef
            Log.e(TAG, "Uncaught coroutine exception in $tag", throwable)
            if (ctx != null) {
                recordNonFatalException(ctx, tag, throwable)
            }
        }
    }

    fun recordStageStarted(stage: StartupStage, detail: String? = null, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val nowUtc = formatUtcIso(nowEpoch)
        if (stage.order >= currentStartedStage.order) {
            currentStartedStage = stage
        }
        val msg = buildString {
            append(stage.label)
            if (!detail.isNullOrBlank()) append(" (").append(detail).append(")")
        }
        val line = formatTraceLine("STAGE_START", msg, nowEpoch)
        runCatching {
            writerExecutor.execute {
                synchronized(ioLock) {
                    val p = prefs(ctx)
                    val stored = StartupStage.fromName(p.getString(KEY_CUR_LAST_STARTED_STAGE, null))
                    if (stage.order >= stored.order) {
                        p.edit()
                            .putString(KEY_CUR_LAST_STARTED_STAGE, stage.name)
                            .putString(KEY_CUR_LAST_STARTED_UTC, nowUtc)
                            .commit()
                    }
                }
                appendTraceLineSync(ctx, line)
            }
        }
    }

    fun recordStageCompleted(stage: StartupStage, detail: String? = null, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val nowUtc = formatUtcIso(nowEpoch)
        if (stage.order >= currentCompletedStage.order) {
            currentCompletedStage = stage
        }
        if (stage.order >= currentStartedStage.order) {
            currentStartedStage = stage
        }
        val msg = buildString {
            append(stage.label)
            if (!detail.isNullOrBlank()) append(" (").append(detail).append(")")
        }
        val line = formatTraceLine("STAGE_OK", msg, nowEpoch)
        runCatching {
            writerExecutor.execute {
                synchronized(ioLock) {
                    val p = prefs(ctx)
                    val storedComp = StartupStage.fromName(p.getString(KEY_CUR_LAST_COMPLETED_STAGE, null))
                    val storedStart = StartupStage.fromName(p.getString(KEY_CUR_LAST_STARTED_STAGE, null))
                    val ed = p.edit()
                    if (stage.order >= storedStart.order) {
                        ed.putString(KEY_CUR_LAST_STARTED_STAGE, stage.name)
                            .putString(KEY_CUR_LAST_STARTED_UTC, nowUtc)
                    }
                    if (stage.order >= storedComp.order) {
                        ed.putString(KEY_CUR_LAST_COMPLETED_STAGE, stage.name)
                            .putString(KEY_CUR_LAST_COMPLETED_UTC, nowUtc)
                    }
                    ed.commit()
                }
                appendTraceLineSync(ctx, line)
            }
        }
    }

    fun markForegroundState(inForeground: Boolean, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        prefs(ctx).edit().putBoolean(KEY_CUR_FOREGROUND_ACTIVE, inForeground).apply()
        enqueueTrace(ctx, formatTraceLine("LIFECYCLE", if (inForeground) "foreground=true" else "foreground=false", nowEpoch))
    }

    fun markCleanExit(context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        prefs(ctx).edit()
            .putBoolean(KEY_CUR_CLEAN_EXIT, true)
            .putBoolean(KEY_CUR_FOREGROUND_ACTIVE, false)
            .commit()
        appendTraceLineSync(ctx, formatTraceLine("LIFECYCLE", "clean_exit=true", nowEpoch))
    }

    fun recordFatalExceptionSync(context: Context, thread: Thread, throwable: Throwable) {
        val appCtx = context.applicationContext
        val nowEpoch = System.currentTimeMillis()
        val nowUtc = formatUtcIso(nowEpoch)
        val stack = throwable.stackTraceToString().take(MAX_STACK_CHARS)
        val excClass = throwable.javaClass.name
        val excMsg = throwable.message ?: "(no message)"

        runCatching {
            prefs(appCtx).edit()
                .putString(KEY_CUR_LAST_STARTED_STAGE, currentStartedStage.name)
                .putString(KEY_CUR_LAST_COMPLETED_STAGE, currentCompletedStage.name)
                .putString(KEY_CUR_JAVA_FATAL_CLASS, excClass)
                .putString(KEY_CUR_JAVA_FATAL_MSG, excMsg.take(512))
                .putString(KEY_CUR_JAVA_FATAL_THREAD, thread.name)
                .putString(KEY_CUR_JAVA_FATAL_UTC, nowUtc)
                .putString(KEY_CUR_JAVA_FATAL_STACK, stack)
                .commit()
        }

        val entry = formatTraceLine(
            "FATAL_EXCEPTION",
            "thread=${thread.name} started=${currentStartedStage.label} completed=${currentCompletedStage.label} " +
                "error=$excClass: $excMsg\n$stack",
            nowEpoch
        )
        appendTraceLineSync(appCtx, entry)
        Log.e(TAG, "Captured fatal exception at stage=${currentStartedStage.label}: $excClass: $excMsg")
    }

    fun recordNonFatalException(tag: String, throwable: Throwable) {
        val ctx = appContextRef ?: return
        recordNonFatalException(ctx, tag, throwable)
    }

    fun recordNonFatalException(context: Context, tag: String, throwable: Throwable) {
        val appCtx = context.applicationContext
        val nowEpoch = System.currentTimeMillis()
        val summary = "${throwable.javaClass.simpleName}: ${throwable.message ?: ""}"
        val stack = throwable.stackTraceToString().take(2048)
        val line = formatTraceLine("NON_FATAL", "[$tag] $summary\n$stack", nowEpoch)
        enqueueTrace(appCtx, line)
    }

    fun recordMediaPlayerEvent(event: String, detail: String? = null, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val stateLabel = if (detail.isNullOrBlank()) event else "$event ($detail)"
        currentMediaState = stateLabel
        val line = formatTraceLine("MEDIA_PLAYER", stateLabel, nowEpoch)
        runCatching {
            writerExecutor.execute {
                prefs(ctx).edit().putString(KEY_CUR_MEDIA_STATE, stateLabel.take(256)).apply()
                appendTraceLineSync(ctx, line)
            }
        }
    }

    fun recordMediaPlayerInfo(what: Int, extra: Int, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val decoded = decodeMediaPlayerInfo(what, extra)
        val nowEpoch = System.currentTimeMillis()
        enqueueTrace(ctx, formatTraceLine("MEDIA_INFO", decoded, nowEpoch))
    }

    fun recordMediaPlayerError(
        what: Int,
        extra: Int,
        stateSnapshot: String? = null,
        context: Context? = null
    ) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val decoded = decodeMediaPlayerError(what, extra)
        val full = if (stateSnapshot.isNullOrBlank()) decoded else "$decoded | $stateSnapshot"
        currentMediaError = full
        currentMediaState = "error: $decoded"
        prefs(ctx).edit()
            .putString(KEY_CUR_MEDIA_STATE, currentMediaState.take(256))
            .putString(KEY_CUR_MEDIA_ERROR, full.take(512))
            .commit()
        appendTraceLineSync(ctx, formatTraceLine("MEDIA_ERROR", full, nowEpoch))
    }

    fun recordMediaPlayerException(phase: String, throwable: Throwable, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val full = "phase=$phase ${throwable.javaClass.simpleName}: ${throwable.message ?: "(no message)"}"
        currentMediaError = full
        currentMediaState = "exception: $phase"
        prefs(ctx).edit()
            .putString(KEY_CUR_MEDIA_STATE, currentMediaState.take(256))
            .putString(KEY_CUR_MEDIA_ERROR, full.take(512))
            .commit()
        appendTraceLineSync(
            ctx,
            formatTraceLine("MEDIA_EXCEPTION", "$full\n${throwable.stackTraceToString().take(1536)}", nowEpoch)
        )
    }

    fun recordNavigationFailure(
        stage: String,
        detail: String,
        throwable: Throwable? = null,
        context: Context? = null
    ) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val msg = buildString {
            append(stage).append(": ").append(detail)
            if (throwable != null) {
                append(" | ").append(throwable.javaClass.simpleName).append(": ").append(throwable.message ?: "")
            }
        }
        currentNavigationFailure = msg
        prefs(ctx).edit().putString(KEY_CUR_NAV_FAILURE, msg.take(512)).commit()
        val stackSuffix = throwable?.let { "\n${it.stackTraceToString().take(1536)}" } ?: ""
        appendTraceLineSync(ctx, formatTraceLine("NAV_FAILURE", "$msg$stackSuffix", nowEpoch))
    }

    fun sanitizeDiagnosticText(raw: String, maxLength: Int = 240): String {
        if (raw.isBlank()) return ""
        val redacted = raw
            .replace(PEM_KEY_REGEX, "[REDACTED_KEY]")
            .replace(BEARER_REGEX, "Bearer [REDACTED]")
            .replace(JWT_REGEX, "[REDACTED_JWT]")
            .replace(DATA_URL_REGEX, "[REDACTED_DATA_URL]")
            .replace(SECRET_KV_REGEX) { match -> "${match.groupValues[1]}[REDACTED]" }
            .replace(EMAIL_REGEX, "[REDACTED_EMAIL]")
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace('\t', ' ')
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        return if (redacted.length <= maxLength) {
            redacted
        } else {
            redacted.take((maxLength - 3).coerceAtLeast(1)) + "..."
        }
    }

    fun recordBackendDiagnostic(
        stage: String = "Stage 7-Backend",
        detail: String,
        context: Context? = null
    ) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val cleanStage = sanitizeDiagnosticText(stage, maxLength = 48).ifBlank { "Stage 7-Backend" }
        val cleanDetail = sanitizeDiagnosticText(detail, maxLength = 360).ifBlank { "unknown_backend_failure" }
        val msg = "[$cleanStage] $cleanDetail"
        currentBackendDiagnostic = msg
        prefs(ctx).edit().putString(KEY_CUR_BACKEND_DIAG, msg.take(512)).commit()
        appendTraceLineSync(ctx, formatTraceLine("STAGE_7_BACKEND", msg, nowEpoch))
    }

    fun recordPerformanceMetric(
        category: String,
        summary: String,
        context: Context? = null
    ) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val cleanCategory = sanitizeDiagnosticText(category, maxLength = 24).ifBlank { "PERF" }
        val cleanSummary = sanitizeDiagnosticText(summary, maxLength = 200)
        if (cleanSummary.isBlank()) return
        enqueueTrace(ctx, formatTraceLine("PERF_$cleanCategory", cleanSummary, System.currentTimeMillis()))
    }

    fun recordMemoryTrim(level: Int, isLowMemory: Boolean = false, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        val nowEpoch = System.currentTimeMillis()
        val levelLabel = decodeTrimLevel(level, isLowMemory)
        val memSummary = captureMemorySummary(ctx)
        val line = formatTraceLine("MEMORY_TRIM", "$levelLabel | $memSummary", nowEpoch)
        runCatching {
            writerExecutor.execute {
                prefs(ctx).edit().putString(KEY_CUR_LAST_TRIM_LEVEL, levelLabel).apply()
                appendTraceLineSync(ctx, line)
            }
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || isLowMemory) {
            appendTraceLineSync(ctx, line)
        }
    }

    private fun inspectHistoricalProcessExitReasons(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
            val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            if (exits.isEmpty()) return

            val p = prefs(context)
            val lastInspectedTs = p.getLong(KEY_LAST_INSPECTED_EXIT_TS, 0L)
            val newest = exits.first()
            if (newest.timestamp <= lastInspectedTs) return

            val tombstoneSnippet = extractTombstoneSnippet(newest)
            p.edit()
                .putInt(KEY_PREV_EXIT_REASON, newest.reason)
                .putInt(KEY_PREV_EXIT_STATUS, newest.status)
                .putString(KEY_PREV_EXIT_DESCRIPTION, newest.description?.take(512))
                .putString(KEY_PREV_EXIT_TOMBSTONE, tombstoneSnippet)
                .putLong(KEY_PREV_EXIT_TIMESTAMP, newest.timestamp)
                .putLong(KEY_LAST_INSPECTED_EXIT_TS, newest.timestamp)
                .commit()

            val reasonName = decodeExitReasonName(newest.reason)
            val signal = if (newest.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
                newest.reason == ApplicationExitInfo.REASON_SIGNALED
            ) {
                " signal=${decodePosixSignal(newest.status)}"
            } else {
                ""
            }
            appendTraceLineSync(
                context,
                formatTraceLine(
                    "OS_EXIT_INFO",
                    "prevReason=$reasonName status=${newest.status}$signal " +
                        "pss=${newest.pss}KB rss=${newest.rss}KB " +
                        "ts=${formatUtcIso(newest.timestamp)} desc=${newest.description ?: "none"}"
                )
            )
        }
    }

    private fun extractTombstoneSnippet(info: ApplicationExitInfo): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        if (info.reason != ApplicationExitInfo.REASON_CRASH_NATIVE &&
            info.reason != ApplicationExitInfo.REASON_ANR
        ) {
            return null
        }
        return runCatching {
            info.traceInputStream?.bufferedReader()?.use { reader ->
                val lines = mutableListOf<String>()
                var count = 0
                while (count < 40) {
                    val line = reader.readLine() ?: break
                    lines.add(line)
                    count++
                }
                if (lines.isEmpty()) null else lines.joinToString("\n").take(3072)
            }
        }.getOrNull()
    }

    fun getSnapshot(context: Context): DiagnosticSnapshot {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)

        val prevSessionId = p.getString(KEY_PREV_SESSION_ID, null)
        val prevStarted = StartupStage.fromName(p.getString(KEY_PREV_LAST_STARTED_STAGE, null))
        val prevCompleted = StartupStage.fromName(p.getString(KEY_PREV_LAST_COMPLETED_STAGE, null))
        val prevFg = p.getBoolean(KEY_PREV_FOREGROUND_ACTIVE, false)
        val prevClean = p.getBoolean(KEY_PREV_CLEAN_EXIT, false)
        val prevJavaClass = p.getString(KEY_PREV_JAVA_FATAL_CLASS, null)
        val prevJavaMsg = p.getString(KEY_PREV_JAVA_FATAL_MSG, null)
        val prevJavaThread = p.getString(KEY_PREV_JAVA_FATAL_THREAD, null)
        val prevJavaUtc = p.getString(KEY_PREV_JAVA_FATAL_UTC, null)
        val prevJavaStack = p.getString(KEY_PREV_JAVA_FATAL_STACK, null)
        val prevExitReason = if (p.contains(KEY_PREV_EXIT_REASON)) p.getInt(KEY_PREV_EXIT_REASON, -1) else null
        val prevExitStatus = if (p.contains(KEY_PREV_EXIT_STATUS)) p.getInt(KEY_PREV_EXIT_STATUS, -1) else null
        val prevExitDesc = p.getString(KEY_PREV_EXIT_DESCRIPTION, null)

        val diagnosis = classifyPreviousExit(
            prevSessionPresent = !prevSessionId.isNullOrBlank(),
            exitReason = prevExitReason,
            exitStatus = prevExitStatus,
            exitDescription = prevExitDesc,
            prevJavaFatalClass = prevJavaClass,
            prevForegroundActive = prevFg,
            prevCleanExit = prevClean,
            prevLastCompletedStage = prevCompleted
        )

        return DiagnosticSnapshot(
            currentSessionId = sessionId,
            currentSessionStartedUtc = sessionStartUtc.ifBlank { p.getString(KEY_CUR_STARTED_UTC, "") ?: "" },
            currentLastStartedStage = currentStartedStage,
            currentLastCompletedStage = currentCompletedStage,
            currentMediaState = currentMediaState,
            currentNavigationFailure = currentNavigationFailure ?: p.getString(KEY_CUR_NAV_FAILURE, null),
            previousSessionId = prevSessionId,
            previousSessionStartedUtc = p.getString(KEY_PREV_STARTED_UTC, null),
            previousLastStartedStage = prevStarted,
            previousLastCompletedStage = prevCompleted,
            previousDiagnosis = diagnosis,
            previousJavaFatalClass = prevJavaClass,
            previousJavaFatalMessage = prevJavaMsg,
            previousJavaFatalThread = prevJavaThread,
            previousJavaFatalUtc = prevJavaUtc,
            previousJavaFatalStack = prevJavaStack,
            previousMediaError = p.getString(KEY_PREV_MEDIA_ERROR, null),
            previousNavigationFailure = p.getString(KEY_PREV_NAV_FAILURE, null),
            previousExitTombstoneSnippet = p.getString(KEY_PREV_EXIT_TOMBSTONE, null),
            recentTraceLines = readRecentTraceLines(appCtx, maxLines = 180),
            currentBackendDiagnostic = currentBackendDiagnostic ?: p.getString(KEY_CUR_BACKEND_DIAG, null),
            previousBackendDiagnostic = p.getString(KEY_PREV_BACKEND_DIAG, null)
        )
    }

    fun readRecentTraceLines(context: Context, maxLines: Int = 200): List<String> {
        val appCtx = context.applicationContext
        return synchronized(ioLock) {
            val allLines = mutableListOf<String>()
            runCatching {
                val prev = prevTraceFile(appCtx)
                if (prev.exists()) {
                    allLines.addAll(prev.readLines())
                }
                val cur = traceFile(appCtx)
                if (cur.exists()) {
                    allLines.addAll(cur.readLines())
                }
            }
            if (allLines.size <= maxLines) allLines else allLines.takeLast(maxLines)
        }
    }

    fun buildDiagnosticReport(context: Context): String {
        val appCtx = context.applicationContext
        val snap = getSnapshot(appCtx)
        val p = prefs(appCtx)
        val memNow = captureMemorySummary(appCtx)
        return buildString {
            appendLine("=== HIRAYA STARTUP DIAGNOSTICS REPORT ===")
            appendLine("Generated UTC: ${formatUtcIso(System.currentTimeMillis())}")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) debug=${BuildConfig.DEBUG}")
            appendLine("Package / ApplicationId: ${appCtx.packageName}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT}, ABI=${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"})")
            appendLine("Memory Now: $memNow")
            p.getString(KEY_CUR_LAST_TRIM_LEVEL, null)?.let { trim ->
                appendLine("Last Memory Trim Event: $trim")
            }
            appendLine()
            appendLine("--- CURRENT SESSION ---")
            appendLine("Session ID: ${snap.currentSessionId}")
            appendLine("Started UTC: ${snap.currentSessionStartedUtc}")
            appendLine("Last Started Stage: ${snap.currentLastStartedStage.label}")
            appendLine("Last Completed Stage: ${snap.currentLastCompletedStage.label}")
            appendLine("MediaPlayer State: ${snap.currentMediaState}")
            appendLine("MediaPlayer Error: ${currentMediaError ?: p.getString(KEY_CUR_MEDIA_ERROR, null) ?: "none"}")
            appendLine("Navigation Failure: ${snap.currentNavigationFailure ?: "none"}")
            appendLine("Backend Diagnostic: ${snap.currentBackendDiagnostic ?: "none"}")
            appendLine()
            appendLine("--- PREVIOUS SESSION & CRASH ATTRIBUTION ---")
            appendLine("Previous Session ID: ${snap.previousSessionId ?: "none (first recorded launch)"}")
            appendLine("Previous Started UTC: ${snap.previousSessionStartedUtc ?: "n/a"}")
            appendLine("Previous Last Started Stage: ${snap.previousLastStartedStage.label}")
            appendLine("Previous Last Completed Stage: ${snap.previousLastCompletedStage.label}")
            appendLine("Classification: ${snap.previousDiagnosis.classification.name} (${snap.previousDiagnosis.classification.badgeTitle})")
            appendLine("Likely Native or System LMK Kill: ${snap.previousDiagnosis.isLikelyNativeOrSystemKill}")
            appendLine("Diagnosis Summary: ${snap.previousDiagnosis.summary}")
            snap.previousDiagnosis.exitReasonName?.let { appendLine("OS Exit Reason: $it") }
            snap.previousDiagnosis.signalDescription?.let { appendLine("OS Signal / Description: $it") }
            appendLine("Previous MediaPlayer Error: ${snap.previousMediaError ?: "none"}")
            appendLine("Previous Navigation Failure: ${snap.previousNavigationFailure ?: "none"}")
            appendLine("Previous Backend Diagnostic: ${snap.previousBackendDiagnostic ?: "none"}")
            if (!snap.previousJavaFatalClass.isNullOrBlank()) {
                appendLine()
                appendLine("--- PREVIOUS JAVA / KOTLIN FATAL EXCEPTION ---")
                appendLine("Timestamp UTC: ${snap.previousJavaFatalUtc}")
                appendLine("Thread: ${snap.previousJavaFatalThread}")
                appendLine("Exception: ${snap.previousJavaFatalClass}: ${snap.previousJavaFatalMessage}")
                appendLine("Stack Trace:")
                appendLine(snap.previousJavaFatalStack ?: "(unavailable)")
            }
            if (!snap.previousExitTombstoneSnippet.isNullOrBlank()) {
                appendLine()
                appendLine("--- PREVIOUS NATIVE / OS TRACE SNIPPET ---")
                appendLine(snap.previousExitTombstoneSnippet)
            }
            appendLine()
            appendLine("--- PERSISTENT TIMELINE TRACE (MOST RECENT ${snap.recentTraceLines.size} ENTRIES) ---")
            if (snap.recentTraceLines.isEmpty()) {
                appendLine("(no recorded events yet)")
            } else {
                snap.recentTraceLines.forEach { appendLine(it) }
            }
        }
    }

    fun writeExportReportFile(context: Context): File {
        val appCtx = context.applicationContext
        val report = buildDiagnosticReport(appCtx)
        val outFile = exportReportFile(appCtx)
        synchronized(ioLock) {
            outFile.writeText(report)
        }
        return outFile
    }

    fun createShareIntent(context: Context): Intent {
        val appCtx = context.applicationContext
        val reportFile = writeExportReportFile(appCtx)
        val authority = "${appCtx.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(appCtx, authority, reportFile)
        val snap = getSnapshot(appCtx)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "HIRAYA Startup Diagnostics (${snap.currentSessionId})")
            putExtra(
                Intent.EXTRA_TEXT,
                "HIRAYA Startup Diagnostics Report\n" +
                    "Last Completed Stage: ${snap.currentLastCompletedStage.label}\n" +
                    "Previous Exit Classification: ${snap.previousDiagnosis.classification.badgeTitle}"
            )
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Export HIRAYA Startup Diagnostics")
    }

    fun classifyPreviousExit(
        prevSessionPresent: Boolean,
        exitReason: Int?,
        exitStatus: Int?,
        exitDescription: String?,
        prevJavaFatalClass: String?,
        prevForegroundActive: Boolean,
        prevCleanExit: Boolean,
        prevLastCompletedStage: StartupStage
    ): CrashDiagnosis {
        if (!prevSessionPresent) {
            return CrashDiagnosis(
                classification = CrashClassification.CLEAN_OR_ACTIVE,
                summary = "No prior session recorded on this installation.",
                isLikelyNativeOrSystemKill = false
            )
        }

        // Priority 1: Captured Java/Kotlin uncaught exception with stack trace
        if (!prevJavaFatalClass.isNullOrBlank()) {
            return CrashDiagnosis(
                classification = CrashClassification.JAVA_KOTLIN_CRASH,
                summary = "Java/Kotlin uncaught exception ($prevJavaFatalClass) after stage '${prevLastCompletedStage.label}'.",
                isLikelyNativeOrSystemKill = false,
                exitReasonName = exitReason?.let(::decodeExitReasonName),
                signalDescription = exitDescription
            )
        }

        // Priority 2: Android 11+ ApplicationExitInfo classification
        if (exitReason != null) {
            val reasonName = decodeExitReasonName(exitReason)
            when (exitReason) {
                ApplicationExitInfo.REASON_CRASH_NATIVE -> {
                    val sig = exitStatus?.let(::decodePosixSignal) ?: "unknown signal"
                    return CrashDiagnosis(
                        classification = CrashClassification.NATIVE_CRASH,
                        summary = "Native C/C++ crash ($sig) with no Java exception after stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = true,
                        exitReasonName = reasonName,
                        signalDescription = "$sig${exitDescription?.let { " — $it" } ?: ""}"
                    )
                }

                ApplicationExitInfo.REASON_SIGNALED -> {
                    val sig = exitStatus?.let(::decodePosixSignal) ?: "signal=$exitStatus"
                    return CrashDiagnosis(
                        classification = CrashClassification.NATIVE_SIGNAL_TERMINATION,
                        summary = "Process terminated by native OS signal ($sig) after stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = true,
                        exitReasonName = reasonName,
                        signalDescription = sig
                    )
                }

                ApplicationExitInfo.REASON_LOW_MEMORY -> {
                    return CrashDiagnosis(
                        classification = CrashClassification.SYSTEM_LOW_MEMORY_KILL,
                        summary = "OS terminated the process due to memory pressure (LMK) after stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = true,
                        exitReasonName = reasonName,
                        signalDescription = exitDescription
                    )
                }

                ApplicationExitInfo.REASON_ANR -> {
                    return CrashDiagnosis(
                        classification = CrashClassification.ANR_EXIT,
                        summary = "Process terminated after Application Not Responding (ANR) at stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = true,
                        exitReasonName = reasonName,
                        signalDescription = exitDescription
                    )
                }

                ApplicationExitInfo.REASON_CRASH -> {
                    return CrashDiagnosis(
                        classification = CrashClassification.JAVA_KOTLIN_CRASH,
                        summary = "OS reported Java/Kotlin crash without captured stack trace after stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = false,
                        exitReasonName = reasonName,
                        signalDescription = exitDescription
                    )
                }

                ApplicationExitInfo.REASON_EXIT_SELF,
                ApplicationExitInfo.REASON_USER_REQUESTED,
                ApplicationExitInfo.REASON_USER_STOPPED -> {
                    return CrashDiagnosis(
                        classification = CrashClassification.CLEAN_OR_ACTIVE,
                        summary = "Previous session exited normally ($reasonName) after stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = false,
                        exitReasonName = reasonName,
                        signalDescription = exitDescription
                    )
                }

                else -> {
                    return CrashDiagnosis(
                        classification = CrashClassification.OTHER_ABNORMAL_EXIT,
                        summary = "OS exit reason $reasonName after stage '${prevLastCompletedStage.label}'.",
                        isLikelyNativeOrSystemKill = false,
                        exitReasonName = reasonName,
                        signalDescription = exitDescription
                    )
                }
            }
        }

        // Priority 3: Heuristic when ApplicationExitInfo is unavailable (e.g. API < 30 or same-process inspect)
        if (prevForegroundActive && !prevCleanExit) {
            return CrashDiagnosis(
                classification = CrashClassification.SUSPECTED_NATIVE_OR_LMK_CRASH,
                summary = "Previous session ended abruptly in foreground after stage '${prevLastCompletedStage.label}' " +
                    "without a Java/Kotlin exception or clean exit — consistent with a native crash (SIGSEGV/SIGABRT) or LMK kill.",
                isLikelyNativeOrSystemKill = true
            )
        }

        return CrashDiagnosis(
            classification = CrashClassification.CLEAN_OR_ACTIVE,
            summary = if (prevCleanExit) {
                "Previous session exited cleanly after stage '${prevLastCompletedStage.label}'."
            } else {
                "Previous session ended in background after stage '${prevLastCompletedStage.label}' without fatal Java errors."
            },
            isLikelyNativeOrSystemKill = false
        )
    }

    fun decodeMediaPlayerError(what: Int, extra: Int): String {
        val whatName = when (what) {
            MediaPlayer.MEDIA_ERROR_UNKNOWN -> "MEDIA_ERROR_UNKNOWN($what)"
            MediaPlayer.MEDIA_ERROR_SERVER_DIED -> "MEDIA_ERROR_SERVER_DIED($what)"
            else -> "WHAT($what)"
        }
        val extraName = when (extra) {
            MediaPlayer.MEDIA_ERROR_IO -> "MEDIA_ERROR_IO($extra)"
            MediaPlayer.MEDIA_ERROR_MALFORMED -> "MEDIA_ERROR_MALFORMED($extra)"
            MediaPlayer.MEDIA_ERROR_UNSUPPORTED -> "MEDIA_ERROR_UNSUPPORTED($extra)"
            MediaPlayer.MEDIA_ERROR_TIMED_OUT -> "MEDIA_ERROR_TIMED_OUT($extra)"
            -2147483648 -> "MEDIA_ERROR_SYSTEM($extra)"
            else -> "EXTRA($extra)"
        }
        return "$whatName / $extraName"
    }

    fun decodeMediaPlayerInfo(what: Int, extra: Int): String {
        val whatName = when (what) {
            MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> "VIDEO_RENDERING_START"
            MediaPlayer.MEDIA_INFO_BUFFERING_START -> "BUFFERING_START"
            MediaPlayer.MEDIA_INFO_BUFFERING_END -> "BUFFERING_END"
            MediaPlayer.MEDIA_INFO_BAD_INTERLEAVING -> "BAD_INTERLEAVING"
            MediaPlayer.MEDIA_INFO_NOT_SEEKABLE -> "NOT_SEEKABLE"
            MediaPlayer.MEDIA_INFO_VIDEO_NOT_PLAYING -> "VIDEO_NOT_PLAYING"
            MediaPlayer.MEDIA_INFO_AUDIO_NOT_PLAYING -> "AUDIO_NOT_PLAYING"
            MediaPlayer.MEDIA_INFO_VIDEO_TRACK_LAGGING -> "VIDEO_TRACK_LAGGING"
            else -> "INFO($what)"
        }
        return "$whatName extra=$extra"
    }

    fun decodePosixSignal(status: Int): String {
        val sig = if (status > 128 && status < 256) status - 128 else status
        return when (sig) {
            4 -> "SIGILL ($sig)"
            5 -> "SIGTRAP ($sig)"
            6 -> "SIGABRT ($sig)"
            7 -> "SIGBUS ($sig)"
            8 -> "SIGFPE ($sig)"
            9 -> "SIGKILL ($sig)"
            11 -> "SIGSEGV ($sig)"
            13 -> "SIGPIPE ($sig)"
            15 -> "SIGTERM ($sig)"
            else -> "SIGNAL($status)"
        }
    }

    fun decodeExitReasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_UNKNOWN -> "REASON_UNKNOWN"
        ApplicationExitInfo.REASON_EXIT_SELF -> "REASON_EXIT_SELF"
        ApplicationExitInfo.REASON_SIGNALED -> "REASON_SIGNALED"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "REASON_LOW_MEMORY"
        ApplicationExitInfo.REASON_CRASH -> "REASON_CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "REASON_CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "REASON_ANR"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "REASON_INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "REASON_PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "REASON_EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "REASON_USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "REASON_USER_STOPPED"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "REASON_DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_OTHER -> "REASON_OTHER"
        else -> "REASON($reason)"
    }

    private fun decodeTrimLevel(level: Int, isLowMemory: Boolean): String {
        if (isLowMemory) return "ON_LOW_MEMORY"
        @Suppress("DEPRECATION")
        return when (level) {
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "TRIM_MEMORY_RUNNING_MODERATE"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "TRIM_MEMORY_RUNNING_LOW"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "TRIM_MEMORY_RUNNING_CRITICAL"
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "TRIM_MEMORY_UI_HIDDEN"
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "TRIM_MEMORY_BACKGROUND"
            ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "TRIM_MEMORY_MODERATE"
            ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "TRIM_MEMORY_COMPLETE"
            else -> "TRIM_LEVEL($level)"
        }
    }

    private fun captureMemorySummary(context: Context): String {
        val rt = Runtime.getRuntime()
        val javaUsedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).coerceAtLeast(0L)
        val javaMaxMb = (rt.maxMemory() / (1024 * 1024)).coerceAtLeast(1L)
        val nativeAllocMb = (Debug.getNativeHeapAllocatedSize() / (1024 * 1024)).coerceAtLeast(0L)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        if (am != null) {
            runCatching { am.getMemoryInfo(mi) }
        }
        val availMb = (mi.availMem / (1024 * 1024)).coerceAtLeast(0L)
        val totalMb = (mi.totalMem / (1024 * 1024)).coerceAtLeast(0L)
        return "java=${javaUsedMb}/${javaMaxMb}MB native=${nativeAllocMb}MB sysAvail=${availMb}/${totalMb}MB lowMem=${mi.lowMemory}"
    }

    fun flushPendingWrites() {
        val latch = CountDownLatch(1)
        runCatching {
            writerExecutor.execute { latch.countDown() }
            latch.await(3, TimeUnit.SECONDS)
        }
    }

    fun clearAllForTesting(context: Context) {
        val appCtx = context.applicationContext
        flushPendingWrites()
        synchronized(ioLock) {
            prefs(appCtx).edit().clear().commit()
            runCatching { traceFile(appCtx).delete() }
            runCatching { prevTraceFile(appCtx).delete() }
            runCatching { exportReportFile(appCtx).delete() }
        }
        currentStartedStage = StartupStage.NONE
        currentCompletedStage = StartupStage.NONE
        currentMediaState = "idle"
        currentNavigationFailure = null
        currentBackendDiagnostic = null
        currentMediaError = null
    }
}
