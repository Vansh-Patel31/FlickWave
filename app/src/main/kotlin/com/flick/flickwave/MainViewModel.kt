package com.flick.flickwave

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flick.flickwave.core.data.lyrics.LyricsRepository
import com.flick.flickwave.core.data.prefs.UserPreferences
import com.flick.flickwave.core.data.prefs.UserPreferencesRepository
import com.flick.flickwave.core.data.repository.LibraryRepository
import com.flick.flickwave.core.data.stats.StatsRepository
import com.flick.flickwave.core.media.AudioFxController
import com.flick.flickwave.core.media.MusicController
import com.flick.flickwave.core.model.Album
import com.flick.flickwave.core.model.AppThemeMode
import com.flick.flickwave.core.model.Artist
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.Folder
import com.flick.flickwave.core.model.LibrarySortOrder
import com.flick.flickwave.core.model.LyricsState
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.Playlist
import com.flick.flickwave.core.model.ScanState
import com.flick.flickwave.core.model.SleepTimerOption
import com.flick.flickwave.core.model.Song
import com.flick.flickwave.core.model.StatsTimeRange
import com.flick.flickwave.core.model.WrappedStats
import com.flick.flickwave.feature.library.LibraryUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val lyricsRepository: LyricsRepository,
    private val statsRepository: StatsRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val musicController: MusicController,
    private val audioFxController: AudioFxController,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(LibrarySortOrder.TITLE_ASC)
    private val _selectedStatsRange = MutableStateFlow(StatsTimeRange.ALL_TIME)
    val selectedStatsRange: StateFlow<StatsTimeRange> = _selectedStatsRange.asStateFlow()

    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()
    private var lastLoadedLyricsSongId: Long? = null

    private var initialScanTriggered = false
    private var observerStarted = false

    val playbackState: StateFlow<PlaybackState> = musicController.state
    val audioFxState: StateFlow<AudioFxState> = audioFxController.state

    val wrappedStats: StateFlow<WrappedStats> = _selectedStatsRange
        .flatMapLatest { range -> statsRepository.observeWrappedStats(range) }
        .catch { emit(WrappedStats()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WrappedStats(),
        )

    val cachedLyricsCount: StateFlow<Int> = lyricsRepository.observeCachedLyricsCount()
        .catch { emit(0) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    val themeMode: StateFlow<AppThemeMode> = preferencesRepository.preferences
        .map { it.themeMode }
        .catch { emit(AppThemeMode.DARK) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppThemeMode.DARK,
        )

    private val coreLibraryFlow = combine(
        combine(
            libraryRepository.scanState,
            libraryRepository.observeSongs(),
            libraryRepository.observeAllDiscoveredFolders(),
        ) { scan, songs, allFolders -> Triple(scan, songs, allFolders) },
        combine(
            libraryRepository.observePlaylists(),
            libraryRepository.observePlaylistArtworkMap(),
            libraryRepository.observeRecentlyPlayed(limit = 12),
        ) { playlists, artMap, recent -> Triple(playlists, artMap, recent) },
    ) { (scanState, songs, allFolders), (playlists, artMap, recent) ->
        CoreBundle(scanState, songs, allFolders, playlists, artMap, recent)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        coreLibraryFlow,
        preferencesRepository.preferences.catch { emit(UserPreferences()) },
        searchQuery,
        sortOrder,
    ) { core, prefs, query, order ->
        val sortedSongs = when (order) {
            LibrarySortOrder.TITLE_ASC -> core.songs.sortedBy { it.title.lowercase() }
            LibrarySortOrder.TITLE_DESC -> core.songs.sortedByDescending { it.title.lowercase() }
            LibrarySortOrder.ARTIST_ASC -> core.songs.sortedBy { it.artist.lowercase() }
            LibrarySortOrder.ALBUM_ASC -> core.songs.sortedBy { it.album.lowercase() }
            LibrarySortOrder.DATE_ADDED_DESC -> core.songs.sortedByDescending { it.dateAddedSec }
            LibrarySortOrder.DURATION_DESC -> core.songs.sortedByDescending { it.durationMs }
        }

        val albumsById = core.songs.groupBy { it.albumId }
        val albums = albumsById.map { (albumId, tracks) ->
            val first = tracks.first()
            Album(
                id = albumId,
                title = first.album,
                artist = first.artist,
                artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
                songCount = tracks.size,
                year = tracks.maxOfOrNull { it.year } ?: 0,
            )
        }.sortedBy { it.title.lowercase() }

        val recentlyAddedAlbums = albumsById.map { (albumId, tracks) ->
            val first = tracks.first()
            val latestAdded = tracks.maxOfOrNull { it.dateAddedSec } ?: 0L
            latestAdded to Album(
                id = albumId,
                title = first.album,
                artist = first.artist,
                artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
                songCount = tracks.size,
                year = tracks.maxOfOrNull { it.year } ?: 0,
            )
        }.sortedByDescending { it.first }
            .take(10)
            .map { it.second }

        val artists = core.songs.groupBy { it.artist }.map { (artistName, tracks) ->
            Artist(
                id = tracks.first().artistId,
                name = artistName,
                albumCount = tracks.map { it.albumId }.distinct().size,
                songCount = tracks.size,
                artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
            )
        }.sortedBy { it.name.lowercase() }

        val folders = core.songs.groupBy { it.folderPath }.map { (path, tracks) ->
            val first = tracks.first()
            Folder(
                path = path,
                name = first.folderName,
                songCount = tracks.size,
                artUri = tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
            )
        }.sortedBy { it.name.lowercase() }

        LibraryUiState(
            scanState = core.scanState,
            songs = sortedSongs,
            recentlyAddedAlbums = recentlyAddedAlbums,
            recentlyPlayedSongs = core.recentlyPlayed,
            albums = albums,
            artists = artists,
            folders = folders,
            allDiscoveredFolders = core.allDiscoveredFolders,
            playlists = core.playlists,
            playlistArtworkMap = core.playlistArtworkMap,
            sortOrder = order,
            searchQuery = query,
            minTrackDurationSec = prefs.minTrackDurationSec,
            filterCallRecordings = prefs.filterCallRecordings,
            excludedFolders = prefs.excludedFolders,
            themeMode = prefs.themeMode,
            blurIntensity = prefs.blurIntensity,
            gaplessPlayback = prefs.gaplessPlayback,
            stopOnSwipeAway = prefs.stopOnSwipeAway,
            totalDurationMs = core.songs.sumOf { it.durationMs },
            favoriteCount = core.songs.count { it.isFavorite },
        )
    }.catch { /* protect UI collector from unexpected upstream error */ }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LibraryUiState(),
        )

    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> =
        libraryRepository.observePlaylistSongs(playlistId)

    fun onPermissionGranted() {
        if (!initialScanTriggered) {
            initialScanTriggered = true
            refreshLibrary()
        }
        if (!observerStarted) {
            observerStarted = true
            viewModelScope.launch {
                libraryRepository.observeSongs()
                    .catch { /* keep UI alive on unexpected flow error */ }
                    .collect { songs ->
                        if (songs.isNotEmpty()) {
                            runCatching { musicController.restoreLastQueueIfEmpty(songs) }
                        }
                    }
            }
            viewModelScope.launch {
                libraryRepository.observeAudioChanges()
                    .debounce(600L)
                    .catch { /* ignore ContentObserver revocation/OEM error */ }
                    .collect {
                        libraryRepository.scanLibrary()
                    }
            }
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch { libraryRepository.scanLibrary() }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onSelectSortOrder(order: LibrarySortOrder) {
        sortOrder.value = order
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            val isNowFav = libraryRepository.toggleFavorite(songId)
            musicController.syncFavoriteState(songId, isNowFav)
        }
    }

    fun playSongFromList(songs: List<Song>, index: Int) {
        musicController.playQueue(songs, index)
    }

    fun shufflePlay(songs: List<Song>) {
        if (songs.isEmpty()) return
        musicController.playQueue(songs.shuffled(), 0)
    }

    fun playNext(song: Song) = musicController.addNext(song)
    fun playPause() = musicController.playPause()
    fun skipNext() = musicController.skipToNext()
    fun skipPrevious() = musicController.skipToPrevious()
    fun seekTo(positionMs: Long) = musicController.seekTo(positionMs)
    fun toggleShuffle() = musicController.toggleShuffle()
    fun cycleRepeatMode() = musicController.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = musicController.skipToIndex(index)
    fun removeQueueIndex(index: Int) = musicController.removeQueueItem(index)

    fun setSleepTimer(option: SleepTimerOption) {
        when (option) {
            SleepTimerOption.OFF -> musicController.cancelSleepTimer()
            SleepTimerOption.END_OF_TRACK -> musicController.setSleepTimerEndOfTrack()
            else -> option.durationMs?.let { ms ->
                musicController.setSleepTimerMinutes((ms / 60_000L).toInt())
            }
        }
    }

    fun setEqEnabled(enabled: Boolean) = audioFxController.setEnabled(enabled)
    fun selectEqPreset(presetName: String) = audioFxController.selectPreset(presetName)
    fun setEqBandLevel(bandIndex: Int, levelMb: Short) = audioFxController.setBandLevel(bandIndex, levelMb)
    fun setBassBoost(strength: Int) = audioFxController.setBassBoostStrength(strength)

    fun createPlaylist(name: String) {
        viewModelScope.launch { libraryRepository.createPlaylist(name) }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch { libraryRepository.renamePlaylist(playlistId, newName) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { libraryRepository.deletePlaylist(playlistId) }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { libraryRepository.addSongToPlaylist(playlistId, songId) }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch { libraryRepository.addSongsToPlaylist(playlistId, songIds) }
    }

    fun createPlaylistAndAddSong(name: String, songId: Long) {
        viewModelScope.launch {
            val newId = libraryRepository.createPlaylist(name)
            libraryRepository.addSongToPlaylist(newId, songId)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { libraryRepository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun toggleFolderExcluded(folderPath: String) {
        viewModelScope.launch { libraryRepository.toggleExcludedFolder(folderPath) }
    }

    fun setMinTrackDurationSec(seconds: Int) {
        viewModelScope.launch { libraryRepository.setMinTrackDurationSec(seconds) }
    }

    fun setFilterCallRecordings(enabled: Boolean) {
        viewModelScope.launch { libraryRepository.setFilterCallRecordings(enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setBlurIntensity(intensity: Float) {
        viewModelScope.launch { preferencesRepository.setBlurIntensity(intensity) }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGaplessPlayback(enabled) }
    }

    fun setStopOnSwipeAway(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setStopOnSwipeAway(enabled) }
    }

    fun selectStatsRange(range: StatsTimeRange) {
        _selectedStatsRange.value = range
    }

    fun clearCachedLyrics() {
        viewModelScope.launch { lyricsRepository.clearCachedLyrics() }
    }

    fun loadLyricsFor(song: Song, forceRefresh: Boolean = false) {
        if (!forceRefresh && lastLoadedLyricsSongId == song.id && _lyricsState.value is LyricsState.Found) {
            return
        }
        lastLoadedLyricsSongId = song.id
        _lyricsState.value = LyricsState.Loading
        viewModelScope.launch {
            _lyricsState.value = lyricsRepository.getLyrics(song, forceRefresh = forceRefresh)
        }
    }

    fun playSongById(songId: Long) {
        val songs = uiState.value.songs
        val index = songs.indexOfFirst { it.id == songId }
        if (index >= 0) {
            musicController.playQueue(songs, index)
        }
    }

    private data class CoreBundle(
        val scanState: ScanState,
        val songs: List<Song>,
        val allDiscoveredFolders: List<Folder>,
        val playlists: List<Playlist>,
        val playlistArtworkMap: Map<Long, List<String>>,
        val recentlyPlayed: List<Song>,
    )
}
