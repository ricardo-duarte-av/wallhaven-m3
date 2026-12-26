package pt.aguiarvieira.fram3

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.DataStoreFilterDefaults
import pt.aguiarvieira.fram3.data.DataStoreHistorySetting
import pt.aguiarvieira.fram3.data.EncryptedApiKeyStore
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.HistoryStore
import pt.aguiarvieira.fram3.data.HttpWallhavenApi
import pt.aguiarvieira.fram3.data.LastResultsStore
import pt.aguiarvieira.fram3.data.OpenLists
import pt.aguiarvieira.fram3.data.RoomFavorites
import pt.aguiarvieira.fram3.data.RoomHistory
import pt.aguiarvieira.fram3.data.RoomLastResults
import pt.aguiarvieira.fram3.data.RoomSearches
import pt.aguiarvieira.fram3.data.SearchesStore
import pt.aguiarvieira.fram3.data.SimilarWallpapers
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.data.WallpaperPreviews
import pt.aguiarvieira.fram3.data.fullImageLoader

class Fram3Application : Application() {
    val container by lazy { AppContainer(this) }
}

/** Everything that lives as long as the app. */
class AppContainer(context: Context) {
    private val httpClient = OkHttpClient()
    val apiKeyStore: ApiKeyStore = EncryptedApiKeyStore(context)
    val filterDefaults: FilterDefaultsStore = DataStoreFilterDefaults(context)
    val api: WallhavenApi = HttpWallhavenApi(httpClient, apiKey = { apiKeyStore.apiKey.first() })
    val similarWallpapers = SimilarWallpapers(api, filterDefaults)
    private val database = Fram3Database.open(context)
    val favorites: FavoritesStore = RoomFavorites(database.favorites())
    val searches: SearchesStore = RoomSearches(database.searches())
    val historySetting: HistorySetting = DataStoreHistorySetting(context)
    val history: HistoryStore = RoomHistory(database.history(), historySetting)
    val lastResults: LastResultsStore = RoomLastResults(database.lastResults())
    val wallpaperPreviews = WallpaperPreviews()
    val openLists = OpenLists()
    val fullImages: ImageLoader by lazy { fullImageLoader(context) }
    val wallpaperActions = WallpaperActions(context, httpClient) { fullImages.diskCache }
}
