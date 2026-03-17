package com.tarksh.rhythm_territory.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.engine.GameSession
import com.tarksh.rhythm_territory.model.HexCell
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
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

// =============================================================================
// GameplayScreen
// =============================================================================

/**
 * Full-screen gameplay composable for the 60-second rhythm session.
 *
 * Layout (top-to-bottom, percentage of vertical space after header):
 *   - Header bar (~72dp): time remaining + combo counter + exit button
 *   - ApproachIndicators (40%): falling beat circles
 *   - TapZone (20%): transparent tap capture + ripple + particle bursts
 *   - HexMapCanvas (40%): territory map with BPM pulse
 *
 * State contract:
 *   - [GameSession.start] is already invoked by [GameViewModel.startSession] before
 *     this screen is shown. The composable observes [GameViewModel.gameState].
 *   - Session completion is handled inside the GameSession.onComplete callback in
 *     GameViewModel, which navigates to [AppScreen.Results] automatically.
 *   - The exit button calls [GameViewModel.onSessionEnd] for early termination.
 *   - Rapid multi-tap safety: all per-tap mutations are confined to the session
 *     and viewmodel layers; the composable only reads immutable snapshot values.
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

    // Particle emitter — shared between TapZone area and ParticleSystem overlay
    val particleEmitter = rememberParticleEmitter()

    // ---- Layout ----

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
    ) {
        // Header: timer + combo + exit
        GameplayHeader(
            remainingSecs = remainingSecs,
            combo         = combo,
            onExit        = { viewModel.onSessionEnd() },
            modifier      = Modifier
                .fillMaxWidth()
                .height(72.dp)
        )

        // ApproachIndicators — 40% of remaining vertical space
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.40f)
        ) {
            ApproachIndicators(
                upcomingTargets = upcomingTargets,
                elapsedMs       = elapsedMs,
                approachMs      = 1200,
                hitResults      = emptyMap(),
                modifier        = Modifier.fillMaxSize()
            )
        }

        // TapZone — 20% — captures taps, shows ripple + particle burst
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.20f)
        ) {
            TapZone(
                onTap    = { tapTimeMs -> viewModel.onTap(tapTimeMs) },
                modifier = Modifier.fillMaxSize(),
                enabled  = gameState != null
            )

            // Particle burst overlay (rendered on top of tap zone)
            ParticleSystem(
                emitter  = particleEmitter,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle label indicating the tap zone
            Text(
                text     = "TAP",
                color    = ColorPlayer.copy(alpha = 0.35f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // HexMapCanvas — 40% — live territory state with BPM pulse
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.40f)
                .padding(bottom = 8.dp)
        ) {
            HexMapCanvas(
                grid     = hexGrid,
                bpm      = bpm,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// =============================================================================
// Header
// =============================================================================

/**
 * Slim header row showing time remaining, combo, and an exit button.
 *
 * Timer color escalation:
 *   - > 15s  → [ColorTextPrimary] (white)
 *   - 10–15s → [ColorTierPerfect] (yellow-green caution)
 *   - <= 10s → red (#CC4444)
 */
@Composable
private fun GameplayHeader(
    remainingSecs: Int,
    combo: Int,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timerColor = when {
        remainingSecs <= 10 -> Color(0xFFCC4444)
        remainingSecs <= 15 -> ColorTierPerfect
        else                -> ColorTextPrimary
    }

    val minutes = remainingSecs / 60
    val seconds = remainingSecs % 60

    Row(
        modifier = modifier
            .background(ColorBackground)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Exit button
        Text(
            text     = "✕",
            color    = ColorTextSecondary,
            fontSize = 20.sp,
            modifier = Modifier
                .padding(end = 12.dp)
                .clickable(
                    indication            = null,
                    interactionSource     = remember { MutableInteractionSource() },
                    onClick               = onExit
                )
        )

        // Timer display
        Text(
            text       = "%d:%02d".format(minutes, seconds),
            color      = timerColor,
            fontSize   = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.weight(1f))

        // Combo — only rendered when active
        if (combo > 0) {
            ComboCounter(combo = combo)
        }
    }
}
