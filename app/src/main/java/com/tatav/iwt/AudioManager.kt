package com.tatav.iwt

import android.media.AudioManager as AndroidAudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * Manages audio feedback for workout events
 * Provides sound notifications for workout start and phase transitions
 */
class AudioManager() {
    
    private var toneGenerator: ToneGenerator? = null
    
    companion object {
        private const val TAG = "AudioManager"
    }
    
    init {
        initializeToneGenerator()
    }
    
    private fun initializeToneGenerator() {
        try {
            toneGenerator = ToneGenerator(AndroidAudioManager.STREAM_MUSIC, 100)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing ToneGenerator: ${e.message}")
        }
    }
    
    /**
     * Play a single beep sound for workout start/end
     */
    fun playStartSound() {
        playTone(ToneGenerator.TONE_PROP_BEEP)
    }
    
    /**
     * Play two beep sounds for activity transitions (slow to fast, fast to slow)
     */
    fun playTransitionSound() {
        // Play the sound twice with a small delay to create a double beep effect
        playTone(ToneGenerator.TONE_PROP_BEEP2)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            playTone(ToneGenerator.TONE_PROP_BEEP2)
        }, 300) // 300ms delay between beeps
    }
    
    /**
     * Play a tone with specified tone type
     */
    private fun playTone(toneType: Int) {
        try {
            // The beep uses the music stream; tell the other-audio watcher it is ours.
            com.tatav.iwt.sound.OtherAudioMonitor.noteOwnSound(1_500)
            toneGenerator?.startTone(toneType, 200) // 200ms duration
        } catch (e: Exception) {
            Log.e(TAG, "Error playing tone: ${e.message}")
        }
    }
    
    /**
     * Release resources
     */
    fun release() {
        toneGenerator?.release()
        toneGenerator = null
    }
} 