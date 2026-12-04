package com.example

import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.core.CrashClassification
import com.example.core.StartupDiagnostics
import com.example.core.StartupStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class StartupDiagnosticsTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        StartupDiagnostics.clearAllForTesting(app)
    }

    @Test
    fun stageProgressionAndTimestamps_persistAcrossSessionRestart() {
        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.recordStageCompleted(StartupStage.PROCESS_INIT, context = app)
        StartupDiagnostics.recordStageCompleted(StartupStage.ACTIVITY_CREATED, context = app)
        StartupDiagnostics.recordStageCompleted(StartupStage.SPLASH_SHOWN, context = app)
        StartupDiagnostics.recordStageCompleted(StartupStage.COMPOSE_MOUNTED, context = app)
        // Out-of-order older stage must not overwrite a later completed stage
        StartupDiagnostics.recordStageCompleted(StartupStage.ACTIVITY_CREATED, context = app)
        StartupDiagnostics.flushPendingWrites()

        val activeSnap = StartupDiagnostics.getSnapshot(app)
        assertEquals(StartupStage.COMPOSE_MOUNTED, activeSnap.currentLastCompletedStage)
        assertTrue(
            "Expected UTC ISO-8601 timestamp, got ${activeSnap.currentSessionStartedUtc}",
            activeSnap.currentSessionStartedUtc.matches(Regex("\\d{4}-\\d{2}-\\d{2}T.*Z"))
        )

        // Start next session and verify previous session stage survived
        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.flushPendingWrites()
        val relaunchedSnap = StartupDiagnostics.getSnapshot(app)
        assertEquals(StartupStage.COMPOSE_MOUNTED, relaunchedSnap.previousLastCompletedStage)
        assertTrue(relaunchedSnap.recentTraceLines.any { it.contains("[STAGE_OK]") && it.contains("compose_mounted") })
    }

    @Test
    fun fatalJavaException_capturedWithStackTraceBeforeRelaunch() {
        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.recordStageCompleted(StartupStage.COMPOSE_PREMOUNT, context = app)
        StartupDiagnostics.flushPendingWrites()

        StartupDiagnostics.recordFatalExceptionSync(
            app,
            Thread.currentThread(),
            NullPointerException("simulated observeSeatPrefetchWarmup NPE")
        )

        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.flushPendingWrites()

        val snap = StartupDiagnostics.getSnapshot(app)
        assertEquals(CrashClassification.JAVA_KOTLIN_CRASH, snap.previousDiagnosis.classification)
        assertFalse(snap.previousDiagnosis.isLikelyNativeOrSystemKill)
        assertEquals(StartupStage.COMPOSE_PREMOUNT, snap.previousLastCompletedStage)
        assertEquals("java.lang.NullPointerException", snap.previousJavaFatalClass)
        assertTrue(snap.previousJavaFatalStack.orEmpty().contains("simulated observeSeatPrefetchWarmup NPE"))
    }

    @Test
    fun mediaPlayerErrorCodes_decodedAndPersisted() {
        val decodedServerDied = StartupDiagnostics.decodeMediaPlayerError(
            MediaPlayer.MEDIA_ERROR_SERVER_DIED,
            MediaPlayer.MEDIA_ERROR_MALFORMED
        )
        assertTrue(decodedServerDied.contains("MEDIA_ERROR_SERVER_DIED"))
        assertTrue(decodedServerDied.contains("MEDIA_ERROR_MALFORMED"))

        val decodedUnsupported = StartupDiagnostics.decodeMediaPlayerError(
            MediaPlayer.MEDIA_ERROR_UNKNOWN,
            MediaPlayer.MEDIA_ERROR_UNSUPPORTED
        )
        assertTrue(decodedUnsupported.contains("MEDIA_ERROR_UNKNOWN"))
        assertTrue(decodedUnsupported.contains("MEDIA_ERROR_UNSUPPORTED"))

        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.recordMediaPlayerError(
            what = MediaPlayer.MEDIA_ERROR_UNKNOWN,
            extra = MediaPlayer.MEDIA_ERROR_IO,
            stateSnapshot = "prepared=false surface=true",
            context = app
        )
        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.flushPendingWrites()

        val snap = StartupDiagnostics.getSnapshot(app)
        assertTrue(snap.previousMediaError.orEmpty().contains("MEDIA_ERROR_IO"))
        assertTrue(snap.recentTraceLines.any { it.contains("[MEDIA_ERROR]") })
    }

    @Test
    fun navigationFailureDetection_persistedInSnapshotAndReport() {
        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.recordNavigationFailure(
            stage = "HirayaAppRoot.LoadingStall",
            detail = "Account stream remained in Loading state > 8000ms",
            context = app
        )
        StartupDiagnostics.flushPendingWrites()

        val snap = StartupDiagnostics.getSnapshot(app)
        assertTrue(snap.currentNavigationFailure.orEmpty().contains("LoadingStall"))
        val report = StartupDiagnostics.buildDiagnosticReport(app)
        assertTrue(report.contains("Navigation Failure: HirayaAppRoot.LoadingStall"))
        assertTrue(report.contains("[NAV_FAILURE]"))
    }

    @Test
    fun nativeCrashAndLmkClassification_distinguishedFromJavaCrash() {
        val nativeCrash = StartupDiagnostics.classifyPreviousExit(
            prevSessionPresent = true,
            exitReason = ApplicationExitInfo.REASON_CRASH_NATIVE,
            exitStatus = 11,
            exitDescription = "libc.so fault",
            prevJavaFatalClass = null,
            prevForegroundActive = true,
            prevCleanExit = false,
            prevLastCompletedStage = StartupStage.INTRO_VIDEO_STARTED
        )
        assertEquals(CrashClassification.NATIVE_CRASH, nativeCrash.classification)
        assertTrue(nativeCrash.isLikelyNativeOrSystemKill)
        assertTrue(nativeCrash.signalDescription.orEmpty().contains("SIGSEGV"))

        val signalKill = StartupDiagnostics.classifyPreviousExit(
            prevSessionPresent = true,
            exitReason = ApplicationExitInfo.REASON_SIGNALED,
            exitStatus = 6,
            exitDescription = null,
            prevJavaFatalClass = null,
            prevForegroundActive = true,
            prevCleanExit = false,
            prevLastCompletedStage = StartupStage.COMPOSE_MOUNTED
        )
        assertEquals(CrashClassification.NATIVE_SIGNAL_TERMINATION, signalKill.classification)
        assertTrue(signalKill.isLikelyNativeOrSystemKill)
        assertTrue(signalKill.signalDescription.orEmpty().contains("SIGABRT"))

        val lmkKill = StartupDiagnostics.classifyPreviousExit(
            prevSessionPresent = true,
            exitReason = ApplicationExitInfo.REASON_LOW_MEMORY,
            exitStatus = 9,
            exitDescription = "lmkd kill",
            prevJavaFatalClass = null,
            prevForegroundActive = true,
            prevCleanExit = false,
            prevLastCompletedStage = StartupStage.VIEWMODEL_INITIALIZED
        )
        assertEquals(CrashClassification.SYSTEM_LOW_MEMORY_KILL, lmkKill.classification)
        assertTrue(lmkKill.isLikelyNativeOrSystemKill)

        val suspectedNativePreApi30 = StartupDiagnostics.classifyPreviousExit(
            prevSessionPresent = true,
            exitReason = null,
            exitStatus = null,
            exitDescription = null,
            prevJavaFatalClass = null,
            prevForegroundActive = true,
            prevCleanExit = false,
            prevLastCompletedStage = StartupStage.MEDIA_PLAYER_PREPARED
        )
        assertEquals(CrashClassification.SUSPECTED_NATIVE_OR_LMK_CRASH, suspectedNativePreApi30.classification)
        assertTrue(suspectedNativePreApi30.isLikelyNativeOrSystemKill)

        val javaCrash = StartupDiagnostics.classifyPreviousExit(
            prevSessionPresent = true,
            exitReason = ApplicationExitInfo.REASON_CRASH,
            exitStatus = 0,
            exitDescription = null,
            prevJavaFatalClass = "java.lang.NullPointerException",
            prevForegroundActive = true,
            prevCleanExit = false,
            prevLastCompletedStage = StartupStage.COMPOSE_PREMOUNT
        )
        assertEquals(CrashClassification.JAVA_KOTLIN_CRASH, javaCrash.classification)
        assertFalse(javaCrash.isLikelyNativeOrSystemKill)
    }

    @Test
    fun diagnosticReportAndShareIntent_exportFromPhone() {
        StartupDiagnostics.beginSession(app)
        StartupDiagnostics.recordStageCompleted(StartupStage.PROCESS_INIT, context = app)
        StartupDiagnostics.recordStageCompleted(StartupStage.ACTIVITY_CREATED, context = app)
        StartupDiagnostics.flushPendingWrites()

        val exportedFile = StartupDiagnostics.writeExportReportFile(app)
        assertTrue(exportedFile.exists())
        val content = exportedFile.readText()
        assertTrue(content.contains("--- CURRENT SESSION ---"))
        assertTrue(content.contains("--- PREVIOUS SESSION & CRASH ATTRIBUTION ---"))
        assertTrue(content.contains("--- PERSISTENT TIMELINE TRACE"))
        assertTrue(content.contains("Last Completed Stage: activity_created"))

        val shareChooser = StartupDiagnostics.createShareIntent(app)
        assertEquals(Intent.ACTION_CHOOSER, shareChooser.action)
        @Suppress("DEPRECATION")
        val targetIntent = shareChooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent?.action)
        @Suppress("DEPRECATION")
        val streamUri = targetIntent?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull(streamUri)
        assertEquals("${app.packageName}.fileprovider", streamUri?.authority)
        assertTrue((targetIntent?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }
}
