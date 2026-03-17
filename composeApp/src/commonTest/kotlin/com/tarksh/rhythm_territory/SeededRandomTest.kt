package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.util.SeededRandom
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Verifies SeededRandom produces identical output to JS seededRNG() / mulberry32().
 *
 * Reference values computed from the canonical beat-generator.js implementation.
 * BPM formula: round(90 + firstFloat * 40)
 */
class SeededRandomTest {

    // Tolerance for floating point comparison (double precision)
    private val epsilon = 1e-9

    @Test
    fun firstFloatSeed2026_03_18() {
        val rng = SeededRandom("2026-03-18")
        val f = rng.nextFloat()
        // JS reference: 0.4885399353224784
        assertTrue(abs(f - 0.4885399353224784) < epsilon,
            "Expected ~0.4885399 but got $f")
    }

    @Test
    fun bpm2026_03_18_is110() {
        val rng = SeededRandom("2026-03-18")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(110, bpm, "Expected BPM 110 for seed '2026-03-18'")
    }

    @Test
    fun firstFloatSeed2026_03_19() {
        val rng = SeededRandom("2026-03-19")
        val f = rng.nextFloat()
        // JS reference: 0.3105186861939728
        assertTrue(abs(f - 0.3105186861939728) < epsilon,
            "Expected ~0.3105186 but got $f")
    }

    @Test
    fun bpm2026_03_19_is102() {
        val rng = SeededRandom("2026-03-19")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(102, bpm, "Expected BPM 102 for seed '2026-03-19'")
    }

    @Test
    fun bpm2026_03_20_is114() {
        val rng = SeededRandom("2026-03-20")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(114, bpm, "Expected BPM 114 for seed '2026-03-20'")
    }

    @Test
    fun bpm2026_03_21_is95() {
        val rng = SeededRandom("2026-03-21")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(95, bpm, "Expected BPM 95 for seed '2026-03-21'")
    }

    @Test
    fun bpm2026_03_22_is93() {
        val rng = SeededRandom("2026-03-22")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(93, bpm, "Expected BPM 93 for seed '2026-03-22'")
    }

    @Test
    fun bpm2026_03_23_is98() {
        val rng = SeededRandom("2026-03-23")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(98, bpm, "Expected BPM 98 for seed '2026-03-23'")
    }

    @Test
    fun bpm2026_03_24_is118() {
        val rng = SeededRandom("2026-03-24")
        val bpm = (90 + rng.nextFloat() * 40).let { kotlin.math.round(it).toInt() }
        assertEquals(118, bpm, "Expected BPM 118 for seed '2026-03-24'")
    }

    @Test
    fun consecutiveValuesAreDeterministic() {
        // Same seed always produces same sequence
        val rng1 = SeededRandom("2026-03-18")
        val rng2 = SeededRandom("2026-03-18")
        repeat(10) {
            assertEquals(rng1.nextFloat(), rng2.nextFloat(),
                "Same seed must produce identical sequence")
        }
    }

    @Test
    fun consecutiveValuesForSeed2026_03_18() {
        // JS reference values: first 5 calls for seed '2026-03-18'
        val rng = SeededRandom("2026-03-18")
        val expected = doubleArrayOf(
            0.4885399353224784,
            0.4351619118824601,
            0.04546028608456254,
            0.9204553929157555,
            0.7688393730204552
        )
        expected.forEachIndexed { i, exp ->
            val actual = rng.nextFloat()
            assertTrue(abs(actual - exp) < epsilon,
                "Call ${i + 1}: expected $exp but got $actual")
        }
    }

    @Test
    fun differentSeedsProduceDifferentSequences() {
        val rng1 = SeededRandom("2026-03-18")
        val rng2 = SeededRandom("2026-03-19")
        val f1 = rng1.nextFloat()
        val f2 = rng2.nextFloat()
        assertTrue(abs(f1 - f2) > epsilon,
            "Different seeds should produce different first values")
    }

    @Test
    fun outputInRange0To1() {
        val rng = SeededRandom("test-seed-abc")
        repeat(100) { i ->
            val f = rng.nextFloat()
            assertTrue(f >= 0.0 && f < 1.0,
                "Call $i: value $f is not in [0.0, 1.0)")
        }
    }

    @Test
    fun nextIntInRange() {
        val rng = SeededRandom("2026-03-18")
        repeat(50) {
            val v = rng.nextInt(10)
            assertTrue(v in 0 until 10,
                "nextInt(10) returned $v which is not in [0, 10)")
        }
    }

    @Test
    fun emptySeedIsStable() {
        // Empty string seed should not crash and produce consistent output
        val rng1 = SeededRandom("")
        val rng2 = SeededRandom("")
        assertEquals(rng1.nextFloat(), rng2.nextFloat(),
            "Empty seed should produce consistent output")
    }
}
