package pt.aguiarvieira.fram3.ui.favorites

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.SubscriptionsStore
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.subscriptionsIn
import pt.aguiarvieira.fram3.ui.common.LocalList
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.feed.EmptyGrid
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.WallpaperGrid

private const val ORIGIN = "favorites"
private const val JSON = "application/json"

/** [text] is a string resource, or a plural one if there is a [count]. */
data class FavoritesMessage(val text: Int, val count: Int? = null)

class FavoritesViewModel(
    private val favorites: FavoritesStore,
    private val subscriptions: SubscriptionsStore,
) : ViewModel() {
    val list = LocalList(favorites.all, viewModelScope)

    val hasSubscriptions: StateFlow<Boolean> = subscriptions.all.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _messages = Channel<FavoritesMessage>(Channel.BUFFERED)

    /** To show once each. */
    val messages = _messages.receiveAsFlow()

    /** Writes the favorites and subscriptions to what [open] opens, which may fail like any file. */
    fun export(open: () -> OutputStream?) {
        viewModelScope.launch {
            val message = try {
                val text = favorites.export(subscriptions.all.first().map { it.subscription })
                withContext(Dispatchers.IO) {
                    val file = open() ?: throw IOException("Nothing to write to")
                    file.use { it.write(text.encodeToByteArray()) }
                }
                FavoritesMessage(R.string.favorites_exported)
            } catch (_: IOException) {
                FavoritesMessage(R.string.favorites_export_failed)
            } catch (_: SecurityException) {
                FavoritesMessage(R.string.favorites_export_failed)
            }
            _messages.send(message)
        }
    }

    fun import(open: () -> InputStream?) {
        viewModelScope.launch {
            var watched = 0
            val message = try {
                val text = withContext(Dispatchers.IO) {
                    val file = open() ?: throw IOException("Nothing to read")
                    file.use { it.readBytes().decodeToString() }
                }
                val added = favorites.import(text)
                watched = subscriptions.add(subscriptionsIn(text))
                FavoritesMessage(R.plurals.favorites_imported, added)
            } catch (_: SerializationException) {
                FavoritesMessage(R.string.favorites_import_wrong_file)
            } catch (_: IOException) {
                FavoritesMessage(R.string.favorites_import_failed)
            } catch (_: SecurityException) {
                FavoritesMessage(R.string.favorites_import_failed)
            }
            _messages.send(message)
            if (watched > 0) _messages.send(FavoritesMessage(R.plurals.subscriptions_imported, watched))
        }
    }
}

@Composable
fun FavoritesScreen(
    container: AppContainer,
    onOpenWallpaper: OpenWallpaper,
    onExplore: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: FavoritesViewModel = viewModel(
        factory = viewModelFactory { initializer { FavoritesViewModel(container.favorites, container.subscriptions) } },
    )
    val hasSubscriptions by viewModel.hasSubscriptions.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { (text, count) ->
            snackbar.showSnackbar(
                if (count == null) resources.getString(text) else resources.getQuantityString(text, count, count),
            )
        }
    }
    val files = LocalContext.current.applicationContext.contentResolver
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(JSON)) { uri ->
        if (uri != null) viewModel.export { files.openOutputStream(uri, "wt") }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.import { files.openInputStream(uri) }
    }
    FavoritesContent(
        wallpapers = viewModel.list.pages.collectAsLazyPagingItems(),
        onOpenWallpaper = { wallpaper ->
            container.openLists[ORIGIN] = viewModel.list.snapshot()
            onOpenWallpaper(wallpaper, ORIGIN)
        },
        onExport = { export.launch("fram3-favorites-${LocalDate.now()}.json") },
        // Some file providers don't know the type and call it one of the others.
        onImport = { import.launch(arrayOf(JSON, "application/octet-stream", "text/plain")) },
        snackbar = snackbar,
        onExplore = onExplore,
        onBack = onBack,
        hasSubscriptions = hasSubscriptions,
    )
}

@Composable
fun FavoritesContent(
    wallpapers: LazyPagingItems<Wallpaper>,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    snackbar: SnackbarHostState,
    onExplore: () -> Unit,
    onBack: () -> Unit,
    /** They go into the same file. */
    hasSubscriptions: Boolean = false,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { ScreenTitle(stringResource(R.string.favorites)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = { FileMenu(canExport = wallpapers.itemCount > 0 || hasSubscriptions, onExport, onImport) },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        WallpaperGrid(
            wallpapers = wallpapers,
            onOpenWallpaper = onOpenWallpaper,
            origin = ORIGIN,
            onOpenAccount = {},
            modifier = Modifier.fillMaxSize().padding(padding),
            refreshable = false,
            whenEmpty = EmptyGrid(
                icon = Icons.Rounded.FavoriteBorder,
                title = R.string.favorites_none,
                body = R.string.favorites_none_body,
                action = R.string.explore_wallpapers,
                onAction = onExplore,
            ),
        )
    }
}

@Composable
private fun FileMenu(canExport: Boolean, onExport: () -> Unit, onImport: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_file)) },
                onClick = {
                    open = false
                    onExport()
                },
                enabled = canExport,
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.import_file)) },
                onClick = {
                    open = false
                    onImport()
                },
            )
        }
    }
}
