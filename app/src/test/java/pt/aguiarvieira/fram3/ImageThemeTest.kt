package pt.aguiarvieira.fram3

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.aguiarvieira.fram3.ui.theme.fram3Dark
import pt.aguiarvieira.fram3.ui.theme.fram3Light
import pt.aguiarvieira.fram3.ui.theme.madeFrom
import pt.aguiarvieira.fram3.ui.theme.mainColor
import pt.aguiarvieira.fram3.ui.theme.onBlack

class ImageThemeTest {
    private val green = Color(0xFF3F7D3A)
    private val vividRed = Color(0xFFFF1010)

    private fun main(vararg pixels: Pair<Color, Int>) = mainColor(pixels.associate { (color, count) -> color.toArgb() to count })

    @Test
    fun `the color that covers most wins from a small vivid one`() {
        assertEquals(green.toArgb(), main(green to 700, vividRed to 100, Color.White to 200))
    }

    @Test
    fun `shades of one hue count together`() {
        assertEquals(green.toArgb(), main(green to 300, Color(0xFF2F6D2A) to 250, vividRed to 400))
    }

    @Test
    fun `an image without colors has none`() {
        assertNull(main(Color.Black to 500, Color.Gray to 300, Color.White to 200))
        assertNull(main(Color.Gray to 980, vividRed to 20))
        assertNull(main())
    }

    @Test
    fun `light, dark and black stay so`() {
        assertTrue(fram3Light.madeFrom(green).surface.luminance() > 0.5f)
        val dark = fram3Dark.madeFrom(green)
        assertTrue(dark.surface.luminance() < 0.1f)
        assertNotEquals(Color.Black, dark.surface)
        assertEquals(Color.Black, fram3Dark.onBlack().madeFrom(green).surface)
    }

    @Test
    fun `text stays readable whatever the image`() {
        val seeds = listOf(green, vividRed, Color(0xFFFFE600), Color(0xFF101840), Color(0xFF00E5FF), Color(0xFFF0C8E0))
        for (around in listOf(fram3Light, fram3Dark, fram3Dark.onBlack())) for (seed in seeds) {
            val colors = around.madeFrom(seed)
            val pairs = listOf(
                colors.onSurface to colors.surface,
                colors.onSurfaceVariant to colors.surfaceContainerHigh,
                colors.primary to colors.surface,
                colors.onPrimary to colors.primary,
                colors.onPrimaryContainer to colors.primaryContainer,
                colors.onTertiaryContainer to colors.tertiaryContainer,
            )
            pairs.forEachIndexed { index, (text, behind) ->
                val contrast = contrast(text, behind)
                assertTrue("Pair $index for ${Integer.toHexString(seed.toArgb())}: $contrast", contrast >= 4.5f)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
