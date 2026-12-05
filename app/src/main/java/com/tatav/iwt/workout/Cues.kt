package com.tatav.iwt.workout

/**
 * Every sentence the walk can speak, as a fixed set of ids.
 * A later release can swap text-to-speech for pre-recorded clips: a clip is found by [SpokenCue.clipKey]
 * (the id, plus the number when there is one, e.g. "countdown_3"), so nothing else has to change.
 */
enum class CueId {
    STARTED_WARM_UP, STARTED_SLOW,
    PHASE_WARM_UP, PHASE_SLOW, PHASE_FAST, PHASE_COOL_DOWN,
    PAUSED, RESUMED, FINISHED, STOPPED,
    HALFWAY, TEN_SECONDS_LEFT,
    /** Carries the number 3, 2 or 1. */
    COUNTDOWN,
    ENCOURAGE_1, ENCOURAGE_2, ENCOURAGE_3, ENCOURAGE_4, ENCOURAGE_5;

    val key: String get() = name.lowercase()

    companion object {
        val ENCOURAGEMENTS = listOf(ENCOURAGE_1, ENCOURAGE_2, ENCOURAGE_3, ENCOURAGE_4, ENCOURAGE_5)
    }
}

/** HIGH cues (phase changes, start, stop...) cut off whatever is being said. LOW cues wait their turn or are dropped. */
enum class CuePriority { HIGH, LOW }

data class SpokenCue(val id: CueId, val number: Int? = null, val priority: CuePriority = CuePriority.HIGH) {
    val clipKey: String get() = if (number != null) "${id.key}_$number" else id.key
}

/** The one door all spoken cues go through. Today: text-to-speech. Later: recorded clips. */
interface CueSpeaker {
    /** True while a cue is still being said (the service waits for it before it shuts down). */
    val isSpeaking: Boolean get() = false
    fun speak(cue: SpokenCue)
    fun stop()
    fun shutdown()
}

/** Which of the optional voice extras the user wants. */
data class CueFlags(val halfway: Boolean = true, val countdown: Boolean = true, val encouragement: Boolean = true)

/**
 * Plans the optional voice extras of one walk: "Halfway there", the final countdown and now-and-then encouragement.
 * Pure Kotlin (JVM-tested). The plan is a list of (second, cue) pairs measured on the walk clock, so pausing
 * simply stops time and nothing needs rescheduling.
 */
object CueScheduler {
    /** Encouragement is spoken this long after a fast phase starts, so it never lands on top of "Start fast walk". */
    const val ENCOURAGE_OFFSET_SEC = 30
    /** No extras this soon after a phase change: the phase cue is still being spoken. */
    const val PHASE_QUIET_SEC = 3
    /** Final countdown: say "Ten seconds left", then 3, 2, 1 (not every second: less chatter). */
    const val FINAL_CALL_SEC = 10
    val COUNTDOWN_NUMBERS = listOf(3, 2, 1)
    /** Walks shorter than this get no halfway call or countdown. */
    const val MIN_WALK_SEC = 60

    enum class Kind { HALFWAY, FINAL, COUNT, ENCOURAGE }

    data class Extra(val atSec: Int, val kind: Kind, val number: Int? = null, val variant: Int? = null)

    fun extras(phases: List<Phase>, totalSec: Int): List<Extra> {
        if (totalSec < MIN_WALK_SEC || phases.isEmpty()) return emptyList()
        val out = ArrayList<Extra>()
        // 1. Final countdown, fixed to the end of the walk.
        out += Extra(totalSec - FINAL_CALL_SEC, Kind.FINAL)
        COUNTDOWN_NUMBERS.forEach { n -> out += Extra(totalSec - n, Kind.COUNT, number = n) }
        // 2. Halfway. If it falls on a phase change, say it just after the phase cue.
        val half = shiftAfterPhaseCue(totalSec / 2, phases)
        if (half < totalSec - FINAL_CALL_SEC - 5) out += Extra(half, Kind.HALFWAY)
        // 3. Encouragement: 30 s into every 2nd fast phase, rotating the lines.
        phases.filter { it.kind == PhaseKind.FAST }.forEachIndexed { i, p ->
            if (i % 2 == 1) {
                val at = p.startSec + ENCOURAGE_OFFSET_SEC
                val clearOfOthers = at < p.endSec &&
                    totalSec - at >= FINAL_CALL_SEC + 5 &&
                    out.none { it.kind == Kind.HALFWAY && kotlin.math.abs(it.atSec - at) < 6 }
                if (clearOfOthers) out += Extra(at, Kind.ENCOURAGE, variant = (i / 2) % CueId.ENCOURAGEMENTS.size)
            }
        }
        return out
            .filter { e -> phases.none { e.atSec >= it.startSec && e.atSec < it.startSec + PHASE_QUIET_SEC && it.startSec > 0 } }
            .sortedBy { it.atSec }
    }

    private fun shiftAfterPhaseCue(sec: Int, phases: List<Phase>): Int {
        val p = phases.firstOrNull { it.startSec > 0 && sec >= it.startSec && sec < it.startSec + PHASE_QUIET_SEC }
        return if (p != null) p.startSec + PHASE_QUIET_SEC else sec
    }

    /** Extras whose second is after [fromSec] and up to [toSec] (both measured on the walk clock), kept to those the user wants. */
    fun due(extras: List<Extra>, fromSec: Int, toSec: Int, flags: CueFlags): List<Extra> =
        extras.filter { it.atSec > fromSec && it.atSec <= toSec && enabled(it, flags) }

    private fun enabled(e: Extra, f: CueFlags) = when (e.kind) {
        Kind.HALFWAY -> f.halfway
        Kind.FINAL, Kind.COUNT -> f.countdown
        Kind.ENCOURAGE -> f.encouragement
    }
}

/** What to say for a cue. */
fun Cue.toSpoken(): SpokenCue = when (this) {
    is Cue.Started -> SpokenCue(
        if (phase?.kind == PhaseKind.WARM_UP) CueId.STARTED_WARM_UP else CueId.STARTED_SLOW,
    )
    is Cue.PhaseChanged -> SpokenCue(
        when (phase.kind) {
            PhaseKind.WARM_UP -> CueId.PHASE_WARM_UP
            PhaseKind.SLOW -> CueId.PHASE_SLOW
            PhaseKind.FAST -> CueId.PHASE_FAST
            PhaseKind.COOL_DOWN -> CueId.PHASE_COOL_DOWN
        },
    )
    is Cue.Paused -> SpokenCue(CueId.PAUSED)
    is Cue.Resumed -> SpokenCue(CueId.RESUMED)
    is Cue.Finished -> SpokenCue(CueId.FINISHED)
    is Cue.Stopped -> SpokenCue(CueId.STOPPED)
    is Cue.Halfway -> SpokenCue(CueId.HALFWAY, priority = CuePriority.LOW)
    is Cue.TenSecondsLeft -> SpokenCue(CueId.TEN_SECONDS_LEFT, priority = CuePriority.LOW)
    is Cue.Countdown -> SpokenCue(CueId.COUNTDOWN, number = number, priority = CuePriority.LOW)
    is Cue.Encourage -> SpokenCue(CueId.ENCOURAGEMENTS[variant % CueId.ENCOURAGEMENTS.size], priority = CuePriority.LOW)
}
