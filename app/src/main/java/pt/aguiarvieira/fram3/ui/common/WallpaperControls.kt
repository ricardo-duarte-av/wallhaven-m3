package pt.aguiarvieira.fram3.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.WallpaperTarget

@Composable
fun SetWallpaperMenu(expanded: Boolean, onDismiss: () -> Unit, onSelect: (WallpaperTarget) -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        listOf(
            WallpaperTarget.HOME to R.string.set_home,
            WallpaperTarget.LOCK to R.string.set_lock,
            WallpaperTarget.BOTH to R.string.set_both,
        ).forEach { (target, label) ->
            DropdownMenuItem(
                text = { Text(stringResource(label)) },
                onClick = {
                    onDismiss()
                    onSelect(target)
                },
            )
        }
    }
}

/** Shown over the thumbnail when the full image can't be loaded. One line, to fit on wide images. */
@Composable
fun FullImageError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(Color.Black.copy(alpha = 0.7f), MaterialTheme.shapes.large)
            .padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.full_image_failed),
            Modifier.weight(1f, fill = false),
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRetry, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
fun FavoriteButton(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    colors: IconToggleButtonColors = IconButtonDefaults.iconToggleButtonColors(),
) {
    // Announced as on or off, so the description stays the same.
    IconToggleButton(checked = favorite, onCheckedChange = { onToggle() }, modifier = modifier, colors = colors) {
        Icon(
            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            stringResource(R.string.favorite),
        )
    }
}
