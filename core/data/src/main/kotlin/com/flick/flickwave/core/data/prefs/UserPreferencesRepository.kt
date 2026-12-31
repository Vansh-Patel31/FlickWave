package com.flick.flickwave.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.flick.flickwave.core.model.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.flickWaveDataStore: DataStore<Preferences> by preferencesDataStore(name = "flickwave_prefs")

data class UserPreferences(
    val excludedFolders: Set<String> = emptySet(),
    val minTrackDurationSec: Int = DEFAULT_MIN_DURATION_SEC,
    val filterCallRecordings: Boolean = true,
    val glassyPlayerTheme: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val blurIntensity: Float = 0.75f,
    val gaplessPlayback: Boolean = true,
    val stopOnSwipeAway: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPresetName: String = "Flat",
    val eqBandLevelsMb: List<Short> = emptyList(),
    val bassBoostStrength: Int = 0,
) {
    companion object {
        const val DEFAULT_MIN_DURATION_SEC = 30
    }
}

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val MIN_TRACK_DURATION_SEC = intPreferencesKey("min_track_duration_sec")
        val FILTER_CALL_RECORDINGS = booleanPreferencesKey("filter_call_recordings")
        val GLASSY_PLAYER_THEME = booleanPreferencesKey("glassy_player_theme")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val STOP_ON_SWIPE_AWAY = booleanPreferencesKey("stop_on_swipe_away")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val EQ_BAND_LEVELS_MB = stringPreferencesKey("eq_band_levels_mb")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
    }

    val preferences: Flow<UserPreferences> = context.flickWaveDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val rawBands = prefs[Keys.EQ_BAND_LEVELS_MB].orEmpty()
            val parsedBands = if (rawBands.isBlank()) {
                emptyList()
            } else {
                rawBands.split(",").mapNotNull { it.trim().toShortOrNull() }
            }
            UserPreferences(
                excludedFolders = prefs[Keys.EXCLUDED_FOLDERS].orEmpty(),
                minTrackDurationSec = prefs[Keys.MIN_TRACK_DURATION_SEC]
                    ?: UserPreferences.DEFAULT_MIN_DURATION_SEC,
                filterCallRecordings = prefs[Keys.FILTER_CALL_RECORDINGS] ?: true,
                glassyPlayerTheme = prefs[Keys.GLASSY_PLAYER_THEME] ?: true,
                themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                    runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
                } ?: AppThemeMode.DARK,
                blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 0.75f,
                gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
                stopOnSwipeAway = prefs[Keys.STOP_ON_SWIPE_AWAY] ?: true,
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
                eqPresetName = prefs[Keys.EQ_PRESET_NAME] ?: "Flat",
                eqBandLevelsMb = parsedBands,
                bassBoostStrength = prefs[Keys.BASS_BOOST_STRENGTH] ?: 0,
            )
        }

    suspend fun setExcludedFolders(folders: Set<String>) {
        context.flickWaveDataStore.edit { it[Keys.EXCLUDED_FOLDERS] = folders }
    }

    suspend fun toggleExcludedFolder(folderPath: String) {
        context.flickWaveDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_FOLDERS].orEmpty().toMutableSet()
            if (!current.add(folderPath)) {
                current.remove(folderPath)
            }
            prefs[Keys.EXCLUDED_FOLDERS] = current
        }
    }

    suspend fun setMinTrackDurationSec(seconds: Int) {
        context.flickWaveDataStore.edit { it[Keys.MIN_TRACK_DURATION_SEC] = seconds.coerceAtLeast(0) }
    }

    suspend fun setFilterCallRecordings(enabled: Boolean) {
        context.flickWaveDataStore.edit { it[Keys.FILTER_CALL_RECORDINGS] = enabled }
    }

    suspend fun setGlassyPlayerTheme(enabled: Boolean) {
        context.flickWaveDataStore.edit { it[Keys.GLASSY_PLAYER_THEME] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.flickWaveDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBlurIntensity(intensity: Float) {
        context.flickWaveDataStore.edit { it[Keys.BLUR_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.flickWaveDataStore.edit { it[Keys.GAPLESS_PLAYBACK] = enabled }
    }

    suspend fun setStopOnSwipeAway(enabled: Boolean) {
        context.flickWaveDataStore.edit { it[Keys.STOP_ON_SWIPE_AWAY] = enabled }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.flickWaveDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setEqPreset(name: String) {
        context.flickWaveDataStore.edit { it[Keys.EQ_PRESET_NAME] = name }
    }

    suspend fun setEqBandLevels(levelsMb: List<Short>) {
        context.flickWaveDataStore.edit {
            it[Keys.EQ_BAND_LEVELS_MB] = levelsMb.joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.flickWaveDataStore.edit { it[Keys.BASS_BOOST_STRENGTH] = strength.coerceIn(0, 1000) }
    }
}
