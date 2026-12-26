package pt.aguiarvieira.fram3.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.ui.account.AccountScreen
import pt.aguiarvieira.fram3.ui.detail.DetailScreen
import pt.aguiarvieira.fram3.ui.feed.FeedMode
import pt.aguiarvieira.fram3.ui.feed.FeedScreen

@Serializable data object ExploreRoute
@Serializable data object SearchRoute
@Serializable data object AccountRoute

/** Results for a tapped tag or uploader. */
@Serializable data class ResultsRoute(val query: String, val title: String)
@Serializable data class DetailRoute(val id: String)

enum class TopLevel(val route: Any, val icon: ImageVector, @get:StringRes val label: Int) {
    EXPLORE(ExploreRoute, Icons.Rounded.Explore, R.string.tab_explore),
    SEARCH(SearchRoute, Icons.Rounded.Search, R.string.tab_search),
    ACCOUNT(AccountRoute, Icons.Rounded.AccountCircle, R.string.tab_account),
}

@Composable
fun Fram3App(container: AppContainer) {
    val navController = rememberNavController()
    val destination = navController.currentBackStackEntryAsState().value?.destination
    // Null before the first destination is known: treat it as Explore so the bar doesn't jump in.
    val selected = if (destination == null) {
        TopLevel.EXPLORE
    } else {
        TopLevel.entries.find { destination.hasRoute(it.route::class) }
    }

    Fram3Shell(selected = selected, onSelect = navController::openTopLevel) {
        val openWallpaper = { id: String -> navController.navigate(DetailRoute(id)) }
        val openAccount = { navController.openTopLevel(TopLevel.ACCOUNT) }

        NavHost(navController, startDestination = ExploreRoute) {
            composable<ExploreRoute> {
                FeedScreen(container, FeedMode.Explore, SearchParams(sorting = Sorting.HOT), openWallpaper, openAccount)
            }
            composable<SearchRoute> {
                FeedScreen(container, FeedMode.Search, SearchParams(), openWallpaper, openAccount)
            }
            composable<ResultsRoute> { entry ->
                val route = entry.toRoute<ResultsRoute>()
                FeedScreen(
                    container = container,
                    mode = FeedMode.Results(route.title, onBack = { navController.popBackStack() }),
                    initialParams = SearchParams(query = route.query),
                    onOpenWallpaper = openWallpaper,
                    onOpenAccount = openAccount,
                )
            }
            composable<DetailRoute> { entry ->
                DetailScreen(
                    container = container,
                    wallpaperId = entry.toRoute<DetailRoute>().id,
                    onBack = { navController.popBackStack() },
                    onOpenQuery = { query, title -> navController.navigate(ResultsRoute(query, title)) },
                    onOpenAccount = openAccount,
                )
            }
            composable<AccountRoute> { AccountScreen(container) }
        }
    }
}

/** Bottom bar on phones, navigation rail on wider windows, neither on inner screens. */
@Composable
fun Fram3Shell(selected: TopLevel?, onSelect: (TopLevel) -> Unit, content: @Composable () -> Unit) {
    val type = if (selected == null) {
        NavigationSuiteType.None
    } else {
        NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfoV2())
    }
    NavigationSuiteScaffold(
        navigationItems = {
            TopLevel.entries.forEach { item ->
                NavigationSuiteItem(
                    selected = item == selected,
                    onClick = { onSelect(item) },
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(stringResource(item.label)) },
                    navigationSuiteType = type,
                )
            }
        },
        navigationSuiteType = type,
        content = content,
    )
}

private fun NavHostController.openTopLevel(item: TopLevel) {
    navigate(item.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
