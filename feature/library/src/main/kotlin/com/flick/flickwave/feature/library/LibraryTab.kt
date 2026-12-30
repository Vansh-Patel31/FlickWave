package com.flick.flickwave.feature.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.GlassCard
import com.flick.flickwave.core.designsystem.components.GlassIconButton
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.LibrarySortOrder
import com.flick.flickwave.core.model.Playlist
import com.flick.flickwave.core.model.Song

@Composable
fun LibraryTab(
    state: LibraryUiState,
    selectedSection: LibrarySection,
    activeDetail: DetailTarget?,
    detailSongs: List<Song>,
    activeSongId: Long?,
    bottomPadding: PaddingValues,
    onSelectSection: (LibrarySection) -> Unit,
    onSelectSortOrder: (LibrarySortOrder) -> Unit,
    onOpenDetail: (DetailTarget) -> Unit,
    onCloseDetail: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffleList: (List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onToggleFolderExcluded: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onRemoveSongFromPlaylist: (Long, Long) -> Unit,
) {
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    if (activeDetail != null) {
        CollectionDetailView(
            target = activeDetail,
            songs = detailSongs,
            playlists = state.playlists,
            activeSongId = activeSongId,
            bottomPadding = bottomPadding,
            onBack = onCloseDetail,
            onSongClick = onSongClick,
            onShuffle = { onShuffleList(detailSongs) },
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToPlaylist = onAddSongToPlaylist,
            onRemoveFromPlaylist = if (activeDetail is DetailTarget.PlaylistDetail) {
                { songId -> onRemoveSongFromPlaylist(activeDetail.playlist.id, songId) }
            } else {
                null
            },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineLarge,
                color = FlickColors.TextPrimary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedSection == LibrarySection.SONGS) {
                    Box {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort tracks",
                            onClick = { sortMenuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = FlickColors.ElevatedSurface,
                        ) {
                            listOf(
                                LibrarySortOrder.TITLE_ASC to "Title (A–Z)",
                                LibrarySortOrder.DATE_ADDED_DESC to "Date Added",
                                LibrarySortOrder.DURATION_DESC to "Duration",
                                LibrarySortOrder.ARTIST_ASC to "Artist",
                            ).forEach { (order, label) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            color = if (state.sortOrder == order) FlickColors.CrimsonBright else FlickColors.TextPrimary,
                                        )
                                    },
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSelectSortOrder(order)
                                    },
                                )
                            }
                        }
                    }
                }
                if (selectedSection == LibrarySection.PLAYLISTS) {
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "New playlist",
                        baseColor = FlickColors.Crimson,
                        onClick = { showCreatePlaylist = true },
                    )
                }
            }
        }

        // Segmented glass chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibrarySection.entries.forEach { section ->
                val selected = section == selectedSection
                GlassPill(
                    baseColor = if (selected) FlickColors.Crimson else FlickColors.CardSurface,
                    tintAlpha = if (selected) 0.88f else 0.65f,
                    onClick = { onSelectSection(section) },
                ) {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) FlickColors.TextPrimary else FlickColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(120)) },
            label = "librarySectionTransition",
        ) { section ->
            when (section) {
            LibrarySection.SONGS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = bottomPadding,
                ) {
                    itemsIndexed(
                        items = state.songs,
                        key = { index, song -> "lib_${song.id}_$index" },
                    ) { index, song ->
                        SongListRow(
                            song = song,
                            isActive = song.id == activeSongId,
                            playlists = state.playlists,
                            onClick = { onSongClick(state.songs, index) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToPlaylist = { pid -> onAddSongToPlaylist(pid, song.id) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 82.dp, end = 20.dp),
                            thickness = 0.5.dp,
                            color = FlickColors.SubtleDivider,
                        )
                    }
                }
            }

            LibrarySection.ALBUMS -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 12.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items = state.albums, key = { it.id }) { album ->
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onOpenDetail(DetailTarget.AlbumDetail(album)) },
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                ArtworkThumb(
                                    artUri = album.artUri,
                                    contentDescription = album.title,
                                    cornerRadius = 12.dp,
                                    placeholderIconSize = 40.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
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
                                    text = "${album.artist} · ${album.songCount}",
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

            LibrarySection.ARTISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = bottomPadding,
                ) {
                    items(items = state.artists, key = { it.name }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(DetailTarget.ArtistDetail(artist)) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(FlickColors.CardSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = FlickColors.CrimsonBright)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FlickColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${artist.songCount} tracks · ${artist.albumCount} albums",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlickColors.TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            LibrarySection.FOLDERS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = bottomPadding,
                ) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = if (state.filterCallRecordings) {
                                    "Smart Filter ON · Call recordings, voice notes & clips under ${state.minTrackDurationSec}s are hidden automatically."
                                } else {
                                    "Smart Filter OFF · Showing all music folders matching ${state.minTrackDurationSec}s+ duration."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlickColors.TextSecondary,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    val normalizedExcluded = state.excludedFolders.map { it.lowercase() }.toSet()
                    items(items = state.allDiscoveredFolders, key = { it.path }) { folder ->
                        val isHidden = folder.path.lowercase() in normalizedExcluded
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isHidden) { onOpenDetail(DetailTarget.FolderDetail(folder)) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isHidden) FlickColors.CardSurface else FlickColors.CrimsonSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = if (isHidden) FlickColors.TextTertiary else FlickColors.CrimsonBright,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isHidden) FlickColors.TextTertiary else FlickColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isHidden) "Hidden · ${folder.path}" else "${folder.songCount} tracks · ${folder.path}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlickColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onToggleFolderExcluded(folder.path) }) {
                                Icon(
                                    imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isHidden) "Show folder" else "Hide folder",
                                    tint = if (isHidden) FlickColors.TextTertiary else FlickColors.TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            LibrarySection.PLAYLISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = bottomPadding,
                ) {
                    // Built-in Favorites smart playlist
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOpenDetail(DetailTarget.FavoritesDetail) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FlickColors.CrimsonSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = FlickColors.CrimsonBright)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Favorites", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                                    Text(
                                        "${state.favoriteCount} liked tracks",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FlickColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    items(items = state.playlists, key = { it.id }) { playlist ->
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOpenDetail(DetailTarget.PlaylistDetail(playlist)) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FlickColors.CardSurface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.PlaylistPlay,
                                        contentDescription = null,
                                        tint = FlickColors.TextPrimary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                                    Text(
                                        "${playlist.songCount} tracks",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FlickColors.TextSecondary,
                                    )
                                }
                                IconButton(onClick = { renameTarget = playlist }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = FlickColors.TextSecondary, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = FlickColors.CrimsonBright, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showCreatePlaylist) {
        PlaylistNameDialog(
            title = "New Playlist",
            confirmLabel = "Create",
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreatePlaylist = false
            },
            onDismiss = { showCreatePlaylist = false },
        )
    }

    renameTarget?.let { target ->
        PlaylistNameDialog(
            title = "Rename Playlist",
            initialName = target.name,
            confirmLabel = "Save",
            onConfirm = { newName ->
                onRenamePlaylist(target.id, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }
}

@Composable
private fun CollectionDetailView(
    target: DetailTarget,
    songs: List<Song>,
    playlists: List<Playlist>,
    activeSongId: Long?,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
    onRemoveFromPlaylist: ((Long) -> Unit)?,
) {
    val title = when (target) {
        is DetailTarget.AlbumDetail -> target.album.title
        is DetailTarget.ArtistDetail -> target.artist.name
        is DetailTarget.FolderDetail -> target.folder.name
        is DetailTarget.PlaylistDetail -> target.playlist.name
        DetailTarget.FavoritesDetail -> "Favorites"
    }
    val subtitle = when (target) {
        is DetailTarget.AlbumDetail -> "${target.album.artist} · ${songs.size} tracks"
        is DetailTarget.ArtistDetail -> "${songs.size} tracks"
        is DetailTarget.FolderDetail -> target.folder.path
        is DetailTarget.PlaylistDetail -> "${songs.size} tracks"
        DetailTarget.FavoritesDetail -> "${songs.size} liked tracks"
    }
    val artUri = when (target) {
        is DetailTarget.AlbumDetail -> target.album.artUri
        is DetailTarget.ArtistDetail -> target.artist.artUri
        is DetailTarget.FolderDetail -> target.folder.artUri
        is DetailTarget.PlaylistDetail -> songs.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty()
        DetailTarget.FavoritesDetail -> songs.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian),
        contentPadding = bottomPadding,
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkThumb(
                    artUri = artUri,
                    contentDescription = title,
                    cornerRadius = 18.dp,
                    placeholderIconSize = 36.dp,
                    modifier = Modifier.size(92.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = FlickColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FlickColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    baseColor = FlickColors.Crimson,
                    tintAlpha = 0.88f,
                    onClick = { if (songs.isNotEmpty()) onSongClick(songs, 0) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = FlickColors.TextPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                    }
                }
                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    baseColor = FlickColors.CardSurface,
                    tintAlpha = 0.72f,
                    onClick = onShuffle,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = FlickColors.TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle", style = MaterialTheme.typography.titleMedium, color = FlickColors.TextPrimary)
                    }
                }
            }
        }

        itemsIndexed(
            items = songs,
            key = { index, song -> "detail_${song.id}_$index" },
        ) { index, song ->
            SongListRow(
                song = song,
                isActive = song.id == activeSongId,
                playlists = playlists,
                onClick = { onSongClick(songs, index) },
                onToggleFavorite = { onToggleFavorite(song.id) },
                onPlayNext = { onPlayNext(song) },
                onAddToPlaylist = { pid -> onAddToPlaylist(pid, song.id) },
                onRemoveFromPlaylist = onRemoveFromPlaylist?.let { remover -> { remover(song.id) } },
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 82.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = FlickColors.SubtleDivider,
            )
        }
    }
}
