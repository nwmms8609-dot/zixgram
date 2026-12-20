package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import android.graphics.RenderEffect as AndroidRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Real liquid-glass material, iOS 26 style.
 *
 * Adapted from Kyant0/AndroidLiquidGlass ("Backdrop",
 * https://github.com/Kyant0/AndroidLiquidGlass), Copyright 2025 Kyant,
 * Apache License 2.0 — the de-facto Compose Liquid Glass reference:
 * same pipeline (record backdrop -> vibrancy -> blur -> AGSL SDF lens
 * sampling outward -> flat surface tint -> directional highlight),
 * same material recipes and container colours, re-implemented against
 * this project's Compose 1.7 APIs. The published artifact cannot be
 * used directly here: backdrop 2.0.2 depends on JetBrains Compose
 * 1.13 and even backdrop 1.0.0 needs AndroidX Compose 1.9.4, while
 * this project ships Compose BOM 2024.09 (1.7); forcing either would
 * silently upgrade ui/foundation under an old Material3. So the core
 * is vendored-adapted with credit instead of the binary dependency.
 *
 * How it works:
 *  - Content that sits *behind* floating glass (the screen, the message
 *    list) is marked with [zixBackdropSource]. It records itself into a
 *    [GraphicsLayer] at full resolution every frame and draws that layer,
 *    so what you see is unchanged.
 *  - A floating glass surface ([zixGlass] with `useBackdrop = true`)
 *    draws the matching slice of that recorded layer through a
 *    RenderEffect chain, in this fixed order:
 *      vibrancy (saturation x1.5) -> blur -> SDF lens (AGSL, API 33+).
 *    The lens bends the backdrop near the rim: displacement is
 *    `circleMap(1 - depth / refractionHeight) * refractionAmount`
 *    along the rounded-rect SDF gradient, sampled *outward* like
 *    Kyant's shader (the rim shows a compressed image of what is just
 *    outside the surface; the recorded slice is padded so those
 *    samples exist). Displacement first, blur second.
 *  - On top of the refracted backdrop: ONE flat surface tint (Kyant's
 *    onDrawSurface — dark glass is #121212 at 40%, light #FAFAFA at
 *    40%) and a directional 45-degree specular highlight rim. No
 *    white sheen washes: stacked translucent white gradients are what
 *    made the previous version read as opaque grey plastic, and a
 *    sharper "interior" copy of the backdrop made text behind the
 *    glass legible-but-garbled. Content itself is never blurred; only
 *    the backdrop is. That contrast is what sells the glass.
 *
 * Degradation: API 31-32 get vibrancy + blur plus a fake magnified rim
 * band; below 31 the tint, sheen and rim carry the look. Without a
 * backdrop (cards in a list, dialogs) the same tint/rim/highlight
 * material is drawn, just with nothing to refract.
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

/**
 * User glass tuning (Settings > Chat > Appearance / Glass Lab).
 * [intensity] scales blur+lens+rim together; the three separate
 * sliders multiply on top. [clear] is Apple's Clear variant (almost
 * no tint/blur, media only); [performance] disables backdrop
 * sampling entirely (flat tint + rim, cheapest).
 */
data class ZixGlassSettings(
    val intensity: Float = 1f,
    val refraction: Float = 1f,
    val blur: Float = 1f,
    val rim: Float = 1f,
    val clear: Boolean = false,
    val performance: Boolean = false
)

val LocalZixGlassSettings = compositionLocalOf { ZixGlassSettings() }

@Composable
fun rememberZixBackdropState(): ZixBackdropState = remember { ZixBackdropState() }

/**
 * Marks this content as the backdrop that floating glass surfaces blur.
 * Recorded at full resolution, like Kyant's layerBackdrop: half-res
 * recording softened and slightly misaligned the slice, which read as
 * smeared text behind the glass.
 *
 * [visible] = false records without drawing (Kyant's alpha-0 accent
 * tab row): the content exists only so a lens can refract it.
 */
@Composable
fun Modifier.zixBackdropSource(
    state: ZixBackdropState,
    visible: Boolean = true
): Modifier {
    val layer = rememberGraphicsLayer()
    state.layer = layer
    return this
        .onGloballyPositioned { state.sourcePosition = it.positionInWindow() }
        .drawWithContent {
            layer.pivotOffset = Offset.Zero
            layer.scaleX = 1f
            layer.scaleY = 1f
            layer.record(
                density = this,
                layoutDirection = layoutDirection,
                size = IntSize(
                    size.width.toInt().coerceAtLeast(1),
                    size.height.toInt().coerceAtLeast(1)
                )
            ) {
                this@drawWithContent.drawContent()
            }
            if (visible) drawLayer(layer)
        }
}

/**
 * Material recipes per component, from the open-source Compose Liquid
 * Glass recreations (Apple publishes no numeric parameters). Thicker
 * glass raises both lens values together; more fog raises blur.
 * Pass one as `recipe` to [zixGlass] instead of tuning by hand.
 */
enum class ZixGlassRecipe(
    val blurRadius: Dp,
    val lensHeight: Dp,
    val lensAmount: Dp,
    /** 0 = off. 1 = the standard tiny spectral split; only for
     *  pressed/dragged lenses — always-on fringing looks fake. */
    val chromaticAberration: Float = 0f,
    /** Radial thick-glass component, for large surfaces. */
    val depthEffect: Boolean = false,
    /** Blur to use instead of [blurRadius] on dark theme, if different. */
    val darkBlurRadius: Dp? = null
) {
    Button(blurRadius = 2.dp, lensHeight = 12.dp, lensAmount = 24.dp),
    TabBar(blurRadius = 18.dp, lensHeight = 24.dp, lensAmount = 24.dp),
    Indicator(
        blurRadius = 0.dp, lensHeight = 10.dp, lensAmount = 14.dp,
        chromaticAberration = 1f
    ),
    Dialog(
        blurRadius = 16.dp, lensHeight = 24.dp, lensAmount = 48.dp,
        depthEffect = true, darkBlurRadius = 8.dp
    ),
    Sheet(
        blurRadius = 4.dp, lensHeight = 24.dp, lensAmount = 48.dp,
        depthEffect = true
    ),
    NavBar(blurRadius = 4.dp, lensHeight = 16.dp, lensAmount = 32.dp),
    Card(blurRadius = 0.dp, lensHeight = 16.dp, lensAmount = 32.dp);

    fun blurFor(dark: Boolean): Dp =
        if (dark) darkBlurRadius ?: blurRadius else blurRadius
}

/**
 * Kyant's container colour for floating glass (LiquidBottomTabs):
 * dark glass is near-black at 40%, light glass near-white at 40% —
 * a flat surface tint over the refracted backdrop, never a white
 * wash. White tints on dark theme are what turned the glass grey.
 */
fun zixGlassContainerColor(dark: Boolean): Color =
    if (dark) Color(0xFF121212).copy(alpha = 0.72f)
    else Color(0xFFFAFAFA).copy(alpha = 0.82f)

/**
 * AGSL lens, adapted from Kyant's RoundedRectRefraction shader
 * (Apache-2.0, see file header): rounded-rect SDF, displacement
 * `circleMap(1 - depth/refractionHeight) * refractionAmount` along
 * the SDF gradient, sampled OUTWARD (`coord + disp`) so the rim
 * compresses what sits just outside the surface. [offset] is the
 * padding of the recorded slice, so outward samples land on real
 * backdrop pixels instead of clamping at the slice edge.
 * Chromatic aberration follows Kyant's dispersion: intensity
 * proportional to (x*y)/(halfW*halfH) — strongest at the corners,
 * zero on the axes — and only runs while pressed/dragged.
 */
private const val ZIX_LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float2 offset;
uniform float cornerRadius;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float chromaticAberration;
uniform float depthEffect;

float circleMap(float x) {
    return 1.0 - sqrt(max(0.0, 1.0 - x * x));
}

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = size * 0.5;
    float2 p = (fragCoord - offset) - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float depth = -sdRoundRect(p, halfSize, r);
    if (refractionHeight <= 0.0 || refractionAmount <= 0.0 || depth >= refractionHeight) {
        return content.eval(fragCoord);
    }
    float e = 1.0;
    float2 grad = float2(
        sdRoundRect(p + float2(e, 0.0), halfSize, r)
            - sdRoundRect(p - float2(e, 0.0), halfSize, r),
        sdRoundRect(p + float2(0.0, e), halfSize, r)
            - sdRoundRect(p - float2(0.0, e), halfSize, r));
    float gradLen = length(grad);
    float2 normal = gradLen > 0.001 ? grad / gradLen : float2(0.0, -1.0);
    float t = clamp(1.0 - depth / refractionHeight, 0.0, 1.0);
    float displacement = circleMap(t) * refractionAmount;
    float2 dir = normal;
    if (depthEffect > 0.5) {
        float pLen = length(p);
        float2 radial = pLen > 0.001 ? p / pLen : normal;
        dir = normalize(normal + radial * 0.6);
    }
    float2 disp = dir * displacement;
    float2 sampleCoord = fragCoord + disp;
    if (chromaticAberration > 0.0) {
        float intensity = chromaticAberration *
            ((p.x * p.y) / max(halfSize.x * halfSize.y, 1.0));
        float2 split = disp * intensity;
        half4 center = content.eval(sampleCoord);
        half red = content.eval(sampleCoord + split).r;
        half blue = content.eval(sampleCoord - split).b;
        return half4(red, center.g, blue, center.a);
    }
    return content.eval(sampleCoord);
}
"""


/** Vibrancy: saturation x1.5, compensating for blur desaturation. */
@RequiresApi(Build.VERSION_CODES.S)
private fun vibrancyEffect(): AndroidRenderEffect =
    AndroidRenderEffect.createColorFilterEffect(
        ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.5f) })
    )

@RequiresApi(Build.VERSION_CODES.S)
private fun blurEffect(radiusPx: Float): AndroidRenderEffect =
    AndroidRenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun shaderEffect(shader: RuntimeShader): AndroidRenderEffect =
    AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")

/**
 * The material chain: vibrancy -> blur -> lens. [lensShader] is null
 * below API 33 (or when the lens is disabled), leaving vibrancy+blur.
 */
@RequiresApi(Build.VERSION_CODES.S)
private fun glassRenderEffect(blurPx: Float, lensShader: RuntimeShader?): ComposeRenderEffect {
    var effect = vibrancyEffect()
    if (blurPx > 0f) {
        effect = AndroidRenderEffect.createChainEffect(blurEffect(blurPx), effect)
    }
    if (lensShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        effect = AndroidRenderEffect.createChainEffect(shaderEffect(lensShader), effect)
    }
    return effect.asComposeRenderEffect()
}


/**
 * Liquid-glass material for one surface, Kyant pipeline:
 * vibrancy -> blur -> outward SDF lens over the backdrop slice,
 * then ONE flat surface [tint], then the directional highlight rim.
 * No sheen washes, no sharper interior copy — those two are what
 * made the previous version opaque grey with garbled text behind it.
 *
 * With [useBackdrop] and a [LocalZixBackdrop] present, the real
 * content behind the surface is refracted and blurred. The recorded
 * slice is padded by lens amount + blur on every side so the lens
 * can sample outward past the surface edge, like Kyant sampling the
 * full backdrop layer.
 *
 * [backdropOverlay] is a second recorded layer drawn into the same
 * slice before the effect chain — Kyant's combined backdrop. The
 * tab-bar lens uses it for the accent-coloured tab row, so the
 * labels under the lens come from the refracted accent copy and
 * cover the regular row exactly, instead of double-printing.
 *
 * Without a backdrop (cards in a list, dialogs, older Android) the
 * flat tint + highlight rim carry the material. [sheenAlpha] is
 * kept for call-site compatibility and ignored: Kyant glass has no
 * sheen wash. [rimAlpha] scales the highlight (0.6 = Kyant's
 * Highlight.Default white 50%).
 */
@Composable
fun Modifier.zixGlass(
    shape: Shape,
    tint: Color,
    useBackdrop: Boolean = false,
    backdrop: ZixBackdropState? = null,
    backdropOverlay: ZixBackdropState? = null,
    blurRadius: Dp = 8.dp,
    sheenAlpha: Float = 0.24f,
    rimAlpha: Float = 0.60f,
    refraction: Float = 1f,
    scrimAlpha: Float = 0f,
    lensHeight: Dp = 24.dp,
    lensAmount: Dp = 24.dp,
    chromaticAberration: Float = 0f,
    depthEffect: Boolean = false,
    recipe: ZixGlassRecipe? = null,
    dark: Boolean = false
): Modifier {
    val settings = LocalZixGlassSettings.current
    val backdrop = if (useBackdrop && !settings.performance) {
        backdrop ?: LocalZixBackdrop.current
    } else null

    val clearScale = if (settings.clear) 0.25f else 1f
    val effBlurRadius = ((recipe?.blurFor(dark) ?: blurRadius).value *
        settings.intensity * settings.blur * clearScale).dp
    val effLensHeight = (recipe?.lensHeight ?: lensHeight)
    val effLensAmount = ((recipe?.lensAmount ?: lensAmount).value *
        settings.intensity * settings.refraction).dp
    val effChromaticAberration = maxOf(recipe?.chromaticAberration ?: 0f, chromaticAberration)
    val effDepthEffect = recipe?.depthEffect ?: depthEffect

    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(ZIX_LENS_AGSL)
        } else {
            null
        }
    }

    val density = LocalDensity.current
    val blurPx = with(density) { effBlurRadius.toPx() }
    val lensEnabled = refraction > 0f &&
        effLensHeight.value > 0f && effLensAmount.value > 0f
    val activeLensShader = if (lensEnabled) lensShader else null

    val glassEffect = remember(blurPx, activeLensShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            glassRenderEffect(blurPx, activeLensShader)
        } else {
            null
        }
    }

    val blurLayer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInWindow() }
        .drawWithContent {
            val outline = shape.createOutline(size, layoutDirection, this)
            val cornerPx = when (outline) {
                is Outline.Rounded -> maxOf(
                    outline.roundRect.topLeftCornerRadius.x,
                    outline.roundRect.topRightCornerRadius.x,
                    outline.roundRect.bottomRightCornerRadius.x,
                    outline.roundRect.bottomLeftCornerRadius.x
                )
                is Outline.Rectangle -> 0f
                is Outline.Generic -> minOf(size.width, size.height) / 2f
            }.coerceAtMost(minOf(size.width, size.height) / 2f)
            clipOutline(outline) {
                val source = backdrop?.layer
                if (source != null && size.width > 0f && size.height > 0f) {
                    val minDim = minOf(size.width, size.height)
                    val lensHeightPx = effLensHeight.toPx().coerceAtMost(minDim / 2f)
                    val lensAmountPx = (effLensAmount.toPx() * refraction)
                        .coerceAtMost(minDim * 0.35f)
                    // Pad the slice so outward lens samples and the
                    // blur kernel read real backdrop past the edge.
                    val pad = lensAmountPx + blurPx
                    activeLensShader?.apply {
                        setFloatUniform("size", size.width, size.height)
                        setFloatUniform("offset", pad, pad)
                        setFloatUniform("cornerRadius", cornerPx)
                        setFloatUniform("refractionHeight", lensHeightPx)
                        setFloatUniform("refractionAmount", lensAmountPx)
                        setFloatUniform("chromaticAberration", effChromaticAberration)
                        setFloatUniform("depthEffect", if (effDepthEffect) 1f else 0f)
                    }
                    val dx = backdrop.sourcePosition.x - position.x + pad
                    val dy = backdrop.sourcePosition.y - position.y + pad
                    val overlay = backdropOverlay?.layer
                    val odx = if (backdropOverlay != null) {
                        backdropOverlay.sourcePosition.x - position.x + pad
                    } else 0f
                    val ody = if (backdropOverlay != null) {
                        backdropOverlay.sourcePosition.y - position.y + pad
                    } else 0f
                    blurLayer.renderEffect = glassEffect
                    blurLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = IntSize(
                            (size.width + pad * 2).toInt().coerceAtLeast(1),
                            (size.height + pad * 2).toInt().coerceAtLeast(1)
                        )
                    ) {
                        withTransform({ translate(dx, dy) }) {
                            drawLayer(source)
                        }
                        if (overlay != null) {
                            withTransform({ translate(odx, ody) }) {
                                drawLayer(overlay)
                            }
                        }
                    }
                    withTransform({ translate(-pad, -pad) }) {
                        drawLayer(blurLayer)
                    }
                }
                if (scrimAlpha > 0f) {
                    // Readability scrim behind text over busy media.
                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                }
                // ONE flat surface tint, Kyant onDrawSurface style.
                // Clear variant keeps only a whisper of tint.
                drawRect(
                    if (settings.clear) tint.copy(alpha = tint.alpha * 0.25f)
                    else tint
                )
            }
            // Directional specular highlight rim: light at 45 degrees,
            // white ~50% at rimAlpha 0.6 (Kyant Highlight.Default),
            // additive, weaker counter-lobe opposite.
            val highlightAlpha = (0.50f * (rimAlpha / 0.60f) * settings.intensity * settings.rim).coerceIn(0f, 0.85f)
            if (highlightAlpha > 0f) {
                val diag = (size.width + size.height) / 2f
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        0f to Color.White.copy(alpha = highlightAlpha),
                        0.35f to Color.White.copy(alpha = highlightAlpha * 0.18f),
                        0.65f to Color.Transparent,
                        1f to Color.White.copy(alpha = highlightAlpha * 0.38f),
                        start = Offset(0f, 0f),
                        end = Offset(diag, diag)
                    ),
                    style = Stroke(width = 1.dp.toPx()),
                    blendMode = BlendMode.Plus
                )
            }
            drawContent()
        }
}
