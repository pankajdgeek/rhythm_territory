package com.tarksh.rhythm_territory

import com.tarksh.rhythm_territory.engine.GhostEngine
import com.tarksh.rhythm_territory.engine.TerritoryEngine
import com.tarksh.rhythm_territory.model.GhostTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GhostEngineTest {

    // ===== generateGhosts =====

    @Test
    fun `generateGhosts returns exactly 3 ghosts`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        assertEquals(3, ghosts.size, "Should generate exactly 3 ghosts")
    }

    @Test
    fun `ghost ids match tiers in order easy med hard`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        assertEquals(GhostTier.EASY.id,   ghosts[0].id, "First ghost should be ghost_easy")
        assertEquals(GhostTier.MEDIUM.id, ghosts[1].id, "Second ghost should be ghost_med")
        assertEquals(GhostTier.HARD.id,   ghosts[2].id, "Third ghost should be ghost_hard")
    }

    @Test
    fun `ghost hues match tier definitions`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        assertEquals(GhostTier.EASY.hue,   ghosts[0].hue, "Easy ghost hue should be 150")
        assertEquals(GhostTier.MEDIUM.hue, ghosts[1].hue, "Med ghost hue should be 30")
        assertEquals(GhostTier.HARD.hue,   ghosts[2].hue, "Hard ghost hue should be 200")
    }

    @Test
    fun `easy ghost accuracy falls within 55 to 65 percent for seed 2026-03-18`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        val acc = ghosts[0].accuracy
        assertTrue(acc >= GhostTier.EASY.minAcc, "Easy accuracy $acc should be >= 0.55")
        assertTrue(acc <= GhostTier.EASY.maxAcc, "Easy accuracy $acc should be <= 0.65")
    }

    @Test
    fun `med ghost accuracy falls within 75 to 85 percent for seed 2026-03-18`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        val acc = ghosts[1].accuracy
        assertTrue(acc >= GhostTier.MEDIUM.minAcc, "Med accuracy $acc should be >= 0.75")
        assertTrue(acc <= GhostTier.MEDIUM.maxAcc, "Med accuracy $acc should be <= 0.85")
    }

    @Test
    fun `hard ghost accuracy falls within 88 to 95 percent for seed 2026-03-18`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        val acc = ghosts[2].accuracy
        assertTrue(acc >= GhostTier.HARD.minAcc, "Hard accuracy $acc should be >= 0.88")
        assertTrue(acc <= GhostTier.HARD.maxAcc, "Hard accuracy $acc should be <= 0.95")
    }

    @Test
    fun `each ghost has 3 hex indices`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        for (ghost in ghosts) {
            assertEquals(3, ghost.hexIndices.size, "${ghost.id} should have 3 hex indices")
        }
    }

    @Test
    fun `easy ghost hex indices are in bottom rows (rows 5 or 6)`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        val easy = ghosts[0]
        for (pos in easy.hexIndices) {
            assertTrue(pos.row >= 5, "Easy ghost hex at row ${pos.row} should be in bottom rows (>= 5)")
        }
    }

    @Test
    fun `med ghost hex indices are in right columns (cols 3 or 4)`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        val med = ghosts[1]
        for (pos in med.hexIndices) {
            assertTrue(pos.col >= 3, "Med ghost hex at col ${pos.col} should be in right cols (>= 3)")
        }
    }

    @Test
    fun `hard ghost hex indices are on the border`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        val hard = ghosts[2]
        for (pos in hard.hexIndices) {
            val onBorder = pos.row == 0 || pos.row == 6 || pos.col == 0 || pos.col == 4
            assertTrue(onBorder, "Hard ghost hex at (${pos.row},${pos.col}) should be on border")
        }
    }

    @Test
    fun `tap offsets length matches tapCount`() {
        val tapCount = 48
        val ghosts = GhostEngine.generateGhosts("2026-03-18", tapCount)
        for (ghost in ghosts) {
            assertEquals(tapCount, ghost.tapOffsets.size,
                "${ghost.id} tapOffsets size should equal tapCount")
        }
    }

    @Test
    fun `tap offsets default to 60 when tapCount not specified`() {
        val ghosts = GhostEngine.generateGhosts("2026-03-18")
        for (ghost in ghosts) {
            assertEquals(60, ghost.tapOffsets.size,
                "${ghost.id} default tapOffsets size should be 60")
        }
    }

    // ===== Determinism =====

    @Test
    fun `generateGhosts is deterministic same seed produces same output`() {
        val ghosts1 = GhostEngine.generateGhosts("2026-03-18")
        val ghosts2 = GhostEngine.generateGhosts("2026-03-18")

        for (i in ghosts1.indices) {
            val g1 = ghosts1[i]
            val g2 = ghosts2[i]
            assertEquals(g1.id,         g2.id,         "Ghost $i id should be deterministic")
            assertEquals(g1.accuracy,   g2.accuracy,   "Ghost $i accuracy should be deterministic")
            assertEquals(g1.hexIndices, g2.hexIndices,  "Ghost $i hexIndices should be deterministic")
            assertEquals(g1.tapOffsets, g2.tapOffsets,  "Ghost $i tapOffsets should be deterministic")
        }
    }

    @Test
    fun `different seeds produce different ghost outputs`() {
        val ghosts1 = GhostEngine.generateGhosts("2026-03-18")
        val ghosts2 = GhostEngine.generateGhosts("2026-03-19")

        // At least one accuracy value should differ
        val anyDifference = ghosts1.zip(ghosts2).any { (g1, g2) ->
            g1.accuracy != g2.accuracy || g1.hexIndices != g2.hexIndices
        }
        assertTrue(anyDifference, "Different seeds should produce different ghosts")
    }

    // ===== resolveContestation (via TerritoryEngine) =====

    @Test
    fun `player wins contestation at 80 percent vs ghost easy at 55 to 65 percent`() {
        val seed = "2026-03-18"
        val ghosts = GhostEngine.generateGhosts(seed)
        val easyGhost = ghosts[0]

        // Sanity check: easy ghost is below 0.80
        assertTrue(easyGhost.accuracy < 0.80f,
            "Easy ghost accuracy ${easyGhost.accuracy} should be < 0.80 for this test to be valid")

        // Build a grid and place easy ghost hexes
        val grid = TerritoryEngine.initGrid()
        val playerAccuracy = 0.80f  // clearly above easy (0.55–0.65)

        val resultGrid = TerritoryEngine.resolveContestation(grid, playerAccuracy, listOf(easyGhost))

        // All of easy ghost's hexes should now belong to player
        for (pos in easyGhost.hexIndices) {
            assertEquals("player", resultGrid[pos.row][pos.col].owner,
                "Hex at (${pos.row},${pos.col}) should flip to player when player wins")
        }
    }

    @Test
    fun `ghost holds on tie within 15 percent margin`() {
        val seed = "2026-03-18"
        val ghosts = GhostEngine.generateGhosts(seed)
        val easyGhost = ghosts[0]

        // Player accuracy is within 15% of ghost accuracy — ghost should hold
        // Use player accuracy just below ghost accuracy (ghost wins)
        val playerAccuracy = easyGhost.accuracy - 0.05f

        // Build a grid where easy ghost's hexes are currently owned by null (neutral)
        val grid = TerritoryEngine.initGrid()

        val resultGrid = TerritoryEngine.resolveContestation(grid, playerAccuracy, listOf(easyGhost))

        // Ghost should keep or reclaim hexes that weren't previously player-owned
        for (pos in easyGhost.hexIndices) {
            val cell = resultGrid[pos.row][pos.col]
            // Ghost wins: hex is either ghost_easy or unchanged player hex
            // Contested flag should be true (within 15%)
            assertTrue(cell.contested,
                "Hex at (${pos.row},${pos.col}) should be contested when accuracy diff <= 0.15")
        }
    }

    @Test
    fun `ghost does not flip player owned hex when ghost wins`() {
        val seed = "2026-03-18"
        val ghosts = GhostEngine.generateGhosts(seed)
        val easyGhost = ghosts[0]

        // Set player accuracy below ghost accuracy so ghost wins
        val playerAccuracy = easyGhost.accuracy - 0.20f

        // Build a grid and manually mark easy ghost's first hex as player-owned
        val grid = TerritoryEngine.initGrid()
        val targetPos = easyGhost.hexIndices[0]
        grid[targetPos.row][targetPos.col] = grid[targetPos.row][targetPos.col].copy(owner = "player")

        val resultGrid = TerritoryEngine.resolveContestation(grid, playerAccuracy, listOf(easyGhost))

        // When ghost wins, a hex already owned by player should remain player's
        assertEquals("player", resultGrid[targetPos.row][targetPos.col].owner,
            "Player-owned hex should not be reclaimed by ghost even when ghost wins (defender advantage)")
    }

    @Test
    fun `hex is marked contested when accuracy diff is exactly 15 percent`() {
        val seed = "2026-03-18"
        val ghosts = GhostEngine.generateGhosts(seed)
        val easyGhost = ghosts[0]

        // Exactly 0.15 below ghost accuracy → tie / contested
        val playerAccuracy = easyGhost.accuracy - 0.15f

        val grid = TerritoryEngine.initGrid()
        val resultGrid = TerritoryEngine.resolveContestation(grid, playerAccuracy, listOf(easyGhost))

        for (pos in easyGhost.hexIndices) {
            assertTrue(resultGrid[pos.row][pos.col].contested,
                "Hex should be contested when |diff| == 0.15")
        }
    }

    @Test
    fun `hex is not contested when player clearly wins by more than 15 percent`() {
        val seed = "2026-03-18"
        val ghosts = GhostEngine.generateGhosts(seed)
        val easyGhost = ghosts[0]

        // Player accuracy is 0.20 above easy ghost — clearly wins, not contested
        val playerAccuracy = easyGhost.accuracy + 0.20f

        val grid = TerritoryEngine.initGrid()
        val resultGrid = TerritoryEngine.resolveContestation(grid, playerAccuracy, listOf(easyGhost))

        for (pos in easyGhost.hexIndices) {
            assertFalse(resultGrid[pos.row][pos.col].contested,
                "Hex should NOT be contested when player wins by > 0.15")
        }
    }

    // ===== Tier range coverage across multiple seeds =====

    @Test
    fun `tier ranges hold across multiple seeds`() {
        val seeds = listOf("2026-03-18", "2026-03-19", "2026-03-20", "2026-03-21", "2026-03-22")
        for (seed in seeds) {
            val ghosts = GhostEngine.generateGhosts(seed)
            assertTrue(ghosts[0].accuracy in GhostTier.EASY.minAcc..GhostTier.EASY.maxAcc,
                "[$seed] Easy accuracy ${ghosts[0].accuracy} out of range")
            assertTrue(ghosts[1].accuracy in GhostTier.MEDIUM.minAcc..GhostTier.MEDIUM.maxAcc,
                "[$seed] Med accuracy ${ghosts[1].accuracy} out of range")
            assertTrue(ghosts[2].accuracy in GhostTier.HARD.minAcc..GhostTier.HARD.maxAcc,
                "[$seed] Hard accuracy ${ghosts[2].accuracy} out of range")
        }
    }
}
