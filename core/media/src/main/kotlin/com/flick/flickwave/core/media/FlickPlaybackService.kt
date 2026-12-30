package com.flick.flickwave.core.media

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.flick.flickwave.core.data.db.PlayHistoryDao
import com.flick.flickwave.core.data.db.PlayHistoryEntity
import com.flick.flickwave.core.data.prefs.UserPreferencesRepository
import com.flick.flickwave.core.model.Song
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Background Media3 playback engine for FlickWave.
 * - Full lock-screen, notification artwork, and Bluetooth/headset media controls
 * - AudioFocus + BecomingNoisy handling + gapless playlist playback
 * - Dynamic AudioFX DSP (Equalizer + BassBoost) attachment
 * - Sleep timer (15/30/45/60m & End of Track) with smooth 5-second fade-out
 * - Meaningful listen logging (> 30s) into Room PlayHistoryDao for FlickWave Wrapped
 */
@AndroidEntryPoint
class FlickPlaybackService : MediaSessionService() {

    @Inject lateinit var audioFxController: AudioFxController
    @Inject lateinit var playHistoryDao: PlayHistoryDao
    @Inject lateinit var queueSnapshotStore: QueueSnapshotStore
    @Inject lateinit var preferencesRepository: UserPreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    // Listen tracking (> 30 seconds logged to Room DB)
    private var activeTrackedSong: Song? = null
    private var segmentStartElapsedMs: Long? = null
    private var accumulatedListenMs: Long = 0L
    private var currentTrackLogged: Boolean = false

    // Sleep timer state
    private var sleepTimerJob: Job? = null
    private var sleepTimerRemainingMs: Long? = null
    private var stopAtEndOfTrack: Boolean = false
    private var fadeApplied: Boolean = false
    private var endOfTrackArmedItemIndex: Int = C.INDEX_UNSET

    // Queue persistence debounce
    private var saveSnapshotJob: Job? = null

    @Volatile
    private var stopOnSwipeAway: Boolean = true

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setPauseAtEndOfMediaItems(false)
            .build()

        exoPlayer.addListener(playerListener)
        player = exoPlayer

        // Defer AudioFX attachment until a valid positive audioSessionId is reported
        val initialSessionId = exoPlayer.audioSessionId
        if (initialSessionId != C.AUDIO_SESSION_ID_UNSET && initialSessionId > 0) {
            audioFxController.attachToSession(initialSessionId)
        }

        val sessionActivityIntent = runCatching {
            packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
                intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
        }.getOrNull()

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setId(SESSION_ID)
            .apply {
                if (sessionActivityIntent != null) {
                    setSessionActivity(sessionActivityIntent)
                }
            }
            .setCallback(sessionCallback)
            .build()

        // Observe playback preferences safely
        serviceScope.launch {
            preferencesRepository.preferences
                .catch { /* keep playback alive on prefs read error */ }
                .collect { prefs ->
                    stopOnSwipeAway = prefs.stopOnSwipeAway
                    player?.skipSilenceEnabled = false
                }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            WidgetBridge.ACTION_WIDGET_PLAY_PAUSE -> {
                player?.let { p -> if (p.isPlaying) p.pause() else p.play() }
            }
            WidgetBridge.ACTION_WIDGET_NEXT -> {
                player?.let { p -> if (p.hasNextMediaItem()) p.seekToNextMediaItem() }
            }
            WidgetBridge.ACTION_WIDGET_PREV -> {
                player?.let { p ->
                    if (p.currentPosition > 3_000L) p.seekTo(0L)
                    else if (p.hasPreviousMediaItem()) p.seekToPreviousMediaItem()
                    else p.seekTo(0L)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = player
        val shouldStop = stopOnSwipeAway ||
            currentPlayer == null ||
            !currentPlayer.playWhenReady ||
            currentPlayer.mediaItemCount == 0

        if (shouldStop) {
            flushPlayHistoryIfEligible()
            saveQueueSnapshotNow()
            cancelSleepTimer(restoreVolume = false)
            runCatching {
                currentPlayer?.pause()
                currentPlayer?.stop()
                currentPlayer?.clearMediaItems()
            }
            pushWidgetState()
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
        }
    }

    override fun onDestroy() {
        flushPlayHistoryIfEligible()
        saveQueueSnapshotNow()
        cancelSleepTimer(restoreVolume = false)
        audioFxController.releaseEffects()
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
        }
        mediaSession = null
        player = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            audioFxController.attachToSession(audioSessionId)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val currentPlayer = player ?: return

            // If End-of-Track sleep timer was armed on the previous track:
            if (stopAtEndOfTrack && endOfTrackArmedItemIndex != C.INDEX_UNSET) {
                val endedNaturally = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                if (endedNaturally) {
                    currentPlayer.pause()
                    cancelSleepTimer(restoreVolume = false)
                } else {
                    cancelSleepTimer(restoreVolume = true)
                }
            }

            // Finish tracking the previous song and start tracking the new one
            flushPlayHistoryIfEligible()
            activeTrackedSong = mediaItem?.let(MediaItemMapper::toSong)
            accumulatedListenMs = 0L
            currentTrackLogged = false
            segmentStartElapsedMs = if (currentPlayer.isPlaying) SystemClock.elapsedRealtime() else null

            pushWidgetState()
            scheduleQueueSnapshot()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val currentPlayer = player ?: return
            if (isPlaying) {
                // Restore full volume automatically whenever user resumes playback after a fade-out
                if (fadeApplied && sleepTimerRemainingMs == null && !stopAtEndOfTrack) {
                    currentPlayer.volume = 1.0f
                    fadeApplied = false
                }
                if (activeTrackedSong == null) {
                    activeTrackedSong = currentPlayer.currentMediaItem?.let(MediaItemMapper::toSong)
                }
                if (segmentStartElapsedMs == null) {
                    segmentStartElapsedMs = SystemClock.elapsedRealtime()
                }
            } else {
                accumulateCurrentSegment()
                // Save snapshot cleanly on pause so cold restart restores exact position
                scheduleQueueSnapshot()
            }
            pushWidgetState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                accumulateCurrentSegment()
                flushPlayHistoryIfEligible()
                if (stopAtEndOfTrack) {
                    cancelSleepTimer(restoreVolume = false)
                }
            }
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            scheduleQueueSnapshot()
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(PlaybackSessionCommands.SET_SLEEP_TIMER_MINUTES)
                .add(PlaybackSessionCommands.SET_SLEEP_TIMER_END_OF_TRACK)
                .add(PlaybackSessionCommands.CANCEL_SLEEP_TIMER)
                .add(PlaybackSessionCommands.GET_SLEEP_TIMER_STATE)
                .build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setCustomLayout(emptyList<CommandButton>())
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            return when (customCommand.customAction) {
                PlaybackSessionCommands.ACTION_SET_SLEEP_TIMER_MINUTES -> {
                    val minutes = args.getInt(PlaybackSessionCommands.ARG_MINUTES, 0)
                    if (minutes > 0) {
                        startTimedSleepTimer(minutes)
                    } else {
                        cancelSleepTimer(restoreVolume = true)
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, timerStateBundle()))
                }
                PlaybackSessionCommands.ACTION_SET_SLEEP_TIMER_END_OF_TRACK -> {
                    startEndOfTrackSleepTimer()
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, timerStateBundle()))
                }
                PlaybackSessionCommands.ACTION_CANCEL_SLEEP_TIMER -> {
                    cancelSleepTimer(restoreVolume = true)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, timerStateBundle()))
                }
                PlaybackSessionCommands.ACTION_GET_SLEEP_TIMER_STATE -> {
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, timerStateBundle()))
                }
                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }
    }

    private fun startTimedSleepTimer(minutes: Int) {
        cancelSleepTimer(restoreVolume = true)
        val totalMs = minutes * 60_000L
        val endElapsedMs = SystemClock.elapsedRealtime() + totalMs
        sleepTimerRemainingMs = totalMs
        stopAtEndOfTrack = false
        endOfTrackArmedItemIndex = C.INDEX_UNSET
        fadeApplied = false
        broadcastTimerState()

        sleepTimerJob = serviceScope.launch {
            while (isActive) {
                val remaining = (endElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                sleepTimerRemainingMs = remaining

                val currentPlayer = player
                if (currentPlayer != null && remaining in 1L..FADE_OUT_DURATION_MS) {
                    val fraction = (remaining.toFloat() / FADE_OUT_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                    currentPlayer.volume = fraction
                    fadeApplied = true
                }

                broadcastTimerState()

                if (remaining <= 0L) {
                    currentPlayer?.pause()
                    sleepTimerRemainingMs = null
                    sleepTimerJob = null
                    broadcastTimerState()
                    break
                }
                delay(TIMER_TICK_MS)
            }
        }
    }

    private fun startEndOfTrackSleepTimer() {
        cancelSleepTimer(restoreVolume = true)
        val currentPlayer = player ?: return
        stopAtEndOfTrack = true
        endOfTrackArmedItemIndex = currentPlayer.currentMediaItemIndex
        sleepTimerRemainingMs = null
        fadeApplied = false
        broadcastTimerState()

        sleepTimerJob = serviceScope.launch {
            while (isActive && stopAtEndOfTrack) {
                val p = player ?: break
                val duration = p.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                if (duration != null) {
                    val remaining = (duration - p.currentPosition).coerceAtLeast(0L)
                    sleepTimerRemainingMs = remaining
                    if (p.isPlaying && duration >= 10_000L && remaining in 1L..FADE_OUT_DURATION_MS) {
                        val fraction = (remaining.toFloat() / FADE_OUT_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                        p.volume = fraction
                        fadeApplied = true
                    }
                    broadcastTimerState()
                }
                delay(TIMER_TICK_MS)
            }
        }
    }

    private fun cancelSleepTimer(restoreVolume: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerRemainingMs = null
        stopAtEndOfTrack = false
        endOfTrackArmedItemIndex = C.INDEX_UNSET
        if (restoreVolume) {
            player?.volume = 1.0f
            fadeApplied = false
        }
        broadcastTimerState()
    }

    private fun timerStateBundle(): Bundle = Bundle().apply {
        putLong(PlaybackSessionCommands.EXTRA_REMAINING_MS, sleepTimerRemainingMs ?: -1L)
        putBoolean(PlaybackSessionCommands.EXTRA_STOP_END_OF_TRACK, stopAtEndOfTrack)
        putInt(PlaybackSessionCommands.EXTRA_AUDIO_SESSION_ID, player?.audioSessionId ?: 0)
    }

    private fun broadcastTimerState() {
        val session = mediaSession ?: return
        runCatching {
            val command = SessionCommand(PlaybackSessionCommands.ACTION_TIMER_UPDATED, Bundle.EMPTY)
            session.broadcastCustomCommand(command, timerStateBundle())
        }
    }

    private fun accumulateCurrentSegment() {
        val start = segmentStartElapsedMs ?: return
        val delta = (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L)
        accumulatedListenMs += delta
        segmentStartElapsedMs = null
    }

    private fun flushPlayHistoryIfEligible() {
        accumulateCurrentSegment()
        val song = activeTrackedSong ?: return
        val playedMs = accumulatedListenMs
        if (currentTrackLogged || playedMs < MIN_HISTORY_LOG_MS) return

        currentTrackLogged = true
        val entry = PlayHistoryEntity(
            songId = song.id,
            title = song.title,
            artist = song.artist,
            album = song.album,
            durationMs = song.durationMs,
            playedMs = playedMs,
            albumArtUri = song.albumArtUri,
            playedAt = System.currentTimeMillis(),
        )
        serviceScope.launch(Dispatchers.IO) {
            runCatching { playHistoryDao.insertPlay(entry) }
        }
    }

    private fun pushWidgetState() {
        val currentPlayer = player
        val song = currentPlayer?.currentMediaItem?.let(MediaItemMapper::toSong)
        WidgetBridge.saveAndNotify(
            context = this,
            title = song?.title ?: "FlickWave",
            artist = song?.artist ?: "Tap to play music",
            isPlaying = currentPlayer?.isPlaying == true,
            artUri = song?.albumArtUri.orEmpty(),
        )
    }

    private fun scheduleQueueSnapshot() {
        saveSnapshotJob?.cancel()
        saveSnapshotJob = serviceScope.launch {
            delay(1_200L)
            saveQueueSnapshotNow()
        }
    }

    private fun saveQueueSnapshotNow() {
        val p = player ?: return
        val count = p.mediaItemCount
        if (count == 0) return
        val ids = buildList(count) {
            for (i in 0 until count) {
                p.getMediaItemAt(i).mediaId.toLongOrNull()?.let { add(it) }
            }
        }
        if (ids.isEmpty()) return
        val snapshot = QueueSnapshot(
            songIds = ids,
            currentIndex = p.currentMediaItemIndex.coerceIn(0, ids.lastIndex),
            positionMs = p.currentPosition.coerceAtLeast(0L),
        )
        serviceScope.launch(Dispatchers.IO) {
            queueSnapshotStore.save(snapshot)
        }
    }

    companion object {
        private const val SESSION_ID = "flickwave_main_session"
        private const val MIN_HISTORY_LOG_MS = 30_000L
        private const val FADE_OUT_DURATION_MS = 5_000L
        private const val TIMER_TICK_MS = 250L
    }
}
