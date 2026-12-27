package pt.aguiarvieira.fram3.ui.settings

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.AgeState
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.GridSize
import pt.aguiarvieira.fram3.data.ThemeMode
import pt.aguiarvieira.fram3.data.plusTags
import pt.aguiarvieira.fram3.ui.common.ChoiceChips
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.common.SwitchCard
import pt.aguiarvieira.fram3.ui.common.canHideAndAllowScreenshots
import pt.aguiarvieira.fram3.ui.filter.CategoryChips
import pt.aguiarvieira.fram3.ui.filter.ExcludedTags
import pt.aguiarvieira.fram3.ui.filter.PurityChips
import pt.aguiarvieira.fram3.ui.theme.hasPhoneColors

/** Google Play links to it too, so it has to stay there. */
private const val PRIVACY_POLICY = "https://ricardo-duarte-av.github.io/wallhaven-m3/privacy/"

/** The pages that the settings are divided over. */
enum class SettingsPage { ACCOUNT, DEFAULT_FILTERS, NOTIFICATIONS, APPEARANCE, LANGUAGE, STORAGE, BLOCKED, PRIVACY }

@Composable
internal fun settingsViewModel(container: AppContainer): SettingsViewModel = viewModel(
    factory = viewModelFactory {
        initializer {
            SettingsViewModel(container.api, container.apiKeyStore, container.filterDefaults, container.historySetting)
        }
    },
)

@Composable
fun SettingsPageScreen(container: AppContainer, page: SettingsPage, onOpenAccount: () -> Unit, onBack: () -> Unit) {
    val viewModel = settingsViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options: AppOptionsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AppOptionsViewModel(container.appSettings, container.imageCaches, container.subscriptionSchedule) {
                    container.fullImages.memoryCache
                }
            }
        },
    )
    when (page) {
        SettingsPage.ACCOUNT -> {
            val age by container.age.state.collectAsStateWithLifecycle(null)
            val scope = rememberCoroutineScope()
            AccountPage(
                state = state,
                age = age ?: return,
                onAnswerAge = { scope.launch { container.age.answer(it) } },
                onConnect = viewModel::connect,
                onSaveUsername = viewModel::saveUsername,
                onDisconnect = viewModel::disconnect,
                onBack = onBack,
            )
        }
        SettingsPage.DEFAULT_FILTERS ->
            DefaultFiltersPage(state, viewModel::saveDefaults, viewModel::copyFromAccount, onOpenAccount, onBack)
        SettingsPage.NOTIFICATIONS -> NotificationsScreen(options::save, onBack)
        SettingsPage.APPEARANCE -> AppearancePage(options::save, onBack)
        SettingsPage.LANGUAGE -> LanguageScreen(onBack)
        SettingsPage.STORAGE -> {
            val cacheSize by options.cacheSize.collectAsStateWithLifecycle()
            // Each time, as it grows while the user looks around.
            LaunchedEffect(options) { options.measureCache() }
            StoragePage(cacheSize, options::save, options::clearCache, onBack)
        }
        SettingsPage.BLOCKED -> BlockedScreen(container, onBack)
        SettingsPage.PRIVACY -> PrivacyPage(state.historyOn, viewModel::setHistory, options::save, onBack)
    }
}

/** [onBack] is null on the first page, which is reached through the navigation bar. */
@Composable
internal fun SettingsScaffold(
    @StringRes title: Int,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { ScreenTitle(stringResource(title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                content = content,
            )
        }
    }
}

@Composable
fun AccountPage(
    state: SettingsState,
    age: AgeState,
    /** Called with the date of birth. */
    onAnswerAge: (LocalDate) -> Unit,
    /** Called with the username and the key. */
    onConnect: (String, String) -> Unit,
    onSaveUsername: (String) -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit,
) = SettingsScaffold(R.string.settings_account, onBack) {
    StatusCard(state)
    if (state.hasKey) {
        if (state.username == null) NameForm(state, onSaveUsername)
        OutlinedButton(onClick = onDisconnect, Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.disconnect))
        }
    } else if (age == AgeState.TOO_YOUNG) {
        OptionCard(R.string.too_young, stringResource(R.string.too_young_body)) {}
    } else {
        // The name and the key to connect with once the age is known. Not saveable: see KeyForm.
        var waiting by remember { mutableStateOf<Pair<String, String>?>(null) }
        var asking by remember { mutableStateOf(false) }
        LaunchedEffect(age) {
            if (age == AgeState.OLD_ENOUGH) waiting?.let { (name, key) -> onConnect(name, key) }
            waiting = null
        }
        KeyForm(state, { name, key ->
            if (age == AgeState.OLD_ENOUGH) {
                onConnect(name, key)
            } else {
                waiting = name to key
                asking = true
            }
        })
        if (asking) {
            AgeDialog(
                onAnswer = {
                    asking = false
                    onAnswerAge(it)
                },
                onDismiss = { asking = false },
            )
        }
    }
}

@Composable
fun DefaultFiltersPage(
    state: SettingsState,
    onChange: (FilterDefaults) -> Unit,
    onCopyFromAccount: () -> Unit,
    onOpenAccount: () -> Unit,
    onBack: () -> Unit,
) = SettingsScaffold(R.string.defaults_title, onBack) {
    val defaults = state.defaults
    Text(stringResource(R.string.defaults_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Section(R.string.filter_purity) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PurityChips(defaults.purities, state.hasKey, { onChange(defaults.copy(purities = it)) }, onOpenAccount)
        }
    }
    Section(R.string.filter_categories) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryChips(defaults.categories) { onChange(defaults.copy(categories = it)) }
        }
    }
    var excludeText by rememberSaveable { mutableStateOf("") }
    Section(R.string.filter_exclude) {
        ExcludedTags(
            excluded = defaults.excluded,
            text = excludeText,
            onTextChange = { excludeText = it },
            onAdd = {
                onChange(defaults.copy(excluded = defaults.excluded.plusTags(excludeText)))
                excludeText = ""
            },
            onRemove = { onChange(defaults.copy(excluded = defaults.excluded - it)) },
        )
    }
    if (state.hasKey) Column { CopyFromAccount(state, onCopyFromAccount) }
}

/** This and the next two show the settings in [LocalAppSettings]. */
@Composable
fun AppearancePage(onChange: (AppSettings) -> Unit, onBack: () -> Unit) =
    SettingsScaffold(R.string.settings_appearance, onBack) {
        val settings = LocalAppSettings.current
        OptionCard(R.string.theme_title, stringResource(R.string.theme_body)) {
            ChoiceChips(ThemeMode.entries, settings.theme, { stringResource(it.label) }) {
                onChange(settings.copy(theme = it))
            }
        }
        SwitchCard(
            title = stringResource(R.string.theme_black),
            body = stringResource(R.string.theme_black_body),
            on = settings.pureBlack,
            onChange = { onChange(settings.copy(pureBlack = it)) },
        )
        if (hasPhoneColors) {
            SwitchCard(
                title = stringResource(R.string.theme_phone_colors),
                body = stringResource(R.string.theme_phone_colors_body),
                on = settings.phoneColors,
                onChange = { onChange(settings.copy(phoneColors = it)) },
            )
        }
        SwitchCard(
            title = stringResource(R.string.theme_image_colors),
            body = stringResource(R.string.theme_image_colors_body),
            on = settings.imageColors,
            onChange = { onChange(settings.copy(imageColors = it)) },
        )
        OptionCard(R.string.grid_title, stringResource(R.string.grid_body)) {
            ChoiceChips(GridSize.entries, settings.gridSize, { stringResource(it.label) }) {
                onChange(settings.copy(gridSize = it))
            }
        }
    }

@Composable
fun StoragePage(cacheSize: Long?, onChange: (AppSettings) -> Unit, onClearCache: () -> Unit, onBack: () -> Unit) =
    SettingsScaffold(R.string.settings_storage, onBack) {
        val settings = LocalAppSettings.current
        SwitchCard(
            title = stringResource(R.string.data_saver),
            body = stringResource(R.string.data_saver_body),
            on = settings.dataSaver,
            onChange = { onChange(settings.copy(dataSaver = it)) },
        )
        val used = cacheSize?.let { Formatter.formatShortFileSize(LocalContext.current, it) }
        OptionCard(
            title = R.string.cache_title,
            body = if (used == null) stringResource(R.string.cache_body) else stringResource(R.string.cache_body_used, used),
        ) {
            Text(stringResource(R.string.cache_limit), style = MaterialTheme.typography.titleSmallEmphasized)
            ChoiceChips(CACHE_MEGABYTES, settings.cacheMegabytes, { cacheLabel(it) }) {
                onChange(settings.copy(cacheMegabytes = it))
            }
            FilledTonalButton(onClick = onClearCache, enabled = cacheSize != 0L) {
                Text(stringResource(R.string.cache_clear))
            }
        }
    }

@Composable
fun PrivacyPage(
    historyOn: Boolean,
    onHistoryChange: (Boolean) -> Unit,
    onChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
) = SettingsScaffold(R.string.settings_privacy, onBack) {
    val settings = LocalAppSettings.current
    SwitchCard(
        title = stringResource(R.string.history_setting),
        body = stringResource(R.string.history_setting_body),
        on = historyOn,
        onChange = onHistoryChange,
    )
    SwitchCard(
        title = stringResource(R.string.hide_nsfw),
        body = stringResource(
            if (canHideAndAllowScreenshots) R.string.hide_nsfw_body else R.string.hide_nsfw_body_no_screenshots,
        ),
        on = settings.hideNsfwInRecents,
        onChange = { onChange(settings.copy(hideNsfwInRecents = it)) },
    )
    val uriHandler = LocalUriHandler.current
    OptionCard(R.string.privacy_policy, stringResource(R.string.privacy_policy_body)) {
        FilledTonalButton(onClick = { uriHandler.openUri(PRIVACY_POLICY) }) {
            Text(stringResource(R.string.privacy_policy_read))
        }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        content()
    }
}

@Composable
internal fun OptionCard(@StringRes title: Int, body: String, content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleLargeEmphasized)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

private val CACHE_MEGABYTES = listOf(250, 500, 1000, 2000)

@Composable
private fun cacheLabel(megabytes: Int): String = if (megabytes < 1000) {
    stringResource(R.string.megabytes, megabytes)
} else {
    stringResource(R.string.gigabytes, megabytes / 1000)
}

private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.PHONE -> R.string.theme_phone
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

private val GridSize.label: Int
    get() = when (this) {
        GridSize.SMALL -> R.string.grid_small
        GridSize.MEDIUM -> R.string.grid_medium
        GridSize.LARGE -> R.string.grid_large
    }
