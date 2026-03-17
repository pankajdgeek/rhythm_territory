package com.tarksh.rhythm_territory.util

/**
 * SeededRandom — Port of the JS mulberry32 PRNG + djb2 string hash.
 *
 * Identical output to JS seededRNG() for the same string seed.
 * Algorithm:
 *   1. djb2-inspired hash: hash = ((hash << 5) - hash + char) | 0  for each char
 *   2. Mix: hash = (hash.toUInt() xor 0xdeadbeefU).toInt()
 *   3. Feed into mulberry32 PRNG
 *
 * mulberry32 step (each call to nextFloat()):
 *   s += 0x6d2b79f5  (signed Int overflow, matches JS | 0)
 *   t = s
 *   t = imul32(t xor t.ushr(15), t or 1)
 *   t = t xor (t + imul32(t xor t.ushr(7), t or 61))
 *   return (t xor t.ushr(14)).toUInt().toDouble() / 4294967296.0
 *
 * CRITICAL: Use signed Int arithmetic throughout to match JS 32-bit overflow.
 *
 * Verified seeds:
 *   SeededRandom("2026-03-18").nextFloat() → ~0.4885399  → BPM 110
 *   SeededRandom("2026-03-19").nextFloat() → ~0.3105186  → BPM 102
 *   SeededRandom("2026-03-20").nextFloat() → ~0.6086709  → BPM 114
 *   SeededRandom("2026-03-21").nextFloat() → ~0.1372809  → BPM 95
 *   SeededRandom("2026-03-22").nextFloat() → ~0.0705574  → BPM 93
 *   SeededRandom("2026-03-23").nextFloat() → ~0.2124674  → BPM 98
 *   SeededRandom("2026-03-24").nextFloat() → ~0.7061348  → BPM 118
 */
class SeededRandom(strSeed: String) {

    private var s: Int

    init {
        // djb2-inspired hash — identical to JS implementation
        var hash = 0
        for (char in strSeed) {
            hash = (hash shl 5) - hash + char.code
            // The |0 in JS truncates to signed 32-bit; Kotlin Int is already 32-bit signed
            // Overflow is implicit in Kotlin Int arithmetic (two's complement)
        }
        // Convert to unsigned then XOR with 0xdeadbeef, then back to signed Int
        // This matches JS: (hash >>> 0) ^ 0xdeadbeef
        s = (hash.toUInt() xor 0xdeadbeefU).toInt()
    }

    /**
     * Returns the next pseudo-random float in [0.0, 1.0).
     * Matches JS mulberry32 output for the same seed.
     */
    fun nextFloat(): Double {
        // s += 0x6d2b79f5 with signed 32-bit overflow
        s += 0x6d2b79f5
        var t = s
        // t = imul32(t xor (t >>> 15), t | 1)
        t = imul32(t xor t.ushr(15), t or 1)
        // t ^= t + imul32(t xor (t >>> 7), t | 61)
        t = t xor (t + imul32(t xor t.ushr(7), t or 61))
        // return ((t ^ (t >>> 14)) >>> 0) / 4294967296
        return (t xor t.ushr(14)).toUInt().toDouble() / 4294967296.0
    }

    /**
     * 32-bit integer multiplication matching JS Math.imul().
     * Kotlin Int multiplication already truncates to 32-bit (JVM semantics),
     * matching JS Math.imul behavior.
     */
    private fun imul32(a: Int, b: Int): Int = a * b

    /**
     * Returns a random int in [0, bound).
     */
    fun nextInt(bound: Int): Int = (nextFloat() * bound).toInt()

    /**
     * Returns a random float in [0.0, 1.0) as Float.
     */
    fun nextFloatF(): Float = nextFloat().toFloat()
}
