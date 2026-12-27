package pt.aguiarvieira.fram3.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** An uploader whose wallpapers the user doesn't want to see. */
@Entity(tableName = "blocked_users")
data class BlockedUser(
    // Wallhaven doesn't tell names apart by case either.
    @PrimaryKey @ColumnInfo(collate = ColumnInfo.NOCASE) val username: String,
    val avatarUrl: String?,
    val blockedAt: Long,
    /** When their uploads were last looked up, or 0 if never. */
    val checkedAt: Long = 0,
)

/** A wallpaper to leave out of lists: because of its [uploader], or for itself if that is empty. */
@Entity(tableName = "hidden_wallpapers", primaryKeys = ["id", "uploader"])
data class HiddenWallpaper(val id: String, val uploader: String = "")

@Dao
interface BlockDao {
    @Query("SELECT * FROM blocked_users ORDER BY blockedAt DESC, rowid DESC")
    fun users(): Flow<List<BlockedUser>>

    @Query("SELECT * FROM blocked_users WHERE username = :username")
    suspend fun find(username: String): BlockedUser?

    @Query("SELECT DISTINCT id FROM hidden_wallpapers")
    fun hiddenIds(): Flow<List<String>>

    /** An uploader's name comes before the empty one. */
    @Query("SELECT uploader FROM hidden_wallpapers WHERE id = :id ORDER BY uploader DESC LIMIT 1")
    fun hiddenBy(id: String): Flow<String?>

    @Query("SELECT COUNT(*) FROM hidden_wallpapers WHERE uploader = ''")
    fun hiddenCount(): Flow<Int>

    @Query("SELECT id FROM hidden_wallpapers WHERE uploader = :uploader")
    suspend fun uploadsOf(uploader: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: BlockedUser)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun hide(wallpapers: List<HiddenWallpaper>)

    @Query("DELETE FROM hidden_wallpapers WHERE id = :id AND uploader = ''")
    suspend fun show(id: String)

    /** With an empty [uploader], all those hidden for themselves. */
    @Query("DELETE FROM hidden_wallpapers WHERE uploader = :uploader")
    suspend fun showAllOf(uploader: String)

    @Query("DELETE FROM blocked_users WHERE username = :username")
    suspend fun deleteUser(username: String)

    @Query("UPDATE blocked_users SET checkedAt = :checkedAt WHERE username = :username")
    suspend fun setChecked(username: String, checkedAt: Long): Int

    @Transaction
    suspend fun unblock(username: String) {
        val user = find(username) ?: return
        showAllOf(user.username)
        deleteUser(user.username)
    }

    /** Does nothing if the user unblocked them in the meantime. */
    @Transaction
    suspend fun record(username: String, uploads: List<String>, checkedAt: Long) {
        if (setChecked(username, checkedAt) > 0) hide(uploads.map { HiddenWallpaper(it, username) })
    }
}

/** The uploaders and wallpapers the user doesn't want to see. Only on this device. */
interface BlocksStore {
    /** The last one blocked first. */
    val users: Flow<List<BlockedUser>>

    /** All wallpapers to leave out of lists, whatever the reason. */
    val hiddenIds: Flow<Set<String>>

    /** How many the user has hidden one by one. */
    val hiddenCount: Flow<Int>

    /** The blocked uploader that wallpaper [id] is hidden for, "" if it is hidden for itself, or null if it isn't. */
    fun hiddenBy(id: String): Flow<String?>

    /** [wallpaper] is the ID of one that is known to be theirs, if any. */
    suspend fun block(username: String, avatarUrl: String?, wallpaper: String?)
    suspend fun unblock(username: String)
    suspend fun hide(id: String)
    suspend fun show(id: String)
    suspend fun showAll()

    /** Hides a wallpaper whose details turn out to name a blocked uploader. */
    suspend fun recognize(wallpaper: Wallpaper)

    /** Looks up what blocked uploaders have, unless that was done lately. */
    suspend fun refresh()
}

/**
 * Wallhaven's lists don't say who uploaded what and can't leave an uploader out. So this asks for the
 * uploads of those who are blocked and remembers their IDs: the newest ones and the most popular ones,
 * as those are what the feeds show.
 */
class RoomBlocks(
    private val dao: BlockDao,
    private val api: WallhavenApi,
    private val now: () -> Long = System::currentTimeMillis,
) : BlocksStore {
    private val mutex = Mutex()

    override val users: Flow<List<BlockedUser>> = dao.users()
    override val hiddenIds: Flow<Set<String>> = dao.hiddenIds().map { it.toSet() }.distinctUntilChanged()
    override val hiddenCount: Flow<Int> = dao.hiddenCount()

    override fun hiddenBy(id: String): Flow<String?> = dao.hiddenBy(id).distinctUntilChanged()

    override suspend fun block(username: String, avatarUrl: String?, wallpaper: String?) {
        dao.insertUser(BlockedUser(username, avatarUrl, now()))
        if (wallpaper != null) dao.hide(listOf(HiddenWallpaper(wallpaper, username)))
    }

    override suspend fun unblock(username: String) = dao.unblock(username)

    override suspend fun hide(id: String) = dao.hide(listOf(HiddenWallpaper(id)))

    override suspend fun show(id: String) = dao.show(id)

    override suspend fun showAll() = dao.showAllOf("")

    override suspend fun recognize(wallpaper: Wallpaper) {
        val user = wallpaper.uploader?.let { dao.find(it.username) } ?: return
        dao.hide(listOf(HiddenWallpaper(wallpaper.id, user.username)))
    }

    override suspend fun refresh() = mutex.withLock {
        for (user in dao.users().first()) {
            if (user.checkedAt > 0 && now() - user.checkedAt < OLD_MILLIS) continue
            try {
                dao.record(user.username, uploadsOf(user), now())
            } catch (_: ApiException) {
                // Tried again the next time.
                break
            }
        }
    }

    private suspend fun uploadsOf(user: BlockedUser): List<String> {
        val newest = SearchParams(
            query = SearchParams.userQuery(user.username),
            purities = Purity.entries.toSet(),
            sorting = Sorting.LATEST,
        )
        if (user.checkedAt > 0) return pages(newest, known = dao.uploadsOf(user.username).toSet())
        return pages(newest) + pages(newest.copy(sorting = Sorting.FAVORITES))
    }

    /** Stops at a page with something [known], as what comes after it was there the last time. */
    private suspend fun pages(params: SearchParams, known: Set<String> = emptySet()): List<String> {
        val found = mutableListOf<String>()
        for (page in 1..PAGES) {
            val response = api.search(params, page, seed = null)
            found += response.data.map { it.id }
            if (page >= response.meta.lastPage || found.any { it in known }) break
        }
        return found
    }

    private companion object {
        const val PAGES = 3
        const val OLD_MILLIS = 6 * 60 * 60 * 1000L
    }
}

/** Whether it follows [username] or a collection of theirs. */
fun Subscription.isOf(username: String): Boolean =
    (kind == SubscriptionKind.USER && title.equals(username, ignoreCase = true)) ||
        params.collection?.username.equals(username, ignoreCase = true)

/** Carries out what the user decides about others' wallpapers, even if they leave the screen at once. */
class Blocking(
    private val blocks: BlocksStore,
    private val subscriptions: SubscriptionsStore,
    private val scope: CoroutineScope,
) {
    /** Known at once wherever it is needed, so that nothing of a blocked uploader flashes by. */
    val users: StateFlow<List<BlockedUser>> = blocks.users.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Also ends the subscriptions to them. See [BlocksStore.block] for [wallpaper]. */
    fun block(username: String, avatarUrl: String?, wallpaper: String? = null) {
        scope.launch {
            blocks.block(username, avatarUrl, wallpaper)
            subscriptions.all.first().map { it.subscription }.filter { it.isOf(username) }
                .forEach { subscriptions.remove(it) }
            blocks.refresh()
        }
    }

    fun unblock(username: String) {
        scope.launch { blocks.unblock(username) }
    }

    fun hide(id: String) {
        scope.launch { blocks.hide(id) }
    }

    fun show(id: String) {
        scope.launch { blocks.show(id) }
    }

    fun showAll() {
        scope.launch { blocks.showAll() }
    }
}
