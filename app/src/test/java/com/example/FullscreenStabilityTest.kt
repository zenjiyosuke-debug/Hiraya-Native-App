package com.example

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DiscoveryTab
import com.example.ui.components.FullscreenInsetsPolicy
import com.example.ui.components.HirayaBottomNavBar
import com.example.ui.components.HirayaMainTab
import com.example.ui.components.HirayaTopBar
import com.example.ui.components.LocalImmersiveFullscreen
import com.example.ui.components.immersiveDialogProperties
import com.example.ui.components.stableModalBottomSheetWindowInsets
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.theme.HirayaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
class FullscreenStabilityTest {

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
                shadowOf(app.packageManager).addOrUpdateActivity(activityInfo)
            }
        })
        .around(composeRule)

    @Test
    fun fullscreenInsetsPolicy_suppressesRedundantCutoutAndBarCommands() {
        val always = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        val shortEdges = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES

        assertFalse(FullscreenInsetsPolicy.shouldApplyCutoutMode(always, always))
        assertTrue(FullscreenInsetsPolicy.shouldApplyCutoutMode(shortEdges, always))

        // Already in target state -> skip redundant InsetsController commands
        assertFalse(FullscreenInsetsPolicy.shouldShowStatusBar(statusBarCurrentlyVisible = true, force = false))
        assertFalse(FullscreenInsetsPolicy.shouldHideNavigationBar(navigationBarCurrentlyVisible = false, force = false))
        assertFalse(
            FullscreenInsetsPolicy.shouldRestoreSystemBars(
                statusBarCurrentlyVisible = true,
                navigationBarCurrentlyVisible = true,
                force = false
            )
        )

        // Drifted, unknown (null), or forced -> issue command
        assertTrue(FullscreenInsetsPolicy.shouldShowStatusBar(statusBarCurrentlyVisible = false, force = false))
        assertTrue(FullscreenInsetsPolicy.shouldShowStatusBar(statusBarCurrentlyVisible = null, force = false))
        assertTrue(FullscreenInsetsPolicy.shouldShowStatusBar(statusBarCurrentlyVisible = true, force = true))

        assertTrue(FullscreenInsetsPolicy.shouldHideNavigationBar(navigationBarCurrentlyVisible = true, force = false))
        assertTrue(FullscreenInsetsPolicy.shouldHideNavigationBar(navigationBarCurrentlyVisible = null, force = false))
        assertTrue(FullscreenInsetsPolicy.shouldHideNavigationBar(navigationBarCurrentlyVisible = false, force = true))

        assertTrue(
            FullscreenInsetsPolicy.shouldRestoreSystemBars(
                statusBarCurrentlyVisible = true,
                navigationBarCurrentlyVisible = false,
                force = false
            )
        )
        assertTrue(
            FullscreenInsetsPolicy.shouldRestoreSystemBars(
                statusBarCurrentlyVisible = null,
                navigationBarCurrentlyVisible = true,
                force = false
            )
        )
        assertTrue(
            FullscreenInsetsPolicy.shouldRestoreSystemBars(
                statusBarCurrentlyVisible = true,
                navigationBarCurrentlyVisible = true,
                force = true
            )
        )
    }

    @Test
    fun fullscreenInsetsPolicy_handlesNavBarVisibilityAndKeyboardWithoutJumps() {
        // Immersive mode: transient system navigation bar height (0 <-> 144px) never shifts layout
        assertEquals(
            0,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = true,
                navigationBarIgnoringVisibilityPx = 0,
                imeBottomPx = 0,
                includeIme = false
            )
        )
        assertEquals(
            0,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = true,
                navigationBarIgnoringVisibilityPx = 144,
                imeBottomPx = 0,
                includeIme = false
            )
        )

        // Immersive mode + IME: lifts strictly by IME height, ignores nav bar, returns cleanly to 0
        assertEquals(
            720,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = true,
                navigationBarIgnoringVisibilityPx = 144,
                imeBottomPx = 720,
                includeIme = true
            )
        )
        assertEquals(
            0,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = true,
                navigationBarIgnoringVisibilityPx = 144,
                imeBottomPx = 0,
                includeIme = true
            )
        )

        // Non-immersive mode: stays pinned at navigationBarIgnoringVisibilityPx, max with IME
        assertEquals(
            144,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = false,
                navigationBarIgnoringVisibilityPx = 144,
                imeBottomPx = 0,
                includeIme = false
            )
        )
        assertEquals(
            720,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = false,
                navigationBarIgnoringVisibilityPx = 144,
                imeBottomPx = 720,
                includeIme = true
            )
        )
        assertEquals(
            144,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = false,
                navigationBarIgnoringVisibilityPx = 144,
                imeBottomPx = 0,
                includeIme = true
            )
        )
        assertEquals(
            0,
            FullscreenInsetsPolicy.effectiveBottomInsetPx(
                immersive = false,
                navigationBarIgnoringVisibilityPx = -10,
                imeBottomPx = -5,
                includeIme = true
            )
        )
    }

    @Test
    fun fullscreenInsetsPolicy_skipsIntroInsetsDispatchAfterExit() {
        assertFalse(
            FullscreenInsetsPolicy.shouldSkipIntroInsetsDispatch(
                videoExiting = false,
                skipButtonVisible = true,
                progressTrackVisible = false
            )
        )
        assertTrue(
            FullscreenInsetsPolicy.shouldSkipIntroInsetsDispatch(
                videoExiting = true,
                skipButtonVisible = true,
                progressTrackVisible = true
            )
        )
        assertTrue(
            FullscreenInsetsPolicy.shouldSkipIntroInsetsDispatch(
                videoExiting = false,
                skipButtonVisible = false,
                progressTrackVisible = false
            )
        )
    }

    @Test
    fun fullscreenInsetsPolicy_keepsImmersiveRouteStableAcrossTransitions() {
        // LiveSetup -> LiveStage stays continuously immersive (no mode toggle)
        val setupImmersive = FullscreenInsetsPolicy.shouldKeepImmersiveRoute(
            isLiveSetup = true,
            isLiveStage = false,
            isHome = false,
            isFeedTab = false
        )
        val stageImmersive = FullscreenInsetsPolicy.shouldKeepImmersiveRoute(
            isLiveSetup = false,
            isLiveStage = true,
            isHome = false,
            isFeedTab = false
        )
        assertTrue(setupImmersive)
        assertTrue(stageImmersive)
        assertEquals(setupImmersive, stageImmersive)

        // Home non-FEED tabs remain non-immersive (no mode toggle)
        assertFalse(
            FullscreenInsetsPolicy.shouldKeepImmersiveRoute(
                isLiveSetup = false,
                isLiveStage = false,
                isHome = true,
                isFeedTab = false
            )
        )

        // Home FEED tab is immersive
        assertTrue(
            FullscreenInsetsPolicy.shouldKeepImmersiveRoute(
                isLiveSetup = false,
                isLiveStage = false,
                isHome = true,
                isFeedTab = true
            )
        )

        // Non-home pushed routes (Wallet, Settings, Events, Admin) stay non-immersive
        assertFalse(
            FullscreenInsetsPolicy.shouldKeepImmersiveRoute(
                isLiveSetup = false,
                isLiveStage = false,
                isHome = false,
                isFeedTab = true
            )
        )
    }

    @Test
    fun immersiveDialogProperties_disablesDecorFitsSystemWindows() {
        val defaultProps = immersiveDialogProperties()
        assertFalse(defaultProps.decorFitsSystemWindows)
        assertTrue(defaultProps.usePlatformDefaultWidth)

        val fullWidthProps = immersiveDialogProperties(usePlatformDefaultWidth = false)
        assertFalse(fullWidthProps.decorFitsSystemWindows)
        assertFalse(fullWidthProps.usePlatformDefaultWidth)
    }

    @Test
    fun bottomNavBar_rapidIconTapping_keepsAllTabsAndLabelsVerticallyFixed() {
        var activeTab by mutableStateOf(HirayaMainTab.LIVE)

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(LocalImmersiveFullscreen provides false) {
                    HirayaBottomNavBar(
                        activeTab = activeTab,
                        unreadChatsCount = 3,
                        onSelectTab = { activeTab = it },
                        isDiscoveryHome = activeTab == HirayaMainTab.LIVE,
                        isFeaturedMode = false,
                        hasActiveLiveRoom = true,
                        modifier = Modifier.testTag("test_bottom_nav_bar")
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val baselineBar = composeRule.onNodeWithTag("test_bottom_nav_bar").getUnclippedBoundsInRoot()
        val tabTags = listOf(
            "bottom_nav_live",
            "bottom_nav_party",
            "bottom_nav_feed",
            "bottom_nav_chats",
            "bottom_nav_me"
        )
        val labelTexts = listOf("Live", "Party", "Chats", "Me")

        val baselineTabBounds = tabTags.associateWith { tag ->
            composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        }
        val baselineLabelBounds = labelTexts.associateWith { text ->
            composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()
        }

        val rapidTapSequence = listOf(
            "bottom_nav_party",
            "bottom_nav_feed",
            "bottom_nav_chats",
            "bottom_nav_me",
            "bottom_nav_live",
            "bottom_nav_chats",
            "bottom_nav_party",
            "bottom_nav_me",
            "bottom_nav_feed",
            "bottom_nav_live"
        )

        rapidTapSequence.forEach { tappedTag ->
            composeRule.onNodeWithTag(tappedTag).performClick()
            composeRule.waitForIdle()

            val currentBar = composeRule.onNodeWithTag("test_bottom_nav_bar").getUnclippedBoundsInRoot()
            assertEquals("Bar top shifted after tapping $tappedTag", baselineBar.top.value, currentBar.top.value, 0.01f)
            assertEquals("Bar bottom shifted after tapping $tappedTag", baselineBar.bottom.value, currentBar.bottom.value, 0.01f)

            tabTags.forEach { tag ->
                val expected = baselineTabBounds.getValue(tag)
                val actual = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                assertEquals("Tab $tag top shifted after tapping $tappedTag", expected.top.value, actual.top.value, 0.01f)
                assertEquals("Tab $tag bottom shifted after tapping $tappedTag", expected.bottom.value, actual.bottom.value, 0.01f)
            }

            labelTexts.forEach { label ->
                val expected = baselineLabelBounds.getValue(label)
                val actual = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
                assertEquals("Label '$label' top shifted after tapping $tappedTag", expected.top.value, actual.top.value, 0.05f)
                assertEquals("Label '$label' bottom shifted after tapping $tappedTag", expected.bottom.value, actual.bottom.value, 0.05f)
            }
        }
    }

    @Test
    fun discoveryTopBar_rapidTabSwitching_keepsHeaderHeightFixed() {
        val tabs = DiscoveryTab.entries
        var selectedDiscoveryTab by mutableStateOf(tabs.first())

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(LocalImmersiveFullscreen provides false) {
                    HirayaTopBar(
                        diamonds = 250,
                        unreadNotifications = 1,
                        onOpenSearch = {},
                        onOpenNotifications = {},
                        onOpenWallet = {},
                        modifier = Modifier.testTag("test_discovery_top_bar"),
                        isDiscoveryHome = true,
                        isFeaturedMode = false,
                        useRail = false,
                        activeDiscoveryTab = selectedDiscoveryTab,
                        onSelectDiscoveryTab = { selectedDiscoveryTab = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val baseline = composeRule.onNodeWithTag("test_discovery_top_bar").getUnclippedBoundsInRoot()
        (tabs + tabs.reversed()).forEach { tab ->
            composeRule.runOnIdle { selectedDiscoveryTab = tab }
            composeRule.waitForIdle()
            val current = composeRule.onNodeWithTag("test_discovery_top_bar").getUnclippedBoundsInRoot()
            assertEquals("TopBar top shifted for $tab", baseline.top.value, current.top.value, 0.01f)
            assertEquals("TopBar bottom shifted for $tab", baseline.bottom.value, current.bottom.value, 0.01f)
        }
    }

    @Test
    fun stableWindowInsets_inImmersiveFullscreen_reportsZeroSheetAndNavPadding() {
        var bottomSheetBottomPx = -1
        var bottomSheetTopPx = -1
        var bottomSheetLeftPx = -1
        var bottomSheetRightPx = -1

        composeRule.setContent {
            HirayaTheme {
                CompositionLocalProvider(LocalImmersiveFullscreen provides true) {
                    val density = LocalDensity.current
                    val layoutDirection = LocalLayoutDirection.current
                    val sheetInsets = stableModalBottomSheetWindowInsets()
                    bottomSheetTopPx = sheetInsets.getTop(density)
                    bottomSheetBottomPx = sheetInsets.getBottom(density)
                    bottomSheetLeftPx = sheetInsets.getLeft(density, layoutDirection)
                    bottomSheetRightPx = sheetInsets.getRight(density, layoutDirection)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .stableNavigationBarsPadding()
                            .height(44.dp)
                            .testTag("immersive_toolbar_box")
                    )
                }
            }
        }
        composeRule.waitForIdle()

        assertEquals(0, bottomSheetTopPx)
        assertEquals(0, bottomSheetBottomPx)
        assertEquals(0, bottomSheetLeftPx)
        assertEquals(0, bottomSheetRightPx)

        val bounds = composeRule.onNodeWithTag("immersive_toolbar_box").getUnclippedBoundsInRoot()
        assertEquals(44f, (bounds.bottom - bounds.top).value, 0.1f)
    }
}
