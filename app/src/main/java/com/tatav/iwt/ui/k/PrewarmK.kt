package com.tatav.iwt.ui.k

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import com.tatav.iwt.AppSettings
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.plans.PlanProgress
import com.tatav.iwt.billing.PlayState
import com.tatav.iwt.billing.ProPlan
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Warms up the screens you reach from Home so their FIRST real visit is as quick as the second.
 *
 * A screen composed for the first time (class loading, no JIT yet in debug builds, fonts, text layout) takes
 * 100-250 ms in a single frame, and the NavHost animation clock keeps running through that frame, so the slide
 * and fade were over before anything showed. Here each screen is composed once, quietly, while Home is idle:
 * one screen per step, drawn at near-zero alpha inside a zero-size, unfocusable, silent (no accessibility) box.
 * Only the stateless "Content" versions are used, fed with fake data, so nothing here loads data, starts the
 * voice engine, talks to billing or ads, or reports a screen to analytics.
 */
object ScreenWarmth {
    private val warmed = mutableSetOf<String>()

    fun isWarm(route: String) = route in warmed
    internal fun markWarm(route: String) { warmed += route }
    internal val allDone get() = warmed.size >= ROUTES.size

    /** Routes warmed, in the order they are most likely to be opened. */
    internal val ROUTES = listOf("settings", "history-loading", "history", "sounds", "presets", "plans", "paywall", "privacy", "terms")
}

private const val PREWARM_START_DELAY_MS = 1200L
private const val PREWARM_GAP_MS = 150L

@Composable
fun ScreenPrewarm(settings: AppSettings, enabled: Boolean) {
    if (!enabled || ScreenWarmth.allDone) return
    var step by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        delay(PREWARM_START_DELAY_MS)
        for (i in ScreenWarmth.ROUTES.indices) {
            if (ScreenWarmth.isWarm(ScreenWarmth.ROUTES[i])) continue
            step = i
            // a few frames: compose + measure, then draw
            withFrameNanos { }
            withFrameNanos { }
            withFrameNanos { }
            ScreenWarmth.markWarm(ScreenWarmth.ROUTES[i])
            step = -1
            delay(PREWARM_GAP_MS)
        }
    }
    val route = ScreenWarmth.ROUTES.getOrNull(step) ?: return
    HiddenStage {
        run {
            when (route) {
                "settings" -> SettingsKContent(
                    settings = settings, versionName = "", showDeveloper = false,
                    onSettingsChange = {}, onBack = {}, onRate = {}, onTestCrash = {},
                )
                "history-loading" -> HistoryKContent(
                    walks = emptyList(), now = fakeNow, onBack = {}, onShare = {}, onDelete = {}, loading = true,
                )
                "history" -> HistoryKContent(
                    walks = fakeWalks, now = fakeNow, onBack = {}, onShare = {}, onDelete = {},
                )
                "sounds" -> SoundsKContent(
                    settings = settings, onSettingsChange = {}, onBack = {},
                    previewable = com.tatav.iwt.workout.WalkVoice.entries.toSet(),
                )
                "presets" -> PresetsKContent(presets = emptyList(), onSave = { true }, onDelete = {}, newId = { "p" }, onBack = {})
                "plans" -> PlansKContent(progress = null as PlanProgress?, today = LocalDate.now(), onStart = {}, onStop = {}, onBack = {})
                "paywall" -> IWTTheme(IwtThemeName.URUSHI) {
                    PaywallKContent(
                        play = PlayState.Unavailable, selected = ProPlan.YEARLY, message = null,
                        onSelect = {}, onBuy = {}, onRestore = {}, onRetry = {}, onClose = {},
                    )
                }
                "privacy" -> LegalK(LegalPage.PRIVACY, onBack = {})
                "terms" -> LegalK(LegalPage.TERMS, onBack = {})
            }
        }
    }
}

private val fakeNow = LocalDateTime.of(2026, 12, 4, 9, 30)
private val fakeWalks = listOf(
    HistoryWalk(5, LocalDateTime.of(2026, 12, 4, 7, 5), 30, 5, true),
    HistoryWalk(4, LocalDateTime.of(2026, 12, 3, 7, 10), 30, 5, true),
    HistoryWalk(3, LocalDateTime.of(2026, 12, 1, 18, 0), 18, 3, false),
    HistoryWalk(2, LocalDateTime.of(2026, 11, 30, 7, 0), 20, 3, true),
    HistoryWalk(1, LocalDateTime.of(2026, 11, 21, 6, 45), 45, 8, true),
)

/** Composes, measures and draws [content] at full-screen size but invisible, silent and out of the way. */
@Composable
private fun HiddenStage(content: @Composable () -> Unit) {
    Layout(
        content = { Box(Modifier.fillMaxSize()) { content() } },
        modifier = Modifier
            .graphicsLayer { alpha = 0.001f }
            .clearAndSetSemantics { }
            .focusProperties { canFocus = false },
    ) { measurables, constraints ->
        val full = Constraints.fixed(constraints.maxWidth.coerceAtLeast(1), constraints.maxHeight.coerceAtLeast(1))
        val placeables = measurables.map { it.measure(full) }
        layout(0, 0) { placeables.forEach { it.place(0, 0) } }
    }
}
