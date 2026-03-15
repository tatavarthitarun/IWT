package com.tatav.iwt

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Manages haptic feedback for workout events
 * Provides different vibration patterns for different workout states
 */
class HapticManager(context: Context) {
    
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    
    companion object {
        private const val TAG = "HapticManager"
        private const val VIBRATION_DURATION = 300L
        private const val PAUSE_DURATION = 150L
        private const val STRONG_AMPLITUDE = VibrationEffect.DEFAULT_AMPLITUDE
    }
    
    /**
     * Vibrate once for workout start/end
     */
    fun vibrateOnce() {
        Log.d(TAG, "Vibrating once")
        if (vibrator.hasVibrator()) {
            try {
                val effect = VibrationEffect.createOneShot(VIBRATION_DURATION, STRONG_AMPLITUDE)
                vibrator.vibrate(effect)
                Log.d(TAG, "Vibration started successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting vibration: ${e.message}")
            }
        } else {
            Log.w(TAG, "Device does not support vibration")
        }
    }
    
    /**
     * Vibrate twice for activity transitions (slow to fast, fast to slow)
     */
    fun vibrateTwice() {
        Log.d(TAG, "Vibrating twice")
        if (vibrator.hasVibrator()) {
            try {
                val timings = longArrayOf(0, VIBRATION_DURATION, VIBRATION_DURATION + PAUSE_DURATION, VIBRATION_DURATION)
                val amplitudes = intArrayOf(0, STRONG_AMPLITUDE, 0, STRONG_AMPLITUDE)
                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(effect)
                Log.d(TAG, "Double vibration started successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting double vibration: ${e.message}")
            }
        } else {
            Log.w(TAG, "Device does not support vibration")
        }
    }

    /**
     * Vibrate with strength that increases with each phase (phase 0 = 1 pulse, phase 1 = 2 pulses, etc.).
     * Use for phase transitions so later phases feel more noticeable.
     */
    fun vibrateForPhase(phaseIndex: Int) {
        val pulses = (phaseIndex + 1).coerceAtLeast(1).coerceAtMost(5)
        Log.d(TAG, "Vibrating for phase $phaseIndex ($pulses pulses)")
        if (vibrator.hasVibrator()) {
            try {
                val timings = mutableListOf<Long>()
                val amplitudes = mutableListOf<Int>()
                var time = 0L
                repeat(pulses) {
                    timings.add(time)
                    time += VIBRATION_DURATION
                    amplitudes.add(STRONG_AMPLITUDE)
                    if (it < pulses - 1) {
                        timings.add(time)
                        time += PAUSE_DURATION
                        amplitudes.add(0)
                    }
                }
                val effect = VibrationEffect.createWaveform(
                    timings.toLongArray(),
                    amplitudes.toIntArray(),
                    -1
                )
                vibrator.vibrate(effect)
                Log.d(TAG, "Phase vibration started successfully ($pulses pulses)")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting phase vibration: ${e.message}")
            }
        } else {
            Log.w(TAG, "Device does not support vibration")
        }
    }

}