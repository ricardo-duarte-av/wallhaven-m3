package pt.aguiarvieira.fram3.data

import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil3.disk.DiskCache
import java.io.File
import java.io.IOException
import java.io.InputStream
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

/** Decodes an image and rotates it clockwise. Above 16 megapixels it is halved, to fit in memory. */
fun decodeTurned(file: ByteArray, quarterTurns: Int): Bitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(file, 0, file.size, options)
    var sample = 1
    while (options.outWidth.toLong() * options.outHeight / (sample * sample) > 16_000_000) sample *= 2
    val upright = BitmapFactory.decodeByteArray(
        file,
        0,
        file.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
    ) ?: throw IOException("Couldn't read the image")
    val turn = Matrix().apply { postRotate(90f * quarterTurns.mod(4)) }
    return Bitmap.createBitmap(upright, 0, 0, upright.width, upright.height, turn, true)
}

/** Image files come from a public host, so none of these requests carry the API key. */
class WallpaperActions(
    context: Context,
    private val client: OkHttpClient,
    /** Where Coil keeps the files it has shown, unchanged and under their address. */
    private val imageCache: () -> DiskCache?,
) {
    private val context = context.applicationContext

    /** [quarterTurns] rotates it clockwise first. */
    suspend fun setAsWallpaper(wallpaper: Wallpaper, target: WallpaperTarget, quarterTurns: Int = 0) =
        runInterruptible(Dispatchers.IO) {
            val manager = WallpaperManager.getInstance(context)
            fetch(wallpaper) { input ->
                if (quarterTurns.mod(4) == 0) {
                    manager.setStream(input, null, true, target.flags)
                } else {
                    manager.setBitmap(decodeTurned(input.readBytes(), quarterTurns), null, true, target.flags)
                }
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
