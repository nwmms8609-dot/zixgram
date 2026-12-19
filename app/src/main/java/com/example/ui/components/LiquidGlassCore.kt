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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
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
 * Real liquid-glass material, iOS 26 style, without a third-party
 * dependency (current Haze releases require a much newer Compose than
 * this project ships).
 *
 * How it works:
 *  - Content that sits *behind* floating glass (the screen, the message
 *    list) is marked with [zixBackdropSource]. It records itself into a
 *    [GraphicsLayer] at half resolution every frame and draws that layer,
 *    so what you see is unchanged.
 *  - A floating glass surface ([zixGlass] with `useBackdrop = true`)
 *    draws the matching slice of that recorded layer through a
 *    RenderEffect chain, in this fixed order:
 *      vibrancy (saturation x1.5) -> blur -> SDF lens (AGSL, API 33+).
 *    The lens bends the backdrop near the rim: displacement is
 *    `circleMap(1 - depth / refractionHeight) * refractionAmount`
 *    along the rounded-rect SDF gradient, so the flat interior stays
 *    comparatively clear while the bevel refracts — displacement
 *    first, blur second, like real Liquid Glass.
 *  - On top of the refracted backdrop: translucent tint, top-light
 *    sheen, a bottom inner shadow, a thin dark refraction line, a
 *    bright edge and a directional 45-degree specular highlight
 *    (white ~50%, additive). Content itself is never blurred; only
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
            layer.pivotOffset = Offset.Zero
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
    TabBar(blurRadius = 8.dp, lensHeight = 24.dp, lensAmount = 24.dp),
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
 * AGSL lens: rounded-rect SDF, displacement along its gradient.
 * The sample is pulled *inward* (toward the centre), which magnifies
 * the interior through the rim and — unlike outward sampling — never
 * reads outside the recorded backdrop slice, so no padding is needed.
 * Chromatic aberration splits R/B by ~0.018 of the displacement,
 * boosted at the corners, and only runs when the uniform is > 0.
 */
private const val ZIX_LENS_AGSL = """
uniform shader content;
uniform float2 size;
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
    float2 p = fragCoord - halfSize;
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
    float2 sampleCoord = fragCoord - disp;
    if (chromaticAberration > 0.0) {
        float2 corner = abs(p) / max(halfSize, float2(1.0));
        float cornerBoost = 0.5 + corner.x * corner.y;
        float2 split = disp * (0.018 * chromaticAberration * cornerBoost);
        half4 center = content.eval(sampleCoord);
        half red = content.eval(sampleCoord - split).r;
        half blue = content.eval(sampleCoord + split).b;
        return half4(red, center.g, blue, center.a);
    }
    return content.eval(sampleCoord);
}
"""

/**
 * AGSL interior fade: alpha ramps in with SDF depth so a sharper copy
 * of the backdrop can be cross-faded over the blurred+refracted one —
 * the interior ends up less blurred than the rim, with no hard seam.
 * Scaling the whole premultiplied colour keeps the cross-fade exact.
 */
private const val ZIX_INTERIOR_FADE_AGSL = """
uniform shader content;
uniform float2 size;
uniform float cornerRadius;
uniform float fadeBand;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    half4 c = content.eval(fragCoord);
    float2 halfSize = size * 0.5;
    float2 p = fragCoord - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float depth = -sdRoundRect(p, halfSize, r);
    float a = smoothstep(fadeBand * 0.35, fadeBand, depth);
    return c * half(a);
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

/** Sharper interior copy: vibrancy -> quarter blur -> SDF alpha fade. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun interiorRenderEffect(blurPx: Float, fadeShader: RuntimeShader): ComposeRenderEffect {
    var effect = vibrancyEffect()
    val interiorBlurPx = blurPx * 0.25f
    if (interiorBlurPx > 0f) {
        effect = AndroidRenderEffect.createChainEffect(blurEffect(interiorBlurPx), effect)
    }
    effect = AndroidRenderEffect.createChainEffect(shaderEffect(fadeShader), effect)
    return effect.asComposeRenderEffect()
}

/**
 * Liquid-glass material for one surface.
 *
 * With [useBackdrop] and a [LocalZixBackdrop] present, the real content
 * behind the surface is refracted, blurred and tinted. Without a
 * backdrop (cards inside a scrolling list, dialogs, older Android) it
 * falls back to the same material look: translucent tint gradient, top
 * sheen, rim highlight and a soft inner bottom shade, so every surface
 * still reads as glass and text stays readable.
 *
 * Defaults are the tab-bar recipe (blur 8dp, lens 24/24dp). Passing a
 * [recipe] overrides [blurRadius], [lensHeight], [lensAmount],
 * [chromaticAberration] and [depthEffect] with the recipe's values —
 * pass one or the other, not both. [dark] only matters for recipes
 * whose blur differs by theme (Dialog).
 *
 * [refraction] scales the lens amount (1 = recipe value, 0 = no lens);
 * existing callers that tuned it keep their relative emphasis.
 * [chromaticAberration] is 0 (off) by default; pass ~1 only while a
 * lens is pressed/dragged, scaled by press progress if animated.
 */
@Composable
fun Modifier.zixGlass(
    shape: Shape,
    tint: Color,
    useBackdrop: Boolean = false,
    backdrop: ZixBackdropState? = null,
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
    val backdrop = if (useBackdrop) (backdrop ?: LocalZixBackdrop.current) else null

    val effBlurRadius = recipe?.blurFor(dark) ?: blurRadius
    val effLensHeight = recipe?.lensHeight ?: lensHeight
    val effLensAmount = recipe?.lensAmount ?: lensAmount
    val effChromaticAberration = maxOf(recipe?.chromaticAberration ?: 0f, chromaticAberration)
    val effDepthEffect = recipe?.depthEffect ?: depthEffect

    // Shaders are created once per surface, never per frame; only
    // their uniforms are updated, in the draw phase below.
    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(ZIX_LENS_AGSL)
        } else {
            null
        }
    }
    val interiorFadeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(ZIX_INTERIOR_FADE_AGSL)
        } else {
            null
        }
    }

    val density = LocalDensity.current
    val blurPx = with(density) { effBlurRadius.toPx() }
    val lensEnabled = refraction > 0f &&
        effLensHeight.value > 0f && effLensAmount.value > 0f
    val activeLensShader = if (lensEnabled) lensShader else null
    // The sharper interior only pays off when there is real blur to
    // contrast against; with blur 0 (indicator, card) it is skipped.
    val activeInteriorShader =
        if (blurPx > with(density) { 1.dp.toPx() }) interiorFadeShader else null

    val glassEffect = remember(blurPx, activeLensShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            glassRenderEffect(blurPx, activeLensShader)
        } else {
            null
        }
    }
    val interiorEffect = remember(blurPx, activeInteriorShader) {
        val shader = activeInteriorShader
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            interiorRenderEffect(blurPx, shader)
        } else {
            null
        }
    }

    val blurLayer = rememberGraphicsLayer()
    val interiorLayer = rememberGraphicsLayer()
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
                    // Cap the lens to the surface: a 24dp displacement
                    // on a 28dp chip would sample past its centre.
                    val lensHeightPx = effLensHeight.toPx().coerceAtMost(minDim / 2f)
                    val lensAmountPx = (effLensAmount.toPx() * refraction)
                        .coerceAtMost(minDim * 0.35f)
                    activeLensShader?.apply {
                        setFloatUniform("size", size.width, size.height)
                        setFloatUniform("cornerRadius", cornerPx)
                        setFloatUniform("refractionHeight", lensHeightPx)
                        setFloatUniform("refractionAmount", lensAmountPx)
                        setFloatUniform("chromaticAberration", effChromaticAberration)
                        setFloatUniform("depthEffect", if (effDepthEffect) 1f else 0f)
                    }
                    activeInteriorShader?.apply {
                        setFloatUniform("size", size.width, size.height)
                        setFloatUniform("cornerRadius", cornerPx)
                        setFloatUniform(
                            "fadeBand",
                            maxOf(lensHeightPx, blurPx * 2f).coerceAtMost(minDim / 2f)
                        )
                    }
                    val dx = backdrop.sourcePosition.x - position.x
                    val dy = backdrop.sourcePosition.y - position.y
                    val layerSize = IntSize(
                        size.width.toInt().coerceAtLeast(1),
                        size.height.toInt().coerceAtLeast(1)
                    )
                    // Vibrancy -> blur -> lens over the backdrop slice
                    // that sits exactly behind this surface.
                    blurLayer.renderEffect = glassEffect
                    blurLayer.record(
                        density = this,
                        layoutDirection = layoutDirection,
                        size = layerSize
                    ) {
                        withTransform({ translate(dx, dy) }) {
                            drawLayer(source)
                        }
                    }
                    drawLayer(blurLayer)
                    // Sharper interior, feathered in by SDF depth, so
                    // the middle of the glass is less blurred than
                    // its refracting rim.
                    if (interiorEffect != null) {
                        interiorLayer.renderEffect = interiorEffect
                        interiorLayer.record(
                            density = this,
                            layoutDirection = layoutDirection,
                            size = layerSize
                        ) {
                            withTransform({ translate(dx, dy) }) {
                                drawLayer(source)
                            }
                        }
                        drawLayer(interiorLayer)
                    }
                    // Below API 33 there is no shader lens: fake it by
                    // redrawing the blurred backdrop magnified about
                    // the centre, clipped to a rim band.
                    if (lensShader == null && refraction > 0f) {
                        val edge = (minDim * 0.20f)
                            .coerceIn(4.dp.toPx(), 16.dp.toPx())
                        val band = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addPath(
                                when (outline) {
                                    is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
                                    is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                                    is Outline.Generic -> outline.path
                                }
                            )
                            val inset = edge
                            if (size.width > inset * 2 && size.height > inset * 2) {
                                val r = (minDim / 2f - inset).coerceAtLeast(0f)
                                addRoundRect(
                                    RoundRect(
                                        left = inset, top = inset,
                                        right = size.width - inset,
                                        bottom = size.height - inset,
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                )
                            }
                        }
                        val mag = 1f + 0.10f * refraction
                        clipPath(band) {
                            withTransform({
                                scale(mag, mag, Offset(size.width / 2f, size.height / 2f))
                            }) {
                                drawLayer(blurLayer)
                            }
                            // Brighten the bent rim so the edge catches light.
                            drawRect(Color.White.copy(alpha = 0.10f * refraction))
                        }
                    }
                }
                if (scrimAlpha > 0f) {
                    // Readability scrim behind text over busy media,
                    // strongest in the middle where the title sits.
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = scrimAlpha * 0.55f),
                            0.5f to Color.Black.copy(alpha = scrimAlpha),
                            1f to Color.Black.copy(alpha = scrimAlpha * 0.55f)
                        )
                    )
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
                // Specular sheen: a bright diagonal wash from the
                // top-start corner, like sun hitting curved glass,
                // plus a top band fading down and a faint bottom lift.
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenAlpha),
                            Color.White.copy(alpha = sheenAlpha * 0.28f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.75f, size.height)
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = sheenAlpha * 0.85f),
                        0.22f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1f to Color.White.copy(alpha = sheenAlpha * 0.38f)
                    )
                )
                // Inner shadow along the bottom edge (radius ~8dp,
                // black ~20%): the stroke is centred on the outline
                // and clipped to the inside, so only its inner half
                // shows, strongest where the gradient reaches the
                // bottom of the surface.
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.20f)
                    ),
                    style = Stroke(width = 16.dp.toPx())
                )
            }
            // Thin dark refraction line just inside the bright edge —
            // the compressed dark band a real lens rim shows.
            drawOutline(
                outline = outline,
                color = Color.Black.copy(alpha = 0.14f * (rimAlpha / 0.60f).coerceIn(0f, 1.5f)),
                style = Stroke(width = 1.5.dp.toPx())
            )
            // Bright edge defining the silhouette, all the way round.
            drawOutline(
                outline = outline,
                color = Color.White.copy(alpha = rimAlpha * 0.35f),
                style = Stroke(width = 0.75.dp.toPx())
            )
            // Directional specular highlight: light at 45 degrees
            // from the top-left, white ~50% (scaled by rimAlpha so
            // callers that dim the rim dim this too), additive, with
            // a weaker counter-lobe at the bottom-right.
            val highlightAlpha = (0.50f * (rimAlpha / 0.60f)).coerceIn(0f, 0.85f)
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
