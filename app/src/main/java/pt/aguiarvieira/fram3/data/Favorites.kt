package pt.aguiarvieira.fram3.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Wallpapers kept on this device. Wallhaven's API can't change the favorites on the website. */
interface FavoritesStore {
    /** Newest first. */
    val all: Flow<List<Wallpaper>>
    val ids: Flow<Set<String>>

    /** Adds [wallpaper], or removes it if it's there. */
    suspend fun toggle(wallpaper: Wallpaper)

    /** All of them, and the [subscriptions], as the text of a file for [import]. */
    suspend fun export(subscriptions: List<Subscription>): String

    /**
     * Adds those in [file] that aren't here yet and returns how many that were. Throws
     * [SerializationException] if it isn't a file from [export]. See also [subscriptionsIn].
     */
    suspend fun import(file: String): Int
}

@Serializable
private data class FavoritesFile(
    val format: String,
    val version: Int,
    val favorites: List<Entry>,
    /** Missing in files from before there were any. Earlier versions of the app skip it. */
    val subscriptions: List<JsonElement> = emptyList(),
) {
    /** [wallpaper] is read on its own, so one bad entry doesn't spoil the rest. */
    @Serializable
    data class Entry(val addedAt: Long, val wallpaper: JsonElement)

    companion object {
        const val FORMAT = "fram3-favorites"
        const val VERSION = 1
    }
}

private val lenientJson = Json { ignoreUnknownKeys = true }

/** The subscriptions in a [file] that [FavoritesStore.import] has accepted. */
fun subscriptionsIn(file: String): List<Subscription> =
    lenientJson.decodeFromString<FavoritesFile>(file).subscriptions.mapNotNull { entry ->
        try {
            lenientJson.decodeFromJsonElement<Subscription>(entry).takeIf { it.isGenuine() }
        } catch (_: SerializationException) {
            null
        }
    }

/**
 * Whether all addresses lead to Wallhaven and the file name is a plain one. The app opens, downloads
 * and names files after these, and a file to import can come from anyone.
 */
private fun Wallpaper.isGenuine(): Boolean {
    val addresses = listOf(url, path, thumbs.large, thumbs.original, thumbs.small) + uploader?.avatar?.values.orEmpty()
    return id.matches(Regex("[A-Za-z0-9]+")) &&
        fileName.matches(Regex("[A-Za-z0-9_-]+\\.[A-Za-z0-9]+")) &&
        addresses.all { address ->
            val parsed = address.toHttpUrlOrNull()
            parsed != null && parsed.isHttps && (parsed.host == "wallhaven.cc" || parsed.host.endsWith(".wallhaven.cc"))
        }
}

/**
 * [wallpaper] is what was known when it was added, as JSON. So the list works offline, also for
 * wallpapers that have left Wallhaven, and needs no migration when [Wallpaper] gains a field.
 */
@Entity(tableName = "favorites")
data class Favorite(
    @PrimaryKey val id: String,
    val wallpaper: String,
    val addedAt: Long,
)

@Dao
interface FavoriteDao {
    @Query("SELECT wallpaper FROM favorites ORDER BY addedAt DESC, rowid DESC")
    fun wallpapers(): Flow<List<String>>

    @Query("SELECT id FROM favorites")
    fun ids(): Flow<List<String>>

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC, rowid DESC")
    suspend fun entries(): List<Favorite>

    /** Returns -1 for each one that was already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(favorites: List<Favorite>): List<Long>

    @Insert
    suspend fun insert(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String): Int

    @Transaction
    suspend fun toggle(favorite: Favorite) {
        if (delete(favorite.id) == 0) insert(favorite)
    }
}

class RoomFavorites(
    private val dao: FavoriteDao,
    private val now: () -> Long = System::currentTimeMillis,
) : FavoritesStore {
    private val json = lenientJson

    override val all: Flow<List<Wallpaper>> = dao.wallpapers()
        .map { rows -> rows.mapNotNull(::decode) }
        .flowOn(Dispatchers.Default)

    override val ids: Flow<Set<String>> = dao.ids().map { it.toSet() }

    override suspend fun toggle(wallpaper: Wallpaper) =
        dao.toggle(Favorite(wallpaper.id, json.encodeToString(wallpaper), now()))

    override suspend fun export(subscriptions: List<Subscription>): String = withContext(Dispatchers.Default) {
        val entries = dao.entries().map { FavoritesFile.Entry(it.addedAt, json.parseToJsonElement(it.wallpaper)) }
        val watched = subscriptions.map { json.encodeToJsonElement(it) }
        json.encodeToString(FavoritesFile(FavoritesFile.FORMAT, FavoritesFile.VERSION, entries, watched))
    }

    override suspend fun import(file: String): Int = withContext(Dispatchers.Default) {
        val content = json.decodeFromString<FavoritesFile>(file)
        if (content.format != FavoritesFile.FORMAT || content.version > FavoritesFile.VERSION) {
            throw SerializationException("Not a favorites file this version can read")
        }
        val favorites = content.favorites.mapNotNull { entry ->
            decode(entry.wallpaper.toString())?.takeIf { it.isGenuine() }
                ?.let { Favorite(it.id, json.encodeToString(it), entry.addedAt) }
        }
        dao.insertMissing(favorites).count { it != -1L }
    }

    private fun decode(row: String): Wallpaper? = try {
        json.decodeFromString<Wallpaper>(row)
    } catch (_: SerializationException) {
        null
    }
}
