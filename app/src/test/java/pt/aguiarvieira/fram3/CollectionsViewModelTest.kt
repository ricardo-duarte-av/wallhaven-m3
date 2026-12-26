package pt.aguiarvieira.fram3

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pt.aguiarvieira.fram3.data.AccountSettings
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.ApiException
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchMeta
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.SearchResponse
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.collections.CollectionsViewModel
import pt.aguiarvieira.fram3.ui.settings.SettingsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionsViewModelTest {
    private val private = WallhavenCollection(1, "Mine", isPublicFlag = 0, count = 5)
    private val public = WallhavenCollection(2, "Shown", isPublicFlag = 1, count = 9)
    private var own = listOf(private, public)

    private val store = object : ApiKeyStore {
        override val apiKey = MutableStateFlow<String?>("key")
        override val username = MutableStateFlow<String?>(null)
        override suspend fun save(key: String, username: String) {
            apiKey.value = key
            this.username.value = username
        }
        override suspend fun saveUsername(username: String) {
            this.username.value = username
        }
        override suspend fun clear() = Unit
    }

    /** Knows two users: "me", who owns the collections, and "other". */
    private val api = object : WallhavenApi {
        override suspend fun collections(username: String?) = when (username) {
            null, "", "." -> own
            "me" -> own.filter { it.isPublic }
            "other" -> listOf(WallhavenCollection(3, "Theirs", isPublicFlag = 1, count = 1))
            else -> throw ApiException(ApiError.NOT_FOUND)
        }

        override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
            val wallpaper = Wallpaper(
                id = "a", url = "", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
                resolution = "1x1", path = "", thumbs = Thumbs("", "", ""),
            )
            val data = if (params.collection?.username == "me") listOf(wallpaper) else emptyList()
            return SearchResponse(data, SearchMeta(1, 1))
        }

        override suspend fun wallpaper(id: String): Wallpaper = error("unused")
        override suspend fun settings() =
            AccountSettings(setOf(Purity.SFW, Purity.NSFW), setOf(Category.ANIME), listOf("Cars", "pine tree", ""))

        override suspend fun isKeyValid(key: String): Boolean = key != "wrong"
        override fun withKey(key: String): WallhavenApi = this
    }

    private fun viewModel(username: String? = null) = CollectionsViewModel(username, api, store)

    private val historySetting = object : HistorySetting {
        override val on = flowOf(true)
        override suspend fun save(on: Boolean) = Unit
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the first own collection asks for the name, which is then remembered`() = runTest {
        val viewModel = viewModel()
        viewModel.open(private)
        assertEquals(private, viewModel.state.value.nameNeededFor)

        viewModel.submitName(" @me ")
        assertEquals("me", viewModel.opens.first().username)
        assertNull(viewModel.state.value.nameNeededFor)

        viewModel.open(public)
        assertEquals(public, viewModel.opens.first().collection)
    }

    @Test
    fun `someone else's name and unknown names are refused`() {
        val viewModel = viewModel()
        viewModel.open(private)
        viewModel.submitName("other")
        assertEquals(R.string.username_not_yours, viewModel.state.value.nameError)
        viewModel.submitName("nobody")
        assertEquals(R.string.username_unknown, viewModel.state.value.nameError)
        assertNull(store.username.value)
    }

    @Test
    fun `with only private collections the name must lead to their wallpapers`() {
        own = listOf(private)
        val viewModel = viewModel()
        viewModel.open(private)
        viewModel.submitName("other")
        assertEquals(R.string.username_not_yours, viewModel.state.value.nameError)
        viewModel.submitName("me")
        assertEquals("me", store.username.value)
    }

    private val filterDefaults = object : FilterDefaultsStore {
        override val defaults = MutableStateFlow(FilterDefaults(excluded = listOf("cars", "fog")))
        override suspend fun save(defaults: FilterDefaults) {
            this.defaults.value = defaults
        }
    }

    @Test
    fun `the account's filters replace the defaults but keep tags already left out`() {
        val settings = SettingsViewModel(api, store, filterDefaults, historySetting)
        settings.copyFromAccount()
        assertEquals(
            FilterDefaults(setOf(Purity.SFW, Purity.NSFW), setOf(Category.ANIME), listOf("cars", "fog", "pine tree")),
            filterDefaults.defaults.value,
        )
        assertEquals(R.string.defaults_copied, settings.state.value.copyResult)
    }

    @Test
    fun `a key is only saved together with the name of its owner`() {
        store.apiKey.value = null
        val settings = SettingsViewModel(api, store, filterDefaults, historySetting)

        settings.connect("me", "wrong")
        assertEquals(R.string.key_invalid, settings.state.value.keyError)
        for (name in listOf("nobody", "@", ".")) {
            settings.connect(name, "new")
            assertEquals(R.string.username_unknown, settings.state.value.nameError)
        }
        settings.connect("other", "new")
        assertEquals(R.string.username_not_yours, settings.state.value.nameError)
        assertNull(store.apiKey.value)

        settings.connect("@me", "new")
        assertEquals("new", store.apiKey.value)
        assertEquals("me", settings.state.value.username)
        assertNull(settings.state.value.nameError)
    }

    @Test
    fun `without a key only other users' collections load`() = runTest {
        store.apiKey.value = null
        assertTrue(viewModel().state.value.collections.isEmpty())

        val other = viewModel("other")
        val theirs = other.state.value.collections.single()
        other.open(theirs)
        assertEquals("other", other.opens.first().username)
    }
}
