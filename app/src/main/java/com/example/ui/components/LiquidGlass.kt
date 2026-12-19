package com.example.ui.components

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ZixImageRequests
import com.example.ui.ZixTab
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixSelectedTextDark
import com.example.ui.theme.ZixUnreadBadge
import com.example.ui.theme.ZixAvatarPalette
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Liquid-glass surface (iOS style), used everywhere: cards, buttons,
 * bars, sheets.
 *
 * Floating surfaces pass [translucent] = true and get a real backdrop
 * blur of the content behind them (see [zixGlass] / [LocalZixBackdrop])
 * under a translucent tint. Regular cards get the same glass material
 * (translucent tint gradient, top sheen, rim highlight) without the
 * backdrop pass, so scrolling lists stay smooth and text stays readable.
 * [glassEnabled] = false falls back to the flat card color.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    glassEnabled: Boolean = true,
    translucent: Boolean = false,
    backdrop: ZixBackdropState? = null,
    recipe: ZixGlassRecipe? = null,
    chromaticAberration: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalZixColors.current
    if (!glassEnabled) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(if (translucent) c.gl else c.card),
            content = content
        )
        return
    }
    // Tint stays under 50% in every variant: above that the tint covers
    // the refraction/blur and the surface stops reading as glass.
    val tint = when {
        translucent && c.isDark -> Color.White.copy(alpha = 0.14f)
        translucent -> Color.White.copy(alpha = 0.38f)
        c.isDark -> c.card.copy(alpha = 0.44f)
        else -> Color.White.copy(alpha = 0.42f)
    }
    // Shadow scales with the surface, like real glass: a bigger /
    // floating (translucent) piece casts a wider, softer shadow
    // (radius up to ~24dp, black ~10%), a small card barely any.
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val minDimDp = with(density) {
        minOf(surfaceSize.width, surfaceSize.height).toDp().value
    }
    val shadowElevation = if (translucent) {
        (minDimDp * 0.35f).coerceIn(10f, 24f).dp
    } else {
        (minDimDp * 0.16f).coerceIn(3f, 12f).dp
    }
    val shadowColor = Color.Black.copy(alpha = if (translucent) 0.10f else 0.07f)
    Box(
        modifier = modifier
            .onSizeChanged { if (it != surfaceSize) surfaceSize = it }
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .zixGlass(
                shape = shape,
                tint = tint,
                useBackdrop = translucent,
                backdrop = backdrop,
                sheenAlpha = if (c.isDark) 0.26f else 0.40f,
                rimAlpha = if (c.isDark) 0.62f else 0.75f,
                recipe = recipe ?: if (translucent) ZixGlassRecipe.NavBar else ZixGlassRecipe.Card,
                chromaticAberration = chromaticAberration,
                dark = c.isDark
            ),
        content = content
    )
}

/**
 * Liquid press feedback shared by glass buttons across the app, iOS
 * style: the glass *inflates* under the finger (to [pressedScale],
 * 1.04 by default — it never shrinks) with one visible bounce on the
 * way down and a calm settle on release, and it lights up from
 * inside at the fingertip: a soft radial glow centred on the press
 * position, rising in ~90ms and fading in ~260ms. The glow centre
 * freezes where the finger lifted instead of snapping back to the
 * middle. No ripple anywhere — the glow replaces it.
 *
 * Scale and glow run on separate channels (spring vs tween), and both
 * are read in the layer/draw phase so pressing doesn't recompose the
 * button's content.
 */
@Composable
fun Modifier.zixPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 1.04f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    // Fingertip position from the interaction stream; kept after
    // release so the fading glow stays where the finger was.
    var pressPosition by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                pressPosition = interaction.pressPosition
            }
        }
    }
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.55f, stiffness = 650f)
        } else {
            spring(dampingRatio = 0.9f, stiffness = 450f)
        },
        label = "zixPressScale"
    )
    val glowState = animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (pressed) 90 else 260),
        label = "zixPressGlow"
    )
    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val glow = glowState.value
            if (glow > 0.01f) {
                val centre = pressPosition ?: center
                // Sigma ~ the short edge: the light fills the button
                // and dies out before the corners, no flash.
                val radius = maxOf(size.width, size.height) * 0.85f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f * glow),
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

@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glassEnabled: Boolean = true,
    tint: Color = LocalZixColors.current.ink,
    showBackground: Boolean = true,
    backdrop: ZixBackdropState? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val buttonPressed by interactionSource.collectIsPressedAsState()
    val buttonChromatic by animateFloatAsState(
        targetValue = if (buttonPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1000f),
        label = "glassButtonChromatic"
    )
    if (!showBackground) {
        // Bare white icon, like the Telegram chat-list header.
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .zixPressScale(interactionSource)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
        return
    }
    LiquidGlassSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .zixPressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        glassEnabled = glassEnabled,
        // Floating glass button: real backdrop blur where a backdrop is
        // provided (chat header, composer), glass material elsewhere.
        translucent = true,
        backdrop = backdrop,
        recipe = ZixGlassRecipe.Button,
        chromaticAberration = buttonChromatic
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.Center)
        )
    }
}

@Composable
fun ZixAvatar(
    title: String,
    initials: String,
    avatarPath: String?,
    colorIndex: Int,
    size: Dp = 52.dp,
    fontSizeSp: Int = 20,
    isHeroGradient: Boolean = false
) {
    val context = LocalContext.current
    val bgColor = ZixAvatarPalette[colorIndex.coerceIn(0, ZixAvatarPalette.lastIndex)]
    val avatarRequest = remember(avatarPath) {
        if (!avatarPath.isNullOrBlank()) ZixImageRequests.thumbnail(context, avatarPath, 192) else null
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            // Flat palette color; also serves as the same-size
            // placeholder behind the photo so rows never jump.
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (avatarRequest != null) {
            AsyncImage(
                model = avatarRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials.ifBlank {
                    title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "ז"
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp.sp
            )
        }
    }
}

@Composable
fun ZixSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalZixColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.ac else Color(0x59788291),
        animationSpec = tween(200),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(50.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Glass thumb: translucent white with a bright rim, like iOS.
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .zixGlass(
                    shape = CircleShape,
                    tint = Color.White.copy(alpha = 0.88f),
                    sheenAlpha = 0.5f,
                    rimAlpha = 0.8f
                )
        )
    }
}

private data class NavTabSpec(
    val tab: ZixTab,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

// RTL row: first tab sits at the right, like Telegram in Hebrew —
// chats, contacts, settings, profile (right to left).
private val zixNavTabs = listOf(
    NavTabSpec(ZixTab.CHATS, "צ’אטים", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    NavTabSpec(ZixTab.CONTACTS, "אנשי קשר", Icons.Rounded.Group, Icons.Outlined.Group, "nav_contacts"),
    NavTabSpec(ZixTab.SETTINGS, "הגדרות", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
    NavTabSpec(ZixTab.PROFILE, "פרופיל", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

/**
 * iOS liquid-glass bottom navigation.
 *
 * The bar itself is real glass: backdrop blur of the screen behind it,
 * translucent tint, rim highlight. The selection is a glass pill that
 * becomes a clear lens while held: it grows past the bar (74dp tall
 * against the bar's 68dp, tab width + 7.55dp wide), trails the finger
 * on a critically damped spring instead of snapping to it, squashes
 * with its own velocity, and magnifies + recolours the icons under it
 * (a selected-colour copy of the tab row, clipped to the lens bounds,
 * over the regular row — so a half-covered icon is half selected).
 * Dragging past either end rubber-bands; release projects the finger
 * velocity and springs to the nearest tab, ticking haptically as the
 * lens crosses each tab. A plain tap lifts the pill ~7dp, glides it
 * over and lands it on the tapped tab.
 */
@Composable
fun ZixLiquidBottomBar(
    activeTab: ZixTab,
    unreadCount: Int,
    glassEnabled: Boolean,
    floatingEnabled: Boolean,
    onSelectTab: (ZixTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalZixColors.current
    val activeIndex = zixNavTabs.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)
    val horizontalMargin = 14.dp
    val bottomLift = if (floatingEnabled) 12.dp else 8.dp
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelectTab)

    // Continuous pill position in tab units (0 = first tab, at the right
    // in RTL). Every move retargets the same spring, preserving
    // velocity, so the lens trails the finger with a slight lag.
    val pillIndex = remember { Animatable(activeIndex.toFloat()) }
    // Tap-travel lift in dp: the pill rises ~7dp while gliding to a
    // tapped tab and lands on arrival.
    val lift = remember { Animatable(0f) }
    var pressed by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var settling by remember { mutableStateOf(false) }
    // True from finger-down until the settle finishes; gates the
    // tab-crossing haptic so programmatic tab changes stay silent.
    var interacting by remember { mutableStateOf(false) }
    var lastTargetIndex by remember { mutableStateOf(activeIndex.toFloat()) }
    var lastDragPosition by remember { mutableStateOf<Offset?>(null) }
    val velocityTracker = remember { VelocityTracker() }
    val held = pressed || dragging

    // Held lens growth, 0 = resting pill, 1 = full lens.
    val pressProgress by animateFloatAsState(
        targetValue = if (held) 1f else 0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1000f),
        label = "navLensPress"
    )

    // Glide to the active tab when it changes from outside (or a press
    // was cancelled mid-travel): lift, travel, land. Skipped while the
    // finger or a settle animation owns the pill.
    LaunchedEffect(activeIndex, settling, held) {
        if (!held && !settling && abs(pillIndex.value - activeIndex) > 0.01f) {
            coroutineScope {
                if (abs(pillIndex.value - activeIndex) > 0.6f) {
                    launch { lift.animateTo(7f, spring(dampingRatio = 0.7f, stiffness = 250f)) }
                }
                pillIndex.animateTo(
                    activeIndex.toFloat(),
                    spring(dampingRatio = 1.0f, stiffness = 1000f)
                )
                if (lift.value > 0.01f) {
                    lift.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 250f))
                }
            }
        }
    }

    // Selection tick as the lens centre crosses each tab.
    LaunchedEffect(Unit) {
        var lastCrossed = pillIndex.value.roundToInt().coerceIn(0, zixNavTabs.lastIndex)
        snapshotFlow { pillIndex.value }.collect { value ->
            val nearest = value.roundToInt().coerceIn(0, zixNavTabs.lastIndex)
            if (nearest != lastCrossed) {
                lastCrossed = nearest
                if (interacting) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = horizontalMargin)
            .padding(bottom = bottomLift),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(34.dp),
            glassEnabled = glassEnabled,
            translucent = true,
            recipe = ZixGlassRecipe.TabBar
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val tabWidth = maxWidth / zixNavTabs.size
                val density = LocalDensity.current
                val barWidthPx = with(density) { maxWidth.toPx() }
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val innerHeightPx = with(density) { maxHeight.toPx() }

                val pillValue = pillIndex.value
                val liftDp = lift.value

                // Lens geometry: resting pill is tab-sized inside the
                // bar; held, it grows to tab + 7.55dp wide and 74dp
                // tall (inner height 56dp + 18dp), overhanging the
                // 68dp bar top and bottom.
                val lensWidth = tabWidth + 7.55.dp * pressProgress
                val lensHeight = maxHeight + 18.dp * pressProgress
                val lensWidthPx = with(density) { lensWidth.toPx() }
                val lensHeightPx = with(density) { lensHeight.toPx() }
                val lensCentreXPx = if (isRtl) {
                    barWidthPx - (pillValue + 0.5f) * tabWidthPx
                } else {
                    (pillValue + 0.5f) * tabWidthPx
                }
                // The lift belongs to tap travel; while the finger is
                // still down the lens growth carries the effect, so a
                // held lens doesn't also float 7dp above the bar.
                val effectiveLiftDp = liftDp * (1f - 0.75f * pressProgress)
                val lensCentreYPx = innerHeightPx / 2f -
                    with(density) { effectiveLiftDp.dp.toPx() }

                // Jelly squash from the lens's own velocity: fast
                // travel widens and flattens it (roughly constant
                // area), the under-damped scale springs wobble it
                // back on landing. X is bouncier than Y.
                val velocityNorm = (abs(pillIndex.velocity) / 5f).coerceIn(0f, 1f)
                val liftFactor = (effectiveLiftDp / 7f).coerceIn(0f, 1f)
                val squashFactor = maxOf(pressProgress, if (interacting) 0.65f else 0f)
                val lensScaleX by animateFloatAsState(
                    targetValue = (1f + 0.16f * velocityNorm * squashFactor -
                        0.02f * liftFactor).coerceIn(0.88f, 1.20f),
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 250f),
                    label = "navLensScaleX"
                )
                val lensScaleY by animateFloatAsState(
                    targetValue = (1f - 0.11f * velocityNorm * squashFactor +
                        0.03f * liftFactor).coerceIn(0.85f, 1.15f),
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 250f),
                    label = "navLensScaleY"
                )
                // Effective lens bounds including the jelly scale, for
                // clipping the selected-colour icon layer.
                val effWidthPx = lensWidthPx * lensScaleX
                val effHeightPx = lensHeightPx * lensScaleY
                val lensLeftPx = lensCentreXPx - effWidthPx / 2f
                val lensTopPx = lensCentreYPx - effHeightPx / 2f

                fun logicalIndexRaw(xPx: Float): Float {
                    val fraction = xPx / barWidthPx
                    return if (isRtl) {
                        (1f - fraction) * zixNavTabs.size - 0.5f
                    } else {
                        fraction * zixNavTabs.size - 0.5f
                    }
                }

                // Rubber-band past the first/last tab centre: resistance
                // grows with distance and asymptotes at ~0.42 tab, so
                // the lens can overhang the bar end but never escapes.
                fun rubberBanded(raw: Float): Float {
                    val max = zixNavTabs.lastIndex.toFloat()
                    fun rubber(distance: Float) = 0.38f * distance / (1f + 0.9f * distance)
                    return when {
                        raw < 0f -> -rubber(-raw)
                        raw > max -> max + rubber(raw - max)
                        else -> raw
                    }
                }

                fun settleAndSelect(baseIndex: Float) {
                    settling = true
                    pressed = false
                    dragging = false
                    val target = baseIndex.roundToInt()
                        .coerceIn(0, zixNavTabs.lastIndex)
                    currentOnSelect(zixNavTabs[target].tab)
                    scope.launch {
                        try {
                            pillIndex.animateTo(
                                target.toFloat(),
                                spring(dampingRatio = 1.0f, stiffness = 1000f)
                            )
                            // Land the tap-travel lift after arrival.
                            if (lift.value > 0.01f) {
                                lift.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.6f, stiffness = 250f)
                                )
                            }
                        } finally {
                            settling = false
                            if (!pressed && !dragging) interacting = false
                        }
                    }
                }

                val selectedColor = if (c.isDark) ZixSelectedTextDark else c.ac
                val badgeColor = if (c.isDark) ZixUnreadBadge else c.ac

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Tap: pill lifts, glides to the touched tab
                        // and lands, selecting it.
                        .pointerInput(barWidthPx, isRtl) {
                            detectTapGestures(
                                onPress = { offset ->
                                    pressed = true
                                    interacting = true
                                    lastTargetIndex =
                                        rubberBanded(logicalIndexRaw(offset.x))
                                    scope.launch {
                                        pillIndex.animateTo(
                                            lastTargetIndex,
                                            spring(dampingRatio = 1.0f, stiffness = 1000f)
                                        )
                                    }
                                    if (abs(lastTargetIndex - pillIndex.value) > 0.6f) {
                                        scope.launch {
                                            lift.animateTo(
                                                7f,
                                                spring(dampingRatio = 0.7f, stiffness = 250f)
                                            )
                                        }
                                    }
                                    val released = tryAwaitRelease()
                                    if (released && !dragging) {
                                        settleAndSelect(lastTargetIndex)
                                    } else {
                                        pressed = false
                                    }
                                }
                            )
                        }
                        // Drag: grab the lens and slide it; it trails
                        // the finger on its spring (never snaps), and
                        // on release the finger velocity is projected
                        // ~200ms ahead to pick the landing tab.
                        .pointerInput(barWidthPx, isRtl) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    dragging = true
                                    interacting = true
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(
                                        android.os.SystemClock.uptimeMillis(),
                                        offset
                                    )
                                    lastDragPosition = offset
                                    lastTargetIndex =
                                        rubberBanded(logicalIndexRaw(offset.x))
                                    scope.launch {
                                        pillIndex.animateTo(
                                            lastTargetIndex,
                                            spring(dampingRatio = 1.0f, stiffness = 1000f)
                                        )
                                    }
                                    if (lift.value > 0.01f) {
                                        scope.launch {
                                            lift.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.7f, stiffness = 250f)
                                            )
                                        }
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        change.position
                                    )
                                    lastDragPosition = change.position
                                    lastTargetIndex = rubberBanded(
                                        logicalIndexRaw(change.position.x)
                                    )
                                    scope.launch {
                                        pillIndex.animateTo(
                                            lastTargetIndex,
                                            spring(dampingRatio = 1.0f, stiffness = 1000f)
                                        )
                                    }
                                },
                                onDragEnd = {
                                    // Final sample at release time so a
                                    // finger held still before lifting
                                    // reads as zero velocity.
                                    lastDragPosition?.let { position ->
                                        velocityTracker.addPosition(
                                            android.os.SystemClock.uptimeMillis(),
                                            position
                                        )
                                    }
                                    val velocityXPxPerSec =
                                        velocityTracker.calculateVelocity().x
                                    val velocityTabs = (
                                        (if (isRtl) -velocityXPxPerSec else velocityXPxPerSec) /
                                            tabWidthPx
                                        ).coerceIn(-9f, 9f)
                                    settleAndSelect(
                                        lastTargetIndex + velocityTabs * 0.20f
                                    )
                                },
                                onDragCancel = { settleAndSelect(lastTargetIndex) }
                            )
                        }
                ) {
                    // Regular tab row: muted inactive icons. This is
                    // the accessible layer (testTags + semantics).
                    ZixNavTabRow(
                        accent = false,
                        unreadCount = unreadCount,
                        isRtl = isRtl,
                        mutedColor = c.mut,
                        selectedColor = selectedColor,
                        badgeColor = badgeColor,
                        pressProgress = pressProgress,
                        pillIndexValue = pillValue,
                        tabWidthPx = tabWidthPx,
                        onSelectTab = { currentOnSelect(it) }
                    )

                    // The glass lens itself, over the regular row.
                    // Clearer and more refractive while held; placed
                    // with absoluteOffset so RTL math stays physical.
                    val lensTintAlpha = if (c.isDark) {
                        0.20f - 0.10f * pressProgress
                    } else {
                        0.48f - 0.22f * pressProgress
                    }
                    Box(
                        modifier = Modifier
                            .absoluteOffset {
                                IntOffset(
                                    x = (lensCentreXPx - lensWidthPx / 2f).roundToInt(),
                                    y = (lensCentreYPx - lensHeightPx / 2f).roundToInt()
                                )
                            }
                            .width(lensWidth)
                            .height(lensHeight)
                            .graphicsLayer {
                                scaleX = lensScaleX
                                scaleY = lensScaleY
                            }
                            .shadow(
                                elevation = (6f + 10f * pressProgress).dp,
                                shape = RoundedCornerShape(percent = 50),
                                ambientColor = Color.Black.copy(
                                    alpha = 0.10f + 0.06f * pressProgress
                                ),
                                spotColor = Color.Black.copy(
                                    alpha = 0.10f + 0.06f * pressProgress
                                )
                            )
                            .zixGlass(
                                shape = RoundedCornerShape(percent = 50),
                                tint = Color.White.copy(alpha = lensTintAlpha),
                                useBackdrop = true,
                                // Clear lens while held: blur fades out,
                                // lensing + chromatic aberration fade in
                                // with press progress (10p / 14p).
                                blurRadius = (4f * (1f - pressProgress)).dp,
                                sheenAlpha = (if (c.isDark) 0.38f else 0.55f) +
                                    0.10f * pressProgress,
                                rimAlpha = (if (c.isDark) 0.80f else 0.90f) +
                                    0.10f * pressProgress,
                                refraction = 1f,
                                lensHeight = (10f * pressProgress).dp,
                                lensAmount = (14f * pressProgress).dp,
                                chromaticAberration = pressProgress
                            )
                    )

                    // Selected-colour copy of the tab row, clipped to
                    // the lens bounds and magnified under it: icons
                    // are half muted / half selected as the lens edge
                    // crosses them. Purely visual — semantics cleared
                    // so nothing is announced twice.
                    ZixNavTabRow(
                        accent = true,
                        unreadCount = unreadCount,
                        isRtl = isRtl,
                        mutedColor = c.mut,
                        selectedColor = selectedColor,
                        badgeColor = badgeColor,
                        pressProgress = pressProgress,
                        pillIndexValue = pillValue,
                        tabWidthPx = tabWidthPx,
                        onSelectTab = {},
                        modifier = Modifier.drawWithContent {
                            val lensPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(
                                            left = lensLeftPx,
                                            top = lensTopPx,
                                            right = lensLeftPx + effWidthPx,
                                            bottom = lensTopPx + effHeightPx
                                        ),
                                        cornerRadius = CornerRadius(
                                            effHeightPx / 2f,
                                            effHeightPx / 2f
                                        )
                                    )
                                )
                            }
                            val contentScope = this
                            clipPath(lensPath) { with(contentScope) { drawContent() } }
                        }
                    )
                }
            }
        }
    }
}

/**
 * One copy of the bottom-bar tab row. The regular copy ([accent] =
 * false) carries the testTags/semantics and muted inactive icons;
 * the accent copy draws selected-colour active icons, magnified
 * 1.21x horizontally / 1.10x vertically under the held lens and
 * pulled slightly toward the lens centre, and is clipped to the lens
 * by the caller. The accent copy clears its semantics so the tabs are
 * announced once, from the regular copy.
 */
@Composable
private fun ZixNavTabRow(
    accent: Boolean,
    unreadCount: Int,
    isRtl: Boolean,
    mutedColor: Color,
    selectedColor: Color,
    badgeColor: Color,
    pressProgress: Float,
    pillIndexValue: Float,
    tabWidthPx: Float,
    onSelectTab: (ZixTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = (if (accent) modifier.clearAndSetSemantics {} else modifier)
            .fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        zixNavTabs.forEachIndexed { index, spec ->
            // How fully the lens covers this tab right now.
            val coverage = (1f - abs(pillIndexValue - index)).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (accent) {
                            Modifier
                        } else {
                            Modifier
                                .testTag(spec.testTag)
                                .semantics {
                                    contentDescription = spec.label
                                    onClick {
                                        onSelectTab(spec.tab)
                                        true
                                    }
                                }
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            if (accent) {
                                val magnify = pressProgress * coverage
                                scaleX = 1f + 0.21f * magnify
                                scaleY = 1f + 0.10f * magnify
                                translationX = (if (isRtl) -1f else 1f) *
                                    (pillIndexValue - index) * tabWidthPx *
                                    0.06f * magnify
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (accent) spec.activeIcon else spec.inactiveIcon,
                        // The column's contentDescription names the tab.
                        contentDescription = null,
                        tint = if (accent) selectedColor else mutedColor,
                        modifier = Modifier.size(22.dp)
                    )
                    if (spec.tab == ZixTab.CHATS && unreadCount > 0) {
                        val badgeText =
                            if (unreadCount > 99) "\u200E99+" else "\u200E$unreadCount"
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(
                                    x = if (isRtl) (-8).dp else 8.dp,
                                    y = (-6).dp
                                )
                                .height(16.dp)
                                .widthIn(min = 16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = badgeText,
                                color = Color.White,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = spec.label,
                    color = if (accent) selectedColor else mutedColor,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}

private data class SnowFlake(
    val xFraction: Float,
    val radiusDp: Float,
    val speedMultiplier: Float,
    val phaseOffset: Float
)

@Composable
fun SnowOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val snowColor = LocalZixColors.current.snow
    val flakes = remember {
        val rng = Random(42)
        List(16) {
            SnowFlake(
                xFraction = rng.nextFloat(),
                radiusDp = 1.5f + rng.nextFloat() * 2.2f,
                speedMultiplier = 0.7f + rng.nextFloat() * 0.8f,
                phaseOffset = rng.nextFloat()
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "snowFall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowProgress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        flakes.forEach { flake ->
            val t = (progress * flake.speedMultiplier + flake.phaseOffset) % 1f
            val y = -20f + t * (size.height + 40f)
            val drift = sin(t * 2f * PI.toFloat()) * 16.dp.toPx()
            val x = flake.xFraction * size.width + drift
            drawCircle(
                color = snowColor,
                radius = flake.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun QrCodeCard(
    content: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 200.dp
) {
    val bitmap = remember(content) {
        if (content.isBlank()) null else generateQrBitmap(content, 512)
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(12.dp)
            .semantics { contentDescription = "קוד QR לקישור מכשיר" },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "קוד QR לקישור מכשיר",
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = if (content.isBlank()) "אין קוד להצגה" else "לא ניתן ליצור קוד QR",
                color = Color(0xFF141A22),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun generateQrBitmap(data: String, sizePx: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) AndroidColor.parseColor("#111111") else AndroidColor.WHITE)
            }
        }
        bmp
    }.getOrNull()
}
