package pt.aguiarvieira.fram3.ui.auto

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.AutoSettings
import pt.aguiarvieira.fram3.data.AutoSource
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperTarget
import pt.aguiarvieira.fram3.ui.common.SwitchCard
import pt.aguiarvieira.fram3.ui.common.fixedPages
import pt.aguiarvieira.fram3.ui.common.message
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.ThumbnailImage
import pt.aguiarvieira.fram3.ui.feed.description
import pt.aguiarvieira.fram3.ui.feed.placeholderColor
import pt.aguiarvieira.fram3.ui.feed.summary
import pt.aguiarvieira.fram3.ui.filter.PurityChips

private const val ORIGIN = "auto"
private const val DAY = 24
private const val WEEK = 7 * DAY

@Composable
fun AutoWallpaperScreen(
    container: AppContainer,
    onOpenWallpaper: OpenWallpaper,
    onOpenAccount: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: AutoWallpaperViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AutoWallpaperViewModel(
                    store = container.autoWallpaperStore,
                    schedule = container.autoWallpaperSchedule,
                    autoWallpaper = container.autoWallpaper,
                    searches = container.searches,
                    api = container.api,
                    apiKeyStore = container.apiKeyStore,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    AutoWallpaperContent(
        state = state,
        onChange = viewModel::save,
        onChangeNow = viewModel::changeNow,
        onOpenWallpaper = { wallpaper ->
            container.openLists[ORIGIN] = fixedPages(listOf(wallpaper))
            onOpenWallpaper(wallpaper, ORIGIN)
        },
        onOpenAccount = onOpenAccount,
        onBack = onBack,
    )
}

@Composable
fun AutoWallpaperContent(
    state: AutoWallpaperState,
    onChange: (AutoSettings) -> Unit,
    onChangeNow: () -> Unit,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onOpenAccount: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.auto_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        // Until the settings are read, a tap would replace them with the defaults.
        val settings = state.settings ?: return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                SwitchCard(
                    title = stringResource(R.string.auto_on),
                    body = stringResource(R.string.auto_on_body),
                    on = settings.on,
                    onChange = { onChange(settings.copy(on = it)) },
                )
                Status(state, onChangeNow, onOpenWallpaper)
                Sources(state, settings) { onChange(settings.copy(source = it)) }
                Section(R.string.auto_every) {
                    ChoiceChips(EVERY_HOURS, settings.everyHours, { everyLabel(it) }) {
                        onChange(settings.copy(everyHours = it))
                    }
                }
                Section(R.string.auto_where) {
                    ChoiceChips(WallpaperTarget.entries, settings.target, { stringResource(it.label) }) {
                        onChange(settings.copy(target = it))
                    }
                }
                Section(R.string.filter_purity) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PurityChips(
                            selected = settings.purities,
                            hasKey = state.hasKey,
                            onChange = { onChange(settings.copy(purities = it)) },
                            onOpenAccount = onOpenAccount,
                        )
                    }
                }
                Conditions(settings, onChange)
            }
        }
    }
}

@Composable
private fun Status(state: AutoWallpaperState, onChangeNow: () -> Unit, onOpenWallpaper: (Wallpaper) -> Unit) {
    val status = state.status
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        status.wallpaper?.let { wallpaper ->
            Surface(
                onClick = { onOpenWallpaper(wallpaper) },
                modifier = Modifier.size(112.dp).sharedImage(wallpaperKey(ORIGIN, wallpaper.id)),
                shape = MaterialTheme.shapes.large,
                color = wallpaper.placeholderColor(),
            ) { ThumbnailImage(wallpaper, wallpaper.description(), Modifier.fillMaxSize()) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (status.wallpaper != null) {
                val time = remember(status.changedAt) {
                    DateUtils.getRelativeTimeSpanString(
                        status.changedAt,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    )
                }
                Text(stringResource(R.string.auto_changed, time))
            }
            val problem = status.error?.message ?: R.string.auto_nothing_found.takeIf { status.nothingFound }
            if (problem != null) {
                Text(
                    stringResource(problem),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onChangeNow, enabled = !state.changing) {
                    Text(stringResource(R.string.auto_change_now))
                }
                if (state.changing) LoadingIndicator(Modifier.size(32.dp))
            }
        }
    }
}

@Composable
private fun Sources(state: AutoWallpaperState, settings: AutoSettings, onSelect: (AutoSource) -> Unit) {
    Section(R.string.auto_source) {
        val sources = state.sources
        Column(
            Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            sources.forEachIndexed { index, source ->
                val selected = source == settings.source
                val details = source.details()
                SegmentedListItem(
                    selected = selected,
                    onClick = { onSelect(source) },
                    shapes = ListItemDefaults.segmentedShapes(index, sources.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    leadingContent = { RadioButton(selected = selected, onClick = null) },
                    supportingContent = details?.let {
                        { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    },
                ) { Text(source.title(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        state.collectionsError?.let {
            Text(stringResource(it.message), color = MaterialTheme.colorScheme.error)
        }
        Text(
            stringResource(R.string.auto_source_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Conditions(settings: AutoSettings, onChange: (AutoSettings) -> Unit) {
    Section(R.string.auto_conditions) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            Condition(R.string.auto_fit, settings.fitScreen, 0, R.string.auto_fit_body) {
                onChange(settings.copy(fitScreen = it))
            }
            Condition(R.string.auto_wifi, settings.onlyWifi, 1) { onChange(settings.copy(onlyWifi = it)) }
            Condition(R.string.auto_charging, settings.onlyCharging, 2) { onChange(settings.copy(onlyCharging = it)) }
        }
    }
}

@Composable
private fun Condition(
    @StringRes title: Int,
    on: Boolean,
    index: Int,
    @StringRes details: Int? = null,
    onChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        checked = on,
        onCheckedChange = onChange,
        shapes = ListItemDefaults.segmentedShapes(index, count = 3),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent = details?.let { { Text(stringResource(it)) } },
        trailingContent = { Switch(checked = on, onCheckedChange = null) },
    ) { Text(stringResource(title)) }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        content()
    }
}

@Composable
private fun <T> ChoiceChips(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                leadingIcon = if (option == selected) {
                    { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                } else {
                    null
                },
            )
        }
    }
}

private val EVERY_HOURS = listOf(1, 3, 6, 12, DAY, WEEK)

@Composable
private fun everyLabel(hours: Int): String = when (hours) {
    1 -> stringResource(R.string.auto_hour)
    DAY -> stringResource(R.string.auto_day)
    WEEK -> stringResource(R.string.auto_week)
    else -> stringResource(R.string.auto_hours, hours)
}

private val WallpaperTarget.label: Int
    get() = when (this) {
        WallpaperTarget.HOME -> R.string.set_home
        WallpaperTarget.LOCK -> R.string.set_lock
        WallpaperTarget.BOTH -> R.string.set_both
    }

@Composable
private fun AutoSource.title(): String = when (this) {
    AutoSource.Favorites -> stringResource(R.string.favorites)
    is AutoSource.Explore ->
        stringResource(if (sorting == Sorting.TOPLIST) R.string.sort_toplist else R.string.sort_hot)
    is AutoSource.Search -> params.query.ifEmpty { stringResource(R.string.search_everything) }
    is AutoSource.Collection -> label
}

@Composable
private fun AutoSource.details(): String? = when (this) {
    AutoSource.Favorites -> null
    is AutoSource.Explore -> stringResource(R.string.auto_explore)
    is AutoSource.Search -> params.summary()
    is AutoSource.Collection -> stringResource(R.string.auto_collection)
}
