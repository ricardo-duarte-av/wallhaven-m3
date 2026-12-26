package pt.aguiarvieira.fram3.ui.auto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.AutoSettings
import pt.aguiarvieira.fram3.data.AutoSource
import pt.aguiarvieira.fram3.data.AutoStatus
import pt.aguiarvieira.fram3.data.AutoWallpaper
import pt.aguiarvieira.fram3.data.AutoWallpaperSchedule
import pt.aguiarvieira.fram3.data.AutoWallpaperStore
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.SearchesStore
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.WallhavenApi

data class AutoWallpaperState(
    /** Null until they are read. */
    val settings: AutoSettings? = null,
    val status: AutoStatus = AutoStatus(),
    val changing: Boolean = false,
    val hasKey: Boolean = false,
    val searches: List<AutoSource.Search> = emptyList(),
    val collections: List<AutoSource.Collection> = emptyList(),
    val collectionsError: ApiError? = null,
) {
    /** What can be chosen. The chosen one stays, also once its search or collection is gone. */
    val sources: List<AutoSource>
        get() {
            val basic = listOf(
                AutoSource.Favorites,
                AutoSource.Explore(Sorting.HOT),
                AutoSource.Explore(Sorting.TOPLIST),
            )
            return (basic + searches + collections + listOfNotNull(settings?.source)).distinct()
        }
}

class AutoWallpaperViewModel(
    private val store: AutoWallpaperStore,
    private val schedule: AutoWallpaperSchedule,
    private val autoWallpaper: AutoWallpaper,
    searches: SearchesStore,
    private val api: WallhavenApi,
    apiKeyStore: ApiKeyStore,
) : ViewModel() {
    private val _state = MutableStateFlow(AutoWallpaperState())
    val state: StateFlow<AutoWallpaperState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Only this screen changes them, so there is nothing to follow.
            val settings = store.settings.first()
            _state.update { it.copy(settings = settings) }
        }
        viewModelScope.launch { store.status.collect { status -> _state.update { it.copy(status = status) } } }
        viewModelScope.launch {
            searches.saved.collect { saved ->
                _state.update { it.copy(searches = saved.map { search -> AutoSource.Search(search) }) }
            }
        }
        viewModelScope.launch {
            combine(apiKeyStore.apiKey, apiKeyStore.username) { key, name -> (key != null) to name }
                .collectLatest { (hasKey, name) ->
                    _state.update { it.copy(hasKey = hasKey, collections = emptyList(), collectionsError = null) }
                    if (hasKey && name != null) loadCollections(name)
                }
        }
    }

    private suspend fun loadCollections(username: String) {
        try {
            val collections = api.collections(null).map { AutoSource.Collection(CollectionRef(username, it.id), it.label) }
            _state.update { it.copy(collections = collections) }
        } catch (e: ApiException) {
            _state.update { it.copy(collectionsError = e.error) }
        }
    }

    fun save(settings: AutoSettings) {
        val before = _state.value.settings
        _state.update { it.copy(settings = settings) }
        viewModelScope.launch {
            store.save(settings)
            // While it is off there is nothing to reschedule.
            if (settings.on || before?.on == true) schedule.update(settings)
        }
    }

    fun changeNow() {
        if (_state.value.changing) return
        _state.update { it.copy(changing = true) }
        viewModelScope.launch {
            try {
                autoWallpaper.change()
            } finally {
                _state.update { it.copy(changing = false) }
            }
        }
    }
}
