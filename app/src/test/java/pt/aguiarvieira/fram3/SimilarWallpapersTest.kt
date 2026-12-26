package pt.aguiarvieira.fram3

import java.util.Collections
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchMeta
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.SimilarWallpapers
import pt.aguiarvieira.fram3.data.Tag
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper

class SimilarWallpapersTest {
    /** What each search finds, as wallpaper IDs. */
    private var results = emptyMap<String, List<String>>()
    private val searches = Collections.synchronizedList(mutableListOf<SearchParams>())

    private val api = object : WallhavenApi {
        override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
            searches += params
            return SearchResponse(results[params.query].orEmpty().map { made(it) }, SearchMeta(1, 1))
        }

        override suspend fun wallpaper(id: String): Wallpaper = error("unused")
        override suspend fun collections(username: String?) = error("unused")
        override suspend fun settings() = error("unused")
        override suspend fun isKeyValid(key: String): Boolean = error("unused")
        override fun withKey(key: String): WallhavenApi = this
    }

    private fun made(id: String, vararg tags: Tag) = Wallpaper(
        id = id, url = "", purity = Purity.SKETCHY, category = Category.ANIME, width = 1, height = 1,
        resolution = "1x1", path = "", thumbs = Thumbs("", "", ""), tags = tags.toList(),
    )

    private suspend fun similar(wallpaper: Wallpaper, defaults: FilterDefaults = FilterDefaults()): List<String> {
        val store = object : FilterDefaultsStore {
            override val defaults = flowOf(defaults)
            override suspend fun save(defaults: FilterDefaults) = Unit
        }
        return SimilarWallpapers(api, store).to(wallpaper).map { it.id }
    }

    private val opened = made("me", Tag(1, "nature"), Tag(900, "moss"), Tag(20, "forest"), Tag(300, "fog"))

    @Test
    fun `the most specific tags are used, and shared finds come first`() = runTest {
        results = mapOf(
            "+\"moss\" +\"fog\"" to listOf("me", "a", "b"),
            "+\"moss\" +\"forest\"" to listOf("c", "b", "d"),
            "+\"fog\" +\"forest\"" to listOf("e", "f", "b"),
        )
        val found = similar(opened)
        assertEquals("b", found.first())
        assertEquals(setOf("a", "b", "c", "d", "e", "f"), found.toSet())
        assertEquals(3, searches.size)
    }

    @Test
    fun `with few finds the subject is searched for too`() = runTest {
        results = mapOf("+\"moss\" +\"fog\"" to listOf("a"), "+\"nature\"" to listOf("g", "a", "me"))
        assertEquals(listOf("a", "g"), similar(opened))
    }

    @Test
    fun `the default filters apply, but include the wallpaper's own kind`() = runTest {
        val defaults = FilterDefaults(setOf(Purity.SFW), setOf(Category.GENERAL), excluded = listOf("Moss"))
        similar(opened, defaults)
        assertTrue(searches.isNotEmpty())
        searches.forEach {
            assertEquals(setOf(Purity.SFW, Purity.SKETCHY), it.purities)
            assertEquals(setOf(Category.GENERAL, Category.ANIME), it.categories)
            assertEquals(listOf("Moss"), it.excluded)
            assertTrue("moss" !in it.query)
        }
    }

    @Test
    fun `without tags nothing is searched for`() = runTest {
        assertEquals(emptyList<String>(), similar(made("me")))
        assertTrue(searches.isEmpty())
    }
}
