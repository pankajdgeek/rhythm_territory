package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelsTest {

    @Test
    fun tapTierWindowMs() {
        assertEquals(20L, TapTier.PERFECT.windowMs)
        assertEquals(50L, TapTier.GREAT.windowMs)
        assertEquals(100L, TapTier.GOOD.windowMs)
        assertEquals(150L, TapTier.OK.windowMs)
        assertEquals(Long.MAX_VALUE, TapTier.MISS.windowMs)
    }

    @Test
    fun beatMapDefaultValues() {
        val beatMap = BeatMap(
            seed = "2026-03-18",
            bpm = 110,
            phases = emptyList(),
            tapTargets = emptyList(),
            audioEvents = emptyList()
        )
        assertEquals("2026-03-18", beatMap.seed)
        assertEquals(110, beatMap.bpm)
    }

    @Test
    fun phaseFields() {
        val phase = Phase(name = "Slow Open", startMs = 0L, endMs = 15000L, density = 0.5f)
        assertEquals("Slow Open", phase.name)
        assertEquals(0L, phase.startMs)
        assertEquals(15000L, phase.endMs)
        assertEquals(0.5f, phase.density)
    }

    @Test
    fun hexCellDefaults() {
        val cell = HexCell()
        assertNull(cell.owner)
        assertEquals(0f, cell.defense)
        assertEquals(false, cell.contested)
    }

    @Test
    fun hexCellCustomValues() {
        val cell = HexCell(owner = "player", defense = 0.5f, contested = true)
        assertEquals("player", cell.owner)
        assertEquals(0.5f, cell.defense)
        assertTrue(cell.contested)
    }

    @Test
    fun hexPosFields() {
        val pos = HexPos(row = 3, col = 2)
        assertEquals(3, pos.row)
        assertEquals(2, pos.col)
    }

    @Test
    fun territoryDeltaFields() {
        val delta = TerritoryDelta(
            delta = 3,
            gainedPositions = listOf(Pair(0, 1), Pair(1, 2)),
            lostPositions = emptyList()
        )
        assertEquals(3, delta.delta)
        assertEquals(2, delta.gainedPositions.size)
        assertTrue(delta.lostPositions.isEmpty())
    }

    @Test
    fun ghostTierRanges() {
        assertEquals(0.55f, GhostTier.EASY.minAcc)
        assertEquals(0.65f, GhostTier.EASY.maxAcc)
        assertEquals(0.75f, GhostTier.MEDIUM.minAcc)
        assertEquals(0.85f, GhostTier.MEDIUM.maxAcc)
        assertEquals(0.88f, GhostTier.HARD.minAcc)
        assertEquals(0.95f, GhostTier.HARD.maxAcc)
    }

    @Test
    fun ghostTierIds() {
        assertEquals("ghost_easy", GhostTier.EASY.id)
        assertEquals("ghost_med", GhostTier.MEDIUM.id)
        assertEquals("ghost_hard", GhostTier.HARD.id)
    }

    @Test
    fun ghostFields() {
        val ghost = Ghost(
            id = "ghost_easy",
            hue = 150,
            accuracy = 0.60f,
            tapOffsets = listOf(10f, -5f, 20f),
            hexIndices = listOf(HexPos(0, 1))
        )
        assertEquals("ghost_easy", ghost.id)
        assertEquals(150, ghost.hue)
        assertEquals(0.60f, ghost.accuracy)
        assertEquals(3, ghost.tapOffsets.size)
    }

    @Test
    fun sessionRecordDefaults() {
        val record = SessionRecord(
            date = "2026-03-18",
            beatSeed = "2026-03-18",
            accuracyPct = 0.75f,
            territoryDelta = 3,
            tapHistory = emptyList(),
            completedFullSession = true,
            durationMs = 60000L
        )
        assertNull(record.satisfactionRating)
        assertNull(record.dayIndex)
        assertEquals("2026-03-18", record.date)
    }

    @Test
    fun tapResultFields() {
        val result = TapResult(timeMs = 1500L, tier = TapTier.PERFECT, offsetMs = 10L)
        assertEquals(1500L, result.timeMs)
        assertEquals(TapTier.PERFECT, result.tier)
        assertEquals(10L, result.offsetMs)
    }

    @Test
    fun appStateDefaults() {
        val state = AppState()
        assertEquals(1, state.version)
        assertTrue(state.hexGrid.isEmpty())
        assertTrue(state.playHistory.isEmpty())
        assertEquals(0, state.streakCount)
        assertNull(state.lastPlayedDate)
        assertEquals(0L, state.calibrationOffsetMs)
        assertNull(state.simulatedDailyStartDate)
        assertEquals(0, state.simulatedDayOffset)
        assertEquals(280, state.playerHue)
    }

    @Test
    fun appStateCustomValues() {
        val state = AppState(
            version = 1,
            streakCount = 5,
            lastPlayedDate = "2026-03-17",
            playerHue = 120
        )
        assertEquals(5, state.streakCount)
        assertEquals("2026-03-17", state.lastPlayedDate)
        assertEquals(120, state.playerHue)
    }
}
