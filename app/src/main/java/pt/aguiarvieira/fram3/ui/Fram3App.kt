package pt.aguiarvieira.fram3.ui

import androidx.annotation.StringRes
import androidx.compose.animation.SharedTransitionLayout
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
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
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
import pt.aguiarvieira.fram3.ui.account.AccountScreen
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.LocalSharedTransitionScope
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.detail.DetailScreen
import pt.aguiarvieira.fram3.ui.feed.FeedMode
import pt.aguiarvieira.fram3.ui.feed.FeedScreen
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper

@Serializable data object ExploreRoute
@Serializable data object SearchRoute
@Serializable data object AccountRoute

/** Results for a tapped tag. */
@Serializable data class ResultsRoute(val query: String, val title: String)
@Serializable data class ProfileRoute(val username: String, val avatarUrl: String?)

/** [origin] is the list the wallpaper was tapped in; see [wallpaperKey]. */
@Serializable data class DetailRoute(val id: String, val origin: String)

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
        val openWallpaper: OpenWallpaper = { wallpaper, origin ->
            container.wallpaperPreviews.put(wallpaper)
            navController.navigate(DetailRoute(wallpaper.id, origin))
        }
        val openAccount = { navController.openTopLevel(TopLevel.ACCOUNT) }
        val goBack: () -> Unit = { navController.popBackStack() }
        val transitions = rememberScreenTransitions()

        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavHost(
                    navController = navController,
                    startDestination = ExploreRoute,
                    enterTransition = transitions.enter,
                    exitTransition = transitions.exit,
                    popEnterTransition = transitions.popEnter,
                    popExitTransition = transitions.popExit,
                ) {
                    screen<ExploreRoute> {
                        FeedScreen(container, FeedMode.Explore, SearchParams(), openWallpaper, openAccount)
                    }
                    screen<SearchRoute> {
                        FeedScreen(container, FeedMode.Search, SearchParams(), openWallpaper, openAccount)
                    }
                    screen<ResultsRoute> { entry ->
                        val route = entry.toRoute<ResultsRoute>()
                        FeedScreen(
                            container = container,
                            mode = FeedMode.Results(route.title, goBack),
                            initialParams = SearchParams(query = route.query),
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                        )
                    }
                    screen<ProfileRoute> { entry ->
                        val route = entry.toRoute<ProfileRoute>()
                        FeedScreen(
                            container = container,
                            mode = FeedMode.Profile(route.username, route.avatarUrl, goBack),
                            initialParams = SearchParams(query = SearchParams.userQuery(route.username)),
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                        )
                    }
                    screen<DetailRoute> { entry ->
                        val route = entry.toRoute<DetailRoute>()
                        DetailScreen(
                            container = container,
                            wallpaperId = route.id,
                            origin = route.origin,
                            onBack = goBack,
                            onOpenTag = {
                                navController.navigate(ResultsRoute(SearchParams.tagQuery(it.id), it.name))
                            },
                            onOpenProfile = { navController.navigate(ProfileRoute(it.username, it.avatarUrl)) },
                            onOpenAccount = openAccount,
                        )
                    }
                    screen<AccountRoute> { AccountScreen(container) }
                }
            }
        }
    }
}

/** A destination whose images can move to and from other screens. */
private inline fun <reified T : Any> NavGraphBuilder.screen(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) = composable<T> { entry ->
    CompositionLocalProvider(LocalScreenVisibilityScope provides this) { content(entry) }
}

/** Bottom bar on phones, navigation rail on wider windows, neither on inner screens. */
@Composable
fun Fram3Shell(selected: TopLevel?, onSelect: (TopLevel) -> Unit, content: @Composable () -> Unit) {
    val type = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfoV2())
    val visible = selected != null
    val state = rememberNavigationSuiteScaffoldState(
        if (visible) NavigationSuiteScaffoldValue.Visible else NavigationSuiteScaffoldValue.Hidden,
    )
    // Slides away instead of vanishing, so screens don't jump while an image is moving.
    LaunchedEffect(visible) { if (visible) state.show() else state.hide() }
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
        state = state,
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
