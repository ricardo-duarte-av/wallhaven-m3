package pt.aguiarvieira.fram3.ui.common

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import pt.aguiarvieira.fram3.R

private val ratios = listOf(0.6f, 1.5f, 1f, 1.7f, 0.8f, 1.5f, 0.7f, 1.2f)

/** Where wallpapers will appear. */
@Composable
fun SkeletonGrid(modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val pulse = rememberInfiniteTransition(label = "skeleton").pulse()
    val loading = stringResource(R.string.loading)
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = LocalAppSettings.current.gridSize.minWidth.dp),
        modifier = modifier.fillMaxSize().semantics { contentDescription = loading },
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp,
        userScrollEnabled = false,
    ) {
        items(40) { index ->
            Box(Modifier.fillMaxWidth().aspectRatio(ratios[index % ratios.size]).skeleton(pulse, MaterialTheme.shapes.large))
        }
    }
}

/** Where the uploader and tags of a wallpaper will appear. */
@Composable
fun SkeletonDetails(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "skeleton").pulse()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.fillMaxWidth().height(88.dp).skeleton(pulse, MaterialTheme.shapes.large))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listOf(96, 72, 120, 88, 104, 64).forEach { width ->
                Box(Modifier.size(width.dp, 32.dp).skeleton(pulse, MaterialTheme.shapes.small))
            }
        }
    }
}

@Composable
private fun InfiniteTransition.pulse(): State<Float> =
    animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "pulse")

/** A soft pulse that travels from the top left of the screen to the bottom right. */
@Composable
private fun Modifier.skeleton(pulse: State<Float>, shape: Shape): Modifier {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            val delay = (position.x + position.y) / 2000.dp.toPx()
            val wave = (1f - cos((pulse.value - delay) * 2 * PI.toFloat())) / 2
            drawRect(color, alpha = 0.5f + 0.5f * wave)
        }
}
