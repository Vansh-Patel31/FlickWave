package com.flick.flickwave.feature.library

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.DurationFormatter
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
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
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenWrapped: () -> Unit,
    onShuffleAll: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onOpenFavorites: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onOpenTrackActions: (Song) -> Unit,
) {
    val isScanning = state.scanState is ScanState.Scanning
    val recentOrQuickPicks = state.recentlyPlayedSongs.ifEmpty { state.songs.take(12) }
    val recentTitle = if (state.recentlyPlayedSongs.isNotEmpty()) "Jump Back In" else "Ready to Play"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = bottomPadding,
    ) {
        // Minimal top header: brand monogram + bold title | circular glass icons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlickWaveBrandMark(size = 34.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "FlickWave",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.AutoGraph,
                        contentDescription = "FlickWave Wrapped",
                        tint = FlickColors.CrimsonBright,
                        size = 38.dp,
                        iconSize = 19.dp,
                        onClick = onOpenWrapped,
                    )
                    if (isScanning) {
                        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = FlickColors.CrimsonBright,
                            )
                        }
                    } else {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Rescan library",
                            size = 38.dp,
                            iconSize = 19.dp,
                            onClick = onRefresh,
                        )
                    }
                }
            }
        }

        // Single sleek row of compact translucent glass action pills (42.dp height)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionGlassPill(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle All",
                    iconTint = FlickColors.CrimsonBright,
                    onClick = onShuffleAll,
                )
                ActionGlassPill(
                    icon = Icons.Rounded.Favorite,
                    label = if (state.favoriteCount > 0) "Favorites · ${state.favoriteCount}" else "Favorites",
                    iconTint = FlickColors.CrimsonBright,
                    onClick = onOpenFavorites,
                )
                ActionGlassPill(
                    icon = Icons.Rounded.AutoGraph,
                    label = "Wrapped",
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenWrapped,
                )
            }
        }

        // Subtle inline library count meta
        if (state.songs.isNotEmpty()) {
            item {
                Text(
                    text = "${state.songs.size} tracks · ${state.albums.size} albums · ${DurationFormatter.formatTotalLabel(state.totalDurationMs)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
                )
            }
        }

        // Recently Added — wide borderless square album tiles (156.dp, 14.dp radius)
        if (state.recentlyAddedAlbums.isNotEmpty()) {
            item {
                SectionHeader(title = "Recently Added")
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(items = state.recentlyAddedAlbums, key = { it.id }) { album ->
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .springPress(pressedScale = 0.96f)
                                .clickable { onAlbumClick(album) },
                        ) {
                            ArtworkThumb(
                                artUri = album.artUri,
                                contentDescription = album.title,
                                cornerRadius = 14.dp,
                                placeholderIconSize = 40.dp,
                                modifier = Modifier.size(156.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = album.artist,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Jump Back In / Ready to Play — borderless list with 0.5.dp 6% white inset dividers
        if (recentOrQuickPicks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(title = recentTitle)
            }
            itemsIndexed(
                items = recentOrQuickPicks,
                key = { index, song -> "home_${song.id}_$index" },
            ) { index, song ->
                SongListRow(
                    song = song,
                    isActive = song.id == activeSongId,
                    isPlaying = song.id == activeSongId && isPlaying,
                    onClick = { onSongClick(recentOrQuickPicks, index) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onOpenActions = { onOpenTrackActions(song) },
                    modifier = Modifier.animateItem(),
                )
                if (index < recentOrQuickPicks.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        } else if (state.scanState !is ScanState.Scanning) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 72.dp),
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
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add audio files longer than ${state.minTrackDurationSec}s to your device, or lower the smart filter in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionGlassPill(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    onClick: () -> Unit,
) {
    GlassPill(
        modifier = Modifier
            .height(42.dp)
            .springPress(pressedScale = 0.95f),
        baseColor = MaterialTheme.colorScheme.surfaceVariant,
        tintAlpha = 0.85f,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
    )
}
