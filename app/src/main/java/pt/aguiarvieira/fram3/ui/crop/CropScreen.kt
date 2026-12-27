package pt.aguiarvieira.fram3.ui.crop

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.ImageLoader
import coil3.request.ImageRequest
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.launch
import me.saket.telephoto.ExperimentalTelephotoApi
import me.saket.telephoto.zoomable.Viewport
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.spatial.CoordinateSpace
import me.saket.telephoto.zoomable.spatial.isSpecified
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Crop
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperTarget
import pt.aguiarvieira.fram3.ui.common.DarkScreenBars
import pt.aguiarvieira.fram3.ui.common.FullImageError
import pt.aguiarvieira.fram3.ui.common.FullImageIndicator
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.common.stableNavigationBarsPadding
import pt.aguiarvieira.fram3.ui.common.topBarInsets
import pt.aguiarvieira.fram3.ui.common.zoomActions
import pt.aguiarvieira.fram3.ui.feed.description
import pt.aguiarvieira.fram3.ui.theme.WallpaperTheme
import pt.aguiarvieira.fram3.ui.viewer.StillImage
import pt.aguiarvieira.fram3.ui.viewer.ZoomOnDoubleTap
import pt.aguiarvieira.fram3.ui.viewer.swapSides

/** [quarterTurns] is how far the user had already turned the wallpaper clockwise. */
@Composable
fun CropScreen(container: AppContainer, wallpaperId: String, quarterTurns: Int, onBack: () -> Unit) {
    val wallpaper = remember { container.wallpaperPreviews[wallpaperId] }
    if (wallpaper == null) {
        // Android closed the app in the background. The screen behind this one loads itself.
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val viewModel: CropViewModel = viewModel(
        factory = viewModelFactory { initializer { CropViewModel(container.wallpaperActions) } },
    )
    val applying by viewModel.applying.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(resources.getString(it)) }
    }
    val screen = wallpaperScreenSize()
    WallpaperTheme(wallpaper) {
        CropContent(
            wallpaper = wallpaper,
            fullImages = container.fullImages,
            screen = screen,
            quarterTurns = quarterTurns,
            applying = applying,
            snackbar = snackbar,
            onSet = { target, crop -> viewModel.setAsWallpaper(wallpaper, target, crop, screen) },
            onBack = onBack,
        )
    }
}

/** Shows the wallpaper as it will fill the [screen], in pixels, for the user to move and zoom. */
@Composable
fun CropContent(
    wallpaper: Wallpaper,
    fullImages: ImageLoader,
    screen: IntSize,
    quarterTurns: Int,
    applying: Boolean,
    snackbar: SnackbarHostState,
    onSet: (WallpaperTarget, Crop) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    // Not kept within a full circle: going from three quarters to four must not spin all the way back.
    var turns by rememberSaveable { mutableIntStateOf(quarterTurns) }
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember(attempt, turns) { mutableStateOf(false) }
    var controls by rememberSaveable { mutableStateOf(true) }
    val leaving = LocalScreenVisibilityScope.current?.transition?.targetState == EnterExitState.PostExit
    DarkScreenBars(visible = controls || leaving)

    // Zoom kept from before a turn could leave part of the screen empty, so each turn starts afresh.
    val zoom = key(attempt, turns) { rememberZoomableState() }
    val image = key(attempt, turns) { rememberZoomableImageState(zoom) }
    val zoomedIn by remember(zoom) { derivedStateOf { (zoom.zoomFraction ?: 0f) > 0.01f } }

    val description = wallpaper.description()
    val zooming = zoomActions(zoom)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        CropFrame(
            wallpaper = wallpaper,
            fullImages = fullImages,
            screen = screen,
            turns = turns,
            showStill = !image.isImageDisplayed,
            modifier = Modifier
                .align(Alignment.Center)
                .semantics {
                    contentDescription = description
                    customActions = zooming
                }
                // Until the image is there to take them itself.
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.toggle_controls),
                ) { controls = !controls },
        ) {
            key(attempt, turns) {
                ZoomableAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(wallpaper.path)
                        .memoryCacheKey(wallpaper.path)
                        .listener(onError = { _, _ -> failed = true })
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    state = image,
                    imageLoader = fullImages,
                    contentScale = ContentScale.Crop,
                    onClick = { controls = !controls },
                    onDoubleClick = ZoomOnDoubleTap,
                )
            }
        }
        if (failed) FullImageError(onRetry = { attempt++ }, Modifier.align(Alignment.Center).padding(16.dp))

        val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(fade),
            exit = fadeOut(fade),
        ) {
            CropTopBar(
                zoomedIn = zoomedIn,
                onTurn = { turns += it },
                onResetZoom = { scope.launch { zoom.resetZoom() } },
                onBack = onBack,
            )
        }
        Column(
            Modifier.align(Alignment.BottomCenter).stableNavigationBarsPadding().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FullImageIndicator(
                loading = !failed && !image.isImageDisplayed,
                modifier = Modifier.align(Alignment.Start).padding(bottom = 16.dp),
            )
            SnackbarHost(snackbar)
            AnimatedVisibility(visible = controls, enter = fadeIn(fade), exit = fadeOut(fade)) {
                TargetPanel(
                    enabled = image.isImageDisplayed,
                    applying = applying,
                    onSelect = { target -> zoom.crop(turns)?.let { onSet(target, it) } },
                )
            }
        }
    }
}

/**
 * An area shaped like the screen, as large as fits: all of the window, except in split screen or
 * with a phone on its side. [image] is laid out for the wallpaper lying on its side when it is turned
 * that way, and then drawn turned, which turns touches along with it.
 */
@Composable
private fun CropFrame(
    wallpaper: Wallpaper,
    fullImages: ImageLoader,
    screen: IntSize,
    turns: Int,
    showStill: Boolean,
    modifier: Modifier,
    image: @Composable () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val sideways = turns.mod(2) == 1
    val angle by animateFloatAsState(turns * 90f, motion.defaultSpatialSpec(), label = "turn")
    BoxWithConstraints(
        modifier.aspectRatio(screen.width.toFloat() / screen.height).clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val width = wallpaper.width.coerceAtLeast(1).toFloat()
        val height = wallpaper.height.coerceAtLeast(1).toFloat()
        // How large the wallpaper has to be to fill the frame, upright and on its side.
        val upright = max(constraints.maxWidth / width, constraints.maxHeight / height)
        val onSide = max(constraints.maxWidth / height, constraints.maxHeight / width)
        val scale by animateFloatAsState(
            if (sideways) onSide / upright else 1f,
            motion.defaultSpatialSpec(),
            label = "turned size",
        )
        with(LocalDensity.current) {
            StillImage(
                wallpaper = wallpaper,
                fullImages = fullImages,
                visible = showStill,
                turned = {
                    rotationZ = angle
                    scaleX = scale
                    scaleY = scale
                },
                modifier = Modifier.requiredSize((width * upright).toDp(), (height * upright).toDp()),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                // Described by what is around it. On its own it would be a second stop without a name.
                .clearAndSetSemantics {}
                .graphicsLayer {
                    rotationZ = angle
                    // Lying on its side the image is already laid out at its new size.
                    val turned = if (sideways) scale * upright / onSide else scale
                    scaleX = turned
                    scaleY = turned
                }
                .swapSides(sideways),
        ) { image() }
    }
}

@Composable
private fun CropTopBar(zoomedIn: Boolean, onTurn: (Int) -> Unit, onResetZoom: () -> Unit, onBack: () -> Unit) {
    TopAppBar(
        title = { ScreenTitle(stringResource(R.string.crop_title)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
            }
        },
        actions = {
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
        },
        windowInsets = topBarInsets,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Black.copy(alpha = 0.6f),
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White,
        ),
    )
}

@Composable
private fun TargetPanel(enabled: Boolean, applying: Boolean, onSelect: (WallpaperTarget) -> Unit) {
    Surface(
        Modifier.widthIn(max = 480.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.crop_hint),
                Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (applying) {
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val button = Modifier.weight(1f).heightIn(min = 48.dp)
                    val padding = PaddingValues(horizontal = 8.dp)
                    FilledTonalButton({ onSelect(WallpaperTarget.HOME) }, button, enabled, contentPadding = padding) {
                        FittingLabel(R.string.crop_home)
                    }
                    FilledTonalButton({ onSelect(WallpaperTarget.LOCK) }, button, enabled, contentPadding = padding) {
                        FittingLabel(R.string.crop_lock)
                    }
                    Button({ onSelect(WallpaperTarget.BOTH) }, button, enabled, contentPadding = padding) {
                        FittingLabel(R.string.crop_both)
                    }
                }
            }
        }
    }
}

/** Smaller rather than cut off, where the text is large or the word is long. */
@Composable
private fun FittingLabel(@StringRes text: Int) {
    val style = LocalTextStyle.current
    Text(
        stringResource(text),
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize),
        maxLines = 1,
        style = style,
    )
}

/** The part on screen, or null while there is no image yet. */
@OptIn(ExperimentalTelephotoApi::class)
private fun ZoomableState.crop(turns: Int): Crop? = with(coordinateSystem) {
    val bounds = contentBounds(clipToViewport = false)
    if (bounds.isSpecified) cropOf(bounds.rectIn(CoordinateSpace.Viewport), viewportSize, turns) else null
}

/** [image] is where the whole wallpaper would be drawn around the [viewport] that shows part of it. */
fun cropOf(image: Rect, viewport: Size, turns: Int): Crop? {
    if (image.width <= 0f || image.height <= 0f) return null
    return Crop(
        left = ((0f - image.left) / image.width).coerceIn(0f, 1f),
        top = ((0f - image.top) / image.height).coerceIn(0f, 1f),
        right = ((viewport.width - image.left) / image.width).coerceIn(0f, 1f),
        bottom = ((viewport.height - image.top) / image.height).coerceIn(0f, 1f),
        quarterTurns = turns.mod(4),
    )
}

/**
 * The whole screen in pixels, even if the app has only part of it. Phones count as upright however
 * they are held, since that is how their home screen is; tablets as they are held now.
 */
@Composable
fun wallpaperScreenSize(): IntSize {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current.density
    return remember(context, configuration, density) {
        val size = context.screenSize()
        val phone = min(size.width, size.height) / density < 600
        if (phone && size.width > size.height) IntSize(size.height, size.width) else size
    }
}

private fun Context.screenSize(): IntSize {
    val manager = getSystemService(WindowManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        return manager.maximumWindowMetrics.bounds.let { IntSize(it.width(), it.height()) }
    }
    val metrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    manager.defaultDisplay.getRealMetrics(metrics)
    return IntSize(metrics.widthPixels, metrics.heightPixels)
}
