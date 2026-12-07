package com.akhilpal.zyvor.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.akhilpal.zyvor.ContentSafety
import com.akhilpal.zyvor.NativeProviderManager
import com.akhilpal.zyvor.ProviderContentRef
import com.akhilpal.zyvor.ProviderExtension
import com.akhilpal.zyvor.toContentRef
import com.akhilpal.zyvor.toJson
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * One provider's contribution to the home screen. Providers are never merged into a single
 * anonymous pool: each keeps its own header, its own catalogs and its own duplicates.
 */
private data class ProviderHomeGroup(
    val provider: ProviderExtension,
    val catalogs: List<ProviderCatalogRow> = emptyList(),
    val error: String = "",
    val loading: Boolean = true,
)

private data class ProviderCatalogRow(
    val title: String,
    val filter: String,
    val posts: List<ProviderContentRef>,
    val error: String = "",
)

/** Home catalogs loaded per provider, capped so the first paint stays quick. */
private const val HOME_CATALOG_LIMIT = 3

/**
 * Provider-wise home screen: every installed and enabled provider contributes a titled section
 * with its own poster rows, so no manual global provider switch is required. A provider filter
 * (the existing source drawer) still narrows the screen when the user asks for it.
 */
@Composable
internal fun ProviderAggregateHomeScreen(
    manager: NativeProviderManager,
    providers: List<ProviderExtension>,
    focusProvider: String?,
    refresh: Int,
    onSelect: (ProviderContentRef) -> Unit,
    onSelectGenre: (Map<String, String>) -> Unit,
    continueWatching: (@Composable () -> Unit)? = null,
    dynamicHomeScreen: Boolean = true,
    onHeroArtwork: ((String) -> Unit)? = null,
    profile: com.akhilpal.zyvor.ZyvorProfile? = null,
    onOpenProfiles: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onOpenCast: () -> Unit = {},
    isCasting: Boolean = false,
    onOpenCategory: (HomeCategory) -> Unit = {},
) {
    val context = LocalContext.current
    val enabled = remember(providers, focusProvider) {
        providers.filter { !it.disabled && (focusProvider == null || it.value == focusProvider) }
    }
    val identities = remember(enabled) { enabled.map { "${it.source.author}:${it.value}:${it.version}" } }
    var groups by remember(identities) {
        mutableStateOf(enabled.map { provider -> groupFromCache(context, provider) })
    }
    var loadingAll by remember(identities) { mutableStateOf(groups.all { it.catalogs.isEmpty() }) }
    var attempt by remember(identities) { mutableIntStateOf(0) }
    var lastRefresh by rememberSaveable(identities) { mutableIntStateOf(-1) }

    LaunchedEffect(identities, refresh, attempt) {
        if (enabled.isEmpty()) {
            loadingAll = false
            return@LaunchedEffect
        }
        if (lastRefresh == refresh && attempt == 0 && groups.any { it.catalogs.isNotEmpty() }) {
            loadingAll = false
            return@LaunchedEffect
        }
        loadingAll = groups.all { it.catalogs.isEmpty() }
        val loaded = coroutineScope {
            enabled.map { provider ->
                async(Dispatchers.IO) { loadProvider(manager, provider) }
            }.awaitAll()
        }
        // Keep a single failing provider from emptying the screen: errors stay on their own section.
        groups = loaded
        loaded.forEach { group -> if (group.catalogs.isNotEmpty()) saveGroup(context, group) }
        loadingAll = false
        lastRefresh = refresh
    }

    // A fresh seed per launch: the hero and the card rows lead with different titles every time
    // the app is opened, instead of always starting on the same catalogue position.
    val launchSeed = remember { kotlin.random.Random.nextLong() }
    val allPosts = remember(groups, launchSeed) {
        // Round-robin across providers so the hero deck reflects the whole library, while each
        // provider's own section below still keeps its titles and duplicates intact.
        val perProvider = groups.map { group ->
            group.catalogs.flatMap { it.posts }.distinctBy { it.provider.value to it.link }
        }
        val longest = perProvider.maxOfOrNull { it.size } ?: 0
        buildList {
            for (index in 0 until longest) {
                perProvider.forEach { posts -> posts.getOrNull(index)?.let { add(it) } }
            }
        }.shuffled(kotlin.random.Random(launchSeed))
    }
    val deck = remember(allPosts) { allPosts.take(6) }
    val forYou = remember(allPosts) { allPosts.drop(deck.size).take(24) }
    val shelves = remember(groups, launchSeed) {
        val shelfRandom = kotlin.random.Random(launchSeed xor 0x5DEECE66DL)
        groups.flatMap { group ->
            group.catalogs
                .filter { row -> row.posts.isNotEmpty() }
                .map { row ->
                    HomeShelf(
                        title = row.title,
                        filter = row.filter,
                        posts = row.posts.shuffled(shelfRandom),
                        providerLabel = group.provider.displayName.ifBlank { group.provider.value },
                        providerIcon = group.provider.icon,
                        providerKey = "${group.provider.source.author}:${group.provider.value}",
                    )
                }
        }
    }
    val errors = remember(groups) {
        groups.filter { it.error.isNotBlank() }.map { "${it.provider.displayName.ifBlank { it.provider.value }}: ${it.error}" }
    }
    val firstCollection = groups.firstOrNull { it.catalogs.any { row -> row.posts.isNotEmpty() } }
        ?.let { group -> group.catalogs.first { it.posts.isNotEmpty() } to group.provider }

    val defaultBg = androidx.compose.material3.MaterialTheme.colorScheme.background
    val palette = if (dynamicHomeScreen) {
        rememberSynopsisPalette(deck.firstOrNull()?.image.orEmpty(), defaultBg)
    } else {
        val defaultAccent = ZyvorOnSurface
        remember(defaultBg, defaultAccent) { SynopsisPalette(defaultBg, defaultAccent, 0.26f) }
    }

    LiquidHomeScreen(
        deck = deck,
        forYou = forYou,
        shelves = shelves,
        loading = loadingAll,
        error = when {
            enabled.isEmpty() -> "No provider is installed or enabled. Open Provider Manager to add one."
            errors.isNotEmpty() -> errors.joinToString("\n")
            else -> null
        },
        resetKey = identities.joinToString("|") + "#" + refresh,
        accent = palette.accent,
        dynamicWash = if (dynamicHomeScreen) palette.wash else null,
        continueWatching = continueWatching,
        loadMeta = { item -> runCatching { manager.getMeta(item.provider, item.link) }.getOrNull() },
        onCoverArtwork = { onHeroArtwork?.invoke(it) },
        onSelect = onSelect,
        onSeeAll = firstCollection?.let { (row, provider) ->
            {
                onSelectGenre(
                    mapOf(
                        "provider" to provider.value,
                        "title" to row.title,
                        "filter" to row.filter,
                    ),
                )
            }
        },
        onGenres = null,
        onShelfAll = { shelf ->
            onSelectGenre(
                mapOf(
                    "provider" to shelf.posts.firstOrNull()?.provider?.value.orEmpty(),
                    "title" to shelf.title,
                    "filter" to shelf.filter,
                ),
            )
        },
        onRetry = {
            lastRefresh = -1
            attempt++
        },
        onCategory = onOpenCategory,
        onOpenSearch = onOpenSearch,
        onOpenNotifications = onOpenNotifications,
        onOpenMenu = onOpenMenu,
        onOpenCast = onOpenCast,
        isCasting = isCasting,
        profile = profile,
        onOpenProfiles = onOpenProfiles,
    )
}

private suspend fun loadProvider(
    manager: NativeProviderManager,
    provider: ProviderExtension,
): ProviderHomeGroup {
    return try {
        val catalog = manager.getCatalog(provider)
        if (catalog.isEmpty()) {
            return ProviderHomeGroup(provider, emptyList(), "This provider exposes no catalogs.", false)
        }
        val rows = catalog
            .map { item ->
                ProviderCatalogRow(
                    title = item["title"]?.toString()?.ifBlank { null } ?: "Movies",
                    filter = item["filter"]?.toString().orEmpty(),
                    posts = emptyList(),
                )
            }
            .distinctBy { it.title to it.filter }
            .take(HOME_CATALOG_LIMIT)
        val loaded = rows.map { row ->
            try {
                val posts = manager.getPosts(provider, row.filter)
                    .map { ProviderContentRef(provider, it) }
                    .filter { it.link.isNotBlank() }
                row.copy(posts = posts)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                row.copy(error = failure.localizedMessage ?: "Provider is unavailable.")
            }
        }
        ProviderHomeGroup(
            provider = provider,
            catalogs = loaded,
            error = "",
            loading = false,
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        // A failed provider must not blank the home screen; its section reports the failure.
        ProviderHomeGroup(
            provider = provider,
            catalogs = emptyList(),
            error = failure.localizedMessage ?: "Provider is unavailable.",
            loading = false,
        )
    }
}

private fun readGroupCache(context: Context, provider: ProviderExtension): ProviderHomeGroup? = runCatching {
    val key = "${provider.source.author}:${provider.value}:${provider.version}"
    val raw = context.getSharedPreferences("provider-home-cache", 0).getString(key, null) ?: return null
    val json = JSONObject(raw)
    val catalogs = json.optJSONArray("catalogs") ?: JSONArray()
    val rows = (0 until catalogs.length()).mapNotNull { index ->
        val item = catalogs.optJSONObject(index) ?: return@mapNotNull null
        val posts = item.optJSONArray("posts") ?: JSONArray()
        val cached = (0 until posts.length()).mapNotNull { postIndex ->
            posts.optJSONObject(postIndex)?.toContentRef()?.copy(provider = provider)
        }.filterNot { ContentSafety.isBlockedPost(it.post) }
        ProviderCatalogRow(
            title = item.optString("title", "Movies"),
            filter = item.optString("filter"),
            posts = cached,
        )
    }.filterNot { ContentSafety.isBlockedText(it.title, it.filter) }
    if (rows.isEmpty()) null else ProviderHomeGroup(provider, rows, "", false)
}.getOrNull()

private fun groupFromCache(context: Context, provider: ProviderExtension): ProviderHomeGroup =
    readGroupCache(context, provider) ?: ProviderHomeGroup(provider, emptyList(), "", true)

private fun saveGroup(context: Context, group: ProviderHomeGroup) {
    if (group.catalogs.isEmpty()) return
    val key = "${group.provider.source.author}:${group.provider.value}:${group.provider.version}"
    val json = JSONObject().put("hasGenres", false).put("catalogs", JSONArray().apply {
        group.catalogs.forEach { catalog ->
            put(
                JSONObject()
                    .put("title", catalog.title)
                    .put("filter", catalog.filter)
                    .put("posts", JSONArray().apply { catalog.posts.forEach { put(it.toJson()) } }),
            )
        }
    })
    context.getSharedPreferences("provider-home-cache", 0).edit().putString(key, json.toString()).apply()
}

/** Refresh provider rows after an install or removal without waiting for a full app restart. */
internal fun installedHomeProviders(manager: NativeProviderManager): List<ProviderExtension> =
    manager.repository.installedProviders()
