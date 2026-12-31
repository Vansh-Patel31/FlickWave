package com.flick.flickwave.core.model

/**
 * Pure domain representation of a local audio track indexed from Android MediaStore.
 */
data class Song(
    val id: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val albumArtUri: String,
    val durationMs: Long,
    val trackNumber: Int = 0,
    val year: Int = 0,
    val sizeBytes: Long = 0L,
    val mimeType: String = "",
    val formatLabel: String = "",
    val folderPath: String = "",
    val folderName: String = "",
    val dateAddedSec: Long = 0L,
    val dateModifiedSec: Long = 0L,
    val isFavorite: Boolean = false,
)

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val artUri: String,
    val songCount: Int,
    val year: Int = 0,
)

data class Artist(
    val id: Long,
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val artUri: String = "",
)

data class Folder(
    val path: String,
    val name: String,
    val songCount: Int,
    val artUri: String = "",
)

data class Playlist(
    val id: Long,
    val name: String,
    val description: String = "",
    val songCount: Int = 0,
    val coverArtUri: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

enum class LibrarySortOrder {
    TITLE_ASC,
    TITLE_DESC,
    ARTIST_ASC,
    ALBUM_ASC,
    DATE_ADDED_DESC,
    DURATION_DESC,
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

sealed interface ScanState {
    data object Idle : ScanState
    data object Scanning : ScanState
    data class Ready(val songCount: Int, val lastScannedAtMs: Long) : ScanState
    data class Error(val message: String) : ScanState
}
