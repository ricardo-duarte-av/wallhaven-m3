package pt.aguiarvieira.fram3.ui

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.SubscriptionKind
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.ui.auto.AutoWallpaperScreen
import pt.aguiarvieira.fram3.ui.collections.CollectionsScreen
import pt.aguiarvieira.fram3.ui.common.HideNsfwInRecents
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.LocalNsfwOnScreen
import pt.aguiarvieira.fram3.ui.common.LocalScreenVisibilityScope
import pt.aguiarvieira.fram3.ui.common.LocalSharedTransitionScope
import pt.aguiarvieira.fram3.ui.common.NsfwOnScreen
import pt.aguiarvieira.fram3.ui.common.wallpaperKey
import pt.aguiarvieira.fram3.ui.crop.CropScreen
import pt.aguiarvieira.fram3.ui.detail.DetailScreen
import pt.aguiarvieira.fram3.ui.favorites.FavoritesScreen
import pt.aguiarvieira.fram3.ui.feed.FeedMode
import pt.aguiarvieira.fram3.ui.feed.FeedScreen
import pt.aguiarvieira.fram3.ui.feed.LocalFavoriteIds
import pt.aguiarvieira.fram3.ui.feed.OpenWallpaper
import pt.aguiarvieira.fram3.ui.feed.SearchScreen
import pt.aguiarvieira.fram3.ui.history.HISTORY_ORIGIN
import pt.aguiarvieira.fram3.ui.history.HistoryScreen
import pt.aguiarvieira.fram3.ui.profile.AvatarScreen
import pt.aguiarvieira.fram3.ui.settings.SettingsPage
import pt.aguiarvieira.fram3.ui.settings.SettingsPageScreen
import pt.aguiarvieira.fram3.ui.settings.SettingsScreen
import pt.aguiarvieira.fram3.ui.subscriptions.SubscriptionsScreen
import pt.aguiarvieira.fram3.ui.viewer.ViewerScreen

@Serializable data object ExploreRoute
@Serializable data object SearchRoute
@Serializable data object CollectionsRoute
@Serializable data object SettingsRoute

/** [page] is the name of a [SettingsPage]. */
@Serializable data class SettingsPageRoute(val page: String)
@Serializable data object FavoritesRoute
@Serializable data object HistoryRoute
@Serializable data object SubscriptionsRoute

/** The list behind a subscription. [subscription] is a [Subscription] as JSON. */
@Serializable data class SubscriptionRoute(val subscription: String)
@Serializable data object AutoWallpaperRoute

/**
 * The wallpapers with a tapped tag. [purity] and [category] are those of the wallpaper it was tapped on, as
 * enum names: navigation looks enum classes up by name, which breaks in minified builds.
 */
@Serializable data class TagRoute(
    val id: Long,
    val name: String,
    val purity: String,
    val category: String,
    val tagCategory: String? = null,
    val alias: String? = null,
)

/** See [TagRoute] for [purity] and [category]. */
@Serializable data class ProfileRoute(
    val username: String,
    val avatarUrl: String?,
    val purity: String,
    val category: String,
)

/** Wallpapers with a color, written without "#". See [TagRoute] for [purity] and [category]. */
@Serializable data class ColorRoute(val color: String, val purity: String, val category: String)
@Serializable data class UserCollectionsRoute(val username: String)

/** [own] is whether it belongs to the user of the app. */
@Serializable data class CollectionRoute(val username: String, val id: Long, val label: String, val own: Boolean)
@Serializable data class AvatarRoute(val username: String, val url: String)

/** [origin] is the list the wallpaper was tapped in; see [wallpaperKey]. */
@Serializable data class DetailRoute(val id: String, val origin: String)

/** See [DetailRoute]. */
@Serializable data class ViewerRoute(val id: String, val origin: String)

/** Choosing the part of a wallpaper to set. [quarterTurns] is how far it is turned clockwise at first. */
@Serializable data class CropRoute(val id: String, val quarterTurns: Int)

/** The origin of a wallpaper opened from a link, which is in no list. */
private const val LINK_ORIGIN = "link"

/** Saved with a [DetailRoute]: the wallpaper last swiped to in the viewer opened from it. */
private const val SHOWN = "shown"

enum class TopLevel(val route: Any, val icon: ImageVector, @get:StringRes val label: Int) {
    EXPLORE(ExploreRoute, Icons.Rounded.Explore, R.string.tab_explore),
    SEARCH(SearchRoute, Icons.Rounded.Search, R.string.tab_search),
    COLLECTIONS(CollectionsRoute, Icons.Rounded.Collections, R.string.tab_collections),
    SETTINGS(SettingsRoute, Icons.Rounded.Settings, R.string.tab_settings),
}

/**
 * [linkedWallpaper] is the ID in the link that opened the app, if one did. The app then starts at its
 * details, and going back from there returns to where the link was. [openSubscriptions] emits when the
 * user taps a notification.
 */
@Composable
fun Fram3App(
    container: AppContainer,
    linkedWallpaper: String? = null,
    openSubscriptions: Flow<Unit> = emptyFlow(),
) {
    val favoriteIds by container.favorites.ids.collectAsStateWithLifecycle(emptySet())
    val nsfwOnScreen = remember { NsfwOnScreen() }
    LaunchedEffect(Unit) { container.blocks.refresh() }
    HideNsfwInRecents(LocalAppSettings.current.hideNsfwInRecents, nsfwOnScreen)
    val navController = rememberNavController()
    val activity = LocalActivity.current
    val destination = navController.currentBackStackEntryAsState().value?.destination
    // Null before the first destination is known: treat it as Explore so the bar doesn't jump in.
    val selected = if (destination == null) {
        TopLevel.EXPLORE.takeIf { linkedWallpaper == null }
    } else {
        TopLevel.entries.find { destination.hasRoute(it.route::class) }
    }

    Fram3Shell(selected = selected, onSelect = navController::openTopLevel) {
        val scope = rememberCoroutineScope()
        val addToHistory: OpenWallpaper = { wallpaper, origin ->
            if (origin != HISTORY_ORIGIN) scope.launch { container.history.add(wallpaper) }
        }
        val openWallpaper: OpenWallpaper = { wallpaper, origin ->
            addToHistory(wallpaper, origin)
            container.wallpaperPreviews.put(wallpaper)
            navController.navigate(DetailRoute(wallpaper.id, origin))
        }
        val openCrop = { wallpaper: Wallpaper, quarterTurns: Int ->
            container.wallpaperPreviews.put(wallpaper)
            navController.navigate(CropRoute(wallpaper.id, quarterTurns))
        }
        val openSettings = { page: SettingsPage -> navController.navigate(SettingsPageRoute(page.name)) }
        // On top of where the user is, so going back returns there.
        val openAccount = { openSettings(SettingsPage.ACCOUNT) }
        val explore = { navController.openTopLevel(TopLevel.EXPLORE) }
        val goBack: () -> Unit = {
            when {
                navController.previousBackStackEntry != null -> navController.popBackStack()
                linkedWallpaper != null -> activity?.finish()
            }
        }
        val transitions = rememberScreenTransitions()

        SharedTransitionLayout {
            CompositionLocalProvider(
                LocalSharedTransitionScope provides this,
                LocalNsfwOnScreen provides nsfwOnScreen,
                LocalFavoriteIds provides favoriteIds,
            ) {
                NavHost(
                    navController = navController,
                    startDestination = linkedWallpaper?.let { DetailRoute(it, LINK_ORIGIN) } ?: ExploreRoute,
                    enterTransition = transitions.enter,
                    exitTransition = transitions.exit,
                    popEnterTransition = transitions.popEnter,
                    popExitTransition = transitions.popExit,
                    predictivePopEnterTransition = transitions.predictivePopEnter,
                    predictivePopExitTransition = transitions.predictivePopExit,
                ) {
                    screen<ExploreRoute> {
                        FeedScreen(container, FeedMode.Explore, SearchParams(), openWallpaper, openAccount)
                    }
                    screen<SearchRoute> { SearchScreen(container, openWallpaper, openAccount) }
                    screen<TagRoute> { entry ->
                        val route = entry.toRoute<TagRoute>()
                        FeedScreen(
                            container = container,
                            mode = FeedMode.Tag(route.name, route.tagCategory, route.alias, goBack),
                            initialParams = SearchParams(query = SearchParams.tagQuery(route.id), tagName = route.name),
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                            alsoShow = alsoShow(route.purity, route.category),
                        )
                    }
                    screen<ColorRoute> { entry ->
                        val route = entry.toRoute<ColorRoute>()
                        FeedScreen(
                            container = container,
                            mode = FeedMode.Color(goBack),
                            initialParams = SearchParams(color = route.color),
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                            alsoShow = alsoShow(route.purity, route.category),
                        )
                    }
                    screen<ProfileRoute> { entry ->
                        val route = entry.toRoute<ProfileRoute>()
                        FeedScreen(
                            container = container,
                            mode = FeedMode.Profile(
                                username = route.username,
                                avatarUrl = route.avatarUrl,
                                onBack = goBack,
                                onOpenAvatar = {
                                    route.avatarUrl?.let { navController.navigate(AvatarRoute(route.username, it)) }
                                },
                                onOpenCollections = { navController.navigate(UserCollectionsRoute(route.username)) },
                            ),
                            initialParams = SearchParams(query = SearchParams.userQuery(route.username)),
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                            alsoShow = alsoShow(route.purity, route.category),
                        )
                    }
                    screen<DetailRoute> { entry ->
                        val route = entry.toRoute<DetailRoute>()
                        val shown by remember(entry) { entry.savedStateHandle.getStateFlow(SHOWN, route.id) }
                            .collectAsStateWithLifecycle()
                        DetailScreen(
                            container = container,
                            wallpaperId = shown,
                            origin = route.origin,
                            onBack = goBack,
                            // From a list it was added when tapped; from a link only its ID was known then.
                            onLoaded = { if (route.origin == LINK_ORIGIN) addToHistory(it, LINK_ORIGIN) },
                            onOpenViewer = { wallpaper ->
                                container.wallpaperPreviews.put(wallpaper)
                                navController.navigate(ViewerRoute(wallpaper.id, route.origin))
                            },
                            onSetWallpaper = { openCrop(it, 0) },
                            onOpenColor = { wallpaper, color ->
                                navController.navigate(
                                    ColorRoute(color, wallpaper.purity.name, wallpaper.category.name),
                                )
                            },
                            onOpenTag = { wallpaper, tag ->
                                navController.navigate(
                                    TagRoute(
                                        id = tag.id,
                                        name = tag.name,
                                        purity = wallpaper.purity.name,
                                        category = wallpaper.category.name,
                                        tagCategory = tag.category,
                                        alias = tag.alias,
                                    ),
                                )
                            },
                            onOpenProfile = { wallpaper, uploader ->
                                navController.navigate(
                                    ProfileRoute(
                                        username = uploader.username,
                                        avatarUrl = uploader.avatarUrl,
                                        purity = wallpaper.purity.name,
                                        category = wallpaper.category.name,
                                    ),
                                )
                            },
                            onOpenAccount = openAccount,
                            onOpenWallpaper = openWallpaper,
                        )
                    }
                    screen<ViewerRoute> { entry ->
                        val route = entry.toRoute<ViewerRoute>()
                        // By name, as the previous entry is the viewer itself on the way back from cropping.
                        val details = remember(entry) { navController.getBackStackEntry<DetailRoute>() }
                        ViewerScreen(
                            container = container,
                            wallpaperId = route.id,
                            origin = route.origin,
                            onShow = { wallpaper ->
                                addToHistory(wallpaper, route.origin)
                                // The details already know more about the wallpaper they opened.
                                if (container.wallpaperPreviews[wallpaper.id] == null) {
                                    container.wallpaperPreviews.put(wallpaper)
                                }
                                details.savedStateHandle[SHOWN] = wallpaper.id
                            },
                            onCrop = openCrop,
                            onBack = goBack,
                        )
                    }
                    screen<CropRoute> { entry ->
                        val route = entry.toRoute<CropRoute>()
                        CropScreen(container, route.id, route.quarterTurns, goBack)
                    }
                    screen<AvatarRoute> { entry ->
                        val route = entry.toRoute<AvatarRoute>()
                        AvatarScreen(route.username, route.url, goBack)
                    }
                    screen<CollectionsRoute> {
                        CollectionsScreen(
                            container = container,
                            username = null,
                            onOpenFavorites = { navController.navigate(FavoritesRoute) },
                            onOpenSubscriptions = { navController.navigate(SubscriptionsRoute) },
                            onOpenHistory = { navController.navigate(HistoryRoute) },
                            onOpen = { (username, collection) ->
                                navController.navigate(
                                    CollectionRoute(username, collection.id, collection.label, own = true),
                                )
                            },
                            onOpenUser = { navController.navigate(UserCollectionsRoute(it)) },
                            onOpenAccount = openAccount,
                            onBack = goBack,
                        )
                    }
                    screen<FavoritesRoute> {
                        CompositionLocalProvider(LocalFavoriteIds provides emptySet()) {
                            FavoritesScreen(container, openWallpaper, explore, goBack)
                        }
                    }
                    screen<SubscriptionsRoute> {
                        SubscriptionsScreen(
                            container = container,
                            onOpenWallpaper = openWallpaper,
                            onOpenSubscription = {
                                navController.navigate(SubscriptionRoute(Json.encodeToString(it)))
                            },
                            onOpenSettings = { openSettings(SettingsPage.NOTIFICATIONS) },
                            onBack = goBack,
                        )
                    }
                    screen<SubscriptionRoute> { entry ->
                        val subscription = remember(entry) {
                            Json.decodeFromString<Subscription>(entry.toRoute<SubscriptionRoute>().subscription)
                        }
                        FeedScreen(
                            container = container,
                            mode = when (subscription.kind) {
                                SubscriptionKind.USER -> FeedMode.Profile(
                                    username = subscription.title,
                                    avatarUrl = subscription.avatarUrl,
                                    onBack = goBack,
                                    onOpenAvatar = {
                                        subscription.avatarUrl?.let {
                                            navController.navigate(AvatarRoute(subscription.title, it))
                                        }
                                    },
                                    onOpenCollections = {
                                        navController.navigate(UserCollectionsRoute(subscription.title))
                                    },
                                )
                                SubscriptionKind.TAG -> FeedMode.Tag(subscription.title, null, null, goBack)
                                SubscriptionKind.COLLECTION -> FeedMode.Collection(subscription.title, goBack)
                                SubscriptionKind.SEARCH -> FeedMode.Results(subscription.title, goBack)
                            },
                            initialParams = subscription.params,
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                            fixed = true,
                        )
                    }
                    screen<HistoryRoute> { HistoryScreen(container, openWallpaper, explore, goBack) }
                    screen<UserCollectionsRoute> { entry ->
                        CollectionsScreen(
                            container = container,
                            username = entry.toRoute<UserCollectionsRoute>().username,
                            onOpenFavorites = {},
                            onOpenSubscriptions = {},
                            onOpenHistory = {},
                            onOpen = { (username, collection) ->
                                navController.navigate(
                                    CollectionRoute(username, collection.id, collection.label, own = false),
                                )
                            },
                            onOpenUser = {},
                            onOpenAccount = openAccount,
                            onBack = goBack,
                        )
                    }
                    screen<CollectionRoute> { entry ->
                        val route = entry.toRoute<CollectionRoute>()
                        FeedScreen(
                            container = container,
                            mode = FeedMode.Collection(route.label, goBack, route.own),
                            initialParams = SearchParams(collection = CollectionRef(route.username, route.id)),
                            onOpenWallpaper = openWallpaper,
                            onOpenAccount = openAccount,
                            // Everything the user has collected themselves, whatever the default filters.
                            alsoShow = if (route.own) FilterDefaults(Purity.entries.toSet(), emptySet()) else null,
                        )
                    }
                    screen<SettingsRoute> {
                        SettingsScreen(container, openSettings) { navController.navigate(AutoWallpaperRoute) }
                    }
                    screen<SettingsPageRoute> { entry ->
                        val page = SettingsPage.valueOf(entry.toRoute<SettingsPageRoute>().page)
                        SettingsPageScreen(container, page, openAccount, goBack)
                    }
                    screen<AutoWallpaperRoute> {
                        AutoWallpaperScreen(container, openWallpaper, openAccount, goBack)
                    }
                }
                // After the screens, which have to be known before one can open.
                LaunchedEffect(openSubscriptions) {
                    openSubscriptions.collect {
                        navController.openTopLevel(TopLevel.COLLECTIONS)
                        navController.navigate(SubscriptionsRoute) { launchSingleTop = true }
                    }
                }
            }
        }
    }
}

private fun alsoShow(purity: String, category: String) =
    FilterDefaults(setOf(Purity.valueOf(purity)), setOf(Category.valueOf(category)))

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
                    label = { ShellLabel(item.label) },
                    navigationSuiteType = type,
                )
            }
        },
        navigationSuiteType = type,
        state = state,
        content = content,
    )
}

/** Grows with the text size only as far as four fit next to each other. */
@Composable
private fun ShellLabel(@StringRes label: Int) {
    val density = LocalDensity.current
    val limited = Density(density.density, density.fontScale.coerceAtMost(1.3f))
    CompositionLocalProvider(LocalDensity provides limited) {
        Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun NavHostController.openTopLevel(item: TopLevel) {
    navigate(item.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
