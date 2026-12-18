package com.example.ui.components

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
 * Flat Telegram-style surface: opaque card color (#17212B in dark),
 * no gradient, no bright glass border, no big shadow. The name is kept
 * for compatibility with existing call sites. Only floating bars
 * (bottom nav) pass [translucent] = true for a slightly see-through
 * dark pill like the original Telegram app.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    glassEnabled: Boolean = true,
    translucent: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalZixColors.current
    Box(
        modifier = modifier
            .shadow(
                elevation = if (translucent) 4.dp else 0.dp,
                shape = shape,
                ambientColor = c.sh,
                spotColor = c.sh
            )
            .clip(shape)
            .background(if (translucent) c.gl else c.card),
        content = content
    )
}

/**
 * Spring press feedback shared by buttons across the app: scales down
 * slightly while pressed and springs back on release. Cheap (one float
 * animation, no recomposition of siblings) so lists stay smooth.
 */
@Composable
fun Modifier.zixPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.92f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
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
    showBackground: Boolean = true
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
        glassEnabled = glassEnabled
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
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White)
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

    // Telegram-style floating pill: dark #1C2733 (slightly translucent,
    // the only place translucency is allowed), ~64dp tall, full capsule.
    // floatingEnabled is kept for settings compatibility; the pill is
    // always floating now, it just sits a little lower when disabled.
    val horizontalMargin = 14.dp
    val bottomLift = if (floatingEnabled) 12.dp else 8.dp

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
                .height(64.dp),
            shape = RoundedCornerShape(32.dp),
            glassEnabled = glassEnabled,
            translucent = true
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val tabWidth = maxWidth / zixNavTabs.size
                // In RTL the first tab sits at the right and the pill is
                // anchored at the start (right) edge, so it slides left
                // with a negative offset; mirror in LTR. A short tween
                // (not a spring) so the indicator glides straight to the
                // target tab and can never overshoot past the bar's edge
                // or bounce; the target is clamped inside the bar too.
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                val maxPillTravel = tabWidth * (zixNavTabs.size - 1)
                val pillTarget = (tabWidth * activeIndex)
                    .coerceIn(0.dp, maxPillTravel)
                val pillOffset by animateDpAsState(
                    targetValue = if (isRtl) -pillTarget else pillTarget,
                    animationSpec = tween(220, easing = ZixAnim.Decelerate),
                    label = "navSlidingPill"
                )

                // Sliding selected pill: dark blue #2B5278 in dark theme
                // (c.acs), concentric with the outer capsule.
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.acs)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    zixNavTabs.forEach { spec ->
                        val tabInteraction = remember(spec.tab) { MutableInteractionSource() }
                        val isSelected = spec.tab == activeTab
                        val itemColor by animateColorAsState(
                            targetValue = if (isSelected) (if (c.isDark) ZixSelectedTextDark else c.ac) else c.mut,
                            animationSpec = tween(150),
                            label = "navItemColor"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                // Same capsule radius as the sliding pill
                                // so the press ripple matches its shape.
                                // No press-scale: Telegram tabs don't shrink,
                                // and scaling made icon+label jump.
                                .clip(RoundedCornerShape(26.dp))
                                .testTag(spec.testTag)
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = zixRipple(c.ink.copy(alpha = 0.08f))
                                ) { onSelectTab(spec.tab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Icon box hugs the icon so the unread badge
                            // can sit right on its top corner, Telegram
                            // style, instead of floating at the edge of a
                            // wide box. The icon swaps instantly (filled
                            // when selected) — no crossfade ghosting.
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) spec.activeIcon else spec.inactiveIcon,
                                    contentDescription = spec.label,
                                    tint = itemColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (spec.tab == ZixTab.CHATS && unreadCount > 0) {
                                    val badgeText = if (unreadCount > 99) "\u200E99+" else "\u200E$unreadCount"
                                    // Small capsule badge: 16dp tall, at
                                    // least 16dp wide (a circle for one
                                    // digit), growing only as the number
                                    // needs. Anchored to the icon's top-end
                                    // corner and nudged half outside it;
                                    // offset x is physical, so mirror in RTL.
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
                                fontWeight = FontWeight.Medium,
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
