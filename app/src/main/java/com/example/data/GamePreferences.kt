package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ShipSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.pulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_game_prefs")

data class GamePrefsState(
    val bestScore: Int = 0,
    val bestWave: Int = 1,
    val totalRuns: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val selectedSkin: ShipSkin = ShipSkin.AZURE
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = intPreferencesKey("best_score")
        val BEST_WAVE = intPreferencesKey("best_wave")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SELECTED_SKIN = stringPreferencesKey("selected_skin")
    }

    val state: Flow<GamePrefsState> = context.pulseDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            GamePrefsState(
                bestScore = prefs[Keys.BEST_SCORE] ?: 0,
                bestWave = prefs[Keys.BEST_WAVE] ?: 1,
                totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                selectedSkin = ShipSkin.fromId(prefs[Keys.SELECTED_SKIN] ?: ShipSkin.AZURE.id)
            )
        }

    suspend fun updateBestProgress(score: Int, wave: Int) {
        try {
            context.pulseDataStore.edit { prefs ->
                val currentBest = prefs[Keys.BEST_SCORE] ?: 0
                val currentBestWave = prefs[Keys.BEST_WAVE] ?: 1
                if (score > currentBest) {
                    prefs[Keys.BEST_SCORE] = score
                }
                if (wave > currentBestWave) {
                    prefs[Keys.BEST_WAVE] = wave
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun recordRunResult(score: Int, wave: Int): Boolean {
        var isNewRecord = false
        try {
            context.pulseDataStore.edit { prefs ->
                val currentBest = prefs[Keys.BEST_SCORE] ?: 0
                val currentBestWave = prefs[Keys.BEST_WAVE] ?: 1
                val currentRuns = prefs[Keys.TOTAL_RUNS] ?: 0
                if (score > currentBest) {
                    prefs[Keys.BEST_SCORE] = score
                    isNewRecord = true
                }
                if (wave > currentBestWave) {
                    prefs[Keys.BEST_WAVE] = wave
                }
                prefs[Keys.TOTAL_RUNS] = currentRuns + 1
            }
        } catch (_: Exception) {
        }
        return isNewRecord
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setSelectedSkin(skin: ShipSkin) {
        context.pulseDataStore.edit { it[Keys.SELECTED_SKIN] = skin.id }
    }
}
