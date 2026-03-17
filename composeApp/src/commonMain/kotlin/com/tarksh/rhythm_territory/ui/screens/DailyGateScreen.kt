package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.AppScreen
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.engine.currentTimeMs
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorSurface
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import kotlinx.coroutines.delay

/**
 * DailyGateScreen
 *
 * Shown when the player has already played today and must wait until midnight for a new beat.
 *
 * - Displays a visual countdown to midnight (UTC).
 * - In simulated mode (simulatedDailyStartDate != null), shows a debug "Advance Day" button
 *   that increments simulatedDayOffset by 1, saves state, and navigates back to Home so the
 *   next day's beat becomes available immediately.
 * - Back button always returns to Home.
 */
@Composable
fun DailyGateScreen(viewModel: GameViewModel) {
    val appState by viewModel.appState.collectAsState()

    // Live countdown string updated every second
    var countdownText by remember { mutableStateOf(computeCountdown()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            countdownText = computeCountdown()
        }
    }

    val isSimulatedMode = appState.simulatedDailyStartDate != null
    val currentDayOffset = appState.simulatedDayOffset
    val isPackComplete = isSimulatedMode && currentDayOffset >= 6

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        if (isPackComplete) {
            // ---- 7-day pack completion state ----
            Text(
                text = "PACK COMPLETE",
                color = ColorPlayer,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "You've played all 7 days!",
                color = ColorTextPrimary,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Thank you for participating in the Rhythm Territory beta. Your feedback shapes what comes next.",
                color = ColorTextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

        } else {
            // ---- Standard gate message ----
            Text(
                text = "COME BACK TOMORROW",
                color = ColorTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "A new beat drops at midnight.",
                color = ColorTextSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // ---- Countdown card ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ColorSurface, shape = RoundedCornerShape(12.dp))
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Next beat in",
                    color = ColorTextSecondary,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = countdownText,
                    color = ColorPlayer,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
        }

        // ---- Debug: advance day (simulated mode only) ----
        if (isSimulatedMode && !isPackComplete) {
            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    viewModel.advanceSimulatedDay()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColorSurface)
            ) {
                Text(
                    text = "DEBUG: ADVANCE DAY (Day ${currentDayOffset + 1} → ${currentDayOffset + 2})",
                    color = ColorTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ---- Back to Home ----
        TextButton(
            onClick = { viewModel.navigate(AppScreen.Home) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Back to Map",
                color = ColorTextSecondary,
                fontSize = 14.sp
            )
        }
    }
}

// =============================================================================
// Internal helpers
// =============================================================================

/**
 * Computes a "HH:MM:SS" countdown string to the next UTC midnight.
 * Uses platform-agnostic epoch-ms arithmetic via currentTimeMs.
 */
private fun computeCountdown(): String {
    // We use a simple modulo approach: seconds until next midnight UTC
    val nowMs = currentTimeMs()
    val msInDay = 24L * 60L * 60L * 1000L
    val msRemaining = msInDay - (nowMs % msInDay)
    val totalSec = (msRemaining / 1000L).toInt()
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}
