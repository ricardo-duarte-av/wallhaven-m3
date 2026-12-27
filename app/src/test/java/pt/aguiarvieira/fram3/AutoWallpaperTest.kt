package pt.aguiarvieira.fram3

import android.app.Application
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.AutoSettings
import pt.aguiarvieira.fram3.data.AutoSource
import pt.aguiarvieira.fram3.data.AutoStatus
import pt.aguiarvieira.fram3.data.AutoWallpaper
import pt.aguiarvieira.fram3.data.AutoWallpaperStore
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.DataStoreAutoWallpaper
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchMeta
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.WallpaperTarget
import pt.aguiarvieira.fram3.data.WorkAutoWallpaperSchedule

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AutoWallpaperTest {
    private val store = object : AutoWallpaperStore {
        override val settings = MutableStateFlow(AutoSettings(on = true))
        override val status = MutableStateFlow(AutoStatus())
        override suspend fun save(settings: AutoSettings) {
            this.settings.value = settings
        }

        override suspend fun save(status: AutoStatus) {
            this.status.value = status
        }
    }

    /** What each page of any search has. */
    private var pages = listOf(emptyList<Wallpaper>())
    private val searches = mutableListOf<SearchParams>()
    private var failure: ApiError? = null
    private val api = object : WallhavenApi {
        override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
            failure?.let { throw ApiException(it) }
            searches += params
            return SearchResponse(pages[page - 1], SearchMeta(page, pages.size))
        }

        override suspend fun wallpaper(id: String): Wallpaper = error("unused")
        override suspend fun collections(username: String?) = error("unused")
        override suspend fun settings() = error("unused")
        override suspend fun isKeyValid(key: String): Boolean = error("unused")
        override fun withKey(key: String): WallhavenApi = this
    }

    private var liked = emptyList<Wallpaper>()
    private val favorites = object : FavoritesStore {
        override val all: Flow<List<Wallpaper>> get() = flowOf(liked)
        override val ids: Flow<Set<String>> get() = error("unused")
        override suspend fun toggle(wallpaper: Wallpaper) = error("unused")
        override suspend fun export(subscriptions: List<Subscription>) = error("unused")
        override suspend fun import(file: String) = error("unused")
    }
    private val defaults = object : FilterDefaultsStore {
        override val defaults = flowOf(FilterDefaults(Purity.entries.toSet(), setOf(Category.ANIME), listOf("cars")))
        override suspend fun save(defaults: FilterDefaults) = Unit
    }

    private val set = mutableListOf<String>()
    private val gone = mutableSetOf<String>()
    private val auto = AutoWallpaper(
        store, api, flowOf(null), favorites, defaults, isPortrait = { true }, now = { 5 }, random = Random(1),
    ) { wallpaper, _ ->
        if (wallpaper.id in gone) throw IOException("HTTP 404")
        set += wallpaper.id
    }

    private fun picture(id: String, purity: Purity = Purity.SFW, width: Int = 9, height: Int = 16) = Wallpaper(
        id = id, url = "", purity = purity, category = Category.GENERAL, width = width, height = height,
        resolution = "", path = "", thumbs = Thumbs("", "", ""),
    )

    @Test
    fun `every favorite has its turn before one returns`() = runTest {
        liked = listOf("a", "b", "c").map { picture(it) }
        store.settings.value = AutoSettings(source = AutoSource.Favorites)
        repeat(6) { auto.change() }
        assertEquals(setOf("a", "b", "c"), set.take(3).toSet())
        assertEquals(set.take(3), set.drop(3))
        assertEquals(set.last(), store.status.value.wallpaper?.id)
        assertEquals(5L, store.status.value.changedAt)
        assertTrue(searches.isEmpty())
    }

    @Test
    fun `content and shape hold for favorites too`() = runTest {
        liked = listOf(picture("nsfw", Purity.NSFW), picture("sketchy", Purity.SKETCHY), picture("wide", width = 20))
        store.settings.value = AutoSettings(source = AutoSource.Favorites)
        auto.change()
        assertTrue(set.isEmpty())
        assertTrue(store.status.value.nothingFound)

        store.settings.value = AutoSettings(source = AutoSource.Favorites, fitScreen = false)
        auto.change()
        assertEquals(listOf("wide"), set)
        assertEquals(false, store.status.value.nothingFound)
    }

    @Test
    fun `Explore uses the default filters, but the content chosen here`() = runTest {
        pages = listOf(listOf(picture("a")))
        auto.change()
        val search = searches.single()
        assertEquals(Sorting.HOT, search.sorting)
        assertEquals(setOf(Purity.SFW), search.purities)
        assertEquals(setOf(Category.ANIME), search.categories)
        assertEquals(listOf("cars"), search.excluded)
        assertEquals(setOf("portrait"), search.ratios)
    }

    @Test
    fun `a saved search keeps its own shapes`() = runTest {
        pages = listOf(listOf(picture("wide", width = 21, height = 9)))
        store.settings.value = AutoSettings(source = AutoSource.Search(SearchParams(ratios = setOf("21x9"))))
        auto.change()
        assertEquals(setOf("21x9"), searches.single().ratios)
        assertEquals(listOf("wide"), set)
    }

    @Test
    fun `further pages are read only when the first has nothing new`() = runTest {
        pages = listOf(listOf(picture("a")), listOf(picture("b")), listOf(picture("c")))
        auto.change()
        assertEquals(1, searches.size)
        auto.change()
        assertEquals(3, searches.size)
        assertEquals(listOf("a", "b"), set)
    }

    @Test
    fun `an image that is gone is skipped`() = runTest {
        liked = listOf(picture("a"), picture("b"))
        gone += "a"
        store.settings.value = AutoSettings(source = AutoSource.Favorites)
        auto.change()
        assertEquals(listOf("b"), set)
        assertNull(store.status.value.error)
    }

    @Test
    fun `a failure keeps what was set before`() = runTest {
        pages = listOf(listOf(picture("a")))
        auto.change()
        failure = ApiError.OFFLINE
        auto.change()
        assertEquals(ApiError.OFFLINE, store.status.value.error)
        assertEquals("a", store.status.value.wallpaper?.id)
    }

    @Test
    fun `settings and status are kept, whatever the source`() = runTest {
        val kept = DataStoreAutoWallpaper(RuntimeEnvironment.getApplication())
        listOf(
            AutoSource.Favorites,
            AutoSource.Explore(Sorting.TOPLIST),
            AutoSource.Search(SearchParams(query = "fog")),
            AutoSource.Collection(CollectionRef("demo_user", 7), "Mountains"),
        ).forEach { source ->
            val settings = AutoSettings(on = true, source = source, target = WallpaperTarget.LOCK)
            kept.save(settings)
            assertEquals(settings, kept.settings.first())
        }
        val status = AutoStatus(picture("a"), changedAt = 3, error = ApiError.SERVER, recent = listOf("a"))
        kept.save(status)
        assertEquals(status, kept.status.first())
    }

    @Test
    fun `it is scheduled once, and stops when turned off`() {
        val context = RuntimeEnvironment.getApplication()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val schedule = WorkAutoWallpaperSchedule(context)
        fun work() = WorkManager.getInstance(context).getWorkInfosForUniqueWork(WorkAutoWallpaperSchedule.NAME).get()

        schedule.update(AutoSettings(on = true, everyHours = 6))
        schedule.update(AutoSettings(on = true, everyHours = 3, onlyWifi = false, onlyCharging = true))
        val info = work().single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(TimeUnit.HOURS.toMillis(3), info.periodicityInfo?.repeatIntervalMillis)
        assertEquals(NetworkType.CONNECTED, info.constraints.requiredNetworkType)
        assertTrue(info.constraints.requiresCharging())

        schedule.update(AutoSettings(on = false))
        assertTrue(work().all { it.state == WorkInfo.State.CANCELLED })
    }
}
