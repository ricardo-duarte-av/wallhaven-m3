package pt.aguiarvieira.fram3.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchesStore
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.ui.common.MessagePanel
import pt.aguiarvieira.fram3.ui.common.asPixels
import pt.aguiarvieira.fram3.ui.common.keptInOrder
import pt.aguiarvieira.fram3.ui.filter.label
import pt.aguiarvieira.fram3.ui.filter.ratioLabel
import pt.aguiarvieira.fram3.ui.filter.searchLabel
import pt.aguiarvieira.fram3.ui.subscriptions.SubscribeIconButton
import pt.aguiarvieira.fram3.ui.subscriptions.SubscribeViewModel

class SearchesViewModel(private val store: SearchesStore) : ViewModel() {
    val recent: StateFlow<List<String>> = store.recent.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val saved: StateFlow<List<SearchParams>> = store.saved.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addRecent(words: String) {
        viewModelScope.launch { store.addRecent(words) }
    }

    fun removeRecent(words: String) {
        viewModelScope.launch { store.removeRecent(words) }
    }

    fun clearRecent() {
        viewModelScope.launch { store.clearRecent() }
    }

    fun toggleSaved(search: SearchParams) {
        viewModelScope.launch { store.toggleSaved(search) }
    }
}

@Composable
fun SearchScreen(container: AppContainer, onOpenWallpaper: OpenWallpaper, onOpenAccount: () -> Unit) {
    val viewModel: SearchesViewModel = viewModel(
        factory = viewModelFactory { initializer { SearchesViewModel(container.searches) } },
    )
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val subscribe: SubscribeViewModel = viewModel(
        factory = viewModelFactory { initializer { SubscribeViewModel(container.subscriptions) } },
    )
    val subscribedKeys by subscribe.keys.collectAsStateWithLifecycle()
    FeedScreen(
        container = container,
        mode = FeedMode.Search(
            recent = recent,
            saved = saved,
            onSearched = viewModel::addRecent,
            onRemoveRecent = viewModel::removeRecent,
            onClearRecent = viewModel::clearRecent,
            onToggleSaved = viewModel::toggleSaved,
            isSubscribed = { Subscription.search(it).key in subscribedKeys },
            onToggleSubscribed = { subscribe.toggle(Subscription.search(it)) },
        ),
        initialParams = SearchParams(),
        onOpenWallpaper = onOpenWallpaper,
        onOpenAccount = onOpenAccount,
    )
}

@Composable
internal fun SearchHeader(
    text: String,
    onTextChange: (String) -> Unit,
    onFocus: () -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    filterButton: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) onFocus() },
            placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (text.isNotEmpty()) {
                    IconButton(onClick = onClear) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(percent = 50),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        )
        filterButton()
    }
}

/** Keeps the search with its filters. Announced as on or off, so the description stays the same. */
@Composable
internal fun SaveSearchButton(saved: Boolean, onToggle: () -> Unit) {
    IconToggleButton(checked = saved, onCheckedChange = { onToggle() }) {
        Icon(
            if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            stringResource(R.string.search_save),
        )
    }
}

/** Covers the results while the user is typing. Only shows what contains [filter]. */
@Composable
internal fun PastSearches(
    mode: FeedMode.Search,
    filter: String,
    onSearch: (String) -> Unit,
    onOpenSaved: (SearchParams) -> Unit,
    onRemoveSaved: (SearchParams) -> Unit,
    onToggleSubscribed: (SearchParams) -> Unit,
    modifier: Modifier = Modifier,
) {
    val saved = mode.saved.filter { it.query.contains(filter, ignoreCase = true) }
    val recent = mode.recent.filter { it.contains(filter, ignoreCase = true) }
    Surface(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            if (mode.saved.isEmpty() && mode.recent.isEmpty()) {
                MessagePanel(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.searches_none),
                    body = stringResource(R.string.searches_none_body),
                )
                return@Box
            }
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (saved.isNotEmpty()) {
                    item(key = "saved") { Heading(R.string.searches_saved) }
                    itemsIndexed(saved, key = { _, search -> "saved $search" }) { index, search ->
                        val title = search.query.ifEmpty { stringResource(R.string.search_everything) }
                        PastSearch(
                            title = title,
                            summary = search.summary(),
                            isSaved = true,
                            index = index,
                            count = saved.size,
                            onClick = { onOpenSaved(search) },
                            onRemove = { onRemoveSaved(search) },
                            modifier = Modifier.animateItem(),
                            subscribed = mode.isSubscribed(search),
                            onToggleSubscribed = { onToggleSubscribed(search) },
                        )
                    }
                }
                if (recent.isNotEmpty()) {
                    item(key = "recent") {
                        Heading(R.string.searches_recent, Modifier.padding(top = if (saved.isEmpty()) 0.dp else 16.dp)) {
                            TextButton(onClick = mode.onClearRecent) { Text(stringResource(R.string.searches_clear)) }
                        }
                    }
                    itemsIndexed(recent, key = { _, words -> "recent $words" }) { index, words ->
                        PastSearch(
                            title = words.keptInOrder(),
                            summary = null,
                            isSaved = false,
                            index = index,
                            count = recent.size,
                            onClick = { onSearch(words) },
                            onRemove = { mode.onRemoveRecent(words) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(text: Int, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(text),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        action()
    }
}

@Composable
private fun PastSearch(
    title: String,
    summary: String?,
    isSaved: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null for recent searches, which come and go. */
    subscribed: Boolean? = null,
    onToggleSubscribed: () -> Unit = {},
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            if (isSaved) {
                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary)
            } else {
                Icon(Icons.Rounded.History, null)
            }
        },
        supportingContent = summary?.let {
            { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        },
        trailingContent = {
            Row {
                if (subscribed != null) SubscribeIconButton(subscribed, onToggleSubscribed)
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.search_remove, title))
                }
            }
        },
    ) { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/** The sorting and filters in a line, leaving out those that let everything through. */
@Composable
internal fun SearchParams.summary(): String = buildList {
    add(stringResource(sorting.searchLabel))
    if (sorting == Sorting.TOPLIST) add(stringResource(topRange.label))
    add(purities.map { stringResource(it.label) }.joinToString())
    if (categories.size < Category.entries.size) add(categories.map { stringResource(it.label) }.joinToString())
    if (ratios.isNotEmpty()) add(ratios.map { ratioLabel(it) }.joinToString())
    if (exactResolutions.isNotEmpty()) {
        add(exactResolutions.joinToString { it.asPixels() })
    } else {
        atLeast?.let { add(stringResource(R.string.search_at_least, it.asPixels())) }
    }
    fileType?.let { add(it.name) }
    color?.let { add(stringResource(R.string.color_description, it)) }
    if (excluded.isNotEmpty()) add(stringResource(R.string.search_without, excluded.joinToString()))
}.filter { it.isNotEmpty() }.joinToString(" · ")
