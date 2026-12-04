package com.tatav.iwt

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.tatav.iwt.workout.PhaseKind

/**
 * Walk cues you can feel in a pocket (3.1 fix).
 *
 * - Vibrations are tagged as ALARM usage. Untagged vibrations count as touch feedback,
 *   which Android weakens or skips when the screen is off.
 * - Each phase has its own rhythm, so you can tell slow from fast without looking:
 *   slow = 2 long pulses, fast = 4 short quick pulses.
 */
class HapticManager(context: Context) {

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun start() = pulses(on = 700, off = 0, count = 1)
    fun once() = pulses(on = 400, off = 0, count = 1)
    fun finish() = pulses(on = 600, off = 300, count = 3)

    fun phase(kind: PhaseKind) = when (kind) {
        PhaseKind.SLOW -> pulses(on = 600, off = 300, count = 2)
        PhaseKind.FAST -> pulses(on = 250, off = 150, count = 4)
        PhaseKind.WARM_UP, PhaseKind.COOL_DOWN -> pulses(on = 800, off = 0, count = 1)
    }

    /** Durations in ms. Builds [off, on, off, on, ...] segments for createWaveform. */
    private fun pulses(on: Long, off: Long, count: Int) {
        if (!vibrator.hasVibrator()) return
        val timings = LongArray(count * 2)
        val amplitudes = IntArray(count * 2)
        val strong = if (vibrator.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE
        for (i in 0 until count) {
            timings[i * 2] = if (i == 0) 0 else off
            amplitudes[i * 2] = 0
            timings[i * 2 + 1] = on
            amplitudes[i * 2 + 1] = strong
        }
        try {
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(
                    effect,
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
            }
        } catch (e: Exception) {
            Log.e("HapticManager", "Vibration failed", e)
        }
    }
}
