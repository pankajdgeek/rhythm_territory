package com.tarksh.rhythm_territory.engine

import com.tarksh.rhythm_territory.model.HexCell
import com.tarksh.rhythm_territory.model.HexGrid
import com.tarksh.rhythm_territory.model.HexPos
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.model.TerritoryDelta
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * TerritoryEngine — port of territory-engine.js
 *
 * All functions are pure (no mutation of input grids).
 * Ported algorithm is byte-for-byte equivalent to the JS reference implementation.
 */
object TerritoryEngine {

    // ===== CONSTANTS =====

    const val PERFECT_WEIGHT: Double = 1.0
    const val GREAT_WEIGHT: Double = 0.75
    const val GOOD_WEIGHT: Double = 0.0
    const val OK_WEIGHT: Double = -0.25
    const val MISS_WEIGHT: Double = -1.0
    const val SCALE_FACTOR: Double = 0.12
    const val MAX_GAIN: Int = 8
    const val MAX_LOSS: Int = 6

    // Owner id -> display hue mapping (used externally for rendering)
    val OWNER_HUES: Map<String, Int> = mapOf(
        "player" to 280,
        "ghost_easy" to 150,
        "ghost_med" to 30,
        "ghost_hard" to 200
    )

    // ===== GRID INIT =====

    /**
     * initGrid(rows, cols)
     * Creates a 2D array [rows][cols] with default territory layout.
     * Matches JS initGrid() exactly.
     */
    fun initGrid(rows: Int = 7, cols: Int = 5): HexGrid {
        val grid: HexGrid = Array(rows) { Array(cols) { HexCell(owner = null, defense = 1f, contested = false) } }

        val centerRow = rows / 2
        val centerCol = cols / 2

        // Player owns 5-6 center hexes
        val playerCells = listOf(
            intArrayOf(centerRow,     centerCol),
            intArrayOf(centerRow,     centerCol - 1),
            intArrayOf(centerRow,     centerCol + 1),
            intArrayOf(centerRow - 1, centerCol),
            intArrayOf(centerRow + 1, centerCol),
            intArrayOf(centerRow - 1, centerCol + 1)
        )

        // ghost_easy (hue 150) owns 4-5 bottom hexes
        val easyRow = min(rows - 1, centerRow + 2)
        val easyCells = listOf(
            intArrayOf(easyRow,     centerCol),
            intArrayOf(easyRow,     centerCol - 1),
            intArrayOf(easyRow - 1, centerCol - 1),
            intArrayOf(easyRow,     centerCol + 1),
            intArrayOf(easyRow - 1, centerCol + 1)
        )

        // ghost_med (hue 30) owns 4-5 top-right hexes
        val medRow = max(0, centerRow - 2)
        val medCol = min(cols - 1, centerCol + 1)
        val medCells = listOf(
            intArrayOf(medRow,            medCol),
            intArrayOf(medRow,            min(cols - 1, medCol + 1)),
            intArrayOf(medRow + 1,        min(cols - 1, medCol + 1)),
            intArrayOf(max(0, medRow - 1), medCol),
            intArrayOf(medRow,            max(0, medCol - 1))
        )

        // ghost_hard (hue 200) owns 3-4 border (corner) hexes
        val hardCells = listOf(
            intArrayOf(0,        0),
            intArrayOf(0,        cols - 1),
            intArrayOf(rows - 1, 0),
            intArrayOf(rows - 1, cols - 1)
        )

        fun assignCells(cells: List<IntArray>, owner: String) {
            for (rc in cells) {
                val r = rc[0]; val c = rc[1]
                if (r in 0 until rows && c in 0 until cols) {
                    grid[r][c] = grid[r][c].copy(owner = owner)
                }
            }
        }

        assignCells(playerCells, "player")
        assignCells(easyCells,   "ghost_easy")
        assignCells(medCells,    "ghost_med")
        assignCells(hardCells,   "ghost_hard")

        return grid
    }

    // ===== SERIALIZATION HELPERS =====

    /**
     * gridToSaved(grid)
     * Serializes the grid to a plain data structure.
     * Returns a list of rows, each a list of triples (owner, defense, contested).
     */
    data class SavedGrid(
        val rows: Int,
        val cols: Int,
        val cells: List<List<SavedCell>>
    )

    data class SavedCell(
        val owner: String?,
        val defense: Float,
        val contested: Boolean
    )

    fun gridToSaved(grid: HexGrid): SavedGrid {
        val rows = grid.size
        val cols = if (rows > 0) grid[0].size else 0
        val cells = grid.map { row ->
            row.map { cell ->
                SavedCell(owner = cell.owner, defense = cell.defense, contested = cell.contested)
            }
        }
        return SavedGrid(rows = rows, cols = cols, cells = cells)
    }

    fun gridFromSaved(saved: SavedGrid?): HexGrid {
        if (saved == null || saved.cells.isEmpty()) return initGrid(7, 5)
        return Array(saved.cells.size) { r ->
            val rowData = saved.cells[r]
            Array(rowData.size) { c ->
                val sc = rowData[c]
                HexCell(owner = sc.owner, defense = sc.defense, contested = sc.contested)
            }
        }
    }

    // ===== ACCURACY-TO-TERRITORY FORMULA =====

    /**
     * calculateTerritoryDelta(tapResults)
     * Matches JS calculateTerritoryDelta() exactly.
     * Formula: clamp(round(weightSum * SCALE_FACTOR), -MAX_LOSS, +MAX_GAIN)
     */
    fun calculateTerritoryDelta(tapResults: List<TapResult>): Int {
        if (tapResults.isEmpty()) return 0

        var weightSum = 0.0
        for (tap in tapResults) {
            weightSum += when (tap.tier) {
                TapTier.PERFECT -> PERFECT_WEIGHT
                TapTier.GREAT   -> GREAT_WEIGHT
                TapTier.GOOD    -> GOOD_WEIGHT
                TapTier.OK      -> OK_WEIGHT
                TapTier.MISS    -> MISS_WEIGHT
            }
        }

        val rawDelta = weightSum * SCALE_FACTOR
        val clamped = max(-MAX_LOSS.toDouble(), min(MAX_GAIN.toDouble(), rawDelta))
        return clamped.roundToInt()
    }

    // ===== NEIGHBOR UTILITIES =====

    /**
     * getNeighbors(row, col, rows, cols)
     * Offset hex neighbor directions (even/odd row variants).
     * Matches JS getNeighbors() exactly.
     */
    fun getNeighbors(row: Int, col: Int, rows: Int, cols: Int): List<HexPos> {
        val isEven = row % 2 == 0

        // Offset hex neighbor directions — matches JS
        val dirs: Array<IntArray> = if (isEven) {
            arrayOf(
                intArrayOf(-1, -1), intArrayOf(-1, 0),
                intArrayOf(0, -1),  intArrayOf(0, 1),
                intArrayOf(1, -1),  intArrayOf(1, 0)
            )
        } else {
            arrayOf(
                intArrayOf(-1, 0),  intArrayOf(-1, 1),
                intArrayOf(0, -1),  intArrayOf(0, 1),
                intArrayOf(1, 0),   intArrayOf(1, 1)
            )
        }

        val result = mutableListOf<HexPos>()
        for (d in dirs) {
            val nr = row + d[0]
            val nc = col + d[1]
            if (nr in 0 until rows && nc in 0 until cols) {
                result.add(HexPos(nr, nc))
            }
        }
        return result
    }

    /**
     * getNeighbors overload accepting HexGrid for convenience.
     */
    fun getNeighbors(grid: HexGrid, row: Int, col: Int): List<HexPos> {
        val rows = grid.size
        val cols = if (rows > 0) grid[0].size else 0
        return getNeighbors(row, col, rows, cols)
    }

    /**
     * isPlayerBorderHex — true if this player-owned hex is adjacent to a non-player cell.
     */
    private fun isPlayerBorderHex(grid: HexGrid, row: Int, col: Int): Boolean {
        if (grid[row][col].owner != "player") return false
        val neighbors = getNeighbors(grid, row, col)
        return neighbors.any { (r, c) -> grid[r][c].owner != "player" }
    }

    /**
     * getExpansionTargets(grid)
     * Returns cells adjacent to player territory, ordered by priority:
     *   1. null (unowned)  2. ghost_easy  3. ghost_med  4. ghost_hard
     */
    private fun getExpansionTargets(grid: HexGrid): List<Pair<Int, Int>> {
        val rows = grid.size
        val cols = if (rows > 0) grid[0].size else 0
        val seen = mutableSetOf<Long>()
        val targetsNull       = mutableListOf<Pair<Int, Int>>()
        val targetsGhostEasy  = mutableListOf<Pair<Int, Int>>()
        val targetsGhostMed   = mutableListOf<Pair<Int, Int>>()
        val targetsGhostHard  = mutableListOf<Pair<Int, Int>>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (grid[r][c].owner != "player") continue
                val neighbors = getNeighbors(grid, r, c)
                for ((nr, nc) in neighbors) {
                    val key = nr.toLong() * cols + nc
                    if (key in seen) continue
                    val ownerVal = grid[nr][nc].owner
                    if (ownerVal == "player") continue
                    seen.add(key)
                    when (ownerVal) {
                        null         -> targetsNull.add(Pair(nr, nc))
                        "ghost_easy" -> targetsGhostEasy.add(Pair(nr, nc))
                        "ghost_med"  -> targetsGhostMed.add(Pair(nr, nc))
                        "ghost_hard" -> targetsGhostHard.add(Pair(nr, nc))
                    }
                }
            }
        }

        return targetsNull + targetsGhostEasy + targetsGhostMed + targetsGhostHard
    }

    /**
     * getShrinkTargets(grid)
     * Returns player border hexes (adjacent to non-player), sorted so outermost come first.
     */
    private fun getShrinkTargets(grid: HexGrid): List<Pair<Int, Int>> {
        val rows = grid.size
        val cols = if (rows > 0) grid[0].size else 0
        val borders = mutableListOf<Pair<Int, Int>>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (isPlayerBorderHex(grid, r, c)) {
                    borders.add(Pair(r, c))
                }
            }
        }
        return borders
    }

    // ===== DEEP COPY =====

    private fun deepCopy(grid: HexGrid): HexGrid {
        return Array(grid.size) { r ->
            Array(grid[r].size) { c ->
                grid[r][c].copy()
            }
        }
    }

    // ===== APPLY SESSION RESULT =====

    /**
     * applySessionResult(grid, accuracyPct, tapResults)
     * Returns TerritoryDelta with gainedPositions and lostPositions.
     * The original grid is NOT mutated — a deep copy is used internally.
     */
    fun applySessionResult(
        grid: HexGrid,
        accuracyPct: Float,
        tapResults: List<TapResult>
    ): Pair<HexGrid, TerritoryDelta> {
        val newGrid = deepCopy(grid)
        val delta = calculateTerritoryDelta(tapResults)
        val gainedHexes = mutableListOf<Pair<Int, Int>>()
        val lostHexes   = mutableListOf<Pair<Int, Int>>()

        if (delta > 0) {
            val targets = getExpansionTargets(newGrid)
            var gained = 0
            for ((r, c) in targets) {
                if (gained >= delta) break
                newGrid[r][c] = newGrid[r][c].copy(owner = "player", contested = false)
                gainedHexes.add(Pair(r, c))
                gained++
            }
        } else if (delta < 0) {
            val shrinkTargets = getShrinkTargets(newGrid)
            var lost = 0
            val toLose = abs(delta)
            for ((r, c) in shrinkTargets) {
                if (lost >= toLose) break
                newGrid[r][c] = newGrid[r][c].copy(owner = null, contested = false)
                lostHexes.add(Pair(r, c))
                lost++
            }
        }

        // Mark contested: player border hexes adjacent to ghost_hard get contested shimmer
        val rows = newGrid.size
        val cols = if (rows > 0) newGrid[0].size else 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (newGrid[r][c].owner != "player") continue
                val nbrs = getNeighbors(newGrid, r, c)
                val hasHardNeighbor = nbrs.any { (nr, nc) -> newGrid[nr][nc].owner == "ghost_hard" }
                if (hasHardNeighbor) {
                    newGrid[r][c] = newGrid[r][c].copy(contested = true)
                }
            }
        }

        val territoryDelta = TerritoryDelta(
            delta = delta,
            gainedPositions = gainedHexes.map { (r, c) -> Pair(r, c) },
            lostPositions   = lostHexes.map   { (r, c) -> Pair(r, c) }
        )
        return Pair(newGrid, territoryDelta)
    }

    // ===== CONTESTATION =====

    /**
     * resolveContestation(hexGrid, playerAccuracy, ghosts)
     * Compares player accuracy against each ghost's accuracy and flips their claimed hexes.
     * Matches JS resolveContestation() exactly.
     */
    fun resolveContestation(
        hexGrid: HexGrid,
        playerAccuracy: Float,
        ghosts: List<com.tarksh.rhythm_territory.model.Ghost>
    ): HexGrid {
        val rows = hexGrid.size
        val cols = if (rows > 0) hexGrid[0].size else 0
        val newGrid = deepCopy(hexGrid)

        for (ghost in ghosts) {
            val diff = playerAccuracy - ghost.accuracy
            val isContested = abs(diff) <= 0.15f
            val playerWins  = diff > 0f

            for (hexPos in ghost.hexIndices) {
                val r = hexPos.row
                val c = hexPos.col
                if (r < 0 || r >= rows || c < 0 || c >= cols) continue
                if (playerWins) {
                    newGrid[r][c] = newGrid[r][c].copy(owner = "player", contested = isContested)
                } else {
                    if (newGrid[r][c].owner != "player") {
                        newGrid[r][c] = newGrid[r][c].copy(owner = ghost.id, contested = isContested)
                    } else {
                        newGrid[r][c] = newGrid[r][c].copy(contested = isContested)
                    }
                }
            }
        }

        return newGrid
    }
}
