package com.flick.flickwave.core.media

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.flick.flickwave.core.model.PlaybackState
import com.flick.flickwave.core.model.RepeatMode
import com.flick.flickwave.core.model.Song
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reactive bridge between Compose UI / ViewModels and [FlickPlaybackService] via Media3 MediaController.
 * Position ticker runs ONLY while isPlaying == true to prevent background battery drain.
 */
@Singleton
class MusicController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val queueSnapshotStore: QueueSnapshotStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var attemptedRestore = false

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    // Connect lazily on first playback action or restored queue instead of spinning up
    // the foreground MediaSessionService immediately during the permission-grant frame.
    fun connect() {
        if (controllerFuture != null || mediaController != null) return

        runCatching {
            val token = SessionToken(context, ComponentName(context, FlickPlaybackService::class.java))
            val future = MediaController.Builder(context, token)
                .setListener(controllerListener)
                .buildAsync()
            controllerFuture = future

            future.addListener(
                {
                    runCatching { future.get() }.onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        syncStateFromController(controller)
                        fetchSleepTimerState(controller)
                        pendingAction?.let { action ->
                            pendingAction = null
                            runCatching { action(controller) }
                        }
                    }.onFailure {
                        controllerFuture = null
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        }.onFailure {
            controllerFuture = null
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        withController { controller ->
            val items = songs.map(MediaItemMapper::toMediaItem)
            controller.setMediaItems(items, safeIndex, 0L)
            controller.prepare()
            controller.play()
            syncStateFromController(controller)
        }
    }

    suspend fun restoreLastQueueIfEmpty(librarySongs: List<Song>) {
        if (attemptedRestore || librarySongs.isEmpty()) return
        val current = mediaController
        if (current != null && current.mediaItemCount > 0) {
            attemptedRestore = true
            return
        }
        val snapshot = queueSnapshotStore.load() ?: return
        attemptedRestore = true
        val byId = librarySongs.associateBy { it.id }
        val restored = snapshot.songIds.mapNotNull { byId[it] }
        if (restored.isEmpty()) return
        val safeIndex = snapshot.currentIndex.coerceIn(0, restored.lastIndex)

        withController { controller ->
            if (controller.mediaItemCount == 0) {
                controller.setMediaItems(restored.map(MediaItemMapper::toMediaItem), safeIndex, snapshot.positionMs)
                controller.prepare()
                controller.pause()
                syncStateFromController(controller)
            }
        }
    }

    fun playPause() = withController { controller ->
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun play() = withController { it.play() }

    fun pause() = withController { it.pause() }

    fun skipToNext() = withController { controller ->
        if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
    }

    fun skipToPrevious() = withController { controller ->
        if (controller.currentPosition > 3_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun skipToIndex(index: Int) = withController { controller ->
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) = withController { controller ->
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() = withController { controller ->
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        _state.update { it.copy(shuffleEnabled = controller.shuffleModeEnabled) }
    }

    fun cycleRepeatMode() = withController { controller ->
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
        _state.update { it.copy(repeatMode = next.toDomainRepeatMode()) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) = withController { controller ->
        if (fromIndex in 0 until controller.mediaItemCount && toIndex in 0 until controller.mediaItemCount) {
            controller.moveMediaItem(fromIndex, toIndex)
            syncStateFromController(controller)
        }
    }

    fun removeQueueItem(index: Int) = withController { controller ->
        if (index in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(index)
            syncStateFromController(controller)
        }
    }

    fun addNext(song: Song) = withController { controller ->
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceIn(0, controller.mediaItemCount)
        controller.addMediaItem(insertIndex, MediaItemMapper.toMediaItem(song))
        syncStateFromController(controller)
    }

    fun addToQueue(song: Song) = withController { controller ->
        controller.addMediaItem(MediaItemMapper.toMediaItem(song))
        syncStateFromController(controller)
    }

    fun syncFavoriteState(songId: Long, isFavorite: Boolean) {
        _state.update { current ->
            val updatedSong = current.currentSong?.let {
                if (it.id == songId) it.copy(isFavorite = isFavorite) else it
            }
            val updatedQueue = current.queue.map {
                if (it.id == songId) it.copy(isFavorite = isFavorite) else it
            }
            current.copy(currentSong = updatedSong, queue = updatedQueue)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) = withController { controller ->
        val args = Bundle().apply { putInt(PlaybackSessionCommands.ARG_MINUTES, minutes) }
        val future = controller.sendCustomCommand(PlaybackSessionCommands.SET_SLEEP_TIMER_MINUTES, args)
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { applyTimerExtras(it.extras) }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun setSleepTimerEndOfTrack() = withController { controller ->
        val future = controller.sendCustomCommand(PlaybackSessionCommands.SET_SLEEP_TIMER_END_OF_TRACK, Bundle.EMPTY)
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { applyTimerExtras(it.extras) }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun cancelSleepTimer() = withController { controller ->
        val future = controller.sendCustomCommand(PlaybackSessionCommands.CANCEL_SLEEP_TIMER, Bundle.EMPTY)
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { applyTimerExtras(it.extras) }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun fetchSleepTimerState(controller: MediaController) {
        val future = controller.sendCustomCommand(PlaybackSessionCommands.GET_SLEEP_TIMER_STATE, Bundle.EMPTY)
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { applyTimerExtras(it.extras) }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun withController(action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            runCatching { action(controller) }
        } else {
            pendingAction = action
            connect()
        }
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onCustomCommand(
            controller: MediaController,
            command: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (command.customAction == PlaybackSessionCommands.ACTION_TIMER_UPDATED) {
                applyTimerExtras(args)
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onDisconnected(controller: MediaController) {
            stopPositionTicker()
            mediaController = null
            controllerFuture = null
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            mediaController?.let(::syncStateFromController)
            if (isPlaying) startPositionTicker() else stopPositionTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            mediaController?.let(::syncStateFromController)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaController?.let(::syncStateFromController)
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            mediaController?.let(::syncStateFromController)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode.toDomainRepeatMode()) }
        }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController ?: break
                if (!controller.isPlaying) break
                val duration = controller.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                    ?: _state.value.durationMs
                _state.update {
                    it.copy(
                        positionMs = controller.currentPosition.coerceAtLeast(0L),
                        durationMs = duration,
                    )
                }
                delay(POSITION_TICK_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun syncStateFromController(controller: MediaController) {
        val count = controller.mediaItemCount
        val queue = buildList(count) {
            for (i in 0 until count) {
                MediaItemMapper.toSong(controller.getMediaItemAt(i))?.let(::add)
            }
        }
        val currentIndex = controller.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentSong = queue.getOrNull(currentIndex)
        val duration = controller.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: currentSong?.durationMs
            ?: 0L

        _state.update { prev ->
            prev.copy(
                currentSong = currentSong,
                queue = queue,
                currentIndex = currentIndex,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toDomainRepeatMode(),
            )
        }

        if (controller.isPlaying) startPositionTicker() else stopPositionTicker()
    }

    private fun applyTimerExtras(extras: Bundle) {
        val rawRemaining = extras.getLong(PlaybackSessionCommands.EXTRA_REMAINING_MS, -1L)
        val stopEnd = extras.getBoolean(PlaybackSessionCommands.EXTRA_STOP_END_OF_TRACK, false)
        val sessionId = extras.getInt(PlaybackSessionCommands.EXTRA_AUDIO_SESSION_ID, 0)
        _state.update {
            it.copy(
                sleepTimerRemainingMs = rawRemaining.takeIf { value -> value >= 0L },
                stopAtEndOfTrack = stopEnd,
                audioSessionId = if (sessionId > 0) sessionId else it.audioSessionId,
            )
        }
    }

    private fun Int.toDomainRepeatMode(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    companion object {
        private const val POSITION_TICK_MS = 250L
    }
}
