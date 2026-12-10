package com.akhilpal.zyvor.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.BuildConfig
import com.akhilpal.zyvor.ContinueWatchingEntry
import com.akhilpal.zyvor.Movie
import com.akhilpal.zyvor.NativeProviderManager
import com.akhilpal.zyvor.ProviderContentRef
import com.akhilpal.zyvor.ProviderExtension
import com.akhilpal.zyvor.ProviderHealth
import com.akhilpal.zyvor.ProviderHealthStore
import com.akhilpal.zyvor.R
import com.akhilpal.zyvor.browseMoviesByGenre
import com.akhilpal.zyvor.fetchTop
import com.akhilpal.zyvor.searchMovies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* ------------------------------------------------------------------ */
/* Movies / TV Shows browse                                            */
/* ------------------------------------------------------------------ */

private data class BrowseGenreChip(val label: String, val artwork: Int)

private val browseGenres = listOf(
    BrowseGenreChip("Action", R.drawable.genre_action),
    BrowseGenreChip("Adventure", R.drawable.genre_adventure),
    BrowseGenreChip("Comedy", R.drawable.genre_comedy),
    BrowseGenreChip("Crime", R.drawable.genre_crime),
    BrowseGenreChip("Drama", R.drawable.genre_drama),
    BrowseGenreChip("Fantasy", R.drawable.genre_fantasy),
    BrowseGenreChip("Horror", R.drawable.genre_horror),
    BrowseGenreChip("Mystery", R.drawable.genre_mystery),
    BrowseGenreChip("Romance", R.drawable.genre_romance),
    BrowseGenreChip("Sci-Fi", R.drawable.genre_sci_fi),
    BrowseGenreChip("Thriller", R.drawable.genre_thriller),
    BrowseGenreChip("Animation", R.drawable.genre_animation),
)

@Composable
internal fun BrowseScreen(
    type: String,                       // "movie" | "series"
    onSelect: (Movie) -> Unit,
    onOpenSearch: () -> Unit,
    screenTitle: String? = null,
    subtitle: String? = null,
    keyword: String? = null,
) {
    val title = screenTitle ?: if (type == "series") "TV Shows" else "Movies"
    val context = LocalContext.current
    var genre by rememberSaveable(type, keyword) { mutableStateOf<String?>(null) }
    var page by remember(type, genre) { mutableIntStateOf(0) }
    var attempt by remember(type, genre) { mutableIntStateOf(0) }
    var items by remember(type, genre) { mutableStateOf(emptyList<Movie>()) }
    var loading by remember(type, genre, page) { mutableStateOf(true) }
    var failed by remember(type, genre, page) { mutableStateOf(false) }
    var hasMore by remember(type, genre) { mutableStateOf(false) }

    LaunchedEffect(type, genre, page, attempt) {
        loading = true
        failed = false
        try {
            val fetched = withContext(Dispatchers.IO) {
                coroutineScope {
                    if (keyword != null) {
                        val keywordRows = async { runCatching { searchMovies(keyword, type, sortByRating = false) }.getOrDefault(emptyList()) }
                        val genreRows = async {
                            genre?.let { runCatching { browseMoviesByGenre(it, type, page * 50) }.getOrDefault(emptyList()) }
                                ?: emptyList()
                        }
                        keywordRows.await() + genreRows.await()
                    } else {
                        val top = async { fetchTop(type, page * 50) }
                        val genreRows = async {
                            genre?.let { runCatching { browseMoviesByGenre(it, type, page * 50) }.getOrDefault(emptyList()) }
                                ?: emptyList()
                        }
                        top.await() + genreRows.await()
                    }
                }
            }
            val merged = (items + fetched).distinctBy { it.id }
            hasMore = fetched.size >= 45
            items = merged
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    val grid = rememberLazyGridState()
    Column(Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = ZyvorOnSurface,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.9).sp,
                )
                Text(
                    subtitle ?: if (type == "series") "Binge-worthy stories, season by season" else "Cinema for every mood",
                    color = ZyvorMuted, fontSize = 13.sp,
                )
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(PremiumGlass).border(.7.dp, PremiumHairline, CircleShape),
            ) {
                Icon(painterResource(R.drawable.provider_search), "Search", Modifier.size(18.dp), tint = ZyvorOnSurface)
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                BrowsePill("All", selected = genre == null) {
                    if (genre != null) { genre = null; page = 0; items = emptyList() }
                }
            }
            items(browseGenres, key = { it.label }) { chip ->
                BrowsePill(chip.label, selected = genre == chip.label) {
                    val next = if (genre == chip.label) null else chip.label
                    genre = next; page = 0; items = emptyList()
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = grid,
            modifier = Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ZyvorSectionHeader(
                    title = when {
                        genre != null -> "$genre ${if (type == "series") "Shows" else "Movies"}"
                        type == "series" -> "Popular Shows"
                        else -> "Popular Movies"
                    },
                    actionLabel = "See All",
                    onAction = { if (genre != null) { genre = null; page = 0; items = emptyList() } else page++ },
                )
            }
            if (items.isEmpty() && loading) items(9) {
                ZyvorShimmer(Modifier.fillMaxWidth().aspectRatio(2f / 3f), radius = 12.dp)
            }
            items(items, key = { it.id }) { movie ->
                PremiumPosterTile(
                    title = movie.title,
                    image = movie.poster,
                    modifier = Modifier.fillMaxWidth(),
                    subtitle = listOf(movie.year, movie.rating.takeIf { it.isNotBlank() && it != "0.0" }?.let { "★ $it" }.orEmpty())
                        .filter(String::isNotBlank).joinToString(" · "),
                ) { onSelect(movie) }
            }
            if (items.isEmpty() && !loading && !failed) item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    Text("Nothing here yet", color = ZyvorMuted)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    when {
                        failed -> TextButton(onClick = { attempt++ }) { Text("Retry", color = ZyvorOnSurface) }
                        hasMore -> TextButton(onClick = { page++ }, enabled = !loading) {
                            Text(if (loading) "Loading…" else "Load more", color = ZyvorOnSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowsePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Text(
        label,
        Modifier
            .clip(shape)
            .background(if (selected) ZyvorOnSurface else PremiumGlass)
            .border(.7.dp, if (selected) Color.Transparent else PremiumHairline, shape)
            .pressAction(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        color = if (selected) (if (isZyvorLightMode) Color.White else Color.Black) else ZyvorOnSurface.copy(alpha = .88f),
        fontSize = 12.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        maxLines = 1,
    )
}

@Composable
internal fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = CircleShape
    Text(
        label,
        Modifier
            .clip(shape)
            .background(if (selected) ZyvorOnSurface else ZyvorSurface)
            .border(.6.dp, if (selected) Color.Transparent else ZyvorEdge, shape)
            .pressAction(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        color = if (selected) (if (isZyvorLightMode) Color.White else Color.Black) else ZyvorOnSurface.copy(alpha = .86f),
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        maxLines = 1,
    )
}

/* ------------------------------------------------------------------ */
/* More / profile hub                                                  */
/* ------------------------------------------------------------------ */

internal enum class MorePage(val title: String, val detail: String) {
    Playback("Playback Preferences", "Speed, aspect ratio and screen"),
    Subtitles("Subtitle & Language", "Caption size, opacity and language"),
    Appearance("Appearance", "Theme, motion and display"),
    Downloads("Downloads", "Queue, storage and offline library"),
    Providers("Provider Manager", "Install, enable and test providers"),
    Diagnostics("Provider Diagnostics", "Health, errors and compatibility"),
    Library("Watchlist & History", "Saved titles and what you watched"),
    About("About ZYVOR", "Version, developer and licenses"),
    Help("Help & Support", "FAQ, contact and troubleshooting"),
}

@Composable
internal fun MoreScreen(
    onOpen: (MorePage) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWebSeries: () -> Unit,
    onOpenAnime: () -> Unit,
    lightMode: Boolean,
    onToggleTheme: () -> Unit,
    onRate: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
) {
    LazyColumn(
        Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding().springEdge(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 26.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                ZyvorWordmark(markSize = 26.dp, fontSize = 15, tracking = 5f)
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(PremiumGlass).border(.7.dp, PremiumHairline, CircleShape),
                ) {
                    ZyvorIcon("settings", size = 18.dp, color = ZyvorOnSurface)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(66.dp).clip(CircleShape)
                        .background(PremiumGlassRaised)
                        .border(1.2.dp, ZyvorPlatinum.copy(alpha = .55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    DeveloperAvatar(66.dp, CircleShape)
                }
                Column(Modifier.padding(start = 16.dp)) {
                    Text("Akhil Pal", color = ZyvorOnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                    Text("Cinema Without Limits.", color = ZyvorMuted, fontSize = 12.5.sp)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
        item { MoreGroupLabel("Library") }
        item {
            MoreRow("Watchlist & History", R.drawable.watch_bookmark) { onOpenLibrary() }
            MoreRow("Downloads", R.drawable.ic_download) { onOpenDownloads() }
            MoreRow("Notifications", R.drawable.ic_settings_notifications) { onOpenNotifications() }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item { MoreGroupLabel("Explore") }
        item {
            MoreRow("Web Series", R.drawable.ic_explore) { onOpenWebSeries() }
            MoreRow("Anime", "film") { onOpenAnime() }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item { MoreGroupLabel("Playback") }
        item {
            MoreRow("Playback Preferences", R.drawable.ic_settings_streaming_quality) { onOpen(MorePage.Playback) }
            MoreRow("Subtitle & Language", R.drawable.settings_captions) { onOpen(MorePage.Subtitles) }
            MoreRow("Appearance", R.drawable.ic_settings_liquid_glass) { onOpen(MorePage.Appearance) }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item { MoreGroupLabel("Sources") }
        item {
            MoreRow("Provider Manager", R.drawable.provider_sources) { onOpen(MorePage.Providers) }
            MoreRow("Provider Diagnostics", R.drawable.provider_test) { onOpen(MorePage.Diagnostics) }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item { MoreGroupLabel("ZYVOR") }
        item {
            MoreRow("About ZYVOR", R.drawable.ic_settings_about) { onOpen(MorePage.About) }
            MoreRow("Rate ZYVOR", "star") { onRate() }
            MoreRow("Check for updates", "download") { onCheckUpdates() }
            MoreRow("Help & Support", R.drawable.ic_settings_notifications) { onOpen(MorePage.Help) }
            MoreRow(if (lightMode) "Switch to dark theme" else "Switch to light theme",
                if (lightMode) "moon" else "sun") { onToggleTheme() }
        }
        item {
            Spacer(Modifier.height(26.dp))
            Text(
                "ZYVOR ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                Modifier.fillMaxWidth(),
                color = ZyvorMuted.copy(alpha = .7f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                letterSpacing = .6.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Developed by Akhil Pal",
                Modifier.fillMaxWidth(),
                color = ZyvorMuted.copy(alpha = .55f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun DeveloperAvatar(size: Dp, shape: Shape) {
    Image(
        painterResource(R.drawable.developer_portrait), "Akhil Pal",
        Modifier.size(size).clip(shape), contentScale = ContentScale.Crop,
    )
}

@Composable
private fun MoreGroupLabel(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(start = 4.dp, bottom = 8.dp),
        color = ZyvorMuted,
        fontSize = 11.sp,
        letterSpacing = .9.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun MoreRow(
    title: String,
    iconDescription: Any,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(PremiumTileShape)
            .background(PremiumGlass.copy(alpha = if (isZyvorLightMode) 1f else .88f))
            .border(.7.dp, PremiumHairline, PremiumTileShape)
            .pressAction(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(PremiumGlassRaised),
            contentAlignment = Alignment.Center,
        ) {
            when (iconDescription) {
                is Int -> Icon(painterResource(iconDescription), null, Modifier.size(17.dp), tint = ZyvorOnSurface)
                is String -> ZyvorIcon(iconDescription, size = 18.dp, color = ZyvorOnSurface)
            }
        }
        Text(
            title, Modifier.weight(1f).padding(start = 14.dp),
            color = ZyvorOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium,
        )
        ZyvorIcon("chevron_left", size = 15.dp, color = ZyvorMuted)
    }
    Spacer(Modifier.height(8.dp))
}

/* ------------------------------------------------------------------ */
/* Watchlist / History                                                 */
/* ------------------------------------------------------------------ */

@Composable
internal fun LibraryScreen(
    movies: List<Movie>,
    providers: List<ProviderContentRef>,
    history: List<ContinueWatchingEntry>,
    onMovie: (Movie) -> Unit,
    onProvider: (ProviderContentRef) -> Unit,
    onResume: (ContinueWatchingEntry) -> Unit,
    onRemoveHistory: (ContinueWatchingEntry) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding()) {
        Text(
            "Watchlist", Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
            color = ZyvorOnSurface, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.9).sp,
        )
        Text(
            "Saved titles and everything you watched",
            Modifier.padding(start = 20.dp, top = 2.dp, bottom = 14.dp),
            color = ZyvorMuted, fontSize = 13.sp,
        )
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Watchlist", "History").forEachIndexed { index, label ->
                BrowseTabPill(label, selected = tab == index) { tab = index }
            }
        }
        Spacer(Modifier.height(14.dp))
        when (tab) {
            0 -> WatchlistGrid(movies, providers, onMovie, onProvider)
            else -> HistoryList(history, onResume, onRemoveHistory)
        }
    }
}

@Composable
private fun BrowseTabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Text(
        label,
        Modifier.clip(shape)
            .background(if (selected) ZyvorOnSurface else PremiumGlass)
            .border(.7.dp, if (selected) Color.Transparent else PremiumHairline, shape)
            .pressAction(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = if (selected) (if (isZyvorLightMode) Color.White else Color.Black) else ZyvorOnSurface,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun WatchlistGrid(
    movies: List<Movie>,
    providers: List<ProviderContentRef>,
    onMovie: (Movie) -> Unit,
    onProvider: (ProviderContentRef) -> Unit,
) {
    if (movies.isEmpty() && providers.isEmpty()) {
        LibraryEmptyState(
            R.drawable.watch_bookmark,
            "Your watchlist is empty",
            "Save a movie or show from its details page.",
            Modifier.fillMaxSize(),
        )
        return
    }
    LazyVerticalGrid(
        GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().springEdge(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 26.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(movies, key = { "catalog:${it.id}" }) { movie ->
            PremiumPosterTile(movie.title, movie.poster, Modifier.fillMaxWidth(), subtitle = movie.year) { onMovie(movie) }
        }
        items(providers, key = { "provider:${it.provider.value}:${it.link}" }) { ref ->
            PremiumPosterTile(
                ref.title, ref.image, Modifier.fillMaxWidth(),
                subtitle = ref.provider.displayName.ifBlank { ref.provider.value },
            ) { onProvider(ref) }
        }
    }
}

@Composable
private fun HistoryList(
    history: List<ContinueWatchingEntry>,
    onResume: (ContinueWatchingEntry) -> Unit,
    onRemove: (ContinueWatchingEntry) -> Unit,
) {
    if (history.isEmpty()) {
        LibraryEmptyState(
            R.drawable.ic_settings_history,
            "Nothing watched yet",
            "Titles you start appear here so you can pick them up again.",
            Modifier.fillMaxSize(),
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize().springEdge(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 4.dp),
    ) {
        items(history, key = { it.resumeKey }) { entry ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(ZyvorCardShape)
                    .background(ZyvorSurface.copy(alpha = if (isZyvorLightMode) 1f else .7f))
                    .border(.5.dp, ZyvorEdge, ZyvorCardShape)
                    .pressAction { onResume(entry) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    entry.media.title,
                    Modifier.weight(1f).padding(start = 4.dp),
                    color = ZyvorOnSurface,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { onRemove(entry) }) {
                    ZyvorIcon("close", size = 16.dp, color = ZyvorMuted)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* About ZYVOR                                                         */
/* ------------------------------------------------------------------ */

@Composable
internal fun AboutZyvorScreen(
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    rating: Int = 0,
    onRate: () -> Unit = {},
) {
    val context = LocalContext.current
    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageHeader("About ZYVOR", onBack)
        LazyColumn(
            Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 30.dp),
        ) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painterResource(R.drawable.zyvor_icon), "ZYVOR",
                        Modifier.size(92.dp).clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("ZYVOR", color = ZyvorOnSurface, fontSize = 24.sp, letterSpacing = 9.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Text("Cinema Without Limits.", color = ZyvorMuted, fontSize = 13.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        color = ZyvorMuted.copy(alpha = .75f), fontSize = 12.sp,
                    )
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DeveloperAvatar(112.dp, CircleShape)
                    Spacer(Modifier.height(10.dp))
                    Text("Akhil Pal", color = ZyvorOnSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Creator and maintainer", color = ZyvorMuted, fontSize = 12.sp)
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
            item {
                InfoCard("Developer") {
                    InfoRow("Akhil Pal", "Creator and maintainer")
                    ActionRow("GitHub", "github.com/akhilpal312-debug") { open(context.getString(R.string.developer_github)) }
                    ActionRow("Instagram", "@iamakhil_yt") { open(context.getString(R.string.developer_instagram)) }
                    ActionRow("Orion Store", "Check out ZYVOR on Orion Store") { open("https://rookieenough.github.io/Orion-Data/app/?id=zyvor") }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Application") {
                    InfoRow("Package", BuildConfig.APPLICATION_ID)
                    InfoRow("Build type", BuildConfig.BUILD_TYPE)
                    InfoRow("Minimum Android", "7.0 (API 24)")
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Support") {
                    ActionRow("Rate ZYVOR", if (rating > 0) "You rated $rating/5 · tap to change" else "Tell the developer how it feels") { onRate() }
                    ActionRow("Help & Support", "Troubleshooting and contact") { onOpenHelp() }
                    ActionRow("Provider Diagnostics", "Check source health") { onOpenDiagnostics() }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Licenses and credits") {
                    InfoRow("ZYVOR source", "MIT License — free to use, modify and share")
                    InfoRow("Media libraries", "AndroidX Media3 / ExoPlayer (Apache 2.0)")
                    InfoRow("Torrent engine", "libtorrent4j (BSD 3-Clause)")
                    InfoRow("Metadata", "Cinemeta, TMDB and provider catalogs")
                    InfoRow(
                        "Third-party content",
                        "All titles, artwork and streams belong to their respective owners. ZYVOR ships no content.",
                    )
                }
            }
        }
    }
}

@Composable
internal fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(ZyvorCardShape)
            .background(ZyvorSurface.copy(alpha = if (isZyvorLightMode) 1f else .72f))
            .border(.5.dp, ZyvorEdge, ZyvorCardShape)
            .padding(16.dp),
    ) {
        Text(title.uppercase(), color = ZyvorMuted, fontSize = 11.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(label, color = ZyvorOnSurface, fontSize = 14.sp)
        Text(value, color = ZyvorMuted, fontSize = 12.sp)
    }
}

@Composable
internal fun ActionRow(label: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressAction(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = ZyvorOnSurface, fontSize = 14.sp)
            Text(detail, color = ZyvorMuted, fontSize = 12.sp)
        }
        ZyvorIcon("chevron_left", size = 15.dp, color = ZyvorMuted)
    }
}

/* ------------------------------------------------------------------ */
/* Help & Support                                                      */
/* ------------------------------------------------------------------ */

@Composable
internal fun HelpSupportScreen(onBack: () -> Unit, onOpenDiagnostics: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageHeader("Help & Support", onBack)
        LazyColumn(
            Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 30.dp),
        ) {
            item {
                Text(
                    "Most playback problems come from a source that has moved, a provider that needs reinstalling, or a stream that needs a different decoder.",
                    color = ZyvorMuted, fontSize = 13.sp, lineHeight = 19.sp,
                )
                Spacer(Modifier.height(16.dp))
            }
            item {
                InfoCard("Troubleshooting") {
                    HelpItem("A title won't play", "Open Provider Diagnostics, run a health check on the source you are using, then retry. Some streams need a different audio track or decoder — try the audio menu in the player.")
                    HelpItem("Search shows no results", "Check that at least one provider is enabled. Metadata search (Cinemeta) still returns matches when providers are offline.")
                    HelpItem("Downloads stay queued", "Downloads run in the background. Check battery restrictions and that storage is available, then resume from Downloads.")
                    HelpItem("Provider fails to install", "The provider manifest must be reachable over HTTPS. A provider that the author has broken will report the error in Diagnostics instead of appearing healthy.")
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Diagnostics") {
                    ActionRow("Open Provider Diagnostics", "Status, last error and features") { onOpenDiagnostics() }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Contact the developer") {
                    ActionRow("GitHub", "Report an issue") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(R.string.developer_github))))
                        }
                    }
                    ActionRow("Instagram", "@iamakhil_yt") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(R.string.developer_instagram))))
                        }
                    }
                    InfoRow("ZYVOR ships no media", "Content availability depends on the providers you choose to install.")
                }
            }
        }
    }
}

@Composable
private fun HelpItem(title: String, body: String) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            Modifier.fillMaxWidth().pressAction { open = !open }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), color = ZyvorOnSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            ZyvorIcon("chevron_left", size = 14.dp, color = ZyvorMuted)
        }
        AnimatedVisibility(open) {
            Text(body, color = ZyvorMuted, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* Provider diagnostics                                                */
/* ------------------------------------------------------------------ */

@Composable
internal fun ProviderDiagnosticsScreen(manager: NativeProviderManager, onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { ProviderHealthStore(context) }
    val providers = remember { mutableStateOf(manager.repository.installedProviders()) }
    var results by remember { mutableStateOf(store.all()) }
    val running = remember { mutableStateMapOf<String, Boolean>() }
    val scope = rememberCoroutineScope()

    fun refreshList() { providers.value = manager.repository.installedProviders() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageHeader("Provider Diagnostics", onBack)
        LazyColumn(
            Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        ) {
            item {
                Text(
                    "\"Healthy\" means the provider returned a catalog, metadata and a stream in the last check. Providers are never marked working without a successful run.",
                    color = ZyvorMuted, fontSize = 12.sp, lineHeight = 17.sp,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            if (providers.value.isEmpty()) item {
                LibraryEmptyState(
                    R.drawable.provider_sources, "No providers installed",
                    "Install a provider from Provider Manager, then return here.",
                    Modifier.fillMaxWidth().height(240.dp),
                )
            }
            items(providers.value, key = { it.value + it.source.author }) { provider ->
                val key = "${provider.source.author}:${provider.value}"
                val health = results[key]
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(ZyvorCardShape)
                        .background(ZyvorSurface.copy(alpha = if (isZyvorLightMode) 1f else .7f))
                        .border(.5.dp, ZyvorEdge, ZyvorCardShape)
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(provider.displayName, color = ZyvorOnSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${provider.value} · v${provider.version.ifBlank { "—" }} · ${provider.type}",
                                color = ZyvorMuted, fontSize = 11.5.sp,
                            )
                        }
                        StatusChip(
                            when {
                                running[key] == true -> "Checking"
                                health == null -> "Untested"
                                health.ok -> "Healthy"
                                else -> "Failed"
                            },
                            when {
                                running[key] == true -> StatusTone.Neutral
                                health == null -> StatusTone.Neutral
                                health.ok -> StatusTone.Good
                                else -> StatusTone.Bad
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    DiagnosticRow("Installed", "Yes")
                    DiagnosticRow("Enabled", if (provider.disabled) "No — disabled by author or you" else "Yes")
                    DiagnosticRow("Runtime", "JavaScript in sandboxed WebView (ES5-compatible)")
                    DiagnosticRow("Features", if (health?.features.isNullOrBlank()) "Not probed yet" else health.features)
                    DiagnosticRow("Last result", health?.let { if (it.ok) it.message else it.message } ?: "Never checked")
                    DiagnosticRow("Last error", health?.error?.takeIf { it.isNotBlank() } ?: "None recorded")
                    DiagnosticRow("Last successful response", health?.at?.let { formatTime(it) } ?: "None")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                running[key] = true
                                scope.launch {
                                    val outcome = runCatching {
                                        kotlinx.coroutines.withTimeout(45_000) { manager.testProvider(provider) {} }
                                    }
                                    val report = outcome.fold(
                                        onSuccess = { ProviderHealth(ok = true, message = it, error = "", at = System.currentTimeMillis(), features = "catalog, meta, stream") },
                                        onFailure = { ProviderHealth(ok = false, message = "Health check failed", error = it.localizedMessage ?: it::class.java.simpleName, at = System.currentTimeMillis(), features = "") },
                                    )
                                    results = store.put(key, report)
                                    running[key] = false
                                }
                            },
                            enabled = running[key] != true,
                            shape = CircleShape,
                        ) { Text(if (running[key] == true) "Checking…" else "Run health check", fontSize = 12.sp) }
                        OutlinedButton(onClick = { refreshList() }, shape = CircleShape) {
                            Text("Refresh", fontSize = 12.sp)
                        }
                    }
                }
            }
            item {
                TextButton(onClick = { results = store.clear() }) { Text("Clear diagnostics", color = ZyvorMuted) }
                Spacer(Modifier.height(18.dp))
                Text(
                    "ZYVOR ships no content and does not host, index or mirror any media. Each provider is a third-party module; availability, legality and accuracy are the provider author's responsibility.",
                    color = ZyvorMuted.copy(alpha = .8f), fontSize = 11.sp, lineHeight = 16.sp,
                )
            }
        }
    }
}

private enum class StatusTone { Good, Bad, Neutral }

@Composable
private fun StatusChip(label: String, tone: StatusTone) {
    val (bg, fg) = when (tone) {
        StatusTone.Good -> Color(0xFF1F3A2C) to Color(0xFFA8E0C0)
        StatusTone.Bad -> Color(0xFF3A2222) to Color(0xFFE7B4B4)
        StatusTone.Neutral -> ZyvorRaised to ZyvorMuted
    }
    Text(
        label,
        Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.5.dp)) {
        Text(label, Modifier.width(136.dp), color = ZyvorMuted, fontSize = 11.5.sp)
        Text(value, Modifier.weight(1f), color = ZyvorOnSurface.copy(alpha = .9f), fontSize = 11.5.sp)
    }
}

private fun formatTime(at: Long): String {
    val format = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault())
    return format.format(java.util.Date(at))
}
