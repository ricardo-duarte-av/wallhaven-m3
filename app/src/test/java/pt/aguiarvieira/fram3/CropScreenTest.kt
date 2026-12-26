package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.IntSize
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Crop
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperTarget
import pt.aguiarvieira.fram3.ui.crop.CropContent
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w400dp-h800dp-xhdpi")
@OptIn(DelicateCoilApi::class)
class CropScreenTest {
    @get:Rule
    val compose = createComposeRule()

    /** Twice as wide as it is high, on a screen twice as high as it is wide: a quarter of it fits. */
    private val wallpaper = Wallpaper(
        id = "w",
        url = "https://wallhaven.cc/w/w",
        purity = Purity.SFW,
        category = Category.GENERAL,
        width = 2000,
        height = 1000,
        resolution = "2000x1000",
        path = "art/w",
        thumbs = Thumbs("thumb", "thumb", "thumb"),
    )
    private val fullImage = CompletableDeferred<Unit>()
    private val set = mutableListOf<Pair<WallpaperTarget, Crop>>()
    private lateinit var loader: ImageLoader

    @Before
    fun setUp() {
        val bitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        loader = ImageLoader.Builder(RuntimeEnvironment.getApplication())
            .components {
                add(
                    Interceptor {
                        if (it.request.data == wallpaper.path) fullImage.await()
                        SuccessResult(bitmap.asImage(), it.request, DataSource.MEMORY_CACHE)
                    },
                )
            }
            .build()
        SingletonImageLoader.setUnsafe(loader)
    }

    @After
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun `it starts in the middle, once the full image is there`() {
        show()
        compose.onNodeWithText("Lock").assertIsNotEnabled()
        fullImage.complete(Unit)
        select("Lock")
        assertEquals(WallpaperTarget.LOCK, set.single().first)
        assertCrop(Crop(0.375f, 0f, 0.625f, 1f))
    }

    @Test
    fun `dragging chooses another part and stops at the edge`() {
        fullImage.complete(Unit)
        show()
        select("Home")
        repeat(4) {
            compose.onRoot().performTouchInput { swipeLeft() }
            compose.waitForIdle()
        }
        select("Both")
        assertEquals(WallpaperTarget.BOTH, set.last().first)
        assertCrop(Crop(0.75f, 0f, 1f, 1f))
    }

    @Test
    fun `on its side all of it fits`() {
        fullImage.complete(Unit)
        show()
        select("Home")
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithContentDescription("Rotate left").performClick()
        select("Home")
        assertCrop(Crop(0f, 0f, 1f, 1f, quarterTurns = 3))
    }

    @Test
    fun `it keeps the turn it had in the viewer`() {
        fullImage.complete(Unit)
        show(quarterTurns = 1)
        select("Both")
        assertCrop(Crop(0f, 0f, 1f, 1f, quarterTurns = 1))
    }

    @Test
    fun `a tap hides the controls`() {
        fullImage.complete(Unit)
        show()
        select("Home")
        compose.onRoot().performTouchInput { click(center) }
        // A tap only counts once it can no longer become a double tap.
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithText("Home").assertDoesNotExist()
    }

    private fun show(quarterTurns: Int = 0) = compose.setContent {
        Fram3Theme {
            CropContent(
                wallpaper = wallpaper,
                fullImages = loader,
                screen = IntSize(800, 1600),
                quarterTurns = quarterTurns,
                applying = false,
                snackbar = SnackbarHostState(),
                onSet = { target, crop -> set += target to crop },
                onBack = {},
            )
        }
    }

    /** Loading the image takes a moment of real time. */
    private fun select(target: String) {
        val button = compose.onNodeWithText(target)
        compose.waitUntil(10_000) { runCatching { button.assertIsEnabled() }.isSuccess }
        button.performClick()
        compose.waitForIdle()
    }

    private fun assertCrop(expected: Crop) {
        val actual = set.last().second
        assertEquals(expected.quarterTurns, actual.quarterTurns)
        assertEquals("left", expected.left, actual.left, 0.01f)
        assertEquals("top", expected.top, actual.top, 0.01f)
        assertEquals("right", expected.right, actual.right, 0.01f)
        assertEquals("bottom", expected.bottom, actual.bottom, 0.01f)
    }
}
