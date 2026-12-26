package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Wallpapers kept on this device. Wallhaven's API can't change the favorites on the website. */
interface FavoritesStore {
    /** Newest first. */
    val all: Flow<List<Wallpaper>>
    val ids: Flow<Set<String>>

    /** Adds [wallpaper], or removes it if it's there. */
    suspend fun toggle(wallpaper: Wallpaper)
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

    @Insert
    suspend fun insert(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String): Int

    @Transaction
    suspend fun toggle(favorite: Favorite) {
        if (delete(favorite.id) == 0) insert(favorite)
    }
}

/** Holds what the user can't get back: a new version needs a migration, never a fresh start. */
@Database(entities = [Favorite::class], version = 1, exportSchema = false)
abstract class Fram3Database : RoomDatabase() {
    abstract fun favorites(): FavoriteDao

    companion object {
        fun open(context: Context): Fram3Database =
            Room.databaseBuilder(context.applicationContext, Fram3Database::class.java, "fram3.db").build()
    }
}

class RoomFavorites(
    private val dao: FavoriteDao,
    private val now: () -> Long = System::currentTimeMillis,
) : FavoritesStore {
    private val json = Json { ignoreUnknownKeys = true }

    override val all: Flow<List<Wallpaper>> = dao.wallpapers()
        .map { rows -> rows.mapNotNull(::decode) }
        .flowOn(Dispatchers.Default)

    override val ids: Flow<Set<String>> = dao.ids().map { it.toSet() }

    override suspend fun toggle(wallpaper: Wallpaper) =
        dao.toggle(Favorite(wallpaper.id, json.encodeToString(wallpaper), now()))

    private fun decode(row: String): Wallpaper? = try {
        json.decodeFromString<Wallpaper>(row)
    } catch (_: SerializationException) {
        null
    }
}
