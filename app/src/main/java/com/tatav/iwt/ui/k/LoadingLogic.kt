package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.EngineStatus

/** Pure motion and loading rules for the K screens. No Android types, so they run in JVM unit tests. */

/** A loading placeholder only appears when loading takes longer than this, so quick loads never flicker. */
const val PLACEHOLDER_DELAY_MS = 150L

/** The placeholder pulse swings softly between these two alphas. */
const val PULSE_LOW = 0.4f
const val PULSE_HIGH = 0.8f

/** True once a load has run for [delayMs] or longer and is still running. */
fun placeholderVisible(isLoading: Boolean, loadingForMs: Long, delayMs: Long = PLACEHOLDER_DELAY_MS): Boolean =
    isLoading && loadingForMs >= delayMs

/** How long to wait before showing the placeholder, or null when nothing is loading. */
fun placeholderDelayLeftMs(isLoading: Boolean, loadingForMs: Long, delayMs: Long = PLACEHOLDER_DELAY_MS): Long? =
    if (!isLoading) null else (delayMs - loadingForMs).coerceAtLeast(0L)

/** Delay before item [index] of [count] starts its entrance: [stepMs] apart, but the last one never starts later than [capMs]. */
fun staggerDelayMs(index: Int, count: Int, stepMs: Int = 20, capMs: Int = 400): Int {
    if (count <= 1 || index <= 0) return 0
    val step = minOf(stepMs, capMs / (count - 1))
    return index * step
}

/** The screens that share the "home" route. The walk, finish and gate screens swap in and out by walk state. */
enum class HomeKind { HOME, WALK, FINISH, GATE }

data class HomeStage(val kind: HomeKind, val gate: Milestone? = null)

fun homeStageOf(status: EngineStatus, pendingGate: Milestone?): HomeStage = when (status) {
    EngineStatus.RUNNING, EngineStatus.PAUSED -> HomeStage(HomeKind.WALK)
    EngineStatus.FINISHED -> HomeStage(HomeKind.FINISH)
    EngineStatus.IDLE -> if (pendingGate != null) HomeStage(HomeKind.GATE, pendingGate) else HomeStage(HomeKind.HOME)
}

/** The shoji doors are kept for two big moments: a walk completing, and a torii gate being crossed. */
fun usesDoors(from: HomeStage, to: HomeStage): Boolean =
    (from.kind == HomeKind.WALK && to.kind == HomeKind.FINISH) ||
        (to.kind == HomeKind.GATE && from.kind != HomeKind.GATE)
