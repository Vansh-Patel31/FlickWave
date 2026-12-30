package com.flick.flickwave.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
import com.flick.flickwave.core.designsystem.components.GlassCard
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.theme.FlickColors

@Composable
fun SettingsTab(
    state: LibraryUiState,
    bottomPadding: PaddingValues,
    onToggleSmartFilter: (Boolean) -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = bottomPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = FlickColors.TextPrimary,
            )
        }

        // Smart Library Filtering (OnePlus-style clean library)
        item {
            GlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Smart Music Library", style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Audio Filter", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                            Text(
                                "Hides call recordings, WhatsApp voice notes, system sounds & clips under 100 KB.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlickColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.filterCallRecordings,
                            onCheckedChange = onToggleSmartFilter,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = FlickColors.Crimson,
                                checkedThumbColor = FlickColors.TextPrimary,
                            ),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Minimum Track Duration", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "Off", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
                                val selected = state.minTrackDurationSec == sec
                                GlassPill(
                                    baseColor = if (selected) FlickColors.Crimson else FlickColors.ElevatedSurface,
                                    tintAlpha = if (selected) 0.88f else 0.72f,
                                    onClick = { onSelectMinDuration(sec) },
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) FlickColors.TextPrimary else FlickColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hidden / Excluded folders
        if (state.excludedFolders.isNotEmpty()) {
            item {
                GlassCard(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Hidden Folders", style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)
                        state.excludedFolders.sorted().forEach { path ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUnhideFolder(path) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = path,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlickColors.TextSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(Icons.Rounded.Visibility, contentDescription = "Unhide folder", tint = FlickColors.CrimsonBright)
                            }
                        }
                    }
                }
            }
        }

        // Appearance & Playback
        item {
            GlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Appearance & Playback", style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Glass Blur Intensity", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                            Text(
                                text = "${(state.blurIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlickColors.CrimsonBright,
                            )
                        }
                        Slider(
                            value = state.blurIntensity,
                            onValueChange = onBlurIntensityChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = FlickColors.TextPrimary,
                                activeTrackColor = FlickColors.CrimsonBright,
                                inactiveTrackColor = FlickColors.SubtleDivider,
                            ),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gapless Playback", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                            Text(
                                "Seamless transitions between consecutive album tracks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlickColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.gaplessPlayback,
                            onCheckedChange = onToggleGapless,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = FlickColors.Crimson,
                                checkedThumbColor = FlickColors.TextPrimary,
                            ),
                        )
                    }
                }
            }
        }

        // About card
        item {
            GlassCard(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FlickWaveBrandMark(size = 44.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text("FlickWave", style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)
                        Text(
                            "Offline-first music player · Zero ads · Zero tracking\nGNU GPL v3.0 · Pure Glass Edition",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlickColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
