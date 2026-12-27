package pt.aguiarvieira.fram3.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.ui.auto.everyLabel
import pt.aguiarvieira.fram3.ui.common.ChoiceChips
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.SwitchCard

private val EVERY_HOURS = listOf(3, 6, 12, 24)

/** Asks Android for permission when the notifications are turned on. */
@Composable
internal fun NotificationsScreen(onChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val isAllowed = { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    var allowed by remember { mutableStateOf(isAllowed()) }
    var refused by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        // The user may be coming back from changing it.
        allowed = isAllowed()
        onPauseOrDispose {}
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted
        refused = !granted
        if (granted) onChange(settings.copy(notifyNews = true))
    }
    NotificationsPage(
        blocked = !allowed && (refused || settings.notifyNews),
        onNotify = { on ->
            when {
                !on || allowed -> onChange(settings.copy(notifyNews = on))
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else -> refused = true
            }
        },
        onChange = onChange,
        onOpenAndroidSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
        onBack = onBack,
    )
}

@Composable
fun NotificationsPage(
    /** Whether Android keeps the app from showing notifications that the user wants. */
    blocked: Boolean,
    onNotify: (Boolean) -> Unit,
    onChange: (AppSettings) -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onBack: () -> Unit,
) = SettingsScaffold(R.string.notifications, onBack) {
    val settings = LocalAppSettings.current
    SwitchCard(
        title = stringResource(R.string.notify_news),
        body = stringResource(R.string.notify_news_body),
        on = settings.notifyNews,
        onChange = onNotify,
    )
    if (blocked) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.errorContainer,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(R.string.notify_blocked),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Button(onClick = onOpenAndroidSettings, Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.notify_open_settings))
                }
            }
        }
    }
    if (settings.notifyNews) {
        OptionCard(R.string.notify_every, stringResource(R.string.notify_every_body)) {
            ChoiceChips(EVERY_HOURS, settings.newsEveryHours, { everyLabel(it) }) {
                onChange(settings.copy(newsEveryHours = it))
            }
        }
        SwitchCard(
            title = stringResource(R.string.auto_wifi),
            body = stringResource(R.string.notify_wifi_body),
            on = settings.newsOnlyWifi,
            onChange = { onChange(settings.copy(newsOnlyWifi = it)) },
        )
    }
}
