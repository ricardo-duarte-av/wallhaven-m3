package pt.aguiarvieira.fram3.data

import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import okio.Path.Companion.toOkioPath

/**
 * Loads full wallpapers. They are kept apart on disk, as a few dozen would otherwise push every
 * thumbnail out of the cache. Both are limited to 2% of the free space and 250 MB, Coil's defaults.
 */
fun fullImageLoader(context: Context): ImageLoader = SingletonImageLoader.get(context).newBuilder()
    .diskCache { DiskCache.Builder().directory(context.cacheDir.resolve("full_images").toOkioPath()).build() }
    .build()
