package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/**
 * Real iOS-style liquid glass via the Kyant0 AndroidLiquidGlass
 * library (io.github.kyant0:backdrop + capsule) — the exact engine
 * the regular version uses. No local imitation shader anymore:
 * floating surfaces sample the recorded backdrop through Kyant's
 * vibrancy -> blur -> SDF lens pipeline with its highlight, shadow
 * and inner shadow. Compose was upgraded to the regular version's
 * BOM (2026.02.01) so the library's Compose UI requirement is met.
 *
 * Surfaces without a backdrop (dialogs, cards in lists) get a flat,
 * nearly opaque Telegram-style fill — real glass or nothing, never
 * a translucent fake.
 */
class ZixBackdropState internal constructor(
    internal val backdrop: LayerBackdrop
)

val LocalZixBackdrop = compositionLocalOf<ZixBackdropState?> { null }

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
fun rememberZixBackdropState(): ZixBackdropState {
    val backdrop = rememberLayerBackdrop()
    return remember(backdrop) { ZixBackdropState(backdrop) }
}

/** Marks content behind floating glass as the Kyant backdrop source. */
@Composable
fun Modifier.zixBackdropSource(
    state: ZixBackdropState,
    visible: Boolean = true
): Modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    this.layerBackdrop(state.backdrop)
} else {
    this
}

enum class ZixGlassRecipe(
    val blurRadius: Dp,
    val lensHeight: Dp,
    val lensAmount: Dp,
    val chromaticAberration: Float = 0f,
    val depthEffect: Boolean = false,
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

/** Kyant catalog container colour: near-black / near-white at 40%. */
fun zixGlassContainerColor(dark: Boolean): Color =
    if (dark) Color(0xFF121212).copy(alpha = 0.40f)
    else Color(0xFFFAFAFA).copy(alpha = 0.40f)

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
    dark: Boolean = false,
    // Floating bars that carry text (chat header, composer, search
    // rows) pass true in light mode so their tint thickens like the
    // large menu/sheet surfaces below. Tint only — the Kyant
    // blur/lens/highlight recipe is untouched.
    readableLightTint: Boolean = false
): Modifier {
    val settings = LocalZixGlassSettings.current
    val main = if (useBackdrop && !settings.performance) {
        backdrop ?: LocalZixBackdrop.current
    } else null

    val clearScale = if (settings.clear) 0.25f else 1f
    val effBlur = ((recipe?.blurFor(dark) ?: blurRadius).value *
        settings.intensity * settings.blur * clearScale)
    val effLensHeight = (recipe?.lensHeight ?: lensHeight).value
    val effLensAmount = ((recipe?.lensAmount ?: lensAmount).value *
        settings.intensity * settings.refraction * refraction)
    // Chromatic aberration only when the caller asks for it (iOS
    // shows it in motion, not at rest — at rest it fringes colours
    // of whatever is behind the glass, e.g. a pink avatar under
    // the nav bubble).
    val effChromatic = chromaticAberration > 0f
    val effDepth = recipe?.depthEffect ?: depthEffect
    val highlightAlpha = (rimAlpha * settings.intensity * settings.rim)
        .coerceIn(0f, 1f)
    // Over a real backdrop the tint stays light so refraction shows;
    // Clear variant keeps only a whisper.
    // Large surfaces (menus/sheets) in light mode need a stronger
    // white tint or the black text mixes with the light chats
    // behind the glass and nothing is readable (Noam, 5.6 light
    // mode long-press menu). The Kyant lens/blur recipe itself is
    // unchanged — only the surface tint alpha rises, like iOS
    // thickening bigger glass elements.
    // NavBar/TabBar are the always-on floating bars (bottom nav,
    // filter row, toolbars): in light mode their text mixes with
    // whatever scrolls underneath at the plain 0.40 tint, exactly
    // like the menu did before 5.8, so they thicken the same way.
    val isLargeLightSurface = readableLightTint || (!dark &&
        (recipe == ZixGlassRecipe.Dialog || recipe == ZixGlassRecipe.Sheet ||
            recipe == ZixGlassRecipe.NavBar || recipe == ZixGlassRecipe.TabBar))
    // 5.8: 0.74 still let chat text show through the long-press
    // menu in light mode (Noam's screenshot), and the Clear
    // variant cut it to ~0.33. Large light surfaces now sit at
    // 0.92 white — iOS thickens big glass the same way — and
    // Clear barely thins them, so menu text stays readable.
    // Lens/blur/highlight recipe untouched.
    val baseTintAlpha = if (isLargeLightSurface) {
        maxOf(tint.alpha, 0.92f)
    } else {
        minOf(tint.alpha, 0.40f)
    }
    val surfaceTint = tint.copy(
        alpha = (baseTintAlpha * if (settings.clear) {
            if (isLargeLightSurface) 0.92f else 0.45f
        } else 1f)
    )

    if (main != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val combined = if (backdropOverlay != null) {
            rememberCombinedBackdrop(main.backdrop, backdropOverlay.backdrop)
        } else {
            main.backdrop
        }
        return this.drawBackdrop(
            backdrop = combined,
            shape = { shape },
            effects = {
                vibrancy()
                if (effBlur >= 0.5f) blur(radius = effBlur.dp.toPx())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    effLensHeight > 0.5f && effLensAmount > 0.5f
                ) {
                    lens(
                        refractionHeight = effLensHeight.dp.toPx(),
                        refractionAmount = effLensAmount.dp.toPx(),
                        depthEffect = effDepth,
                        chromaticAberration = effChromatic
                    )
                }
            },
            highlight = {
                Highlight(
                    width = 0.85.dp,
                    blurRadius = 1.dp,
                    alpha = highlightAlpha,
                    style = HighlightStyle.Default(
                        color = Color.White,
                        angle = 45f,
                        falloff = 1.25f
                    )
                )
            },
            shadow = {
                Shadow(
                    radius = 16.dp,
                    color = Color.Black,
                    alpha = if (dark) 0.32f else 0.14f
                )
            },
            innerShadow = {
                InnerShadow(
                    radius = 4.dp,
                    color = Color.White,
                    alpha = 0.08f
                )
            },
            onDrawSurface = {
                if (scrimAlpha > 0f) {
                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                }
                if (surfaceTint.alpha > 0.005f) drawRect(surfaceTint)
            }
        )
    }

    // No backdrop to refract: flat Telegram-style surface, not a
    // translucent imitation of glass.
    val flatTint = tint.copy(alpha = maxOf(tint.alpha, 0.92f))
    return this
        .shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.25f),
            spotColor = Color.Black.copy(alpha = 0.25f)
        )
        .clip(shape)
        .background(flatTint)
        .border(
            width = 0.85.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f * highlightAlpha / 0.60f),
                    Color.White.copy(alpha = 0.06f)
                )
            ),
            shape = shape
        )
}
