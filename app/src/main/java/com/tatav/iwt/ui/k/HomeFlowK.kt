package com.tatav.iwt.ui.k

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/** Modifiers that tie matching pieces together while one screen of the home route becomes another. */
@Stable
class HomeMotion(
    /** The big ring: Home minutes ring and Walk timer ring. */
    val ring: Modifier = Modifier,
    /** The red sun: Finish screen sun and today's dot in Home's week row. */
    val sun: Modifier = Modifier,
) {
    companion object { val None = HomeMotion() }
}

/**
 * The "home" route: Home, Walk, Finish and Gate swap here by walk state. Walk done and gate crossed get the
 * shoji doors; Home to Walk grows the ring; Finish to Home shrinks the sun into today's dot; the rest fade.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeFlowK(stage: HomeStage, content: @Composable (HomeStage, HomeMotion) -> Unit) {
    val reduceMotion = rememberReduceMotion()
    ShojiTransition(target = stage, useDoors = ::usesDoors, reduceMotion = reduceMotion) { shown ->
        SharedTransitionLayout {
            val scope: SharedTransitionScope = this
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    when {
                        reduceMotion -> fadeIn(tween(MOTION_REDUCED_MS)) togetherWith fadeOut(tween(MOTION_REDUCED_MS))
                        // the doors hide the swap, so the content changes in one frame
                        usesDoors(initialState, targetState) -> EnterTransition.None togetherWith ExitTransition.None
                        else -> fadeIn(tween(MOTION_DOOR_MS, easing = CalmEasing)) togetherWith
                            fadeOut(tween(MOTION_DOOR_MS, easing = CalmEasing))
                    }
                },
                label = "homeFlow",
            ) { st ->
                val motion = if (reduceMotion) HomeMotion.None else with(scope) {
                    HomeMotion(
                        ring = Modifier.sharedBounds(
                            rememberSharedContentState("walk-ring"), this@AnimatedContent,
                            enter = fadeIn(tween(MOTION_DOOR_MS)), exit = fadeOut(tween(MOTION_DOOR_MS)),
                            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(ContentScale.Fit, Alignment.Center),
                        ),
                        sun = Modifier.sharedElement(rememberSharedContentState("today-sun"), this@AnimatedContent),
                    )
                }
                content(st, motion)
            }
        }
    }
}
