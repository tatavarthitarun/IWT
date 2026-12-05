package com.tatav.iwt.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutEngineCuesTest {
    private var now = 1_000_000L
    private val engine = WorkoutEngine(clock = { now }, wallClock = { 42L })
    private val plan = WorkoutPlan.build(30, warmUp = false, coolDown = false)

    private fun drain(): List<Cue> = generateSequence { engine.cues.tryReceive().getOrNull() }.toList()

    /** Runs a whole 30 minute walk with 4 ticks a second and returns every cue in order with its walk second. */
    private fun runWalk(): List<Pair<Int, Cue>> {
        engine.start(plan, 1800)
        val out = mutableListOf<Pair<Int, Cue>>()
        drain().forEach { out += 0 to it }
        repeat(1800 * 4) { now += 250; engine.tick(); val sec = ((1800 * 4L).coerceAtMost(it + 1L) / 4).toInt(); drain().forEach { c -> out += sec to c } }
        return out
    }

    @Test
    fun fullWalkHasHalfwayCountdownAndEncouragementEachOnce() {
        val cues = runWalk().map { it.second }
        assertEquals(1, cues.count { it is Cue.Halfway })
        assertEquals(1, cues.count { it is Cue.TenSecondsLeft })
        assertEquals(listOf(3, 2, 1), cues.filterIsInstance<Cue.Countdown>().map { it.number })
        assertEquals(listOf(0, 1), cues.filterIsInstance<Cue.Encourage>().map { it.variant })
        assertEquals(9, cues.count { it is Cue.PhaseChanged })
        assertTrue(cues.last() is Cue.Finished)
    }

    @Test
    fun theTenSecondCallComesBeforeTheCountdownAndAllBeforeFinished() {
        val cues = runWalk().map { it.second }
        val ten = cues.indexOfFirst { it is Cue.TenSecondsLeft }
        val three = cues.indexOfFirst { it is Cue.Countdown }
        val fin = cues.indexOfFirst { it is Cue.Finished }
        assertTrue(ten < three && three < fin)
    }

    @Test
    fun switchedOffExtrasStaySilent() {
        engine.halfwayEnabled = false; engine.countdownEnabled = false; engine.encouragementEnabled = false
        val cues = runWalk().map { it.second }
        assertTrue(cues.none { it is Cue.Halfway || it is Cue.TenSecondsLeft || it is Cue.Countdown || it is Cue.Encourage })
        assertEquals(9, cues.count { it is Cue.PhaseChanged })
    }

    @Test
    fun aLateTickThatCrossesAPhaseChangeSaysOnlyThePhase() {
        engine.start(plan, 1800)
        drain()
        now += 899_000L; engine.tick(); drain()
        now += 3_500L; engine.tick() // jumps over 900 s (phase change AND halfway at 903 s)
        val cues = drain()
        assertEquals(1, cues.size)
        assertTrue(cues.single() is Cue.PhaseChanged)
    }

    @Test
    fun halfwayIsSpokenJustAfterThePhaseCueNotOnTopOfIt() {
        engine.start(plan, 1800)
        drain()
        now += 900_000L + 5; engine.tick()
        assertTrue(drain().single() is Cue.PhaseChanged)
        now += 3_000L; engine.tick()
        assertTrue(drain().single() is Cue.Halfway)
    }

    @Test
    fun pausingDoesNotRepeatOrSkipExtras() {
        engine.start(plan, 1800)
        drain()
        now += 1_795_000L; engine.tick(); drain()   // at 1795 s: only 3 s of countdown left, ten-second call already passed
        engine.pause(); drain()
        now += 600_000L; engine.tick()
        assertTrue(drain().isEmpty())
        engine.resume(); drain()
        now += 2_100L; engine.tick() // 1797 s -> "3"
        val cues = drain()
        assertEquals(listOf(3), cues.filterIsInstance<Cue.Countdown>().map { it.number })
    }
}
