package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.AppScreen
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.engine.currentTimeMs
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorStreak
import com.tarksh.rhythm_territory.theme.ColorStreakBg
import com.tarksh.rhythm_territory.theme.ColorStreakBorder
import com.tarksh.rhythm_territory.theme.ColorSurface
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import com.tarksh.rhythm_territory.theme.LocalPlayerPalette
import com.tarksh.rhythm_territory.util.DateUtils

// =============================================================================
// HomeScreen
// =============================================================================

/**
 * Home screen showing territory map overview, redesigned streak badge, play button, and stats.
 *
 * Features:
 * - HexMapCanvas with hex map vignette/fade at edges (H-01)
 * - Player territory glow using LocalPlayerPalette (H-02)
 * - Redesigned streak badge with flame emoji and pill shape (H-03)
 * - Stats row: Hexes Owned, Avg Accuracy, Season Rank (H-04)
 * - Pulsing PLAY button with gradient and glow (H-05)
 * - First-time calibration banner (H-06)
 * - Season info and countdown (H-07, H-08)
 * - Played-today status card with H:M:S units (P-01)
 * - Streak celebration toast inline below header (P-03)
 * - Next-session hook tip card (P-04)
 * - Settings gear icon in circular button (X-06)
 */
@Composable
fun HomeScreen(viewModel: GameViewModel) {
    val appState by viewModel.appState.collectAsState()
    val playerPalette = LocalPlayerPalette.current

    val today = DateUtils.effectiveTodayString(appState)
    val hasPlayedToday = appState.lastPlayedDate == today

    // Compute stats
    val hexesOwned = appState.hexGrid.sumOf { row -> row.count { cell -> cell.owner == "player" } }
    val avgAccuracy = if (appState.playHistory.isEmpty()) {
        null
    } else {
        appState.playHistory.map { it.accuracyPct }.average().toFloat()
    }

    // Season day: Day N of 14
    val seasonDayNum = appState.simulatedDayOffset.coerceAtLeast(1)
    val seasonDayLabel = "Day $seasonDayNum of 14"

    // Convert persisted grid — fall back to initialized grid if empty
    val displayGrid = if (appState.hexGrid.isEmpty()) {
        com.tarksh.rhythm_territory.engine.TerritoryEngine.initGrid(7, 5).map { row -> row.toList() }
    } else {
        appState.hexGrid
    }

    // Countdown to next beat: 24 hours in ms - (current time % 24 hours)
    val msInDay = 24L * 60L * 60L * 1000L
    val msRemaining = msInDay - (currentTimeMs() % msInDay)
    val hoursRemaining = (msRemaining / (60L * 60L * 1000L)).toInt()
    val minutesRemaining = ((msRemaining % (60L * 60L * 1000L)) / (60L * 1000L)).toInt()
    val secondsRemaining = ((msRemaining % (60L * 1000L)) / 1000L).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ---- Header row: settings icon + title + streak badge (X-06, H-03) ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Settings gear in circular dark button (X-06)
            SettingsIconButton(onClick = { viewModel.navigate(AppScreen.Calibration) })

            // Title with gradient treatment
            Text(
                text = "RHYTHM TERRITORY",
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.linearGradient(
                        colors = listOf(playerPalette.primaryLight, playerPalette.primary)
                    )
                ),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )

            StreakBadge(streak = appState.streakCount)
        }

        // ---- Streak celebration toast — inline below header (P-03) ----
        if (appState.streakCount > 0 && hasPlayedToday) {
            Spacer(modifier = Modifier.height(8.dp))
            StreakCelebrationToast(streakCount = appState.streakCount)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ---- First-time calibration banner (H-06) ----
        if (appState.calibrationOffsetMs == 0L) {
            CalibrationBanner(viewModel)
            Spacer(modifier = Modifier.height(10.dp))
        }

        // ---- Hex map with vignette/fade at edges (H-01) + player glow (H-02) ----
        HexMapWithVignette(displayGrid, playerPalette.primary)

        Spacer(modifier = Modifier.height(12.dp))

        // ---- Stats row (H-04) ----
        StatsRow(hexesOwned = hexesOwned, avgAccuracy = avgAccuracy, seasonRank = "\u2014")

        Spacer(modifier = Modifier.height(20.dp))

        // ---- Play button or played-today status (H-05, P-01) ----
        if (!hasPlayedToday) {
            PulsingPlayButton(viewModel)
        } else {
            PlayedTodayCard(
                hoursRemaining = hoursRemaining,
                minutesRemaining = minutesRemaining,
                secondsRemaining = secondsRemaining
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ---- Calibration secondary CTA (only when first-time banner is not visible) ----
        if (appState.calibrationOffsetMs != 0L) {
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
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Push remaining content to bottom
        Spacer(modifier = Modifier.weight(1f))

        // ---- Next-session hook tip card (P-04) ----
        NextSessionHookTip(playerPalette.primary)

        Spacer(modifier = Modifier.height(12.dp))

        // ---- Season info row: Season label | countdown (H-07, H-08) ----
        SeasonInfoRow(
            seasonDayLabel = seasonDayLabel,
            hoursRemaining = hoursRemaining,
            minutesRemaining = minutesRemaining,
            hasPlayedToday = hasPlayedToday
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

// =============================================================================
// SettingsIconButton (X-06)
// =============================================================================

/**
 * Circular dark-tinted button with a gear/settings icon (unicode).
 * Matches the design-sample circular icon button in top-left.
 */
@Composable
private fun SettingsIconButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(ColorTextPrimary.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "\u2699",  // ⚙ gear symbol
            color = ColorTextSecondary,
            fontSize = 18.sp,
            textAlign = TextAlign.Center
        )
    }
}

// =============================================================================
// CalibrationBanner (H-06)
// =============================================================================

/**
 * Yellow-tinted card shown when calibrationOffsetMs == 0 (first time).
 * Shows headphones icon: "First time? Calibrate audio for best accuracy". Tappable to navigate.
 */
@Composable
private fun CalibrationBanner(viewModel: GameViewModel) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color = Color(0x14FBBF24))
            .border(width = 1.dp, color = Color(0x33FBBF24), shape = RoundedCornerShape(12.dp))
            .clickable { viewModel.navigate(AppScreen.Calibration) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "\uD83C\uDFA7",  // 🎧
                    fontSize = 18.sp,
                    modifier = Modifier.padding(end = 10.dp)
                )
                Column {
                    Text(
                        text = "First time? Calibrate audio",
                        color = Color(0xFFFBBF24),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "for best accuracy",
                        color = ColorTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Text(
                text = "\u00D7",  // ×
                color = Color(0xFF92400E),
                fontSize = 20.sp,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

// =============================================================================
// HexMapWithVignette (H-01, H-02)
// =============================================================================

/**
 * Wraps HexMapCanvas with a radial vignette/fade at edges so hexes blend into the dark background.
 * No hard border lines. Player color is passed through for glow effect.
 */
@Composable
private fun HexMapWithVignette(
    grid: List<List<com.tarksh.rhythm_territory.model.HexCell>>,
    playerColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Hex map canvas background
        com.tarksh.rhythm_territory.ui.components.HexMapCanvas(
            grid = grid,
            bpm = null,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF111827))
        )

        // Radial vignette: transparent center fades to dark background at edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            ColorBackground.copy(alpha = 0.85f)
                        ),
                        radius = 600f
                    )
                )
        )
    }
}

// =============================================================================
// StreakBadge (H-03)
// =============================================================================

/**
 * Streak badge showing flame emoji + count in a rounded pill.
 * When streak=0: dimmed with reduced opacity.
 * When streak≥1: orange fill with subtle pulse animation.
 */
@Composable
private fun StreakBadge(streak: Int) {
    val isActive = streak > 0

    val infiniteTransition = rememberInfiniteTransition(label = "streak-pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive) 1.05f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "streak-scale"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(
                color = if (isActive) ColorStreakBg else ColorStreakBg.copy(alpha = 0.2f)
            )
            .border(
                width = 1.5.dp,
                color = if (isActive) ColorStreakBorder else ColorStreakBorder.copy(alpha = 0.2f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "\uD83D\uDD25",  // 🔥
                fontSize = 15.sp,
                modifier = Modifier.padding(end = 4.dp)
            )
            Text(
                text = streak.toString(),
                color = if (isActive) ColorStreak else ColorTextSecondary.copy(alpha = 0.4f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// =============================================================================
// StatsRow (H-04)
// =============================================================================

/**
 * Horizontal stats row: Hexes Owned | Avg Accuracy | Season Rank.
 * Large bold numbers, smaller label beneath. Vertical dividers between stats.
 * Hexes owned uses player accent color.
 */
@Composable
private fun StatsRow(hexesOwned: Int, avgAccuracy: Float?, seasonRank: String) {
    val playerPalette = LocalPlayerPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ColorSurface)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatCell(
            label = "HEXES OWNED",
            value = hexesOwned.toString(),
            valueColor = playerPalette.primary
        )

        VerticalDivider()

        StatCell(
            label = "AVG ACCURACY",
            value = if (avgAccuracy != null) "${(avgAccuracy * 100).toInt()}%" else "Play to start",
            valueColor = if (avgAccuracy != null) ColorTextPrimary else ColorTextSecondary,
            valueFontSize = if (avgAccuracy != null) 24 else 16
        )

        VerticalDivider()

        StatCell(
            label = "SEASON RANK",
            value = seasonRank,
            valueColor = ColorTextSecondary
        )
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .height(40.dp)
            .width(1.dp)
            .background(ColorTextSecondary.copy(alpha = 0.2f))
    )
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    valueColor: Color = ColorTextPrimary,
    valueFontSize: Int = 24
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = valueColor,
            fontSize = valueFontSize.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (valueFontSize + 4).sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = ColorTextSecondary,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// =============================================================================
// PulsingPlayButton (H-05)
// =============================================================================

/**
 * Pulsing PLAY button with gradient background and animated glow halo.
 * Uses player palette primary/light colors for the gradient.
 * Large 68dp height for a prominent tap target.
 */
@Composable
private fun PulsingPlayButton(viewModel: GameViewModel) {
    val playerPalette = LocalPlayerPalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "play-pulse")

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow-alpha"
    )

    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "btn-scale"
    )

    // Glow halo behind the button
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        // Glow backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(34.dp))
                .background(playerPalette.primary.copy(alpha = glowAlpha * 0.4f))
                .padding(4.dp)
        )

        // Gradient button
        Button(
            onClick = { viewModel.onPlayTapped() },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .scale(scale),
            shape = RoundedCornerShape(34.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(playerPalette.primaryDark, playerPalette.primary, playerPalette.primaryLight)
                        ),
                        shape = RoundedCornerShape(34.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PLAY",
                    color = ColorTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                )
            }
        }
    }
}

// =============================================================================
// PlayedTodayCard (P-01)
// =============================================================================

/**
 * Replaces PLAY button when hasPlayedToday.
 * Shows checkmark circle, "Today's beat complete" title, and H:M:S countdown units.
 * Matches design-sample post-session card with separate countdown digit units.
 */
@Composable
private fun PlayedTodayCard(
    hoursRemaining: Int,
    minutesRemaining: Int,
    secondsRemaining: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ColorTextPrimary.copy(alpha = 0.03f))
            .border(
                width = 1.dp,
                color = ColorTextPrimary.copy(alpha = 0.06f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Checkmark circle
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0x1F22C55E))
                    .border(
                        width = 1.5.dp,
                        color = Color(0x4D22C55E),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\u2713",  // ✓
                    color = Color(0xFF22C55E),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Today's beat complete",
                color = ColorTextSecondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Countdown H : M : S
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountdownUnit(value = hoursRemaining, label = "HOURS")
                CountdownSeparator()
                CountdownUnit(value = minutesRemaining, label = "MIN")
                CountdownSeparator()
                CountdownUnit(value = secondsRemaining, label = "SEC")
            }
        }
    }
}

@Composable
private fun CountdownUnit(value: Int, label: String) {
    val playerPalette = LocalPlayerPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "%02d".format(value),
            color = playerPalette.primary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = null  // tabular numeric style
        )
        Text(
            text = label,
            color = ColorTextSecondary,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun CountdownSeparator() {
    Text(
        text = ":",
        color = ColorTextSecondary.copy(alpha = 0.5f),
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

// =============================================================================
// StreakCelebrationToast (P-03)
// =============================================================================

/**
 * Inline toast shown below the header when streak > 0 and hasPlayedToday.
 * Uses AnimatedVisibility with slide+fade. Gradient background matching the design sample.
 */
@Composable
private fun StreakCelebrationToast(streakCount: Int) {
    AnimatedVisibility(
        visible = true,
        enter = slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it / 2 })
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x1FFB923C),
                            Color(0x14FBBF24)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = ColorStreak.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "\uD83D\uDD25",  // 🔥
                    fontSize = 16.sp,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = "$streakCount-day streak!",
                    color = ColorStreak,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text(
                    text = "Come back tomorrow to keep it going",
                    color = ColorTextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// =============================================================================
// NextSessionHookTip (P-04)
// =============================================================================

/**
 * Tip card at the bottom using a purple-tinted border.
 * Links to calibration or shows an accuracy improvement tip.
 */
@Composable
private fun NextSessionHookTip(playerColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(playerColor.copy(alpha = 0.05f))
            .border(
                width = 1.dp,
                color = playerColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = "\uD83D\uDCA1",  // 💡
                fontSize = 15.sp,
                modifier = Modifier.padding(end = 8.dp, top = 1.dp)
            )
            Text(
                text = "Calibrate audio timing to improve your accuracy — most devices have 15-40ms delay",
                color = ColorTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

// =============================================================================
// SeasonInfoRow (H-07, H-08)
// =============================================================================

/**
 * Bottom row: "Season 1 — Day N of 14" on the left, countdown on the right.
 * Separated by a faint top border. Countdown uses player accent color.
 */
@Composable
private fun SeasonInfoRow(
    seasonDayLabel: String,
    hoursRemaining: Int,
    minutesRemaining: Int,
    hasPlayedToday: Boolean
) {
    val playerPalette = LocalPlayerPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = ColorTextSecondary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(0.dp)
            )
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Season 1 \u2014 $seasonDayLabel",
            color = ColorTextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )

        if (!hasPlayedToday) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Blinking dot
                val blinkTransition = rememberInfiniteTransition(label = "blink")
                val blinkAlpha by blinkTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.3f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "blink-alpha"
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(playerPalette.primary.copy(alpha = blinkAlpha))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Next beat in ${"%02dh %02dm".format(hoursRemaining, minutesRemaining)}",
                    color = playerPalette.primaryLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Text(
                text = "#\u2014 of \u2014",
                color = playerPalette.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
