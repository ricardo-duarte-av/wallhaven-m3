package pt.aguiarvieira.fram3

import android.app.Application
import android.content.Intent
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.net.toUri
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.browserIntent
import pt.aguiarvieira.fram3.data.linkIn
import pt.aguiarvieira.fram3.data.wallpaperIdIn
import pt.aguiarvieira.fram3.ui.DetailRoute
import pt.aguiarvieira.fram3.ui.ExploreRoute

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class WallhavenLinksTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `wallpapers are found in every kind of link`() {
        listOf(
            "https://wallhaven.cc/w/94x38z",
            "http://www.wallhaven.cc/w/94x38z?from=chat#top",
            "wallhaven.cc/w/94X38Z",
            "https://whvn.cc/94x38z",
            "https://w.wallhaven.cc/full/94/wallhaven-94x38z.jpg",
            "https://th.wallhaven.cc/lg/94/94x38z.jpg",
            "Look at this: https://wallhaven.cc/w/94x38z. And https://whvn.cc/abcdef",
        ).forEach { assertEquals(it, "94x38z", wallpaperIdIn(it)) }
    }

    @Test
    fun `other text has none`() {
        listOf(
            "",
            "94x38z",
            "https://wallhaven.cc/",
            "https://wallhaven.cc/tag/328",
            "https://wallhaven.cc/user/someone",
            "https://notwallhaven.cc/w/94x38z",
            "https://example.com/94x38z",
        ).forEach { assertNull(it, wallpaperIdIn(it)) }
    }

    @Test
    fun `opened and shared links are told from a normal start`() {
        assertNull(linkIn(Intent(Intent.ACTION_MAIN)))
        assertEquals("https://whvn.cc/a", linkIn(Intent(Intent.ACTION_VIEW, "https://whvn.cc/a".toUri())))
        assertEquals("a link", linkIn(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "a link")))
        assertEquals("", linkIn(Intent(Intent.ACTION_SEND)))
    }

    @Test
    fun `Android offers the app for wallpapers and not for the rest of the site`() {
        fun offered(url: String): Boolean {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage(context.packageName)
            return context.packageManager.resolveActivity(intent, 0) != null
        }
        assertEquals(true, offered("https://wallhaven.cc/w/94x38z"))
        assertEquals(true, offered("https://whvn.cc/94x38z"))
        assertEquals(false, offered("https://wallhaven.cc/settings/account"))
        assertEquals(false, offered("https://wallhaven.cc/"))
    }

    @Test
    fun `the browser is found by an address this app doesn't open`() {
        val intent = browserIntent("https://wallhaven.cc/w/94x38z".toUri())
        assertEquals("https://wallhaven.cc/w/94x38z", intent.dataString)
        assertNull(context.packageManager.resolveActivity(intent.selector!!.setPackage(context.packageName), 0))
    }

    @Test
    fun `the app can start at a wallpaper`() {
        compose.setContent {
            NavHost(rememberNavController(), startDestination = DetailRoute("94x38z", "link")) {
                composable<ExploreRoute> { Text("explore") }
                composable<DetailRoute> { Text(it.toRoute<DetailRoute>().id) }
            }
        }
        compose.onNodeWithText("94x38z").assertIsDisplayed()
    }
}
