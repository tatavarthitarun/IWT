package com.tatav.iwt.workout

/** Kinds of walk phase. [label] is the stored/legacy name used in history and the old UI. */
enum class PhaseKind(val label: String) {
    WARM_UP("Warm Up"),
    SLOW("Slow"),
    FAST("Fast"),
    COOL_DOWN("Cool Down"),
}

/** One phase of a walk, in seconds from the start: [startSec] inclusive, [endSec] exclusive. */
data class Phase(val startSec: Int, val endSec: Int, val kind: PhaseKind) {
    val lengthSec: Int get() = endSec - startSec
}

/** Builds the phase list for a walk. Pure Kotlin so it is unit-tested on the JVM. */
object WorkoutPlan {
    const val DEFAULT_INTERVAL_MIN = 3
    const val MIN_INTERVAL_MIN = 1
    const val MAX_INTERVAL_MIN = 5
    const val INTERVAL_SEC = DEFAULT_INTERVAL_MIN * 60
    const val WARM_COOL_SEC = 3 * 60

    /**
     * Optional warm-up, then alternating slow/fast intervals (3 minutes each by default), then optional cool-down.
     * If the duration is not a whole number of intervals, the last phase is stretched to the end
     * so the phases always cover the full walk (no gap with an unknown phase).
     * [slowMin] and [fastMin] are the Pro "own intervals" (1-5 minutes each); the defaults are the classic 3/3.
     */
    fun build(
        durationMin: Int,
        warmUp: Boolean,
        coolDown: Boolean,
        slowMin: Int = DEFAULT_INTERVAL_MIN,
        fastMin: Int = DEFAULT_INTERVAL_MIN,
    ): List<Phase> {
        val total = durationMin * 60
        if (total <= 0) return emptyList()
        val slowSec = slowMin.coerceIn(MIN_INTERVAL_MIN, MAX_INTERVAL_MIN) * 60
        val fastSec = fastMin.coerceIn(MIN_INTERVAL_MIN, MAX_INTERVAL_MIN) * 60
        val phases = mutableListOf<Phase>()
        var t = 0
        if (warmUp && total > WARM_COOL_SEC) {
            phases += Phase(t, t + WARM_COOL_SEC, PhaseKind.WARM_UP); t += WARM_COOL_SEC
        }
        val reservedForCool = if (coolDown && total - t > WARM_COOL_SEC) WARM_COOL_SEC else 0
        val intervalsEnd = total - reservedForCool
        var slowNext = true
        while (true) {
            val len = if (slowNext) slowSec else fastSec
            if (t + len > intervalsEnd) break
            phases += Phase(t, t + len, if (slowNext) PhaseKind.SLOW else PhaseKind.FAST)
            t += len
            slowNext = !slowNext
        }
        if (reservedForCool > 0) {
            phases += Phase(t, t + WARM_COOL_SEC, PhaseKind.COOL_DOWN); t += WARM_COOL_SEC
        }
        if (phases.isEmpty()) {
            phases += Phase(0, total, PhaseKind.SLOW)
        } else if (t < total) {
            val last = phases.removeAt(phases.lastIndex)
            phases += last.copy(endSec = total)
        }
        return phases
    }

    /** Index of the phase that contains [elapsedSec]; the last phase if past the end; -1 if empty. */
    fun indexAt(phases: List<Phase>, elapsedSec: Int): Int {
        if (phases.isEmpty()) return -1
        val i = phases.indexOfFirst { elapsedSec >= it.startSec && elapsedSec < it.endSec }
        return if (i >= 0) i else if (elapsedSec < 0) 0 else phases.lastIndex
    }

    /** Round number (1-based) for slow/fast phases: one round = one slow + one fast. Null for warm-up/cool-down. */
    fun roundOf(phases: List<Phase>, index: Int): Int? {
        val p = phases.getOrNull(index) ?: return null
        if (p.kind != PhaseKind.SLOW && p.kind != PhaseKind.FAST) return null
        val intervalNumber = phases.take(index + 1).count { it.kind == PhaseKind.SLOW || it.kind == PhaseKind.FAST }
        return (intervalNumber + 1) / 2
    }

    fun totalRounds(phases: List<Phase>): Int =
        (phases.count { it.kind == PhaseKind.SLOW || it.kind == PhaseKind.FAST } + 1) / 2
}
