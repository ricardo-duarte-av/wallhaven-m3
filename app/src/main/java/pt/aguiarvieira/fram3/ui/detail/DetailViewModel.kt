package pt.aguiarvieira.fram3.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.BlocksStore
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.SharedImage
import pt.aguiarvieira.fram3.data.SimilarWallpapers
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.ui.common.WallpaperCommands
import pt.aguiarvieira.fram3.ui.common.cachedWithout

sealed interface DetailState {
    data object Loading : DetailState

    /**
     * [complete] is false while only what the list knew is there, without uploader and tags.
     * [error] says why the rest is missing.
     */
    data class Loaded(
        val wallpaper: Wallpaper,
        val complete: Boolean = true,
        val error: ApiError? = null,
    ) : DetailState

    data class Failed(val error: ApiError) : DetailState
}

class DetailViewModel(
    private val id: String,
    private val api: WallhavenApi,
    apiKeyStore: ApiKeyStore,
    private val actions: WallpaperActions,
    favorites: FavoritesStore,
    similarWallpapers: SimilarWallpapers,
    private val blocks: BlocksStore,
    private val preview: Wallpaper?,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val commands = WallpaperCommands(actions, favorites, viewModelScope)
    val favoriteIds = commands.favoriteIds

    /** String resources to show once. */
    val messages = commands.messages

    private val _sharing = MutableStateFlow(false)

    /** True while the full image is being fetched for another app. */
    val sharing: StateFlow<Boolean> = _sharing.asStateFlow()

    private val _shares = Channel<SharedImage>(Channel.BUFFERED)

    /** Images ready to hand to the share sheet, once each. */
    val shares = _shares.receiveAsFlow()

    private var loading: Job? = null

    /** Nothing is loaded before someone collects this, as it takes several requests. */
    val similar: Flow<PagingData<Wallpaper>> = state
        .mapNotNull { state -> (state as? DetailState.Loaded)?.wallpaper?.takeIf { it.tags.isNotEmpty() } }
        // A favorite may already have its tags before the rest is loaded.
        .distinctUntilChangedBy { it.id }
        .flatMapLatest { wallpaper ->
            Pager(PagingConfig(pageSize = 24, enablePlaceholders = false)) { similarWallpapers.pages(wallpaper) }.flow
        }
        .cachedWithout(blocks.hiddenIds, viewModelScope)

    /** See [BlocksStore.hiddenBy]. */
    val hiddenBy: StateFlow<String?> = blocks.hiddenBy(id).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Loads now, and again if a key is added while an "account needed" message is showing.
        viewModelScope.launch {
            apiKeyStore.apiKey.collect { if ((_state.value as? DetailState.Loaded)?.complete != true) load() }
        }
    }

    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            _state.value = initialState()
            _state.value = try {
                DetailState.Loaded(api.wallpaper(id).also { blocks.recognize(it) })
            } catch (e: ApiException) {
                if (preview != null) {
                    DetailState.Loaded(preview, complete = false, error = e.error)
                } else {
                    DetailState.Failed(e.error)
                }
            }
        }
    }

    fun share() {
        val wallpaper = loadedWallpaper() ?: return
        if (_sharing.value) return
        viewModelScope.launch {
            _sharing.value = true
            try {
                _shares.send(actions.fetchForSharing(wallpaper))
            } catch (_: IOException) {
                commands.show(R.string.share_failed)
            } finally {
                _sharing.value = false
            }
        }
    }

    fun toggleFavorite() {
        loadedWallpaper()?.let(commands::toggleFavorite)
    }

    fun download() {
        loadedWallpaper()?.let(commands::download)
    }

    private fun initialState(): DetailState =
        if (preview != null) DetailState.Loaded(preview, complete = false) else DetailState.Loading

    private fun loadedWallpaper() = (_state.value as? DetailState.Loaded)?.wallpaper
}
