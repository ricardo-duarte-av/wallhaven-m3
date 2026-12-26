package pt.aguiarvieira.fram3

import android.app.Application
import coil3.SingletonImageLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.fullImageLoader

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class FullImagesTest {
    @Test
    fun `full images have their own disk cache but share memory`() {
        val context = RuntimeEnvironment.getApplication()
        val thumbnails = SingletonImageLoader.get(context)
        val full = fullImageLoader(context)
        assertEquals("full_images", full.diskCache?.directory?.name)
        assertNotEquals(thumbnails.diskCache?.directory, full.diskCache?.directory)
        assertSame(thumbnails.memoryCache, full.memoryCache)
    }
}
