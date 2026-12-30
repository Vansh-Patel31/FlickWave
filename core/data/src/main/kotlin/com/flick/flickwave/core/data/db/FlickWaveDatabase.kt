package com.flick.flickwave.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        FavoriteEntity::class,
        PlayHistoryEntity::class,
        CachedLyricsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class FlickWaveDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playHistoryDao(): PlayHistoryDao
    abstract fun lyricsCacheDao(): LyricsCacheDao

    companion object {
        const val DATABASE_NAME = "flickwave.db"
    }
}
