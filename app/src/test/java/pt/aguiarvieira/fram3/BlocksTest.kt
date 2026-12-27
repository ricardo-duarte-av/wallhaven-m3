package pt.aguiarvieira.fram3

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.AgeState
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.Blocking
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.DataStoreAge
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.Report
import pt.aguiarvieira.fram3.data.ReportReason
import pt.aguiarvieira.fram3.data.RoomBlocks
import pt.aguiarvieira.fram3.data.RoomHistory
import pt.aguiarvieira.fram3.data.RoomSubscriptions
import pt.aguiarvieira.fram3.data.SearchMeta
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Uploader
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.isOf
import pt.aguiarvieira.fram3.ui.block.ReportMenu
import pt.aguiarvieira.fram3.ui.block.reportIntent
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.LocalConfirmSketchy
import pt.aguiarvieira.fram3.ui.common.cachedWithout
import pt.aguiarvieira.fram3.ui.filter.PurityChips
import pt.aguiarvieira.fram3.ui.settings.AccountPage
import pt.aguiarvieira.fram3.ui.settings.SettingsState
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h780dp-port-480dpi")
class BlocksTest {
    @get:Rule
    val compose = createComposeRule()

    private val database =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Fram3Database::class.java).build()

    /** The pages of the uploader's wallpapers for each sorting. */
    private var uploads = mapOf(Sorting.LATEST to listOf("a", "b"), Sorting.FAVORITES to listOf("c"))
    private var failure: ApiError? = null
    private val searches = mutableListOf<SearchParams>()
    private val api = object : WallhavenApi {
        override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
            searches += params
            failure?.let { throw ApiException(it) }
            val pages = uploads.getValue(params.sorting)
            return SearchResponse(listOf(picture(pages[page - 1])), SearchMeta(page, pages.size))
        }

        override suspend fun wallpaper(id: String): Wallpaper = error("unused")
        override suspend fun collections(username: String?) = error("unused")
        override suspend fun settings() = error("unused")
        override suspend fun isKeyValid(key: String): Boolean = error("unused")
        override fun withKey(key: String): WallhavenApi = this
    }
    private var time = 1_000L
    private val blocks = RoomBlocks(database.blocks(), api) { time }

    private fun picture(id: String, uploader: String? = null) = Wallpaper(
        id = id, url = "https://wallhaven.cc/w/$id", purity = Purity.SFW, category = Category.GENERAL, width = 1,
        height = 1, resolution = "", path = "", thumbs = Thumbs("", "", ""), uploader = uploader?.let { Uploader(it) },
    )

    private suspend fun hidden() = blocks.hiddenIds.first()

    @After
    fun tearDown() = database.close()

    @Test
    fun `blocking hides an uploader's newest and most popular wallpapers`() = runTest {
        blocks.block("Someone", null, wallpaper = "x")
        assertEquals(setOf("x"), hidden())
        blocks.refresh()
        assertEquals(setOf("x", "a", "b", "c"), hidden())
        assertEquals(setOf("@Someone"), searches.map { it.query }.toSet())
        assertEquals(Purity.entries.toSet(), searches.first().purities)

        // Not again right away, and later only what is new.
        searches.clear()
        blocks.refresh()
        assertTrue(searches.isEmpty())
        time += 7 * 60 * 60 * 1000
        uploads = mapOf(Sorting.LATEST to listOf("d", "a", "b"))
        blocks.refresh()
        assertEquals(2, searches.size)
        assertTrue("d" in hidden())
    }

    @Test
    fun `without a connection it is looked up the next time`() = runTest {
        failure = ApiError.OFFLINE
        blocks.block("Someone", null, wallpaper = null)
        blocks.refresh()
        assertTrue(hidden().isEmpty())
        failure = null
        blocks.refresh()
        assertEquals(setOf("a", "b", "c"), hidden())
    }

    @Test
    fun `unblocking shows theirs again, but not what was hidden for itself`() = runTest {
        blocks.block("Someone", null, wallpaper = "x")
        blocks.hide("x")
        blocks.hide("y")
        assertEquals("Someone", blocks.hiddenBy("x").first())
        assertEquals("", blocks.hiddenBy("y").first())
        assertNull(blocks.hiddenBy("z").first())
        assertEquals(2, blocks.hiddenCount.first())

        // Whatever the case of the name.
        blocks.unblock("someone")
        assertTrue(blocks.users.first().isEmpty())
        assertEquals("", blocks.hiddenBy("x").first())
        blocks.show("x")
        assertEquals(setOf("y"), hidden())
        blocks.showAll()
        assertTrue(hidden().isEmpty())
    }

    @Test
    fun `a wallpaper is recognized by its details`() = runTest {
        blocks.block("Someone", null, wallpaper = null)
        blocks.recognize(picture("old", uploader = "someone"))
        blocks.recognize(picture("other", uploader = "somebody"))
        assertEquals("Someone", blocks.hiddenBy("old").first())
        assertEquals(setOf("old"), hidden())
    }

    @Test
    fun `the history leaves out what is hidden and has it again afterwards`() = runTest {
        val setting = object : HistorySetting {
            override val on = flowOf(true)
            override suspend fun save(on: Boolean) = Unit
        }
        val history = RoomHistory(database.history(), setting) { time++ }
        history.add(picture("a"))
        history.add(picture("b"))
        blocks.hide("a")
        assertEquals(listOf("b"), history.all.first().map { it.id })
        assertEquals(1, history.count.first())
        blocks.show("a")
        assertEquals(2, history.count.first())
    }

    @Test
    fun `subscriptions to a blocked uploader and their collections end`() {
        val user = Subscription.user("Someone", null, SearchParams(query = "@Someone"))
        val collection = Subscription.collection("Trees", SearchParams(collection = CollectionRef("someone", 1)))
        val other = Subscription.user("somebody", null, SearchParams(query = "@somebody"))
        assertTrue(user.isOf("someone") && collection.isOf("Someone"))
        assertTrue(!other.isOf("someone") && !Subscription.search(SearchParams()).isOf("someone"))

        val subscriptions = RoomSubscriptions(database.subscriptions(), api, flowOf(null))
        val scope = CoroutineScope(Dispatchers.Default)
        runBlocking {
            subscriptions.add(listOf(user, collection, other))
            Blocking(blocks, subscriptions, scope).block("Someone", null)
            assertEquals(listOf(other), subscriptions.all.first { it.size == 1 }.map { it.subscription })
            // The uploads are looked up last.
            blocks.hiddenIds.first { "c" in it }
        }
        scope.cancel()
    }

    @Test
    fun `an open list drops a wallpaper as soon as it is hidden`() = runTest {
        val hiddenIds = MutableStateFlow(emptySet<String>())
        val idle = LoadState.NotLoading(endOfPaginationReached = true)
        val pages = flowOf(PagingData.from(listOf(picture("a"), picture("b")), LoadStates(idle, idle, idle)))
            .cachedWithout(hiddenIds, backgroundScope)
        assertEquals(listOf("a", "b"), flowOf(pages.first()).asSnapshot().map { it.id })
        hiddenIds.value = setOf("a")
        testScheduler.runCurrent()
        assertEquals(listOf("b"), flowOf(pages.first()).asSnapshot().map { it.id })
    }

    @Test
    fun `a report names what it is about`() {
        val report = Report(ReportReason.WRONG_RATING, "some one", "https://wallhaven.cc/w/abc123")
        assertEquals("Report of wallpaper abc123", report.subject)
        assertTrue("https://wallhaven.cc/w/abc123" in report.text)
        assertEquals("hello@wallhaven.cc", report.address)
        assertEquals("copyright@wallhaven.cc", report.copy(reason = ReportReason.COPYRIGHT).address)
        assertEquals("Report of user someone", Report(ReportReason.SPAM, "someone", null).subject)

        val address = reportIntent(report).data.toString()
        assertTrue(address, address.startsWith("mailto:hello@wallhaven.cc?subject=Report%20of%20wallpaper%20abc123&body="))
    }

    @Test
    fun `a report needs a reason and also hides the wallpaper unless told not to`() {
        val reports = mutableListOf<Pair<ReportReason, Boolean>>()
        compose.setContent {
            Fram3Theme {
                ReportMenu("someone", aboutUploader = false, onReport = { reason, hide -> reports += reason to hide }, onBlock = {}, onHide = {})
            }
        }
        val app = RuntimeEnvironment.getApplication()
        compose.onNodeWithContentDescription(app.getString(R.string.more)).performClick()
        compose.onNodeWithText(app.getString(R.string.report_wallpaper)).performClick()
        compose.onNodeWithText(app.getString(R.string.report_write)).assertIsNotEnabled()
        compose.onNodeWithText(app.getString(R.string.report_hateful)).performClick()
        compose.onNodeWithText(app.getString(R.string.report_write)).assertIsEnabled().performClick()
        assertEquals(listOf(ReportReason.HATEFUL to true), reports)
    }

    @Test
    fun `Sketchy asks the first time`() {
        var chosen = setOf(Purity.SFW)
        var confirmed = 0
        compose.setContent {
            Fram3Theme {
                CompositionLocalProvider(LocalConfirmSketchy provides { confirmed++ }) {
                    PurityChips(setOf(Purity.SFW), hasKey = false, onChange = { chosen = it }, onOpenAccount = {})
                }
            }
        }
        val app = RuntimeEnvironment.getApplication()
        compose.onNodeWithText(app.getString(R.string.purity_sketchy)).performClick()
        assertEquals(setOf(Purity.SFW), chosen)
        compose.onNodeWithText(app.getString(R.string.sketchy_show)).performClick()
        assertEquals(setOf(Purity.SFW, Purity.SKETCHY), chosen)
        assertEquals(1, confirmed)
    }

    @Test
    fun `once confirmed, Sketchy turns on at once`() {
        var chosen = setOf(Purity.SFW)
        compose.setContent {
            Fram3Theme {
                CompositionLocalProvider(LocalAppSettings provides AppSettings(sketchyConfirmed = true)) {
                    PurityChips(setOf(Purity.SFW), hasKey = false, onChange = { chosen = it }, onOpenAccount = {})
                }
            }
        }
        compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.purity_sketchy)).performClick()
        assertEquals(setOf(Purity.SFW, Purity.SKETCHY), chosen)
    }

    @Test
    fun `the age is asked once and children stay out until they are adults`() = runTest {
        var today = LocalDate.of(2026, 12, 27)
        val age = DataStoreAge(RuntimeEnvironment.getApplication()) { today }
        assertEquals(AgeState.NOT_ASKED, age.state.first())
        age.answer(LocalDate.of(2008, 12, 28))
        assertEquals(AgeState.TOO_YOUNG, age.state.first())
        today = today.plusDays(1)
        assertEquals(AgeState.OLD_ENOUGH, age.state.first())
        age.answer(LocalDate.of(1990, 1, 1))
        today = LocalDate.of(1970, 1, 2)
        // Nothing of an adult's date of birth is kept.
        assertEquals(AgeState.OLD_ENOUGH, age.state.first())
    }

    @Test
    fun `a key needs an age, which is asked once and typed`() {
        var age by mutableStateOf(AgeState.NOT_ASKED)
        var birth: LocalDate? = null
        val connected = mutableListOf<String>()
        compose.setContent {
            Fram3Theme {
                AccountPage(SettingsState(), age, { birth = it }, { name, key -> connected += "$name $key" }, {}, {}, {})
            }
        }
        val app = RuntimeEnvironment.getApplication()
        val connect = compose.onNodeWithText(app.getString(R.string.connect))
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("someone")
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("abc")
        connect.performScrollTo().performClick()
        assertTrue(connected.isEmpty())

        val next = compose.onNodeWithText(app.getString(R.string.age_continue))
        next.assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("03041965")
        next.assertIsEnabled().performClick()
        assertEquals(LocalDate.of(1965, 3, 4), birth)
        assertTrue(connected.isEmpty())

        // Carries on with what was entered, and doesn't ask again.
        age = AgeState.OLD_ENOUGH
        compose.waitForIdle()
        assertEquals(listOf("someone abc"), connected)
        connect.performClick()
        assertEquals(2, connected.size)

        age = AgeState.TOO_YOUNG
        connect.assertDoesNotExist()
        compose.onNodeWithText(app.getString(R.string.too_young)).assertExists()
        assertEquals(2, connected.size)
    }
}
