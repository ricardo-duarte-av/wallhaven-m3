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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.FileType
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.TopRange
import pt.aguiarvieira.fram3.ui.common.asPixels
import pt.aguiarvieira.fram3.ui.common.colorDescription

@get:StringRes
val Category.label: Int
    get() = when (this) {
        Category.GENERAL -> R.string.category_general
        Category.ANIME -> R.string.category_anime
        Category.PEOPLE -> R.string.category_people
    }

@get:StringRes
val Purity.label: Int
    get() = when (this) {
        Purity.SFW -> R.string.purity_sfw
        Purity.SKETCHY -> R.string.purity_sketchy
        Purity.NSFW -> R.string.purity_nsfw
    }

@get:StringRes
val TopRange.label: Int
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
    onApply: (SearchParams) -> Unit,
    onDismiss: () -> Unit,
) {
    // The size of the whole display, which doesn't change with the rotation or a split screen.
    val view = LocalView.current
    val screen = remember(view) { view.display?.mode?.let { "${it.physicalWidth}x${it.physicalHeight}" } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        FilterContent(params, screen, onApply)
    }
}

/** What isn't in the [FilterBar] above every list. */
@Composable
fun FilterContent(
    params: SearchParams,
    /** The size of this device's screen as Wallhaven writes it, if known. */
    screen: String?,
    onApply: (SearchParams) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(params) { mutableStateOf(params) }
    var excludeText by remember(params) { mutableStateOf("") }

    Column(modifier.fillMaxWidth().imePadding()) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.filters), style = MaterialTheme.typography.headlineMediumEmphasized)

            Section(R.string.filter_color) {
                Chips {
                    SearchParams.COLORS.forEach { hex ->
                        ColorDot(hex, selected = hex == draft.color) {
                            draft = draft.copy(color = hex.takeIf { it != draft.color })
                        }
                    }
                }
            }

            Section(R.string.filter_ratio) {
                Shapes(R.string.ratio_portrait, listOf("portrait") + SearchParams.TALL_RATIOS, draft) { draft = it }
                Shapes(R.string.ratio_landscape, listOf("landscape") + SearchParams.WIDE_RATIOS, draft) { draft = it }
                Shapes(R.string.ratio_square, listOf(SearchParams.SQUARE_RATIO), draft) { draft = it }
            }

            Section(R.string.filter_resolution) { Resolutions(draft, screen) { draft = it } }

            Section(R.string.filter_file_type) {
                Chips {
                    FilterChip(
                        selected = draft.fileType == null,
                        onClick = { draft = draft.copy(fileType = null) },
                        label = { Text(stringResource(R.string.filter_any)) },
                    )
                    FileType.entries.forEach { type ->
                        FilterChip(
                            selected = type == draft.fileType,
                            onClick = { draft = draft.copy(fileType = type) },
                            label = { Text(type.name) },
                        )
                    }
                }
            }

            Section(R.string.filter_exclude) {
                ExcludedTags(
                    excluded = draft.excluded,
                    text = excludeText,
                    onTextChange = { excludeText = it },
                    onAdd = {
                        draft = draft.excluding(excludeText)
                        excludeText = ""
                    },
                    onRemove = { draft = draft.copy(excluded = draft.excluded - it) },
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    draft = draft.withoutSheetFilters()
                    excludeText = ""
                },
            ) {
                Text(stringResource(R.string.reset))
            }
            // Text that is still in the field counts too: it's easy to forget to add it.
            Button(onClick = { onApply(draft.excluding(excludeText)) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.apply))
            }
        }
    }
}

/** A field to add tags, below those already left out. Goes in a column. */
@Composable
fun ExcludedTags(
    excluded: List<String>,
    text: String,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    if (excluded.isNotEmpty()) {
        Chips {
            excluded.forEach { tag ->
                val description = stringResource(R.string.exclude_remove, tag)
                InputChip(
                    selected = true,
                    onClick = { onRemove(tag) },
                    label = { Text(tag) },
                    trailingIcon = { Icon(Icons.Rounded.Close, description, Modifier.size(InputChipDefaults.IconSize)) },
                )
            }
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.exclude_hint)) },
        trailingIcon = {
            if (text.isNotBlank()) {
                IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, stringResource(R.string.exclude_add)) }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        // Keeps the keyboard open for the next tag, and closes it when there is none.
        keyboardActions = KeyboardActions(onDone = { if (text.isBlank()) defaultKeyboardAction(ImeAction.Done) else onAdd() }),
    )
}

@Composable
internal fun ratioLabel(ratio: String): String = when (ratio) {
    "portrait" -> stringResource(R.string.ratio_portrait)
    "landscape" -> stringResource(R.string.ratio_landscape)
    else -> ratio.replace('x', ':')
}

/** Shapes of one kind. Those for all of them come first and say so. */
@Composable
private fun Shapes(@StringRes title: Int, ratios: List<String>, params: SearchParams, onChange: (SearchParams) -> Unit) {
    Column {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Chips { ratios.forEach { RatioChip(it, params, onChange) } }
    }
}

@Composable
private fun RatioChip(ratio: String, params: SearchParams, onChange: (SearchParams) -> Unit) {
    FilterChip(
        selected = ratio in params.ratios,
        onClick = { onChange(params.toggleRatio(ratio)) },
        label = { Text(if (ratio in SearchParams.ORIENTATIONS) stringResource(R.string.ratio_all) else ratioLabel(ratio)) },
    )
}

@Composable
private fun Resolutions(params: SearchParams, screen: String?, onChange: (SearchParams) -> Unit) {
    // Kept apart from the parameters, as "exactly" can be chosen before any size is.
    var exact by remember { mutableStateOf(params.exactResolutions.isNotEmpty()) }
    val chosen = params.exactResolutions + setOfNotNull(params.atLeast)

    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        listOf(false to R.string.resolution_at_least, true to R.string.resolution_exactly).forEach { (value, label) ->
            ToggleButton(
                checked = exact == value,
                onCheckedChange = {
                    exact = value
                    onChange(params.withExactResolutions(value))
                },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                shapes = if (value) {
                    ButtonGroupDefaults.connectedTrailingButtonShapes()
                } else {
                    ButtonGroupDefaults.connectedLeadingButtonShapes()
                },
            ) { Text(stringResource(label)) }
        }
    }
    Chips {
        FilterChip(
            selected = chosen.isEmpty(),
            onClick = { onChange(params.copy(atLeast = null, exactResolutions = emptySet())) },
            label = { Text(stringResource(R.string.filter_any)) },
        )
        val common = if (exact) SearchParams.EXACT_RESOLUTIONS else SearchParams.RESOLUTIONS
        (listOfNotNull(screen) + common + chosen).distinct().forEach { resolution ->
            val size = resolution.asPixels()
            FilterChip(
                selected = resolution in chosen,
                onClick = {
                    onChange(
                        when {
                            !exact -> params.copy(atLeast = resolution)
                            resolution in chosen -> params.copy(exactResolutions = chosen - resolution)
                            else -> params.copy(exactResolutions = chosen + resolution)
                        },
                    )
                },
                label = { Text(if (resolution == screen) stringResource(R.string.resolution_screen, size) else size) },
            )
        }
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

/** One of Wallhaven's colors. [hex] has no "#". */
@Composable
private fun ColorDot(hex: String, selected: Boolean, onClick: () -> Unit) {
    val color = remember(hex) { Color("#$hex".toColorInt()) }
    val description = colorDescription(hex)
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
