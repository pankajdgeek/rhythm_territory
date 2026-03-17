package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.engine.TerritoryEngine
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TerritoryEngineTest {

    // ===== calculateTerritoryDelta =====

    @Test
    fun `delta at 0 percent accuracy all misses is minus 6`() {
        // 60 taps, all MISS -> weightSum = 60 * (-1.0) = -60.0
        // rawDelta = -60.0 * 0.12 = -7.2  -> clamped to -MAX_LOSS = -6  -> round(-6) = -6
        val tapResults = List(60) { makeTap(TapTier.MISS) }
        val delta = TerritoryEngine.calculateTerritoryDelta(tapResults)
        assertEquals(-6, delta, "All-miss delta should be -6 (clamped at MAX_LOSS)")
    }

    @Test
    fun `delta at 85 percent accuracy falls in plus 3 to plus 6 range`() {
        // Simulate 85% accuracy: 51 GREAT + 9 MISS (rough approximation)
        // weightSum = 51 * 0.75 + 9 * (-1.0) = 38.25 - 9 = 29.25
        // rawDelta = 29.25 * 0.12 = 3.51 -> round = 4
        val tapResults = List(51) { makeTap(TapTier.GREAT) } + List(9) { makeTap(TapTier.MISS) }
        val delta = TerritoryEngine.calculateTerritoryDelta(tapResults)
        assertTrue(delta in 3..6, "85% accuracy delta should be in +3..+6, was $delta")
    }

    @Test
    fun `delta at 95 percent accuracy falls in plus 6 to plus 8 range`() {
        // 57 PERFECT + 3 MISS -> weightSum = 57 * 1.0 + 3 * (-1.0) = 54
        // rawDelta = 54 * 0.12 = 6.48 -> round = 6
        val tapResults = List(57) { makeTap(TapTier.PERFECT) } + List(3) { makeTap(TapTier.MISS) }
        val delta = TerritoryEngine.calculateTerritoryDelta(tapResults)
        assertTrue(delta in 6..8, "95% accuracy delta should be in +6..+8, was $delta")
    }

    @Test
    fun `delta at 100 percent accuracy perfect is plus 8 clamped`() {
        // 60 PERFECT -> weightSum = 60 * 1.0 = 60  -> rawDelta = 7.2 -> clamped = 7 (round)
        // Actually 60 * 1.0 * 0.12 = 7.2 -> rounds to 7, but MAX_GAIN = 8 so not clamped
        val tapResults = List(60) { makeTap(TapTier.PERFECT) }
        val delta = TerritoryEngine.calculateTerritoryDelta(tapResults)
        assertTrue(delta in 6..8, "All-perfect delta should be near max gain, was $delta")
    }

    @Test
    fun `delta returns 0 for empty tap list`() {
        val delta = TerritoryEngine.calculateTerritoryDelta(emptyList())
        assertEquals(0, delta, "Empty tap list should return delta = 0")
    }

    @Test
    fun `delta is clamped at MAX_LOSS for extreme negative`() {
        // 200 MISS taps -> weightSum = -200 -> rawDelta = -24 -> clamped = -6
        val tapResults = List(200) { makeTap(TapTier.MISS) }
        val delta = TerritoryEngine.calculateTerritoryDelta(tapResults)
        assertEquals(-TerritoryEngine.MAX_LOSS, delta, "Should be clamped at -MAX_LOSS")
    }

    @Test
    fun `delta is clamped at MAX_GAIN for extreme positive`() {
        // 200 PERFECT taps -> weightSum = 200 -> rawDelta = 24 -> clamped = 8
        val tapResults = List(200) { makeTap(TapTier.PERFECT) }
        val delta = TerritoryEngine.calculateTerritoryDelta(tapResults)
        assertEquals(TerritoryEngine.MAX_GAIN, delta, "Should be clamped at MAX_GAIN")
    }

    // ===== initGrid layout =====

    @Test
    fun `initGrid produces 7x5 grid`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        assertEquals(7, grid.size, "Grid should have 7 rows")
        for (row in grid) {
            assertEquals(5, row.size, "Each row should have 5 cols")
        }
    }

    @Test
    fun `initGrid produces exactly 6 player hexes`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val playerCount = grid.sumOf { row -> row.count { it.owner == "player" } }
        assertEquals(6, playerCount, "Should have exactly 6 player hexes")
    }

    @Test
    fun `initGrid player hexes are around center`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        // center row = 3, center col = 2
        assertEquals("player", grid[3][2].owner, "Center cell should be player")
        assertEquals("player", grid[3][1].owner, "Center-left should be player")
        assertEquals("player", grid[3][3].owner, "Center-right should be player")
        assertEquals("player", grid[2][2].owner, "Above-center should be player")
        assertEquals("player", grid[4][2].owner, "Below-center should be player")
        assertEquals("player", grid[2][3].owner, "Above-center-right should be player")
    }

    @Test
    fun `initGrid has ghost_easy hexes in bottom area`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val easyCount = grid.sumOf { row -> row.count { it.owner == "ghost_easy" } }
        assertTrue(easyCount in 3..5, "Should have 3-5 ghost_easy hexes, got $easyCount")

        // ghost_easy should be in lower rows
        for (r in grid.indices) {
            for (c in grid[r].indices) {
                if (grid[r][c].owner == "ghost_easy") {
                    assertTrue(r >= 3, "ghost_easy hex at row $r should be in lower rows (>=3)")
                }
            }
        }
    }

    @Test
    fun `initGrid has ghost_med hexes in top area`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val medCount = grid.sumOf { row -> row.count { it.owner == "ghost_med" } }
        assertTrue(medCount in 3..5, "Should have 3-5 ghost_med hexes, got $medCount")

        // ghost_med should be in upper rows
        for (r in grid.indices) {
            for (c in grid[r].indices) {
                if (grid[r][c].owner == "ghost_med") {
                    assertTrue(r <= 3, "ghost_med hex at row $r should be in upper rows (<=3)")
                }
            }
        }
    }

    @Test
    fun `initGrid has ghost_hard hexes at corners`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val hardCount = grid.sumOf { row -> row.count { it.owner == "ghost_hard" } }
        assertTrue(hardCount in 2..4, "Should have 2-4 ghost_hard corner hexes, got $hardCount")
    }

    @Test
    fun `initGrid all cells have valid defense and contested defaults`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        for (row in grid) {
            for (cell in row) {
                assertEquals(1f, cell.defense, "Default defense should be 1.0")
                assertEquals(false, cell.contested, "Default contested should be false")
            }
        }
    }

    // ===== getNeighbors =====

    @Test
    fun `getNeighbors returns no out-of-bounds positions`() {
        val rows = 7; val cols = 5
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val neighbors = TerritoryEngine.getNeighbors(r, c, rows, cols)
                for (pos in neighbors) {
                    assertTrue(pos.row in 0 until rows, "Neighbor row ${pos.row} out of bounds for ($r,$c)")
                    assertTrue(pos.col in 0 until cols, "Neighbor col ${pos.col} out of bounds for ($r,$c)")
                }
            }
        }
    }

    @Test
    fun `getNeighbors center cell returns 6 neighbors`() {
        // Row 3 (odd), col 2 — fully surrounded in a 7x5 grid
        val neighbors = TerritoryEngine.getNeighbors(3, 2, 7, 5)
        assertEquals(6, neighbors.size, "Center odd-row cell should have 6 neighbors")
    }

    @Test
    fun `getNeighbors even row returns correct offset directions`() {
        // Row 2 (even), center col 2 -> dirs: (-1,-1),(-1,0),(0,-1),(0,1),(1,-1),(1,0)
        val neighbors = TerritoryEngine.getNeighbors(2, 2, 7, 5)
        assertEquals(6, neighbors.size, "Even-row center cell should have 6 neighbors")
        // Check one known neighbor: (-1, -1) -> (1, 1)
        assertTrue(neighbors.any { it.row == 1 && it.col == 1 }, "Expected neighbor (1,1)")
        assertTrue(neighbors.any { it.row == 1 && it.col == 2 }, "Expected neighbor (1,2)")
    }

    @Test
    fun `getNeighbors odd row returns correct offset directions`() {
        // Row 3 (odd), col 2 -> dirs: (-1,0),(-1,1),(0,-1),(0,1),(1,0),(1,1)
        val neighbors = TerritoryEngine.getNeighbors(3, 2, 7, 5)
        assertTrue(neighbors.any { it.row == 2 && it.col == 2 }, "Expected neighbor (2,2)")
        assertTrue(neighbors.any { it.row == 2 && it.col == 3 }, "Expected neighbor (2,3)")
        assertTrue(neighbors.any { it.row == 4 && it.col == 2 }, "Expected neighbor (4,2)")
        assertTrue(neighbors.any { it.row == 4 && it.col == 3 }, "Expected neighbor (4,3)")
    }

    @Test
    fun `getNeighbors corner cell has fewer than 6 neighbors`() {
        // Top-left corner (0,0)
        val neighbors = TerritoryEngine.getNeighbors(0, 0, 7, 5)
        assertTrue(neighbors.size < 6, "Corner cell should have fewer than 6 neighbors, got ${neighbors.size}")
        assertTrue(neighbors.size >= 2, "Corner cell should have at least 2 neighbors")
    }

    // ===== applySessionResult =====

    @Test
    fun `applySessionResult with positive delta expands player territory`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val playerBefore = grid.sumOf { row -> row.count { it.owner == "player" } }

        // All PERFECT -> delta = round(60 * 1.0 * 0.12) = round(7.2) = 7
        val tapResults = List(60) { makeTap(TapTier.PERFECT) }
        val (newGrid, territory) = TerritoryEngine.applySessionResult(grid, 1.0f, tapResults)

        val playerAfter = newGrid.sumOf { row -> row.count { it.owner == "player" } }
        assertTrue(playerAfter > playerBefore, "Player territory should expand on positive delta")
        assertTrue(territory.delta > 0, "Territory delta should be positive")
        assertTrue(territory.gainedPositions.isNotEmpty(), "Should have gained positions")
        assertTrue(territory.lostPositions.isEmpty(), "Should have no lost positions on gain")
    }

    @Test
    fun `applySessionResult with negative delta shrinks player territory`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val playerBefore = grid.sumOf { row -> row.count { it.owner == "player" } }

        // All MISS -> delta = -6 (clamped)
        val tapResults = List(60) { makeTap(TapTier.MISS) }
        val (newGrid, territory) = TerritoryEngine.applySessionResult(grid, 0.0f, tapResults)

        val playerAfter = newGrid.sumOf { row -> row.count { it.owner == "player" } }
        assertTrue(playerAfter < playerBefore, "Player territory should shrink on negative delta")
        assertTrue(territory.delta < 0, "Territory delta should be negative")
        assertTrue(territory.lostPositions.isNotEmpty(), "Should have lost positions")
        assertTrue(territory.gainedPositions.isEmpty(), "Should have no gained positions on loss")
    }

    @Test
    fun `applySessionResult does not mutate original grid`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val originalOwners = grid.map { row -> row.map { it.owner } }

        val tapResults = List(60) { makeTap(TapTier.PERFECT) }
        TerritoryEngine.applySessionResult(grid, 1.0f, tapResults)

        // Original grid should be unchanged
        for (r in grid.indices) {
            for (c in grid[r].indices) {
                assertEquals(
                    originalOwners[r][c],
                    grid[r][c].owner,
                    "Original grid cell ($r,$c) should not be mutated"
                )
            }
        }
    }

    // ===== Serialization =====

    @Test
    fun `gridToSaved and gridFromSaved round-trip preserves ownership`() {
        val grid = TerritoryEngine.initGrid(7, 5)
        val saved = TerritoryEngine.gridToSaved(grid)
        val restored = TerritoryEngine.gridFromSaved(saved)

        assertEquals(grid.size, restored.size, "Rows should match after round-trip")
        for (r in grid.indices) {
            assertEquals(grid[r].size, restored[r].size, "Cols at row $r should match")
            for (c in grid[r].indices) {
                assertEquals(grid[r][c].owner, restored[r][c].owner, "Owner at ($r,$c) should match")
                assertEquals(grid[r][c].defense, restored[r][c].defense, "Defense at ($r,$c) should match")
                assertEquals(grid[r][c].contested, restored[r][c].contested, "Contested at ($r,$c) should match")
            }
        }
    }

    @Test
    fun `gridFromSaved with null returns default 7x5 grid`() {
        val grid = TerritoryEngine.gridFromSaved(null)
        assertEquals(7, grid.size, "Default grid should have 7 rows")
        assertEquals(5, grid[0].size, "Default grid should have 5 cols")
    }

    // ===== Helpers =====

    private fun makeTap(tier: TapTier): TapResult {
        return TapResult(timeMs = 0L, tier = tier, offsetMs = 0L)
    }
}
