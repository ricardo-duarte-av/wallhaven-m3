package pt.aguiarvieira.fram3.ui.common

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pt.aguiarvieira.fram3.data.Wallpaper

/** Wallpapers kept on this device, in the form that the grid and the viewer take. */
class LocalList(source: Flow<List<Wallpaper>>, scope: CoroutineScope) {
    private val wallpapers: StateFlow<List<Wallpaper>?> = source.stateIn(scope, SharingStarted.Eagerly, null)

    // A state flow, so the grid is there in the first frame when an image moves back into it.
    val pages: StateFlow<PagingData<Wallpaper>> = wallpapers
        .map(::page)
        .stateIn(scope, SharingStarted.Eagerly, page(null))

    /**
     * The list as it is now, for the viewer. It must not follow later changes: a wallpaper taken out
     * of the favorites while it is on screen would be pulled away, without a way to put it back.
     */
    fun snapshot(): Flow<PagingData<Wallpaper>> = fixedPages(wallpapers.value)
}

/** A list that doesn't change, for the viewer. */
fun fixedPages(wallpapers: List<Wallpaper>?): Flow<PagingData<Wallpaper>> = MutableStateFlow(page(wallpapers))

/** Null means that the list is still being read. */
private fun page(wallpapers: List<Wallpaper>?): PagingData<Wallpaper> {
    val idle = LoadState.NotLoading(endOfPaginationReached = true)
    val refresh = if (wallpapers == null) LoadState.Loading else idle
    return PagingData.from(wallpapers.orEmpty(), LoadStates(refresh = refresh, prepend = idle, append = idle))
}
