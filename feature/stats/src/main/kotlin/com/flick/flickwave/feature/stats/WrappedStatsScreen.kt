package com.flick.flickwave.feature.stats

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.DurationFormatter
import com.flick.flickwave.core.designsystem.components.GlassCard
import com.flick.flickwave.core.designsystem.components.GlassIconButton
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.LocalIsDarkTheme
import com.flick.flickwave.core.model.StatsTimeRange
import com.flick.flickwave.core.model.WrappedStats
import kotlinx.coroutines.launch

@Composable
fun WrappedStatsScreen(
    stats: WrappedStats,
    selectedRange: StatsTimeRange,
    onSelectRange: (StatsTimeRange) -> Unit,
    onPlaySongId: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }

    val isDark = LocalIsDarkTheme.current
    val bgTop = if (isDark) Color(0xFF1F0C0F) else Color(0xFFFDEDEF)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "FlickWave Wrapped",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "100% offline listening stats",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!stats.isEmpty) {
                        GlassPill(
                            baseColor = FlickColors.Crimson,
                            tintAlpha = 0.88f,
                            onClick = {
                                if (!exporting) {
                                    exporting = true
                                    scope.launch {
                                        val res = WrappedCardExporter.exportAndShare(context, stats)
                                        exporting = false
                                        if (res.isFailure) {
                                            Toast.makeText(context, "Could not export Wrapped card", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (exporting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share Wrapped card",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Time-range chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatsTimeRange.entries.forEach { range ->
                        val active = range == selectedRange
                        GlassPill(
                            baseColor = if (active) FlickColors.Crimson else MaterialTheme.colorScheme.surfaceVariant,
                            tintAlpha = if (active) 0.88f else 0.72f,
                            onClick = { onSelectRange(range) },
                        ) {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            if (stats.isEmpty) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = FlickColors.CrimsonBright,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Your Wrapped starts here",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Listen to tracks for at least 30 seconds and FlickWave will build your private offline Wrapped stats automatically.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                // Hero stats card
                item {
                    GlassCard(shape = RoundedCornerShape(24.dp)) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "TOTAL LISTENING TIME",
                                style = MaterialTheme.typography.labelSmall,
                                color = FlickColors.CrimsonBright,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = DurationFormatter.formatTotalLabel(stats.totalListeningMs),
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val peakText = stats.peakHour?.let {
                                " · Peak hour ${WrappedCardExporter.formatHourLabel(it)}"
                            }.orEmpty()
                            Text(
                                text = "${stats.totalPlays} completed plays$peakText",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Top 5 Songs
                if (stats.topSongs.isNotEmpty()) {
                    item {
                        GlassCard(shape = RoundedCornerShape(22.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("Top 5 Songs", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                stats.topSongs.forEachIndexed { index, song ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onPlaySongId(song.songId) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = FlickColors.CrimsonBright,
                                            modifier = Modifier.width(26.dp),
                                        )
                                        ArtworkThumb(
                                            artUri = song.albumArtUri,
                                            contentDescription = song.title,
                                            cornerRadius = 10.dp,
                                            placeholderIconSize = 18.dp,
                                            modifier = Modifier.size(46.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = song.artist,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        val mins = (song.totalPlayedMs / 60_000L).coerceAtLeast(1L)
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${song.playCount}x", style = MaterialTheme.typography.labelLarge, color = FlickColors.CrimsonBright)
                                            Text("${mins}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Top 5 Artists
                if (stats.topArtists.isNotEmpty()) {
                    item {
                        GlassCard(shape = RoundedCornerShape(22.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Top 5 Artists", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                stats.topArtists.forEachIndexed { index, artist ->
                                    val mins = (artist.totalPlayedMs / 60_000L).coerceAtLeast(1L)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = FlickColors.CrimsonBright,
                                            modifier = Modifier.width(26.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = artist.artist,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${artist.playCount} plays",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Listening Rhythm (24-hour crimson bar breakdown)
                item {
                    val maxBucket = (stats.hourlyBuckets.maxOrNull() ?: 1).coerceAtLeast(1)
                    GlassCard(shape = RoundedCornerShape(22.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Listening Rhythm", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = stats.peakHour?.let { "Most active around ${WrappedCardExporter.formatHourLabel(it)}" }
                                    ?: "Activity across 24 hours",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                stats.hourlyBuckets.forEachIndexed { hour, count ->
                                    val fraction = (count.toFloat() / maxBucket.toFloat()).coerceIn(0.06f, 1f)
                                    val isPeak = stats.peakHour == hour && count > 0
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(if (count == 0) 0.06f else fraction)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isPeak -> FlickColors.CrimsonBright
                                                    count > 0 -> FlickColors.Crimson.copy(alpha = 0.55f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                },
                                            ),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("12 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                                Text("6 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                                Text("12 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                                Text("6 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                                Text("11 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                            }
                        }
                    }
                }
            }
        }
    }
}
