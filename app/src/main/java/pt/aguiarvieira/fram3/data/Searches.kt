package pt.aguiarvieira.fram3.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** What was searched for lately, and the searches kept on purpose. Only on this device. */
interface SearchesStore {
    /** Only the words, newest first. */
    val recent: Flow<List<String>>

    /** With all their filters, newest first, in the form of [SearchParams.toSave]. */
    val saved: Flow<List<SearchParams>>

    suspend fun addRecent(words: String)
    suspend fun removeRecent(words: String)
    suspend fun clearRecent()

    /** Saves [search], or removes it if it's there. */
    suspend fun toggleSaved(search: SearchParams)
}

/** The same words in other case are the same search, as they are to Wallhaven. */
@Entity(tableName = "recent_searches")
data class RecentSearch(
    @PrimaryKey @ColumnInfo(collate = ColumnInfo.NOCASE) val words: String,
    val usedAt: Long,
)

/** [params] is JSON from [SearchParams.toSave], so equal searches have equal text. */
@Entity(tableName = "saved_searches")
data class SavedSearch(@PrimaryKey val params: String, val savedAt: Long)

@Dao
interface SearchDao {
    @Query("SELECT words FROM recent_searches ORDER BY usedAt DESC, rowid DESC")
    fun recent(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecent(search: RecentSearch)

    @Query(
        "DELETE FROM recent_searches WHERE words NOT IN " +
            "(SELECT words FROM recent_searches ORDER BY usedAt DESC, rowid DESC LIMIT :count)",
    )
    suspend fun keepRecent(count: Int)

    @Transaction
    suspend fun addRecent(search: RecentSearch, limit: Int) {
        insertRecent(search)
        keepRecent(limit)
    }

    @Query("DELETE FROM recent_searches WHERE words = :words")
    suspend fun deleteRecent(words: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecent()

    @Query("SELECT params FROM saved_searches ORDER BY savedAt DESC, rowid DESC")
    fun saved(): Flow<List<String>>

    @Insert
    suspend fun insertSaved(search: SavedSearch)

    @Query("DELETE FROM saved_searches WHERE params = :params")
    suspend fun deleteSaved(params: String): Int

    @Transaction
    suspend fun toggleSaved(search: SavedSearch) {
        if (deleteSaved(search.params) == 0) insertSaved(search)
    }
}

class RoomSearches(
    private val dao: SearchDao,
    private val now: () -> Long = System::currentTimeMillis,
) : SearchesStore {
    private val json = Json { ignoreUnknownKeys = true }

    override val recent: Flow<List<String>> = dao.recent()

    override val saved: Flow<List<SearchParams>> = dao.saved().map { rows ->
        rows.mapNotNull { row ->
            try {
                json.decodeFromString<SearchParams>(row)
            } catch (_: SerializationException) {
                null
            }
        }
    }

    override suspend fun addRecent(words: String) {
        val trimmed = words.trim()
        if (trimmed.isNotEmpty()) dao.addRecent(RecentSearch(trimmed, now()), RECENT_LIMIT)
    }

    override suspend fun removeRecent(words: String) = dao.deleteRecent(words)

    override suspend fun clearRecent() = dao.clearRecent()

    override suspend fun toggleSaved(search: SearchParams) =
        dao.toggleSaved(SavedSearch(json.encodeToString(search.toSave()), now()))

    companion object {
        const val RECENT_LIMIT = 20
    }
}
