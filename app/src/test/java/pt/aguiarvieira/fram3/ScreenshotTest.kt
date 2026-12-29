package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.annotation.StringRes
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.aguiarvieira.fram3.data.AgeState
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.AutoSettings
import pt.aguiarvieira.fram3.data.AutoSource
import pt.aguiarvieira.fram3.data.AutoStatus
import pt.aguiarvieira.fram3.data.BlockedUser
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.FileType
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.GridSize
import pt.aguiarvieira.fram3.data.LinkHandling
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Subscription
import pt.aguiarvieira.fram3.data.SubscriptionState
import pt.aguiarvieira.fram3.data.Tag
import pt.aguiarvieira.fram3.data.ThemeMode
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Uploader
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.data.Wallpaper
import pt.aguiarvieira.fram3.data.appLanguages
import pt.aguiarvieira.fram3.ui.Fram3Shell
import pt.aguiarvieira.fram3.ui.TopLevel
import pt.aguiarvieira.fram3.ui.auto.AutoWallpaperContent
import pt.aguiarvieira.fram3.ui.auto.AutoWallpaperState
import pt.aguiarvieira.fram3.ui.collections.CollectionsContent
import pt.aguiarvieira.fram3.ui.collections.CollectionsState
import pt.aguiarvieira.fram3.ui.common.LocalAppSettings
import pt.aguiarvieira.fram3.ui.common.SkeletonGrid
import pt.aguiarvieira.fram3.ui.crop.CropContent
import pt.aguiarvieira.fram3.ui.crop.wallpaperScreenSize
import pt.aguiarvieira.fram3.ui.detail.DetailContent
import pt.aguiarvieira.fram3.ui.detail.DetailState
import pt.aguiarvieira.fram3.ui.favorites.FavoritesContent
import pt.aguiarvieira.fram3.ui.feed.FeedContent
import pt.aguiarvieira.fram3.ui.feed.FeedMode
import pt.aguiarvieira.fram3.ui.feed.LocalFavoriteIds
import pt.aguiarvieira.fram3.ui.feed.exploreSortings
import pt.aguiarvieira.fram3.ui.filter.FilterContent
import pt.aguiarvieira.fram3.ui.history.HistoryContent
import pt.aguiarvieira.fram3.ui.profile.AvatarScreen
import pt.aguiarvieira.fram3.ui.settings.AccountPage
import pt.aguiarvieira.fram3.ui.settings.AppearancePage
import pt.aguiarvieira.fram3.ui.settings.BlockedPage
import pt.aguiarvieira.fram3.ui.settings.DefaultFiltersPage
import pt.aguiarvieira.fram3.ui.settings.LanguagePage
import pt.aguiarvieira.fram3.ui.settings.NotificationsPage
import pt.aguiarvieira.fram3.ui.settings.PrivacyPage
import pt.aguiarvieira.fram3.ui.settings.SettingsContent
import pt.aguiarvieira.fram3.ui.settings.SettingsState
import pt.aguiarvieira.fram3.ui.settings.StoragePage
import pt.aguiarvieira.fram3.ui.subscriptions.SubscriptionsContent
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme
import pt.aguiarvieira.fram3.ui.theme.ImageTheme
import pt.aguiarvieira.fram3.ui.theme.seedIn
import pt.aguiarvieira.fram3.ui.viewer.ViewerContent
import pt.aguiarvieira.fram3.ui.viewer.rememberViewerPages

/**
 * Renders the real screens with made-up data into app/build/screenshots/<device>/, and runs Google's
 * accessibility checks on each: contrast, touch targets, and names for everything that can be tapped.
 *
 * Every new screen or notable state gets a test here, in the same change that adds it.
 * Artwork is generated, so store images contain nobody's wallpaper.
 *
 * The screens in Portuguese, with large text and from right to left go to app/build/screen-checks/:
 * they are for finding what doesn't fit and are not published.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
@OptIn(DelicateCoilApi::class, ExperimentalRoborazziApi::class)
class ScreenshotTest(private val device: String, private val qualifiers: String, private val fontScale: Float) {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(RuntimeEnvironment.getApplication())
                .components {
                    add(
                        Interceptor { chain ->
                            if (chain.request.data.toString().startsWith("slow/")) awaitCancellation()
                            if (chain.request.data == "broken") throw IOException("No connection")
                            // As if already in memory: anything else fades in and is captured blank.
                            SuccessResult(
                                artwork(chain.request.data.toString()).asImage(),
                                chain.request,
                                DataSource.MEMORY_CACHE,
                            )
                        },
                    )
                }
                .build(),
        )
    }

    @After
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun explore() = capture("01_explore", dark = false) { Feed(FeedMode.Explore, SearchParams()) }

    @Test
    fun exploreScrolled() = capture(
        "40_explore_scrolled",
        dark = false,
        before = {
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        },
    ) { Feed(FeedMode.Explore, SearchParams()) }

    @Test
    fun exploreOffline() = capture("30_offline", dark = false) {
        val savedAt = System.currentTimeMillis() - 3 * 60 * 60 * 1000
        Feed(FeedMode.Explore, SearchParams(), offline = mapOf(exploreSortings.first() to savedAt))
    }

    @Test
    fun detail() = capture("02_detail", dark = true, floatingToolbar = true) { Detail(DetailState.Loaded(wallpapers[4])) }

    @Test
    fun search() = capture("03_search", dark = false) {
        val params = SearchParams(query = "mountains", sorting = Sorting.TOPLIST, ratios = setOf("portrait"))
        Feed(FeedMode.Search(saved = listOf(params)), params)
    }

    @Test
    fun pastSearches() {
        val saved = listOf(
            SearchParams(query = "mountains", sorting = Sorting.TOPLIST, ratios = setOf("portrait")),
            SearchParams(
                query = "city night",
                excluded = listOf("cars"),
                categories = setOf(Category.GENERAL),
                sorting = Sorting.FAVORITES,
                atLeast = "3840x2160",
            ),
            SearchParams(sorting = Sorting.RANDOM, color = "663399"),
        )
        val recent = listOf("forest", "minimalism", "@demo_user", "northern lights")
        capture("26_past_searches", dark = false, before = { compose.onNode(hasSetTextAction()).performClick() }) {
            Feed(FeedMode.Search(recent, saved, isSubscribed = { it == saved[1] }), SearchParams())
        }
    }

    @Test
    fun filters() = capture("04_filters", dark = false) {
        FilterContent(SearchParams(ratios = setOf("portrait"), color = "663399"), "1080x2400", onApply = {})
    }

    @Test
    fun filtersExact() = capture("21_filters_exact", dark = true) {
        val params = SearchParams(
            excluded = listOf("anime", "pine tree"),
            fileType = FileType.PNG,
            exactResolutions = setOf("1080x2400", "3840x2160"),
        )
        FilterContent(params, "1080x2400", onApply = {})
    }

    @Test
    fun exploreLinksMissing() = capture("62_links_missing", dark = false) {
        Feed(FeedMode.Explore, SearchParams(), missingLinks = true)
    }

    @Test
    fun exploreDark() = capture("05_explore_dark", dark = true) {
        Feed(FeedMode.Explore, SearchParams(purities = setOf(Purity.SFW, Purity.SKETCHY)), tab = 2)
    }

    /** As on a phone where the user has not chosen any address yet. */
    private val noLinks = LinkHandling(allowed = true, chosen = emptySet(), missing = setOf("wallhaven.cc", "w.wallhaven.cc"))

    @Composable
    private fun Settings(state: SettingsState, opensLinks: LinkHandling = noLinks) =
        Fram3Shell(TopLevel.SETTINGS, {}) { SettingsContent(state, opensLinks, language = null, {}, {}, {}) }

    @Composable
    private fun Account(state: SettingsState, age: AgeState = AgeState.NOT_ASKED) =
        Fram3Shell(null, {}) { AccountPage(state, age, {}, { _, _ -> }, {}, {}, {}) }

    @Test
    fun settings() = capture("06_settings", dark = false) { Settings(SettingsState()) }

    @Test
    fun settingsLinksMissing() = capture(
        "63_settings_links_missing",
        dark = true,
        // The entry is near the end of the page.
        before = {
            compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.links_partial)).performScrollTo()
        },
    ) {
        Settings(SettingsState(), LinkHandling(allowed = true, chosen = setOf("wallhaven.cc"), missing = setOf("w.wallhaven.cc")))
    }

    @Test
    fun settingsConnected() = capture("19_settings_connected", dark = true) {
        Settings(SettingsState(hasKey = true, username = "demo_user"))
    }

    @Test
    fun account() = capture("43_account", dark = false) { Account(SettingsState()) }

    @Test
    fun accountNameMissing() = capture("20_account_name_missing", dark = false) { Account(SettingsState(hasKey = true)) }

    private val autoState = AutoWallpaperState(
        settings = AutoSettings(on = true, everyHours = 6),
        status = AutoStatus(wallpapers[0], changedAt = System.currentTimeMillis() - 2 * 60 * 60 * 1000),
        hasKey = true,
        searches = listOf(AutoSource.Search(SearchParams(query = "misty forest", sorting = Sorting.TOPLIST))),
        collections = listOf(AutoSource.Collection(CollectionRef("demo_user", 1), "Mountains")),
    )

    @Test
    fun autoWallpaper() = capture("31_auto_wallpaper", dark = false) { AutoWallpaper(autoState) }

    @Test
    fun autoWallpaperOptions() = capture(
        "32_auto_wallpaper_options",
        dark = true,
        before = {
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> scroll(0f, 10_000f) }
        },
    ) { AutoWallpaper(autoState) }

    @Composable
    private fun AutoWallpaper(state: AutoWallpaperState) =
        Fram3Shell(null, {}) { AutoWallpaperContent(state, {}, {}, {}, {}, {}) }

    @Test
    fun defaultFilters() = capture("22_default_filters", dark = false) {
        val defaults = FilterDefaults(setOf(Purity.SFW, Purity.SKETCHY), excluded = listOf("cars", "pine tree"))
        val state = SettingsState(hasKey = true, defaults = defaults)
        Fram3Shell(null, {}) { DefaultFiltersPage(state, {}, {}, {}, {}) }
    }

    @Test
    fun privacy() = capture("34_privacy", dark = false) { Fram3Shell(null, {}) { PrivacyPage(true, {}, {}, {}) } }

    @Test
    fun appearance() = capture("35_appearance", dark = true) { Fram3Shell(null, {}) { AppearancePage({}, {}) } }

    @Test
    fun pureBlack() = capture("44_pure_black", dark = true, pureBlack = true) {
        CompositionLocalProvider(LocalAppSettings provides AppSettings(theme = ThemeMode.DARK, pureBlack = true)) {
            Settings(SettingsState(hasKey = true, username = "demo_user"))
        }
    }

    @Test
    fun storage() = capture("39_storage", dark = true) {
        Fram3Shell(null, {}) { StoragePage(cacheSize = 184_000_000, {}, {}, {}) }
    }

    @Test
    fun smallThumbnails() = capture("36_small_thumbnails", dark = false) {
        CompositionLocalProvider(LocalAppSettings provides AppSettings(gridSize = GridSize.SMALL)) {
            Feed(FeedMode.Explore, SearchParams())
        }
    }

    private val mobileData = DataSaver(on = { true }, metered = { true }, cached = { false })

    /** Whether to ask is found out on another thread. */
    private fun awaitLoadButton() {
        val label = RuntimeEnvironment.getApplication().getString(R.string.full_image_load).substringBefore('%')
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(label, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun detailDataSaver() = capture("37_data_saver", dark = false, before = ::awaitLoadButton, floatingToolbar = true) {
        Detail(DetailState.Loaded(wallpapers[4]), mobileData)
    }

    @Test
    fun viewerDataSaver() = capture("38_viewer_data_saver", dark = true, before = ::awaitLoadButton) { Viewer(wallpapers[3], mobileData) }

    @Test
    fun accountNeeded() = capture("07_account_needed", dark = false) {
        Detail(DetailState.Failed(ApiError.ACCOUNT_NEEDED))
    }

    private val uploaderPage =
        FeedMode.Profile("demo_user", "art/avatar", onBack = {}, onOpenAvatar = {}, onOpenCollections = {})

    @Test
    fun profile() = capture("08_profile", dark = false) {
        Feed(uploaderPage, SearchParams(query = "@demo_user"), subscribed = true)
    }

    @Test
    fun tag() = capture("23_tag", dark = true) {
        val alias = "mount, mountain, mountain peak, mountain range, mountainscape, mountainside, peaks, summit"
        Feed(FeedMode.Tag("mountains", "Nature", alias, onBack = {}), SearchParams(query = "id:328", tagName = "mountains"), subscribed = false)
    }

    @Test
    fun color() = capture("42_color", dark = false) {
        Feed(FeedMode.Color(onBack = {}), SearchParams(color = "663399"))
    }

    @Test
    fun detailStillLoading() = capture("09_detail_loading", dark = false, floatingToolbar = true) {
        Detail(DetailState.Loaded(wallpapers[1].copy(uploader = null, tags = emptyList()), complete = false))
    }

    @Test
    fun similar() = capture(
        "29_similar",
        dark = false,
        floatingToolbar = true,
        before = {
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .performTouchInput { swipeUp() }
        },
    ) { Detail(DetailState.Loaded(wallpapers[3])) }

    @Test
    fun profilePicture() = capture("11_profile_picture", dark = true) {
        AvatarScreen("demo_user", "art/avatar", onBack = {})
    }

    @Test
    fun viewer() = capture("12_viewer", dark = true) { Viewer(wallpapers[if ("phone" in device) 0 else 3]) }

    @Test
    fun viewerDownloading() = capture("13_viewer_downloading", dark = true) {
        Viewer(wallpapers[if ("phone" in device) 0 else 3].copy(path = "slow/image"))
    }

    // A landscape wallpaper on the phone and an upright one on the tablet, so there is a part to choose.
    @Test
    fun crop() = capture("33_crop", dark = false) { Crop(wallpapers[if ("phone" in device) 1 else 0]) }

    @Composable
    private fun Crop(wallpaper: Wallpaper) {
        InColorsOf(wallpaper) {
            CropContent(
                wallpaper = wallpaper,
                fullImages = SingletonImageLoader.get(LocalContext.current),
                screen = wallpaperScreenSize(),
                quarterTurns = 0,
                applying = false,
                snackbar = remember { SnackbarHostState() },
                onSet = { _, _ -> },
                onBack = {},
            )
    }
    }

    @Test
    fun detailTall() = capture("41_detail_tall", dark = false, floatingToolbar = true) { Detail(DetailState.Loaded(wallpapers[0])) }

    @Test
    fun detailDownloading() = capture("14_detail_downloading", dark = false, floatingToolbar = true) {
        Detail(DetailState.Loaded(wallpapers[4].copy(path = "slow/image")))
    }

    @Test
    fun detailDownloadFailed() = capture("15_detail_download_failed", dark = false, floatingToolbar = true) {
        Detail(DetailState.Loaded(wallpapers[4].copy(path = "broken")))
    }

    @Test
    fun collections() = capture("16_collections", dark = false) {
        val names = listOf("Default", "Mountains", "Minimal", "For the tablet")
        val collections = names.mapIndexed { index, name ->
            WallhavenCollection(index.toLong(), name, isPublicFlag = index % 2, count = 12 + 31 * index)
        }
        Collections(CollectionsState(hasKey = true, loading = false, collections = collections))
    }

    @Test
    fun collectionsGuest() = capture("17_collections_guest", dark = false) {
        Collections(CollectionsState(loading = false))
    }

    @Test
    fun collection() = capture("18_collection", dark = true) {
        Feed(FeedMode.Collection("Mountains", onBack = {}), SearchParams(purities = Purity.entries.toSet()), hasKey = true, subscribed = true)
    }

    @Test
    fun favorites() = capture("24_favorites", dark = false) { Favorites(wallpapers.drop(3)) }

    @Test
    fun favoritesEmpty() = capture("25_favorites_empty", dark = false) { Favorites(emptyList()) }

    private val subscriptions = listOf(
        SubscriptionState(Subscription.user("demo_user", "art/avatar", SearchParams(query = "@demo_user")), fresh = 4),
        SubscriptionState(Subscription.collection("Minimal", SearchParams(collection = CollectionRef("somebody", 1))), fresh = 3),
        SubscriptionState(Subscription.tag("mountains", SearchParams(query = "id:328", tagName = "mountains"))),
        SubscriptionState(Subscription.search(SearchParams(query = "city night", ratios = setOf("portrait")))),
        SubscriptionState(Subscription.collection("Old", SearchParams(collection = CollectionRef("somebody", 2))), gone = true),
    )

    @Composable
    private fun Subscriptions(subscriptions: List<SubscriptionState>, news: List<Wallpaper>, tab: Int = 0) {
        val items = pages(news)
        Fram3Shell(null, {}) {
            SubscriptionsContent(
                subscriptions = subscriptions,
                news = items,
                checking = false,
                onCheck = {},
                onOpenWallpaper = {},
                onOpenSubscription = {},
                onUnsubscribe = {},
                onMarkAllSeen = {},
                onOpenSettings = {},
                snackbar = remember { SnackbarHostState() },
                onBack = {},
                firstTab = tab,
            )
        }
    }

    @Test
    fun news() = capture("45_new_wallpapers", dark = false) { Subscriptions(subscriptions, wallpapers.drop(5)) }

    @Test
    fun subscriptions() = capture("46_subscriptions", dark = true) {
        Subscriptions(subscriptions, wallpapers.take(7), tab = 1)
    }

    @Test
    fun subscriptionsEmpty() = capture("47_subscriptions_empty", dark = false) { Subscriptions(emptyList(), emptyList()) }

    @Test
    fun newsEmpty() = capture("48_nothing_new", dark = true) { Subscriptions(subscriptions, emptyList()) }

    @Test
    fun results() = capture("49_subscribed_search", dark = false) {
        Feed(FeedMode.Results("city night", onBack = {}), SearchParams(query = "city night"), subscribed = true)
    }

    @Test
    fun notifications() = capture("50_notifications", dark = false) {
        CompositionLocalProvider(LocalAppSettings provides AppSettings(notifyNews = true)) {
            Fram3Shell(null, {}) { NotificationsPage(blocked = false, {}, {}, {}, {}) }
        }
    }

    @Test
    fun notificationsBlocked() = capture("51_notifications_blocked", dark = true) {
        Fram3Shell(null, {}) { NotificationsPage(blocked = true, {}, {}, {}, {}) }
    }

    @Test
    fun language() = capture("52_language", dark = false) {
        val languages = LocalContext.current.appLanguages()
        Fram3Shell(null, {}) { LanguagePage(languages, chosen = languages.last(), {}, {}) }
    }

    @Test
    fun history() = capture("27_history", dark = true) {
        val items = pages(wallpapers.drop(8))
        Fram3Shell(null, {}) { HistoryContent(items, on = true, onOpenWallpaper = {}, onTurnOn = {}, onExplore = {}, onClear = {}, onBack = {}) }
    }

    @Test
    fun historyOff() = capture("28_history_off", dark = false) {
        val items = pages(emptyList())
        Fram3Shell(null, {}) { HistoryContent(items, on = false, onOpenWallpaper = {}, onTurnOn = {}, onExplore = {}, onClear = {}, onBack = {}) }
    }

    @Test
    fun age() = capture(
        "53_age",
        dark = false,
        dialog = true,
        before = {
            compose.onAllNodes(hasSetTextAction())[0].performTextInput("demo_user")
            compose.onAllNodes(hasSetTextAction())[1].performTextInput("key")
            compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.connect)).performScrollTo().performClick()
        },
    ) { Account(SettingsState()) }

    @Test
    fun tooYoung() = capture("54_too_young", dark = true) { Account(SettingsState(), AgeState.TOO_YOUNG) }

    /** Opens the menu at the top and picks what has [text]. */
    private fun pickFromMenu(@StringRes text: Int, vararg names: Any) {
        val app = RuntimeEnvironment.getApplication()
        compose.onNodeWithContentDescription(app.getString(R.string.more)).performClick()
        compose.onNodeWithText(app.getString(text, *names)).performClick()
    }

    @Test
    fun report() = capture(
        "55_report",
        dark = false,
        dialog = true,
        before = {
            pickFromMenu(R.string.report_wallpaper)
            compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.report_wrong_rating))
                .performScrollTo().performClick()
        },
    ) { Detail(DetailState.Loaded(wallpapers[4]), favorite = false) }

    @Test
    fun blockUploader() = capture(
        "56_block",
        dark = true,
        dialog = true,
        before = { pickFromMenu(R.string.block_name, "demo_user") },
    ) { Feed(uploaderPage, SearchParams(query = "@demo_user"), subscribed = true) }

    @Test
    fun blockedUploader() = capture("57_blocked_uploader", dark = false) {
        Feed(uploaderPage, SearchParams(query = "@demo_user"), subscribed = false, blocked = true)
    }

    @Test
    fun hiddenWallpaper() = capture("58_hidden_wallpaper", dark = true) {
        Detail(DetailState.Loaded(wallpapers[4]), favorite = false, hiddenBy = "")
    }

    @Test
    fun blocked() = capture("59_blocked", dark = false) {
        val users = listOf(BlockedUser("demo_user", "art/avatar", 2), BlockedUser("another_user", null, 1))
        Fram3Shell(null, {}) { BlockedPage(users, hiddenCount = 3, {}, {}, {}) }
    }

    @Test
    fun sketchy() = capture(
        "60_sketchy",
        dark = false,
        dialog = true,
        before = {
            compose.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.purity_sketchy)).performClick()
        },
    ) { Feed(FeedMode.Explore, SearchParams()) }

    @Test
    fun imageColorsOnBlack() = capture("61_colors_on_black", dark = true, pureBlack = true, floatingToolbar = true) {
        Detail(DetailState.Loaded(wallpapers[2]))
    }

    @Composable
    private fun pages(wallpapers: List<Wallpaper>) = remember {
        val idle = LoadState.NotLoading(endOfPaginationReached = true)
        flowOf(PagingData.from(wallpapers, LoadStates(refresh = idle, prepend = idle, append = idle)))
    }.collectAsLazyPagingItems()

    @Composable
    private fun Favorites(wallpapers: List<Wallpaper>) {
        val items = pages(wallpapers)
        Fram3Shell(null, {}) {
            FavoritesContent(
                wallpapers = items,
                onOpenWallpaper = {},
                onExport = {},
                onImport = {},
                snackbar = remember { SnackbarHostState() },
                onExplore = {},
                onBack = {},
            )
        }
    }

    @Composable
    private fun Collections(state: CollectionsState) {
        Fram3Shell(TopLevel.COLLECTIONS, {}) {
            CollectionsContent(
                username = null,
                state = state,
                favorites = 24,
                subscriptions = 4,
                news = 7,
                viewed = 131,
                historyOn = true,
                onOpenFavorites = {},
                onOpenSubscriptions = {},
                onOpenHistory = {},
                onOpen = {},
                onOpenUser = {},
                onOpenAccount = {},
                onRefresh = {},
                onSubmitName = {},
                onCancelName = {},
                onBack = {},
            )
        }
    }

    @Composable
    private fun Viewer(wallpaper: Wallpaper, dataSaver: DataSaver? = null) {
        ViewerContent(
            pages = rememberViewerPages(list = null, opened = wallpaper),
            fullImages = SingletonImageLoader.get(LocalContext.current),
            origin = "",
            favoriteIds = setOf(wallpaper.id),
            snackbar = remember { SnackbarHostState() },
            onShow = {},
            onToggleFavorite = {},
            onDownload = {},
            onCrop = { _, _ -> },
            onBack = {},
            dataSaver = dataSaver,
        )
    }

    @Test
    fun loading() = capture("10_loading", dark = false) {
        Fram3Shell(TopLevel.EXPLORE, {}) { SkeletonGrid() }
    }

    @Composable
    private fun Feed(
        mode: FeedMode,
        params: SearchParams,
        tab: Int = 0,
        hasKey: Boolean = false,
        offline: Map<Sorting, Long> = emptyMap(),
        subscribed: Boolean? = null,
        blocked: Boolean = false,
        missingLinks: Boolean = false,
    ) {
        val items = pages(wallpapers)
        val pagerState = rememberPagerState(tab) { exploreSortings.size }
        val selected = when (mode) {
            FeedMode.Explore -> TopLevel.EXPLORE
            is FeedMode.Search -> TopLevel.SEARCH
            else -> null
        }
        CompositionLocalProvider(LocalFavoriteIds provides setOf("demo1", "demo5")) {
            Fram3Shell(selected, {}) {
                FeedContent(
                    mode, params, hasKey, pagerState, { items }, {}, {}, { _, _ -> }, {}, offline, subscribed, {}, blocked,
                    missingLinks = missingLinks,
                )
            }
        }
    }

    @Composable
    private fun Detail(
        state: DetailState,
        dataSaver: DataSaver? = null,
        favorite: Boolean = true,
        hiddenBy: String? = null,
    ) {
        val shown = (state as? DetailState.Loaded)?.wallpaper.takeIf { hiddenBy == null }
        InColorsOf(shown) {
            DetailContent(
                state = state,
                favorite = favorite,
                fullImages = SingletonImageLoader.get(LocalContext.current),
                sharedKey = "",
                similar = pages(wallpapers.drop(6)),
                sharing = false,
                snackbar = remember { SnackbarHostState() },
                onBack = {},
                onRetry = {},
                onOpenViewer = {},
                onOpenColor = { _, _ -> },
                onOpenTag = { _, _ -> },
                onOpenProfile = { _, _ -> },
                onOpenAccount = {},
                onReachSimilar = {},
                onOpenSimilar = {},
                onSetWallpaper = {},
                onToggleFavorite = {},
                onDownload = {},
                onShare = {},
                onOpenInBrowser = {},
                dataSaver = dataSaver,
                hiddenBy = hiddenBy,
            )
    }
    }

    /** What WallpaperTheme does, without waiting for another thread. */
    @Composable
    private fun InColorsOf(wallpaper: Wallpaper?, content: @Composable () -> Unit) =
        ImageTheme(remember(wallpaper) { wallpaper?.let { seedIn(artwork(it.thumbs.original)) } }, content = content)

    /** [before] can use the screen before it is captured. */
    private fun capture(
        name: String,
        dark: Boolean,
        before: () -> Unit = {},
        pureBlack: Boolean = false,
        /** Where something floats over the content, what it partly covers counts as too small to tap. */
        floatingToolbar: Boolean = false,
        /** Whether [before] opens a dialog, which is a window of its own. */
        dialog: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        val storeNumber = storePictures[device]?.let { it.indexOf(name) + 1 }
        assumeTrue("Not among the pictures for Google Play", storeNumber != 0)
        compose.setContent {
            Fram3Theme(darkTheme = dark, dynamicColor = false, pureBlack = pureBlack) { Surface(content = content) }
        }
        compose.waitForIdle()
        before()
        // Lets what only appears after a moment, such as the download indicator, do so.
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val file = when {
            storeNumber != null -> "store/$device/$storeNumber${name.dropWhile { it != '_' }}"
            device in published -> "screenshots/$device/$name"
            else -> "screen-checks/$device/$name"
        }
        val options = RoborazziOptions(taskType = RoborazziTaskType.Record)
        if (dialog) {
            captureScreenRoboImage("build/$file.png", options)
        } else {
            compose.onRoot().captureRoboImage("build/$file.png", options)
        }
        val checks = AccessibilityCheckPreset.getAccessibilityHierarchyChecksForPreset(AccessibilityCheckPreset.LATEST)
            .filterNot { floatingToolbar && it is TouchTargetSizeCheck }
        val checked = if (dialog) compose.onNode(isDialog()) else compose.onRoot()
        checked.checkRoboAccessibility(
            RoborazziATFAccessibilityCheckOptions(RoborazziATFAccessibilityChecker(checks.toSet())),
        )
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun devices() = listOf(
            arrayOf<Any>("phone", "w360dp-h780dp-port-480dpi", 1f),
            arrayOf<Any>("tablet", "w1280dp-h800dp-land-240dpi", 1f),
            arrayOf<Any>("portuguese", "pt-rPT-w360dp-h780dp-port-480dpi", 1f),
            arrayOf<Any>("large-text", "w360dp-h780dp-port-480dpi", 2f),
            arrayOf<Any>("right-to-left", "ar-ldrtl-w360dp-h780dp-port-480dpi", 1f),
            // For Google Play: exactly 9:16 and 16:9.
            arrayOf<Any>("phone-en-US", "en-rUS-w360dp-h640dp-port-480dpi", 1f),
            arrayOf<Any>("phone-pt-PT", "pt-rPT-w360dp-h640dp-port-480dpi", 1f),
            arrayOf<Any>("tablet-en-US", "en-rUS-w1280dp-h720dp-land-240dpi", 1f),
            arrayOf<Any>("tablet-pt-PT", "pt-rPT-w1280dp-h720dp-land-240dpi", 1f),
        )

        /** In the order of the store listing. None shows the content filters, whose names don't belong there. */
        private val phonePictures = listOf(
            "40_explore_scrolled", "41_detail_tall", "33_crop", "31_auto_wallpaper",
            "45_new_wallpapers", "24_favorites", "12_viewer", "35_appearance",
        )
        private val tabletPictures = listOf(
            "40_explore_scrolled", "02_detail", "45_new_wallpapers", "31_auto_wallpaper", "12_viewer", "35_appearance",
        )
        private val storePictures = mapOf(
            "phone-en-US" to phonePictures,
            "phone-pt-PT" to phonePictures,
            "tablet-en-US" to tabletPictures,
            "tablet-pt-PT" to tabletPictures,
        )

        private val published = setOf("phone", "tablet")

        private val sizes = listOf(1440 to 2560, 3840 to 2160, 2160 to 2160, 2560 to 1440, 1600 to 2000)

        private val wallpapers = List(48) { index ->
            val (width, height) = sizes[index % sizes.size]
            Wallpaper(
                id = "demo$index",
                url = "https://wallhaven.cc/w/demo$index",
                views = 12_480,
                favorites = 316,
                purity = Purity.SFW,
                category = Category.GENERAL,
                width = width,
                height = height,
                resolution = "${width}x$height",
                fileSize = 4_200_000,
                colors = listOf("#663399", "#993399", "#ff9900", "#ffcc33", "#424153"),
                path = "art/$index@${width}x$height",
                thumbs = Thumbs("art/$index", "art/$index", "art/$index"),
                uploader = Uploader("demo_user", mapOf("200px" to "art/avatar")),
                tags = listOf("mountains", "sunset", "minimalism", "landscape", "digital art", "gradient")
                    .mapIndexed { id, tag -> Tag(id.toLong(), tag) },
            )
        }

        /** "art/1" is square; "art/1@1440x2560" is the same picture cut to that shape, like a full image. */
        private fun artwork(data: String): Bitmap {
            val square = squareArtwork(data.substringBefore('@'))
            val (width, height) = data.substringAfter('@', "1x1").split('x').map { it.toInt() }
            val cutWidth = if (width < height) 600 * width / height else 600
            val cutHeight = if (height < width) 600 * height / width else 600
            return Bitmap.createBitmap(square, (600 - cutWidth) / 2, (600 - cutHeight) / 2, cutWidth, cutHeight)
        }

        /** A sky and three mountain ridges, always the same for the same address. */
        private fun squareArtwork(data: String): Bitmap {
            val random = Random(data.hashCode())
            val bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val hue = random.nextFloat() * 360
            fun color(shift: Float, saturation: Float, value: Float) =
                android.graphics.Color.HSVToColor(floatArrayOf((hue + shift) % 360, saturation, value))

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(0f, 0f, 0f, 600f, color(0f, 0.6f, 0.5f), color(60f, 0.45f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, 600f, 600f, paint)
            paint.shader = null
            paint.color = color(60f, 0.15f, 1f)
            canvas.drawCircle(150f + random.nextFloat() * 300, 220f, 50f, paint)
            repeat(3) { ridge ->
                paint.color = color(20f * ridge, 0.6f, 0.55f - 0.17f * ridge)
                val base = 330f + ridge * 90
                val path = Path().apply {
                    moveTo(0f, 600f)
                    for (x in 0..600 step 100) lineTo(x.toFloat(), base + random.nextFloat() * 90 - 45)
                    lineTo(600f, 600f)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            return bitmap
        }
    }
}
