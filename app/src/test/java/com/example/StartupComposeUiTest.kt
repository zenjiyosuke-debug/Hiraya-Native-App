package com.example

import android.os.Build
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.StartupDiagnostics
import com.example.core.StartupStage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class StartupComposeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_transitionsToAuthScreenAndOpensDiagnosticsExportDialog() {
        // Advance main looper past splash + promo video preparation fallback + fade-in so Compose mounts
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2500))
        composeRule.waitForIdle()

        // Scroll to diagnostics button on AuthScreen -> verify dialog + export actions render
        composeRule.onNodeWithTag("auth_diagnostics_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_diagnostics_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("startup_diagnostics_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("diagnostics_share_button").assertIsDisplayed()
        composeRule.onNodeWithTag("diagnostics_save_button").assertIsDisplayed()
        composeRule.onNodeWithTag("diagnostics_copy_button").assertIsDisplayed()
        composeRule.onNodeWithTag("diagnostics_done_button").performClick()
        composeRule.waitForIdle()

        StartupDiagnostics.flushPendingWrites()
        val snap = StartupDiagnostics.getSnapshot(composeRule.activity.applicationContext)
        assertTrue(
            "Expected startup stages through at least NAVIGATION_ROOT_RENDERED, got ${snap.currentLastCompletedStage}",
            snap.currentLastCompletedStage.order >= StartupStage.NAVIGATION_ROOT_RENDERED.order
        )
    }
}
