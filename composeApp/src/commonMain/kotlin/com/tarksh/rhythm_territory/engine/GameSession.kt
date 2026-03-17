package com.tarksh.rhythm_territory.engine

import com.tarksh.rhythm_territory.model.AppState
import com.tarksh.rhythm_territory.model.BeatMap
import com.tarksh.rhythm_territory.model.SessionRecord
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Orchestrates a single 60-second rhythm session.
 *
 * Responsibilities:
 *   - 60fps (~16ms) coroutine tick loop for session time tracking
 *   - onTap() maps user taps to nearest pending target within ±200ms
 *   - Expired targets (>200ms past window) are auto-scored as MISS
 *   - Combo counter: increments on non-MISS, resets to 0 on MISS
 *   - Checkpoint callback every 10 seconds for partial AppState saves
 *   - Produces SessionRecord on completion
 *
 * Not thread-safe — all calls must originate from the same coroutine dispatcher.
 */
class GameSession(
    private val beatMap: BeatMap,
    private val calibrationOffsetMs: Long = 0L,
    private val scope: CoroutineScope,
    /** Called every 10 seconds with a snapshot of in-progress state. */
    private val onCheckpoint: ((AppState) -> Unit)? = null,
    /** Called once when the 60-second session finishes. */
    private val onComplete: ((SessionRecord) -> Unit)? = null,
    /** Injected clock for testability; defaults to real wall-clock. */
    private val clockMs: () -> Long = { currentTimeMs() }
) {

    companion object {
        const val SESSION_DURATION_MS = 60_000L
        const val TAP_WINDOW_MS = 200L
        const val TICK_INTERVAL_MS = 16L
        const val CHECKPOINT_INTERVAL_MS = 10_000L
    }

    // Mutable session state
    private var sessionStartMs: Long = 0L
    private var running = false
    private var tickJob: Job? = null

    // Targets that have not yet been resolved (tapped or expired)
    private val pendingTargets: ArrayDeque<PendingTarget> = ArrayDeque()

    // Resolved tap results in chronological order
    private val tapResults: MutableList<TapResult> = mutableListOf()

    // Combo state
    private var combo: Int = 0

    // Checkpoint tracking
    private var lastCheckpointMs: Long = 0L

    // Snapshot of AppState passed in by caller (used for checkpoints)
    private var currentAppState: AppState = AppState()

    /** Attach an AppState snapshot so checkpoints carry full state. */
    fun setAppState(state: AppState) {
        currentAppState = state
    }

    /**
     * Begin the session. Populates pending targets from beatMap and starts the tick loop.
     * Safe to call only once.
     */
    fun start() {
        check(!running) { "GameSession already started" }
        running = true
        sessionStartMs = clockMs()
        lastCheckpointMs = sessionStartMs

        // Populate pending targets from beatMap
        for (target in beatMap.tapTargets) {
            pendingTargets.addLast(PendingTarget(target.timeMs, target.instrument))
        }

        tickJob = scope.launch {
            while (isActive) {
                val elapsed = clockMs() - sessionStartMs

                processTick(elapsed)

                if (elapsed >= SESSION_DURATION_MS) {
                    finalizeSession(elapsed)
                    break
                }

                delay(TICK_INTERVAL_MS)
            }
        }
    }

    /**
     * Handle a user tap. Finds the nearest pending target within ±TAP_WINDOW_MS.
     * If multiple targets are in window, the closest one wins.
     * Taps with no matching target are silently discarded.
     *
     * @param tapTimeMs Absolute time of the tap in session-relative milliseconds.
     *                  Callers should pass (wallClock - sessionStartMs).
     */
    fun onTap(tapTimeMs: Long) {
        if (!running) return

        val adjustedTap = tapTimeMs - calibrationOffsetMs
        var bestIndex = -1
        var bestDelta = Long.MAX_VALUE

        for (i in pendingTargets.indices) {
            val target = pendingTargets[i]
            val delta = kotlin.math.abs(adjustedTap - target.timeMs)
            if (delta <= TAP_WINDOW_MS && delta < bestDelta) {
                bestDelta = delta
                bestIndex = i
            }
        }

        if (bestIndex == -1) return // No target in window

        val matched = pendingTargets.removeAt(bestIndex)
        val tier = ScoringEngine.classifyTap(tapTimeMs, matched.timeMs, calibrationOffsetMs)

        recordResult(tapTimeMs, tier, tapTimeMs - matched.timeMs)
    }

    /** Returns a snapshot of tap results collected so far (defensive copy). */
    fun getTapResults(): List<TapResult> = tapResults.toList()

    /** Current combo count. */
    fun getCombo(): Int = combo

    /** True if the session tick loop is still active. */
    fun isRunning(): Boolean = running

    /** Cancel the session immediately without firing onComplete. */
    fun cancel() {
        running = false
        tickJob?.cancel()
        tickJob = null
    }

    // ===== Internal helpers =====

    /** Called on every ~16ms tick to expire overdue targets and fire checkpoints. */
    private fun processTick(elapsedMs: Long) {
        expireOverdueTargets(elapsedMs)
        maybeFireCheckpoint(elapsedMs)
    }

    /** Auto-score any targets whose window has fully passed as MISS. */
    private fun expireOverdueTargets(elapsedMs: Long) {
        while (pendingTargets.isNotEmpty()) {
            val head = pendingTargets.first()
            if (elapsedMs > head.timeMs + TAP_WINDOW_MS) {
                pendingTargets.removeFirst()
                recordResult(head.timeMs + TAP_WINDOW_MS, TapTier.MISS, TAP_WINDOW_MS + 1)
            } else {
                break
            }
        }
    }

    /** Fire onCheckpoint every CHECKPOINT_INTERVAL_MS. */
    private fun maybeFireCheckpoint(elapsedMs: Long) {
        val sessionElapsed = elapsedMs
        val checkpointsDue = sessionElapsed / CHECKPOINT_INTERVAL_MS
        val checkpointsFired = (lastCheckpointMs - sessionStartMs) / CHECKPOINT_INTERVAL_MS

        if (checkpointsDue > checkpointsFired && onCheckpoint != null) {
            lastCheckpointMs = sessionStartMs + checkpointsDue * CHECKPOINT_INTERVAL_MS
            val snapshot = currentAppState.copy()
            onCheckpoint.invoke(snapshot)
        }
    }

    /** Record a tap result and update combo. */
    private fun recordResult(timeMs: Long, tier: TapTier, offsetMs: Long) {
        tapResults.add(TapResult(timeMs = timeMs, tier = tier, offsetMs = offsetMs))
        if (tier == TapTier.MISS) {
            combo = 0
        } else {
            combo++
        }
    }

    /** Expire all remaining targets, stop the loop, emit SessionRecord. */
    private fun finalizeSession(elapsedMs: Long) {
        // Expire all remaining pending targets as MISS
        while (pendingTargets.isNotEmpty()) {
            val t = pendingTargets.removeFirst()
            recordResult(t.timeMs + TAP_WINDOW_MS, TapTier.MISS, TAP_WINDOW_MS + 1)
        }

        running = false

        val accuracy = ScoringEngine.calculateAccuracy(tapResults)
        val record = SessionRecord(
            date = beatMap.seed,
            beatSeed = beatMap.seed,
            accuracyPct = accuracy,
            territoryDelta = 0, // Caller fills this in after TerritoryEngine.applySessionResult
            tapHistory = tapResults.toList(),
            completedFullSession = elapsedMs >= SESSION_DURATION_MS,
            durationMs = elapsedMs
        )

        onComplete?.invoke(record)
    }

    // ===== Internal data =====

    private data class PendingTarget(val timeMs: Long, val instrument: String)
}

/** Expect declaration for platform-provided wall-clock time in ms. */
expect fun currentTimeMs(): Long
