package com.flick.flickwave.feature.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.LocalAppBackdrop
import com.flick.flickwave.core.designsystem.components.flickGlass
import com.flick.flickwave.core.designsystem.components.isGlassSupported
import com.flick.flickwave.core.designsystem.components.liquidGlass
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.PlaybackState
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/**
 * Sleek Floating Liquid Glass Mini-Player powered by BitChord's AGSL LiquidGlass engine:
 * - Real RuntimeShader lens refraction + chromatic aberration on Android 13+ (Haze fallback below)
 * - Clean minimal white Play/Pause & Next controls
 * - Inset rounded hairline crimson progress bar clipped cleanly inside pill bounds
 * - Horizontal swipe-to-skip & tap to expand Now Playing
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

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerSwipe",
    )

    val shape = RoundedCornerShape(50)
    val useRealGlass = isGlassSupported() && LocalAppBackdrop.current != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 19.dp)
            .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
            .then(
                if (useRealGlass) {
                    Modifier.liquidGlass(shape = shape)
                } else {
                    Modifier.flickGlass(
                        hazeState = hazeState,
                        shape = shape,
                        blurRadius = blurRadius.coerceAtLeast(24.dp),
                        tintAlpha = 0.42f,
                        baseColor = Color(0xFF141418),
                        elevation = 12.dp,
                    )
                },
            )
            .clip(shape)
            .pointerInput(song.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetX <= -120f -> onSkipNext()
                            dragOffsetX >= 120f -> onSkipPrevious()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, delta ->
                        dragOffsetX = (dragOffsetX + delta).coerceIn(-160f, 160f)
                    },
                )
            }
            .clickable(onClick = onExpand),
    ) {
        Column(modifier = Modifier.fillMaxWidth().clip(shape)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkThumb(
                    artUri = song.albumArtUri,
                    contentDescription = song.album,
                    cornerRadius = 10.dp,
                    placeholderIconSize = 16.dp,
                    modifier = Modifier.size(40.dp),
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = FlickColors.TextPrimary,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier
                        .size(38.dp)
                        .springPress(pressedScale = 0.88f),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = FlickColors.TextPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .size(36.dp)
                        .springPress(pressedScale = 0.88f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = FlickColors.TextPrimary.copy(alpha = 0.90f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Clean inset progress bar so it never clips outside rounded corners
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 3.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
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
