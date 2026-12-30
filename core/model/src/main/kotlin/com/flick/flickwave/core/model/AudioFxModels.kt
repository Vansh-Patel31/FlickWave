package com.flick.flickwave.core.model

data class AudioFxState(
    val isSupported: Boolean = false,
    val isAttached: Boolean = false,
    val enabled: Boolean = false,
    val minBandLevelMb: Short = -1500,
    val maxBandLevelMb: Short = 1500,
    val centerFreqHz: List<Int> = emptyList(),
    val bandLevelsMb: List<Short> = emptyList(),
    val presetNames: List<String> = emptyList(),
    val selectedPreset: String = "Flat",
    val bassBoostStrength: Int = 0,
    val bassBoostSupported: Boolean = false,
)

enum class SleepTimerOption(val label: String, val durationMs: Long?) {
    OFF("Off", null),
    MIN_15("15 min", 15L * 60_000L),
    MIN_30("30 min", 30L * 60_000L),
    MIN_45("45 min", 45L * 60_000L),
    MIN_60("60 min", 60L * 60_000L),
    END_OF_TRACK("End of Track", null),
}
