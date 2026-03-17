package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.audio.RhythmAudioEngine
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import com.tarksh.rhythm_territory.ui.components.TapZone
import kotlinx.coroutines.launch
import kotlin.math.abs

// Number of calibration beats
private const val TOTAL_BEATS = 8

// BPM used for calibration (matches RhythmAudioEngine.android.kt CALIBRATION_BPM = 100)
private const val CALIBRATION_BPM = 100
private val BEAT_INTERVAL_MS = (60_000.0 / CALIBRATION_BPM).toLong() // 600ms

/**
 * Calibration screen.
 *
 * Plays 8 beats at 100 BPM via [audioEngine.startCalibration()]. Shows a
 * pulsing circle that expands on each beat. Collects 8 tap timestamps via
 * [TapZone]. Calculates the average offset (tap time - beat time) after
 * discarding the first tap and the single largest absolute outlier. Displays
 * the result and lets the user confirm via a Done button, which calls
 * [viewModel.onCalibrationComplete(offsetMs)] and navigates back to Home.
 *
 * @param audioEngine  Platform audio engine; [startCalibration] / [stopCalibration] are called here.
 * @param viewModel    Root ViewModel; [onCalibrationComplete] is called on Done.
 */
@Composable
fun CalibrationScreen(
    audioEngine: RhythmAudioEngine,
    viewModel: GameViewModel
) {
    // --- State ---

    // Timestamps (epoch ms) of beat firings — index 0..7
    val beatTimesMs = remember { LongArray(TOTAL_BEATS) { 0L } }

    // Timestamps (epoch ms) of player taps — index 0..7 (only first TOTAL_BEATS taps recorded)
    val tapTimesMs = remember { mutableListOf<Long>() }

    // How many beats have fired so far
    var beatsFired by remember { mutableIntStateOf(0) }

    // How many taps have been collected so far
    var tapCount by remember { mutableIntStateOf(0) }

    // Whether calibration beats have all fired (ready to show result)
    var calibrationDone by remember { mutableStateOf(false) }

    // The computed offset in ms (null = not yet calculated)
    var computedOffsetMs by remember { mutableStateOf<Long?>(null) }

    // Animation scale for the metronome circle: pulses on each beat callback
    val beatScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    // --- Start calibration when screen enters composition ---

    LaunchedEffect(Unit) {
        audioEngine.startCalibration { beatIndex ->
            // Record the beat's reference time
            beatTimesMs[beatIndex] = System.currentTimeMillis()
            beatsFired = beatIndex + 1

            // Pulse the metronome circle
            scope.launch {
                beatScale.snapTo(1.5f)
                beatScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = (BEAT_INTERVAL_MS * 0.8).toInt())
                )
            }

            // After the last beat fires, mark calibration done
            if (beatIndex == TOTAL_BEATS - 1) {
                calibrationDone = true
            }
        }
    }

    // Stop calibration engine when leaving the screen
    DisposableEffect(Unit) {
        onDispose {
            audioEngine.stopCalibration()
        }
    }

    // Compute offset once all 8 beats have fired and we have at least 2 taps
    // (need 2 after discarding the first tap)
    LaunchedEffect(calibrationDone, tapCount) {
        if (calibrationDone && tapCount >= 2 && computedOffsetMs == null) {
            computedOffsetMs = calculateOffset(tapTimesMs, beatTimesMs)
        }
    }

    // --- UI ---

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground),
        contentAlignment = Alignment.Center
    ) {
        // Tap zone — transparent overlay covering the whole screen
        TapZone(
            onTap = { timeMs ->
                if (tapCount < TOTAL_BEATS) {
                    tapTimesMs.add(timeMs)
                    tapCount++
                }
            },
            enabled = !calibrationDone
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Text(
                text = "Calibration",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = ColorTextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tap in time with the beats",
                fontSize = 16.sp,
                color = ColorTextSecondary
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Metronome circle — scales up on each beat
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(beatScale.value)
                    .background(
                        color = ColorPlayer.copy(alpha = 0.85f),
                        shape = CircleShape
                    )
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Beat progress indicator
            Text(
                text = when {
                    calibrationDone -> "Done! Tap detected: $tapCount"
                    beatsFired == 0 -> "Get ready..."
                    else -> "Beat $beatsFired / $TOTAL_BEATS"
                },
                fontSize = 18.sp,
                color = ColorTextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Offset result — shown once all beats have fired
            val offset = computedOffsetMs
            if (offset != null) {
                val sign = if (offset >= 0) "+" else ""
                Text(
                    text = "Offset: $sign${offset}ms",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        audioEngine.stopCalibration()
                        viewModel.onCalibrationComplete(offset)
                    }
                ) {
                    Text(
                        text = "Done",
                        fontSize = 18.sp
                    )
                }
            } else if (calibrationDone) {
                // Beats done but not enough taps to compute
                Text(
                    text = "Not enough taps to calculate offset.",
                    fontSize = 16.sp,
                    color = ColorTextSecondary
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        audioEngine.stopCalibration()
                        viewModel.onCalibrationComplete(0L)
                    }
                ) {
                    Text(
                        text = "Skip",
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

// =============================================================================
// Offset calculation
// =============================================================================

/**
 * Calculates the average timing offset in milliseconds.
 *
 * Algorithm:
 * 1. Pair tap[i] with beat[i] for up to min(tapCount, TOTAL_BEATS) pairs.
 * 2. Discard the first pair (index 0) — first tap is always unreliable.
 * 3. From remaining deltas, discard the single entry with the largest absolute
 *    deviation from the group mean (outlier removal).
 * 4. Return the mean of the remaining deltas, rounded to the nearest ms.
 *
 * Returns 0 if fewer than 2 valid pairs remain after filtering.
 */
private fun calculateOffset(tapTimesMs: List<Long>, beatTimesMs: LongArray): Long {
    val pairCount = minOf(tapTimesMs.size, TOTAL_BEATS)
    if (pairCount < 2) return 0L

    // Build deltas for pairs 0..pairCount-1
    val deltas = (0 until pairCount).map { i ->
        tapTimesMs[i] - beatTimesMs[i]
    }

    // Discard index 0 (first tap is unreliable)
    val trimmed = deltas.drop(1)
    if (trimmed.isEmpty()) return 0L
    if (trimmed.size == 1) return trimmed[0]

    // Find and remove the single largest absolute outlier
    val mean = trimmed.sum().toDouble() / trimmed.size
    val outlierIndex = trimmed.indices.maxByOrNull { i -> abs(trimmed[i] - mean) } ?: 0
    val cleaned = trimmed.filterIndexed { index, _ -> index != outlierIndex }

    if (cleaned.isEmpty()) return 0L
    return (cleaned.sum().toDouble() / cleaned.size).toLong()
}
