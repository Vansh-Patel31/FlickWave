package com.flick.flickwave.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.components.GlassSurface
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.Album
import com.flick.flickwave.core.model.Artist
import com.flick.flickwave.core.model.Song

@Composable
fun SearchTab(
    state: LibraryUiState,
    activeSongId: Long?,
    bottomPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
) {
    val q = state.searchQuery.trim().lowercase()
    val matchingSongs = if (q.isEmpty()) emptyList() else state.songs.filter {
        it.title.lowercase().contains(q) ||
            it.artist.lowercase().contains(q) ||
            it.album.lowercase().contains(q) ||
            it.formatLabel.lowercase().contains(q)
    }
    val matchingAlbums = if (q.isEmpty()) emptyList() else state.albums.filter {
        it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
    }
    val matchingArtists = if (q.isEmpty()) emptyList() else state.artists.filter {
        it.name.lowercase().contains(q)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian),
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            color = FlickColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        // Floating glass search input
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            hazeState = null,
            shape = RoundedCornerShape(18.dp),
            baseColor = FlickColors.ElevatedSurface,
            tintAlpha = 0.88f,
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        "Songs, albums, artists or format…",
                        color = FlickColors.TextSecondary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = FlickColors.CrimsonBright)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = FlickColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = FlickColors.TextPrimary,
                    unfocusedTextColor = FlickColors.TextPrimary,
                    cursorColor = FlickColors.CrimsonBright,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Quick format filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("FLAC", "MP3", "WAV", "M4A", "OGG", "OPUS").forEach { format ->
                val active = q.equals(format, ignoreCase = true)
                GlassPill(
                    baseColor = if (active) FlickColors.Crimson else FlickColors.CardSurface,
                    tintAlpha = 0.72f,
                    onClick = { onSearchQueryChange(if (active) "" else format) },
                ) {
                    Text(
                        text = format,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) FlickColors.TextPrimary else FlickColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = bottomPadding,
        ) {
            if (q.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Search your offline collection",
                            style = MaterialTheme.typography.titleLarge,
                            color = FlickColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Find songs, albums, artists, or tap a format pill like FLAC above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlickColors.TextSecondary,
                        )
                    }
                }
            } else {
                if (matchingSongs.isNotEmpty()) {
                    item {
                        SearchSectionLabel("Songs (${matchingSongs.size})")
                    }
                    itemsIndexed(
                        items = matchingSongs,
                        key = { index, song -> "sr_${song.id}_$index" },
                    ) { index, song ->
                        SongListRow(
                            song = song,
                            isActive = song.id == activeSongId,
                            playlists = state.playlists,
                            onClick = { onSongClick(matchingSongs, index) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToPlaylist = { pid -> onAddToPlaylist(pid, song.id) },
                        )
                    }
                }
                if (matchingAlbums.isNotEmpty()) {
                    item {
                        SearchSectionLabel("Albums (${matchingAlbums.size})")
                    }
                    items(items = matchingAlbums, key = { "sra_${it.id}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAlbumClick(album) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkThumb(
                                artUri = album.artUri,
                                contentDescription = album.title,
                                cornerRadius = 10.dp,
                                modifier = Modifier.size(46.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(album.title, style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(album.artist, style = MaterialTheme.typography.bodyMedium, color = FlickColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (matchingArtists.isNotEmpty()) {
                    item {
                        SearchSectionLabel("Artists (${matchingArtists.size})")
                    }
                    items(items = matchingArtists, key = { "srart_${it.name}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onArtistClick(artist) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(artist.name, style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                                Text("${artist.songCount} tracks · ${artist.albumCount} albums", style = MaterialTheme.typography.bodyMedium, color = FlickColors.TextSecondary)
                            }
                        }
                    }
                }
                if (matchingSongs.isEmpty() && matchingAlbums.isEmpty() && matchingArtists.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("No matches found", style = MaterialTheme.typography.titleLarge, color = FlickColors.TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Try another keyword or check Library > Folders.", style = MaterialTheme.typography.bodyMedium, color = FlickColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = FlickColors.CrimsonBright,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}
