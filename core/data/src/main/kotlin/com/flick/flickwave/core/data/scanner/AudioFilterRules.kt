package com.flick.flickwave.core.data.scanner

/**
 * Pure Kotlin smart audio filtering rules (OnePlus-style clean music library).
 * Shared directly between [MediaStoreAudioScanner] and JVM unit tests.
 */
object AudioFilterRules {
    const val DEFAULT_MIN_DURATION_MS = 30_000L
    const val MIN_MUSIC_SIZE_BYTES = 102_400L // 100 KB

    // Case-insensitive path substrings matching OnePlus-style clean music filtering
    val DEFAULT_BLACKLISTED_PATHS: List<String> = listOf(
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

    fun isBlacklistedPath(rawPath: String): Boolean {
        val lowerPath = rawPath.replace('\\', '/').lowercase()
        return DEFAULT_BLACKLISTED_PATHS.any { blocked -> lowerPath.contains(blocked) }
    }

    fun isCallOrVoiceFilename(baseName: String): Boolean {
        val candidate = baseName.trim()
        if (candidate.isEmpty()) return false
        return NON_MUSIC_FILENAME_REGEXES.any { regex -> regex.matches(candidate) }
    }

    fun shouldKeepTrack(
        combinedPath: String,
        displayName: String,
        durationMs: Long,
        sizeBytes: Long,
        minDurationMs: Long = DEFAULT_MIN_DURATION_MS,
        filterCallRecordings: Boolean = true,
    ): Boolean {
        if (durationMs < minDurationMs.coerceAtLeast(0L)) return false
        if (!filterCallRecordings) return true

        if (isBlacklistedPath(combinedPath)) return false
        if (sizeBytes in 1L until MIN_MUSIC_SIZE_BYTES) return false

        val baseName = displayName.substringBeforeLast('.').trim()
        if (isCallOrVoiceFilename(baseName)) return false

        return true
    }
}
