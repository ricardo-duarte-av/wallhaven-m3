package pt.aguiarvieira.fram3.data

import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil3.disk.DiskCache
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.OkHttpClient
import okhttp3.Request

enum class WallpaperTarget(val flags: Int) {
    HOME(WallpaperManager.FLAG_SYSTEM),
    LOCK(WallpaperManager.FLAG_LOCK),
    BOTH(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
}

/** A file other apps can read through [uri]. */
data class SharedImage(val uri: Uri, val mimeType: String)

/**
 * The part of an image to use, each side as a fraction of the whole, and how far to turn that part
 * clockwise afterwards.
 */
data class Crop(val left: Float, val top: Float, val right: Float, val bottom: Float, val quarterTurns: Int = 0)

/**
 * Reads only the [crop] of an image, so even the largest fit in memory. It comes back at least
 * [width] x [height] if the file has that many pixels there, but less than twice both.
 */
fun decodeCropped(file: ByteArray, crop: Crop, width: Int, height: Int): Bitmap {
    val decoder = regionDecoder(file)
    val part: Bitmap? = try {
        val left = (crop.left * decoder.width).roundToInt().coerceIn(0, decoder.width - 1)
        val top = (crop.top * decoder.height).roundToInt().coerceIn(0, decoder.height - 1)
        val region = Rect(
            left,
            top,
            (crop.right * decoder.width).roundToInt().coerceIn(left + 1, decoder.width),
            (crop.bottom * decoder.height).roundToInt().coerceIn(top + 1, decoder.height),
        )
        val sideways = crop.quarterTurns.mod(2) == 1
        val neededWidth = if (sideways) height else width
        val neededHeight = if (sideways) width else height
        var sample = 1
        while (region.width() >= neededWidth * sample * 2 && region.height() >= neededHeight * sample * 2) sample *= 2
        decoder.decodeRegion(region, BitmapFactory.Options().apply { inSampleSize = sample })
    } finally {
        decoder.recycle()
    }
    if (part == null) throw IOException("Couldn't read the image")
    if (crop.quarterTurns.mod(4) == 0) return part
    val turn = Matrix().apply { postRotate(90f * crop.quarterTurns.mod(4)) }
    return Bitmap.createBitmap(part, 0, 0, part.width, part.height, turn, true)
}

private fun regionDecoder(file: ByteArray): BitmapRegionDecoder {
    val decoder: BitmapRegionDecoder? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BitmapRegionDecoder.newInstance(file, 0, file.size)
    } else {
        @Suppress("DEPRECATION")
        BitmapRegionDecoder.newInstance(file, 0, file.size, false)
    }
    return decoder ?: throw IOException("Couldn't read the image")
}

/** Image files come from a public host, so none of these requests carry the API key. */
class WallpaperActions(
    context: Context,
    private val client: OkHttpClient,
    /** Where Coil keeps the files it has shown, unchanged and under their address. */
    private val imageCache: () -> DiskCache?,
) {
    private val context = context.applicationContext

    /** The whole wallpaper. Android decides which part the screen shows. */
    suspend fun setAsWallpaper(wallpaper: Wallpaper, target: WallpaperTarget) = runInterruptible(Dispatchers.IO) {
        val manager = WallpaperManager.getInstance(context)
        fetch(wallpaper) { manager.setStream(it, null, true, target.flags) }
    }

    /** Only the [crop], for a screen of [width] x [height] pixels. */
    suspend fun setAsWallpaper(wallpaper: Wallpaper, target: WallpaperTarget, crop: Crop, width: Int, height: Int) =
        runInterruptible(Dispatchers.IO) {
            val manager = WallpaperManager.getInstance(context)
            fetch(wallpaper) { input ->
                // Cut here, as not every phone follows the crop that Android can be given with the whole file.
                val cropped = decodeCropped(input.readBytes(), crop, width, height)
                manager.setBitmap(cropped, null, true, target.flags)
            }
        }

    /** Copies the full image to a folder other apps can be given files from, under its own name. */
    suspend fun fetchForSharing(wallpaper: Wallpaper): SharedImage = runInterruptible(Dispatchers.IO) {
        val folder = File(context.cacheDir, "shared").apply { mkdirs() }
        // Not right after sharing: the other app may still be reading the file.
        val old = System.currentTimeMillis() - KEEP_SHARED_MS
        folder.listFiles()?.filter { it.lastModified() < old }?.forEach { it.delete() }

        val file = File(folder, wallpaper.fileName)
        if (!file.exists()) {
            val partial = File.createTempFile("partial", null, folder)
            try {
                fetch(wallpaper) { input -> partial.outputStream().use { input.copyTo(it) } }
                if (!partial.renameTo(file)) throw IOException("Couldn't store the image")
            } finally {
                partial.delete()
            }
        }
        SharedImage(FileProvider.getUriForFile(context, "${context.packageName}.files", file), wallpaper.fileType)
    }

    /** The original file: the copy the details screen already loaded, or else a new download. */
    private fun fetch(wallpaper: Wallpaper, read: (InputStream) -> Unit) {
        val cached = imageCache()?.openSnapshot(wallpaper.path)
        if (cached != null) {
            cached.use { snapshot -> snapshot.data.toFile().inputStream().use(read) }
            return
        }
        client.newCall(Request.Builder().url(wallpaper.path).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            read(response.body.byteStream())
        }
    }

    fun download(wallpaper: Wallpaper) {
        val request = DownloadManager.Request(wallpaper.path.toUri())
            .setTitle(wallpaper.fileName)
            .setMimeType(wallpaper.fileType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Fram3/${wallpaper.fileName}")
        context.getSystemService(DownloadManager::class.java).enqueue(request)
    }

    private companion object {
        const val KEEP_SHARED_MS = 60 * 60 * 1000L
    }
}
