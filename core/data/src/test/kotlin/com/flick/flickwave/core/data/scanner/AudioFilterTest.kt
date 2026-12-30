package com.flick.flickwave.core.data.scanner

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFilterTest {

    @Test
    fun `blocks call recording and voice recorder folders`() {
        assertFalse(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Recordings/Call Recordings/",
                displayName = "mom_talk.m4a",
                durationMs = 120_000L,
                sizeBytes = 2_000_000L,
            ),
        )
        assertFalse(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "/storage/emulated/0/Music/Sound_Recorder/",
                displayName = "meeting.mp3",
                durationMs = 180_000L,
                sizeBytes = 3_000_000L,
            ),
        )
    }

    @Test
    fun `blocks whatsapp and telegram voice notes`() {
        assertFalse(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/",
                displayName = "voice.opus",
                durationMs = 45_000L,
                sizeBytes = 400_000L,
            ),
        )
        assertFalse(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Download/Telegram Audio/",
                displayName = "note.ogg",
                durationMs = 60_000L,
                sizeBytes = 500_000L,
            ),
        )
    }

    @Test
    fun `blocks call and voice note filename patterns and tiny clips`() {
        assertTrue(AudioFilterRules.isCallOrVoiceFilename("CALL_20261230_1400"))
        assertTrue(AudioFilterRules.isCallOrVoiceFilename("Call@+919876543210"))
        assertTrue(AudioFilterRules.isCallOrVoiceFilename("REC_20261230"))
        assertTrue(AudioFilterRules.isCallOrVoiceFilename("PTT-20261230-WA0001"))
        assertTrue(AudioFilterRules.isCallOrVoiceFilename("AUD-20261230-WA0004"))

        // Under 100 KB rejected when size > 0
        assertFalse(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Music/",
                displayName = "tiny_clip.mp3",
                durationMs = 40_000L,
                sizeBytes = 50_000L,
            ),
        )
        // Under 30s default minimum rejected
        assertFalse(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Music/",
                displayName = "short_intro.mp3",
                durationMs = 18_000L,
                sizeBytes = 900_000L,
            ),
        )
    }

    @Test
    fun `keeps legitimate Music and Download tracks`() {
        assertTrue(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Music/Pink Floyd/",
                displayName = "01 - Time.flac",
                durationMs = 413_000L,
                sizeBytes = 42_000_000L,
            ),
        )
        assertTrue(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Download/",
                displayName = "Calling All Angels.mp3",
                durationMs = 240_000L,
                sizeBytes = 6_200_000L,
            ),
        )
        assertTrue(
            AudioFilterRules.shouldKeepTrack(
                combinedPath = "Music/",
                displayName = "Reckoner.m4a",
                durationMs = 290_000L,
                sizeBytes = 8_500_000L,
            ),
        )
    }
}
