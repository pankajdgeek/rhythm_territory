package com.tarksh.rhythm_territory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarksh.rhythm_territory.audio.RhythmAudioEngine
import com.tarksh.rhythm_territory.engine.BeatGenerator
import com.tarksh.rhythm_territory.engine.GameSession
import com.tarksh.rhythm_territory.model.AppState
import com.tarksh.rhythm_territory.model.BeatMap
import com.tarksh.rhythm_territory.model.Ghost
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.persistence.StateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Top-level ViewModel for Rhythm Territory.
 *
 * Owns:
 *   - Screen navigation state (currentScreen)
 *   - Persisted AppState loaded from StateStore on init
 *   - In-progress GameState while a session is active
 *   - Delegates tap processing to GameSession
 */
class GameViewModel(
    private val stateStore: StateStore,
    val audioEngine: RhythmAudioEngine
) : ViewModel() {

    // ===== Navigation =====

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    fun navigate(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // ===== Persisted state =====

    private val _appState = MutableStateFlow(AppState())
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    // ===== In-session game state =====

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    /** Active GameSession; null when not playing. */
    private var activeSession: GameSession? = null

    // ===== Lifecycle =====

    init {
        loadState()
    }

    /** Persist current AppState to disk. Call from onStop / onDispose. */
    fun saveState() {
        stateStore.save(_appState.value)
    }

    /** Load AppState from disk; falls back to default if file is missing. */
    fun loadState() {
        val loaded = stateStore.load()
        if (loaded != null) {
            _appState.value = loaded
        }
    }

    // ===== Calibration =====

    /** Update the satisfaction rating for the most recent session record and persist. */
    fun updateSatisfactionRating(rating: Int) {
        val history = _appState.value.playHistory.toMutableList()
        if (history.isNotEmpty()) {
            history[history.lastIndex] = history.last().copy(satisfactionRating = rating)
            _appState.value = _appState.value.copy(playHistory = history)
            saveState()
        }
    }

    /** Store the measured latency offset returned from CalibrationScreen. */
    fun onCalibrationComplete(offsetMs: Long) {
        _appState.value = _appState.value.copy(calibrationOffsetMs = offsetMs)
        saveState()
        navigate(AppScreen.Home)
    }

    // ===== Session lifecycle =====

    /**
     * Start a new 60-second game session using today's daily beat.
     * Navigates to Gameplay after wiring up callbacks.
     */
    fun startSession() {
        val today = currentDateString()
        val beatMap: BeatMap = BeatGenerator.generate(today)
        val calibrationOffset = _appState.value.calibrationOffsetMs

        val session = GameSession(
            beatMap = beatMap,
            calibrationOffsetMs = calibrationOffset,
            scope = viewModelScope,
            onCheckpoint = { snapshot ->
                stateStore.save(snapshot)
            },
            onComplete = { record ->
                viewModelScope.launch {
                    val updated = _appState.value.copy(
                        lastPlayedDate = today,
                        streakCount = _appState.value.streakCount + 1,
                        playHistory = (_appState.value.playHistory + record).toMutableList()
                    )
                    _appState.value = updated
                    saveState()
                    _gameState.value = null
                    navigate(AppScreen.Results)
                }
            }
        )

        session.setAppState(_appState.value)
        activeSession = session

        // Seed initial GameState so UI can render immediately
        _gameState.value = GameState(
            elapsed = 0L,
            combo = 0,
            tapResults = emptyList(),
            currentBeat = beatMap,
            ghosts = emptyList()
        )

        audioEngine.initialize()
        audioEngine.scheduleBeats(beatMap.audioEvents, beatMap.bpm)
        session.start()

        navigate(AppScreen.Gameplay)
    }

    /**
     * Record a tap from the player at the given session-relative timestamp.
     */
    fun onTap(timeMs: Long) {
        val session = activeSession ?: return
        session.onTap(timeMs)

        // Refresh exposed GameState snapshot
        _gameState.value = _gameState.value?.copy(
            elapsed = timeMs,
            combo = session.getCombo(),
            tapResults = session.getTapResults()
        )
    }

    /**
     * Force-end the session early (e.g. user backs out).
     * Results are not recorded.
     */
    fun onSessionEnd() {
        audioEngine.stop()
        activeSession = null
        _gameState.value = null
        navigate(AppScreen.Home)
    }
}

// ===== Data classes =====

/**
 * Snapshot of live game data exposed to the UI during a session.
 */
data class GameState(
    val elapsed: Long,
    val combo: Int,
    val tapResults: List<TapResult>,
    val currentBeat: BeatMap,
    val ghosts: List<Ghost>
)

// ===== Platform expect =====

/** Returns the current date as an ISO-8601 string (e.g. "2026-03-17"). */
expect fun currentDateString(): String
