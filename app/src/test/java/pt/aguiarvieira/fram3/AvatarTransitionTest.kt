package pt.aguiarvieira.fram3

import android.app.Application
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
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
import pt.aguiarvieira.fram3.ui.common.Avatar
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.LocalSharedTransitionScope
import pt.aguiarvieira.fram3.ui.profile.AvatarScreen
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class AvatarTransitionTest {
    @get:Rule
    val compose = createComposeRule()

    private var open by mutableStateOf(false)

    @Test
    fun `the profile picture grows into place and the old screen leaves promptly`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Fram3Theme {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        AnimatedContent(open) { viewer ->
                            CompositionLocalProvider(LocalScreenVisibilityScope provides this) {
                                Box(Modifier.fillMaxSize().testTag(if (viewer) "viewer" else "profile")) {
                                    if (viewer) {
                                        AvatarScreen("demo_user", "art/avatar", onBack = {})
                                    } else {
                                        Avatar("demo_user", "art/avatar", size = 144.dp, onClick = {})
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

        // Frame by frame, with a layout after each as on a device: Scaffold composes during layout.
        val widths = mutableListOf<Dp>()
        var oldScreenGoneAt: Long? = null
        for (frame in 1..90) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            pictureWidth()?.let(widths::add)
            if (oldScreenGoneAt == null && widths.isNotEmpty() && !exists("profile")) oldScreenGoneAt = frame * 16L
        }
        val log = "Old screen gone after $oldScreenGoneAt ms; widths: $widths"
        println(log)
        assertTrue(log, widths.isNotEmpty())
        val settled = widths.last()
        assertTrue(log, settled > 300.dp)
        assertTrue(log, widths.count { it > 150.dp && it < settled - 8.dp } >= 5)
        assertTrue(log, oldScreenGoneAt != null && oldScreenGoneAt <= 800)
    }

    private fun exists(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun pictureWidth(): Dp? = compose
        .onAllNodes(
            hasContentDescription("Profile picture of demo_user") and hasAnyAncestor(hasTestTag("viewer")),
            useUnmergedTree = true,
        )
        .fetchSemanticsNodes()
        .firstOrNull()
        ?.let { with(compose.density) { it.size.width.toDp() } }
}
