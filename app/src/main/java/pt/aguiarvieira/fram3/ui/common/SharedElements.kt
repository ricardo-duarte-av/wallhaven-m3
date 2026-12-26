package pt.aguiarvieira.fram3.ui.common

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset

/**
 * Material's springs run until they are within 0.01 px, long after the eye sees them stop, and the
 * old screen stays until they do. This ends them at [threshold] instead.
 */
fun <T> FiniteAnimationSpec<T>.endingAt(threshold: T): FiniteAnimationSpec<T> =
    if (this is SpringSpec<T>) spring(dampingRatio, stiffness, threshold) else this

/** Both are null outside the app's NavHost, for example in screenshots; nothing is animated then. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalScreenVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * [origin] is the list the wallpaper was opened from. The same wallpaper can be in two lists that
 * are on screen together while swiping, and shared elements need unique keys.
 */
fun wallpaperKey(origin: String, id: String) = "wallpaper/$origin/$id"

fun avatarKey(username: String) = "avatar/$username"

/** Moves and resizes this image to the one with the same [key] on the next screen. */
@Composable
fun Modifier.sharedImage(key: String): Modifier {
    val transition = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalScreenVisibilityScope.current ?: return this
    // Material uses the slow spring for transitions that fill the screen.
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Rect>().endingAt(Rect.VisibilityThreshold)
    return with(transition) {
        this@sharedImage.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> spec },
        )
    }
}

/**
 * For controls at the bottom of a screen, or the top: they slide in from the edge, on top of moving
 * images, which are otherwise drawn over everything.
 */
@Composable
fun Modifier.aboveSharedImages(fromTop: Boolean = false): Modifier {
    val transition = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalScreenVisibilityScope.current ?: return this
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>().endingAt(IntOffset.VisibilityThreshold)
    val lifted = with(transition) {
        this@aboveSharedImages.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
    }
    val outside = { height: Int -> if (fromTop) -height else height }
    return with(visibility) {
        lifted.animateEnterExit(
            enter = slideInVertically(slide, outside) + fadeIn(fade),
            exit = slideOutVertically(slide, outside) + fadeOut(fade),
        )
    }
}
