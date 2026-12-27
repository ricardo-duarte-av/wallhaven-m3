package pt.aguiarvieira.fram3.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow

/** The title in a top bar, the same on every screen. */
@Composable
fun ScreenTitle(text: String) = Text(
    text,
    Modifier.semantics { heading() },
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    style = MaterialTheme.typography.titleLargeEmphasized,
)
