package com.flick.flickwave.core.model

enum class StatsTimeRange(val label: String, val durationMs: Long?) {
    THIS_MONTH("This Month", 30L * 24L * 60L * 60L * 1000L),
    LAST_90_DAYS("Last 90 Days", 90L * 24L * 60L * 60L * 1000L),
    ALL_TIME("All Time", null),
}

data class WrappedStats(
    val range: StatsTimeRange = StatsTimeRange.ALL_TIME,
    val totalListeningMs: Long = 0L,
    val totalPlays: Int = 0,
    val topSongs: List<RankedSongStat> = emptyList(),
    val topArtists: List<RankedArtistStat> = emptyList(),
    val peakHour: Int? = null,
    val hourlyBuckets: List<Int> = List(24) { 0 },
) {
    val isEmpty: Boolean get() = totalPlays == 0
}

sealed interface LyricsState {
    data object Idle : LyricsState
    data object Loading : LyricsState
    data class Found(val data: LyricsData) : LyricsState
    data object NotFound : LyricsState
    data class OfflineError(val message: String) : LyricsState
}
