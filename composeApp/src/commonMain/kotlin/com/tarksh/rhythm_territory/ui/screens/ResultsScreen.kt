package com.tarksh.rhythm_territory.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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

// =============================================================================
// ResultsScreen
// =============================================================================

/**
 * Results screen displayed after a completed session.
 *
 * - Large accuracy % heading
 * - Territory delta animation on screen entry ("+N hexes" / "−N hexes", green/red)
 * - HexMapCanvas showing updated grid
 * - Ghost comparison rows: player vs ghost accuracy bars
 * - Share button: emoji grid to clipboard (Perfect/Great=🟩, Good/OK=🟨, Miss=⬜)
 * - Satisfaction rating: 1-5 stars, optional, saved to last SessionRecord
 * - Play Again button (only if daily gate not triggered)
 * - Home button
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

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

        // ---- Territory delta (animated in on entry) ----
        AnimatedVisibility(
            visible = showDelta && lastRecord != null,
            enter = fadeIn(animationSpec = tween(400)) +
                    slideInVertically(animationSpec = tween(400)) { it / 2 }
        ) {
            if (lastRecord != null) {
                TerritoryDeltaBadge(delta = lastRecord.territoryDelta)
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
                    text = "PLAY AGAIN",
                    color = ColorTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // ---- Home button ----
        TextButton(
            onClick = { viewModel.navigate(AppScreen.Home) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Home",
                color = ColorTextSecondary,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// =============================================================================
// TerritoryDeltaBadge
// =============================================================================

@Composable
private fun TerritoryDeltaBadge(delta: Int) {
    val (label, color) = when {
        delta > 0 -> "+$delta hexes" to Color(0xFF4CAF50)
        delta < 0 -> "$delta hexes"  to Color(0xFFE53935)
        else      -> "no change"     to ColorTextSecondary
    }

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
}

// =============================================================================
// GhostComparisonSection
// =============================================================================

/**
 * Shows player accuracy vs each of the 3 ghost tiers as animated labelled bars.
 */
@Composable
private fun GhostComparisonSection(playerAccuracy: Float) {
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

        // Player row
        AccuracyBarRow(
            label = "YOU",
            accuracy = playerAccuracy,
            barColor = ColorPlayer,
            barHighlight = ColorPlayerLight
        )

        // Each ghost tier uses the midpoint of its accuracy range for display
        AccuracyBarRow(
            label = "EASY",
            accuracy = (GhostTier.EASY.minAcc + GhostTier.EASY.maxAcc) / 2f,
            barColor = ColorGhostEasy,
            barHighlight = ColorGhostEasyLight
        )
        AccuracyBarRow(
            label = "MED",
            accuracy = (GhostTier.MEDIUM.minAcc + GhostTier.MEDIUM.maxAcc) / 2f,
            barColor = ColorGhostMed,
            barHighlight = ColorGhostMedLight
        )
        AccuracyBarRow(
            label = "HARD",
            accuracy = (GhostTier.HARD.minAcc + GhostTier.HARD.maxAcc) / 2f,
            barColor = ColorGhostHard,
            barHighlight = ColorGhostHardLight
        )
    }
}

@Composable
private fun AccuracyBarRow(
    label: String,
    accuracy: Float,
    barColor: Color,
    barHighlight: Color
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
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Label
        Text(
            text = label,
            color = ColorTextSecondary,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.width(40.dp)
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

        Spacer(modifier = Modifier.width(8.dp))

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
// SatisfactionRating
// =============================================================================

/**
 * 1–5 star optional satisfaction rating.
 */
@Composable
private fun SatisfactionRating(current: Int, onRate: (Int) -> Unit) {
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
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) ColorPlayer.copy(alpha = 0.8f) else ColorSurface
                        )
                        .border(
                            width = 1.dp,
                            color = if (filled) ColorPlayerLight
                                    else ColorTextSecondary.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .clickable { onRate(star) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (filled) "★" else "☆",
                        color = if (filled) ColorTextPrimary else ColorTextSecondary,
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

// =============================================================================
// ShareButton
// =============================================================================

/**
 * Copies an emoji grid from the session tap history to the system clipboard.
 *
 * Perfect / Great = 🟩
 * Good / OK       = 🟨
 * Miss             = ⬜
 * Rows of 5 taps, with a header line.
 */
@Composable
private fun ShareButton(record: SessionRecord) {
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Button(
        onClick = {
            val emojiText = generateEmojiGrid(record)
            clipboardManager.setText(AnnotatedString(emojiText))
            copied = true
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ColorSurface)
    ) {
        Text(
            text = if (copied) "Copied!" else "Share Result",
            color = if (copied) ColorTierGreat else ColorTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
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
