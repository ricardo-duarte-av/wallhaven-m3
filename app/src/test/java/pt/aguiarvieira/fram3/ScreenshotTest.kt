package pt.aguiarvieira.fram3

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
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
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pt.aguiarvieira.fram3.data.ApiError
import pt.aguiarvieira.fram3.data.AppSettings
import pt.aguiarvieira.fram3.data.AutoSettings
import pt.aguiarvieira.fram3.data.AutoSource
import pt.aguiarvieira.fram3.data.AutoStatus
import pt.aguiarvieira.fram3.data.Category
import pt.aguiarvieira.fram3.data.CollectionRef
import pt.aguiarvieira.fram3.data.DataSaver
import pt.aguiarvieira.fram3.data.FileType
import pt.aguiarvieira.fram3.data.FilterDefaults
import pt.aguiarvieira.fram3.data.GridSize
import pt.aguiarvieira.fram3.data.Purity
import pt.aguiarvieira.fram3.data.SearchParams
import pt.aguiarvieira.fram3.data.Sorting
import pt.aguiarvieira.fram3.data.Tag
import pt.aguiarvieira.fram3.data.Thumbs
import pt.aguiarvieira.fram3.data.Uploader
import pt.aguiarvieira.fram3.data.WallhavenCollection
import pt.aguiarvieira.fram3.data.Wallpaper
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
import pt.aguiarvieira.fram3.ui.settings.AppOptions
import pt.aguiarvieira.fram3.ui.settings.DefaultFilters
import pt.aguiarvieira.fram3.ui.settings.HistorySwitch
import pt.aguiarvieira.fram3.ui.settings.SettingsContent
import pt.aguiarvieira.fram3.ui.settings.SettingsState
import pt.aguiarvieira.fram3.ui.settings.WallhavenLinksCard
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme
import pt.aguiarvieira.fram3.ui.viewer.ViewerContent
import pt.aguiarvieira.fram3.ui.viewer.rememberViewerPages

/**
 * Renders the real screens with made-up data into app/build/screenshots/<device>/.
 *
 * Every new screen or notable state gets a test here, in the same change that adds it.
 * Artwork is generated, so store images contain nobody's wallpaper.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
@OptIn(DelicateCoilApi::class)
class ScreenshotTest(private val device: String, private val qualifiers: String) {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        RuntimeEnvironment.setQualifiers(qualifiers)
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
    fun detail() = capture("02_detail", dark = true) { Detail(DetailState.Loaded(wallpapers[4])) }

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
            Feed(FeedMode.Search(recent, saved), SearchParams())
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
    fun exploreDark() = capture("05_explore_dark", dark = true) {
        Feed(FeedMode.Explore, SearchParams(purities = setOf(Purity.SFW, Purity.SKETCHY)), tab = 2)
    }

    @Test
    fun settings() = capture("06_settings", dark = false) {
        Fram3Shell(TopLevel.SETTINGS, {}) { SettingsContent(SettingsState(), { _, _ -> }, {}, {}, {}, {}, {}, {}, false, {}) { Options() } }
    }

    @Test
    fun settingsConnected() = capture("19_settings_connected", dark = true) {
        val state = SettingsState(hasKey = true, username = "demo_user")
        Fram3Shell(TopLevel.SETTINGS, {}) { SettingsContent(state, { _, _ -> }, {}, {}, {}, {}, {}, {}, false, {}) { Options() } }
    }

    @Test
    fun settingsNameMissing() = capture("20_settings_name_missing", dark = false) {
        Fram3Shell(TopLevel.SETTINGS, {}) { SettingsContent(SettingsState(hasKey = true), { _, _ -> }, {}, {}, {}, {}, {}, {}, false, {}) { Options() } }
    }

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
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            DefaultFilters(SettingsState(hasKey = true, defaults = defaults), {}, {})
            HistorySwitch(on = true, onChange = {})
        }
    }

    @Test
    fun wallhavenLinks() = capture("34_wallhaven_links", dark = false) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            HistorySwitch(on = true, onChange = {})
            WallhavenLinksCard(on = false, onClick = {})
        }
    }

    @Composable
    private fun Options() = AppOptions(cacheSize = 184_000_000, onChange = {}, onClearCache = {})

    @Test
    fun options() = capture("35_options", dark = true) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { Options() }
    }

    @Test
    fun moreOptions() = capture("39_more_options", dark = true) {
        Column(Modifier.verticalScroll(rememberScrollState(Int.MAX_VALUE)).padding(16.dp)) { Options() }
    }

    @Test
    fun smallThumbnails() = capture("36_small_thumbnails", dark = false) {
        CompositionLocalProvider(LocalAppSettings provides AppSettings(gridSize = GridSize.SMALL)) {
            Feed(FeedMode.Explore, SearchParams())
        }
    }

    private val mobileData = DataSaver(on = { true }, metered = { true }, cached = { false })

    @Test
    fun detailDataSaver() = capture("37_data_saver", dark = false) {
        Detail(DetailState.Loaded(wallpapers[4]), mobileData)
    }

    @Test
    fun viewerDataSaver() = capture("38_viewer_data_saver", dark = true) { Viewer(wallpapers[3], mobileData) }

    @Test
    fun accountNeeded() = capture("07_account_needed", dark = false) {
        Detail(DetailState.Failed(ApiError.ACCOUNT_NEEDED))
    }

    @Test
    fun profile() = capture("08_profile", dark = false) {
        Feed(FeedMode.Profile("demo_user", "art/avatar", onBack = {}, onOpenAvatar = {}, onOpenCollections = {}), SearchParams(query = "@demo_user"))
    }

    @Test
    fun tag() = capture("23_tag", dark = true) {
        val alias = "mount, mountain, mountain peak, mountain range, mountainscape, mountainside, peaks, summit"
        Feed(FeedMode.Tag("mountains", "Nature", alias, onBack = {}), SearchParams(query = "id:328", tagName = "mountains"))
    }

    @Test
    fun color() = capture("42_color", dark = false) {
        Feed(FeedMode.Color(onBack = {}), SearchParams(color = "663399"))
    }

    @Test
    fun detailStillLoading() = capture("09_detail_loading", dark = false) {
        Detail(DetailState.Loaded(wallpapers[1].copy(uploader = null, tags = emptyList()), complete = false))
    }

    @Test
    fun similar() = capture(
        "29_similar",
        dark = false,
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
    fun viewer() = capture("12_viewer", dark = true) { Viewer(wallpapers[if (device == "phone") 0 else 3]) }

    @Test
    fun viewerDownloading() = capture("13_viewer_downloading", dark = true) {
        Viewer(wallpapers[if (device == "phone") 0 else 3].copy(path = "slow/image"))
    }

    // A landscape wallpaper on the phone and an upright one on the tablet, so there is a part to choose.
    @Test
    fun crop() = capture("33_crop", dark = false) { Crop(wallpapers[if (device == "phone") 1 else 0]) }

    @Composable
    private fun Crop(wallpaper: Wallpaper) {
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

    @Test
    fun detailTall() = capture("41_detail_tall", dark = false) { Detail(DetailState.Loaded(wallpapers[0])) }

    @Test
    fun detailDownloading() = capture("14_detail_downloading", dark = false) {
        Detail(DetailState.Loaded(wallpapers[4].copy(path = "slow/image")))
    }

    @Test
    fun detailDownloadFailed() = capture("15_detail_download_failed", dark = false) {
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
        Feed(FeedMode.Collection("Mountains", onBack = {}), SearchParams(purities = Purity.entries.toSet()), hasKey = true)
    }

    @Test
    fun favorites() = capture("24_favorites", dark = false) { Favorites(wallpapers.drop(3)) }

    @Test
    fun favoritesEmpty() = capture("25_favorites_empty", dark = false) { Favorites(emptyList()) }

    @Test
    fun history() = capture("27_history", dark = true) {
        val items = pages(wallpapers.drop(8))
        Fram3Shell(null, {}) { HistoryContent(items, on = true, onOpenWallpaper = {}, onClear = {}, onBack = {}) }
    }

    @Test
    fun historyOff() = capture("28_history_off", dark = false) {
        val items = pages(emptyList())
        Fram3Shell(null, {}) { HistoryContent(items, on = false, onOpenWallpaper = {}, onClear = {}, onBack = {}) }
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
                viewed = 131,
                historyOn = true,
                onOpenFavorites = {},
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
                FeedContent(mode, params, hasKey, pagerState, { items }, {}, {}, { _, _ -> }, {}, offline)
            }
        }
    }

    @Composable
    private fun Detail(state: DetailState, dataSaver: DataSaver? = null) {
        DetailContent(
            state = state,
            favorite = true,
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
        )
    }

    /** [before] can use the screen before it is captured. */
    private fun capture(name: String, dark: Boolean, before: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent { Fram3Theme(darkTheme = dark, dynamicColor = false) { Surface(content = content) } }
        compose.waitForIdle()
        before()
        // Lets what only appears after a moment, such as the download indicator, do so.
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(
            "build/screenshots/$device/$name.png",
            RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun devices() = listOf(
            arrayOf<Any>("phone", "w360dp-h780dp-port-480dpi"),
            arrayOf<Any>("tablet", "w1280dp-h800dp-land-240dpi"),
        )

        private val sizes = listOf(1440 to 2560, 3840 to 2160, 2160 to 2160, 2560 to 1440, 1600 to 2000)

        private val wallpapers = List(24) { index ->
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
