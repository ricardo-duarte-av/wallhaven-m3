package pt.aguiarvieira.fram3

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.RoomHistory
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Wallpaper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class HistoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Fram3Database::class.java).build()
    private val setting = object : HistorySetting {
        override val on = MutableStateFlow(true)
        override suspend fun save(on: Boolean) {
            this.on.value = on
        }
    }
    private var time = 0L
    private val history = RoomHistory(database.history(), setting) { time++ }

    private fun wallpaper(id: String) = Wallpaper(
        id = id, url = "", purity = Purity.SFW, category = Category.GENERAL, width = 1, height = 1,
        resolution = "1x1", path = "", thumbs = Thumbs("", "", ""),
    )

    private suspend fun ids() = history.all.first().map { it.id }

    @After
    fun tearDown() = database.close()

    @Test
    fun `viewing again moves a wallpaper to the top`() = runTest {
        listOf("a", "b", "a").forEach { history.add(wallpaper(it)) }
        assertEquals(listOf("a", "b"), ids())
        assertEquals(2, history.count.first())
    }

    @Test
    fun `turned off, nothing is added and nothing is lost`() = runTest {
        history.add(wallpaper("a"))
        setting.save(false)
        history.add(wallpaper("b"))
        assertEquals(listOf("a"), ids())
        history.clear()
        assertEquals(emptyList<String>(), ids())
    }

    @Test
    fun `only the last viewed are kept`() = runTest {
        repeat(RoomHistory.LIMIT + 3) { history.add(wallpaper("w$it")) }
        val ids = ids()
        assertEquals(RoomHistory.LIMIT, ids.size)
        assertEquals("w${RoomHistory.LIMIT + 2}", ids.first())
    }
}
