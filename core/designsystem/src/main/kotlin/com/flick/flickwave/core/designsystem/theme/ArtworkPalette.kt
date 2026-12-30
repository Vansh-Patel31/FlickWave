package com.flick.flickwave.core.designsystem.theme

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a dark, high-contrast ambient tint from album artwork for the Now Playing backdrop.
 * Strictly avoids purple, violet, and neon-magenta hues by falling back to a deep obsidian-crimson.
 */
suspend fun extractAmbientArtworkColor(
    context: Context,
    artUri: String,
    fallback: Color = Color(0xFF280D10),
): Color = withContext(Dispatchers.IO) {
    if (artUri.isBlank()) return@withContext fallback

    runCatching {
        val loader = SingletonImageLoader.get(context)
        val request = ImageRequest.Builder(context)
            .data(artUri)
            .size(96, 96)
            .allowHardware(false)
            .build()

        val result = loader.execute(request)
        if (result !is SuccessResult) return@withContext fallback
        val bitmap = result.image.toBitmap()
        val palette = Palette.from(bitmap).maximumColorCount(12).generate()

        val rawColor = palette.getDarkVibrantColor(
            palette.getVibrantColor(
                palette.getDarkMutedColor(
                    palette.getDominantColor(AndroidColor.rgb(40, 13, 16)),
                ),
            ),
        )

        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(rawColor, hsv)
        val hue = hsv[0]
        // Enforce strict zero-purple / violet / magenta constraint
        if (hue in 245f..335f) {
            return@withContext fallback
        }
        // Keep ambient tint rich yet dark so foreground white text always has crisp contrast
        hsv[1] = hsv[1].coerceIn(0.22f, 0.70f)
        hsv[2] = hsv[2].coerceIn(0.18f, 0.34f)
        Color(AndroidColor.HSVToColor(hsv))
    }.getOrDefault(fallback)
}
