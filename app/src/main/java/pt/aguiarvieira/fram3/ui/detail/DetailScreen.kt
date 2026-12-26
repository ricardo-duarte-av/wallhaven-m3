package pt.aguiarvieira.fram3.ui.detail

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.text.NumberFormat
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.SharedImage
import pt.aguiarvieira.fram3.data.Tag
import pt.aguiarvieira.fram3.data.Uploader
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperTarget
import pt.aguiarvieira.fram3.ui.common.Avatar
import pt.aguiarvieira.fram3.ui.common.ErrorPanel
import pt.aguiarvieira.fram3.ui.common.FavoriteButton
import pt.aguiarvieira.fram3.ui.common.FullImageError
import pt.aguiarvieira.fram3.ui.common.FullImageIndicator
import pt.aguiarvieira.fram3.ui.common.SetWallpaperMenu
import pt.aguiarvieira.fram3.ui.common.SkeletonDetails
import pt.aguiarvieira.fram3.ui.common.aboveSharedImages
import pt.aguiarvieira.fram3.ui.common.fixedPages
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.stableNavigationBarsPadding
import pt.aguiarvieira.fram3.ui.common.topBarInsets
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.ThumbnailImage
import pt.aguiarvieira.fram3.ui.feed.description
import pt.aguiarvieira.fram3.ui.feed.placeholderColor

@Composable
fun DetailScreen(
    container: AppContainer,
    wallpaperId: String,
    origin: String,
    onBack: () -> Unit,
    onOpenViewer: (Wallpaper) -> Unit,
    onOpenTag: (Wallpaper, Tag) -> Unit,
    onOpenProfile: (Wallpaper, Uploader) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenWallpaper: OpenWallpaper,
) {
    val viewModel: DetailViewModel = viewModel(
        // Swiping in the viewer changes which wallpaper this screen is about.
        key = wallpaperId,
        factory = viewModelFactory {
            initializer {
                DetailViewModel(
                    id = wallpaperId,
                    api = container.api,
                    apiKeyStore = container.apiKeyStore,
                    actions = container.wallpaperActions,
                    favorites = container.favorites,
                    similarWallpapers = container.similarWallpapers,
                    preview = container.wallpaperPreviews[wallpaperId],
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val applying by viewModel.applying.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val similar by viewModel.similar.collectAsStateWithLifecycle()
    val sharing by viewModel.sharing.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(resources.getString(it)) }
    }
    LaunchedEffect(viewModel) {
        viewModel.shares.collect { context.tryStart(Intent.createChooser(shareIntent(it), null)) }
    }

    DetailContent(
        state = state,
        favorite = wallpaperId in favoriteIds,
        fullImages = container.fullImages,
        sharedKey = wallpaperKey(origin, wallpaperId),
        similar = similar,
        applying = applying,
        sharing = sharing,
        snackbar = snackbar,
        onBack = onBack,
        onRetry = viewModel::load,
        onOpenViewer = onOpenViewer,
        onOpenTag = onOpenTag,
        onOpenProfile = onOpenProfile,
        onOpenAccount = onOpenAccount,
        onLoadSimilar = viewModel::loadSimilar,
        onOpenSimilar = { wallpaper ->
            val list = similarOrigin(wallpaperId)
            container.openLists[list] = fixedPages((similar as? SimilarState.Loaded)?.wallpapers)
            onOpenWallpaper(wallpaper, list)
        },
        onSetWallpaper = viewModel::setAsWallpaper,
        onToggleFavorite = viewModel::toggleFavorite,
        onDownload = viewModel::download,
        onShare = viewModel::share,
        onOpenInBrowser = { wallpaper ->
            val intent = Intent(Intent.ACTION_VIEW, wallpaper.url.toUri())
            if (!context.tryStart(intent)) {
                scope.launch { snackbar.showSnackbar(resources.getString(R.string.no_app)) }
            }
        },
    )
}

/** Without the wallpaper's address: given both, some apps send only the link. */
fun shareIntent(image: SharedImage): Intent = Intent(Intent.ACTION_SEND)
    .setType(image.mimeType)
    .putExtra(Intent.EXTRA_STREAM, image.uri)
    // The share sheet reads the preview, and the permission, from here.
    .apply { clipData = ClipData.newRawUri(null, image.uri) }
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

@Composable
fun DetailContent(
    state: DetailState,
    favorite: Boolean,
    fullImages: ImageLoader,
    sharedKey: String,
    similar: SimilarState,
    applying: Boolean,
    sharing: Boolean,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenViewer: (Wallpaper) -> Unit,
    onOpenTag: (Wallpaper, Tag) -> Unit,
    onOpenProfile: (Wallpaper, Uploader) -> Unit,
    onOpenAccount: () -> Unit,
    /** Called when the similar wallpapers come into view, and to try again. */
    onLoadSimilar: () -> Unit,
    onOpenSimilar: (Wallpaper) -> Unit,
    onSetWallpaper: (WallpaperTarget) -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: (Wallpaper) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text((state as? DetailState.Loaded)?.wallpaper?.resolution.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = { if (state is DetailState.Loaded) FavoriteButton(favorite, onToggleFavorite) },
                windowInsets = topBarInsets,
            )
        },
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 80.dp)) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            when (state) {
                DetailState.Loading -> ContainedLoadingIndicator(Modifier.align(Alignment.Center))
                is DetailState.Failed -> ErrorPanel(state.error, onRetry, onOpenAccount)
                is DetailState.Loaded -> {
                    WallpaperDetails(state, fullImages, sharedKey, onRetry, onOpenViewer, onOpenTag, onOpenProfile) {
                        Similar(state.wallpaper.id, similar, onLoadSimilar, onOpenSimilar)
                    }
                    ActionToolbar(
                        applying = applying,
                        sharing = sharing,
                        onSetWallpaper = onSetWallpaper,
                        onDownload = onDownload,
                        onShare = onShare,
                        onOpenInBrowser = { onOpenInBrowser(state.wallpaper) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .aboveSharedImages()
                            .stableNavigationBarsPadding()
                            .padding(FloatingToolbarDefaults.ScreenOffset),
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperDetails(
    state: DetailState.Loaded,
    fullImages: ImageLoader,
    sharedKey: String,
    onRetry: () -> Unit,
    onOpenViewer: (Wallpaper) -> Unit,
    onOpenTag: (Wallpaper, Tag) -> Unit,
    onOpenProfile: (Wallpaper, Uploader) -> Unit,
    /** Goes below the tags it depends on. */
    similar: @Composable () -> Unit,
) {
    val wallpaper = state.wallpaper
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .stableNavigationBarsPadding()
            // Leaves room to scroll everything clear of the toolbar.
            .padding(start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = { onOpenViewer(wallpaper) },
            shape = MaterialTheme.shapes.extraLarge,
            color = wallpaper.placeholderColor(),
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .aspectRatio((wallpaper.width.toFloat() / wallpaper.height.coerceAtLeast(1)).coerceIn(0.6f, 2.5f))
                .sharedImage(sharedKey),
        ) {
            var attempt by remember(wallpaper.path) { mutableIntStateOf(0) }
            var loading by remember(wallpaper.path, attempt) { mutableStateOf(true) }
            var failed by remember(wallpaper.path, attempt) { mutableStateOf(false) }
            // The thumbnail from the list travels here, then the full image fades in over it.
            ThumbnailImage(wallpaper, contentDescription = null, Modifier.fillMaxSize())
            key(attempt) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(wallpaper.path)
                        // The viewer finds it under this and shows it in its first frame.
                        .memoryCacheKey(wallpaper.path)
                        .crossfade(true)
                        .build(),
                    contentDescription = wallpaper.description(),
                    imageLoader = fullImages,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { loading = false },
                    onError = {
                        loading = false
                        failed = true
                    },
                )
            }
            // A Surface gives its children its own size, which would stretch the indicator.
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomStart) {
                FullImageIndicator(loading)
                if (failed) FullImageError(onRetry = { attempt++ }, Modifier.align(Alignment.Center))
            }
        }

        Column(Modifier.widthIn(max = 840.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val numbers = NumberFormat.getIntegerInstance()
                Stat(R.string.detail_views, numbers.format(wallpaper.views), Modifier.weight(1f))
                Stat(R.string.detail_favorites, numbers.format(wallpaper.favorites), Modifier.weight(1f))
                Stat(
                    R.string.detail_size,
                    Formatter.formatShortFileSize(LocalContext.current, wallpaper.fileSize),
                    Modifier.weight(1f),
                )
            }

            wallpaper.uploader?.let { uploader ->
                SegmentedListItem(
                    onClick = { onOpenProfile(wallpaper, uploader) },
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                    leadingContent = { Avatar(uploader.username, uploader.avatarUrl, size = 64.dp) },
                    supportingContent = { Text(stringResource(R.string.see_uploads)) },
                ) { Text(stringResource(R.string.uploaded_by, uploader.username)) }
            }

            if (state.error != null) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(state.error.message), textAlign = TextAlign.Center)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            } else if (!state.complete && wallpaper.tags.isEmpty()) {
                // A favorite may already have come with everything.
                SkeletonDetails()
            }

            if (wallpaper.tags.isNotEmpty()) {
                Text(stringResource(R.string.detail_tags), style = MaterialTheme.typography.titleLargeEmphasized)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    wallpaper.tags.forEach { tag ->
                        SuggestionChip(
                            onClick = { onOpenTag(wallpaper, tag) },
                            label = { Text(tag.name) },
                        )
                    }
                }
                similar()
            }
        }
    }
}

private fun similarOrigin(wallpaperId: String) = "similar-$wallpaperId"

@Composable
private fun Similar(wallpaperId: String, state: SimilarState, onLoad: () -> Unit, onOpen: (Wallpaper) -> Unit) {
    var seen by remember(wallpaperId) { mutableStateOf(false) }
    val load by rememberUpdatedState(onLoad)
    LaunchedEffect(wallpaperId, seen) { if (seen) load() }
    Text(stringResource(R.string.similar), style = MaterialTheme.typography.titleLargeEmphasized)
    Box(
        // The bounds are cut to the visible part, so they are empty until the user scrolls here.
        Modifier.fillMaxWidth().height(200.dp).onGloballyPositioned { if (!it.boundsInWindow().isEmpty) seen = true },
        contentAlignment = Alignment.Center,
    ) {
        when {
            state is SimilarState.Loading -> ContainedLoadingIndicator()
            state is SimilarState.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(state.error.message), textAlign = TextAlign.Center)
                TextButton(onClick = onLoad) { Text(stringResource(R.string.retry)) }
            }
            state is SimilarState.Loaded && state.wallpapers.isEmpty() -> Text(
                stringResource(R.string.similar_none),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            state is SimilarState.Loaded -> LazyRow(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.wallpapers, key = { it.id }) { wallpaper ->
                    Surface(
                        onClick = { onOpen(wallpaper) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(
                                (wallpaper.width.toFloat() / wallpaper.height.coerceAtLeast(1)).coerceIn(0.5f, 1.4f),
                                matchHeightConstraintsFirst = true,
                            )
                            .sharedImage(wallpaperKey(similarOrigin(wallpaperId), wallpaper.id)),
                        shape = MaterialTheme.shapes.large,
                        color = wallpaper.placeholderColor(),
                    ) { ThumbnailImage(wallpaper, wallpaper.description(), Modifier.fillMaxSize()) }
                }
            }
        }
    }
}

@Composable
private fun Stat(@StringRes label: Int, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1)
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActionToolbar(
    applying: Boolean,
    sharing: Boolean,
    onSetWallpaper: (WallpaperTarget) -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = { if (!applying) menuOpen = true }) {
                if (applying) {
                    LoadingIndicator(Modifier.size(32.dp), color = MaterialTheme.colorScheme.onTertiaryContainer)
                } else {
                    Icon(Icons.Rounded.Wallpaper, stringResource(R.string.set_wallpaper))
                }
                SetWallpaperMenu(menuOpen, { menuOpen = false }, onSetWallpaper)
            }
        },
    ) {
        IconButton(onClick = onDownload) { Icon(Icons.Rounded.Download, stringResource(R.string.download)) }
        IconButton(onClick = onShare) {
            if (sharing) {
                LoadingIndicator(Modifier.size(24.dp), color = LocalContentColor.current)
            } else {
                Icon(Icons.Rounded.Share, stringResource(R.string.share))
            }
        }
        IconButton(onClick = onOpenInBrowser) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.open_in_browser))
        }
    }
}
