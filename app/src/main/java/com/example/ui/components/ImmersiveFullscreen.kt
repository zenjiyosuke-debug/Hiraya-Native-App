package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.View
import android.view.ViewTreeObserver
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.MainActivity
import kotlinx.coroutines.delay

val LocalImmersiveFullscreen = compositionLocalOf { false }

/**
 * Pure, side-effect-free decision rules for immersive fullscreen system bars and WindowInsets.
 * Centralizing these checks eliminates redundant WindowManager relayouts and makes fullscreen
 * stability transitions deterministic and unit-testable.
 */
object FullscreenInsetsPolicy {
    fun shouldApplyCutoutMode(currentMode: Int, desiredMode: Int): Boolean =
        currentMode != desiredMode

    fun shouldShowStatusBar(statusBarCurrentlyVisible: Boolean?, force: Boolean): Boolean =
        force || statusBarCurrentlyVisible != true

    fun shouldHideNavigationBar(navigationBarCurrentlyVisible: Boolean?, force: Boolean): Boolean =
        force || navigationBarCurrentlyVisible != false

    fun shouldRestoreSystemBars(
        statusBarCurrentlyVisible: Boolean?,
        navigationBarCurrentlyVisible: Boolean?,
        force: Boolean
    ): Boolean = force || statusBarCurrentlyVisible != true || navigationBarCurrentlyVisible != true

    fun effectiveBottomInsetPx(
        immersive: Boolean,
        navigationBarIgnoringVisibilityPx: Int,
        imeBottomPx: Int,
        includeIme: Boolean
    ): Int {
        val safeIme = imeBottomPx.coerceAtLeast(0)
        if (immersive) {
            return if (includeIme) safeIme else 0
        }
        val safeNav = navigationBarIgnoringVisibilityPx.coerceAtLeast(0)
        return if (includeIme) maxOf(safeNav, safeIme) else safeNav
    }

    fun shouldSkipIntroInsetsDispatch(
        videoExiting: Boolean,
        skipButtonVisible: Boolean,
        progressTrackVisible: Boolean
    ): Boolean = videoExiting || (!skipButtonVisible && !progressTrackVisible)

    fun shouldKeepImmersiveRoute(
        isLiveSetup: Boolean,
        isLiveStage: Boolean,
        isHome: Boolean,
        isFeedTab: Boolean
    ): Boolean = isLiveSetup || isLiveStage || (isHome && isFeedTab)
}

/**
 * Idempotently configures system bar visibility and display-cutout behavior without issuing
 * redundant WindowManager.updateViewLayout() or InsetsController show/hide calls.
 */
fun applyImmersiveSystemBars(
    window: Window,
    view: View,
    enabled: Boolean,
    force: Boolean = false
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        if (window.isNavigationBarContrastEnforced) {
            window.isNavigationBarContrastEnforced = false
        }
        if (window.isStatusBarContrastEnforced) {
            window.isStatusBarContrastEnforced = false
        }
    }

    val controller = WindowCompat.getInsetsController(window, view)
    val rootInsets = ViewCompat.getRootWindowInsets(view)
    val statusVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.statusBars())
    val navVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.navigationBars())

    if (enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val desired = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            val attrs = window.attributes
            if (FullscreenInsetsPolicy.shouldApplyCutoutMode(attrs.layoutInDisplayCutoutMode, desired)) {
                attrs.layoutInDisplayCutoutMode = desired
                window.attributes = attrs
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val desired = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            val attrs = window.attributes
            if (FullscreenInsetsPolicy.shouldApplyCutoutMode(attrs.layoutInDisplayCutoutMode, desired)) {
                attrs.layoutInDisplayCutoutMode = desired
                window.attributes = attrs
            }
        }

        val desiredBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (controller.systemBarsBehavior != desiredBehavior) {
            controller.systemBarsBehavior = desiredBehavior
        }
        if (controller.isAppearanceLightStatusBars) {
            controller.isAppearanceLightStatusBars = false
        }
        if (controller.isAppearanceLightNavigationBars) {
            controller.isAppearanceLightNavigationBars = false
        }
        if (FullscreenInsetsPolicy.shouldShowStatusBar(statusVisible, force)) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
        if (FullscreenInsetsPolicy.shouldHideNavigationBar(navVisible, force)) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        }
    } else {
        if (controller.isAppearanceLightStatusBars) {
            controller.isAppearanceLightStatusBars = false
        }
        if (controller.isAppearanceLightNavigationBars) {
            controller.isAppearanceLightNavigationBars = false
        }
        if (FullscreenInsetsPolicy.shouldRestoreSystemBars(statusVisible, navVisible, force)) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * Configures a Compose Dialog / ModalBottomSheet window edge-to-edge before its first frame
 * so opening an overlay while in fullscreen does not flash the Android system navigation bar.
 */
fun configureImmersiveDialogWindow(
    dialogWindow: Window,
    view: View,
    force: Boolean = false
) {
    WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        @Suppress("DEPRECATION")
        if (dialogWindow.navigationBarColor != AndroidColor.TRANSPARENT) {
            dialogWindow.navigationBarColor = AndroidColor.TRANSPARENT
        }
    }
    applyImmersiveSystemBars(dialogWindow, view, enabled = true, force = force)
}

@Composable
fun ImmersiveFullscreenController(enabled: Boolean) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val latestEnabled by rememberUpdatedState(enabled)
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isNavBarVisible = WindowInsets.navigationBars.getBottom(density) > 0

    // Keep MainActivity's lock synchronized immediately without spawning duplicate bar commands.
    SideEffect {
        val activity = view.context.findActivity()
        (activity as? MainActivity)?.setImmersiveFullscreenLocked(enabled)
    }

    // Attach focus & lifecycle listeners once per host view / lifecycleOwner so toggling `enabled`
    // does not trigger a spurious onDispose restore flash.
    DisposableEffect(view, lifecycleOwner) {
        val activity = view.context.findActivity()
        val window = activity?.window

        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && latestEnabled && window != null) {
                applyImmersiveSystemBars(window, view, enabled = true)
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && latestEnabled && window != null) {
                applyImmersiveSystemBars(window, view, enabled = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            if (latestEnabled) {
                val mainActivity = activity as? MainActivity
                if (mainActivity != null) {
                    mainActivity.setImmersiveFullscreenLocked(false)
                } else if (window != null) {
                    applyImmersiveSystemBars(window, view, enabled = false)
                }
            }
        }
    }

    // Apply bars when entering/leaving immersive routes + single post-frame safety check on entry.
    LaunchedEffect(view, enabled) {
        val activity = view.context.findActivity()
        val window = activity?.window ?: return@LaunchedEffect
        val mainActivity = activity as? MainActivity
        if (mainActivity != null) {
            mainActivity.setImmersiveFullscreenLocked(enabled)
        } else {
            applyImmersiveSystemBars(window, view, enabled = enabled)
        }
        if (enabled) {
            view.post {
                if (view.isAttachedToWindow && latestEnabled) {
                    applyImmersiveSystemBars(window, view, enabled = true)
                }
            }
        }
    }

    // Edge-triggered re-hide when the soft keyboard closes inside an immersive route.
    var prevImeVisible by remember(view) { mutableStateOf(isImeVisible) }
    LaunchedEffect(enabled, isImeVisible) {
        val wasImeVisible = prevImeVisible
        prevImeVisible = isImeVisible
        if (!enabled || !wasImeVisible || isImeVisible) return@LaunchedEffect
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        applyImmersiveSystemBars(window, view, enabled = true)
        delay(120L)
        if (view.isAttachedToWindow && latestEnabled) {
            applyImmersiveSystemBars(window, view, enabled = true)
        }
    }

    // Edge-triggered safety re-hide if SystemUI forces the navigation bar visible while idle.
    var prevNavBarVisible by remember(view) { mutableStateOf(isNavBarVisible) }
    LaunchedEffect(enabled, isImeVisible, isNavBarVisible) {
        val wasNavVisible = prevNavBarVisible
        prevNavBarVisible = isNavBarVisible
        if (!enabled || isImeVisible || !isNavBarVisible || wasNavVisible) return@LaunchedEffect
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        delay(120L)
        if (view.isAttachedToWindow && latestEnabled) {
            applyImmersiveSystemBars(window, view, enabled = true)
        }
    }
}

@Composable
fun SyncImmersiveDialogWindow() {
    val immersive = LocalImmersiveFullscreen.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestImmersive by rememberUpdatedState(immersive)
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var configuredOnce by remember(view) { mutableStateOf(false) }

    // Apply synchronously on commit so the dialog window hides system nav bars on its first frame.
    SideEffect {
        if (immersive) {
            val dialogWindow = findDialogWindow(view)
            if (dialogWindow != null) {
                configureImmersiveDialogWindow(dialogWindow, view, force = !configuredOnce)
                configuredOnce = true
            }
        } else {
            configuredOnce = false
        }
    }

    DisposableEffect(view, immersive) {
        val dialogWindow = findDialogWindow(view)
        if (immersive && dialogWindow != null) {
            configureImmersiveDialogWindow(dialogWindow, view, force = false)
            view.post {
                if (view.isAttachedToWindow && latestImmersive) {
                    configureImmersiveDialogWindow(dialogWindow, view, force = false)
                }
            }
        }

        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && latestImmersive && dialogWindow != null) {
                applyImmersiveSystemBars(dialogWindow, view, enabled = true)
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)

        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            if (latestImmersive) {
                val mainWindow = view.context.findActivity()?.window
                if (mainWindow != null) {
                    val decor = mainWindow.decorView
                    applyImmersiveSystemBars(mainWindow, decor, enabled = true)
                    decor.postDelayed({
                        if (decor.isAttachedToWindow) {
                            val act = view.context.findActivity() as? MainActivity
                            if (act == null || act.isImmersiveFullscreenLocked()) {
                                applyImmersiveSystemBars(mainWindow, decor, enabled = true)
                            }
                        }
                    }, 120L)
                }
            }
        }
    }

    var prevImeVisible by remember(view) { mutableStateOf(isImeVisible) }
    LaunchedEffect(immersive, isImeVisible) {
        val wasImeVisible = prevImeVisible
        prevImeVisible = isImeVisible
        if (!immersive || !wasImeVisible || isImeVisible) return@LaunchedEffect
        val dialogWindow = findDialogWindow(view) ?: return@LaunchedEffect
        applyImmersiveSystemBars(dialogWindow, view, enabled = true)
        delay(120L)
        if (view.isAttachedToWindow && latestImmersive) {
            applyImmersiveSystemBars(dialogWindow, view, enabled = true)
        }
    }
}

/**
 * Reserves zero bottom navigation bar inset while inside an immersive fullscreen route so
 * transient system navigation bar appearances cannot shift controls vertically. Outside
 * immersive routes, uses `navigationBarsIgnoringVisibility` so the bottom navigation bar and
 * pushed screens stay locked at their resting height during route transitions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Modifier.stableNavigationBarsPadding(): Modifier =
    if (LocalImmersiveFullscreen.current) {
        this
    } else {
        this.windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
    }

/**
 * Tracks soft keyboard (IME) height cleanly without reacting to transient navigation bar flashes
 * in immersive fullscreen routes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Modifier.stableImmersiveImePadding(): Modifier =
    if (LocalImmersiveFullscreen.current) {
        this.windowInsetsPadding(WindowInsets.ime)
    } else {
        this.windowInsetsPadding(
            WindowInsets.ime.union(WindowInsets.navigationBarsIgnoringVisibility)
        )
    }

/**
 * Reserves stable status bar top padding immune to transient status bar visibility animations.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Modifier.stableStatusBarsPadding(): Modifier =
    this.windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)

/**
 * Reserves stable top status bar + display cutout inset for full-bleed live rooms and studio views.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Modifier.stableStatusAndCutoutTopPadding(): Modifier =
    this.windowInsetsPadding(
        WindowInsets.statusBarsIgnoringVisibility.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Top)
        )
    )

/**
 * WindowInsets supplier for Material 3 ModalBottomSheet so opening/closing sheets inside
 * fullscreen routes does not jump vertically as the dialog's navigation bar hides.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun stableModalBottomSheetWindowInsets(): WindowInsets =
    if (LocalImmersiveFullscreen.current) {
        WindowInsets(0, 0, 0, 0)
    } else {
        WindowInsets.navigationBarsIgnoringVisibility.only(WindowInsetsSides.Bottom)
    }

/**
 * Edge-to-edge DialogProperties (`decorFitsSystemWindows = false`) so AlertDialog / Dialog windows
 * never force Android WindowManager to fit and flash the system navigation bar.
 */
fun immersiveDialogProperties(
    usePlatformDefaultWidth: Boolean = true,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true
): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = usePlatformDefaultWidth,
    decorFitsSystemWindows = false
)

private fun findDialogWindow(view: View): Window? {
    var current: Any? = view
    while (current is View) {
        if (current is DialogWindowProvider) {
            return current.window
        }
        current = current.parent
    }
    return null
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
