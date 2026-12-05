package com.tatav.iwt

import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.tatav.iwt.ui.k.TourFlags
import com.tatav.iwt.ui.k.TourLogic
import com.tatav.iwt.ui.k.TourTip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** DataStore side of the app tour: one boolean per tour piece, "seen" once true. Logic lives in TourLogic (pure). */
private val TOUR_HOME_DONE = booleanPreferencesKey("tour_home_done")
private val TIP_FIRST_WALK_START = booleanPreferencesKey("tip_first_walk_start")
private val TIP_FIRST_PHASE_CHANGE = booleanPreferencesKey("tip_first_phase_change")
private val TIP_HISTORY = booleanPreferencesKey("tip_history")
private val TIP_SOUNDS = booleanPreferencesKey("tip_sounds")

private fun keyOf(tip: TourTip) = when (tip) {
    TourTip.HOME -> TOUR_HOME_DONE
    TourTip.WALK_START -> TIP_FIRST_WALK_START
    TourTip.PHASE_CHANGE -> TIP_FIRST_PHASE_CHANGE
    TourTip.HISTORY -> TIP_HISTORY
    TourTip.SOUNDS -> TIP_SOUNDS
}

suspend fun loadTourFlags(context: Context): TourFlags {
    val p = context.dataStore.data.first()
    return TourFlags(
        homeDone = p[TOUR_HOME_DONE] == true,
        walkStartDone = p[TIP_FIRST_WALK_START] == true,
        phaseChangeDone = p[TIP_FIRST_PHASE_CHANGE] == true,
        historyDone = p[TIP_HISTORY] == true,
        soundsDone = p[TIP_SOUNDS] == true,
    )
}

suspend fun markTourDone(context: Context, tip: TourTip) {
    context.dataStore.edit { it[keyOf(tip)] = true }
}

/** Settings > About > "Show the tour again": every piece unseen. Also unmutes the guide and tells Home to look again. */
suspend fun resetTour(context: Context) {
    val fresh = TourLogic.reset()
    context.dataStore.edit { p ->
        for (tip in TourTip.entries) p[keyOf(tip)] = TourLogic.isDone(fresh, tip)
    }
    TourSession.muted = false
    TourSession.resetNonce++
}

/** Process-wide tour state that is not saved: the guide mute (this session) and a nudge for Home to re-read the flags. */
object TourSession {
    var muted by mutableStateOf(false)
    var resetNonce by mutableIntStateOf(0)
}

/** A tip shown on the walk screen, posted by the walk service (it also speaks it, so it works with the screen off). */
data class WalkTip(val line: Int, val id: Long)

object WalkTips {
    val current = MutableStateFlow<WalkTip?>(null)
    fun dismiss() { current.value = null }
}

/** Tour analytics (Firebase). No personal data: only the step number. Never throws. */
object TourAnalytics {
    fun step(context: Context, step: Int) = log(context, "tour_step", step)
    fun skipped(context: Context, step: Int) = log(context, "tour_skipped", step)

    private fun log(context: Context, event: String, step: Int) {
        try {
            com.google.firebase.analytics.FirebaseAnalytics.getInstance(context.applicationContext)
                .logEvent(event, Bundle().apply { putInt("step", step) })
        } catch (_: Exception) {
        }
    }
}
