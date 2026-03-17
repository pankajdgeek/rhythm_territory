package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.AppScreen
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.audio.RhythmAudioEngine
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorSurface
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import com.tarksh.rhythm_territory.theme.LocalPlayerPalette
import com.tarksh.rhythm_territory.ui.components.TapZone
import kotlinx.coroutines.launch
import kotlin.math.abs

// Number of calibration beats
private const val TOTAL_BEATS = 8

// BPM used for calibration (matches RhythmAudioEngine.android.kt CALIBRATION_BPM = 100)
private const val CALIBRATION_BPM = 100
private val BEAT_INTERVAL_MS = (60_000.0 / CALIBRATION_BPM).toLong() // 600ms

// Tap accuracy color thresholds
private val ColorOnBeat = Color(0xFF22C55E)    // green — within 40ms
private val ColorSlightlyOff = Color(0xFFEAB308) // amber — within 80ms
private val ColorOffBeat = Color(0xFFEF4444)   // red — beyond 80ms
private val ColorDotPending = Color(0xFF3A3A4A) // gray — not yet tapped

/**
 * Calibration screen.
 *
 * Plays 8 beats at 100 BPM via [audioEngine.startCalibration()]. Shows a
 * pulsing circle with breathing animation and progress ring. Collects 8 tap
 * timestamps via [TapZone]. Displays per-tap feedback dots and measured offset.
 * Calculates the average offset (tap time - beat time) after discarding the first
 * tap and the single largest absolute outlier. Lets the user confirm via a Done
 * button, which calls [viewModel.onCalibrationComplete(offsetMs)] and navigates
 * back to Home.
 *
 * Changes implemented:
 *   C-01: Back/cancel button — X button overlay in top-left corner.
 *   C-02: Tap affordance — "TAP" label on circle, gentle breathing pulse, ring animation.
 *   C-03: Progress indicator — large "N / 8" tap counter below the circle.
 *   C-04: Tap accuracy feedback — color-coded dots (green/amber/red), flash ring on tap,
 *         live offset readout panel.
 *   C-05: Explanation text — "Adjusts for your device's audio delay…" card.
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

    // Offsets (ms) for each tap — calculated on-the-fly and displayed as feedback dots
    val tapOffsets = remember { mutableListOf<Long>() }

    // How many beats have fired so far
    var beatsFired by remember { mutableIntStateOf(0) }

    // How many taps have been collected so far
    var tapCount by remember { mutableIntStateOf(0) }

    // Whether calibration beats have all fired (ready to show result)
    var calibrationDone by remember { mutableStateOf(false) }

    // The computed offset in ms (null = not yet calculated)
    var computedOffsetMs by remember { mutableStateOf<Long?>(null) }

    // C-04: Flash ring alpha — pulses on each tap (green/amber based on accuracy)
    val tapFlashAlpha = remember { Animatable(0f) }
    var tapFlashColor by remember { mutableStateOf(ColorOnBeat) }

    // Beat pulse scale for the metronome circle: pulses on each beat callback
    val beatScale = remember { Animatable(1f) }

    val scope = rememberCoroutineScope()

    // Breathing animation (gentle scale pulse when not firing a beat)
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingScale"
    )

    // C-02: Outer ring pulse animation — glows gently to signal interactivity
    val ringPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringPulse"
    )

    // --- Start calibration when screen enters composition ---

    LaunchedEffect(Unit) {
        audioEngine.startCalibration { beatIndex ->
            // Record the beat's reference time
            beatTimesMs[beatIndex] = System.currentTimeMillis()
            beatsFired = beatIndex + 1

            // Pulse the metronome circle
            scope.launch {
                beatScale.snapTo(1.4f)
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
    LaunchedEffect(calibrationDone, tapCount) {
        if (calibrationDone && tapCount >= 2 && computedOffsetMs == null) {
            computedOffsetMs = calculateOffset(tapTimesMs, beatTimesMs)
        }
    }

    // --- UI ---

    val playerPalette = LocalPlayerPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
    ) {
        // Tap zone — transparent overlay covering the whole screen
        TapZone(
            onTap = { timeMs ->
                if (tapCount < TOTAL_BEATS) {
                    tapTimesMs.add(timeMs)
                    // Calculate offset for this tap (if beat has fired)
                    val offset = if (tapCount < beatsFired) {
                        timeMs - beatTimesMs[tapCount]
                    } else {
                        0L
                    }
                    tapOffsets.add(offset)
                    tapCount++

                    // C-04: Determine flash color based on accuracy
                    val flashColor = when {
                        abs(offset) < 40L -> ColorOnBeat
                        abs(offset) < 80L -> ColorSlightlyOff
                        else -> ColorOffBeat
                    }
                    tapFlashColor = flashColor

                    // C-04: Animate tap flash ring
                    scope.launch {
                        tapFlashAlpha.snapTo(0.9f)
                        tapFlashAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 350)
                        )
                    }
                }
            },
            enabled = !calibrationDone
        )

        // Main content column (centered)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .padding(top = 60.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.Top
        ) {
            // Spacer for the back button row height
            Spacer(modifier = Modifier.height(8.dp))

            // Title
            Text(
                text = "Audio Calibration",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ColorTextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Tap in time with the beats",
                fontSize = 14.sp,
                color = ColorTextSecondary,
                textAlign = TextAlign.Center
            )

            // C-05: Explanation card
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .background(
                        color = ColorSurface.copy(alpha = 0.5f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Adjusts for your device's audio delay so taps are judged fairly",
                    fontSize = 12.sp,
                    color = ColorTextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // C-02 + C-03: Metronome circle with progress ring and tap affordance
            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                // Progress ring + tap-flash ring drawn behind the circle
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .drawBehind {
                            val circleRadius = size.width / 2f
                            val center = Offset(circleRadius, circleRadius)

                            // Ring track background (C-02: always-visible ring border)
                            val ringStrokeWidth = 4.dp.toPx()
                            val ringRadius = circleRadius - ringStrokeWidth / 2f - 4f

                            drawCircle(
                                color = Color.White.copy(alpha = 0.06f),
                                radius = ringRadius,
                                center = center,
                                style = Stroke(width = ringStrokeWidth)
                            )

                            // C-03: Progress arc fill
                            val progress = if (TOTAL_BEATS > 0) {
                                tapCount.toFloat() / TOTAL_BEATS
                            } else 0f
                            val sweepAngle = progress * 360f

                            if (sweepAngle > 0f) {
                                drawArc(
                                    color = playerPalette.primary,
                                    startAngle = -90f,
                                    sweepAngle = sweepAngle,
                                    useCenter = false,
                                    topLeft = Offset(
                                        center.x - ringRadius,
                                        center.y - ringRadius
                                    ),
                                    size = Size(ringRadius * 2f, ringRadius * 2f),
                                    style = Stroke(width = ringStrokeWidth)
                                )
                            }

                            // C-04: Tap flash ring — animates on each tap
                            val flashAlpha = tapFlashAlpha.value
                            if (flashAlpha > 0f) {
                                val flashRadius = ringRadius + ringStrokeWidth + 4.dp.toPx()
                                drawCircle(
                                    color = tapFlashColor.copy(alpha = flashAlpha),
                                    radius = flashRadius,
                                    center = center,
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }
                )

                // Inner circle — scales on beat and breathes gently
                Box(
                    modifier = Modifier
                        .size(172.dp)
                        .drawWithContent {
                            val scale = beatScale.value * breathingScale
                            val scaledSize = size * scale
                            val offset = Offset(
                                (size.width - scaledSize.width) / 2f,
                                (size.height - scaledSize.height) / 2f
                            )

                            // Draw radial gradient-style circle manually for the dark tinted look
                            drawCircle(
                                color = playerPalette.primaryDark.copy(alpha = 0.20f),
                                radius = (scaledSize.width / 2f) + 2.dp.toPx(),
                                center = Offset(size.width / 2f, size.height / 2f)
                            )
                            drawCircle(
                                color = playerPalette.primaryDark.copy(alpha = 0.08f),
                                radius = scaledSize.width / 2f,
                                center = Offset(size.width / 2f, size.height / 2f)
                            )
                            // C-02: Pulsing border ring around the inner circle
                            drawCircle(
                                color = playerPalette.primaryLight.copy(alpha = ringPulseAlpha),
                                radius = scaledSize.width / 2f,
                                center = Offset(size.width / 2f, size.height / 2f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawContent()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // C-02: "TAP" label in accent color
                        Text(
                            text = "TAP",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = playerPalette.primaryLight,
                            letterSpacing = 2.sp
                        )

                        Text(
                            text = "on the beat",
                            fontSize = 11.sp,
                            color = ColorTextSecondary,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // C-03: Large tap progress counter "N / 8"
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = tapCount.toString(),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ColorTextPrimary
                )
                Text(
                    text = " / $TOTAL_BEATS",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Normal,
                    color = ColorTextSecondary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Text(
                text = when {
                    calibrationDone -> "calibration complete"
                    beatsFired == 0 -> "get ready..."
                    else -> "taps completed"
                },
                fontSize = 13.sp,
                color = ColorTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // C-04: Per-tap feedback dots with glow
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(TOTAL_BEATS) { index ->
                    val dotColor = when {
                        index >= tapOffsets.size -> ColorDotPending
                        else -> {
                            val offset = tapOffsets[index]
                            when {
                                abs(offset) < 40L -> ColorOnBeat
                                abs(offset) < 80L -> ColorSlightlyOff
                                else -> ColorOffBeat
                            }
                        }
                    }
                    val isTapped = index < tapOffsets.size

                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .drawBehind {
                                val r = size.minDimension / 2f
                                val c = Offset(r, r)
                                // Glow layer for tapped dots (C-04)
                                if (isTapped) {
                                    drawCircle(
                                        color = dotColor.copy(alpha = 0.35f),
                                        radius = r * 2.2f,
                                        center = c
                                    )
                                }
                                drawCircle(color = dotColor, radius = r, center = c)
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // C-04: Live offset readout panel
            Box(
                modifier = Modifier
                    .background(
                        color = Color.White.copy(alpha = 0.03f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 32.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MEASURED OFFSET",
                        fontSize = 11.sp,
                        color = ColorTextSecondary,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val displayOffset = if (tapOffsets.isNotEmpty()) tapOffsets.last() else null
                    if (displayOffset != null) {
                        val sign = if (displayOffset >= 0) "+" else ""
                        val offsetColor = when {
                            abs(displayOffset) < 40L -> ColorOnBeat
                            abs(displayOffset) < 80L -> ColorSlightlyOff
                            else -> ColorOffBeat
                        }
                        Text(
                            text = "$sign${displayOffset} ms",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = offsetColor
                        )
                    } else {
                        Text(
                            text = "— ms",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorTextSecondary
                        )
                    }
                }
            }

            // Computed offset result + action buttons
            val offset = computedOffsetMs
            if (offset != null) {
                Spacer(modifier = Modifier.height(16.dp))

                val sign = if (offset >= 0) "+" else ""
                Text(
                    text = "Offset: $sign${offset}ms",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = playerPalette.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        audioEngine.stopCalibration()
                        viewModel.onCalibrationComplete(offset)
                    }
                ) {
                    Text(text = "Done", fontSize = 18.sp)
                }
            } else if (calibrationDone) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Not enough taps to calculate offset.",
                    fontSize = 14.sp,
                    color = ColorTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        audioEngine.stopCalibration()
                        viewModel.onCalibrationComplete(0L)
                    }
                ) {
                    Text(text = "Skip", fontSize = 18.sp)
                }
            }
        }

        // C-01: Back/cancel button — absolute overlay in top-left corner
        Box(
            modifier = Modifier
                .padding(top = 56.dp, start = 24.dp)
                .size(40.dp)
                .background(
                    color = Color.White.copy(alpha = 0.06f),
                    shape = CircleShape
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            audioEngine.stopCalibration()
                            viewModel.navigate(AppScreen.Home)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Back arrow using Unicode left-pointing angle bracket
            Text(
                text = "‹",
                fontSize = 24.sp,
                color = ColorTextSecondary,
                fontWeight = FontWeight.Light,
                lineHeight = 24.sp
            )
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
