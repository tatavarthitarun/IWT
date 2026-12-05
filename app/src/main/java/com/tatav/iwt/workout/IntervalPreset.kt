package com.tatav.iwt.workout

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** A saved walk shape, e.g. "Morning" = 2 min slow, 4 min fast, 30 minutes. Pro. Stored as JSON in DataStore. */
data class IntervalPreset(
    val id: String,
    val name: String,
    val slowMin: Int = WorkoutPlan.DEFAULT_INTERVAL_MIN,
    val fastMin: Int = WorkoutPlan.DEFAULT_INTERVAL_MIN,
    val totalMin: Int = 30,
    val warmUp: Boolean = false,
    val coolDown: Boolean = false,
) {
    val rounds: Int get() = WorkoutPlan.totalRounds(WorkoutPlan.build(totalMin, warmUp, coolDown, slowMin, fastMin))
}

/** Everything that decides the shape of the next walk. */
data class WalkSetup(
    val durationMin: Int,
    val slowMin: Int = WorkoutPlan.DEFAULT_INTERVAL_MIN,
    val fastMin: Int = WorkoutPlan.DEFAULT_INTERVAL_MIN,
    val warmUp: Boolean = false,
    val coolDown: Boolean = false,
) {
    /** True when this is exactly the saved preset (so its chip is highlighted on Home). */
    fun matches(p: IntervalPreset) =
        durationMin == p.totalMin && slowMin == p.slowMin && fastMin == p.fastMin && warmUp == p.warmUp && coolDown == p.coolDown

    val isClassic: Boolean get() = slowMin == WorkoutPlan.DEFAULT_INTERVAL_MIN && fastMin == WorkoutPlan.DEFAULT_INTERVAL_MIN

    /**
     * What this person is allowed to walk. Free: 3 min slow / 3 min fast and 20, 30 or 45 minutes. Debug builds also have a 2-minute test walk (1 slow + 1 fast).
     * Pro: the ranges of [IntervalPresets]. Used when Pro lapses so a saved custom walk quietly becomes a classic one.
     */
    fun forTier(isPro: Boolean, debugBuild: Boolean = false): WalkSetup {
        if (debugBuild && durationMin == IntervalPresets.TEST_TOTAL) {
            return copy(slowMin = IntervalPresets.TEST_PART, fastMin = IntervalPresets.TEST_PART)
        }
        if (!isPro) {
            return copy(durationMin = IntervalPresets.nearestFreeTotal(durationMin), slowMin = 3, fastMin = 3)
        }
        return copy(
            durationMin = IntervalPresets.snapTotal(durationMin),
            slowMin = slowMin.coerceIn(IntervalPresets.MIN_PART, IntervalPresets.MAX_PART),
            fastMin = fastMin.coerceIn(IntervalPresets.MIN_PART, IntervalPresets.MAX_PART),
        )
    }
}

object IntervalPresets {
    const val MAX_PRESETS = 10
    const val MAX_NAME = 24
    const val MIN_PART = 1
    const val MAX_PART = 5
    const val MIN_TOTAL = 10
    const val MAX_TOTAL = 60
    const val TOTAL_STEP = 5
    /** Debug-only quick test walk: 2 minutes, 1 slow + 1 fast. */
    const val TEST_TOTAL = 2
    const val TEST_PART = 1
    val QUICK_TOTALS = listOf(20, 30, 45)

    /** Nearest free length (20, 30 or 45). A tie goes to the shorter one, so 25 gives 20. */
    fun nearestFreeTotal(min: Int): Int =
        QUICK_TOTALS.minWith(compareBy({ kotlin.math.abs(it - min) }, { it }))

    /** Nearest allowed session length: 10 to 60 in steps of 5. */
    fun snapTotal(min: Int): Int =
        (Math.round(min.coerceIn(MIN_TOTAL, MAX_TOTAL) / TOTAL_STEP.toDouble()).toInt() * TOTAL_STEP).coerceIn(MIN_TOTAL, MAX_TOTAL)

    /** Clamps every value into its allowed range and tidies the name. Null when the preset has no id. */
    fun sanitize(p: IntervalPreset): IntervalPreset? {
        if (p.id.isBlank()) return null
        val name = p.name.trim().replace(Regex("\\s+"), " ").take(MAX_NAME).trim()
        return p.copy(
            name = name,
            slowMin = p.slowMin.coerceIn(MIN_PART, MAX_PART),
            fastMin = p.fastMin.coerceIn(MIN_PART, MAX_PART),
            totalMin = snapTotal(p.totalMin),
        )
    }

    fun isValidName(name: String): Boolean = name.trim().isNotEmpty()

    fun toJson(presets: List<IntervalPreset>): String {
        val arr = JsonArray()
        presets.forEach {
            arr.add(JsonObject().apply {
                addProperty("id", it.id); addProperty("name", it.name)
                addProperty("slow", it.slowMin); addProperty("fast", it.fastMin); addProperty("total", it.totalMin)
                addProperty("warm", it.warmUp); addProperty("cool", it.coolDown)
            })
        }
        return arr.toString()
    }

    /** Reads saved presets. Never throws: bad JSON gives an empty list, bad entries are skipped. */
    fun fromJson(json: String?): List<IntervalPreset> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val out = ArrayList<IntervalPreset>()
            for (el in JsonParser.parseString(json).asJsonArray) {
                val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                fun int(key: String, def: Int) = o.get(key)?.takeIf { it.isJsonPrimitive }?.runCatching { asInt }?.getOrNull() ?: def
                fun bool(key: String) = o.get(key)?.takeIf { it.isJsonPrimitive }?.runCatching { asBoolean }?.getOrNull() ?: false
                fun str(key: String) = o.get(key)?.takeIf { it.isJsonPrimitive }?.runCatching { asString }?.getOrNull() ?: ""
                val p = sanitize(IntervalPreset(str("id"), str("name"), int("slow", 3), int("fast", 3), int("total", 30), bool("warm"), bool("cool")))
                    ?.takeIf { isValidName(it.name) } ?: continue
                if (out.none { it.id == p.id }) out += p
                if (out.size == MAX_PRESETS) break
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Adds a new preset or replaces the one with the same id. Returns null when the limit of [MAX_PRESETS] is reached or the preset is invalid. */
    fun upsert(list: List<IntervalPreset>, preset: IntervalPreset): List<IntervalPreset>? {
        val p = sanitize(preset)?.takeIf { isValidName(it.name) } ?: return null
        val i = list.indexOfFirst { it.id == p.id }
        if (i >= 0) return list.toMutableList().also { it[i] = p }
        if (list.size >= MAX_PRESETS) return null
        return list + p
    }

    fun delete(list: List<IntervalPreset>, id: String): List<IntervalPreset> = list.filterNot { it.id == id }

    fun newId(taken: Collection<String>): String {
        var n = taken.size + 1
        while ("p$n" in taken) n++
        return "p$n"
    }
}
