package com.flick.flickwave.core.data.stats

import com.flick.flickwave.core.model.StatsTimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class StatsAggregatorTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun timestampAt(year: Int, monthZeroBased: Int, day: Int, hour24: Int): Long =
        Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour24, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `filters by time window and computes total listening time and top rankings`() {
        val now = timestampAt(2026, Calendar.DECEMBER, 30, 18)
        val records = listOf(
            RawPlayRecord(1L, "Song A", "Artist 1", "", 200_000L, timestampAt(2026, Calendar.DECEMBER, 29, 21)),
            RawPlayRecord(1L, "Song A", "Artist 1", "", 200_000L, timestampAt(2026, Calendar.DECEMBER, 28, 21)),
            RawPlayRecord(2L, "Song B", "Artist 2", "", 300_000L, timestampAt(2026, Calendar.DECEMBER, 25, 9)),
            RawPlayRecord(3L, "Old Song", "Artist 3", "", 500_000L, timestampAt(2026, Calendar.AUGUST, 1, 14)),
        )

        val monthly = StatsAggregator.aggregate(records, StatsTimeRange.THIS_MONTH, nowMs = now, timeZone = utc)
        assertEquals(3, monthly.totalPlays)
        assertEquals(700_000L, monthly.totalListeningMs)
        assertEquals(21, monthly.peakHour)
        assertEquals(1L, monthly.topSongs.first().songId)
        assertEquals(2, monthly.topSongs.first().playCount)
        assertEquals("Artist 1", monthly.topArtists.first().artist)

        val allTime = StatsAggregator.aggregate(records, StatsTimeRange.ALL_TIME, nowMs = now, timeZone = utc)
        assertEquals(4, allTime.totalPlays)
        assertEquals(1_200_000L, allTime.totalListeningMs)
        assertEquals("Artist 3", allTime.topArtists.first().artist)
    }

    @Test
    fun `returns empty peak hour when no play records exist`() {
        val result = StatsAggregator.aggregate(emptyList(), StatsTimeRange.ALL_TIME, timeZone = utc)
        assertEquals(0, result.totalPlays)
        assertEquals(0L, result.totalListeningMs)
        assertNull(result.peakHour)
        assertEquals(24, result.hourlyBuckets.size)
    }
}
