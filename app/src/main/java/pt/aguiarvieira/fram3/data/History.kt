package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The wallpapers the user has opened. Only on this device. */
interface HistoryStore {
    /** The last viewed first. */
    val all: Flow<List<Wallpaper>>
    val count: Flow<Int>

    /** Puts [wallpaper] at the top, unless the user has turned history off. */
    suspend fun add(wallpaper: Wallpaper)
    suspend fun clear()
}

/** Whether to remember viewed wallpapers. Turning it off keeps what is there. */
interface HistorySetting {
    val on: Flow<Boolean>
    suspend fun save(on: Boolean)
}

class DataStoreHistorySetting(context: Context) : HistorySetting {
    private val dataStore = context.applicationContext.settingsDataStore

    override val on: Flow<Boolean> = dataStore.data.map { it[ON] ?: true }.distinctUntilChanged()

    override suspend fun save(on: Boolean) {
        dataStore.edit { it[ON] = on }
    }

    private companion object {
        val ON = booleanPreferencesKey("history_on")
    }
}

/** See [Favorite] for [wallpaper]. */
@Entity(tableName = "history")
data class Viewed(@PrimaryKey val id: String, val wallpaper: String, val viewedAt: Long)

@Dao
interface HistoryDao {
    @Query(
        "SELECT wallpaper FROM history WHERE id NOT IN (SELECT id FROM hidden_wallpapers) " +
            "ORDER BY viewedAt DESC, rowid DESC",
    )
    fun wallpapers(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM history WHERE id NOT IN (SELECT id FROM hidden_wallpapers)")
    fun count(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(viewed: Viewed)

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY viewedAt DESC, rowid DESC LIMIT :count)")
    suspend fun keep(count: Int)

    @Transaction
    suspend fun add(viewed: Viewed, limit: Int) {
        insert(viewed)
        keep(limit)
    }

    @Query("DELETE FROM history")
    suspend fun clear()
}

class RoomHistory(
    private val dao: HistoryDao,
    private val setting: HistorySetting,
    private val now: () -> Long = System::currentTimeMillis,
) : HistoryStore {
    private val json = Json { ignoreUnknownKeys = true }

    override val all: Flow<List<Wallpaper>> = dao.wallpapers()
        .map { rows ->
            rows.mapNotNull { row ->
                try {
                    json.decodeFromString<Wallpaper>(row)
                } catch (_: SerializationException) {
                    null
                }
            }
        }
        .flowOn(Dispatchers.Default)

    override val count: Flow<Int> = dao.count()

    override suspend fun add(wallpaper: Wallpaper) {
        if (setting.on.first()) dao.add(Viewed(wallpaper.id, json.encodeToString(wallpaper), now()), LIMIT)
    }

    override suspend fun clear() = dao.clear()

    companion object {
        const val LIMIT = 500
    }
}
