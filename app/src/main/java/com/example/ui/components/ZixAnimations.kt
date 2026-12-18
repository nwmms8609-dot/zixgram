package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Indication
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Animation language copied from the reference screen recording of the
 * original Telegram Android client (light theme, RTL):
 *
 *  - Forward navigation: the incoming screen slides in from the side
 *    (from the left in RTL) over ~280ms with a strong decelerate curve,
 *    while the outgoing screen drifts a quarter of its width the other
 *    way and dims slightly (parallax + scrim feel).
 *  - Back navigation is the exact mirror.
 *  - Bottom sheets / menus rise from the bottom with a soft spring and
 *    the backdrop dims gradually.
 *  - Small popups (reactions, long-press menus, scroll-to-bottom FAB)
 *    scale + fade in fast (~150ms) from their anchor.
 *  - Row presses use a soft grey ripple, no scale.
 *
 * Everything here is transform/alpha only, so list scrolling stays smooth.
 */
object ZixAnim {
    /** Telegram's decelerate interpolator approximation. */
    val Decelerate: Easing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)

    /** Slightly snappier curve Telegram uses for sheets and menus. */
    val SheetEasing: Easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1.0f)

    const val ScreenDurationMs = 280
    const val TabDurationMs = 180
    const val SheetDurationMs = 300
    const val PopupDurationMs = 160

    fun <T> screenTween() = tween<T>(ScreenDurationMs, easing = Decelerate)
    fun <T> tabTween() = tween<T>(TabDurationMs, easing = Decelerate)
    fun <T> popupTween() = tween<T>(PopupDurationMs, easing = Decelerate)

    val sheetSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    /**
     * Forward (push) enter: full slide-in from the left in RTL
     * (negative offset), no fade — Telegram keeps the incoming screen
     * fully opaque and lets the edge shadow separate it.
     */
    fun pushEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else slideInHorizontally(screenTween()) { -it }

    /** Forward (push) exit: parallax drift right by 1/4 + slight dim. */
    fun pushExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else slideOutHorizontally(screenTween()) { it / 4 } +
            fadeOut(tween(ScreenDurationMs, easing = Decelerate), targetAlpha = 0.65f)

    /** Back (pop) enter: previous screen returns from its parallax spot. */
    fun popEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else slideInHorizontally(screenTween()) { it / 4 } +
            fadeIn(tween(ScreenDurationMs, easing = Decelerate), initialAlpha = 0.65f)

    /** Back (pop) exit: current screen slides back out to the left. */
    fun popExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else slideOutHorizontally(screenTween()) { -it }

    /** Bottom-tab switch: gentle fade + tiny scale, no full slide. */
    fun tabEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else fadeIn(tabTween()) + scaleIn(tabTween(), initialScale = 0.985f)

    fun tabExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else fadeOut(tween(TabDurationMs * 2 / 3, easing = Decelerate))

    /** Sheet / bottom panel rising from the bottom edge. */
    fun sheetEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else slideInVertically(tween(SheetDurationMs, easing = SheetEasing)) { it } +
            fadeIn(tween(SheetDurationMs / 2, easing = Decelerate))

    fun sheetExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else slideOutVertically(tween(SheetDurationMs * 3 / 4, easing = SheetEasing)) { it } +
            fadeOut(tween(SheetDurationMs / 2, easing = Decelerate))

    /** Anchored popup: reactions bar, long-press menu, FAB. */
    fun popupEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else scaleIn(popupTween(), initialScale = 0.8f) + fadeIn(popupTween())

    fun popupExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else scaleOut(popupTween(), targetScale = 0.85f) + fadeOut(popupTween())

    /** New message bubble arriving at the bottom of the chat. */
    fun messageEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else slideInVertically(tween(220, easing = Decelerate)) { it / 2 } +
            fadeIn(tween(180, easing = Decelerate))
}

/**
 * Soft grey press ripple like Telegram rows (bounded to the row shape).
 * Use with clickable/combinedClickable instead of indication = null.
 */
@Composable
fun zixRipple(color: Color = Color.White.copy(alpha = 0.08f)): Indication =
    ripple(bounded = true, color = color)
