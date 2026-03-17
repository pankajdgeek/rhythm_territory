package com.tarksh.rhythm_territory.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarksh.rhythm_territory.theme.ColorPlayer
import com.tarksh.rhythm_territory.theme.ColorTextSecondary
import com.tarksh.rhythm_territory.theme.ColorTierGreat
import com.tarksh.rhythm_territory.theme.ColorTierMiss
import com.tarksh.rhythm_territory.theme.ColorTierPerfect

// =============================================================================
// ComboCounter
// =============================================================================

/**
 * Displays the current combo count with escalating color feedback.
 *
 * Color escalation thresholds:
 * - combo < 4   → muted secondary text color
 * - combo >= 4  → [ColorTierGreat] (green)
 * - combo >= 8  → [ColorTierPerfect] (yellow-green)
 * - combo >= 16 → [ColorPlayer] (purple, maximum intensity)
 *
 * The number animates with a brief scale+fade transition on each change.
 *
 * @param combo    Current combo count (0 = no combo active).
 * @param modifier Modifier for layout control.
 */
@Composable
fun ComboCounter(
    combo: Int,
    modifier: Modifier = Modifier
) {
    val comboColor = when {
        combo >= 16 -> ColorPlayer
        combo >= 8  -> ColorTierPerfect
        combo >= 4  -> ColorTierGreat
        else        -> ColorTextSecondary
    }

    val fontSize = when {
        combo >= 16 -> 48.sp
        combo >= 8  -> 40.sp
        combo >= 4  -> 36.sp
        else        -> 32.sp
    }

    Column(
        modifier = modifier.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = combo,
            transitionSpec = {
                (fadeIn(tween(120)) + scaleIn(tween(120), initialScale = 0.8f))
                    .togetherWith(fadeOut(tween(80)))
            },
            label = "combo-number"
        ) { displayCombo ->
            Text(
                text       = if (displayCombo > 0) displayCombo.toString() else "",
                color      = comboColor,
                fontSize   = fontSize,
                fontWeight = FontWeight.Bold,
                textAlign  = TextAlign.Center
            )
        }

        if (combo >= 4) {
            Text(
                text      = "COMBO",
                color     = comboColor.copy(alpha = 0.75f),
                fontSize  = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}
