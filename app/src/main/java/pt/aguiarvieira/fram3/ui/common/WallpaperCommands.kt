package pt.aguiarvieira.fram3.ui.common

import androidx.annotation.StringRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperActions

/** What the details screen and the viewer both do with a wallpaper, and what they then say. */
class WallpaperCommands(
    private val actions: WallpaperActions,
    private val favorites: FavoritesStore,
    private val scope: CoroutineScope,
) {
    val favoriteIds: StateFlow<Set<String>> = favorites.ids.stateIn(scope, SharingStarted.Eagerly, emptySet())

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** String resources to show once. */
    val messages = _messages.receiveAsFlow()

    fun toggleFavorite(wallpaper: Wallpaper) {
        // Finishes even if the user leaves the screen right after the tap.
        scope.launch { withContext(NonCancellable) { favorites.toggle(wallpaper) } }
    }

    fun download(wallpaper: Wallpaper) {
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

    fun show(@StringRes message: Int) {
        _messages.trySend(message)
    }
}
