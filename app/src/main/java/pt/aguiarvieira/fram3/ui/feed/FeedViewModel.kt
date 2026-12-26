package pt.aguiarvieira.fram3.ui.feed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.SearchPagingSource
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper

class FeedViewModel(
    private val savedState: SavedStateHandle,
    initialParams: SearchParams,
    api: WallhavenApi,
    apiKeyStore: ApiKeyStore,
) : ViewModel() {

    private val savedParams = savedState.getStateFlow(PARAMS, Json.encodeToString(initialParams))

    val params: StateFlow<SearchParams> = savedParams
        .map { Json.decodeFromString<SearchParams>(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Json.decodeFromString(savedParams.value))

    val hasKey: StateFlow<Boolean> = apiKeyStore.apiKey
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // A new or removed key changes what Wallhaven returns, so it starts the list again.
    val wallpapers: Flow<PagingData<Wallpaper>> = combine(params, apiKeyStore.apiKey) { params, _ -> params }
        .flatMapLatest { params ->
            Pager(PagingConfig(pageSize = 24, initialLoadSize = 24, enablePlaceholders = false)) {
                SearchPagingSource(api, params)
            }.flow
        }
        .cachedIn(viewModelScope)

    fun update(params: SearchParams) {
        savedState[PARAMS] = Json.encodeToString(params)
    }

    private companion object {
        const val PARAMS = "params"
    }
}
