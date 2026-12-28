package pt.aguiarvieira.fram3.ui.detail

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarDuration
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick as onClickSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.text.NumberFormat
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.BlocksStore
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.Report
import pt.aguiarvieira.fram3.data.ReportReason
import pt.aguiarvieira.fram3.data.SharedImage
import pt.aguiarvieira.fram3.data.Tag
import pt.aguiarvieira.fram3.data.Uploader
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.browserIntent
import pt.aguiarvieira.fram3.data.toApiError
import pt.aguiarvieira.fram3.ui.block.ReportMenu
import pt.aguiarvieira.fram3.ui.block.write
import pt.aguiarvieira.fram3.ui.common.Avatar
import pt.aguiarvieira.fram3.ui.common.ErrorPanel
import pt.aguiarvieira.fram3.ui.common.FavoriteButton
import pt.aguiarvieira.fram3.ui.common.FullImageError
import pt.aguiarvieira.fram3.ui.common.FullImageIndicator
import pt.aguiarvieira.fram3.ui.common.LoadFullImageButton
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.SkeletonDetails
import pt.aguiarvieira.fram3.ui.common.aboveSharedImages
import pt.aguiarvieira.fram3.ui.common.asPixels
import pt.aguiarvieira.fram3.ui.common.colorDescription
import pt.aguiarvieira.fram3.ui.common.fixedPages
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.common.rememberLoadsFullImage
import pt.aguiarvieira.fram3.ui.common.cardKey
import pt.aguiarvieira.fram3.ui.common.pictureKey
import pt.aguiarvieira.fram3.ui.common.sharedContainer
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.stableNavigationBarsPadding
import pt.aguiarvieira.fram3.ui.common.topBarInsets
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.ThumbnailImage
import pt.aguiarvieira.fram3.ui.feed.description
import pt.aguiarvieira.fram3.ui.feed.placeholderColor
import pt.aguiarvieira.fram3.ui.feed.wallpaperCards
import pt.aguiarvieira.fram3.ui.theme.WallpaperTheme

@Composable
fun DetailScreen(
    container: AppContainer,
    wallpaperId: String,
    origin: String,
    onBack: () -> Unit,
    onLoaded: (Wallpaper) -> Unit,
    onOpenViewer: (Wallpaper) -> Unit,
    onSetWallpaper: (Wallpaper) -> Unit,
    /** With the color as Wallhaven's search takes it, without "#". */
    onOpenColor: (Wallpaper, String) -> Unit,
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
                    blocks = container.blocks,
                    preview = container.wallpaperPreviews[wallpaperId],
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val hiddenBy by viewModel.hiddenBy.collectAsStateWithLifecycle()
    // They take several requests, so they wait until the user scrolls that far.
    var reachedSimilar by rememberSaveable(wallpaperId) { mutableStateOf(false) }
    val similar = remember(viewModel, reachedSimilar) { if (reachedSimilar) viewModel.similar else fixedPages(null) }
        .collectAsLazyPagingItems()
    val sharing by viewModel.sharing.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    val loaded = (state as? DetailState.Loaded)?.takeIf { it.complete }?.wallpaper
    LaunchedEffect(loaded?.id) { loaded?.let(onLoaded) }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(resources.getString(it)) }
    }
    LaunchedEffect(viewModel) {
        viewModel.shares.collect { context.tryStart(Intent.createChooser(shareIntent(it), null)) }
    }

    // A hidden one gives nothing away, its colors included.
    val shown = (state as? DetailState.Loaded)?.wallpaper.takeIf { hiddenBy == null || wallpaperId in favoriteIds }
    WallpaperTheme(shown, fade = true) {
        DetailContent(
            state = state,
            favorite = wallpaperId in favoriteIds,
            fullImages = container.fullImages,
            dataSaver = container.dataSaver,
            sharedKey = wallpaperKey(origin, wallpaperId),
            containerKey = cardKey(origin, wallpaperId),
            pictureKey = pictureKey(origin, wallpaperId),
            similar = similar,
            sharing = sharing,
            snackbar = snackbar,
            onBack = onBack,
            onRetry = viewModel::load,
            onOpenViewer = onOpenViewer,
            onOpenColor = onOpenColor,
            onOpenTag = onOpenTag,
            onOpenProfile = onOpenProfile,
            onOpenAccount = onOpenAccount,
            onReachSimilar = { reachedSimilar = true },
            onOpenSimilar = { wallpaper ->
                val list = similarOrigin(wallpaperId)
                container.openLists[list] = viewModel.similar
                onOpenWallpaper(wallpaper, list)
            },
            onSetWallpaper = onSetWallpaper,
            onToggleFavorite = viewModel::toggleFavorite,
            onDownload = viewModel::download,
            onShare = viewModel::share,
            onOpenInBrowser = { wallpaper ->
                if (!context.tryStart(browserIntent(wallpaper.url.toUri()))) {
                    scope.launch { snackbar.showSnackbar(resources.getString(R.string.no_app)) }
                }
            },
            // A favorite was chosen by the user, so it stays.
            hiddenBy = hiddenBy.takeIf { wallpaperId !in favoriteIds },
            onReport = { wallpaper, reason ->
                if (!context.write(Report(reason, wallpaper.uploader?.username, wallpaper.url))) {
                    scope.launch {
                        snackbar.showSnackbar(resources.getString(R.string.report_no_app), duration = SnackbarDuration.Long)
                    }
                }
            },
            onHide = { container.blocking.hide(it.id) },
            onBlock = { wallpaper, uploader ->
                container.blocking.block(uploader.username, uploader.avatarUrl, wallpaper.id)
                if (wallpaper.id in favoriteIds) {
                    scope.launch { snackbar.showSnackbar(resources.getString(R.string.blocked_name, uploader.username)) }
                }
            },
            onShowAgain = { uploader ->
                if (uploader.isEmpty()) container.blocking.show(wallpaperId) else container.blocking.unblock(uploader)
            },
        )
    }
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
    similar: LazyPagingItems<Wallpaper>,
    sharing: Boolean,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenViewer: (Wallpaper) -> Unit,
    onOpenColor: (Wallpaper, String) -> Unit,
    onOpenTag: (Wallpaper, Tag) -> Unit,
    onOpenProfile: (Wallpaper, Uploader) -> Unit,
    onOpenAccount: () -> Unit,
    /** Called when the user has scrolled down to the similar wallpapers. */
    onReachSimilar: () -> Unit,
    onOpenSimilar: (Wallpaper) -> Unit,
    onSetWallpaper: (Wallpaper) -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: (Wallpaper) -> Unit,
    /** Null to load the full image without asking. */
    dataSaver: DataSaver? = null,
    /** Shows a message instead of the wallpaper. See [BlocksStore.hiddenBy]. */
    hiddenBy: String? = null,
    onReport: (Wallpaper, ReportReason) -> Unit = { _, _ -> },
    onHide: (Wallpaper) -> Unit = {},
    onBlock: (Wallpaper, Uploader) -> Unit = { _, _ -> },
    /** Called with [hiddenBy]. */
    onShowAgain: (String) -> Unit = {},
    /** The card in a list that the whole screen grows out of. See [sharedContainer]. */
    containerKey: String = "",
    /** For the picture, which grows into the viewer. */
    pictureKey: String = "",
) {
    Scaffold(
        modifier = Modifier.sharedContainer(containerKey, MaterialTheme.shapes.large, fullScreen = true),
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (state is DetailState.Loaded && hiddenBy == null) {
                        val wallpaper = state.wallpaper
                        FavoriteButton(favorite, onToggleFavorite)
                        ReportMenu(
                            uploader = wallpaper.uploader?.username,
                            aboutUploader = false,
                            onReport = { reason, hide ->
                                onReport(wallpaper, reason)
                                if (hide) onHide(wallpaper)
                            },
                            onBlock = { wallpaper.uploader?.let { onBlock(wallpaper, it) } },
                            onHide = if (favorite) null else ({ onHide(wallpaper) }),
                        )
                    }
                },
                windowInsets = topBarInsets,
            )
        },
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 80.dp)) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            if (hiddenBy != null) {
                HiddenPanel(hiddenBy) { onShowAgain(hiddenBy) }
                return@Box
            }
            when (state) {
                DetailState.Loading -> ContainedLoadingIndicator(Modifier.align(Alignment.Center))
                is DetailState.Failed -> ErrorPanel(state.error, onRetry, onOpenAccount)
                is DetailState.Loaded -> {
                    val wallpaper = state.wallpaper
                    val picture = @Composable { modifier: Modifier ->
                        WallpaperPicture(
                            wallpaper = wallpaper,
                            fullImages = fullImages,
                            dataSaver = dataSaver,
                            sharedKey = sharedKey,
                            containerKey = pictureKey,
                            onClick = { onOpenViewer(wallpaper) },
                            modifier = modifier,
                        )
                    }
                    val toolbarBehavior = FloatingToolbarDefaults.exitAlwaysScrollBehavior(FloatingToolbarExitDirection.Bottom)
                    PictureAndDetails(picture, Modifier.nestedScroll(toolbarBehavior)) { pictureInList ->
                        WallpaperDetails(
                            state = state,
                            picture = pictureInList,
                            onRetry = onRetry,
                            onOpenColor = onOpenColor,
                            onOpenTag = onOpenTag,
                            onOpenProfile = onOpenProfile,
                            similar = similar,
                            onReachSimilar = onReachSimilar,
                            onOpenSimilar = onOpenSimilar,
                        )
                        ActionToolbar(
                            sharing = sharing,
                            scrollBehavior = toolbarBehavior,
                            onSetWallpaper = { onSetWallpaper(wallpaper) },
                            onDownload = onDownload,
                            onShare = onShare,
                            onOpenInBrowser = { onOpenInBrowser(wallpaper) },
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
}

@Composable
private fun HiddenPanel(hiddenBy: String, onShowAgain: () -> Unit) {
    if (hiddenBy.isEmpty()) {
        MessagePanel(
            icon = Icons.Rounded.VisibilityOff,
            title = stringResource(R.string.wallpaper_hidden),
            body = stringResource(R.string.wallpaper_hidden_body),
            actionLabel = stringResource(R.string.show_again),
            onAction = onShowAgain,
        )
    } else {
        MessagePanel(
            icon = Icons.Rounded.Block,
            title = stringResource(R.string.blocked_name, hiddenBy),
            body = stringResource(R.string.blocked_wallpaper_body),
            actionLabel = stringResource(R.string.unblock),
            onAction = onShowAgain,
        )
    }
}

/**
 * All of the picture is always in sight. In a window wider than tall it stays on the left while the
 * details scroll. Otherwise [details] gets it as one of its items, to put under the numbers.
 */
@Composable
private fun PictureAndDetails(
    picture: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    details: @Composable BoxScope.(pictureInList: (@Composable () -> Unit)?) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp && maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .stableNavigationBarsPadding()
                        .padding(start = 16.dp, end = 8.dp, bottom = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { picture(Modifier) }
                Box(Modifier.weight(1f).fillMaxHeight()) { details(null) }
            }
        } else {
            // Leaves room for the numbers above it and the toolbar below.
            val height = (maxHeight - 208.dp).coerceAtLeast(240.dp)
            Box(Modifier.fillMaxSize()) { details { picture(Modifier.heightIn(max = height)) } }
        }
    }
}

/** Everything about the wallpaper, and below it an endless gallery of similar ones. */
@Composable
private fun WallpaperDetails(
    state: DetailState.Loaded,
    /** Null where it is shown next to this. */
    picture: (@Composable () -> Unit)?,
    onRetry: () -> Unit,
    onOpenColor: (Wallpaper, String) -> Unit,
    onOpenTag: (Wallpaper, Tag) -> Unit,
    onOpenProfile: (Wallpaper, Uploader) -> Unit,
    similar: LazyPagingItems<Wallpaper>,
    onReachSimilar: () -> Unit,
    onOpenSimilar: (Wallpaper) -> Unit,
) {
    val wallpaper = state.wallpaper
    val navigationBar = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = LocalAppSettings.current.gridSize.minWidth.dp),
        modifier = Modifier.fillMaxSize(),
        // Leaves room to scroll everything clear of the toolbar.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = navigationBar + 112.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp,
    ) {
        line("numbers") { Numbers(wallpaper) }
        if (picture != null) line("picture", picture)
        val colors = wallpaper.searchableColors
        if (colors.isNotEmpty()) line("colors") { Colors(colors) { onOpenColor(wallpaper, it) } }
        wallpaper.uploader?.let { uploader ->
            line("uploader") {
                SegmentedListItem(
                    onClick = { onOpenProfile(wallpaper, uploader) },
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                    leadingContent = { Avatar(uploader.username, uploader.avatarUrl, size = 64.dp) },
                    supportingContent = { Text(stringResource(R.string.see_uploads)) },
                ) { Text(stringResource(R.string.uploaded_by, uploader.username)) }
            }
        }
        if (state.error != null) {
            line("error") { Failure(state.error, onRetry) }
        } else if (!state.complete && wallpaper.tags.isEmpty()) {
            // A favorite may already have come with everything.
            line("loading") { SkeletonDetails() }
        }
        if (wallpaper.tags.isNotEmpty()) {
            line("tags") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Heading(R.string.detail_tags)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        wallpaper.tags.forEach { tag ->
                            SuggestionChip(
                                onClick = { onOpenTag(wallpaper, tag) },
                                label = { Text(tag.name) },
                            )
                        }
                    }
                }
            }
            line("similar") {
                LaunchedEffect(wallpaper.id) { onReachSimilar() }
                Heading(R.string.similar)
            }
            if (similar.itemCount == 0) line("similar status") { SimilarStatus(similar) }
            wallpaperCards(similar, similarOrigin(wallpaper.id), onOpenSimilar)
        }
    }
}

/** The main colors of a wallpaper, as one strip like the numbers. */
@Composable
private fun Colors(colors: List<String>, onOpen: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        colors.forEach { hex ->
            val description = colorDescription(hex)
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(remember(hex) { Color("#$hex".toColorInt()) })
                    .clickable(onClickLabel = stringResource(R.string.color_search), role = Role.Button) { onOpen(hex) }
                    .semantics { contentDescription = description },
            )
        }
    }
}

/** An item over the whole width. The prefix keeps [key] apart from the IDs of wallpapers. */
private fun LazyStaggeredGridScope.line(key: String, content: @Composable () -> Unit) =
    item(key = "detail/$key", span = StaggeredGridItemSpan.FullLine) {
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) { content() }
    }

@Composable
private fun Heading(@StringRes text: Int) = Text(
    stringResource(text),
    Modifier.fillMaxWidth().semantics { heading() },
    style = MaterialTheme.typography.titleLargeEmphasized,
)

@Composable
private fun Failure(error: ApiError, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(error.message), textAlign = TextAlign.Center)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

/** What to show while there are no similar wallpapers. */
@Composable
private fun SimilarStatus(similar: LazyPagingItems<Wallpaper>) {
    val states = similar.loadState
    Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
        when (val refresh = states.refresh) {
            is LoadState.Loading -> ContainedLoadingIndicator()
            is LoadState.Error -> Failure(refresh.error.toApiError(), similar::retry)
            // The first searches may find nothing while later ones, shown by the list itself, still do.
            is LoadState.NotLoading -> if (states.append.endOfPaginationReached) {
                Text(
                    stringResource(R.string.similar_none),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun similarOrigin(wallpaperId: String) = "similar-$wallpaperId"

@Composable
private fun WallpaperPicture(
    wallpaper: Wallpaper,
    fullImages: ImageLoader,
    dataSaver: DataSaver?,
    sharedKey: String,
    containerKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = wallpaper.description()
    val openLabel = stringResource(R.string.open_full_screen)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = wallpaper.placeholderColor(),
        modifier = modifier
            // As large as fits. Only what is longer than any screen gets cut.
            .aspectRatio((wallpaper.width.toFloat() / wallpaper.height.coerceAtLeast(1)).coerceIn(0.4f, 3.6f))
            // It grows into the viewer, and the image inside it moves to the viewer's.
            .sharedContainer(containerKey, MaterialTheme.shapes.extraLarge)
            // Here and not on the full image, which may still be loading.
            .semantics {
                contentDescription = description
                onClickSemantics(label = openLabel, action = null)
            },
    ) {
        var loadsFull by rememberLoadsFullImage(wallpaper, dataSaver)
        var attempt by remember(wallpaper.path) { mutableIntStateOf(0) }
        var loading by remember(wallpaper.path, attempt) { mutableStateOf(true) }
        var failed by remember(wallpaper.path, attempt) { mutableStateOf(false) }
        // The thumbnail from the list travels here, then the full image fades in over it. Clipped
        // again: while it moves it is drawn on its own, outside the Surface.
        Box(Modifier.fillMaxSize().sharedImage(sharedKey).clip(MaterialTheme.shapes.extraLarge)) {
            ThumbnailImage(wallpaper, contentDescription = null, Modifier.fillMaxSize())
            if (loadsFull == true) key(attempt) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(wallpaper.path)
                        // The viewer finds it under this and shows it in its first frame.
                        .memoryCacheKey(wallpaper.path)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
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
        }
        // A Surface gives its children its own size, which would stretch the indicator.
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomStart) {
            FullImageIndicator(loading && loadsFull == true)
            if (loadsFull == false) {
                LoadFullImageButton(
                    wallpaper,
                    onClick = {
                        dataSaver?.allow(wallpaper)
                        loadsFull = true
                    },
                    Modifier.align(Alignment.BottomStart),
                )
            }
            if (failed) FullImageError(onRetry = { attempt++ }, Modifier.align(Alignment.Center))
        }
    }
}

/** Joined into one strip, so that four fit next to each other on a phone. Two by two when the text is large. */
@Composable
private fun Numbers(wallpaper: Wallpaper) {
    val numbers = NumberFormat.getIntegerInstance()
    val stats = listOf(
        R.string.detail_pixels to wallpaper.resolution.asPixels(),
        R.string.detail_views to numbers.format(wallpaper.views),
        R.string.detail_favorites to numbers.format(wallpaper.favorites),
        R.string.detail_size to Formatter.formatShortFileSize(LocalContext.current, wallpaper.fileSize),
    )
    val rows = stats.chunked(if (LocalDensity.current.fontScale > 1.3f) 2 else stats.size)
    fun corner(outer: Boolean) = if (outer) 16.dp else 4.dp
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { rowIndex, row ->
            val top = rowIndex == 0
            val bottom = rowIndex == rows.lastIndex
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEachIndexed { index, (label, value) ->
                    val start = index == 0
                    val end = index == row.lastIndex
                    Stat(
                        label = label,
                        value = value,
                        shape = RoundedCornerShape(
                            topStart = corner(top && start),
                            topEnd = corner(top && end),
                            bottomEnd = corner(bottom && end),
                            bottomStart = corner(bottom && start),
                        ),
                        // The pixels are the longest.
                        modifier = Modifier.weight(if (rows.size == 1 && start) 1.5f else 1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun Stat(@StringRes label: Int, value: String, shape: Shape, modifier: Modifier = Modifier) {
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 12.dp).semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val style = MaterialTheme.typography.titleMediumEmphasized
            Text(
                value,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize),
                maxLines = 1,
                style = style,
            )
            Text(
                stringResource(label),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ActionToolbar(
    sharing: Boolean,
    scrollBehavior: FloatingToolbarScrollBehavior,
    onSetWallpaper: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        // Out of the way while scrolling down, back while scrolling up.
        scrollBehavior = scrollBehavior,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = onSetWallpaper) {
                Icon(Icons.Rounded.Wallpaper, stringResource(R.string.set_wallpaper))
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
