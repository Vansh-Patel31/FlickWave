package com.flick.flickwave.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.flick.flickwave.FoundationUiState
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.GLASS_EDGE_WIDTH
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.ScanState
import com.flick.flickwave.core.model.SleepTimerOption
import com.flick.flickwave.core.model.Song
import java.util.Locale

@Composable
fun LibraryFoundationScreen(
    state: FoundationUiState,
    playbackState: PlaybackState,
    audioFxState: AudioFxState,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSongClick: (Int) -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (String) -> Unit,
    onSetEqBandLevel: (Int, Short) -> Unit,
    onSetBassBoost: (Int) -> Unit,
) {
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian)
            .systemBarsPadding(),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlickWaveBrandMark(size = 34.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "FlickWave",
                        style = MaterialTheme.typography.titleLarge,
                        color = FlickColors.TextPrimary,
                    )
                    Text(
                        text = "Phase 2 · Media3 Engine Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickColors.CrimsonBright,
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                enabled = state.scanState !is ScanState.Scanning,
            ) {
                if (state.scanState is ScanState.Scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = FlickColors.Crimson,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rescan library",
                        tint = FlickColors.TextPrimary,
                    )
                }
            }
        }

        // Compact library index stats
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatPill(label = "Tracks", value = state.totalSongCount.toString(), modifier = Modifier.weight(1f))
            StatPill(label = "Albums", value = state.albumCount.toString(), modifier = Modifier.weight(1f))
            StatPill(label = "Artists", value = state.artistCount.toString(), modifier = Modifier.weight(1f))
            StatPill(label = "Favorites", value = state.favoriteCount.toString(), modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live instant search bar
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    "Search tracks, artists, albums, format…",
                    color = FlickColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = FlickColors.TextSecondary)
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = FlickColors.TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = FlickColors.ElevatedSurface,
                unfocusedContainerColor = FlickColors.ElevatedSurface,
                focusedBorderColor = FlickColors.Crimson,
                unfocusedBorderColor = FlickColors.HairlineBorder,
                focusedTextColor = FlickColors.TextPrimary,
                unfocusedTextColor = FlickColors.TextPrimary,
                cursorColor = FlickColors.Crimson,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Song list
        Box(modifier = Modifier.weight(1f)) {
            when (val scan = state.scanState) {
                is ScanState.Error -> {
                    EmptyStatusBlock(title = "Scan failed", subtitle = scan.message)
                }
                is ScanState.Scanning -> {
                    if (state.songs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = FlickColors.Crimson)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Scanning local audio…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlickColors.TextSecondary,
                                )
                            }
                        }
                    } else {
                        SongList(
                            songs = state.songs,
                            activeSongId = playbackState.currentSong?.id,
                            onSongClick = onSongClick,
                            onToggleFavorite = onToggleFavorite,
                        )
                    }
                }
                else -> {
                    if (state.songs.isEmpty()) {
                        EmptyStatusBlock(
                            title = if (state.searchQuery.isBlank()) "No music found yet" else "No matching tracks",
                            subtitle = if (state.searchQuery.isBlank()) {
                                "Add MP3, FLAC, WAV, AAC, M4A, OGG, or OPUS tracks longer than 15 seconds to your device, then tap refresh."
                            } else {
                                "Try a different title, artist, album, or format keyword."
                            },
                        )
                    } else {
                        SongList(
                            songs = state.songs,
                            activeSongId = playbackState.currentSong?.id,
                            onSongClick = onSongClick,
                            onToggleFavorite = onToggleFavorite,
                        )
                    }
                }
            }
        }

        // Compact Phase 2 Playback Verification Bar
        playbackState.currentSong?.let { current ->
            CompactPlaybackBar(
                song = current,
                state = playbackState,
                eqEnabled = audioFxState.enabled,
                onPlayPause = onPlayPause,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onSeekTo = onSeekTo,
                onOpenSleepTimer = { showSleepTimerDialog = true },
                onOpenEq = { showEqDialog = true },
            )
        }
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            remainingMs = playbackState.sleepTimerRemainingMs,
            stopAtEndOfTrack = playbackState.stopAtEndOfTrack,
            onSelect = { option ->
                onSelectSleepTimer(option)
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false },
        )
    }

    if (showEqDialog) {
        EqualizerDialog(
            state = audioFxState,
            onSetEnabled = onSetEqEnabled,
            onSelectPreset = onSelectEqPreset,
            onSetBandLevel = onSetEqBandLevel,
            onSetBassBoost = onSetBassBoost,
            onDismiss = { showEqDialog = false },
        )
    }
}

@Composable
private fun CompactPlaybackBar(
    song: Song,
    state: PlaybackState,
    eqEnabled: Boolean,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEq: () -> Unit,
) {
    val timerActive = state.sleepTimerRemainingMs != null || state.stopAtEndOfTrack
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .background(FlickColors.ElevatedSurface, RoundedCornerShape(18.dp))
            .border(GLASS_EDGE_WIDTH, FlickColors.GlassRim, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(FlickColors.CardSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = FlickColors.TextTertiary,
                    modifier = Modifier.size(18.dp),
                )
                if (song.albumArtUri.isNotBlank()) {
                    val context = LocalContext.current
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(song.albumArtUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = song.album,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = FlickColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (timerActive) {
                        val timerLabel = if (state.stopAtEndOfTrack) {
                            "Sleep: End of track"
                        } else {
                            "Sleep: ${formatDuration(state.sleepTimerRemainingMs ?: 0L)}"
                        }
                        "${song.artist} · $timerLabel"
                    } else {
                        "${song.artist} · ${formatDuration(state.positionMs)} / ${formatDuration(state.durationMs)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (timerActive) FlickColors.CrimsonBright else FlickColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onOpenEq, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = "Equalizer",
                    tint = if (eqEnabled) FlickColors.CrimsonBright else FlickColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onOpenSleepTimer, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = "Sleep Timer",
                    tint = if (timerActive) FlickColors.CrimsonBright else FlickColors.TextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = onSkipPrevious, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = FlickColors.TextPrimary)
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(FlickColors.Crimson)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = FlickColors.TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onSkipNext, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = FlickColors.TextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .clickable {
                    if (state.durationMs > 0L) onSeekTo((state.durationMs * 0.5f).toLong())
                },
            color = FlickColors.Crimson,
            trackColor = FlickColors.SubtleDivider,
        )
    }
}

@Composable
private fun SleepTimerDialog(
    remainingMs: Long?,
    stopAtEndOfTrack: Boolean,
    onSelect: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FlickColors.ElevatedSurface,
        title = { Text("Sleep Timer", color = FlickColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (remainingMs != null || stopAtEndOfTrack) {
                    Text(
                        text = if (stopAtEndOfTrack) {
                            "Stopping smoothly at end of current track"
                        } else {
                            "Time remaining: ${formatDuration(remainingMs ?: 0L)}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.CrimsonBright,
                    )
                } else {
                    Text(
                        text = "Music fades out smoothly over the last 5 seconds before pausing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                SleepTimerOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FlickColors.CardSurface)
                            .clickable { onSelect(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(option.label, color = FlickColors.TextPrimary, style = MaterialTheme.typography.bodyLarge)
                        if (option == SleepTimerOption.END_OF_TRACK && stopAtEndOfTrack) {
                            Text("Active", color = FlickColors.CrimsonBright, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = FlickColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun EqualizerDialog(
    state: AudioFxState,
    onSetEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onSetBandLevel: (Int, Short) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FlickColors.ElevatedSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Equalizer & DSP", color = FlickColors.TextPrimary)
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onSetEnabled,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = FlickColors.Crimson,
                        checkedThumbColor = FlickColors.TextPrimary,
                    ),
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!state.isSupported) {
                    Text(
                        text = if (state.isAttached) {
                            "Hardware EQ unavailable on this device."
                        } else {
                            "Start playback to attach the device AudioFX session."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.TextSecondary,
                    )
                }

                // Preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.presetNames.forEach { preset ->
                        FilterChip(
                            selected = preset.equals(state.selectedPreset, ignoreCase = true),
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FlickColors.Crimson,
                                selectedLabelColor = FlickColors.TextPrimary,
                                containerColor = FlickColors.CardSurface,
                                labelColor = FlickColors.TextSecondary,
                            ),
                        )
                    }
                }

                // Frequency bands
                state.bandLevelsMb.forEachIndexed { idx, levelMb ->
                    val freqHz = state.centerFreqHz.getOrElse(idx) { 0 }
                    val label = if (freqHz >= 1000) "${freqHz / 1000} kHz" else "$freqHz Hz"
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = FlickColors.TextSecondary)
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", levelMb / 100f),
                                style = MaterialTheme.typography.labelSmall,
                                color = FlickColors.TextPrimary,
                            )
                        }
                        Slider(
                            value = levelMb.toFloat(),
                            onValueChange = { onSetBandLevel(idx, it.toInt().toShort()) },
                            valueRange = state.minBandLevelMb.toFloat()..state.maxBandLevelMb.toFloat(),
                            enabled = state.enabled && state.isSupported,
                            colors = SliderDefaults.colors(
                                thumbColor = FlickColors.Crimson,
                                activeTrackColor = FlickColors.Crimson,
                                inactiveTrackColor = FlickColors.SubtleDivider,
                            ),
                        )
                    }
                }

                // BassBoost
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Bass Boost", style = MaterialTheme.typography.labelSmall, color = FlickColors.TextSecondary)
                        Text(
                            text = "${state.bassBoostStrength / 10}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlickColors.CrimsonBright,
                        )
                    }
                    Slider(
                        value = state.bassBoostStrength.toFloat(),
                        onValueChange = { onSetBassBoost(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = state.enabled && state.bassBoostSupported,
                        colors = SliderDefaults.colors(
                            thumbColor = FlickColors.Crimson,
                            activeTrackColor = FlickColors.Crimson,
                            inactiveTrackColor = FlickColors.SubtleDivider,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = FlickColors.CrimsonBright)
            }
        },
    )
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(FlickColors.ElevatedSurface, RoundedCornerShape(14.dp))
            .border(GLASS_EDGE_WIDTH, FlickColors.HairlineBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = FlickColors.TextPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FlickColors.TextSecondary,
        )
    }
}

@Composable
private fun SongList(
    songs: List<Song>,
    activeSongId: Long?,
    onSongClick: (Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        itemsIndexed(items = songs, key = { index, song -> "${song.id}_$index" }) { index, song ->
            SongRow(
                song = song,
                isActive = song.id == activeSongId,
                onClick = { onSongClick(index) },
                onToggleFavorite = { onToggleFavorite(song.id) },
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 82.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = FlickColors.SubtleDivider,
            )
        }
    }
}

@Composable
private fun SongRow(
    song: Song,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isActive) FlickColors.CrimsonSoft else FlickColors.Obsidian)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(FlickColors.CardSurface)
                .border(
                    GLASS_EDGE_WIDTH,
                    if (isActive) FlickColors.Crimson else FlickColors.HairlineBorder,
                    RoundedCornerShape(10.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = if (isActive) FlickColors.CrimsonBright else FlickColors.TextTertiary,
                modifier = Modifier.size(22.dp),
            )
            if (song.albumArtUri.isNotBlank()) {
                val context = LocalContext.current
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(song.albumArtUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = song.album,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isActive) FlickColors.CrimsonBright else FlickColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.formatLabel.isNotEmpty()) {
                    Text(
                        text = song.formatLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = FlickColors.CrimsonBright,
                        modifier = Modifier
                            .background(FlickColors.CrimsonSoft, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = "${song.artist} · ${formatDuration(song.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlickColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (song.isFavorite) "Remove favorite" else "Add favorite",
                tint = if (song.isFavorite) FlickColors.Crimson else FlickColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun EmptyStatusBlock(
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = FlickColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = FlickColors.TextSecondary,
            )
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
