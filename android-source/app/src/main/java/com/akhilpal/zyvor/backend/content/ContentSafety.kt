package com.akhilpal.zyvor

import android.net.Uri

/**
 * Screen-wide adult-content guard.
 *
 * Providers are third-party sources and some of them publish pornographic titles, category names
 * and landing pages. Nothing that matches this guard reaches a screen: catalogs, genre lists,
 * poster rows, search results, cached home rows, catalog movies and saved watchlist entries are
 * all filtered before they are rendered.
 */
internal object ContentSafety {

    /** Adult phrases matched against titles, links, images, synopses, genres and filters. */
    private val blockedPhrases = listOf(
        "porn", "porno", "pornography", "xxx", "xnxx", "xhamster", "xvideos", "pornhub",
        "brazzers", "onlyfans", "hentai", "ecchi", "nsfw", "erotic", "erotica",
        "softcore", "hardcore porn", "sex video", "sex videos", "sex clip", "sex clips",
        "sex scene", "sex scenes", "sex story", "sex stories", "sex film", "sex films",
        "sex movie", "sex movies", "sex web series", "desi sex", "indian sex", "live sex",
        "sex toy", "sex toys", "sex chat", "hot web series", "hot sexy", "sexy bhabhi",
        "hot bhabhi", "desi bhabhi", "bhabhi sex", "randi", "chudai", "bold film", "bold films", "bold movie",
        "bold movies", "bold web series", "blue film", "blue films", "nude", "nudes",
        "nudity", "naked girls", "naked women", "milf", "dildo", "orgasm", "masturbat",
        "camgirl", "cam girls", "webcam sex", "18+", "adult movie", "adult movies",
        "adult film", "adult films", "adult video", "adult videos", "adult series",
        "adult web series", "adult content", "squirt", "cumshot", "blowjob", "handjob",
        "threesome", "gangbang", "strip club", "striptease", "bf video", "bf videos",
    )

    /** Adult destinations: a link on one of these hosts is never shown. */
    private val blockedHosts = listOf(
        "pornhub", "xvideos", "xnxx", "xhamster", "brazzers", "onlyfans", "spankbang",
        "redtube", "youporn", "beeg.com", "txxx", "eporner", "hqporner", "thumbzilla",
        "motherless", "fapello", "desiporn", "indianporn", "sexvid", "hotmovs", "pornhd",
        "porn.com", "porno", "sex.com", "xxx.com", "hentai",
    )

    /** Provider genre / category names that describe adult material. */
    private val blockedGenres = listOf(
        "adult", "adults", "18+", "xxx", "porn", "porno", "hentai", "ecchi", "erotic",
        "erotica", "nsfw", "softcore", "hardcore", "sex", "mature", "mature content",
    )

    private val phrasePattern: Regex = run {
        val body = blockedPhrases.joinToString("|") { Regex.escape(it) }
        Regex("(?<![a-z0-9])(?:$body)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    }

    /** True when any of the given values mentions adult material. */
    fun isBlockedText(vararg values: String?): Boolean = values.any { value ->
        val text = value?.trim().orEmpty()
        text.isNotEmpty() &&
            (phrasePattern.containsMatchIn(text) || blockedHosts.any { text.contains(it, ignoreCase = true) && looksLikeUrl(text) })
    }

    /** True when a link points at an adult destination. */
    fun isBlockedLink(link: String?): Boolean {
        val value = link?.trim().orEmpty()
        if (value.isEmpty()) return false
        val lower = value.lowercase()
        val host = runCatching { Uri.parse(lower).host.orEmpty() }.getOrDefault("")
        return blockedHosts.any { host.contains(it) } ||
            blockedHosts.any { lower.contains("$it.") || lower.contains("//$it") }
    }

    /** True when a provider genre or catalog label is adult. */
    fun isBlockedGenre(name: String?): Boolean {
        val text = name?.trim()?.lowercase().orEmpty()
        if (text.isEmpty()) return false
        return blockedGenres.any { text == it || text.startsWith("$it ") || text.endsWith(" $it") || text.contains(" $it ") } ||
            isBlockedText(text)
    }

    /** True when a poster / search row must not be rendered. */
    fun isBlockedPost(post: Map<String, Any?>): Boolean {
        if (post.isEmpty()) return false
        for (field in POST_FIELDS) {
            if (isBlockedField(post[field])) return true
        }
        for (field in GENRE_FIELDS) {
            val raw = post[field] ?: continue
            val labels = when (raw) {
                is Iterable<*> -> raw.mapNotNull { it?.toString() }
                else -> raw.toString().split(",", "|", "/")
            }
            if (labels.any { isBlockedGenre(it) }) return true
        }
        return isBlockedLink(post["link"]?.toString())
    }

    /** True when a provider catalog row (title + filter) must not be rendered. */
    fun isBlockedCatalogRow(row: Map<String, Any?>): Boolean {
        if (row.isEmpty()) return false
        if (isBlockedField(row["title"]) || isBlockedField(row["name"])) return true
        val filter = row["filter"]?.toString().orEmpty()
        return filter.isNotEmpty() && (isBlockedGenre(filter) || isBlockedText(filter) || isBlockedLink(filter))
    }

    /** True when a Cinemeta catalog movie is adult. */
    fun isBlockedMovie(movie: Movie): Boolean =
        isBlockedText(movie.title, movie.overview, movie.poster, movie.backdrop) ||
            movie.genres.any { isBlockedGenre(it) } ||
            isBlockedLink(movie.poster) || isBlockedLink(movie.backdrop)

    fun visiblePosts(rows: List<Map<String, Any?>>): List<Map<String, Any?>> =
        if (rows.isEmpty()) rows else rows.filterNot(::isBlockedPost)

    fun visibleCatalog(rows: List<Map<String, Any?>>): List<Map<String, Any?>> =
        if (rows.isEmpty()) rows else rows.filterNot(::isBlockedCatalogRow)

    fun visibleGenres(rows: List<Map<String, Any?>>): List<Map<String, Any?>> =
        if (rows.isEmpty()) rows else rows.filterNot { row ->
            isBlockedCatalogRow(row) || isBlockedGenre(row["title"]?.toString())
        }

    private fun isBlockedField(value: Any?): Boolean = when (value) {
        null -> false
        is String -> isBlockedText(value)
        is Map<*, *> -> value.values.any { isBlockedField(it) }
        is Iterable<*> -> value.any { isBlockedField(it) }
        else -> isBlockedText(value.toString())
    }

    private fun looksLikeUrl(text: String): Boolean =
        text.contains("http://") || text.contains("https://") || text.contains("www.")

    private val POST_FIELDS = listOf(
        "title", "name", "link", "image", "poster", "description", "synopsis", "plot",
        "overview", "tagline", "category", "categories", "type",
    )

    private val GENRE_FIELDS = listOf("genre", "genres", "tags", "keywords")
}
