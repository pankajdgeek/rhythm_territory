package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.AppScreen
import com.tarksh.rhythm_territory.GameViewModel
import com.tarksh.rhythm_territory.currentDateString
import com.tarksh.rhythm_territory.model.GhostTier
import com.tarksh.rhythm_territory.model.SessionRecord
import com.tarksh.rhythm_territory.model.TapTier
import com.tarksh.rhythm_territory.theme.ColorBackground
import com.tarksh.rhythm_territory.theme.ColorGhostEasy
import com.tarksh.rhythm_territory.theme.ColorGhostEasyLight
import com.tarksh.rhythm_territory.theme.ColorGhostHard
import com.tarksh.rhythm_territory.theme.ColorGhostHardLight
import com.tarksh.rhythm_territory.theme.ColorGhostMed
import com.tarksh.rhythm_territory.theme.ColorGhostMedLight
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorPlayerLight
import com.tarksh.rhythm_territory.theme.ColorSurface
import com.tarksh.rhythm_territory.theme.ColorTextPrimary
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import com.tarksh.rhythm_territory.theme.ColorTierGood
import com.tarksh.rhythm_territory.theme.ColorTierGreat
import com.tarksh.rhythm_territory.theme.ColorTierMiss
import com.tarksh.rhythm_territory.theme.ColorTierOk
import com.tarksh.rhythm_territory.theme.ColorTierPerfect
import com.tarksh.rhythm_territory.theme.LocalPlayerPalette

// =============================================================================
// ResultsScreen
// =============================================================================

/**
 * Results screen displayed after a completed session.
 *
 * - Large accuracy % heading
 * - Encouragement card for low/first scores (R-01)
 * - Territory delta animation with context (R-02)
 * - HexMapCanvas showing updated grid
 * - Tap breakdown section (R-07)
 * - Ghost comparison rows with consistent labeling (R-03)
 * - Star rating interactive states (R-04)
 * - Share button redesign with emoji preview (R-05)
 * - Back arrow navigation (R-06)
 * - Play Again button (only if daily gate not triggered)
 */
@Composable
fun ResultsScreen(viewModel: GameViewModel) {
    val appState by viewModel.appState.collectAsState()

    val today = currentDateString()
    val hasPlayedToday = appState.lastPlayedDate == today

    // The most recent session record is the last element in playHistory
    val lastRecord: SessionRecord? = appState.playHistory.lastOrNull()

    // Build display grid (same as HomeScreen: fall back to fresh grid if AppState.hexGrid empty)
    val displayGrid = if (appState.hexGrid.isEmpty()) {
        com.tarksh.rhythm_territory.engine.TerritoryEngine.initGrid(7, 5).map { it.toList() }
    } else {
        appState.hexGrid
    }

    // Satisfaction rating — read from record if already rated, else 0
    var satisfactionRating by remember { mutableIntStateOf(lastRecord?.satisfactionRating ?: 0) }

    // Territory delta animation trigger
    var showDelta by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(300)
        showDelta = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
    ) {
        // Back arrow (top-left)
        TextButton(
            onClick = { viewModel.navigate(AppScreen.Home) },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(44.dp),
        ) {
            Text(
                text = "←",
                color = ColorTextSecondary,
                fontSize = 24.sp
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // ---- Accuracy heading ----
            if (lastRecord != null) {
                val accuracyPct = (lastRecord.accuracyPct * 100).toInt()
                Text(
                    text = "$accuracyPct%",
                    color = accuracyColor(lastRecord.accuracyPct),
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 72.sp
                )
                Text(
                    text = "ACCURACY",
                    color = ColorTextSecondary,
                    fontSize = 12.sp,
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "—",
                    color = ColorTextSecondary,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ---- Encouragement card for low/first scores (R-01) ----
            if (lastRecord != null && (lastRecord.accuracyPct < 0.20f || appState.playHistory.size <= 1)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ColorTierGreat.copy(alpha = 0.12f))
                        .border(1.dp, ColorTierGreat.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Nice first try! Accuracy improves fast — most players double their score by Day 3.",
                        color = ColorTextPrimary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // ---- Territory delta (animated in on entry) ----
            AnimatedVisibility(
                visible = showDelta && lastRecord != null,
                enter = fadeIn(animationSpec = tween(400)) +
                        slideInVertically(animationSpec = tween(400)) { it / 2 }
            ) {
                if (lastRecord != null) {
                    TerritoryDeltaBadge(delta = lastRecord.territoryDelta, currentHexCount = appState.hexGrid.size)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ---- Hex map (updated grid, static) ----
            com.tarksh.rhythm_territory.ui.components.HexMapCanvas(
                grid = displayGrid,
                bpm = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ColorSurface)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ---- Tap breakdown (R-07) ----
            if (lastRecord != null) {
                TapBreakdownSection(record = lastRecord)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // ---- Ghost comparison rows ----
            if (lastRecord != null) {
                GhostComparisonSection(playerAccuracy = lastRecord.accuracyPct)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ---- Satisfaction rating ----
            SatisfactionRating(
                current = satisfactionRating,
                onRate = { rating ->
                    satisfactionRating = rating
                    viewModel.updateSatisfactionRating(rating)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ---- Share button ----
            if (lastRecord != null) {
                ShareButton(record = lastRecord)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // ---- Play Again (only if daily gate not yet triggered) ----
            if (!hasPlayedToday) {
                Button(
                    onClick = { viewModel.startSession() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ColorPlayer)
                ) {
                    Text(
                        text = "Play Again",
                        color = ColorTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// =============================================================================
// TerritoryDeltaBadge
// =============================================================================

@Composable
private fun TerritoryDeltaBadge(delta: Int, currentHexCount: Int) {
    val (label, color) = when {
        delta > 0 -> "+$delta hexes" to Color(0xFF4CAF50)
        delta < 0 -> "$delta hexes"  to Color(0xFFE53935)
        else      -> "no change"     to ColorTextSecondary
    }

    val previousHexCount = currentHexCount + kotlin.math.abs(delta)
    val contextLabel = "$previousHexCount → $currentHexCount owned"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(color.copy(alpha = 0.15f))
                .border(
                    width = 1.dp,
                    color = color.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = color,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = contextLabel,
            color = ColorTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

// =============================================================================
// TapBreakdownSection (R-07)
// =============================================================================

/**
 * Shows the distribution of tap tiers (Perfect, Great, Good, OK, Miss) as
 * horizontal bars with counts.
 */
@Composable
private fun TapBreakdownSection(record: SessionRecord) {
    val tapCounts = TapTierCount(
        perfect = record.tapHistory.count { it.tier == TapTier.PERFECT },
        great = record.tapHistory.count { it.tier == TapTier.GREAT },
        good = record.tapHistory.count { it.tier == TapTier.GOOD },
        ok = record.tapHistory.count { it.tier == TapTier.OK },
        miss = record.tapHistory.count { it.tier == TapTier.MISS }
    )

    val total = record.tapHistory.size.toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ColorSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "TAP BREAKDOWN",
            color = ColorTextSecondary,
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        TapTierBar(
            label = "Perfect",
            count = tapCounts.perfect,
            fraction = if (total > 0) tapCounts.perfect / total else 0f,
            color = ColorTierPerfect
        )
        TapTierBar(
            label = "Great",
            count = tapCounts.great,
            fraction = if (total > 0) tapCounts.great / total else 0f,
            color = ColorTierGreat
        )
        TapTierBar(
            label = "Good",
            count = tapCounts.good,
            fraction = if (total > 0) tapCounts.good / total else 0f,
            color = ColorTierGood
        )
        TapTierBar(
            label = "OK",
            count = tapCounts.ok,
            fraction = if (total > 0) tapCounts.ok / total else 0f,
            color = ColorTierOk
        )
        TapTierBar(
            label = "Miss",
            count = tapCounts.miss,
            fraction = if (total > 0) tapCounts.miss / total else 0f,
            color = ColorTierMiss
        )
    }
}

data class TapTierCount(
    val perfect: Int,
    val great: Int,
    val good: Int,
    val ok: Int,
    val miss: Int
)

@Composable
private fun TapTierBar(label: String, count: Int, fraction: Float, color: Color) {
    val animatedFraction = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        animatedFraction.animateTo(
            targetValue = fraction.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 500)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(50.dp),
            textAlign = TextAlign.End
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(ColorBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction.value)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(color)
            )
        }

        Text(
            text = "$count",
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End
        )
    }
}

// =============================================================================
// GhostComparisonSection (R-03)
// =============================================================================

/**
 * Shows player accuracy vs each of the 3 ghost tiers as animated labelled bars.
 * Uses consistent "Ghost 1"/"Ghost 2"/"Ghost 3" labeling with colored avatars.
 */
@Composable
private fun GhostComparisonSection(playerAccuracy: Float) {
    val palette = LocalPlayerPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ColorSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "VS GHOSTS",
            color = ColorTextSecondary,
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 2.dp)
        )

        // Player row with avatar
        AccuracyBarRow(
            label = "You",
            accuracy = playerAccuracy,
            barColor = palette.primary,
            barHighlight = palette.primary.copy(alpha = 0.8f),
            avatarColor = palette.primary,
            avatarLabel = "Y",
            showAvatar = true,
            isPlayer = true
        )

        // Each ghost tier uses the midpoint of its accuracy range for display
        AccuracyBarRow(
            label = "Ghost 1",
            accuracy = (GhostTier.EASY.minAcc + GhostTier.EASY.maxAcc) / 2f,
            barColor = ColorGhostEasy,
            barHighlight = ColorGhostEasyLight,
            avatarColor = ColorGhostEasy,
            avatarLabel = "1",
            showAvatar = true
        )
        AccuracyBarRow(
            label = "Ghost 2",
            accuracy = (GhostTier.MEDIUM.minAcc + GhostTier.MEDIUM.maxAcc) / 2f,
            barColor = ColorGhostMed,
            barHighlight = ColorGhostMedLight,
            avatarColor = ColorGhostMed,
            avatarLabel = "2",
            showAvatar = true
        )
        AccuracyBarRow(
            label = "Ghost 3",
            accuracy = (GhostTier.HARD.minAcc + GhostTier.HARD.maxAcc) / 2f,
            barColor = ColorGhostHard,
            barHighlight = ColorGhostHardLight,
            avatarColor = ColorGhostHard,
            avatarLabel = "3",
            showAvatar = true
        )
    }
}

@Composable
private fun AccuracyBarRow(
    label: String,
    accuracy: Float,
    barColor: Color,
    barHighlight: Color,
    avatarColor: Color = barColor,
    avatarLabel: String = "",
    showAvatar: Boolean = false,
    isPlayer: Boolean = false
) {
    val animatedFraction = remember { Animatable(0f) }
    LaunchedEffect(accuracy) {
        animatedFraction.animateTo(
            targetValue = accuracy.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 500)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Avatar circle (28dp) with initial label
        if (showAvatar) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = if (isPlayer) 0.3f else 0.2f))
                    .border(
                        width = if (isPlayer) 2.dp else 1.dp,
                        color = avatarColor.copy(alpha = if (isPlayer) 0.9f else 0.5f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (avatarLabel.isNotEmpty()) {
                    Text(
                        text = avatarLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Label
        Text(
            text = label,
            color = ColorTextSecondary,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.width(if (showAvatar) 50.dp else 40.dp)
        )

        // Bar track
        Box(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ColorBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction.value)
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Numeric label
        Text(
            text = "${(accuracy * 100).toInt()}%",
            color = barHighlight,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End
        )
    }
}

// =============================================================================
// SatisfactionRating (R-04)
// =============================================================================

/**
 * 1–5 star interactive satisfaction rating with scale animation and thanks message.
 *
 * Each tap triggers a bounce animation on the tapped star, fills stars with gold, and
 * shows a brief "Thanks!" confirmation that auto-hides after ~1.5s.
 */
@Composable
private fun SatisfactionRating(current: Int, onRate: (Int) -> Unit) {
    var showThanks by remember { mutableStateOf(false) }
    // Tap counter per star index — increment on each tap to re-trigger LaunchedEffect
    val tapCounters = remember { Array(5) { mutableIntStateOf(0) } }

    // Auto-hide "Thanks!" after showing
    LaunchedEffect(showThanks) {
        if (showThanks) {
            kotlinx.coroutines.delay(1500)
            showThanks = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "How was today's beat?",
            color = ColorTextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (star in 1..5) {
                val filled = star <= current
                val scale = remember { Animatable(1f) }
                val tapCount by tapCounters[star - 1]

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .scale(scale.value)
                        .clip(CircleShape)
                        .background(
                            if (filled) Color(0xFFFBBF24).copy(alpha = 0.15f) else ColorSurface
                        )
                        .border(
                            width = if (filled) 1.5.dp else 1.dp,
                            color = if (filled) Color(0xFFFBBF24)
                                    else ColorTextSecondary.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onRate(star)
                            tapCounters[star - 1].intValue++
                            showThanks = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (filled) "★" else "☆",
                        color = if (filled) Color(0xFFFBBF24) else ColorTextSecondary,
                        fontSize = 18.sp
                    )
                }

                // Re-triggers whenever tapCount changes (including re-taps of same star)
                LaunchedEffect(tapCount) {
                    if (tapCount > 0) {
                        scale.animateTo(1.2f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f))
                        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // "Thanks!" message with fade animation — auto-hides after 1.5s
        AnimatedVisibility(
            visible = showThanks,
            enter = fadeIn(animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(400))
        ) {
            Text(
                text = "Thanks!",
                color = Color(0xFFFBBF24),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// =============================================================================
// ShareButton (R-05)
// =============================================================================

/**
 * Bordered/outlined button with player palette primary color.
 * Shows emoji grid preview in monospace card above the button.
 * Copies emoji grid from the session tap history to the system clipboard.
 *
 * Perfect / Great = 🟩
 * Good / OK       = 🟨
 * Miss             = ⬜
 * Rows of 5 taps, with a header line.
 */
@Composable
private fun ShareButton(record: SessionRecord) {
    val clipboardManager = LocalClipboardManager.current
    val palette = LocalPlayerPalette.current
    var copied by remember { mutableStateOf(false) }

    val emojiText = generateEmojiGrid(record)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Emoji grid preview in monospace card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ColorSurface)
                .border(1.dp, palette.primary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Text(
                text = emojiText,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = ColorTextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bordered share button
        Button(
            onClick = {
                clipboardManager.setText(AnnotatedString(emojiText))
                copied = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = palette.primary
            ),
            border = BorderStroke(1.5.dp, palette.primary)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (copied) "Copied!" else "Share Result",
                    color = if (copied) palette.primary else palette.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "↗",
                    color = if (copied) palette.primary else palette.primary,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// =============================================================================
// Helpers
// =============================================================================

private fun accuracyColor(accuracy: Float): Color = when {
    accuracy >= 0.90f -> ColorTierPerfect
    accuracy >= 0.75f -> ColorTierGreat
    accuracy >= 0.55f -> ColorTierGood
    accuracy >= 0.40f -> ColorTierOk
    else              -> ColorTierMiss
}

/**
 * Generates an emoji grid string from a [SessionRecord]'s tap history.
 * Rows of 5 characters, preceded by a score header line.
 */
fun generateEmojiGrid(record: SessionRecord): String {
    val cells = record.tapHistory.map { tap ->
        when (tap.tier) {
            TapTier.PERFECT, TapTier.GREAT -> "\uD83D\uDFE9" // 🟩
            TapTier.GOOD,   TapTier.OK     -> "\uD83D\uDFE8" // 🟨
            TapTier.MISS                   -> "\u2B1C"        // ⬜
        }
    }

    val pct = (record.accuracyPct * 100).toInt()
    val header = "Rhythm Territory $pct%"
    val rows = cells.chunked(5).joinToString("\n") { it.joinToString("") }
    return if (rows.isBlank()) header else "$header\n$rows"
}
