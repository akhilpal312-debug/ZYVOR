package com.akhilpal.zyvor.tv.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.tv.Movie
import com.akhilpal.zyvor.tv.SearchFilters
import com.akhilpal.zyvor.tv.SearchHistoryStore
import com.akhilpal.zyvor.tv.SearchQueryParser
import com.akhilpal.zyvor.tv.SearchRanker
import com.akhilpal.zyvor.tv.SearchSort
import com.akhilpal.zyvor.tv.SearchVocabulary
import com.akhilpal.zyvor.tv.fetchTop
import com.akhilpal.zyvor.tv.searchMovies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun TvSearchScreen(onOpen: (Movie) -> Unit) {
    val context = LocalContext.current
    val historyStore = remember { SearchHistoryStore(context) }
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var recent by remember { mutableStateOf(historyStore.recent()) }
    var keyboardOpen by remember { mutableStateOf(false) }
    var filters by remember { mutableStateOf(SearchFilters()) }
    var results by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var visibleCount by remember { mutableStateOf(24) }
    var catalogTitles by remember { mutableStateOf<List<String>>(emptyList()) }
    val keyboardFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        catalogTitles = withContext(Dispatchers.IO) {
            runCatching { (fetchTop("movie", 0) + fetchTop("series", 0)).map { it.title } }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(keyboardOpen) {
        if (keyboardOpen) runCatching { keyboardFocus.requestFocus() }
    }

    fun submit(term: String) {
        val clean = term.trim()
        if (clean.isEmpty() && filters.isEmpty) return
        keyboardOpen = false
        searching = true
        error = null
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val intent = SearchQueryParser.parse(clean.ifBlank { "catalog" }, filters)
                    val base = if (clean.isBlank()) {
                        fetchTop("movie", 0) + fetchTop("series", 0)
                    } else {
                        searchMovies(clean, "movie", false) + searchMovies(clean, "series", false)
                    }
                    SearchRanker.rank(base, intent)
                }
            }
            outcome
                .onSuccess {
                    results = it
                    searched = true
                    visibleCount = 24
                    if (clean.isNotBlank()) recent = historyStore.add(clean)
                }
                .onFailure { error = it.localizedMessage ?: "Search failed. Check the connection." }
            searching = false
        }
    }

    BackHandler(enabled = keyboardOpen) { keyboardOpen = false }

    Box(Modifier.fillMaxSize().background(TvColors.Midnight)) {
        Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
            Text("Search", style = TvText.title)
            Text(
                "Movies, series, genres, years, or \"starring …\" — results come from the live catalog.",
                style = TvText.meta,
            )
            Spacer(Modifier.height(16.dp))

            // Remote-friendly search field: focus opens the on-screen keyboard.
            TvFocusCard(
                onClick = { keyboardOpen = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { focused ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (focused) TvColors.Glass else TvColors.Smoke)
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvGlyph(TvGlyphKind.Search, tint = TvColors.Muted, size = 20.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        query.ifBlank { "Search movies, series, people…" },
                        style = TvText.body.copy(fontSize = 20.sp),
                        color = if (query.isBlank()) TvColors.Muted else TvColors.Pearl,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (query.isNotBlank()) {
                        TvActionButton("Clear") { query = ""; results = emptyList(); searched = false }
                        Spacer(Modifier.width(10.dp))
                        TvActionButton("Search", primary = true) { submit(query) }
                    } else {
                        Text("Press centre to type", style = TvText.tiny)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(listOf("All", "Movies", "Series")) { label ->
                    val selected = when (label) {
                        "Movies" -> filters.types == setOf("movie")
                        "Series" -> filters.types == setOf("series")
                        else -> filters.types.isEmpty()
                    }
                    TvChip(label, selected) {
                        filters = filters.copy(
                            types = when (label) {
                                "Movies" -> setOf("movie")
                                "Series" -> setOf("series")
                                else -> emptySet()
                            },
                        )
                        if (searched) submit(query)
                    }
                }
                item { Spacer(Modifier.width(12.dp)) }
                items(SearchVocabulary.genres) { genre ->
                    TvChip(genre, filters.genres.contains(genre)) {
                        filters = filters.toggleGenre(genre)
                        if (searched) submit(query)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SearchVocabulary.languages.take(10)) { language ->
                    TvChip(language, filters.languages.contains(language)) {
                        filters = filters.toggleLanguage(language)
                        if (searched) submit(query)
                    }
                }
                item { Spacer(Modifier.width(12.dp)) }
                items(SearchSort.entries) { sort ->
                    TvChip(sort.label, filters.sort == sort) {
                        filters = filters.copy(sort = sort)
                        if (searched) submit(query)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            when {
                searching -> TvLoading("Searching the catalog…")
                error != null && results.isEmpty() -> TvMessage("Search failed", error ?: "", "Retry", { submit(query) })
                searched -> {
                    Column(Modifier.weight(1f)) {
                        Text("${results.size} results for \"${query.ifBlank { "your filters" }}\"", style = TvText.meta)
                        Spacer(Modifier.height(10.dp))
                        if (results.isEmpty()) {
                            TvMessage(
                                "No matches",
                                "Try a shorter title, remove a filter, or search a genre like \"anime 2023\".",
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(186.dp),
                                contentPadding = PaddingValues(bottom = 40.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalArrangement = Arrangement.spacedBy(22.dp),
                            ) {
                                items(results.take(visibleCount), key = { it.id }) { movie ->
                                    TvPosterCard(movie, { onOpen(movie) }, width = 180.dp)
                                }
                                if (visibleCount < results.size) {
                                    item {
                                        Box(Modifier.width(180.dp), contentAlignment = Alignment.Center) {
                                            TvActionButton("Load more") { visibleCount += 24 }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Column(Modifier.weight(1f)) {
                    if (recent.isNotEmpty()) {
                        TvSectionHeader("Recent searches")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recent) { term ->
                                TvChip(term, false) { query = term; submit(term) }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                    TvSectionHeader("Suggestions")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(historyStore.suggestions(query, catalogTitles, 12)) { suggestion ->
                            TvChip(suggestion, false) { query = suggestion; submit(suggestion) }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    TvSectionHeader("Trending searches")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(SearchHistoryStore.trending) { term ->
                            TvChip(term, false) { query = term; submit(term) }
                        }
                    }
                }
            }
        }

        if (keyboardOpen) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .padding(horizontal = 120.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TvKeyboard(
                    query = query,
                    focusRequester = keyboardFocus,
                    onKey = { query += it },
                    onBackspace = { query = query.dropLast(1) },
                    onClear = { query = "" },
                    onDone = { submit(query) },
                )
            }
        }
    }
}

@Composable
private fun TvKeyboard(
    query: String,
    focusRequester: FocusRequester,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
) {
    val rows = listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(query.ifBlank { "Type to search" }, style = TvText.section.copy(fontSize = 20.sp), maxLines = 1)
        Spacer(Modifier.height(10.dp))
        rows.forEachIndexed { index, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { letter ->
                    TvKey(
                        label = letter.toString(),
                        modifier = if (index == 0 && letter == '1') Modifier.focusRequester(focusRequester) else Modifier,
                        onClick = { onKey(letter.toString()) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvKey("space", width = 200.dp) { onKey(" ") }
            TvKey("⌫", width = 90.dp, onClick = onBackspace)
            TvKey("Clear", width = 110.dp, onClick = onClear)
            TvKey("Search", width = 140.dp, primary = true, onClick = onDone)
        }
    }
}

@Composable
private fun TvKey(label: String, width: androidx.compose.ui.unit.Dp = 62.dp, primary: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    TvFocusCard(onClick = onClick, shape = shape, modifier = modifier.width(width), focusedScale = 1.06f) { focused ->
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    when {
                        primary && focused -> TvColors.Platinum
                        primary -> TvColors.Pearl
                        focused -> TvColors.Platinum
                        else -> TvColors.Glass
                    },
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = TvText.label.copy(fontSize = 18.sp),
                color = if (primary || focused) TvColors.Midnight else TvColors.Pearl,
                maxLines = 1,
            )
        }
    }
}
