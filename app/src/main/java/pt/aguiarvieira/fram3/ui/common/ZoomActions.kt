package pt.aguiarvieira.fram3.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.ZoomableState
import pt.aguiarvieira.fram3.R

/** Zooming for those who can't pinch: screen readers list these in their menu of actions. */
@Composable
fun zoomActions(state: ZoomableState): List<CustomAccessibilityAction> {
    val scope = rememberCoroutineScope()
    fun action(label: String, factor: Float) = CustomAccessibilityAction(label) {
        scope.launch { state.zoomBy(factor) }
        true
    }
    return listOf(
        action(stringResource(R.string.zoom_in), 2f),
        action(stringResource(R.string.zoom_out), 0.5f),
    )
}
