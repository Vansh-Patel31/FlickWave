package com.flick.flickwave.core.model

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

data class LyricsData(
    val songId: Long,
    val plainLyrics: String? = null,
    val syncedLines: List<LyricLine> = emptyList(),
    val source: String = "cache",
) {
    val isSynced: Boolean get() = syncedLines.isNotEmpty()
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

data class PlaybackState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val audioSessionId: Int = 0,
    val sleepTimerRemainingMs: Long? = null,
    val stopAtEndOfTrack: Boolean = false,
)

data class ListeningStat(
    val totalListeningMs: Long = 0L,
    val totalPlays: Int = 0,
    val topSongs: List<RankedSongStat> = emptyList(),
    val topArtists: List<RankedArtistStat> = emptyList(),
)

data class RankedSongStat(
    val songId: Long,
    val title: String,
    val artist: String,
    val albumArtUri: String,
    val playCount: Int,
    val totalPlayedMs: Long,
)

data class RankedArtistStat(
    val artist: String,
    val playCount: Int,
    val totalPlayedMs: Long,
    val sampleArtUri: String = "",
)
