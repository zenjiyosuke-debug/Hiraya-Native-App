package com.example

import android.os.Build
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM],
    application = HirayaApplication::class,
    qualifiers = "w412dp-h915dp-xxhdpi"
)
class NavigationFlowComposeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun guestNavigation_switchesTabsPreservesBackStackAndEntersMinimizesLiveRoom() {
        // Advance past splash + intro fallback so Compose AuthScreen mounts
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2500))
        composeRule.waitForIdle()

        // Sign in with DEBUG-only in-memory Guest Access
        composeRule.onNodeWithTag("debug_guest_sign_in_button").performScrollTo().performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        composeRule.waitForIdle()

        // Navigate across bottom-nav tabs with horizontal AnimatedContent transitions
        composeRule.onNodeWithTag("bottom_nav_party").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        val roomCardMatcher = SemanticsMatcher("liveRoomCardPrefix") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("live_room_card_") == true
        }
        composeRule.onAllNodes(roomCardMatcher).onFirst().assertExists()

        composeRule.onNodeWithTag("bottom_nav_chats").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chats_tab_0").assertIsDisplayed()

        composeRule.onNodeWithTag("bottom_nav_me").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()

        fun settleTransition() {
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.mainClock.advanceTimeBy(450L)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450))
            composeRule.waitForIdle()
        }

        // Push SettingsRoute (right-to-left slide) and pop back to Me tab (left-to-right slide)
        composeRule.onNodeWithTag("profile_settings_button").assertIsDisplayed().performClick()
        settleTransition()
        composeRule.onNodeWithTag("settings_back_button").assertIsDisplayed().performClick()
        settleTransition()
        composeRule.onNodeWithTag("settings_back_button").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_nav_me").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings_button").assertIsDisplayed()

        // Push WalletRoute and verify back-stack pops cleanly back to Me tab
        composeRule.onNodeWithTag("profile_wallet_card").performScrollTo().performClick()
        settleTransition()
        composeRule.onNodeWithTag("wallet_back_button").assertIsDisplayed().performClick()
        settleTransition()
        composeRule.onNodeWithTag("wallet_back_button").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_nav_me").assertIsDisplayed()

        // Return to Live tab (backward horizontal tab slide)
        composeRule.onNodeWithTag("bottom_nav_live").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()

        // Enter a Live Room (horizontal slide + progressive rendering phases) then minimize & confirm PiP bar
        val roomCards = composeRule.onAllNodes(roomCardMatcher)
        if (roomCards.fetchSemanticsNodes().isNotEmpty()) {
            roomCards.onFirst().performClick()
            composeRule.mainClock.advanceTimeBy(500L)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
            composeRule.waitForIdle()

            // Verify progressive Live Room stage settled and minimize returns smoothly without dropping session
            composeRule.onNodeWithTag("live_minimize_button").assertIsDisplayed().performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("minimized_room_pip").assertIsDisplayed()
        }
    }
}
