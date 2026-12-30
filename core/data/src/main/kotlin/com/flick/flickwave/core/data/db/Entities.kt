package com.flick.flickwave.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "cover_art_uri")
    val coverArtUri: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlist_id", "song_id"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlist_id", "position"]),
        Index(value = ["song_id"]),
    ],
)
data class PlaylistSongCrossRef(
    @ColumnInfo(name = "playlist_id")
    val playlistId: Long,
    @ColumnInfo(name = "song_id")
    val songId: Long,
    val position: Int,
    @ColumnInfo(name = "added_at")
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["added_at"])],
)
data class FavoriteEntity(
    @PrimaryKey
    @ColumnInfo(name = "song_id")
    val songId: Long,
    @ColumnInfo(name = "added_at")
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "play_history",
    indices = [
        Index(value = ["song_id"]),
        Index(value = ["artist"]),
        Index(value = ["played_at"]),
    ],
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "song_id")
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long,
    @ColumnInfo(name = "played_ms")
    val playedMs: Long,
    @ColumnInfo(name = "album_art_uri")
    val albumArtUri: String,
    @ColumnInfo(name = "played_at")
    val playedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "cached_lyrics",
    indices = [Index(value = ["track_key"], unique = true)],
)
data class CachedLyricsEntity(
    @PrimaryKey
    @ColumnInfo(name = "song_id")
    val songId: Long,
    @ColumnInfo(name = "track_key")
    val trackKey: String,
    @ColumnInfo(name = "plain_lyrics")
    val plainLyrics: String?,
    @ColumnInfo(name = "synced_lyrics")
    val syncedLyrics: String?,
    val source: String = "lrclib",
    @ColumnInfo(name = "fetched_at")
    val fetchedAt: Long = System.currentTimeMillis(),
)
