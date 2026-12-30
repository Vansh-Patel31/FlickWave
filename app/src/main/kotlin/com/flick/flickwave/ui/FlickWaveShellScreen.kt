package com.flick.flickwave.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flick.flickwave.core.designsystem.components.rememberFlickHazeState
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.LibrarySortOrder
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.SleepTimerOption
import com.flick.flickwave.core.model.Song
import com.flick.flickwave.feature.library.DetailTarget
import com.flick.flickwave.feature.library.GlassBottomNavBar
import com.flick.flickwave.feature.library.HomeTab
import com.flick.flickwave.feature.library.LibrarySection
import com.flick.flickwave.feature.library.LibraryTab
import com.flick.flickwave.feature.library.LibraryUiState
import com.flick.flickwave.feature.library.RootTab
import com.flick.flickwave.feature.library.SearchTab
import com.flick.flickwave.feature.library.SettingsTab
import com.flick.flickwave.feature.player.EqualizerBottomSheet
import com.flick.flickwave.feature.player.FloatingGlassMiniPlayer
import com.flick.flickwave.feature.player.NowPlayingScreen
import com.flick.flickwave.feature.player.QueueBottomSheet
import com.flick.flickwave.feature.player.SleepTimerBottomSheet
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.Flow

@Composable
fun FlickWaveShellScreen(
    uiState: LibraryUiState,
    playbackState: PlaybackState,
    audioFxState: AudioFxState,
    observePlaylistSongs: (Long) -> Flow<List<Song>>,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (LibrarySortOrder) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlaySongList: (List<Song>, Int) -> Unit,
    onShuffleList: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (String) -> Unit,
    onSetEqBandLevel: (Int, Short) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onRemoveSongFromPlaylist: (Long, Long) -> Unit,
    onToggleFolderExcluded: (String) -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onToggleSmartFilter: (Boolean) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
) {
    val hazeState = rememberFlickHazeState()
    val blurRadius = (uiState.blurIntensity * 28f).dp

    var selectedTab by remember { mutableStateOf(RootTab.HOME) }
    var librarySection by remember { mutableStateOf(LibrarySection.SONGS) }
    var activeDetail by remember { mutableStateOf<DetailTarget?>(null) }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    // Resolve songs for active detail view (Album, Artist, Folder, Playlist, Favorites)
    val detailSongs: List<Song> = when (val detail = activeDetail) {
        is DetailTarget.AlbumDetail -> uiState.songs.filter { it.albumId == detail.album.id }
        is DetailTarget.ArtistDetail -> uiState.songs.filter { it.artist == detail.artist.name }
        is DetailTarget.FolderDetail -> uiState.songs.filter { it.folderPath == detail.folder.path }
        is DetailTarget.PlaylistDetail -> {
            val playlistFlow = remember(detail.playlist.id) { observePlaylistSongs(detail.playlist.id) }
            val list by playlistFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            list
        }
        DetailTarget.FavoritesDetail -> uiState.songs.filter { it.isFavorite }
        null -> emptyList()
    }

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerClearance = if (playbackState.currentSong != null) 78.dp else 0.dp
    val bottomChromePadding = PaddingValues(bottom = navBarInset + 86.dp + miniPlayerClearance)

    // Back gesture hierarchy: Now Playing -> Detail -> Home tab
    BackHandler(enabled = showNowPlaying || activeDetail != null || selectedTab != RootTab.HOME) {
        when {
            showNowPlaying -> showNowPlaying = false
            activeDetail != null -> activeDetail = null
            selectedTab != RootTab.HOME -> selectedTab = RootTab.HOME
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian),
    ) {
        // Blurred source layer behind floating glass chrome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .statusBarsPadding(),
        ) {
            when (selectedTab) {
                RootTab.HOME -> HomeTab(
                    state = uiState,
                    activeSongId = playbackState.currentSong?.id,
                    bottomPadding = bottomChromePadding,
                    onRefresh = onRefresh,
                    onShuffleAll = { onShuffleList(uiState.songs) },
                    onAlbumClick = { album ->
                        selectedTab = RootTab.LIBRARY
                        librarySection = LibrarySection.ALBUMS
                        activeDetail = DetailTarget.AlbumDetail(album)
                    },
                    onOpenFavorites = {
                        selectedTab = RootTab.LIBRARY
                        librarySection = LibrarySection.PLAYLISTS
                        activeDetail = DetailTarget.FavoritesDetail
                    },
                    onSongClick = onPlaySongList,
                    onToggleFavorite = onToggleFavorite,
                    onPlayNext = onPlayNext,
                    onAddToPlaylist = onAddSongToPlaylist,
                )

                RootTab.LIBRARY -> LibraryTab(
                    state = uiState,
                    selectedSection = librarySection,
                    activeDetail = activeDetail,
                    detailSongs = detailSongs,
                    activeSongId = playbackState.currentSong?.id,
                    bottomPadding = bottomChromePadding,
                    onSelectSection = { librarySection = it },
                    onSelectSortOrder = onSelectSortOrder,
                    onOpenDetail = { activeDetail = it },
                    onCloseDetail = { activeDetail = null },
                    onSongClick = onPlaySongList,
                    onShuffleList = onShuffleList,
                    onToggleFavorite = onToggleFavorite,
                    onPlayNext = onPlayNext,
                    onToggleFolderExcluded = onToggleFolderExcluded,
                    onCreatePlaylist = onCreatePlaylist,
                    onRenamePlaylist = onRenamePlaylist,
                    onDeletePlaylist = onDeletePlaylist,
                    onAddSongToPlaylist = onAddSongToPlaylist,
                    onRemoveSongFromPlaylist = onRemoveSongFromPlaylist,
                )

                RootTab.SEARCH -> SearchTab(
                    state = uiState,
                    activeSongId = playbackState.currentSong?.id,
                    bottomPadding = bottomChromePadding,
                    onSearchQueryChange = onSearchQueryChange,
                    onSongClick = onPlaySongList,
                    onAlbumClick = { album ->
                        selectedTab = RootTab.LIBRARY
                        librarySection = LibrarySection.ALBUMS
                        activeDetail = DetailTarget.AlbumDetail(album)
                    },
                    onArtistClick = { artist ->
                        selectedTab = RootTab.LIBRARY
                        librarySection = LibrarySection.ARTISTS
                        activeDetail = DetailTarget.ArtistDetail(artist)
                    },
                    onToggleFavorite = onToggleFavorite,
                    onPlayNext = onPlayNext,
                    onAddToPlaylist = onAddSongToPlaylist,
                )

                RootTab.SETTINGS -> SettingsTab(
                    state = uiState,
                    bottomPadding = bottomChromePadding,
                    onToggleSmartFilter = onToggleSmartFilter,
                    onSelectMinDuration = onSelectMinDuration,
                    onUnhideFolder = onToggleFolderExcluded,
                    onBlurIntensityChange = onBlurIntensityChange,
                    onToggleGapless = onToggleGapless,
                )
            }
        }

        // Floating Glass Mini-Player + Floating Glass 4-Tab Bottom Navigation Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = navBarInset + 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = playbackState.currentSong != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                FloatingGlassMiniPlayer(
                    playbackState = playbackState,
                    hazeState = hazeState,
                    blurRadius = blurRadius,
                    onExpand = { showNowPlaying = true },
                    onPlayPause = onPlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                )
            }
            if (playbackState.currentSong != null) {
                Spacer(modifier = Modifier.height(10.dp))
            }
            GlassBottomNavBar(
                selectedTab = selectedTab,
                hazeState = hazeState,
                blurRadius = blurRadius,
                onSelectTab = { tab ->
                    selectedTab = tab
                    if (tab != RootTab.LIBRARY) {
                        activeDetail = null
                    }
                },
            )
        }

        // Full-Screen Dynamic Now Playing Overlay
        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentSong != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            NowPlayingScreen(
                playbackState = playbackState,
                eqEnabled = audioFxState.enabled,
                onDismiss = { showNowPlaying = false },
                onPlayPause = onPlayPause,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onSeekTo = onSeekTo,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onToggleFavorite = onToggleFavorite,
                onOpenQueue = { showQueueSheet = true },
                onOpenEq = { showEqSheet = true },
                onOpenSleepTimer = { showSleepTimerSheet = true },
            )
        }
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            playbackState = playbackState,
            onJumpToIndex = onJumpToQueueIndex,
            onRemoveIndex = onRemoveQueueIndex,
            onDismiss = { showQueueSheet = false },
        )
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            state = audioFxState,
            onSetEnabled = onSetEqEnabled,
            onSelectPreset = onSelectEqPreset,
            onSetBandLevel = onSetEqBandLevel,
            onSetBassBoost = onSetBassBoost,
            onDismiss = { showEqSheet = false },
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            remainingMs = playbackState.sleepTimerRemainingMs,
            stopAtEndOfTrack = playbackState.stopAtEndOfTrack,
            onSelect = { option ->
                onSelectSleepTimer(option)
                showSleepTimerSheet = false
            },
            onDismiss = { showSleepTimerSheet = false },
        )
    }
}
