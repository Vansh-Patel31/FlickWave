package com.flick.flickwave.feature.library

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
import com.flick.flickwave.core.designsystem.components.GlassCard
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.theme.FlickColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    state: LibraryUiState,
    cachedLyricsCount: Int,
    bottomPadding: PaddingValues,
    onToggleSmartFilter: (Boolean) -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleStopOnSwipeAway: (Boolean) -> Unit,
    onClearCachedLyrics: () -> Unit,
) {
    val context = LocalContext.current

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

        // Appearance, Playback & Storage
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
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(FlickColors.TextPrimary),
                                )
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(4.dp),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = FlickColors.CrimsonBright,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                                    ),
                                    thumbTrackGapSize = 0.dp,
                                    drawStopIndicator = null,
                                )
                            },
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stop Playback on Swipe Away", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                            Text(
                                "Closes playback and clears the notification when swiped from Recents.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlickColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.stopOnSwipeAway,
                            onCheckedChange = onToggleStopOnSwipeAway,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = FlickColors.Crimson,
                                checkedThumbColor = FlickColors.TextPrimary,
                            ),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = cachedLyricsCount > 0) {
                                onClearCachedLyrics()
                                Toast.makeText(context, "Cleared cached lyrics", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Clear Cached Lyrics", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                            Text(
                                text = if (cachedLyricsCount == 0) {
                                    "No cached lyrics stored locally"
                                } else {
                                    "$cachedLyricsCount track${if (cachedLyricsCount == 1) "" else "s"} cached for offline viewing"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlickColors.TextSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear cached lyrics",
                            tint = if (cachedLyricsCount > 0) FlickColors.CrimsonBright else FlickColors.TextTertiary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // About, Social Links & Open-Source Attribution
        item {
            GlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FlickWaveBrandMark(size = 46.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("FlickWave v2.6", style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)
                            Text(
                                "By Vansh Patel (@Vansh-Patel31)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlickColors.CrimsonBright,
                            )
                        }
                    }

                    // Social glass pill buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "GitHub" to "https://github.com/Vansh-Patel31",
                            "Instagram" to "https://instagram.com/Vansh._.patel31",
                            "X" to "https://x.com/FlickForReal69",
                        ).forEach { (label, url) ->
                            GlassPill(
                                modifier = Modifier.weight(1f),
                                baseColor = FlickColors.ElevatedSurface,
                                tintAlpha = 0.78f,
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        context.startActivity(intent)
                                    }.onFailure {
                                        Toast.makeText(context, "No browser found to open $label", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FlickColors.TextPrimary,
                                    modifier = Modifier.padding(vertical = 9.dp),
                                )
                            }
                        }
                    }

                    Text(
                        "100% offline-first. Internet is used solely for optional keyless LRCLIB lyrics. Zero ads, zero tracking, zero accounts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.TextSecondary,
                    )
                }
            }
        }
    }
}
