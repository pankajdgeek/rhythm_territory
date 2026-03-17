package com.tarksh.rhythm_territory.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.theme.ColorTierGood
import com.tarksh.rhythm_territory.theme.ColorTierGreat
import com.tarksh.rhythm_territory.theme.ColorTierMiss
import com.tarksh.rhythm_territory.theme.ColorTierPerfect
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =============================================================================
// Internal particle data
// =============================================================================

private const val PARTICLE_COUNT       = 8
private const val PARTICLE_RADIUS_MIN  = 3f
private const val PARTICLE_RADIUS_MAX  = 6f
private const val PARTICLE_SPREAD      = 80f
private const val PARTICLE_DURATION_MS = 500

/** A single active particle burst. All fields immutable after creation. */
internal data class ParticleBurst(
    val origin: Offset,
    val color:  Color,
    val angles: List<Float>,
    val radii:  List<Float>,
    val anim:   Animatable<Float, AnimationVector1D>
)

// =============================================================================
// ParticleEmitter — controller (internal to the module, not public API)
// =============================================================================

/**
 * Mutable controller for [ParticleSystem].
 * Obtain via [rememberParticleEmitter]; call [emit] to fire a burst.
 */
internal class ParticleEmitter(
    val bursts: SnapshotStateList<ParticleBurst>
) {
    /** Set by [rememberParticleEmitter] after the coroutine scope is available. */
    var emitFn: ((Offset, TapTier) -> Unit)? = null

    /**
     * Emit a radial particle burst at [origin] for the given tap [tier].
     * No-op before [emitFn] is wired (i.e. before first composition).
     * Safe to call rapidly — each call spawns an independent coroutine.
     */
    fun emit(origin: Offset, tier: TapTier) {
        emitFn?.invoke(origin, tier)
    }
}

// =============================================================================
// rememberParticleEmitter
// =============================================================================

/**
 * Creates and remembers a [ParticleEmitter] for the current composition.
 * Finished bursts are removed automatically from the observable state list.
 */
@Composable
internal fun rememberParticleEmitter(): ParticleEmitter {
    val bursts  = remember { mutableStateListOf<ParticleBurst>() }
    val scope   = rememberCoroutineScope()
    val emitter = remember { ParticleEmitter(bursts) }

    // Wire the emit lambda once (stable reference; emitter identity never changes)
    remember(emitter) {
        emitter.emitFn = { origin, tier ->
            val color = when (tier) {
                TapTier.PERFECT -> ColorTierPerfect
                TapTier.GREAT   -> ColorTierGreat
                TapTier.GOOD    -> ColorTierGood
                TapTier.OK      -> ColorTierGood.copy(alpha = 0.6f)
                TapTier.MISS    -> ColorTierMiss
            }

            val angles = List(PARTICLE_COUNT) { i ->
                (2f * PI.toFloat() * i / PARTICLE_COUNT) + i * 0.15f
            }
            val radii = List(PARTICLE_COUNT) { i ->
                PARTICLE_RADIUS_MIN + (PARTICLE_RADIUS_MAX - PARTICLE_RADIUS_MIN) *
                        ((i % 3) / 2f)
            }

            val anim: Animatable<Float, AnimationVector1D> = Animatable(0f)
            val burst = ParticleBurst(origin, color, angles, radii, anim)
            bursts.add(burst)

            scope.launch {
                anim.animateTo(
                    targetValue   = 1f,
                    animationSpec = tween(durationMillis = PARTICLE_DURATION_MS)
                )
                bursts.remove(burst)
            }
        }
        // remember lambda must return a non-null value; return the emitter itself
        emitter
    }

    return emitter
}

// =============================================================================
// ParticleSystem composable
// =============================================================================

/**
 * Canvas overlay that draws all active particle bursts from [emitter].
 *
 * Renders on top of [TapZone] inside a [androidx.compose.foundation.layout.Box].
 * Does not consume pointer input — events pass through to lower layers.
 *
 * @param emitter  Controller from [rememberParticleEmitter].
 * @param modifier Modifier (default: fillMaxSize).
 */
@Composable
internal fun ParticleSystem(
    emitter:  ParticleEmitter,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    Canvas(modifier = modifier) {
        for (burst in emitter.bursts) {
            val progress = burst.anim.value
            val alpha    = (1f - progress).coerceIn(0f, 1f)

            for (i in burst.angles.indices) {
                val dist = progress * PARTICLE_SPREAD
                val px   = burst.origin.x + dist * cos(burst.angles[i])
                val py   = burst.origin.y + dist * sin(burst.angles[i])
                val r    = burst.radii[i] * (1f - progress * 0.5f)

                drawCircle(
                    color  = burst.color.copy(alpha = alpha * 0.9f),
                    radius = r,
                    center = Offset(px, py)
                )
            }
        }
    }
}
