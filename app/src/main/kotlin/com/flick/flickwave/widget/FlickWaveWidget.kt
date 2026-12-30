package com.flick.flickwave.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.flick.flickwave.MainActivity
import com.flick.flickwave.R
import com.flick.flickwave.core.media.WidgetBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Obsidian Dark + Crimson Home-Screen Music Widget built with Jetpack Glance.
 * Updates reactively whenever FlickPlaybackService broadcasts state changes (zero polling).
 */
class FlickWaveWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences(WidgetBridge.PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(WidgetBridge.KEY_TITLE, "FlickWave") ?: "FlickWave"
        val artist = prefs.getString(WidgetBridge.KEY_ARTIST, "Offline Music Player") ?: "Offline Music Player"
        val isPlaying = prefs.getBoolean(WidgetBridge.KEY_IS_PLAYING, false)

        provideContent {
            FlickWaveWidgetContent(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
            )
        }
    }
}

@Composable
private fun FlickWaveWidgetContent(
    title: String,
    artist: String,
    isPlaying: Boolean,
) {
    val bgColor = ColorProvider(Color(0xFF121216))
    val primaryText = ColorProvider(Color(0xFFF5F5F7))
    val secondaryText = ColorProvider(Color(0xFF9A9AA2))
    val crimson = ColorProvider(Color(0xFFE50914))

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_splash_logo),
            contentDescription = "FlickWave",
            modifier = GlanceModifier
                .size(44.dp)
                .cornerRadius(12.dp)
                .background(ColorProvider(Color(0xFF0B0B0D))),
        )

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = artist,
                style = TextStyle(
                    color = secondaryText,
                    fontSize = 12.sp,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .clickable(actionRunCallback<PrevTrackAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "⏮",
                    style = TextStyle(color = primaryText, fontSize = 16.sp),
                )
            }
            Spacer(modifier = GlanceModifier.width(4.dp))
            Box(
                modifier = GlanceModifier
                    .size(40.dp)
                    .cornerRadius(20.dp)
                    .background(crimson)
                    .clickable(actionRunCallback<PlayPauseAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isPlaying) "⏸" else "▶",
                    style = TextStyle(color = primaryText, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                )
            }
            Spacer(modifier = GlanceModifier.width(4.dp))
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .clickable(actionRunCallback<NextTrackAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "⏭",
                    style = TextStyle(color = primaryText, fontSize = 16.sp),
                )
            }
        }
    }
}

class PlayPauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetBridge.sendPlaybackAction(context, WidgetBridge.ACTION_WIDGET_PLAY_PAUSE)
    }
}

class NextTrackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetBridge.sendPlaybackAction(context, WidgetBridge.ACTION_WIDGET_NEXT)
    }
}

class PrevTrackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetBridge.sendPlaybackAction(context, WidgetBridge.ACTION_WIDGET_PREV)
    }
}

class FlickWaveWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FlickWaveWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetBridge.ACTION_WIDGET_STATE_CHANGED) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val manager = GlanceAppWidgetManager(context)
                    manager.getGlanceIds(FlickWaveWidget::class.java).forEach { glanceId ->
                        glanceAppWidget.update(context, glanceId)
                    }
                }
            }
        }
    }
}
