package pt.aguiarvieira.fram3.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.SharedImage
import pt.aguiarvieira.fram3.data.SimilarWallpapers
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.data.WallpaperTarget
import pt.aguiarvieira.fram3.ui.common.WallpaperCommands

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

/** The wallpapers that share tags with the one on screen. */
sealed interface SimilarState {
    data object Loading : SimilarState
    data class Loaded(val wallpapers: List<Wallpaper>) : SimilarState
    data class Failed(val error: ApiError) : SimilarState
}

class DetailViewModel(
    private val id: String,
    private val api: WallhavenApi,
    apiKeyStore: ApiKeyStore,
    private val actions: WallpaperActions,
    favorites: FavoritesStore,
    private val similarWallpapers: SimilarWallpapers,
    private val preview: Wallpaper?,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val commands = WallpaperCommands(actions, favorites, viewModelScope)
    val applying = commands.applying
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

    private val _similar = MutableStateFlow<SimilarState>(SimilarState.Loading)
    val similar: StateFlow<SimilarState> = _similar.asStateFlow()
    private var findingSimilar: Job? = null

    /** Only called once the user gets to them, as it takes several requests. Tries again after a failure. */
    fun loadSimilar() {
        val wallpaper = loadedWallpaper() ?: return
        if (findingSimilar?.isActive == true || _similar.value is SimilarState.Loaded) return
        findingSimilar = viewModelScope.launch {
            _similar.value = SimilarState.Loading
            _similar.value = try {
                SimilarState.Loaded(similarWallpapers.to(wallpaper))
            } catch (e: ApiException) {
                SimilarState.Failed(e.error)
            }
        }
    }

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
                DetailState.Loaded(api.wallpaper(id))
            } catch (e: ApiException) {
                if (preview != null) {
                    DetailState.Loaded(preview, complete = false, error = e.error)
                } else {
                    DetailState.Failed(e.error)
                }
            }
        }
    }

    fun setAsWallpaper(target: WallpaperTarget) {
        loadedWallpaper()?.let { commands.setAsWallpaper(it, target) }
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
