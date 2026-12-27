package pt.aguiarvieira.fram3.ui.feed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.LastResultsStore
import pt.aguiarvieira.fram3.data.ResultsCopy
import pt.aguiarvieira.fram3.data.SearchPagingSource
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.available
import pt.aguiarvieira.fram3.ui.common.cachedWithout

class FeedViewModel(
    private val savedState: SavedStateHandle,
    initialParams: SearchParams,
    private val api: WallhavenApi,
    private val apiKeyStore: ApiKeyStore,
    /** Null keeps the initial filters whatever the defaults are, as for a subscription. */
    filterDefaults: FilterDefaultsStore?,
    private val lastResults: LastResultsStore,
    /** Turned on besides the defaults, so an uploader's page includes the wallpaper it was opened from. */
    private val alsoShow: FilterDefaults? = null,
    /** Wallpapers to leave out. */
    private val hiddenIds: Flow<Set<String>> = flowOf(emptySet()),
) : ViewModel() {

    private val savedParams = savedState.getStateFlow(PARAMS, Json.encodeToString(initialParams))

    val params: StateFlow<SearchParams> = savedParams
        .map { Json.decodeFromString<SearchParams>(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Json.decodeFromString(savedParams.value))

    /** The defaults that [params] started from, or null until they have been read. */
    private val appliedDefaults = savedState.getStateFlow<String?>(DEFAULTS, null)

    init {
        if (filterDefaults == null) savedState[DEFAULTS] = ""
        // Also runs when the defaults change in Settings; open lists then follow.
        viewModelScope.launch {
            filterDefaults?.defaults?.collect { defaults ->
                val encoded = Json.encodeToString(defaults)
                if (encoded != appliedDefaults.value) {
                    val old = appliedDefaults.value?.let { Json.decodeFromString<FilterDefaults>(it) }
                    val params = Json.decodeFromString<SearchParams>(savedParams.value)
                    update(
                        params.copy(
                            purities = defaults.purities + alsoShow?.purities.orEmpty(),
                            categories = defaults.categories + alsoShow?.categories.orEmpty(),
                            // Tags left out of only this list stay so.
                            excluded = (defaults.excluded + (params.excluded - old?.excluded.orEmpty().toSet()))
                                .distinctBy { it.lowercase() },
                        ),
                    )
                    savedState[DEFAULTS] = encoded
                }
            }
        }
    }

    val hasKey: StateFlow<Boolean> = apiKeyStore.apiKey
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _offline = MutableStateFlow(emptyMap<Sorting, Long>())

    /** The Explore feeds that show earlier results for lack of a connection, and when those were saved. */
    val offline: StateFlow<Map<Sorting, Long>> = _offline.asStateFlow()

    private val feeds = mutableMapOf<Sorting?, Flow<PagingData<Wallpaper>>>()

    /** The results for the current filters, sorted by [sorting] or, if null, as the filters say. */
    fun feed(sorting: Sorting? = null): Flow<PagingData<Wallpaper>> = feeds.getOrPut(sorting) {
        // Waiting for the defaults avoids loading a list that is replaced a moment later.
        val feedParams = combine(savedParams, appliedDefaults) { params, applied -> params.takeIf { applied != null } }
            .filterNotNull()
            .map { Json.decodeFromString<SearchParams>(it) }
            .map { if (sorting == null) it else it.sortedBy(sorting) }
            .distinctUntilChanged()
        // A new or removed key changes what Wallhaven returns, so it starts the list again.
        combine(feedParams, apiKeyStore.apiKey) { params, key -> params to (key != null) }
            .flatMapLatest { (params, hasKey) ->
                // Without its key, what the key gave access to must not come back.
                val shown = params.copy(purities = params.purities.available(hasKey))
                val copy = sorting?.let { ResultsCopy(lastResults, it.name, shown) { savedAt -> setOffline(it, savedAt) } }
                Pager(PagingConfig(pageSize = 24, initialLoadSize = 24, enablePlaceholders = false)) {
                    SearchPagingSource(api, params, copy)
                }.flow
            }
            .cachedWithout(hiddenIds, viewModelScope)
    }

    private fun setOffline(sorting: Sorting, savedAt: Long?) =
        _offline.update { if (savedAt == null) it - sorting else it + (sorting to savedAt) }

    // The period only matters to the top list; changing it must not reload the other tabs.
    private fun SearchParams.sortedBy(sorting: Sorting) = copy(
        sorting = sorting,
        topRange = if (sorting == Sorting.TOPLIST) topRange else SearchParams().topRange,
    )

    fun update(params: SearchParams) {
        savedState[PARAMS] = Json.encodeToString(params)
    }

    private companion object {
        const val PARAMS = "params"
        const val DEFAULTS = "defaults"
    }
}
