package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.PhaseKind

/** Things on a screen the tour can circle. Each screen tags its views with these (see TourK.kt). */
enum class TourTarget { RING, PLAN_LINE, MINUTES, START, HEADER_HISTORY, HEADER_MENU, HISTORY_PATH, SOUND_SEALS }

/** One tour step: which spoken line (tour_line_N, 1..8) and which targets the brush circle goes around (all together). */
data class TourStep(val line: Int, val targets: List<TourTarget>)

/** Every tour piece shows once. */
enum class TourTip { HOME, WALK_START, PHASE_CHANGE, HISTORY, SOUNDS }

/** Which tour pieces the user has already seen. Stored in DataStore (see TourStore.kt). */
data class TourFlags(
    val homeDone: Boolean = false,
    val walkStartDone: Boolean = false,
    val phaseChangeDone: Boolean = false,
    val historyDone: Boolean = false,
    val soundsDone: Boolean = false,
)

/** Pure rules of the app tour (JVM-tested): what shows when, which step is next, what "show the tour again" resets. */
object TourLogic {
    const val LINE_COUNT = 8

    val HOME_STEPS = listOf(
        TourStep(1, listOf(TourTarget.RING, TourTarget.PLAN_LINE)),
        TourStep(2, listOf(TourTarget.MINUTES)),
        TourStep(3, listOf(TourTarget.START)),
        TourStep(4, listOf(TourTarget.HEADER_HISTORY, TourTarget.HEADER_MENU)),
    )
    val HISTORY_STEP = TourStep(7, listOf(TourTarget.HISTORY_PATH))
    val SOUNDS_STEP = TourStep(8, listOf(TourTarget.SOUND_SEALS))
    /** Walk tips have no brush circle. */
    const val WALK_START_LINE = 5
    const val PHASE_CHANGE_LINE = 6

    /** A walk tip hides this long after its line has been spoken. */
    const val WALK_TIP_LINGER_MS = 3_000L
    /** Used when the length of the spoken line is unknown (voice off, phone voice). */
    const val WALK_TIP_SILENT_MS = 7_000L

    /** Asset / clip key of a tour line, e.g. "tour_3". */
    fun clipKey(line: Int) = "tour_$line"

    fun isDone(flags: TourFlags, tip: TourTip): Boolean = when (tip) {
        TourTip.HOME -> flags.homeDone
        TourTip.WALK_START -> flags.walkStartDone
        TourTip.PHASE_CHANGE -> flags.phaseChangeDone
        TourTip.HISTORY -> flags.historyDone
        TourTip.SOUNDS -> flags.soundsDone
    }

    fun markDone(flags: TourFlags, tip: TourTip): TourFlags = when (tip) {
        TourTip.HOME -> flags.copy(homeDone = true)
        TourTip.WALK_START -> flags.copy(walkStartDone = true)
        TourTip.PHASE_CHANGE -> flags.copy(phaseChangeDone = true)
        TourTip.HISTORY -> flags.copy(historyDone = true)
        TourTip.SOUNDS -> flags.copy(soundsDone = true)
    }

    /** "Show the tour again": everything unseen. */
    fun reset(): TourFlags = TourFlags()

    /**
     * The Home tour starts only when it was never seen, Home is idle (no walk, finish or gate) and loaded,
     * and the circled things have a known position. Same rule for the first run and for people who updated the app.
     */
    fun shouldShowHome(flags: TourFlags, homeIdle: Boolean, loaded: Boolean, positionsKnown: Boolean): Boolean =
        !flags.homeDone && homeIdle && loaded && positionsKnown

    /** A one-step tip on History or Sounds: once, and only when the circled thing has a position. */
    fun shouldShowTip(flags: TourFlags, tip: TourTip, positionsKnown: Boolean): Boolean =
        !isDone(flags, tip) && positionsKnown

    /** Index of the step after [index], or null when [index] was the last one (the tour is over). */
    fun nextIndex(index: Int, stepCount: Int): Int? = if (index + 1 < stepCount) index + 1 else null

    fun isLast(index: Int, stepCount: Int): Boolean = index >= stepCount - 1

    /** The first phase change that is "slow to fast" (the first FAST phase) gets the tip, once. */
    fun phaseTipDue(flags: TourFlags, kind: PhaseKind): Boolean = !flags.phaseChangeDone && kind == PhaseKind.FAST

    /** The first walk ever gets the start tip, once. */
    fun walkStartTipDue(flags: TourFlags): Boolean = !flags.walkStartDone

    /** How long a walk tip stays: the spoken line plus a short linger, or a fixed time when nothing is spoken. */
    fun walkTipHideAfterMs(spokenMs: Long?): Long = if (spokenMs == null) WALK_TIP_SILENT_MS else spokenMs + WALK_TIP_LINGER_MS

    /** "HARU · GUIDE" label; no name (just "GUIDE") for the phone voice. */
    fun guideLabel(voiceName: String?, guide: String): String =
        (if (voiceName.isNullOrBlank()) guide else "$voiceName · $guide").uppercase()

    const val ENSO_POINTS = 144

    /**
     * Points of the hand-drawn brush circle (an open loop of about 335 degrees) around an ellipse.
     * Starts near the top-left, wobbles a little and drifts outward so the end overshoots the start.
     * The wobble is a fixed formula of [seed], never random, so the circle looks the same on every frame and every run.
     */
    fun ensoPoints(cx: Float, cy: Float, rx: Float, ry: Float, seed: Float): List<Pair<Float, Float>> {
        val a0 = -1.9 + seed * 0.1
        val a1 = a0 + Math.PI * 2 * 0.93
        return (0..ENSO_POINTS).map { i ->
            val t = i.toDouble() / ENSO_POINTS
            val a = a0 + (a1 - a0) * t
            val wobble = 1 + 0.03 * Math.sin(i * 0.22 + seed) + t * 0.045 +
                0.007 * Math.sin(i * 1.1 + seed * 1.7) + 0.004 * Math.sin(i * 2.5 + seed)
            Pair((cx + Math.cos(a) * rx * wobble).toFloat(), (cy + Math.sin(a) * ry * wobble * 1.02).toFloat())
        }
    }
}
