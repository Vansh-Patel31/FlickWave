package com.flick.flickwave.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flick.flickwave.core.designsystem.backdrop.backdrops.layerBackdrop
import com.flick.flickwave.core.designsystem.backdrop.backdrops.rememberLayerBackdrop
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.components.rememberFlickHazeState
import kotlinx.coroutines.delay
import com.flick.flickwave.core.designsystem.glass.LocalAppBackdrop
import com.flick.flickwave.core.designsystem.glass.LocalGlassPerformance
import com.flick.flickwave.core.designsystem.glass.LocalLiquidGlassEnabled
import com.flick.flickwave.core.designsystem.glass.LocalReduceAnimation
import com.flick.flickwave.core.designsystem.glass.LocalReduceDynamicBlur
import com.flick.flickwave.core.designsystem.glass.isGlassSupported
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.model.AppThemeMode
import com.flick.flickwave.core.model.AudioFxState
import com.flick.flickwave.core.model.LibrarySortOrder
import com.flick.flickwave.core.model.LyricsState
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.SleepTimerOption
import com.flick.flickwave.core.model.Song
import com.flick.flickwave.core.model.StatsTimeRange
import com.flick.flickwave.core.model.WrappedStats
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.flick.flickwave.feature.library.AddToPlaylistSheet
import com.flick.flickwave.feature.library.DetailTarget
import com.flick.flickwave.feature.library.GlassBottomNavBar
import com.flick.flickwave.feature.library.HomeTab
import com.flick.flickwave.feature.library.LibrarySection
import com.flick.flickwave.feature.library.LibraryTab
import com.flick.flickwave.feature.library.LibraryUiState
import com.flick.flickwave.feature.library.RootTab
import com.flick.flickwave.feature.library.SearchTab
import com.flick.flickwave.feature.library.SettingsTab
import com.flick.flickwave.feature.library.TrackActionsSheet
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
    onAddSongsToPlaylist: (Long, List<Long>) -> Unit,
    onCreatePlaylistAndAddSong: (String, Long) -> Unit,
    onRemoveSongFromPlaylist: (Long, Long) -> Unit,
    onToggleFolderExcluded: (String) -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onToggleSmartFilter: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleStopOnSwipeAway: (Boolean) -> Unit,
    onLoadLyrics: (Song, Boolean) -> Unit,
    onClearCachedLyrics: () -> Unit,
    onSelectStatsRange: (StatsTimeRange) -> Unit,
) {
    val hazeState = rememberFlickHazeState()
    val blurRadius = (uiState.blurIntensity * 28f).dp
    val reduceDynamicBlur = uiState.blurIntensity <= 0.05f
    val glassActive = isGlassSupported() && !reduceDynamicBlur

    // Opaque theme background laid down inside the recorded LayerBackdrop
    // (mirrors BitChord's MainActivity paintBackdrop for both Light & Dark optical refraction).
    val windowBackground = MaterialTheme.colorScheme.background
    val paintBackdrop: ContentDrawScope.() -> Unit = remember(windowBackground) {
        {
            drawRect(windowBackground)
            drawContent()
        }
    }
    val appBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)

    var selectedTab by remember { mutableStateOf(RootTab.HOME) }
    var librarySection by remember { mutableStateOf(LibrarySection.PLAYLISTS) }
    var activeDetail by remember { mutableStateOf<DetailTarget?>(null) }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showLyricsOverlay by remember { mutableStateOf(false) }
    var showWrappedScreen by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var actionTargetSong by remember { mutableStateOf<Pair<Song, (() -> Unit)?>?>(null) }
    var addToPlaylistSong by remember { mutableStateOf<Song?>(null) }
    val coroutineScope = rememberCoroutineScope()

    // Compact glass toast confirmation for swipe-to-queue / Play Next / Playlist actions
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(toastSeq) {
        if (toastSeq == 0) return@LaunchedEffect
        delay(1750L)
        toastMessage = null
    }
    val showToast: (String) -> Unit = { msg ->
        toastMessage = msg
        toastSeq++
    }
    val playNextWithToast: (Song) -> Unit = { song ->
        onPlayNext(song)
        showToast("Queued next · ${song.title}")
    }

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
    val miniPlayerClearance = if (playbackState.currentSong != null) 64.dp else 0.dp
    val bottomChromePadding = PaddingValues(bottom = navBarInset + 104.dp + miniPlayerClearance)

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

    CompositionLocalProvider(
        LocalLiquidGlassEnabled provides true,
        LocalAppBackdrop provides appBackdrop,
        LocalReduceDynamicBlur provides reduceDynamicBlur,
        LocalGlassPerformance provides false,
        LocalReduceAnimation provides false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(windowBackground),
        ) {
            // Recorded optical backdrop source layer behind floating Liquid Glass chrome
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(windowBackground)
                    .then(
                        if (glassActive) Modifier.layerBackdrop(appBackdrop) else Modifier,
                    )
                    .hazeSource(state = hazeState)
                    .statusBarsPadding(),
            ) {
                val tabSlidePx = with(LocalDensity.current) { 12.dp.roundToPx() }
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { tabSlidePx }) togetherWith
                            fadeOut(tween(150))
                    },
                    label = "rootTabTransition",
                ) { tab ->
                    when (tab) {
                        RootTab.HOME -> HomeTab(
                            state = uiState,
                            activeSongId = playbackState.currentSong?.id,
                            isPlaying = playbackState.isPlaying,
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
                                selectedTab = RootTab.PLAYLISTS
                                librarySection = LibrarySection.PLAYLISTS
                                activeDetail = DetailTarget.FavoritesDetail
                            },
                            onSongClick = onPlaySongList,
                            onToggleFavorite = onToggleFavorite,
                            onPlayNext = playNextWithToast,
                            onOpenTrackActions = { song -> actionTargetSong = song to null },
                        )

                        RootTab.LIBRARY, RootTab.PLAYLISTS -> LibraryTab(
                            state = uiState,
                            selectedSection = if (tab == RootTab.PLAYLISTS) LibrarySection.PLAYLISTS else librarySection,
                            activeDetail = activeDetail,
                            detailSongs = detailSongs,
                            activeSongId = playbackState.currentSong?.id,
                            isPlaying = playbackState.isPlaying,
                            bottomPadding = bottomChromePadding,
                            onSelectSection = { librarySection = it },
                            onSelectSortOrder = onSelectSortOrder,
                            onOpenDetail = { activeDetail = it },
                            onCloseDetail = { activeDetail = null },
                            onSongClick = onPlaySongList,
                            onShuffleList = onShuffleList,
                            onPlayPlaylist = { playlist, shuffle ->
                                coroutineScope.launch {
                                    val songs = observePlaylistSongs(playlist.id).first()
                                    if (songs.isNotEmpty()) {
                                        if (shuffle) onShuffleList(songs) else onPlaySongList(songs, 0)
                                    }
                                }
                            },
                            onToggleFavorite = onToggleFavorite,
                            onPlayNext = playNextWithToast,
                            onOpenTrackActions = { song, remover -> actionTargetSong = song to remover },
                            onToggleFolderExcluded = onToggleFolderExcluded,
                            onCreatePlaylist = { name ->
                                onCreatePlaylist(name)
                                showToast("Created '$name'")
                            },
                            onRenamePlaylist = { id, newName ->
                                onRenamePlaylist(id, newName)
                                showToast("Renamed to '$newName'")
                            },
                            onDeletePlaylist = { id ->
                                onDeletePlaylist(id)
                                showToast("Playlist deleted")
                            },
                            onAddSongsToPlaylist = { playlistId, songIds ->
                                onAddSongsToPlaylist(playlistId, songIds)
                                showToast("Added ${songIds.size} track${if (songIds.size == 1) "" else "s"}")
                            },
                            onRemoveSongFromPlaylist = { playlistId, songId ->
                                onRemoveSongFromPlaylist(playlistId, songId)
                                showToast("Removed from playlist")
                            },
                            playlistsOnlyMode = tab == RootTab.PLAYLISTS,
                        )

                        RootTab.SEARCH -> SearchTab(
                            state = uiState,
                            activeSongId = playbackState.currentSong?.id,
                            isPlaying = playbackState.isPlaying,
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
                            onPlayNext = playNextWithToast,
                            onOpenTrackActions = { song -> actionTargetSong = song to null },
                        )

                        RootTab.SETTINGS -> SettingsTab(
                            state = uiState,
                            cachedLyricsCount = cachedLyricsCount,
                            bottomPadding = bottomChromePadding,
                            onToggleSmartFilter = onToggleSmartFilter,
                            onSelectMinDuration = onSelectMinDuration,
                            onUnhideFolder = onToggleFolderExcluded,
                            onSelectThemeMode = onSelectThemeMode,
                            onBlurIntensityChange = onBlurIntensityChange,
                            onToggleGapless = onToggleGapless,
                            onToggleStopOnSwipeAway = onToggleStopOnSwipeAway,
                            onClearCachedLyrics = onClearCachedLyrics,
                        )
                    }
                }
            }

            // Floating optical Liquid Glass Mini-Player + verbatim BitChord FloatingTabBar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = toastMessage != null,
                    enter = fadeIn(tween(160)) + slideInVertically(
                        spring(dampingRatio = 0.85f, stiffness = 380f),
                    ) { it / 2 },
                    exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 },
                ) {
                    GlassPill(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                        hazeState = hazeState,
                        baseColor = MaterialTheme.colorScheme.surface,
                        tintAlpha = 0.86f,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QueuePlayNext,
                                contentDescription = null,
                                tint = FlickColors.CrimsonBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = toastMessage.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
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
                    Spacer(modifier = Modifier.height(8.dp))
                }
                GlassBottomNavBar(
                    selectedTab = selectedTab,
                    hazeState = hazeState,
                    blurRadius = blurRadius,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        if (tab != RootTab.LIBRARY && tab != RootTab.PLAYLISTS) {
                            activeDetail = null
                        } else if (tab == RootTab.PLAYLISTS) {
                            activeDetail = null
                        }
                    },
                )
            }

            // Full-Screen Dynamic Now Playing Overlay (spring-driven open/close)
            val sheetSpring = spring<IntOffset>(dampingRatio = 0.85f, stiffness = 380f)
            AnimatedVisibility(
                visible = showNowPlaying && playbackState.currentSong != null,
                enter = slideInVertically(animationSpec = sheetSpring) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(animationSpec = sheetSpring) { it } + fadeOut(tween(180)),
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
                    onOpenTrackActions = {
                        playbackState.currentSong?.let { current ->
                            actionTargetSong = current to null
                        }
                    },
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

    actionTargetSong?.let { (song, removeCallback) ->
        TrackActionsSheet(
            song = uiState.songs.firstOrNull { it.id == song.id } ?: song,
            onAddToPlaylistClick = { addToPlaylistSong = song },
            onPlayNext = { playNextWithToast(song) },
            onToggleFavorite = { onToggleFavorite(song.id) },
            onRemoveFromPlaylist = removeCallback,
            onDismiss = { actionTargetSong = null },
        )
    }

    addToPlaylistSong?.let { song ->
        AddToPlaylistSheet(
            song = song,
            playlists = uiState.playlists,
            playlistArtworkMap = uiState.playlistArtworkMap,
            onSelectPlaylist = { playlist ->
                onAddSongToPlaylist(playlist.id, song.id)
                showToast("Added to ${playlist.name}")
            },
            onCreatePlaylistAndAdd = { name ->
                onCreatePlaylistAndAddSong(name, song.id)
                showToast("Created '$name' & added track")
            },
            onDismiss = { addToPlaylistSong = null },
        )
    }
}
