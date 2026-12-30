package com.flick.flickwave.core.data.stats

import com.flick.flickwave.core.model.RankedArtistStat
import com.flick.flickwave.core.model.RankedSongStat
import com.flick.flickwave.core.model.StatsTimeRange
import com.flick.flickwave.core.model.WrappedStats
import java.util.Calendar
import java.util.TimeZone

data class RawPlayRecord(
    val songId: Long,
    val title: String,
    val artist: String,
    val albumArtUri: String,
    val playedMs: Long,
    val playedAtMs: Long,
)

/**
 * Pure Kotlin stats aggregation helpers shared between Room queries and JVM unit tests.
 */
object StatsAggregator {
    fun computeHourlyBuckets(
        timestampsMs: List<Long>,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Pair<List<Int>, Int?> {
        val buckets = IntArray(24)
        val calendar = Calendar.getInstance(timeZone)
        timestampsMs.forEach { ts ->
            calendar.timeInMillis = ts
            val hour = calendar.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            buckets[hour]++
        }
        val maxCount = buckets.maxOrNull() ?: 0
        val peakHour = if (maxCount > 0) buckets.indexOfFirst { it == maxCount } else null
        return buckets.toList() to peakHour
    }

    fun aggregate(
        records: List<RawPlayRecord>,
        range: StatsTimeRange,
        nowMs: Long = System.currentTimeMillis(),
        limit: Int = 5,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): WrappedStats {
        val sinceMs = range.durationMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L
        val filtered = records.filter { it.playedAtMs >= sinceMs }

        val totalMs = filtered.sumOf { it.playedMs }
        val (buckets, peakHour) = computeHourlyBuckets(filtered.map { it.playedAtMs }, timeZone)

        val topSongs = filtered.groupBy { it.songId }
            .map { (songId, list) ->
                val latest = list.maxByOrNull { it.playedAtMs } ?: list.first()
                RankedSongStat(
                    songId = songId,
                    title = latest.title,
                    artist = latest.artist,
                    albumArtUri = latest.albumArtUri,
                    playCount = list.size,
                    totalPlayedMs = list.sumOf { it.playedMs },
                )
            }
            .sortedWith(compareByDescending<RankedSongStat> { it.playCount }.thenByDescending { it.totalPlayedMs })
            .take(limit)

        val topArtists = filtered.groupBy { it.artist }
            .map { (artist, list) ->
                RankedArtistStat(
                    artist = artist,
                    playCount = list.size,
                    totalPlayedMs = list.sumOf { it.playedMs },
                    sampleArtUri = list.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri.orEmpty(),
                )
            }
            .sortedWith(compareByDescending<RankedArtistStat> { it.totalPlayedMs }.thenByDescending { it.playCount })
            .take(limit)

        return WrappedStats(
            range = range,
            totalListeningMs = totalMs,
            totalPlays = filtered.size,
            topSongs = topSongs,
            topArtists = topArtists,
            peakHour = peakHour,
            hourlyBuckets = buckets,
        )
    }
}
