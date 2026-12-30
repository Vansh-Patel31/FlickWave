package com.flick.flickwave.feature.stats

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.flick.flickwave.core.model.WrappedStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Generates a flagship 1080x1920 (Instagram Story-ready) Obsidian + Crimson PNG Wrapped card
 * using native Android Canvas (zero purple/violet/magenta, zero paid dependencies) and shares it
 * via FileProvider + Android ShareSheet.
 */
object WrappedCardExporter {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    suspend fun exportAndShare(
        context: Context,
        stats: WrappedStats,
    ): Result<Unit> = runCatching {
        val outputFile = withContext(Dispatchers.IO) {
            val bitmap = renderCard(stats)
            val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
            val file = File(dir, "flickwave_wrapped.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            }
            bitmap.recycle()
            file
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile,
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My FlickWave Wrapped — ${stats.range.label}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share FlickWave Wrapped").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderCard(stats: WrappedStats): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Obsidian base + subtle crimson ambient spotlight (strictly zero purple/violet)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                HEIGHT.toFloat(),
                intArrayOf(Color.rgb(26, 12, 14), Color.rgb(10, 10, 12), Color.rgb(10, 10, 12)),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH * 0.5f,
                320f,
                640f,
                Color.argb(72, 229, 9, 20),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(WIDTH * 0.5f, 320f, 640f, glowPaint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

        // Outer glass card frame
        val frameRect = RectF(56f, 64f, WIDTH - 56f, HEIGHT - 64f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.argb(46, 255, 255, 255)
        canvas.drawRoundRect(frameRect, 48f, 48f, paint)
        paint.style = Paint.Style.FILL

        // Header: geometric FlickWave monogram + wordmark
        drawMonogram(canvas, 112f, 128f, 76f)
        textPaint.color = Color.rgb(245, 245, 247)
        textPaint.textSize = 48f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("FlickWave", 210f, 166f, textPaint)

        textPaint.color = Color.rgb(242, 20, 32)
        textPaint.textSize = 26f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("WRAPPED · ${stats.range.label.uppercase(Locale.US)}", 210f, 202f, textPaint)

        // Hero Stat: Total Minutes Listened
        val totalMinutes = (stats.totalListeningMs / 60_000L).coerceAtLeast(0L)
        textPaint.color = Color.rgb(154, 154, 162)
        textPaint.textSize = 30f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("TOTAL LISTENING TIME", 112f, 340f, textPaint)

        textPaint.color = Color.rgb(245, 245, 247)
        textPaint.textSize = 152f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("$totalMinutes", 108f, 485f, textPaint)

        textPaint.color = Color.rgb(229, 9, 20)
        textPaint.textSize = 42f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("minutes across ${stats.totalPlays} plays", 112f, 545f, textPaint)

        // Peak hour pill
        stats.peakHour?.let { hour ->
            val pillRect = RectF(112f, 586f, 520f, 646f)
            paint.color = Color.argb(45, 229, 9, 20)
            canvas.drawRoundRect(pillRect, 30f, 30f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = Color.argb(120, 229, 9, 20)
            canvas.drawRoundRect(pillRect, 30f, 30f, paint)
            paint.style = Paint.Style.FILL

            textPaint.color = Color.rgb(245, 245, 247)
            textPaint.textSize = 26f
            canvas.drawText("Peak Hour: ${formatHourLabel(hour)}", 146f, 625f, textPaint)
        }

        // Top 5 Songs Card
        var y = 710f
        y = drawListCard(
            canvas = canvas,
            topY = y,
            title = "TOP SONGS",
            rows = stats.topSongs.take(5).mapIndexed { idx, s ->
                Triple("${idx + 1}", s.title, "${s.artist} · ${s.playCount} plays")
            },
            paint = paint,
            textPaint = textPaint,
        )

        y += 38f

        // Top 5 Artists Card
        drawListCard(
            canvas = canvas,
            topY = y,
            title = "TOP ARTISTS",
            rows = stats.topArtists.take(5).mapIndexed { idx, a ->
                val mins = (a.totalPlayedMs / 60_000L).coerceAtLeast(1L)
                Triple("${idx + 1}", a.artist, "${a.playCount} plays · ${mins}m")
            },
            paint = paint,
            textPaint = textPaint,
        )

        // Footer branding
        textPaint.color = Color.rgb(154, 154, 162)
        textPaint.textSize = 26f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("100% Offline-First · Open Source · github.com/Vansh-Patel31/FlickWave", WIDTH / 2f, HEIGHT - 118f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        return bitmap
    }

    private fun drawListCard(
        canvas: Canvas,
        topY: Float,
        title: String,
        rows: List<Triple<String, String, String>>,
        paint: Paint,
        textPaint: TextPaint,
    ): Float {
        val cardHeight = 96f + rows.size.coerceAtLeast(1) * 76f
        val rect = RectF(96f, topY, WIDTH - 96f, topY + cardHeight)

        paint.color = Color.argb(215, 22, 22, 28)
        canvas.drawRoundRect(rect, 32f, 32f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(38, 255, 255, 255)
        canvas.drawRoundRect(rect, 32f, 32f, paint)
        paint.style = Paint.Style.FILL

        textPaint.color = Color.rgb(242, 20, 32)
        textPaint.textSize = 26f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, 134f, topY + 56f, textPaint)

        var rowY = topY + 114f
        rows.forEach { (rank, primary, secondary) ->
            textPaint.color = Color.rgb(229, 9, 20)
            textPaint.textSize = 36f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(rank, 134f, rowY + 6f, textPaint)

            textPaint.color = Color.rgb(245, 245, 247)
            textPaint.textSize = 32f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val truncatedPrimary = TextUtils.ellipsize(primary, textPaint, 720f, TextUtils.TruncateAt.END).toString()
            canvas.drawText(truncatedPrimary, 188f, rowY - 4f, textPaint)

            textPaint.color = Color.rgb(154, 154, 162)
            textPaint.textSize = 24f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val truncatedSec = TextUtils.ellipsize(secondary, textPaint, 720f, TextUtils.TruncateAt.END).toString()
            canvas.drawText(truncatedSec, 188f, rowY + 26f, textPaint)

            rowY += 76f
        }
        return rect.bottom
    }

    private fun drawMonogram(canvas: Canvas, left: Float, top: Float, size: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val bg = RectF(left, top, left + size, top + size)
        paint.color = Color.rgb(11, 11, 13)
        canvas.drawRoundRect(bg, size * 0.24f, size * 0.24f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.argb(45, 255, 255, 255)
        canvas.drawRoundRect(bg, size * 0.24f, size * 0.24f, paint)
        paint.style = Paint.Style.FILL

        val safe = 0.58f
        fun x(nx: Float) = left + size * 0.5f + (nx / 100f) * size * safe
        fun y(ny: Float) = top + size * 0.5f + (ny / 100f) * size * safe
        fun r(nr: Float) = (nr / 100f) * size * safe

        paint.color = Color.rgb(168, 168, 178)
        canvas.drawRoundRect(RectF(x(-41f), y(-18f), x(-32f), y(18f)), r(4.5f), r(4.5f), paint)
        paint.color = Color.rgb(245, 245, 247)
        canvas.drawRoundRect(RectF(x(-24f), y(-42f), x(-13f), y(42f)), r(5.5f), r(5.5f), paint)
        paint.color = Color.rgb(229, 9, 20)
        canvas.drawRoundRect(RectF(x(-5f), y(-42f), x(42f), y(-25f)), r(8.5f), r(8.5f), paint)
        canvas.drawRoundRect(RectF(x(-5f), y(-10f), x(28f), y(7f)), r(8.5f), r(8.5f), paint)
        paint.color = Color.rgb(200, 8, 18)
        canvas.drawRoundRect(RectF(x(34f), y(-10f), x(42f), y(7f)), r(4f), r(4f), paint)
        paint.color = Color.rgb(230, 230, 236)
        canvas.drawRoundRect(RectF(x(-5f), y(22f), x(11f), y(37f)), r(7.5f), r(7.5f), paint)
    }

    internal fun formatHourLabel(hour24: Int): String = when (hour24) {
        0 -> "12 AM"
        in 1..11 -> "$hour24 AM"
        12 -> "12 PM"
        else -> "${hour24 - 12} PM"
    }
}
