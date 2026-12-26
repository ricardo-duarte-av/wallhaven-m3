package pt.aguiarvieira.fram3.ui.favorites

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.feed.EmptyGrid
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.WallpaperGrid

private const val ORIGIN = "favorites"

class FavoritesViewModel(favorites: FavoritesStore) : ViewModel() {
    private val wallpapers: StateFlow<List<Wallpaper>?> =
        favorites.all.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // A state flow, so the grid is there in the first frame when an image moves back into it.
    val pages: StateFlow<PagingData<Wallpaper>> = wallpapers
        .map(::page)
        .stateIn(viewModelScope, SharingStarted.Eagerly, page(null))

    /**
     * The list as it is now, for the viewer. It must not follow later changes: a wallpaper taken out
     * of the favorites while it is on screen would be pulled away, without a way to put it back.
     */
    fun snapshot(): Flow<PagingData<Wallpaper>> = MutableStateFlow(page(wallpapers.value))

    private fun page(wallpapers: List<Wallpaper>?): PagingData<Wallpaper> {
        val idle = LoadState.NotLoading(endOfPaginationReached = true)
        val refresh = if (wallpapers == null) LoadState.Loading else idle
        return PagingData.from(wallpapers.orEmpty(), LoadStates(refresh = refresh, prepend = idle, append = idle))
    }
}

@Composable
fun FavoritesScreen(container: AppContainer, onOpenWallpaper: OpenWallpaper, onBack: () -> Unit) {
    val viewModel: FavoritesViewModel = viewModel(
        factory = viewModelFactory { initializer { FavoritesViewModel(container.favorites) } },
    )
    FavoritesContent(
        wallpapers = viewModel.pages.collectAsLazyPagingItems(),
        onOpenWallpaper = { wallpaper ->
            container.openLists[ORIGIN] = viewModel.snapshot()
            onOpenWallpaper(wallpaper, ORIGIN)
        },
        onBack = onBack,
    )
}

@Composable
fun FavoritesContent(
    wallpapers: LazyPagingItems<Wallpaper>,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.favorites)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        WallpaperGrid(
            wallpapers = wallpapers,
            onOpenWallpaper = onOpenWallpaper,
            origin = ORIGIN,
            onOpenAccount = {},
            modifier = Modifier.fillMaxSize().padding(padding),
            refreshable = false,
            whenEmpty = EmptyGrid(Icons.Rounded.FavoriteBorder, R.string.favorites_none, R.string.favorites_none_body),
        )
    }
}
