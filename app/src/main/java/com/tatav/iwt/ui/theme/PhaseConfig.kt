package com.tatav.iwt.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for workout phase names, colors, emojis, and descriptions.
 * Use this in WorkoutProgressCard, MainActivity (widget/preview), and any other UI
 * that shows phase info. Keeps labels and logic consistent (e.g. "3 min" everywhere).
 */
object PhaseConfig {
    const val PHASE_DURATION_MINUTES = 3

    val colors: Map<String, Color> = mapOf(
        "Warm Up" to PhaseWarmUp,
        "Slow Walk" to PhaseSlowWalk,
        "Fast Walk" to PhaseFastWalk,
        "Cool Down" to PhaseCoolDown
    )

    val emojis: Map<String, String> = mapOf(
        "Warm Up" to "🔥",
        "Slow Walk" to "🚶",
        "Fast Walk" to "🏃",
        "Cool Down" to "❄️"
    )

    val descriptions: Map<String, String> = mapOf(
        "Warm Up" to "Getting your body ready",
        "Slow Walk" to "Steady pace, focus on form",
        "Fast Walk" to "Pick up the pace!",
        "Cool Down" to "Recovery time"
    )

    fun colorFor(phaseName: String): Color = colors[phaseName] ?: StitchPrimary
    fun emojiFor(phaseName: String): String = emojis[phaseName] ?: "•"
    fun descriptionFor(phaseName: String): String = descriptions[phaseName] ?: ""
}
