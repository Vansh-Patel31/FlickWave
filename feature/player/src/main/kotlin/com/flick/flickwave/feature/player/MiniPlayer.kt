package com.flick.flickwave.feature.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.flickGlass
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.LocalLiquidGlassEnabled
import com.flick.flickwave.core.designsystem.glass.NAV_BAR_GUTTER
import com.flick.flickwave.core.designsystem.glass.glassContentColor
import com.flick.flickwave.core.designsystem.glass.isGlassSupported
import com.flick.flickwave.core.designsystem.glass.liquidGlass
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.PlaybackState
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Floating optical Liquid Glass Mini-Player matching the verbatim BitChord
 * glass navbar below it:
 * - Identical horizontal gutter (NAV_BAR_GUTTER = 19.dp) & capsule geometry
 * - Real AGSL lens refraction & vibrancy via [Modifier.liquidGlass] (Haze fallback API < 31)
 * - Axis-locked gestures: horizontal swipe-to-skip (with follow-finger + haptic tick)
 *   AND vertical swipe-up to smoothly expand Now Playing
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingGlassMiniPlayer(
    playbackState: PlaybackState,
    hazeState: HazeState,
    blurRadius: Dp,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playbackState.currentSong ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val shape = remember { RoundedCornerShape(percent = 50) }
    val useOpticalGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val contentColor = glassContentColor()
    val haptics = rememberHaptics()
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerPressScale",
    )

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var skipDirection by remember { mutableIntStateOf(1) }
    var thresholdTicked by remember { mutableStateOf(false) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerSwipeX",
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerSwipeY",
    )

    val currentOnExpand by rememberUpdatedState(onExpand)
    val currentOnSkipNext by rememberUpdatedState(onSkipNext)
    val currentOnSkipPrevious by rememberUpdatedState(onSkipPrevious)

    val fallbackSurface = MaterialTheme.colorScheme.surface
    val glassSurface = if (useOpticalGlass) {
        Modifier.liquidGlass(shape = shape)
    } else {
        Modifier.flickGlass(
            hazeState = hazeState,
            shape = shape,
            blurRadius = blurRadius,
            tintAlpha = 0.56f,
            baseColor = fallbackSurface,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = NAV_BAR_GUTTER)
            .offset {
                IntOffset(
                    x = animatedOffsetX.roundToInt(),
                    y = animatedOffsetY.roundToInt(),
                )
            }
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                val skipThreshold = 110f
                val expandThreshold = -72f

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalX = 0f
                    var totalY = 0f
                    var lockedAxis = 0 // 0=undecided, 1=horizontal, 2=vertical
                    thresholdTicked = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            when (lockedAxis) {
                                1 -> {
                                    when {
                                        dragOffsetX <= -skipThreshold -> {
                                            skipDirection = 1
                                            currentOnSkipNext()
                                        }
                                        dragOffsetX >= skipThreshold -> {
                                            skipDirection = -1
                                            currentOnSkipPrevious()
                                        }
                                    }
                                }
                                2 -> {
                                    if (dragOffsetY <= expandThreshold) {
                                        haptics.play(Haptic.Tick)
                                        currentOnExpand()
                                    }
                                }
                            }
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            thresholdTicked = false
                            break
                        }

                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y

                        if (lockedAxis == 0) {
                            if (abs(totalX) > slop && abs(totalX) > abs(totalY) * 1.15f) {
                                lockedAxis = 1
                            } else if (totalY < -slop && abs(totalY) > abs(totalX) * 1.15f) {
                                lockedAxis = 2
                            }
                        }

                        if (lockedAxis == 1) {
                            change.consume()
                            dragOffsetX = (dragOffsetX + delta.x).coerceIn(-160f, 160f)
                            val crossed = abs(dragOffsetX) >= skipThreshold
                            if (crossed && !thresholdTicked) {
                                thresholdTicked = true
                                haptics.play(Haptic.Tick)
                            } else if (!crossed && thresholdTicked) {
                                thresholdTicked = false
                            }
                        } else if (lockedAxis == 2) {
                            change.consume()
                            dragOffsetY = (dragOffsetY + delta.y).coerceIn(-130f, 0f)
                            val crossed = dragOffsetY <= expandThreshold
                            if (crossed && !thresholdTicked) {
                                thresholdTicked = true
                                haptics.play(Haptic.Tick)
                            }
                        }
                    }
                }
            }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(glassSurface)
            .clip(shape)
            .clickable(
                interactionSource = pressSource,
                indication = null,
                onClick = onExpand,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 7.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = song,
                    transitionSpec = {
                        val dir = if (skipDirection >= 0) 1 else -1
                        (fadeIn(tween(180)) + slideInHorizontally(tween(200)) { it / 3 * dir }) togetherWith
                            (fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { -it / 3 * dir })
                    },
                    modifier = Modifier.weight(1f),
                    label = "miniPlayerTrackTransition",
                ) { active ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkThumb(
                            artUri = active.albumArtUri,
                            contentDescription = active.album,
                            cornerRadius = 7.dp,
                            placeholderIconSize = 15.dp,
                            modifier = Modifier.size(34.dp),
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = active.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.1.sp,
                                ),
                                color = contentColor,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                            )
                            Text(
                                text = active.artist,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 12.sp,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = contentColor.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        haptics.play(if (playbackState.isPlaying) Haptic.Pause else Haptic.Resume)
                        onPlayPause()
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .springPress(pressedScale = 0.90f),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = contentColor,
                        modifier = Modifier.size(27.dp),
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                IconButton(
                    onClick = {
                        skipDirection = 1
                        haptics.play(Haptic.SkipNext)
                        onSkipNext()
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .springPress(pressedScale = 0.90f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = contentColor.copy(alpha = 0.92f),
                        modifier = Modifier.size(25.dp),
                    )
                }
            }

            // Inset rounded progress hairline safely inside capsule curvature
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 3.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.14f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(FlickColors.CrimsonBright),
                )
            }
        }
    }
}
