package pt.aguiarvieira.fram3.ui.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.data.checkUsername
import pt.aguiarvieira.fram3.data.cleanUsername
import pt.aguiarvieira.fram3.ui.common.message

data class CollectionsState(
    val hasKey: Boolean = false,
    val loading: Boolean = true,
    val error: ApiError? = null,
    val collections: List<WallhavenCollection> = emptyList(),
    /** Set while the user is asked for their name, needed to open this: older versions saved a key without one. */
    val nameNeededFor: WallhavenCollection? = null,
    val checkingName: Boolean = false,
    /** A string resource. */
    val nameError: Int? = null,
)

data class OpenCollection(val username: String, val collection: WallhavenCollection)

/** The collections of [username], or those of the API key's owner if null. */
class CollectionsViewModel(
    private val username: String?,
    private val api: WallhavenApi,
    private val apiKeyStore: ApiKeyStore,
) : ViewModel() {
    private val _state = MutableStateFlow(CollectionsState())
    val state: StateFlow<CollectionsState> = _state.asStateFlow()

    private val _opens = Channel<OpenCollection>(Channel.BUFFERED)

    /** Collections to go to, once each. */
    val opens = _opens.receiveAsFlow()

    private var loading: Job? = null

    init {
        viewModelScope.launch {
            apiKeyStore.apiKey.collect { key ->
                // Another key may be another account.
                _state.value = CollectionsState(hasKey = key != null)
                load()
            }
        }
    }

    fun load() {
        loading?.cancel()
        if (username == null && !_state.value.hasKey) {
            _state.update { it.copy(loading = false) }
            return
        }
        loading = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val collections = api.collections(username)
                _state.update { it.copy(loading = false, collections = collections) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    fun open(collection: WallhavenCollection) {
        viewModelScope.launch {
            val name = username ?: apiKeyStore.username.first()
            if (name != null) {
                _opens.send(OpenCollection(name, collection))
            } else {
                _state.update { it.copy(nameNeededFor = collection, nameError = null) }
            }
        }
    }

    fun cancelName() = _state.update { it.copy(nameNeededFor = null, nameError = null) }

    fun submitName(input: String) {
        val name = cleanUsername(input)
        val collection = _state.value.nameNeededFor
        if (name.isEmpty() || collection == null || _state.value.checkingName) return
        viewModelScope.launch {
            _state.update { it.copy(checkingName = true, nameError = null) }
            val error = try {
                api.checkUsername(name).message
            } catch (e: ApiException) {
                e.error.message
            }
            if (error != null) {
                _state.update { it.copy(checkingName = false, nameError = error) }
                return@launch
            }
            apiKeyStore.saveUsername(name)
            _state.update { it.copy(checkingName = false, nameNeededFor = null) }
            _opens.send(OpenCollection(name, collection))
        }
    }
}
