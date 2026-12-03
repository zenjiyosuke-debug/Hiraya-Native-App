package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.ViewTreeObserver
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.MainActivity
import kotlinx.coroutines.delay

val LocalImmersiveFullscreen = compositionLocalOf { false }

fun applyImmersiveSystemBars(window: Window, view: View, enabled: Boolean) {
    val controller = WindowCompat.getInsetsController(window, view)
    if (enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = false
        controller.show(WindowInsetsCompat.Type.statusBars())
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun ImmersiveFullscreenController(enabled: Boolean) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    DisposableEffect(view, lifecycleOwner, enabled) {
        val activity = view.context.findActivity()
        val window = activity?.window
        (activity as? MainActivity)?.setImmersiveFullscreenLocked(enabled)

        if (window != null) {
            applyImmersiveSystemBars(window, view, enabled)
            if (enabled) {
                view.post {
                    if (view.isAttachedToWindow) {
                        applyImmersiveSystemBars(window, view, true)
                    }
                }
            }
        }

        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && enabled && window != null) {
                applyImmersiveSystemBars(window, view, true)
                view.postDelayed({
                    if (view.isAttachedToWindow) {
                        applyImmersiveSystemBars(window, view, true)
                    }
                }, 120L)
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && enabled && window != null) {
                applyImmersiveSystemBars(window, view, true)
                view.postDelayed({
                    if (view.isAttachedToWindow) {
                        applyImmersiveSystemBars(window, view, true)
                    }
                }, 120L)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            if (enabled) {
                (activity as? MainActivity)?.setImmersiveFullscreenLocked(false)
                if (window != null) {
                    applyImmersiveSystemBars(window, view, false)
                }
            }
        }
    }

    LaunchedEffect(enabled, isImeVisible) {
        if (!enabled) return@LaunchedEffect
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        applyImmersiveSystemBars(window, view, true)
        delay(60L)
        applyImmersiveSystemBars(window, view, true)
        if (!isImeVisible) {
            delay(140L)
            applyImmersiveSystemBars(window, view, true)
        }
    }
}

@Composable
fun SyncImmersiveDialogWindow() {
    val immersive = LocalImmersiveFullscreen.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    DisposableEffect(view, immersive) {
        val dialogWindow = findDialogWindow(view)
        if (immersive && dialogWindow != null) {
            WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
            applyImmersiveSystemBars(dialogWindow, view, true)
            view.post {
                if (view.isAttachedToWindow) {
                    applyImmersiveSystemBars(dialogWindow, view, true)
                }
            }
        }
        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && immersive && dialogWindow != null) {
                applyImmersiveSystemBars(dialogWindow, view, true)
                view.postDelayed({
                    if (view.isAttachedToWindow) {
                        applyImmersiveSystemBars(dialogWindow, view, true)
                    }
                }, 100L)
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            if (immersive) {
                val mainWindow = view.context.findActivity()?.window
                if (mainWindow != null) {
                    val decor = mainWindow.decorView
                    applyImmersiveSystemBars(mainWindow, decor, true)
                    decor.post {
                        if (decor.isAttachedToWindow) {
                            applyImmersiveSystemBars(mainWindow, decor, true)
                        }
                    }
                    decor.postDelayed({
                        if (decor.isAttachedToWindow) {
                            applyImmersiveSystemBars(mainWindow, decor, true)
                        }
                    }, 140L)
                }
            }
        }
    }

    LaunchedEffect(immersive, isImeVisible) {
        if (!immersive) return@LaunchedEffect
        val dialogWindow = findDialogWindow(view) ?: return@LaunchedEffect
        applyImmersiveSystemBars(dialogWindow, view, true)
        delay(60L)
        applyImmersiveSystemBars(dialogWindow, view, true)
        if (!isImeVisible) {
            delay(140L)
            applyImmersiveSystemBars(dialogWindow, view, true)
        }
    }
}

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
