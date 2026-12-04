package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.EngineState
import com.tatav.iwt.workout.EngineStatus
import com.tatav.iwt.workout.PhaseKind

/** Pure helpers for the walk, finish and gate screens (no Android types, so JVM tests can run them). */

/** "m:ss" for a time left. Rounds up to the next whole second so 0:00 shows only at the very end. */
fun clockText(ms: Long): String = clockTextFromSeconds(((ms.coerceAtLeast(0) + 999) / 1000).toInt())

fun clockTextFromSeconds(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** Everything the walk screen draws, taken from the engine. */
data class WalkKState(
    val kind: PhaseKind,
    val round: Int?,
    val totalRounds: Int,
    val phaseRemainingMs: Long,
    val phaseLengthMs: Long,
    val totalRemainingSec: Int,
    val nextKind: PhaseKind?,
    val paused: Boolean,
    val voiceOn: Boolean = true,
    val buzzOn: Boolean = true,
) {
    val isFast: Boolean get() = kind == PhaseKind.FAST

    /** Share of this phase already walked, 0..1 (the ring). */
    val progress: Float
        get() = if (phaseLengthMs <= 0) 0f else (1f - phaseRemainingMs.toFloat() / phaseLengthMs).coerceIn(0f, 1f)
}

/** Null when no walk phase is active (idle or finished). */
fun walkStateOf(es: EngineState, voiceOn: Boolean, buzzOn: Boolean): WalkKState? {
    if (es.status != EngineStatus.RUNNING && es.status != EngineStatus.PAUSED) return null
    val phase = es.phase ?: return null
    return WalkKState(
        kind = phase.kind,
        round = es.round,
        totalRounds = es.totalRounds,
        phaseRemainingMs = es.phaseRemainingMs,
        phaseLengthMs = phase.lengthSec * 1000L,
        totalRemainingSec = es.remainingSec,
        nextKind = es.phases.getOrNull(es.phaseIndex + 1)?.kind,
        paused = es.status == EngineStatus.PAUSED,
        voiceOn = voiceOn,
        buzzOn = buzzOn,
    )
}

/** What a torii gate counts. */
enum class GateKind { FIRST_WALK, DAYS_IN_A_ROW, TOTAL_WALKS }

/**
 * Torii gates (design-system-k.md section 7): first walk, 7 days in a row, 30 days in a row,
 * 50 walks, 100 walks. A walk counts when it was saved to history.
 */
enum class Milestone(val gate: Int, val threshold: Int, val seal: String, val kind: GateKind) {
    HATSU(1, 1, "初", GateKind.FIRST_WALK),
    NANA(2, 7, "七", GateKind.DAYS_IN_A_ROW),
    TSUKI(3, 30, "月", GateKind.DAYS_IN_A_ROW),
    GOJU(4, 50, "五十", GateKind.TOTAL_WALKS),
    HYAKU(5, 100, "百", GateKind.TOTAL_WALKS);

    val next: Milestone? get() = entries.getOrNull(ordinal + 1)
}

/** Every gate the saved walks have earned so far (decided from the data, after the save). */
fun gatesEarned(walkCount: Int, walkDates: Collection<java.time.LocalDate>): Set<Milestone> {
    val best = bestStreakOf(walkDates)
    return Milestone.entries.filter {
        when (it.kind) {
            GateKind.FIRST_WALK -> walkCount >= 1
            GateKind.DAYS_IN_A_ROW -> best >= it.threshold
            GateKind.TOTAL_WALKS -> walkCount >= it.threshold
        }
    }.toSet()
}

/** Earned gates that were never queued before, in gate order. Each gate is shown once ever. */
fun newGates(earned: Set<Milestone>, alreadyQueued: Set<Int>): List<Milestone> =
    Milestone.entries.filter { it in earned && it.gate !in alreadyQueued }

/** "1,3" <-> {1,3}: how the queued/pending gate numbers are stored in DataStore. */
fun parseGateIds(raw: String?): List<Int> =
    raw.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }

fun gateIdsToString(ids: Collection<Int>): String = ids.joinToString(",")

/** What to do when the gate system looks at the saved walks. */
data class GatePlan(
    /** Gates to show (queue), in order. */
    val toQueue: List<Milestone>,
    /** Every earned gate not yet recorded: stored as "queued/shown" so it never comes back. */
    val toRecord: List<Milestone>,
)

/**
 * First evaluation on a device that already has history ([initialized] false): record every earned gate
 * but queue only the highest one (rank order 初 < 七 < 月 < 五十 < 百). After that, every newly crossed gate
 * is queued in order. A brand-new user's first walk earns only 初, so it is still shown.
 */
fun planGates(earned: Set<Milestone>, alreadyQueued: Set<Int>, initialized: Boolean): GatePlan {
    val fresh = newGates(earned, alreadyQueued)
    if (initialized) return GatePlan(toQueue = fresh, toRecord = fresh)
    val highest = earned.maxByOrNull { it.gate }
    return GatePlan(toQueue = listOfNotNull(highest).filter { it in fresh }, toRecord = fresh)
}

/** Text printed on the gate share card. English only, no personal data. */
fun gateShareMeaning(m: Milestone): String = when (m) {
    Milestone.HATSU -> "hatsu · first walk"
    Milestone.NANA -> "nana · 7 days in a row"
    Milestone.TSUKI -> "tsuki · 30 days in a row"
    Milestone.GOJU -> "goj\u016b · 50 walks"
    Milestone.HYAKU -> "hyaku · 100 walks"
}

fun gateShareLine(m: Milestone): String {
    val ordinal = when (m) {
        Milestone.HATSU -> "first"
        Milestone.NANA -> "second"
        Milestone.TSUKI -> "third"
        Milestone.GOJU -> "fourth"
        Milestone.HYAKU -> "fifth"
    }
    return "I walked through my $ordinal gate"
}
