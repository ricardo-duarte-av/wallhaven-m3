package pt.aguiarvieira.fram3

import android.app.Application
import android.content.Context
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.RoomFavorites
import pt.aguiarvieira.fram3.data.RoomSearches
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.TopRange
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.feed.FeedContent
import pt.aguiarvieira.fram3.ui.feed.FeedMode
import pt.aguiarvieira.fram3.ui.feed.exploreSortings
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SearchesTest {
    @get:Rule
    val compose = createComposeRule()

    private val database =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Fram3Database::class.java).build()
    private var time = 0L
    private val searches = RoomSearches(database.searches()) { time++ }

    @After
    fun tearDown() = database.close()

    @Test
    fun `searching again moves it to the top, whatever the case`() = runTest {
        listOf("forest", "city", " Forest ", "  ").forEach { searches.addRecent(it) }
        assertEquals(listOf("Forest", "city"), searches.recent.first())
        searches.removeRecent("Forest")
        assertEquals(listOf("city"), searches.recent.first())
    }

    @Test
    fun `only the latest searches are kept`() = runTest {
        repeat(RoomSearches.RECENT_LIMIT + 5) { searches.addRecent("search $it") }
        val recent = searches.recent.first()
        assertEquals(RoomSearches.RECENT_LIMIT, recent.size)
        assertEquals("search ${RoomSearches.RECENT_LIMIT + 4}", recent.first())
        searches.clearRecent()
        assertEquals(emptyList<String>(), searches.recent.first())
    }

    @Test
    fun `the same search is saved once, however its filters were chosen`() = runTest {
        val search = SearchParams(
            query = "forest",
            excluded = listOf("fog", "cars"),
            purities = linkedSetOf(Purity.SKETCHY, Purity.SFW),
            categories = linkedSetOf(Category.PEOPLE, Category.GENERAL),
            ratios = linkedSetOf("9x16", "10x16"),
        )
        searches.toggleSaved(search)
        assertEquals(listOf(search.toSave()), searches.saved.first())

        val same = search.copy(
            excluded = listOf("cars", "fog"),
            purities = linkedSetOf(Purity.SFW, Purity.SKETCHY),
            categories = linkedSetOf(Category.GENERAL, Category.PEOPLE),
            ratios = linkedSetOf("10x16", "9x16"),
            // Doesn't matter to a search that isn't a top list.
            topRange = TopRange.DAY,
        )
        searches.toggleSaved(same)
        assertEquals(emptyList<SearchParams>(), searches.saved.first())
    }

    @Test
    fun `favorites survive the updates since the first version`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        context.openOrCreateDatabase("fram3.db", Context.MODE_PRIVATE, null).use { old ->
            old.execSQL(
                "CREATE TABLE IF NOT EXISTS `favorites` (`id` TEXT NOT NULL, `wallpaper` TEXT NOT NULL, " +
                    "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            old.execSQL("INSERT INTO favorites VALUES ('a', '{}', 1)")
            old.version = 1
        }
        val updated = Fram3Database.open(context)
        try {
            assertEquals(setOf("a"), RoomFavorites(updated.favorites()).ids.first())
            val searches = RoomSearches(updated.searches())
            searches.addRecent("forest")
            searches.toggleSaved(SearchParams(query = "forest"))
            assertEquals(listOf("forest"), searches.recent.first())
            assertEquals(1, searches.saved.first().size)
            assertEquals(0, updated.history().count().first())
            assertEquals(null, updated.lastResults().find("HOT", ""))
            assertEquals(0, updated.subscriptions().entries().size)
            assertEquals(0, updated.subscriptions().newsOf(null).size)
        } finally {
            updated.close()
        }
    }

    private var params by mutableStateOf(SearchParams())
    private var saved by mutableStateOf(emptyList<SearchParams>())
    private val searched = mutableListOf<String>()

    private fun showSearch() = compose.setContent {
        val none = remember { flowOf(PagingData.empty<Wallpaper>()) }.collectAsLazyPagingItems()
        val mode = FeedMode.Search(
            recent = listOf("city", "forest"),
            saved = saved,
            onSearched = { searched += it },
            onToggleSaved = { saved = if (it in saved) saved - it else saved + it },
        )
        Fram3Theme {
            FeedContent(
                mode = mode,
                params = params,
                hasKey = false,
                pagerState = rememberPagerState { exploreSortings.size },
                feed = { none },
                onParamsChange = { params = it },
                onOpenFilters = {},
                onOpenWallpaper = { _, _ -> },
                onOpenAccount = {},
            )
        }
    }

    @Test
    fun `typing narrows the past searches, and searching closes them`() {
        showSearch()
        compose.onNodeWithText("forest").assertDoesNotExist()
        val field = compose.onNode(hasSetTextAction())
        field.performClick()
        compose.onNodeWithText("city").assertExists()
        field.performTextInput("for")
        compose.onNodeWithText("city").assertDoesNotExist()
        compose.onNodeWithText("forest").assertExists()

        field.performImeAction()
        compose.onNodeWithText("forest").assertDoesNotExist()
        assertEquals("for", params.query)
        assertEquals(listOf("for"), searched)
    }

    @Test
    fun `a recent search keeps the filters, a saved one brings its own`() {
        val search = SearchParams(query = "sea", sorting = Sorting.VIEWS, purities = setOf(Purity.SKETCHY))
        saved = listOf(search)
        params = SearchParams(ratios = setOf("1x1"))
        showSearch()
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNodeWithText("forest").performClick()
        compose.waitForIdle()
        assertEquals("forest", params.query)
        assertEquals(setOf("1x1"), params.ratios)
        compose.onNodeWithContentDescription("Save this search").assertIsOff()

        compose.onNode(hasSetTextAction()).performClick()
        compose.onNodeWithText("sea").performClick()
        compose.waitForIdle()
        assertEquals(search, params)
        compose.onNodeWithContentDescription("Save this search").assertIsOn()
    }

    @Test
    fun `a removed saved search can be brought back`() {
        val search = SearchParams(query = "sea")
        saved = listOf(search)
        showSearch()
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNodeWithContentDescription("Remove sea").performClick()
        compose.waitForIdle()
        assertEquals(emptyList<SearchParams>(), saved)
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        assertEquals(listOf(search), saved)
    }
}
