package pt.aguiarvieira.fram3.data

import androidx.paging.PagingSource
import androidx.paging.PagingState

class SearchPagingSource(
    private val api: WallhavenApi,
    private val searchParams: SearchParams,
) : PagingSource<Int, Wallpaper>() {

    private var seed: String? = null

    // New uploads push older ones onto the next page, and the grid needs unique keys.
    private val seenIds = mutableSetOf<String>()

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Wallpaper> {
        val page = params.key ?: 1
        return try {
            val response = api.search(searchParams, page, seed)
            seed = response.meta.seed ?: seed
            LoadResult.Page(
                data = response.data.filter { seenIds.add(it.id) },
                prevKey = null,
                nextKey = (page + 1).takeIf { it <= response.meta.lastPage && response.data.isNotEmpty() },
            )
        } catch (e: ApiException) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Wallpaper>): Int? = null
}
