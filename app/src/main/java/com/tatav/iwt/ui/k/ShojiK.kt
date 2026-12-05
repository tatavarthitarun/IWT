package com.tatav.iwt.ui.k

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.tatav.iwt.ui.theme.IwtTheme
import kotlinx.coroutines.delay

/**
 * Shoji doors (style B). When [target] changes and [useDoors] says so, two washi panels slide in from the
 * edges and meet in the middle (~320 ms), the shown content swaps underneath while closed, they hold ~120 ms,
 * then slide back out. Any other change swaps at once. Reduce motion: the swap is immediate (the caller's own
 * short fade then applies). The doors are decorative: no semantics, and they leave the tree when open.
 */
@Composable
fun <T> ShojiTransition(
    target: T,
    useDoors: (from: T, to: T) -> Boolean,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberReduceMotion(),
    content: @Composable (shown: T) -> Unit,
) {
    var shown by remember { mutableStateOf(target) }
    val closed = remember { Animatable(0f) } // 0 = open, 1 = closed
    LaunchedEffect(target, reduceMotion) {
        if (target == shown) {
            if (closed.value > 0f) closed.animateTo(0f, tween(MOTION_DOOR_MS, easing = CalmEasing))
            return@LaunchedEffect
        }
        if (reduceMotion || !useDoors(shown, target)) {
            shown = target
            closed.snapTo(0f)
        } else {
            closed.animateTo(1f, tween(MOTION_DOOR_MS, easing = CalmEasing))
            shown = target
            delay(MOTION_DOOR_HOLD_MS)
            closed.animateTo(0f, tween(MOTION_DOOR_MS, easing = CalmEasing))
        }
    }
    val doorsVisible by remember { derivedStateOf { closed.value > 0f } }
    Box(modifier.fillMaxSize()) {
        content(shown)
        if (doorsVisible) ShojiDoors { closed.value }
    }
}

/** The two panels. [closedFraction] is read while drawing so the animation costs no recomposition. */
@Composable
private fun ShojiDoors(closedFraction: () -> Float) {
    val c = IwtTheme.colors
    Canvas(
        Modifier.fillMaxSize()
            .clearAndSetSemantics { }
            // Doors swallow touches while they are on screen, so nothing is tapped through a closing door.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
    ) {
        val p = closedFraction()
        val half = size.width / 2f
        val panelW = half + 0.5f // tiny overlap, no hairline gap where they meet
        val stroke = 1.dp.toPx()
        fun panel(left: Float) {
            drawRect(c.surface, Offset(left, 0f), Size(panelW, size.height))
            // lattice: 3 columns x 6 rows of paper squares
            for (i in 1..2) {
                val x = left + panelW * i / 3f
                drawLine(c.line2, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
            }
            for (j in 1..5) {
                val y = size.height * j / 6f
                drawLine(c.line2, Offset(left, y), Offset(left + panelW, y), strokeWidth = stroke)
            }
            // 1 px frame
            drawRect(c.line2, Offset(left + stroke / 2, stroke / 2), Size(panelW - stroke, size.height - stroke), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        }
        panel(-half * (1f - p))
        panel(half + half * (1f - p) - 0.5f)
    }
}
