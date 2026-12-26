package pt.aguiarvieira.fram3.ui.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Room for the system bars whether or not they are showing. The viewer hides them; with these, it
 * and the screen behind it keep their layout when that happens.
 */
val topBarInsets: WindowInsets
    @Composable get() = WindowInsets.systemBarsIgnoringVisibility.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

@Composable
fun Modifier.stableNavigationBarsPadding(): Modifier =
    windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
