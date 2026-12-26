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
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.ui.common.message

data class CollectionsState(
    val hasKey: Boolean = false,
    val loading: Boolean = true,
    val error: ApiError? = null,
    val collections: List<WallhavenCollection> = emptyList(),
    /** Set while the user is asked for their name, which is needed to open this collection. */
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
        val name = input.trim().removePrefix("@")
        val collection = _state.value.nameNeededFor
        if (name.isEmpty() || collection == null || _state.value.checkingName) return
        viewModelScope.launch {
            _state.update { it.copy(checkingName = true, nameError = null) }
            val error = try {
                if (ownsCollections(name)) null else R.string.username_not_yours
            } catch (e: ApiException) {
                if (e.error == ApiError.NOT_FOUND) R.string.username_unknown else e.error.message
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

    /**
     * Wallhaven doesn't say whose key it is, and shows another user's name with these collections as
     * empty instead of refusing it. So the name must lead to something that is known to be there.
     */
    private suspend fun ownsCollections(name: String): Boolean {
        val listed = api.collections(name).mapTo(mutableSetOf()) { it.id }
        val own = _state.value.collections
        val public = own.filter { it.isPublic }
        val filled = own.firstOrNull { it.count > 0 }
        return when {
            public.isNotEmpty() -> public.any { it.id in listed }
            filled != null -> {
                val everything = SearchParams(
                    purities = Purity.entries.toSet(),
                    collection = CollectionRef(name, filled.id),
                )
                api.search(everything, page = 1, seed = null).data.isNotEmpty()
            }
            // Nothing to compare with, and nothing to see either.
            else -> true
        }
    }
}
