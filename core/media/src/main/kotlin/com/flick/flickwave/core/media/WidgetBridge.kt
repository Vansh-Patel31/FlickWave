package com.flick.flickwave.core.media

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Shared widget snapshot store and callback bridge so `:app` Glance Widget stays cleanly
 * decoupled from `:core:media` with zero polling loops.
 */
object WidgetBridge {
    const val PREFS_NAME = "flickwave_widget_state"
    const val KEY_TITLE = "title"
    const val KEY_ARTIST = "artist"
    const val KEY_IS_PLAYING = "is_playing"
    const val KEY_ART_URI = "art_uri"

    const val ACTION_WIDGET_PLAY_PAUSE = "com.flick.flickwave.WIDGET_PLAY_PAUSE"
    const val ACTION_WIDGET_NEXT = "com.flick.flickwave.WIDGET_NEXT"
    const val ACTION_WIDGET_PREV = "com.flick.flickwave.WIDGET_PREV"
    const val ACTION_WIDGET_STATE_CHANGED = "com.flick.flickwave.WIDGET_STATE_CHANGED"

    fun saveAndNotify(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        artUri: String,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putBoolean(KEY_IS_PLAYING, isPlaying)
            .putString(KEY_ART_URI, artUri)
            .apply()

        val updateIntent = Intent(ACTION_WIDGET_STATE_CHANGED).apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(updateIntent)
    }

    fun sendPlaybackAction(context: Context, action: String) {
        val intent = Intent(context, FlickPlaybackService::class.java).apply {
            this.action = action
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            runCatching { context.startService(intent) }
        }
    }
}
