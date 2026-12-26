package pt.aguiarvieira.fram3.ui.detail

import androidx.annotation.StringRes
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
import pt.aguiarvieira.fram3.data.SharedImage
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.data.WallpaperTarget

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
    private val preview: Wallpaper?,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val _applying = MutableStateFlow(false)
    val applying: StateFlow<Boolean> = _applying.asStateFlow()

    private val _sharing = MutableStateFlow(false)

    /** True while the full image is being fetched for another app. */
    val sharing: StateFlow<Boolean> = _sharing.asStateFlow()

    private val _shares = Channel<SharedImage>(Channel.BUFFERED)

    /** Images ready to hand to the share sheet, once each. */
    val shares = _shares.receiveAsFlow()

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** String resources to show once. */
    val messages = _messages.receiveAsFlow()

    private var loading: Job? = null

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
        val wallpaper = loadedWallpaper() ?: return
        if (_applying.value) return
        viewModelScope.launch {
            _applying.value = true
            try {
                actions.setAsWallpaper(wallpaper, target)
                show(R.string.wallpaper_set)
            } catch (_: IOException) {
                show(R.string.wallpaper_failed)
            } finally {
                _applying.value = false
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
                show(R.string.share_failed)
            } finally {
                _sharing.value = false
            }
        }
    }

    fun download() {
        val wallpaper = loadedWallpaper() ?: return
        try {
            actions.download(wallpaper)
            show(R.string.download_started)
        } catch (_: IllegalStateException) {
            show(R.string.download_failed)
        } catch (_: IllegalArgumentException) {
            // Thrown when the system's download manager is disabled.
            show(R.string.download_failed)
        }
    }

    private fun initialState(): DetailState =
        if (preview != null) DetailState.Loaded(preview, complete = false) else DetailState.Loading

    private fun loadedWallpaper() = (_state.value as? DetailState.Loaded)?.wallpaper

    private fun show(@StringRes message: Int) {
        _messages.trySend(message)
    }
}
