package pt.aguiarvieira.fram3

import android.app.Application
import android.content.Intent
import coil3.disk.DiskCache
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.ui.detail.shareIntent

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class WallpaperSharingTest {
    private val context = RuntimeEnvironment.getApplication()
    private val server = MockWebServer()
    private val imageCache = DiskCache.Builder().directory(File(context.cacheDir, "images").toOkioPath()).build()
    private val actions = WallpaperActions(context, OkHttpClient()) { imageCache }
    private val folder = File(context.cacheDir, "shared")

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() {
        imageCache.shutdown()
        server.close()
    }

    private fun wallpaper(id: String = "a") = Wallpaper(
        id = id,
        url = "https://wallhaven.cc/w/a",
        purity = Purity.SFW,
        category = Category.GENERAL,
        width = 1,
        height = 1,
        resolution = "1x1",
        fileType = "image/png",
        path = server.url("/full/wallhaven-$id.png").toString(),
        thumbs = Thumbs("l", "o", "s"),
    )

    // One test for everything that makes an address: FileProvider remembers the cache folder for the
    // life of the process, and Robolectric gives each test a new one.
    @Test
    fun `sharing sends the image itself, downloaded only when needed`() = runTest {
        server.enqueue(MockResponse(body = "pixels"))
        val shared = actions.fetchForSharing(wallpaper())
        val intent = shareIntent(shared)

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertEquals("content", shared.uri.scheme)
        assertEquals(shared.uri, intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java))
        assertEquals(shared.uri, intent.clipData?.getItemAt(0)?.uri)
        assertNotEquals(0, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // A link next to the image makes some apps send only the link.
        assertFalse(intent.hasExtra(Intent.EXTRA_TEXT))
        val content = context.contentResolver.openInputStream(shared.uri)!!.use { it.readBytes().decodeToString() }
        assertEquals("pixels", content)

        // The second time it's already there.
        actions.fetchForSharing(wallpaper())
        assertEquals(1, server.requestCount)

        // One that was shown on screen comes from the image cache.
        val shown = wallpaper("b")
        val editor = imageCache.openEditor(shown.path)!!
        editor.data.toFile().writeText("shown")
        editor.metadata.toFile().writeText("")
        editor.commit()
        actions.fetchForSharing(shown)
        assertEquals("shown", File(folder, "wallhaven-b.png").readText())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `a failed fetch leaves nothing behind`() = runTest {
        server.enqueue(MockResponse(code = 404))
        try {
            actions.fetchForSharing(wallpaper())
            fail("Expected an IOException")
        } catch (_: IOException) {
            assertTrue(folder.listFiles().orEmpty().isEmpty())
        }
    }
}
