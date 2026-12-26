package pt.aguiarvieira.fram3.ui.common

import android.text.format.Formatter
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.Wallpaper

/** Whether to load the full image: true, false until the user asks for it, or null while finding out. */
@Composable
fun rememberLoadsFullImage(wallpaper: Wallpaper, dataSaver: DataSaver?): MutableState<Boolean?> {
    val loads = remember(wallpaper.path, dataSaver) { mutableStateOf(if (dataSaver == null) true else null) }
    LaunchedEffect(loads) { if (dataSaver != null) loads.value = !dataSaver.asksFirst(wallpaper) }
    return loads
}

@Composable
fun LoadFullImageButton(wallpaper: Wallpaper, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick, modifier) {
        Icon(Icons.Rounded.HighQuality, null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        val size = Formatter.formatShortFileSize(LocalContext.current, wallpaper.fileSize)
        Text(stringResource(R.string.full_image_load, size))
    }
}
