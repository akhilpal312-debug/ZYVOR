package com.akhilpal.zyvor.tv

import android.content.Context
import org.json.JSONArray
import kotlin.math.min

/**
 * ZYVOR search engine.
 *
 * It is a search engine *inside* ZYVOR over the catalogs and providers the app is
 * allowed to query. It does not proxy Google or YouTube and makes no claim to do so.
 *
 * Pipeline: query -> intent (terms + structured filters) -> per-source fetch ->
 * normalise -> rank -> dedupe -> page.
 */

enum class SearchSort(val label: String) {
    Relevance("Relevance"),
    Rating("Rating"),
    Newest("Newest"),
    Title("A–Z"),
}

data class SearchFilters(
    val types: Set<String> = emptySet(),          // "movie", "series"
    val genres: Set<String> = emptySet(),         // canonical genre labels
    val languages: Set<String> = emptySet(),      // applied when metadata supplies a language
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val sort: SearchSort = SearchSort.Relevance,
) {
    val isEmpty: Boolean get() = types.isEmpty() && genres.isEmpty() && languages.isEmpty() &&
        yearFrom == null && yearTo == null && sort == SearchSort.Relevance

    fun toggleType(type: String) = copy(types = if (type in types) types - type else types + type)
    fun toggleGenre(genre: String) = copy(genres = if (genre in genres) genres - genre else genres + genre)
    fun toggleLanguage(language: String) = copy(languages = if (language in languages) languages - language else languages + language)
}

data class SearchIntent(
    val raw: String,
    val terms: List<String>,
    val filters: SearchFilters,
    val people: List<String> = emptyList(),
    val similarTo: String? = null,
    /** Human readable explanation of what the engine understood ("Hindi · movies · action"). */
    val summary: String = "",
    val notes: List<String> = emptyList(),
)

object SearchVocabulary {
    val genres = listOf(
        "Action", "Adventure", "Animation", "Anime", "Comedy", "Crime", "Documentary", "Drama",
        "Family", "Fantasy", "History", "Horror", "Music", "Mystery", "Romance", "Sci-Fi",
        "Science Fiction", "Sport", "Thriller", "War", "Western",
    )
    val languages = listOf(
        "Hindi", "English", "Tamil", "Telugu", "Malayalam", "Kannada", "Bengali", "Marathi",
        "Punjabi", "Korean", "Japanese", "Chinese", "Spanish", "French", "German", "Italian",
        "Russian", "Arabic", "Turkish", "Portuguese",
    )
    private val genreAliases = mapOf(
        "sci fi" to "Sci-Fi", "scifi" to "Sci-Fi", "science fiction" to "Sci-Fi", "sci-fi" to "Sci-Fi",
        "animated" to "Animation", "cartoon" to "Animation", "anime" to "Anime",
        "rom com" to "Romance", "romantic" to "Romance", "funny" to "Comedy",
        "scary" to "Horror", "suspense" to "Thriller", "thrilling" to "Thriller",
        "biopic" to "History", "true story" to "Documentary",
    )
    fun canonicalGenre(value: String): String? {
        val normalized = value.trim().lowercase()
        genreAliases[normalized]?.let { return it }
        return genres.firstOrNull { it.equals(normalized, ignoreCase = true) }
            ?: genres.firstOrNull { it.lowercase().startsWith(normalized) }
    }
    fun canonicalLanguage(value: String): String? =
        languages.firstOrNull { it.equals(value.trim(), ignoreCase = true) }
}

object SearchQueryParser {
    fun parse(raw: String, base: SearchFilters = SearchFilters()): SearchIntent {
        val text = raw.trim()
        if (text.isEmpty()) return SearchIntent(raw, emptyList(), base, summary = "")
        val lower = text.lowercase()
        val words = lower.split(Regex("\\s+")).filter(String::isNotBlank)
        val stop = setOf("the", "a", "an", "of", "in", "with", "and", "or", "for", "to", "me", "show", "shows", "find", "please")
        val consumed = mutableSetOf<Int>()
        val genres = base.genres.toMutableSet()
        val languages = base.languages.toMutableSet()
        val types = base.types.toMutableSet()
        var yearFrom = base.yearFrom
        var yearTo = base.yearTo
        var sort = base.sort
        var similarTo: String? = null
        val people = mutableListOf<String>()
        val notes = mutableListOf<String>()

        // "similar to X" / "like X" / "more like X"
        Regex("(similar to|more like|like)\\s+(.+)$").find(lower)?.let { match ->
            similarTo = match.groupValues[2].trim()
            for (i in 0 until words.size) if (words[i] == match.groupValues[1].split(" ").first()) consumed.add(i)
        }
        // "starring X" / "with X" / "actor X"
        Regex("(starring|acted by|actor|actress|with)\\s+([a-z0-9 .'-]{2,40})").find(lower)?.let { match ->
            val name = match.groupValues[2].trim()
            if (name.isNotBlank() && SearchVocabulary.canonicalGenre(name) == null) people.add(name)
        }
        Regex("directed by\\s+([a-z0-9 .'-]{2,40})").find(lower)?.let { match ->
            notes.add("Director filter needs director metadata from the active provider.")
            people.add(match.groupValues[1].trim())
        }
        // years: 1900..2099, and "latest"/"new"/"recent"
        words.forEachIndexed { index, word ->
            val year = word.filter(Char::isDigit).toIntOrNull()
            if (year != null && year in 1900..2099 && word.length == 4) {
                yearFrom = year; yearTo = year; consumed.add(index)
            }
        }
        Regex("(\\d{4})\\s*(?:-|to|–)\\s*(\\d{4})").find(lower)?.let { range ->
            val from = range.groupValues[1].toIntOrNull(); val to = range.groupValues[2].toIntOrNull()
            if (from != null && to != null) { yearFrom = from; yearTo = to }
        }
        if (Regex("\\b(latest|new|newest|recent|recently released)\\b").containsMatchIn(lower)) {
            sort = SearchSort.Newest
            yearFrom = maxOf(yearFrom ?: 0, 2019)
        }
        if (Regex("\\b(best|top|highest rated|highly rated)\\b").containsMatchIn(lower)) sort = SearchSort.Rating
        if (Regex("\\b(anime)\\b").containsMatchIn(lower)) { types.add("series"); genres.add("Anime") }
        if (Regex("\\b(movies?|film|films)\\b").containsMatchIn(lower)) types.add("movie")
        if (Regex("\\b(tv|series|show|shows|web series)\\b").containsMatchIn(lower)) types.add("series")

        SearchVocabulary.genres.forEach { genre ->
            val needle = genre.lowercase()
            if (lower.contains(needle) || (genre == "Sci-Fi" && lower.contains("sci fi"))) {
                genres.add(genre)
                words.forEachIndexed { i, w -> if (w.contains(needle.split(" ").first())) consumed.add(i) }
            }
        }
        SearchVocabulary.genreList(lower).forEach { genres.add(it) }
        SearchVocabulary.languages.forEach { language ->
            if (Regex("\\b${language.lowercase()}\\b").containsMatchIn(lower)) {
                languages.add(language)
                words.forEachIndexed { i, w -> if (w == language.lowercase()) consumed.add(i) }
            }
        }

        val terms = words.filterIndexed { index, word ->
            index !in consumed && word !in stop && SearchVocabulary.canonicalLanguage(word) == null &&
                SearchVocabulary.canonicalGenre(word) == null && word.toIntOrNull()?.let { it in 1900..2099 } != true &&
                word !in setOf("latest", "new", "newest", "recent", "best", "top", "trending", "movie", "movies",
                    "film", "films", "tv", "series", "show", "shows", "anime")
        }
        if (languages.isNotEmpty()) {
            notes.add("Language tags depend on metadata published by the active source.")
        }
        val summary = buildList {
            if (types.contains("movie")) add("Movies")
            if (types.contains("series")) add("TV shows")
            addAll(genres)
            addAll(languages)
            if (yearFrom != null || yearTo != null) {
                add(when {
                    yearFrom != null && yearTo != null && yearFrom == yearTo -> "$yearFrom"
                    yearFrom != null && yearTo != null -> "$yearFrom–$yearTo"
                    yearFrom != null -> "from $yearFrom"
                    else -> "until $yearTo"
                })
            }
            if (sort != SearchSort.Relevance) add(sort.label.lowercase())
        }.joinToString(" · ")

        return SearchIntent(
            raw = text,
            terms = terms.ifEmpty { listOf(text) },
            filters = base.copy(types = types, genres = genres, languages = languages, yearFrom = yearFrom, yearTo = yearTo, sort = sort),
            people = people.distinct(),
            similarTo = similarTo,
            summary = summary,
            notes = notes,
        )
    }
}

/** Small alias so the parser reads cleanly above. */
private fun SearchVocabulary.genreList(lower: String): List<String> =
    mapOf(
        "sci fi" to "Sci-Fi", "scifi" to "Sci-Fi", "science fiction" to "Sci-Fi",
        "animated" to "Animation", "cartoon" to "Animation", "romantic" to "Romance",
        "funny" to "Comedy", "scary" to "Horror", "suspense" to "Thriller",
    ).entries.filter { lower.contains(it.key) }.map { it.value }

object SearchRanker {
    fun matchesFilters(movie: Movie, filters: SearchFilters): Boolean {
        if (filters.types.isNotEmpty() && movie.type.lowercase() !in filters.types) return false
        if (filters.genres.isNotEmpty()) {
            val movieGenres = movie.genres.map(String::lowercase)
            if (movieGenres.none { g -> filters.genres.any { it.lowercase() == g || g.contains(it.lowercase()) } }) return false
        }
        if (filters.languages.isNotEmpty() && movie.languages.isNotEmpty()) {
            if (movie.languages.none { tag -> filters.languages.any { it.equals(tag, true) } }) return false
        }
        val year = movie.year.take(4).toIntOrNull()
        if (year != null) {
            if (filters.yearFrom != null && year < filters.yearFrom) return false
            if (filters.yearTo != null && year > filters.yearTo) return false
        }
        return true
    }

    fun rank(movies: List<Movie>, intent: SearchIntent): List<Movie> {
        val query = intent.raw.lowercase()
        val terms = intent.terms.map(String::lowercase).filter { it.length > 1 }
        val scored = movies.map { movie -> movie to score(movie, query, terms, intent) }
            .filter { (movie, score) -> score > 0 && matchesFilters(movie, intent.filters) }
        val sorted = when (intent.filters.sort) {
            SearchSort.Rating -> scored.sortedByDescending { it.first.rating.toFloatOrNull() ?: 0f }
            SearchSort.Newest -> scored.sortedByDescending { it.first.year.take(4).toIntOrNull() ?: 0 }
            SearchSort.Title -> scored.sortedBy { it.first.title.lowercase() }
            SearchSort.Relevance -> scored.sortedByDescending { it.second }
        }
        return sorted.map { it.first }.distinctBy { it.id.ifBlank { it.title.lowercase() + "|" + it.year } }
    }

    private fun score(movie: Movie, query: String, terms: List<String>, intent: SearchIntent): Int {
        val title = movie.title.lowercase()
        var score = 0
        if (query.isNotBlank() && title == query) score += 1200
        if (query.isNotBlank() && title.startsWith(query)) score += 700
        if (query.isNotBlank() && title.contains(query)) score += 460
        for (term in terms) {
            when {
                title == term -> score += 420
                title.startsWith(term) -> score += 300
                title.contains(term) -> score += 220
                movie.genres.any { it.equals(term, true) } -> score += 90
                movie.overview.lowercase().contains(term) -> score += 40
                fuzzyTitleHit(title, term) -> score += 150
            }
        }
        intent.filters.genres.forEach { genre ->
            if (movie.genres.any { it.equals(genre, true) }) score += 140
        }
        intent.people.forEach { person ->
            if (movie.overview.lowercase().contains(person.lowercase())) score += 120
        }
        intent.filters.types.forEach { type -> if (movie.type.equals(type, true)) score += 60 }
        val year = movie.year.take(4).toIntOrNull()
        if (year != null && intent.filters.yearFrom != null && year >= intent.filters.yearFrom) score += 70
        score += ((movie.rating.toFloatOrNull() ?: 0f) * 8f).toInt()
        if (movie.poster.isBlank()) score -= 60
        return score
    }

    /** Cheap typo tolerance: allow one edit per 4 characters of a title token. */
    private fun fuzzyTitleHit(title: String, term: String): Boolean {
        if (term.length < 3) return false
        return title.split(Regex("[^a-z0-9]+")).any { token ->
            token.isNotBlank() && kotlin.math.abs(token.length - term.length) <= 2 && editDistance(term, token) <= 2
        }
    }

    private fun editDistance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = min(min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost)
            }
            val swap = previous; previous = current; current = swap
        }
        return previous[b.length]
    }
}

class SearchHistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("search-history", Context.MODE_PRIVATE)

    fun recent(): List<String> = runCatching {
        val stored = JSONArray(prefs.getString(KEY_RECENT, "[]"))
        (0 until stored.length()).mapNotNull { stored.optString(it).takeIf(String::isNotBlank) }
    }.getOrDefault(emptyList())

    fun add(term: String): List<String> {
        val clean = term.trim()
        if (clean.isEmpty()) return recent()
        val updated = (listOf(clean) + recent().filterNot { it.equals(clean, ignoreCase = true) }).take(30)
        prefs.edit().putString(KEY_RECENT, JSONArray(updated).toString()).apply()
        return updated
    }

    fun remove(term: String): List<String> {
        val updated = recent().filterNot { it.equals(term, ignoreCase = true) }
        prefs.edit().putString(KEY_RECENT, JSONArray(updated).toString()).apply()
        return updated
    }

    fun clear(): List<String> {
        prefs.edit().remove(KEY_RECENT).apply()
        return emptyList()
    }

    /** Suggestions blend recent searches with catalog titles for the typed prefix. */
    fun suggestions(prefix: String, catalogTitles: List<String>, limit: Int = 10): List<String> {
        val term = prefix.trim()
        if (term.isEmpty()) return emptyList()
        val fromHistory = recent().filter { it.contains(term, ignoreCase = true) }
        val fromCatalog = catalogTitles.filter { it.contains(term, ignoreCase = true) }
            .sortedBy {
                when {
                    it.equals(term, true) -> 0
                    it.startsWith(term, true) -> 1
                    else -> 2
                }
            }
        return (fromHistory + fromCatalog + term).distinctBy { it.lowercase() }.take(limit)
    }

    companion object {
        private const val KEY_RECENT = "items"

        /** Curated, editable trending list. Not a claim about live global search volume. */
        val trending: List<String> = listOf(
            "John Wick", "Dune", "The Batman", "Game of Thrones", "Interstellar",
            "Hindi action movies", "Anime 2024", "Korean thriller series", "Sci-Fi movies 2023",
        )
    }
}
