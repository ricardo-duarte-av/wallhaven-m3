package pt.aguiarvieira.fram3

import android.app.Application
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.LocalSharedTransitionScope
import pt.aguiarvieira.fram3.ui.common.cardKey
import pt.aguiarvieira.fram3.ui.common.sharedContainer
import pt.aguiarvieira.fram3.ui.common.sharedImage
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class ContainerTransformTest {
    @get:Rule
    val compose = createComposeRule()

    private var open by mutableStateOf(false)

    @Test
    fun `the card grows into the whole screen while the list stays until it has`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Fram3Theme {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        // As ScreenTransitions does for the details: only the container moves.
                        AnimatedContent(
                            open,
                            transitionSpec = { EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished },
                        ) { details ->
                            CompositionLocalProvider(LocalScreenVisibilityScope provides this) {
                                if (details) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .sharedContainer(CARD, MaterialTheme.shapes.large, fullScreen = true)
                                            .background(Color.White)
                                            .testTag("details"),
                                    ) {
                                        Box(Modifier.size(300.dp).sharedImage(IMAGE).background(Color.Gray))
                                    }
                                } else {
                                    Box(Modifier.fillMaxSize().testTag("list")) {
                                        Box(Modifier.size(120.dp).sharedContainer(CARD, MaterialTheme.shapes.large)) {
                                            Box(Modifier.fillMaxSize().sharedImage(IMAGE).background(Color.Gray))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { open = true }

        val widths = mutableListOf<Dp>()
        var listGoneAt: Int? = null
        var listThereWhileGrowing = false
        for (frame in 1..120) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            val width = width("details") ?: continue
            widths += width
            val listThere = compose.onAllNodesWithTag("list").fetchSemanticsNodes().isNotEmpty()
            if (listThere && width > 150.dp && width < 400.dp) listThereWhileGrowing = true
            if (listGoneAt == null && !listThere) listGoneAt = frame
        }
        val log = "List gone at frame $listGoneAt; widths: $widths"
        println(log)
        assertTrue(log, widths.isNotEmpty())
        // From the card's size, through sizes in between, to the screen's.
        assertTrue(log, widths.first() < 200.dp)
        assertTrue(log, widths.last() > 405.dp)
        assertTrue(log, widths.count { it > 150.dp && it < 400.dp } >= 5)
        assertTrue(log, listThereWhileGrowing)
        assertTrue(log, listGoneAt != null)
    }

    private fun width(tag: String): Dp? = compose.onAllNodesWithTag(tag)
        .fetchSemanticsNodes()
        .firstOrNull()
        ?.let { with(compose.density) { it.size.width.toDp() } }

    private companion object {
        val CARD = cardKey("test", "w1")
        val IMAGE = wallpaperKey("test", "w1")
    }
}
