package pt.aguiarvieira.fram3.ui.feed

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.toApiError
import pt.aguiarvieira.fram3.ui.common.ErrorPanel
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.filter.FilterSheet
import pt.aguiarvieira.fram3.ui.filter.label

sealed interface FeedMode {
    data object Explore : FeedMode
    data object Search : FeedMode
    data class Results(val title: String, val onBack: () -> Unit) : FeedMode
}

@get:StringRes
val Sorting.label: Int
    get() = when (this) {
        Sorting.LATEST -> R.string.sort_latest
        Sorting.HOT -> R.string.sort_hot
        Sorting.TOPLIST -> R.string.sort_toplist
        Sorting.RANDOM -> R.string.sort_random
        Sorting.RELEVANCE -> R.string.sort_relevance
        Sorting.VIEWS -> R.string.sort_views
        Sorting.FAVORITES -> R.string.sort_favorites
    }

private val exploreSortings = listOf(Sorting.HOT, Sorting.LATEST, Sorting.TOPLIST, Sorting.RANDOM)

@Composable
fun FeedScreen(
    container: AppContainer,
    mode: FeedMode,
    initialParams: SearchParams,
    onOpenWallpaper: (String) -> Unit,
    onOpenAccount: () -> Unit,
) {
    val viewModel: FeedViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                FeedViewModel(createSavedStateHandle(), initialParams, container.api, container.apiKeyStore)
            }
        },
    )
    val params by viewModel.params.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    var filtersOpen by rememberSaveable { mutableStateOf(false) }

    FeedContent(
        mode = mode,
        params = params,
        wallpapers = viewModel.wallpapers.collectAsLazyPagingItems(),
        onParamsChange = viewModel::update,
        onOpenFilters = { filtersOpen = true },
        onOpenWallpaper = onOpenWallpaper,
        onOpenAccount = onOpenAccount,
    )

    if (filtersOpen) {
        FilterSheet(
            params = params,
            hasKey = hasKey,
            onApply = {
                viewModel.update(it)
                filtersOpen = false
            },
            onDismiss = { filtersOpen = false },
            onOpenAccount = {
                filtersOpen = false
                onOpenAccount()
            },
        )
    }
}

@Composable
fun FeedContent(
    mode: FeedMode,
    params: SearchParams,
    wallpapers: LazyPagingItems<Wallpaper>,
    onParamsChange: (SearchParams) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenWallpaper: (String) -> Unit,
    onOpenAccount: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = if (mode == FeedMode.Search) Modifier else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            when (mode) {
                FeedMode.Explore -> LargeFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    subtitle = { Text(stringResource(R.string.explore_subtitle)) },
                    actions = { FilterButton(params, onOpenFilters) },
                    scrollBehavior = scrollBehavior,
                )
                FeedMode.Search -> SearchHeader(params, onParamsChange, onOpenFilters)
                is FeedMode.Results -> MediumFlexibleTopAppBar(
                    title = { Text(mode.title) },
                    navigationIcon = {
                        IconButton(onClick = mode.onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = { FilterButton(params, onOpenFilters) },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (mode == FeedMode.Explore) {
                SortingButtons(params.sorting) { onParamsChange(params.copy(sorting = it)) }
            }
            WallpaperGrid(wallpapers, onOpenWallpaper, onOpenAccount, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FilterButton(params: SearchParams, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        val count = params.activeFilterCount
        BadgedBox(badge = { if (count > 0) Badge { Text(count.toString()) } }) {
            Icon(Icons.Rounded.Tune, stringResource(R.string.filters))
        }
    }
}

@Composable
private fun SearchHeader(params: SearchParams, onParamsChange: (SearchParams) -> Unit, onOpenFilters: () -> Unit) {
    var text by rememberSaveable(params.query) { mutableStateOf(params.query) }
    val focusManager = LocalFocusManager.current
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            text = ""
                            onParamsChange(params.copy(query = ""))
                        },
                    ) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(percent = 50),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    onParamsChange(params.copy(query = text.trim()))
                },
            ),
        )
        FilterButton(params, onOpenFilters)
    }
}

/** The Expressive "connected button group": the selected button morphs into a pill. */
@Composable
private fun SortingButtons(selected: Sorting, onSelect: (Sorting) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        exploreSortings.forEachIndexed { index, sorting ->
            ToggleButton(
                checked = sorting == selected,
                onCheckedChange = { onSelect(sorting) },
                modifier = Modifier.semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    exploreSortings.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(stringResource(sorting.label)) }
        }
    }
}

@Composable
private fun WallpaperGrid(
    wallpapers: LazyPagingItems<Wallpaper>,
    onOpenWallpaper: (String) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh = wallpapers.loadState.refresh
    if (wallpapers.itemCount == 0) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (refresh) {
                is LoadState.Loading -> ContainedLoadingIndicator()
                is LoadState.Error -> ErrorPanel(refresh.error.toApiError(), wallpapers::retry, onOpenAccount)
                is LoadState.NotLoading -> MessagePanel(
                    icon = Icons.Rounded.ImageSearch,
                    title = stringResource(R.string.empty_title),
                    body = stringResource(R.string.empty_body),
                )
            }
        }
        return
    }

    val pullState = rememberPullToRefreshState()
    val refreshing = refresh is LoadState.Loading
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = wallpapers::refresh,
        modifier = modifier.fillMaxSize(),
        state = pullState,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(wallpapers.itemCount, key = wallpapers.itemKey { it.id }) { index ->
                wallpapers[index]?.let { WallpaperCard(it, onClick = { onOpenWallpaper(it.id) }) }
            }
            when (val append = wallpapers.loadState.append) {
                is LoadState.Loading -> item(span = StaggeredGridItemSpan.FullLine) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        ContainedLoadingIndicator()
                    }
                }
                is LoadState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(append.error.toApiError().message))
                        TextButton(onClick = wallpapers::retry) { Text(stringResource(R.string.retry)) }
                    }
                }
                is LoadState.NotLoading -> Unit
            }
        }
    }
}

@Composable
private fun WallpaperCard(wallpaper: Wallpaper, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            // Very long or wide wallpapers would otherwise take over the grid.
            .aspectRatio((wallpaper.width.toFloat() / wallpaper.height.coerceAtLeast(1)).coerceIn(0.5f, 2.2f))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = MaterialTheme.shapes.large,
        interactionSource = interactionSource,
    ) {
        AsyncImage(
            model = wallpaper.thumbs.original,
            contentDescription = wallpaper.description(),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().background(wallpaper.placeholderColor()),
        )
    }
}

@Composable
fun Wallpaper.description(): String =
    stringResource(R.string.wallpaper_description, stringResource(category.label), resolution)

/** The wallpaper's main color, shown while the image loads. */
@Composable
fun Wallpaper.placeholderColor(): Color {
    val fallback = MaterialTheme.colorScheme.surfaceContainerHigh
    return remember(colors, fallback) {
        colors.firstOrNull()?.let { runCatching { Color(it.toColorInt()) }.getOrNull() } ?: fallback
    }
}
