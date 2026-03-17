package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.engine.GameSession
import com.tarksh.rhythm_territory.model.HexCell
import com.tarksh.rhythm_territory.model.TapResult
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import com.tarksh.rhythm_territory.theme.ColorTierGood
import com.tarksh.rhythm_territory.theme.ColorTierGreat
import com.tarksh.rhythm_territory.theme.ColorTierMiss
import com.tarksh.rhythm_territory.theme.ColorTierPerfect
import com.tarksh.rhythm_territory.ui.components.ApproachIndicators
import com.tarksh.rhythm_territory.ui.components.ComboCounter
import com.tarksh.rhythm_territory.ui.components.HexMapCanvas
import com.tarksh.rhythm_territory.ui.components.ParticleSystem
import com.tarksh.rhythm_territory.ui.components.TapZone
import com.tarksh.rhythm_territory.ui.components.rememberParticleEmitter

// =============================================================================
// Constants
// =============================================================================

private const val SESSION_DURATION_MS = GameSession.SESSION_DURATION_MS

/**
 * After this many taps the "TAP" hint text fades away (G-02).
 * Using a tap count threshold rather than time so it's based on engagement.
 */
private const val TAP_LABEL_HIDE_AFTER_TAPS = 5

// =============================================================================
// GameplayScreen
// =============================================================================

/**
 * Full-screen gameplay composable for the 60-second rhythm session.
 *
 * Layout (top-to-bottom, percentage of vertical space after header):
 *   - Header bar (~72dp): time remaining + combo counter + exit button
 *   - ApproachIndicators (42%): falling beat circles with ghost indicators
 *   - TapZone (18%): transparent tap capture + ripple + bright hit line
 *   - HexMapCanvas (40%): territory map with BPM pulse + reactive tap flash
 *
 * UI/UX improvements implemented:
 *   G-01: Larger indicators + lane lines (in ApproachIndicators)
 *   G-02: Bright hit line spanning full width with glow (in TapZone)
 *   G-03: Accuracy tier flash + combo counter (AccuracyTierFlash + ComboCounter)
 *   G-04: Reactive hex grid on taps (in HexMapCanvas via lastTapResult)
 *   G-05: Exit confirmation dialog ("You can only play today's beat once")
 *   G-06: Phase-aware timer with color + phase label in header
 *   G-07: Dense note spacing rules (in ApproachIndicators)
 *   G-08: Ghost indicators during play (in ApproachIndicators via ghosts param)
 *   G-09: Visual intensity escalation in DROP phase (DropPhaseEdgeGlow + HexMapCanvas isDropPhase)
 *
 * @param viewModel  The shared [GameViewModel] that owns session and app state.
 */
@Composable
fun GameplayScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsState()
    val appState  by viewModel.appState.collectAsState()

    // ---- Derived display values ----

    val elapsedMs    = gameState?.elapsed ?: 0L
    val remainingMs  = (SESSION_DURATION_MS - elapsedMs).coerceAtLeast(0L)
    val remainingSecs = (remainingMs / 1000L).toInt()
    val combo        = gameState?.combo ?: 0
    val beatMap      = gameState?.currentBeat
    val bpm          = beatMap?.bpm
    val tapResults   = gameState?.tapResults ?: emptyList()
    val ghosts       = gameState?.ghosts ?: emptyList()

    // Upcoming tap targets: those whose scheduled time is within the approach window
    // or still in the future. Capped at 12 to avoid over-rendering.
    val upcomingTargets = remember(beatMap, elapsedMs) {
        beatMap?.tapTargets
            ?.filter { it.timeMs > elapsedMs - 200L }
            ?.take(12)
            ?: emptyList()
    }

    // Hex grid — falls back to a 7x5 empty grid during first session
    val hexGrid: List<List<HexCell>> = appState.hexGrid.let { grid ->
        if (grid.isEmpty()) {
            List(7) { List(5) { HexCell() } }
        } else {
            grid
        }
    }

    // Calculate current phase from elapsed time
    val phase = determinePhase(elapsedMs)
    val phaseColor = getPhaseColor(phase)

    // Determine if we're in DROP phase for visual intensity escalation (G-09)
    val isDropPhase = phase == GamePhase.DROP

    // Particle emitter — shared between TapZone area and ParticleSystem overlay
    val particleEmitter = rememberParticleEmitter()

    // Track the latest tap result for flash animation (G-03, G-04)
    val lastTapResult = remember { mutableStateOf<TapResult?>(null) }
    LaunchedEffect(tapResults) {
        if (tapResults.isNotEmpty()) {
            lastTapResult.value = tapResults.last()
        }
    }

    // G-02: Track tap count to fade out the "TAP" label after first few beats
    val tapCount = remember { mutableIntStateOf(0) }
    LaunchedEffect(tapResults.size) {
        tapCount.intValue = tapResults.size
    }
    val showTapLabel = tapCount.intValue < TAP_LABEL_HIDE_AFTER_TAPS

    // ---- Exit confirmation dialog (G-05) ----
    val showExitDialog = remember { mutableStateOf(false) }

    // ---- Hit line intensity scales with phase (G-09) ----
    val hitLineIntensity = when (phase) {
        GamePhase.DROP      -> 1.5f
        GamePhase.LOCK_IN   -> 1.2f
        GamePhase.HOLD      -> 1.1f
        GamePhase.SLOW_OPEN -> 1.0f
    }

    // ---- Layout ----

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: timer + combo + exit
            GameplayHeader(
                remainingSecs = remainingSecs,
                combo         = combo,
                onExit        = { showExitDialog.value = true },
                phaseColor    = phaseColor,
                modifier      = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            )

            // ApproachIndicators — 42% of remaining vertical space
            // Passes ghosts for G-08 ghost indicators
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
            ) {
                ApproachIndicators(
                    upcomingTargets = upcomingTargets,
                    elapsedMs       = elapsedMs,
                    approachMs      = 1200,
                    hitResults      = emptyMap(),
                    ghosts          = ghosts,
                    modifier        = Modifier.fillMaxSize()
                )
            }

            // TapZone — 18% — captures taps, shows ripple + bright hit line (G-02)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.18f)
            ) {
                TapZone(
                    onTap            = { tapTimeMs -> viewModel.onTap(tapTimeMs) },
                    modifier         = Modifier.fillMaxSize(),
                    enabled          = gameState != null,
                    tapLabelVisible  = showTapLabel,
                    hitLineIntensity = hitLineIntensity
                )

                // Particle burst overlay (rendered on top of tap zone)
                ParticleSystem(
                    emitter  = particleEmitter,
                    modifier = Modifier.fillMaxSize()
                )

                // Accuracy tier flash (G-03)
                if (lastTapResult.value != null) {
                    AccuracyTierFlash(
                        tapResult = lastTapResult.value!!,
                        modifier  = Modifier.fillMaxSize()
                    )
                }
            }

            // HexMapCanvas — 40% — live territory state with BPM pulse
            // G-04: passes lastTapResult for reactive hex flash
            // G-09: passes isDropPhase for intensity escalation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.40f)
                    .padding(bottom = 8.dp)
            ) {
                HexMapCanvas(
                    grid          = hexGrid,
                    bpm           = bpm,
                    modifier      = Modifier.fillMaxSize(),
                    lastTapResult = lastTapResult.value,
                    isDropPhase   = isDropPhase
                )
            }
        }

        // G-09: Screen edge glow overlay for DROP phase intensity
        // Rendered as overlay above all content but below dialogs
        if (isDropPhase) {
            DropPhaseEdgeGlow(modifier = Modifier.fillMaxSize())
        }
    }

    // Exit confirmation dialog (G-05)
    if (showExitDialog.value) {
        AlertDialog(
            onDismissRequest = { showExitDialog.value = false },
            title = { Text("Quit Game?") },
            text  = { Text("You can only play today's beat once. Are you sure you want to quit?") },
            confirmButton = {
                Button(onClick = {
                    showExitDialog.value = false
                    viewModel.onSessionEnd()
                }) {
                    Text("Quit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog.value = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// =============================================================================
// Game Phase Determination
// =============================================================================

enum class GamePhase {
    SLOW_OPEN, LOCK_IN, DROP, HOLD
}

private fun determinePhase(elapsedMs: Long): GamePhase = when {
    elapsedMs < 15000  -> GamePhase.SLOW_OPEN
    elapsedMs < 30000  -> GamePhase.LOCK_IN
    elapsedMs < 45000  -> GamePhase.DROP
    else               -> GamePhase.HOLD
}

private fun getPhaseColor(phase: GamePhase): Color = when (phase) {
    GamePhase.SLOW_OPEN -> Color(0xFF22C55E)  // Green (#22c55e from design sample)
    GamePhase.LOCK_IN   -> Color(0xFFCDDC39)  // Yellow-green
    GamePhase.DROP      -> Color(0xFFEF4444)  // Red (#ef4444 from design sample)
    GamePhase.HOLD      -> ColorPlayer
}

// =============================================================================
// Accuracy Tier Flash (G-03)
// =============================================================================

@Composable
private fun AccuracyTierFlash(
    tapResult: TapResult,
    modifier: Modifier = Modifier
) {
    val fadeOut    = remember { Animatable(1f) }
    val translateY = remember { Animatable(0f) }

    LaunchedEffect(tapResult) {
        fadeOut.snapTo(1f)
        translateY.snapTo(0f)

        // Animate fade out + translate upward over 600ms
        fadeOut.animateTo(0f,     animationSpec = tween(600))
        translateY.animateTo(-48f, animationSpec = tween(600))
    }

    val tierText = when (tapResult.tier) {
        TapTier.PERFECT -> "PERFECT"
        TapTier.GREAT   -> "GREAT"
        TapTier.GOOD    -> "GOOD"
        TapTier.OK      -> "OK"
        TapTier.MISS    -> "MISS"
    }

    val tierColor = when (tapResult.tier) {
        TapTier.PERFECT -> ColorTierPerfect
        TapTier.GREAT   -> ColorTierGreat
        TapTier.GOOD    -> ColorTierGood
        TapTier.OK      -> ColorTierGood.copy(alpha = 0.7f)
        TapTier.MISS    -> ColorTierMiss
    }

    // G-03: Expanding ring for tap feedback
    Box(
        modifier = modifier
            .drawBehind {
                val alpha = fadeOut.value
                if (alpha > 0f) {
                    // Expanding ring grows outward as alpha fades
                    val progress = 1f - alpha  // 0 → 1 as animation proceeds
                    val maxRingRadius = size.minDimension * 0.22f
                    val ringRadius = maxRingRadius * (0.4f + progress * 0.6f)
                    drawCircle(
                        color  = tierColor.copy(alpha = alpha * 0.40f),
                        radius = ringRadius,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style  = Stroke(width = 3f)
                    )
                    drawCircle(
                        color  = tierColor.copy(alpha = alpha * 0.12f),
                        radius = ringRadius * 0.55f,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(
                        0,
                        translateY.value.toInt()
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text          = tierText,
            color         = tierColor.copy(alpha = fadeOut.value),
            fontSize      = 28.sp,
            fontWeight    = FontWeight.ExtraBold,
            letterSpacing = 2.sp
        )
    }
}

// =============================================================================
// Drop Phase Edge Glow (G-09)
// =============================================================================

/**
 * Full-screen overlay that adds an animated edge glow during the DROP phase.
 * Rendered above all other content but with low alpha — purely a visual urgency cue.
 */
@Composable
private fun DropPhaseEdgeGlow(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "drop-edge-glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue  = 0.05f,
        targetValue   = 0.14f,
        animationSpec = infiniteRepeatable(
            animation  = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edge-glow-alpha"
    )

    Box(
        modifier = modifier.drawBehind {
            val dropRed    = Color(0xFFEF4444)
            val playerPurple = ColorPlayer

            // Top glow — player purple
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(playerPurple.copy(alpha = glowAlpha), Color.Transparent),
                    startY = 0f,
                    endY   = size.height * 0.12f
                )
            )
            // Bottom glow — red urgency
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, dropRed.copy(alpha = glowAlpha * 0.5f)),
                    startY = size.height * 0.88f,
                    endY   = size.height
                )
            )
            // Left edge
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(playerPurple.copy(alpha = glowAlpha * 0.7f), Color.Transparent),
                    startX = 0f,
                    endX   = size.width * 0.07f
                )
            )
            // Right edge
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, playerPurple.copy(alpha = glowAlpha * 0.7f)),
                    startX = size.width * 0.93f,
                    endX   = size.width
                )
            )
        }
    )
}

// =============================================================================
// Header
// =============================================================================

/**
 * Slim header row showing time remaining, combo, phase label, and an exit button.
 *
 * G-06: Timer color escalates per phase:
 *   - SLOW_OPEN → white (ColorTextPrimary)
 *   - LOCK_IN   → yellow-green
 *   - DROP      → red with phase label
 *   - HOLD      → player color
 *   - <= 10s    → red warning regardless of phase
 *
 * Phase label color matches [phaseColor].
 */
@Composable
private fun GameplayHeader(
    remainingSecs: Int,
    combo: Int,
    onExit: () -> Unit,
    phaseColor: Color = ColorTextPrimary,
    modifier: Modifier = Modifier
) {
    val elapsedMs = (SESSION_DURATION_MS - remainingSecs * 1000L).coerceAtLeast(0L)
    val phase = determinePhase(elapsedMs)

    val timerColor = when {
        remainingSecs <= 10               -> Color(0xFFEF4444)  // Red warning (< 10s left)
        remainingSecs <= 15               -> ColorTierPerfect   // Yellow caution
        phase == GamePhase.DROP           -> Color(0xFFEF4444)  // Red for DROP phase (G-06)
        phase == GamePhase.LOCK_IN        -> Color(0xFFCDDC39)  // Yellow-green for LOCK IN
        else                              -> ColorTextPrimary
    }

    val phaseLabel = when (phase) {
        GamePhase.SLOW_OPEN -> "SLOW OPEN"
        GamePhase.LOCK_IN   -> "LOCK IN"
        GamePhase.DROP      -> "DROP"
        GamePhase.HOLD      -> "HOLD"
    }

    val minutes = remainingSecs / 60
    val seconds = remainingSecs % 60

    Column(
        modifier = modifier
            .background(ColorBackground)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Exit button — circular background (matches design sample .close-btn)
            Box(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .drawBehind {
                        drawCircle(
                            color  = Color.White.copy(alpha = 0.06f),
                            radius = size.minDimension * 0.9f
                        )
                    }
                    .clickable(
                        indication        = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick           = onExit
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text     = "✕",
                    color    = ColorTextSecondary,
                    fontSize = 18.sp
                )
            }

            // Timer display (G-06: color-coded per phase)
            Text(
                text       = "%d:%02d".format(minutes, seconds),
                color      = timerColor,
                fontSize   = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.weight(1f))

            // Combo — always rendered (visible when > 0)
            if (combo > 0) {
                ComboCounter(combo = combo)
            }
        }

        // Phase label under timer (G-06: phase-aware label with letter spacing)
        Text(
            text          = phaseLabel,
            color         = phaseColor.copy(alpha = 0.90f),
            fontSize      = 11.sp,
            fontWeight    = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier      = Modifier.padding(top = 2.dp)
        )
    }
}
