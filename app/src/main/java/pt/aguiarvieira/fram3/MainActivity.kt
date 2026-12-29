package pt.aguiarvieira.fram3

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.data.SubscriptionNotifier
import pt.aguiarvieira.fram3.data.ThemeMode
import pt.aguiarvieira.fram3.data.inChosenLanguage
import pt.aguiarvieira.fram3.data.linkIn
import pt.aguiarvieira.fram3.data.wallpaperIdIn
import pt.aguiarvieira.fram3.ui.Fram3App
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.LocalConfirmSketchy
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

open class MainActivity : ComponentActivity() {
    private val openSubscriptions = Channel<Unit>(Channel.CONFLATED)

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inChosenLanguage())

    /** A notification was tapped while the app was open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == SubscriptionNotifier.OPEN_SUBSCRIPTIONS) openSubscriptions.trySend(Unit)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val link = linkIn(intent)
        val linkedWallpaper = link?.let(::wallpaperIdIn)
        if (link != null && linkedWallpaper == null) {
            // Any text can be shared with the app.
            Toast.makeText(this, R.string.link_unknown, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        if (savedInstanceState == null && intent.action == SubscriptionNotifier.OPEN_SUBSCRIPTIONS) {
            openSubscriptions.trySend(Unit)
        }
        val opened = openSubscriptions.receiveAsFlow()
        val container = (application as Fram3Application).container
        setContent {
            // Read within a few frames. Without waiting, the app would first appear with the default ones.
            val settings = container.appSettings.settings.collectAsStateWithLifecycle(null).value ?: return@setContent
            val dark = when (settings.theme) {
                ThemeMode.PHONE -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) { matchSystemBars(dark) }
            LaunchedEffect(settings.theme) { rememberTheme(settings.theme) }
            Fram3Theme(dark, settings.phoneColors, settings.pureBlack) {
                val scope = rememberCoroutineScope()
                CompositionLocalProvider(
                    LocalAppSettings provides settings,
                    LocalConfirmSketchy provides {
                        scope.launch { container.appSettings.save(settings.copy(sketchyConfirmed = true)) }
                    },
                ) {
                    Fram3App(container, linkedWallpaper, opened)
                }
            }
        }
    }

    /** By default the icons in the system bars follow the phone's theme, not the one chosen here. */
    private fun matchSystemBars(dark: Boolean) = enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        // Android's own colors behind the three navigation buttons.
        navigationBarStyle = SystemBarStyle.auto(
            Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
            Color.argb(0x80, 0x1b, 0x1b, 0x1b),
        ) { dark },
    )

    /** Lets Android show its start screen in the chosen theme too, where it can. */
    private fun rememberTheme(theme: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (theme) {
                ThemeMode.PHONE -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }
}
