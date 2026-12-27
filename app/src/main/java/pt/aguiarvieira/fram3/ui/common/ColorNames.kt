package pt.aguiarvieira.fram3.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pt.aguiarvieira.fram3.R

/** What Wallhaven's colors are called. Several share a name, as they do in everyday speech. */
val colorNames: Map<String, Int> = mapOf(
    "660000" to R.string.color_dark_red,
    "990000" to R.string.color_dark_red,
    "cc0000" to R.string.color_red,
    "cc3333" to R.string.color_red,
    "ea4c88" to R.string.color_pink,
    "993399" to R.string.color_purple,
    "663399" to R.string.color_purple,
    "333399" to R.string.color_dark_blue,
    "0066cc" to R.string.color_blue,
    "0099cc" to R.string.color_light_blue,
    "66cccc" to R.string.color_turquoise,
    "77cc33" to R.string.color_light_green,
    "669900" to R.string.color_green,
    "336600" to R.string.color_dark_green,
    "666600" to R.string.color_olive,
    "999900" to R.string.color_olive,
    "cccc33" to R.string.color_yellow,
    "ffff00" to R.string.color_yellow,
    "ffcc33" to R.string.color_yellow,
    "ff9900" to R.string.color_orange,
    "ff6600" to R.string.color_orange,
    "cc6633" to R.string.color_light_brown,
    "996633" to R.string.color_brown,
    "663300" to R.string.color_dark_brown,
    "000000" to R.string.color_black,
    "999999" to R.string.color_gray,
    "cccccc" to R.string.color_light_gray,
    "ffffff" to R.string.color_white,
    "424153" to R.string.color_dark_gray,
)

/** For screen readers: the name, and the code to tell those with the same name apart. */
@Composable
fun colorDescription(hex: String): String {
    val name = colorNames[hex] ?: return stringResource(R.string.color_description, hex)
    return stringResource(R.string.color_named, stringResource(name), hex)
}
