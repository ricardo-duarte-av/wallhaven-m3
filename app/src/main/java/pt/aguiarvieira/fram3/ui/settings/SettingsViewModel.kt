package pt.aguiarvieira.fram3.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.checkUsername
import pt.aguiarvieira.fram3.data.cleanUsername
import pt.aguiarvieira.fram3.ui.common.message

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
