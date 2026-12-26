package pt.aguiarvieira.fram3.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.BuildConfig
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.checkUsername
import pt.aguiarvieira.fram3.data.cleanUsername
import pt.aguiarvieira.fram3.data.linkSettingsIntent
import pt.aguiarvieira.fram3.data.opensWallhavenLinks
import pt.aguiarvieira.fram3.data.plusTags
import pt.aguiarvieira.fram3.ui.common.SwitchCard
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.filter.CategoryChips
import pt.aguiarvieira.fram3.ui.filter.ExcludedTags
import pt.aguiarvieira.fram3.ui.filter.PurityChips

private const val KEY_PAGE = "https://wallhaven.cc/settings/account"

/** The errors are string resources, each shown at its own field. */
data class SettingsState(
    val hasKey: Boolean = false,
    /** Null with a key saved before the app asked for the name. */
    val username: String? = null,
    val checking: Boolean = false,
    val keyError: Int? = null,
    val nameError: Int? = null,
    val defaults: FilterDefaults = FilterDefaults(),
    val copying: Boolean = false,
    /** How copying the account's filters went, as a string resource. */
    val copyResult: Int? = null,
    /** Whether viewed wallpapers are remembered. */
    val historyOn: Boolean = true,
)

class SettingsViewModel(
    private val api: WallhavenApi,
    private val apiKeyStore: ApiKeyStore,
    private val filterDefaults: FilterDefaultsStore,
    private val historySetting: HistorySetting,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            apiKeyStore.apiKey.collect { key -> _state.update { it.copy(hasKey = key != null) } }
        }
        viewModelScope.launch {
            apiKeyStore.username.collect { name -> _state.update { it.copy(username = name) } }
        }
        viewModelScope.launch {
            filterDefaults.defaults.collect { defaults -> _state.update { it.copy(defaults = defaults) } }
        }
        viewModelScope.launch {
            historySetting.on.collect { on -> _state.update { it.copy(historyOn = on) } }
        }
    }

    fun setHistory(on: Boolean) {
        viewModelScope.launch { historySetting.save(on) }
    }

    fun saveDefaults(defaults: FilterDefaults) {
        // Shown at once; the store then reports the same value.
        _state.update { it.copy(defaults = defaults, copyResult = null) }
        viewModelScope.launch { filterDefaults.save(defaults) }
    }

    /** Takes over the filters set on wallhaven.cc. */
    fun copyFromAccount() {
        if (_state.value.copying) return
        viewModelScope.launch {
            _state.update { it.copy(copying = true, copyResult = null) }
            val result = try {
                val account = api.settings()
                saveDefaults(_state.value.defaults.with(account))
                R.string.defaults_copied
            } catch (e: ApiException) {
                e.error.message
            }
            _state.update { it.copy(copying = false, copyResult = result) }
        }
    }

    /** Saves the key and its owner's name, but only once Wallhaven has confirmed both. */
    fun connect(username: String, input: String) {
        val key = input.trim()
        // Header values must be plain ASCII, and Wallhaven's keys are letters and digits.
        if (key.isEmpty() || !key.all { it in '!'..'~' }) {
            _state.update { it.copy(keyError = R.string.key_invalid) }
            return
        }
        check {
            if (!api.isKeyValid(key)) {
                Errors(key = R.string.key_invalid)
            } else {
                val name = cleanUsername(username)
                val error = api.withKey(key).checkUsername(name).message
                if (error == null) apiKeyStore.save(key, name)
                Errors(name = error)
            }
        }
    }

    /** For a key saved before the app asked for the name. */
    fun saveUsername(username: String) = check {
        val name = cleanUsername(username)
        val error = api.checkUsername(name).message
        if (error == null) apiKeyStore.saveUsername(name)
        Errors(name = error)
    }

    private class Errors(val key: Int? = null, val name: Int? = null)

    private fun check(block: suspend () -> Errors) {
        if (_state.value.checking) return
        viewModelScope.launch {
            _state.update { it.copy(checking = true, keyError = null, nameError = null) }
            val errors = try {
                block()
            } catch (e: ApiException) {
                Errors(key = e.error.message)
            }
            _state.update { it.copy(checking = false, keyError = errors.key, nameError = errors.name) }
        }
    }

    fun disconnect() {
        viewModelScope.launch { apiKeyStore.clear() }
    }
}

@Composable
fun SettingsScreen(container: AppContainer, onOpenAutoWallpaper: () -> Unit) {
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SettingsViewModel(container.api, container.apiKeyStore, container.filterDefaults, container.historySetting)
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options: AppOptionsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AppOptionsViewModel(container.appSettings, container.imageCaches) { container.fullImages.memoryCache }
            }
        },
    )
    val cacheSize by options.cacheSize.collectAsStateWithLifecycle()
    // Each time, as it grows while the user looks around.
    LaunchedEffect(options) { options.measureCache() }
    val context = LocalContext.current
    var opensLinks by remember { mutableStateOf(context.opensWallhavenLinks()) }
    LifecycleResumeEffect(context) {
        // The user may be coming back from changing it.
        opensLinks = context.opensWallhavenLinks()
        onPauseOrDispose {}
    }
    SettingsContent(
        state = state,
        onConnect = viewModel::connect,
        onSaveUsername = viewModel::saveUsername,
        onDisconnect = viewModel::disconnect,
        onDefaultsChange = viewModel::saveDefaults,
        onCopyFromAccount = viewModel::copyFromAccount,
        onHistoryChange = viewModel::setHistory,
        onOpenAutoWallpaper = onOpenAutoWallpaper,
        opensLinks = opensLinks,
        onOpenLinkSettings = { context.openLinkSettings() },
    ) { AppOptions(cacheSize, options::save, options::clearCache, Modifier.widthIn(max = 640.dp)) }
}

@Composable
fun SettingsContent(
    state: SettingsState,
    /** Called with the username and the key. */
    onConnect: (String, String) -> Unit,
    onSaveUsername: (String) -> Unit,
    onDisconnect: () -> Unit,
    onDefaultsChange: (FilterDefaults) -> Unit,
    onCopyFromAccount: () -> Unit,
    onHistoryChange: (Boolean) -> Unit,
    onOpenAutoWallpaper: () -> Unit,
    /** Whether Wallhaven links open in the app, or null where Android has no such setting. */
    opensLinks: Boolean?,
    onOpenLinkSettings: () -> Unit,
    appOptions: @Composable () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.tab_settings)) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatusCard(state, Modifier.widthIn(max = 640.dp))
            if (state.hasKey) {
                if (state.username == null) NameForm(state, onSaveUsername, Modifier.widthIn(max = 640.dp))
                OutlinedButton(onClick = onDisconnect) { Text(stringResource(R.string.disconnect)) }
            } else {
                KeyForm(state, onConnect, Modifier.widthIn(max = 640.dp))
            }
            LinkCard(
                title = stringResource(R.string.auto_title),
                body = stringResource(R.string.auto_body),
                onClick = onOpenAutoWallpaper,
                modifier = Modifier.widthIn(max = 640.dp),
            )
            DefaultFilters(state, onDefaultsChange, onCopyFromAccount, Modifier.widthIn(max = 640.dp))
            appOptions()
            HistorySwitch(state.historyOn, onHistoryChange, Modifier.widthIn(max = 640.dp))
            if (opensLinks != null) WallhavenLinksCard(opensLinks, onOpenLinkSettings, Modifier.widthIn(max = 640.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
}

@Composable
fun DefaultFilters(
    state: SettingsState,
    onChange: (FilterDefaults) -> Unit,
    onCopyFromAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaults = state.defaults
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.defaults_title), style = MaterialTheme.typography.titleLargeEmphasized)
            Text(stringResource(R.string.defaults_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.filter_purity), style = MaterialTheme.typography.titleSmallEmphasized)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // The API key field is on this same screen, so there is nowhere to send the user.
                PurityChips(defaults.purities, state.hasKey, { onChange(defaults.copy(purities = it)) }, onOpenAccount = {})
            }
            Text(stringResource(R.string.filter_categories), style = MaterialTheme.typography.titleSmallEmphasized)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryChips(defaults.categories) { onChange(defaults.copy(categories = it)) }
            }
            var excludeText by rememberSaveable { mutableStateOf("") }
            Text(stringResource(R.string.filter_exclude), style = MaterialTheme.typography.titleSmallEmphasized)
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
            if (state.hasKey) CopyFromAccount(state, onCopyFromAccount)
        }
    }
}

@Composable
fun HistorySwitch(on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) = SwitchCard(
    title = stringResource(R.string.history_setting),
    body = stringResource(R.string.history_setting_body),
    on = on,
    onChange = onChange,
    modifier = modifier,
)

@Composable
fun WallhavenLinksCard(on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) = LinkCard(
    title = stringResource(R.string.links_title),
    body = stringResource(if (on) R.string.links_on else R.string.links_off),
    onClick = onClick,
    modifier = modifier,
)

private fun Context.openLinkSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    try {
        startActivity(linkSettingsIntent())
    } catch (_: ActivityNotFoundException) {
        // Some phones only have it inside the app's own page.
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
}

/** Leads to another page. */
@Composable
private fun LinkCard(title: String, body: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLargeEmphasized)
                Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CopyFromAccount(state: SettingsState, onCopy: () -> Unit) {
    Row(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(onClick = onCopy, enabled = !state.copying) { Text(stringResource(R.string.defaults_copy)) }
        if (state.copying) LoadingIndicator(Modifier.size(32.dp))
    }
    Text(
        stringResource(state.copyResult ?: R.string.defaults_copy_help),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StatusCard(state: SettingsState, modifier: Modifier = Modifier) {
    val hasKey = state.hasKey
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (hasKey) colors.primaryContainer else colors.secondaryContainer,
    ) {
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(if (hasKey) colors.primary else colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (hasKey) Icons.Rounded.Key else Icons.Rounded.Person,
                    null,
                    tint = if (hasKey) colors.onPrimary else colors.onSecondary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when {
                        !hasKey -> stringResource(R.string.account_guest_title)
                        state.username == null -> stringResource(R.string.account_connected_title)
                        else -> stringResource(R.string.account_connected_as, state.username)
                    },
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(stringResource(if (hasKey) R.string.account_connected_body else R.string.account_guest_body))
            }
        }
    }
}

@Composable
private fun KeyForm(state: SettingsState, onConnect: (String, String) -> Unit, modifier: Modifier = Modifier) {
    // Deliberately not rememberSaveable: the key must not end up in saved instance state.
    var key by remember { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val ready = key.isNotBlank() && name.isNotBlank() && !state.checking
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        UsernameField(name, { name = it }, state.nameError, ImeAction.Next)
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.api_key)) },
            supportingText = { Text(stringResource(state.keyError ?: R.string.api_key_help)) },
            isError = state.keyError != null,
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ready) onConnect(name, key) }),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onConnect(name, key) }, enabled = ready) {
                Text(stringResource(R.string.connect))
            }
            TextButton(onClick = { uriHandler.openUri(KEY_PAGE) }) { Text(stringResource(R.string.get_api_key)) }
            if (state.checking) LoadingIndicator(Modifier.size(32.dp))
        }
    }
}

/** Asks for the one thing missing next to a key saved by an older version. */
@Composable
private fun NameForm(state: SettingsState, onSave: (String) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    val ready = name.isNotBlank() && !state.checking
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Being offline or over the limit is reported as a key error, and there is no key field here.
        val error = state.nameError ?: state.keyError
        UsernameField(name, { name = it }, error, ImeAction.Done, onDone = { if (ready) onSave(name) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onSave(name) }, enabled = ready) { Text(stringResource(R.string.save)) }
            if (state.checking) LoadingIndicator(Modifier.size(32.dp))
        }
    }
}

@Composable
private fun UsernameField(
    name: String,
    onChange: (String) -> Unit,
    @StringRes error: Int?,
    imeAction: ImeAction,
    onDone: () -> Unit = {},
) {
    OutlinedTextField(
        value = name,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.username)) },
        supportingText = { Text(stringResource(error ?: R.string.username_help)) },
        isError = error != null,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}
