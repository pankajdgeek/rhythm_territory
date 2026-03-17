package com.tarksh.rhythm_territory.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tarksh.rhythm_territory.model.Ghost
import com.tarksh.rhythm_territory.model.TapTarget
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.theme.ColorGhostEasy
import com.tarksh.rhythm_territory.theme.ColorGhostHard
import com.tarksh.rhythm_territory.theme.ColorGhostMed
import com.tarksh.rhythm_territory.theme.ColorTierGood
import com.tarksh.rhythm_territory.theme.ColorTierGreat
import com.tarksh.rhythm_territory.theme.ColorTierMiss
import com.tarksh.rhythm_territory.theme.ColorTierPerfect
import com.tarksh.rhythm_territory.theme.oklchToColor

// =============================================================================
// Constants
// =============================================================================

/** Vertical position of the tap target line (fraction of canvas height). */
private const val TARGET_Y_FRACTION = 0.85f

/**
 * Radius of approach circles in pixels (G-01: at least 2x previous size).
 * The main circle is ~96px vs previous 48px — doubled.
 */
private const val CIRCLE_RADIUS = 52f

/** Faint vertical track/lane lines for visual guides (G-01). */
private val TRACK_POSITIONS = listOf(0.35f, 0.50f, 0.65f)
private const val TRACK_LINE_ALPHA = 0.06f

/** Ghost indicator horizontal offset from center lane (G-08). */
private const val GHOST_OFFSET_X = 40f

/** Ghost opacity (G-08: 0.25 opacity per spec). */
private const val GHOST_ALPHA = 0.25f

/**
 * Minimum vertical separation between note circles to prevent overlap (G-07).
 * When two notes are within this pixel distance, the second is offset horizontally.
 */
private const val MIN_VERTICAL_SEPARATION_PX = 110f

/** Horizontal offset applied to rapid double-tap notes (G-07). */
private const val DOUBLE_TAP_HORIZONTAL_OFFSET = 48f

// =============================================================================
// ApproachIndicators
// =============================================================================

/**
 * Draws falling circles that approach the tap target line from the top.
 *
 * Each [TapTarget] in [upcomingTargets] is visualised as a circle that starts
 * at the top of the canvas and travels to [TARGET_Y_FRACTION] of the height
 * over [approachMs] milliseconds.
 *
 * Changes from original:
 *  - G-01: Indicators are 2x larger, lane lines more visible.
 *  - G-07: Spacing rules — horizontally offset rapid double-taps so they don't overlap.
 *  - G-08: Ghost tap indicators rendered as faint dashed rings alongside player notes.
 *
 * @param upcomingTargets  Ordered list of targets yet to pass the tap line.
 * @param elapsedMs        Current session elapsed time in ms (drives animation start).
 * @param approachMs       Time in ms that each circle takes to travel to the hit line.
 * @param hitResults       Map from target index in [upcomingTargets] to [TapTier].
 * @param ghosts           Active ghost data for showing ghost tap indicators.
 * @param modifier         Modifier (default: fillMaxSize).
 */
@Composable
fun ApproachIndicators(
    upcomingTargets: List<TapTarget>,
    elapsedMs: Long,
    approachMs: Int = 1200,
    hitResults: Map<Int, TapTier> = emptyMap(),
    ghosts: List<Ghost> = emptyList(),
    modifier: Modifier = Modifier.fillMaxSize()
) {
    data class CircleAnim(
        val target: TapTarget,
        val index: Int,
        val anim: Animatable<Float, AnimationVector1D>
    )

    val circleAnims = remember { mutableStateListOf<CircleAnim>() }

    // Keep circleAnims in sync with upcomingTargets
    LaunchedEffect(upcomingTargets) {
        // Remove stale entries
        val currentTargetTimes = upcomingTargets.map { it.timeMs }.toSet()
        circleAnims.removeAll { it.target.timeMs !in currentTargetTimes }

        // Add new entries that don't already have an animation
        val animatedTimes = circleAnims.map { it.target.timeMs }.toSet()
        for ((idx, target) in upcomingTargets.withIndex()) {
            if (target.timeMs !in animatedTimes) {
                val remainingMs = (target.timeMs - elapsedMs).coerceAtLeast(0L)
                val startProgress = ((approachMs - remainingMs).toFloat() / approachMs)
                    .coerceIn(0f, 1f)
                val anim: Animatable<Float, AnimationVector1D> = Animatable(startProgress)
                circleAnims.add(CircleAnim(target, idx, anim))
            }
        }
    }

    // Drive each animation forward
    for (circleAnim in circleAnims) {
        key(circleAnim.target.timeMs) {
            LaunchedEffect(circleAnim.target.timeMs) {
                val remainingMs = (circleAnim.target.timeMs - elapsedMs).coerceAtLeast(0L).toInt()
                val durationMs  = remainingMs.coerceAtMost(approachMs)
                if (circleAnim.anim.value < 1f) {
                    circleAnim.anim.animateTo(
                        targetValue   = 1f,
                        animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                    )
                }
            }
        }
    }

    // Resolve ghost colors by tier index
    val ghostColors = remember(ghosts) {
        ghosts.mapIndexed { idx, ghost ->
            val hue = ghost.hue.toFloat()
            oklchToColor(l = 0.60f, c = 0.15f, h = hue)
        }
    }

    Canvas(modifier = modifier) {
        val targetY = size.height * TARGET_Y_FRACTION
        val centerX = size.width / 2f

        // ---- Draw faint vertical track/lane lines (G-01) ----
        for (fraction in TRACK_POSITIONS) {
            val trackX = size.width * fraction
            drawLine(
                color       = Color.White.copy(alpha = TRACK_LINE_ALPHA),
                start       = Offset(trackX, 0f),
                end         = Offset(trackX, size.height),
                strokeWidth = 1.5f
            )
        }

        // Pre-compute Y positions for overlap detection (G-07)
        val circlesByProgress = circleAnims.sortedBy { it.anim.value }
        val yPositions = circlesByProgress.map { it.anim.value * targetY }

        for ((sortedIdx, circleAnim) in circlesByProgress.withIndex()) {
            val progress = circleAnim.anim.value
            val y = progress * targetY

            // G-07: Detect proximity to previous note — apply horizontal offset for double-taps
            val prevY = if (sortedIdx > 0) yPositions[sortedIdx - 1] else -9999f
            val tooClose = (y - prevY) < MIN_VERTICAL_SEPARATION_PX && (y - prevY) >= 0f
            val xOffset = if (tooClose) DOUBLE_TAP_HORIZONTAL_OFFSET else 0f

            // Color: default = player accent; override on hit
            val tier = hitResults[circleAnim.index]
            val color = when (tier) {
                TapTier.PERFECT -> ColorTierPerfect
                TapTier.GREAT   -> ColorTierGreat
                TapTier.GOOD    -> ColorTierGood
                TapTier.OK      -> ColorTierGood.copy(alpha = 0.7f)
                TapTier.MISS    -> ColorTierMiss
                null            -> ColorTierGreat.copy(alpha = 0.9f)
            }

            // Alpha: fade out after passing target line
            val alpha = if (progress < 0.92f) {
                1f
            } else {
                (1f - (progress - 0.92f) / 0.08f).coerceIn(0f, 1f)
            }

            // Size based on proximity to target line (G-01: grow as they approach)
            val sizeMultiplier = if (progress < 0.4f) {
                0.6f + (progress / 0.4f) * 0.4f  // 60% → 100% size as it approaches
            } else {
                1f
            }
            val scaledRadius = CIRCLE_RADIUS * sizeMultiplier
            val noteX = centerX + xOffset

            // ---- Draw connecting line for rapid double-taps (G-07) ----
            if (tooClose && xOffset != 0f) {
                val connectorAlpha = alpha * 0.4f
                drawLine(
                    color       = color.copy(alpha = connectorAlpha),
                    start       = Offset(centerX, prevY),
                    end         = Offset(noteX, y),
                    strokeWidth = 2f
                )
            }

            // ---- Main glow halo (G-01: glow effect) ----
            drawCircle(
                color  = color.copy(alpha = alpha * 0.18f),
                radius = scaledRadius * 1.6f,
                center = Offset(noteX, y)
            )

            // ---- Filled indicator circle (G-01: larger, gradient-like layering) ----
            drawCircle(
                color  = color.copy(alpha = alpha * 0.35f),
                radius = scaledRadius,
                center = Offset(noteX, y)
            )

            // Brighter inner fill
            drawCircle(
                color  = color.copy(alpha = alpha * 0.75f),
                radius = scaledRadius * 0.55f,
                center = Offset(noteX, y)
            )

            // ---- Ring outline (G-01: thicker border) ----
            drawCircle(
                color  = color.copy(alpha = alpha * 0.85f),
                radius = scaledRadius,
                style  = Stroke(width = 3f),
                center = Offset(noteX, y)
            )

            // ---- Ghost indicators (G-08): faint dashed rings at ghost timing positions ----
            for ((gIdx, ghost) in ghosts.withIndex()) {
                val ghostColor = if (gIdx < ghostColors.size) ghostColors[gIdx] else ColorGhostEasy
                val ghostX = noteX - GHOST_OFFSET_X - (gIdx * 20f)
                drawDashedCircle(
                    color       = ghostColor.copy(alpha = GHOST_ALPHA * alpha),
                    radius      = scaledRadius * 0.9f,
                    center      = Offset(ghostX, y),
                    dashLength  = 3f,
                    gapLength   = 3f,
                    strokeWidth = 1.5f
                )
            }
        }

        // ---- Static target-line guide ring ----
        drawCircle(
            color  = ColorTierPerfect.copy(alpha = 0.25f),
            radius = CIRCLE_RADIUS + 14f,
            style  = Stroke(width = 1.5f),
            center = Offset(centerX, targetY)
        )
        // Inner target guide dot
        drawCircle(
            color  = ColorTierPerfect.copy(alpha = 0.12f),
            radius = CIRCLE_RADIUS * 0.4f,
            center = Offset(centerX, targetY)
        )
    }
}

/**
 * Helper function to draw a dashed circle on a DrawScope.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDashedCircle(
    color: Color,
    radius: Float,
    center: Offset,
    dashLength: Float,
    gapLength: Float,
    strokeWidth: Float
) {
    val circumference = 2f * kotlin.math.PI.toFloat() * radius
    val dashPeriod = dashLength + gapLength
    val dashCount = (circumference / dashPeriod).toInt().coerceAtLeast(1)

    for (i in 0 until dashCount) {
        val angleStart = (i * dashPeriod / circumference) * 360f
        val angleEnd = ((i * dashPeriod + dashLength) / circumference) * 360f

        val startRad = Math.toRadians(angleStart.toDouble()).toFloat()
        val endRad = Math.toRadians(angleEnd.toDouble()).toFloat()

        val startX = center.x + radius * kotlin.math.cos(startRad.toDouble()).toFloat()
        val startY = center.y + radius * kotlin.math.sin(startRad.toDouble()).toFloat()
        val endX = center.x + radius * kotlin.math.cos(endRad.toDouble()).toFloat()
        val endY = center.y + radius * kotlin.math.sin(endRad.toDouble()).toFloat()

        drawLine(
            color       = color,
            start       = Offset(startX, startY),
            end         = Offset(endX, endY),
            strokeWidth = strokeWidth
        )
    }
}
