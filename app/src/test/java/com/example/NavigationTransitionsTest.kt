package com.example

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.example.core.DeviceTier
import com.example.ui.components.HirayaMainTab
import com.example.ui.navigation.HirayaNavigationTransitions
import com.example.ui.navigation.NavTransitionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTransitionsTest {

    @Test
    fun durations_stayWithin250To350MsAcrossAllDeviceTiers() {
        DeviceTier.entries.forEach { tier ->
            val pushMs = HirayaNavigationTransitions.pushDurationMs(tier)
            val tabMs = HirayaNavigationTransitions.tabDurationMs(tier)
            assertTrue(
                "Push duration $pushMs for $tier must be in 250..350ms",
                pushMs in 250..350
            )
            assertTrue(
                "Tab duration $tabMs for $tier must be in 250..350ms",
                tabMs in 250..350
            )
        }
        assertTrue(
            "Low-end tier should use equal or slightly brisker push duration",
            HirayaNavigationTransitions.pushDurationMs(DeviceTier.LOW) <=
                HirayaNavigationTransitions.pushDurationMs(DeviceTier.HIGH)
        )
    }

    @Test
    fun nativeSlideEasing_isMonotonicAndStartsFastWithSmoothDeceleration() {
        val easing = HirayaNavigationTransitions.NativeSlideEasing
        val start = easing.transform(0f)
        val q1 = easing.transform(0.25f)
        val mid = easing.transform(0.50f)
        val q3 = easing.transform(0.75f)
        val end = easing.transform(1f)

        assertEquals(0f, start, 0.001f)
        assertEquals(1f, end, 0.001f)
        assertTrue("Easing must be strictly increasing", start < q1 && q1 < mid && mid < q3 && q3 < end)
        assertTrue("Emphasized decelerate should pass 0.5 well before t=0.5 for crisp feel", mid > 0.65f)
    }

    @Test
    fun resolveTabDirection_computesForwardBackwardAndNoneForAllMainTabs() {
        val tabs = HirayaMainTab.entries
        assertEquals(NavTransitionDirection.FORWARD, HirayaNavigationTransitions.resolveTabDirection(0, 1))
        assertEquals(NavTransitionDirection.FORWARD, HirayaNavigationTransitions.resolveTabDirection(0, tabs.lastIndex))
        assertEquals(NavTransitionDirection.BACKWARD, HirayaNavigationTransitions.resolveTabDirection(tabs.lastIndex, 0))
        assertEquals(NavTransitionDirection.BACKWARD, HirayaNavigationTransitions.resolveTabDirection(3, 2))
        assertEquals(NavTransitionDirection.NONE, HirayaNavigationTransitions.resolveTabDirection(2, 2))
    }

    @Test
    fun pushAndPopTransitions_areNonEmptyAndDistinctFromNone() {
        val pushEnter = HirayaNavigationTransitions.pushEnter()
        val pushExit = HirayaNavigationTransitions.pushExit()
        val popEnter = HirayaNavigationTransitions.popEnter()
        val popExit = HirayaNavigationTransitions.popExit()

        assertNotEquals(EnterTransition.None, pushEnter)
        assertNotEquals(ExitTransition.None, pushExit)
        assertNotEquals(EnterTransition.None, popEnter)
        assertNotEquals(ExitTransition.None, popExit)
        assertNotEquals(pushEnter, popEnter)
        assertNotEquals(pushExit, popExit)
    }

    @Test
    fun liveStageTransitions_slideHorizontallyFromOtherRoutesAndPreserveVerticalSwipeBetweenRooms() {
        // Entering/leaving LiveStage from Discovery, Party, Profile, or Setup uses horizontal slide
        assertTrue(HirayaNavigationTransitions.shouldUseHorizontalTransitionForLiveStage(isLiveStageToLiveStage = false))
        assertNotEquals(
            EnterTransition.None,
            HirayaNavigationTransitions.liveStageEnter(isLiveStageToLiveStage = false)
        )
        assertNotEquals(
            ExitTransition.None,
            HirayaNavigationTransitions.liveStagePopExit(isLiveStageToLiveStage = false)
        )

        // Swiping vertically directly between two Live Rooms keeps the 1:1 vertical drag without sideways bounce
        assertFalse(HirayaNavigationTransitions.shouldUseHorizontalTransitionForLiveStage(isLiveStageToLiveStage = true))
        assertEquals(
            EnterTransition.None,
            HirayaNavigationTransitions.liveStageEnter(isLiveStageToLiveStage = true)
        )
        assertEquals(
            ExitTransition.None,
            HirayaNavigationTransitions.liveStageExit(isLiveStageToLiveStage = true)
        )
        assertEquals(
            EnterTransition.None,
            HirayaNavigationTransitions.liveStagePopEnter(isLiveStageToLiveStage = true)
        )
        assertEquals(
            ExitTransition.None,
            HirayaNavigationTransitions.liveStagePopExit(isLiveStageToLiveStage = true)
        )
    }

    @Test
    fun setupToLiveStage_usesSeamlessCrossFadeDistinctFromHorizontalPush() {
        val fromSetup = HirayaNavigationTransitions.liveStageEnter(
            isLiveStageToLiveStage = false,
            isFromSetup = true
        )
        val fromDiscovery = HirayaNavigationTransitions.liveStageEnter(
            isLiveStageToLiveStage = false,
            isFromSetup = false
        )
        val setupExit = HirayaNavigationTransitions.setupToLiveStageExit()

        assertNotEquals(EnterTransition.None, fromSetup)
        assertNotEquals(fromDiscovery, fromSetup)
        assertNotEquals(ExitTransition.None, setupExit)
        assertNotEquals(HirayaNavigationTransitions.pushExit(), setupExit)
    }

    @Test
    fun parallaxAndTabFractions_stayWithinSmoothBounds() {
        assertTrue(HirayaNavigationTransitions.PARALLAX_EXIT_FRACTION in 0.15f..0.40f)
        assertTrue(HirayaNavigationTransitions.TAB_SLIDE_FRACTION in 0.15f..0.50f)
    }
}
