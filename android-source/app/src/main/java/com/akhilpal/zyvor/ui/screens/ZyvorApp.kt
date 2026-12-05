package com.akhilpal.zyvor.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.akhilpal.zyvor.BuildConfig
import com.akhilpal.zyvor.Movie
import com.akhilpal.zyvor.ContinueWatchingEntry
import com.akhilpal.zyvor.PlaybackProgress
import com.akhilpal.zyvor.ZyvorProfile
import com.akhilpal.zyvor.ZyvorProfiles
import com.akhilpal.zyvor.NativeProviderManager
import com.akhilpal.zyvor.NativeProviderRepository
import com.akhilpal.zyvor.ProviderRuntime
import com.akhilpal.zyvor.ProviderContentRef
import com.akhilpal.zyvor.ProviderWatchlistStore
import com.akhilpal.zyvor.ResumeMedia
import com.akhilpal.zyvor.Source
import com.akhilpal.zyvor.backend.update.ZyvorUpdate
import com.akhilpal.zyvor.backend.update.ZyvorUpdateChecker
import com.akhilpal.zyvor.fetchPopular
import java.io.File
import kotlinx.coroutines.launch

internal val accent = Color.White
internal val ink = ZyvorBlack
private enum class Tab { Home, Anime, Series, Downloads, More }

@Composable
fun ZyvorApp() {
    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("style", 0)
    val context = androidx.compose.ui.platform.LocalContext.current
    // Profiles resolve the preference file used by every per-profile store, so they must be
    // ready before those stores are constructed.
    remember(context) { ZyvorProfiles.initialize(context) }
    val profiles by ZyvorProfiles.profiles.collectAsState()
    val activeProfileId by ZyvorProfiles.activeId.collectAsState()
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
    val providerRepository = remember(context) { NativeProviderRepository(context) }
    val providerRuntime = remember(context) { ProviderRuntime() }
    val providerManager = remember(context) { NativeProviderManager(context, providerRepository, providerRuntime) }
    val playbackProgress = remember(context, activeProfileId) { PlaybackProgress(context) }
    val watchHistory by remember(playbackProgress) { playbackProgress.observe() }
        .collectAsState(initial = remember(playbackProgress) { playbackProgress.snapshot() })
    var resumeLocal by remember { mutableStateOf<ContinueWatchingEntry?>(null) }
    var resumeError by remember { mutableStateOf<String?>(null) }
    val watchlistStore = remember(context, activeProfileId) { ProviderWatchlistStore(context) }
    var providerWatchlist by remember(watchlistStore) { mutableStateOf(watchlistStore.all()) }
    var providersReady by remember { mutableStateOf(false) }
    var providerLoadError by remember { mutableStateOf<String?>(null) }
    var providerInitAttempt by remember { mutableIntStateOf(0) }
    var selectedProviderContent by remember { mutableStateOf<ProviderContentRef?>(null) }
    var storyVisible by remember { mutableStateOf(false) }
    var providerRefresh by remember { mutableIntStateOf(0) }
    var activeProviderValue by rememberSaveable { mutableStateOf(prefs.getString("activeProvider", "airflix") ?: "airflix") }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var hideDownloads by remember { mutableStateOf(prefs.getBoolean("hideDownloadsTab", true)) }
    var providerManagerPage by rememberSaveable { mutableStateOf(false) }
    var labels by remember { mutableStateOf(prefs.getBoolean("labels", true)) }
    var amoled by remember { mutableStateOf(prefs.getBoolean("amoled", false)) }
    var lightMode by remember { mutableStateOf(prefs.getBoolean("lightMode", false)) }
    var useLinotee by remember { mutableStateOf(prefs.getBoolean("useLinoteeFont", false)) }
    var dynamicHomeScreen by remember { mutableStateOf(prefs.getBoolean("dynamicHomeScreen", true)) }
    var splashScreenEnabled by remember { mutableStateOf(prefs.getBoolean("splashScreenEnabled", true)) }
    var showSplash by rememberSaveable { mutableStateOf(splashScreenEnabled) }
    val toggleTheme = {
        val next = !lightMode
        lightMode = next
        isZyvorLightMode = next
        prefs.edit().putBoolean("lightMode", next).apply()
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, _ ->
            hideDownloads = p.getBoolean("hideDownloadsTab", true)
            useLinotee = p.getBoolean("useLinoteeFont", false)
            labels = p.getBoolean("labels", true)
            amoled = p.getBoolean("amoled", false)
            lightMode = p.getBoolean("lightMode", false)
            dynamicHomeScreen = p.getBoolean("dynamicHomeScreen", true)
            splashScreenEnabled = p.getBoolean("splashScreenEnabled", true)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchReturn by remember { mutableStateOf(false) }
    var moreRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var userName by remember { mutableStateOf(prefs.getString("userName", "").orEmpty()) }
    var profilesOpen by rememberSaveable { mutableStateOf(false) }
    var profileEditorOpen by rememberSaveable { mutableStateOf(false) }
    var profileManagerOpen by rememberSaveable { mutableStateOf(false) }
    var profileBeingEdited by remember { mutableStateOf<ZyvorProfile?>(null) }
    var artworkPool by remember { mutableStateOf(emptyList<String>()) }
    // Null means every installed provider contributes to Home; a value filters to one source.
    var homeFocus by rememberSaveable { mutableStateOf<String?>(null) }
    val ratingStore = remember(context) { RatingStore(context) }
    var myRating by remember { mutableIntStateOf(ratingStore.stars()) }
    var ratingPrompt by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<ZyvorUpdate?>(null) }
    var updateChecked by remember { mutableStateOf(false) }
    var updateCheckResult by remember { mutableStateOf<String?>(null) }
    val updateScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        ratingStore.registerLaunch()
        if (ratingStore.shouldPrompt()) ratingPrompt = true
    }
    var onboardingSeen by rememberSaveable { mutableStateOf(prefs.getBoolean("onboardingSeen", false)) }
    var showOnboarding by rememberSaveable { mutableStateOf(!onboardingSeen) }
    var providerSetupSeen by rememberSaveable { mutableStateOf(prefs.getBoolean("providerSetupSeen", false)) }
    var showProviderSetup by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(providersReady, showSplash, providerSetupSeen) {
        // First launch: if the only provider present is the bundled one, the user
        // still has to add streaming sources. The setup screen is shown once and
        // never blocks the app afterwards.
        if (providersReady && !providerSetupSeen && !showSplash) {
            showProviderSetup = providerRepository.installedProviders().none { it.value != "airflix" && !it.disabled }
        }
    }
    val screenStateHolder = rememberSaveableStateHolder()
    var selected by remember { mutableStateOf<Movie?>(null) }
    var movies by remember { mutableStateOf(emptyList<Movie>()) }
    val libraryPreferences = remember(context, activeProfileId) { ZyvorProfiles.prefs(context, "native-watchlist") }
    var saved by remember(libraryPreferences) {
        mutableStateOf(runCatching {
            org.json.JSONArray(libraryPreferences.getString("items", "[]"))
        }.getOrDefault(org.json.JSONArray()).let { stored ->
            (0 until stored.length()).mapNotNull { stored.optString(it).takeIf(String::isNotBlank) }.toSet()
        })
    }
    var query by rememberSaveable { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var collection by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedGenre by rememberSaveable { mutableStateOf<Map<String, String>?>(null) }
    val toggleProviderWatchlist: (ProviderContentRef) -> Unit = { item ->
        providerWatchlist = watchlistStore.toggle(item)
    }
    DisposableEffect(providerRuntime) {
        onDispose { providerRuntime.destroy() }
    }
    LaunchedEffect(providerManager, providerInitAttempt) {
        providerLoadError = null
        try {
            providerManager.initialize()
            providersReady = true
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            providerLoadError = failure.localizedMessage ?: "Provider system unavailable"
        }
    }
    LaunchedEffect(providersReady, providerRefresh) {
        if (providersReady) {
            val available = providerRepository.installedProviders()
            if (available.none { it.value == activeProviderValue }) {
                activeProviderValue = available.firstOrNull { it.value == "airflix" }?.value
                    ?: available.firstOrNull()?.value.orEmpty()
                prefs.edit().putString("activeProvider", activeProviderValue).apply()
            }
            // A provider filter must never outlive the provider it points at.
            if (homeFocus != null && available.none { it.value == homeFocus && !it.disabled }) {
                homeFocus = null
            }
        }
    }
    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            movies = fetchPopular()
            if (movies.isEmpty()) error = "No titles found"
        } catch (failure: java.io.IOException) {
            error = failure.localizedMessage ?: "Catalog unavailable"
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            error = failure.localizedMessage ?: "Catalog unavailable"
        } finally {
            loading = false
        }
    }
    LaunchedEffect(showSplash, showOnboarding) {
        // Runs once the splash and onboarding are out of the way, even when every
        // provider failed: an update check must not depend on provider health.
        if (!updateChecked && !showSplash && !showOnboarding) {
            updateChecked = true
            availableUpdate = ZyvorUpdateChecker.latest()
        }
    }
    val back = { when {
        drawerOpen -> drawerOpen = false
        moreRoute != null -> moreRoute = null
        selectedProviderContent != null -> {
            selectedProviderContent = null
            if (searchReturn) { searchReturn = false; searchOpen = true }
        }
        selected != null -> {
            selected = null
            if (searchReturn) { searchReturn = false; searchOpen = true }
        }
        searchOpen -> { searchOpen = false; searchReturn = false }
        collection != null -> collection = null
        selectedGenre != null -> selectedGenre = null
        else -> tab = Tab.Home
    } }
    BackHandler(drawerOpen || searchOpen || moreRoute != null || selectedProviderContent != null || selected != null || collection != null || selectedGenre != null || tab != Tab.Home) { back() }
    val castState = rememberZyvorCastState()
    ZyvorTheme(amoled = amoled, useLinotee = useLinotee, lightMode = lightMode) {
        Box(Modifier.fillMaxSize()) {
        WatchPlayerHost(castState = castState) {
        val openProviderPlayback = LocalProviderWatch.current
        val continueWatching: (@Composable () -> Unit)? = if (watchHistory.items.isEmpty()) null else {
            {
                ContinueWatchingShelf(
                    watchHistory.items,
                    onResume = { entry ->
                        when (val media = entry.media) {
                            is ResumeMedia.Provider -> {
                                val provider = providerRepository.installedProviders().firstOrNull {
                                    it.value == media.item.provider.value && it.source.author == media.item.provider.source.author && !it.disabled
                                }
                                if (provider == null) {
                                    resumeError = "Enable ${media.item.provider.displayName.ifBlank { media.item.provider.value }} in Provider Manager to resume this title."
                                } else {
                                    val item = media.item.copy(provider = provider)
                                    val directMedia = media.directType?.let { Source(media.episodeTitle, media.link, type = it) }
                                    val target = StreamTarget(media.episodeTitle, media.link, media.type, media.group, directMedia = directMedia)
                                    openProviderPlayback(
                                        ProviderWatchRequest(
                                            item, target, providerManager, emptyList(), emptyMap(), media.type, "",
                                            saved = providerWatchlist.any { it.provider.value == provider.value && it.link == item.link },
                                            save = { toggleProviderWatchlist(item) },
                                            related = { selectedProviderContent = it },
                                            restoreDetails = true,
                                        ),
                                    )
                                }
                            }
                            is ResumeMedia.Local -> {
                                val uri = Uri.parse(media.uri)
                                if (uri.scheme == "file" && uri.path?.let { File(it).isFile } != true) {
                                    resumeError = "The video file may have been moved or deleted."
                                } else {
                                    resumeLocal = entry
                                }
                            }
                        }
                    },
                    onRemove = { playbackProgress.remove(it.resumeKey) },
                )
            }
        }
        val localEntry = resumeLocal
        val localMedia = localEntry?.media as? ResumeMedia.Local
        if (localEntry != null && localMedia != null) {
            NativePlayerDialog(
                Source(localMedia.title, localMedia.uri, resumeKey = localEntry.resumeKey),
                onClose = { resumeLocal = null }, art = localMedia.artwork,
            )
        }
        resumeError?.let { message ->
            ZyvorAlert(
                onDismissRequest = { resumeError = null },
                title = { Text("Couldn’t resume playback") },
                text = { Text(message) },
                confirmButton = { TextButton(onClick = { resumeError = null }) { Text("Close") } },
            )
        }
        val searchKeyboardVisible = searchOpen && WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val contentLayer = rememberGraphicsLayer()
        val drawerBackdropLayer = rememberGraphicsLayer()
        val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        var contentOrigin by remember { mutableStateOf(Offset.Zero) }
        var drawerBackdropOrigin by remember { mutableStateOf(Offset.Zero) }

        var heroArtwork by remember { mutableStateOf("") }
        val fallbackHeroArtwork = remember(movies) {
            movies.firstOrNull()?.let { it.backdrop.ifBlank { it.poster } }.orEmpty()
        }
        val effectiveArtwork = heroArtwork.ifBlank { fallbackHeroArtwork }
        val homePalette = if (dynamicHomeScreen) {
            rememberSynopsisPalette(effectiveArtwork, MaterialTheme.colorScheme.background)
        } else null

        val recordScaffold = if (supportsBlur && dynamicHomeScreen) Modifier
            .onGloballyPositioned { drawerBackdropOrigin = it.positionInRoot() }
            .drawWithContent {
                drawerBackdropLayer.record { this@drawWithContent.drawContent() }
                drawLayer(drawerBackdropLayer)
            } else Modifier

        Scaffold(
            modifier = recordScaffold,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (selected == null && selectedProviderContent == null && !searchKeyboardVisible && !searchOpen && moreRoute == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ZyvorMiniCastBar(
                            castState = castState,
                            onExpand = { castState.controllerSheetOpen = true },
                        )
                        ZyvorNavigationBar(
                            selected = if (searchOpen) "Search" else tab.name,
                            labels = labels,
                            hideDownloads = hideDownloads,
                            dynamicHomeScreen = dynamicHomeScreen,
                            backdrop = contentLayer.takeIf { supportsBlur && dynamicHomeScreen },
                            origin = contentOrigin,
                            palette = homePalette,
                            onSelect = { destination ->
                                selectedGenre = null
                                collection = null
                                providerManagerPage = false
                                moreRoute = null
                                if (destination == "Search") {
                                    searchReturn = false
                                    searchOpen = true
                                } else {
                                    searchOpen = false
                                    searchReturn = false
                                    tab = Tab.valueOf(destination)
                                }
                            },
                        )
                    }
                }
            },
        ) { padding ->
            val recordContent = if (supportsBlur && dynamicHomeScreen) Modifier
                .onGloballyPositioned { contentOrigin = it.positionInRoot() }
                .drawWithContent {
                    contentLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(contentLayer)
                } else Modifier

            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = if (dynamicHomeScreen) 0.dp else padding.calculateBottomPadding())
                    .then(recordContent)
            ) {
            val movie = selected
            when {
                moreRoute != null -> when (moreRoute) {
                    "library" -> LibraryScreen(
                        movies = movies.filter { it.id in saved },
                        providers = providerWatchlist,
                        history = watchHistory.items,
                        onMovie = { selected = it },
                        onProvider = { selectedProviderContent = it },
                        onResume = { entry -> resumeLocal = entry },
                        onRemoveHistory = { playbackProgress.remove(it.resumeKey) },
                    )
                    "notifications" -> NotificationsScreen(
                        onBack = { moreRoute = null },
                        onOpenDownloads = { moreRoute = null; tab = Tab.Downloads },
                    )
                    "diagnostics" -> ProviderDiagnosticsScreen(providerManager, onBack = { moreRoute = null })
                    "about" -> AboutZyvorScreen(
                        onBack = { moreRoute = null },
                        onOpenHelp = { moreRoute = "help" },
                        onOpenDiagnostics = { moreRoute = "diagnostics" },
                        rating = myRating,
                        onRate = { ratingPrompt = true },
                    )
                    "help" -> HelpSupportScreen(
                        onBack = { moreRoute = null },
                        onOpenDiagnostics = { moreRoute = "diagnostics" },
                    )
                    "webseries" -> BrowseScreen(
                        "series",
                        onSelect = { selected = it },
                        onOpenSearch = { searchOpen = true },
                        screenTitle = "Web Series",
                        subtitle = "Long-form stories made for streaming",
                    )
                    "movies" -> BrowseScreen(
                        "movie",
                        onSelect = { selected = it },
                        onOpenSearch = { searchOpen = true },
                        screenTitle = "Movies",
                        subtitle = "Cinema for every mood",
                    )
                    "anime" -> AnimeScreen(
                        manager = providerManager,
                        providers = providerRepository.installedProviders(),
                        refresh = providerRefresh,
                        onSelect = { selectedProviderContent = it },
                        onOpenSearch = { searchOpen = true },
                        onOpenSettings = { moreRoute = "providers" },
                    )
                    else -> NativeSettings(
                        providerManager,
                        showContinueWatching = watchHistory.enabled,
                        setContinueWatching = playbackProgress::setEnabled,
                        refresh = { refresh++; providerRefresh++; tab = Tab.Home },
                        startPage = moreRoute,
                        onBack = { moreRoute = null },
                    )
                }
                searchOpen && selected == null && selectedProviderContent == null -> SearchScreen(
                    query = query,
                    onQuery = { query = it },
                    manager = providerManager,
                    popularMovies = movies,
                    onSelectMovie = { movie ->
                        searchReturn = true
                        searchOpen = false
                        selected = movie
                    },
                    onProviderSelect = { item ->
                        searchReturn = true
                        searchOpen = false
                        selectedProviderContent = item
                    },
                    onOpenSettings = { moreRoute = "providers" },
                    onClose = { searchOpen = false; searchReturn = false },
                )
                selectedProviderContent != null -> ProviderContentScreen(
                    item = selectedProviderContent!!,
                    manager = providerManager,
                    isSaved = providerWatchlist.any { it.provider.value == selectedProviderContent!!.provider.value && it.link == selectedProviderContent!!.link },
                    onToggleSaved = { toggleProviderWatchlist(selectedProviderContent!!) },
                    onBack = { selectedProviderContent = null },
                    onRelated = { selectedProviderContent = it },
                    onStoryVisibilityChanged = { storyVisible = it },
                )
                movie != null -> MovieDetails(
                    movie = movie,
                    onBack = back,
                    isSaved = movie.id in saved,
                    onSave = {
                        saved = if (movie.id in saved) saved - movie.id else saved + movie.id
                        val savedIds = org.json.JSONArray().apply { saved.forEach(::put) }
                        libraryPreferences.edit().putString("items", savedIds.toString()).apply()
                    },
                    manager = providerManager,
                    onProviderSelect = { selectedProviderContent = it },
                    onStoryVisibilityChanged = { storyVisible = it },
                )
                collection != null -> Column(Modifier.statusBarsPadding()) {
                    PageHeader(collection.orEmpty(), back)
                    MovieGrid(if (collection == "Discover") movies.reversed() else movies) { selected = it }
                }
                selectedGenre != null -> {
                    val genre = selectedGenre!!
                    screenStateHolder.SaveableStateProvider("provider-catalog-${genre["provider"]}:${genre["filter"]}") {
                        ProviderGenreScreen(providerManager, genre, onBack = back, onSelect = { selectedProviderContent = it })
                    }
                }
                tab == Tab.Downloads -> NativeDownloadsScreen()
                tab == Tab.Anime -> AnimeScreen(
                    manager = providerManager,
                    providers = providerRepository.installedProviders(),
                    refresh = providerRefresh,
                    onSelect = { selectedProviderContent = it },
                    onOpenSearch = { searchOpen = true },
                    onOpenSettings = { moreRoute = "providers"; tab = Tab.More },
                )
                tab == Tab.Series -> BrowseScreen("series", onSelect = { selected = it }, onOpenSearch = { searchOpen = true })
                tab == Tab.More -> MoreScreen(
                    onOpen = { page ->
                        moreRoute = when (page) {
                            MorePage.Library -> "library"
                            MorePage.Providers -> "providers"
                            MorePage.Diagnostics -> "diagnostics"
                            MorePage.About -> "about"
                            MorePage.Help -> "help"
                            MorePage.Playback -> "playback"
                            MorePage.Subtitles -> "subtitles"
                            MorePage.Appearance -> "appearance"
                            MorePage.Downloads -> "downloads"
                        }
                    },
                    onOpenLibrary = { moreRoute = "library" },
                    onOpenDownloads = { tab = Tab.Downloads },
                    onOpenNotifications = { moreRoute = "notifications" },
                    onOpenWebSeries = { moreRoute = "webseries" },
                    onOpenAnime = { tab = Tab.Anime },
                    onOpenSettings = { moreRoute = "preferences" },
                    lightMode = lightMode,
                    onToggleTheme = toggleTheme,
                    onRate = { ratingPrompt = true },
                    onCheckUpdates = {
                        updateScope.launch {
                            val update = ZyvorUpdateChecker.latest()
                            if (update == null) {
                                updateCheckResult = "ZYVOR ${BuildConfig.VERSION_NAME} is the latest version."
                            } else {
                                availableUpdate = update
                            }
                        }
                    },
                )
                providersReady -> screenStateHolder.SaveableStateProvider("provider-home-all") {
                    ProviderAggregateHomeScreen(
                        manager = providerManager,
                        providers = providerRepository.installedProviders(),
                        focusProvider = homeFocus,
                        refresh = providerRefresh,
                        onSelect = { selectedProviderContent = it },
                        onSelectGenre = { genre -> collection = null; selectedGenre = genre },
                        continueWatching = continueWatching,
                        dynamicHomeScreen = dynamicHomeScreen,
                        onHeroArtwork = { artwork ->
                            heroArtwork = artwork
                            if (artwork.isNotBlank() && artwork !in artworkPool) {
                                artworkPool = (artworkPool + artwork).distinct().take(12)
                            }
                        },
                        profile = activeProfile,
                        onOpenProfiles = { profilesOpen = true },
                        onOpenSearch = {
                            searchReturn = false
                            searchOpen = true
                        },
                        onOpenNotifications = { moreRoute = "notifications" },
                        onOpenMenu = { drawerOpen = true },
                        onOpenCast = { castState.controllerSheetOpen = true },
                        isCasting = castState.isConnected,
                        onOpenCategory = { category ->
                            selectedGenre = null
                            collection = null
                            when (category) {
                                HomeCategory.Home -> tab = Tab.Home
                                HomeCategory.Movies -> moreRoute = "movies"
                                HomeCategory.Series -> tab = Tab.Series
                                HomeCategory.TvShows -> {
                                    tab = Tab.Home
                                    moreRoute = "webseries"
                                }
                            }
                        },
                    )
                }
                providerLoadError == null || (loading && movies.isEmpty()) -> ProviderHomeLoadingSkeleton()
                movies.isNotEmpty() -> HomeScreen(
                    movies,
                    onSelect = { selected = it },
                    onCollection = { collection = it },
                    continueWatching = continueWatching,
                    dynamicHomeScreen = dynamicHomeScreen,
                    onHeroArtwork = { heroArtwork = it },
                )
                else -> Column(Modifier.align(Alignment.Center).padding(24.dp)) {
                    Text(providerLoadError ?: error.orEmpty())
                    Button(onClick = {
                        providerInitAttempt++
                        refresh++
                    }) { Text("Retry providers") }
                }
            }
            if (storyVisible) {
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                        .background(Color.Black),
                )
            }
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { providerRuntime.createWebView(it) },
                modifier = Modifier.size(1.dp).alpha(0f),
                update = {},
            )
            if (!showSplash) ProviderChallengeDialog(providerRuntime)
        } }
        ProviderDrawerPanel(
            visible = drawerOpen,
            providers = providerRepository.installedProviders(),
            selectedProvider = activeProviderValue,
            dynamicHomeScreen = dynamicHomeScreen,
            amoled = amoled,
            lightMode = lightMode,
            backdrop = drawerBackdropLayer.takeIf { supportsBlur && dynamicHomeScreen },
            origin = drawerBackdropOrigin,
            palette = homePalette,
            onClose = { drawerOpen = false },
            allSelected = homeFocus == null,
            onSelectAll = {
                homeFocus = null
                drawerOpen = false
                providerRefresh++
            },
            onSelectProvider = { provider ->
                activeProviderValue = provider.value
                homeFocus = provider.value
                prefs.edit().putString("activeProvider", provider.value).apply()
                drawerOpen = false
                providerRefresh++
            },
            onToggleTheme = toggleTheme,
            onOpenCast = { drawerOpen = false; castState.controllerSheetOpen = true },
            onSelectDownloads = { drawerOpen = false; tab = Tab.Downloads },
            onSelectSettings = { drawerOpen = false; providerManagerPage = false; tab = Tab.More },
            onManageProviders = { drawerOpen = false; tab = Tab.More; moreRoute = "providers" },
        )
    }
    // Real artwork the app already loaded: provider covers plus catalogue backdrops.
    val profileArtworks = remember(artworkPool, movies) {
        (artworkPool + movies.map { movie -> movie.backdrop.ifBlank { movie.poster } })
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
    }
    if (profilesOpen) {
        ZyvorProfileSwitcher(
            profiles = profiles,
            activeId = activeProfileId,
            onSelect = { profile ->
                ZyvorProfiles.setActive(profile.id)
                profilesOpen = false
            },
            onAdd = {
                profilesOpen = false
                profileBeingEdited = null
                profileEditorOpen = true
            },
            onManage = {
                profilesOpen = false
                profileManagerOpen = true
            },
            onDismiss = { profilesOpen = false },
        )
    }
    if (profileManagerOpen) {
        ZyvorProfileManager(
            profiles = profiles,
            activeId = activeProfileId,
            onEdit = { profile ->
                profileBeingEdited = profile
                profileManagerOpen = false
                profileEditorOpen = true
            },
            onDelete = { profile -> ZyvorProfiles.delete(profile.id) },
            onAdd = {
                profileBeingEdited = null
                profileManagerOpen = false
                profileEditorOpen = true
            },
            onBack = { profileManagerOpen = false },
        )
    }
    if (profileEditorOpen) {
        ZyvorProfileEditor(
            initial = profileBeingEdited,
            artworks = profileArtworks,
            onSave = { name, avatarId, photoPath ->
                val editing = profileBeingEdited
                if (editing == null) {
                    ZyvorProfiles.create(name, avatarId, photoPath)
                } else {
                    ZyvorProfiles.update(editing.copy(name = name, avatarId = avatarId, photoPath = photoPath))
                }
                profileEditorOpen = false
                profileBeingEdited = null
            },
            onCancel = {
                profileEditorOpen = false
                profileBeingEdited = null
            },
        )
    }
    availableUpdate?.let { update ->
        if (!showSplash && !showOnboarding) {
            ZyvorUpdateDialog(update) { availableUpdate = null }
        }
    }
    updateCheckResult?.let { message ->
        ZyvorAlert(
            onDismissRequest = { updateCheckResult = null },
            title = { Text("Updates") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { updateCheckResult = null }) { Text("Close") } },
        )
    }
    if (ratingPrompt && !showSplash && !showOnboarding) {
        ZyvorRatingDialog(
            store = ratingStore,
            onDismiss = { ratingPrompt = false },
            onSubmitted = { stars -> myRating = stars; ratingPrompt = false },
        )
    }
    if (showProviderSetup) {
        ProviderSetupScreen(
            manager = providerManager,
            onFinished = {
                providerSetupSeen = true
                showProviderSetup = false
                showOnboarding = false
                onboardingSeen = true
                prefs.edit().putBoolean("providerSetupSeen", true).putBoolean("onboardingSeen", true).apply()
            },
            onSkip = {
                providerSetupSeen = true
                showProviderSetup = false
                showOnboarding = false
                onboardingSeen = true
                prefs.edit().putBoolean("providerSetupSeen", true).putBoolean("onboardingSeen", true).apply()
            },
            onOpenManager = {
                providerSetupSeen = true
                showProviderSetup = false
                showOnboarding = false
                onboardingSeen = true
                prefs.edit().putBoolean("providerSetupSeen", true).putBoolean("onboardingSeen", true).apply()
                tab = Tab.More
                moreRoute = "providers"
            },
        )
    } else if (showOnboarding) {
        OnboardingScreen(
            onFinished = {
                showOnboarding = false
                onboardingSeen = true
                prefs.edit().putBoolean("onboardingSeen", true).apply()
            },
            onOpenProviders = {
                tab = Tab.More
                moreRoute = "providers"
            },
        )
    } else if (showSplash) {
        ZyvorSplashScreen(
            onSplashFinished = { showSplash = false },
            modifier = Modifier.fillMaxSize(),
        )
    }
    }
    }
}
