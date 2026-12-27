package pt.aguiarvieira.fram3.ui.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.ui.common.ErrorPanel
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.ScreenTitle

/** The user's own collections, or with a [username] the public ones of that user. */
@Composable
fun CollectionsScreen(
    container: AppContainer,
    username: String?,
    onOpenFavorites: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpen: (OpenCollection) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenAccount: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: CollectionsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CollectionsViewModel(username, container.api, container.apiKeyStore) }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val viewed by container.history.count.collectAsStateWithLifecycle(0)
    val historyOn by container.historySetting.on.collectAsStateWithLifecycle(true)
    val favoriteIds by container.favorites.ids.collectAsStateWithLifecycle(emptySet())
    val subscriptions by container.subscriptions.all.collectAsStateWithLifecycle(emptyList())
    val news by container.subscriptions.news.collectAsStateWithLifecycle(emptyList())
    // Problems are told where the subscriptions are.
    LaunchedEffect(username) { if (username == null) container.subscriptions.checkIfOld() }
    LaunchedEffect(viewModel) { viewModel.opens.collect(onOpen) }

    CollectionsContent(
        username = username,
        state = state,
        favorites = favoriteIds.size,
        subscriptions = subscriptions.size,
        news = news.size,
        viewed = viewed,
        historyOn = historyOn,
        onOpenFavorites = onOpenFavorites,
        onOpenSubscriptions = onOpenSubscriptions,
        onOpenHistory = onOpenHistory,
        onOpen = viewModel::open,
        onOpenUser = onOpenUser,
        onOpenAccount = onOpenAccount,
        onRefresh = viewModel::load,
        onSubmitName = viewModel::submitName,
        onCancelName = viewModel::cancelName,
        onBack = onBack,
    )
}

@Composable
fun CollectionsContent(
    username: String?,
    state: CollectionsState,
    /** How many favorites there are. The lists on this device are only shown with the user's own collections. */
    favorites: Int,
    subscriptions: Int,
    /** How many new wallpapers those have. */
    news: Int,
    /** How many wallpapers the history has. */
    viewed: Int,
    historyOn: Boolean,
    onOpenFavorites: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpen: (WallhavenCollection) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenAccount: () -> Unit,
    onRefresh: () -> Unit,
    onSubmitName: (String) -> Unit,
    onCancelName: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    ScreenTitle(
                        if (username == null) {
                            stringResource(R.string.tab_collections)
                        } else {
                            stringResource(R.string.collections_of, username)
                        },
                    )
                },
                navigationIcon = {
                    if (username != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                        }
                    }
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && state.collections.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (username == null) {
                    item(key = "favorites") {
                        DeviceList(
                            icon = Icons.Rounded.Favorite,
                            title = stringResource(R.string.favorites),
                            details = pluralStringResource(R.plurals.favorites_count, favorites, favorites),
                            index = 0,
                            onClick = onOpenFavorites,
                        )
                    }
                    item(key = "subscriptions") {
                        DeviceList(
                            icon = Icons.Rounded.LibraryAddCheck,
                            title = stringResource(R.string.subscriptions),
                            details = if (news > 0) {
                                pluralStringResource(R.plurals.news_count, news, news)
                            } else {
                                pluralStringResource(R.plurals.subscriptions_count, subscriptions, subscriptions)
                            },
                            index = 1,
                            onClick = onOpenSubscriptions,
                            highlighted = news > 0,
                        )
                    }
                    item(key = "history") {
                        DeviceList(
                            icon = Icons.Rounded.History,
                            title = stringResource(R.string.history),
                            details = if (viewed == 0 && !historyOn) {
                                stringResource(R.string.history_off)
                            } else {
                                pluralStringResource(R.plurals.history_count, viewed, viewed)
                            },
                            index = 2,
                            onClick = onOpenHistory,
                            modifier = Modifier.padding(bottom = 24.dp),
                        )
                    }
                    item(key = "user") { UserField(onOpenUser, Modifier.padding(bottom = 24.dp)) }
                    item(key = "yours") {
                        Text(
                            stringResource(R.string.collections_yours),
                            Modifier.padding(bottom = 8.dp).semantics { heading() },
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                    }
                }
                if (username == null && !state.hasKey) {
                    item(key = "account") { AccountNeededCard(onOpenAccount) }
                } else if (state.collections.isEmpty() || state.error != null) {
                    item(key = "status") {
                        Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
                            Status(username, state, onRefresh, onOpenAccount)
                        }
                    }
                } else {
                    itemsIndexed(state.collections, key = { _, collection -> collection.id }) { index, collection ->
                        CollectionItem(collection, index, state.collections.size) { onOpen(collection) }
                    }
                }
            }
        }
    }
    if (state.nameNeededFor != null) NameDialog(state, onSubmitName, onCancelName)
}

@Composable
private fun Status(username: String?, state: CollectionsState, onRefresh: () -> Unit, onOpenAccount: () -> Unit) {
    when {
        state.loading -> ContainedLoadingIndicator()
        username != null && state.error == ApiError.NOT_FOUND -> MessagePanel(
            icon = Icons.Rounded.PersonSearch,
            body = stringResource(R.string.username_unknown),
        )
        // For the user's own list, Wallhaven answers "not found" to a key it doesn't know.
        state.error == ApiError.NOT_FOUND -> ErrorPanel(ApiError.KEY_REJECTED, onRefresh, onOpenAccount)
        state.error != null -> ErrorPanel(state.error, onRefresh, onOpenAccount)
        else -> MessagePanel(
            icon = Icons.Rounded.Collections,
            title = stringResource(R.string.collections_none),
            body = stringResource(if (username == null) R.string.collections_none_yours else R.string.collections_none_public),
        )
    }
}

/** Small enough to fit under the lists that work without an account. */
@Composable
private fun AccountNeededCard(onOpenAccount: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, null)
                Text(
                    stringResource(R.string.account_needed_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
            }
            Text(stringResource(R.string.collections_need_key), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onOpenAccount, Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.account_needed_action))
            }
        }
    }
}

/** One of the lists that are kept on this device. */
@Composable
private fun DeviceList(
    icon: ImageVector,
    title: String,
    details: String,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Whether [details] tell of something new. */
    highlighted: Boolean = false,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count = 3),
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        supportingContent = {
            if (highlighted) {
                Text(
                    details,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                )
            } else {
                Text(details)
            }
        },
    ) { Text(title) }
}

@Composable
private fun CollectionItem(collection: WallhavenCollection, index: Int, count: Int, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            Icon(Icons.Rounded.Collections, null, tint = MaterialTheme.colorScheme.primary)
        },
        supportingContent = {
            Text(pluralStringResource(R.plurals.wallpaper_count, collection.count, collection.count))
        },
        trailingContent = if (collection.isPublic) {
            null
        } else {
            { Icon(Icons.Rounded.Lock, stringResource(R.string.collection_private), Modifier.size(20.dp)) }
        },
    ) { Text(collection.label) }
}

/** Opens another user's collections, which needs no key. */
@Composable
private fun UserField(onOpenUser: (String) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val open = {
        val username = name.trim().removePrefix("@")
        if (username.isNotEmpty()) {
            focusManager.clearFocus()
            onOpenUser(username)
        }
    }
    TextField(
        value = name,
        onValueChange = { name = it },
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(stringResource(R.string.collections_user_hint), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingIcon = { Icon(Icons.Rounded.PersonSearch, null) },
        trailingIcon = {
            if (name.isNotBlank()) {
                IconButton(onClick = open) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.collections_user_open))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(percent = 50),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { open() }),
    )
}

@Composable
private fun NameDialog(state: CollectionsState, onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.username_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.username_body))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.username)) },
                    supportingText = state.nameError?.let { error -> { Text(stringResource(error)) } },
                    isError = state.nameError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit(name) }),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(name) }, enabled = name.isNotBlank() && !state.checkingName) {
                if (state.checkingName) {
                    LoadingIndicator(Modifier.size(24.dp))
                } else {
                    Text(stringResource(R.string.username_confirm))
                }
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}
