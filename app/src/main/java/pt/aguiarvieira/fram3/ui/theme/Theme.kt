package pt.aguiarvieira.fram3.ui.theme

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

/** Whether Android makes colors from the phone's wallpaper. */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
val hasPhoneColors: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The app's colors, also within an [ImageTheme]. */
internal val LocalAppColors = staticCompositionLocalOf<ColorScheme?> { null }

@Composable
fun Fram3Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** The phone's colors where it has them, instead of Fram3's own. */
    dynamicColor: Boolean = true,
    /** Only matters with [darkTheme]. */
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && hasPhoneColors ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> fram3Dark
        else -> fram3Light
    }
    val shown = remember(colors, darkTheme, pureBlack) { if (darkTheme && pureBlack) colors.onBlack() else colors }
    MaterialExpressiveTheme(colorScheme = shown, motionScheme = MotionScheme.expressive()) {
        CompositionLocalProvider(LocalAppColors provides shown, content = content)
    }
}

/** Black where nothing is, so an OLED screen turns those pixels off. Cards stay a little lighter. */
internal fun ColorScheme.onBlack(): ColorScheme {
    fun Color.darker() = lerp(this, Color.Black, 0.35f)
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = surfaceContainerLow.darker(),
        surfaceContainer = surfaceContainer.darker(),
        surfaceContainerHigh = surfaceContainerHigh.darker(),
        surfaceContainerHighest = surfaceContainerHighest.darker(),
    )
}
