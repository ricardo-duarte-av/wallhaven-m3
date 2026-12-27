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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class SubscriptionKind { USER, TAG, COLLECTION, SEARCH }

/**
 * Something to watch for new wallpapers. Only on this device: Wallhaven's API doesn't know the
 * subscriptions on the website. [params] has the filters that were on when the user subscribed.
 */
@Serializable
data class Subscription(
    val kind: SubscriptionKind,
    /** The name of the uploader, tag or collection, or the words of the search, which may be none. */
    val title: String,
    val params: SearchParams,
    val avatarUrl: String? = null,
) {
    /** The same for the same thing, whatever its filters, except for a search: there they are the thing. */
    val key: String
        get() = when (kind) {
            SubscriptionKind.USER -> "user:${params.query.lowercase()}"
            SubscriptionKind.TAG -> "tag:${params.query}"
            SubscriptionKind.COLLECTION -> "collection:${params.collection?.username?.lowercase()}/${params.collection?.id}"
            SubscriptionKind.SEARCH -> "search:${Json.encodeToString(params)}"
        }

    /** Whether it is what it says it is. A file to import can come from anyone. */
    fun isGenuine(): Boolean {
        val picture = avatarUrl?.toHttpUrlOrNull()
        val pictureFine = avatarUrl == null ||
            (picture != null && picture.isHttps && (picture.host == "wallhaven.cc" || picture.host.endsWith(".wallhaven.cc")))
        return pictureFine && when (kind) {
            SubscriptionKind.USER -> params.collection == null && params.query.matches(Regex("@$USERNAME"))
            SubscriptionKind.TAG -> params.collection == null && params.query.matches(Regex("id:[0-9]+"))
            SubscriptionKind.COLLECTION -> params.collection?.username?.matches(Regex(USERNAME)) == true
            SubscriptionKind.SEARCH -> params.collection == null
        }
    }

    companion object {
        private const val USERNAME = "[A-Za-z0-9_-]+"

        fun user(username: String, avatarUrl: String?, params: SearchParams) =
            Subscription(SubscriptionKind.USER, username, params.newestFirst(), avatarUrl)

        fun tag(name: String, params: SearchParams) = Subscription(SubscriptionKind.TAG, name, params.newestFirst())

        fun collection(label: String, params: SearchParams) =
            Subscription(SubscriptionKind.COLLECTION, label, params.newestFirst())

        fun search(params: SearchParams) =
            Subscription(SubscriptionKind.SEARCH, params.query, params.newestFirst())

        private fun SearchParams.newestFirst() = copy(sorting = Sorting.LATEST, ascending = false).toSave()
    }
}

/** A subscription and what the last check found. */
data class SubscriptionState(
    val subscription: Subscription,
    /** How many wallpapers the user hasn't seen. */
    val fresh: Int = 0,
    /** The collection was deleted or made private. */
    val gone: Boolean = false,
)

/** What was taken away, to put back if the user changes their mind. */
data class Removed(val subscription: StoredSubscription?, val news: List<NewWallpaper>)

/** [found] is whether there is anything new since the check before. */
data class CheckResult(val found: Boolean, val error: ApiError?)

interface SubscriptionsStore {
    /** The last one added first. */
    val all: Flow<List<SubscriptionState>>

    /** The new wallpapers of all subscriptions, each once, the last ones found first. */
    val news: Flow<List<Wallpaper>>
    val checking: StateFlow<Boolean>

    /** What Wallhaven has now is not new: only what comes after it. */
    suspend fun subscribe(subscription: Subscription)

    /** Adds those that aren't here yet and returns how many that were. */
    suspend fun add(subscriptions: List<Subscription>): Int
    suspend fun remove(subscription: Subscription): Removed

    /** Of one [subscription], or of all if null. */
    suspend fun markSeen(subscription: Subscription? = null): Removed
    suspend fun restore(removed: Removed)

    /** Looks for new wallpapers in all subscriptions. */
    suspend fun check(): CheckResult

    /** Does so unless that was done lately or is being done. */
    suspend fun checkIfOld(): CheckResult?
}

@Entity(tableName = "subscriptions")
data class StoredSubscription(
    /** From [Subscription.key]. */
    @PrimaryKey val id: String,
    val subscription: String,
    val addedAt: Long,
    /** The IDs of wallpapers that aren't new, with spaces between them. Null until the first look. */
    val known: String? = null,
    /** Whether there was an API key then, which decides whether NSFW is listed. */
    val withKey: Boolean = false,
    val gone: Boolean = false,
)

/** A wallpaper not yet seen. [position] is its place in the list it was found in. */
@Entity(tableName = "new_wallpapers", primaryKeys = ["subscription", "id"])
data class NewWallpaper(
    val subscription: String,
    val id: String,
    val wallpaper: String,
    val foundAt: Long,
    val position: Int,
)

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY addedAt DESC, rowid DESC")
    fun all(): Flow<List<StoredSubscription>>

    @Query("SELECT * FROM subscriptions ORDER BY addedAt DESC, rowid DESC")
    suspend fun entries(): List<StoredSubscription>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun find(id: String): StoredSubscription?

    /** Returns -1 for each one that was already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(subscriptions: List<StoredSubscription>): List<Long>

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE subscriptions SET known = :known, withKey = :withKey, gone = 0 WHERE id = :id")
    suspend fun setKnown(id: String, known: String, withKey: Boolean): Int

    @Query("UPDATE subscriptions SET gone = 1 WHERE id = :id")
    suspend fun setGone(id: String)

    @Query(
        "SELECT * FROM new_wallpapers WHERE id NOT IN (SELECT id FROM hidden_wallpapers) " +
            "ORDER BY foundAt DESC, position",
    )
    fun news(): Flow<List<NewWallpaper>>

    @Query("SELECT id FROM hidden_wallpapers")
    suspend fun hidden(): List<String>

    /** Of one [subscription], or of all if null. */
    @Query("SELECT * FROM new_wallpapers WHERE :subscription IS NULL OR subscription = :subscription")
    suspend fun newsOf(subscription: String?): List<NewWallpaper>

    @Query("DELETE FROM new_wallpapers WHERE :subscription IS NULL OR subscription = :subscription")
    suspend fun deleteNews(subscription: String?)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNews(news: List<NewWallpaper>)

    @Query(
        "DELETE FROM new_wallpapers WHERE subscription = :subscription AND id NOT IN " +
            "(SELECT id FROM new_wallpapers WHERE subscription = :subscription ORDER BY foundAt DESC, position LIMIT :count)",
    )
    suspend fun keepNews(subscription: String, count: Int)

    @Transaction
    suspend fun remove(id: String): Removed {
        val removed = Removed(find(id), newsOf(id))
        delete(id)
        deleteNews(id)
        return removed
    }

    @Transaction
    suspend fun removeNews(subscription: String?): Removed {
        val news = newsOf(subscription)
        deleteNews(subscription)
        return Removed(null, news)
    }

    @Transaction
    suspend fun restore(removed: Removed) {
        removed.subscription?.let { insert(listOf(it)) }
        insertNews(removed.news)
    }

    /** Does nothing if the user unsubscribed in the meantime. */
    @Transaction
    suspend fun record(id: String, known: String, withKey: Boolean, news: List<NewWallpaper>, limit: Int) {
        if (setKnown(id, known, withKey) == 0) return
        insertNews(news)
        keepNews(id, limit)
    }
}

class RoomSubscriptions(
    private val dao: SubscriptionDao,
    private val api: WallhavenApi,
    private val apiKey: Flow<String?>,
    private val now: () -> Long = System::currentTimeMillis,
) : SubscriptionsStore {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var checkedAt: Long? = null

    private val _checking = MutableStateFlow(false)
    override val checking: StateFlow<Boolean> = _checking.asStateFlow()

    /** Without its key, what the key gave access to must not come back. */
    private val visibleNews: Flow<List<Pair<String, Wallpaper>>> = combine(dao.news(), apiKey) { news, key ->
        news.mapNotNull { new -> decode<Wallpaper>(new.wallpaper)?.let { new.subscription to it } }
            .filter { (_, wallpaper) -> key != null || wallpaper.purity != Purity.NSFW }
    }

    override val all: Flow<List<SubscriptionState>> = combine(dao.all(), visibleNews) { rows, news ->
        val fresh = news.groupingBy { it.first }.eachCount()
        rows.mapNotNull { row ->
            decode<Subscription>(row.subscription)?.let { SubscriptionState(it, fresh[row.id] ?: 0, row.gone) }
        }
    }.flowOn(Dispatchers.Default)

    override val news: Flow<List<Wallpaper>> = visibleNews
        .map { news -> news.map { it.second }.distinctBy { it.id } }
        .flowOn(Dispatchers.Default)

    override suspend fun subscribe(subscription: Subscription) {
        add(listOf(subscription))
        try {
            dao.find(subscription.key)?.let { look(it, subscription) }
        } catch (_: ApiException) {
            // The next check starts from what it finds then.
        }
    }

    override suspend fun add(subscriptions: List<Subscription>): Int =
        dao.insert(subscriptions.map { StoredSubscription(it.key, json.encodeToString(it), now()) }).count { it != -1L }

    override suspend fun remove(subscription: Subscription): Removed = dao.remove(subscription.key)

    override suspend fun markSeen(subscription: Subscription?): Removed = dao.removeNews(subscription?.key)

    override suspend fun restore(removed: Removed) = dao.restore(removed)

    override suspend fun checkIfOld(): CheckResult? {
        val last = checkedAt
        return if (mutex.isLocked || (last != null && now() - last < OLD_MILLIS)) null else check()
    }

    override suspend fun check(): CheckResult = mutex.withLock {
        _checking.value = true
        try {
            var found = false
            var error: ApiError? = null
            for (row in dao.entries()) {
                val subscription = decode<Subscription>(row.subscription) ?: continue
                try {
                    if (look(row, subscription)) found = true
                } catch (e: ApiException) {
                    error = e.error
                    // These would stop the others too. Anything else may be about this one alone.
                    if (e.error in setOf(ApiError.OFFLINE, ApiError.RATE_LIMITED, ApiError.KEY_REJECTED)) break
                }
            }
            if (error == null) checkedAt = now()
            CheckResult(found, error)
        } finally {
            _checking.value = false
        }
    }

    /**
     * Compares the start of the list with what was there before, and returns whether there is anything
     * new. Dates wouldn't do: a collection has the last one added first, however old the wallpaper is.
     */
    private suspend fun look(row: StoredSubscription, subscription: Subscription): Boolean {
        val params = subscription.params
        val hasKey = apiKey.first() != null
        // Only NSFW and no key: Wallhaven would list something else instead.
        if (params.purities.available(hasKey).none { it in params.purities }) return false
        if (row.gone && !exists(params.collection)) return false

        val known = row.known?.split(' ')?.filter { it.isNotEmpty() }?.toSet()
        val listed = mutableListOf<Wallpaper>()
        for (page in 1..PAGES) {
            val response = api.search(params, page, seed = null)
            listed += response.data
            if (known.isNullOrEmpty() || listed.any { it.id in known } || page >= response.meta.lastPage) break
        }
        val lastKnown = listed.indexOfLast { it.id in known.orEmpty() }
        // For a collection that is gone, Wallhaven may list another one of the same user.
        if (!known.isNullOrEmpty() && lastKnown < 0 && !exists(params.collection)) {
            dao.setGone(row.id)
            return false
        }

        // A new or removed key adds or hides NSFW wallpapers that may have been there for years.
        val keyChanged = row.withKey != hasKey
        val new = when {
            known == null || (keyChanged && lastKnown < 0) -> emptyList()
            // What comes after the last known one was further down before.
            else -> listed.take(if (lastKnown < 0) listed.size else lastKnown)
                .filter { it.id !in known && !(keyChanged && it.purity == Purity.NSFW) }
                .distinctBy { it.id }
        }
        val hidden = dao.hidden().toSet()
        val shown = new.filter { it.id !in hidden }
        val time = now()
        dao.record(
            id = row.id,
            known = (listed.map { it.id } + known.orEmpty()).distinct().take(KNOWN).joinToString(" "),
            withKey = hasKey,
            news = shown.mapIndexed { index, wallpaper ->
                NewWallpaper(row.id, wallpaper.id, json.encodeToString(wallpaper), time, index)
            },
            limit = NEWS_LIMIT,
        )
        return shown.isNotEmpty()
    }

    /** True for null: a search is never gone. */
    private suspend fun exists(collection: CollectionRef?): Boolean = collection == null || try {
        api.collections(collection.username).any { it.id == collection.id }
    } catch (e: ApiException) {
        if (e.error == ApiError.NOT_FOUND) false else throw e
    }

    private inline fun <reified T> decode(text: String): T? = try {
        json.decodeFromString<T>(text)
    } catch (_: SerializationException) {
        null
    }

    companion object {
        /** The most new wallpapers kept for each subscription. */
        const val NEWS_LIMIT = 100
        private const val PAGES = 3
        private const val KNOWN = 200
        private const val OLD_MILLIS = 60 * 60 * 1000L
    }
}
