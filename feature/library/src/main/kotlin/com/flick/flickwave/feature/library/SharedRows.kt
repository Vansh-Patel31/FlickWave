package com.flick.flickwave.feature.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.BouncyFavoriteIcon
import com.flick.flickwave.core.designsystem.components.DurationFormatter
import com.flick.flickwave.core.designsystem.components.FormatBadge
import com.flick.flickwave.core.designsystem.components.PlayingEqualizerBars
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.LocalIsDarkTheme
import com.flick.flickwave.core.model.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongListRow(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean = isActive,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onOpenActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val currentOnPlayNext by rememberUpdatedState(onPlayNext)

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                haptics.play(Haptic.Queue)
                currentOnPlayNext()
            }
            // Non-destructive swipe: snap back cleanly after queueing
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            val activeSwipe = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val bgColor by animateColorAsState(
                targetValue = if (activeSwipe) FlickColors.Crimson.copy(alpha = 0.24f) else Color.Transparent,
                label = "swipeQueueBg",
            )
            val pillScale by animateFloatAsState(
                targetValue = if (activeSwipe) 1f else 0.85f,
                label = "swipeQueuePillScale",
            )
            val pillAlpha by animateFloatAsState(
                targetValue = if (dismissState.progress > 0.04f && dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) 1f else 0f,
                label = "swipeQueuePillAlpha",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(start = 18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = pillAlpha
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(CircleShape)
                        .background(FlickColors.Crimson)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueuePlayNext,
                        contentDescription = "Play Next",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Play Next",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        },
        content = {
            val activeBg = if (LocalIsDarkTheme.current) Color(0xFF17080B) else FlickColors.CrimsonBright.copy(alpha = 0.08f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isActive) activeBg else MaterialTheme.colorScheme.background)
                    .clickable(onClick = onClick)
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkThumb(
                    artUri = song.albumArtUri,
                    contentDescription = song.album,
                    cornerRadius = 10.dp,
                    placeholderIconSize = 20.dp,
                    modifier = Modifier.size(50.dp),
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isActive) FlickColors.CrimsonBright else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (song.formatLabel.isNotBlank()) {
                            FormatBadge(formatLabel = song.formatLabel)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = "${song.artist} · ${DurationFormatter.format(song.durationMs)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isActive) {
                    PlayingEqualizerBars(
                        isPlaying = isPlaying,
                        modifier = Modifier.padding(end = 6.dp),
                        height = 14.dp,
                    )
                }

                IconButton(
                    onClick = {
                        haptics.play(Haptic.Favorite)
                        onToggleFavorite()
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .springPress(pressedScale = 0.90f),
                ) {
                    BouncyFavoriteIcon(
                        isFavorite = song.isFavorite,
                        modifier = Modifier.size(19.dp),
                    )
                }

                IconButton(
                    onClick = {
                        haptics.play(Haptic.Tick)
                        onOpenActions()
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .springPress(pressedScale = 0.90f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        },
    )
}

@Composable
fun PlaylistNameDialog(
    title: String,
    initialName: String = "",
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Playlist name", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlickColors.CrimsonBright,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = FlickColors.CrimsonBright,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank(),
            ) {
                Text(confirmLabel, color = FlickColors.CrimsonBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
