package pt.aguiarvieira.fram3.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Purity {
    @SerialName("sfw") SFW,
    @SerialName("sketchy") SKETCHY,
    @SerialName("nsfw") NSFW,
}

@Serializable
enum class Category {
    @SerialName("general") GENERAL,
    @SerialName("anime") ANIME,
    @SerialName("people") PEOPLE,
}

@Serializable
data class Thumbs(
    /** Cropped to 3:2. */
    val large: String,
    /** Keeps the wallpaper's own shape. */
    val original: String,
    val small: String,
)

@Serializable
data class Tag(
    val id: Long,
    val name: String,
    val purity: Purity = Purity.SFW,
    /** What kind of tag it is, such as "Nature" or "Artists". Not a [Category]. */
    val category: String? = null,
    /** Its other names, with commas between them. */
    val alias: String? = null,
)

@Serializable
data class Uploader(
    val username: String,
    val avatar: Map<String, String> = emptyMap(),
) {
    val avatarUrl: String? get() = avatar["200px"] ?: avatar.values.firstOrNull()
}

@Serializable
data class Wallpaper(
    val id: String,
    val url: String,
    val views: Long = 0,
    val favorites: Long = 0,
    val source: String = "",
    val purity: Purity,
    val category: Category,
    @SerialName("dimension_x") val width: Int,
    @SerialName("dimension_y") val height: Int,
    val resolution: String,
    @SerialName("file_size") val fileSize: Long = 0,
    @SerialName("file_type") val fileType: String = "image/jpeg",
    val colors: List<String> = emptyList(),
    val path: String,
    val thumbs: Thumbs,
    /** Only in the single wallpaper response. */
    val uploader: Uploader? = null,
    /** Only in the single wallpaper response. */
    val tags: List<Tag> = emptyList(),
) {
    val fileName: String get() = path.substringAfterLast('/')

    /** Its main colors as [SearchParams.color] takes them, most common first. */
    val searchableColors: List<String>
        get() = colors.map { it.removePrefix("#").lowercase() }.filter { it in SearchParams.COLORS }.distinct()
}

/** `meta.query` is left out: it is a string, an object or null depending on the search. */
@Serializable
data class SearchMeta(
    @SerialName("current_page") val currentPage: Int,
    @SerialName("last_page") val lastPage: Int,
    val total: Int = 0,
    val seed: String? = null,
)

@Serializable
data class SearchResponse(val data: List<Wallpaper>, val meta: SearchMeta)

/**
 * The parts of the account's settings on wallhaven.cc that the app can use. Blacklisted users are not
 * among them: Wallhaven can't leave an uploader out of a search, nor do results name the uploader.
 */
@Serializable
data class AccountSettings(
    val purity: Set<Purity> = emptySet(),
    val categories: Set<Category> = emptySet(),
    @SerialName("tag_blacklist") val tagBlacklist: List<String> = emptyList(),
)

@Serializable
data class SettingsResponse(val data: AccountSettings)

/** Named apart from Kotlin's own collections. */
@Serializable
data class WallhavenCollection(
    val id: Long,
    val label: String,
    @SerialName("public") val isPublicFlag: Int = 1,
    val count: Int = 0,
) {
    val isPublic: Boolean get() = isPublicFlag != 0
}

@Serializable
data class CollectionsResponse(val data: List<WallhavenCollection>)

@Serializable
data class WallpaperResponse(val data: Wallpaper)
