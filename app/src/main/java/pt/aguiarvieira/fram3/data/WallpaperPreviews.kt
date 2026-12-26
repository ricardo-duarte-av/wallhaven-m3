package pt.aguiarvieira.fram3.data

import android.util.LruCache

/**
 * Wallpapers recently opened from a list. The details screen shows these at once, without tags or
 * uploader, so the image has somewhere to animate to while the rest loads.
 */
class WallpaperPreviews {
    private val recent = LruCache<String, Wallpaper>(50)

    fun put(wallpaper: Wallpaper) {
        recent.put(wallpaper.id, wallpaper)
    }

    operator fun get(id: String): Wallpaper? = recent.get(id)
}
