package com.tatav.iwt.notification

import com.tatav.iwt.workout.Phase
import com.tatav.iwt.workout.PhaseKind

/**
 * Pure helpers for the walk notification text. No Android classes, so they are unit-tested on the JVM.
 * The notification detail line reads "Round 2 of 5 · 22:41 left · then slow". The "22:41 left" part is a
 * live chronometer drawn by the system, so the line is built as [before] + chronometer + [after].
 */
object WalkNotificationText {

    /** Text that sits around the live "time left" chronometer on the detail line. */
    data class DetailParts(val before: String, val after: String)

    const val SEPARATOR = " · "

    /** "2:06" style clock, rounded up so 0:00 shows only at the very end (same as the walk screen). */
    fun formatClock(ms: Long): String {
        val total = ((ms.coerceAtLeast(0) + 999) / 1000).toInt()
        return "%d:%02d".format(total / 60, total % 60)
    }

    /** The kind of the phase after [index], or null on the last one. */
    fun nextKind(phases: List<Phase>, index: Int): PhaseKind? = phases.getOrNull(index + 1)?.kind

    /** How far through the current phase we are, 0..1000 (for a ProgressBar with max 1000). */
    fun phaseProgress(phase: Phase?, elapsedMs: Long): Int {
        if (phase == null || phase.lengthSec <= 0) return 0
        val done = elapsedMs - phase.startSec * 1000L
        return (done * 1000L / (phase.lengthSec * 1000L)).toInt().coerceIn(0, 1000)
    }

    /**
     * @param round "Round 2 of 5" or null (warm up / cool down have no round)
     * @param then "then slow" / "last stretch" or null
     * @param paused "paused" while paused, otherwise null
     */
    fun detailParts(round: String?, paused: String?, then: String?): DetailParts {
        val head = listOfNotNull(round, paused)
        val before = if (head.isEmpty()) "" else head.joinToString(SEPARATOR) + SEPARATOR
        val after = if (then.isNullOrEmpty()) "" else SEPARATOR + then
        return DetailParts(before, after)
    }

    /** The whole line as one string, for when the chronometer is not used (paused, lock-screen text fallbacks). */
    fun detailLine(parts: DetailParts, leftText: String): String = parts.before + leftText + parts.after
}
