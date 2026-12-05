package com.tatav.iwt.ui.k

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import com.tatav.iwt.ui.theme.IwtTheme
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import kotlin.math.roundToInt

/** Calm, Japanese-quiet motion: durations 200-450 ms, one soft ease-out curve, nothing bouncy. */
val CalmEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

const val MOTION_SHORT_MS = 200
const val MOTION_SCREEN_MS = 280
const val MOTION_DOOR_MS = 320
const val MOTION_DOOR_HOLD_MS = 120L
const val MOTION_PHASE_MS = 400
const val MOTION_COUNT_MS = 600
const val MOTION_REDUCED_MS = 150

private typealias NavEnter = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
private typealias NavExit = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

/** Screen-change transitions for the NavHost (style A): fade + a 24 dp slide; plain short fade for reduce motion. */
@Stable
class NavMotion(val enter: NavEnter, val exit: NavExit, val popEnter: NavEnter, val popExit: NavExit)

@Composable
fun rememberNavMotion(reduceMotion: Boolean): NavMotion {
    val slidePx = with(LocalDensity.current) { 24.dp.roundToPx() }
    return remember(reduceMotion, slidePx) {
        if (reduceMotion) {
            val fadeIn = fadeIn(tween(MOTION_REDUCED_MS))
            val fadeOut = fadeOut(tween(MOTION_REDUCED_MS))
            NavMotion({ fadeIn }, { fadeOut }, { fadeIn }, { fadeOut })
        } else {
            val spec = tween<Float>(MOTION_SCREEN_MS, easing = CalmEasing)
            val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(MOTION_SCREEN_MS, easing = CalmEasing)
            NavMotion(
                enter = { fadeIn(spec) + slideInHorizontally(slideSpec) { slidePx } },
                exit = { fadeOut(spec) + slideOutHorizontally(slideSpec) { -slidePx } },
                popEnter = { fadeIn(spec) + slideInHorizontally(slideSpec) { -slidePx } },
                popExit = { fadeOut(spec) + slideOutHorizontally(slideSpec) { slidePx } },
            )
        }
    }
}

/**
 * A number that counts up to [target] (about 600 ms, ease out), after an optional first [startDelayMs] (for
 * example while the shoji doors are still closing). Starts at [target] when [enabled] is false or reduce motion
 * is on. Callers must still put the real value in semantics so TalkBack reads the final number.
 */
@Composable
fun animatedCount(
    target: Int,
    enabled: Boolean = true,
    startDelayMs: Long = 0L,
    reduceMotion: Boolean = rememberReduceMotion(),
): Int {
    val still = reduceMotion || !enabled
    val value = remember { Animatable(if (still) target.toFloat() else 0f) }
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(target, still) {
        if (still) {
            value.snapTo(target.toFloat())
        } else {
            if (!started && startDelayMs > 0) delay(startDelayMs)
            started = true
            value.animateTo(target.toFloat(), tween(MOTION_COUNT_MS, easing = CalmEasing))
        }
    }
    return value.value.roundToInt()
}

/** Slight press feedback: the element eases to 0.97 while held. Pass the same [source] to clickable. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, reduceMotion: Boolean = rememberReduceMotion()): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !reduceMotion) 0.97f else 1f,
        tween(120, easing = CalmEasing), label = "pressScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * Lets one highlight glide between slots (a minutes segment, a plan row). [target] is the slot as (start, size)
 * in pixels, or null while it is not measured. The first measurement snaps; later ones ease (instant for reduce motion).
 */
@Stable
class Glide internal constructor() {
    internal val start = Animatable(0f)
    internal val size = Animatable(0f)
    var placed by mutableStateOf(false)
        internal set
}

@Composable
fun rememberGlide(target: IntOffset?, reduceMotion: Boolean = rememberReduceMotion()): Glide {
    val glide = remember { Glide() }
    LaunchedEffect(target, reduceMotion) {
        if (target == null) return@LaunchedEffect
        if (!glide.placed || reduceMotion) {
            glide.start.snapTo(target.x.toFloat()); glide.size.snapTo(target.y.toFloat()); glide.placed = true
        } else {
            val spec = tween<Float>(MOTION_SCREEN_MS, easing = CalmEasing)
            launch { glide.start.animateTo(target.x.toFloat(), spec) }
            launch { glide.size.animateTo(target.y.toFloat(), spec) }
        }
    }
    return glide
}

/**
 * Wraps a NavHost screen so its first, heavy composition never eats the screen-change animation.
 *
 * A screen composed for the first time (cold, especially in debug builds) can take 100-250 ms in one frame, and the
 * NavHost transition clock keeps running through that frame, so the slide and fade are over before anything is seen.
 * So the NavHost animates a cheap empty page (the theme background) and the real content is composed only once that
 * transition has settled, then fades and slides in by itself, with its clock started after the heavy frame.
 * Only a fallback now: screens warmed by [ScreenPrewarm] (and reduce motion) skip the deferral and show at once
 * under the NavHost's own transition, so there is no empty page between Home and the new screen.
 */
@Composable
fun ScreenArrival(route: String, scope: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    // Pre-warmed screens (see ScreenPrewarm) compose fast, so they animate with the NavHost as normal.
    if (reduceMotion || ScreenWarmth.isWarm(route)) {
        content()
        return
    }
    val settled = scope.transition.currentState == EnterExitState.Visible
    val arrived = remember { Animatable(0f) }
    val slidePx = with(LocalDensity.current) { 24.dp.toPx() }
    LaunchedEffect(settled) {
        if (settled) {
            // let the frame that composes the content finish before the clock starts
            repeat(2) { withFrameNanos { } }
            arrived.animateTo(1f, tween(MOTION_SCREEN_MS, easing = CalmEasing))
        }
    }
    Box(Modifier.fillMaxSize().background(IwtTheme.colors.background)) {
        if (settled) {
            Box(
                Modifier.graphicsLayer {
                    alpha = arrived.value
                    translationX = slidePx * (1f - arrived.value)
                },
            ) { content() }
        }
    }
}
