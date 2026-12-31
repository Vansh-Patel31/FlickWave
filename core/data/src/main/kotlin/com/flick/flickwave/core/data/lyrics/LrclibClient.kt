package com.flick.flickwave.core.data.lyrics

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Serializable
data class LrclibTrackDto(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

/**
 * Keyless, free public LRCLIB API client (https://lrclib.net).
 * Zero API keys, zero accounts, zero telemetry.
 */
@Singleton
class LrclibClient @Inject constructor(
    private val httpClient: HttpClient,
) {
    suspend fun fetchLyrics(
        title: String,
        artist: String,
        album: String,
        durationSec: Int,
    ): LrclibTrackDto? {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim().takeUnless { it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
        val cleanAlbum = album.trim().takeUnless { it.equals("Unknown Album", ignoreCase = true) }.orEmpty()

        // 1. Primary exact match endpoint
        val exactResponse = httpClient.get("$BASE_URL/api/get") {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("track_name", cleanTitle)
            if (cleanArtist.isNotBlank()) parameter("artist_name", cleanArtist)
            if (cleanAlbum.isNotBlank()) parameter("album_name", cleanAlbum)
            if (durationSec > 0) parameter("duration", durationSec)
        }

        if (exactResponse.status == HttpStatusCode.OK) {
            val dto = runCatching { exactResponse.body<LrclibTrackDto>() }.getOrNull()
            if (dto != null && (!dto.syncedLyrics.isNullOrBlank() || !dto.plainLyrics.isNullOrBlank())) {
                return dto
            }
        }

        // 2. Fallback search endpoint (picks closest duration match within ±5 seconds)
        val query = listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return null

        val searchResponse = httpClient.get("$BASE_URL/api/search") {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("q", query)
        }

        if (searchResponse.status != HttpStatusCode.OK) return null
        val candidates = runCatching { searchResponse.body<List<LrclibTrackDto>>() }.getOrDefault(emptyList())
        if (candidates.isEmpty()) return null

        val withLyrics = candidates.filter {
            !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank()
        }
        if (withLyrics.isEmpty()) return null

        val matchingDuration = if (durationSec > 0) {
            withLyrics.filter { candidate ->
                val d = candidate.duration
                d != null && abs(d - durationSec) <= DURATION_TOLERANCE_SEC
            }
        } else {
            withLyrics
        }

        val pool = matchingDuration.ifEmpty { withLyrics }
        return pool.firstOrNull { !it.syncedLyrics.isNullOrBlank() } ?: pool.firstOrNull()
    }

    companion object {
        private const val BASE_URL = "https://lrclib.net"
        private const val USER_AGENT = "FlickWave/2.6.3 (https://github.com/Vansh-Patel31/FlickWave)"
        private const val DURATION_TOLERANCE_SEC = 5.0
    }
}
