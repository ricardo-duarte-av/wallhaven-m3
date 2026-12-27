package pt.aguiarvieira.fram3.ui.subscriptions

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.CheckResult
import pt.aguiarvieira.fram3.data.Removed
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.SubscriptionKind
import pt.aguiarvieira.fram3.data.SubscriptionNotifier
import pt.aguiarvieira.fram3.data.SubscriptionState
import pt.aguiarvieira.fram3.data.SubscriptionsStore
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.Avatar
import pt.aguiarvieira.fram3.ui.common.LocalList
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.common.keptInOrder
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.feed.EmptyGrid
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.WallpaperGrid
import pt.aguiarvieira.fram3.ui.feed.summary

private const val ORIGIN = "subscriptions"

/** With [undo], the message offers to put that back. */
class SubscriptionMessage(@get:StringRes val text: Int, val undo: Removed? = null)

class SubscriptionsViewModel(private val store: SubscriptionsStore) : ViewModel() {
    val news = LocalList(store.news, viewModelScope)

    /** Null while they are being read. */
    val subscriptions: StateFlow<List<SubscriptionState>?> =
        store.all.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val checking: StateFlow<Boolean> = store.checking

    private val _messages = Channel<SubscriptionMessage>(Channel.BUFFERED)

    /** To show once each. */
    val messages = _messages.receiveAsFlow()

    init {
        viewModelScope.launch { report(store.checkIfOld()) }
    }

    fun check() {
        viewModelScope.launch { report(store.check()) }
    }

    fun markAllSeen() {
        viewModelScope.launch {
            _messages.send(SubscriptionMessage(R.string.news_all_seen, undo = store.markSeen()))
        }
    }

    /** Its new wallpapers are at the top of its own list, which is about to open. */
    fun markSeen(subscription: Subscription) {
        viewModelScope.launch { store.markSeen(subscription) }
    }

    fun unsubscribe(subscription: Subscription) {
        viewModelScope.launch {
            _messages.send(SubscriptionMessage(R.string.unsubscribed, undo = store.remove(subscription)))
        }
    }

    fun restore(removed: Removed) {
        viewModelScope.launch { store.restore(removed) }
    }

    private suspend fun report(result: CheckResult?) {
        result?.error?.let { _messages.send(SubscriptionMessage(it.message)) }
    }
}

@Composable
fun SubscriptionsScreen(
    container: AppContainer,
    onOpenWallpaper: OpenWallpaper,
    onOpenSubscription: (Subscription) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: SubscriptionsViewModel = viewModel(
        factory = viewModelFactory { initializer { SubscriptionsViewModel(container.subscriptions) } },
    )
    val context = LocalContext.current
    LaunchedEffect(context) { SubscriptionNotifier(context).clear() }
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val checking by viewModel.checking.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val result = snackbar.showSnackbar(
                message = resources.getString(message.text),
                actionLabel = message.undo?.let { resources.getString(R.string.undo) },
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) message.undo?.let(viewModel::restore)
        }
    }
    SubscriptionsContent(
        subscriptions = subscriptions,
        news = viewModel.news.pages.collectAsLazyPagingItems(),
        checking = checking,
        onCheck = viewModel::check,
        onOpenWallpaper = { wallpaper ->
            container.openLists[ORIGIN] = viewModel.news.snapshot()
            onOpenWallpaper(wallpaper, ORIGIN)
        },
        onOpenSubscription = {
            viewModel.markSeen(it)
            onOpenSubscription(it)
        },
        onUnsubscribe = viewModel::unsubscribe,
        onMarkAllSeen = viewModel::markAllSeen,
        onOpenSettings = onOpenSettings,
        snackbar = snackbar,
        onBack = onBack,
    )
}

@Composable
fun SubscriptionsContent(
    /** Null while they are being read. */
    subscriptions: List<SubscriptionState>?,
    news: LazyPagingItems<Wallpaper>,
    checking: Boolean,
    onCheck: () -> Unit,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onOpenSubscription: (Subscription) -> Unit,
    onUnsubscribe: (Subscription) -> Unit,
    onMarkAllSeen: () -> Unit,
    onOpenSettings: () -> Unit,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    firstTab: Int = 0,
) {
    var tab by rememberSaveable { mutableIntStateOf(firstTab) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { ScreenTitle(stringResource(R.string.subscriptions)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = {
                        if (news.itemCount > 0) {
                            IconButton(onClick = onMarkAllSeen) {
                                Icon(Icons.Rounded.DoneAll, stringResource(R.string.news_mark_all_seen))
                            }
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.NotificationsNone, stringResource(R.string.notifications))
                        }
                    },
                )
                if (!subscriptions.isNullOrEmpty()) {
                    SecondaryTabRow(selectedTabIndex = tab) {
                        listOf(R.string.news, R.string.subscribed_to).forEachIndexed { index, label ->
                            Tab(
                                selected = index == tab,
                                onClick = { tab = index },
                                text = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            subscriptions == null -> Unit
            subscriptions.isEmpty() -> MessagePanel(
                icon = Icons.Rounded.LibraryAdd,
                title = stringResource(R.string.subscriptions_none),
                body = stringResource(R.string.subscriptions_none_body),
                modifier = modifier,
            )
            else -> PullToRefreshBox(
                isRefreshing = checking,
                onRefresh = onCheck,
                modifier = modifier,
                contentAlignment = Alignment.TopCenter,
            ) {
                if (tab == 0) {
                    WallpaperGrid(
                        wallpapers = news,
                        onOpenWallpaper = onOpenWallpaper,
                        origin = ORIGIN,
                        onOpenAccount = {},
                        refreshable = false,
                        whenEmpty = EmptyGrid(
                            icon = Icons.Rounded.LibraryAddCheck,
                            title = R.string.news_none,
                            body = R.string.news_none_body,
                        ),
                    )
                } else {
                    SubscriptionList(subscriptions, onOpenSubscription, onUnsubscribe)
                }
            }
        }
    }
}

@Composable
private fun SubscriptionList(
    subscriptions: List<SubscriptionState>,
    onOpen: (Subscription) -> Unit,
    onUnsubscribe: (Subscription) -> Unit,
) {
    LazyColumn(
        Modifier.widthIn(max = 640.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        itemsIndexed(subscriptions, key = { _, state -> state.subscription.key }) { index, state ->
            val subscription = state.subscription
            val title = subscription.title.ifEmpty { stringResource(R.string.search_everything) }.keptInOrder()
            SegmentedListItem(
                onClick = { onOpen(subscription) },
                shapes = ListItemDefaults.segmentedShapes(index, subscriptions.size),
                modifier = Modifier.animateItem(),
                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                leadingContent = { Picture(subscription) },
                supportingContent = {
                    Column {
                        Text(subscription.details(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (state.gone) {
                            Text(stringResource(R.string.subscription_gone), color = MaterialTheme.colorScheme.error)
                        } else if (state.fresh > 0) {
                            Text(
                                pluralStringResource(R.plurals.news_count, state.fresh, state.fresh),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMediumEmphasized,
                            )
                        }
                    }
                },
                trailingContent = {
                    IconButton(onClick = { onUnsubscribe(subscription) }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.unsubscribe_from, title))
                    }
                },
            ) { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun Picture(subscription: Subscription) {
    val icon = when (subscription.kind) {
        SubscriptionKind.USER -> {
            Avatar(subscription.title, subscription.avatarUrl, size = 40.dp)
            return
        }
        SubscriptionKind.TAG -> Icons.Rounded.Tag
        SubscriptionKind.COLLECTION -> Icons.Rounded.Collections
        SubscriptionKind.SEARCH -> Icons.Rounded.Search
    }
    Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Subscription.details(): String = when (kind) {
    SubscriptionKind.USER -> stringResource(R.string.subscription_uploader)
    SubscriptionKind.TAG -> stringResource(R.string.subscription_tag)
    SubscriptionKind.COLLECTION ->
        stringResource(R.string.subscription_collection, params.collection?.username.orEmpty())
    SubscriptionKind.SEARCH -> params.summary()
}
