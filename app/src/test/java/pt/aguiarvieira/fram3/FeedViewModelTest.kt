package pt.aguiarvieira.fram3

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.LastResultsStore
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.common.cachedWithout
import pt.aguiarvieira.fram3.ui.feed.FeedViewModel

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class FeedViewModelTest {
    private val saved = SavedStateHandle()
    private val store = object : FilterDefaultsStore {
        override val defaults = MutableStateFlow(FilterDefaults(setOf(Purity.SKETCHY), setOf(Category.ANIME)))
        override suspend fun save(defaults: FilterDefaults) {
            this.defaults.value = defaults
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(alsoShow: FilterDefaults? = null, defaults: FilterDefaultsStore? = store) = FeedViewModel(
        savedState = saved,
        initialParams = SearchParams(query = "x"),
        api = object : WallhavenApi {
            override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse = error("unused")
            override suspend fun wallpaper(id: String): Wallpaper = error("unused")
            override suspend fun collections(username: String?) = error("unused")
            override suspend fun settings() = error("unused")
            override suspend fun isKeyValid(key: String): Boolean = error("unused")
            override fun withKey(key: String): WallhavenApi = this
        },
        apiKeyStore = object : ApiKeyStore {
            override val apiKey = flowOf<String?>(null)
            override val username = flowOf<String?>(null)
            override suspend fun save(key: String, username: String) = Unit
            override suspend fun saveUsername(username: String) = Unit
            override suspend fun clear() = Unit
        },
        filterDefaults = defaults,
        lastResults = object : LastResultsStore {
            override suspend fun save(feed: String, search: SearchParams, wallpapers: List<Wallpaper>) = Unit
            override suspend fun find(feed: String, search: SearchParams) = null
        },
        alsoShow = alsoShow,
    )

    @Test
    fun `without defaults the filters are those it was opened with`() {
        assertEquals(SearchParams(query = "x"), viewModel(defaults = null).params.value)
    }

    @Test
    fun `a list starts from the defaults and keeps its query`() {
        val params = viewModel().params.value
        assertEquals(setOf(Purity.SKETCHY), params.purities)
        assertEquals(setOf(Category.ANIME), params.categories)
        assertEquals("x", params.query)
    }

    @Test
    fun `a list opened from a wallpaper also includes its kind`() {
        val params = viewModel(FilterDefaults(setOf(Purity.NSFW), setOf(Category.PEOPLE))).params.value
        assertEquals(setOf(Purity.SKETCHY, Purity.NSFW), params.purities)
        assertEquals(setOf(Category.ANIME, Category.PEOPLE), params.categories)
    }

    @Test
    fun `a changed chip survives recreation but follows new defaults`() {
        val first = viewModel()
        first.update(first.params.value.copy(purities = setOf(Purity.SFW)))
        assertEquals(setOf(Purity.SFW), viewModel().params.value.purities)

        store.defaults.value = FilterDefaults(setOf(Purity.SFW, Purity.SKETCHY))
        assertEquals(setOf(Purity.SFW, Purity.SKETCHY), first.params.value.purities)
    }

    @Test
    fun `tags left out by default join those left out of one list`() {
        store.defaults.value = FilterDefaults(excluded = listOf("cars"))
        val list = viewModel()
        list.update(list.params.value.excluding("fog"))

        store.defaults.value = FilterDefaults(excluded = listOf("anime"))
        assertEquals(listOf("anime", "fog"), list.params.value.excluded)
    }

    @Test
    fun `an open list drops a wallpaper as soon as it is hidden`() = runTest {
        fun picture(id: String) = Wallpaper(
            id = id, url = "", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
            resolution = "", path = "", thumbs = Thumbs("", "", ""),
        )
        val idle = LoadState.NotLoading(endOfPaginationReached = true)
        val hiddenIds = MutableStateFlow(emptySet<String>())
        val pages = flowOf(PagingData.from(listOf(picture("a"), picture("b")), LoadStates(idle, idle, idle)))
            .cachedWithout(hiddenIds, backgroundScope)
        assertEquals(listOf("a", "b"), flowOf(pages.first()).asSnapshot().map { it.id })
        hiddenIds.value = setOf("a")
        testScheduler.runCurrent()
        assertEquals(listOf("b"), flowOf(pages.first()).asSnapshot().map { it.id })
    }
}
