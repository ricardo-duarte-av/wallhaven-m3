package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.aguiarvieira.fram3.data.decodeTurned

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
class TurnedWallpaperTest {
    /** 3 x 2, white but for a red top left corner. */
    private val file = ByteArrayOutputStream().also { out ->
        Bitmap.createBitmap(3, 2, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            setPixel(0, 0, Color.RED)
            compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }.toByteArray()

    @Test
    fun `a quarter turn moves the top left corner to the top right`() {
        val turned = decodeTurned(file, 1)
        assertEquals(2 to 3, turned.width to turned.height)
        assertEquals(Color.RED, turned.getPixel(1, 0))
    }

    @Test
    fun `a quarter turn back moves it to the bottom left`() {
        val turned = decodeTurned(file, -1)
        assertEquals(2 to 3, turned.width to turned.height)
        assertEquals(Color.RED, turned.getPixel(0, 2))
    }
}
