package com.flick.flickwave.core.data.repository

import com.flick.flickwave.core.data.db.FavoriteDao
import com.flick.flickwave.core.data.db.PlayHistoryDao
import com.flick.flickwave.core.data.db.PlaylistDao
import com.flick.flickwave.core.data.db.PlaylistEntity
import com.flick.flickwave.core.data.prefs.UserPreferencesRepository
import com.flick.flickwave.core.data.scanner.MediaStoreAudioScanner
import com.flick.flickwave.core.model.Album
import com.flick.flickwave.core.model.Artist
import com.flick.flickwave.core.model.Folder
import com.flick.flickwave.core.model.Playlist
import com.flick.flickwave.core.model.ScanState
import com.flick.flickwave.core.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface LibraryRepository {
    val scanState: StateFlow<ScanState>
    fun observeSongs(): Flow<List<Song>>
    fun observeAlbums(): Flow<List<Album>>
    fun observeArtists(): Flow<List<Artist>>
    fun observeFolders(): Flow<List<Folder>>
    fun observeAllDiscoveredFolders(): Flow<List<Folder>>
    fun observePlaylists(): Flow<List<Playlist>>
    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>>
    fun observePlaylistArtworkMap(): Flow<Map<Long, List<String>>>
    fun observeRecentlyPlayed(limit: Int = 10): Flow<List<Song>>
    fun observeAudioChanges(): Flow<Unit>

    suspend fun scanLibrary()
    suspend fun toggleFavorite(songId: Long): Boolean
    suspend fun createPlaylist(name: String, description: String = ""): Long
    suspend fun renamePlaylist(playlistId: Long, newName: String)
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long)
    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>)
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)
    suspend fun toggleExcludedFolder(folderPath: String)
    suspend fun setMinTrackDurationSec(seconds: Int)
    suspend fun setFilterCallRecordings(enabled: Boolean)
}

@Singleton
class LocalLibraryRepository @Inject constructor(
    private val scanner: MediaStoreAudioScanner,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val playHistoryDao: PlayHistoryDao,
    private val preferencesRepository: UserPreferencesRepository,
) : LibraryRepository {

    private val rawSongs = MutableStateFlow<List<Song>>(emptyList())
    private val discoveredFolders = MutableStateFlow<List<Folder>>(emptyList())
    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    override val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    override fun observeSongs(): Flow<List<Song>> =
        combine(rawSongs, favoriteDao.observeFavoriteIds()) { songs, favIds ->
            val favSet = favIds.toHashSet()
            songs.map { song -> song.copy(isFavorite = song.id in favSet) }
        }

    override fun observeAlbums(): Flow<List<Album>> =
        observeSongs().map { songs ->
            songs.groupBy { it.albumId }
                .map { (albumId, tracks) ->
                    val first = tracks.first()
                    Album(
                        id = albumId,
                        title = first.album,
                        artist = first.artist,
                        artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
                        songCount = tracks.size,
                        year = tracks.maxOfOrNull { it.year } ?: 0,
                    )
                }
                .sortedBy { it.title.lowercase() }
        }

    override fun observeArtists(): Flow<List<Artist>> =
        observeSongs().map { songs ->
            songs.groupBy { it.artist }
                .map { (artistName, tracks) ->
                    Artist(
                        id = tracks.first().artistId,
                        name = artistName,
                        albumCount = tracks.map { it.albumId }.distinct().size,
                        songCount = tracks.size,
                        artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

    override fun observeFolders(): Flow<List<Folder>> =
        observeSongs().map { songs ->
            songs.groupBy { it.folderPath }
                .map { (path, tracks) ->
                    val first = tracks.first()
                    Folder(
                        path = path,
                        name = first.folderName,
                        songCount = tracks.size,
                        artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

    override fun observeAllDiscoveredFolders(): Flow<List<Folder>> = discoveredFolders.asStateFlow()

    override fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylists().map { rows ->
            rows.map { row ->
                Playlist(
                    id = row.id,
                    name = row.name,
                    description = row.description,
                    songCount = row.songCount,
                    coverArtUri = row.coverArtUri,
                    createdAt = row.createdAt,
                    updatedAt = row.updatedAt,
                )
            }
        }

    override fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> =
        combine(observeSongs(), playlistDao.observePlaylistSongIds(playlistId)) { songs, orderedIds ->
            val byId = songs.associateBy { it.id }
            orderedIds.mapNotNull { byId[it] }
        }

    override fun observePlaylistArtworkMap(): Flow<Map<Long, List<String>>> =
        combine(observeSongs(), playlistDao.observeAllPlaylistSongs()) { songs, crossRefs ->
            val artBySongId = songs.associate { it.id to it.albumArtUri }
            crossRefs.groupBy { it.playlistId }
                .mapValues { (_, refs) ->
                    refs.mapNotNull { ref -> artBySongId[ref.songId]?.takeIf { it.isNotBlank() } }
                        .distinct()
                        .take(4)
                }
        }

    override fun observeRecentlyPlayed(limit: Int): Flow<List<Song>> =
        combine(observeSongs(), playHistoryDao.observeRecentSongIds(limit)) { songs, recentIds ->
            val byId = songs.associateBy { it.id }
            recentIds.mapNotNull { byId[it] }
        }

    override fun observeAudioChanges(): Flow<Unit> = scanner.observeAudioChanges()

    override suspend fun scanLibrary() {
        _scanState.value = ScanState.Scanning
        runCatching {
            val prefs = preferencesRepository.preferences.first()
            scanner.scanSongs(
                excludedFolders = prefs.excludedFolders,
                minDurationMs = prefs.minTrackDurationSec.coerceAtLeast(0) * 1000L,
                filterCallRecordings = prefs.filterCallRecordings,
            )
        }.onSuccess { result ->
            rawSongs.value = result.songs
            discoveredFolders.value = result.allFolders
            _scanState.value = ScanState.Ready(
                songCount = result.songs.size,
                lastScannedAtMs = System.currentTimeMillis(),
            )
        }.onFailure { throwable ->
            _scanState.value = ScanState.Error(
                message = throwable.message ?: "Unable to scan device audio",
            )
        }
    }

    override suspend fun toggleFavorite(songId: Long): Boolean =
        favoriteDao.toggleFavorite(songId)

    override suspend fun createPlaylist(name: String, description: String): Long {
        val now = System.currentTimeMillis()
        return playlistDao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim(),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    override suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val existing = playlistDao.getPlaylistById(playlistId) ?: return
        playlistDao.updatePlaylist(
            existing.copy(
                name = newName.trim(),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        playlistDao.addSongToPlaylist(playlistId, songId)
    }

    override suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        playlistDao.addSongsToPlaylist(playlistId, songIds)
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    override suspend fun toggleExcludedFolder(folderPath: String) {
        preferencesRepository.toggleExcludedFolder(folderPath)
        scanLibrary()
    }

    override suspend fun setMinTrackDurationSec(seconds: Int) {
        preferencesRepository.setMinTrackDurationSec(seconds)
        scanLibrary()
    }

    override suspend fun setFilterCallRecordings(enabled: Boolean) {
        preferencesRepository.setFilterCallRecordings(enabled)
        scanLibrary()
    }
}
