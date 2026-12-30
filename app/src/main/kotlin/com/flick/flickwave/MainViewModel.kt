package com.flick.flickwave

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flick.flickwave.core.data.repository.LibraryRepository
import com.flick.flickwave.core.media.AudioFxController
import com.flick.flickwave.core.media.MusicController
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.ScanState
import com.flick.flickwave.core.model.SleepTimerOption
import com.flick.flickwave.core.model.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FoundationUiState(
    val scanState: ScanState = ScanState.Idle,
    val songs: List<Song> = emptyList(),
    val totalSongCount: Int = 0,
    val albumCount: Int = 0,
    val artistCount: Int = 0,
    val folderCount: Int = 0,
    val favoriteCount: Int = 0,
    val searchQuery: String = "",
)

@OptIn(FlowPreview::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val musicController: MusicController,
    private val audioFxController: AudioFxController,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private var initialScanTriggered = false
    private var observerStarted = false

    val playbackState: StateFlow<PlaybackState> = musicController.state
    val audioFxState: StateFlow<AudioFxState> = audioFxController.state

    val uiState: StateFlow<FoundationUiState> = combine(
        libraryRepository.scanState,
        libraryRepository.observeSongs(),
        searchQuery,
    ) { scanState, allSongs, query ->
        val filtered = if (query.isBlank()) {
            allSongs
        } else {
            val q = query.trim().lowercase()
            allSongs.filter { song ->
                song.title.lowercase().contains(q) ||
                    song.artist.lowercase().contains(q) ||
                    song.album.lowercase().contains(q) ||
                    song.formatLabel.lowercase().contains(q)
            }
        }

        FoundationUiState(
            scanState = scanState,
            songs = filtered,
            totalSongCount = allSongs.size,
            albumCount = allSongs.map { it.albumId }.distinct().size,
            artistCount = allSongs.map { it.artist }.distinct().size,
            folderCount = allSongs.map { it.folderPath }.distinct().size,
            favoriteCount = allSongs.count { it.isFavorite },
            searchQuery = query,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoundationUiState(),
    )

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
        viewModelScope.launch {
            libraryRepository.scanLibrary()
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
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

    fun playPause() = musicController.playPause()
    fun skipNext() = musicController.skipToNext()
    fun skipPrevious() = musicController.skipToPrevious()
    fun seekTo(positionMs: Long) = musicController.seekTo(positionMs)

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
}
