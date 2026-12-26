package pt.aguiarvieira.fram3.ui.crop

import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Crop
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.data.WallpaperTarget

class CropViewModel(private val actions: WallpaperActions) : ViewModel() {
    private val _applying = MutableStateFlow(false)

    /** True while a wallpaper is being set. */
    val applying: StateFlow<Boolean> = _applying.asStateFlow()

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** String resources to show once. */
    val messages = _messages.receiveAsFlow()

    fun setAsWallpaper(wallpaper: Wallpaper, target: WallpaperTarget, crop: Crop, screen: IntSize) {
        if (_applying.value) return
        viewModelScope.launch {
            _applying.value = true
            try {
                actions.setAsWallpaper(wallpaper, target, crop, screen.width, screen.height)
                _messages.trySend(R.string.wallpaper_set)
            } catch (_: IOException) {
                _messages.trySend(R.string.wallpaper_failed)
            } finally {
                _applying.value = false
            }
        }
    }
}
