package com.tarksh.rhythm_territory.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tarksh.rhythm_territory.model.HexCell
import com.tarksh.rhythm_territory.model.HexPos
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.theme.ColorHexUnownedStroke
import com.tarksh.rhythm_territory.theme.ownerColor
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// =============================================================================
// Constants
// =============================================================================

private const val GRID_ROWS = 7
private const val GRID_COLS = 5

// =============================================================================
// Geometry helpers
// =============================================================================

/**
 * Compute the centre (x, y) of a flat-top hexagon at [row], [col] given a
 * [hexSize] (circumradius), and canvas offset ([offsetX], [offsetY]).
 *
 * Flat-top layout:
 *   - Horizontal spacing = hexSize * sqrt(3)
 *   - Vertical spacing   = hexSize * 1.5
 *   - Odd rows are shifted right by half a column width
 */
private fun hexCenter(
    row: Int,
    col: Int,
    hexSize: Float,
    offsetX: Float,
    offsetY: Float
): Offset {
    val w = hexSize * sqrt(3f)
    val h = hexSize * 2f
    val x = offsetX + col * w + (if (row % 2 == 1) w / 2f else 0f)
    val y = offsetY + row * h * 0.75f
    return Offset(x, y)
}

/**
 * Build a [Path] for a flat-top regular hexagon centred at [centre] with
 * circumradius [size].
 *
 * Vertex angles for flat-top: 0°, 60°, 120°, 180°, 240°, 300°
 */
private fun hexPath(centre: Offset, size: Float): Path {
    val path = Path()
    for (i in 0 until 6) {
        // Pointy-top: first vertex at -90° (top). Gives sharper, more recognizable hex shape.
        val angleDeg = 60f * i - 30f
        val angleRad = Math.PI.toFloat() / 180f * angleDeg
        val vx = centre.x + size * cos(angleRad)
        val vy = centre.y + size * sin(angleRad)
        if (i == 0) path.moveTo(vx, vy) else path.lineTo(vx, vy)
    }
    path.close()
    return path
}

// =============================================================================
// Color utilities
// =============================================================================

/**
 * Modulate brightness of [base] color by [factor] (1f = unchanged).
 * Works by scaling each RGB channel independently.
 */
private fun modulateBrightness(base: Color, factor: Float): Color = Color(
    red   = (base.red   * factor).coerceIn(0f, 1f),
    green = (base.green * factor).coerceIn(0f, 1f),
    blue  = (base.blue  * factor).coerceIn(0f, 1f),
    alpha = base.alpha
)

// =============================================================================
// HexMapCanvas composable
// =============================================================================

/**
 * Renders a [GRID_ROWS]×[GRID_COLS] hexagonal territory map.
 *
 * Each cell is coloured by [HexCell.owner] using [ownerColor].
 *
 * Animations:
 * - **BPM pulse**: [bpm] beats per minute → brightness oscillates ±10% in sync.
 * - **Contested shimmer**: contested cells alternate lightness ±0.12 on a 250 ms cycle.
 * - **Gain/loss**: per-hex [Animatable] tracks play a 300 ms fade-in/out when a cell
 *   transitions between owned and unowned (driven externally via [hexAnimations]).
 * - **G-04: Reactive tap flash**: recent good taps cause player-owned hexes to briefly
 *   pulse brighter when [lastTapResult] is PERFECT, GREAT, or GOOD.
 * - **G-09: DROP phase intensity**: [isDropPhase] doubles pulse speed and increases glow.
 *
 * @param grid          2-D grid of [HexCell] values. Row-major, up to 7 rows × 5 cols.
 * @param bpm           Current beats-per-minute for the pulse animation. Null = no pulse.
 * @param modifier      Compose [Modifier] applied to the [Canvas].
 * @param hexAnimations Optional snapshot-state map for per-hex gain/loss animation values.
 *                      Key = [HexPos], value = [Animatable]<Float, AnimationVector1D> in [0, 1].
 * @param lastTapResult The most recent tap result (used for G-04 reactive hex flash).
 * @param isDropPhase   True when the session is in the DROP phase — increases visual intensity.
 */
@Composable
fun HexMapCanvas(
    grid: List<List<HexCell>>,
    bpm: Int?,
    modifier: Modifier = Modifier,
    hexAnimations: SnapshotStateMap<HexPos, Animatable<Float, AnimationVector1D>> =
        remember { mutableStateMapOf() },
    lastTapResult: TapResult? = null,
    isDropPhase: Boolean = false
) {
    // ---- BPM pulse ----
    // G-09: DROP phase doubles pulse speed for urgency
    val pulsePeriodMs = if (bpm != null && bpm > 0) {
        val basePeriod = (60_000f / bpm).toInt()
        if (isDropPhase) (basePeriod * 0.5f).toInt() else basePeriod
    } else {
        if (isDropPhase) 400 else 1000
    }

    // G-09: DROP phase expands brightness range for more dramatic pulse
    val pulseMin = if (isDropPhase) 0.85f else 0.92f
    val pulseMax = if (isDropPhase) 1.20f else 1.08f

    val infiniteTransition = rememberInfiniteTransition(label = "bpm-pulse")
    val pulseBrightness by infiniteTransition.animateFloat(
        initialValue  = pulseMin,
        targetValue   = pulseMax,
        animationSpec = infiniteRepeatable(
            animation  = tween(durationMillis = pulsePeriodMs / 2, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // ---- Contested shimmer ----
    val shimmerSpeed = if (isDropPhase) 180 else 250  // G-09: faster shimmer in DROP
    val shimmerBrightness by infiniteTransition.animateFloat(
        initialValue  = 0.88f,
        targetValue   = 1.12f,
        animationSpec = infiniteRepeatable(
            animation  = tween(durationMillis = shimmerSpeed, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    // ---- G-04: Tap flash animation for reactive hex response ----
    val tapFlashAnim = remember { Animatable(0f) }
    val lastTapTier = lastTapResult?.tier
    // Trigger flash on good taps (PERFECT, GREAT, GOOD)
    LaunchedEffect(lastTapResult) {
        if (lastTapTier == TapTier.PERFECT || lastTapTier == TapTier.GREAT || lastTapTier == TapTier.GOOD) {
            tapFlashAnim.snapTo(1f)
            tapFlashAnim.animateTo(0f, animationSpec = tween(durationMillis = 350, easing = LinearEasing))
        } else if (lastTapTier == TapTier.MISS) {
            // Dim flash on miss
            tapFlashAnim.snapTo(-0.3f)
            tapFlashAnim.animateTo(0f, animationSpec = tween(durationMillis = 400, easing = LinearEasing))
        }
    }

    Canvas(modifier = modifier) {
        val canvasWidth = size.width
        val hexSize = canvasWidth / (GRID_COLS * 1.8f)

        // Centre the grid horizontally and vertically
        val gridW = GRID_COLS * hexSize * sqrt(3f)
        val gridH = GRID_ROWS * hexSize * 1.5f + hexSize * 0.5f
        val offsetX = (canvasWidth - gridW) / 2f + hexSize * sqrt(3f) / 2f
        val offsetY = (size.height - gridH) / 2f + hexSize

        val rows = grid.size.coerceAtMost(GRID_ROWS)
        for (row in 0 until rows) {
            val cols = grid[row].size.coerceAtMost(GRID_COLS)
            for (col in 0 until cols) {
                val cell   = grid[row][col]
                val pos    = HexPos(row, col)
                val centre = hexCenter(row, col, hexSize, offsetX, offsetY)
                val path   = hexPath(centre, hexSize * 0.96f) // tight gap for sharp definition

                // Base color from owner
                val baseColor = ownerColor(cell.owner)

                // Apply BPM pulse (only for owned territory cells)
                val pulseColor = if (cell.owner != null) {
                    modulateBrightness(baseColor, pulseBrightness)
                } else {
                    baseColor
                }

                // Apply contested shimmer on top of pulse
                val shimmerColor = if (cell.contested) {
                    modulateBrightness(pulseColor, shimmerBrightness)
                } else {
                    pulseColor
                }

                // G-04: Apply tap flash — player-owned hexes light up on good taps,
                // dim slightly on misses. Non-player owned hexes are not affected.
                val displayColor = if (cell.owner == "player") {
                    val flashValue = tapFlashAnim.value
                    if (flashValue > 0f) {
                        // Brighten on good tap
                        modulateBrightness(shimmerColor, 1f + flashValue * 0.4f)
                    } else if (flashValue < 0f) {
                        // Darken on miss
                        modulateBrightness(shimmerColor, 1f + flashValue * 0.2f)
                    } else {
                        shimmerColor
                    }
                } else {
                    shimmerColor
                }

                // Apply per-hex gain/loss animation alpha overlay
                val animValue = hexAnimations[pos]?.value ?: 1f
                val finalColor = displayColor.copy(
                    alpha = displayColor.alpha * animValue.coerceIn(0f, 1f)
                )

                drawPath(path, color = finalColor, style = Fill)

                // G-04: Extra glow ring on player hexes when there's a fresh good tap
                val flashGlow = tapFlashAnim.value
                if (cell.owner == "player" && flashGlow > 0.05f) {
                    drawPath(
                        path  = path,
                        color = finalColor.copy(alpha = flashGlow * 0.35f),
                        style = Stroke(width = hexSize * 0.12f)
                    )
                }

                // Stroke — owned hexes get a brighter, thicker border for definition
                val strokeColor = if (cell.owner != null) {
                    displayColor.copy(alpha = 0.6f)
                } else {
                    ColorHexUnownedStroke.copy(alpha = 0.4f)
                }
                val strokeWidth = if (cell.owner != null) 2.5f else 1.5f
                drawPath(path, color = strokeColor, style = Stroke(width = strokeWidth))
            }
        }
    }
}

// =============================================================================
// Helper: trigger gain / loss animations for a hex position
// =============================================================================

/**
 * Launches a gain (0→1 over 300 ms) animation for [pos] in [animations].
 * Creates a new [Animatable] if one does not exist for [pos].
 *
 * Call this from a [androidx.compose.runtime.LaunchedEffect] when a hex is
 * captured by the player.
 */
suspend fun triggerGainAnimation(
    pos: HexPos,
    animations: SnapshotStateMap<HexPos, Animatable<Float, AnimationVector1D>>
) {
    val anim = animations.getOrPut(pos) { Animatable(0f) }
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(durationMillis = 300, easing = LinearEasing))
}

/**
 * Launches a loss (1→0 over 300 ms) animation for [pos] in [animations].
 *
 * Call this from a [androidx.compose.runtime.LaunchedEffect] when the player
 * loses a hex.
 */
suspend fun triggerLossAnimation(
    pos: HexPos,
    animations: SnapshotStateMap<HexPos, Animatable<Float, AnimationVector1D>>
) {
    val anim = animations.getOrPut(pos) { Animatable(1f) }
    anim.snapTo(1f)
    anim.animateTo(0f, animationSpec = tween(durationMillis = 300, easing = LinearEasing))
}
