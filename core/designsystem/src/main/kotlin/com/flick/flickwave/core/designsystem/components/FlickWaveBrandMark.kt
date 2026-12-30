package com.flick.flickwave.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.GLASS_EDGE_WIDTH

/**
 * Crisp geometric FlickWave soundwave 'F' monogram matching the launcher icon assets.
 */
@Composable
fun FlickWaveBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    showContainer: Boolean = true,
) {
    val shape = RoundedCornerShape(size * 0.23f)
    val containerModifier = if (showContainer) {
        modifier
            .size(size)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1F1214), FlickColors.IconObsidian),
                ),
                shape = shape,
            )
            .border(GLASS_EDGE_WIDTH, FlickColors.GlassRim, shape)
    } else {
        modifier.size(size)
    }

    Box(modifier = containerModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            val safe = if (showContainer) 0.58f else 0.90f
            fun x(nx: Float) = s * 0.5f + (nx / 100f) * s * safe
            fun y(ny: Float) = s * 0.5f + (ny / 100f) * s * safe
            fun r(nr: Float) = (nr / 100f) * s * safe

            val crimsonBrush = Brush.horizontalGradient(
                colors = listOf(FlickColors.CrimsonBright, Color(0xFFD40812)),
            )
            val whiteBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF6F6F8), Color(0xFFD8D8DE)),
            )

            // Left leading soundwave pulse
            drawRoundRect(
                color = Color(0xFFA8A8B2),
                topLeft = Offset(x(-41f), y(-18f)),
                size = Size(x(-32f) - x(-41f), y(18f) - y(-18f)),
                cornerRadius = CornerRadius(r(4.5f), r(4.5f)),
            )
            // Vertical 'F' spine
            drawRoundRect(
                brush = whiteBrush,
                topLeft = Offset(x(-24f), y(-42f)),
                size = Size(x(-13f) - x(-24f), y(42f) - y(-42f)),
                cornerRadius = CornerRadius(r(5.5f), r(5.5f)),
            )
            // Top horizontal crimson bar
            drawRoundRect(
                brush = crimsonBrush,
                topLeft = Offset(x(-5f), y(-42f)),
                size = Size(x(42f) - x(-5f), y(-25f) - y(-42f)),
                cornerRadius = CornerRadius(r(8.5f), r(8.5f)),
            )
            // Middle horizontal crimson bar
            drawRoundRect(
                brush = crimsonBrush,
                topLeft = Offset(x(-5f), y(-10f)),
                size = Size(x(28f) - x(-5f), y(7f) - y(-10f)),
                cornerRadius = CornerRadius(r(8.5f), r(8.5f)),
            )
            // Trailing crimson wave accent
            drawRoundRect(
                color = FlickColors.Crimson,
                topLeft = Offset(x(34f), y(-10f)),
                size = Size(x(42f) - x(34f), y(7f) - y(-10f)),
                cornerRadius = CornerRadius(r(4f), r(4f)),
            )
            // Bottom echo dot
            drawRoundRect(
                brush = whiteBrush,
                topLeft = Offset(x(-5f), y(22f)),
                size = Size(x(11f) - x(-5f), y(37f) - y(22f)),
                cornerRadius = CornerRadius(r(7.5f), r(7.5f)),
            )
        }
    }
}
