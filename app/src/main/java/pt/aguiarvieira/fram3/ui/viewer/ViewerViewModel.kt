package pt.aguiarvieira.fram3.ui.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.ui.common.WallpaperCommands

class ViewerViewModel(actions: WallpaperActions, favorites: FavoritesStore) : ViewModel() {
    val commands = WallpaperCommands(actions, favorites, viewModelScope)
}
