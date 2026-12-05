package com.tatav.iwt.plans

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The built-in walking programmes. Pure data: no server, no accounts. */
enum class PlanId(val key: String) {
    GENTLE("gentle"), CLASSIC("classic"), BUILD_UP("build_up");

    companion object {
        fun fromKey(key: String?): PlanId? = entries.firstOrNull { it.key == key }
    }
}

/** One week of a plan: how many walks, and how long each should be. */
data class PlanWeek(val walks: Int, val minutes: Int) {
    /** A walk counts for the week when it lasted at least this long (three quarters of the target, so an early stop still counts). */
    val minMinutesToCount: Int get() = (minutes * 3 + 3) / 4
}

data class WalkingPlan(val id: PlanId, val weeks: List<PlanWeek>) {
    val totalWeeks: Int get() = weeks.size
    val maxMinutes: Int get() = weeks.maxOf { it.minutes }
}

object WalkingPlans {
    /** 3 walks a week, 20 minutes, 4 weeks. */
    val GENTLE = WalkingPlan(PlanId.GENTLE, List(4) { PlanWeek(3, 20) })

    /** The Shinshu University protocol: at least 4 days a week, 3 min slow / 3 min fast, 30 minutes, for about 5 months (22 weeks). */
    val CLASSIC = WalkingPlan(PlanId.CLASSIC, List(22) { PlanWeek(4, 30) })

    /** 8 weeks that grow from 20 to 30 to 45 minutes. */
    val BUILD_UP = WalkingPlan(
        PlanId.BUILD_UP,
        listOf(
            PlanWeek(3, 20), PlanWeek(3, 20),
            PlanWeek(3, 30), PlanWeek(3, 30),
            PlanWeek(4, 30), PlanWeek(4, 30),
            PlanWeek(3, 45), PlanWeek(3, 45),
        ),
    )

    val all: List<WalkingPlan> = listOf(GENTLE, CLASSIC, BUILD_UP)

    fun of(id: PlanId): WalkingPlan = all.first { it.id == id }
}

/** The plan the user started and the day they started it. */
data class ActivePlan(val id: PlanId, val start: LocalDate)

/** A saved walk, reduced to what plans and reports need. */
data class WalkLite(val date: LocalDate, val minutes: Int, val fastSec: Int = 0)

enum class WeekState {
    /** Target reached. */
    DONE,
    /** The week we are in now, target not reached yet. */
    CURRENT,
    UPCOMING,
    /** A past week where the target was not reached. Shown as a quiet ring, never as a failure. */
    PASSED,
}

data class PlanProgress(
    val plan: WalkingPlan,
    val startDate: LocalDate,
    /** Walks counted in each week. */
    val walksDone: List<Int>,
    val states: List<WeekState>,
    /** 0-based week we are in; null once the plan's last week is over. */
    val currentWeek: Int?,
) {
    val finished: Boolean get() = currentWeek == null
    val weeksMet: Int get() = walksDone.indices.count { walksDone[it] >= plan.weeks[it].walks }
    val currentTarget: PlanWeek? get() = currentWeek?.let { plan.weeks[it] }
    val currentDone: Int get() = currentWeek?.let { walksDone[it] } ?: 0
    /** The current week's target is reached (celebrate calmly). */
    val currentWeekMet: Boolean get() = currentWeek?.let { walksDone[it] >= plan.weeks[it].walks } == true
    /** Length of the next walk. Null when the plan is over. */
    val nextMinutes: Int? get() = currentTarget?.minutes
    val allWeeksMet: Boolean get() = weeksMet == plan.totalWeeks
    /** Days left in the current week, counting today (1..7). */
    fun daysLeftInWeek(today: LocalDate): Int =
        currentWeek?.let { 7 - (ChronoUnit.DAYS.between(startDate, today).toInt() - it * 7).coerceIn(0, 6) } ?: 0
}

object PlanLogic {
    /** Plan weeks are 7-day blocks counted from the day the plan was started (week 1 = start day + 6 days). */
    fun weekIndexOf(start: LocalDate, date: LocalDate): Int =
        Math.floorDiv(ChronoUnit.DAYS.between(start, date).toInt(), 7)

    fun progress(plan: WalkingPlan, start: LocalDate, today: LocalDate, walks: List<WalkLite>): PlanProgress {
        val done = IntArray(plan.totalWeeks)
        for (w in walks) {
            val i = weekIndexOf(start, w.date)
            if (i in 0 until plan.totalWeeks && w.minutes >= plan.weeks[i].minMinutesToCount) done[i]++
        }
        val raw = weekIndexOf(start, today)
        val current = if (raw >= plan.totalWeeks) null else raw.coerceAtLeast(0)
        val states = List(plan.totalWeeks) { i ->
            val met = done[i] >= plan.weeks[i].walks
            when {
                met -> WeekState.DONE
                current == null || i < current -> WeekState.PASSED
                i == current -> WeekState.CURRENT
                else -> WeekState.UPCOMING
            }
        }
        return PlanProgress(plan, start, done.toList(), states, current)
    }
}
