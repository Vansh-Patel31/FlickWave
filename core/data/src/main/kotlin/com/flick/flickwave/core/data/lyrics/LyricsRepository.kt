package com.flick.flickwave.core.data.lyrics

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.flick.flickwave.core.data.db.CachedLyricsEntity
import com.flick.flickwave.core.data.db.LyricsCacheDao
import com.flick.flickwave.core.model.LyricsData
import com.flick.flickwave.core.model.LyricsState
import com.flick.flickwave.core.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

interface LyricsRepository {
    suspend fun getLyrics(song: Song, forceRefresh: Boolean = false): LyricsState
    fun observeCachedLyricsCount(): Flow<Int>
    suspend fun clearCachedLyrics()
}

/**
 * Offline-first lyrics repository:
 * 1. Room cache (`cached_lyrics`) — instant 100% offline recall once fetched
 * 2. Companion local `.lrc` file beside the audio file (if accessible)
 * 3. Free keyless LRCLIB API (`https://lrclib.net`) -> cached into Room
 */
@Singleton
class DefaultLyricsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val lyricsCacheDao: LyricsCacheDao,
    private val lrclibClient: LrclibClient,
) : LyricsRepository {

    override suspend fun getLyrics(song: Song, forceRefresh: Boolean): LyricsState =
        withContext(Dispatchers.IO) {
            val trackKey = buildTrackKey(song)

            // 1. Check Room cache first (unless explicitly retrying from network)
            if (!forceRefresh) {
                val cached = runCatching {
                    lyricsCacheDao.getBySongId(song.id) ?: lyricsCacheDao.getByTrackKey(trackKey)
                }.getOrNull()
                if (cached != null && (!cached.syncedLyrics.isNullOrBlank() || !cached.plainLyrics.isNullOrBlank())) {
                    return@withContext LyricsState.Found(
                        LyricsData(
                            songId = song.id,
                            plainLyrics = cached.plainLyrics,
                            syncedLines = LrcParser.parse(cached.syncedLyrics),
                            source = cached.source,
                        ),
                    )
                }
            }

            // 2. Check companion local `.lrc` file beside the audio file
            val localLrc = runCatching { readCompanionLrc(song) }.getOrNull()
            if (!localLrc.isNullOrBlank()) {
                val lines = LrcParser.parse(localLrc)
                runCatching {
                    lyricsCacheDao.upsert(
                        CachedLyricsEntity(
                            songId = song.id,
                            trackKey = trackKey,
                            plainLyrics = if (lines.isEmpty()) localLrc else null,
                            syncedLyrics = if (lines.isNotEmpty()) localLrc else null,
                            source = "local",
                        ),
                    )
                }
                return@withContext LyricsState.Found(
                    LyricsData(
                        songId = song.id,
                        plainLyrics = if (lines.isEmpty()) localLrc else null,
                        syncedLines = lines,
                        source = "local",
                    ),
                )
            }

            // 3. Fetch from keyless LRCLIB API
            val durationSec = (song.durationMs / 1000L).toInt().coerceAtLeast(0)
            val result = runCatching {
                lrclibClient.fetchLyrics(
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationSec = durationSec,
                )
            }

            result.fold(
                onSuccess = { dto ->
                    if (dto == null || (dto.syncedLyrics.isNullOrBlank() && dto.plainLyrics.isNullOrBlank())) {
                        LyricsState.NotFound
                    } else {
                        runCatching {
                            lyricsCacheDao.upsert(
                                CachedLyricsEntity(
                                    songId = song.id,
                                    trackKey = trackKey,
                                    plainLyrics = dto.plainLyrics,
                                    syncedLyrics = dto.syncedLyrics,
                                    source = "lrclib",
                                ),
                            )
                        }
                        LyricsState.Found(
                            LyricsData(
                                songId = song.id,
                                plainLyrics = dto.plainLyrics,
                                syncedLines = LrcParser.parse(dto.syncedLyrics),
                                source = "lrclib",
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    val message = when (error) {
                        is UnknownHostException -> "You're offline. Cached lyrics still work without internet."
                        else -> "Could not load lyrics right now. Check your connection and retry."
                    }
                    LyricsState.OfflineError(message)
                },
            )
        }

    override fun observeCachedLyricsCount(): Flow<Int> = lyricsCacheDao.observeCachedCount()

    override suspend fun clearCachedLyrics() = withContext(Dispatchers.IO) {
        runCatching { lyricsCacheDao.clearAll() }
        Unit
    }

    private fun buildTrackKey(song: Song): String =
        "${song.artist.trim().lowercase()}|${song.title.trim().lowercase()}"

    private fun readCompanionLrc(song: Song): String? {
        val contentUri = runCatching { Uri.parse(song.contentUri) }.getOrNull() ?: return null
        @Suppress("DEPRECATION")
        val filePath = context.contentResolver.query(
            contentUri,
            arrayOf(MediaStore.Audio.Media.DATA),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                @Suppress("DEPRECATION")
                val idx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                if (idx >= 0 && !cursor.isNull(idx)) cursor.getString(idx) else null
            } else {
                null
            }
        } ?: return null

        val audioFile = File(filePath)
        val lrcFile = File(audioFile.parentFile ?: return null, "${audioFile.nameWithoutExtension}.lrc")
        if (!lrcFile.exists() || !lrcFile.canRead() || lrcFile.length() > 512_000L) return null
        return lrcFile.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
    }
}
