package pt.aguiarvieira.fram3.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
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
import pt.aguiarvieira.fram3.ui.common.endingAt

private typealias Scope = AnimatedContentTransitionScope<NavBackStackEntry>

/**
 * Material's transition patterns, chosen by where the user is going:
 * - Top level between bottom bar destinations: a fade out, then a fade in, as they are unrelated.
 * - Forward and backward (a short sideways slide) into and out of tag results and collections.
 * - Container transform for wallpapers and profiles: `sharedImage` moves the image, and the rest
 *   of the screen only fades here.
 * - Lateral between the Explore tabs, which is the pager in FeedScreen and not handled here.
 */
class ScreenTransitions(
    private val fade: FiniteAnimationSpec<Float>,
    private val slide: FiniteAnimationSpec<IntOffset>,
    private val shrink: FiniteAnimationSpec<Float>,
    private val distance: Int,
) {
    val enter: Scope.() -> EnterTransition = {
        when {
            targetState.isTopLevel() -> fadeIn(TOP_LEVEL_IN)
            targetState.isResults() -> slideInHorizontally(slide) { distance } + fadeIn(fade)
            else -> fadeIn(fade)
        }
    }
    val exit: Scope.() -> ExitTransition = {
        when {
            targetState.isTopLevel() -> fadeOut(TOP_LEVEL_OUT)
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

    /**
     * For the back gesture. Navigation's own default shrinks the old screen without fading it, so it
     * sits on top of the new one until the images have settled.
     */
    val predictivePopEnter: Scope.(Int) -> EnterTransition = { popEnter() }
    val predictivePopExit: Scope.(Int) -> ExitTransition = {
        if (initialState.isResults()) popExit() else scaleOut(shrink, targetScale = 0.9f) + fadeOut(fade)
    }

    private fun NavBackStackEntry.isResults() = destination.hasRoute<TagRoute>() ||
        destination.hasRoute<UserCollectionsRoute>() ||
        destination.hasRoute<FavoritesRoute>() ||
        destination.hasRoute<HistoryRoute>() ||
        destination.hasRoute<AutoWallpaperRoute>() ||
        destination.hasRoute<CollectionRoute>()
    private fun NavBackStackEntry.isTopLevel() = TopLevel.entries.any { destination.hasRoute(it.route::class) }

    private companion object {
        /** The old screen is gone before the new one appears, so the two never overlap. */
        val TOP_LEVEL_OUT = tween<Float>(durationMillis = 90)
        val TOP_LEVEL_IN = tween<Float>(durationMillis = 210, delayMillis = 90)
    }
}

@Composable
fun rememberScreenTransitions(): ScreenTransitions {
    val motion = MaterialTheme.motionScheme
    val distance = with(LocalDensity.current) { 48.dp.roundToPx() }
    return remember(motion, distance) {
        ScreenTransitions(
            fade = motion.defaultEffectsSpec(),
            slide = motion.defaultSpatialSpec<IntOffset>().endingAt(IntOffset.VisibilityThreshold),
            shrink = motion.defaultSpatialSpec(),
            distance = distance,
        )
    }
}
