package com.akhilpal.zyvor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akhilpal.zyvor.NativeProviderManager
import com.akhilpal.zyvor.ProviderContentRef
import com.akhilpal.zyvor.ProviderExtension
import com.akhilpal.zyvor.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Anime discovery across every installed and enabled provider.
 *
 * Only real provider surfaces are used: the provider's own catalogs, its own genre list and its
 * own search endpoint. Every row keeps its provider identity, so two providers that both carry a
 * show stay as two separate results. When none of the installed providers publish anime content
 * the screen says so instead of inventing titles.
 */
private val ANIME_KEYWORDS = listOf("anime", "animation", "animated", "otaku", "cartoon")

/** Genre names providers commonly publish for anime; matched against each provider's own list. */
private val ANIME_GENRES = listOf(
    "anime", "animation", "action", "adventure", "comedy", "drama", "fantasy", "horror", "isekai",
    "mecha", "music", "mystery", "romance", "school", "sci-fi", "seinen", "shoujo", "shounen",
    "slice of life", "sports", "supernatural", "thriller", "josei", "ecchi", "harem", "historical",
    "magic", "martial arts", "psychological", "military", "space", "demons", "kids", "family",
)

private data class AnimeFeedRow(val title: String, val filter: String)

private data class AnimeProviderFeed(
    val provider: ProviderExtension,
    val posts: List<ProviderContentRef> = emptyList(),
    val catalogs: List<AnimeFeedRow> = emptyList(),
    val genres: List<AnimeFeedRow> = emptyList(),
    val error: String = "",
    val loading: Boolean = true,
)

private fun isAnimeLabel(value: String?): Boolean {
    val text = value.orEmpty().lowercase()
    return ANIME_KEYWORDS.any { text.contains(it) }
}

private fun isAnimeGenre(value: String?): Boolean {
    val text = value.orEmpty().trim().lowercase()
    return text.isNotBlank() && ANIME_GENRES.any { text == it || text.contains(it) }
}

@Composable
internal fun AnimeScreen(
    manager: NativeProviderManager,
    providers: List<ProviderExtension>,
    refresh: Int,
    onSelect: (ProviderContentRef) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val enabled = remember(providers) { providers.filterNot { it.disabled } }
    val identities = remember(enabled) { enabled.map { "${it.source.author}:${it.value}:${it.version}" } }
    var feeds by remember(identities) { mutableStateOf(enabled.map { AnimeProviderFeed(it) }) }
    var loading by remember(identities) { mutableStateOf(true) }
    var attempt by remember(identities) { mutableIntStateOf(0) }
    var genre by rememberSaveable { mutableStateOf<String?>(null) }
    var providerFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var genrePosts by remember { mutableStateOf<Map<String, List<ProviderContentRef>>>(emptyMap()) }
    var genreLoading by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    LaunchedEffect(identities, refresh, attempt) {
        if (enabled.isEmpty()) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        feeds = coroutineScope {
            enabled.map { provider ->
                async(Dispatchers.IO) { loadAnimeFeed(manager, provider) }
            }.awaitAll()
        }
        loading = false
    }

    LaunchedEffect(genre, identities, refresh, feeds) {
        val selected = genre
        if (selected == null) {
            genrePosts = emptyMap()
            return@LaunchedEffect
        }
        genreLoading = true
        genrePosts = coroutineScope {
            enabled.map { provider ->
                async(Dispatchers.IO) {
                    val feed = feeds.firstOrNull { it.provider.value == provider.value && it.provider.source.author == provider.source.author }
                    val row = feed?.genres?.firstOrNull { it.title.equals(selected, ignoreCase = true) }
                    if (row == null) {
                        provider.key() to emptyList()
                    } else {
                        val posts = runCatching {
                            manager.getPosts(provider, row.filter).map { ProviderContentRef(provider, it) }
                        }.getOrDefault(emptyList())
                        provider.key() to posts
                    }
                }
            }.awaitAll()
        }.toMap()
        genreLoading = false
    }

    val allGenres = remember(feeds) {
        feeds.flatMap { it.genres }.map { it.title }.distinctBy { it.lowercase() }.sorted()
    }
    val visibleFeeds = remember(feeds, providerFilter) {
        feeds.filter { feed ->
            providerFilter == null ||
                (feed.provider.value == providerFilter)
        }
    }
    val trimmed = query.trim()
    val sections = remember(visibleFeeds, genre, genrePosts, trimmed) {
        visibleFeeds.map { feed ->
            val posts = if (genre == null) feed.posts else genrePosts[feed.provider.key()].orEmpty()
            val filtered = if (trimmed.isBlank()) posts else posts.filter { post ->
                post.title.contains(trimmed, ignoreCase = true) ||
                    post.post["type"]?.toString()?.contains(trimmed, ignoreCase = true) == true
            }
            feed to filtered
        }
    }
    val totalPosts = sections.sumOf { it.second.size }
    val failed = visibleFeeds.filter { it.error.isNotBlank() }

    Column(Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Anime",
                    color = ZyvorOnSurface,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.9).sp,
                )
                Text(
                    if (enabled.isEmpty()) "No providers enabled"
                    else "From ${enabled.size} installed provider${if (enabled.size == 1) "" else "s"}",
                    color = ZyvorMuted,
                    fontSize = 13.sp,
                )
            }
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(PremiumGlass)
                    .border(.7.dp, PremiumHairline, CircleShape)
                    .clickable(onClick = onOpenSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.provider_search),
                    "Search all titles",
                    Modifier.size(18.dp),
                    tint = ZyvorOnSurface,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search anime titles", color = ZyvorMuted, fontSize = 13.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Text(
                        "Clear",
                        Modifier.clickable { query = "" }.padding(end = 12.dp),
                        color = ZyvorMuted,
                        fontSize = 12.sp,
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ZyvorOnSurface,
                unfocusedTextColor = ZyvorOnSurface,
                focusedBorderColor = ZyvorOnSurface.copy(alpha = .40f),
                unfocusedBorderColor = PremiumHairline,
                cursorColor = ZyvorOnSurface,
            ),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterPill("All sources", selected = providerFilter == null) { providerFilter = null }
            }
            items(enabled, key = { "${it.source.author}:${it.value}" }) { provider ->
                FilterPill(
                    provider.displayName.ifBlank { provider.value },
                    selected = providerFilter == provider.value,
                ) { providerFilter = if (providerFilter == provider.value) null else provider.value }
            }
        }
        if (allGenres.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { FilterPill("All genres", selected = genre == null) { genre = null } }
                items(allGenres, key = { it }) { name ->
                    FilterPill(name, selected = genre.equals(name, ignoreCase = true)) {
                        genre = if (genre.equals(name, ignoreCase = true)) null else name
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (enabled.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AnimeEmptyState(
                        title = "No provider to browse",
                        body = "Anime is collected from the streaming providers you install. Add a provider to see its anime catalogue.",
                        primary = "Open Provider Manager",
                        onPrimary = onOpenSettings,
                    )
                }
            } else if ((loading || genreLoading) && totalPosts == 0) {
                items(9) { ZyvorShimmer(Modifier.fillMaxWidth().aspectRatio(2f / 3f), radius = 12.dp) }
            } else if (sections.all { (feed, posts) -> posts.isEmpty() && feed.error.isBlank() } && trimmed.isNotBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AnimeEmptyState(
                        title = "No match for \"$trimmed\"",
                        body = "This search covers the anime titles already loaded from your providers. Search everything instead?",
                        primary = "Search all titles",
                        onPrimary = onOpenSearch,
                    )
                }
            } else if (totalPosts == 0) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AnimeEmptyState(
                        title = "No anime found",
                        body = "Your installed providers did not return an anime catalogue${if (genre != null) " for \"$genre\"" else ""}. Anime content depends entirely on what each provider publishes.",
                        primary = "Check providers",
                        onPrimary = onOpenSettings,
                    )
                }
            } else {
                sections.forEach { (feed, posts) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "hdr-${feed.provider.key()}") {
                        ProviderSectionHeader(feed)
                    }
                    if (posts.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "empty-${feed.provider.key()}") {
                            Text(
                                feed.error.ifBlank { "No anime titles here${if (genre != null) " for $genre" else ""}." },
                                Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                color = ZyvorMuted,
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        items(posts, key = { "${it.provider.value}:${it.link}" }) { post ->
                            PremiumPosterTile(
                                title = post.title,
                                image = post.image,
                                modifier = Modifier.fillMaxWidth(),
                                subtitle = animeSubtitle(post),
                            ) { onSelect(post) }
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Open any title to see its seasons and available episodes.",
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        color = ZyvorMuted,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (failed.isNotEmpty() && totalPosts > 0) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        failed.joinToString("\n") { "${it.provider.displayName}: ${it.error}" },
                        Modifier.padding(top = 8.dp),
                        color = ZyvorMuted,
                        fontSize = 11.sp,
                    )
                }
            }
            if (attempt > 0 || failed.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(onClick = { attempt++ }) { Text("Refresh anime", color = ZyvorOnSurface) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderSectionHeader(feed: AnimeProviderFeed) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = .07f)),
            contentAlignment = Alignment.Center,
        ) {
            if (feed.provider.icon.isNotBlank()) {
                AsyncImage(
                    model = feed.provider.icon,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Text(
                    feed.provider.displayName.take(1).uppercase().ifBlank { "?" },
                    color = ZyvorOnSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                feed.provider.displayName.ifBlank { feed.provider.value }.uppercase(),
                color = ZyvorOnSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (feed.loading) "Loading anime…" else "${feed.posts.size} anime titles",
                color = ZyvorMuted,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun AnimeEmptyState(title: String, body: String, primary: String, onPrimary: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = ZyvorOnSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(
            body,
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            color = ZyvorMuted,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp,
        )
        TextButton(onClick = onPrimary) { Text(primary, color = ZyvorOnSurface) }
    }
}

private fun animeSubtitle(post: ProviderContentRef): String {
    val type = post.post["type"]?.toString().orEmpty()
    val year = post.post["year"]?.toString().orEmpty()
    return listOf(
        type.replaceFirstChar { it.uppercase() }.takeIf { it.isNotBlank() },
        year.takeIf { it.isNotBlank() && it != "null" },
        post.provider.displayName.ifBlank { post.provider.value },
    ).filterNotNull().joinToString(" · ")
}

private fun ProviderExtension.key(): String = "${source.author}:$value"

private suspend fun loadAnimeFeed(
    manager: NativeProviderManager,
    provider: ProviderExtension,
): AnimeProviderFeed = withContext(Dispatchers.IO) {
    try {
        val catalog = manager.getCatalog(provider)
        val animeCatalogs = catalog
            .map {
                AnimeFeedRow(
                    title = it["title"]?.toString()?.ifBlank { null } ?: "Anime",
                    filter = it["filter"]?.toString().orEmpty(),
                )
            }
            .filter { isAnimeLabel(it.title) || isAnimeLabel(it.filter) }
            .distinctBy { it.filter }
            .take(2)
        val genres = runCatching { manager.getGenres(provider) }.getOrDefault(emptyList())
            .map {
                AnimeFeedRow(
                    title = it["title"]?.toString()?.ifBlank { null } ?: it["filter"]?.toString().orEmpty(),
                    filter = it["filter"]?.toString().orEmpty(),
                )
            }
            .filter { it.filter.isNotBlank() && isAnimeGenre(it.title) }
            .distinctBy { it.title.lowercase() }
        val fromCatalogs = animeCatalogs.flatMap { row ->
            runCatching {
                manager.getPosts(provider, row.filter).map { ProviderContentRef(provider, it) }
            }.getOrDefault(emptyList())
        }
        // The provider's own search endpoint, used only when the catalogs are thin.
        val searched = if (fromCatalogs.size >= 12) emptyList() else {
            runCatching {
                manager.getSearchPosts(provider, "anime").map { ProviderContentRef(provider, it) }
            }.getOrDefault(emptyList())
        }
        AnimeProviderFeed(
            provider = provider,
            posts = (fromCatalogs + searched)
                .filter { it.link.isNotBlank() }
                .distinctBy { it.link },
            catalogs = animeCatalogs,
            genres = genres,
            loading = false,
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        AnimeProviderFeed(
            provider = provider,
            error = failure.localizedMessage ?: "Provider is unavailable.",
            loading = false,
        )
    }
}
