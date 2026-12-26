package pt.aguiarvieira.fram3.ui.common

import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.WeakHashMap

/**
 * The screens with [DarkScreenBars] in a window. While one such screen leads to another both are
 * there, and only the last to go may put back what the first one found.
 */
private class DarkScreens(val darkStatusIcons: Boolean, val darkNavigationIcons: Boolean) {
    var count = 0
}

/** By window, as a link can open the app a second time on top of itself. */
private val darkScreens = WeakHashMap<Window, DarkScreens>()

/** For screens that are black in light mode too: light icons in the system bars, which can be hidden. */
@Composable
fun DarkScreenBars(visible: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(controller) {
        val screens = darkScreens.getOrPut(window) {
            DarkScreens(controller.isAppearanceLightStatusBars, controller.isAppearanceLightNavigationBars)
        }
        screens.count++
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            if (--screens.count == 0) {
                darkScreens.remove(window)
                controller.isAppearanceLightStatusBars = screens.darkStatusIcons
                controller.isAppearanceLightNavigationBars = screens.darkNavigationIcons
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    LaunchedEffect(controller, visible) {
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
