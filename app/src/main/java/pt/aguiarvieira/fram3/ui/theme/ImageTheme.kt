package pt.aguiarvieira.fram3.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animate
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope

/**
 * The app in the colors of [wallpaper], unless the user turned that off. Lists prepare them, see
 * [PrepareColors], so the first frame usually has them. Otherwise, with [fade], the screen starts in the
 * app's colors and changes once it has opened: a fade draws all of the screen anew for every frame,
 * which must not hold up a moving image.
 */
@Composable
fun WallpaperTheme(wallpaper: Wallpaper?, fade: Boolean = false, content: @Composable () -> Unit) {
    val address = wallpaper?.thumbs?.original?.takeIf { LocalAppSettings.current.imageColors }
    val seed = rememberSeed(address)
    val transition = LocalScreenVisibilityScope.current?.transition
    var opened by rememberSaveable { mutableStateOf(!fade || seed != null) }
    if (transition == null || transition.currentState == EnterExitState.Visible) SideEffect { opened = true }
    ImageTheme(seed.takeIf { opened }, fade, content)
}

/** The app in colors made from [seed], light, dark or black as it is around this. Null keeps its colors. */
@Composable
fun ImageTheme(seed: Color?, fade: Boolean = false, content: @Composable () -> Unit) {
    val around = MaterialTheme.colorScheme
    val colors = remember(around, seed) { if (seed == null) around else colorsFrom(seed, around) }
    MaterialExpressiveTheme(
        colorScheme = if (fade) fadingTo(colors) else colors,
        motionScheme = MaterialTheme.motionScheme,
        content = content,
    )
}

/** Starts as the first [colors], and fades whenever they change. */
@Composable
private fun fadingTo(colors: ColorScheme): ColorScheme {
    var shown by remember { mutableStateOf(colors) }
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(colors) {
        val before = shown
        if (before === colors) return@LaunchedEffect
        animate(0f, 1f, animationSpec = spec) { progress, _ -> shown = before.towards(colors, progress) }
        shown = colors
    }
    return shown
}

/**
 * Works out the colors for the thumbnail at [address] while it is in a list, so that the wallpaper can
 * open in them. Only once it is [loaded], and not for those that merely scroll past.
 */
@Composable
fun PrepareColors(address: String, loaded: () -> Boolean) {
    if (!LocalAppSettings.current.imageColors) return
    val context = LocalContext.current
    // Not those around it, which belong to another wallpaper in a list of similar ones.
    val app = LocalAppColors.current ?: return
    LaunchedEffect(address, app) {
        snapshotFlow(loaded).first { it }
        delay(200)
        val seed = loadSeed(context, address, inAdvance = true) ?: return@LaunchedEffect
        withContext(oneAtATime) { colorsFrom(seed, app) }
    }
}

internal fun knowsColorsOf(address: String) = seeds[address] != null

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

private val seeds = LruCache<String, Seed>(1_000)

/** By the colors they replace, and the one they are made from. */
private val madeColors = LruCache<Pair<ColorScheme, Color>, ColorScheme>(300)

private fun colorsFrom(seed: Color, around: ColorScheme): ColorScheme =
    madeColors[around to seed] ?: around.madeFrom(seed).also { madeColors.put(around to seed, it) }

/** Leaves the rest of the processor to the list. */
private val oneAtATime = Dispatchers.Default.limitedParallelism(1)

/** [inAdvance] is for an image that nobody has opened yet: it doesn't download anything. */
private suspend fun loadSeed(context: Context, address: String, inAdvance: Boolean = false): Color? {
    seeds[address]?.let { return it.color }
    val request = ImageRequest.Builder(context)
        .data(address)
        .size(SEED_PIXELS)
        // Its pixels have to be readable.
        .allowHardware(false)
        // This small copy must not replace the one that lists show.
        .memoryCachePolicy(CachePolicy.DISABLED)
        .networkCachePolicy(if (inAdvance) CachePolicy.DISABLED else CachePolicy.ENABLED)
        .build()
    val result = SingletonImageLoader.get(context).execute(request)
    // Without a connection, say. Not remembered, so the next time tries again.
    val bitmap = (result as? SuccessResult)?.image?.toBitmap() ?: return null
    val seed = withContext(if (inAdvance) oneAtATime else Dispatchers.Default) { seedIn(bitmap) }
    seeds.put(address, Seed(seed))
    return seed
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

private fun ColorScheme.towards(other: ColorScheme, progress: Float): ColorScheme {
    fun mix(color: ColorScheme.() -> Color) = lerp(color(), other.color(), progress)
    return copy(
        primary = mix { primary },
        onPrimary = mix { onPrimary },
        primaryContainer = mix { primaryContainer },
        onPrimaryContainer = mix { onPrimaryContainer },
        inversePrimary = mix { inversePrimary },
        secondary = mix { secondary },
        onSecondary = mix { onSecondary },
        secondaryContainer = mix { secondaryContainer },
        onSecondaryContainer = mix { onSecondaryContainer },
        tertiary = mix { tertiary },
        onTertiary = mix { onTertiary },
        tertiaryContainer = mix { tertiaryContainer },
        onTertiaryContainer = mix { onTertiaryContainer },
        background = mix { background },
        onBackground = mix { onBackground },
        surface = mix { surface },
        onSurface = mix { onSurface },
        surfaceVariant = mix { surfaceVariant },
        onSurfaceVariant = mix { onSurfaceVariant },
        surfaceTint = mix { surfaceTint },
        inverseSurface = mix { inverseSurface },
        inverseOnSurface = mix { inverseOnSurface },
        error = mix { error },
        onError = mix { onError },
        errorContainer = mix { errorContainer },
        onErrorContainer = mix { onErrorContainer },
        outline = mix { outline },
        outlineVariant = mix { outlineVariant },
        surfaceBright = mix { surfaceBright },
        surfaceDim = mix { surfaceDim },
        surfaceContainer = mix { surfaceContainer },
        surfaceContainerHigh = mix { surfaceContainerHigh },
        surfaceContainerHighest = mix { surfaceContainerHighest },
        surfaceContainerLow = mix { surfaceContainerLow },
        surfaceContainerLowest = mix { surfaceContainerLowest },
        primaryFixed = mix { primaryFixed },
        primaryFixedDim = mix { primaryFixedDim },
        onPrimaryFixed = mix { onPrimaryFixed },
        onPrimaryFixedVariant = mix { onPrimaryFixedVariant },
        secondaryFixed = mix { secondaryFixed },
        secondaryFixedDim = mix { secondaryFixedDim },
        onSecondaryFixed = mix { onSecondaryFixed },
        onSecondaryFixedVariant = mix { onSecondaryFixedVariant },
        tertiaryFixed = mix { tertiaryFixed },
        tertiaryFixedDim = mix { tertiaryFixedDim },
        onTertiaryFixed = mix { onTertiaryFixed },
        onTertiaryFixedVariant = mix { onTertiaryFixedVariant },
    )
}

private const val SEED_PIXELS = 96
