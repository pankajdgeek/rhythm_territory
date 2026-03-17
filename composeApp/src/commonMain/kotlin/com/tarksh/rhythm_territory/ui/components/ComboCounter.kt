package com.tarksh.rhythm_territory.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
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
 * Displays the current combo count with escalating color and glow feedback.
 *
 * Color escalation thresholds:
 * - combo < 4   → muted secondary text color
 * - combo >= 4  → [ColorTierGreat] (green)
 * - combo >= 8  → [ColorTierPerfect] (yellow-green)
 * - combo >= 16 → [ColorPlayer] (purple, maximum intensity) with glow
 *
 * G-03 improvement: Added glow background halo at high combo counts and
 * a brief scale pop animation on each combo increment.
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
        combo >= 16 -> 44.sp
        combo >= 8  -> 38.sp
        combo >= 4  -> 34.sp
        else        -> 30.sp
    }

    // G-03: Scale pop on each new combo value
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(combo) {
        if (combo > 0) {
            scaleAnim.snapTo(1.25f)
            scaleAnim.animateTo(1f, animationSpec = tween(durationMillis = 180))
        }
    }

    // Glow intensity scales with combo level
    val glowAlpha = when {
        combo >= 16 -> 0.35f
        combo >= 8  -> 0.20f
        combo >= 4  -> 0.10f
        else        -> 0f
    }

    Column(
        modifier = modifier
            .padding(8.dp)
            .drawBehind {
                // Glow halo at high combo (G-03)
                if (glowAlpha > 0f) {
                    drawCircle(
                        color  = comboColor.copy(alpha = glowAlpha),
                        radius = size.minDimension * 0.9f
                    )
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Display combo as "7×" format (design sample: .combo-num)
        AnimatedContent(
            targetState = combo,
            transitionSpec = {
                (fadeIn(tween(100)) + scaleIn(tween(100), initialScale = 0.75f))
                    .togetherWith(fadeOut(tween(60)))
            },
            label = "combo-number"
        ) { displayCombo ->
            Text(
                text       = if (displayCombo > 0) "${displayCombo}\u00D7" else "",
                color      = comboColor,
                fontSize   = fontSize,
                fontWeight = FontWeight.ExtraBold,
                textAlign  = TextAlign.Center,
                modifier   = Modifier.scale(scaleAnim.value)
            )
        }

        // "COMBO" label always shown when combo is active (design sample: .combo-label)
        if (combo > 0) {
            Text(
                text          = "COMBO",
                color         = comboColor.copy(alpha = 0.70f),
                fontSize      = 10.sp,
                fontWeight    = FontWeight.Bold,
                textAlign     = TextAlign.Center,
                letterSpacing = 1.5.sp
            )
        }
    }
}
