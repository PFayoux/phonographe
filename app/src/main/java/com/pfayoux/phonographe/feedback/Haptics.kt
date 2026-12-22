package com.pfayoux.phonographe.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** L'application ne fait aucun son : les changements de micro se signalent par vibrations. */
class Haptics(context: Context) {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    /** [count] vibrations longues et bien séparées, faciles à compter. */
    fun pulses(count: Int) {
        if (count <= 0 || !vibrator.hasVibrator()) return
        val pattern = LongArray(count * 2) { i -> if (i == 0) 0L else if (i % 2 == 1) PULSE_MS else GAP_MS }
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }

    private companion object {
        const val PULSE_MS = 350L
        const val GAP_MS = 250L
    }
}
