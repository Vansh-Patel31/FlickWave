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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ultra-clean ~0.86s flagship cold-launch animation using the real FlickWave logo asset:
 * - Pure #000000 in Dark Mode, #F8F8FA in Light Mode
 * - 0–380ms: Real flickwave_logo springs into center (scale 0.78f -> 1.0f, alpha 0f -> 1f)
 * - 220–580ms: High-contrast bold FlickWave wordmark glides up (12.dp -> 0.dp) & fades in
 * - 680–860ms: Smooth scale (1.0f -> 1.04f) + alpha fade-out revealing Home seamlessly
 * Tap anywhere to skip immediately; plays once per cold launch only.
 */
@Composable
fun FlickWaveLaunchOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val bgColor = if (isDark) Color.Black else Color(0xFFF8F8FA)
    val wordmarkColor = if (isDark) Color.White else Color(0xFF0D0D10)

    val iconScale = remember { Animatable(0.78f) }
    val iconAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetDp = remember { Animatable(12f) }
    val containerAlpha = remember { Animatable(1f) }
    val containerScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 0–380ms: Real icon springs cleanly into center
        launch {
            iconAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }

        // 220–580ms: Crisp bright wordmark fades & glides up
        launch {
            delay(220L)
            wordmarkAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        launch {
            delay(220L)
            wordmarkOffsetDp.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }

        // 680–860ms: Smooth reveal handoff
        delay(680L)
        launch {
            containerScale.animateTo(1.04f, tween(180, easing = FastOutSlowInEasing))
        }
        containerAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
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
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Soft subtle crimson ambient glow behind the real icon
        Canvas(
            modifier = Modifier
                .size(220.dp)
                .graphicsLayer { alpha = iconAlpha.value * (if (isDark) 0.55f else 0.25f) },
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE50914).copy(alpha = 0.36f),
                        Color(0xFFE50914).copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                ),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val iconShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                        alpha = iconAlpha.value
                    }
                    .shadow(
                        elevation = if (isDark) 24.dp else 14.dp,
                        shape = iconShape,
                        ambientColor = Color(0xFFE50914).copy(alpha = 0.45f),
                        spotColor = Color(0xFFE50914).copy(alpha = 0.55f),
                    ),
            ) {
                FlickWaveBrandMark(size = 88.dp, showContainer = true)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "FlickWave",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                color = wordmarkColor,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkOffsetDp.value.dp.toPx()
                },
            )
        }
    }
}
