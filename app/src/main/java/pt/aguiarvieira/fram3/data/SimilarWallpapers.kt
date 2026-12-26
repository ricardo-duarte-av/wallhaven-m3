package pt.aguiarvieira.fram3.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/**
 * Finds wallpapers that share tags with another. Wallhaven's own search for this, `like:`, only works
 * in a browser. All words of a search must match, so all tags together would find nothing else:
 * instead this searches for each pair of the three most specific tags.
 */
class SimilarWallpapers(private val api: WallhavenApi, private val filterDefaults: FilterDefaultsStore) {

    /** Best matches first. Takes up to four requests, and throws [ApiException] like any other. */
    suspend fun to(wallpaper: Wallpaper): List<Wallpaper> {
        val defaults = filterDefaults.defaults.first()
        val excluded = defaults.excluded.map { it.lowercase() }.toSet()
        val tags = wallpaper.tags.filter { it.name.lowercase() !in excluded }
        if (tags.isEmpty()) return emptyList()

        val filters = SearchParams(
            excluded = defaults.excluded,
            categories = defaults.categories + wallpaper.category,
            purities = defaults.purities + wallpaper.purity,
            sorting = Sorting.RELEVANCE,
        )
        // Common tags such as "nature" came first on Wallhaven, so a high number means a specific one.
        val specific = tags.sortedByDescending { it.id }.take(3).map { it.name }
        val pairs = specific.flatMapIndexed { index, tag -> specific.drop(index + 1).map { listOf(tag, it) } }
        val lists = search(filters, pairs.ifEmpty { listOf(specific) })
        val best = rank(lists, wallpaper.id)
        if (best.size >= ENOUGH || pairs.isEmpty()) return best

        // The first tag is usually the subject.
        return (best + rank(search(filters, listOf(listOf(tags.first().name))), wallpaper.id)).distinctBy { it.id }
    }

    private suspend fun search(filters: SearchParams, tagLists: List<List<String>>) = coroutineScope {
        tagLists.map { tags ->
            val query = tags.joinToString(" ") { "+\"${it.replace("\"", "")}\"" }
            async { api.search(filters.copy(query = query), page = 1, seed = null).data }
        }.awaitAll()
    }

    /** Those in several lists first, then those near the top of theirs. */
    private fun rank(lists: List<List<Wallpaper>>, except: String): List<Wallpaper> = lists
        .flatMap { it.withIndex() }
        .filter { it.value.id != except }
        .groupBy { it.value.id }
        .values
        .sortedWith(compareByDescending<List<IndexedValue<Wallpaper>>> { it.size }.thenBy { found -> found.minOf { it.index } })
        .map { it.first().value }

    private companion object {
        const val ENOUGH = 6
    }
}
