package com.flick.flickwave.feature.library

import com.flick.flickwave.core.model.Album
import com.flick.flickwave.core.model.AppThemeMode
import com.flick.flickwave.core.model.Artist
import com.flick.flickwave.core.model.Folder
import com.flick.flickwave.core.model.LibrarySortOrder
import com.flick.flickwave.core.model.Playlist
import com.flick.flickwave.core.model.ScanState
import com.flick.flickwave.core.model.Song

enum class RootTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    PLAYLISTS("Playlists"),
    SEARCH("Search"),
    SETTINGS("Settings"),
}

enum class LibrarySection(val label: String) {
    PLAYLISTS("Playlists"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
}

sealed interface DetailTarget {
    data class AlbumDetail(val album: Album) : DetailTarget
    data class ArtistDetail(val artist: Artist) : DetailTarget
    data class FolderDetail(val folder: Folder) : DetailTarget
    data class PlaylistDetail(val playlist: Playlist) : DetailTarget
    data object FavoritesDetail : DetailTarget
}

data class LibraryUiState(
    val scanState: ScanState = ScanState.Idle,
    val songs: List<Song> = emptyList(),
    val recentlyAddedAlbums: List<Album> = emptyList(),
    val recentlyPlayedSongs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val allDiscoveredFolders: List<Folder> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val playlistArtworkMap: Map<Long, List<String>> = emptyMap(),
    val sortOrder: LibrarySortOrder = LibrarySortOrder.TITLE_ASC,
    val searchQuery: String = "",
    val minTrackDurationSec: Int = 30,
    val filterCallRecordings: Boolean = true,
    val excludedFolders: Set<String> = emptySet(),
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val blurIntensity: Float = 0.75f,
    val gaplessPlayback: Boolean = true,
    val stopOnSwipeAway: Boolean = true,
    val totalDurationMs: Long = 0L,
    val favoriteCount: Int = 0,
)
