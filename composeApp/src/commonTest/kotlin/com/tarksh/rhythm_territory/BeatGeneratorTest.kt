package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.engine.BeatGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * BeatGeneratorTest — verifies BeatGenerator.generate() produces identical output
 * to JS generateBeat() for the same seed.
 *
 * BPM values verified against SeededRandom output for each seed:
 *   round(90 + rng.nextFloat() * 40)
 */
class BeatGeneratorTest {

    // Verified BPM values derived from SeededRandom for each seed
    private val verifiedBpms = mapOf(
        "2026-03-18" to 110,
        "2026-03-19" to 102,
        "2026-03-20" to 114,
        "2026-03-21" to 95,
        "2026-03-22" to 93,
        "2026-03-23" to 98,
        "2026-03-24" to 118,
    )

    @Test
    fun testBpmForAllSevenSeeds() {
        for ((seed, expectedBpm) in verifiedBpms) {
            val beatMap = BeatGenerator.generate(seed)
            assertEquals(
                expectedBpm, beatMap.bpm,
                "BPM mismatch for seed '$seed': expected $expectedBpm, got ${beatMap.bpm}"
            )
        }
    }

    @Test
    fun testBeatSeedsConstant() {
        assertEquals(7, BeatGenerator.BEAT_SEEDS.size, "BEAT_SEEDS should have 7 entries")
        assertEquals("2026-03-18", BeatGenerator.BEAT_SEEDS[0])
        assertEquals("2026-03-24", BeatGenerator.BEAT_SEEDS[6])
    }

    @Test
    fun testGenerateIsDeterministic() {
        val seed = "2026-03-18"
        val beatMap1 = BeatGenerator.generate(seed)
        val beatMap2 = BeatGenerator.generate(seed)

        assertEquals(beatMap1.bpm, beatMap2.bpm, "BPM should be identical on repeated calls")
        assertEquals(beatMap1.tapTargets.size, beatMap2.tapTargets.size, "tapTargets size should match")
        assertEquals(beatMap1.audioEvents.size, beatMap2.audioEvents.size, "audioEvents size should match")

        for (i in beatMap1.tapTargets.indices) {
            assertEquals(beatMap1.tapTargets[i].timeMs, beatMap2.tapTargets[i].timeMs,
                "tapTarget[$i].timeMs should match")
            assertEquals(beatMap1.tapTargets[i].instrument, beatMap2.tapTargets[i].instrument,
                "tapTarget[$i].instrument should match")
        }
    }

    @Test
    fun testDifferentSeedsDifferentOutput() {
        val beatMap1 = BeatGenerator.generate("2026-03-18")
        val beatMap2 = BeatGenerator.generate("2026-03-19")
        assertNotEquals(beatMap1.bpm, beatMap2.bpm, "Different seeds should produce different BPMs")
    }

    @Test
    fun testFourPhaseStructure() {
        val beatMap = BeatGenerator.generate("2026-03-18")

        assertEquals(4, beatMap.phases.size, "Should have exactly 4 phases")

        val phases = beatMap.phases
        assertEquals("Slow Open", phases[0].name)
        assertEquals(0L, phases[0].startMs)
        assertEquals(15000L, phases[0].endMs)

        assertEquals("Lock In", phases[1].name)
        assertEquals(15000L, phases[1].startMs)
        assertEquals(30000L, phases[1].endMs)

        assertEquals("Drop", phases[2].name)
        assertEquals(30000L, phases[2].startMs)
        assertEquals(45000L, phases[2].endMs)

        assertEquals("Hold", phases[3].name)
        assertEquals(45000L, phases[3].startMs)
        assertEquals(60000L, phases[3].endMs)
    }

    @Test
    fun testPhaseDensities() {
        val beatMap = BeatGenerator.generate("2026-03-18")
        val phases = beatMap.phases

        assertEquals(0.5f, phases[0].density, "Slow Open density should be 0.5")
        assertEquals(1.0f, phases[1].density, "Lock In density should be 1.0")
        assertEquals(1.5f, phases[2].density, "Drop density should be 1.5")
        assertEquals(0.75f, phases[3].density, "Hold density should be 0.75")
    }

    @Test
    fun testTapTargetsNonzeroInAllPhases() {
        val beatMap = BeatGenerator.generate("2026-03-18")
        val targets = beatMap.tapTargets

        assertTrue(targets.isNotEmpty(), "tapTargets should be non-empty")

        // Verify tap targets exist in each phase time range
        val slowOpenTargets = targets.filter { it.timeMs in 0L..14999L }
        val lockInTargets = targets.filter { it.timeMs in 15000L..29999L }
        val dropTargets = targets.filter { it.timeMs in 30000L..44999L }
        val holdTargets = targets.filter { it.timeMs in 45000L..60000L }

        assertTrue(slowOpenTargets.isNotEmpty(), "Slow Open should have tap targets")
        assertTrue(lockInTargets.isNotEmpty(), "Lock In should have tap targets")
        assertTrue(dropTargets.isNotEmpty(), "Drop should have tap targets")
        assertTrue(holdTargets.isNotEmpty(), "Hold should have tap targets")
    }

    @Test
    fun testTapTargetsAllSeeds() {
        for (seed in BeatGenerator.BEAT_SEEDS) {
            val beatMap = BeatGenerator.generate(seed)
            assertTrue(beatMap.tapTargets.isNotEmpty(), "Seed '$seed' should produce non-empty tapTargets")
        }
    }

    @Test
    fun testTapTargetsSortedByTime() {
        val beatMap = BeatGenerator.generate("2026-03-18")
        val times = beatMap.tapTargets.map { it.timeMs }
        assertEquals(times.sorted(), times, "tapTargets should be sorted by timeMs")
    }

    @Test
    fun testAudioEventsSortedByTime() {
        val beatMap = BeatGenerator.generate("2026-03-18")
        val times = beatMap.audioEvents.map { it.timeMs }
        assertEquals(times.sorted(), times, "audioEvents should be sorted by timeMs")
    }

    @Test
    fun testSeedStoredInBeatMap() {
        val seed = "2026-03-20"
        val beatMap = BeatGenerator.generate(seed)
        assertEquals(seed, beatMap.seed, "BeatMap should store the seed")
    }

    @Test
    fun testBpmInRange() {
        for (seed in BeatGenerator.BEAT_SEEDS) {
            val beatMap = BeatGenerator.generate(seed)
            assertTrue(beatMap.bpm in 90..130, "BPM should be in range 90-130, got ${beatMap.bpm} for seed '$seed'")
        }
    }

    @Test
    fun testDropPhaseHasMoreTapTargetsThanSlowOpen() {
        // Drop has density 1.5 vs SlowOpen density 0.5, so should have ~3x more targets
        val beatMap = BeatGenerator.generate("2026-03-18")
        val slowOpenCount = beatMap.tapTargets.count { it.timeMs < 15000L }
        val dropCount = beatMap.tapTargets.count { it.timeMs in 30000L..44999L }

        assertTrue(dropCount > slowOpenCount, "Drop phase should have more targets than Slow Open")
    }
}
