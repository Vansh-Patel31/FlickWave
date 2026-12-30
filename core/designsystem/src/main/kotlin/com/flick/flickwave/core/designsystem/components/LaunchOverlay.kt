package com.flick.flickwave.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.theme.FlickColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sleek ~1.1s cold-launch animation overlay transitioning from Android 12+ native splash screen:
 * - Matte Obsidian (#0A0A0C) canvas with soft radial crimson ambient bloom
 * - Staggered spring-animated FlickWave 'F' soundwave monogram bars
 * - Wordmark fade + gentle slide-up
 * - Smooth scale + alpha exit revealing the main app shell (tap anywhere to skip)
 */
@Composable
fun FlickWaveLaunchOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barScales = remember { List(6) { Animatable(0f) } }
    val glowAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(24f) }
    val containerAlpha = remember { Animatable(1f) }
    val containerScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            glowAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        barScales.forEachIndexed { index, anim ->
            launch {
                delay(index * 48L)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
        launch {
            delay(220L)
            wordmarkAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            delay(220L)
            wordmarkOffsetY.animateTo(
                0f,
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            )
        }

        // Hold briefly so monogram settles crisply, then fade + subtle zoom out
        delay(820L)
        launch {
            containerScale.animateTo(1.06f, tween(280, easing = FastOutSlowInEasing))
        }
        containerAlpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = containerAlpha.value
                scaleX = containerScale.value
                scaleY = containerScale.value
            }
            .background(FlickColors.Obsidian)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle radial crimson studio spotlight (zero purple/violet)
        Canvas(
            modifier = Modifier
                .size(340.dp)
                .graphicsLayer { alpha = glowAlpha.value },
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlickColors.Crimson.copy(alpha = 0.24f),
                        Color(0xFF1F0A0C).copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                ),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Animated FlickWave 'F' soundwave monogram
            Canvas(modifier = Modifier.size(116.dp)) {
                val s = size.minDimension
                val safe = 0.88f
                fun x(nx: Float) = s * 0.5f + (nx / 100f) * s * safe
                fun y(ny: Float) = s * 0.5f + (ny / 100f) * s * safe
                fun r(nr: Float) = (nr / 100f) * s * safe

                val crimsonBrush = Brush.horizontalGradient(
                    colors = listOf(FlickColors.CrimsonBright, Color(0xFFD40812)),
                )
                val whiteBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF6F6F8), Color(0xFFD8D8DE)),
                )

                // 0: Leading acoustic pulse bar (scales vertically from center)
                val s0 = barScales[0].value.coerceAtLeast(0.01f)
                val h0 = (y(18f) - y(-18f)) * s0
                drawRoundRect(
                    color = Color(0xFFA8A8B2),
                    topLeft = Offset(x(-41f), s * 0.5f - h0 * 0.5f),
                    size = Size(x(-32f) - x(-41f), h0),
                    cornerRadius = CornerRadius(r(4.5f), r(4.5f)),
                )

                // 1: Primary vertical 'F' spine (scales vertically from center)
                val s1 = barScales[1].value.coerceAtLeast(0.01f)
                val h1 = (y(42f) - y(-42f)) * s1
                drawRoundRect(
                    brush = whiteBrush,
                    topLeft = Offset(x(-24f), s * 0.5f - h1 * 0.5f),
                    size = Size(x(-13f) - x(-24f), h1),
                    cornerRadius = CornerRadius(r(5.5f), r(5.5f)),
                )

                // 2: Top crimson wave bar (extends horizontally left-to-right)
                val s2 = barScales[2].value.coerceAtLeast(0.01f)
                val w2 = (x(42f) - x(-5f)) * s2
                drawRoundRect(
                    brush = crimsonBrush,
                    topLeft = Offset(x(-5f), y(-42f)),
                    size = Size(w2, y(-25f) - y(-42f)),
                    cornerRadius = CornerRadius(r(8.5f), r(8.5f)),
                )

                // 3: Middle crimson wave bar
                val s3 = barScales[3].value.coerceAtLeast(0.01f)
                val w3 = (x(28f) - x(-5f)) * s3
                drawRoundRect(
                    brush = crimsonBrush,
                    topLeft = Offset(x(-5f), y(-10f)),
                    size = Size(w3, y(7f) - y(-10f)),
                    cornerRadius = CornerRadius(r(8.5f), r(8.5f)),
                )

                // 4: Trailing crimson pulse bar
                val s4 = barScales[4].value.coerceAtLeast(0.01f)
                val h4 = (y(7f) - y(-10f)) * s4
                drawRoundRect(
                    color = FlickColors.Crimson,
                    topLeft = Offset(x(34f), y(-1.5f) - h4 * 0.5f),
                    size = Size(x(42f) - x(34f), h4),
                    cornerRadius = CornerRadius(r(4f), r(4f)),
                )

                // 5: Bottom echo dot (pop-in from center)
                val s5 = barScales[5].value.coerceAtLeast(0.01f)
                val dw = (x(11f) - x(-5f)) * s5
                val dh = (y(37f) - y(22f)) * s5
                drawRoundRect(
                    brush = whiteBrush,
                    topLeft = Offset(x(3f) - dw * 0.5f, y(29.5f) - dh * 0.5f),
                    size = Size(dw, dh),
                    cornerRadius = CornerRadius(r(7.5f), r(7.5f)),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkOffsetY.value
                },
            ) {
                Text(
                    text = "FlickWave",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = FlickColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pure Offline Audio",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.4.sp,
                    ),
                    color = FlickColors.CrimsonBright,
                )
            }
        }
    }
}
