package pt.aguiarvieira.fram3.data

import androidx.paging.PagingSource
import androidx.paging.PagingState

class SearchPagingSource(
    private val api: WallhavenApi,
    private val searchParams: SearchParams,
    /** Where to keep the results for when there is no connection, if anywhere. */
    private val copy: ResultsCopy? = null,
) : PagingSource<Int, Wallpaper>() {

    private var seed: String? = null

    // New uploads push older ones onto the next page, and the grid needs unique keys.
    private val seenIds = mutableSetOf<String>()
    private val loaded = mutableListOf<Wallpaper>()

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Wallpaper> {
        val page = params.key ?: 1
        return try {
            val response = api.search(searchParams, page, seed)
            seed = response.meta.seed ?: seed
            val new = response.data.filter { seenIds.add(it.id) }
            if (page <= PAGES_TO_KEEP) {
                loaded += new
                copy?.save(loaded.toList())
            }
            LoadResult.Page(
                data = new,
                prevKey = null,
                nextKey = (page + 1).takeIf { it <= response.meta.lastPage && response.data.isNotEmpty() },
            )
        } catch (e: ApiException) {
            val kept = if (page == 1 && e.error == ApiError.OFFLINE) copy?.find() else null
            if (kept != null) LoadResult.Page(kept, prevKey = null, nextKey = null) else LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Wallpaper>): Int? = null

    private companion object {
        const val PAGES_TO_KEEP = 5
    }
}
