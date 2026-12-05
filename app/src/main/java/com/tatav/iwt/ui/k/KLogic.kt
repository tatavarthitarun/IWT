package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.IntervalPreset
import com.tatav.iwt.workout.WalkSetup
import com.tatav.iwt.workout.WorkoutPlan
import java.time.LocalDate

/** Pure helpers for the K screens. Kept free of Android types so they run in JVM unit tests. */

enum class DayPeriod { MORNING, AFTERNOON, EVENING }

/** Good morning before 12:00, afternoon before 17:00, evening after. */
fun dayPeriodForHour(hour: Int): DayPeriod = when {
    hour < 12 -> DayPeriod.MORNING
    hour < 17 -> DayPeriod.AFTERNOON
    else -> DayPeriod.EVENING
}

/** Seven flags Monday..Sunday for the week containing [today]: true if a walk happened that day. */
fun weekDotsFor(walkDates: Collection<LocalDate>, today: LocalDate): List<Boolean> {
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val set = walkDates.toHashSet()
    return List(7) { set.contains(monday.plusDays(it.toLong())) }
}

/** Longest run of consecutive calendar days that contain a walk. */
fun bestStreakOf(walkDates: Collection<LocalDate>): Int {
    val days = walkDates.distinct().sorted()
    if (days.isEmpty()) return 0
    var best = 1
    var run = 1
    for (i in 1 until days.size) {
        run = if (days[i - 1].plusDays(1) == days[i]) run + 1 else 1
        if (run > best) best = run
    }
    return best
}

/** Number of "Slow + Fast" rounds the walk will have for these settings. */
fun roundsFor(
    durationMin: Int, warmUp: Boolean, coolDown: Boolean,
    slowMin: Int = WorkoutPlan.DEFAULT_INTERVAL_MIN, fastMin: Int = WorkoutPlan.DEFAULT_INTERVAL_MIN,
): Int = WorkoutPlan.totalRounds(WorkoutPlan.build(durationMin, warmUp, coolDown, slowMin, fastMin))

/** What tapping the 4th segment ("Own") of the minutes control does. */
enum class OwnSegmentAction { OPEN_PAYWALL, OPEN_PICKER, OPEN_EDITOR }

/** Free: paywall. Pro with saved presets: a small picker. Pro with none yet: straight to the presets editor. */
fun ownSegmentAction(isPro: Boolean, hasPresets: Boolean): OwnSegmentAction = when {
    !isPro -> OwnSegmentAction.OPEN_PAYWALL
    hasPresets -> OwnSegmentAction.OPEN_PICKER
    else -> OwnSegmentAction.OPEN_EDITOR
}

/** The saved preset the walk setup equals, or null. */
fun matchedPreset(setup: WalkSetup, presets: List<IntervalPreset>): IntervalPreset? = presets.firstOrNull { setup.matches(it) }

/** The 4th segment is highlighted for Pro users on any non-classic walk, or one that matches a saved preset. */
fun ownSegmentSelected(isPro: Boolean, setup: WalkSetup, presets: List<IntervalPreset>): Boolean =
    isPro && (!setup.isClassic || matchedPreset(setup, presets) != null)
