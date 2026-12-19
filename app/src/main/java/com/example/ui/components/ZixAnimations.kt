package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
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
 *    fully opaque, while the outgoing screen drifts a quarter of its
 *    width the other way (parallax). Neither screen ever fades, so two
 *    screens' text can never show through each other.
 *  - Back navigation is the exact mirror.
 *  - Bottom-tab switches are instant, like Telegram: the new tab
 *    replaces the old one in the same frame, no crossfade/scale of
 *    full screens (that made both tabs visible, translucent, at once).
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

    /**
     * iOS springs, converted from SwiftUI response/dampingFraction
     * (stiffness = (2pi/response)^2, dampingRatio = dampingFraction).
     * All Float specs: drive Animatable<Float> progress/scale/offset
     * with them and retarget mid-flight so velocity is preserved —
     * never restart a tween. One clock per morph: geometry, material
     * and content share the same spring.
     */
    /** Menu/popover morphing open out of its source (response 0.5). */
    val menuOpen: SpringSpec<Float> = spring(dampingRatio = 0.82f, stiffness = 158f)

    /** Menu/popover shrinking back into its source (response 0.35). */
    val menuClose: SpringSpec<Float> = spring(dampingRatio = 0.95f, stiffness = 322f)

    /** Sheet present / detent change (response 0.45). Seed it with
     *  the release velocity when a drag ends in a fling. */
    val sheet: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 195f)

    /** Sheet dismiss: critically damped, no bounce (response 0.4). */
    val sheetDismiss: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 247f)

    /** Search island expanding into a field and back (response 0.4). */
    val searchMorph: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 247f)

    /** Tab lens following the finger: tight, no overshoot. Retarget
     *  on every move event, keeping velocity. */
    val tabDrag: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1000f)

    /** Tab lens jelly squash, horizontal (bouncier than vertical). */
    val tabScaleX: SpringSpec<Float> = spring(
        dampingRatio = 0.6f, stiffness = 250f, visibilityThreshold = 0.001f
    )

    /** Tab lens jelly squash, vertical. */
    val tabScaleY: SpringSpec<Float> = spring(
        dampingRatio = 0.7f, stiffness = 250f, visibilityThreshold = 0.001f
    )

    /** Glass button press: inflates toward 1.04 with one bounce. */
    val pressDown: SpringSpec<Float> = spring(
        dampingRatio = 0.55f, stiffness = 650f, visibilityThreshold = 0.001f
    )

    /** Glass button release: calm settle back to 1.0. */
    val pressUp: SpringSpec<Float> = spring(
        dampingRatio = 0.9f, stiffness = 450f, visibilityThreshold = 0.001f
    )

    /** Kept for existing callers; now the iOS sheet spring. */
    val sheetSpring: SpringSpec<Float> = sheet

    /**
     * Forward (push) enter: full slide-in from the left in RTL
     * (negative offset), no fade — Telegram keeps the incoming screen
     * fully opaque and lets the edge shadow separate it.
     */
    fun pushEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        // Liquid-glass depth: the incoming opaque screen slides in and
        // settles from a slight scale, like a glass sheet coming
        // forward. No fade — screens never show through each other.
        else slideInHorizontally(screenTween()) { -it } +
            scaleIn(screenTween(), initialScale = 0.97f)

    /**
     * Forward (push) exit: parallax drift right by 1/4, stays fully
     * opaque — the incoming opaque screen covering it is the only
     * separation, no fade (a faded screen's text mixes with the new one).
     */
    fun pushExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else slideOutHorizontally(screenTween()) { it / 4 } +
            scaleOut(screenTween(), targetScale = 0.98f)

    /** Back (pop) enter: previous screen returns from its parallax spot, opaque. */
    fun popEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else slideInHorizontally(screenTween()) { it / 4 } +
            scaleIn(screenTween(), initialScale = 0.98f)

    /** Back (pop) exit: current screen slides back out to the left. */
    fun popExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else slideOutHorizontally(screenTween()) { -it } +
            scaleOut(screenTween(), targetScale = 0.97f)

    /**
     * Bottom-tab switch: instant swap, exactly like Telegram. No fade,
     * no scale — with any enter/exit animation AnimatedContent keeps
     * both full screens composed together and their text overlaps
     * translucently. [enabled] is accepted for call-site compatibility;
     * tabs swap immediately either way. (TabDurationMs stays for the
     * small in-screen animations that still use it.)
     */
    fun tabEnter(enabled: Boolean): EnterTransition = EnterTransition.None

    fun tabExit(enabled: Boolean): ExitTransition = ExitTransition.None

    /**
     * Sheet / bottom panel rising from the bottom edge on the iOS
     * sheet spring. The slide animates IntOffset, so it uses the
     * same damping/stiffness as [sheet] in an IntOffset spec; the
     * fade runs on [sheet] itself — one clock for both.
     */
    fun sheetEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else slideInVertically(spring(dampingRatio = 0.85f, stiffness = 195f)) { it } +
            fadeIn(sheet)

    fun sheetExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else slideOutVertically(spring(dampingRatio = 1.0f, stiffness = 247f)) { it } +
            fadeOut(sheetDismiss)

    /**
     * Anchored popup: reactions bar, long-press menu, FAB. Morphs
     * open on [menuOpen] and shrinks back on [menuClose], like an
     * iOS menu growing out of its source.
     */
    fun popupEnter(enabled: Boolean): EnterTransition =
        if (!enabled) EnterTransition.None
        else scaleIn(menuOpen, initialScale = 0.8f) + fadeIn(menuOpen)

    fun popupExit(enabled: Boolean): ExitTransition =
        if (!enabled) ExitTransition.None
        else scaleOut(menuClose, targetScale = 0.85f) + fadeOut(menuClose)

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
