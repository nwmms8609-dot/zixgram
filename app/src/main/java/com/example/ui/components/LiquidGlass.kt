package com.example.ui.components

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyant.capsule.ContinuousCapsule
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ZixImageRequests
import com.example.ui.ZixTab
import com.example.ui.theme.LocalZixColors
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
    // Kyant container colour for floating glass: near-black 40% on
    // dark, near-white 40% on light, flat over the refracted
    // backdrop. The previous white tints + sheen washes stacked into
    // opaque grey — exactly what Noam rejected in his recording.
    val tint = when {
        translucent -> zixGlassContainerColor(c.isDark)
        c.isDark -> c.card.copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.55f)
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
                sheenAlpha = 0f,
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

/**
 * Reports [visualSize] to the parent layout but measures the child
 * at [targetSize] and centers it over the reported bounds, so a
 * small visual button keeps its exact place in a bar while its
 * clickable child gets a full-size touch target that overflows
 * into the surrounding padding/spacers. (minimumInteractive-
 * ComponentSize would instead grow the bar itself.)
 */
fun Modifier.zixExpandedTouchTarget(
    visualSize: Dp,
    targetSize: Dp = 44.dp
): Modifier {
    if (targetSize <= visualSize) return this.size(visualSize)
    return this.layout { measurable, _ ->
        val visualPx = visualSize.roundToPx()
        val targetPx = targetSize.roundToPx()
        val placeable = measurable.measure(
            Constraints.fixed(targetPx, targetPx)
        )
        layout(visualPx, visualPx) {
            val offset = (visualPx - targetPx) / 2
            placeable.place(offset, offset)
        }
    }
}

/** Height-only variant of [zixExpandedTouchTarget] for wide chips. */
fun Modifier.zixExpandedTouchHeight(
    visualHeight: Dp,
    targetHeight: Dp = 44.dp
): Modifier {
    if (targetHeight <= visualHeight) return this.height(visualHeight)
    return this.layout { measurable, constraints ->
        val visualPx = visualHeight.roundToPx()
        val targetPx = targetHeight.roundToPx()
        val placeable = measurable.measure(
            constraints.copy(minHeight = targetPx, maxHeight = targetPx)
        )
        layout(placeable.width, visualPx) {
            placeable.place(0, (visualPx - targetPx) / 2)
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
    backdrop: ZixBackdropState? = null,
    buttonSize: androidx.compose.ui.unit.Dp = 40.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val buttonPressed by interactionSource.collectIsPressedAsState()
    val buttonChromatic by animateFloatAsState(
        targetValue = if (buttonPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1000f),
        label = "glassButtonChromatic"
    )
    // 34dp header buttons were hard to hit; the touch target is
    // 44dp while layout and visuals stay at buttonSize.
    val targetSize = maxOf(buttonSize, 44.dp)
    if (!showBackground) {
        // Bare white icon, like the Telegram chat-list header.
        Box(
            modifier = modifier.zixExpandedTouchTarget(buttonSize, targetSize)
        ) {
            Box(
                modifier = Modifier
                    .size(targetSize)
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
                    modifier = Modifier.size(buttonSize * 0.58f)
                )
            }
        }
        return
    }
    Box(
        modifier = modifier.zixExpandedTouchTarget(buttonSize, targetSize)
    ) {
        Box(
            modifier = Modifier
                .size(targetSize)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .size(buttonSize)
                    .zixPressScale(interactionSource),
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
                        .size(buttonSize * 0.55f)
                        .align(Alignment.Center)
                )
            }
        }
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
    // Kyant LiquidToggle: pressed knob becomes a clear lens and
    // stretches horizontally (scaleX up, scaleY down a touch).
    val switchInteraction = remember { MutableInteractionSource() }
    val switchPressed by switchInteraction.collectIsPressedAsState()
    val thumbStretch by animateFloatAsState(
        targetValue = if (switchPressed) 1.35f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 250f),
        label = "switchThumbStretch"
    )

    // 5.8: the track is recorded as a Kyant backdrop and the
    // thumb is a real lens refracting it (Noam asked for real
    // glass on switches/buttons too), not a flat white disc.
    val trackBackdrop = rememberZixBackdropState()
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(50.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .toggleable(
                value = checked,
                interactionSource = switchInteraction,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = (-3).dp, y = (-3).dp)
                .size(width = 50.dp, height = 30.dp)
                .zixBackdropSource(trackBackdrop)
                .background(trackColor, RoundedCornerShape(15.dp))
        )
        // Glass thumb: opaque white at rest (iOS transient glass),
        // clear lens while pressed, stretched like a droplet.
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .graphicsLayer {
                    scaleX = thumbStretch
                    scaleY = 1f + (thumbStretch - 1f) * 0.4f
                }
                .shadow(3.dp, CircleShape)
                .zixGlass(
                    shape = CircleShape,
                    tint = Color.White.copy(
                        alpha = if (switchPressed) 0.18f else 0.55f
                    ),
                    useBackdrop = true,
                    backdrop = trackBackdrop,
                    recipe = ZixGlassRecipe.Button,
                    sheenAlpha = 0f,
                    rimAlpha = if (switchPressed) 0.9f else 0.5f,
                    blurRadius = (8f * (1f - (thumbStretch - 1f) / 0.35f)).dp,
                    lensHeight = (5f * (thumbStretch - 1f) / 0.35f).dp,
                    lensAmount = (10f * (thumbStretch - 1f) / 0.35f).dp,
                    chromaticAberration = (thumbStretch - 1f) / 0.35f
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

// Silver tab order (right to left in Hebrew RTL): chats, contacts,
// settings, profile. The bar code below is copied from the regular
// version (StyleGuard / zixgram-regular, ZixLiquidBottomBar) at
// Noam's request: same Animatable, same spring, same logical-offset
// geometry, same stretch math, same metrics and tab row. Only the
// tab order is the silver one, and the Kyant drawBackdrop lens is
// rendered through the silver AGSL engine (see note in the bar).
private val zixNavTabs = listOf(
    NavTabSpec(ZixTab.CHATS, "צ’אטים", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    NavTabSpec(ZixTab.CONTACTS, "אנשי קשר", Icons.Rounded.Group, Icons.Outlined.Group, "nav_contacts"),
    NavTabSpec(ZixTab.SETTINGS, "הגדרות", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
    NavTabSpec(ZixTab.PROFILE, "פרופיל", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

/**
 * The regular version's pill geometry, extracted verbatim as pure
 * functions so it is unit-testable. All values are in dp in LOGICAL
 * coordinates (distance from the start edge): Modifier.offset(x)
 * and the tab Row share the same layout-direction-aware coordinate
 * system, so the pill and the tabs can never disagree about
 * direction — in RTL a positive offset moves the pill left, exactly
 * like the Row lays out later tabs further left. This is why the
 * regular version's bubble never strands on the wrong tab.
 */
object ZixNavGeometry {
    /** Liquid stretch from travel distance + animation velocity. */
    fun stretchRatio(
        activeIndex: Int,
        currentPos: Float,
        velocity: Float,
        reduceMotion: Boolean
    ): Float {
        val travelDelta = abs(activeIndex - currentPos).coerceIn(0f, 1.5f)
        val velocityStretch = (abs(velocity) * 0.045f).coerceIn(0f, 0.36f)
        return if (reduceMotion) 0f else maxOf(travelDelta * 0.24f, velocityStretch)
    }

    fun pillWidth(tabWidth: Float, stretchRatio: Float): Float =
        tabWidth * (1f + stretchRatio)

    /** Logical offset of the pill's start edge, clamped inside the bar. */
    fun pillOffset(
        maxWidth: Float,
        tabCount: Int,
        currentPos: Float,
        pillWidth: Float
    ): Float {
        val tabWidth = maxWidth / tabCount
        val pillCenter = tabWidth * (currentPos + 0.5f)
        return (pillCenter - pillWidth / 2f)
            .coerceIn(0f, (maxWidth - pillWidth).coerceAtLeast(0f))
    }
}

/**
 * Bottom navigation copied from the regular version
 * (zixgram-regular `ZixLiquidBottomBar`), line for line in logic,
 * geometry, animation and tab row.
 *
 * Two minimal adaptations, both forced:
 * 1. Tab order stays the silver one (chats at the right in RTL).
 *    The regular list is reversed, which would flip the tabs; the
 *    geometry is index-based logical, so it works unchanged with
 *    either order.
 * 2. The lens is now the real Kyant drawBackdrop engine
 *    (backdrop 1.0.6 + capsule 2.1.3, ContinuousCapsule), same
 *    as the regular version, after upgrading Compose BOM to
 *    2026.02.01. reduceMotion maps to the performance setting.
 */
@Composable
fun ZixLiquidBottomBar(
    activeTab: ZixTab,
    unreadCount: Int,
    glassEnabled: Boolean,
    floatingEnabled: Boolean,
    onSelectTab: (ZixTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: ZixBackdropState? = LocalZixBackdrop.current
) {
    val c = LocalZixColors.current
    val glassSettings = LocalZixGlassSettings.current
    val reduceMotion = glassSettings.performance
    val activeIndex = zixNavTabs.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)

    val horizontalMargin = 14.dp
    val bottomLift = if (floatingEnabled) 14.dp else 10.dp

    val animatedIndex = remember { Animatable(activeIndex.toFloat()) }
    LaunchedEffect(activeIndex, reduceMotion) {
        if (reduceMotion) {
            animatedIndex.snapTo(activeIndex.toFloat())
        } else {
            animatedIndex.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 380f
                )
            )
        }
    }

    val canBubbleLens = glassEnabled &&
        backdrop != null &&
        !glassSettings.performance &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU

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
            shape = ContinuousCapsule,
            glassEnabled = glassEnabled,
            translucent = true,
            backdrop = backdrop,
            recipe = ZixGlassRecipe.TabBar
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val tabWidth = maxWidth / zixNavTabs.size
                val currentPos = animatedIndex.value.coerceIn(0f, zixNavTabs.lastIndex.toFloat())
                val stretchRatio = ZixNavGeometry.stretchRatio(
                    activeIndex = activeIndex,
                    currentPos = currentPos,
                    velocity = animatedIndex.velocity,
                    reduceMotion = reduceMotion
                )
                val pillWidth = tabWidth * (1f + stretchRatio)
                val pillOffset = ZixNavGeometry.pillOffset(
                    maxWidth = maxWidth.value,
                    tabCount = zixNavTabs.size,
                    currentPos = currentPos,
                    pillWidth = pillWidth.value
                ).dp

                // Morphing Apple iOS 26 Liquid Glass lens bubble sliding beneath sharp tab icons
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(pillWidth)
                        .fillMaxHeight()
                        .testTag("bottom_bar_sliding_pill")
                        .then(
                            if (canBubbleLens) {
                                Modifier.zixGlass(
                                    shape = ContinuousCapsule,
                                    tint = c.ac.copy(alpha = if (c.isDark) 0.14f else 0.10f),
                                    useBackdrop = true,
                                    backdrop = backdrop,
                                    recipe = ZixGlassRecipe.Indicator,
                                    // Fringe only while travelling;
                                    // settled, the bubble must not
                                    // magnify/tint the chat avatar
                                    // sitting right under the bar.
                                    chromaticAberration = if (stretchRatio > 0.02f) 1f else 0f,
                                    rimAlpha = 0.55f,
                                    scrimAlpha = if (c.isDark) 0.24f else 0.08f,
                                    dark = c.isDark
                                )
                            } else {
                                Modifier
                                    .clip(ContinuousCapsule)
                                    .background(
                                        c.acs.copy(alpha = if (c.isDark) 0.72f else 0.62f)
                                    )
                                    .border(
                                        width = 0.85.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (c.isDark) 0.42f else 0.88f),
                                                Color.White.copy(alpha = if (c.isDark) 0.12f else 0.28f)
                                            )
                                        ),
                                        shape = ContinuousCapsule
                                    )
                            }
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    zixNavTabs.forEach { spec ->
                        val isSelected = spec.tab == activeTab
                        val itemColor by animateColorAsState(
                            targetValue = if (isSelected) c.ac else c.ink,
                            animationSpec = tween(150),
                            label = "navItemColor"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(ContinuousCapsule)
                                .testTag(spec.testTag)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelectTab(spec.tab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(60.dp)
                                    .height(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) spec.activeIcon else spec.inactiveIcon,
                                    contentDescription = spec.label,
                                    tint = itemColor,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (spec.tab == ZixTab.CHATS && unreadCount > 0) {
                                    val badgeText = if (unreadCount > 99) "\u200E99+" else "\u200E$unreadCount"
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-1).dp, y = (-2).dp)
                                            .clip(ContinuousCapsule)
                                            .background(c.ac)
                                            .border(1.dp, Color.White.copy(alpha = 0.78f), ContinuousCapsule)
                                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = badgeText,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = spec.label,
                                color = itemColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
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
    // Generating the 512x512 bitmap on the main thread stalled a
    // frame on every login-link refresh; do it in the background
    // and show the placeholder until it lands.
    val bitmap by produceState<Bitmap?>(initialValue = null, content) {
        value = if (content.isBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) { generateQrBitmap(content, 512) }
        }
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
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "קוד QR לקישור מכשיר",
                modifier = Modifier.fillMaxSize()
            )
        } else if (content.isBlank()) {
            Text(
                text = "אין קוד להצגה",
                color = Color(0xFF141A22),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            CircularProgressIndicator(
                color = Color(0xFF141A22),
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.dp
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
        val dark = AndroidColor.parseColor("#111111")
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOffset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) dark else AndroidColor.WHITE
            }
        }
        bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        bmp
    }.getOrNull()
}
