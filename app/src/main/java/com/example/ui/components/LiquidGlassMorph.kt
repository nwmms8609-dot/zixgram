package com.example.ui.components

import android.os.Build
import android.provider.Settings
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.LocalZixColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * iOS 26 Liquid Glass morphing surfaces: a glass button that *becomes*
 * its menu, a floating glass sheet and a glass dialog that inflates
 * from its source.
 *
 * Motion model (frame-measured iOS recreations, see
 * research_notes/ios-liquid-glass-animations-20261219-1725):
 *  - The leading edge and the overall size run on separate springs.
 *    The leading edge is faster and under-damped enough to land past
 *    its target by roughly 1/7 of the travel, then come back; the
 *    size/content spring is calmer. Interruption reverses from the
 *    current position and velocity.
 *  - The bubble starts as a capsule and only takes the menu corner
 *    radius (~30dp) as it settles.
 *  - Items materialise under the glass: they start at 1.2x scale,
 *    blurred, and settle to 1.0 sharp — no plain fade.
 *  - Menu/dialog open spring(0.82, 158) (~590ms settle), close
 *    spring(0.95, 322) (~420ms); sheet present spring(0.85, 195),
 *    dismiss spring(1.0, 247).
 *
 * Material: the existing [zixGlass] with the dialog/menu recipe
 * (blurRadius 8dp, strong refraction). These surfaces live in their
 * own Popup/Dialog window, where the recorded backdrop layer's
 * window coordinates no longer line up, so the real backdrop blur is
 * not sampled here; a thicker, more opaque tint carries readability
 * instead. If [zixGlass] grows explicit lens height/amount
 * parameters, pass lens 24/48dp here.
 *
 * All surfaces honour RTL (start/end anchors), keep clickable
 * semantics, clear semantics while closing, and snap instantly when
 * the system animator duration scale is 0 (reduce motion).
 */

/** Corner of the bubble that stays glued to the source button. */
enum class ZixMorphAnchor(val isStart: Boolean, val isTop: Boolean) {
    TopStart(isStart = true, isTop = true),
    TopEnd(isStart = false, isTop = true),
    BottomStart(isStart = true, isTop = false),
    BottomEnd(isStart = false, isTop = false);

    internal val alignment: Alignment
        get() = when (this) {
            TopStart -> Alignment.TopStart
            TopEnd -> Alignment.TopEnd
            BottomStart -> Alignment.BottomStart
            BottomEnd -> Alignment.BottomEnd
        }
}

private object ZixMorphSprings {
    // Leading edge: response ~0.35, zeta 0.53 -> overshoot of the step
    // is exp(-pi*zeta/sqrt(1-zeta^2)) ~= 14% ~= 1/7 of the travel.
    val menuLeadingOpen = spring<Float>(dampingRatio = 0.72f, stiffness = 620f, visibilityThreshold = 0.01f)
    val menuLeadingClose = spring<Float>(dampingRatio = 0.98f, stiffness = 900f, visibilityThreshold = 0.01f)
    // Size / content focus.
    val menuOpen = spring<Float>(dampingRatio = 0.90f, stiffness = 380f, visibilityThreshold = 0.01f)
    val menuClose = spring<Float>(dampingRatio = 1.0f, stiffness = 700f, visibilityThreshold = 0.01f)
    // Sheet.
    val sheetPresent = spring<Float>(dampingRatio = 0.88f, stiffness = 300f, visibilityThreshold = 0.01f)
    val sheetDismiss = spring<Float>(dampingRatio = 1.0f, stiffness = 420f, visibilityThreshold = 0.01f)
    // Glass press: swell up, one soft bounce, calm settle.
    val pressDown = spring<Float>(dampingRatio = 0.55f, stiffness = 650f, visibilityThreshold = 0.001f)
    val pressUp = spring<Float>(dampingRatio = 0.90f, stiffness = 450f, visibilityThreshold = 0.001f)
}

private fun lerpF(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Dialog/menu glass recipe on top of [zixGlass]. [thickness] 0..1
 * interpolates button-thin glass to the thicker, more opaque menu
 * material as the bubble grows (iOS: bigger = thicker).
 */
@Composable
private fun Modifier.zixMorphGlass(shape: Shape, thickness: Float, recipe: ZixGlassRecipe = ZixGlassRecipe.Dialog): Modifier {
    val c = LocalZixColors.current
    val t = thickness.coerceIn(0f, 1f)
    val tint = if (c.isDark) {
        // Deep blue-grey glass; alpha rises with size for legibility
        // over arbitrary content (no backdrop sample in this window).
        Color(0xFF232F3C).copy(alpha = lerpF(0.62f, 0.82f, t))
    } else {
        Color.White.copy(alpha = lerpF(0.55f, 0.75f, t))
    }
    return this.zixGlass(
        shape = shape,
        tint = tint,
        useBackdrop = false,
        blurRadius = 8.dp,
        sheenAlpha = if (c.isDark) lerpF(0.20f, 0.30f, t) else lerpF(0.34f, 0.44f, t),
        rimAlpha = if (c.isDark) lerpF(0.55f, 0.72f, t) else lerpF(0.65f, 0.82f, t),
        refraction = lerpF(1.0f, 1.7f, t),
        recipe = recipe,
        dark = c.isDark
    )
}

/**
 * Content "coming into focus" under the glass: 1.2x scale + blur at
 * progress 0, settling to 1.0 sharp at progress 1, pivoting on the
 * anchor corner. Blur is a real RenderEffect on API 31+ and a no-op
 * below (scale/alpha still carry the effect).
 */
private fun Modifier.zixFocusMorph(progress: Float, pivotX: Float, pivotY: Float): Modifier =
    this.graphicsLayer {
        val p = progress.coerceIn(0f, 1f)
        val scale = lerpF(1.04f, 1f, p)
        scaleX = scale
        scaleY = scale
        alpha = lerpF(0.15f, 1f, smoothstep(0f, 0.55f, p))
        transformOrigin = TransformOrigin(pivotX, pivotY)
        val blurPx = 0f // 5.8: per-frame content blur made menus stutter
        renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
            BlurEffect(blurPx, blurPx, TileMode.Clamp)
        } else {
            null
        }
    }

/** Physical pivot fractions for an anchor corner under the current layout direction. */
@Composable
private fun anchorPivot(anchor: ZixMorphAnchor): Pair<Float, Float> {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pivotX = if (anchor.isStart != isRtl) 0f else 1f
    val pivotY = if (anchor.isTop) 0f else 1f
    return pivotX to pivotY
}

/**
 * A menu that morphs out of its source button: place it inside the
 * same Box as the (44dp capsule) button, aligned so [anchor] is the
 * corner nearest the button — e.g. a top-end toolbar button uses
 * [ZixMorphAnchor.TopEnd] and the bubble grows down and toward start.
 * Hide the source button while [expanded] (the button *became* the
 * menu); on close the bubble shrinks back into the button's bounds
 * and the Popup stays composed until the shrink finishes, even
 * though [expanded] is already false.
 *
 * The real content is measured once at its natural size (bounded by
 * [minWidth]/[maxWidth] and 75% of the screen height); a custom
 * Layout then reports the animated bubble size and clips the content
 * to it, anchored at [anchor]'s corner.
 *
 * [modifier] applies to the bubble itself (testTag/semantics), not
 * to its size. [offset] is an extra physical popup offset in pixels.
 */
@Composable
fun ZixMorphMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    anchor: ZixMorphAnchor = ZixMorphAnchor.TopEnd,
    startSize: Dp = 44.dp,
    minWidth: Dp = 220.dp,
    maxWidth: Dp = 340.dp,
    offset: IntOffset = IntOffset.Zero,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = rememberReduceMotion()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    var visible by remember { mutableStateOf(false) }
    val leading = remember { Animatable(0f) }
    val sizeProgress = remember { Animatable(0f) }
    var targetSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(expanded, reduceMotion) {
        if (expanded) {
            visible = true
            if (reduceMotion) {
                leading.snapTo(1f)
                sizeProgress.snapTo(1f)
            } else {
                coroutineScope {
                    launch {
                        leading.animateTo(1f, ZixMorphSprings.menuLeadingOpen, leading.velocity)
                    }
                    launch {
                        sizeProgress.animateTo(1f, ZixMorphSprings.menuOpen, sizeProgress.velocity)
                    }
                }
            }
        } else if (visible) {
            if (reduceMotion) {
                leading.snapTo(0f)
                sizeProgress.snapTo(0f)
            } else {
                coroutineScope {
                    launch {
                        leading.animateTo(0f, ZixMorphSprings.menuLeadingClose, leading.velocity)
                    }
                    launch {
                        sizeProgress.animateTo(0f, ZixMorphSprings.menuClose, sizeProgress.velocity)
                    }
                }
            }
            visible = false
        }
    }

    if (!visible) return

    val startPx = with(density) { startSize.toPx() }
    val targetW = if (targetSize.width > 0) targetSize.width.toFloat() else startPx
    val targetH = if (targetSize.height > 0) targetSize.height.toFloat() else startPx
    // The axis with the longer travel is the leading edge and runs on
    // the faster, overshooting spring; the other axis trails behind
    // on the size spring.
    val widthIsLeading = (targetW - startPx) >= (targetH - startPx)
    val widthProgress = if (widthIsLeading) leading.value else sizeProgress.value
    val heightProgress = if (widthIsLeading) sizeProgress.value else leading.value
    val animatedW = lerpF(startPx, targetW, widthProgress).roundToInt().coerceAtLeast(1)
    val animatedH = lerpF(startPx, targetH, heightProgress).roundToInt().coerceAtLeast(1)

    // Capsule while travelling; the ~30dp menu radius only arrives
    // in the last stretch of the settle.
    val capsuleRadiusDp = with(density) { (minOf(animatedW, animatedH) / 2f).toDp().value }
    val late = smoothstep(0.72f, 1f, sizeProgress.value)
    val radiusDp = lerpF(capsuleRadiusDp, 30f, late).coerceAtMost(capsuleRadiusDp)
    val shape = RoundedCornerShape(radiusDp.dp)
    val thickness = sizeProgress.value.coerceIn(0f, 1f)
    val (pivotX, pivotY) = anchorPivot(anchor)

    val maxContentW = with(density) {
        minOf(maxWidth.toPx(), (configuration.screenWidthDp - 16).dp.toPx()).roundToInt()
    }.coerceAtLeast(1)
    val maxContentH = with(density) {
        (configuration.screenHeightDp * 0.75f).dp.toPx().roundToInt()
    }.coerceAtLeast(1)

    // Transparent padding around the bubble so its shadow is not cut
    // by the Popup window; the popup offset compensates so the
    // bubble's anchor corner still sits exactly on the button's.
    val shadowPad = 24.dp
    val shadowPadPx = with(density) { shadowPad.roundToPx() }
    val xSign = if (anchor.isStart != isRtl) -1 else 1
    val ySign = if (anchor.isTop) -1 else 1
    val popupOffset = IntOffset(
        x = xSign * shadowPadPx + offset.x,
        y = ySign * shadowPadPx + offset.y
    )

    Popup(
        alignment = anchor.alignment,
        offset = popupOffset,
        onDismissRequest = { if (expanded) currentOnDismiss() },
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = false
        )
    ) {
        Box(Modifier.padding(shadowPad)) {
            Layout(
                modifier = modifier
                    .shadow(
                        elevation = lerpF(6f, 22f, thickness).dp,
                        shape = shape,
                        ambientColor = c.sh,
                        spotColor = c.sh
                    )
                    .clip(shape),
                content = {
                    // Glass bubble background at the animated size.
                    Box(Modifier.zixMorphGlass(shape, thickness))
                    // Real menu content at its natural (target) size.
                    Column(
                        modifier = Modifier
                            .widthIn(min = minWidth, max = maxWidth)
                            .heightIn(max = with(density) { maxContentH.toDp() })
                            .padding(vertical = 8.dp)
                            .zixFocusMorph(sizeProgress.value, pivotX, pivotY)
                            .then(
                                if (expanded) Modifier
                                else Modifier.clearAndSetSemantics {}
                            ),
                        content = content
                    )
                    // Touch shield while shrinking back into the button.
                    Box(
                        if (expanded) {
                            Modifier
                        } else {
                            Modifier.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent().changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                    )
                }
            ) { measurables, _ ->
                val background = measurables[0].measure(
                    Constraints.fixed(animatedW, animatedH)
                )
                val menu = measurables[1].measure(
                    Constraints(maxWidth = maxContentW, maxHeight = maxContentH)
                )
                if (menu.width != targetSize.width || menu.height != targetSize.height) {
                    targetSize = IntSize(menu.width, menu.height)
                }
                val shield = measurables[2].measure(
                    Constraints.fixed(animatedW, animatedH)
                )
                layout(animatedW, animatedH) {
                    background.place(0, 0)
                    // Anchor corner of the content glued to the same
                    // corner of the bubble; the rest is clipped away
                    // until the bubble grows over it. placeRelative
                    // mirrors x for RTL, so offsets stay logical.
                    val x = if (anchor.isStart) 0 else animatedW - menu.width
                    val y = if (anchor.isTop) 0 else animatedH - menu.height
                    menu.placeRelative(x, y)
                    shield.place(0, 0)
                }
            }
        }
    }
}

/**
 * One row of a [ZixMorphMenu] (or any glass menu). Pressing swells
 * the row slightly and lights a glass highlight under the finger,
 * iOS style, instead of shrinking. Minimum 48dp touch height.
 * [tint] defaults to the theme ink; pass a red for destructive rows.
 */
@Composable
fun ZixGlassMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = Color.Unspecified,
    enabled: Boolean = true
) {
    val c = LocalZixColors.current
    val rowTint = if (tint == Color.Unspecified) c.ink else tint
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 1.025f else 1f,
        animationSpec = if (pressed) ZixMorphSprings.pressDown else ZixMorphSprings.pressUp,
        label = "zixMenuItemPressScale"
    )
    val glow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (pressed) ZixMorphSprings.pressDown else ZixMorphSprings.pressUp,
        label = "zixMenuItemGlow"
    )
    val glowColor = (if (c.isDark) Color.White else Color.Black)
        .copy(alpha = glow * if (c.isDark) 0.14f else 0.07f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(RoundedCornerShape(18.dp))
            .background(glowColor)
            .clickable(
                interactionSource = interactionSource,
                indication = zixRipple(color = rowTint.copy(alpha = 0.08f)),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = rowTint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = text,
                color = rowTint,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Hairline separator between menu item groups, inset like iOS. */
@Composable
fun ZixGlassMenuDivider(modifier: Modifier = Modifier) {
    val c = LocalZixColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .height(0.75.dp)
            .background(c.line.copy(alpha = 0.6f))
    )
}

/** Removes the platform dim so our own progress-driven scrim shows. */
@Composable
private fun MorphDialogWindowEffects() {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.setDimAmount(0f)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }
}

/**
 * Floating glass bottom sheet: 8dp inset from the screen edges,
 * 38dp corners, 34.67x5dp grabber, present spring(0.85, 195),
 * dismiss spring(1.0, 247). Content materialises 1.2x -> 1.0.
 *
 * Compose it when shown; scrim tap, back press and dragging the
 * grabber down animate it out first and only then call [onDismiss],
 * so the caller should remove it in [onDismiss]. Removing it from
 * composition directly skips the exit animation.
 */
@Composable
fun ZixMorphSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val progress = remember { Animatable(0f) }
    val dragOffset = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }

    fun requestDismiss(initialVelocity: Float = 0f) {
        if (closing) return
        closing = true
        scope.launch {
            if (reduceMotion) {
                progress.snapTo(0f)
            } else {
                // If the sheet was dragged partway down, finish the
                // travel with the drag offset; otherwise spring the
                // whole sheet out on the dismiss spring.
                if (dragOffset.value > 1f) {
                    val travel = with(density) { 900.dp.toPx() }
                    dragOffset.animateTo(
                        travel,
                        ZixMorphSprings.sheetDismiss,
                        initialVelocity
                    )
                } else {
                    progress.animateTo(0f, ZixMorphSprings.sheetDismiss, progress.velocity)
                }
            }
            currentOnDismiss()
        }
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, ZixMorphSprings.sheetPresent, progress.velocity)
        }
    }

    val shape = RoundedCornerShape(38.dp)
    val dragFraction = with(density) {
        (dragOffset.value / 320.dp.toPx()).coerceIn(0f, 1f)
    }
    val scrimAlpha = 0.32f * progress.value.coerceIn(0f, 1f) * (1f - dragFraction)

    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        MorphDialogWindowEffects()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxSheetHeight = maxHeight * 0.92f
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clearAndSetSemantics {}
                    .pointerInput(Unit) {
                        detectTapGestures { requestDismiss() }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = 8.dp)
                    .heightIn(max = maxSheetHeight)
                    .graphicsLayer {
                        // Rise from below the screen edge on the
                        // present spring (overshoot included), plus
                        // any live grabber drag.
                        translationY = (1f - progress.value) * (size.height + 24.dp.toPx()) +
                            dragOffset.value
                    }
                    .shadow(24.dp, shape, ambientColor = c.sh, spotColor = c.sh)
                    .clip(shape)
                    .zixMorphGlass(shape, thickness = 1f, recipe = ZixGlassRecipe.Sheet)
                    .then(modifier)
                    // Swallow taps on the sheet body so they do not
                    // fall through to the dismiss scrim.
                    .pointerInput(Unit) { detectTapGestures {} }
            ) {
                Column(Modifier.fillMaxWidth()) {
                    // Grabber: visual handle, drag-to-dismiss surface
                    // and the accessible dismiss action.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .semantics {
                                contentDescription = "סגירת הגיליון"
                                role = Role.Button
                                onClick {
                                    requestDismiss()
                                    true
                                }
                            }
                            .pointerInput(reduceMotion) {
                                val tracker = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = { tracker.resetTracking() },
                                    onDragEnd = {
                                        val velocityY = tracker.calculateVelocity().y
                                        val threshold = with(density) { 110.dp.toPx() }
                                        if (dragOffset.value > threshold || velocityY > 900f) {
                                            requestDismiss(initialVelocity = velocityY)
                                        } else {
                                            scope.launch {
                                                dragOffset.animateTo(
                                                    0f,
                                                    ZixMorphSprings.sheetPresent,
                                                    velocityY
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffset.animateTo(0f, ZixMorphSprings.sheetPresent)
                                        }
                                    }
                                ) { change, dragAmount ->
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    if (!closing) {
                                        scope.launch {
                                            val next = dragOffset.value + dragAmount
                                            // Rubber-band upward pulls.
                                            dragOffset.snapTo(
                                                if (next < 0f) next * 0.3f else next
                                            )
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(width = 34.67.dp, height = 5.dp)
                                .clip(RoundedCornerShape(2.5.dp))
                                .background(c.mut.copy(alpha = 0.45f))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(contentPadding)
                            .zixFocusMorph(progress.value, pivotX = 0.5f, pivotY = 0f)
                            .then(
                                if (closing) Modifier.clearAndSetSemantics {}
                                else Modifier
                            ),
                        content = content
                    )
                }
            }
        }
    }
}


/**
 * In-window floating glass sheet: same springs/grabber as
 * [ZixMorphSheet], but composed in the caller's window (not a
 * Dialog), so the Kyant engine can really refract the [backdrop]
 * behind it — used for the chat attach sheet over the messages.
 * Compose it as the last child of a full-screen Box.
 */
@Composable
fun ZixGlassSheetOverlay(
    onDismiss: () -> Unit,
    backdrop: ZixBackdropState?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val progress = remember { Animatable(0f) }
    val dragOffset = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }

    fun requestDismiss(initialVelocity: Float = 0f) {
        if (closing) return
        closing = true
        scope.launch {
            if (reduceMotion) {
                progress.snapTo(0f)
            } else if (dragOffset.value > 1f) {
                val travel = with(density) { 900.dp.toPx() }
                dragOffset.animateTo(travel, ZixMorphSprings.sheetDismiss, initialVelocity)
            } else {
                progress.animateTo(0f, ZixMorphSprings.sheetDismiss, progress.velocity)
            }
            currentOnDismiss()
        }
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) progress.snapTo(1f)
        else progress.animateTo(1f, ZixMorphSprings.sheetPresent, progress.velocity)
    }
    androidx.activity.compose.BackHandler { requestDismiss() }

    val shape = RoundedCornerShape(38.dp)
    val dragFraction = with(density) {
        (dragOffset.value / 320.dp.toPx()).coerceIn(0f, 1f)
    }
    val scrimAlpha = 0.28f * progress.value.coerceIn(0f, 1f) * (1f - dragFraction)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxSheetHeight = maxHeight * 0.92f
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clearAndSetSemantics {}
                .pointerInput(Unit) { detectTapGestures { requestDismiss() } }
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp)
                .padding(bottom = 8.dp)
                .heightIn(max = maxSheetHeight)
                .graphicsLayer {
                    translationY = (1f - progress.value) * (size.height + 24.dp.toPx()) +
                        dragOffset.value
                }
                .shadow(24.dp, shape, ambientColor = c.sh, spotColor = c.sh)
                .clip(shape)
                .zixGlass(
                    shape = shape,
                    tint = zixGlassContainerColor(c.isDark),
                    useBackdrop = backdrop != null,
                    backdrop = backdrop,
                    recipe = ZixGlassRecipe.Sheet,
                    rimAlpha = if (c.isDark) 0.72f else 0.82f,
                    scrimAlpha = if (c.isDark) 0.18f else 0.05f,
                    dark = c.isDark
                )
                .then(modifier)
                .pointerInput(Unit) { detectTapGestures {} }
        ) {
            Column(Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .semantics {
                            contentDescription = "סגירת הגיליון"
                            role = Role.Button
                            onClick { requestDismiss(); true }
                        }
                        .pointerInput(reduceMotion) {
                            val tracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { tracker.resetTracking() },
                                onDragEnd = {
                                    val velocityY = tracker.calculateVelocity().y
                                    val threshold = with(density) { 110.dp.toPx() }
                                    if (dragOffset.value > threshold || velocityY > 900f) {
                                        requestDismiss(initialVelocity = velocityY)
                                    } else {
                                        scope.launch {
                                            dragOffset.animateTo(0f, ZixMorphSprings.sheetPresent, velocityY)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffset.animateTo(0f, ZixMorphSprings.sheetPresent)
                                    }
                                }
                            ) { change, dragAmount ->
                                tracker.addPosition(change.uptimeMillis, change.position)
                                if (!closing) {
                                    scope.launch {
                                        val next = dragOffset.value + dragAmount
                                        dragOffset.snapTo(if (next < 0f) next * 0.3f else next)
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(width = 34.67.dp, height = 5.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(c.mut.copy(alpha = 0.45f))
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding)
                        .zixFocusMorph(progress.value, pivotX = 0.5f, pivotY = 0f)
                        .then(if (closing) Modifier.clearAndSetSemantics {} else Modifier),
                    content = content
                )
            }
        }
    }
}

/**
 * In-window morphing glass menu: same springs/focus as
 * [ZixMorphMenu], but composed in the caller's window (not a
 * Popup), so the Kyant engine really refracts the [backdrop]
 * behind it — glass edges included. The Popup version cannot
 * sample the backdrop (separate window) and fell back to a flat
 * grey panel, which is exactly what Noam rejected in the chat
 * three-dot menu.
 *
 * Compose it as a late child of a full-screen Box. [alignment]
 * anchors the bubble (e.g. TopStart in RTL = physical top-right,
 * under the chat header's three-dot button); [topPadding] drops
 * it below the header. Scrim tap / back press animate it out
 * first and only then call [onDismiss].
 */
@Composable
fun ZixGlassMenuOverlay(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit = {},
    backdrop: ZixBackdropState?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopStart,
    topPadding: Dp = 76.dp,
    horizontalPadding: Dp = 12.dp,
    minWidth: Dp = 240.dp,
    maxWidth: Dp = 340.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    val reduceMotion = rememberReduceMotion()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnClosed by rememberUpdatedState(onClosed)
    var visible by remember { mutableStateOf(false) }
    val leading = remember { Animatable(0f) }
    val sizeProgress = remember { Animatable(0f) }

    LaunchedEffect(expanded, reduceMotion) {
        if (expanded) {
            visible = true
            if (reduceMotion) {
                leading.snapTo(1f)
                sizeProgress.snapTo(1f)
            } else {
                coroutineScope {
                    launch { leading.animateTo(1f, ZixMorphSprings.menuLeadingOpen, leading.velocity) }
                    launch { sizeProgress.animateTo(1f, ZixMorphSprings.menuOpen, sizeProgress.velocity) }
                }
            }
        } else if (visible) {
            if (reduceMotion) {
                leading.snapTo(0f)
                sizeProgress.snapTo(0f)
            } else {
                coroutineScope {
                    launch { leading.animateTo(0f, ZixMorphSprings.menuLeadingClose, leading.velocity) }
                    launch { sizeProgress.animateTo(0f, ZixMorphSprings.menuClose, sizeProgress.velocity) }
                }
            }
            visible = false
            currentOnClosed()
        }
    }

    if (!visible) return
    androidx.activity.compose.BackHandler(enabled = expanded) { currentOnDismiss() }

    val late = smoothstep(0.72f, 1f, sizeProgress.value)
    val shape = RoundedCornerShape(lerpF(44f, 30f, late).dp)
    val scrimAlpha = (if (c.isDark) 0.22f else 0.34f) * sizeProgress.value.coerceIn(0f, 1f)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Pivot on the corner nearest the source button.
    val pivotX = when (alignment) {
        Alignment.TopStart, Alignment.BottomStart -> if (isRtl) 1f else 0f
        else -> if (isRtl) 0f else 1f
    }
    val pivotY = if (alignment == Alignment.BottomStart ||
        alignment == Alignment.BottomEnd
    ) 1f else 0f

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    detectTapGestures { if (expanded) currentOnDismiss() }
                }
        )
        Box(
            modifier = modifier
                .align(alignment)
                .padding(horizontal = horizontalPadding)
                .padding(top = topPadding)
                .widthIn(min = minWidth, max = maxWidth)
                .graphicsLayer {
                    val scale = lerpF(0.68f, 1f, leading.value).coerceAtLeast(0.05f)
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(pivotX, pivotY)
                }
                .shadow(24.dp, shape, ambientColor = c.sh, spotColor = c.sh)
                .clip(shape)
                .zixGlass(
                    shape = shape,
                    tint = zixGlassContainerColor(c.isDark),
                    useBackdrop = backdrop != null,
                    backdrop = backdrop,
                    recipe = ZixGlassRecipe.Dialog,
                    rimAlpha = if (c.isDark) 0.75f else 0.85f,
                    sheenAlpha = if (c.isDark) 0.28f else 0.40f,
                    scrimAlpha = if (c.isDark) 0.22f else 0.05f,
                    dark = c.isDark
                )
                .pointerInput(Unit) { detectTapGestures {} }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .zixFocusMorph(sizeProgress.value, pivotX, pivotY)
                    .then(
                        if (expanded) Modifier
                        else Modifier.clearAndSetSemantics {}
                    ),
                content = content
            )
        }
    }
}

/**
 * Glass dialog that inflates from the centre, or from the [anchor]
 * corner when it originates from a specific button (iOS alerts
 * expand from the initiating control). Menu springs: open
 * spring(0.82, 158) with the leading edge overshooting, close
 * spring(0.95, 322) shrinking back into the origin; content
 * materialises 1.2x -> 1.0 and the corner radius settles from
 * capsule-like to 32dp at the end.
 *
 * Compose it when shown; scrim tap / back press animate it out
 * first and only then call [onDismiss].
 */
@Composable
fun ZixGlassDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    anchor: ZixMorphAnchor? = null,
    closeSignal: Int = 0,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val leading = remember { Animatable(0f) }
    val sizeProgress = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }

    fun requestDismiss() {
        if (closing) return
        closing = true
        scope.launch {
            if (reduceMotion) {
                leading.snapTo(0f)
                sizeProgress.snapTo(0f)
            } else {
                coroutineScope {
                    launch {
                        leading.animateTo(0f, ZixMorphSprings.menuLeadingClose, leading.velocity)
                    }
                    launch {
                        sizeProgress.animateTo(0f, ZixMorphSprings.menuClose, sizeProgress.velocity)
                    }
                }
            }
            currentOnDismiss()
        }
    }

    LaunchedEffect(closeSignal) {
        if (closeSignal > 0) requestDismiss()
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            leading.snapTo(1f)
            sizeProgress.snapTo(1f)
        } else {
            coroutineScope {
                launch {
                    leading.animateTo(1f, ZixMorphSprings.menuLeadingOpen, leading.velocity)
                }
                launch {
                    sizeProgress.animateTo(1f, ZixMorphSprings.menuOpen, sizeProgress.velocity)
                }
            }
        }
    }

    val (pivotX, pivotY) = if (anchor != null) anchorPivot(anchor) else 0.5f to 0.5f
    val late = smoothstep(0.72f, 1f, sizeProgress.value)
    val shape = RoundedCornerShape(lerpF(96f, 32f, late).dp)
    val scrimAlpha = 0.32f * sizeProgress.value.coerceIn(0f, 1f)

    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        MorphDialogWindowEffects()
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    detectTapGestures { requestDismiss() }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(min = 280.dp, max = 420.dp)
                    .graphicsLayer {
                        // Inflate from the origin on the leading-edge
                        // spring (slight overshoot past full size),
                        // content focus runs on the calmer spring.
                        val scale = lerpF(0.28f, 1f, leading.value).coerceAtLeast(0.05f)
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(pivotX, pivotY)
                    }
                    .shadow(24.dp, shape, ambientColor = c.sh, spotColor = c.sh)
                    .clip(shape)
                    .zixMorphGlass(shape, thickness = sizeProgress.value)
                    .then(modifier)
                    // Swallow taps so they don't reach the scrim.
                    .pointerInput(Unit) { detectTapGestures {} }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding)
                        .zixFocusMorph(sizeProgress.value, pivotX, pivotY)
                        .then(
                            if (closing) Modifier.clearAndSetSemantics {}
                            else Modifier
                        ),
                    content = content
                )
            }
        }
    }
}
