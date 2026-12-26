package pt.aguiarvieira.fram3.ui.feed

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.toApiError
import pt.aguiarvieira.fram3.ui.common.Avatar
import pt.aguiarvieira.fram3.ui.common.ErrorPanel
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.SkeletonGrid
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.filter.FilterBar
import pt.aguiarvieira.fram3.ui.filter.FilterSheet
import pt.aguiarvieira.fram3.ui.filter.label

sealed interface FeedMode {
    data object Explore : FeedMode
    data object Search : FeedMode

    /** [category] is the kind of tag, and [alias] its other names with commas between them. */
    data class Tag(val name: String, val category: String?, val alias: String?, val onBack: () -> Unit) : FeedMode
    data class Collection(val title: String, val onBack: () -> Unit) : FeedMode
    data class Profile(
        val username: String,
        val avatarUrl: String?,
        val onBack: () -> Unit,
        val onOpenAvatar: () -> Unit,
        val onOpenCollections: () -> Unit,
    ) : FeedMode
}

/** The feeds in Explore, one tab each. */
val exploreSortings = listOf(Sorting.HOT, Sorting.LATEST, Sorting.TOPLIST, Sorting.RANDOM)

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

/** Called with a wallpaper and the list it was tapped in, as used by [wallpaperKey]. */
typealias OpenWallpaper = (wallpaper: Wallpaper, origin: String) -> Unit

@Composable
fun FeedScreen(
    container: AppContainer,
    mode: FeedMode,
    initialParams: SearchParams,
    onOpenWallpaper: OpenWallpaper,
    onOpenAccount: () -> Unit,
    alsoShow: FilterDefaults? = null,
) {
    val viewModel: FeedViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                FeedViewModel(
                    savedState = createSavedStateHandle(),
                    initialParams = initialParams,
                    api = container.api,
                    apiKeyStore = container.apiKeyStore,
                    filterDefaults = container.filterDefaults,
                    alsoShow = alsoShow,
                )
            }
        },
    )
    val params by viewModel.params.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState { exploreSortings.size }

    FeedContent(
        mode = mode,
        params = params,
        hasKey = hasKey,
        pagerState = pagerState,
        feed = { sorting -> remember(viewModel, sorting) { viewModel.feed(sorting) }.collectAsLazyPagingItems() },
        onParamsChange = viewModel::update,
        onOpenFilters = { filtersOpen = true },
        onOpenWallpaper = { wallpaper, origin ->
            container.openLists[origin] = viewModel.feed(exploreSortings.find { it.name == origin })
            onOpenWallpaper(wallpaper, origin)
        },
        onOpenAccount = onOpenAccount,
    )

    if (filtersOpen) {
        FilterSheet(
            params = params,
            onApply = {
                viewModel.update(it)
                filtersOpen = false
            },
            onDismiss = { filtersOpen = false },
        )
    }
}

@Composable
fun FeedContent(
    mode: FeedMode,
    params: SearchParams,
    hasKey: Boolean,
    pagerState: PagerState,
    /** Results sorted a given way, or as [params] says for null. */
    feed: @Composable (Sorting?) -> LazyPagingItems<Wallpaper>,
    onParamsChange: (SearchParams) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenWallpaper: OpenWallpaper,
    onOpenAccount: () -> Unit,
) {
    val collapsing = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pinned = TopAppBarDefaults.pinnedScrollBehavior()
    val scrollBehavior = if (mode is FeedMode.Tag) collapsing else pinned
    // The same color as the tabs and chips below the bar, so they read as one header.
    val headerColors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surface)
    Scaffold(
        modifier = if (mode == FeedMode.Search) Modifier else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                when (mode) {
                    FeedMode.Explore -> Column {
                        TopAppBar(
                            title = {
                                Text(
                                    stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                )
                            },
                            actions = { FilterButton(params, onOpenFilters) },
                            colors = headerColors,
                            scrollBehavior = scrollBehavior,
                        )
                        FeedTabs(pagerState)
                    }
                    FeedMode.Search -> SearchHeader(params, onParamsChange, onOpenFilters)
                    is FeedMode.Tag -> MediumFlexibleTopAppBar(
                        title = { Text(mode.name) },
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = { FilterButton(params, onOpenFilters) },
                        colors = headerColors,
                        scrollBehavior = scrollBehavior,
                    )
                    // Wallhaven only filters collections by content, so there is no filter button.
                    is FeedMode.Collection -> TopAppBar(
                        title = { Text(mode.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        navigationIcon = { BackButton(mode.onBack) },
                        colors = headerColors,
                        scrollBehavior = scrollBehavior,
                    )
                    is FeedMode.Profile -> TopAppBar(
                        title = {},
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = { FilterButton(params, onOpenFilters) },
                        colors = headerColors,
                        scrollBehavior = scrollBehavior,
                    )
                }
                val isExplore = mode == FeedMode.Explore
                val isCollection = mode is FeedMode.Collection
                val sorting = if (isExplore) exploreSortings[pagerState.targetPage] else params.sorting
                FilterBar(
                    params = params,
                    showSorting = !isExplore && !isCollection,
                    showRange = sorting == Sorting.TOPLIST && !isCollection,
                    hasKey = hasKey,
                    onParamsChange = onParamsChange,
                    onOpenAccount = onOpenAccount,
                    showCategories = !isCollection,
                )
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (mode) {
            FeedMode.Explore -> HorizontalPager(pagerState, modifier, key = { exploreSortings[it].name }) { page ->
                val sorting = exploreSortings[page]
                // Swiping past a tab must not spend a request on it: load it once it's the destination.
                var opened by rememberSaveable { mutableStateOf(pagerState.targetPage == page) }
                LaunchedEffect(pagerState.targetPage) { if (pagerState.targetPage == page) opened = true }
                if (opened) {
                    WallpaperGrid(feed(sorting), { onOpenWallpaper(it, sorting.name) }, sorting.name, onOpenAccount)
                } else {
                    SkeletonGrid(contentPadding = PaddingValues(12.dp))
                }
            }
            FeedMode.Search -> WallpaperGrid(
                wallpapers = feed(null),
                onOpenWallpaper = { onOpenWallpaper(it, "search") },
                origin = "search",
                onOpenAccount = onOpenAccount,
                modifier = modifier,
            )
            is FeedMode.Tag -> WallpaperGrid(
                wallpapers = feed(null),
                onOpenWallpaper = { onOpenWallpaper(it, params.query) },
                origin = params.query,
                onOpenAccount = onOpenAccount,
                modifier = modifier,
                header = if (mode.category.isNullOrBlank() && mode.alias.isNullOrBlank()) null else ({ TagHeader(mode) }),
            )
            is FeedMode.Collection -> {
                val origin = params.collection.toString()
                WallpaperGrid(
                    wallpapers = feed(null),
                    onOpenWallpaper = { onOpenWallpaper(it, origin) },
                    origin = origin,
                    onOpenAccount = onOpenAccount,
                    modifier = modifier,
                )
            }
            is FeedMode.Profile -> WallpaperGrid(
                wallpapers = feed(null),
                onOpenWallpaper = { onOpenWallpaper(it, params.query) },
                origin = params.query,
                onOpenAccount = onOpenAccount,
                modifier = modifier,
                header = { ProfileHeader(mode) },
            )
        }
    }
}

@Composable
private fun FeedTabs(pagerState: PagerState) {
    val scope = rememberCoroutineScope()
    SecondaryTabRow(selectedTabIndex = pagerState.targetPage) {
        exploreSortings.forEachIndexed { index, sorting ->
            Tab(
                selected = index == pagerState.targetPage,
                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                text = { Text(stringResource(sorting.label), maxLines = 1) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Popular tags have dozens of other names, so they are cut short until tapped. */
@Composable
private fun TagHeader(tag: FeedMode.Tag) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (!tag.category.isNullOrBlank()) {
            Text(
                stringResource(R.string.tag_category, tag.category),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (!tag.alias.isNullOrBlank()) {
            Text(
                stringResource(R.string.tag_aliases, tag.alias),
                Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(
                        onClickLabel = stringResource(if (expanded) R.string.show_less else R.string.show_more),
                    ) { expanded = !expanded }
                    .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileHeader(profile: FeedMode.Profile) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(
            profile.username,
            profile.avatarUrl,
            size = 144.dp,
            onClick = profile.onOpenAvatar.takeIf { profile.avatarUrl != null },
        )
        Text(
            profile.username,
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLargeEmphasized,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(onClick = profile.onOpenCollections) {
            Icon(Icons.Rounded.Collections, null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.tab_collections))
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
    }
}

/** Filled while filters are on. Not a badge: that would look like something unread. */
@Composable
private fun FilterButton(params: SearchParams, onClick: () -> Unit) {
    if (params.hasActiveFilters) {
        FilledTonalIconButton(onClick = onClick) {
            Icon(Icons.Rounded.Tune, stringResource(R.string.filters_on))
        }
    } else {
        IconButton(onClick = onClick) { Icon(Icons.Rounded.Tune, stringResource(R.string.filters)) }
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
                            onParamsChange(params.searchFor(""))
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
                    onParamsChange(params.searchFor(text))
                },
            ),
        )
        FilterButton(params, onOpenFilters)
    }
}

/** What a grid says when there is nothing in it. */
data class EmptyGrid(val icon: ImageVector, @get:StringRes val title: Int, @get:StringRes val body: Int)

private val noResults = EmptyGrid(Icons.Rounded.ImageSearch, R.string.empty_title, R.string.empty_body)

/** With a [header], loading and error messages appear below it instead of replacing the whole list. */
@Composable
fun WallpaperGrid(
    wallpapers: LazyPagingItems<Wallpaper>,
    onOpenWallpaper: (Wallpaper) -> Unit,
    origin: String,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    /** Whether pulling down loads the list again. */
    refreshable: Boolean = true,
    whenEmpty: EmptyGrid = noResults,
) {
    val empty = wallpapers.itemCount == 0
    if (empty && header == null) {
        if (wallpapers.loadState.refresh is LoadState.Loading) {
            SkeletonGrid(modifier, contentPadding = PaddingValues(12.dp))
            return
        }
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { GridStatus(wallpapers, whenEmpty, onOpenAccount) }
        return
    }

    val pullState = rememberPullToRefreshState()
    val refreshing = !empty && wallpapers.loadState.refresh is LoadState.Loading
    Box(
        modifier.fillMaxSize().pullToRefresh(
            isRefreshing = refreshing,
            state = pullState,
            enabled = refreshable,
            onRefresh = wallpapers::refresh,
        ),
    ) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (header != null) item(key = "header", span = StaggeredGridItemSpan.FullLine) { header() }
            if (empty) {
                item(key = "status", span = StaggeredGridItemSpan.FullLine) {
                    Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
                        GridStatus(wallpapers, whenEmpty, onOpenAccount)
                    }
                }
            }
            items(wallpapers.itemCount, key = wallpapers.itemKey { it.id }) { index ->
                wallpapers[index]?.let { wallpaper ->
                    WallpaperCard(wallpaper, wallpaperKey(origin, wallpaper.id)) { onOpenWallpaper(wallpaper) }
                }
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
        if (refreshable) {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun GridStatus(wallpapers: LazyPagingItems<Wallpaper>, whenEmpty: EmptyGrid, onOpenAccount: () -> Unit) {
    when (val refresh = wallpapers.loadState.refresh) {
        is LoadState.Loading -> SkeletonGrid()
        is LoadState.Error -> ErrorPanel(refresh.error.toApiError(), wallpapers::retry, onOpenAccount)
        is LoadState.NotLoading -> MessagePanel(
            icon = whenEmpty.icon,
            title = stringResource(whenEmpty.title),
            body = stringResource(whenEmpty.body),
        )
    }
}

@Composable
private fun WallpaperCard(wallpaper: Wallpaper, sharedKey: String, onClick: () -> Unit) {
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
            .sharedImage(sharedKey)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = MaterialTheme.shapes.large,
        interactionSource = interactionSource,
    ) {
        ThumbnailImage(
            wallpaper,
            contentDescription = wallpaper.description(),
            modifier = Modifier.fillMaxSize().background(wallpaper.placeholderColor()),
        )
    }
}

/**
 * The 300 px preview, never the full file. It is kept in memory under its address, so the details
 * screen can draw it in its first frame.
 */
@Composable
fun ThumbnailImage(wallpaper: Wallpaper, contentDescription: String?, modifier: Modifier = Modifier) {
    val url = wallpaper.thumbs.original
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(url)
            .memoryCacheKey(url)
            .placeholderMemoryCacheKey(url)
            // Skipped when the image is already in memory.
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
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
