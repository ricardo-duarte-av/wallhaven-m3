package pt.aguiarvieira.fram3.ui.common

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * How many screens with [DarkScreenBars] there are. While one such screen leads to another both are
 * there, and only the last to go may put back what the first one found.
 */
private var darkScreens = 0
private var darkStatusIcons = false
private var darkNavigationIcons = false

/** For screens that are black in light mode too: light icons in the system bars, which can be hidden. */
@Composable
fun DarkScreenBars(visible: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(controller) {
        if (darkScreens++ == 0) {
            darkStatusIcons = controller.isAppearanceLightStatusBars
            darkNavigationIcons = controller.isAppearanceLightNavigationBars
        }
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            if (--darkScreens == 0) {
                controller.isAppearanceLightStatusBars = darkStatusIcons
                controller.isAppearanceLightNavigationBars = darkNavigationIcons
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
