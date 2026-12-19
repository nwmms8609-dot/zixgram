package com.example.ui.components

import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    val tint = when {
        translucent && c.isDark -> Color.White.copy(alpha = 0.09f)
        translucent -> Color.White.copy(alpha = 0.45f)
        c.isDark -> c.card.copy(alpha = 0.80f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = if (translucent) 14.dp else 3.dp,
                shape = shape,
                ambientColor = c.sh,
                spotColor = c.sh
            )
            .zixGlass(
                shape = shape,
                tint = tint,
                useBackdrop = translucent,
                backdrop = backdrop,
                sheenAlpha = if (c.isDark) 0.26f else 0.40f,
                rimAlpha = if (c.isDark) 0.62f else 0.75f
            ),
        content = content
    )
}

/**
 * Liquid press feedback shared by glass buttons across the app: the
 * glass swells slightly under the finger (iOS liquid glass grows and
 * brightens on touch instead of shrinking) and springs back on release.
 * Cheap (one float animation) so lists stay smooth.
 */
@Composable
fun Modifier.zixPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 1.07f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "zixPressScale"
    )
    return this.scale(scale)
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
    if (!showBackground) {
        // Bare white icon, like the Telegram chat-list header.
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = zixRipple(),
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
        backdrop = backdrop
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
 * translucent tint, rim highlight. The selection is a glass pill you can
 * grab with your finger and drag left/right — it follows the finger
 * continuously, swells while held, icons light up as it passes over
 * them, and on release it springs to the nearest tab and selects it.
 * A plain tap also works: the pill glides to the tapped tab.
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

    // Continuous pill position in tab units (0 = first tab, at the right
    // in RTL). Dragging snaps it to the finger; otherwise it springs.
    val pillIndex = remember { androidx.compose.animation.core.Animatable(activeIndex.toFloat()) }
    var pressed by remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragging by remember { androidx.compose.runtime.mutableStateOf(false) }
    val held = pressed || dragging
    androidx.compose.runtime.LaunchedEffect(activeIndex, held) {
        if (!held) {
            pillIndex.animateTo(
                activeIndex.toFloat(),
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }
    val pillScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (held) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "navPillSwell"
    )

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
            translucent = true
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val tabWidth = maxWidth / zixNavTabs.size
                val density = androidx.compose.ui.platform.LocalDensity.current
                val barWidthPx = with(density) { maxWidth.toPx() }
                val tabWidthPx = with(density) { tabWidth.toPx() }

                fun logicalIndexAt(xPx: Float): Float {
                    val fraction = (xPx / barWidthPx).coerceIn(0f, 1f)
                    val raw = if (isRtl) {
                        (1f - fraction) * zixNavTabs.size - 0.5f
                    } else {
                        fraction * zixNavTabs.size - 0.5f
                    }
                    return raw.coerceIn(0f, (zixNavTabs.size - 1).toFloat())
                }

                fun settleAndSelect() {
                    pressed = false
                    dragging = false
                    val target = pillIndex.value.toInt().let {
                        if (pillIndex.value - it >= 0.5f) it + 1 else it
                    }.coerceIn(0, zixNavTabs.size - 1)
                    scope.launch {
                        pillIndex.animateTo(
                            target.toFloat(),
                            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                    onSelectTab(zixNavTabs[target].tab)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Tap: pill glides to the touched tab and selects.
                        .pointerInput(barWidthPx, isRtl) {
                            detectTapGestures(
                                onPress = { offset ->
                                    pressed = true
                                    scope.launch {
                                        pillIndex.animateTo(
                                            logicalIndexAt(offset.x),
                                            spring(
                                                dampingRatio = 0.8f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                    val released = tryAwaitRelease()
                                    if (released && !dragging) settleAndSelect() else pressed = false
                                }
                            )
                        }
                        // Drag: grab the glass and slide it left/right;
                        // it follows the finger exactly, then springs to
                        // the nearest tab on release.
                        .pointerInput(barWidthPx, isRtl) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    dragging = true
                                    scope.launch {
                                        pillIndex.animateTo(
                                            logicalIndexAt(offset.x),
                                            spring(
                                                dampingRatio = 0.85f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    scope.launch {
                                        pillIndex.snapTo(logicalIndexAt(change.position.x))
                                    }
                                },
                                onDragEnd = { settleAndSelect() },
                                onDragCancel = { settleAndSelect() }
                            )
                        }
                ) {
                    // The draggable glass pill. Brighter than the bar,
                    // with its own rim highlight and soft shadow; it
                    // swells while held, like iOS liquid glass.
                    Box(
                        modifier = Modifier
                            .absoluteOffset {
                                val travel = tabWidthPx * pillIndex.value
                                androidx.compose.ui.unit.IntOffset(
                                    x = (if (isRtl) -travel else travel).toInt(),
                                    y = 0
                                )
                            }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = c.sh, spotColor = c.sh)
                            .zixGlass(
                                shape = RoundedCornerShape(28.dp),
                                tint = if (c.isDark) {
                                    Color.White.copy(alpha = 0.20f)
                                } else {
                                    Color.White.copy(alpha = 0.55f)
                                },
                                useBackdrop = true,
                                sheenAlpha = if (c.isDark) 0.38f else 0.55f,
                                rimAlpha = if (c.isDark) 0.80f else 0.90f,
                                refraction = 1.7f
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        zixNavTabs.forEachIndexed { index, spec ->
                            // How close the glass pill is to this tab:
                            // icons light up and grow as it passes over.
                            val proximity = (1f - kotlin.math.abs(pillIndex.value - index))
                                .coerceIn(0f, 1f)
                            val selectedColor =
                                if (c.isDark) ZixSelectedTextDark else c.ac
                            val itemColor = androidx.compose.ui.graphics.lerp(
                                c.mut, selectedColor, proximity
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag(spec.testTag)
                                    .semantics {
                                        contentDescription = spec.label
                                        onClick {
                                            onSelectTab(spec.tab)
                                            true
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer {
                                            val s = 1f + 0.10f * proximity
                                            scaleX = s
                                            scaleY = s
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (proximity > 0.5f) {
                                            spec.activeIcon
                                        } else {
                                            spec.inactiveIcon
                                        },
                                        contentDescription = spec.label,
                                        tint = itemColor,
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
                                                .background(if (c.isDark) ZixUnreadBadge else c.ac)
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
                                    color = itemColor,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (proximity > 0.5f) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Medium
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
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
