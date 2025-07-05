package com.tatav.iwt

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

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
        private const val VIBRATION_DURATION = 200L
        private const val PAUSE_DURATION = 100L
    }
    
    /**
     * Vibrate once for workout start/end
     */
    fun vibrateOnce() {
        if (vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(VIBRATION_DURATION, VibrationEffect.DEFAULT_AMPLITUDE)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(VIBRATION_DURATION)
            }
        }
    }
    
    /**
     * Vibrate twice for activity transitions (slow to fast, fast to slow)
     */
    fun vibrateTwice() {
        if (vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, VIBRATION_DURATION, VIBRATION_DURATION + PAUSE_DURATION, VIBRATION_DURATION)
                val amplitudes = intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, VIBRATION_DURATION, VIBRATION_DURATION + PAUSE_DURATION, VIBRATION_DURATION), -1)
            }
        }
    }
    
    /**
     * Check if device supports vibration
     */
    fun hasVibrator(): Boolean {
        return vibrator.hasVibrator()
    }
} 