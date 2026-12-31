package com.flick.flickwave.feature.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.flick.flickwave.core.designsystem.components.GlassContextMenu
import com.flick.flickwave.core.designsystem.components.GlassMenuDivider
import com.flick.flickwave.core.designsystem.components.GlassMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.GlassIconButton
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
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
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onSelectSection: (LibrarySection) -> Unit,
    onSelectSortOrder: (LibrarySortOrder) -> Unit,
    onOpenDetail: (DetailTarget) -> Unit,
    onCloseDetail: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffleList: (List<Song>) -> Unit,
    onPlayPlaylist: (Playlist, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onOpenTrackActions: (Song, (() -> Unit)?) -> Unit,
    onToggleFolderExcluded: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongsToPlaylist: (Long, List<Long>) -> Unit,
    onRemoveSongFromPlaylist: (Long, Long) -> Unit,
    playlistsOnlyMode: Boolean = false,
) {
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var addSongsTarget by remember { mutableStateOf<Playlist?>(null) }
    val haptics = rememberHaptics()

    if (activeDetail != null) {
        val currentPlaylist = (activeDetail as? DetailTarget.PlaylistDetail)?.let { detail ->
            state.playlists.firstOrNull { it.id == detail.playlist.id } ?: detail.playlist
        }
        val playlistArtUris = currentPlaylist?.let { state.playlistArtworkMap[it.id].orEmpty() }.orEmpty()

        CollectionDetailView(
            target = if (currentPlaylist != null) DetailTarget.PlaylistDetail(currentPlaylist) else activeDetail,
            songs = detailSongs,
            playlistArtUris = playlistArtUris,
            activeSongId = activeSongId,
            isPlaying = isPlaying,
            bottomPadding = bottomPadding,
            onBack = onCloseDetail,
            onSongClick = onSongClick,
            onShuffle = { onShuffleList(detailSongs) },
            onAddSongsClick = if (currentPlaylist != null) {
                { addSongsTarget = currentPlaylist }
            } else {
                null
            },
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onOpenTrackActions = { song ->
                val remover: (() -> Unit)? = currentPlaylist?.let { p ->
                    { onRemoveSongFromPlaylist(p.id, song.id) }
                }
                onOpenTrackActions(song, remover)
            },
        )

        addSongsTarget?.let { playlist ->
            AddSongsToPlaylistSheet(
                playlistName = playlist.name,
                allSongs = state.songs,
                existingSongIds = detailSongs.map { it.id }.toSet(),
                onConfirmAdd = { songIds ->
                    onAddSongsToPlaylist(playlist.id, songIds)
                },
                onDismiss = { addSongsTarget = null },
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Large bold Library header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (playlistsOnlyMode) "Playlists" else "Library",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.7).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!playlistsOnlyMode && selectedSection == LibrarySection.SONGS) {
                    Box {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort tracks",
                            size = 38.dp,
                            onClick = { sortMenuExpanded = true },
                        )
                        GlassContextMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            listOf(
                                LibrarySortOrder.TITLE_ASC to "Title (A–Z)",
                                LibrarySortOrder.DATE_ADDED_DESC to "Date Added",
                                LibrarySortOrder.DURATION_DESC to "Duration",
                                LibrarySortOrder.ARTIST_ASC to "Artist",
                            ).forEach { (order, label) ->
                                GlassMenuItem(
                                    label = label,
                                    icon = Icons.Rounded.Check,
                                    accent = state.sortOrder == order,
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSelectSortOrder(order)
                                    },
                                )
                            }
                        }
                    }
                }
                if (playlistsOnlyMode || selectedSection == LibrarySection.PLAYLISTS) {
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "New playlist",
                        size = 38.dp,
                        tint = FlickColors.CrimsonBright,
                        onClick = {
                            haptics.play(Haptic.Select)
                            showCreatePlaylist = true
                        },
                    )
                }
            }
        }

        // Wide horizontal glass filter pills (Playlists first; hidden in center Playlists hub)
        if (!playlistsOnlyMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibrarySection.entries.forEach { section ->
                    val selected = section == selectedSection
                    GlassPill(
                        baseColor = if (selected) FlickColors.CrimsonBright else MaterialTheme.colorScheme.surfaceVariant,
                        tintAlpha = if (selected) 0.24f else 0.72f,
                        onClick = { onSelectSection(section) },
                    ) {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) FlickColors.CrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val slideOffsetPx = with(LocalDensity.current) { 12.dp.roundToPx() }
        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(200)) { slideOffsetPx }) togetherWith
                    fadeOut(tween(150))
            },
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
                                isPlaying = song.id == activeSongId && isPlaying,
                                onClick = { onSongClick(state.songs, index) },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                onPlayNext = { onPlayNext(song) },
                                onOpenActions = { onOpenTrackActions(song, null) },
                                modifier = Modifier.animateItem(),
                            )
                            if (index < state.songs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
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
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        items(items = state.albums, key = { it.id }) { album ->
                            Column(
                                modifier = Modifier
                                    .springPress(pressedScale = 0.96f)
                                    .clickable { onOpenDetail(DetailTarget.AlbumDetail(album)) },
                            ) {
                                ArtworkThumb(
                                    artUri = album.artUri,
                                    contentDescription = album.title,
                                    cornerRadius = 14.dp,
                                    placeholderIconSize = 42.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${album.artist} · ${album.songCount}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                LibrarySection.ARTISTS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = bottomPadding,
                    ) {
                        itemsIndexed(items = state.artists, key = { _, artist -> artist.name }) { index, artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDetail(DetailTarget.ArtistDetail(artist)) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = FlickColors.CrimsonBright)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${artist.songCount} tracks · ${artist.albumCount} albums",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (index < state.artists.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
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
                            Text(
                                text = if (state.filterCallRecordings) {
                                    "Smart Filter ON · Recordings & clips under ${state.minTrackDurationSec}s are hidden automatically."
                                } else {
                                    "Smart Filter OFF · Showing folders matching ${state.minTrackDurationSec}s+ duration."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }

                        val normalizedExcluded = state.excludedFolders.map { it.lowercase() }.toSet()
                        itemsIndexed(items = state.allDiscoveredFolders, key = { _, f -> f.path }) { index, folder ->
                            val isHidden = folder.path.lowercase() in normalizedExcluded
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isHidden) { onOpenDetail(DetailTarget.FolderDetail(folder)) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (isHidden) MaterialTheme.colorScheme.surface else FlickColors.CrimsonSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f) else FlickColors.CrimsonBright,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                        color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isHidden) "Hidden · ${folder.path}" else "${folder.songCount} tracks · ${folder.path}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onToggleFolderExcluded(folder.path) }) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (isHidden) "Show folder" else "Hide folder",
                                        tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (index < state.allDiscoveredFolders.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }

                LibrarySection.PLAYLISTS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = bottomPadding,
                    ) {
                        // Sleek compact "+ New Playlist" glass pill CTA matching Home's pills
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassPill(
                                    modifier = Modifier
                                        .height(42.dp)
                                        .springPress(pressedScale = 0.95f),
                                    baseColor = MaterialTheme.colorScheme.surfaceVariant,
                                    tintAlpha = 0.85f,
                                    onClick = {
                                        haptics.play(Haptic.Select)
                                        showCreatePlaylist = true
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = FlickColors.CrimsonBright,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "New Playlist",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                Text(
                                    text = "${state.playlists.size} playlist${if (state.playlists.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        // Built-in Favorites smart playlist
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDetail(DetailTarget.FavoritesDetail) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FlickColors.CrimsonSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = FlickColors.CrimsonBright, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Favorites", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp), color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${state.favoriteCount} liked track${if (state.favoriteCount == 1) "" else "s"}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (state.playlists.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 84.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }

                        if (state.playlists.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 32.dp, vertical = 48.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No custom playlists yet",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Group your favorite local tracks into custom offline playlists.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    GlassPill(
                                        modifier = Modifier.springPress(pressedScale = 0.95f),
                                        baseColor = MaterialTheme.colorScheme.surfaceVariant,
                                        tintAlpha = 0.85f,
                                        onClick = { showCreatePlaylist = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = FlickColors.CrimsonBright, modifier = Modifier.size(18.dp))
                                            Text("Create Playlist", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(items = state.playlists, key = { _, p -> p.id }) { index, playlist ->
                                var menuOpen by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .animateItem()
                                        .fillMaxWidth()
                                        .clickable { onOpenDetail(DetailTarget.PlaylistDetail(playlist)) }
                                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PlaylistCollageThumb(
                                        artUris = state.playlistArtworkMap[playlist.id].orEmpty(),
                                        contentDescription = playlist.name,
                                        cornerRadius = 12.dp,
                                        iconSize = 24.dp,
                                        modifier = Modifier.size(54.dp),
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${playlist.songCount} track${if (playlist.songCount == 1) "" else "s"}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = {
                                                haptics.play(Haptic.Tick)
                                                menuOpen = true
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "Playlist options",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        GlassContextMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false },
                                        ) {
                                            GlassMenuItem(
                                                label = "Play",
                                                icon = Icons.Rounded.PlayArrow,
                                                enabled = playlist.songCount > 0,
                                                onClick = {
                                                    menuOpen = false
                                                    onPlayPlaylist(playlist, false)
                                                },
                                            )
                                            GlassMenuItem(
                                                label = "Shuffle",
                                                icon = Icons.Rounded.Shuffle,
                                                accent = playlist.songCount > 0,
                                                enabled = playlist.songCount > 0,
                                                onClick = {
                                                    menuOpen = false
                                                    onPlayPlaylist(playlist, true)
                                                },
                                            )
                                            GlassMenuItem(
                                                label = "Rename",
                                                icon = Icons.Rounded.Edit,
                                                onClick = {
                                                    menuOpen = false
                                                    renameTarget = playlist
                                                },
                                            )
                                            GlassMenuDivider()
                                            GlassMenuItem(
                                                label = "Delete",
                                                icon = Icons.Rounded.DeleteOutline,
                                                destructive = true,
                                                onClick = {
                                                    menuOpen = false
                                                    deleteTarget = playlist
                                                },
                                            )
                                        }
                                    }
                                }
                                if (index < state.playlists.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 84.dp, end = 16.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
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

    deleteTarget?.let { target ->
        DeletePlaylistDialog(
            playlistName = target.name,
            onConfirm = {
                onDeletePlaylist(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun CollectionDetailView(
    target: DetailTarget,
    songs: List<Song>,
    playlistArtUris: List<String>,
    activeSongId: Long?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: () -> Unit,
    onAddSongsClick: (() -> Unit)?,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onOpenTrackActions: (Song) -> Unit,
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
        is DetailTarget.PlaylistDetail -> "${songs.size} track${if (songs.size == 1) "" else "s"}"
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
            .background(MaterialTheme.colorScheme.background),
        contentPadding = bottomPadding,
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    size = 38.dp,
                    onClick = onBack,
                )
                if (onAddSongsClick != null) {
                    GlassPill(
                        modifier = Modifier.springPress(pressedScale = 0.95f),
                        baseColor = MaterialTheme.colorScheme.surfaceVariant,
                        tintAlpha = 0.72f,
                        onClick = onAddSongsClick,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = FlickColors.CrimsonBright, modifier = Modifier.size(18.dp))
                            Text("Add Songs", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (target is DetailTarget.PlaylistDetail) {
                    PlaylistCollageThumb(
                        artUris = playlistArtUris.ifEmpty { songs.mapNotNull { it.albumArtUri.takeIf(String::isNotBlank) }.distinct().take(4) },
                        contentDescription = title,
                        cornerRadius = 14.dp,
                        iconSize = 36.dp,
                        modifier = Modifier.size(96.dp),
                    )
                } else {
                    ArtworkThumb(
                        artUri = artUri,
                        contentDescription = title,
                        cornerRadius = 14.dp,
                        placeholderIconSize = 36.dp,
                        modifier = Modifier.size(96.dp),
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .springPress(pressedScale = 0.96f),
                    baseColor = FlickColors.Crimson,
                    tintAlpha = 0.85f,
                    onClick = { if (songs.isNotEmpty()) onSongClick(songs, 0) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp), color = Color.White)
                    }
                }
                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .springPress(pressedScale = 0.96f),
                    baseColor = MaterialTheme.colorScheme.surfaceVariant,
                    tintAlpha = 0.72f,
                    onClick = onShuffle,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = FlickColors.CrimsonBright, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        if (songs.isEmpty() && onAddSongsClick != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("This playlist is empty", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Tap Add Songs to pick local tracks from your library.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassPill(
                        modifier = Modifier.springPress(pressedScale = 0.95f),
                        baseColor = FlickColors.Crimson,
                        tintAlpha = 0.85f,
                        onClick = onAddSongsClick,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Add Songs", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = songs,
                key = { index, song -> "detail_${song.id}_$index" },
            ) { index, song ->
                SongListRow(
                    song = song,
                    isActive = song.id == activeSongId,
                    isPlaying = song.id == activeSongId && isPlaying,
                    onClick = { onSongClick(songs, index) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onOpenActions = { onOpenTrackActions(song) },
                    modifier = Modifier.animateItem(),
                )
                if (index < songs.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}
