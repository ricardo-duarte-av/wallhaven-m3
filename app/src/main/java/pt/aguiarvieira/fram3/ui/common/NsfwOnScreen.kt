package pt.aguiarvieira.fram3.ui.common

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.Wallpaper

/** Counts the NSFW images on screen. */
class NsfwOnScreen {
    var count by mutableIntStateOf(0)
}

/** Null where nobody needs to know. */
val LocalNsfwOnScreen = staticCompositionLocalOf<NsfwOnScreen?> { null }

/** Goes wherever a wallpaper is drawn. */
@Composable
fun CountIfNsfw(wallpaper: Wallpaper) {
    val onScreen = LocalNsfwOnScreen.current
    if (onScreen == null || wallpaper.purity != Purity.NSFW) return
    DisposableEffect(onScreen) {
        onScreen.count++
        onDispose { onScreen.count-- }
    }
}

/** Blanks the app's picture among the recent apps while there is something NSFW in it. */
@Composable
fun HideNsfwInRecents(on: Boolean, onScreen: NsfwOnScreen) {
    val activity = LocalActivity.current ?: return
    val nsfw by remember(onScreen) { derivedStateOf { onScreen.count > 0 } }
    val hide = on && nsfw
    LaunchedEffect(activity, hide) { activity.hideInRecents(hide) }
}

/** Whether hiding the app among the recent ones leaves screenshots possible. */
val canHideAndAllowScreenshots: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

private fun Activity.hideInRecents(hide: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        setRecentsScreenshotEnabled(!hide)
    } else if (hide) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
