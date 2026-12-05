package com.example

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.StatusBanner
import com.example.ui.theme.HirayaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM],
    application = HirayaApplication::class,
    qualifiers = "w412dp-h915dp-xxhdpi"
)
class StatusBannerPolicyTest {

    private val composeRule = createComposeRule()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(object : TestWatcher() {
            override fun starting(description: Description?) {
                val app = ApplicationProvider.getApplicationContext<Application>()
                val activityInfo = ActivityInfo().apply {
                    packageName = app.packageName
                    name = ComponentActivity::class.java.name
                }
                @Suppress("DEPRECATION")
                shadowOf(app.packageManager).addOrUpdateActivity(activityInfo)
            }
        })
        .around(composeRule)

    @Test
    fun statusBanner_suppressesNonErrorMessages_andShowsApiFirebaseErrors() {
        var message by mutableStateOf<String?>("Live room ended.")
        var isError by mutableStateOf(false)

        composeRule.setContent {
            HirayaTheme {
                StatusBanner(
                    message = message,
                    isError = isError,
                    onDismiss = { message = null }
                )
            }
        }

        // Non-error status banners (room ended, login success, etc.) must not render
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Live room ended.").assertDoesNotExist()

        message = "Signed in with Google!"
        isError = false
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Signed in with Google!").assertDoesNotExist()

        // API / Firebase error banners must still render and remain dismissible
        message = "Database permission denied: PERMISSION_DENIED"
        isError = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Database permission denied: PERMISSION_DENIED").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Dismiss banner").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Database permission denied: PERMISSION_DENIED").assertDoesNotExist()
    }
}
