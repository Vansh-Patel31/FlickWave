package com.flick.flickwave.core.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.media3.common.C
import com.flick.flickwave.core.data.prefs.UserPreferencesRepository
import com.flick.flickwave.core.model.AudioFxState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware AudioFX DSP controller binding Android Equalizer (5-band + presets) and BassBoost
 * dynamically to ExoPlayer's active audioSessionId.
 * Every AudioEffect call is safely guarded via runCatching so unsupported devices never crash.
 */
@Singleton
class AudioFxController @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private val _state = MutableStateFlow(
        AudioFxState(presetNames = FALLBACK_PRESETS.keys.toList()),
    )
    val state: StateFlow<AudioFxState> = _state.asStateFlow()

    init {
        scope.launch {
            runCatching { preferencesRepository.preferences.first() }
                .onSuccess { prefs ->
                    _state.update {
                        it.copy(
                            enabled = prefs.eqEnabled,
                            selectedPreset = prefs.eqPresetName,
                            bandLevelsMb = prefs.eqBandLevelsMb,
                            bassBoostStrength = prefs.bassBoostStrength,
                        )
                    }
                }
        }
    }

    fun attachToSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        if (sessionId == currentSessionId && (equalizer != null || bassBoost != null)) return

        releaseEffects()
        currentSessionId = sessionId

        val eq = runCatching { Equalizer(0, sessionId) }.getOrNull()
        val bb = runCatching { BassBoost(0, sessionId) }.getOrNull()
        equalizer = eq
        bassBoost = bb

        val current = _state.value
        if (eq != null) {
            runCatching {
                val range = eq.bandLevelRange
                val minLevel = range[0]
                val maxLevel = range[1]
                val numBands = eq.numberOfBands.toInt()
                val centerFreqs = (0 until numBands).map { band ->
                    eq.getCenterFreq(band.toShort()) / 1000 // milliHz -> Hz
                }

                val hardwarePresets = (0 until eq.numberOfPresets.toInt()).mapNotNull { idx ->
                    runCatching { eq.getPresetName(idx.toShort()) }.getOrNull()
                }.filter { it.isNotBlank() }

                val presets = if (hardwarePresets.isNotEmpty()) hardwarePresets else FALLBACK_PRESETS.keys.toList()
                val targetBands = when {
                    current.bandLevelsMb.size == numBands -> current.bandLevelsMb
                    else -> List(numBands) { band -> eq.getBandLevel(band.toShort()) }
                }

                targetBands.forEachIndexed { idx, level ->
                    eq.setBandLevel(idx.toShort(), level.coerceIn(minLevel, maxLevel))
                }
                eq.enabled = current.enabled

                _state.update {
                    it.copy(
                        isSupported = true,
                        isAttached = true,
                        minBandLevelMb = minLevel,
                        maxBandLevelMb = maxLevel,
                        centerFreqHz = centerFreqs,
                        bandLevelsMb = targetBands,
                        presetNames = presets,
                        selectedPreset = if (current.selectedPreset in presets) current.selectedPreset else "Custom",
                    )
                }
            }.onFailure {
                _state.update { it.copy(isSupported = false, isAttached = false) }
            }
        } else {
            _state.update { it.copy(isSupported = false, isAttached = false) }
        }

        if (bb != null) {
            runCatching {
                bb.setStrength(current.bassBoostStrength.coerceIn(0, 1000).toShort())
                bb.enabled = current.enabled && current.bassBoostStrength > 0
                _state.update { it.copy(bassBoostSupported = bb.strengthSupported) }
            }.onFailure {
                _state.update { it.copy(bassBoostSupported = false) }
            }
        } else {
            _state.update { it.copy(bassBoostSupported = false) }
        }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoostStrength > 0 }
        _state.update { it.copy(enabled = enabled) }
        scope.launch { preferencesRepository.setEqEnabled(enabled) }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        val current = _state.value
        val clamped = levelMb.coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
        runCatching { equalizer?.setBandLevel(bandIndex.toShort(), clamped) }

        val updated = current.bandLevelsMb.toMutableList()
        if (bandIndex in updated.indices) {
            updated[bandIndex] = clamped
        }
        _state.update {
            it.copy(
                bandLevelsMb = updated,
                selectedPreset = "Custom",
            )
        }
        scope.launch {
            preferencesRepository.setEqPreset("Custom")
            preferencesRepository.setEqBandLevels(updated)
        }
    }

    fun selectPreset(presetName: String) {
        val eq = equalizer
        val current = _state.value

        var newLevels: List<Short> = current.bandLevelsMb
        if (eq != null) {
            val hwIndex = (0 until runCatching { eq.numberOfPresets.toInt() }.getOrDefault(0))
                .firstOrNull { idx ->
                    runCatching { eq.getPresetName(idx.toShort()) }.getOrNull()
                        .equals(presetName, ignoreCase = true)
                }

            if (hwIndex != null) {
                runCatching {
                    eq.usePreset(hwIndex.toShort())
                    newLevels = (0 until eq.numberOfBands.toInt()).map { band ->
                        eq.getBandLevel(band.toShort())
                    }
                }
            } else {
                val fallbackCurve = FALLBACK_PRESETS[presetName] ?: FALLBACK_PRESETS["Flat"].orEmpty()
                val bandCount = current.bandLevelsMb.size.ifZero(fallbackCurve.size)
                newLevels = List(bandCount) { idx ->
                    val raw = fallbackCurve.getOrElse(idx) { 0 }
                    raw.toShort().coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
                }
                newLevels.forEachIndexed { idx, level ->
                    runCatching { eq.setBandLevel(idx.toShort(), level) }
                }
            }
        }

        _state.update {
            it.copy(
                selectedPreset = presetName,
                bandLevelsMb = newLevels,
            )
        }
        scope.launch {
            preferencesRepository.setEqPreset(presetName)
            preferencesRepository.setEqBandLevels(newLevels)
        }
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(clamped.toShort())
            bassBoost?.enabled = _state.value.enabled && clamped > 0
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
        scope.launch { preferencesRepository.setBassBoostStrength(clamped) }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
        _state.update { it.copy(isAttached = false) }
    }

    private fun Int.ifZero(fallback: Int): Int = if (this == 0) fallback else this

    companion object {
        // Fallback 5-band curves in milliBels (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz)
        private val FALLBACK_PRESETS: Map<String, List<Int>> = linkedMapOf(
            "Flat" to listOf(0, 0, 0, 0, 0),
            "Bass Boost" to listOf(650, 450, 100, 0, 50),
            "Vocal" to listOf(-150, 50, 450, 350, 100),
            "Rock" to listOf(450, 250, -100, 300, 500),
            "Pop" to listOf(-100, 200, 450, 250, -50),
            "Electronic" to listOf(550, 300, -50, 250, 550),
        )
    }
}
