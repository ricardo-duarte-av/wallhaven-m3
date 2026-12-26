package pt.aguiarvieira.fram3.data

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath

/** A disk cache whose limit can change while the app runs, which Coil's own can't. */
class ResizableDiskCache(override val directory: Path, private val limit: () -> Long) : DiskCache {
    private var open: DiskCache? = null

    /** Opened when first used, as that is always away from the main thread and [limit] may have to be read. */
    private fun cache(): DiskCache = open ?: create().also { open = it }

    private fun create() = DiskCache.Builder().directory(directory).maxSizeBytes(limit()).build()

    /** Follows a changed limit, deleting what was used longest ago if there is now too much. */
    @Synchronized
    fun resize() {
        shutdown()
        // Closing trims to the limit, but only once the cache has read what it holds.
        create().run {
            size
            shutdown()
        }
    }

    override val fileSystem: FileSystem get() = FileSystem.SYSTEM
    override val size: Long @Synchronized get() = cache().size
    override val maxSize: Long @Synchronized get() = cache().maxSize

    @Synchronized
    override fun openSnapshot(key: String): DiskCache.Snapshot? = cache().openSnapshot(key)

    @Synchronized
    override fun openEditor(key: String): DiskCache.Editor? = cache().openEditor(key)

    @Synchronized
    override fun remove(key: String): Boolean = cache().remove(key)

    @Synchronized
    override fun clear() = cache().clear()

    @Synchronized
    override fun shutdown() {
        open?.shutdown()
        open = null
    }
}

/**
 * The images kept to show again. Full wallpapers are apart from the rest, as a few dozen would
 * otherwise push every thumbnail out.
 */
class ImageCaches(context: Context, /** For both together, in bytes. */ private val limit: () -> Long) {
    private val folder = context.cacheDir.toOkioPath()

    /** Also has profile pictures. In the folder Coil would choose itself. */
    val thumbnails = ResizableDiskCache(folder / "coil3_disk_cache") { limit() / 4 }
    val fullImages = ResizableDiskCache(folder / "full_images") { limit() / 4 * 3 }

    suspend fun size(): Long = withContext(Dispatchers.IO) { thumbnails.size + fullImages.size }

    /** Follows a changed limit. */
    suspend fun resize() = withContext(Dispatchers.IO) {
        thumbnails.resize()
        fullImages.resize()
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        thumbnails.clear()
        fullImages.clear()
    }
}

/** Loads full wallpapers. Shares its memory with [thumbnails], the loader for everything else. */
fun fullImageLoader(thumbnails: ImageLoader, cache: DiskCache): ImageLoader =
    thumbnails.newBuilder().diskCache { cache }.build()
