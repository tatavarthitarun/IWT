package com.tatav.iwt.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tatav.iwt.dataStore
import com.tatav.iwt.plans.ActivePlan
import com.tatav.iwt.plans.PlanId
import com.tatav.iwt.workout.IntervalPreset
import com.tatav.iwt.workout.IntervalPresets
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** DataStore storage for Pro presets, the active walking plan and the dismissed weekly card. No Room tables involved. */
object GrowthStore {
    private val PRESETS = stringPreferencesKey("interval_presets_json")
    private val PLAN_ID = stringPreferencesKey("plan_id")
    private val PLAN_START = longPreferencesKey("plan_start_epoch_day")
    private val WEEKLY_DISMISSED = longPreferencesKey("weekly_card_dismissed_week")

    suspend fun loadPresets(ctx: Context): List<IntervalPreset> =
        IntervalPresets.fromJson(ctx.dataStore.data.first()[PRESETS])

    suspend fun savePresets(ctx: Context, presets: List<IntervalPreset>) {
        ctx.dataStore.edit { it[PRESETS] = IntervalPresets.toJson(presets) }
    }

    suspend fun loadPlan(ctx: Context): ActivePlan? {
        val prefs = ctx.dataStore.data.first()
        val id = PlanId.fromKey(prefs[PLAN_ID]) ?: return null
        val day = prefs[PLAN_START] ?: return null
        return ActivePlan(id, LocalDate.ofEpochDay(day))
    }

    suspend fun savePlan(ctx: Context, plan: ActivePlan?) {
        ctx.dataStore.edit {
            if (plan == null) { it.remove(PLAN_ID); it.remove(PLAN_START) }
            else { it[PLAN_ID] = plan.id.key; it[PLAN_START] = plan.start.toEpochDay() }
        }
    }

    suspend fun loadWeeklyDismissed(ctx: Context): Long? = ctx.dataStore.data.first()[WEEKLY_DISMISSED]

    suspend fun saveWeeklyDismissed(ctx: Context, weekStartEpochDay: Long) {
        ctx.dataStore.edit { it[WEEKLY_DISMISSED] = weekStartEpochDay }
    }
}
