package pt.aguiarvieira.fram3.ui.common

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection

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

/** A wallpaper's card in a list, which grows into its details. See [sharedContainer]. */
fun cardKey(origin: String, id: String) = "card/$origin/$id"

/** The picture in a wallpaper's details, which grows into the viewer. See [sharedContainer]. */
fun pictureKey(origin: String, id: String) = "picture/$origin/$id"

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
 * Material's container transform: this grows into, or shrinks out of, the one with the same [key] on
 * the next screen, and what is inside them crossfades. Images inside that use [sharedImage] still
 * move on their own. The screens themselves stay still meanwhile; see `ScreenTransitions`.
 *
 * [shape] is the small side's. On the side that fills the screen, [fullScreen], its corners go from
 * [shape]'s to square as the screen opens, so it doesn't end in rounded corners that then vanish.
 */
@Composable
fun Modifier.sharedContainer(key: String, shape: CornerBasedShape, fullScreen: Boolean = false): Modifier {
    val transition = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalScreenVisibilityScope.current ?: return this
    val motion = MaterialTheme.motionScheme
    // The same spring as sharedImage, so the container and its image arrive together.
    val spec = motion.slowSpatialSpec<Rect>().endingAt(Rect.VisibilityThreshold)
    val effects = motion.defaultEffectsSpec<Float>()
    val clip = if (fullScreen) {
        val cornerSpec = motion.slowSpatialSpec<Float>().endingAt(0.001f)
        val rounded = visibility.transition.animateFloat({ cornerSpec }, label = "corners") {
            if (it == EnterExitState.Visible) 0f else 1f
        }
        ShrinkingCorners(shape, rounded)
    } else {
        shape
    }
    return with(transition) {
        this@sharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibility,
            enter = fadeIn(effects),
            exit = fadeOut(effects),
            boundsTransform = { _, _ -> spec },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(clip),
        )
    }
}

/** [shape] with its corners scaled by [fraction]: whole at 1, square at 0. Read as it is drawn. */
private class ShrinkingCorners(private val shape: CornerBasedShape, private val fraction: State<Float>) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val f = fraction.value.coerceIn(0f, 1f)
        fun CornerSize.scaled() = CornerSize(toPx(size, density) * f)
        return shape.copy(
            topStart = shape.topStart.scaled(),
            topEnd = shape.topEnd.scaled(),
            bottomEnd = shape.bottomEnd.scaled(),
            bottomStart = shape.bottomStart.scaled(),
        ).createOutline(size, layoutDirection, density)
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
