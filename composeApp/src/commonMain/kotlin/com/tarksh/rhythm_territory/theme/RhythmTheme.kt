package com.tarksh.rhythm_territory.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// =============================================================================
// OKLCH → sRGB conversion (pure Kotlin, no platform dependencies)
// Reference: https://bottosson.github.io/posts/oklab/
// =============================================================================

/**
 * Convert OKLCH (perceptual lightness, chroma, hue-degrees) to Compose [Color].
 *
 * OKLCH → OKLab → linear sRGB → gamma-compressed sRGB.
 *
 * @param l Lightness in [0, 1]
 * @param c Chroma (typically [0, 0.4])
 * @param h Hue in degrees [0, 360)
 */
fun oklchToColor(l: Float, c: Float, h: Float): Color {
    val hRad = h * (Math.PI / 180.0).toFloat()

    // OKLCH → OKLab
    val a = c * cos(hRad)
    val b = c * sin(hRad)

    // OKLab → linear sRGB via inverse of Björn Ottosson's matrix
    val lPlus = l + 0.3963377774f * a + 0.2158037573f * b
    val mPlus = l - 0.1055613458f * a - 0.0638541728f * b
    val sPlus = l - 0.0894841775f * a - 1.2914855480f * b

    val lLin = lPlus * lPlus * lPlus
    val mLin = mPlus * mPlus * mPlus
    val sLin = sPlus * sPlus * sPlus

    val r = +4.0767416621f * lLin - 3.3077115913f * mLin + 0.2309699292f * sLin
    val g = -1.2684380046f * lLin + 2.6097574011f * mLin - 0.3413193965f * sLin
    val bL = -0.0041960863f * lLin - 0.7034186147f * mLin + 1.7076147010f * sLin

    // Gamma-compress (linear → sRGB)
    fun gammaCompress(x: Float): Float {
        val clamped = x.coerceIn(0f, 1f)
        return if (clamped <= 0.0031308f) {
            12.92f * clamped
        } else {
            1.055f * clamped.toDouble().pow(1.0 / 2.4).toFloat() - 0.055f
        }
    }

    return Color(
        red = gammaCompress(r),
        green = gammaCompress(g),
        blue = gammaCompress(bL),
        alpha = 1f
    )
}

// =============================================================================
// Game color constants — generated from OKLCH, matches prototype.html palette
// =============================================================================

/** App background #0a0a0f */
val ColorBackground = Color(0xFF0A0A0F)

/** Card / surface #12121a */
val ColorSurface = Color(0xFF12121a)

/** Primary text #e8e8f0 */
val ColorTextPrimary = Color(0xFFE8E8F0)

/** Muted text / secondary */
val ColorTextSecondary = Color(0xFF9090A8)

/** Unowned hex fill #1e1e2a */
val ColorHexUnowned = Color(0xFF1E1E2A)

/** Unowned hex stroke */
val ColorHexUnownedStroke = Color(0xFF2A2A3A)

// --- Player (hue 280, purple) ---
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
val ColorTierPerfect = oklchToColor(l = 0.82f, c = 0.18f, h = 75f)   // yellow-green
val ColorTierGreat   = oklchToColor(l = 0.74f, c = 0.16f, h = 150f)  // green
val ColorTierGood    = oklchToColor(l = 0.68f, c = 0.12f, h = 220f)  // blue
val ColorTierOk      = oklchToColor(l = 0.60f, c = 0.08f, h = 280f)  // muted purple
val ColorTierMiss    = oklchToColor(l = 0.45f, c = 0.10f, h = 20f)   // dim red

// =============================================================================
// Helper: map owner string to base hex color
// =============================================================================

/**
 * Returns the base fill color for a hex given its [owner] string.
 *
 * owner == null        → [ColorHexUnowned]
 * owner == "player"    → [ColorPlayer]
 * owner == "ghost_easy"→ [ColorGhostEasy]
 * owner == "ghost_med" → [ColorGhostMed]
 * owner == "ghost_hard"→ [ColorGhostHard]
 */
fun ownerColor(owner: String?): Color = when (owner) {
    "player"     -> ColorPlayer
    "ghost_easy" -> ColorGhostEasy
    "ghost_med"  -> ColorGhostMed
    "ghost_hard" -> ColorGhostHard
    else         -> ColorHexUnowned
}

// =============================================================================
// MaterialTheme wrapper
// =============================================================================

private val RhythmDarkColorScheme: ColorScheme = darkColorScheme(
    primary              = ColorPlayer,
    onPrimary            = ColorTextPrimary,
    primaryContainer     = ColorPlayerDark,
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

/**
 * Root theme composable for Rhythm Territory.
 *
 * Wraps [MaterialTheme] with the OKLCH-derived dark color scheme. All screens
 * and components should be called inside this wrapper.
 */
@Composable
fun RhythmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RhythmDarkColorScheme,
        content = content
    )
}
