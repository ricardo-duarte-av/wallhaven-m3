package pt.aguiarvieira.fram3.ui.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.ui.common.WallpaperCommands

class ViewerViewModel(actions: WallpaperActions) : ViewModel() {
    val commands = WallpaperCommands(actions, viewModelScope)
}
