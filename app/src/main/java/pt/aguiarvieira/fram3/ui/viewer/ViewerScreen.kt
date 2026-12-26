package pt.aguiarvieira.fram3.ui.viewer

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.ImageLoader
import coil3.compose.asPainter
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.aboveSharedImages
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.topBarInsets
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.feed.ThumbnailImage
import pt.aguiarvieira.fram3.ui.feed.description

/** [onShow] is told which wallpaper the user has swiped to, so going back leads to its details. */
@Composable
fun ViewerScreen(
    container: AppContainer,
    wallpaperId: String,
    origin: String,
    onShow: (Wallpaper) -> Unit,
    onBack: () -> Unit,
) {
    val opened = remember { container.wallpaperPreviews[wallpaperId] }
    if (opened == null) {
        // Android closed the app in the background. The details behind this screen load themselves.
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val pages = rememberViewerPages(remember { container.openLists[origin] }, opened)
    ViewerContent(pages, container.fullImages, origin, onShow, onBack)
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
    onShow: (Wallpaper) -> Unit,
    onBack: () -> Unit,
) {
    val pagerState = pages.pagerState
    var controls by rememberSaveable { mutableStateOf(true) }
    val transition = LocalScreenVisibilityScope.current?.transition
    val leaving = transition?.targetState == EnterExitState.PostExit
    val moving = transition != null &&
        (transition.currentState != EnterExitState.Visible || transition.targetState != EnterExitState.Visible)

    // The bars return as the user leaves, not after, so the next screen doesn't change under them.
    SystemBars(visible = controls || leaving)
    LaunchedEffect(pagerState.settledPage) { pages.peek(pagerState.settledPage)?.let(onShow) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pagerState, Modifier.fillMaxSize(), pageSpacing = 16.dp) { page ->
            pages.load(page)?.let { wallpaper ->
                val settled = page == pagerState.settledPage
                WallpaperPage(
                    wallpaper = wallpaper,
                    fullImages = fullImages,
                    sharedKey = wallpaperKey(origin, wallpaper.id).takeIf { settled },
                    moving = moving,
                    settled = settled,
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
                title = { Text(pages.peek(pagerState.currentPage)?.resolution.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                windowInsets = topBarInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black.copy(alpha = 0.5f),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
            )
        }
    }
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
    sharedKey: String?,
    moving: Boolean,
    settled: Boolean,
    onClick: () -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        var failed by remember { mutableStateOf(false) }
        val zoom = rememberZoomableState()
        val image = rememberZoomableImageState(zoom)
        if (!settled) LaunchedEffect(Unit) { zoom.resetZoom(snap()) }

        Box(
            Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            StillImage(
                wallpaper = wallpaper,
                fullImages = fullImages,
                visible = moving || !image.isImageDisplayed,
                modifier = Modifier
                    .aspectRatio(wallpaper.width.coerceAtLeast(1).toFloat() / wallpaper.height.coerceAtLeast(1))
                    .then(if (sharedKey != null) Modifier.sharedImage(sharedKey) else Modifier),
            )
            ZoomableAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(wallpaper.path)
                    .memoryCacheKey(wallpaper.path)
                    .listener(onError = { _, _ -> failed = true })
                    .build(),
                contentDescription = wallpaper.description(),
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (moving) 0f else 1f },
                state = image,
                imageLoader = fullImages,
                onClick = { onClick() },
                onDoubleClick = ZoomOnDoubleTap,
            )
            when {
                failed -> Column(
                    Modifier
                        .background(Color.Black.copy(alpha = 0.7f), MaterialTheme.shapes.large)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.viewer_failed), color = Color.White, textAlign = TextAlign.Center)
                    Button(onClick = { attempt++ }) { Text(stringResource(R.string.retry)) }
                }
                !image.isImageDisplayed -> SlowLoadingIndicator()
            }
        }
    }
}

/** The best picture that is there at once: the details screen's, or else the list's thumbnail. */
@Composable
private fun StillImage(wallpaper: Wallpaper, fullImages: ImageLoader, visible: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val loaded = remember(wallpaper.path) {
        fullImages.memoryCache?.get(MemoryCache.Key(wallpaper.path))?.image?.asPainter(context)
    }
    Box(modifier) {
        val fill = Modifier.fillMaxSize().graphicsLayer { alpha = if (visible) 1f else 0f }
        if (loaded != null) {
            Image(loaded, contentDescription = null, fill, contentScale = ContentScale.Crop)
        } else {
            ThumbnailImage(wallpaper, contentDescription = null, fill)
        }
    }
}

/** Waits before showing, as most images are already on the device and would only make it flash. */
@Composable
private fun SlowLoadingIndicator() {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(600)
        slow = true
    }
    if (slow) LoadingIndicator(color = Color.White)
}

/** Zooms in by a fixed amount: the library's own goes to 200% of the file, which is far for large ones. */
private val ZoomOnDoubleTap = DoubleClickToZoomListener { state, centroid ->
    if ((state.zoomFraction ?: 0f) > 0.05f) state.resetZoom() else state.zoomBy(2.5f, centroid)
}

@Composable
private fun SystemBars(visible: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(controller) {
        val darkStatusIcons = controller.isAppearanceLightStatusBars
        val darkNavigationIcons = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller.isAppearanceLightStatusBars = darkStatusIcons
            controller.isAppearanceLightNavigationBars = darkNavigationIcons
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    LaunchedEffect(controller, visible) {
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
