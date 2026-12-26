package pt.aguiarvieira.fram3.data

import android.util.LruCache
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

/**
 * The lists wallpapers were last opened from, so the viewer can swipe through the same results.
 * They are the lists' own cached pages: moving through them repeats no request, and pages loaded
 * while swiping are there when the user returns to the list.
 */
class OpenLists {
    private val recent = LruCache<String, Flow<PagingData<Wallpaper>>>(8)

    operator fun set(origin: String, wallpapers: Flow<PagingData<Wallpaper>>) {
        recent.put(origin, wallpapers)
    }

    operator fun get(origin: String): Flow<PagingData<Wallpaper>>? = recent.get(origin)
}
