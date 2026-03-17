package com.tarksh.rhythm_territory.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.tarksh.rhythm_territory.theme.ColorPlayer
import kotlinx.coroutines.launch

// =============================================================================
// Ripple data
// =============================================================================

private data class RippleState(
    val position: Offset,
    val anim: Animatable<Float, AnimationVector1D>
)

// =============================================================================
// TapZone
// =============================================================================

/**
 * Full-screen transparent tap capture zone.
 *
 * - Fires [onTap] with the current epoch millisecond timestamp immediately on
 *   pointer down (< 1 frame latency from screen touch to callback).
 * - Draws a circular ripple animation at each tap position.
 * - G-02: Draws a bright horizontal hit line at the top edge spanning full width
 *   with a glow effect. The "TAP" label fades out after [tapLabelFadeAfterTaps] taps.
 *
 * @param onTap                  Callback invoked with the tap epoch time in milliseconds.
 * @param modifier               Modifier to size/position the zone (default: fillMaxSize).
 * @param enabled                When false, taps are ignored (e.g. session not started yet).
 * @param tapLabelVisible        Whether to show the "TAP" text label above the hit line.
 * @param hitLineIntensity       Scale factor for hit line brightness (1f = normal, 1.5f = drop phase).
 */
@Composable
fun TapZone(
    onTap: (timeMs: Long) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    enabled: Boolean = true,
    tapLabelVisible: Boolean = true,
    hitLineIntensity: Float = 1f
) {
    val ripples = remember { mutableStateListOf<RippleState>() }
    val scope   = rememberCoroutineScope()

    Box(
        modifier = modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = { offset ->
                        // Fire callback immediately on press (not on release)
                        onTap(System.currentTimeMillis())

                        // Spawn ripple animation using an explicit coroutine scope
                        val anim: Animatable<Float, AnimationVector1D> = Animatable(0f)
                        val ripple = RippleState(position = offset, anim = anim)
                        ripples.add(ripple)

                        scope.launch {
                            anim.animateTo(1f, animationSpec = tween(durationMillis = 350))
                            ripples.remove(ripple)
                        }
                    }
                )
            }
            .drawBehind {
                // ---- G-02: Bright horizontal hit line at the top of the tap zone ----
                val lineY = 0f
                val glowColor = ColorPlayer
                val lineAlpha = (0.75f * hitLineIntensity).coerceIn(0f, 1f)

                // Outermost wide glow layer
                drawLine(
                    brush       = Brush.horizontalGradient(
                        colors  = listOf(
                            Color.Transparent,
                            glowColor.copy(alpha = 0.08f * hitLineIntensity),
                            glowColor.copy(alpha = 0.15f * hitLineIntensity),
                            glowColor.copy(alpha = 0.08f * hitLineIntensity),
                            Color.Transparent
                        )
                    ),
                    start       = Offset(0f, lineY),
                    end         = Offset(size.width, lineY),
                    strokeWidth = 24f
                )

                // Mid glow layer
                drawLine(
                    brush       = Brush.horizontalGradient(
                        colors  = listOf(
                            Color.Transparent,
                            glowColor.copy(alpha = 0.25f * hitLineIntensity),
                            glowColor.copy(alpha = 0.45f * hitLineIntensity),
                            glowColor.copy(alpha = 0.25f * hitLineIntensity),
                            Color.Transparent
                        )
                    ),
                    start       = Offset(0f, lineY),
                    end         = Offset(size.width, lineY),
                    strokeWidth = 10f
                )

                // Bright core line
                drawLine(
                    brush       = Brush.horizontalGradient(
                        colors  = listOf(
                            Color.Transparent,
                            glowColor.copy(alpha = lineAlpha),
                            Color.White.copy(alpha = lineAlpha * 0.9f),
                            glowColor.copy(alpha = lineAlpha),
                            Color.Transparent
                        )
                    ),
                    start       = Offset(0f, lineY),
                    end         = Offset(size.width, lineY),
                    strokeWidth = 3f
                )

                // ---- Ripple animations ----
                for (ripple in ripples) {
                    val progress = ripple.anim.value
                    val maxRadius = size.minDimension * 0.30f

                    // Outer expanding ring
                    drawCircle(
                        color  = ColorPlayer.copy(alpha = (1f - progress) * 0.35f),
                        radius = maxRadius * progress,
                        center = ripple.position,
                        style  = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )

                    // Inner fill ripple
                    drawCircle(
                        color  = ColorPlayer.copy(alpha = (1f - progress) * 0.15f),
                        radius = maxRadius * progress * 0.6f,
                        center = ripple.position
                    )
                }
            }
    )
}
