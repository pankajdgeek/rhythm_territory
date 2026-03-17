package com.tarksh.rhythm_territory.platform

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

actual class Haptics actual constructor(context: Any) {

    private val vibrator: Vibrator? = run {
        val ctx = context as Context
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    actual fun trigger(type: HapticType) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        // duration and amplitude per tap tier
        val (durationMs, amplitude) = when (type) {
            HapticType.PERFECT -> Pair(30L, VibrationEffect.DEFAULT_AMPLITUDE)
            HapticType.GREAT   -> Pair(20L, 180)
            HapticType.GOOD    -> Pair(15L, 120)
            HapticType.OK      -> Pair(10L, 80)
        }

        val effect = VibrationEffect.createOneShot(durationMs, amplitude)
        v.vibrate(effect)
    }
}
