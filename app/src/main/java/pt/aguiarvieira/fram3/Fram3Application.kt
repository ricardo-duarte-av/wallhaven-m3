package pt.aguiarvieira.fram3

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import pt.aguiarvieira.fram3.data.AgeStore
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.AppSettingsStore
import pt.aguiarvieira.fram3.data.AutoWallpaper
import pt.aguiarvieira.fram3.data.AutoWallpaperSchedule
import pt.aguiarvieira.fram3.data.AutoWallpaperStore
import pt.aguiarvieira.fram3.data.Blocking
import pt.aguiarvieira.fram3.data.BlocksStore
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.DataStoreAge
import pt.aguiarvieira.fram3.data.DataStoreAppSettings
import pt.aguiarvieira.fram3.data.DataStoreAutoWallpaper
import pt.aguiarvieira.fram3.data.DataStoreFilterDefaults
import pt.aguiarvieira.fram3.data.DataStoreHistorySetting
import pt.aguiarvieira.fram3.data.EncryptedApiKeyStore
import pt.aguiarvieira.fram3.data.FavoritesStore
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.Fram3Database
import pt.aguiarvieira.fram3.data.HistorySetting
import pt.aguiarvieira.fram3.data.HistoryStore
import pt.aguiarvieira.fram3.data.HttpWallhavenApi
import pt.aguiarvieira.fram3.data.ImageCaches
import pt.aguiarvieira.fram3.data.LastResultsStore
import pt.aguiarvieira.fram3.data.OpenLists
import pt.aguiarvieira.fram3.data.RoomBlocks
import pt.aguiarvieira.fram3.data.RoomFavorites
import pt.aguiarvieira.fram3.data.RoomHistory
import pt.aguiarvieira.fram3.data.RoomLastResults
import pt.aguiarvieira.fram3.data.RoomSearches
import pt.aguiarvieira.fram3.data.RoomSubscriptions
import pt.aguiarvieira.fram3.data.SearchesStore
import pt.aguiarvieira.fram3.data.SimilarWallpapers
import pt.aguiarvieira.fram3.data.SubscriptionSchedule
import pt.aguiarvieira.fram3.data.SubscriptionsStore
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.data.WallpaperPreviews
import pt.aguiarvieira.fram3.data.WorkAutoWallpaperSchedule
import pt.aguiarvieira.fram3.data.WorkSubscriptionSchedule
import pt.aguiarvieira.fram3.data.fullImageLoader

class Fram3Application : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    val container by lazy { AppContainer(this) }

    // Starts WorkManager when it is first needed instead of with every start of the app.
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context).diskCache { container.imageCaches.thumbnails }.build()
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
    val subscriptions: SubscriptionsStore = RoomSubscriptions(database.subscriptions(), api, apiKeyStore.apiKey)
    val subscriptionSchedule: SubscriptionSchedule = WorkSubscriptionSchedule(context)
    val blocks: BlocksStore = RoomBlocks(database.blocks(), api)
    val blocking = Blocking(blocks, subscriptions, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    val age: AgeStore = DataStoreAge(context)
    val historySetting: HistorySetting = DataStoreHistorySetting(context)
    val history: HistoryStore = RoomHistory(database.history(), historySetting)
    val lastResults: LastResultsStore = RoomLastResults(database.lastResults())
    val wallpaperPreviews = WallpaperPreviews()
    val openLists = OpenLists()
    val appSettings: AppSettingsStore = DataStoreAppSettings(context)
    val imageCaches = ImageCaches(context) { runBlocking { appSettings.settings.first().cacheMegabytes * 1_000_000L } }
    val fullImages: ImageLoader by lazy { fullImageLoader(SingletonImageLoader.get(context), imageCaches.fullImages) }
    val dataSaver = DataSaver(
        on = { appSettings.settings.first().dataSaver },
        metered = { context.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered },
        cached = { address ->
            fullImages.memoryCache?.get(MemoryCache.Key(address)) != null ||
                imageCaches.fullImages.openSnapshot(address)?.use { true } == true
        },
    )
    val wallpaperActions = WallpaperActions(context, httpClient) { fullImages.diskCache }
    val autoWallpaperStore: AutoWallpaperStore = DataStoreAutoWallpaper(context)
    val autoWallpaperSchedule: AutoWallpaperSchedule = WorkAutoWallpaperSchedule(context)
    val autoWallpaper = AutoWallpaper(
        store = autoWallpaperStore,
        api = api,
        apiKey = apiKeyStore.apiKey,
        favorites = favorites,
        filterDefaults = filterDefaults,
        // How it is usually held, not how it is held right now.
        isPortrait = { context.resources.configuration.smallestScreenWidthDp < 600 },
        hiddenIds = blocks.hiddenIds,
    ) { wallpaper, target -> wallpaperActions.setAsWallpaper(wallpaper, target) }
}
