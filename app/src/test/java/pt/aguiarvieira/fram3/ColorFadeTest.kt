package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.feed.ThumbnailImage
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme
import pt.aguiarvieira.fram3.ui.theme.ImageTheme
import pt.aguiarvieira.fram3.ui.theme.WallpaperTheme
import pt.aguiarvieira.fram3.ui.theme.fram3Light
import pt.aguiarvieira.fram3.ui.theme.knowsColorsOf
import pt.aguiarvieira.fram3.ui.theme.madeFrom
import pt.aguiarvieira.fram3.ui.theme.seedIn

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
    @OptIn(DelicateCoilApi::class)
    fun `a wallpaper seen in a list opens in its colors`() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(green.toArgb()) }
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(RuntimeEnvironment.getApplication())
                .components { add(Interceptor { SuccessResult(bitmap.asImage(), it.request, DataSource.DISK) }) }
                .build(),
        )
        val thumbnail = "art/seen in a list"
        val wallpaper = Wallpaper(
            id = "w", url = "", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
            resolution = "", path = "", thumbs = Thumbs(thumbnail, thumbnail, thumbnail),
        )
        var open by mutableStateOf(false)
        compose.setContent {
            Fram3Theme(darkTheme = false, dynamicColor = false) {
                if (open) {
                    WallpaperTheme(wallpaper, fade = true) {
                        val primary = MaterialTheme.colorScheme.primary
                        SideEffect { shown += primary }
                    }
                } else {
                    ThumbnailImage(wallpaper, null, Modifier.size(100.dp))
                }
            }
        }
        compose.waitUntil(10_000) { knowsColorsOf(thumbnail) }
        compose.runOnIdle { open = true }
        compose.waitForIdle()
        assertEquals(setOf(fram3Light.madeFrom(seedIn(bitmap)!!).primary), shown.toSet())
        SingletonImageLoader.reset()
    }

    @Test
    fun `without a fade they change at once`() {
        show(fade = false)
        change(green)
        assertEquals(listOf(fram3Light.primary, fram3Light.madeFrom(green).primary), shown)
    }
}
