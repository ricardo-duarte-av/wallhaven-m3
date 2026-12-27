package pt.aguiarvieira.fram3.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import pt.aguiarvieira.fram3.R

/**
 * A cookie at the sizes used in lists and profiles, opening up to a rounded square as it grows. It
 * depends only on the size, so it follows the shared element both ways and during the back gesture.
 */
object AvatarShape : Shape {
    private val morph = Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Square)
    private val cookieUntil = 144.dp
    private val squareFrom = 280.dp

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = with(density) { size.width.toDp() }
        val progress = ((width - cookieUntil) / (squareFrom - cookieUntil)).coerceIn(0f, 1f)
        val path = morph.toPath(progress)
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}

/** Every size loads the same file, so a larger avatar is ready as soon as a smaller one was shown. */
@Composable
fun Avatar(
    username: String,
    url: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val description = stringResource(R.string.avatar_description, username)
    Box(
        modifier
            .size(size)
            .sharedImage(avatarKey(username))
            .clip(AvatarShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.avatar_open),
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Person,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.5f),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        if (url != null) {
            AvatarImage(url, contentDescription = description.takeIf { onClick != null }, Modifier.fillMaxSize())
        }
    }
}

@Composable
fun AvatarImage(url: String, contentDescription: String?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(url)
            .memoryCacheKey(url)
            .placeholderMemoryCacheKey(url)
            .build(),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}
