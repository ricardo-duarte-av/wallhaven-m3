package pt.aguiarvieira.fram3.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute

private typealias Scope = AnimatedContentTransitionScope<NavBackStackEntry>

/**
 * Material's transition patterns, chosen by where the user is going:
 * - Fade through between bottom bar destinations, which have no order or hierarchy.
 * - Forward and backward (a short sideways slide) into and out of tag results.
 * - Container transform for wallpapers and profiles: `sharedImage` moves the image, and the rest
 *   of the screen only fades here.
 */
class ScreenTransitions(
    private val fade: FiniteAnimationSpec<Float>,
    private val slide: FiniteAnimationSpec<IntOffset>,
    private val distance: Int,
) {
    val enter: Scope.() -> EnterTransition = {
        when {
            targetState.isTopLevel() -> fadeIn(FADE_THROUGH_IN) + scaleIn(FADE_THROUGH_IN, initialScale = 0.92f)
            targetState.isResults() -> slideInHorizontally(slide) { distance } + fadeIn(fade)
            else -> fadeIn(fade)
        }
    }
    val exit: Scope.() -> ExitTransition = {
        when {
            targetState.isTopLevel() -> fadeOut(FADE_THROUGH_OUT)
            targetState.isResults() -> slideOutHorizontally(slide) { -distance } + fadeOut(fade)
            else -> fadeOut(fade)
        }
    }
    val popEnter: Scope.() -> EnterTransition = {
        if (initialState.isResults()) slideInHorizontally(slide) { -distance } + fadeIn(fade) else fadeIn(fade)
    }
    val popExit: Scope.() -> ExitTransition = {
        if (initialState.isResults()) slideOutHorizontally(slide) { distance } + fadeOut(fade) else fadeOut(fade)
    }

    private fun NavBackStackEntry.isResults() = destination.hasRoute<ResultsRoute>()
    private fun NavBackStackEntry.isTopLevel() = TopLevel.entries.any { destination.hasRoute(it.route::class) }

    private companion object {
        /** The old screen is gone before the new one appears, so the two never overlap. */
        val FADE_THROUGH_OUT = tween<Float>(durationMillis = 90)
        val FADE_THROUGH_IN = tween<Float>(durationMillis = 210, delayMillis = 90)
    }
}

@Composable
fun rememberScreenTransitions(): ScreenTransitions {
    val motion = MaterialTheme.motionScheme
    val distance = with(LocalDensity.current) { 48.dp.roundToPx() }
    return remember(motion, distance) {
        ScreenTransitions(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), distance)
    }
}
