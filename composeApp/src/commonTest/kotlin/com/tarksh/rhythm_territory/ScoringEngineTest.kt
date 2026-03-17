package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.engine.ScoringEngine
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import kotlin.test.Test
import kotlin.test.assertEquals

class ScoringEngineTest {

    // -------------------------------------------------------------------------
    // classifyTap — boundary tests (no calibration)
    // -------------------------------------------------------------------------

    @Test
    fun delta0msIsPerfect() {
        assertEquals(TapTier.PERFECT, ScoringEngine.classifyTap(1000L, 1000L))
    }

    @Test
    fun delta20msIsPerfect() {
        assertEquals(TapTier.PERFECT, ScoringEngine.classifyTap(1020L, 1000L))
    }

    @Test
    fun delta21msIsGreat() {
        assertEquals(TapTier.GREAT, ScoringEngine.classifyTap(1021L, 1000L))
    }

    @Test
    fun delta50msIsGreat() {
        assertEquals(TapTier.GREAT, ScoringEngine.classifyTap(1050L, 1000L))
    }

    @Test
    fun delta51msIsGood() {
        assertEquals(TapTier.GOOD, ScoringEngine.classifyTap(1051L, 1000L))
    }

    @Test
    fun delta100msIsGood() {
        assertEquals(TapTier.GOOD, ScoringEngine.classifyTap(1100L, 1000L))
    }

    @Test
    fun delta101msIsOk() {
        assertEquals(TapTier.OK, ScoringEngine.classifyTap(1101L, 1000L))
    }

    @Test
    fun delta150msIsOk() {
        assertEquals(TapTier.OK, ScoringEngine.classifyTap(1150L, 1000L))
    }

    @Test
    fun delta151msIsMiss() {
        assertEquals(TapTier.MISS, ScoringEngine.classifyTap(1151L, 1000L))
    }

    @Test
    fun delta500msIsMiss() {
        assertEquals(TapTier.MISS, ScoringEngine.classifyTap(1500L, 1000L))
    }

    // -------------------------------------------------------------------------
    // classifyTap — negative delta (early tap) uses abs()
    // -------------------------------------------------------------------------

    @Test
    fun earlyTapDelta20msIsPerfect() {
        assertEquals(TapTier.PERFECT, ScoringEngine.classifyTap(980L, 1000L))
    }

    @Test
    fun earlyTapDelta21msIsGreat() {
        assertEquals(TapTier.GREAT, ScoringEngine.classifyTap(979L, 1000L))
    }

    // -------------------------------------------------------------------------
    // classifyTap — calibration offset
    // -------------------------------------------------------------------------

    /** tapTimeMs=1020, target=1000, calibration=20 -> adjustedTap=1000, delta=0 -> PERFECT */
    @Test
    fun calibrationMakesDelta0Perfect() {
        assertEquals(TapTier.PERFECT, ScoringEngine.classifyTap(1020L, 1000L, 20L))
    }

    /** tapTimeMs=1070, target=1000, calibration=20 -> adjustedTap=1050, delta=50 -> GREAT */
    @Test
    fun calibrationMakesDelta50Great() {
        assertEquals(TapTier.GREAT, ScoringEngine.classifyTap(1070L, 1000L, 20L))
    }

    /** tapTimeMs=1071, target=1000, calibration=20 -> adjustedTap=1051, delta=51 -> GOOD */
    @Test
    fun calibrationMakesDelta51Good() {
        assertEquals(TapTier.GOOD, ScoringEngine.classifyTap(1071L, 1000L, 20L))
    }

    // -------------------------------------------------------------------------
    // calculateAccuracy
    // -------------------------------------------------------------------------

    private fun tapResult(tier: TapTier) = TapResult(timeMs = 0L, tier = tier, offsetMs = 0L)

    @Test
    fun emptyTapListReturnsZero() {
        assertEquals(0f, ScoringEngine.calculateAccuracy(emptyList()))
    }

    @Test
    fun allPerfectTapsReturnsOne() {
        val results = List(5) { tapResult(TapTier.PERFECT) }
        assertEquals(1.0f, ScoringEngine.calculateAccuracy(results))
    }

    @Test
    fun allMissTapsReturnsZero() {
        val results = List(5) { tapResult(TapTier.MISS) }
        assertEquals(0.0f, ScoringEngine.calculateAccuracy(results))
    }

    /** 2 PERFECT + 2 GREAT + 1 GOOD + 1 OK + 2 MISS = 4/8 = 0.5 */
    @Test
    fun mixedResultsReturnsCorrectProportion() {
        val results = listOf(
            tapResult(TapTier.PERFECT),
            tapResult(TapTier.PERFECT),
            tapResult(TapTier.GREAT),
            tapResult(TapTier.GREAT),
            tapResult(TapTier.GOOD),
            tapResult(TapTier.OK),
            tapResult(TapTier.MISS),
            tapResult(TapTier.MISS)
        )
        assertEquals(0.5f, ScoringEngine.calculateAccuracy(results))
    }

    @Test
    fun singlePerfectReturnsOne() {
        assertEquals(1.0f, ScoringEngine.calculateAccuracy(listOf(tapResult(TapTier.PERFECT))))
    }

    @Test
    fun singleGreatReturnsOne() {
        assertEquals(1.0f, ScoringEngine.calculateAccuracy(listOf(tapResult(TapTier.GREAT))))
    }

    @Test
    fun singleGoodReturnsZero() {
        assertEquals(0.0f, ScoringEngine.calculateAccuracy(listOf(tapResult(TapTier.GOOD))))
    }

    /** 3 PERFECT + 1 MISS = 3/4 = 0.75 */
    @Test
    fun threePerfectOneMissReturnsPointSevenFive() {
        val results = listOf(
            tapResult(TapTier.PERFECT),
            tapResult(TapTier.PERFECT),
            tapResult(TapTier.PERFECT),
            tapResult(TapTier.MISS)
        )
        assertEquals(0.75f, ScoringEngine.calculateAccuracy(results))
    }
}
