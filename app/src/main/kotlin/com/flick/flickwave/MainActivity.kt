package com.flick.flickwave

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flick.flickwave.core.designsystem.components.FlickWaveLaunchOverlay
import com.flick.flickwave.core.designsystem.theme.FlickWaveTheme
import com.flick.flickwave.ui.FlickWaveShellScreen
import com.flick.flickwave.ui.PermissionOnboardingScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            FlickWaveTheme(themeMode = themeMode) {
                var hasPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, audioPermission) ==
                            PackageManager.PERMISSION_GRANTED,
                    )
                }
                var requestedOnce by remember { mutableStateOf(false) }
                var requestedNotifOnce by remember { mutableStateOf(false) }
                var showLaunchOverlay by rememberSaveable { mutableStateOf(true) }

                val notifLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { /* Optional for lock-screen media controls notification */ }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    requestedOnce = true
                    hasPermission = granted
                }

                // Re-check permission when returning from App Settings
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val granted = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                audioPermission,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted != hasPermission) {
                                hasPermission = granted
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(hasPermission) {
                    if (hasPermission) {
                        viewModel.onPermissionGranted()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !requestedNotifOnce) {
                            delay(500L)
                            val notifGranted = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!notifGranted) {
                                requestedNotifOnce = true
                                runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasPermission) {
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                        val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
                        val audioFxState by viewModel.audioFxState.collectAsStateWithLifecycle()
                        val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
                        val cachedLyricsCount by viewModel.cachedLyricsCount.collectAsStateWithLifecycle()
                        val wrappedStats by viewModel.wrappedStats.collectAsStateWithLifecycle()
                        val selectedStatsRange by viewModel.selectedStatsRange.collectAsStateWithLifecycle()

                        FlickWaveShellScreen(
                            uiState = uiState,
                            playbackState = playbackState,
                            audioFxState = audioFxState,
                            lyricsState = lyricsState,
                            cachedLyricsCount = cachedLyricsCount,
                            wrappedStats = wrappedStats,
                            selectedStatsRange = selectedStatsRange,
                            observePlaylistSongs = viewModel::observePlaylistSongs,
                            onRefresh = viewModel::refreshLibrary,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onSelectSortOrder = viewModel::onSelectSortOrder,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onPlaySongList = viewModel::playSongFromList,
                            onPlaySongById = viewModel::playSongById,
                            onShuffleList = viewModel::shufflePlay,
                            onPlayNext = viewModel::playNext,
                            onPlayPause = viewModel::playPause,
                            onSkipNext = viewModel::skipNext,
                            onSkipPrevious = viewModel::skipPrevious,
                            onSeekTo = viewModel::seekTo,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                            onRemoveQueueIndex = viewModel::removeQueueIndex,
                            onSelectSleepTimer = viewModel::setSleepTimer,
                            onSetEqEnabled = viewModel::setEqEnabled,
                            onSelectEqPreset = viewModel::selectEqPreset,
                            onSetEqBandLevel = viewModel::setEqBandLevel,
                            onSetBassBoost = viewModel::setBassBoost,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onAddSongToPlaylist = viewModel::addSongToPlaylist,
                            onAddSongsToPlaylist = viewModel::addSongsToPlaylist,
                            onCreatePlaylistAndAddSong = viewModel::createPlaylistAndAddSong,
                            onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                            onToggleFolderExcluded = viewModel::toggleFolderExcluded,
                            onSelectMinDuration = viewModel::setMinTrackDurationSec,
                            onToggleSmartFilter = viewModel::setFilterCallRecordings,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onBlurIntensityChange = viewModel::setBlurIntensity,
                            onToggleGapless = viewModel::setGaplessPlayback,
                            onToggleStopOnSwipeAway = viewModel::setStopOnSwipeAway,
                            onLoadLyrics = viewModel::loadLyricsFor,
                            onClearCachedLyrics = viewModel::clearCachedLyrics,
                            onSelectStatsRange = viewModel::selectStatsRange,
                        )
                    } else {
                        val showRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            audioPermission,
                        )
                        val isPermanentlyDenied = requestedOnce && !showRationale

                        PermissionOnboardingScreen(
                            showRationale = showRationale,
                            isPermanentlyDenied = isPermanentlyDenied,
                            onRequestPermission = { permissionLauncher.launch(audioPermission) },
                            onOpenSettings = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null),
                                )
                                startActivity(intent)
                            },
                        )
                    }

                    if (showLaunchOverlay) {
                        FlickWaveLaunchOverlay(onFinished = { showLaunchOverlay = false })
                    }
                }
            }
        }
    }
}
