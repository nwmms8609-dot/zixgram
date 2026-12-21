package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ZixTab
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixDangerRedLight
import kotlin.math.roundToInt

/**
 * Zix liquid-glass design system: every tappable surface in the app
 * built from the one material ([zixGlass] in LiquidGlassCore.kt) and
 * the one press behaviour — the glass *inflates* under the finger
 * (1.04–1.10 depending on size, spring damping 0.6–0.8), brightens
 * from the fingertip, its rim lights up and the lens fringes
 * (chromatic aberration) while held. Nothing here wraps a Material
 * Button/Slider/Switch; the only Material pieces are Icon/Text.
 *
 * Tuning comes from [LocalZixGlassSettings] (defined in
 * LiquidGlassCore.kt, provided by the app root from
 * ZixPrefsState.glass*): intensity/refraction/blur/rim multipliers,
 * Clear variant and Performance mode are all honoured inside
 * [zixGlass] itself, so these components need no settings plumbing.
 *
 * Floating components sample the real backdrop when a
 * [LocalZixBackdrop] is provided (or [backdrop] is passed
 * explicitly); without one the flat tint + rim carry the material,
 * so every component is safe to drop into a scrolling list.
 * Touch targets are at least 44dp everywhere.
 */

/** Visual flavour of a glass button / FAB. */
enum class ZixGlassButtonStyle {
    /** Neutral glass, ink-coloured label. */
    Regular,

    /** Accent-tinted glass (iOS "prominent"), white label. */
    Accent,

    /** Red-tinted glass for destructive actions, white label. */
    Destructive,

    /** Extra-clear glass for use over media; pair with Clear settings. */
    Clear
}

/**
 * The shared press: inflate to [pressedScale] on a bouncy spring
 * (damping 0.7), settle back on a calmer one (0.8), with a soft
 * radial brightening centred on the fingertip that freezes where
 * the finger lifted. Read in the layer/draw phase only, so pressing
 * never recomposes the content.
 */
@Composable
private fun Modifier.zixGlassPressInflate(
    interactionSource: MutableInteractionSource,
    pressedScale: Float
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    var pressPosition by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                pressPosition = interaction.pressPosition
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.7f, stiffness = 550f)
        } else {
            spring(dampingRatio = 0.8f, stiffness = 420f)
        },
        label = "zixGlassPressScale"
    )
    val glow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.65f, stiffness = 700f)
        } else {
            spring(dampingRatio = 0.8f, stiffness = 380f)
        },
        label = "zixGlassPressGlow"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (glow > 0.01f) {
                val centre = pressPosition ?: center
                val radius = maxOf(size.width, size.height) * 0.85f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f * glow),
                            Color.White.copy(alpha = 0.08f * glow),
                            Color.Transparent
                        ),
                        center = centre,
                        radius = radius
                    ),
                    radius = radius,
                    center = centre
                )
            }
        }
}

/** Tint for a [ZixGlassButtonStyle] under the current theme. */
@Composable
private fun zixGlassTint(style: ZixGlassButtonStyle, useBackdrop: Boolean): Color {
    val c = LocalZixColors.current
    return when (style) {
        ZixGlassButtonStyle.Accent -> c.ac.copy(alpha = 0.82f)
        // White label on this fill: the bright red is ~4:1 before
        // the 0.85 alpha lightens it further, so light mode uses
        // the darker readable red.
        ZixGlassButtonStyle.Destructive ->
            (if (c.isDark) ZixDangerRed else ZixDangerRedLight).copy(alpha = 0.92f)
        ZixGlassButtonStyle.Clear -> zixGlassContainerColor(c.isDark)
            .copy(alpha = 0.22f)
        ZixGlassButtonStyle.Regular -> when {
            useBackdrop -> zixGlassContainerColor(c.isDark)
            c.isDark -> c.card.copy(alpha = 0.55f)
            else -> Color.White.copy(alpha = 0.55f)
        }
    }
}

@Composable
private fun zixGlassContentColor(style: ZixGlassButtonStyle): Color {
    val c = LocalZixColors.current
    return when (style) {
        ZixGlassButtonStyle.Accent, ZixGlassButtonStyle.Destructive -> Color.White
        else -> c.ink
    }
}

/**
 * Interactive glass surface: press inflate + soft shadow + the
 * [zixGlass] material with a rim that brightens and a lens that
 * fringes while held. Caller adds clickable + content after this.
 */
@Composable
private fun Modifier.zixGlassInteractiveSurface(
    shape: Shape,
    tint: Color,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    pressedScale: Float,
    recipe: ZixGlassRecipe = ZixGlassRecipe.Button,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null,
    shadowElevation: Dp = 10.dp
): Modifier {
    val c = LocalZixColors.current
    val pressed by interactionSource.collectIsPressedAsState()
    val pressGlow by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "zixGlassRimGlow"
    )
    return this
        .graphicsLayer { alpha = if (enabled) 1f else 0.58f }
        .zixGlassPressInflate(interactionSource, if (enabled) pressedScale else 1f)
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.10f)
        )
        .zixGlass(
            shape = shape,
            tint = tint,
            useBackdrop = useBackdrop,
            backdrop = backdrop,
            rimAlpha = (if (c.isDark) 0.62f else 0.75f) + 0.28f * pressGlow,
            chromaticAberration = pressGlow,
            recipe = recipe,
            dark = c.isDark
        )
        .clip(shape)
}

/** Non-interactive glass surface (bars, capsules, containers). */
@Composable
private fun Modifier.zixGlassSurface(
    shape: Shape,
    tint: Color,
    recipe: ZixGlassRecipe = ZixGlassRecipe.Card,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null,
    shadowElevation: Dp = 12.dp
): Modifier {
    val c = LocalZixColors.current
    return this
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.10f)
        )
        .zixGlass(
            shape = shape,
            tint = tint,
            useBackdrop = useBackdrop,
            backdrop = backdrop,
            rimAlpha = if (c.isDark) 0.62f else 0.75f,
            recipe = recipe,
            dark = c.isDark
        )
        .clip(shape)
}

/**
 * Glass pill button with a text label (and optional leading icon).
 * Inflates to 1.05 under the finger. Minimum 44dp tall.
 */
@Composable
fun ZixGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: ZixGlassButtonStyle = ZixGlassButtonStyle.Regular,
    icon: ImageVector? = null,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val contentColor = zixGlassContentColor(style)
    ZixGlassButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
        useBackdrop = useBackdrop,
        backdrop = backdrop
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = text,
            color = contentColor,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Glass pill button with arbitrary row content. */
@Composable
fun ZixGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: ZixGlassButtonStyle = ZixGlassButtonStyle.Regular,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .zixGlassInteractiveSurface(
                shape = shape,
                tint = zixGlassTint(style, useBackdrop),
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 1.05f,
                useBackdrop = useBackdrop,
                backdrop = backdrop
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Round glass icon button, 44dp by default. Inflates to 1.10 (small
 * targets swell more, like the iOS toolbar buttons). [selected]
 * tints the glass with the accent; [badgeCount] > 0 draws a count
 * badge at the top-end corner.
 */
@Composable
fun ZixGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    tint: Color = Color.Unspecified,
    selected: Boolean = false,
    badgeCount: Int = 0,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val c = LocalZixColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val iconTint = when {
        tint != Color.Unspecified -> tint
        selected -> Color.White
        else -> c.ink
    }
    val surfaceTint = if (selected) {
        c.ac.copy(alpha = 0.82f)
    } else {
        zixGlassTint(ZixGlassButtonStyle.Regular, useBackdrop)
    }
    // The clickable lives on the outer 48dp box, not the visual
    // circle: minimumInteractiveComponentSize only expands layout,
    // so a clickable on the inner 36-40dp circle kept the small
    // touch target (and, uncentered, pooled the extra space at
    // the bottom-end corner, off the visible button).
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size.coerceAtLeast(36.dp))
                .zixGlassInteractiveSurface(
                    shape = CircleShape,
                    tint = surfaceTint,
                    interactionSource = interactionSource,
                    enabled = enabled,
                    pressedScale = 1.10f,
                    useBackdrop = useBackdrop,
                    backdrop = backdrop
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .heightIn(min = 18.dp)
                    .widthIn(min = 18.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(c.ac)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Glass capsule container — the iOS toolbar grouping pill. Pass
 * [onClick] to make the whole capsule a button (inflates to 1.04);
 * without it, it is a passive grouping surface for icon buttons.
 */
@Composable
fun ZixGlassCapsule(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Center,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    val tint = zixGlassTint(ZixGlassButtonStyle.Regular, useBackdrop)
    if (onClick == null) {
        Row(
            modifier = modifier
                .heightIn(min = 44.dp)
                .zixGlassSurface(
                    shape = shape,
                    tint = tint,
                    recipe = ZixGlassRecipe.Button,
                    useBackdrop = useBackdrop,
                    backdrop = backdrop
                )
                .padding(contentPadding),
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    } else {
        val interactionSource = remember { MutableInteractionSource() }
        Row(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 44.dp)
                .zixGlassInteractiveSurface(
                    shape = shape,
                    tint = tint,
                    interactionSource = interactionSource,
                    enabled = enabled,
                    pressedScale = 1.04f,
                    useBackdrop = useBackdrop,
                    backdrop = backdrop
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Floating glass bar (top toolbar / bottom action bar). Full-width
 * by default, 28dp corners, NavBar recipe. Put icon buttons,
 * capsules and titles in the row.
 */
@Composable
fun ZixGlassBar(
    modifier: Modifier = Modifier,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.SpaceBetween,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .zixGlassSurface(
                shape = RoundedCornerShape(28.dp),
                tint = zixGlassTint(ZixGlassButtonStyle.Regular, useBackdrop),
                recipe = ZixGlassRecipe.NavBar,
                useBackdrop = useBackdrop,
                backdrop = backdrop,
                shadowElevation = 16.dp
            )
            .padding(contentPadding),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * The app tab bar: thin wrapper over [ZixLiquidBottomBar] (draggable
 * lens pill and all) so call sites use the design-system name.
 */
@Composable
fun ZixGlassTabBar(
    activeTab: ZixTab,
    unreadCount: Int,
    onSelectTab: (ZixTab) -> Unit,
    modifier: Modifier = Modifier,
    glassEnabled: Boolean = true,
    floatingEnabled: Boolean = true
) {
    ZixLiquidBottomBar(
        activeTab = activeTab,
        unreadCount = unreadCount,
        glassEnabled = glassEnabled,
        floatingEnabled = floatingEnabled,
        onSelectTab = onSelectTab,
        modifier = modifier
    )
}

/**
 * Floating glass bottom sheet. Wraps [ZixMorphSheet] (grabber,
 * drag-to-dismiss, present/dismiss springs). Compose it when shown;
 * it animates out first and only then calls [onDismiss], so remove
 * it from composition inside [onDismiss].
 */
@Composable
fun ZixGlassSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    ZixMorphSheet(
        onDismiss = onDismiss,
        modifier = modifier,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Alert-style glass dialog: title, optional message and one or two
 * glass buttons, inflating from the centre (or [anchor] corner).
 * Built on the morphing [ZixGlassDialog] content overload in
 * LiquidGlassMorph.kt — this is its titled convenience form.
 * Confirm/dismiss animate the dialog out first; [onConfirm] runs
 * after the close animation, together with [onDismiss].
 */
@Composable
fun ZixGlassDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismissText: String? = null,
    destructive: Boolean = false,
    anchor: ZixMorphAnchor? = null
) {
    val c = LocalZixColors.current
    var closeSignal by remember { mutableStateOf(0) }
    var confirmPending by remember { mutableStateOf(false) }
    ZixGlassDialog(
        onDismiss = {
            if (confirmPending) onConfirm()
            onDismiss()
        },
        modifier = modifier,
        anchor = anchor,
        closeSignal = closeSignal
    ) {
        Text(
            text = title,
            color = c.ink,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (!text.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = text,
                color = c.mut,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (dismissText != null) {
                ZixGlassButton(
                    text = dismissText,
                    onClick = { closeSignal++ },
                    modifier = Modifier.weight(1f),
                    useBackdrop = false
                )
            }
            ZixGlassButton(
                text = confirmText,
                onClick = {
                    confirmPending = true
                    closeSignal++
                },
                modifier = Modifier.weight(1f),
                style = if (destructive) {
                    ZixGlassButtonStyle.Destructive
                } else {
                    ZixGlassButtonStyle.Accent
                },
                useBackdrop = false
            )
        }
    }
}

/**
 * Glass menu that morphs out of its source button. Wraps
 * [ZixMorphMenu]: place it in the same Box as the button, aligned
 * to the [anchor] corner, and hide the button while [expanded]
 * (the button became the menu). Rows are [ZixGlassMenuItem] /
 * [ZixGlassMenuDivider] from LiquidGlassMorph.kt.
 */
@Composable
fun ZixGlassMenu(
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
    ZixMorphMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        modifier = modifier,
        anchor = anchor,
        startSize = startSize,
        minWidth = minWidth,
        maxWidth = maxWidth,
        offset = offset,
        content = content
    )
}

/**
 * Glass switch: wraps [ZixSwitch] (accent track, glass thumb on a
 * spring) and adds the disabled state the base switch lacks.
 */
@Composable
fun ZixGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.58f }
            .then(
                if (enabled) {
                    Modifier
                } else {
                    // Swallow touches before the inner toggleable sees
                    // them, so a disabled switch is truly inert.
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            )
    ) {
        ZixSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

/** Settings-style row: title (+ optional subtitle) and a glass switch. */
@Composable
fun ZixGlassSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    val c = LocalZixColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = c.mut,
                    fontSize = 13.sp,
                    lineHeight = 17.sp
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ZixGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

/**
 * Glass slider: a thin track with an accent fill and a lens thumb
 * (pill of glass) that swells to 1.28 and fringes while dragged,
 * iOS style. Tap or drag anywhere on the 44dp-tall target; [steps]
 * > 0 snaps with a haptic tick per step. RTL-aware. Controlled:
 * the caller must feed the new value back through [value].
 */
@Composable
fun ZixGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    accent: Color = Color.Unspecified,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val c = LocalZixColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fillColor = if (accent == Color.Unspecified) c.ac else accent

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    var dragging by remember { mutableStateOf(false) }
    var lastSnapped by remember { mutableStateOf<Float?>(null) }

    val span = (valueRange.endInclusive - valueRange.start)
        .takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && enabled) 1.28f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "zixSliderThumbScale"
    )
    val thumbGlow by animateFloatAsState(
        targetValue = if (dragging && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "zixSliderThumbGlow"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.58f }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                    steps = steps
                )
                setProgress { target ->
                    if (!enabled) return@setProgress false
                    currentOnValueChange(
                        target.coerceIn(valueRange.start, valueRange.endInclusive)
                    )
                    true
                }
            }
    ) {
        val trackMaxWidth = maxWidth
        val trackWidthPx = with(density) { trackMaxWidth.toPx() }
        val thumbWidth = 36.dp
        val thumbHeight = 24.dp

        fun valueAt(xPx: Float): Float {
            val rawFraction = if (trackWidthPx > 0f) {
                (xPx / trackWidthPx).coerceIn(0f, 1f)
            } else {
                0f
            }
            val logical = if (isRtl) 1f - rawFraction else rawFraction
            var result = valueRange.start + logical * span
            if (steps > 0) {
                val stepSize = span / (steps + 1)
                val snappedSteps = ((result - valueRange.start) / stepSize)
                    .roundToInt().coerceIn(0, steps + 1)
                result = valueRange.start + snappedSteps * stepSize
            }
            return result.coerceIn(valueRange.start, valueRange.endInclusive)
        }

        fun emit(xPx: Float) {
            val next = valueAt(xPx)
            if (steps > 0 && lastSnapped != null && next != lastSnapped) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastSnapped = next
            currentOnValueChange(next)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(enabled, isRtl, steps, valueRange, trackWidthPx) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        emit(offset.x)
                        currentOnFinished?.invoke()
                    }
                }
                .pointerInput(enabled, isRtl, steps, valueRange, trackWidthPx) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            lastSnapped = null
                            emit(offset.x)
                        },
                        onDragEnd = {
                            dragging = false
                            currentOnFinished?.invoke()
                        },
                        onDragCancel = { dragging = false }
                    ) { change, _ ->
                        change.consume()
                        emit(change.position.x)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Track.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(c.ink.copy(alpha = if (c.isDark) 0.18f else 0.12f))
            )
            // Accent fill, from the start edge to the thumb centre.
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.001f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(fillColor)
            )
            // Lens thumb: swells and fringes while dragged.
            // Modifier.offset is layout-direction aware and the thumb
            // is start-aligned, so one formula serves LTR and RTL.
            val thumbTravel = (trackMaxWidth - thumbWidth).coerceAtLeast(0.dp)
            val thumbX = thumbTravel * fraction
            Box(
                modifier = Modifier
                    .offset(x = thumbX)
                    .size(width = thumbWidth, height = thumbHeight)
                    .graphicsLayer {
                        scaleX = thumbScale
                        scaleY = thumbScale
                    }
                    .shadow(
                        elevation = 6.dp + 8.dp * thumbGlow,
                        shape = RoundedCornerShape(percent = 50),
                        ambientColor = Color.Black.copy(alpha = 0.12f),
                        spotColor = Color.Black.copy(alpha = 0.12f)
                    )
                    .zixGlass(
                        shape = RoundedCornerShape(percent = 50),
                        tint = Color.White.copy(alpha = if (c.isDark) 0.30f else 0.55f),
                        useBackdrop = useBackdrop,
                        backdrop = backdrop,
                        rimAlpha = 0.75f + 0.25f * thumbGlow,
                        chromaticAberration = thumbGlow,
                        recipe = ZixGlassRecipe.Indicator,
                        dark = c.isDark
                    )
            )
        }
    }
}

/**
 * Glass filter chip. The visible pill is 36dp tall inside a 44dp
 * touch target; [selected] fills it with accent glass. Inflates
 * to 1.06 on press.
 */
@Composable
fun ZixGlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val c = LocalZixColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(percent = 50)
    val tint = if (selected) {
        c.ac.copy(alpha = 0.82f)
    } else {
        zixGlassTint(ZixGlassButtonStyle.Regular, useBackdrop)
    }
    val contentColor = if (selected) Color.White else c.ink
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = text },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(36.dp)
                .zixGlassInteractiveSurface(
                    shape = shape,
                    tint = tint,
                    interactionSource = interactionSource,
                    enabled = enabled,
                    pressedScale = 1.06f,
                    useBackdrop = useBackdrop,
                    backdrop = backdrop,
                    shadowElevation = 6.dp
                )
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Glass segmented control: a capsule track with an accent lens
 * pill that springs (damping 0.75) between segments, RTL-aware.
 * Each segment inflates slightly under the finger.
 */
@Composable
fun ZixGlassSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    if (options.isEmpty()) return
    val c = LocalZixColors.current
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelected.toFloat(),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f),
        label = "zixSegmentedPill"
    )
    val interactionSources = remember(options.size) {
        List(options.size) { MutableInteractionSource() }
    }
    val shape = RoundedCornerShape(percent = 50)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.58f }
            .zixGlassSurface(
                shape = shape,
                tint = zixGlassTint(ZixGlassButtonStyle.Regular, useBackdrop),
                recipe = ZixGlassRecipe.Button,
                useBackdrop = useBackdrop,
                backdrop = backdrop,
                shadowElevation = 8.dp
            )
            .padding(4.dp)
    ) {
        val segmentWidth = (maxWidth / options.size).coerceAtLeast(0.dp)
        // Start-aligned + direction-aware offset: correct in RTL too.
        val pillX = segmentWidth * animatedIndex
        // Selected lens pill, under the labels.
        Box(
            modifier = Modifier
                .offset(x = pillX)
                .width(segmentWidth)
                .height(36.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.10f)
                )
                .zixGlass(
                    shape = shape,
                    tint = c.ac.copy(alpha = 0.82f),
                    useBackdrop = useBackdrop,
                    backdrop = backdrop,
                    rimAlpha = 0.8f,
                    recipe = ZixGlassRecipe.Indicator,
                    dark = c.isDark
                )
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                val selected = index == safeSelected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .zixGlassPressInflate(interactionSources[index], 1.04f)
                        .selectable(
                            selected = selected,
                            interactionSource = interactionSources[index],
                            indication = null,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else c.mut,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (selected) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Medium
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Glass floating action button: 56dp accent lens, or an extended
 * pill when [label] is given. Inflates to 1.08 on press.
 */
@Composable
fun ZixGlassFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    style: ZixGlassButtonStyle = ZixGlassButtonStyle.Accent,
    size: Dp = 56.dp,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = zixGlassContentColor(style)
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = size.coerceAtLeast(44.dp))
            .then(if (label == null) Modifier.width(size.coerceAtLeast(44.dp)) else Modifier)
            .zixGlassInteractiveSurface(
                shape = shape,
                tint = zixGlassTint(style, useBackdrop),
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 1.08f,
                useBackdrop = useBackdrop,
                backdrop = backdrop,
                shadowElevation = 16.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = if (label == null) 0.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        if (label != null) {
            Text(
                text = label,
                color = contentColor,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Glass PIN-pad key: a round lens with a big digit (or [icon] for
 * delete/biometric) and optional letter sub-label, iOS passcode
 * style. 72dp by default, inflates to 1.10 on press.
 */
@Composable
fun ZixGlassKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subLabel: String? = null,
    icon: ImageVector? = null,
    size: Dp = 72.dp,
    useBackdrop: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val c = LocalZixColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size.coerceAtLeast(36.dp))
            .zixGlassInteractiveSurface(
                shape = CircleShape,
                tint = zixGlassTint(ZixGlassButtonStyle.Regular, useBackdrop),
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 1.10f,
                useBackdrop = useBackdrop,
                backdrop = backdrop,
                shadowElevation = 8.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.ink,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Text(
                text = label,
                color = c.ink,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    color = c.mut,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Glass checkbox: a rounded-square glass tile that fills with the
 * accent tint and a check when on, inflating under the finger like
 * every other glass control. 44dp touch target, 26dp visual tile.
 * [onCheckedChange] may be null for a read-only indicator (the row
 * around it handles the tap), matching Material Checkbox semantics.
 */
@Composable
fun ZixGlassCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = LocalZixColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(9.dp)
    val fill by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "zixGlassCheckboxFill"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .then(
                if (onCheckedChange != null && enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Checkbox
                    ) { onCheckedChange(!checked) }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 5.8: accent/grey base recorded as backdrop, glass tile
        // above refracts it — real Kyant, not a flat fill.
        val tileBackdrop = rememberZixBackdropState()
        Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zixBackdropSource(tileBackdrop)
                    .background(
                        if (checked) c.ac else Color(0x59788291),
                        shape
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zixGlassInteractiveSurface(
                        shape = shape,
                        tint = Color.White.copy(alpha = 0.16f),
                        interactionSource = interactionSource,
                        enabled = enabled,
                        pressedScale = 1.10f,
                        useBackdrop = true,
                        backdrop = tileBackdrop,
                        shadowElevation = 4.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
            if (fill > 0.01f) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = fill),
                    modifier = Modifier.size((18f * (0.7f + 0.3f * fill)).dp)
                )
            }
            }
        }
    }
}

/**
 * Glass radio button: a glass ring whose accent lens dot springs in
 * when selected. 44dp touch target, 26dp visual ring.
 * [onClick] may be null for a read-only indicator.
 */
@Composable
fun ZixGlassRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = LocalZixColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val dot by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
        label = "zixGlassRadioDot"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton
                    ) { onClick() }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 5.8: base disc recorded as backdrop, glass ring above
        // refracts it; selected dot is a white glass bead on the
        // accent disc (like the switch thumb).
        val discBackdrop = rememberZixBackdropState()
        Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zixBackdropSource(discBackdrop)
                    .background(
                        if (selected) c.ac else Color(0x33788291),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zixGlassInteractiveSurface(
                        shape = CircleShape,
                        tint = Color.White.copy(alpha = 0.16f),
                        interactionSource = interactionSource,
                        enabled = enabled,
                        pressedScale = 1.10f,
                        useBackdrop = true,
                        backdrop = discBackdrop,
                        shadowElevation = 4.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (dot > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size((12f * dot).dp)
                            .background(Color.White.copy(alpha = 0.92f), CircleShape)
                    )
                }
            }
        }
    }
}
