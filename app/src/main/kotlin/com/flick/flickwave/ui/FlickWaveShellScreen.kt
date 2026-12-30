package com.flick.flickwave.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flick.flickwave.core.designsystem.backdrop.backdrops.layerBackdrop
import com.flick.flickwave.core.designsystem.backdrop.backdrops.rememberLayerBackdrop
import com.flick.flickwave.core.designsystem.components.LocalAppBackdrop
import com.flick.flickwave.core.designsystem.components.rememberFlickHazeState
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.LibrarySortOrder
import com.flick.flickwave.core.model.LyricsState
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.SleepTimerOption
import com.flick.flickwave.core.model.Song
import com.flick.flickwave.core.model.StatsTimeRange
import com.flick.flickwave.core.model.WrappedStats
import com.flick.flickwave.feature.library.DetailTarget
import com.flick.flickwave.feature.library.GlassBottomNavBar
import com.flick.flickwave.feature.library.HomeTab
import com.flick.flickwave.feature.library.LibrarySection
import com.flick.flickwave.feature.library.LibraryTab
import com.flick.flickwave.feature.library.LibraryUiState
import com.flick.flickwave.feature.library.RootTab
import com.flick.flickwave.feature.library.SearchTab
import com.flick.flickwave.feature.library.SettingsTab
import com.flick.flickwave.feature.lyrics.LyricsOverlayScreen
import com.flick.flickwave.feature.player.EqualizerBottomSheet
import com.flick.flickwave.feature.player.FloatingGlassMiniPlayer
import com.flick.flickwave.feature.player.NowPlayingScreen
import com.flick.flickwave.feature.player.QueueBottomSheet
import com.flick.flickwave.feature.player.SleepTimerBottomSheet
import com.flick.flickwave.feature.stats.WrappedStatsScreen
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.Flow

@Composable
fun FlickWaveShellScreen(
    uiState: LibraryUiState,
    playbackState: PlaybackState,
    audioFxState: AudioFxState,
    lyricsState: LyricsState,
    cachedLyricsCount: Int,
    wrappedStats: WrappedStats,
    selectedStatsRange: StatsTimeRange,
    observePlaylistSongs: (Long) -> Flow<List<Song>>,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (LibrarySortOrder) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlaySongList: (List<Song>, Int) -> Unit,
    onPlaySongById: (Long) -> Unit,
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
    onToggleStopOnSwipeAway: (Boolean) -> Unit,
    onLoadLyrics: (Song, Boolean) -> Unit,
    onClearCachedLyrics: () -> Unit,
    onSelectStatsRange: (StatsTimeRange) -> Unit,
) {
    val hazeState = rememberFlickHazeState()
    val blurRadius = (uiState.blurIntensity * 28f).dp

    var selectedTab by remember { mutableStateOf(RootTab.HOME) }
    var librarySection by remember { mutableStateOf(LibrarySection.SONGS) }
    var activeDetail by remember { mutableStateOf<DetailTarget?>(null) }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showLyricsOverlay by remember { mutableStateOf(false) }
    var showWrappedScreen by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    // Auto-fetch cached/local/LRCLIB lyrics when lyrics overlay is open or song changes
    LaunchedEffect(showLyricsOverlay, playbackState.currentSong?.id) {
        val current = playbackState.currentSong
        if (showLyricsOverlay && current != null) {
            onLoadLyrics(current, false)
        }
    }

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
    val miniPlayerClearance = if (playbackState.currentSong != null) 66.dp else 0.dp
    val bottomChromePadding = PaddingValues(bottom = navBarInset + 96.dp + miniPlayerClearance)

    // Back gesture hierarchy: Lyrics -> Now Playing -> Wrapped -> Detail -> Home tab
    BackHandler(enabled = showLyricsOverlay || showNowPlaying || showWrappedScreen || activeDetail != null || selectedTab != RootTab.HOME) {
        when {
            showLyricsOverlay -> showLyricsOverlay = false
            showNowPlaying -> showNowPlaying = false
            showWrappedScreen -> showWrappedScreen = false
            activeDetail != null -> activeDetail = null
            selectedTab != RootTab.HOME -> selectedTab = RootTab.HOME
        }
    }

    val appBackdrop = rememberLayerBackdrop {
        drawRect(FlickColors.Obsidian)
        drawContent()
    }

    CompositionLocalProvider(LocalAppBackdrop provides appBackdrop) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlickColors.Obsidian),
    ) {
        // Blurred & refracted source layer behind floating glass chrome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(appBackdrop)
                .hazeSource(state = hazeState)
                .statusBarsPadding(),
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 28 }) togetherWith
                        fadeOut(tween(150))
                },
                label = "rootTabTransition",
            ) { tab ->
                when (tab) {
                    RootTab.HOME -> HomeTab(
                        state = uiState,
                        activeSongId = playbackState.currentSong?.id,
                        bottomPadding = bottomChromePadding,
                        onRefresh = onRefresh,
                        onOpenWrapped = { showWrappedScreen = true },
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
                        cachedLyricsCount = cachedLyricsCount,
                        bottomPadding = bottomChromePadding,
                        onToggleSmartFilter = onToggleSmartFilter,
                        onSelectMinDuration = onSelectMinDuration,
                        onUnhideFolder = onToggleFolderExcluded,
                        onBlurIntensityChange = onBlurIntensityChange,
                        onToggleGapless = onToggleGapless,
                        onToggleStopOnSwipeAway = onToggleStopOnSwipeAway,
                        onClearCachedLyrics = onClearCachedLyrics,
                    )
                }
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
                Spacer(modifier = Modifier.height(7.dp))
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
                onOpenLyrics = { showLyricsOverlay = true },
                onOpenQueue = { showQueueSheet = true },
                onOpenEq = { showEqSheet = true },
                onOpenSleepTimer = { showSleepTimerSheet = true },
            )
        }

        // Full-Screen Live Synced Karaoke Lyrics Overlay
        AnimatedVisibility(
            visible = showLyricsOverlay && playbackState.currentSong != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            playbackState.currentSong?.let { song ->
                LyricsOverlayScreen(
                    song = song,
                    positionMs = playbackState.positionMs,
                    lyricsState = lyricsState,
                    onSeekTo = onSeekTo,
                    onRetry = { onLoadLyrics(song, true) },
                    onClose = { showLyricsOverlay = false },
                )
            }
        }

        // Offline "FlickWave Wrapped" Stats Screen
        AnimatedVisibility(
            visible = showWrappedScreen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            WrappedStatsScreen(
                stats = wrappedStats,
                selectedRange = selectedStatsRange,
                onSelectRange = onSelectStatsRange,
                onPlaySongId = { songId ->
                    onPlaySongById(songId)
                    showWrappedScreen = false
                    showNowPlaying = true
                },
                onBack = { showWrappedScreen = false },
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
}
