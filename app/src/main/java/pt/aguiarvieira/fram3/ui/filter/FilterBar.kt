package pt.aguiarvieira.fram3.ui.filter

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.TopRange
import pt.aguiarvieira.fram3.data.available
import pt.aguiarvieira.fram3.data.toggle
import pt.aguiarvieira.fram3.ui.common.AccountNeededDialog

/** On/off chips for one list, shown under its top bar. [showRange] adds the top list's period. */
@Composable
fun FilterBar(
    params: SearchParams,
    showRange: Boolean,
    hasKey: Boolean,
    onParamsChange: (SearchParams) -> Unit,
    onOpenAccount: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showRange) {
            RangeChip(params.topRange) { onParamsChange(params.copy(topRange = it)) }
            VerticalDivider(Modifier.height(24.dp))
        }
        PurityChips(params.purities, hasKey, { onParamsChange(params.copy(purities = it)) }, onOpenAccount)
        VerticalDivider(Modifier.height(24.dp))
        CategoryChips(params.categories) { onParamsChange(params.copy(categories = it)) }
    }
}

/** Without a key, NSFW shows a lock and explains why instead of turning on. */
@Composable
fun PurityChips(
    selected: Set<Purity>,
    hasKey: Boolean,
    onChange: (Set<Purity>) -> Unit,
    onOpenAccount: () -> Unit,
) {
    var accountNeeded by remember { mutableStateOf(false) }
    val available = selected.available(hasKey)
    Purity.entries.forEach { purity ->
        val locked = purity == Purity.NSFW && !hasKey
        ToggleChip(purity.label, on = purity in available, locked = locked) {
            if (locked) accountNeeded = true else onChange(available.toggle(purity))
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
        leadingIcon = when {
            locked -> {
                {
                    Icon(
                        Icons.Rounded.Lock,
                        stringResource(R.string.account_needed_title),
                        Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            }
            on -> {
                { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
            }
            else -> null
        },
    )
}

@Composable
private fun RangeChip(selected: TopRange, onSelect: (TopRange) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = true,
            onClick = { open = true },
            label = { Text(stringResource(selected.label)) },
            trailingIcon = {
                Icon(
                    Icons.Rounded.ArrowDropDown,
                    stringResource(R.string.filter_range),
                    Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            TopRange.entries.forEach { range ->
                DropdownMenuItem(
                    text = { Text(stringResource(range.label)) },
                    trailingIcon = if (range == selected) {
                        { Icon(Icons.Rounded.Check, null) }
                    } else {
                        null
                    },
                    onClick = {
                        open = false
                        onSelect(range)
                    },
                )
            }
        }
    }
}
