package com.flick.flickwave.core.data.di

import android.content.Context
import androidx.room.Room
import com.flick.flickwave.core.data.db.FavoriteDao
import com.flick.flickwave.core.data.db.FlickWaveDatabase
import com.flick.flickwave.core.data.db.LyricsCacheDao
import com.flick.flickwave.core.data.db.PlayHistoryDao
import com.flick.flickwave.core.data.db.PlaylistDao
import com.flick.flickwave.core.data.repository.LibraryRepository
import com.flick.flickwave.core.data.repository.LocalLibraryRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FlickWaveDatabase =
        Room.databaseBuilder(
            context,
            FlickWaveDatabase::class.java,
            FlickWaveDatabase.DATABASE_NAME,
        ).build()

    @Provides
    fun providePlaylistDao(db: FlickWaveDatabase): PlaylistDao = db.playlistDao()

    @Provides
    fun provideFavoriteDao(db: FlickWaveDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun providePlayHistoryDao(db: FlickWaveDatabase): PlayHistoryDao = db.playHistoryDao()

    @Provides
    fun provideLyricsCacheDao(db: FlickWaveDatabase): LyricsCacheDao = db.lyricsCacheDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LocalLibraryRepository): LibraryRepository
}
