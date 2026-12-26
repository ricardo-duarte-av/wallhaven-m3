package pt.aguiarvieira.fram3.data

import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.Context
import android.os.Environment
import androidx.core.net.toUri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.OkHttpClient
import okhttp3.Request

enum class WallpaperTarget(val flags: Int) {
    HOME(WallpaperManager.FLAG_SYSTEM),
    LOCK(WallpaperManager.FLAG_LOCK),
    BOTH(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
}

/** Image files come from a public host, so none of these requests carry the API key. */
class WallpaperActions(context: Context, private val client: OkHttpClient) {
    private val context = context.applicationContext

    suspend fun setAsWallpaper(wallpaper: Wallpaper, target: WallpaperTarget) = runInterruptible(Dispatchers.IO) {
        client.newCall(Request.Builder().url(wallpaper.path).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            WallpaperManager.getInstance(context)
                .setStream(response.body.byteStream(), null, true, target.flags)
        }
        Unit
    }

    fun download(wallpaper: Wallpaper) {
        val request = DownloadManager.Request(wallpaper.path.toUri())
            .setTitle(wallpaper.fileName)
            .setMimeType(wallpaper.fileType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Fram3/${wallpaper.fileName}")
        context.getSystemService(DownloadManager::class.java).enqueue(request)
    }
}
