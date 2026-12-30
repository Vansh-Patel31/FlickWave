package com.flick.flickwave.core.data.stats

import com.flick.flickwave.core.data.db.PlayHistoryDao
import com.flick.flickwave.core.model.RankedArtistStat
import com.flick.flickwave.core.model.RankedSongStat
import com.flick.flickwave.core.model.StatsTimeRange
import com.flick.flickwave.core.model.WrappedStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

interface StatsRepository {
    fun observeWrappedStats(range: StatsTimeRange): Flow<WrappedStats>
}

@Singleton
class RoomStatsRepository @Inject constructor(
    private val playHistoryDao: PlayHistoryDao,
) : StatsRepository {

    override fun observeWrappedStats(range: StatsTimeRange): Flow<WrappedStats> {
        val sinceMs = range.durationMs?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) } ?: 0L

        return combine(
            playHistoryDao.observeTotalListeningMsSince(sinceMs),
            playHistoryDao.observeTotalPlayCountSince(sinceMs),
            playHistoryDao.observeTopSongsSince(sinceMs, limit = 5),
            playHistoryDao.observeTopArtistsSince(sinceMs, limit = 5),
            playHistoryDao.observePlayTimestampsSince(sinceMs),
        ) { totalMs, totalPlays, topSongs, topArtists, timestamps ->
            val (buckets, peakHour) = StatsAggregator.computeHourlyBuckets(timestamps)

            WrappedStats(
                range = range,
                totalListeningMs = totalMs,
                totalPlays = totalPlays,
                topSongs = topSongs.map {
                    RankedSongStat(
                        songId = it.songId,
                        title = it.title,
                        artist = it.artist,
                        albumArtUri = it.albumArtUri,
                        playCount = it.playCount,
                        totalPlayedMs = it.totalPlayedMs,
                    )
                },
                topArtists = topArtists.map {
                    RankedArtistStat(
                        artist = it.artist,
                        playCount = it.playCount,
                        totalPlayedMs = it.totalPlayedMs,
                        sampleArtUri = it.sampleArtUri,
                    )
                },
                peakHour = peakHour,
                hourlyBuckets = buckets,
            )
        }
    }
}
