package pt.aguiarvieira.fram3.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt

/**
 * A header of any height that slides away while scrolling down and returns while scrolling up. Goes
 * with an enter-always scroll behavior, which changes [state]. What is behind the status bar stays,
 * so its icons can always be read.
 */
@Composable
fun HidingHeader(state: TopAppBarState, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = (placeable.height + state.heightOffset.roundToInt()).coerceAtLeast(0)
                layout(placeable.width, height) { placeable.place(0, height - placeable.height) }
            }
            .onSizeChanged { size ->
                // Stays hidden when it grows or shrinks meanwhile.
                val hidden = state.collapsedFraction == 1f
                state.heightOffsetLimit = -size.height.toFloat()
                state.heightOffset = if (hidden) state.heightOffsetLimit else state.heightOffset
            },
        content = content,
    )
}
