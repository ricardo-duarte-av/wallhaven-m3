package pt.aguiarvieira.fram3.data

import kotlinx.serialization.Serializable

/** [HOT] is missing from the API documentation but works, and the website uses it. */
enum class Sorting(val value: String) {
    LATEST("date_added"),
    HOT("hot"),
    TOPLIST("toplist"),
    RANDOM("random"),
    RELEVANCE("relevance"),
    VIEWS("views"),
    FAVORITES("favorites"),
}

enum class TopRange(val value: String) {
    DAY("1d"),
    THREE_DAYS("3d"),
    WEEK("1w"),
    MONTH("1M"),
    THREE_MONTHS("3M"),
    SIX_MONTHS("6M"),
    YEAR("1y"),
}

@Serializable
data class SearchParams(
    val query: String = "",
    val categories: Set<Category> = Category.entries.toSet(),
    val purities: Set<Purity> = setOf(Purity.SFW),
    val sorting: Sorting = Sorting.LATEST,
    val ascending: Boolean = false,
    val topRange: TopRange = TopRange.MONTH,
    val atLeast: String? = null,
    val ratios: Set<String> = emptySet(),
    val color: String? = null,
) {
    /** The parameters for `/search`. Without a key NSFW is left out, as Wallhaven would ignore it. */
    fun toQueryParameters(page: Int, seed: String?, hasKey: Boolean): Map<String, String> = buildMap {
        if (query.isNotBlank()) put("q", query.trim())
        put("categories", flags(Category.entries, categories))
        val allowed = if (hasKey) purities else purities - Purity.NSFW
        put("purity", flags(Purity.entries, allowed.ifEmpty { setOf(Purity.SFW) }))
        put("sorting", sorting.value)
        put("order", if (ascending) "asc" else "desc")
        if (sorting == Sorting.TOPLIST) put("topRange", topRange.value)
        atLeast?.let { put("atleast", it) }
        if (ratios.isNotEmpty()) put("ratios", ratios.sorted().joinToString(","))
        color?.let { put("colors", it) }
        if (sorting == Sorting.RANDOM && seed != null) put("seed", seed)
        put("page", page.toString())
    }

    /** How many settings differ from the defaults, not counting the query and sorting. */
    val activeFilterCount: Int
        get() {
            val default = SearchParams()
            return listOf(
                categories != default.categories,
                purities != default.purities,
                atLeast != null,
                ratios.isNotEmpty(),
                color != null,
            ).count { it }
        }

    private fun <T> flags(all: List<T>, selected: Set<T>): String {
        val effective = selected.ifEmpty { all.toSet() }
        return all.joinToString("") { if (it in effective) "1" else "0" }
    }

    companion object {
        val RESOLUTIONS = listOf("1920x1080", "2560x1440", "3840x2160", "5120x2880")

        /** The palette the API accepts. */
        val COLORS = listOf(
            "660000", "990000", "cc0000", "cc3333", "ea4c88", "993399", "663399", "333399", "0066cc", "0099cc",
            "66cccc", "77cc33", "669900", "336600", "666600", "999900", "cccc33", "ffff00", "ffcc33", "ff9900",
            "ff6600", "cc6633", "996633", "663300", "000000", "999999", "cccccc", "ffffff", "424153",
        )

        fun tagQuery(tagId: Long) = "id:$tagId"
        fun userQuery(username: String) = "@$username"
    }
}
