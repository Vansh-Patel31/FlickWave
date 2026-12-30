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
import com.flick.flickwave.core.model.Folder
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

data class MediaScanResult(
    val songs: List<Song>,
    val allFolders: List<Folder>,
)

/**
 * OnePlus-style Smart Audio Scanner for Android MediaStore.
 * - Strictly requires IS_MUSIC != 0 and rejects ringtones, alarms, notifications & podcasts
 * - Configurable minimum track duration (default 30s)
 * - Default blacklist for call recordings, voice notes, WhatsApp/Telegram audio & system folders
 * - Non-aggressive filename & minimum-size (<100 KB) heuristics for obvious non-music clips
 * - Preserves full Phase 2 safety guards (getColumnIndex, isNull, deduplication, runCatching observer)
 */
@Singleton
class MediaStoreAudioScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val contentResolver: ContentResolver = context.contentResolver

    suspend fun scanSongs(
        excludedFolders: Set<String> = emptySet(),
        minDurationMs: Long = DEFAULT_MIN_DURATION_MS,
        filterCallRecordings: Boolean = true,
    ): MediaScanResult = withContext(Dispatchers.IO) {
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
            add(MediaStore.Audio.Media.IS_MUSIC)
            add(MediaStore.Audio.Media.IS_RINGTONE)
            add(MediaStore.Audio.Media.IS_ALARM)
            add(MediaStore.Audio.Media.IS_NOTIFICATION)
            add(MediaStore.Audio.Media.IS_PODCAST)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }.toTypedArray()

        val safeMinDuration = minDurationMs.coerceAtLeast(0L)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(safeMinDuration.toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val results = mutableListOf<Song>()
        val folderAccum = linkedMapOf<String, MutableList<String>>()
        val folderNames = mutableMapOf<String, String>()
        val seenIds = HashSet<Long>()
        val normalizedExcluded = excludedFolders.map { normalizeFolderPath(it).lowercase(Locale.ROOT) }.toSet()

        contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            if (idCol < 0) return@withContext MediaScanResult(emptyList(), emptyList())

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
            val isMusicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
            val isRingtoneCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
            val isAlarmCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
            val isNotificationCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
            val isPodcastCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }
            @Suppress("DEPRECATION")
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                val id = cursor.safeLong(idCol)
                if (id <= 0L || !seenIds.add(id)) continue

                // 1. Strict MediaStore non-music flag exclusion
                if (isMusicCol >= 0 && cursor.safeInt(isMusicCol) == 0) continue
                if (isRingtoneCol >= 0 && cursor.safeInt(isRingtoneCol) != 0) continue
                if (isAlarmCol >= 0 && cursor.safeInt(isAlarmCol) != 0) continue
                if (isNotificationCol >= 0 && cursor.safeInt(isNotificationCol) != 0) continue
                if (isPodcastCol >= 0 && cursor.safeInt(isPodcastCol) != 0) continue

                val mimeType = cursor.safeString(mimeCol).lowercase(Locale.ROOT)
                val displayName = cursor.safeString(displayNameCol)
                val extension = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val formatLabel = resolveSupportedFormat(mimeType, extension) ?: continue

                val relPath = cursor.safeString(relPathCol)
                val dataPath = cursor.safeString(dataCol)
                val rawParent = when {
                    relPath.isNotBlank() -> relPath
                    dataPath.isNotBlank() -> runCatching { File(dataPath).parent.orEmpty() }.getOrDefault("")
                    else -> ""
                }
                val folderPath = normalizeFolderPath(rawParent)
                val folderName = folderPath.trimEnd('/').substringAfterLast('/').ifEmpty { "Internal Storage" }
                val combinedPathLower = "${relPath.replace('\\', '/')}/${dataPath.replace('\\', '/')}".lowercase(Locale.ROOT)

                // 2. Smart folder blacklist & filename/size heuristics
                if (filterCallRecordings) {
                    if (AudioFilterRules.isBlacklistedPath(combinedPathLower)) continue

                    val sizeBytes = cursor.safeLong(sizeCol)
                    if (sizeBytes in 1L until AudioFilterRules.MIN_MUSIC_SIZE_BYTES) continue

                    val fileBaseName = displayName.substringBeforeLast('.').trim()
                    if (AudioFilterRules.isCallOrVoiceFilename(fileBaseName)) continue
                }

                val albumId = cursor.safeLong(albumIdCol)
                val albumArtUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString()
                } else {
                    ""
                }

                // Track every valid music folder (even if user-excluded) so users can unhide later
                val folderKey = folderPath.lowercase(Locale.ROOT)
                folderNames.putIfAbsent(folderKey, folderName)
                folderAccum.getOrPut(folderKey) { mutableListOf() }.add(albumArtUri)

                // 3. Respect user-excluded folders
                if (folderKey in normalizedExcluded) continue

                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id,
                )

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
                        folderName = folderName,
                        dateAddedSec = cursor.safeLong(dateAddedCol),
                        dateModifiedSec = cursor.safeLong(dateModifiedCol),
                    ),
                )
            }
        }

        val allFolders = folderAccum.map { (pathLower, arts) ->
            val originalPath = results.firstOrNull { it.folderPath.lowercase(Locale.ROOT) == pathLower }?.folderPath
                ?: excludedFolders.firstOrNull { normalizeFolderPath(it).lowercase(Locale.ROOT) == pathLower }
                    ?.let(::normalizeFolderPath)
                ?: pathLower
            Folder(
                path = originalPath,
                name = folderNames[pathLower].orEmpty().ifEmpty { "Internal Storage" },
                songCount = arts.size,
                artUri = arts.firstOrNull { it.isNotBlank() }.orEmpty(),
            )
        }.sortedBy { it.name.lowercase(Locale.ROOT) }

        MediaScanResult(songs = results, allFolders = allFolders)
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

    private fun isBlacklistedPath(lowerPath: String): Boolean =
        DEFAULT_BLACKLISTED_PATHS.any { blocked -> lowerPath.contains(blocked) }

    private fun isCallOrVoiceFilename(baseName: String): Boolean {
        val candidate = baseName.trim()
        if (candidate.isEmpty()) return false
        return NON_MUSIC_FILENAME_REGEXES.any { regex -> regex.matches(candidate) }
    }

    private fun Cursor.safeString(columnIndex: Int): String =
        if (columnIndex >= 0 && !isNull(columnIndex)) getString(columnIndex).orEmpty() else ""

    private fun Cursor.safeLong(columnIndex: Int): Long =
        if (columnIndex >= 0 && !isNull(columnIndex)) getLong(columnIndex) else 0L

    private fun Cursor.safeInt(columnIndex: Int): Int =
        if (columnIndex >= 0 && !isNull(columnIndex)) getInt(columnIndex) else 0

    private fun resolveSupportedFormat(mimeType: String, extension: String): String? =
        EXTENSION_FORMAT_MAP[extension] ?: MIME_FORMAT_MAP[mimeType]

    private fun normalizeFolderPath(raw: String): String {
        val normalized = raw.replace('\\', '/').trim()
        if (normalized.isEmpty()) return "Internal Storage/"
        return if (normalized.endsWith("/")) normalized else "$normalized/"
    }

    companion object {
        const val DEFAULT_MIN_DURATION_MS = 30_000L
        private const val MIN_MUSIC_SIZE_BYTES = 102_400L // 100 KB
        private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")

        // Case-insensitive path substrings matching OnePlus-style clean music filtering
        private val DEFAULT_BLACKLISTED_PATHS = listOf(
            // Call & Voice Recordings
            "call recordings",
            "call_rec",
            "callrecording",
            "callrecord",
            "call rec",
            "sound_recorder",
            "voice recorder",
            "voicerecord",
            "standard recordings",
            "phone_record",
            "recordings/call",
            "recordings/voice",
            "record/call",
            "audio/call",
            // Messaging & Voice Notes
            "whatsapp voice notes",
            "whatsapp audio",
            "whatsapp/media",
            "telegram audio",
            "voice notes",
            // System / Non-Music
            "ringtones",
            "notifications",
            "alarms",
            "system/media",
            "android/data",
            "android/media",
        )

        private val NON_MUSIC_FILENAME_REGEXES = listOf(
            Regex("^call[_@\\-\\s].*", RegexOption.IGNORE_CASE),
            Regex("^rec[_\\-]\\d{6,}.*", RegexOption.IGNORE_CASE),
            Regex("^ptt-\\d{8}-.*", RegexOption.IGNORE_CASE),
            Regex("^aud-\\d{8}-.*", RegexOption.IGNORE_CASE),
        )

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
