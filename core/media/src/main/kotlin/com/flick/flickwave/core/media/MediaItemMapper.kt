package com.flick.flickwave.core.media

import android.net.Uri
import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.flick.flickwave.core.model.Song

object MediaItemMapper {
    private const val EXTRA_SONG_ID = "fw_song_id"
    private const val EXTRA_ARTIST_ID = "fw_artist_id"
    private const val EXTRA_ALBUM_ID = "fw_album_id"
    private const val EXTRA_DURATION_MS = "fw_duration_ms"
    private const val EXTRA_FORMAT_LABEL = "fw_format_label"
    private const val EXTRA_FOLDER_PATH = "fw_folder_path"
    private const val EXTRA_FOLDER_NAME = "fw_folder_name"
    private const val EXTRA_IS_FAVORITE = "fw_is_favorite"
    private const val EXTRA_ART_URI = "fw_art_uri"

    fun toMediaItem(song: Song): MediaItem {
        val extras = Bundle().apply {
            putLong(EXTRA_SONG_ID, song.id)
            putLong(EXTRA_ARTIST_ID, song.artistId)
            putLong(EXTRA_ALBUM_ID, song.albumId)
            putLong(EXTRA_DURATION_MS, song.durationMs)
            putString(EXTRA_FORMAT_LABEL, song.formatLabel)
            putString(EXTRA_FOLDER_PATH, song.folderPath)
            putString(EXTRA_FOLDER_NAME, song.folderName)
            putBoolean(EXTRA_IS_FAVORITE, song.isFavorite)
            putString(EXTRA_ART_URI, song.albumArtUri)
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setArtworkUri(song.albumArtUri.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .setDurationMs(song.durationMs.takeIf { it > 0L })
            .setIsPlayable(true)
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.contentUri.toUri())
            .setMediaMetadata(metadata)
            .build()
    }

    fun toSong(item: MediaItem): Song? {
        val meta = item.mediaMetadata
        val extras = meta.extras
        val songId = extras?.getLong(EXTRA_SONG_ID, -1L)?.takeIf { it > 0L }
            ?: item.mediaId.toLongOrNull()
            ?: return null

        val artUri = extras?.getString(EXTRA_ART_URI)
            ?: meta.artworkUri?.toString().orEmpty()

        return Song(
            id = songId,
            contentUri = item.localConfiguration?.uri?.toString().orEmpty(),
            title = meta.title?.toString().orEmpty().ifEmpty { "Unknown Track" },
            artist = meta.artist?.toString().orEmpty().ifEmpty { "Unknown Artist" },
            artistId = extras?.getLong(EXTRA_ARTIST_ID, 0L) ?: 0L,
            album = meta.albumTitle?.toString().orEmpty().ifEmpty { "Unknown Album" },
            albumId = extras?.getLong(EXTRA_ALBUM_ID, 0L) ?: 0L,
            albumArtUri = artUri,
            durationMs = extras?.getLong(EXTRA_DURATION_MS, 0L) ?: (meta.durationMs ?: 0L),
            formatLabel = extras?.getString(EXTRA_FORMAT_LABEL).orEmpty(),
            folderPath = extras?.getString(EXTRA_FOLDER_PATH).orEmpty(),
            folderName = extras?.getString(EXTRA_FOLDER_NAME).orEmpty(),
            isFavorite = extras?.getBoolean(EXTRA_IS_FAVORITE, false) ?: false,
        )
    }
}
