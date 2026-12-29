package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** [minWidth] is the least a column of a wallpaper list measures, in dp. On most phones: 3, 2 and 1 columns. */
enum class GridSize(val minWidth: Int) { SMALL(100), MEDIUM(160), LARGE(240) }

/** [PHONE] is light or dark as the phone is. */
enum class ThemeMode { PHONE, LIGHT, DARK }

/** How the app looks and what it uses, as opposed to what it shows. */
@Serializable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.PHONE,
    /** A black background in the dark theme. */
    val pureBlack: Boolean = false,
    /** The colors Android makes from the phone's wallpaper, where it does, instead of Fram3's own. */
    val phoneColors: Boolean = true,
    /** An open wallpaper gives its own colors to the screens about it. */
    val imageColors: Boolean = true,
    val gridSize: GridSize = GridSize.MEDIUM,
    /** Asks before loading full images on mobile data. */
    val dataSaver: Boolean = false,
    /** The most that images kept to show again may take up. */
    val cacheMegabytes: Int = 500,
    /** Blanks the app among the recent ones while something NSFW is on screen. */
    val hideNsfwInRecents: Boolean = false,
    /** Looks for new wallpapers in the subscriptions in the background, and tells about them. */
    val notifyNews: Boolean = false,
    val newsEveryHours: Int = 24,
    val newsOnlyWifi: Boolean = true,
    /** The user has confirmed once that they want to see Sketchy wallpapers. */
    val sketchyConfirmed: Boolean = false,
    /**
     * The addresses that were not chosen to open in the app when the user dismissed the notice about
     * them. It comes back if another one is missing.
     */
    val linksNoticeDismissed: Set<String> = emptySet(),
)

interface AppSettingsStore {
    val settings: Flow<AppSettings>
    suspend fun save(settings: AppSettings)
}

class DataStoreAppSettings(context: Context) : AppSettingsStore {
    private val dataStore = context.applicationContext.settingsDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override val settings: Flow<AppSettings> = dataStore.data
        .map { it[SETTINGS] }
        .distinctUntilChanged()
        .map { stored ->
            try {
                stored?.let { json.decodeFromString<AppSettings>(it) } ?: AppSettings()
            } catch (_: SerializationException) {
                AppSettings()
            }
        }

    override suspend fun save(settings: AppSettings) {
        dataStore.edit { it[SETTINGS] = json.encodeToString(settings) }
    }

    private companion object {
        val SETTINGS = stringPreferencesKey("app_settings")
    }
}
