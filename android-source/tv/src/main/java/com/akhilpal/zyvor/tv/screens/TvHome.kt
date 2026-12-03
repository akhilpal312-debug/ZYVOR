package com.akhilpal.zyvor.tv.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akhilpal.zyvor.tv.Movie
import com.akhilpal.zyvor.tv.NativeProviderManager
import com.akhilpal.zyvor.tv.ProviderExtension
import com.akhilpal.zyvor.tv.browseMoviesByGenre
import com.akhilpal.zyvor.tv.data.TvPrefs
import com.akhilpal.zyvor.tv.data.TvProgressStore
import com.akhilpal.zyvor.tv.data.TvWatchlistStore
import com.akhilpal.zyvor.tv.fetchTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TvBrowseKind(val title: String, val subtitle: String) {
    Movies("Movies", "Feature films from the ZYVOR catalog"),
    Shows("TV Shows", "Series and seasons"),
    WebSeries("Web Series", "Web series catalogs published by your providers"),
    Anime("Anime", "Anime catalogs published by your providers"),
}

@Composable
internal fun TvHomeScreen(
    prefs: TvPrefs,
    watchlistStore: TvWatchlistStore,
    progressStore: TvProgressStore,
    onOpen: (Movie) -> Unit,
    onResume: (Movie) -> Unit,
    onOpenRoute: (TvHomeRoute) -> Unit,
) {
    var movies by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var series by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadToken by remember { mutableStateOf(0) }
    var continueWatching by remember { mutableStateOf(progressStore.all()) }

    LaunchedEffect(reloadToken) {
        loading = true
        error = null
        val outcome = withContext(Dispatchers.IO) {
            runCatching { fetchTop("movie", 0) to fetchTop("series", 0) }
        }
        outcome
            .onSuccess { (topMovies, topSeries) ->
                movies = topMovies
                series = topSeries
                loading = false
            }
            .onFailure {
                error = it.localizedMessage ?: "The catalog is unreachable."
                loading = false
            }
    }

    LaunchedEffect(Unit) { continueWatching = progressStore.all() }

    val hero = movies.firstOrNull()

    Box(Modifier.fillMaxSize().background(TvColors.Midnight)) {
        if (hero != null) {
            AsyncImage(
                model = hero.backdrop.ifBlank { hero.poster },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(470.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(470.dp)
                    .background(
                        Brush.horizontalGradient(
                            0f to TvColors.Midnight,
                            0.45f to TvColors.Midnight.copy(alpha = 0.72f),
                            1f to Color.Transparent,
                        ),
                    ),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(470.dp)
                    .background(
                        Brush.verticalGradient(
                            0.5f to Color.Transparent,
                            1f to TvColors.Midnight,
                        ),
                    ),
            )
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item("hero") {
                if (hero != null) {
                    TvHomeHero(movie = hero, onPlay = { onOpen(hero) }, onDetails = { onOpen(hero) })
                } else if (loading) {
                    Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
                        Text("Loading the ZYVOR catalog…", style = TvText.body, color = TvColors.Muted)
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Catalog unavailable", style = TvText.title)
                            Spacer(Modifier.height(8.dp))
                            Text(error ?: "Check the network connection.", style = TvText.body, color = TvColors.Muted)
                            Spacer(Modifier.height(18.dp))
                            TvActionButton("Try again", primary = true) { reloadToken++ }
                        }
                    }
                }
            }

            if (prefs.showContinueWatching && continueWatching.isNotEmpty()) {
                item("continue") {
                    TvSectionHeader("Continue Watching", "Pick up where you left off") {
                        onOpenRoute(TvHomeRoute.ContinueWatching)
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 280.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(continueWatching, key = { it.movie.id }) { entry ->
                            TvContinueCard(entry.movie, entry.fraction, { onResume(entry.movie) })
                        }
                    }
                }
            }

            if (movies.isNotEmpty()) {
                item("trending") {
                    TvRail(
                        title = "Trending Now",
                        movies = movies.take(18),
                        onOpen = onOpen,
                        onSeeAll = { onOpenRoute(TvHomeRoute.Movies) },
                    )
                }
            }

            if (series.isNotEmpty()) {
                item("series") {
                    TvRail(
                        title = "New on TV",
                        movies = series.take(18),
                        onOpen = onOpen,
                        onSeeAll = { onOpenRoute(TvHomeRoute.Shows) },
                    )
                }
            }

            if (movies.size > 18) {
                item("popular") {
                    TvRail(
                        title = "Popular Movies",
                        movies = movies.drop(12).take(24),
                        onOpen = onOpen,
                        onSeeAll = { onOpenRoute(TvHomeRoute.Movies) },
                    )
                }
            }

            if (watchlistStore.all().isNotEmpty()) {
                item("watchlist") {
                    TvRail(
                        title = "My Watchlist",
                        movies = watchlistStore.all(),
                        onOpen = onOpen,
                        onSeeAll = { onOpenRoute(TvHomeRoute.Watchlist) },
                    )
                }
            }
        }
    }
}

/** Route targets used by the Home rails, mapped to real navigation in the shell. */
enum class TvHomeRoute { Movies, Shows, Watchlist, ContinueWatching }

@Composable
private fun TvHomeHero(movie: Movie, onPlay: () -> Unit, onDetails: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 280.dp, end = 60.dp, top = 96.dp, bottom = 6.dp)
            .widthIn(max = 760.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text("TOP 1 TODAY", style = TvText.tiny.copy(fontSize = 12.sp, color = TvColors.Pearl, letterSpacing = 1.5.sp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                (listOfNotNull(movie.rating.takeIf { it.isNotBlank() && it != "—" }?.let { "★ $it" }) +
                    movie.genres.take(2) +
                    listOfNotNull(movie.year.take(4).takeIf { it.isNotBlank() })).joinToString("  ·  "),
                style = TvText.meta.copy(color = TvColors.Silver),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(movie.title, style = TvText.display, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Text(
            movie.overview.ifBlank { "Details coming from your providers." },
            style = TvText.body,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TvActionButton("▶  Play", primary = true, onClick = onPlay)
            TvActionButton("More Info", onClick = onDetails)
        }
    }
}

@Composable
private fun TvContinueCard(movie: Movie, fraction: Float, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    TvFocusCard(onClick = onClick, shape = shape) { focused ->
        Box(
            Modifier
                .width(330.dp)
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(TvColors.Smoke),
        ) {
            AsyncImage(
                model = movie.backdrop.ifBlank { movie.poster },
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.82f),
                        0.7f to Color.Black.copy(alpha = 0.18f),
                        1f to Color.Transparent,
                    ),
                ),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(movie.title, style = TvText.card, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Resume · ${(fraction * 100).toInt()}%", style = TvText.tiny)
                Spacer(Modifier.height(8.dp))
                TvProgressBar(fraction, Modifier.width(300.dp), height = 4.dp)
            }
            if (focused) {
                Box(Modifier.align(Alignment.Center).size(54.dp).background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                    TvGlyph(TvGlyphKind.Play, tint = TvColors.Pearl, size = 26.dp)
                }
            }
        }
    }
}

/* ---------------------------------------------------------------------------------------
 * Browse screens: Movies / TV Shows use the catalog; Web Series / Anime use the real
 * catalogs published by the installed providers, with a catalog fallback when a provider
 * does not publish those shelves.
 * ------------------------------------------------------------------------------------- */

@Composable
internal fun TvBrowseScreen(
    kind: TvBrowseKind,
    providers: List<ProviderExtension>,
    manager: NativeProviderManager,
    onOpen: (Movie) -> Unit,
) {
    when (kind) {
        TvBrowseKind.Movies, TvBrowseKind.Shows -> TvCatalogBrowse(kind, onOpen)
        TvBrowseKind.WebSeries, TvBrowseKind.Anime -> TvProviderBrowse(kind, providers, manager, onOpen)
    }
}

private val browseGenres = listOf(
    "All", "Action", "Adventure", "Comedy", "Crime", "Drama", "Sci-Fi", "Thriller", "Horror", "Romance", "Animation",
)

@Composable
private fun TvCatalogBrowse(kind: TvBrowseKind, onOpen: (Movie) -> Unit) {
    val type = if (kind == TvBrowseKind.Movies) "movie" else "series"
    var genre by remember { mutableStateOf("All") }
    var items by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var offset by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var endReached by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(type, genre) {
        loading = true
        error = null
        offset = 0
        endReached = false
        val page = withContext(Dispatchers.IO) {
            runCatching {
                if (genre == "All") fetchTop(type, 0) else browseMoviesByGenre(genre, type, 0)
            }.getOrElse { throwable ->
                error = throwable.localizedMessage ?: "This catalog is unreachable."
                emptyList()
            }
        }
        items = page
        offset = page.size
        endReached = page.isEmpty()
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(kind.title, style = TvText.title)
                Text(kind.subtitle, style = TvText.meta)
            }
            Text("${items.size} titles", style = TvText.meta)
        }
        Spacer(Modifier.height(16.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(browseGenres) { value ->
                TvChip(value, selected = genre == value, onClick = { genre = value })
            }
        }
        Spacer(Modifier.height(18.dp))
        when {
            loading && items.isEmpty() -> TvLoading("Loading ${kind.title.lowercase()}…")
            items.isEmpty() && error != null -> TvMessage(
                "Could not load this catalog",
                error ?: "",
                actionLabel = "Retry",
                onAction = { genre = genre },
            )

            items.isEmpty() -> TvMessage("Nothing here yet", "No titles were returned for this selection.")
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(186.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                items(items, key = { it.id }) { movie ->
                    TvPosterCard(movie = movie, onClick = { onOpen(movie) }, width = 180.dp)
                }
                if (!endReached && items.isNotEmpty()) {
                    item {
                        Box(Modifier.width(180.dp).aspectRatio(2f / 3f), contentAlignment = Alignment.Center) {
                            TvActionButton(if (loadingMore) "Loading…" else "Load more") {
                                if (loadingMore) return@TvActionButton
                                loadingMore = true
                                scope.launch {
                                    val page = withContext(Dispatchers.IO) {
                                        runCatching {
                                            if (genre == "All") fetchTop(type, offset)
                                            else browseMoviesByGenre(genre, type, offset)
                                        }.getOrDefault(emptyList())
                                    }
                                    val fresh = page.filterNot { candidate -> items.any { it.id == candidate.id } }
                                    items = items + fresh
                                    offset += page.size
                                    endReached = page.isEmpty() || fresh.isEmpty()
                                    loadingMore = false
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvProviderBrowse(
    kind: TvBrowseKind,
    providers: List<ProviderExtension>,
    manager: NativeProviderManager,
    onOpen: (Movie) -> Unit,
) {
    val enabled = remember(providers) { providers.filterNot { it.disabled } }
    var catalogs by remember { mutableStateOf<List<String>>(emptyList()) }
    var catalogIndex by remember { mutableStateOf(0) }
    var posts by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var page by remember { mutableStateOf(1) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    val preferred = remember(kind, catalogs) {
        val matcher = if (kind == TvBrowseKind.Anime) Regex("anime", RegexOption.IGNORE_CASE) else Regex("web\\s*series", RegexOption.IGNORE_CASE)
        val hit = catalogs.indexOfFirst { matcher.containsMatchIn(it) }
        if (hit >= 0) hit else 0
    }

    LaunchedEffect(enabled, kind) {
        if (enabled.isEmpty()) return@LaunchedEffect
        loading = true
        catalogs = withContext(Dispatchers.IO) {
            runCatching {
                enabled.flatMap { provider -> manager.getCatalog(provider).mapNotNull { it["title"]?.toString() } }
                    .distinct()
            }.getOrDefault(emptyList())
        }
        loading = false
    }

    LaunchedEffect(reload, catalogIndex, catalogs, enabled) {
        if (enabled.isEmpty() || catalogs.isEmpty()) return@LaunchedEffect
        loading = true
        error = null
        val outcome = withContext(Dispatchers.IO) {
            runCatching {
                val filterName = catalogs.getOrNull(catalogIndex).orEmpty()
                val collected = mutableListOf<Map<String, Any?>>()
                for (provider in enabled) {
                    val catalogsOfProvider = runCatching { manager.getCatalog(provider) }.getOrDefault(emptyList())
                    val match = catalogsOfProvider.firstOrNull { it["title"]?.toString() == filterName }
                        ?: catalogsOfProvider.firstOrNull()
                    if (match == null) continue
                    val filter = match["filter"]?.toString().orEmpty()
                    collected += runCatching { manager.getPosts(provider, filter, 1) }.getOrDefault(emptyList())
                }
                collected
                    .distinctBy { it["link"]?.toString().orEmpty() }
                    .mapNotNull { row ->
                        val link = row["link"]?.toString().orEmpty()
                        val title = row["title"]?.toString().orEmpty()
                        if (link.isBlank() || title.isBlank()) null
                        else Movie(
                            id = link,
                            title = title,
                            poster = row["image"]?.toString().orEmpty(),
                            backdrop = row["image"]?.toString().orEmpty(),
                            overview = "",
                            rating = row["rating"]?.toString().orEmpty(),
                            type = if (kind == TvBrowseKind.Anime) "series" else "series",
                            year = row["year"]?.toString().orEmpty(),
                        )
                    }
            }
        }
        outcome
            .onSuccess { posts = it; page = 1 }
            .onFailure { error = it.localizedMessage ?: "Provider catalog request failed." }
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Column {
            Text(kind.title, style = TvText.title)
            Text(kind.subtitle, style = TvText.meta)
        }
        Spacer(Modifier.height(16.dp))
        if (catalogs.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(catalogs) { name ->
                    val index = catalogs.indexOf(name)
                    TvChip(name, selected = index == catalogIndex, onClick = { catalogIndex = index })
                }
            }
            Spacer(Modifier.height(18.dp))
        }
        when {
            enabled.isEmpty() -> TvMessage(
                "No providers installed",
                "Open Providers to install a provider, then come back to this catalog.",
            )

            loading && posts.isEmpty() -> TvLoading("Asking your providers…")
            posts.isEmpty() -> TvMessage(
                "No titles returned",
                error ?: "Your providers did not publish titles in this catalog.",
                actionLabel = "Retry",
                onAction = { reload++ },
            )

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(186.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                items(posts, key = { it.id }) { movie ->
                    TvPosterCard(movie = movie, onClick = { onOpen(movie) }, width = 180.dp)
                }
            }
        }
    }
}
