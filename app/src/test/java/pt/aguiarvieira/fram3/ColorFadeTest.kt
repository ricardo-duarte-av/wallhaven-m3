package pt.aguiarvieira.fram3

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme
import pt.aguiarvieira.fram3.ui.theme.ImageTheme
import pt.aguiarvieira.fram3.ui.theme.fram3Light
import pt.aguiarvieira.fram3.ui.theme.madeFrom

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ColorFadeTest {
    @get:Rule
    val compose = createComposeRule()

    private val green = Color(0xFF3F7D3A)
    private var seed by mutableStateOf<Color?>(null)
    private val shown = mutableListOf<Color>()

    private fun show(fade: Boolean) = compose.setContent {
        Fram3Theme(darkTheme = false, dynamicColor = false) {
            ImageTheme(seed, fade) {
                val primary = MaterialTheme.colorScheme.primary
                SideEffect { if (shown.lastOrNull() != primary) shown += primary }
            }
        }
    }

    private fun change(to: Color?) {
        compose.runOnIdle { seed = to }
        compose.waitForIdle()
    }

    @Test
    fun `colors fade to the image's and back`() {
        show(fade = true)
        val own = fram3Light.primary
        val image = fram3Light.madeFrom(green).primary
        compose.waitForIdle()
        assertEquals(listOf(own), shown)

        change(green)
        assertEquals(image, shown.last())
        val steps = shown.size
        assertTrue("$steps", steps > 5)

        change(null)
        assertEquals(own, shown.last())
        assertTrue("${shown.size - steps}", shown.size - steps > 5)
    }

    @Test
    fun `without a fade they change at once`() {
        show(fade = false)
        change(green)
        assertEquals(listOf(fram3Light.primary, fram3Light.madeFrom(green).primary), shown)
    }
}
