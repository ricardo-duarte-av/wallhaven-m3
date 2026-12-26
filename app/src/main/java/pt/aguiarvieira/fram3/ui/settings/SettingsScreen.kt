package pt.aguiarvieira.fram3.ui.settings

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
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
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
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.filter.CategoryChips
import pt.aguiarvieira.fram3.ui.filter.PurityChips

private const val KEY_PAGE = "https://wallhaven.cc/settings/account"

/** [error] is a string resource. */
data class SettingsState(
    val hasKey: Boolean = false,
    val checking: Boolean = false,
    val error: Int? = null,
    val defaults: FilterDefaults = FilterDefaults(),
)

class SettingsViewModel(
    private val api: WallhavenApi,
    private val apiKeyStore: ApiKeyStore,
    private val filterDefaults: FilterDefaultsStore,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            apiKeyStore.apiKey.collect { key -> _state.update { it.copy(hasKey = key != null) } }
        }
        viewModelScope.launch {
            filterDefaults.defaults.collect { defaults -> _state.update { it.copy(defaults = defaults) } }
        }
    }

    fun saveDefaults(defaults: FilterDefaults) {
        // Shown at once; the store then reports the same value.
        _state.update { it.copy(defaults = defaults) }
        viewModelScope.launch { filterDefaults.save(defaults) }
    }

    fun connect(input: String) {
        val key = input.trim()
        // Header values must be plain ASCII, and Wallhaven's keys are letters and digits.
        if (key.isEmpty() || !key.all { it in '!'..'~' }) {
            _state.update { it.copy(error = R.string.key_invalid) }
            return
        }
        if (_state.value.checking) return
        viewModelScope.launch {
            _state.update { it.copy(checking = true, error = null) }
            val error = try {
                if (api.isKeyValid(key)) {
                    apiKeyStore.save(key)
                    null
                } else {
                    R.string.key_invalid
                }
            } catch (e: ApiException) {
                e.error.message
            }
            _state.update { it.copy(checking = false, error = error) }
        }
    }

    fun disconnect() {
        viewModelScope.launch { apiKeyStore.clear() }
    }
}

@Composable
fun SettingsScreen(container: AppContainer) {
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SettingsViewModel(container.api, container.apiKeyStore, container.filterDefaults) }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsContent(state, viewModel::connect, viewModel::disconnect, viewModel::saveDefaults)
}

@Composable
fun SettingsContent(
    state: SettingsState,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onDefaultsChange: (FilterDefaults) -> Unit,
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
            StatusCard(state.hasKey, Modifier.widthIn(max = 640.dp))
            if (state.hasKey) {
                OutlinedButton(onClick = onDisconnect) { Text(stringResource(R.string.disconnect)) }
            } else {
                KeyForm(state, onConnect, Modifier.widthIn(max = 640.dp))
            }
            DefaultFilters(state, onDefaultsChange, Modifier.widthIn(max = 640.dp))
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
private fun DefaultFilters(
    state: SettingsState,
    onChange: (FilterDefaults) -> Unit,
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
        }
    }
}

@Composable
private fun StatusCard(hasKey: Boolean, modifier: Modifier = Modifier) {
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
                    stringResource(if (hasKey) R.string.account_connected_title else R.string.account_guest_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(stringResource(if (hasKey) R.string.account_connected_body else R.string.account_guest_body))
            }
        }
    }
}

@Composable
private fun KeyForm(state: SettingsState, onConnect: (String) -> Unit, modifier: Modifier = Modifier) {
    // Deliberately not rememberSaveable: the key must not end up in saved instance state.
    var key by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.api_key)) },
            supportingText = { Text(stringResource(state.error ?: R.string.api_key_help)) },
            isError = state.error != null,
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConnect(key) }),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onConnect(key) }, enabled = key.isNotBlank() && !state.checking) {
                Text(stringResource(R.string.connect))
            }
            TextButton(onClick = { uriHandler.openUri(KEY_PAGE) }) { Text(stringResource(R.string.get_api_key)) }
            if (state.checking) LoadingIndicator(Modifier.size(32.dp))
        }
    }
}
