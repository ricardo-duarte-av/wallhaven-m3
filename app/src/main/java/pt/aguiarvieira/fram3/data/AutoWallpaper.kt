package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketException
import java.net.UnknownHostException
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Where automatic wallpapers come from. */
@Serializable
sealed interface AutoSource {
    @Serializable
    @SerialName("favorites")
    data object Favorites : AutoSource

    /** An Explore feed, with the default filters. */
    @Serializable
    @SerialName("explore")
    data class Explore(val sorting: Sorting) : AutoSource

    @Serializable
    @SerialName("search")
    data class Search(val params: SearchParams) : AutoSource

    @Serializable
    @SerialName("collection")
    data class Collection(val ref: CollectionRef, val label: String) : AutoSource
}

@Serializable
data class AutoSettings(
    val on: Boolean = false,
    val source: AutoSource = AutoSource.Explore(Sorting.HOT),
    val everyHours: Int = 24,
    val target: WallpaperTarget = WallpaperTarget.BOTH,
    /** Applies to every source. Others may see the screen, so this doesn't follow the default filters. */
    val purities: Set<Purity> = setOf(Purity.SFW),
    /** Leaves out landscape pictures on a phone, and portrait ones on a tablet. */
    val fitScreen: Boolean = true,
    val onlyWifi: Boolean = true,
    val onlyCharging: Boolean = false,
)

/** How it went last time. */
@Serializable
data class AutoStatus(
    /** The last one that was set, also if a later change failed. */
    val wallpaper: Wallpaper? = null,
    val changedAt: Long = 0,
    val error: ApiError? = null,
    val nothingFound: Boolean = false,
    /** The IDs of those set before, the last one first. */
    val recent: List<String> = emptyList(),
)

interface AutoWallpaperStore {
    val settings: Flow<AutoSettings>
    val status: Flow<AutoStatus>
    suspend fun save(settings: AutoSettings)
    suspend fun save(status: AutoStatus)
}

class DataStoreAutoWallpaper(context: Context) : AutoWallpaperStore {
    private val dataStore = context.applicationContext.settingsDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override val settings: Flow<AutoSettings> = read(SETTINGS, AutoSettings()) { json.decodeFromString(it) }
    override val status: Flow<AutoStatus> = read(STATUS, AutoStatus()) { json.decodeFromString(it) }

    override suspend fun save(settings: AutoSettings) {
        dataStore.edit { it[SETTINGS] = json.encodeToString(settings) }
    }

    override suspend fun save(status: AutoStatus) {
        dataStore.edit { it[STATUS] = json.encodeToString(status) }
    }

    private fun <T> read(key: Preferences.Key<String>, default: T, decode: (String) -> T): Flow<T> = dataStore.data
        .map { it[key] }
        .distinctUntilChanged()
        .map { stored ->
            try {
                stored?.let(decode) ?: default
            } catch (_: SerializationException) {
                default
            }
        }

    private companion object {
        val SETTINGS = stringPreferencesKey("auto_wallpaper")
        val STATUS = stringPreferencesKey("auto_wallpaper_status")
    }
}

/** Picks the next wallpaper and sets it. */
class AutoWallpaper(
    private val store: AutoWallpaperStore,
    private val api: WallhavenApi,
    private val apiKey: Flow<String?>,
    private val favorites: FavoritesStore,
    private val filterDefaults: FilterDefaultsStore,
    private val isPortrait: () -> Boolean,
    private val now: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    /** Never set, except from what the user has collected themselves. */
    private val hiddenIds: Flow<Set<String>> = flowOf(emptySet()),
    private val set: suspend (Wallpaper, WallpaperTarget) -> Unit,
) {
    // The schedule and the button may both ask for a change.
    private val mutex = Mutex()

    /** Never throws for want of a connection or a wallpaper: the result says what went wrong. */
    suspend fun change(): AutoStatus = mutex.withLock {
        val settings = store.settings.first()
        val before = store.status.first()
        val status = try {
            val wallpaper = setFirst(find(settings, before.recent).take(ATTEMPTS), settings.target)
            if (wallpaper == null) {
                before.copy(error = null, nothingFound = true)
            } else {
                AutoStatus(
                    wallpaper = wallpaper,
                    changedAt = now(),
                    recent = (listOf(wallpaper.id) + (before.recent - wallpaper.id)).take(RECENT),
                )
            }
        } catch (e: IOException) {
            before.copy(error = e.toError(), nothingFound = false)
        }
        store.save(status)
        status
    }

    /** One image may be gone from Wallhaven, so the next ones get a chance too. Null if there are none. */
    private suspend fun setFirst(wallpapers: List<Wallpaper>, target: WallpaperTarget): Wallpaper? {
        var failure: IOException? = null
        for (wallpaper in wallpapers) {
            try {
                set(wallpaper, target)
                return wallpaper
            } catch (e: IOException) {
                failure = e
            }
        }
        failure?.let { throw it }
        return null
    }

    /** What to try, in order: new ones at random, then those not seen for longest. */
    private suspend fun find(settings: AutoSettings, recent: List<String>): List<Wallpaper> {
        val portrait = isPortrait()
        val purities = settings.purities.available(hasKey = apiKey.first() != null)
        val params = searchFor(settings.source)?.copy(purities = purities)
        // A saved search with shapes of its own knows better.
        val fit = settings.fitScreen && params?.ratios.isNullOrEmpty()
        fun List<Wallpaper>.suitable() = filter { it.purity in purities && (!fit || it.fits(portrait)) }

        if (params == null) return favorites.all.first().suitable().inOrder(recent)

        val search = if (fit && params.collection == null) {
            params.copy(ratios = setOf(if (portrait) "portrait" else "landscape"))
        } else {
            params
        }
        val hidden = if (params.collection == null) hiddenIds.first() else emptySet()
        val found = mutableListOf<Wallpaper>()
        var seed: String? = null
        for (page in 1..PAGES) {
            val response = api.search(search, page, seed)
            seed = response.meta.seed ?: seed
            found += response.data.suitable().filter { it.id !in hidden }
            if (found.any { it.id !in recent } || page >= response.meta.lastPage) break
        }
        return found.distinctBy { it.id }.inOrder(recent)
    }

    /** Null for the favorites, which are on the device. */
    private suspend fun searchFor(source: AutoSource): SearchParams? = when (source) {
        AutoSource.Favorites -> null
        is AutoSource.Explore -> filterDefaults.defaults.first().let {
            SearchParams(sorting = source.sorting, categories = it.categories, excluded = it.excluded)
        }
        is AutoSource.Search -> source.params
        is AutoSource.Collection -> SearchParams(collection = source.ref)
    }

    private fun Wallpaper.fits(portrait: Boolean) = if (portrait) height >= width else width >= height

    private fun List<Wallpaper>.inOrder(recent: List<String>): List<Wallpaper> {
        val (seen, new) = partition { it.id in recent }
        return new.shuffled(random) + seen.sortedByDescending { recent.indexOf(it.id) }
    }

    private fun IOException.toError() = when (this) {
        is ApiException -> error
        is UnknownHostException, is SocketException, is InterruptedIOException -> ApiError.OFFLINE
        else -> ApiError.SERVER
    }

    private companion object {
        const val ATTEMPTS = 3
        const val PAGES = 5
        const val RECENT = 100
    }
}
