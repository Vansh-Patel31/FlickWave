package com.flick.flickwave.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.DurationFormatter
import com.flick.flickwave.core.designsystem.components.PlayingEqualizerBars
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.GLASS_EDGE_WIDTH
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.SleepTimerOption
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playbackState: PlaybackState,
    onJumpToIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Up Next", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "${playbackState.queue.size} tracks in queue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                itemsIndexed(
                    items = playbackState.queue,
                    key = { index, song -> "${song.id}_$index" },
                ) { index, song ->
                    val isCurrent = index == playbackState.currentIndex
                    Row(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .background(if (isCurrent) FlickColors.CrimsonSoft else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                            .clickable {
                                haptics.play(Haptic.Select)
                                onJumpToIndex(index)
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkThumb(
                            artUri = song.albumArtUri,
                            contentDescription = song.album,
                            cornerRadius = 9.dp,
                            placeholderIconSize = 18.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) FlickColors.CrimsonBright else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${song.artist} · ${DurationFormatter.format(song.durationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isCurrent) {
                            PlayingEqualizerBars(
                                isPlaying = playbackState.isPlaying,
                                modifier = Modifier.padding(horizontal = 10.dp),
                                height = 16.dp,
                            )
                        } else {
                            IconButton(
                                onClick = {
                                    haptics.play(Haptic.Tick)
                                    onRemoveIndex(index)
                                },
                                modifier = Modifier.springPress(pressedScale = 0.88f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    state: AudioFxState,
    onSetEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onSetBandLevel: (Int, Short) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Equalizer & Bass", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (state.isSupported) "5-band hardware DSP" else "Waiting for active playback session",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.enabled,
                    onCheckedChange = {
                        haptics.play(Haptic.Tick)
                        onSetEnabled(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = FlickColors.Crimson,
                        checkedThumbColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.presetNames.forEach { preset ->
                    FilterChip(
                        selected = preset.equals(state.selectedPreset, ignoreCase = true),
                        onClick = {
                            haptics.play(Haptic.Tick)
                            onSelectPreset(preset)
                        },
                        label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FlickColors.Crimson,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            state.bandLevelsMb.forEachIndexed { idx, levelMb ->
                val freqHz = state.centerFreqHz.getOrElse(idx) { 0 }
                val label = if (freqHz >= 1000) "${freqHz / 1000} kHz" else "$freqHz Hz"
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.US, "%+.1f dB", levelMb / 100f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Slider(
                        value = levelMb.toFloat(),
                        onValueChange = { onSetBandLevel(idx, it.toInt().toShort()) },
                        valueRange = state.minBandLevelMb.toFloat()..state.maxBandLevelMb.toFloat(),
                        enabled = state.enabled && state.isSupported,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.onSurface,
                            activeTrackColor = FlickColors.CrimsonBright,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Bass Boost", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${state.bassBoostStrength / 10}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = FlickColors.CrimsonBright,
                    )
                }
                Slider(
                    value = state.bassBoostStrength.toFloat(),
                    onValueChange = { onSetBassBoost(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = state.enabled && state.bassBoostSupported,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onSurface,
                        activeTrackColor = FlickColors.CrimsonBright,
                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    remainingMs: Long?,
    stopAtEndOfTrack: Boolean,
    onSelect: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = FlickColors.CrimsonBright,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sleep Timer", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }

            Text(
                text = when {
                    stopAtEndOfTrack -> "Pausing smoothly after current track ends."
                    remainingMs != null -> "Time remaining: ${DurationFormatter.format(remainingMs)} (5s smooth fade-out)"
                    else -> "Smooth 5-second volume fade-out right before pausing."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (remainingMs != null || stopAtEndOfTrack) FlickColors.CrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(6.dp))

            SleepTimerOption.entries.forEach { option ->
                val isSelected = when (option) {
                    SleepTimerOption.END_OF_TRACK -> stopAtEndOfTrack
                    SleepTimerOption.OFF -> remainingMs == null && !stopAtEndOfTrack
                    else -> false
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springPress(pressedScale = 0.96f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) FlickColors.CrimsonSoft else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            GLASS_EDGE_WIDTH,
                            if (isSelected) FlickColors.Crimson.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            haptics.play(Haptic.Select)
                            onSelect(option)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) FlickColors.CrimsonBright else MaterialTheme.colorScheme.onSurface,
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = FlickColors.CrimsonBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
