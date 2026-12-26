package pt.aguiarvieira.fram3

import android.app.Application
import android.content.Context
import coil3.SingletonImageLoader
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import pt.aguiarvieira.fram3.data.ApiKeyStore
import pt.aguiarvieira.fram3.data.DataStoreFilterDefaults
import pt.aguiarvieira.fram3.data.EncryptedApiKeyStore
import pt.aguiarvieira.fram3.data.FilterDefaultsStore
import pt.aguiarvieira.fram3.data.HttpWallhavenApi
import pt.aguiarvieira.fram3.data.WallhavenApi
import pt.aguiarvieira.fram3.data.WallpaperActions
import pt.aguiarvieira.fram3.data.WallpaperPreviews

class Fram3Application : Application() {
    val container by lazy { AppContainer(this) }
}

/** Everything that lives as long as the app. */
class AppContainer(context: Context) {
    private val httpClient = OkHttpClient()
    val apiKeyStore: ApiKeyStore = EncryptedApiKeyStore(context)
    val filterDefaults: FilterDefaultsStore = DataStoreFilterDefaults(context)
    val api: WallhavenApi = HttpWallhavenApi(httpClient, apiKey = { apiKeyStore.apiKey.first() })
    val wallpaperPreviews = WallpaperPreviews()
    val wallpaperActions = WallpaperActions(context, httpClient) { SingletonImageLoader.get(context).diskCache }
}
