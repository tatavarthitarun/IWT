package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.IwtThemeName
import java.time.LocalDate
import java.time.YearMonth

/** Pure helpers for the History and Settings screens (no Android types, so JVM tests can run them). */

/** Days in a row ending today (or yesterday, so a streak is not lost before today's walk). 0 if none. */
fun currentStreakOf(walkDates: Collection<LocalDate>, today: LocalDate): Int {
    val set = walkDates.toHashSet()
    var day = when {
        set.contains(today) -> today
        set.contains(today.minusDays(1)) -> today.minusDays(1)
        else -> return 0
    }
    var run = 0
    while (set.contains(day)) {
        run++
        day = day.minusDays(1)
    }
    return run
}

/** The next gate that is not earned yet and how far away it is. [next] is null when every gate is earned. */
data class GateProgress(val next: Milestone?, val remaining: Int)

fun gateProgress(walkCount: Int, currentStreak: Int, earned: Set<Milestone>): GateProgress {
    val next = Milestone.entries.firstOrNull { it !in earned } ?: return GateProgress(null, 0)
    val have = if (next.kind == GateKind.DAYS_IN_A_ROW) currentStreak else walkCount
    return GateProgress(next, (next.threshold - have).coerceAtLeast(1))
}

enum class GateState { EARNED, NEXT, LOCKED }

fun gateStateOf(m: Milestone, earned: Set<Milestone>, next: Milestone?): GateState = when {
    m in earned -> GateState.EARNED
    m == next -> GateState.NEXT
    else -> GateState.LOCKED
}

/** Groups items (already newest first) by calendar month, keeping the order. */
fun <T> groupByMonth(items: List<T>, dateOf: (T) -> LocalDate): List<Pair<YearMonth, List<T>>> {
    val out = ArrayList<Pair<YearMonth, MutableList<T>>>()
    for (item in items) {
        val month = YearMonth.from(dateOf(item))
        val last = out.lastOrNull()
        if (last != null && last.first == month) last.second.add(item) else out.add(month to mutableListOf(item))
    }
    return out
}

/** Calendar cells for a month, Monday first: leading nulls, then day numbers 1..length, padded to full weeks. */
fun monthCells(month: YearMonth): List<Int?> {
    val lead = month.atDay(1).dayOfWeek.value - 1
    val cells = ArrayList<Int?>()
    repeat(lead) { cells.add(null) }
    for (d in 1..month.lengthOfMonth()) cells.add(d)
    while (cells.size % 7 != 0) cells.add(null)
    return cells
}

/** Number of fast phases in a saved walk = rounds. */
fun roundsOfIntervalTypes(types: List<String>): Int = types.count { it.equals("Fast", ignoreCase = true) }

/** A walk saved by the full-walk path carries this note; shorter ones are "stopped early". */
fun isCompletedNote(notes: String?): Boolean = notes?.contains("Workout completed") == true

/** Whole hours and minutes for the stats row: 45 -> (0, 45), 360 -> (6, 0), 375 -> (6, 15). */
fun hoursAndMinutes(totalMinutes: Int): Pair<Int, Int> = totalMinutes.coerceAtLeast(0).let { it / 60 to it % 60 }

/** What happens when someone taps a theme tile. */
enum class ThemeTapResult { APPLY, OPEN_PAYWALL }

/** Washi is always selectable. Urushi and Sakura need Pro; without it the tap opens the paywall. */
fun themeTapResult(theme: IwtThemeName, isPro: Boolean): ThemeTapResult =
    if (!theme.isPro || isPro) ThemeTapResult.APPLY else ThemeTapResult.OPEN_PAYWALL

/**
 * The day a gate was first reached, from the dates of all saved walks (one entry per walk, any order).
 * First walk: date of the earliest walk. Count gates: date of the Nth walk. Streak gates: the first day
 * on which the run of consecutive walking days hit the threshold. Null if not reached.
 */
fun gateReachedDate(m: Milestone, walkDates: Collection<LocalDate>): LocalDate? {
    val sorted = walkDates.sorted()
    return when (m.kind) {
        GateKind.FIRST_WALK -> sorted.firstOrNull()
        GateKind.TOTAL_WALKS -> sorted.getOrNull(m.threshold - 1)
        GateKind.DAYS_IN_A_ROW -> {
            var run = 0
            var prev: LocalDate? = null
            var found: LocalDate? = null
            for (d in sorted.distinct()) {
                run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
                prev = d
                if (run >= m.threshold) { found = d; break }
            }
            found
        }
    }
}

/** Days in a row as it stood on [date]: only walks up to and including that day count. */
fun streakAsOf(walkDates: Collection<LocalDate>, date: LocalDate): Int =
    currentStreakOf(walkDates.filter { !it.isAfter(date) }, date)

/** "have of need" for a locked gate. [isStreak] picks the wording (days in a row or walks). */
data class GateUnlock(val have: Int, val need: Int, val isStreak: Boolean) {
    /** Share of the way there, 0..1. */
    val fraction: Float get() = if (need <= 0) 1f else (have.toFloat() / need).coerceIn(0f, 1f)
}

fun gateUnlockOf(m: Milestone, walkCount: Int, currentStreak: Int): GateUnlock {
    val streak = m.kind == GateKind.DAYS_IN_A_ROW
    val have = if (streak) currentStreak else walkCount
    return GateUnlock(have.coerceIn(0, m.threshold), m.threshold, streak)
}

/** One seal in the History seals row: earned (with the day it was reached) or locked. */
data class SealItem(val milestone: Milestone, val reached: LocalDate?) {
    val earned: Boolean get() = reached != null
}

/** All five seals in gate order. [reached] is the day each gate was first reached, null while locked. */
fun sealItems(walkDates: Collection<LocalDate>): List<SealItem> =
    Milestone.entries.map { SealItem(it, gateReachedDate(it, walkDates)) }
