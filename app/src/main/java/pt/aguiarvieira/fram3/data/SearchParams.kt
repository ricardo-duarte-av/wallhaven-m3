package pt.aguiarvieira.fram3.data

import kotlinx.serialization.Serializable

/** [HOT] is missing from the API documentation but works, and the website uses it. */
enum class Sorting(val value: String, val reversible: Boolean = false) {
    LATEST("date_added", reversible = true),
    HOT("hot"),
    TOPLIST("toplist"),
    RANDOM("random"),
    RELEVANCE("relevance"),
    VIEWS("views", reversible = true),
    FAVORITES("favorites", reversible = true),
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

enum class FileType(val value: String) { JPG("jpg"), PNG("png") }

/** Wallhaven finds a collection by its owner's name and its number together. */
@Serializable
data class CollectionRef(val username: String, val id: Long)

@Serializable
data class SearchParams(
    val query: String = "",
    /** The name of the tag, where [query] is a [tagQuery]. */
    val tagName: String? = null,
    /** Tags or words that results must not have. */
    val excluded: List<String> = emptyList(),
    val fileType: FileType? = null,
    val categories: Set<Category> = Category.entries.toSet(),
    val purities: Set<Purity> = setOf(Purity.SFW),
    val sorting: Sorting = Sorting.LATEST,
    val ascending: Boolean = false,
    val topRange: TopRange = TopRange.MONTH,
    /** The minimum size. Unused with [exactResolutions], which Wallhaven would ignore next to it. */
    val atLeast: String? = null,
    val exactResolutions: Set<String> = emptySet(),
    val ratios: Set<String> = emptySet(),
    val color: String? = null,
    /** Lists this collection instead of searching. Of the filters, only [purities] applies then. */
    val collection: CollectionRef? = null,
) {
    /** The parameters for `/search`. Without a key NSFW is left out, as Wallhaven would ignore it. */
    fun toQueryParameters(page: Int, seed: String?, hasKey: Boolean): Map<String, String> = buildMap {
        searchText().takeIf { it.isNotEmpty() }?.let { put("q", it) }
        put("categories", flags(Category.entries, categories))
        put("purity", flags(Purity.entries, purities.available(hasKey)))
        put("sorting", sorting.value)
        put("order", if (ascending && sorting.reversible) "asc" else "desc")
        if (sorting == Sorting.TOPLIST) put("topRange", topRange.value)
        if (exactResolutions.isNotEmpty()) {
            put("resolutions", exactResolutions.sorted().joinToString(","))
        } else {
            atLeast?.let { put("atleast", it) }
        }
        if (ratios.isNotEmpty()) put("ratios", ratios.sorted().joinToString(","))
        color?.let { put("colors", it) }
        if (sorting == Sorting.RANDOM && seed != null) put("seed", seed)
        put("page", page.toString())
    }

    /** [query] with the filters that Wallhaven takes as part of the search text. */
    private fun searchText(): String = buildList {
        // Looking for a tag that is normally left out shows it, instead of nothing at all.
        val excluded = excluded.filterNot { it.equals(tagName ?: query.trim(), ignoreCase = true) }
        // A tag's number finds nothing together with an exclusion, but its name works.
        val text = if (tagName != null && excluded.isNotEmpty()) "\"$tagName\"" else query.trim()
        if (text.isNotEmpty()) add(text)
        // Without quotes, only the first word of "pine tree" would be left out.
        excluded.forEach { add("-\"$it\"") }
        fileType?.let { add("type:${it.value}") }
    }.joinToString(" ")

    fun toCollectionParameters(page: Int, hasKey: Boolean): Map<String, String> =
        mapOf("purity" to flags(Purity.entries, purities.available(hasKey)), "page" to page.toString())

    /**
     * Searching for [text]. The first search switches from the newest to the best matches, and
     * clearing it switches back; any other sorting was the user's choice and stays.
     */
    fun searchFor(text: String): SearchParams {
        val new = text.trim()
        return copy(
            query = new,
            sorting = when {
                query.isBlank() && new.isNotEmpty() && sorting == Sorting.LATEST -> Sorting.RELEVANCE
                new.isEmpty() && sorting == Sorting.RELEVANCE -> Sorting.LATEST
                else -> sorting
            },
        )
    }

    /** Also leaves out the tags in [text]; see [plusTags]. */
    fun excluding(text: String): SearchParams = copy(excluded = excluded.plusTags(text))

    /**
     * Turns a shape on or off. Portrait and landscape each replace all others: Wallhaven ignores them
     * next to an exact shape, and together they are every shape.
     */
    fun toggleRatio(ratio: String): SearchParams = copy(
        ratios = when (ratio) {
            in ratios -> ratios - ratio
            in ORIENTATIONS -> setOf(ratio)
            else -> ratios - ORIENTATIONS + ratio
        },
    )

    /** Switches between a minimum size and exact sizes, keeping what is chosen as far as possible. */
    fun withExactResolutions(exact: Boolean): SearchParams = if (exact) {
        copy(atLeast = null, exactResolutions = exactResolutions + setOfNotNull(atLeast))
    } else {
        val smallest = exactResolutions.minByOrNull { size -> size.split('x').fold(1L) { area, side -> area * side.toLong() } }
        copy(atLeast = smallest ?: atLeast, exactResolutions = emptySet())
    }

    fun withoutSheetFilters(): SearchParams = copy(
        excluded = emptyList(),
        fileType = null,
        atLeast = null,
        exactResolutions = emptySet(),
        ratios = emptySet(),
        color = null,
    )

    /** The same search always gives the same result: sorted, and without settings that have no effect. */
    fun toSave(): SearchParams = copy(
        excluded = excluded.sorted(),
        categories = categories.sorted().toSet(),
        purities = purities.sorted().toSet(),
        ascending = ascending && sorting.reversible,
        topRange = if (sorting == Sorting.TOPLIST) topRange else TopRange.MONTH,
        exactResolutions = exactResolutions.sorted().toSet(),
        ratios = ratios.sorted().toSet(),
    )

    /** Whether a filter from the sheet is on. The others are always visible above the list. */
    val hasActiveFilters: Boolean
        get() = this != withoutSheetFilters()

    private fun <T> flags(all: List<T>, selected: Set<T>): String {
        val effective = selected.ifEmpty { all.toSet() }
        return all.joinToString("") { if (it in effective) "1" else "0" }
    }

    companion object {
        val RESOLUTIONS = listOf("1920x1080", "2560x1440", "3840x2160", "5120x2880")
        val EXACT_RESOLUTIONS = listOf(
            "1920x1080", "1920x1200", "2560x1440", "2560x1600", "3440x1440", "3840x2160", "5120x1440", "5120x2880",
        )

        val ORIENTATIONS = setOf("portrait", "landscape")

        val TALL_RATIOS = listOf("9x20", "9x19", "9x18", "9x16", "10x16")
        const val SQUARE_RATIO = "1x1"
        val WIDE_RATIOS = listOf("5x4", "4x3", "3x2", "16x10", "16x9", "21x9", "32x9", "48x9")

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
