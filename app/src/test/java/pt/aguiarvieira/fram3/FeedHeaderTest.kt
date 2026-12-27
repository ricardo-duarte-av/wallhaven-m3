package pt.aguiarvieira.fram3

import android.app.Application
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.feed.FeedContent
import pt.aguiarvieira.fram3.ui.feed.FeedMode
import pt.aguiarvieira.fram3.ui.feed.exploreSortings
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h780dp-port-480dpi")
class FeedHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    private val wallpapers = List(60) {
        Wallpaper(
            id = "w$it", url = "", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
            resolution = "1x1", path = "", thumbs = Thumbs("", "", ""),
        )
    }

    private fun show(mode: FeedMode) = compose.setContent {
        val idle = LoadState.NotLoading(endOfPaginationReached = true)
        val items = remember { flowOf(PagingData.from(wallpapers, LoadStates(idle, idle, idle))) }.collectAsLazyPagingItems()
        val pagerState = rememberPagerState { exploreSortings.size }
        Fram3Theme { FeedContent(mode, SearchParams(), false, pagerState, { items }, {}, {}, { _, _ -> }, {}) }
    }

    private val list = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))

    @Test
    fun `the header leaves while scrolling down and returns while scrolling up`() {
        show(FeedMode.Explore)
        compose.onNodeWithText("Fram3").assertIsDisplayed()
        compose.onNodeWithText("SFW").assertIsDisplayed()

        list.performTouchInput { swipeUp() }
        compose.onNodeWithText("Fram3").assertIsNotDisplayed()
        compose.onNodeWithText("SFW").assertIsNotDisplayed()

        list.performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.9f) }
        compose.onNodeWithText("Fram3").assertIsDisplayed()
        compose.onNodeWithText("SFW").assertIsDisplayed()
    }

    @Test
    fun `a profile shows who it is before the filters`() {
        show(FeedMode.Profile("somebody", null, {}, {}, {}))
        val name = compose.onNodeWithText("somebody").getUnclippedBoundsInRoot()
        val filter = compose.onNodeWithText("SFW").getUnclippedBoundsInRoot()
        assertTrue(name.bottom <= filter.top)
    }
}
