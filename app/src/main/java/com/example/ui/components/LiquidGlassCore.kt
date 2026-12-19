package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Real liquid-glass backdrop blur, iOS style, without a third-party
 * dependency (current Haze releases require a much newer Compose than
 * this project ships).
 *
 * How it works, the same way Haze does it:
 *  - Content that sits *behind* floating glass (the screen, the message
 *    list) is marked with [zixBackdropSource]. It records itself into a
 *    [GraphicsLayer] at half resolution every frame and draws that layer,
 *    so what you see is unchanged.
 *  - A floating glass surface ([zixGlass] with `useBackdrop = true`)
 *    draws the matching slice of that recorded layer through a real
 *    RenderEffect blur (API 31+; a no-op below, where the tint carries
 *    the look), then a translucent tint, a top-light sheen gradient and
 *    a bright rim highlight — refraction-style edge lighting.
 *
 * The backdrop state is provided through [LocalZixBackdrop] only to the
 * floating siblings of the source (bottom nav, chat header, composer),
 * never to the source content itself, so a glass surface can never try
 * to blur a layer that is currently recording it.
 */
/** clipOutline equivalent for this Compose version (1.7 has no DrawScope.clipOutline). */
private fun DrawScope.clipOutline(outline: Outline, block: DrawScope.() -> Unit) {
    val path = when (outline) {
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Generic -> outline.path
    }
    clipPath(path, block = block)
}

class ZixBackdropState {
    var layer: GraphicsLayer? = null
    var sourcePosition: Offset by mutableStateOf(Offset.Zero)
}

val LocalZixBackdrop = compositionLocalOf<ZixBackdropState?> { null }

@Composable
fun rememberZixBackdropState(): ZixBackdropState = remember { ZixBackdropState() }

/**
 * Marks this content as the backdrop that floating glass surfaces blur.
 * Recorded at half resolution: the result is blurred anyway, and this
 * keeps scrolling lists cheap.
 */
@Composable
fun Modifier.zixBackdropSource(state: ZixBackdropState): Modifier {
    val layer = rememberGraphicsLayer()
    state.layer = layer
    return this
        .onGloballyPositioned { state.sourcePosition = it.positionInWindow() }
        .drawWithContent {
            val w = (size.width / 2f).toInt().coerceAtLeast(1)
            val h = (size.height / 2f).toInt().coerceAtLeast(1)
            layer.transformOrigin = TransformOrigin(0f, 0f)
            layer.scaleX = 2f
            layer.scaleY = 2f
            layer.record(density = this, layoutDirection = layoutDirection, size = IntSize(w, h)) {
                withTransform({ scale(0.5f, 0.5f, Offset.Zero) }) {
                    this@drawWithContent.drawContent()
                }
            }
            drawLayer(layer)
        }
}

/**
 * Liquid-glass material for one surface.
 *
 * With [useBackdrop] and a [LocalZixBackdrop] present, the real content
 * behind the surface is blurred and tinted. Without a backdrop (cards
 * inside a scrolling list, dialogs, older Android) it falls back to the
 * same material look: translucent tint gradient, top sheen, rim
 * highlight and a soft inner bottom shade, so every surface still reads
 * as glass and text stays readable.
 */
@Composable
fun Modifier.zixGlass(
    shape: Shape,
    tint: Color,
    useBackdrop: Boolean = false,
    backdrop: ZixBackdropState? = null,
    blurRadius: Dp = 26.dp,
    sheenAlpha: Float = 0.16f,
    rimAlpha: Float = 0.38f
): Modifier {
    val backdrop = if (useBackdrop) (backdrop ?: LocalZixBackdrop.current) else null
    val blurLayer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInWindow() }
        .drawWithContent {
            val outline = shape.createOutline(size, layoutDirection, this)
            clipOutline(outline) {
                val source = backdrop?.layer
                if (source != null && size.width > 0f && size.height > 0f) {
                    // Real backdrop blur: draw the slice of the recorded
                    // background that sits exactly behind this surface,
                    // through a RenderEffect blur.
                    val radiusPx = blurRadius.toPx()
                    blurLayer.renderEffect =
                        androidx.compose.ui.graphics.BlurEffect(
                            radiusPx,
                            radiusPx,
                            androidx.compose.ui.graphics.TileMode.Clamp
                        )
                    val dx = backdrop.sourcePosition.x - position.x
                    val dy = backdrop.sourcePosition.y - position.y
                    blurLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = IntSize(
                            size.width.toInt().coerceAtLeast(1),
                            size.height.toInt().coerceAtLeast(1)
                        )
                    ) {
                        withTransform({ translate(dx, dy) }) {
                            drawLayer(source)
                        }
                    }
                    drawLayer(blurLayer)
                }
                // Translucent tint, lighter at the top where light hits.
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            tint.copy(alpha = (tint.alpha * 0.82f).coerceIn(0f, 1f)),
                            tint,
                            tint.copy(alpha = (tint.alpha * 1.06f).coerceIn(0f, 1f))
                        )
                    )
                )
                // Refraction sheen: bright band at the top edge fading
                // down, faint shade at the bottom — the iOS glass cue.
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = sheenAlpha),
                        0.35f to Color.White.copy(alpha = sheenAlpha * 0.25f),
                        0.7f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.10f)
                    )
                )
            }
            // Rim highlight: bright along the top, dissolving at the
            // bottom, like light catching a rounded glass edge.
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = rimAlpha),
                        Color.White.copy(alpha = rimAlpha * 0.35f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                style = Stroke(width = 1.dp.toPx())
            )
            drawContent()
        }
}
