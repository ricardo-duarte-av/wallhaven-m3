package pt.aguiarvieira.fram3

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.HttpWallhavenApi
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.RateLimiter
import pt.aguiarvieira.fram3.data.SearchPagingSource
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting

class WallhavenApiTest {
    private val server = MockWebServer()
    private var key: String? = null
    private lateinit var api: HttpWallhavenApi

    @Before
    fun setUp() {
        server.start()
        api = HttpWallhavenApi(OkHttpClient(), { key }, server.url("/api/v1/"))
    }

    @After
    fun tearDown() = server.close()

    private fun respond(code: Int, body: String = "{}") = server.enqueue(MockResponse(code = code, body = body))

    private fun item(id: String) = """{"id":"$id","url":"https://wallhaven.cc/w/$id","purity":"sfw",
        "category":"general","dimension_x":3840,"dimension_y":2160,"resolution":"3840x2160",
        "path":"https://w.wallhaven.cc/full/x/wallhaven-$id.jpg","unknown":1,
        "thumbs":{"large":"l","original":"o","small":"s"}}"""

    private fun page(number: Int, last: Int, vararg ids: String) =
        // per_page is a number for guests and a string with a key; query changes type too.
        """{"data":[${ids.joinToString(",") { item(it) }}],"meta":{"current_page":$number,"last_page":$last,
        "per_page":"24","total":3,"query":{"id":1,"tag":"anime"},"seed":"abc123"}}"""

    private suspend fun errorOf(block: suspend () -> Unit): ApiError {
        try {
            block()
        } catch (e: ApiException) {
            return e.error
        }
        fail("Expected an ApiException")
        throw AssertionError()
    }

    @Test
    fun `search parses results and tolerates changing meta types`() = runTest {
        respond(200, page(1, 2, "a", "b"))
        val response = api.search(SearchParams(query = "id:1"), 1, null)
        assertEquals(listOf("a", "b"), response.data.map { it.id })
        assertEquals("wallhaven-a.jpg", response.data.first().fileName)
        assertEquals(2, response.meta.lastPage)
    }

    @Test
    fun `the key is sent as a header and never in the address`() = runTest {
        key = "secret"
        respond(200, page(1, 1))
        api.search(SearchParams(), 1, null)
        val request = server.takeRequest()
        assertEquals("secret", request.headers["X-API-Key"])
        assertFalse(request.url.toString().contains("secret"))
    }

    @Test
    fun `collections are listed for the key's owner or by username`() = runTest {
        key = "secret"
        respond(200, """{"data":[{"id":7,"label":"Mine","views":3,"public":0,"count":12}]}""")
        val collection = api.collections(null).single()
        assertEquals("/api/v1/collections", server.takeRequest().url.encodedPath)
        assertEquals("Mine", collection.label)
        assertFalse(collection.isPublic)

        respond(200, """{"data":[]}""")
        api.collections("some/one")
        assertEquals("/api/v1/collections/some%2Fone", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `a collection's wallpapers are filtered by content only`() = runTest {
        respond(200, page(1, 1, "a"))
        val params = SearchParams(purities = setOf(Purity.SFW, Purity.SKETCHY), collection = CollectionRef("me", 7))
        api.search(params, 2, null)
        val url = server.takeRequest().url
        assertEquals("/api/v1/collections/me/7", url.encodedPath)
        assertEquals("purity=110&page=2", url.query)
    }

    @Test
    fun `guests send no key header`() = runTest {
        respond(200, page(1, 1))
        api.search(SearchParams(), 1, null)
        assertNull(server.takeRequest().headers["X-API-Key"])
    }

    @Test
    fun `401 means account needed for guests and a rejected key otherwise`() = runTest {
        respond(401)
        assertEquals(ApiError.ACCOUNT_NEEDED, errorOf { api.wallpaper("x") })
        key = "old"
        respond(401)
        assertEquals(ApiError.KEY_REJECTED, errorOf { api.wallpaper("x") })
    }

    @Test
    fun `other failures map to their own errors`() = runTest {
        mapOf(
            403 to ApiError.BLOCKED,
            404 to ApiError.NOT_FOUND,
            429 to ApiError.RATE_LIMITED,
            500 to ApiError.SERVER,
        ).forEach { (code, error) ->
            respond(code)
            assertEquals(error, errorOf { api.wallpaper("x") })
        }
        respond(200, "not json")
        assertEquals(ApiError.SERVER, errorOf { api.wallpaper("x") })
    }

    @Test
    fun `the account's filters are read from its settings`() = runTest {
        key = "secret"
        respond(200, """{"data":{"thumb_size":"small","per_page":"24","purity":["sfw","nsfw"],"categories":["people"],"tag_blacklist":["pine tree",""]}}""")
        val settings = api.settings()
        assertEquals(setOf(Purity.SFW, Purity.NSFW), settings.purity)
        assertEquals(setOf(Category.PEOPLE), settings.categories)
        assertEquals(listOf("pine tree", ""), settings.tagBlacklist)

        respond(404)
        assertEquals(ApiError.KEY_REJECTED, errorOf { api.settings() })
    }

    @Test
    fun `tags may come with or without a kind and other names`() = runTest {
        val tags = """[{"id":37,"name":"nature","alias":"natural, Wild","category_id":5,"category":"Nature","purity":"sfw"},{"id":5,"name":"x","alias":null}]"""
        respond(200, """{"data":${item("a").trimEnd().dropLast(1)},"tags":$tags}}""")
        val (nature, other) = api.wallpaper("a").tags
        assertEquals("Nature", nature.category)
        assertEquals("natural, Wild", nature.alias)
        assertEquals(null, other.alias)
    }

    @Test
    fun `unknown keys are invalid whether answered with 401 or 404`() = runTest {
        respond(401)
        assertFalse(api.isKeyValid("x"))
        respond(404)
        assertFalse(api.isKeyValid("x"))
        respond(200)
        assertTrue(api.isKeyValid("x"))
        respond(500)
        assertEquals(ApiError.SERVER, errorOf { api.isKeyValid("x") })
    }

    @Test
    fun `paging reuses the random seed, drops repeats and stops at the last page`() = runTest {
        respond(200, page(1, 2, "a", "b"))
        respond(200, page(2, 2, "b", "c"))
        val pager = TestPager(
            PagingConfig(pageSize = 24, initialLoadSize = 24),
            SearchPagingSource(api, SearchParams(sorting = Sorting.RANDOM)),
        )
        val first = pager.refresh() as PagingSource.LoadResult.Page
        val second = pager.append() as PagingSource.LoadResult.Page
        assertEquals(listOf("a", "b"), first.data.map { it.id })
        assertEquals(listOf("c"), second.data.map { it.id })
        assertNull(second.nextKey)
        assertNull(server.takeRequest().url.queryParameter("seed"))
        assertEquals("abc123", server.takeRequest().url.queryParameter("seed"))
    }

    @Test
    fun `rate limiter waits for the window to pass`() = runTest {
        val limiter = RateLimiter(maxCalls = 2, windowMillis = 1_000) { currentTime }
        repeat(2) { limiter.acquire() }
        assertEquals(0L, currentTime)
        limiter.acquire()
        assertEquals(1_000L, currentTime)
    }
}
