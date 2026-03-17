package com.tarksh.rhythm_territory.engine

import com.tarksh.rhythm_territory.model.AudioEvent
import com.tarksh.rhythm_territory.model.BeatMap
import com.tarksh.rhythm_territory.model.Phase
import com.tarksh.rhythm_territory.model.TapTarget
import com.tarksh.rhythm_territory.util.SeededRandom
import kotlin.math.roundToLong

/**
 * BeatGenerator — Port of beat-generator.js generateBeat() for Kotlin Multiplatform.
 *
 * Same seed always produces the same BeatMap across platforms.
 *
 * BPM verification for BEAT_SEEDS (using same SeededRandom as JS seededRNG):
 *   "2026-03-18" → BPM: 110
 *   "2026-03-19" → BPM: 102
 *   "2026-03-20" → BPM: 114
 *   "2026-03-21" → BPM: 95
 *   "2026-03-22" → BPM: 93
 *   "2026-03-23" → BPM: 98
 *   "2026-03-24" → BPM: 118
 *
 * Beat placement philosophy:
 *   Tap targets are placed on exact musical beat subdivisions (quarter, 8th, or
 *   16th notes) so the game feel is tight. No humanization jitter is applied to
 *   tap target times. Syncopation shifts a note by exactly one 8th-note offset
 *   rather than a random fraction. The audio background layer (kick/snare/hihat
 *   background grid) is unchanged from the JS reference.
 */
object BeatGenerator {

    /**
     * 7-day beat pack seeds (ISO date strings).
     */
    val BEAT_SEEDS = listOf(
        "2026-03-18", // Day 1
        "2026-03-19", // Day 2
        "2026-03-20", // Day 3
        "2026-03-21", // Day 4
        "2026-03-22", // Day 5
        "2026-03-23", // Day 6
        "2026-03-24", // Day 7
    )

    // Phase definitions mirroring JS PHASE_DEFS
    private data class PhaseDef(
        val name: String,
        val startMs: Long,
        val endMs: Long,
        val densityBase: Double,
        val instruments: List<String>,
        val syncopation: Double,
    )

    private data class PhaseMetadata(val bassNote: Double, val synthFreq: Double)

    private val PHASE_DEFS = listOf(
        PhaseDef("Slow Open", 0L,     15000L, 0.5,  listOf("kick"),                                    0.0),
        PhaseDef("Lock In",   15000L, 30000L, 1.0,  listOf("kick", "hihat", "bass"),                   0.4),
        PhaseDef("Drop",      30000L, 45000L, 1.5,  listOf("kick", "hihat", "bass", "snare", "synth"), 0.5),
        PhaseDef("Hold",      45000L, 60000L, 0.75, listOf("kick", "hihat", "bass"),                   0.2),
    )

    private val BASS_NOTES  = doubleArrayOf(55.0, 65.4, 73.4, 82.4, 98.0)
    private val SYNTH_FREQS = doubleArrayOf(220.0, 261.6, 293.7, 329.6, 392.0)

    /**
     * Generate a deterministic BeatMap from the given string seed.
     * Algorithm preserves the same RNG call sequence as the original JS:
     *   1. BPM (1 call)
     *   2. Per-phase bassNote + synthFreq (2 calls × 4 phases = 8 calls)
     *   3. Per-phase tap slots + instrument selection (variable calls)
     */
    fun generate(seed: String): BeatMap {
        val rng = SeededRandom(seed)

        // --- Derive BPM (90–130) --- first RNG call
        val bpm = (90.0 + rng.nextFloat() * 40.0).roundToLong().toInt()

        // ms per quarter-note beat
        val beatMs = (60.0 / bpm) * 1000.0

        // --- Build phase metadata (2 RNG calls per phase) ---
        val phaseMetadata = PHASE_DEFS.map {
            val bassNote  = BASS_NOTES[(rng.nextFloat() * BASS_NOTES.size).toInt()]
            val synthFreq = SYNTH_FREQS[(rng.nextFloat() * SYNTH_FREQS.size).toInt()]
            PhaseMetadata(bassNote, synthFreq)
        }

        // Build Phase list for BeatMap
        val phases = PHASE_DEFS.mapIndexed { _, pDef ->
            Phase(
                name    = pDef.name,
                startMs = pDef.startMs,
                endMs   = pDef.endMs,
                density = pDef.densityBase.toFloat(),
            )
        }

        // --- Generate tapTargets and audioEvents ---
        val tapTargets  = mutableListOf<TapTarget>()
        val audioEvents = mutableListOf<AudioEvent>()

        for (phaseIdx in PHASE_DEFS.indices) {
            val pDef = PHASE_DEFS[phaseIdx]
            val meta = phaseMetadata[phaseIdx]

            generatePhaseTapTargets(
                rng        = rng,
                pDef       = pDef,
                phaseIdx   = phaseIdx,
                meta       = meta,
                beatMs     = beatMs,
                tapTargets = tapTargets,
                audioEvents = audioEvents,
            )

            generatePhaseBackgroundGrid(
                pDef        = pDef,
                phaseIdx    = phaseIdx,
                meta        = meta,
                beatMs      = beatMs,
                audioEvents = audioEvents,
            )
        }

        // Sort all audioEvents and tapTargets by timeMs
        audioEvents.sortBy { it.timeMs }
        tapTargets.sortBy  { it.timeMs }

        return BeatMap(
            seed        = seed,
            bpm         = bpm,
            phases      = phases,
            tapTargets  = tapTargets,
            audioEvents = audioEvents,
        )
    }

    // =========================================================================
    // Tap-target placement on musical beat-grid (no jitter)
    // =========================================================================

    /**
     * Places tap targets for one phase at exact beat-subdivision grid positions.
     *
     * Grid strategy per phase:
     *
     *   SLOW OPEN  (idx=0, density=0.5): Quarter-note grid, every other slot active.
     *              Kick only — clean, sparse warmup. No syncopation.
     *
     *   LOCK IN    (idx=1, density=1.0): Quarter-note grid, all beats active.
     *              40% chance each beat shifts by one 8th-note (syncopation).
     *              Instruments: kick / hihat / bass.
     *
     *   DROP       (idx=2, density=1.5): 8th-note grid (~75% of slots active).
     *              50% of active slots get an additional 16th-note syncopation nudge.
     *              Full kit: kick / hihat / bass / snare / synth.
     *
     *   HOLD       (idx=3, density=0.75): Quarter-note grid, ~75% of beats active.
     *              20% syncopation to 8th notes. Steady, measured wind-down.
     */
    private fun generatePhaseTapTargets(
        rng: SeededRandom,
        pDef: PhaseDef,
        phaseIdx: Int,
        meta: PhaseMetadata,
        beatMs: Double,
        tapTargets: MutableList<TapTarget>,
        audioEvents: MutableList<AudioEvent>,
    ) {
        val eighthMs   = beatMs * 0.5
        val sixteenthMs = beatMs * 0.25

        // Build candidate grid slots
        val slots = mutableListOf<Long>()
        when (phaseIdx) {
            0 -> {
                // Quarter-note grid, every other beat
                var t = pDef.startMs.toDouble()
                var beatIndex = 0
                while (t + 200.0 < pDef.endMs.toDouble()) {
                    if (beatIndex % 2 == 0) {
                        slots.add(t.roundToLong())
                    }
                    t += beatMs
                    beatIndex++
                }
            }
            1 -> {
                // Quarter-note grid, every beat
                var t = pDef.startMs.toDouble()
                while (t + 200.0 < pDef.endMs.toDouble()) {
                    slots.add(t.roundToLong())
                    t += beatMs
                }
            }
            2 -> {
                // 8th-note grid — collect all, then randomly thin to ~75%
                var t = pDef.startMs.toDouble()
                while (t + 200.0 < pDef.endMs.toDouble()) {
                    slots.add(t.roundToLong())
                    t += eighthMs
                }
                // Thin: keep each slot with 75% probability
                val thinned = slots.filter { rng.nextFloat() < 0.75 }
                slots.clear()
                slots.addAll(thinned)
            }
            else -> {
                // Hold: quarter-note grid, keep ~75%
                var t = pDef.startMs.toDouble()
                while (t + 200.0 < pDef.endMs.toDouble()) {
                    if (rng.nextFloat() < 0.75) {
                        slots.add(t.roundToLong())
                    }
                    t += beatMs
                }
            }
        }

        // Place a tap target at each selected slot
        for (slotMs in slots) {
            var timeMs = slotMs.toDouble()

            // Apply musical syncopation (exact 8th-note shift, no random fraction)
            if (pDef.syncopation > 0.0 && rng.nextFloat() < pDef.syncopation) {
                // For Drop phase, use 16th-note nudge for tighter syncopation feel
                timeMs += if (phaseIdx == 2) sixteenthMs else eighthMs
            }

            // Clamp within phase boundaries (200ms guard at both edges)
            timeMs = timeMs.coerceIn(
                (pDef.startMs + 200).toDouble(),
                (pDef.endMs   - 200).toDouble(),
            )
            val timeMsLong = timeMs.roundToLong()

            // Select instrument
            val instrument = pDef.instruments[(rng.nextFloat() * pDef.instruments.size).toInt()]

            tapTargets.add(TapTarget(timeMs = timeMsLong, instrument = instrument))

            audioEvents.add(
                AudioEvent(
                    timeMs = timeMsLong,
                    type   = instrument,
                    params = mapOf(
                        "bassNote"  to meta.bassNote.toFloat(),
                        "synthFreq" to meta.synthFreq.toFloat(),
                        "phase"     to phaseIdx.toFloat(),
                    )
                )
            )
        }
    }

    // =========================================================================
    // Background audio grid (8th-note subdivisions) — unchanged from JS reference
    // =========================================================================

    private fun generatePhaseBackgroundGrid(
        pDef: PhaseDef,
        phaseIdx: Int,
        meta: PhaseMetadata,
        beatMs: Double,
        audioEvents: MutableList<AudioEvent>,
    ) {
        val bgStep = beatMs * 0.5  // 8th notes
        var t      = pDef.startMs.toDouble()
        var step   = 0

        while (t < pDef.endMs) {
            val beatStep = step % 8

            // Kick on beat 1, 5 (and beat 3 in Drop)
            if (beatStep == 0 || beatStep == 4 || (phaseIdx == 2 && beatStep == 2)) {
                audioEvents.add(AudioEvent(
                    timeMs = t.roundToLong(),
                    type   = "kick_bg",
                    params = mapOf("phase" to phaseIdx.toFloat())
                ))
            }

            // Snare on 2, 6
            if (beatStep == 2 || beatStep == 6) {
                audioEvents.add(AudioEvent(
                    timeMs = t.roundToLong(),
                    type   = "snare_bg",
                    params = mapOf("phase" to phaseIdx.toFloat())
                ))
            }

            // Hi-hat
            when (phaseIdx) {
                0 -> {
                    if (beatStep % 2 == 0) audioEvents.add(AudioEvent(
                        timeMs = t.roundToLong(),
                        type   = "hihat_bg",
                        params = mapOf("open" to 0f, "phase" to phaseIdx.toFloat())
                    ))
                }
                1 -> {
                    audioEvents.add(AudioEvent(
                        timeMs = t.roundToLong(),
                        type   = "hihat_bg",
                        params = mapOf(
                            "open"  to if (beatStep == 3 || beatStep == 7) 1f else 0f,
                            "phase" to phaseIdx.toFloat()
                        )
                    ))
                }
                2 -> {
                    audioEvents.add(AudioEvent(
                        timeMs = t.roundToLong(),
                        type   = "hihat_bg",
                        params = mapOf("open" to 0f, "phase" to phaseIdx.toFloat())
                    ))
                    if (beatStep % 2 == 1) {
                        audioEvents.add(AudioEvent(
                            timeMs = (t + bgStep * 0.5).roundToLong(),
                            type   = "hihat_bg",
                            params = mapOf("open" to 0f, "phase" to phaseIdx.toFloat())
                        ))
                    }
                }
                else -> {
                    if (beatStep % 2 == 0) audioEvents.add(AudioEvent(
                        timeMs = t.roundToLong(),
                        type   = "hihat_bg",
                        params = mapOf(
                            "open"  to if (beatStep == 4) 1f else 0f,
                            "phase" to phaseIdx.toFloat()
                        )
                    ))
                }
            }

            // Bass
            if (beatStep == 0) audioEvents.add(AudioEvent(
                timeMs = t.roundToLong(),
                type   = "bass_bg",
                params = mapOf("note" to meta.bassNote.toFloat(), "phase" to phaseIdx.toFloat())
            ))
            if (beatStep == 4 && phaseIdx != 0) audioEvents.add(AudioEvent(
                timeMs = t.roundToLong(),
                type   = "bass_bg",
                params = mapOf("note" to (meta.bassNote * 1.5).toFloat(), "phase" to phaseIdx.toFloat())
            ))

            // Synth stabs
            if (phaseIdx == 2 && (beatStep == 0 || beatStep == 3)) {
                audioEvents.add(AudioEvent(
                    timeMs = t.roundToLong(),
                    type   = "synth_bg",
                    params = mapOf(
                        "freq"  to meta.synthFreq.toFloat(),
                        "dur"   to (beatMs * 0.8).toFloat(),
                        "phase" to phaseIdx.toFloat()
                    )
                ))
            }
            if (phaseIdx == 1 && beatStep == 0) {
                audioEvents.add(AudioEvent(
                    timeMs = t.roundToLong(),
                    type   = "synth_bg",
                    params = mapOf(
                        "freq"  to meta.synthFreq.toFloat(),
                        "dur"   to (beatMs * 1.5).toFloat(),
                        "phase" to phaseIdx.toFloat()
                    )
                ))
            }
            if (phaseIdx == 3 && beatStep == 0) {
                audioEvents.add(AudioEvent(
                    timeMs = t.roundToLong(),
                    type   = "synth_bg",
                    params = mapOf(
                        "freq"  to meta.synthFreq.toFloat(),
                        "dur"   to (beatMs * 3.0).toFloat(),
                        "phase" to phaseIdx.toFloat()
                    )
                ))
            }

            t += bgStep
            step++
        }
    }
}
