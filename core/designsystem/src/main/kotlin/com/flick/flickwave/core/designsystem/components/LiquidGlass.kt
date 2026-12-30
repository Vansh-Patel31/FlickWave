/*
 * Ported from BitChord's LiquidGlass.kt (GPL-3.0) and Kyant0/backdrop (Apache-2.0).
 * Provides real AGSL RuntimeShader lens refraction, chromatic aberration, vibrancy,
 * directional specular rim highlight, and soft shadow on Android 12+ (API 31+ / lens on 33+),
 * with lightweight translucent fallback on older devices.
 */
package com.flick.flickwave.core.designsystem.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.backdrop.Backdrop
import com.flick.flickwave.core.designsystem.backdrop.backdrops.LayerBackdrop
import com.flick.flickwave.core.designsystem.backdrop.drawBackdrop
import com.flick.flickwave.core.designsystem.backdrop.effects.blur
import com.flick.flickwave.core.designsystem.backdrop.effects.colorControls
import com.flick.flickwave.core.designsystem.backdrop.effects.lens
import com.flick.flickwave.core.designsystem.backdrop.highlight.Highlight
import com.flick.flickwave.core.designsystem.backdrop.highlight.HighlightElement
import com.flick.flickwave.core.designsystem.backdrop.internal.ShapeProvider
import com.flick.flickwave.core.designsystem.backdrop.shadow.Shadow
import com.flick.flickwave.core.designsystem.theme.FlickColors

/** Whether the real AGSL Liquid Glass pipeline is enabled. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * Optional exported backdrop so a floating selection lens can refract
 * the glass bar beneath it rather than the raw page behind it.
 */
val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/** BitChord Apple-matched defaults tuned for FlickWave's Obsidian dark theme. */
private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = 0.40f
private const val GLASS_RESOLUTION_SCALE = 0.33f
private const val FROST_BLUR_RADIUS_DP = 16f
private const val FROST_RESOLUTION_SCALE = 0.25f

val GLASS_EDGE_WIDTH = 0.5.dp
val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)

/** Pure white glyph/label tint on dark liquid glass for maximum contrast over arbitrary artwork. */
fun glassContentColor(): Color = Color.White

/** Faint white lift for the selected-tab pill over dark glass. */
fun glassIndicatorColor(): Color = Color.White.copy(alpha = 0.14f)

/**
 * Lightweight visual match for liquid glass over a stable background (no backdrop capture).
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color = FlickColors.ElevatedSurface,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    val glassTint = Color(0xFF121216)

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = SURFACE_OPACITY) else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * Renders this composable as a real Liquid Glass surface sampling [LocalAppBackdrop]:
 * - Vibrancy (`colorControls(saturation = 1.5f)`)
 * - Downsampled `RenderEffect` blur (`0.33f` scale = 9x fewer pixels)
 * - Real AGSL `RuntimeShader` lens refraction + chromatic aberration (Android 13+ / API 33+)
 * - Directional specular `Highlight.Default` rim & soft `Shadow.Default`
 *
 * Safely falls back to a translucent dark surface when [LocalAppBackdrop] is null or on API < 31.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    glassPerformance: Boolean = false,
): Modifier {
    val backdrop = LocalAppBackdrop.current
    if (!isGlassSupported() || !LocalLiquidGlassEnabled.current || backdrop == null) {
        return background(surfaceTint ?: Color(0xFF121216).copy(alpha = 0.84f), shape)
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
    }

    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resolutionScale = if (glassPerformance) FROST_RESOLUTION_SCALE else GLASS_RESOLUTION_SCALE
    val blurRadiusDp = if (glassPerformance) FROST_BLUR_RADIUS_DP else BLUR_RADIUS_DP
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val surfaceTintColor = surfaceTint ?: Color(0xFF121216).copy(alpha = SURFACE_OPACITY)

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1f + 0.5f * VIBRANCY)
            blur(blurPx)
            if (!glassPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = true,
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(color = surfaceTintColor, size = size)
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolutionScale,
    )
}
