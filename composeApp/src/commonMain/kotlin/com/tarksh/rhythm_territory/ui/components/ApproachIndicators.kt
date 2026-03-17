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
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tarksh.rhythm_territory.model.TapTarget
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.theme.ColorTierGood
import com.tarksh.rhythm_territory.theme.ColorTierGreat
import com.tarksh.rhythm_territory.theme.ColorTierMiss
import com.tarksh.rhythm_territory.theme.ColorTierPerfect

// =============================================================================
// Constants
// =============================================================================

/** Vertical position of the tap target line (fraction of canvas height). */
private const val TARGET_Y_FRACTION = 0.80f

/** Radius of approach circles in pixels. */
private const val CIRCLE_RADIUS = 28f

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
 * When a target is hit, the [hitResults] map should contain its index with the
 * resulting [TapTier] so the circle can flash the appropriate feedback color.
 *
 * @param upcomingTargets  Ordered list of targets yet to pass the tap line.
 * @param elapsedMs        Current session elapsed time in ms (drives animation start).
 * @param approachMs       Time in ms that each circle takes to travel to the hit line.
 * @param hitResults       Map from target index in [upcomingTargets] to [TapTier].
 * @param modifier         Modifier (default: fillMaxSize).
 */
@Composable
fun ApproachIndicators(
    upcomingTargets: List<TapTarget>,
    elapsedMs: Long,
    approachMs: Int = 1200,
    hitResults: Map<Int, TapTier> = emptyMap(),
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

    Canvas(modifier = modifier) {
        val targetY = size.height * TARGET_Y_FRACTION

        for (circleAnim in circleAnims) {
            val progress = circleAnim.anim.value
            val y = progress * targetY  // travels from 0 to targetY

            // Color: default = player accent; override on hit
            val tier = hitResults[circleAnim.index]
            val color = when (tier) {
                TapTier.PERFECT -> ColorTierPerfect
                TapTier.GREAT   -> ColorTierGreat
                TapTier.GOOD    -> ColorTierGood
                TapTier.OK      -> ColorTierGood.copy(alpha = 0.7f)
                TapTier.MISS    -> ColorTierMiss
                null            -> ColorTierGreat.copy(alpha = 0.85f)
            }

            // Alpha: fade out after passing target line
            val alpha = if (progress < 0.95f) {
                1f
            } else {
                (1f - (progress - 0.95f) / 0.05f).coerceIn(0f, 1f)
            }

            drawCircle(
                color  = color.copy(alpha = alpha),
                radius = CIRCLE_RADIUS,
                center = Offset(size.width / 2f, y)
            )

            // Ring outline
            drawCircle(
                color  = color.copy(alpha = alpha * 0.4f),
                radius = CIRCLE_RADIUS + 6f,
                style  = Stroke(width = 2f),
                center = Offset(size.width / 2f, y)
            )
        }

        // Draw static target-line indicator
        drawCircle(
            color  = ColorTierPerfect.copy(alpha = 0.3f),
            radius = CIRCLE_RADIUS + 10f,
            style  = Stroke(width = 1f),
            center = Offset(size.width / 2f, targetY)
        )
    }
}
