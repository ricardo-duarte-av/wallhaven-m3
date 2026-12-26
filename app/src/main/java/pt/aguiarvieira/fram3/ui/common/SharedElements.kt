package pt.aguiarvieira.fram3.ui.common

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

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
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Rect>()
    return with(transition) {
        this@sharedImage.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> spec },
        )
    }
}

/** Keeps controls on top of moving images, which are otherwise drawn over everything. */
@Composable
fun Modifier.aboveSharedImages(): Modifier {
    val transition = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalScreenVisibilityScope.current ?: return this
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val lifted = with(transition) {
        this@aboveSharedImages.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
    }
    return with(visibility) { lifted.animateEnterExit(enter = fadeIn(spec), exit = fadeOut(spec)) }
}
