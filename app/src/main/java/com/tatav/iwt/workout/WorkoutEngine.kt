package com.tatav.iwt.workout

import android.os.SystemClock
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class EngineStatus { IDLE, RUNNING, PAUSED, FINISHED }

/** A walk that ended (finished or stopped early) and still has to be written to history. */
data class WorkoutResult(
    val completed: Boolean,
    val elapsedSec: Int,
    val totalSec: Int,
    val endedAtWallMs: Long,
    val phases: List<Phase>,
)

data class EngineState(
    val status: EngineStatus = EngineStatus.IDLE,
    val phases: List<Phase> = emptyList(),
    val totalSec: Int = 0,
    val elapsedMs: Long = 0,
    val phaseIndex: Int = -1,
    val unsavedResult: WorkoutResult? = null,
) {
    val phase: Phase? get() = phases.getOrNull(phaseIndex)
    val remainingMs: Long get() = (totalSec * 1000L - elapsedMs).coerceAtLeast(0)
    /** Whole seconds left, rounded up, so the display shows 0:00 only at the very end. */
    val remainingSec: Int get() = ((remainingMs + 999) / 1000).toInt()
    val phaseRemainingMs: Long get() = phase?.let { (it.endSec * 1000L - elapsedMs).coerceAtLeast(0) } ?: 0
    val round: Int? get() = WorkoutPlan.roundOf(phases, phaseIndex)
    val totalRounds: Int get() = WorkoutPlan.totalRounds(phases)
}

/** Things the user should hear/feel. Consumed by the foreground service. */
sealed interface Cue {
    val atMs: Long
    data class Started(val phase: Phase?, override val atMs: Long) : Cue
    data class PhaseChanged(val phase: Phase, override val atMs: Long) : Cue
    data class Paused(override val atMs: Long) : Cue
    data class Resumed(override val atMs: Long) : Cue
    data class Finished(override val atMs: Long) : Cue
    data class Stopped(override val atMs: Long) : Cue
    /** Optional voice extras (spoken only, never a beep). They give way to every cue above. */
    data class Halfway(override val atMs: Long) : Cue
    data class TenSecondsLeft(override val atMs: Long) : Cue
    data class Countdown(val number: Int, override val atMs: Long) : Cue
    data class Encourage(val variant: Int, override val atMs: Long) : Cue
}

/**
 * The single source of truth for walk time (3.1 fix for "timer is off").
 *
 * Time is never counted by adding 1 s per tick. It is read from a monotonic clock
 * (elapsedRealtime, which keeps counting in deep sleep), so a late or skipped tick
 * cannot make the timer drift; the next tick simply catches up.
 * [tick] is safe to call any number of times.
 */
class WorkoutEngine(
    private val clock: () -> Long,
    private val wallClock: () -> Long,
) {
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    private val _cues = Channel<Cue>(capacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val cues: ReceiveChannel<Cue> get() = _cues

    /** Feedback switches from Settings; read by the service when it plays a cue. */
    @Volatile var voiceEnabled: Boolean = true
    @Volatile var hapticEnabled: Boolean = true
    @Volatile var halfwayEnabled: Boolean = true
    @Volatile var countdownEnabled: Boolean = true
    @Volatile var encouragementEnabled: Boolean = true

    private var segmentStartedAt = 0L   // clock() when the current running segment began
    private var elapsedBeforeSegment = 0L
    private var extras: List<CueScheduler.Extra> = emptyList()
    private var extrasDoneSec = 0       // extras up to this walk second have been looked at

    @Synchronized
    fun start(phases: List<Phase>, totalSec: Int) {
        val s = _state.value
        if (s.status == EngineStatus.RUNNING || s.status == EngineStatus.PAUSED) return
        if (totalSec <= 0 || phases.isEmpty()) return
        elapsedBeforeSegment = 0
        segmentStartedAt = clock()
        extras = CueScheduler.extras(phases, totalSec)
        extrasDoneSec = 0
        _state.value = EngineState(
            status = EngineStatus.RUNNING, phases = phases, totalSec = totalSec,
            elapsedMs = 0, phaseIndex = 0, unsavedResult = s.unsavedResult,
        )
        _cues.trySend(Cue.Started(phases.first(), segmentStartedAt))
    }

    @Synchronized
    fun tick() {
        val s = _state.value
        if (s.status != EngineStatus.RUNNING) return
        val now = clock()
        val elapsed = elapsedBeforeSegment + (now - segmentStartedAt)
        if (elapsed >= s.totalSec * 1000L) {
            _state.value = s.copy(
                status = EngineStatus.FINISHED,
                elapsedMs = s.totalSec * 1000L,
                phaseIndex = s.phases.lastIndex,
                unsavedResult = WorkoutResult(true, s.totalSec, s.totalSec, wallClock(), s.phases),
            )
            _cues.trySend(Cue.Finished(now))
            return
        }
        val sec = (elapsed / 1000).toInt()
        val index = WorkoutPlan.indexAt(s.phases, sec)
        if (index != s.phaseIndex) {
            // If ticks were missed over several phases, only the current phase is announced.
            // A phase change always wins: any extra that was due at the same time is dropped.
            _cues.trySend(Cue.PhaseChanged(s.phases[index], now))
        } else {
            emitExtras(sec, now)
        }
        extrasDoneSec = sec
        _state.value = s.copy(elapsedMs = elapsed, phaseIndex = index)
    }

    private fun emitExtras(sec: Int, now: Long) {
        val flags = CueFlags(halfwayEnabled, countdownEnabled, encouragementEnabled)
        for (e in CueScheduler.due(extras, extrasDoneSec, sec, flags)) {
            if (sec - e.atSec > MAX_EXTRA_LATE_SEC) continue // a late tick: "3, 2, 1" is no use after the fact
            val cue = when (e.kind) {
                CueScheduler.Kind.HALFWAY -> Cue.Halfway(now)
                CueScheduler.Kind.FINAL -> Cue.TenSecondsLeft(now)
                CueScheduler.Kind.COUNT -> Cue.Countdown(e.number ?: continue, now)
                CueScheduler.Kind.ENCOURAGE -> Cue.Encourage(e.variant ?: 0, now)
            }
            _cues.trySend(cue)
        }
    }

    @Synchronized
    fun pause() {
        tick()
        val s = _state.value
        if (s.status != EngineStatus.RUNNING) return
        elapsedBeforeSegment = s.elapsedMs
        _state.value = s.copy(status = EngineStatus.PAUSED)
        _cues.trySend(Cue.Paused(clock()))
    }

    @Synchronized
    fun resume() {
        val s = _state.value
        if (s.status != EngineStatus.PAUSED) return
        segmentStartedAt = clock()
        _state.value = s.copy(status = EngineStatus.RUNNING)
        _cues.trySend(Cue.Resumed(segmentStartedAt))
    }

    /** User ends the walk early. The partial walk is left in [EngineState.unsavedResult]. */
    @Synchronized
    fun stop() {
        tick()
        val s = _state.value
        if (s.status != EngineStatus.RUNNING && s.status != EngineStatus.PAUSED) return
        _state.value = EngineState(
            unsavedResult = WorkoutResult(false, (s.elapsedMs / 1000).toInt(), s.totalSec, wallClock(), s.phases),
        )
        _cues.trySend(Cue.Stopped(clock()))
    }

    /** Leave the finished screen. Keeps any unsaved result. */
    @Synchronized
    fun reset() {
        val s = _state.value
        if (s.status == EngineStatus.FINISHED) _state.value = EngineState(unsavedResult = s.unsavedResult)
    }

    @Synchronized
    fun markResultSaved(result: WorkoutResult) {
        _state.update { if (it.unsavedResult == result) it.copy(unsavedResult = null) else it }
    }

    /** How long until the displayed second changes, so ticks land just after each boundary. */
    fun msUntilNextSecond(): Long {
        val s = _state.value
        if (s.status != EngineStatus.RUNNING) return 1000
        val elapsed = elapsedBeforeSegment + (clock() - segmentStartedAt)
        return 1000 - (elapsed % 1000) + 5
    }

    companion object {
        private const val MAX_EXTRA_LATE_SEC = 2

        /** Process-wide engine shared by the service (which ticks it) and the UI (which shows it). */
        val shared: WorkoutEngine by lazy {
            WorkoutEngine(SystemClock::elapsedRealtime, System::currentTimeMillis)
        }
    }
}
