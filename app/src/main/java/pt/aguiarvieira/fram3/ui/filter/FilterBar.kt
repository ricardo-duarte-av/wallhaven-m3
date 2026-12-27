package pt.aguiarvieira.fram3.ui.filter

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.TopRange
import pt.aguiarvieira.fram3.data.available
import pt.aguiarvieira.fram3.data.toggle
import pt.aguiarvieira.fram3.ui.common.AccountNeededDialog
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.LocalConfirmSketchy
import pt.aguiarvieira.fram3.ui.feed.label

/**
 * The filters of one list: how it is sorted and the top list's period where those apply, then content
 * and categories. Each group gets a line of its own on a phone, and all share one on a wide window.
 */
@Composable
fun FilterBar(
    params: SearchParams,
    showSorting: Boolean,
    showRange: Boolean,
    hasKey: Boolean,
    onParamsChange: (SearchParams) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
    showCategories: Boolean = true,
    /** Goes at the end of the sorting line. */
    sortingAction: @Composable () -> Unit = {},
) {
    FlowRow(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (showSorting || showRange) {
            Line {
                if (showSorting) {
                    MenuChip(
                        options = searchSortings,
                        selected = params.sorting,
                        optionLabel = { it.searchLabel },
                        description = R.string.filter_sorting,
                        onSelect = { onParamsChange(params.copy(sorting = it)) },
                    )
                }
                if (showRange) {
                    MenuChip(
                        options = TopRange.entries,
                        selected = params.topRange,
                        optionLabel = { it.label },
                        description = R.string.filter_range,
                        onSelect = { onParamsChange(params.copy(topRange = it)) },
                    )
                }
                if (showSorting && params.sorting.reversible) {
                    IconButton(onClick = { onParamsChange(params.copy(ascending = !params.ascending)) }) {
                        Icon(
                            if (params.ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                            stringResource(if (params.ascending) R.string.order_ascending else R.string.order_descending),
                        )
                    }
                }
                sortingAction()
            }
        }
        Line { PurityChips(params.purities, hasKey, { onParamsChange(params.copy(purities = it)) }, onOpenAccount) }
        if (showCategories) {
            Line { CategoryChips(params.categories) { onParamsChange(params.copy(categories = it)) } }
        }
    }
}

/** Wraps instead of cutting chips off when the text is large. */
@Composable
private fun Line(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

private val searchSortings = listOf(
    Sorting.RELEVANCE,
    Sorting.RANDOM,
    Sorting.LATEST,
    Sorting.VIEWS,
    Sorting.FAVORITES,
    Sorting.TOPLIST,
    Sorting.HOT,
)

/** In a sorting menu; the Explore tabs use shorter names. */
internal val Sorting.searchLabel: Int
    get() = when (this) {
        Sorting.LATEST -> R.string.sort_date_added
        Sorting.TOPLIST -> R.string.sort_toplist_long
        else -> label
    }

/**
 * Without a key, NSFW shows a lock and explains why instead of turning on. Sketchy asks the first time,
 * as Google wants two steps before anything suggestive shows.
 */
@Composable
fun PurityChips(
    selected: Set<Purity>,
    hasKey: Boolean,
    onChange: (Set<Purity>) -> Unit,
    onOpenAccount: () -> Unit,
) {
    var accountNeeded by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    val confirmed = LocalAppSettings.current.sketchyConfirmed
    val confirmSketchy = LocalConfirmSketchy.current
    val available = selected.available(hasKey)
    Purity.entries.forEach { purity ->
        val locked = purity == Purity.NSFW && !hasKey
        ToggleChip(purity.label, on = purity in available, locked = locked) {
            when {
                locked -> accountNeeded = true
                purity == Purity.SKETCHY && purity !in available && !confirmed -> confirming = true
                else -> onChange(available.toggle(purity))
            }
        }
    }
    if (confirming) {
        SketchyDialog(
            onDismiss = { confirming = false },
            onConfirm = {
                confirming = false
                confirmSketchy()
                onChange(available + Purity.SKETCHY)
            },
        )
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
private fun SketchyDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.sketchy_title)) },
    text = { Text(stringResource(R.string.sketchy_body)) },
    confirmButton = { Button(onClick = onConfirm) { Text(stringResource(R.string.sketchy_show)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

@Composable
fun CategoryChips(selected: Set<Category>, onChange: (Set<Category>) -> Unit) {
    Category.entries.forEach { category ->
        ToggleChip(category.label, on = category in selected) { onChange(selected.toggle(category)) }
    }
}

@Composable
private fun ToggleChip(label: Int, on: Boolean, locked: Boolean = false, onClick: () -> Unit) {
    FilterChip(
        selected = on,
        onClick = onClick,
        label = { Text(stringResource(label)) },
        leadingIcon = if (locked) {
            {
                Icon(
                    Icons.Rounded.Lock,
                    stringResource(R.string.account_needed_title),
                    Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else {
            null
        },
    )
}

/** A chip that shows the chosen option and opens a menu with the others. */
@Composable
private fun <T> MenuChip(
    options: List<T>,
    selected: T,
    optionLabel: (T) -> Int,
    @StringRes description: Int,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val name = stringResource(description)
    val choice = stringResource(optionLabel(selected))
    Box {
        FilterChip(
            selected = true,
            onClick = { open = true },
            label = { Text(choice) },
            // Read out as a list and what is chosen in it, not as a checkbox that is on.
            modifier = Modifier.semantics {
                role = Role.DropdownList
                contentDescription = name
                stateDescription = choice
            },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null, Modifier.size(FilterChipDefaults.IconSize)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(optionLabel(option))) },
                    modifier = Modifier.semantics { this.selected = option == selected },
                    trailingIcon = if (option == selected) {
                        { Icon(Icons.Rounded.Check, null) }
                    } else {
                        null
                    },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
