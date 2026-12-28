package pt.aguiarvieira.fram3.ui.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.ImageLoader
import coil3.compose.asPainter
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import kotlin.math.min
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.CountIfNsfw
import pt.aguiarvieira.fram3.ui.common.DarkScreenBars
import pt.aguiarvieira.fram3.ui.common.FavoriteButton
import pt.aguiarvieira.fram3.ui.common.FullImageError
import pt.aguiarvieira.fram3.ui.common.FullImageIndicator
import pt.aguiarvieira.fram3.ui.common.LoadFullImageButton
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.aboveSharedImages
import pt.aguiarvieira.fram3.ui.common.asPixels
import pt.aguiarvieira.fram3.ui.common.rememberLoadsFullImage
import pt.aguiarvieira.fram3.ui.common.pictureKey
import pt.aguiarvieira.fram3.ui.common.sharedContainer
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.stableNavigationBarsPadding
import pt.aguiarvieira.fram3.ui.common.topBarInsets
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.common.zoomActions
import pt.aguiarvieira.fram3.ui.feed.ThumbnailImage
import pt.aguiarvieira.fram3.ui.feed.description
import pt.aguiarvieira.fram3.ui.theme.WallpaperTheme

/**
 * [onShow] is told which wallpaper the user has swiped to, so going back leads to its details.
 * [onCrop] opens the page that sets it, and is told how many quarter turns clockwise the user has given it.
 */
@Composable
fun ViewerScreen(
    container: AppContainer,
    wallpaperId: String,
    origin: String,
    onShow: (Wallpaper) -> Unit,
    onCrop: (Wallpaper, Int) -> Unit,
    onBack: () -> Unit,
) {
    val opened = remember { container.wallpaperPreviews[wallpaperId] }
    if (opened == null) {
        // Android closed the app in the background. The details behind this screen load themselves.
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val pages = rememberViewerPages(remember { container.openLists[origin] }, opened)
    val viewModel: ViewerViewModel = viewModel(
        factory = viewModelFactory { initializer { ViewerViewModel(container.wallpaperActions, container.favorites) } },
    )
    val favoriteIds by viewModel.commands.favoriteIds.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.commands.messages.collect { snackbar.showSnackbar(resources.getString(it)) }
    }
    // Only once a swipe has ended.
    WallpaperTheme(pages.peek(pages.pagerState.settledPage)) {
        ViewerContent(
            pages = pages,
            fullImages = container.fullImages,
            dataSaver = container.dataSaver,
            origin = origin,
            favoriteIds = favoriteIds,
            snackbar = snackbar,
            onShow = onShow,
            onToggleFavorite = viewModel.commands::toggleFavorite,
            onDownload = viewModel.commands::download,
            onCrop = onCrop,
            onBack = onBack,
        )
    }
}

/** The list a wallpaper was opened from, or only that wallpaper if the list is gone or has changed. */
class ViewerPages(
    private val list: LazyPagingItems<Wallpaper>,
    private val opened: Wallpaper,
    private val start: Int,
    val pagerState: PagerState,
) {
    /** Also loads more of the list when [page] is near its end. */
    fun load(page: Int): Wallpaper? = when {
        start < 0 -> opened
        page < list.itemCount -> list[page]
        else -> null
    }

    fun peek(page: Int): Wallpaper? = when {
        start < 0 -> opened
        page < list.itemCount -> list.peek(page)
        else -> null
    }
}

@Composable
fun rememberViewerPages(list: Flow<PagingData<Wallpaper>>?, opened: Wallpaper): ViewerPages {
    // The list is cached, so its items are already here in the first frame.
    val items = (list ?: remember { emptyFlow<PagingData<Wallpaper>>() }).collectAsLazyPagingItems()
    val start = remember(items) { items.itemSnapshotList.items.indexOfFirst { it.id == opened.id } }
    val pagerState = rememberPagerState(start.coerceAtLeast(0)) { if (start < 0) 1 else items.itemCount }
    return remember(items, opened, start, pagerState) { ViewerPages(items, opened, start, pagerState) }
}

@Composable
fun ViewerContent(
    pages: ViewerPages,
    fullImages: ImageLoader,
    origin: String,
    favoriteIds: Set<String>,
    snackbar: SnackbarHostState,
    onShow: (Wallpaper) -> Unit,
    onToggleFavorite: (Wallpaper) -> Unit,
    onDownload: (Wallpaper) -> Unit,
    /** The number is how many quarter turns clockwise the user has given it. */
    onCrop: (Wallpaper, Int) -> Unit,
    onBack: () -> Unit,
    /** Null to load full images without asking. */
    dataSaver: DataSaver? = null,
) {
    val pagerState = pages.pagerState
    val scope = rememberCoroutineScope()
    var zoom by remember { mutableStateOf<ZoomableState?>(null) }
    val zoomedIn by remember { derivedStateOf { (zoom?.zoomFraction ?: 0f) > 0.01f } }
    // The turns belong to one page, so the next wallpaper is upright. They aren't kept within a full
    // circle: going from three quarters to four must not spin all the way back.
    var turnedPage by rememberSaveable { mutableIntStateOf(-1) }
    var turns by rememberSaveable { mutableIntStateOf(0) }
    fun turnsOf(page: Int) = if (page == turnedPage) turns else 0
    fun turn(by: Int) {
        turns = turnsOf(pagerState.settledPage) + by
        turnedPage = pagerState.settledPage
        scope.launch { zoom?.resetZoom(snap()) }
    }
    var controls by rememberSaveable { mutableStateOf(true) }
    val transition = LocalScreenVisibilityScope.current?.transition
    val leaving = transition?.targetState == EnterExitState.PostExit
    val moving = transition != null &&
        (transition.currentState != EnterExitState.Visible || transition.targetState != EnterExitState.Visible)

    // The bars return as the user leaves, not after, so the next screen doesn't change under them.
    DarkScreenBars(visible = controls || leaving)
    LaunchedEffect(pagerState.settledPage) { pages.peek(pagerState.settledPage)?.let(onShow) }

    // The whole viewer grows out of the picture in the details, and shrinks back into the one of the
    // wallpaper shown when leaving, which the details then show too.
    val shownId = pages.peek(pagerState.settledPage)?.id
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (shownId == null) {
                    Modifier
                } else {
                    Modifier.sharedContainer(pictureKey(origin, shownId), MaterialTheme.shapes.extraLarge, fullScreen = true)
                },
            )
            .background(Color.Black),
    ) {
        HorizontalPager(pagerState, Modifier.fillMaxSize(), pageSpacing = 16.dp) { page ->
            pages.load(page)?.let { wallpaper ->
                val settled = page == pagerState.settledPage
                WallpaperPage(
                    wallpaper = wallpaper,
                    fullImages = fullImages,
                    dataSaver = dataSaver,
                    sharedKey = wallpaperKey(origin, wallpaper.id).takeIf { settled },
                    moving = moving,
                    settled = settled,
                    turns = turnsOf(page),
                    onZoomState = { zoom = it },
                    onClick = { controls = !controls },
                )
            }
        }
        val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.TopCenter).aboveSharedImages(fromTop = true),
            enter = fadeIn(fade),
            exit = fadeOut(fade),
        ) {
            TopAppBar(
                modifier = Modifier.background(shade).padding(bottom = 24.dp),
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    val wallpaper = pages.peek(pagerState.settledPage)
                    ViewerActions(
                        zoomedIn = zoomedIn,
                        onTurn = ::turn,
                        onResetZoom = { scope.launch { zoom?.resetZoom() } },
                        onDownload = { wallpaper?.let(onDownload) },
                        onSetWallpaper = {
                            wallpaper?.let { onCrop(it, turnsOf(pagerState.settledPage).mod(4)) }
                        },
                    )
                },
                windowInsets = topBarInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        }
        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.BottomCenter).aboveSharedImages(),
            enter = fadeIn(fade),
            exit = fadeOut(fade),
        ) {
            val wallpaper = pages.peek(pagerState.currentPage)
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(shadeFromBelow)
                    .padding(top = 32.dp)
                    .stableNavigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    wallpaper?.resolution.orEmpty().asPixels(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
                // Down here because the top bar is full on small phones.
                FavoriteButton(
                    favorite = wallpaper?.id in favoriteIds,
                    onToggle = { wallpaper?.let(onToggleFavorite) },
                    colors = IconButtonDefaults.iconToggleButtonColors(
                        contentColor = Color.White,
                        checkedContentColor = Color.White,
                    ),
                )
            }
        }
        // Clear of the indicator and the resolution.
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).stableNavigationBarsPadding().padding(bottom = 72.dp))
    }
}

@Composable
private fun ViewerActions(
    zoomedIn: Boolean,
    onTurn: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onDownload: () -> Unit,
    onSetWallpaper: () -> Unit,
) {
    IconButton(onClick = { onTurn(-1) }) {
        Icon(Icons.Rounded.Rotate90DegreesCcw, stringResource(R.string.rotate_left))
    }
    IconButton(onClick = { onTurn(1) }) {
        Icon(Icons.Rounded.Rotate90DegreesCw, stringResource(R.string.rotate_right))
    }
    IconButton(
        onClick = onResetZoom,
        enabled = zoomedIn,
        colors = IconButtonDefaults.iconButtonColors(disabledContentColor = Color.White.copy(alpha = 0.38f)),
    ) { Icon(Icons.Rounded.FitScreen, stringResource(R.string.reset_zoom)) }
    IconButton(onClick = onDownload) { Icon(Icons.Rounded.Download, stringResource(R.string.download)) }
    IconButton(onClick = onSetWallpaper) { Icon(Icons.Rounded.Wallpaper, stringResource(R.string.set_wallpaper)) }
}

/**
 * Two layers. The still image, exactly as large as the wallpaper appears, is what moves to and from
 * the details screen. The zoomable one covers the page and takes over once it has loaded; it reads
 * the file in tiles, so zooming shows every pixel of even the largest wallpapers.
 */
@Composable
private fun WallpaperPage(
    wallpaper: Wallpaper,
    fullImages: ImageLoader,
    dataSaver: DataSaver?,
    sharedKey: String?,
    moving: Boolean,
    settled: Boolean,
    turns: Int,
    onZoomState: (ZoomableState) -> Unit,
    onClick: () -> Unit,
) {
    var loadsFull by rememberLoadsFullImage(wallpaper, dataSaver)
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        var failed by remember { mutableStateOf(false) }
        val zoom = rememberZoomableState()
        val image = rememberZoomableImageState(zoom)
        if (settled) {
            LaunchedEffect(zoom) { onZoomState(zoom) }
        } else {
            LaunchedEffect(Unit) { zoom.resetZoom(snap()) }
        }
        val motion = MaterialTheme.motionScheme
        val angle by animateFloatAsState(turns * 90f, motion.defaultSpatialSpec(), label = "turn")
        val sideways = turns.mod(2) == 1

        val description = wallpaper.description()
        val zooming = zoomActions(zoom)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = description
                    customActions = zooming
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.toggle_controls),
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // How much larger the wallpaper fits on the screen lying on its side.
            val sidewaysScale = sidewaysScale(wallpaper, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            val scale by animateFloatAsState(
                if (sideways) sidewaysScale else 1f,
                motion.defaultSpatialSpec(),
                label = "turned size",
            )
            StillImage(
                wallpaper = wallpaper,
                fullImages = fullImages,
                visible = moving || !image.isImageDisplayed,
                turned = {
                    rotationZ = angle
                    scaleX = scale
                    scaleY = scale
                },
                modifier = Modifier
                    .aspectRatio(wallpaper.width.coerceAtLeast(1).toFloat() / wallpaper.height.coerceAtLeast(1))
                    .then(if (sharedKey != null) Modifier.sharedImage(sharedKey) else Modifier),
            )
            // The layer turns touches along with the image, so gestures keep following the fingers.
            Box(
                Modifier
                    .fillMaxSize()
                    // Described by what is around it. On its own it would be a second stop without a name.
                    .clearAndSetSemantics {}
                    .graphicsLayer {
                        alpha = if (moving) 0f else 1f
                        rotationZ = angle
                        // Lying on its side the image is already laid out larger.
                        val turned = if (sideways) scale / sidewaysScale else scale
                        scaleX = turned
                        scaleY = turned
                    }
                    .swapSides(sideways),
            ) {
                if (loadsFull == true) ZoomableAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(wallpaper.path)
                        .memoryCacheKey(wallpaper.path)
                        .listener(onError = { _, _ -> failed = true })
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    state = image,
                    imageLoader = fullImages,
                    onClick = { onClick() },
                    onDoubleClick = ZoomOnDoubleTap,
                )
            }
            FullImageIndicator(
                loading = loadsFull == true && !failed && !image.isImageDisplayed,
                modifier = Modifier.align(Alignment.BottomStart).stableNavigationBarsPadding().padding(16.dp),
            )
            if (failed) FullImageError(onRetry = { attempt++ }, Modifier.padding(16.dp))
            if (loadsFull == false) {
                LoadFullImageButton(
                    wallpaper,
                    onClick = {
                        dataSaver?.allow(wallpaper)
                        loadsFull = true
                    },
                    // Clear of the resolution.
                    Modifier.align(Alignment.BottomCenter).stableNavigationBarsPadding().padding(bottom = 88.dp),
                )
            }
        }
    }
}

/** The best picture that is there at once: the details screen's, or else the list's thumbnail. */
@Composable
fun StillImage(
    wallpaper: Wallpaper,
    fullImages: ImageLoader,
    visible: Boolean,
    turned: GraphicsLayerScope.() -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val loaded = remember(wallpaper.path) {
        fullImages.memoryCache?.get(MemoryCache.Key(wallpaper.path))?.image?.asPainter(context)
    }
    Box(modifier) {
        val fill = Modifier.fillMaxSize().graphicsLayer {
            turned()
            alpha = if (visible) 1f else 0f
        }
        if (loaded != null) {
            CountIfNsfw(wallpaper)
            Image(loaded, contentDescription = null, fill, contentScale = ContentScale.Crop)
        } else {
            ThumbnailImage(wallpaper, contentDescription = null, fill)
        }
    }
}

private fun sidewaysScale(wallpaper: Wallpaper, width: Float, height: Float): Float {
    val imageWidth = wallpaper.width.coerceAtLeast(1)
    val imageHeight = wallpaper.height.coerceAtLeast(1)
    return min(width / imageHeight, height / imageWidth) / min(width / imageWidth, height / imageHeight)
}

/** Lays the content out with width and height swapped, for content that is drawn on its side. */
fun Modifier.swapSides(swap: Boolean) = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val placeable = measurable.measure(if (swap) Constraints.fixed(height, width) else Constraints.fixed(width, height))
    layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
}

/** Zooms in by a fixed amount: the library's own goes to 200% of the file, which is far for large ones. */
val ZoomOnDoubleTap = DoubleClickToZoomListener { state, centroid ->
    if ((state.zoomFraction ?: 0f) > 0.05f) state.resetZoom() else state.zoomBy(2.5f, centroid)
}

/**
 * Darkens the picture behind the controls enough to read them even on white, without an edge. The steps in
 * between keep it dark where the buttons are.
 */
private val shade = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.7f),
    0.7f to Color.Black.copy(alpha = 0.6f),
    1f to Color.Transparent,
)

private val shadeFromBelow = Brush.verticalGradient(
    0f to Color.Transparent,
    0.35f to Color.Black.copy(alpha = 0.6f),
    1f to Color.Black.copy(alpha = 0.7f),
)
