package com.tarksh.rhythm_territory.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// =============================================================================
// OKLCH → sRGB conversion
// =============================================================================

fun oklchToColor(l: Float, c: Float, h: Float): Color {
    val hRad = h * (Math.PI / 180.0).toFloat()
    val a = c * cos(hRad)
    val b = c * sin(hRad)
    val lPlus = l + 0.3963377774f * a + 0.2158037573f * b
    val mPlus = l - 0.1055613458f * a - 0.0638541728f * b
    val sPlus = l - 0.0894841775f * a - 1.2914855480f * b
    val lLin = lPlus * lPlus * lPlus
    val mLin = mPlus * mPlus * mPlus
    val sLin = sPlus * sPlus * sPlus
    val r = +4.0767416621f * lLin - 3.3077115913f * mLin + 0.2309699292f * sLin
    val g = -1.2684380046f * lLin + 2.6097574011f * mLin - 0.3413193965f * sLin
    val bL = -0.0041960863f * lLin - 0.7034186147f * mLin + 1.7076147010f * sLin
    fun gammaCompress(x: Float): Float {
        val clamped = x.coerceIn(0f, 1f)
        return if (clamped <= 0.0031308f) 12.92f * clamped
        else 1.055f * clamped.toDouble().pow(1.0 / 2.4).toFloat() - 0.055f
    }
    return Color(red = gammaCompress(r), green = gammaCompress(g), blue = gammaCompress(bL), alpha = 1f)
}

// =============================================================================
// Game color constants
// =============================================================================

val ColorBackground = Color(0xFF0A0A0F)
val ColorSurface = Color(0xFF12121A)
val ColorTextPrimary = Color(0xFFE8E8F0)
val ColorTextSecondary = Color(0xFF9090A8)
val ColorHexUnowned = Color(0xFF1E1E2A)
val ColorHexUnownedStroke = Color(0xFF2A2A3A)

// --- Default Player (hue 280, purple) ---
val ColorPlayer = oklchToColor(l = 0.60f, c = 0.18f, h = 280f)
val ColorPlayerLight = oklchToColor(l = 0.70f, c = 0.18f, h = 280f)
val ColorPlayerDark = oklchToColor(l = 0.50f, c = 0.18f, h = 280f)

// --- Ghost Easy (hue 150, green) ---
val ColorGhostEasy = oklchToColor(l = 0.60f, c = 0.15f, h = 150f)
val ColorGhostEasyLight = oklchToColor(l = 0.70f, c = 0.15f, h = 150f)

// --- Ghost Medium (hue 30, orange) ---
val ColorGhostMed = oklchToColor(l = 0.62f, c = 0.16f, h = 30f)
val ColorGhostMedLight = oklchToColor(l = 0.72f, c = 0.16f, h = 30f)

// --- Ghost Hard (hue 200, blue) ---
val ColorGhostHard = oklchToColor(l = 0.58f, c = 0.14f, h = 200f)
val ColorGhostHardLight = oklchToColor(l = 0.68f, c = 0.14f, h = 200f)

// --- Tap-tier accent colors ---
val ColorTierPerfect = oklchToColor(l = 0.82f, c = 0.18f, h = 75f)
val ColorTierGreat   = oklchToColor(l = 0.74f, c = 0.16f, h = 150f)
val ColorTierGood    = oklchToColor(l = 0.68f, c = 0.12f, h = 220f)
val ColorTierOk      = oklchToColor(l = 0.60f, c = 0.08f, h = 280f)
val ColorTierMiss    = oklchToColor(l = 0.45f, c = 0.10f, h = 20f)

// --- Streak colors ---
val ColorStreak = Color(0xFFFB923C)
val ColorStreakBg = Color(0x1FFB923C)
val ColorStreakBorder = Color(0x4DFB923C)

// --- Player color tinting constants (X-04) ---
// Semi-transparent player color used for glow effects (e.g., button halos, streak badge glow)
val ColorPlayerGlow = ColorPlayer.copy(alpha = 0.40f)
// Very dim player color used for card backgrounds (e.g., stat card surface tint)
val ColorPlayerSurface = ColorPlayer.copy(alpha = 0.08f)

// =============================================================================
// Player-hue dynamic palette (X-04: color is identity)
// =============================================================================

/**
 * Player-identity colors derived from a single hue value.
 * Buttons, badges, accents, and map colors reference this palette.
 */
data class PlayerPalette(
    val primary: Color,
    val primaryLight: Color,
    val primaryDark: Color,
    val primaryMuted: Color,
    val primaryGlow: Color
) {
    companion object {
        fun fromHue(hue: Int): PlayerPalette {
            val h = hue.toFloat()
            return PlayerPalette(
                primary      = oklchToColor(l = 0.60f, c = 0.18f, h = h),
                primaryLight = oklchToColor(l = 0.72f, c = 0.18f, h = h),
                primaryDark  = oklchToColor(l = 0.48f, c = 0.18f, h = h),
                primaryMuted = oklchToColor(l = 0.60f, c = 0.18f, h = h).copy(alpha = 0.15f),
                primaryGlow  = oklchToColor(l = 0.65f, c = 0.22f, h = h).copy(alpha = 0.4f)
            )
        }
    }
}

/** CompositionLocal for the player's dynamic color palette. */
val LocalPlayerPalette = staticCompositionLocalOf { PlayerPalette.fromHue(280) }

// =============================================================================
// Owner color helpers
// =============================================================================

fun ownerColor(owner: String?): Color = when (owner) {
    "player"     -> ColorPlayer
    "ghost_easy" -> ColorGhostEasy
    "ghost_med"  -> ColorGhostMed
    "ghost_hard" -> ColorGhostHard
    else         -> ColorHexUnowned
}

fun ownerColor(owner: String?, playerColor: Color): Color = when (owner) {
    "player"     -> playerColor
    "ghost_easy" -> ColorGhostEasy
    "ghost_med"  -> ColorGhostMed
    "ghost_hard" -> ColorGhostHard
    else         -> ColorHexUnowned
}

// =============================================================================
// MaterialTheme wrapper
// =============================================================================

@Composable
fun RhythmTheme(playerHue: Int = 280, content: @Composable () -> Unit) {
    val palette = PlayerPalette.fromHue(playerHue)
    val colorScheme: ColorScheme = darkColorScheme(
        primary              = palette.primary,
        onPrimary            = ColorTextPrimary,
        primaryContainer     = palette.primaryDark,
        onPrimaryContainer   = ColorTextPrimary,
        secondary            = ColorGhostEasy,
        onSecondary          = ColorBackground,
        tertiary             = ColorGhostMed,
        onTertiary           = ColorBackground,
        background           = ColorBackground,
        onBackground         = ColorTextPrimary,
        surface              = ColorSurface,
        onSurface            = ColorTextPrimary,
        surfaceVariant       = Color(0xFF1E1E2A),
        onSurfaceVariant     = ColorTextSecondary,
        outline              = Color(0xFF3A3A4E),
        error                = ColorTierMiss,
        onError              = ColorTextPrimary
    )
    CompositionLocalProvider(LocalPlayerPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
