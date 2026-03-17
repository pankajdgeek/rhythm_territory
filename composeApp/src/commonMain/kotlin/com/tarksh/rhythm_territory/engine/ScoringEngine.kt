package com.tarksh.rhythm_territory.engine

import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import kotlin.math.abs

/**
 * Pure-function scoring utilities for a rhythm session.
 *
 * Combo / streak state is intentionally NOT held here — it belongs in
 * GameSession (stateful, platform-agnostic). ScoringEngine only performs
 * deterministic, side-effect-free calculations.
 */
object ScoringEngine {

    /**
     * Classify a single tap against a target beat.
     *
     * @param tapTimeMs      Absolute timestamp of the tap (ms since epoch or session start)
     * @param targetTimeMs   Scheduled timestamp of the target beat
     * @param calibrationOffsetMs  Device latency offset to subtract from tap time (default 0)
     * @return TapTier based on |adjustedTap - target|
     */
    fun classifyTap(
        tapTimeMs: Long,
        targetTimeMs: Long,
        calibrationOffsetMs: Long = 0L
    ): TapTier {
        val adjustedTap = tapTimeMs - calibrationOffsetMs
        val delta = abs(adjustedTap - targetTimeMs)

        return when {
            delta <= TapTier.PERFECT.windowMs -> TapTier.PERFECT
            delta <= TapTier.GREAT.windowMs   -> TapTier.GREAT
            delta <= TapTier.GOOD.windowMs    -> TapTier.GOOD
            delta <= TapTier.OK.windowMs      -> TapTier.OK
            else                               -> TapTier.MISS
        }
    }

    /**
     * Calculate the accuracy of a session as the fraction of Perfect + Great taps.
     *
     * @param tapResults  Full list of TapResult records for the session
     * @return Float in [0.0, 1.0]. Returns 0.0 for an empty list.
     */
    fun calculateAccuracy(tapResults: List<TapResult>): Float {
        if (tapResults.isEmpty()) return 0f
        val successCount = tapResults.count { it.tier == TapTier.PERFECT || it.tier == TapTier.GREAT }
        return successCount.toFloat() / tapResults.size.toFloat()
    }
}
