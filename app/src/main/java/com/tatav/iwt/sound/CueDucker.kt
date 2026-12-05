package com.tatav.iwt.sound

import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Tells our ambient sound and walk music when a voice cue is being spoken, so they can duck to 25 %.
 * The cue speakers call [begin] when a cue starts and [end] when it is done.
 * [begin] also sets a safety timeout so the sound can never stay quiet if an "end" is missed.
 */
object CueDucker {
    private val main = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<(Boolean) -> Unit>()
    private val timeout = Runnable { set(false) }

    @Volatile var ducked: Boolean = false
        private set

    fun addListener(l: (Boolean) -> Unit) { listeners.addIfAbsent(l) }
    fun removeListener(l: (Boolean) -> Unit) { listeners.remove(l) }

    fun begin(maxMs: Long) {
        main.post {
            main.removeCallbacks(timeout)
            main.postDelayed(timeout, maxMs)
            set(true)
        }
    }

    fun end() {
        main.post {
            main.removeCallbacks(timeout)
            set(false)
        }
    }

    private fun set(v: Boolean) {
        if (ducked == v) return
        ducked = v
        listeners.forEach { it(v) }
    }
}
