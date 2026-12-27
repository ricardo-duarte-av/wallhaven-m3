package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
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
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme
import pt.aguiarvieira.fram3.ui.viewer.ViewerContent
import pt.aguiarvieira.fram3.ui.viewer.rememberViewerPages

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
@OptIn(DelicateCoilApi::class)
class ViewerTest {
    @get:Rule
    val compose = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val wallpapers = listOf(1000, 2000, 3000).mapIndexed { index, size -> wallpaper("w$index", size) }
    private val shown = mutableListOf<String>()
    private var favorites by mutableStateOf(emptySet<String>())
    private val cropped = mutableListOf<Pair<String, Int>>()
    /** Holds back the last wallpaper until completed. */
    private val fullImage = CompletableDeferred<Unit>()
    private lateinit var loader: ImageLoader

    @Before
    fun setUp() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        loader = ImageLoader.Builder(RuntimeEnvironment.getApplication())
            .components {
                add(
                    Interceptor {
                        if (it.request.data == "art/w2") fullImage.await()
                        SuccessResult(bitmap.asImage(), it.request, DataSource.MEMORY_CACHE)
                    },
                )
            }
            .build()
        SingletonImageLoader.setUnsafe(loader)
    }

    @After
    fun tearDown() {
        scope.cancel()
        SingletonImageLoader.reset()
    }

    @Test
    fun `it opens at the tapped wallpaper and swipes through the list it came from`() {
        val list = flowOf(PagingData.from(wallpapers)).cachedIn(scope)
        var open by mutableStateOf(false)
        compose.setContent {
            Fram3Theme { if (open) Viewer(list, wallpapers[1]) else Box { list.collectAsLazyPagingItems() } }
        }
        compose.waitForIdle()
        open = true

        compose.onNodeWithText("2000 × 2000").assertIsDisplayed()
        assertEquals(listOf("w1"), shown)

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("3000 × 3000").assertIsDisplayed()
        assertEquals(listOf("w1", "w2"), shown)
    }

    @Test
    fun `without its list it shows the one wallpaper`() {
        compose.setContent { Fram3Theme { Viewer(null, wallpapers[1]) } }
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("2000 × 2000").assertIsDisplayed()
        assertEquals(listOf("w1"), shown)
    }

    @Test
    fun `the heart adds and removes the wallpaper on screen`() {
        favorites = setOf("w0")
        compose.setContent { Fram3Theme { Viewer(null, wallpapers[1]) } }
        val heart = compose.onNodeWithContentDescription("Favorite")
        heart.assertIsOff().performClick()
        heart.assertIsOn()
        assertEquals(setOf("w0", "w1"), favorites)
        heart.performClick()
        assertEquals(setOf("w0"), favorites)
    }

    @Test
    fun `a tap hides the controls and another brings them back`() {
        compose.setContent { Fram3Theme { Viewer(null, wallpapers[0]) } }
        val back = compose.onNodeWithContentDescription("Back")
        back.assertIsDisplayed()

        tap()
        back.assertDoesNotExist()
        tap()
        back.assertIsDisplayed()
    }

    @Test
    fun `it says so while the full image is downloading`() {
        fun indicators() = compose
            .onAllNodesWithContentDescription("Downloading the full image", useUnmergedTree = true)
            .fetchSemanticsNodes().size
        compose.setContent { Fram3Theme { Viewer(null, wallpapers[2]) } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(1, indicators())

        fullImage.complete(Unit)
        compose.waitUntil(5_000) { indicators() == 0 }
    }

    @Test
    fun `the data saver asks before loading the full image, once`() {
        val saver = DataSaver(on = { true }, metered = { true }, cached = { false })
        fullImage.complete(Unit)
        var open by mutableStateOf(true)
        compose.setContent { Fram3Theme { if (open) Viewer(null, wallpapers[2], saver) } }
        // Whether to ask is found out on another thread.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Load full image", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        val button = compose.onNodeWithText("Load full image", substring = true)
        button.performClick()
        button.assertDoesNotExist()

        open = false
        compose.waitForIdle()
        open = true
        compose.waitForIdle()
        button.assertDoesNotExist()
    }

    @Test
    fun `a rotated wallpaper stays rotated on the page that sets it`() {
        compose.setContent { Fram3Theme { Viewer(null, wallpapers[0]) } }
        compose.onNodeWithContentDescription("Rotate left").performClick()
        compose.onNodeWithContentDescription("Set wallpaper").performClick()
        assertEquals("w0" to 3, cropped.single())

        compose.onNodeWithContentDescription("Rotate right").performClick()
        compose.onNodeWithContentDescription("Rotate right").performClick()
        compose.onNodeWithContentDescription("Set wallpaper").performClick()
        assertEquals("w0" to 1, cropped.last())
    }

    @Test
    fun `zoom can be reset once zoomed in`() {
        compose.setContent { Fram3Theme { Viewer(null, wallpapers[0]) } }
        val reset = compose.onNodeWithContentDescription("Reset zoom")
        reset.assertIsNotEnabled()

        // Nothing happens until the full image is there, which takes a moment of real time.
        compose.waitUntil(10_000) {
            compose.onRoot().performTouchInput { doubleClick(center) }
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
            runCatching { reset.assertIsEnabled() }.isSuccess
        }
        reset.performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        reset.assertIsNotEnabled()
    }

    private fun tap() {
        compose.onRoot().performTouchInput { click(center) }
        // A tap only counts once it can no longer become a double tap.
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Composable
    private fun Viewer(list: Flow<PagingData<Wallpaper>>?, opened: Wallpaper, dataSaver: DataSaver? = null) {
        ViewerContent(
            pages = rememberViewerPages(list, opened),
            fullImages = loader,
            origin = "list",
            favoriteIds = favorites,
            snackbar = remember { SnackbarHostState() },
            onShow = { shown += it.id },
            onToggleFavorite = { favorites = if (it.id in favorites) favorites - it.id else favorites + it.id },
            onDownload = {},
            onCrop = { wallpaper, turns -> cropped += wallpaper.id to turns },
            onBack = {},
            dataSaver = dataSaver,
        )
    }

    private fun wallpaper(id: String, size: Int) = Wallpaper(
        id = id,
        url = "https://wallhaven.cc/w/$id",
        purity = Purity.SFW,
        category = Category.GENERAL,
        width = size,
        height = size,
        resolution = "${size}x$size",
        path = "art/$id",
        thumbs = Thumbs("art/$id", "art/$id", "art/$id"),
    )
}
