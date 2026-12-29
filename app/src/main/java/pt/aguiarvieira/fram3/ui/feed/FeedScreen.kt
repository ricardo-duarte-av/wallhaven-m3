package pt.aguiarvieira.fram3.ui.feed

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.Report
import pt.aguiarvieira.fram3.data.ReportReason
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.linkHandling
import pt.aguiarvieira.fram3.data.openLinkSettings
import pt.aguiarvieira.fram3.data.toApiError
import pt.aguiarvieira.fram3.ui.block.ReportMenu
import pt.aguiarvieira.fram3.ui.block.write
import pt.aguiarvieira.fram3.ui.common.Avatar
import pt.aguiarvieira.fram3.ui.common.CountIfNsfw
import pt.aguiarvieira.fram3.ui.common.ErrorPanel
import pt.aguiarvieira.fram3.ui.common.HidingHeader
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.common.SkeletonGrid
import pt.aguiarvieira.fram3.ui.common.asPixels
import pt.aguiarvieira.fram3.ui.common.colorNames
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.common.cardKey
import pt.aguiarvieira.fram3.ui.common.sharedContainer
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.filter.FilterBar
import pt.aguiarvieira.fram3.ui.filter.FilterSheet
import pt.aguiarvieira.fram3.ui.filter.label
import pt.aguiarvieira.fram3.ui.subscriptions.SubscribeButton
import pt.aguiarvieira.fram3.ui.subscriptions.SubscribeIconButton
import pt.aguiarvieira.fram3.ui.subscriptions.SubscribeViewModel
import pt.aguiarvieira.fram3.ui.theme.PrepareColors

sealed interface FeedMode {
    data object Explore : FeedMode

    /** [recent] and [saved] are what was searched for before, shown while typing. */
    data class Search(
        val recent: List<String> = emptyList(),
        val saved: List<SearchParams> = emptyList(),
        val onSearched: (String) -> Unit = {},
        val onRemoveRecent: (String) -> Unit = {},
        val onClearRecent: () -> Unit = {},
        val onToggleSaved: (SearchParams) -> Unit = {},
        val isSubscribed: (SearchParams) -> Boolean = { false },
        val onToggleSubscribed: (SearchParams) -> Unit = {},
    ) : FeedMode

    /** [category] is the kind of tag, and [alias] its other names with commas between them. */
    data class Tag(val name: String, val category: String?, val alias: String?, val onBack: () -> Unit) : FeedMode

    /** [own] is whether it belongs to the user of the app. */
    data class Collection(val title: String, val onBack: () -> Unit, val own: Boolean = false) : FeedMode

    /** The results of a search on a page of their own. */
    data class Results(val title: String, val onBack: () -> Unit) : FeedMode

    /** Wallpapers with a color, which is the one in the parameters: it can be changed in the filters. */
    data class Color(val onBack: () -> Unit) : FeedMode
    data class Profile(
        val username: String,
        val avatarUrl: String?,
        val onBack: () -> Unit,
        val onOpenAvatar: () -> Unit,
        val onOpenCollections: () -> Unit,
    ) : FeedMode
}

/** What the user can subscribe to on this page, with the filters in [params], if anything. */
private fun FeedMode.subscription(params: SearchParams): Subscription? = when (this) {
    is FeedMode.Tag -> Subscription.tag(name, params)
    is FeedMode.Profile -> Subscription.user(username, avatarUrl, params)
    is FeedMode.Collection -> if (own) null else Subscription.collection(title, params)
    is FeedMode.Results -> Subscription.search(params)
    FeedMode.Explore, is FeedMode.Search, is FeedMode.Color -> null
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
    /** Shows exactly what [initialParams] say, not the default filters. */
    fixed: Boolean = false,
) {
    val viewModel: FeedViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                FeedViewModel(
                    savedState = createSavedStateHandle(),
                    initialParams = initialParams,
                    api = container.api,
                    apiKeyStore = container.apiKeyStore,
                    filterDefaults = if (fixed) null else container.filterDefaults,
                    lastResults = container.lastResults,
                    alsoShow = alsoShow,
                    // The user has chosen what is in their own collections.
                    hiddenIds = if (mode is FeedMode.Collection && mode.own) flowOf(emptySet()) else container.blocks.hiddenIds,
                )
            }
        },
    )
    val params by viewModel.params.collectAsStateWithLifecycle()
    val offline by viewModel.offline.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val subscribe: SubscribeViewModel = viewModel(
        factory = viewModelFactory { initializer { SubscribeViewModel(container.subscriptions) } },
    )
    val subscribedKeys by subscribe.keys.collectAsStateWithLifecycle()
    val subscription = remember(mode, params) { mode.subscription(params) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState { exploreSortings.size }
    val profile = mode as? FeedMode.Profile
    val blockedUsers by container.blocking.users.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val noEmailApp = stringResource(R.string.report_no_app)
    var links by remember { mutableStateOf(if (mode == FeedMode.Explore) context.linkHandling() else null) }
    if (mode == FeedMode.Explore) {
        LifecycleResumeEffect(context) {
            // The user may be coming back from Android's settings.
            links = context.linkHandling()
            onPauseOrDispose {}
        }
    }
    val settings = LocalAppSettings.current
    val shownLinks = links
    val missingLinks = shownLinks != null && shownLinks.partial &&
        !settings.linksNoticeDismissed.containsAll(shownLinks.missing)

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
        offline = offline,
        subscribed = subscription?.let { it.key in subscribedKeys },
        onToggleSubscribed = { subscription?.let(subscribe::toggle) },
        blocked = blockedUsers.any { it.username.equals(profile?.username, ignoreCase = true) },
        onBlock = { profile?.let { container.blocking.block(it.username, it.avatarUrl) } },
        onUnblock = { profile?.let { container.blocking.unblock(it.username) } },
        onReport = { reason ->
            if (!context.write(Report(reason, uploader = profile?.username, wallpaperUrl = null))) {
                scope.launch { snackbar.showSnackbar(noEmailApp, duration = SnackbarDuration.Long) }
            }
        },
        snackbar = snackbar,
        missingLinks = missingLinks,
        onOpenLinkSettings = { context.openLinkSettings() },
        onDismissLinks = {
            shownLinks?.let { scope.launch { container.appSettings.save(settings.copy(linksNoticeDismissed = it.missing)) } }
        },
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
    /** The Explore feeds that show earlier results, and when those were saved. */
    offline: Map<Sorting, Long> = emptyMap(),
    /** Null where there is nothing to subscribe to. */
    subscribed: Boolean? = null,
    onToggleSubscribed: () -> Unit = {},
    /** Whether the uploader whose page this is is blocked. */
    blocked: Boolean = false,
    onBlock: () -> Unit = {},
    onUnblock: () -> Unit = {},
    onReport: (ReportReason) -> Unit = {},
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    /** In Explore: some links to wallpapers open in the browser, as the user chose only some addresses. */
    missingLinks: Boolean = false,
    onOpenLinkSettings: () -> Unit = {},
    onDismissLinks: () -> Unit = {},
) {
    var text by rememberSaveable(params.query) { mutableStateOf(params.query) }
    var typing by remember { mutableStateOf(false) }
    val header = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(header, canScroll = { !typing })
    val showHeaderSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(header, pagerState) {
        // Another tab, or a tap on the search field, starts with everything in sight again.
        snapshotFlow { pagerState.targetPage to typing }.drop(1).collectLatest {
            animate(header.heightOffset, 0f, animationSpec = showHeaderSpec) { offset, _ -> header.heightOffset = offset }
        }
    }
    val focusManager = LocalFocusManager.current
    val stopTyping = {
        focusManager.clearFocus()
        typing = false
    }
    val search: (String) -> Unit = { words ->
        stopTyping()
        text = words.trim()
        if (mode is FeedMode.Search && words.isNotBlank()) mode.onSearched(words)
        onParamsChange(params.searchFor(words))
    }
    BackHandler(enabled = typing) {
        stopTyping()
        text = params.query
    }

    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.search_saved)
    val removedMessage = stringResource(R.string.search_removed)
    val undo = stringResource(R.string.undo)
    fun toggleSaved(mode: FeedMode.Search, search: SearchParams) {
        val remove = search.toSave() in mode.saved
        mode.onToggleSaved(search)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = if (remove) removedMessage else savedMessage,
                actionLabel = if (remove) undo else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) mode.onToggleSaved(search)
        }
    }

    val subscribedMessage = stringResource(R.string.subscribed_message)
    val unsubscribedMessage = stringResource(R.string.unsubscribed)
    fun toggleSubscribed(wasOn: Boolean, toggle: () -> Unit) {
        toggle()
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = if (wasOn) unsubscribedMessage else subscribedMessage,
                actionLabel = if (wasOn) undo else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) toggle()
        }
    }
    val subscribeButton = @Composable {
        if (subscribed != null) {
            SubscribeIconButton(subscribed) { toggleSubscribed(subscribed, onToggleSubscribed) }
        }
    }

    val isExplore = mode == FeedMode.Explore
    val isCollection = mode is FeedMode.Collection
    // A profile starts with who it is, so its filters are in the list, below that.
    val filtersInList = mode is FeedMode.Profile
    val filterBar = @Composable { modifier: Modifier ->
        val sorting = if (isExplore) exploreSortings[pagerState.targetPage] else params.sorting
        FilterBar(
            params = params,
            showSorting = !isExplore && !isCollection,
            showRange = sorting == Sorting.TOPLIST && !isCollection,
            hasKey = hasKey,
            onParamsChange = onParamsChange,
            onOpenAccount = onOpenAccount,
            modifier = modifier,
            showCategories = !isCollection,
            sortingAction = {
                if (mode is FeedMode.Search) {
                    SaveSearchButton(params.toSave() in mode.saved) { toggleSaved(mode, params) }
                }
            },
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbar, Modifier.imePadding()) },
        topBar = {
            HidingHeader(header) {
                when (mode) {
                    FeedMode.Explore -> Column {
                        TopAppBar(
                            title = { ScreenTitle(stringResource(R.string.app_name)) },
                            actions = { FilterButton(params, onOpenFilters) },
                        )
                        FeedTabs(pagerState)
                    }
                    is FeedMode.Search -> SearchHeader(
                        text = text,
                        onTextChange = { text = it },
                        onFocus = { typing = true },
                        onSearch = { search(text) },
                        onClear = {
                            text = ""
                            onParamsChange(params.searchFor(""))
                        },
                        filterButton = { FilterButton(params, onOpenFilters) },
                    )
                    is FeedMode.Tag -> TopAppBar(
                        title = { ScreenTitle(mode.name) },
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = {
                            subscribeButton()
                            FilterButton(params, onOpenFilters)
                        },
                    )
                    is FeedMode.Color -> TopAppBar(
                        title = { ColorTitle(params.color) },
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = { FilterButton(params, onOpenFilters) },
                    )
                    // Wallhaven only filters collections by content, so there is no filter button.
                    is FeedMode.Collection -> TopAppBar(
                        title = { ScreenTitle(mode.title) },
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = { subscribeButton() },
                    )
                    is FeedMode.Results -> TopAppBar(
                        title = { ScreenTitle(mode.title.ifEmpty { stringResource(R.string.search_everything) }) },
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = {
                            subscribeButton()
                            FilterButton(params, onOpenFilters)
                        },
                    )
                    is FeedMode.Profile -> TopAppBar(
                        title = {},
                        navigationIcon = { BackButton(mode.onBack) },
                        actions = {
                            if (!blocked) {
                                FilterButton(params, onOpenFilters)
                                ReportMenu(
                                    uploader = mode.username,
                                    aboutUploader = true,
                                    onReport = { reason, block ->
                                        onReport(reason)
                                        if (block) onBlock()
                                    },
                                    onBlock = onBlock,
                                )
                            }
                        },
                    )
                }
                if (!filtersInList && !typing) filterBar(Modifier.padding(horizontal = 16.dp))
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (mode) {
            FeedMode.Explore -> Column(modifier) {
                if (missingLinks) LinksNotice(onOpenLinkSettings, onDismissLinks)
                ExplorePager(pagerState, Modifier.weight(1f).fillMaxWidth(), feed, offline, onOpenWallpaper, onOpenAccount)
            }
            is FeedMode.Search -> Box(modifier) {
                WallpaperGrid(
                    wallpapers = feed(null),
                    onOpenWallpaper = { onOpenWallpaper(it, "search") },
                    origin = "search",
                    onOpenAccount = onOpenAccount,
                )
                // Over the results, not instead of them, so they keep their place.
                if (typing) {
                    PastSearches(
                        mode = mode,
                        // The search that is on doesn't narrow the list, only what is typed after it.
                        filter = if (text == params.query) "" else text.trim(),
                        onSearch = search,
                        onOpenSaved = {
                            stopTyping()
                            text = it.query
                            onParamsChange(it)
                        },
                        onRemoveSaved = { toggleSaved(mode, it) },
                        onToggleSubscribed = { search ->
                            toggleSubscribed(mode.isSubscribed(search)) { mode.onToggleSubscribed(search) }
                        },
                    )
                }
            }
            is FeedMode.Tag -> WallpaperGrid(
                wallpapers = feed(null),
                onOpenWallpaper = { onOpenWallpaper(it, params.query) },
                origin = params.query,
                onOpenAccount = onOpenAccount,
                modifier = modifier,
                header = if (mode.category.isNullOrBlank() && mode.alias.isNullOrBlank()) null else ({ TagHeader(mode) }),
            )
            is FeedMode.Collection, is FeedMode.Color, is FeedMode.Results -> {
                val origin = when {
                    mode is FeedMode.Results -> "results"
                    else -> params.collection?.toString() ?: "color-${params.color}"
                }
                WallpaperGrid(
                    wallpapers = feed(null),
                    onOpenWallpaper = { onOpenWallpaper(it, origin) },
                    origin = origin,
                    onOpenAccount = onOpenAccount,
                    modifier = modifier,
                )
            }
            is FeedMode.Profile -> if (blocked) {
                MessagePanel(
                    icon = Icons.Rounded.Block,
                    title = stringResource(R.string.blocked_name, mode.username),
                    body = stringResource(R.string.blocked_profile_body),
                    modifier = modifier,
                    actionLabel = stringResource(R.string.unblock),
                    onAction = onUnblock,
                )
            } else WallpaperGrid(
                wallpapers = feed(null),
                onOpenWallpaper = { onOpenWallpaper(it, params.query) },
                origin = params.query,
                onOpenAccount = onOpenAccount,
                modifier = modifier,
                header = {
                    Column {
                        ProfileHeader(mode, subscribed) { toggleSubscribed(subscribed == true, onToggleSubscribed) }
                        filterBar(Modifier.padding(bottom = 8.dp))
                    }
                },
            )
        }
    }
}

@Composable
private fun FeedTabs(pagerState: PagerState) {
    val scope = rememberCoroutineScope()
    // As wide as the screen, and scrolls instead of cutting names off when the text is large.
    BoxWithConstraints {
        SecondaryScrollableTabRow(
            selectedTabIndex = pagerState.targetPage,
            edgePadding = 0.dp,
            minTabWidth = maxWidth / exploreSortings.size,
        ) {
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
}

/** The Explore feeds, one page per tab. */
@Composable
private fun ExplorePager(
    pagerState: PagerState,
    modifier: Modifier,
    feed: @Composable (Sorting?) -> LazyPagingItems<Wallpaper>,
    offline: Map<Sorting, Long>,
    onOpenWallpaper: OpenWallpaper,
    onOpenAccount: () -> Unit,
) = HorizontalPager(pagerState, modifier, key = { exploreSortings[it].name }) { page ->
    val sorting = exploreSortings[page]
    // Swiping past a tab must not spend a request on it: load it once it's the destination.
    var opened by rememberSaveable { mutableStateOf(pagerState.targetPage == page) }
    LaunchedEffect(pagerState.targetPage) { if (pagerState.targetPage == page) opened = true }
    if (opened) {
        val wallpapers = feed(sorting)
        Column(Modifier.fillMaxSize()) {
            offline[sorting]?.let { OfflineNotice(it, onRetry = wallpapers::refresh) }
            WallpaperGrid(wallpapers, { onOpenWallpaper(it, sorting.name) }, sorting.name, onOpenAccount)
        }
    } else {
        SkeletonGrid(contentPadding = PaddingValues(12.dp))
    }
}

/** Says that some links to wallpapers still open in the browser, as only some addresses are chosen. */
@Composable
private fun LinksNotice(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = colors.secondaryContainer,
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Link, null)
                Text(
                    stringResource(R.string.links_notice),
                    Modifier.weight(1f).padding(end = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(Modifier.align(Alignment.End)) {
                val buttonColors = ButtonDefaults.textButtonColors(contentColor = colors.onSecondaryContainer)
                TextButton(onClick = onDismiss, colors = buttonColors) { Text(stringResource(R.string.links_notice_dismiss)) }
                TextButton(onClick = onOpenSettings, colors = buttonColors) { Text(stringResource(R.string.notify_open_settings)) }
            }
        }
    }
}

@Composable
private fun OfflineNotice(savedAt: Long, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = colors.secondaryContainer,
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.CloudOff, null)
            val time = remember(savedAt) {
                DateUtils.getRelativeTimeSpanString(savedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
            }
            Text(
                stringResource(R.string.offline_results, time),
                Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSecondaryContainer),
            ) { Text(stringResource(R.string.retry)) }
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
private fun ColorTitle(hex: String?) {
    if (hex == null) {
        ScreenTitle(stringResource(R.string.color_any))
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(28.dp)
                .background(remember(hex) { Color("#$hex".toColorInt()) }, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
        ScreenTitle(stringResource(R.string.color_description, hex))
    }
}

@Composable
private fun ProfileHeader(profile: FeedMode.Profile, subscribed: Boolean?, onToggleSubscribed: () -> Unit) {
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            if (subscribed != null) SubscribeButton(subscribed, onToggleSubscribed)
            FilledTonalButton(onClick = profile.onOpenCollections) {
                Icon(Icons.Rounded.Collections, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.tab_collections))
            }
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

/** What a grid says when there is nothing in it, and optionally a button that helps. */
class EmptyGrid(
    val icon: ImageVector,
    @get:StringRes val title: Int,
    @get:StringRes val body: Int,
    @get:StringRes val action: Int? = null,
    val onAction: () -> Unit = {},
)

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
            columns = StaggeredGridCells.Adaptive(minSize = LocalAppSettings.current.gridSize.minWidth.dp),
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
            wallpaperCards(wallpapers, origin, onOpenWallpaper)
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

/** The wallpapers, and below them whether more are on their way. */
fun LazyStaggeredGridScope.wallpaperCards(
    wallpapers: LazyPagingItems<Wallpaper>,
    origin: String,
    onOpen: (Wallpaper) -> Unit,
) {
    items(wallpapers.itemCount, key = wallpapers.itemKey { it.id }) { index ->
        wallpapers[index]?.let { wallpaper ->
            WallpaperCard(wallpaper, cardKey(origin, wallpaper.id), wallpaperKey(origin, wallpaper.id)) {
                onOpen(wallpaper)
            }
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

@Composable
private fun GridStatus(wallpapers: LazyPagingItems<Wallpaper>, whenEmpty: EmptyGrid, onOpenAccount: () -> Unit) {
    when (val refresh = wallpapers.loadState.refresh) {
        is LoadState.Loading -> SkeletonGrid()
        is LoadState.Error -> ErrorPanel(refresh.error.toApiError(), wallpapers::retry, onOpenAccount)
        is LoadState.NotLoading -> MessagePanel(
            icon = whenEmpty.icon,
            title = stringResource(whenEmpty.title),
            body = stringResource(whenEmpty.body),
            actionLabel = whenEmpty.action?.let { stringResource(it) },
            onAction = whenEmpty.onAction,
        )
    }
}

/** The wallpapers to mark with a heart. Empty where that says nothing, as in the favorites themselves. */
val LocalFavoriteIds = compositionLocalOf { emptySet<String>() }

@Composable
private fun WallpaperCard(wallpaper: Wallpaper, containerKey: String, sharedKey: String, onClick: () -> Unit) {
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
            // The card grows into the details, and the image inside it moves to theirs.
            .sharedContainer(containerKey, MaterialTheme.shapes.large)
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
            // Clipped again: it is drawn on its own, outside the card, while it moves.
            modifier = Modifier
                .fillMaxSize()
                .sharedImage(sharedKey)
                .clip(MaterialTheme.shapes.large)
                .background(wallpaper.placeholderColor()),
        )
        // A Surface gives its children its own size.
        if (wallpaper.id in LocalFavoriteIds.current) {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
                Icon(
                    Icons.Rounded.Favorite,
                    stringResource(R.string.favorite),
                    Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape).padding(6.dp).size(16.dp),
                    tint = Color.White,
                )
            }
        }
    }
}

/**
 * The 300 px preview, never the full file. It is kept in memory under its address, so the details
 * screen can draw it in its first frame.
 */
@Composable
fun ThumbnailImage(wallpaper: Wallpaper, contentDescription: String?, modifier: Modifier = Modifier) {
    CountIfNsfw(wallpaper)
    val url = wallpaper.thumbs.original
    var loaded by remember(url) { mutableStateOf(false) }
    PrepareColors(url) { loaded }
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(url)
            .memoryCacheKey(url)
            .placeholderMemoryCacheKey(url)
            // Skipped when the image is already in memory.
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        onSuccess = { loaded = true },
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/** For screen readers: its tags where they are known, otherwise what sets it apart in a list. */
@Composable
fun Wallpaper.description(): String {
    val color = searchableColors.firstNotNullOfOrNull { colorNames[it] }
    val about = if (tags.isNotEmpty()) {
        tags.take(5).map { it.name }
    } else {
        listOfNotNull(stringResource(category.label), color?.let { stringResource(it) }, resolution.asPixels())
    }
    return stringResource(R.string.wallpaper_description, about.joinToString())
}

/** The wallpaper's main color, shown while the image loads. */
@Composable
fun Wallpaper.placeholderColor(): Color {
    val fallback = MaterialTheme.colorScheme.surfaceContainerHigh
    return remember(colors, fallback) {
        colors.firstOrNull()?.let { runCatching { Color(it.toColorInt()) }.getOrNull() } ?: fallback
    }
}
