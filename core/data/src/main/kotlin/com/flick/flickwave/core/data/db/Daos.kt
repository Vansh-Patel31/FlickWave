package com.flick.flickwave.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlaylistSummaryRow(
    val id: Long,
    val name: String,
    val description: String,
    @ColumnInfo(name = "cover_art_uri")
    val coverArtUri: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "song_count")
    val songCount: Int,
)

data class TopSongRow(
    @ColumnInfo(name = "song_id")
    val songId: Long,
    val title: String,
    val artist: String,
    @ColumnInfo(name = "album_art_uri")
    val albumArtUri: String,
    @ColumnInfo(name = "play_count")
    val playCount: Int,
    @ColumnInfo(name = "total_played_ms")
    val totalPlayedMs: Long,
)

data class TopArtistRow(
    val artist: String,
    @ColumnInfo(name = "play_count")
    val playCount: Int,
    @ColumnInfo(name = "total_played_ms")
    val totalPlayedMs: Long,
    @ColumnInfo(name = "sample_art_uri")
    val sampleArtUri: String,
)

@Dao
interface PlaylistDao {
    @Query(
        """
        SELECT p.id, p.name, p.description, p.cover_art_uri, p.created_at, p.updated_at,
               COUNT(ps.song_id) AS song_count
        FROM playlists p
        LEFT JOIN playlist_songs ps ON p.id = ps.playlist_id
        GROUP BY p.id
        ORDER BY p.updated_at DESC
        """,
    )
    fun observePlaylists(): Flow<List<PlaylistSummaryRow>>

    @Query("SELECT song_id FROM playlist_songs WHERE playlist_id = :playlistId ORDER BY position ASC")
    fun observePlaylistSongIds(playlistId: Long): Flow<List<Long>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlist_id ASC, position ASC")
    fun observeAllPlaylistSongs(): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlist_id = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSong(crossRef: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_songs WHERE playlist_id = :playlistId AND song_id = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("UPDATE playlists SET updated_at = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextPos = getMaxPosition(playlistId) + 1
        insertPlaylistSong(PlaylistSongCrossRef(playlistId = playlistId, songId = songId, position = nextPos))
        touchPlaylist(playlistId)
    }

    @Transaction
    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        var nextPos = getMaxPosition(playlistId) + 1
        val now = System.currentTimeMillis()
        songIds.distinct().forEach { songId ->
            insertPlaylistSong(
                PlaylistSongCrossRef(
                    playlistId = playlistId,
                    songId = songId,
                    position = nextPos++,
                    addedAt = now,
                ),
            )
        }
        touchPlaylist(playlistId, now)
    }

    @Transaction
    suspend fun replacePlaylistOrder(playlistId: Long, orderedSongIds: List<Long>) {
        deleteAllSongsFromPlaylist(playlistId)
        val now = System.currentTimeMillis()
        orderedSongIds.forEachIndexed { index, songId ->
            insertPlaylistSong(
                PlaylistSongCrossRef(
                    playlistId = playlistId,
                    songId = songId,
                    position = index,
                    addedAt = now,
                ),
            )
        }
        touchPlaylist(playlistId, now)
    }

    @Query("DELETE FROM playlist_songs WHERE playlist_id = :playlistId")
    suspend fun deleteAllSongsFromPlaylist(playlistId: Long)
}

@Dao
interface FavoriteDao {
    @Query("SELECT song_id FROM favorites ORDER BY added_at DESC")
    fun observeFavoriteIds(): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE song_id = :songId)")
    suspend fun isFavorite(songId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE song_id = :songId")
    suspend fun removeFavorite(songId: Long)

    @Transaction
    suspend fun toggleFavorite(songId: Long): Boolean {
        return if (isFavorite(songId)) {
            removeFavorite(songId)
            false
        } else {
            addFavorite(FavoriteEntity(songId = songId))
            true
        }
    }
}

@Dao
interface PlayHistoryDao {
    @Insert
    suspend fun insertPlay(entry: PlayHistoryEntity)

    @Query("SELECT COALESCE(SUM(played_ms), 0) FROM play_history")
    fun observeTotalListeningMs(): Flow<Long>

    @Query("SELECT COUNT(*) FROM play_history")
    fun observeTotalPlayCount(): Flow<Int>

    @Query(
        """
        SELECT song_id, title, artist, album_art_uri,
               COUNT(*) AS play_count,
               SUM(played_ms) AS total_played_ms
        FROM play_history
        GROUP BY song_id
        ORDER BY play_count DESC, total_played_ms DESC
        LIMIT :limit
        """,
    )
    fun observeTopSongs(limit: Int = 5): Flow<List<TopSongRow>>

    @Query(
        """
        SELECT artist,
               COUNT(*) AS play_count,
               SUM(played_ms) AS total_played_ms,
               MAX(album_art_uri) AS sample_art_uri
        FROM play_history
        GROUP BY artist
        ORDER BY total_played_ms DESC, play_count DESC
        LIMIT :limit
        """,
    )
    fun observeTopArtists(limit: Int = 5): Flow<List<TopArtistRow>>

    @Query(
        """
        SELECT song_id
        FROM play_history
        GROUP BY song_id
        ORDER BY MAX(played_at) DESC
        LIMIT :limit
        """,
    )
    fun observeRecentSongIds(limit: Int = 12): Flow<List<Long>>

    @Query("SELECT COALESCE(SUM(played_ms), 0) FROM play_history WHERE played_at >= :sinceMs")
    fun observeTotalListeningMsSince(sinceMs: Long): Flow<Long>

    @Query("SELECT COUNT(*) FROM play_history WHERE played_at >= :sinceMs")
    fun observeTotalPlayCountSince(sinceMs: Long): Flow<Int>

    @Query(
        """
        SELECT song_id, title, artist, album_art_uri,
               COUNT(*) AS play_count,
               SUM(played_ms) AS total_played_ms
        FROM play_history
        WHERE played_at >= :sinceMs
        GROUP BY song_id
        ORDER BY play_count DESC, total_played_ms DESC
        LIMIT :limit
        """,
    )
    fun observeTopSongsSince(sinceMs: Long, limit: Int = 5): Flow<List<TopSongRow>>

    @Query(
        """
        SELECT artist,
               COUNT(*) AS play_count,
               SUM(played_ms) AS total_played_ms,
               MAX(album_art_uri) AS sample_art_uri
        FROM play_history
        WHERE played_at >= :sinceMs
        GROUP BY artist
        ORDER BY total_played_ms DESC, play_count DESC
        LIMIT :limit
        """,
    )
    fun observeTopArtistsSince(sinceMs: Long, limit: Int = 5): Flow<List<TopArtistRow>>

    @Query("SELECT played_at FROM play_history WHERE played_at >= :sinceMs")
    fun observePlayTimestampsSince(sinceMs: Long): Flow<List<Long>>

    @Query("DELETE FROM play_history")
    suspend fun clearHistory()
}

@Dao
interface LyricsCacheDao {
    @Query("SELECT * FROM cached_lyrics WHERE song_id = :songId LIMIT 1")
    suspend fun getBySongId(songId: Long): CachedLyricsEntity?

    @Query("SELECT * FROM cached_lyrics WHERE track_key = :trackKey LIMIT 1")
    suspend fun getByTrackKey(trackKey: String): CachedLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedLyricsEntity)

    @Query("DELETE FROM cached_lyrics WHERE song_id = :songId")
    suspend fun deleteBySongId(songId: Long)

    @Query("SELECT COUNT(*) FROM cached_lyrics")
    fun observeCachedCount(): Flow<Int>

    @Query("DELETE FROM cached_lyrics")
    suspend fun clearAll()
}
