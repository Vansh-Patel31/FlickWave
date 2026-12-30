package com.flick.flickwave.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.DurationFormatter
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
import com.flick.flickwave.core.designsystem.components.GlassCard
import com.flick.flickwave.core.designsystem.components.GlassIconButton
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.Album
import com.flick.flickwave.core.model.ScanState
import com.flick.flickwave.core.model.Song

@Composable
fun HomeTab(
    state: LibraryUiState,
    activeSongId: Long?,
    bottomPadding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenWrapped: () -> Unit,
    onShuffleAll: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onOpenFavorites: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
) {
    val isScanning = state.scanState is ScanState.Scanning
    val recentOrQuickPicks = state.recentlyPlayedSongs.ifEmpty { state.songs.take(8) }
    val recentTitle = if (state.recentlyPlayedSongs.isNotEmpty()) "Recently Played" else "Ready to Play"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF190C0E), FlickColors.Obsidian, FlickColors.Obsidian),
                ),
            ),
        contentPadding = bottomPadding,
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlickWaveBrandMark(size = 36.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "FlickWave",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FlickColors.TextPrimary,
                        )
                        Text(
                            text = "${state.songs.size} tracks · ${DurationFormatter.formatTotalLabel(state.totalDurationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlickColors.TextSecondary,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.AutoGraph,
                        contentDescription = "FlickWave Wrapped",
                        tint = FlickColors.CrimsonBright,
                        onClick = onOpenWrapped,
                    )
                    if (isScanning) {
                        Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = FlickColors.Crimson,
                            )
                        }
                    } else {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Rescan library",
                            onClick = onRefresh,
                        )
                    }
                }
            }
        }

        // Hero Shuffle All Glass Pill CTA + Quick Stats
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .springPress(pressedScale = 0.95f),
                    baseColor = FlickColors.Crimson,
                    tintAlpha = 0.86f,
                    onClick = onShuffleAll,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = FlickColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Shuffle All",
                            style = MaterialTheme.typography.titleMedium,
                            color = FlickColors.TextPrimary,
                        )
                    }
                }

                if (state.favoriteCount > 0) {
                    GlassPill(
                        modifier = Modifier.height(54.dp),
                        baseColor = FlickColors.CardSurface,
                        tintAlpha = 0.72f,
                        onClick = onOpenFavorites,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Favorites",
                                tint = FlickColors.CrimsonBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${state.favoriteCount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = FlickColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Smart filter status strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniStatCard(label = "Albums", value = state.albums.size.toString(), modifier = Modifier.weight(1f))
                MiniStatCard(label = "Artists", value = state.artists.size.toString(), modifier = Modifier.weight(1f))
                MiniStatCard(
                    label = "Filter",
                    value = if (state.minTrackDurationSec > 0) "${state.minTrackDurationSec}s+" else "Off",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Recently Added Albums Carousel
        if (state.recentlyAddedAlbums.isNotEmpty()) {
            item {
                SectionHeader(title = "Recently Added", subtitle = "Latest albums on device")
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items = state.recentlyAddedAlbums, key = { it.id }) { album ->
                        GlassCard(
                            modifier = Modifier.width(148.dp),
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onAlbumClick(album) },
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                ArtworkThumb(
                                    artUri = album.artUri,
                                    contentDescription = album.title,
                                    cornerRadius = 12.dp,
                                    placeholderIconSize = 36.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(128.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FlickColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = album.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlickColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recently Played / Ready to Play List
        if (recentOrQuickPicks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(
                    title = recentTitle,
                    subtitle = if (state.recentlyPlayedSongs.isNotEmpty()) "Picked up from your history" else "Tap any track to start playing",
                )
            }
            itemsIndexed(
                items = recentOrQuickPicks,
                key = { index, song -> "home_${song.id}_$index" },
            ) { index, song ->
                SongListRow(
                    song = song,
                    isActive = song.id == activeSongId,
                    playlists = state.playlists,
                    onClick = { onSongClick(recentOrQuickPicks, index) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToPlaylist = { playlistId -> onAddToPlaylist(playlistId, song.id) },
                )
            }
        } else if (state.scanState !is ScanState.Scanning) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(FlickColors.CrimsonSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            FlickWaveBrandMark(size = 32.dp, showContainer = false)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No music found yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = FlickColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add audio files longer than ${state.minTrackDurationSec}s to your device, or lower the smart filter in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlickColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = FlickColors.TextSecondary)
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = FlickColors.TextSecondary)
    }
}
