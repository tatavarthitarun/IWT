package com.tatav.iwt.ui.k

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtTheme
import kotlinx.coroutines.delay

/**
 * True only when [isLoading] has lasted longer than [PLACEHOLDER_DELAY_MS], so a fast load never flickers a
 * placeholder. Turns false the moment loading ends.
 */
@Composable
fun rememberShowPlaceholder(isLoading: Boolean): Boolean {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(placeholderDelayLeftMs(true, 0) ?: 0L)
            show = true
        } else {
            show = false
        }
    }
    return show
}

/** Alpha for [PulsePlaceholder]: breathes 0.4 to 0.8 about once a second; static 0.6 for reduce motion. */
@Composable
private fun rememberPulseAlpha(reduceMotion: Boolean): State<Float> {
    if (reduceMotion) return remember { mutableStateOf((PULSE_LOW + PULSE_HIGH) / 2f) }
    return rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = PULSE_LOW, targetValue = PULSE_HIGH,
        animationSpec = infiniteRepeatable(tween(1000, easing = CalmEasing), RepeatMode.Reverse),
        label = "pulseAlpha",
    )
}

/** A soft rounded block in the theme line colour whose alpha pulses gently. Static when reduce motion is on. */
@Composable
fun PulsePlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = IwtCorners.card,
    reduceMotion: Boolean = rememberReduceMotion(),
) {
    val alpha = rememberPulseAlpha(reduceMotion)
    Box(modifier.graphicsLayer { this.alpha = alpha.value }.background(IwtTheme.colors.line2, shape))
}

/** Two fades that hand over between a placeholder and the real content. */
class LoadGate internal constructor(internal val content: State<Float>, internal val placeholder: State<Float>)

/**
 * Drives a placeholder to content crossfade (~200 ms). While [isLoading] the content is invisible but keeps its
 * layout (so nothing jumps); the placeholder only fades in after 150 ms of loading.
 */
@Composable
fun rememberLoadGate(isLoading: Boolean, reduceMotion: Boolean = rememberReduceMotion()): LoadGate {
    val showPlaceholder = rememberShowPlaceholder(isLoading)
    val content = animateFloatAsState(
        if (isLoading) 0f else 1f, if (reduceMotion) snap() else tween(MOTION_SHORT_MS, easing = CalmEasing), label = "loadContent",
    )
    val placeholder = animateFloatAsState(
        if (isLoading && showPlaceholder) 1f else 0f, if (reduceMotion) snap() else tween(MOTION_SHORT_MS, easing = CalmEasing), label = "loadPlaceholder",
    )
    return remember(content, placeholder) { LoadGate(content, placeholder) }
}

/** Fades the content with the gate; hidden from TalkBack while still loading. */
fun Modifier.gatedContent(gate: LoadGate, isLoading: Boolean): Modifier =
    this.graphicsLayer { alpha = gate.content.value }
        .then(if (isLoading) Modifier.clearAndSetSemantics { } else Modifier)

/** The placeholder layer for [gate]: composed only while it is visible, never touched by TalkBack. */
@Composable
fun BoxScope.GatePlaceholderLayer(gate: LoadGate, isLoading: Boolean, modifier: Modifier = Modifier, placeholder: @Composable BoxScope.() -> Unit) {
    if (isLoading || gate.placeholder.value > 0f) {
        Box(modifier.graphicsLayer { alpha = gate.placeholder.value }.clearAndSetSemantics { }) { placeholder() }
    }
}

/** Content with a placeholder that crossfades away when loading ends. The placeholder fills the content's size. */
@Composable
fun LoadGateBox(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    placeholder: @Composable BoxScope.() -> Unit = { PulsePlaceholder(Modifier.fillMaxSize()) },
    content: @Composable () -> Unit,
) {
    val gate = rememberLoadGate(isLoading)
    Box(modifier) {
        Box(Modifier.gatedContent(gate, isLoading)) { content() }
        GatePlaceholderLayer(gate, isLoading, Modifier.matchParentSize(), placeholder)
    }
}
