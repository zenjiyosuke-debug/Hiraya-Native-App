package com.example.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.core.DeviceTier
import kotlin.math.roundToInt

enum class NavTransitionDirection {
    FORWARD,
    BACKWARD,
    NONE
}

/**
 * Centralized native Android horizontal slide navigation transitions for HIRAYA.
 *
 * - Durations stay within the 250–350 ms responsiveness window and adapt cleanly by [DeviceTier].
 * - Forward push slides the incoming screen in from right-to-left while applying a subtle
 *   parallax shift to the outgoing screen (keeping high opacity so no black flash leaks through).
 * - Reverse pop plays the exact mirror horizontal slide from left-to-right.
 * - Direct LiveStage -> LiveStage transitions preserve the user's 1:1 vertical swipe gesture.
 */
object HirayaNavigationTransitions {
    const val MIN_DURATION_MS = 250
    const val MAX_DURATION_MS = 350
    const val DEFAULT_PUSH_DURATION_MS = 300
    const val LOW_TIER_PUSH_DURATION_MS = 260
    const val DEFAULT_TAB_DURATION_MS = 270
    const val LOW_TIER_TAB_DURATION_MS = 250

    /** Subtle parallax offset ratio for the outgoing/underneath screen during push/pop slides. */
    const val PARALLAX_EXIT_FRACTION = 0.28f

    /** Horizontal slide distance ratio for top-level bottom/rail tab switches. */
    const val TAB_SLIDE_FRACTION = 0.30f

    /** Material 3 emphasized-decelerate curve for responsive native slide-in/out motion. */
    val NativeSlideEasing: Easing = CubicBezierEasing(0.20f, 0.00f, 0.00f, 1.00f)

    /** Smooth symmetric easing for alpha stabilization during horizontal slides. */
    val AlphaEasing: Easing = FastOutSlowInEasing

    fun pushDurationMs(tier: DeviceTier): Int = when (tier) {
        DeviceTier.LOW -> LOW_TIER_PUSH_DURATION_MS
        DeviceTier.MID, DeviceTier.HIGH -> DEFAULT_PUSH_DURATION_MS
    }.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)

    fun tabDurationMs(tier: DeviceTier): Int = when (tier) {
        DeviceTier.LOW -> LOW_TIER_TAB_DURATION_MS
        DeviceTier.MID, DeviceTier.HIGH -> DEFAULT_TAB_DURATION_MS
    }.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)

    fun resolveTabDirection(fromIndex: Int, toIndex: Int): NavTransitionDirection = when {
        toIndex > fromIndex -> NavTransitionDirection.FORWARD
        toIndex < fromIndex -> NavTransitionDirection.BACKWARD
        else -> NavTransitionDirection.NONE
    }

    /** Right-to-left slide in when opening a new page. */
    fun pushEnter(durationMs: Int = DEFAULT_PUSH_DURATION_MS): EnterTransition {
        val clamped = durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        return slideInHorizontally(
            animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
            initialOffsetX = { fullWidth -> fullWidth }
        )
    }

    /** Subtle parallax shift to the left for the departing page (no blank/black flash). */
    fun pushExit(durationMs: Int = DEFAULT_PUSH_DURATION_MS): ExitTransition {
        val clamped = durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        return slideOutHorizontally(
            animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
            targetOffsetX = { fullWidth -> -(fullWidth * PARALLAX_EXIT_FRACTION).roundToInt() }
        ) + fadeOut(
            animationSpec = tween(durationMillis = clamped, easing = AlphaEasing),
            targetAlpha = 0.88f
        )
    }

    /** Reverse parallax return from the left when popping back to the previous page. */
    fun popEnter(durationMs: Int = DEFAULT_PUSH_DURATION_MS): EnterTransition {
        val clamped = durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        return slideInHorizontally(
            animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
            initialOffsetX = { fullWidth -> -(fullWidth * PARALLAX_EXIT_FRACTION).roundToInt() }
        ) + fadeIn(
            animationSpec = tween(durationMillis = clamped, easing = AlphaEasing),
            initialAlpha = 0.88f
        )
    }

    /** Left-to-right slide out when dismissing/returning from the current page. */
    fun popExit(durationMs: Int = DEFAULT_PUSH_DURATION_MS): ExitTransition {
        val clamped = durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        return slideOutHorizontally(
            animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
            targetOffsetX = { fullWidth -> fullWidth }
        )
    }

    /**
     * LiveStage -> LiveStage switches are driven by a live 1:1 vertical drag gesture inside
     * [com.example.ui.screens.LiveStageScreen]; skip horizontal slide for that route pair so
     * vertical swipes stay natural without sideways bounce.
     */
    fun shouldUseHorizontalTransitionForLiveStage(
        isLiveStageToLiveStage: Boolean
    ): Boolean = !isLiveStageToLiveStage

    /**
     * Seamless cross-fade when the host taps "Go LIVE" inside LiveSetupStudio and dissolves
     * directly into the newly created LiveStage over the matching purple-indigo base gradient.
     */
    fun setupToLiveStageEnter(durationMs: Int = 220): EnterTransition = fadeIn(
        animationSpec = tween(durationMillis = durationMs.coerceIn(140, MAX_DURATION_MS), easing = AlphaEasing),
        initialAlpha = 0.0f
    )

    fun setupToLiveStageExit(durationMs: Int = 220): ExitTransition = fadeOut(
        animationSpec = tween(durationMillis = durationMs.coerceIn(140, MAX_DURATION_MS), easing = AlphaEasing),
        targetAlpha = 0.0f
    )

    fun liveStageEnter(
        isLiveStageToLiveStage: Boolean,
        durationMs: Int = DEFAULT_PUSH_DURATION_MS,
        isFromSetup: Boolean = false
    ): EnterTransition = when {
        !shouldUseHorizontalTransitionForLiveStage(isLiveStageToLiveStage) -> EnterTransition.None
        isFromSetup -> setupToLiveStageEnter()
        else -> pushEnter(durationMs)
    }

    fun liveStageExit(
        isLiveStageToLiveStage: Boolean,
        durationMs: Int = DEFAULT_PUSH_DURATION_MS
    ): ExitTransition = if (shouldUseHorizontalTransitionForLiveStage(isLiveStageToLiveStage)) {
        pushExit(durationMs)
    } else {
        ExitTransition.None
    }

    fun liveStagePopEnter(
        isLiveStageToLiveStage: Boolean,
        durationMs: Int = DEFAULT_PUSH_DURATION_MS
    ): EnterTransition = if (shouldUseHorizontalTransitionForLiveStage(isLiveStageToLiveStage)) {
        popEnter(durationMs)
    } else {
        EnterTransition.None
    }

    fun liveStagePopExit(
        isLiveStageToLiveStage: Boolean,
        durationMs: Int = DEFAULT_PUSH_DURATION_MS
    ): ExitTransition = if (shouldUseHorizontalTransitionForLiveStage(isLiveStageToLiveStage)) {
        popExit(durationMs)
    } else {
        ExitTransition.None
    }

    /**
     * Computes horizontal directional slide [ContentTransform] for bottom-bar / navigation-rail
     * tab changes without flickering or black gaps.
     */
    fun <S> tabContentTransform(
        scope: AnimatedContentTransitionScope<S>,
        indexOf: (S) -> Int,
        durationMs: Int = DEFAULT_TAB_DURATION_MS
    ): ContentTransform {
        val clamped = durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        val direction = resolveTabDirection(
            fromIndex = indexOf(scope.initialState),
            toIndex = indexOf(scope.targetState)
        )
        return when (direction) {
            NavTransitionDirection.FORWARD -> {
                val enter = slideInHorizontally(
                    animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
                    initialOffsetX = { fullWidth -> (fullWidth * TAB_SLIDE_FRACTION).roundToInt() }
                ) + fadeIn(
                    animationSpec = tween(durationMillis = (clamped * 0.7f).roundToInt(), easing = AlphaEasing),
                    initialAlpha = 0.25f
                )
                val exit = slideOutHorizontally(
                    animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
                    targetOffsetX = { fullWidth -> -(fullWidth * TAB_SLIDE_FRACTION * 0.65f).roundToInt() }
                ) + fadeOut(
                    animationSpec = tween(durationMillis = (clamped * 0.7f).roundToInt(), easing = AlphaEasing),
                    targetAlpha = 0.15f
                )
                enter togetherWith exit
            }
            NavTransitionDirection.BACKWARD -> {
                val enter = slideInHorizontally(
                    animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
                    initialOffsetX = { fullWidth -> -(fullWidth * TAB_SLIDE_FRACTION).roundToInt() }
                ) + fadeIn(
                    animationSpec = tween(durationMillis = (clamped * 0.7f).roundToInt(), easing = AlphaEasing),
                    initialAlpha = 0.25f
                )
                val exit = slideOutHorizontally(
                    animationSpec = tween(durationMillis = clamped, easing = NativeSlideEasing),
                    targetOffsetX = { fullWidth -> (fullWidth * TAB_SLIDE_FRACTION * 0.65f).roundToInt() }
                ) + fadeOut(
                    animationSpec = tween(durationMillis = (clamped * 0.7f).roundToInt(), easing = AlphaEasing),
                    targetAlpha = 0.15f
                )
                enter togetherWith exit
            }
            NavTransitionDirection.NONE -> EnterTransition.None togetherWith ExitTransition.None
        }
    }
}

/**
 * Zero-delay duplicate-navigation guard: the first tap always executes immediately (0 ms delay),
 * distinct destination routes always execute immediately, and repeated identical route taps
 * inside [windowMs] are dropped so rapid double-taps cannot push duplicate backstack entries.
 */
class RapidNavigationGuard(
    private val windowMs: Long = DEFAULT_WINDOW_MS
) {
    private var lastRoute: Any? = null
    private var lastAcceptedAtMs: Long = Long.MIN_VALUE

    fun shouldAllow(route: Any, nowMs: Long): Boolean {
        val elapsed = if (lastAcceptedAtMs == Long.MIN_VALUE) Long.MAX_VALUE else nowMs - lastAcceptedAtMs
        if (route == lastRoute && elapsed in 0 until windowMs) {
            return false
        }
        lastRoute = route
        lastAcceptedAtMs = nowMs
        return true
    }

    fun reset() {
        lastRoute = null
        lastAcceptedAtMs = Long.MIN_VALUE
    }

    companion object {
        const val DEFAULT_WINDOW_MS = 320L
    }
}

