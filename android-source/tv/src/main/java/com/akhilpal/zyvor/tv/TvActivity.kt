package com.akhilpal.zyvor.tv

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.akhilpal.zyvor.tv.data.TvHistoryStore
import com.akhilpal.zyvor.tv.data.TvNotificationStore
import com.akhilpal.zyvor.tv.data.TvPlayRequest
import com.akhilpal.zyvor.tv.data.TvPrefs
import com.akhilpal.zyvor.tv.data.TvProgressStore
import com.akhilpal.zyvor.tv.data.TvProviderTitle
import com.akhilpal.zyvor.tv.data.TvSeason
import com.akhilpal.zyvor.tv.data.TvWatchlistStore
import com.akhilpal.zyvor.tv.data.providerKey
import com.akhilpal.zyvor.tv.screens.TvAboutScreen
import com.akhilpal.zyvor.tv.screens.TvBrowseKind
import com.akhilpal.zyvor.tv.screens.TvBrowseScreen
import com.akhilpal.zyvor.tv.screens.TvColors
import com.akhilpal.zyvor.tv.screens.TvContinueWatchingScreen
import com.akhilpal.zyvor.tv.screens.TvDetailsScreen
import com.akhilpal.zyvor.tv.screens.TvDownloadsScreen
import com.akhilpal.zyvor.tv.screens.TvEpisodesScreen
import com.akhilpal.zyvor.tv.screens.TvFocusCard
import com.akhilpal.zyvor.tv.screens.TvGlyph
import com.akhilpal.zyvor.tv.screens.TvGlyphKind
import com.akhilpal.zyvor.tv.screens.TvHistoryScreen
import com.akhilpal.zyvor.tv.screens.TvHomeRoute
import com.akhilpal.zyvor.tv.screens.TvHomeScreen
import com.akhilpal.zyvor.tv.screens.TvNotificationsScreen
import com.akhilpal.zyvor.tv.screens.TvPlaybackSettingsScreen
import com.akhilpal.zyvor.tv.screens.TvPlayerScreen
import com.akhilpal.zyvor.tv.screens.TvProfileScreen
import com.akhilpal.zyvor.tv.screens.TvProvidersScreen
import com.akhilpal.zyvor.tv.screens.TvSearchScreen
import com.akhilpal.zyvor.tv.screens.TvSeasonsScreen
import com.akhilpal.zyvor.tv.screens.TvSettingsScreen
import com.akhilpal.zyvor.tv.screens.TvSubtitleSettingsScreen
import com.akhilpal.zyvor.tv.screens.TvText
import com.akhilpal.zyvor.tv.screens.TvWatchlistScreen
import com.akhilpal.zyvor.tv.screens.ZyvorTvTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TvActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.black)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent { ZyvorTvApp() }
    }

    /** Called from the player overlay; ignored on TVs without PiP support. */
    fun enterTvPictureInPicture(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        } else {
            false
        }
    }.getOrDefault(false)
}

internal sealed interface TvRoute {
    data object Home : TvRoute
    data object Movies : TvRoute
    data object Shows : TvRoute
    data object WebSeries : TvRoute
    data object Anime : TvRoute
    data object Search : TvRoute
    data object Downloads : TvRoute
    data object Watchlist : TvRoute
    data object ContinueWatching : TvRoute
    data object History : TvRoute
    data object Providers : TvRoute
    data object Notifications : TvRoute
    data object Profile : TvRoute
    data object Settings : TvRoute
    data object PlaybackSettings : TvRoute
    data object SubtitleSettings : TvRoute
    data object About : TvRoute
    data class Details(val movie: Movie, val autoPlay: Boolean = false) : TvRoute
    data class Seasons(val entry: TvProviderTitle, val movie: Movie) : TvRoute
    data class Episodes(val entry: TvProviderTitle, val season: TvSeason, val movie: Movie) : TvRoute
    data class Player(val request: TvPlayRequest) : TvRoute
}

private enum class TvSection(val label: String, val glyph: TvGlyphKind, val route: TvRoute) {
    Home("Home", TvGlyphKind.Home, TvRoute.Home),
    Movies("Movies", TvGlyphKind.Movies, TvRoute.Movies),
    Shows("TV Shows", TvGlyphKind.Shows, TvRoute.Shows),
    Web("Web Series", TvGlyphKind.Web, TvRoute.WebSeries),
    Anime("Anime", TvGlyphKind.Anime, TvRoute.Anime),
    Search("Search", TvGlyphKind.Search, TvRoute.Search),
    Downloads("Downloads", TvGlyphKind.Downloads, TvRoute.Downloads),
    Watchlist("Watchlist", TvGlyphKind.Watchlist, TvRoute.Watchlist),
    History("History", TvGlyphKind.History, TvRoute.History),
    Settings("Settings", TvGlyphKind.Settings, TvRoute.Settings),
}

@Composable
fun ZyvorTvApp() {
    val context = LocalContext.current
    val prefs = remember { TvPrefs(context) }
    var splashFinished by remember { mutableStateOf(!prefs.splashEnabled) }
    ZyvorTvTheme {
        if (!splashFinished) {
            TvSplash { splashFinished = true }
        } else {
            TvShell(prefs)
        }
    }
}

@Composable
private fun TvShell(prefs: TvPrefs) {
    val context = LocalContext.current
    val stack = remember { mutableStateListOf<TvRoute>(TvRoute.Home) }
    var activeSection by remember { mutableStateOf(TvSection.Home) }

    val repository = remember { NativeProviderRepository(context) }
    val runtime = remember { ProviderRuntime() }
    val manager = remember { NativeProviderManager(context, repository, runtime) }
    val healthStore = remember { ProviderHealthStore(context) }
    val watchlistStore = remember { TvWatchlistStore(context) }
    val historyStore = remember { TvHistoryStore(context) }
    val progressStore = remember { TvProgressStore(context) }
    val notificationStore = remember { TvNotificationStore(context) }
    val downloadRepository = remember { NativeDownloadRepository(context) }

    var installedProviders by remember { mutableStateOf<List<ProviderExtension>>(emptyList()) }
    var providersReady by remember { mutableStateOf(false) }
    var providerError by remember { mutableStateOf<String?>(null) }
    var providerConfigVersion by remember { mutableStateOf(0) }
    val enabledProviders = remember(installedProviders, providerConfigVersion) {
        installedProviders.filterNot { prefs.disabledProviders.contains(providerKey(it)) }
    }

    LaunchedEffect(Unit) {
        val outcome = withContext(Dispatchers.IO) {
            runCatching {
                repository.initialize()
                repository.installedProviders()
            }
        }
        outcome
            .onSuccess { installedProviders = it; providersReady = true }
            .onFailure {
                providerError = it.localizedMessage ?: "Provider engine could not start."
                providersReady = true
            }
    }

    fun push(route: TvRoute) {
        if (stack.lastOrNull() != route) stack.add(route)
    }

    fun pop() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun openSection(section: TvSection) {
        activeSection = section
        stack.clear()
        stack.add(section.route)
    }

    BackHandler(enabled = stack.size > 1) { pop() }

    val route = stack.last()
    val playerRoute = route as? TvRoute.Player

    Box(
        Modifier
            .fillMaxSize()
            .background(TvColors.Midnight)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Menu && route !is TvRoute.Player) {
                    push(TvRoute.Settings)
                    true
                } else {
                    false
                }
            },
    ) {
        Box(Modifier.fillMaxSize()) {
            when (route) {
                TvRoute.Home -> TvHomeScreen(
                    prefs = prefs,
                    watchlistStore = watchlistStore,
                    progressStore = progressStore,
                    onOpen = { push(TvRoute.Details(it)) },
                    onResume = { push(TvRoute.Details(it, autoPlay = true)) },
                    onOpenRoute = { target ->
                        when (target) {
                            TvHomeRoute.Movies -> openSection(TvSection.Movies)
                            TvHomeRoute.Shows -> openSection(TvSection.Shows)
                            TvHomeRoute.Watchlist -> openSection(TvSection.Watchlist)
                            TvHomeRoute.ContinueWatching -> {
                                activeSection = TvSection.Home
                                stack.clear()
                                stack.add(TvRoute.Home)
                                stack.add(TvRoute.ContinueWatching)
                            }
                        }
                    },
                )

                TvRoute.Movies -> TvBrowseScreen(TvBrowseKind.Movies, enabledProviders, manager) { push(TvRoute.Details(it)) }
                TvRoute.Shows -> TvBrowseScreen(TvBrowseKind.Shows, enabledProviders, manager) { push(TvRoute.Details(it)) }
                TvRoute.WebSeries -> TvBrowseScreen(TvBrowseKind.WebSeries, enabledProviders, manager) { push(TvRoute.Details(it)) }
                TvRoute.Anime -> TvBrowseScreen(TvBrowseKind.Anime, enabledProviders, manager) { push(TvRoute.Details(it)) }

                TvRoute.Search -> TvSearchScreen { push(TvRoute.Details(it)) }

                TvRoute.Downloads -> TvDownloadsScreen(
                    repository = downloadRepository,
                    onPlay = { request -> push(TvRoute.Player(request)) },
                )

                TvRoute.Watchlist -> TvWatchlistScreen(
                    store = watchlistStore,
                    onOpen = { push(TvRoute.Details(it)) },
                )

                TvRoute.ContinueWatching -> TvContinueWatchingScreen(
                    progressStore = progressStore,
                    onOpen = { push(TvRoute.Details(it, autoPlay = true)) },
                )

                TvRoute.History -> TvHistoryScreen(
                    store = historyStore,
                    onOpen = { push(TvRoute.Details(it)) },
                )

                TvRoute.Providers -> TvProvidersScreen(
                    prefs = prefs,
                    repository = repository,
                    manager = manager,
                    healthStore = healthStore,
                    installed = installedProviders,
                    ready = providersReady,
                    error = providerError,
                    disabledKeys = prefs.disabledProviders,
                    onToggleProvider = { provider, enabled ->
                        val key = providerKey(provider)
                        prefs.disabledProviders = if (enabled) prefs.disabledProviders - key else prefs.disabledProviders + key
                        providerConfigVersion++
                    },
                    onInstalledChanged = { installedProviders = it; providerConfigVersion++ },
                    onBack = { pop() },
                )

                TvRoute.Notifications -> TvNotificationsScreen(store = notificationStore, onBack = { pop() })
                TvRoute.Profile -> TvProfileScreen(
                    prefs = prefs,
                    watchlistStore = watchlistStore,
                    historyStore = historyStore,
                    progressStore = progressStore,
                    onBack = { pop() },
                )

                TvRoute.Settings -> TvSettingsScreen(
                    prefs = prefs,
                    onNavigate = { push(it) },
                    onBack = { pop() },
                )

                TvRoute.PlaybackSettings -> TvPlaybackSettingsScreen(prefs = prefs, onBack = { pop() })
                TvRoute.SubtitleSettings -> TvSubtitleSettingsScreen(prefs = prefs, onBack = { pop() })
                TvRoute.About -> TvAboutScreen(onBack = { pop() })

                is TvRoute.Details -> TvDetailsScreen(
                    movie = route.movie,
                    prefs = prefs,
                    manager = manager,
                    providers = enabledProviders,
                    providersReady = providersReady,
                    providerError = providerError,
                    autoPlay = route.autoPlay,
                    watchlistStore = watchlistStore,
                    historyStore = historyStore,
                    progressStore = progressStore,
                    notificationStore = notificationStore,
                    downloadRepository = downloadRepository,
                    onBack = { pop() },
                    onSeasons = { entry -> push(TvRoute.Seasons(entry, route.movie)) },
                    onPlay = { request -> push(TvRoute.Player(request)) },
                )

                is TvRoute.Seasons -> TvSeasonsScreen(
                    entry = route.entry,
                    manager = manager,
                    onBack = { pop() },
                    onSeason = { season -> push(TvRoute.Episodes(route.entry, season, route.movie)) },
                )

                is TvRoute.Episodes -> TvEpisodesScreen(
                    entry = route.entry,
                    season = route.season,
                    movie = route.movie,
                    manager = manager,
                    prefs = prefs,
                    onBack = { pop() },
                    onPlay = { request -> push(TvRoute.Player(request)) },
                )

                is TvRoute.Player -> Unit
            }
        }

        if (playerRoute != null) {
            TvPlayerScreen(
                request = playerRoute.request,
                prefs = prefs,
                manager = manager,
                onBack = { pop() },
                onProgress = { movie, position, duration ->
                    progressStore.save(movie, position, duration)
                    historyStore.record(movie)
                },
                onEnterPictureInPicture = { (context as? TvActivity)?.enterTvPictureInPicture() == true },
            )
        }

        if (route !is TvRoute.Player) {
            TvSidebar(
                prefs = prefs,
                active = activeSection,
                onNavigate = { openSection(it) },
                onProfile = { push(TvRoute.Profile) },
                onNotifications = { push(TvRoute.Notifications) },
            )
        }

        // The provider sandbox WebView is created once and kept off-screen. It must exist
        // for provider JavaScript to run, and it must never take remote focus.
        AndroidView(
            modifier = Modifier.size(2.dp).align(Alignment.BottomStart),
            factory = { viewContext ->
                runtime.createWebView(viewContext).apply {
                    isFocusable = false
                    isFocusableInTouchMode = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    alpha = 0.01f
                }
            },
        )
    }
}

@Composable
private fun TvSidebar(
    prefs: TvPrefs,
    active: TvSection,
    onNavigate: (TvSection) -> Unit,
    onProfile: () -> Unit,
    onNotifications: () -> Unit,
) {
    Row(Modifier.fillMaxHeight().width(244.dp)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            TvColors.Coal.copy(alpha = 0.97f),
                            TvColors.Midnight.copy(alpha = 0.90f),
                        ),
                    ),
                )
                .padding(start = 16.dp, end = 14.dp, top = 26.dp, bottom = 22.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.tv_logo_lockup),
                contentDescription = "ZYVOR TV",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(44.dp).padding(start = 6.dp),
            )
            Spacer(Modifier.height(22.dp))
            TvSection.entries.forEach { section ->
                SidebarItem(
                    glyph = section.glyph,
                    label = section.label,
                    selected = active == section,
                    onClick = { onNavigate(section) },
                )
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.weight(1f))
            SidebarItem(
                glyph = TvGlyphKind.Person,
                label = prefs.profileName,
                selected = false,
                onClick = onProfile,
            )
            Spacer(Modifier.height(6.dp))
            SidebarItem(
                glyph = TvGlyphKind.Bell,
                label = "Notifications",
                selected = false,
                onClick = onNotifications,
            )
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.07f)))
    }
}

@Composable
private fun SidebarItem(glyph: TvGlyphKind, label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    TvFocusCard(onClick = onClick, shape = shape, focusedScale = 1.02f) { focused ->
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    when {
                        focused -> TvColors.Glass
                        selected -> TvColors.Smoke.copy(alpha = 0.9f)
                        else -> Color.Transparent
                    },
                    shape,
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvGlyph(
                kind = glyph,
                tint = if (selected || focused) TvColors.Platinum else TvColors.Muted,
                size = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                label,
                style = TvText.label.copy(fontSize = 16.sp),
                color = if (selected || focused) TvColors.Pearl else TvColors.Silver,
                maxLines = 1,
            )
        }
    }
}
