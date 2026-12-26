package pt.aguiarvieira.fram3.data

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decides whether a full image, often 5 to 30 MB, is loaded at once or only when the user asks. */
class DataSaver(
    private val on: suspend () -> Boolean,
    /** Whether the connection is one that people pay for by use, such as mobile data. */
    private val metered: () -> Boolean,
    /** Whether the image at this address is already on the device. */
    private val cached: (String) -> Boolean,
) {
    private val allowed = ConcurrentHashMap.newKeySet<String>()

    suspend fun asksFirst(wallpaper: Wallpaper): Boolean =
        wallpaper.path !in allowed && on() && withContext(Dispatchers.IO) { metered() && !cached(wallpaper.path) }

    /** The user asked for it. Holds until the app is closed, so the next screen doesn't ask again. */
    fun allow(wallpaper: Wallpaper) {
        allowed += wallpaper.path
    }
}
