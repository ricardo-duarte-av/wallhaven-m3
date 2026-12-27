package pt.aguiarvieira.fram3.ui.history

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.HistoryStore
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.LocalList
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.feed.EmptyGrid
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.WallpaperGrid

/** Wallpapers opened from here don't move to the top: the list would change under the user's finger. */
const val HISTORY_ORIGIN = "history"

class HistoryViewModel(private val history: HistoryStore, private val setting: HistorySetting) : ViewModel() {
    val list = LocalList(history.all, viewModelScope)

    fun turnOn() {
        viewModelScope.launch { setting.save(true) }
    }

    fun clear() {
        viewModelScope.launch { history.clear() }
    }
}

@Composable
fun HistoryScreen(
    container: AppContainer,
    onOpenWallpaper: OpenWallpaper,
    onExplore: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel(
        factory = viewModelFactory { initializer { HistoryViewModel(container.history, container.historySetting) } },
    )
    val on by container.historySetting.on.collectAsStateWithLifecycle(true)
    HistoryContent(
        wallpapers = viewModel.list.pages.collectAsLazyPagingItems(),
        on = on,
        onOpenWallpaper = { wallpaper ->
            container.openLists[HISTORY_ORIGIN] = viewModel.list.snapshot()
            onOpenWallpaper(wallpaper, HISTORY_ORIGIN)
        },
        onTurnOn = viewModel::turnOn,
        onExplore = onExplore,
        onClear = viewModel::clear,
        onBack = onBack,
    )
}

@Composable
fun HistoryContent(
    wallpapers: LazyPagingItems<Wallpaper>,
    on: Boolean,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onTurnOn: () -> Unit,
    onExplore: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { ScreenTitle(stringResource(R.string.history)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (wallpapers.itemCount > 0) {
                        IconButton(onClick = { confirming = true }) {
                            Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.history_clear))
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        WallpaperGrid(
            wallpapers = wallpapers,
            onOpenWallpaper = onOpenWallpaper,
            origin = HISTORY_ORIGIN,
            onOpenAccount = {},
            modifier = Modifier.fillMaxSize().padding(padding),
            refreshable = false,
            whenEmpty = if (on) {
                EmptyGrid(
                    icon = Icons.Rounded.History,
                    title = R.string.history_none,
                    body = R.string.history_none_body,
                    action = R.string.explore_wallpapers,
                    onAction = onExplore,
                )
            } else {
                EmptyGrid(
                    icon = Icons.Rounded.History,
                    title = R.string.history_off,
                    body = R.string.history_off_body,
                    action = R.string.history_turn_on,
                    onAction = onTurnOn,
                )
            },
        )
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.history_clear_title)) },
            text = { Text(stringResource(R.string.history_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onClear()
                    },
                ) { Text(stringResource(R.string.history_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
