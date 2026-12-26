package pt.aguiarvieira.fram3.data

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

enum class ApiError {
    /** The wallpaper is NSFW and there is no key. */
    ACCOUNT_NEEDED,
    KEY_REJECTED,
    NOT_FOUND,
    RATE_LIMITED,

    /** Cloudflare asked for a browser check. Seen for `like:` searches. */
    BLOCKED,
    OFFLINE,
    SERVER,
}

class ApiException(val error: ApiError, cause: Throwable? = null) : IOException(error.name, cause)

fun Throwable.toApiError(): ApiError = (this as? ApiException)?.error ?: ApiError.SERVER

interface WallhavenApi {
    suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse
    suspend fun wallpaper(id: String): Wallpaper

    /** The public collections of [username], or if null all those of the key's owner. */
    suspend fun collections(username: String?): List<WallhavenCollection>

    /** The settings of the key's owner on wallhaven.cc. */
    suspend fun settings(): AccountSettings

    /** Returns whether Wallhaven accepts [key]. Throws [ApiException] if it can't be checked. */
    suspend fun isKeyValid(key: String): Boolean

    /** The same API used with [key], for checks before it is saved. */
    fun withKey(key: String): WallhavenApi
}

class HttpWallhavenApi(
    client: OkHttpClient,
    private val apiKey: suspend () -> String?,
    private val baseUrl: HttpUrl = "https://wallhaven.cc/api/v1/".toHttpUrl(),
    private val rateLimiter: RateLimiter = RateLimiter(),
) : WallhavenApi {

    // OkHttp would repeat the API key header to whatever host a redirect names.
    private val client = client.newBuilder().followRedirects(false).build()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun search(params: SearchParams, page: Int, seed: String?): SearchResponse {
        val key = apiKey()
        val hasKey = key != null
        val url = baseUrl.newBuilder().apply {
            val collection = params.collection
            val parameters = if (collection == null) {
                addPathSegment("search")
                params.toQueryParameters(page, seed, hasKey)
            } else {
                addPathSegment("collections").addPathSegment(collection.username).addPathSegment("${collection.id}")
                params.toCollectionParameters(page, hasKey)
            }
            parameters.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()
        return decode(get(url, key))
    }

    override suspend fun collections(username: String?): List<WallhavenCollection> {
        val url = baseUrl.newBuilder().addPathSegment("collections")
            .apply { if (username != null) addPathSegment(username) }
            .build()
        return decode<CollectionsResponse>(get(url, apiKey())).data
    }

    override suspend fun wallpaper(id: String): Wallpaper {
        val url = baseUrl.newBuilder().addPathSegment("w").addPathSegment(id).build()
        return decode<WallpaperResponse>(get(url, apiKey())).data
    }

    override suspend fun settings(): AccountSettings {
        val url = baseUrl.newBuilder().addPathSegment("settings").build()
        return try {
            decode<SettingsResponse>(get(url, apiKey())).data
        } catch (e: ApiException) {
            // See isKeyValid.
            throw if (e.error == ApiError.NOT_FOUND) ApiException(ApiError.KEY_REJECTED, e) else e
        }
    }

    override suspend fun isKeyValid(key: String): Boolean {
        val url = baseUrl.newBuilder().addPathSegment("settings").build()
        return try {
            get(url, key)
            true
        } catch (e: ApiException) {
            // This endpoint answers 404 to an unknown key, not the documented 401.
            if (e.error == ApiError.KEY_REJECTED || e.error == ApiError.NOT_FOUND) false else throw e
        }
    }

    // Shares the limiter, as Wallhaven's limit covers these calls too.
    override fun withKey(key: String): WallhavenApi = HttpWallhavenApi(client, { key }, baseUrl, rateLimiter)

    private suspend fun get(url: HttpUrl, key: String?): String {
        rateLimiter.acquire()
        val request = Request.Builder().url(url).header("Accept", "application/json")
            .apply { if (key != null) header("X-API-Key", key) }
            .build()
        return runInterruptible(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        response.body.string()
                    } else {
                        throw ApiException(
                            when (response.code) {
                                401 -> if (key == null) ApiError.ACCOUNT_NEEDED else ApiError.KEY_REJECTED
                                403 -> ApiError.BLOCKED
                                404 -> ApiError.NOT_FOUND
                                429 -> ApiError.RATE_LIMITED
                                else -> ApiError.SERVER
                            },
                        )
                    }
                }
            } catch (e: ApiException) {
                throw e
            } catch (e: IOException) {
                throw ApiException(ApiError.OFFLINE, e)
            }
        }
    }

    private inline fun <reified T> decode(body: String): T = try {
        json.decodeFromString<T>(body)
    } catch (e: SerializationException) {
        throw ApiException(ApiError.SERVER, e)
    }
}

/** Waits instead of going over Wallhaven's limit of 45 calls a minute. */
class RateLimiter(
    private val maxCalls: Int = 45,
    private val windowMillis: Long = 60_000,
    private val now: () -> Long = { TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) },
) {
    private val mutex = Mutex()
    private val calls = ArrayDeque<Long>()

    suspend fun acquire() = mutex.withLock {
        prune()
        while (calls.size >= maxCalls) {
            delay((calls.first() + windowMillis - now()).coerceAtLeast(1))
            prune()
        }
        calls.addLast(now())
    }

    private fun prune() {
        while (calls.isNotEmpty() && now() - calls.first() >= windowMillis) calls.removeFirst()
    }
}
