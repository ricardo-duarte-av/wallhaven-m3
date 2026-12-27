package pt.aguiarvieira.fram3

import android.app.Application
import androidx.room.Room
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.RoomFavorites
import pt.aguiarvieira.fram3.data.RoomSubscriptions
import pt.aguiarvieira.fram3.data.SearchMeta
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WorkSubscriptionSchedule
import pt.aguiarvieira.fram3.data.appLanguages
import pt.aguiarvieira.fram3.data.ownName
import pt.aguiarvieira.fram3.data.subscriptionsIn

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SubscriptionsTest {
    private val database =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Fram3Database::class.java).build()

    /** What Wallhaven lists for any search or collection. "!" marks NSFW ones. */
    private var listed = "a b c"
    private var collections = listOf(WallhavenCollection(7, "Mountains"))
    private val failures = mutableMapOf<String, ApiError>()
    private val searches = mutableListOf<SearchParams>()
    private val api = object : WallhavenApi {
        override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
            searches += params
            failures[params.query]?.let { throw ApiException(it) }
            val visible = pictures(listed).filter { it.purity in params.purities && (key.value != null || it.purity != Purity.NSFW) }
            val pages = visible.chunked(PAGE)
            return SearchResponse(pages.getOrElse(page - 1) { emptyList() }, SearchMeta(page, pages.size))
        }

        override suspend fun wallpaper(id: String): Wallpaper = error("unused")
        override suspend fun collections(username: String?) = collections
        override suspend fun settings() = error("unused")
        override suspend fun isKeyValid(key: String): Boolean = error("unused")
        override fun withKey(key: String): WallhavenApi = this
    }
    private val key = MutableStateFlow<String?>(null)
    private var time = 0L
    private val store = RoomSubscriptions(database.subscriptions(), api, key) { time }

    private val user = Subscription.user("demo_user", null, SearchParams(query = "@demo_user", sorting = Sorting.VIEWS))
    private val collection =
        Subscription.collection("Mountains", SearchParams(collection = CollectionRef("demo_user", 7)))

    private fun pictures(ids: String) = ids.split(' ').filter { it.isNotEmpty() }.map { id ->
        Wallpaper(
            id = id.trimEnd('!'), url = "", purity = if (id.endsWith('!')) Purity.NSFW else Purity.SFW,
            category = Category.GENERAL, width = 1, height = 1, resolution = "", path = "", thumbs = Thumbs("", "", ""),
        )
    }

    private suspend fun news() = store.news.first().joinToString(" ") { it.id }

    @After
    fun tearDown() = database.close()

    @Test
    fun `only what comes after subscribing is new, the last found first`() = runTest {
        store.subscribe(user)
        assertEquals(Sorting.LATEST, searches.single().sorting)
        assertFalse(store.check().found)
        assertEquals("", news())

        listed = "e d a b c"
        time = 1
        assertTrue(store.check().found)
        listed = "f e d a b c"
        time = 2
        store.check()
        assertEquals("f e d", news())
        assertEquals(3, store.all.first().single().fresh)
        assertFalse(store.check().found)
    }

    @Test
    fun `a wallpaper that was removed doesn't make older ones new`() = runTest {
        listed = "a b c d"
        store.subscribe(user)
        listed = "a c d e f"
        assertFalse(store.check().found)
        listed = "c d e f g"
        assertFalse(store.check().found)
    }

    @Test
    fun `further pages are read until something is known`() = runTest {
        store.subscribe(user)
        listed = (1..PAGE + 2).joinToString(" ") { "n$it" } + " a b c"
        store.check()
        assertEquals(PAGE + 2, store.all.first().single().fresh)
    }

    @Test
    fun `the first wallpapers of an empty list are new`() = runTest {
        listed = ""
        store.subscribe(user)
        listed = "a b"
        store.check()
        assertEquals("a b", news())
    }

    @Test
    fun `without a connection the first check counts as the start`() = runTest {
        failures[user.params.query] = ApiError.OFFLINE
        store.subscribe(user)
        failures.clear()
        assertFalse(store.check().found)
        listed = "d a b c"
        assertTrue(store.check().found)
    }

    @Test
    fun `a wallpaper in two subscriptions is shown once and seen in each`() = runTest {
        store.subscribe(user)
        store.subscribe(collection)
        listed = "d a b c"
        store.check()
        assertEquals("d", news())
        assertEquals(listOf(1, 1), store.all.first().map { it.fresh })

        store.markSeen(user)
        assertEquals(listOf(1, 0), store.all.first().map { it.fresh })
        val seen = store.markSeen()
        assertEquals("", news())
        store.restore(seen)
        assertEquals("d", news())
    }

    @Test
    fun `unsubscribing can be undone with what was new`() = runTest {
        store.subscribe(user)
        listed = "d a b c"
        store.check()
        val removed = store.remove(user)
        assertEquals("", news())
        assertTrue(store.all.first().isEmpty())
        store.restore(removed)
        assertEquals(1, store.all.first().single().fresh)
        assertFalse(store.check().found)
    }

    @Test
    fun `a new key doesn't make old NSFW wallpapers new, and without it they are hidden`() = runTest {
        listed = "x! a y! b c"
        store.subscribe(Subscription.search(SearchParams(purities = Purity.entries.toSet())))
        key.value = "key"
        assertFalse(store.check().found)
        listed = "z! x! a y! b c"
        assertTrue(store.check().found)
        assertEquals("z", news())
        key.value = null
        assertEquals("", news())
        assertEquals(0, store.all.first().single().fresh)
    }

    @Test
    fun `a deleted collection doesn't show another one of its owner`() = runTest {
        store.subscribe(collection)
        listed = "q r s"
        collections = listOf(WallhavenCollection(8, "Other"))
        assertFalse(store.check().found)
        assertTrue(store.all.first().single().gone)
        assertEquals("", news())

        // Made public again.
        collections = listOf(WallhavenCollection(7, "Mountains"))
        listed = "d a b c"
        assertTrue(store.check().found)
        assertFalse(store.all.first().single().gone)
    }

    @Test
    fun `one that fails doesn't stop the others, but no connection does`() = runTest {
        val tag = Subscription.tag("fog", SearchParams(query = "id:1", tagName = "fog"))
        store.subscribe(user)
        store.subscribe(tag)
        listed = "d a b c"
        failures["id:1"] = ApiError.SERVER
        val result = store.check()
        assertTrue(result.found)
        assertEquals(ApiError.SERVER, result.error)

        failures["id:1"] = ApiError.OFFLINE
        searches.clear()
        assertEquals(ApiError.OFFLINE, store.check().error)
        assertEquals(1, searches.size)
    }

    @Test
    fun `opening the page looks again only after a while`() = runTest {
        store.subscribe(user)
        assertEquals(false, store.checkIfOld()?.found)
        assertNull(store.checkIfOld())
        time = TimeUnit.HOURS.toMillis(2)
        assertEquals(false, store.checkIfOld()?.found)
    }

    @Test
    fun `the same thing is subscribed to once, whatever its filters`() {
        assertEquals(user.key, user.copy(params = user.params.copy(purities = setOf(Purity.SKETCHY))).key)
        val search = SearchParams(query = "fog", sorting = Sorting.TOPLIST)
        assertEquals(Subscription.search(search).key, Subscription.search(search.copy(sorting = Sorting.LATEST)).key)
        assertFalse(Subscription.search(search).key == Subscription.search(search.copy(ratios = setOf("9x16"))).key)
    }

    @Test
    fun `they are exported with the favorites, and only genuine ones come back`() = runTest {
        val favorites = RoomFavorites(database.favorites())
        val fake = Subscription.user("demo_user", "https://example.com/a.png", SearchParams(query = "@demo_user"))
        val escaping = Subscription.collection("x", SearchParams(collection = CollectionRef("..", 1)))
        val file = favorites.export(listOf(user, collection, fake, escaping))
        assertEquals(0, favorites.import(file))
        assertEquals(listOf(user, collection), subscriptionsIn(file))
        assertEquals(2, store.add(subscriptionsIn(file)))
        assertEquals(0, store.add(subscriptionsIn(file)))
        assertEquals(emptyList<Subscription>(), subscriptionsIn("""{"format":"fram3-favorites","version":1,"favorites":[]}"""))
    }

    @Test
    fun `looking in the background follows the settings`() {
        val context = RuntimeEnvironment.getApplication()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val schedule = WorkSubscriptionSchedule(context)
        fun work() = WorkManager.getInstance(context).getWorkInfosForUniqueWork(WorkSubscriptionSchedule.NAME).get()

        schedule.update(AppSettings(notifyNews = true, newsEveryHours = 6))
        val info = work().single()
        assertEquals(TimeUnit.HOURS.toMillis(6), info.periodicityInfo?.repeatIntervalMillis)
        assertEquals(NetworkType.UNMETERED, info.constraints.requiredNetworkType)
        schedule.update(AppSettings())
        assertTrue(work().all { it.state == WorkInfo.State.CANCELLED })
    }

    @Test
    fun `every translation can be chosen`() {
        val translated = File("src/main/res").list().orEmpty()
            .filter { it.startsWith("values-") && File("src/main/res/$it/strings.xml").exists() }
            .map { it.removePrefix("values-").substringBefore('-') }
        val languages = RuntimeEnvironment.getApplication().appLanguages()
        assertEquals((translated + "en").toSet(), languages.map { it.language }.toSet())
        assertEquals(listOf("English", "Português (Portugal)"), languages.map { it.ownName() })
    }

    private companion object {
        const val PAGE = 24
    }
}
