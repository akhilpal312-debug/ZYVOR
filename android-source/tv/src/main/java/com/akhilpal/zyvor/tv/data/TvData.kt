package com.akhilpal.zyvor.tv.data

import android.content.Context
import com.akhilpal.zyvor.tv.Movie
import com.akhilpal.zyvor.tv.NativeProviderManager
import com.akhilpal.zyvor.tv.ProviderExtension
import com.akhilpal.zyvor.tv.Source
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/* ---------------------------------------------------------------------------------------
 * ZYVOR TV settings
 * ------------------------------------------------------------------------------------- */

class TvPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zyvor-tv-settings", Context.MODE_PRIVATE)

    private fun bool(key: String, fallback: Boolean) = prefs.getBoolean(key, fallback)
    private fun put(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()

    var splashEnabled: Boolean
        get() = bool("splash_enabled", true)
        set(value) = put("splash_enabled", value)

    var autoplayNext: Boolean
        get() = bool("autoplay_next", true)
        set(value) = put("autoplay_next", value)

    var resumePlayback: Boolean
        get() = bool("resume_playback", true)
        set(value) = put("resume_playback", value)

    var showContinueWatching: Boolean
        get() = bool("continue_watching", true)
        set(value) = put("continue_watching", value)

    var notificationsEnabled: Boolean
        get() = bool("notifications_enabled", true)
        set(value) = put("notifications_enabled", value)

    var pictureInPicture: Boolean
        get() = bool("picture_in_picture", true)
        set(value) = put("picture_in_picture", value)

    var seekStepSeconds: Int
        get() = prefs.getInt("seek_step", 10)
        set(value) = prefs.edit().putInt("seek_step", value).apply()

    var defaultSpeed: Float
        get() = prefs.getFloat("default_speed", 1f)
        set(value) = prefs.edit().putFloat("default_speed", value).apply()

    var preferredAudio: String
        get() = prefs.getString("preferred_audio", "Auto") ?: "Auto"
        set(value) = prefs.edit().putString("preferred_audio", value).apply()

    var subtitleLanguage: String
        get() = prefs.getString("subtitle_language", "Auto") ?: "Auto"
        set(value) = prefs.edit().putString("subtitle_language", value).apply()

    var subtitlesEnabled: Boolean
        get() = bool("subtitles_enabled", true)
        set(value) = put("subtitles_enabled", value)

    var subtitleSizeSp: Float
        get() = prefs.getFloat("subtitle_size", 22f)
        set(value) = prefs.edit().putFloat("subtitle_size", value).apply()

    var subtitleOpacity: Float
        get() = prefs.getFloat("subtitle_opacity", 1f)
        set(value) = prefs.edit().putFloat("subtitle_opacity", value).apply()

    var profileName: String
        get() = prefs.getString("profile_name", "Akhil Pal") ?: "Akhil Pal"
        set(value) = prefs.edit().putString("profile_name", value).apply()

    var avatarIndex: Int
        get() = prefs.getInt("avatar_index", 0)
        set(value) = prefs.edit().putInt("avatar_index", value).apply()

    var disabledProviders: Set<String>
        get() = prefs.getStringSet("disabled_providers", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("disabled_providers", value).apply()
}

/* ---------------------------------------------------------------------------------------
 * Movie serialisation shared by the TV library stores
 * ------------------------------------------------------------------------------------- */

private fun Movie.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("poster", poster)
    .put("backdrop", backdrop)
    .put("overview", overview)
    .put("rating", rating)
    .put("type", type)
    .put("year", year)
    .put("genres", JSONArray(genres))
    .put("languages", JSONArray(languages))

private fun JSONObject.toMovie(): Movie? = runCatching {
    val title = optString("title")
    if (title.isBlank()) null else Movie(
        id = optString("id"),
        title = title,
        poster = optString("poster"),
        backdrop = optString("backdrop"),
        overview = optString("overview"),
        rating = optString("rating"),
        type = optString("type", "movie"),
        year = optString("year"),
        genres = optJSONArray("genres").toStringList(),
        languages = optJSONArray("languages").toStringList(),
    )
}.getOrNull()

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
}

/* ---------------------------------------------------------------------------------------
 * Watchlist, history, continue watching, notifications
 * ------------------------------------------------------------------------------------- */

class TvWatchlistStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zyvor-tv-watchlist", Context.MODE_PRIVATE)

    fun all(): List<Movie> = runCatching {
        val rows = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
        (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.toMovie() }
    }.getOrDefault(emptyList())

    fun contains(id: String): Boolean = all().any { it.id == id }

    fun toggle(movie: Movie): List<Movie> {
        val current = all()
        val updated = if (current.any { it.id == movie.id }) current.filterNot { it.id == movie.id } else current + movie
        write(updated)
        return updated
    }

    fun remove(movie: Movie): List<Movie> = all().filterNot { it.id == movie.id }.also { write(it) }

    private fun write(items: List<Movie>) {
        prefs.edit().putString(KEY, JSONArray().apply { items.forEach { put(it.toJson()) } }.toString()).apply()
    }

    private companion object {
        const val KEY = "items"
    }
}

data class TvHistoryEntry(val movie: Movie, val watchedAt: Long)

class TvHistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zyvor-tv-history", Context.MODE_PRIVATE)

    fun all(): List<TvHistoryEntry> = runCatching {
        val rows = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
        (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            row.optJSONObject("movie")?.toMovie()?.let { TvHistoryEntry(it, row.optLong("at")) }
        }
    }.getOrDefault(emptyList())

    fun record(movie: Movie): List<TvHistoryEntry> {
        val updated = (listOf(TvHistoryEntry(movie, System.currentTimeMillis())) +
            all().filterNot { it.movie.id == movie.id }).take(60)
        prefs.edit().putString(
            KEY,
            JSONArray().apply {
                updated.forEach { put(JSONObject().put("movie", it.movie.toJson()).put("at", it.watchedAt)) }
            }.toString(),
        ).apply()
        return updated
    }

    fun clear(): List<TvHistoryEntry> {
        prefs.edit().remove(KEY).apply()
        return emptyList()
    }

    private companion object {
        const val KEY = "items"
    }
}

data class TvProgressEntry(
    val movie: Movie,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    val fraction: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

class TvProgressStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zyvor-tv-progress", Context.MODE_PRIVATE)

    fun save(movie: Movie, positionMs: Long, durationMs: Long) {
        if (positionMs <= 0L || durationMs <= 0L) return
        val finished = positionMs >= durationMs - 15_000L
        if (finished) {
            prefs.edit().remove(movie.id).apply()
            return
        }
        prefs.edit().putString(
            movie.id,
            JSONObject()
                .put("movie", movie.toJson())
                .put("position", positionMs)
                .put("duration", durationMs)
                .put("at", System.currentTimeMillis())
                .toString(),
        ).apply()
    }

    fun get(movie: Movie): TvProgressEntry? = all().firstOrNull { it.movie.id == movie.id }

    fun all(): List<TvProgressEntry> = prefs.all.values.mapNotNull { raw ->
        val row = runCatching { JSONObject(raw as? String ?: return@mapNotNull null) }.getOrNull() ?: return@mapNotNull null
        val movie = row.optJSONObject("movie")?.toMovie() ?: return@mapNotNull null
        TvProgressEntry(movie, row.optLong("position"), row.optLong("duration"), row.optLong("at"))
    }.sortedByDescending { it.updatedAt }

    fun remove(movie: Movie) {
        prefs.edit().remove(movie.id).apply()
    }
}

data class TvNotice(val title: String, val detail: String, val at: Long)

class TvNotificationStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zyvor-tv-notifications", Context.MODE_PRIVATE)

    fun all(): List<TvNotice> = runCatching {
        val rows = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
        (0 until rows.length()).mapNotNull { index ->
            rows.optJSONObject(index)?.let {
                TvNotice(it.optString("title"), it.optString("detail"), it.optLong("at"))
            }
        }
    }.getOrDefault(emptyList())

    fun add(title: String, detail: String): List<TvNotice> {
        val updated = (listOf(TvNotice(title, detail, System.currentTimeMillis())) + all()).take(40)
        write(updated)
        return updated
    }

    fun clear(): List<TvNotice> {
        prefs.edit().remove(KEY).apply()
        return emptyList()
    }

    private fun write(items: List<TvNotice>) {
        prefs.edit().putString(
            KEY,
            JSONArray().apply {
                items.forEach {
                    put(JSONObject().put("title", it.title).put("detail", it.detail).put("at", it.at))
                }
            }.toString(),
        ).apply()
    }

    private companion object {
        const val KEY = "items"
    }
}

/* ---------------------------------------------------------------------------------------
 * Provider engine helpers (isolated TV copy of the ZYVOR provider architecture)
 * ------------------------------------------------------------------------------------- */

internal data class TvStreamOption(
    val provider: ProviderExtension?, // null for a downloaded local file
    val label: String,
    val source: Source,
)

internal data class TvSeason(val title: String, val link: String)

internal data class TvProviderTitle(
    val provider: ProviderExtension,
    val query: String,
    val link: String,
    val title: String,
    val image: String,
    val type: String,
    val seasons: List<TvSeason>,
    val streams: List<TvStreamOption>,
)

internal data class TvLookupResult(
    val titles: List<TvProviderTitle>,
    val errors: List<String>,
    val skippedTorrents: Int = 0,
)

internal data class TvEpisodeRef(val provider: ProviderExtension, val title: String, val link: String)

/** Everything the TV player needs to start playback. */
internal data class TvPlayRequest(
    val title: String,
    val artwork: String,
    val options: List<TvStreamOption>,
    val movie: Movie? = null,
    val episodes: List<TvEpisodeRef> = emptyList(),
    val episodeIndex: Int = -1,
    val startPositionMs: Long = 0L,
    val preferredAudio: String = "Auto",
    val subtitlesEnabled: Boolean = true,
    val subtitleLanguage: String = "Auto",
)

internal fun providerKey(provider: ProviderExtension): String = "${provider.source.author}:${provider.value}"

private fun normalise(value: String): String =
    value.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

private fun bestMatch(posts: List<Map<String, Any?>>, query: String): Map<String, Any?>? {
    if (posts.isEmpty()) return null
    val wanted = normalise(query)
    val scored = posts.map { post ->
        val title = normalise(post["title"]?.toString().orEmpty())
        val score = when {
            title == wanted -> 100
            title.startsWith(wanted) -> 80
            title.contains(wanted) -> 60
            wanted.contains(title) && title.isNotBlank() -> 40
            else -> 0
        }
        post to score
    }
    return (scored.maxByOrNull { it.second }?.takeIf { it.second > 0 } ?: scored.first()).first
}

private fun streamSources(provider: ProviderExtension, streams: List<Map<String, Any?>>): Pair<List<TvStreamOption>, Int> {
    val options = mutableListOf<TvStreamOption>()
    var skipped = 0
    for (stream in streams) {
        val url = stream["link"]?.toString().orEmpty()
        if (url.isBlank()) continue
        if (url.startsWith("magnet:", true) || url.endsWith(".torrent", true)) {
            skipped++
            continue
        }
        if (!url.startsWith("http", true)) continue
        val headers = (stream["headers"] as? Map<*, *>).orEmpty()
            .entries.associate { it.key.toString() to it.value.toString() }
        val quality = listOf("quality", "title", "name", "label")
            .mapNotNull { stream[it]?.toString()?.takeIf(String::isNotBlank) }
            .firstOrNull()
        options += TvStreamOption(
            provider = provider,
            label = listOfNotNull(provider.displayName, quality).joinToString(" · "),
            source = Source(
                label = provider.displayName,
                url = url,
                headers = headers,
                type = stream["type"]?.toString().orEmpty(),
            ),
        )
    }
    return options.distinctBy { it.source.url } to skipped
}

/** Resolve installable provider streams for a catalog title, in parallel with error isolation. */
internal suspend fun lookupProviderTitles(
    manager: NativeProviderManager,
    providers: List<ProviderExtension>,
    query: String,
): TvLookupResult = coroutineScope {
    val errors = mutableListOf<String>()
    val titles = mutableListOf<TvProviderTitle>()
    val skipped = java.util.concurrent.atomic.AtomicInteger(0)
    providers.forEach { provider ->
        val deferred = async {
            runCatching {
                withTimeoutOrNull(75_000L) {
                    val posts = manager.getSearchPosts(provider, query, 1)
                    val post = bestMatch(posts, query) ?: return@withTimeoutOrNull null
                    val link = post["link"]?.toString().orEmpty()
                    if (link.isBlank()) return@withTimeoutOrNull null
                    val meta = manager.getMeta(provider, link)
                    val links: List<Map<String, Any?>> = (meta["linkList"] as? List<*>).orEmpty()
                        .mapNotNull { raw ->
                            (raw as? Map<*, *>)?.let { entry -> entry.keys.associate { key -> key.toString() to entry[key] } }
                        }
                    val seasons = links.flatMap { entry ->
                        val episodesLink = entry["episodesLink"]?.toString().orEmpty()
                        if (episodesLink.isBlank()) emptyList()
                        else listOf(TvSeason(entry["title"]?.toString().orEmpty().ifBlank { "Season" }, episodesLink))
                    }
                    val direct = links.asSequence()
                        .flatMap { (it["directLinks"] as? List<*>).orEmpty().asSequence() }
                        .mapNotNull { it as? Map<*, *> }
                        .map { entry -> entry.keys.associate { it.toString() to entry[it] } }
                        .toList()
                    val collected = mutableListOf<Map<String, Any?>>()
                    for (entry in direct) {
                        val directLink = entry["link"]?.toString().orEmpty()
                        if (directLink.isBlank()) continue
                        val type = entry["type"]?.toString().orEmpty()
                            .ifBlank { meta["type"]?.toString().orEmpty().ifBlank { "movie" } }
                        collected += manager.getStreams(provider, directLink, type)
                    }
                    val (options, torrents) = streamSources(provider, collected)
                    if (torrents > 0) skipped.addAndGet(torrents)
                    TvProviderTitle(
                        provider = provider,
                        query = query,
                        link = link,
                        title = meta["title"]?.toString().orEmpty().ifBlank {
                            post["title"]?.toString().orEmpty().ifBlank { query }
                        },
                        image = meta["image"]?.toString().orEmpty().ifBlank {
                            post["image"]?.toString().orEmpty()
                        },
                        type = meta["type"]?.toString().orEmpty().ifBlank { "movie" },
                        seasons = seasons,
                        streams = options,
                    )
                }
            }.getOrElse { failure ->
                synchronized(errors) { errors += "${provider.displayName}: ${failure.localizedMessage ?: "request failed"}" }
                null
            }
        }
        deferred.await()?.let { titles += it }
    }
    TvLookupResult(titles.sortedByDescending { it.streams.size }, errors.toList(), skipped.get())
}

internal suspend fun loadEpisodes(manager: NativeProviderManager, provider: ProviderExtension, seasonLink: String): List<TvEpisodeRef> =
    runCatching {
        manager.getEpisodes(provider, seasonLink)
            .mapNotNull { row ->
                val link = row["link"]?.toString().orEmpty()
                if (link.isBlank()) null
                else TvEpisodeRef(provider, row["title"]?.toString().orEmpty().ifBlank { "Episode" }, link)
            }
    }.getOrDefault(emptyList())

internal suspend fun streamsForEpisode(manager: NativeProviderManager, episode: TvEpisodeRef): List<TvStreamOption> =
    runCatching {
        val (options, _) = streamSources(episode.provider, manager.getStreams(episode.provider, episode.link, "series"))
        options
    }.getOrDefault(emptyList())
