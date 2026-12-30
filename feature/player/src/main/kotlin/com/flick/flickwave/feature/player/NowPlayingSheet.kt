package com.flick.flickwave.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.BouncyFavoriteIcon
import com.flick.flickwave.core.designsystem.components.DurationFormatter
import com.flick.flickwave.core.designsystem.components.FormatBadge
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.extractAmbientArtworkColor
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.RepeatMode
import kotlin.math.roundToInt

/**
 * FlickWave Original Full-Screen Now Playing Sheet.
 * - Dark, high-contrast dynamic ambient artwork tint (zero purple/violet/magenta)
 * - Spring-animated rounded square artwork (subtly scales down while paused)
 * - Clean transport + pure glass utility row (Favorite, Queue, EQ, Sleep Timer)
 * - Swipe down anywhere on the header/backdrop to dismiss smoothly
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    eqEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleepTimer: () -> Unit,
) {
    val song = playbackState.currentSong ?: return
    val context = LocalContext.current

    var targetAmbient by remember { mutableStateOf(Color(0xFF280D10)) }
    LaunchedEffect(song.albumArtUri) {
        targetAmbient = extractAmbientArtworkColor(context, song.albumArtUri)
    }

    val ambientColor by animateColorAsState(
        targetValue = targetAmbient,
        animationSpec = tween(durationMillis = 750),
        label = "nowPlayingAmbient",
    )

    val artworkScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.91f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "artworkScale",
    )

    var dismissDragY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dismissDragY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dismissDragY",
    )

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val displayPositionMs = if (isScrubbing) scrubPositionMs.toLong() else playbackState.positionMs
    val totalDurationMs = playbackState.durationMs.coerceAtLeast(1L)
    val remainingMs = (totalDurationMs - displayPositionMs).coerceAtLeast(0L)
    val timerActive = playbackState.sleepTimerRemainingMs != null || playbackState.stopAtEndOfTrack

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedDragY.roundToInt().coerceAtLeast(0)) }
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ambientColor,
                        Color(0xFF110D0F),
                        FlickColors.Obsidian,
                    ),
                ),
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dismissDragY > 220f) onDismiss()
                        dismissDragY = 0f
                    },
                    onDragCancel = { dismissDragY = 0f },
                    onVerticalDrag = { _, delta ->
                        if (delta > 0f || dismissDragY > 0f) {
                            dismissDragY = (dismissDragY + delta).coerceAtLeast(0f)
                        }
                    },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar with dismiss handle & context badge
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NOW PLAYING",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlickColors.TextSecondary,
                        )
                        Text(
                            text = song.album,
                            style = MaterialTheme.typography.labelMedium,
                            color = FlickColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Center Artwork with spring play/pause breathing
            ArtworkThumb(
                artUri = song.albumArtUri,
                contentDescription = song.album,
                cornerRadius = 26.dp,
                placeholderIconSize = 68.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f)
                    .scale(artworkScale)
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = Color.Black,
                        spotColor = Color.Black,
                    ),
            )

            // Bottom Controls Section
            Column(modifier = Modifier.fillMaxWidth()) {
                // Title, Artist, Format Badge & Favorite
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = FlickColors.TextPrimary,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyLarge,
                                color = FlickColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (song.formatLabel.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                FormatBadge(formatLabel = song.formatLabel)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { onToggleFavorite(song.id) }) {
                        BouncyFavoriteIcon(
                            isFavorite = song.isFavorite,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Custom seekbar + timestamps
                Slider(
                    value = displayPositionMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                    onValueChange = { value ->
                        isScrubbing = true
                        scrubPositionMs = value
                    },
                    onValueChangeFinished = {
                        onSeekTo(scrubPositionMs.toLong())
                        isScrubbing = false
                    },
                    valueRange = 0f..totalDurationMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = FlickColors.TextPrimary,
                        activeTrackColor = FlickColors.CrimsonBright,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = DurationFormatter.format(displayPositionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickColors.TextSecondary,
                    )
                    Text(
                        text = "-${DurationFormatter.format(remainingMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickColors.TextSecondary,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Main transport row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) FlickColors.CrimsonBright else FlickColors.TextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .springPress(pressedScale = 0.91f)
                            .clip(CircleShape)
                            .background(FlickColors.Crimson)
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    IconButton(onClick = onCycleRepeat) {
                        val icon = if (playbackState.repeatMode == RepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        }
                        val tint = if (playbackState.repeatMode != RepeatMode.OFF) {
                            FlickColors.CrimsonBright
                        } else {
                            FlickColors.TextSecondary
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Repeat mode",
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Glass utility actions row
                GlassPill(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = null,
                    baseColor = Color(0xFF1A1719),
                    tintAlpha = 0.65f,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UtilityChip(
                            icon = Icons.Rounded.Lyrics,
                            label = "Lyrics",
                            active = false,
                            onClick = onOpenLyrics,
                        )
                        UtilityChip(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = "Queue",
                            active = false,
                            onClick = onOpenQueue,
                        )
                        UtilityChip(
                            icon = Icons.Rounded.Equalizer,
                            label = "EQ",
                            active = eqEnabled,
                            onClick = onOpenEq,
                        )
                        UtilityChip(
                            icon = Icons.Rounded.Bedtime,
                            label = if (timerActive) {
                                if (playbackState.stopAtEndOfTrack) {
                                    "End"
                                } else {
                                    DurationFormatter.format(playbackState.sleepTimerRemainingMs ?: 0L)
                                }
                            } else {
                                "Timer"
                            },
                            active = timerActive,
                            onClick = onOpenSleepTimer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun UtilityChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) FlickColors.CrimsonBright else FlickColors.TextPrimary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) FlickColors.CrimsonBright else FlickColors.TextSecondary,
        )
    }
}
