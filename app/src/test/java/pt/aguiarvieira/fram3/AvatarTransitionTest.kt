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
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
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
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { open = true }

        compose.mainClock.advanceTimeBy(100)
        val moving = pictureWidth()
        compose.mainClock.advanceTimeBy(800)
        assertEquals(0, compose.onAllNodesWithTag("profile").fetchSemanticsNodes().size)
        val settled = pictureWidth()
        assertTrue("$moving should be between 144.dp and $settled", moving > 144.dp && moving < settled - 8.dp)
    }

    private fun pictureWidth() = compose
        .onNode(
            hasContentDescription("Profile picture of demo_user") and hasAnyAncestor(hasTestTag("viewer")),
            useUnmergedTree = true,
        )
        .getUnclippedBoundsInRoot().width
}
