package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.AppScreen
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.model.SessionRecord
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorPlayerLight
import com.tarksh.rhythm_territory.theme.ColorSurface
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary

// =============================================================================
// HomeScreen
// =============================================================================

/**
 * Home screen showing territory map overview, streak badge, play button, and stats.
 *
 * - HexMapCanvas with current territory (no BPM pulse — static display)
 * - Circular streak badge showing current streak count
 * - Play button calling viewModel.startSession() → navigates to Gameplay
 * - Play button disabled if player has already played today
 * - Calibration secondary CTA
 * - Stats row: Hexes Owned, Avg Accuracy from playHistory
 */
@Composable
fun HomeScreen(viewModel: GameViewModel) {
    val appState by viewModel.appState.collectAsState()

    val today = com.tarksh.rhythm_territory.util.DateUtils.effectiveTodayString(appState)
    val hasPlayedToday = appState.lastPlayedDate == today

    // Compute stats
    val hexesOwned = appState.hexGrid.sumOf { row -> row.count { cell -> cell.owner == "player" } }
    val avgAccuracy = if (appState.playHistory.isEmpty()) {
        null
    } else {
        appState.playHistory.map { it.accuracyPct }.average().toFloat()
    }

    // Convert persisted grid (List<List<HexCell>>) — AppState.hexGrid may be empty on first run
    // Fall back to initialised grid if empty
    val displayGrid = if (appState.hexGrid.isEmpty()) {
        com.tarksh.rhythm_territory.engine.TerritoryEngine.initGrid(7, 5).map { row -> row.toList() }
    } else {
        appState.hexGrid
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ---- Header row: title + streak badge ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RHYTHM TERRITORY",
                color = ColorTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            StreakBadge(streak = appState.streakCount)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ---- Hex map (static — no BPM pulse on home) ----
        com.tarksh.rhythm_territory.ui.components.HexMapCanvas(
            grid = displayGrid,
            bpm = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ColorSurface)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ---- Stats row ----
        StatsRow(hexesOwned = hexesOwned, avgAccuracy = avgAccuracy)

        Spacer(modifier = Modifier.height(24.dp))

        // ---- Play button ----
        Button(
            onClick = { viewModel.onPlayTapped() },
            enabled = !hasPlayedToday,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ColorPlayer,
                disabledContainerColor = ColorSurface
            )
        ) {
            Text(
                text = if (hasPlayedToday) "PLAYED TODAY" else "PLAY",
                color = if (hasPlayedToday) ColorTextSecondary else ColorTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ---- Calibration secondary CTA ----
        TextButton(
            onClick = { viewModel.navigate(AppScreen.Calibration) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Calibrate Audio Timing",
                color = ColorTextSecondary,
                fontSize = 14.sp
            )
        }

        // ---- Date label ----
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = today,
            color = ColorTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// =============================================================================
// StreakBadge
// =============================================================================

/**
 * Circular badge showing the player's current streak count.
 */
@Composable
private fun StreakBadge(streak: Int) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (streak > 0) ColorPlayer else ColorSurface)
            .border(width = 2.dp, color = if (streak > 0) ColorPlayerLight else ColorTextSecondary, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = streak.toString(),
                color = ColorTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp
            )
            Text(
                text = "day",
                color = ColorTextSecondary,
                fontSize = 8.sp,
                lineHeight = 8.sp
            )
        }
    }
}

// =============================================================================
// StatsRow
// =============================================================================

/**
 * Horizontal row showing "Hexes Owned" and "Avg Accuracy" statistics.
 */
@Composable
private fun StatsRow(hexesOwned: Int, avgAccuracy: Float?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ColorSurface)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatCell(label = "HEXES OWNED", value = hexesOwned.toString())

        // Vertical divider
        Box(
            modifier = Modifier
                .height(36.dp)
                .size(width = 1.dp, height = 36.dp)
                .background(ColorTextSecondary.copy(alpha = 0.3f))
        )

        StatCell(
            label = "AVG ACCURACY",
            value = if (avgAccuracy != null) "${(avgAccuracy * 100).toInt()}%" else "—"
        )
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = ColorTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = ColorTextSecondary,
            fontSize = 10.sp,
            letterSpacing = 1.sp
        )
    }
}
