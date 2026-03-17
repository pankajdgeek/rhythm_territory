package com.tarksh.rhythm_territory.engine

import com.tarksh.rhythm_territory.model.Ghost
import com.tarksh.rhythm_territory.model.GhostTier
import com.tarksh.rhythm_territory.model.HexPos
import com.tarksh.rhythm_territory.util.SeededRandom
import kotlin.math.roundToInt

/**
 * GhostEngine — port of the generateGhosts() function in territory-engine.js.
 *
 * Generates 3 deterministic synthetic ghost competitors from a beat seed.
 * resolveContestation() lives in TerritoryEngine to avoid circular dependencies
 * (it requires HexGrid + Ghost, both already imported there).
 */
object GhostEngine {

    private const val ROWS = 7
    private const val COLS = 5

    /**
     * generateGhosts(beatSeed, tapCount)
     *
     * Port of territory-engine.js generateGhosts().
     *
     * Algorithm (must match JS byte-for-byte):
     *   rng = SeededRandom(beatSeed + "_ghosts")
     *   1. Pick 3 unique flat indices from bottomIndices (rows >= 5) for easy
     *   2. Pick 3 unique flat indices from rightIndices (cols >= 3) minus easy set for med
     *   3. Pick 3 unique flat indices from borderIndices minus easy/med sets for hard
     *   4. Draw accuracy values: easy = 0.55 + rng()*0.10, med = 0.75 + rng()*0.10, hard = 0.88 + rng()*0.07
     *   5. For each ghost, generate tapCount offsets using two-call average:
     *        raw = ((rng() + rng()) / 2 - 0.5) * 2 * maxOffset
     *        offset = round(raw)   where maxOffset = round(150 * (1 - accuracy))
     *
     * hexIndices stored as HexPos(row, col) converted from flat index (flatIdx / COLS, flatIdx % COLS).
     * tapOffsets stored as Float (rounded to nearest int value, cast to Float).
     */
    fun generateGhosts(beatSeed: String, tapCount: Int = 60): List<Ghost> {
        val rng = SeededRandom(beatSeed + "_ghosts")

        // Build candidate flat-index pools by zone (matches JS)
        val bottomIndices = mutableListOf<Int>()  // rows 5-6
        val rightIndices  = mutableListOf<Int>()  // cols 3-4
        val borderIndices = mutableListOf<Int>()  // row 0, row ROWS-1, col 0, col COLS-1

        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                val flatIdx = r * COLS + c
                if (r >= 5)                                                         bottomIndices.add(flatIdx)
                if (c >= 3)                                                         rightIndices.add(flatIdx)
                if (r == 0 || r == ROWS - 1 || c == 0 || c == COLS - 1)           borderIndices.add(flatIdx)
            }
        }

        // Pick N unique flat indices from a pool using rng — matches JS pickIndices()
        fun pickIndices(candidates: List<Int>, count: Int): List<Int> {
            val pool = candidates.toMutableList()
            val picked = mutableListOf<Int>()
            val n = minOf(count, pool.size)
            repeat(n) {
                val idx = (rng.nextFloat() * pool.size).toInt()
                picked.add(pool[idx])
                pool.removeAt(idx)
            }
            return picked
        }

        // Pick hex indices per zone, removing overlaps in priority order
        val easyPicked = pickIndices(bottomIndices, 3)
        val easySet    = easyPicked.toSet()

        val medCandidates = rightIndices.filter { it !in easySet }
        val medPicked     = pickIndices(medCandidates, 3)
        val medSet        = medPicked.toSet()

        val hardCandidates = borderIndices.filter { it !in easySet && it !in medSet }
        val hardPicked     = pickIndices(hardCandidates, 3)

        // Accuracy values — seeded within tier ranges (matches JS)
        val easyAcc = 0.55 + rng.nextFloat() * 0.10   // 0.55–0.65
        val medAcc  = 0.75 + rng.nextFloat() * 0.10   // 0.75–0.85
        val hardAcc = 0.88 + rng.nextFloat() * 0.07   // 0.88–0.95

        // Round to 3 decimal places — matches JS Math.round(acc * 1000) / 1000
        fun roundAcc(v: Double): Float = (kotlin.math.round(v * 1000.0) / 1000.0).toFloat()

        // tapOffsets: matches JS generateOffsets() exactly
        fun generateOffsets(accuracy: Double): List<Float> {
            val maxOffset = kotlin.math.round(150.0 * (1.0 - accuracy))
            return List(tapCount) {
                val raw = ((rng.nextFloat() + rng.nextFloat()) / 2.0 - 0.5) * 2.0 * maxOffset
                kotlin.math.round(raw).toFloat()
            }
        }

        // Convert flat index to HexPos
        fun flatToHexPos(flatIdx: Int): HexPos = HexPos(row = flatIdx / COLS, col = flatIdx % COLS)

        return listOf(
            Ghost(
                id         = GhostTier.EASY.id,
                hue        = GhostTier.EASY.hue,
                accuracy   = roundAcc(easyAcc),
                tapOffsets = generateOffsets(easyAcc),
                hexIndices = easyPicked.map(::flatToHexPos)
            ),
            Ghost(
                id         = GhostTier.MEDIUM.id,
                hue        = GhostTier.MEDIUM.hue,
                accuracy   = roundAcc(medAcc),
                tapOffsets = generateOffsets(medAcc),
                hexIndices = medPicked.map(::flatToHexPos)
            ),
            Ghost(
                id         = GhostTier.HARD.id,
                hue        = GhostTier.HARD.hue,
                accuracy   = roundAcc(hardAcc),
                tapOffsets = generateOffsets(hardAcc),
                hexIndices = hardPicked.map(::flatToHexPos)
            )
        )
    }
}
