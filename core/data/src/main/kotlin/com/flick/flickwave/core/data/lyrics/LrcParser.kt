package com.flick.flickwave.core.data.lyrics

import com.flick.flickwave.core.model.LyricLine

/**
 * Robust .LRC timestamp parser supporting:
 * - [mm:ss.xx], [mm:ss.xxx], and [mm:ss]
 * - Multiple timestamps on a single line (e.g. "[00:12.00][01:05.00]Chorus")
 * - Metadata tag stripping ([ar:], [ti:], [al:], [by:], [length:], [re:], [ve:])
 * - Global [offset:+/-ms] compensation
 */
object LrcParser {
    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_REGEX = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val METADATA_TAG_REGEX = Regex("""^\[[a-zA-Z]{2,}:.*]$""")

    fun parse(rawLrc: String?): List<LyricLine> {
        if (rawLrc.isNullOrBlank()) return emptyList()

        var offsetMs = 0L
        val parsed = mutableListOf<LyricLine>()

        rawLrc.lineSequence().forEach { originalLine ->
            val line = originalLine.trim()
            if (line.isEmpty()) return@forEach

            val offsetMatch = OFFSET_REGEX.find(line)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }

            val timestamps = TIMESTAMP_REGEX.findAll(line).toList()
            if (timestamps.isEmpty()) {
                // Skip pure metadata tags like [ar:Artist] or [ti:Title]
                if (METADATA_TAG_REGEX.matches(line)) return@forEach
                return@forEach
            }

            val lyricText = TIMESTAMP_REGEX.replace(line, "").trim()
            // Preserve blank instrumental pause markers only if there is actual text, or skip pure empties
            if (lyricText.isEmpty()) return@forEach

            timestamps.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val rawTimeMs = (minutes * 60_000L) + (seconds * 1_000L) + millis
                val adjustedMs = (rawTimeMs - offsetMs).coerceAtLeast(0L)
                parsed.add(LyricLine(timestampMs = adjustedMs, text = lyricText))
            }
        }

        return parsed.sortedBy { it.timestampMs }
    }

    /**
     * Returns the active lyric index for a playback position (binary search, O(log n)).
     */
    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }
}
