package com.flick.flickwave.feature.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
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
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.extractAmbientArtworkColor
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.RepeatMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * FlickWave Full-Screen Now Playing Sheet:
 * - Dark, high-contrast dynamic ambient artwork tint (zero purple/violet/magenta)
 * - Horizontal swipe on Album Artwork to skip Next/Previous with slide + crossfade
 * - Double-tap on Album Artwork to toggle Favorite with crimson heart pop-burst overlay
 * - Interactive vertical drag-down with corner-radius morphing & fling-velocity dismiss
 * - Smooth spring artwork scale (0.88f paused <-> 1.0f playing) + haptics on all controls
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
    onOpenTrackActions: () -> Unit,
) {
    val song = playbackState.currentSong ?: return
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()

    var targetAmbient by remember { mutableStateOf(Color(0xFF280D10)) }
    LaunchedEffect(song.albumArtUri) {
        targetAmbient = extractAmbientArtworkColor(context, song.albumArtUri)
    }

    val ambientColor by animateColorAsState(
        targetValue = targetAmbient,
        animationSpec = tween(durationMillis = 700),
        label = "nowPlayingAmbient",
    )

    val artworkScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "artworkScale",
    )

    // Interactive vertical drag-down state (morphs top corners + subtle scale)
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dismissDragY,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 400f),
        label = "dismissDragY",
    )
    val dismissProgress = (animatedDragY / 360f).coerceIn(0f, 1f)
    val cornerRadius = (dismissProgress * 32f).dp
    val sheetScale = 1f - (dismissProgress * 0.055f)

    // Artwork horizontal swipe state & direction for slide + crossfade
    var artDragX by remember { mutableFloatStateOf(0f) }
    val animatedArtDragX by animateFloatAsState(
        targetValue = artDragX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "artDragX",
    )
    var artSlideDir by remember { mutableIntStateOf(1) }

    // Double-tap heart pop-burst overlay
    val burstScale = remember { Animatable(0f) }
    val burstAlpha = remember { Animatable(0f) }
    var burstKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(burstKey) {
        if (burstKey == 0) return@LaunchedEffect
        burstScale.snapTo(0.35f)
        burstAlpha.snapTo(1f)
        launch {
            burstScale.animateTo(
                targetValue = 1.18f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            burstScale.animateTo(1.0f, tween(120))
        }
        delay(420L)
        burstAlpha.animateTo(0f, tween(240))
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val displayPositionMs = if (isScrubbing) scrubPositionMs.toLong() else playbackState.positionMs
    val totalDurationMs = playbackState.durationMs.coerceAtLeast(1L)
    val remainingMs = (totalDurationMs - displayPositionMs).coerceAtLeast(0L)
    val timerActive = playbackState.sleepTimerRemainingMs != null || playbackState.stopAtEndOfTrack

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnSkipNext by rememberUpdatedState(onSkipNext)
    val currentOnSkipPrevious by rememberUpdatedState(onSkipPrevious)
    val currentOnToggleFavorite by rememberUpdatedState(onToggleFavorite)
    val currentSongId by rememberUpdatedState(song.id)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedDragY.roundToInt().coerceAtLeast(0)) }
            .graphicsLayer {
                scaleX = sheetScale
                scaleY = sheetScale
            }
            .clip(RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ambientColor,
                        Color(0xFF100C0E),
                        FlickColors.Obsidian,
                    ),
                ),
            )
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var totalX = 0f
                    var totalY = 0f
                    var lockedVertical = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (lockedVertical) {
                                val velocityY = velocityTracker.calculateVelocity().y
                                if (dismissDragY > 220f || velocityY > 850f) {
                                    haptics.play(Haptic.Tick)
                                    currentOnDismiss()
                                }
                            }
                            dismissDragY = 0f
                            break
                        }

                        if (change.isConsumed) {
                            // A child gesture (Slider or horizontal artwork swipe) claimed it
                            dismissDragY = 0f
                            break
                        }

                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y

                        if (!lockedVertical) {
                            if (totalY > slop && totalY > abs(totalX) * 1.25f) {
                                lockedVertical = true
                            }
                        }

                        if (lockedVertical) {
                            change.consume()
                            dismissDragY = (dismissDragY + delta.y).coerceAtLeast(0f)
                        }
                    }
                }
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
                        .width(40.dp)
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
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tick)
                            onDismiss()
                        },
                        modifier = Modifier.springPress(pressedScale = 0.90f),
                    ) {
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
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tick)
                            onOpenTrackActions()
                        },
                        modifier = Modifier.springPress(pressedScale = 0.90f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Track options",
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Center Artwork: horizontal swipe-to-skip + double-tap Favorite heart burst
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                        translationX = animatedArtDragX
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                haptics.play(Haptic.Favorite)
                                currentOnToggleFavorite(currentSongId)
                                burstKey++
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        val slop = viewConfiguration.touchSlop
                        val skipThreshold = 135f
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalX = 0f
                            var totalY = 0f
                            var lockedHorizontal = false
                            var ticked = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (lockedHorizontal) {
                                        when {
                                            artDragX <= -skipThreshold -> {
                                                artSlideDir = 1
                                                currentOnSkipNext()
                                            }
                                            artDragX >= skipThreshold -> {
                                                artSlideDir = -1
                                                currentOnSkipPrevious()
                                            }
                                        }
                                    }
                                    artDragX = 0f
                                    break
                                }

                                val delta = change.positionChange()
                                totalX += delta.x
                                totalY += delta.y

                                if (!lockedHorizontal) {
                                    if (abs(totalX) > slop && abs(totalX) > abs(totalY) * 1.25f) {
                                        lockedHorizontal = true
                                    } else if (abs(totalY) > slop && abs(totalY) > abs(totalX) * 1.25f) {
                                        // Yield vertical drag cleanly to root dismiss gesture
                                        break
                                    }
                                }

                                if (lockedHorizontal) {
                                    change.consume()
                                    artDragX = (artDragX + delta.x).coerceIn(-240f, 240f)
                                    val crossed = abs(artDragX) >= skipThreshold
                                    if (crossed && !ticked) {
                                        ticked = true
                                        haptics.play(Haptic.Tick)
                                    } else if (!crossed && ticked) {
                                        ticked = false
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = song.id to song.albumArtUri,
                    transitionSpec = {
                        val dir = if (artSlideDir >= 0) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 4 * dir }) togetherWith
                            (fadeOut(tween(170)) + slideOutHorizontally(tween(220)) { -it / 4 * dir })
                    },
                    label = "nowPlayingArtworkCrossfade",
                ) { (_, artUri) ->
                    ArtworkThumb(
                        artUri = artUri,
                        contentDescription = song.album,
                        cornerRadius = 26.dp,
                        placeholderIconSize = 68.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(
                                elevation = 28.dp,
                                shape = RoundedCornerShape(26.dp),
                                ambientColor = Color.Black,
                                spotColor = Color.Black,
                            ),
                    )
                }

                // Double-tap crimson heart pop-burst overlay
                if (burstAlpha.value > 0.01f) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = FlickColors.CrimsonBright,
                        modifier = Modifier
                            .size(98.dp)
                            .graphicsLayer {
                                alpha = burstAlpha.value
                                scaleX = burstScale.value
                                scaleY = burstScale.value
                            },
                    )
                }
            }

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
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Favorite)
                            onToggleFavorite(song.id)
                        },
                        modifier = Modifier.springPress(pressedScale = 0.90f),
                    ) {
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
                        haptics.play(Haptic.Tick)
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
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tick)
                            onToggleShuffle()
                        },
                        modifier = Modifier.springPress(pressedScale = 0.90f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) FlickColors.CrimsonBright else FlickColors.TextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            artSlideDir = -1
                            haptics.play(Haptic.SkipPrevious)
                            onSkipPrevious()
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .springPress(pressedScale = 0.90f),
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
                            .springPress(pressedScale = 0.92f)
                            .clip(CircleShape)
                            .background(FlickColors.Crimson)
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable {
                                haptics.play(if (playbackState.isPlaying) Haptic.Pause else Haptic.Resume)
                                onPlayPause()
                            },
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
                        onClick = {
                            artSlideDir = 1
                            haptics.play(Haptic.SkipNext)
                            onSkipNext()
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .springPress(pressedScale = 0.90f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tick)
                            onCycleRepeat()
                        },
                        modifier = Modifier.springPress(pressedScale = 0.90f),
                    ) {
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
                            onClick = {
                                haptics.play(Haptic.Select)
                                onOpenLyrics()
                            },
                        )
                        UtilityChip(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = "Queue",
                            active = false,
                            onClick = {
                                haptics.play(Haptic.Select)
                                onOpenQueue()
                            },
                        )
                        UtilityChip(
                            icon = Icons.Rounded.Equalizer,
                            label = "EQ",
                            active = eqEnabled,
                            onClick = {
                                haptics.play(Haptic.Select)
                                onOpenEq()
                            },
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
                            onClick = {
                                haptics.play(Haptic.Select)
                                onOpenSleepTimer()
                            },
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
            .springPress(pressedScale = 0.92f)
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
