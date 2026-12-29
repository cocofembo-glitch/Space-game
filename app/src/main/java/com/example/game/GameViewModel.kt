package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GamePreferencesRepository
import com.example.data.GamePrefsState
import com.example.ui.theme.ShipSkin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = GamePreferencesRepository(application)
    val soundEngine = SoundEngine(application)
    val engine = GameEngine(soundEngine)

    val prefs: StateFlow<GamePrefsState> = prefsRepo.state
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = GamePrefsState()
        )

    private val _hudState = MutableStateFlow(engine.snapshot())
    val hudState: StateFlow<GameHudSnapshot> = _hudState.asStateFlow()

    private val _frameTick = MutableStateFlow(0L)
    val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.collect { state ->
                soundEngine.soundEnabled = state.soundEnabled
                soundEngine.vibrationEnabled = state.vibrationEnabled
            }
        }
        engine.onProgressUpdate = { currentScore, currentWave ->
            if (currentScore > prefs.value.bestScore || currentWave > prefs.value.bestWave) {
                viewModelScope.launch {
                    prefsRepo.updateBestProgress(currentScore, currentWave)
                }
            }
        }
        engine.onGameOver = { finalScore, finalWave ->
            viewModelScope.launch {
                val isNew = prefsRepo.recordRunResult(finalScore, finalWave)
                engine.isNewRecord = isNew
                _hudState.value = engine.snapshot()
            }
        }
    }

    fun onFrame(dtSeconds: Float) {
        engine.step(dtSeconds)
        _frameTick.value = _frameTick.value + 1L
        val next = engine.snapshot()
        if (next != _hudState.value) {
            _hudState.value = next
        }
    }

    fun startNewRun() {
        engine.startNewRun()
        _hudState.value = engine.snapshot()
    }

    fun togglePause() {
        engine.togglePause()
        _hudState.value = engine.snapshot()
        if (engine.phase == GamePhase.PAUSED) {
            viewModelScope.launch { prefsRepo.updateBestProgress(engine.score, engine.wave) }
        }
    }

    fun pauseIfPlaying() {
        engine.pauseIfPlaying()
        _hudState.value = engine.snapshot()
        if (engine.score > 0 || engine.wave > 1) {
            viewModelScope.launch { prefsRepo.updateBestProgress(engine.score, engine.wave) }
        }
    }

    fun returnToMenu() {
        engine.returnToMenu()
        _hudState.value = engine.snapshot()
    }

    fun selectUpgrade(type: UpgradeType) {
        engine.applyUpgrade(type)
        _hudState.value = engine.snapshot()
    }

    fun triggerDash() {
        engine.triggerDash()
    }

    fun toggleSound() {
        val next = !prefs.value.soundEnabled
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(next)
            if (next) soundEngine.playButtonClick()
        }
    }

    fun toggleVibration() {
        val next = !prefs.value.vibrationEnabled
        viewModelScope.launch {
            prefsRepo.setVibrationEnabled(next)
            soundEngine.vibrationEnabled = next
            soundEngine.playButtonClick()
        }
    }

    fun selectSkin(skin: ShipSkin) {
        soundEngine.playButtonClick()
        viewModelScope.launch {
            prefsRepo.setSelectedSkin(skin)
        }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
