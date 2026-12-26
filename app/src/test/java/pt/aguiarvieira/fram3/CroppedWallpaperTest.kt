package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.aguiarvieira.fram3.data.Crop
import pt.aguiarvieira.fram3.data.decodeCropped
import pt.aguiarvieira.fram3.ui.crop.cropOf

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
class CroppedWallpaperTest {
    private val everything = Crop(0f, 0f, 1f, 1f)

    /** White but for one red pixel. */
    private fun file(width: Int, height: Int, redX: Int, redY: Int) = ByteArrayOutputStream().also { out ->
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            setPixel(redX, redY, Color.RED)
            compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }.toByteArray()

    @Test
    fun `only the chosen part is kept`() {
        val part = decodeCropped(file(40, 20, redX = 32, redY = 6), Crop(0.75f, 0.25f, 1f, 0.75f), 10, 10)
        assertEquals(10 to 10, part.width to part.height)
        assertEquals(Color.RED, part.getPixel(2, 1))
    }

    @Test
    fun `a quarter turn moves the top left corner to the top right`() {
        val turned = decodeCropped(file(3, 2, redX = 0, redY = 0), everything.copy(quarterTurns = 1), 2, 3)
        assertEquals(2 to 3, turned.width to turned.height)
        assertEquals(Color.RED, turned.getPixel(1, 0))
    }

    @Test
    fun `a quarter turn back moves it to the bottom left`() {
        val turned = decodeCropped(file(3, 2, redX = 0, redY = 0), everything.copy(quarterTurns = 3), 2, 3)
        assertEquals(2 to 3, turned.width to turned.height)
        assertEquals(Color.RED, turned.getPixel(0, 2))
    }

    @Test
    fun `it is read smaller only while it still fills the screen`() {
        val file = file(800, 400, redX = 0, redY = 0)
        fun size(width: Int, height: Int, turns: Int = 0) =
            decodeCropped(file, everything.copy(quarterTurns = turns), width, height).let { it.width to it.height }
        assertEquals(800 to 400, size(500, 250))
        assertEquals(400 to 200, size(400, 200))
        assertEquals(200 to 100, size(150, 75))
        assertEquals(200 to 400, size(200, 400, turns = 1))
    }

    @Test
    fun `a file that isn't an image fails like a lost connection`() {
        assertThrows(IOException::class.java) { decodeCropped("nothing".toByteArray(), everything, 1, 1) }
    }

    @Test
    fun `the crop is the part of the image inside the screen`() {
        // Twice as wide as the screen, moved a quarter of its width to the left.
        assertEquals(
            Crop(0.25f, 0f, 0.75f, 1f, quarterTurns = 3),
            cropOf(Rect(-50f, 0f, 150f, 200f), Size(100f, 200f), turns = -1),
        )
        // Pinched smaller than the screen for a moment.
        assertEquals(everything, cropOf(Rect(10f, 10f, 90f, 190f), Size(100f, 200f), turns = 0))
        assertNull(cropOf(Rect.Zero, Size(100f, 200f), turns = 0))
    }
}
