package pt.aguiarvieira.fram3.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** What each feed showed last, for when there is no connection. */
interface LastResultsStore {
    suspend fun save(feed: String, search: SearchParams, wallpapers: List<Wallpaper>)

    /** Null unless the last results were for this very [search]: other filters could let through too much. */
    suspend fun find(feed: String, search: SearchParams): LastResults?
}

data class LastResults(val wallpapers: List<Wallpaper>, val savedAt: Long)

/** [search] and [wallpapers] are JSON. */
@Entity(tableName = "last_results")
data class StoredResults(
    @PrimaryKey val feed: String,
    val search: String,
    val wallpapers: String,
    val savedAt: Long,
)

@Dao
interface LastResultsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(results: StoredResults)

    @Query("SELECT * FROM last_results WHERE feed = :feed AND search = :search")
    suspend fun find(feed: String, search: String): StoredResults?
}

class RoomLastResults(
    private val dao: LastResultsDao,
    private val now: () -> Long = System::currentTimeMillis,
) : LastResultsStore {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun save(feed: String, search: SearchParams, wallpapers: List<Wallpaper>) =
        withContext(Dispatchers.Default) {
            dao.save(StoredResults(feed, json.encodeToString(search.toSave()), json.encodeToString(wallpapers), now()))
        }

    override suspend fun find(feed: String, search: SearchParams): LastResults? = withContext(Dispatchers.Default) {
        val stored = dao.find(feed, json.encodeToString(search.toSave())) ?: return@withContext null
        try {
            LastResults(json.decodeFromString<List<Wallpaper>>(stored.wallpapers), stored.savedAt)
        } catch (_: SerializationException) {
            null
        }
    }
}

/** Keeps the results of one feed as they load, and gives them back when Wallhaven can't be reached. */
class ResultsCopy(
    private val store: LastResultsStore,
    private val feed: String,
    private val search: SearchParams,
    /** Told when the results on screen were saved, or null if they are fresh or there are none. */
    private val onShow: (savedAt: Long?) -> Unit,
) {
    suspend fun save(wallpapers: List<Wallpaper>) {
        onShow(null)
        store.save(feed, search, wallpapers)
    }

    suspend fun find(): List<Wallpaper>? {
        val results = store.find(feed, search)?.takeIf { it.wallpapers.isNotEmpty() }
        onShow(results?.savedAt)
        return results?.wallpapers
    }
}
