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
 *
 * @param onTap     Callback invoked with the tap epoch time in milliseconds.
 * @param modifier  Modifier to size/position the zone (default: fillMaxSize).
 * @param enabled   When false, taps are ignored (e.g. session not started yet).
 */
@Composable
fun TapZone(
    onTap: (timeMs: Long) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    enabled: Boolean = true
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
                            anim.animateTo(1f, animationSpec = tween(durationMillis = 400))
                            ripples.remove(ripple)
                        }
                    }
                )
            }
            .drawBehind {
                for (ripple in ripples) {
                    val progress = ripple.anim.value
                    val maxRadius = size.minDimension * 0.25f
                    drawCircle(
                        color  = ColorPlayer.copy(alpha = (1f - progress) * 0.5f),
                        radius = maxRadius * progress,
                        center = ripple.position
                    )
                }
            }
    )
}
