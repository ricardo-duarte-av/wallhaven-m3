package pt.aguiarvieira.fram3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting

class SearchParamsTest {
    private fun SearchParams.query(seed: String? = null, hasKey: Boolean = false) = toQueryParameters(1, seed, hasKey)

    @Test
    fun `defaults ask for the latest SFW wallpapers`() {
        assertEquals(
            mapOf("categories" to "111", "purity" to "100", "sorting" to "date_added", "order" to "desc", "page" to "1"),
            SearchParams().query(),
        )
    }

    @Test
    fun `NSFW is only requested with a key`() {
        val params = SearchParams(purities = setOf(Purity.SFW, Purity.NSFW))
        assertEquals("100", params.query(hasKey = false)["purity"])
        assertEquals("101", params.query(hasKey = true)["purity"])
        assertEquals("100", SearchParams(purities = setOf(Purity.NSFW)).query(hasKey = false)["purity"])
    }

    @Test
    fun `filters map to API parameters`() {
        val query = SearchParams(
            query = " mountains ",
            categories = setOf(Category.GENERAL, Category.PEOPLE),
            sorting = Sorting.TOPLIST,
            atLeast = "3840x2160",
            ratios = setOf("9x16", "16x9"),
            color = "0066cc",
        ).query()
        assertEquals("mountains", query["q"])
        assertEquals("101", query["categories"])
        assertEquals("1M", query["topRange"])
        assertEquals("3840x2160", query["atleast"])
        assertEquals("16x9,9x16", query["ratios"])
        assertEquals("0066cc", query["colors"])
    }

    @Test
    fun `ascending order only applies where it makes sense`() {
        assertEquals("asc", SearchParams(sorting = Sorting.VIEWS, ascending = true).query()["order"])
        assertEquals("desc", SearchParams(sorting = Sorting.HOT, ascending = true).query()["order"])
    }

    @Test
    fun `searching sorts by relevance unless another sorting was chosen`() {
        val searched = SearchParams().searchFor(" mountains ")
        assertEquals("mountains", searched.query)
        assertEquals(Sorting.RELEVANCE, searched.sorting)
        assertEquals(Sorting.LATEST, searched.searchFor("").sorting)
        // Date added picked after searching is a choice too.
        assertEquals(Sorting.LATEST, searched.copy(sorting = Sorting.LATEST).searchFor("lakes").sorting)
        assertEquals(Sorting.VIEWS, SearchParams(sorting = Sorting.VIEWS).searchFor("lakes").sorting)
    }

    @Test
    fun `seed and range are only sent when they apply`() {
        assertEquals("abc123", SearchParams(sorting = Sorting.RANDOM).query(seed = "abc123")["seed"])
        assertFalse("seed" in SearchParams().query(seed = "abc123"))
        assertFalse("topRange" in SearchParams().query())
    }

    @Test
    fun `only filters hidden in the sheet mark the filter button`() {
        assertFalse(SearchParams(query = "x", sorting = Sorting.TOPLIST, ascending = true).hasActiveFilters)
        assertTrue(SearchParams(color = "0066cc").hasActiveFilters)
    }
}
