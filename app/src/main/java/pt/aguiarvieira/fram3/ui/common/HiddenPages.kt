package pt.aguiarvieira.fram3.ui.common

import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pt.aguiarvieira.fram3.data.Wallpaper

/**
 * Keeps the pages, leaving out the wallpapers in [hiddenIds] as soon as they are added there. Pages are
 * cached before that so that nothing is requested again, and after it so that a grid has its
 * wallpapers in the first frame when the user comes back to it.
 */
fun Flow<PagingData<Wallpaper>>.cachedWithout(
    hiddenIds: Flow<Set<String>>,
    scope: CoroutineScope,
): Flow<PagingData<Wallpaper>> = cachedIn(scope)
    .combine(hiddenIds) { pages, hidden ->
        if (hidden.isEmpty()) pages else pages.filter { it.id !in hidden }
    }
    .cachedIn(scope)
