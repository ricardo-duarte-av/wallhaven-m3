package pt.aguiarvieira.fram3

import android.app.Application
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.SerializationException
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Favorite
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.HttpWallhavenApi
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.RoomFavorites
import pt.aguiarvieira.fram3.data.RoomSubscriptions
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.Tag
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.favorites.FavoritesViewModel

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class FavoritesTest {
    private val database =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Fram3Database::class.java).build()
    private var time = 0L
    private val favorites = RoomFavorites(database.favorites()) { time++ }

    private fun wallpaper(id: String, host: String = "wallhaven.cc") = Wallpaper(
        id = id, url = "https://$host/w/$id", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
        resolution = "1x1", path = "https://w.wallhaven.cc/full/a/wallhaven-$id.jpg",
        thumbs = Thumbs("https://th.wallhaven.cc/l", "https://th.wallhaven.cc/o", "https://th.wallhaven.cc/s"),
        tags = listOf(Tag(1, "nature")),
    )

    @After
    fun tearDown() = database.close()

    @Test
    fun `favorites are kept whole, newest first`() = runTest {
        favorites.toggle(wallpaper("a"))
        favorites.toggle(wallpaper("b"))
        assertEquals(listOf(wallpaper("b"), wallpaper("a")), favorites.all.first())
        assertEquals(setOf("a", "b"), favorites.ids.first())
    }

    @Test
    fun `toggling again removes only that one`() = runTest {
        favorites.toggle(wallpaper("a"))
        favorites.toggle(wallpaper("b"))
        favorites.toggle(wallpaper("a"))
        assertEquals(setOf("b"), favorites.ids.first())
    }

    @Test
    fun `the viewer keeps a wallpaper that stops being a favorite, the list doesn't`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val stored = MutableStateFlow(listOf(wallpaper("a"), wallpaper("b")))
            val store = object : FavoritesStore {
                override val all = stored
                override val ids = stored.map { list -> list.map { it.id }.toSet() }
                override suspend fun toggle(wallpaper: Wallpaper) = Unit
                override suspend fun export(subscriptions: List<Subscription>) = ""
                override suspend fun import(file: String) = 0
            }
            val viewModel = FavoritesViewModel(store, RoomSubscriptions(database.subscriptions(), HttpWallhavenApi(OkHttpClient(), { null }), flowOf(null)))
            val opened = viewModel.list.snapshot()
            stored.value = listOf(wallpaper("b"))
            assertEquals(listOf("a", "b"), flowOf(opened.first()).asSnapshot().map { it.id })
            assertEquals(listOf("b"), flowOf(viewModel.list.pages.value).asSnapshot().map { it.id })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `an import brings back what was exported and keeps what is there`() = runTest {
        favorites.toggle(wallpaper("a"))
        favorites.toggle(wallpaper("b"))
        val file = favorites.export(emptyList())
        favorites.toggle(wallpaper("a"))
        favorites.toggle(wallpaper("c"))

        assertEquals(1, favorites.import(file))
        assertEquals(listOf("c", "b", "a"), favorites.all.first().map { it.id })
        assertEquals(0, favorites.import(file))
    }

    @Test
    fun `an import skips wallpapers that aren't from Wallhaven`() = runTest {
        favorites.toggle(wallpaper("a"))
        favorites.toggle(wallpaper("b", host = "wallhaven.cc.example.com"))
        favorites.toggle(wallpaper("c").copy(path = "https://w.wallhaven.cc/full/.."))
        val file = favorites.export(emptyList())
        listOf("a", "b", "c").forEach { database.favorites().delete(it) }

        assertEquals(1, favorites.import(file))
        assertEquals(setOf("a"), favorites.ids.first())
    }

    @Test
    fun `other files are refused`() = runTest {
        val files = listOf(
            "not json",
            "[]",
            """{"format":"other","version":1,"favorites":[]}""",
            """{"format":"fram3-favorites","version":2,"favorites":[]}""",
        )
        files.forEach { file ->
            val refused = try {
                favorites.import(file)
                false
            } catch (_: SerializationException) {
                true
            }
            assertTrue(file, refused)
        }
    }

    @Test
    fun `an unreadable entry doesn't hide the others`() = runTest {
        favorites.toggle(wallpaper("a"))
        database.favorites().insert(Favorite("broken", "{}", 99))
        assertEquals(listOf("a"), favorites.all.first().map { it.id })
    }
}
