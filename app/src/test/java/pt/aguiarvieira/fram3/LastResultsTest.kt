package pt.aguiarvieira.fram3

import android.app.Application
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import androidx.room.Room
import kotlinx.coroutines.test.runTest
import org.junit.After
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
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.ResultsCopy
import pt.aguiarvieira.fram3.data.RoomLastResults
import pt.aguiarvieira.fram3.data.SearchMeta
import pt.aguiarvieira.fram3.data.SearchPagingSource
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class LastResultsTest {
    private val database =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Fram3Database::class.java).build()
    private val store = RoomLastResults(database.lastResults()) { 7 }
    private var failure: ApiError? = null
    private var shown: Long? = null

    /** Two pages with one wallpaper each. */
    private val api = object : WallhavenApi {
        override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
            failure?.let { throw ApiException(it) }
            val wallpaper = Wallpaper(
                id = "w$page", url = "", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
                resolution = "1x1", path = "", thumbs = Thumbs("", "", ""),
            )
            return SearchResponse(listOf(wallpaper), SearchMeta(page, 2))
        }

        override suspend fun wallpaper(id: String): Wallpaper = error("unused")
        override suspend fun collections(username: String?) = error("unused")
        override suspend fun settings() = error("unused")
        override suspend fun isKeyValid(key: String): Boolean = error("unused")
        override fun withKey(key: String): WallhavenApi = this
    }

    private fun pager(feed: String = "HOT", search: SearchParams = SearchParams()) = TestPager(
        PagingConfig(pageSize = 24),
        SearchPagingSource(api, search, ResultsCopy(store, feed, search) { shown = it }),
    )

    @After
    fun tearDown() = database.close()

    @Test
    fun `without a connection the last results return, all loaded pages of them`() = runTest {
        pager().run {
            refresh()
            append()
        }
        assertNull(shown)

        failure = ApiError.OFFLINE
        val page = pager().refresh() as PagingSource.LoadResult.Page
        assertEquals(listOf("w1", "w2"), page.data.map { it.id })
        assertNull(page.nextKey)
        assertEquals(7L, shown)

        failure = null
        pager().refresh()
        assertNull(shown)
    }

    @Test
    fun `they don't stand in for other filters, feeds or problems`() = runTest {
        pager(search = SearchParams(purities = setOf(Purity.SFW, Purity.SKETCHY))).refresh()

        failure = ApiError.OFFLINE
        assertTrue(pager().refresh() is PagingSource.LoadResult.Error)
        assertTrue(pager(feed = "RANDOM").refresh() is PagingSource.LoadResult.Error)

        failure = null
        pager().refresh()
        failure = ApiError.KEY_REJECTED
        assertTrue(pager().refresh() is PagingSource.LoadResult.Error)
        assertNull(shown)
    }
}
