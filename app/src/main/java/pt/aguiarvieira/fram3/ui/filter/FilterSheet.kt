package pt.aguiarvieira.fram3.ui.filter

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.TopRange
import pt.aguiarvieira.fram3.ui.common.AccountNeededDialog
import pt.aguiarvieira.fram3.ui.feed.label

@get:StringRes
val Category.label: Int
    get() = when (this) {
        Category.GENERAL -> R.string.category_general
        Category.ANIME -> R.string.category_anime
        Category.PEOPLE -> R.string.category_people
    }

@get:StringRes
private val Purity.label: Int
    get() = when (this) {
        Purity.SFW -> R.string.purity_sfw
        Purity.SKETCHY -> R.string.purity_sketchy
        Purity.NSFW -> R.string.purity_nsfw
    }

@get:StringRes
private val TopRange.label: Int
    get() = when (this) {
        TopRange.DAY -> R.string.range_1d
        TopRange.THREE_DAYS -> R.string.range_3d
        TopRange.WEEK -> R.string.range_1w
        TopRange.MONTH -> R.string.range_1m
        TopRange.THREE_MONTHS -> R.string.range_3m
        TopRange.SIX_MONTHS -> R.string.range_6m
        TopRange.YEAR -> R.string.range_1y
    }

@Composable
fun FilterSheet(
    params: SearchParams,
    hasKey: Boolean,
    showSorting: Boolean,
    onApply: (SearchParams) -> Unit,
    onDismiss: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        FilterContent(params, hasKey, showSorting, onApply, onOpenAccount)
    }
}

/** [showSorting] is false where tabs already choose the sorting. */
@Composable
fun FilterContent(
    params: SearchParams,
    hasKey: Boolean,
    showSorting: Boolean,
    onApply: (SearchParams) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(params) { mutableStateOf(params) }
    var accountNeeded by remember { mutableStateOf(false) }

    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.filters), style = MaterialTheme.typography.headlineMediumEmphasized)

            Section(R.string.filter_purity) {
                Chips {
                    Purity.entries.forEach { purity ->
                        val locked = purity == Purity.NSFW && !hasKey
                        FilterChip(
                            selected = purity in draft.purities && !locked,
                            onClick = {
                                if (locked) accountNeeded = true
                                else draft = draft.copy(purities = draft.purities.toggle(purity))
                            },
                            label = { Text(stringResource(purity.label)) },
                            leadingIcon = if (locked) {
                                { Icon(Icons.Rounded.Lock, stringResource(R.string.account_needed_title), Modifier.size(18.dp)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            Section(R.string.filter_categories) {
                Chips {
                    Category.entries.forEach { category ->
                        FilterChip(
                            selected = category in draft.categories,
                            onClick = { draft = draft.copy(categories = draft.categories.toggle(category)) },
                            label = { Text(stringResource(category.label)) },
                        )
                    }
                }
            }

            if (showSorting) {
                Section(R.string.filter_sorting) {
                    Chips {
                        Sorting.entries.forEach { sorting ->
                            FilterChip(
                                selected = sorting == draft.sorting,
                                onClick = { draft = draft.copy(sorting = sorting) },
                                label = { Text(stringResource(sorting.label)) },
                            )
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(draft.ascending, role = Role.Switch) { draft = draft.copy(ascending = it) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.filter_ascending))
                        Switch(checked = draft.ascending, onCheckedChange = null)
                    }
                }
            }

            if (draft.sorting == Sorting.TOPLIST) {
                Section(R.string.filter_range) {
                    Chips {
                        TopRange.entries.forEach { range ->
                            FilterChip(
                                selected = range == draft.topRange,
                                onClick = { draft = draft.copy(topRange = range) },
                                label = { Text(stringResource(range.label)) },
                            )
                        }
                    }
                }
            }

            Section(R.string.filter_ratio) {
                Chips {
                    val ratios = listOf(
                        "portrait" to stringResource(R.string.ratio_portrait),
                        "landscape" to stringResource(R.string.ratio_landscape),
                        "9x16" to "9:16",
                        "9x18" to "9:18",
                        "1x1" to "1:1",
                        "16x9" to "16:9",
                        "21x9" to "21:9",
                    )
                    ratios.forEach { (value, label) ->
                        FilterChip(
                            selected = value in draft.ratios,
                            onClick = {
                                val ratiosNow = if (value in draft.ratios) draft.ratios - value else draft.ratios + value
                                draft = draft.copy(ratios = ratiosNow)
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }

            Section(R.string.filter_resolution) {
                Chips {
                    FilterChip(
                        selected = draft.atLeast == null,
                        onClick = { draft = draft.copy(atLeast = null) },
                        label = { Text(stringResource(R.string.filter_any)) },
                    )
                    SearchParams.RESOLUTIONS.forEach { resolution ->
                        FilterChip(
                            selected = resolution == draft.atLeast,
                            onClick = { draft = draft.copy(atLeast = resolution) },
                            label = { Text(resolution.replace("x", " × ")) },
                        )
                    }
                }
            }

            Section(R.string.filter_color) {
                Chips {
                    SearchParams.COLORS.forEach { hex ->
                        ColorDot(hex, selected = hex == draft.color) {
                            draft = draft.copy(color = hex.takeIf { it != draft.color })
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { draft = SearchParams(query = params.query, sorting = params.sorting) }) {
                Text(stringResource(R.string.reset))
            }
            Button(onClick = { onApply(draft) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.apply))
            }
        }
    }

    if (accountNeeded) {
        AccountNeededDialog(
            onDismiss = { accountNeeded = false },
            onAddKey = {
                accountNeeded = false
                onOpenAccount()
            },
        )
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        content()
    }
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun ColorDot(hex: String, selected: Boolean, onClick: () -> Unit) {
    val color = remember(hex) { Color("#$hex".toColorInt()) }
    val description = stringResource(R.string.color_description, hex)
    Box(
        Modifier
            .size(48.dp)
            .selectable(selected, role = Role.Checkbox, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(4.dp)
            .clip(if (selected) MaterialTheme.shapes.medium else CircleShape)
            .background(color)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                if (selected) MaterialTheme.shapes.medium else CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Rounded.Check, null, tint = if (color.luminance() > 0.4f) Color.Black else Color.White)
    }
}

/** Adds or removes [item], but never empties the set: the API needs at least one. */
private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) (this - item).ifEmpty { this } else this + item
