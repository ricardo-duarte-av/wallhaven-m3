package pt.aguiarvieira.fram3.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.scale
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.scheme.SchemeTonalSpot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings

/** The app in the colors of [wallpaper], unless the user turned that off. */
@Composable
fun WallpaperTheme(wallpaper: Wallpaper?, content: @Composable () -> Unit) {
    val address = wallpaper?.thumbs?.original?.takeIf { LocalAppSettings.current.imageColors }
    ImageTheme(rememberSeed(address), content)
}

/**
 * The app in colors made from [seed], light, dark or black as it is around this. Null keeps its colors.
 * They change at once: fading them would draw the whole screen anew for every frame, while it opens.
 */
@Composable
fun ImageTheme(seed: Color?, content: @Composable () -> Unit) {
    val around = MaterialTheme.colorScheme
    MaterialExpressiveTheme(
        colorScheme = remember(around, seed) { if (seed == null) around else around.madeFrom(seed) },
        motionScheme = MaterialTheme.motionScheme,
        content = content,
    )
}

/** The color to make others from for the image at [address]. Null until it is known, or if it has none. */
@Composable
private fun rememberSeed(address: String?): Color? {
    val context = LocalContext.current
    // Keeps the previous image's until the next one's is known.
    val seed by produceState(address?.let { seeds[it] }?.color, address) {
        value = address?.let { loadSeed(context, it) }
    }
    return seed
}

/** [color] is null for an image without a usable one. */
private class Seed(val color: Color?)

private val seeds = LruCache<String, Seed>(256)

private suspend fun loadSeed(context: Context, address: String): Color? {
    seeds[address]?.let { return it.color }
    val request = ImageRequest.Builder(context)
        .data(address)
        .size(SEED_PIXELS)
        // Its pixels have to be readable.
        .allowHardware(false)
        // This small copy must not replace the one that lists show.
        .memoryCachePolicy(CachePolicy.DISABLED)
        .build()
    val result = SingletonImageLoader.get(context).execute(request)
    // Without a connection, say. Not remembered, so the next time tries again.
    val bitmap = (result as? SuccessResult)?.image?.toBitmap() ?: return null
    return withContext(Dispatchers.Default) { seedIn(bitmap) }.also { seeds.put(address, Seed(it)) }
}

internal fun seedIn(bitmap: Bitmap): Color? {
    val small = bitmap.scale(SEED_PIXELS, SEED_PIXELS)
    val pixels = IntArray(SEED_PIXELS * SEED_PIXELS)
    small.getPixels(pixels, 0, SEED_PIXELS, 0, 0, SEED_PIXELS, SEED_PIXELS)
    return mainColor(QuantizerCelebi.quantize(pixels, 128))?.let { Color(it) }
}

/**
 * The most common color within the hue that covers most of an image, given how many pixels each color has.
 * Grays, near black and near white don't count, and an image with little else has none. Material's own
 * choice prefers a small vivid detail over what the picture mostly is.
 */
internal fun mainColor(pixelsByColor: Map<Int, Int>): Int? {
    val colorful = pixelsByColor.filterKeys {
        val color = Hct.fromInt(it)
        color.chroma >= 16 && color.tone in 10.0..95.0
    }
    if (colorful.isEmpty() || colorful.values.sum() < pixelsByColor.values.sum() * 0.05) return null
    return colorful.entries
        .groupBy { (Hct.fromInt(it.key).hue / 30).toInt() }
        .values.maxBy { hue -> hue.sumOf { it.value } }
        .maxBy { it.value }.key
}

internal fun ColorScheme.madeFrom(seed: Color): ColorScheme {
    val dark = surface.luminance() < 0.5f
    val made = SchemeTonalSpot(Hct.fromInt(seed.toArgb()), dark, 0.0, ColorSpec.SpecVersion.SPEC_2025)
    val colors = copy(
        primary = Color(made.primary),
        onPrimary = Color(made.onPrimary),
        primaryContainer = Color(made.primaryContainer),
        onPrimaryContainer = Color(made.onPrimaryContainer),
        inversePrimary = Color(made.inversePrimary),
        secondary = Color(made.secondary),
        onSecondary = Color(made.onSecondary),
        secondaryContainer = Color(made.secondaryContainer),
        onSecondaryContainer = Color(made.onSecondaryContainer),
        tertiary = Color(made.tertiary),
        onTertiary = Color(made.onTertiary),
        tertiaryContainer = Color(made.tertiaryContainer),
        onTertiaryContainer = Color(made.onTertiaryContainer),
        background = Color(made.background),
        onBackground = Color(made.onBackground),
        surface = Color(made.surface),
        onSurface = Color(made.onSurface),
        surfaceVariant = Color(made.surfaceVariant),
        onSurfaceVariant = Color(made.onSurfaceVariant),
        surfaceTint = Color(made.surfaceTint),
        inverseSurface = Color(made.inverseSurface),
        inverseOnSurface = Color(made.inverseOnSurface),
        error = Color(made.error),
        onError = Color(made.onError),
        errorContainer = Color(made.errorContainer),
        onErrorContainer = Color(made.onErrorContainer),
        outline = Color(made.outline),
        outlineVariant = Color(made.outlineVariant),
        surfaceBright = Color(made.surfaceBright),
        surfaceDim = Color(made.surfaceDim),
        surfaceContainer = Color(made.surfaceContainer),
        surfaceContainerHigh = Color(made.surfaceContainerHigh),
        surfaceContainerHighest = Color(made.surfaceContainerHighest),
        surfaceContainerLow = Color(made.surfaceContainerLow),
        surfaceContainerLowest = Color(made.surfaceContainerLowest),
        primaryFixed = Color(made.primaryFixed),
        primaryFixedDim = Color(made.primaryFixedDim),
        onPrimaryFixed = Color(made.onPrimaryFixed),
        onPrimaryFixedVariant = Color(made.onPrimaryFixedVariant),
        secondaryFixed = Color(made.secondaryFixed),
        secondaryFixedDim = Color(made.secondaryFixedDim),
        onSecondaryFixed = Color(made.onSecondaryFixed),
        onSecondaryFixedVariant = Color(made.onSecondaryFixedVariant),
        tertiaryFixed = Color(made.tertiaryFixed),
        tertiaryFixedDim = Color(made.tertiaryFixedDim),
        onTertiaryFixed = Color(made.onTertiaryFixed),
        onTertiaryFixedVariant = Color(made.onTertiaryFixedVariant),
    )
    // Only the pure black theme has this surface.
    return if (surface == Color.Black) colors.onBlack() else colors
}

private const val SEED_PIXELS = 96
