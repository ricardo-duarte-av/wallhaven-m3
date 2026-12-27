package pt.aguiarvieira.fram3.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.BuildConfig
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.chosenLanguage
import pt.aguiarvieira.fram3.data.linkSettingsIntent
import pt.aguiarvieira.fram3.data.opensWallhavenLinks
import pt.aguiarvieira.fram3.data.ownName

@Composable
fun SettingsScreen(container: AppContainer, onOpenPage: (SettingsPage) -> Unit, onOpenAutoWallpaper: () -> Unit) {
    val state by settingsViewModel(container).state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var opensLinks by remember { mutableStateOf(context.opensWallhavenLinks()) }
    LifecycleResumeEffect(context) {
        // The user may be coming back from changing it.
        opensLinks = context.opensWallhavenLinks()
        onPauseOrDispose {}
    }
    SettingsContent(
        state = state,
        opensLinks = opensLinks,
        language = remember(context) { context.chosenLanguage() },
        onOpenPage = onOpenPage,
        onOpenAutoWallpaper = onOpenAutoWallpaper,
        onOpenLinkSettings = { context.openLinkSettings() },
    )
}

/** What can be set, each on a page of its own. */
@Composable
fun SettingsContent(
    state: SettingsState,
    /** Whether Wallhaven links open in the app, or null where Android has no such setting. */
    opensLinks: Boolean?,
    /** The one chosen for this app, or null if it follows the phone. */
    language: Locale?,
    onOpenPage: (SettingsPage) -> Unit,
    onOpenAutoWallpaper: () -> Unit,
    onOpenLinkSettings: () -> Unit,
) {
    SettingsScaffold(R.string.tab_settings, onBack = null) {
        Group {
            val account = when {
                !state.hasKey -> stringResource(R.string.account_guest_title)
                state.username == null -> stringResource(R.string.account_connected_title)
                else -> stringResource(R.string.account_connected_as, state.username)
            }
            Entry(Icons.Rounded.Person, R.string.settings_account, account, 0, 1) { onOpenPage(SettingsPage.ACCOUNT) }
        }
        Group {
            Entry(Icons.Rounded.AutoAwesome, R.string.auto_title, stringResource(R.string.auto_body), 0, 3, onOpenAutoWallpaper)
            Entry(Icons.Rounded.Tune, R.string.defaults_title, stringResource(R.string.settings_filters_body), 1, 3) {
                onOpenPage(SettingsPage.DEFAULT_FILTERS)
            }
            val news = stringResource(R.string.settings_notifications_body)
            Entry(Icons.Rounded.NotificationsNone, R.string.notifications, news, 2, 3) {
                onOpenPage(SettingsPage.NOTIFICATIONS)
            }
        }
        Group {
            Entry(Icons.Rounded.Palette, R.string.settings_appearance, stringResource(R.string.settings_appearance_body), 0, 5) {
                onOpenPage(SettingsPage.APPEARANCE)
            }
            val languageName = language?.ownName() ?: stringResource(R.string.theme_phone)
            Entry(Icons.Rounded.Language, R.string.settings_language, languageName, 1, 5) {
                onOpenPage(SettingsPage.LANGUAGE)
            }
            Entry(Icons.Rounded.DataUsage, R.string.settings_storage, stringResource(R.string.settings_storage_body), 2, 5) {
                onOpenPage(SettingsPage.STORAGE)
            }
            Entry(Icons.Rounded.Block, R.string.blocked, stringResource(R.string.settings_blocked_body), 3, 5) {
                onOpenPage(SettingsPage.BLOCKED)
            }
            Entry(Icons.Rounded.Shield, R.string.settings_privacy, stringResource(R.string.settings_privacy_body), 4, 5) {
                onOpenPage(SettingsPage.PRIVACY)
            }
        }
        if (opensLinks != null) {
            Group {
                val body = stringResource(if (opensLinks) R.string.links_on else R.string.links_off)
                Entry(Icons.Rounded.Link, R.string.links_title, body, 0, 1, onOpenLinkSettings)
            }
        }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.about_unofficial),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Group(entries: @Composable ColumnScope.() -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = entries)

/** One of [count] entries that are joined together. */
@Composable
private fun Entry(icon: ImageVector, @StringRes title: Int, body: String, index: Int, count: Int, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        supportingContent = { Text(body) },
        trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
    ) { Text(stringResource(title)) }
}

private fun Context.openLinkSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    try {
        startActivity(linkSettingsIntent())
    } catch (_: ActivityNotFoundException) {
        // Some phones only have it inside the app's own page.
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
}
