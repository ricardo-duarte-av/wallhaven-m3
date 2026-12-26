package pt.aguiarvieira.fram3

import android.app.Application
import coil3.SingletonImageLoader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.ImageCaches
import pt.aguiarvieira.fram3.data.ResizableDiskCache
import pt.aguiarvieira.fram3.data.fullImageLoader

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class FullImagesTest {
    private val context = RuntimeEnvironment.getApplication()
    private var limit = 4_000L
    private val caches = ImageCaches(context) { limit }

    private fun ResizableDiskCache.write(key: String, bytes: Int) = openEditor(key)!!.run {
        data.toFile().writeBytes(ByteArray(bytes))
        metadata.toFile().writeText("")
        commit()
    }

    private fun ResizableDiskCache.has(key: String) = openSnapshot(key)?.use { true } ?: false

    @Test
    fun `full images have their own disk cache but share memory`() {
        val thumbnails = SingletonImageLoader.get(context)
        val full = fullImageLoader(thumbnails, caches.fullImages)
        assertSame(caches.fullImages, full.diskCache)
        assertSame(thumbnails.memoryCache, full.memoryCache)
        assertTrue(caches.fullImages.directory != caches.thumbnails.directory)
    }

    @Test
    fun `a lower limit deletes the images used longest ago, at once`() = runTest {
        listOf("a", "b", "c").forEach { caches.fullImages.write(it, 900) }
        assertTrue(caches.fullImages.has("a"))
        assertEquals(2_700L, caches.size())

        limit = 2_400
        caches.resize()
        assertEquals(1_800L, caches.fullImages.maxSize)
        assertEquals(1_800L, caches.size())
        assertNull(caches.fullImages.openSnapshot("b"))

        // It still works, and what was just used is still there.
        assertTrue(caches.fullImages.has("a"))
        caches.thumbnails.write("d", 100)
        assertNotNull(caches.thumbnails.openSnapshot("d"))
    }

    @Test
    fun `clearing leaves nothing`() = runTest {
        caches.fullImages.write("a", 900)
        caches.thumbnails.write("b", 100)
        caches.clear()
        assertEquals(0L, caches.size())
    }
}
