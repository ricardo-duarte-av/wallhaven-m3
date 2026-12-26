package pt.aguiarvieira.fram3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.FileType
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
    fun `excluded tags and the file type are part of the search text`() {
        val params = SearchParams(query = "forest").excluding(" -Pine tree, \"fog\",, pine tree")
        assertEquals(listOf("Pine tree", "fog"), params.excluded)
        assertEquals("forest -\"Pine tree\" -\"fog\" type:png", params.copy(fileType = FileType.PNG).query()["q"])
        assertEquals("type:jpg", SearchParams(fileType = FileType.JPG).query()["q"])
    }

    @Test
    fun `a tag is searched by name once something is excluded`() {
        val tag = SearchParams(query = SearchParams.tagQuery(37), tagName = "nature")
        assertEquals("id:37 type:png", tag.copy(fileType = FileType.PNG).query()["q"])
        assertEquals("\"nature\" -\"forest\"", tag.excluding("forest").query()["q"])
        // Opening a tag that is normally left out still shows it.
        assertEquals("id:37", tag.excluding("Nature").query()["q"])
        assertEquals("cars", SearchParams(query = "cars").excluding("cars").query()["q"])
    }

    @Test
    fun `exact sizes and a minimum size are never sent together`() {
        val exact = SearchParams(atLeast = "2560x1440").withExactResolutions(true)
        val both = exact.copy(exactResolutions = exact.exactResolutions + "1920x1080")
        assertEquals("1920x1080,2560x1440", both.query()["resolutions"])
        assertFalse("atleast" in both.query())
        assertEquals("1920x1080", both.withExactResolutions(false).query()["atleast"])
        assertFalse("resolutions" in both.withExactResolutions(false).query())
    }

    @Test
    fun `portrait and landscape don't mix with other shapes`() {
        val shapes = SearchParams().toggleRatio("9x16").toggleRatio("9x20")
        assertEquals(setOf("9x16", "9x20"), shapes.ratios)
        val portrait = shapes.toggleRatio("portrait")
        assertEquals(setOf("portrait"), portrait.ratios)
        assertEquals(setOf("landscape"), portrait.toggleRatio("landscape").ratios)
        assertEquals(setOf("1x1"), portrait.toggleRatio("1x1").ratios)
        assertEquals(emptySet<String>(), portrait.toggleRatio("portrait").ratios)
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
        assertTrue(SearchParams().excluding("anime").hasActiveFilters)
    }
}
