package com.tarksh.rhythm_territory.platform

/**
 * Haptic feedback intensity mapped to tap tier quality.
 */
enum class HapticType { PERFECT, GREAT, GOOD, OK }

/**
 * Platform-specific haptic feedback engine.
 *
 * Android: VibrationEffect / Vibrator API
 * iOS: UIImpactFeedbackGenerator / CoreHaptics
 */
expect class Haptics(context: Any) {
    fun trigger(type: HapticType)
}
