package pt.aguiarvieira.fram3

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.DataStoreAppSettings
import pt.aguiarvieira.fram3.data.GridSize
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.ThemeMode
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.CountIfNsfw
import pt.aguiarvieira.fram3.ui.common.LocalNsfwOnScreen
import pt.aguiarvieira.fram3.ui.common.NsfwOnScreen

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AppSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    private fun wallpaper(id: String, purity: Purity = Purity.SFW) = Wallpaper(
        id = id,
        url = "https://wallhaven.cc/w/$id",
        purity = purity,
        category = Category.GENERAL,
        width = 1,
        height = 1,
        resolution = "1x1",
        path = "full/$id",
        thumbs = Thumbs("l", "o", "s"),
    )

    @Test
    fun `settings are kept`() = runTest {
        val store = DataStoreAppSettings(RuntimeEnvironment.getApplication())
        val changed = AppSettings(
            theme = ThemeMode.DARK,
            pureBlack = true,
            phoneColors = false,
            imageColors = false,
            gridSize = GridSize.SMALL,
            dataSaver = true,
            cacheMegabytes = 1000,
            hideNsfwInRecents = true,
            notifyNews = true,
            newsEveryHours = 6,
            newsOnlyWifi = false,
        )
        store.save(changed)
        assertEquals(changed, store.settings.first())
    }

    @Test
    fun `the data saver asks only on mobile data and for images not yet here`() = runTest {
        var on = false
        var metered = true
        val saver = DataSaver({ on }, { metered }, { it == "full/cached" })
        assertFalse(saver.asksFirst(wallpaper("a")))

        on = true
        assertTrue(saver.asksFirst(wallpaper("a")))
        assertFalse(saver.asksFirst(wallpaper("cached")))
        metered = false
        assertFalse(saver.asksFirst(wallpaper("a")))

        metered = true
        saver.allow(wallpaper("a"))
        assertFalse(saver.asksFirst(wallpaper("a")))
        assertTrue(saver.asksFirst(wallpaper("b")))
    }

    @Test
    fun `NSFW counts only while it is on screen`() {
        val onScreen = NsfwOnScreen()
        var shown by mutableStateOf(listOf(wallpaper("a"), wallpaper("b", Purity.SKETCHY)))
        compose.setContent {
            CompositionLocalProvider(LocalNsfwOnScreen provides onScreen) { shown.forEach { CountIfNsfw(it) } }
        }
        compose.waitForIdle()
        assertEquals(0, onScreen.count)

        shown = listOf(wallpaper("c", Purity.NSFW), wallpaper("d", Purity.NSFW))
        compose.waitForIdle()
        assertEquals(2, onScreen.count)

        shown = emptyList()
        compose.waitForIdle()
        assertEquals(0, onScreen.count)
    }
}
