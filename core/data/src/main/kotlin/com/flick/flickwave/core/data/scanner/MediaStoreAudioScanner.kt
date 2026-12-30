package com.flick.flickwave.core.data.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.flick.flickwave.core.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Queries Android MediaStore for local music files.
 * - Supported formats: MP3, FLAC, WAV, AAC, M4A, OGG, OPUS
 * - Automatically ignores short audio clips / notification sounds (< 15 seconds)
 * - Uses defensive column lookups and deduplicates by ID to avoid OEM MediaStore crashes.
 */
@Singleton
class MediaStoreAudioScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val contentResolver: ContentResolver = context.contentResolver

    suspend fun scanSongs(excludedFolders: Set<String> = emptySet()): List<Song> = withContext(Dispatchers.IO) {
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ARTIST_ID)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val results = mutableListOf<Song>()
        val seenIds = HashSet<Long>()
        val normalizedExcluded = excludedFolders.map { normalizeFolderPath(it) }.toSet()

        contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            if (idCol < 0) return@withContext emptyList()

            val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val artistIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST_ID)
            val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val dateModifiedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
            val folderCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            }

            while (cursor.moveToNext()) {
                val id = cursor.safeLong(idCol)
                if (id <= 0L || !seenIds.add(id)) continue

                val mimeType = cursor.safeString(mimeCol).lowercase(Locale.ROOT)
                val displayName = cursor.safeString(displayNameCol)
                val extension = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)

                val formatLabel = resolveSupportedFormat(mimeType, extension) ?: continue

                val rawPath = cursor.safeString(folderCol)
                val folderPath = normalizeFolderPath(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        rawPath
                    } else {
                        runCatching { File(rawPath).parent.orEmpty() }.getOrDefault("")
                    },
                )
                if (folderPath in normalizedExcluded) continue

                val albumId = cursor.safeLong(albumIdCol)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id,
                )
                val albumArtUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString()
                } else {
                    ""
                }

                val rawTitle = cursor.safeString(titleCol).trim()
                val title = rawTitle.ifEmpty {
                    displayName.substringBeforeLast('.').ifEmpty { "Unknown Track" }
                }
                val rawArtist = cursor.safeString(artistCol).trim()
                val artist = if (rawArtist.isEmpty() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Artist"
                } else {
                    rawArtist
                }
                val rawAlbum = cursor.safeString(albumCol).trim()
                val album = if (rawAlbum.isEmpty() || rawAlbum.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Album"
                } else {
                    rawAlbum
                }

                results.add(
                    Song(
                        id = id,
                        contentUri = contentUri.toString(),
                        title = title,
                        artist = artist,
                        artistId = cursor.safeLong(artistIdCol),
                        album = album,
                        albumId = albumId,
                        albumArtUri = albumArtUri,
                        durationMs = cursor.safeLong(durationCol),
                        trackNumber = cursor.safeInt(trackCol) % 1000,
                        year = cursor.safeInt(yearCol),
                        sizeBytes = cursor.safeLong(sizeCol),
                        mimeType = mimeType,
                        formatLabel = formatLabel,
                        folderPath = folderPath,
                        folderName = folderPath.trimEnd('/').substringAfterLast('/').ifEmpty { "Internal Storage" },
                        dateAddedSec = cursor.safeLong(dateAddedCol),
                        dateModifiedSec = cursor.safeLong(dateModifiedCol),
                    ),
                )
            }
        }

        results
    }

    /**
     * Emits whenever Android MediaStore updates audio entries.
     * Safely guarded against SecurityException if permission is revoked at runtime.
     */
    fun observeAudioChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val registered = runCatching {
            contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { contentResolver.unregisterContentObserver(observer) }
            }
        }
    }

    private fun Cursor.safeString(columnIndex: Int): String =
        if (columnIndex >= 0 && !isNull(columnIndex)) getString(columnIndex).orEmpty() else ""

    private fun Cursor.safeLong(columnIndex: Int): Long =
        if (columnIndex >= 0 && !isNull(columnIndex)) getLong(columnIndex) else 0L

    private fun Cursor.safeInt(columnIndex: Int): Int =
        if (columnIndex >= 0 && !isNull(columnIndex)) getInt(columnIndex) else 0

    private fun resolveSupportedFormat(mimeType: String, extension: String): String? {
        return EXTENSION_FORMAT_MAP[extension] ?: MIME_FORMAT_MAP[mimeType]
    }

    private fun normalizeFolderPath(raw: String): String {
        val normalized = raw.replace('\\', '/').trim()
        return if (normalized.endsWith("/")) normalized else "$normalized/"
    }

    companion object {
        const val MIN_DURATION_MS = 15_000L
        private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")

        private val EXTENSION_FORMAT_MAP = mapOf(
            "mp3" to "MP3",
            "flac" to "FLAC",
            "wav" to "WAV",
            "aac" to "AAC",
            "m4a" to "M4A",
            "ogg" to "OGG",
            "opus" to "OPUS",
        )

        private val MIME_FORMAT_MAP = mapOf(
            "audio/mpeg" to "MP3",
            "audio/mp3" to "MP3",
            "audio/flac" to "FLAC",
            "audio/x-flac" to "FLAC",
            "audio/wav" to "WAV",
            "audio/x-wav" to "WAV",
            "audio/wave" to "WAV",
            "audio/aac" to "AAC",
            "audio/aac-adts" to "AAC",
            "audio/mp4" to "M4A",
            "audio/m4a" to "M4A",
            "audio/x-m4a" to "M4A",
            "audio/ogg" to "OGG",
            "application/ogg" to "OGG",
            "audio/opus" to "OPUS",
            "audio/x-opus+ogg" to "OPUS",
        )
    }
}
