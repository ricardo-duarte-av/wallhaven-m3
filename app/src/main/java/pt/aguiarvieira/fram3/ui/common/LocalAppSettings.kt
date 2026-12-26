package pt.aguiarvieira.fram3.ui.common

import androidx.compose.runtime.staticCompositionLocalOf
import pt.aguiarvieira.fram3.data.AppSettings

/** For what every list depends on, such as the size of its thumbnails. */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
