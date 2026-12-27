package pt.aguiarvieira.fram3.data

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/**
 * Finds wallpapers that share tags with another. Wallhaven's own search for this, `like:`, only works
 * in a browser. All words of a search must match, so all tags together would find nothing else:
 * instead this starts with each pair of the three most specific tags, and goes on with less.
 */
class SimilarWallpapers(private val api: WallhavenApi, private val filterDefaults: FilterDefaultsStore) {

    /** Best matches first. The first page takes up to four requests, and later ones usually one. */
    fun pages(wallpaper: Wallpaper): PagingSource<Int, Wallpaper> = Pages(wallpaper)

    private class Search(val params: SearchParams, val page: Int = 1)

    private inner class Pages(private val wallpaper: Wallpaper) : PagingSource<Int, Wallpaper>() {
        private val seen = mutableSetOf(wallpaper.id)

        /** What to search for next, best first. Only changes after a request that worked, so any can be tried again. */
        private val queue = ArrayDeque<Search>()

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Wallpaper> = try {
            var found = if (params.key == null) start() else emptyList()
            var requests = 0
            // Later searches mostly find the same ones again; a page with nothing new helps nobody.
            while (found.isEmpty() && queue.isNotEmpty() && requests++ < MAX_REQUESTS) found = next()
            LoadResult.Page(found, prevKey = null, nextKey = ((params.key ?: 1) + 1).takeIf { queue.isNotEmpty() })
        } catch (e: ApiException) {
            LoadResult.Error(e)
        }

        override fun getRefreshKey(state: PagingState<Int, Wallpaper>): Int? = null

        private suspend fun start(): List<Wallpaper> {
            queue.clear()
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
            fun searchFor(tags: List<String>) =
                Search(filters.copy(query = tags.joinToString(" ") { "+\"${it.replace("\"", "")}\"" }))

            // Common tags such as "nature" came first on Wallhaven, so a high number means a specific one.
            val bySpecificity = tags.sortedByDescending { it.id }.map { it.name }
            val specific = bySpecificity.take(3)
            val pairs = specific.flatMapIndexed { index, tag -> specific.drop(index + 1).map { searchFor(listOf(tag, it)) } }
            // The first tag is usually the subject.
            val single = (listOf(tags.first().name) + bySpecificity).distinct().map { searchFor(listOf(it)) }

            val responses = coroutineScope {
                pairs.map { async { api.search(it.params, it.page, seed = null) } }.awaitAll()
            }
            val best = rank(responses.map { it.data })
            val more = if (best.size < ENOUGH) api.search(single.first().params, page = 1, seed = null) else null

            pairs.zip(responses).forEach { (search, response) -> search.after(response)?.let(queue::add) }
            if (more == null) queue.add(single.first()) else single.first().after(more)?.let(queue::add)
            queue.addAll(single.drop(1))
            return (best + more?.data.orEmpty()).filter { seen.add(it.id) }
        }

        private suspend fun next(): List<Wallpaper> {
            val search = queue.first()
            val response = api.search(search.params, search.page, seed = null)
            queue.removeFirst()
            search.after(response)?.let(queue::addFirst)
            return response.data.filter { seen.add(it.id) }
        }

        private fun Search.after(response: SearchResponse): Search? =
            if (page < response.meta.lastPage && response.data.isNotEmpty()) Search(params, page + 1) else null
    }

    /** Those in several lists first, then those near the top of theirs. */
    private fun rank(lists: List<List<Wallpaper>>): List<Wallpaper> = lists
        .flatMap { it.withIndex() }
        .groupBy { it.value.id }
        .values
        .sortedWith(compareByDescending<List<IndexedValue<Wallpaper>>> { it.size }.thenBy { found -> found.minOf { it.index } })
        .map { it.first().value }

    private companion object {
        const val ENOUGH = 6
        const val MAX_REQUESTS = 3
    }
}
