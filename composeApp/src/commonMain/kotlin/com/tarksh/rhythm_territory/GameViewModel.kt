package com.tarksh.rhythm_territory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarksh.rhythm_territory.audio.RhythmAudioEngine
import com.tarksh.rhythm_territory.engine.BeatGenerator
import com.tarksh.rhythm_territory.engine.GameSession
import com.tarksh.rhythm_territory.engine.GhostEngine
import com.tarksh.rhythm_territory.engine.TerritoryEngine
import com.tarksh.rhythm_territory.model.AppState
import com.tarksh.rhythm_territory.model.BeatMap
import com.tarksh.rhythm_territory.model.Ghost
import com.tarksh.rhythm_territory.model.HexCell
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.persistence.StateStore
import com.tarksh.rhythm_territory.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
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

    /** Coroutine that pushes elapsed time to _gameState every frame. */
    private var uiTickJob: Job? = null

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

    // ===== Daily gate logic =====

    /**
     * Returns true if the player has already played on the effective today.
     * Uses DateUtils.effectiveTodayString() so simulated mode is respected.
     */
    fun hasPlayedToday(): Boolean {
        val effectiveToday = DateUtils.effectiveTodayString(_appState.value)
        return _appState.value.lastPlayedDate == effectiveToday
    }

    /**
     * Returns true if the 7-day pack is complete (simulated mode: day offset >= 6).
     */
    fun isPackComplete(): Boolean {
        val state = _appState.value
        return state.simulatedDailyStartDate != null && state.simulatedDayOffset >= 6
    }

    /**
     * Returns the beat seed to use for the current day.
     *
     * - Simulated mode: BEAT_SEEDS[dayIdx] where dayIdx is clamped to [0, 6]
     * - Real mode: effectiveTodayString is used directly as seed (same behaviour as before)
     */
    fun currentBeatSeed(): String {
        val state = _appState.value
        val effectiveToday = DateUtils.effectiveTodayString(state)
        val startDate = state.simulatedDailyStartDate
        return if (startDate != null) {
            val rawIdx = DateUtils.daysBetween(startDate, effectiveToday).coerceIn(0, 6)
            BeatGenerator.BEAT_SEEDS[rawIdx]
        } else {
            effectiveToday
        }
    }

    /**
     * Called when the Play button is tapped on HomeScreen.
     *
     * - If the player already played today → navigate to DailyGate.
     * - Otherwise → start a new session.
     */
    fun onPlayTapped() {
        if (isPackComplete() || hasPlayedToday()) {
            navigate(AppScreen.DailyGate)
        } else {
            startSession()
        }
    }

    /**
     * Advance simulated day by 1, save, and navigate to Home.
     * Only valid when simulatedDailyStartDate is set.
     */
    fun advanceSimulatedDay() {
        val state = _appState.value
        if (state.simulatedDailyStartDate == null) return
        val newOffset = (state.simulatedDayOffset + 1).coerceAtMost(6)
        _appState.value = state.copy(simulatedDayOffset = newOffset)
        saveState()
        navigate(AppScreen.Home)
    }

    // ===== Session lifecycle =====

    /**
     * Start a new 60-second game session using today's daily beat.
     * Navigates to Gameplay after wiring up callbacks.
     */
    fun startSession() {
        val effectiveToday = DateUtils.effectiveTodayString(_appState.value)
        val seed = currentBeatSeed()
        val beatMap: BeatMap = BeatGenerator.generate(seed)
        val calibrationOffset = _appState.value.calibrationOffsetMs

        val dayIndex: Int? = _appState.value.simulatedDailyStartDate?.let { startDate ->
            DateUtils.daysBetween(startDate, effectiveToday).coerceIn(0, 6)
        }

        val session = GameSession(
            beatMap = beatMap,
            calibrationOffsetMs = calibrationOffset,
            scope = viewModelScope,
            onCheckpoint = { snapshot ->
                stateStore.save(snapshot)
            },
            onComplete = { record ->
                uiTickJob?.cancel()
                viewModelScope.launch {
                    val currentState = _appState.value

                    // Convert AppState.hexGrid (List<List<HexCell>>) → HexGrid (Array<Array<HexCell>>)
                    val hexGridArray = if (currentState.hexGrid.isEmpty()) {
                        TerritoryEngine.initGrid(7, 5)
                    } else {
                        Array(currentState.hexGrid.size) { r ->
                            Array(currentState.hexGrid[r].size) { c ->
                                currentState.hexGrid[r][c]
                            }
                        }
                    }

                    // Apply session result: accuracy → territory delta + new grid
                    val (updatedGrid, territoryDeltaObj) = TerritoryEngine.applySessionResult(
                        grid = hexGridArray,
                        accuracyPct = record.accuracyPct,
                        tapResults = record.tapHistory
                    )

                    // Generate ghosts and resolve contestation
                    val ghosts = GhostEngine.generateGhosts(
                        beatSeed = beatMap.seed,
                        tapCount = record.tapHistory.size.coerceAtLeast(1)
                    )
                    val finalGrid = TerritoryEngine.resolveContestation(
                        hexGrid = updatedGrid,
                        playerAccuracy = record.accuracyPct,
                        ghosts = ghosts
                    )

                    // Convert HexGrid back to List<List<HexCell>> for AppState
                    val newHexGridList = finalGrid.map { row -> row.toList() }

                    val recordWithTerritory = record.copy(
                        dayIndex = dayIndex,
                        territoryDelta = territoryDeltaObj.delta
                    )
                    val streakCount = DateUtils.calculateStreak(
                        currentState.playHistory + recordWithTerritory
                    )
                    val updated = currentState.copy(
                        lastPlayedDate = effectiveToday,
                        streakCount = streakCount,
                        hexGrid = newHexGridList,
                        playHistory = (currentState.playHistory + recordWithTerritory).toMutableList()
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

        // UI tick loop: push elapsed time + combo to _gameState every ~32ms
        uiTickJob?.cancel()
        uiTickJob = viewModelScope.launch {
            while (isActive && session.isRunning()) {
                val elapsed = audioEngine.getPlaybackPositionMs()
                _gameState.value = _gameState.value?.copy(
                    elapsed = elapsed,
                    combo = session.getCombo(),
                    tapResults = session.getTapResults()
                )
                delay(32L)
            }
        }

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
        uiTickJob?.cancel()
        uiTickJob = null
        activeSession?.cancel()
        activeSession = null
        audioEngine.stop()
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
