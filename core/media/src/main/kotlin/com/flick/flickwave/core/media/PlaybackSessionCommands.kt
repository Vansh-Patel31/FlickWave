package com.flick.flickwave.core.media

import androidx.media3.session.SessionCommand

object PlaybackSessionCommands {
    const val ACTION_SET_SLEEP_TIMER_MINUTES = "com.flick.flickwave.SET_SLEEP_TIMER_MINUTES"
    const val ACTION_SET_SLEEP_TIMER_END_OF_TRACK = "com.flick.flickwave.SET_SLEEP_TIMER_END_OF_TRACK"
    const val ACTION_CANCEL_SLEEP_TIMER = "com.flick.flickwave.CANCEL_SLEEP_TIMER"
    const val ACTION_GET_SLEEP_TIMER_STATE = "com.flick.flickwave.GET_SLEEP_TIMER_STATE"
    const val ACTION_TIMER_UPDATED = "com.flick.flickwave.TIMER_UPDATED"

    const val ARG_MINUTES = "minutes"
    const val EXTRA_REMAINING_MS = "remaining_ms"
    const val EXTRA_STOP_END_OF_TRACK = "stop_end_of_track"
    const val EXTRA_AUDIO_SESSION_ID = "audio_session_id"

    val SET_SLEEP_TIMER_MINUTES = SessionCommand(ACTION_SET_SLEEP_TIMER_MINUTES, android.os.Bundle.EMPTY)
    val SET_SLEEP_TIMER_END_OF_TRACK = SessionCommand(ACTION_SET_SLEEP_TIMER_END_OF_TRACK, android.os.Bundle.EMPTY)
    val CANCEL_SLEEP_TIMER = SessionCommand(ACTION_CANCEL_SLEEP_TIMER, android.os.Bundle.EMPTY)
    val GET_SLEEP_TIMER_STATE = SessionCommand(ACTION_GET_SLEEP_TIMER_STATE, android.os.Bundle.EMPTY)
}
