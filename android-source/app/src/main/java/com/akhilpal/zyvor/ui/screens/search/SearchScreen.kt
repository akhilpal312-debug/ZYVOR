package com.akhilpal.zyvor.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.Movie
import com.akhilpal.zyvor.NativeProviderManager
import com.akhilpal.zyvor.ProviderContentRef
import com.akhilpal.zyvor.ProviderExtension
import com.akhilpal.zyvor.R
import com.akhilpal.zyvor.SearchFilters
import com.akhilpal.zyvor.SearchHistoryStore
import com.akhilpal.zyvor.SearchSort
import com.akhilpal.zyvor.searchMovies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray

internal val SearchAccent: Color
    get() = if (isZyvorLightMode) Color(0xFF2A2E35) else Color(0xFFE9EBEF)
internal val SearchSecondary: Color
    get() = if (isZyvorLightMode) Color(0xFF6B6D76) else Color(0xFF8E8E93)
internal val SearchSurface: Color
    get() = if (isZyvorLightMode) Color(0xFFFFFFFF) else Color(0xFF1C1C1E)
private val searchFieldShape = RoundedCornerShape(16.dp)
private val searchTextStyle: TextStyle
    get() = TextStyle(fontFamily = FontFamily.SansSerif, color = ZyvorOnSurface)

private data class SearchSuggestion(val title: String, val fromHistory: Boolean = false)

/** The nine categories the reference shows before "See All". */
private val searchHeroGenres = listOf(
    SearchGenre.Action, SearchGenre.Adventure, SearchGenre.Comedy,
    SearchGenre.Drama, SearchGenre.ScienceFiction, SearchGenre.Horror,
    SearchGenre.Romance, SearchGenre.Thriller, SearchGenre.Animation,
)

@Composable
internal fun SearchScreen(
    query: String,
    onQuery: (String) -> Unit,
    manager: NativeProviderManager,
    popularMovies: List<Movie>,
    onSelectMovie: (Movie) -> Unit,
    onProviderSelect: (ProviderContentRef) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit = {},
) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("search-history", 0) }
    var history by remember(preferences) {
        val stored = runCatching { JSONArray(preferences.getString("items", "[]")) }.getOrDefault(JSONArray())
        mutableStateOf((0 until stored.length()).mapNotNull { stored.optString(it).takeIf(String::isNotBlank) }
            .distinctBy { it.lowercase() })
    }
    var draft by remember { mutableStateOf(searchInput(query)) }
    var editing by remember { mutableStateOf(false) }
    var provider by rememberSaveable { mutableStateOf("all") }
    var genreName by rememberSaveable { mutableStateOf<String?>(null) }
    var filters by remember { mutableStateOf(SearchFilters()) }
    var filterSheet by remember { mutableStateOf(false) }
    var categoriesExpanded by rememberSaveable { mutableStateOf(false) }
    val engineHistory = remember(context) { SearchHistoryStore(context) }
    var trendingBase by remember { mutableStateOf(engineHistory.recent()) }
    val genre = SearchGenre.entries.firstOrNull { it.name == genreName }
    val focusRequester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val exploring = !editing && query.isBlank()

    fun saveHistory(items: List<String>) {
        history = items
        preferences.edit().putString("items", JSONArray(items).toString()).apply()
    }

    fun closeKeyboard() {
        focus.clearFocus(force = true)
        keyboard?.hide()
    }

    fun submit(value: String) {
        val term = value.trim()
        if (term.isEmpty()) return
        draft = searchInput(term)
        editing = false
        saveHistory((listOf(term) + history.filterNot { it.equals(term, ignoreCase = true) }).take(30))
        engineHistory.add(term)
        trendingBase = engineHistory.recent()
        onQuery(term)
        closeKeyboard()
    }

    fun edit(value: String) {
        draft = searchInput(value)
        editing = true
        focusRequester.requestFocus()
        keyboard?.show()
    }

    fun cancel() {
        editing = false
        draft = searchInput("")
        onQuery("")
        closeKeyboard()
    }

    val voiceInput = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val recognized = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!recognized.isNullOrBlank()) edit(recognized)
    }

    fun startVoiceSearch() {
        try {
            voiceInput.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Search movies and TV shows")
            })
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Voice search is unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = genre != null || !exploring) {
        when {
            genre != null -> genreName = null
            editing && query.isNotBlank() -> {
                draft = searchInput(query)
                editing = false
                closeKeyboard()
            }
            else -> cancel()
        }
    }
    if (genre != null) {
        SearchGenreScreen(genre, onBack = { genreName = null }, onSelectMovie = onSelectMovie)
        return
    }

    val term = draft.text.trim()
    val online = remember(term, editing) { mutableStateMapOf<String, List<Movie>>() }
    LaunchedEffect(term, editing) {
        if (!editing || term.length < 2) return@LaunchedEffect
        delay(150)
        for (type in listOf("movie", "series")) launch {
            try {
                online[type] = searchMovies(term, type, sortByRating = false).take(12)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // History and the typed query remain available during catalog outages.
            }
        }
    }
    val suggestions = if (editing && term.isNotEmpty()) {
        val remoteTitles = listOf("movie", "series").flatMap { online[it].orEmpty() }
        buildList {
            history.filter { it.contains(term, ignoreCase = true) }.forEach { add(SearchSuggestion(it, true)) }
            (remoteTitles + popularMovies.filter { it.title.contains(term, ignoreCase = true) })
                .sortedBy { movie ->
                    when {
                        movie.title.equals(term, ignoreCase = true) -> 0
                        movie.title.startsWith(term, ignoreCase = true) -> 1
                        else -> 2
                    }
                }
                .forEach { add(SearchSuggestion(it.title)) }
        }.distinctBy { it.title.lowercase() }.take(12).ifEmpty { listOf(SearchSuggestion(term)) }
    } else emptyList()

    LazyColumn(
        Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding().imePadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "header") {
            SearchHeader(
                exploring = exploring,
                onBack = { if (exploring) onClose() else { draft = searchInput(query); editing = false; closeKeyboard() } },
                onOpenSettings = onOpenSettings,
                onVoice = ::startVoiceSearch,
            )
        }
        item(key = "field") {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TitleSearchField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        editing = true
                    },
                    requester = focusRequester,
                    onActivate = { editing = true },
                    onSubmit = { submit(draft.text) },
                    onClear = { edit("") },
                    onVoiceSearch = ::startVoiceSearch,
                    modifier = Modifier.weight(1f),
                )
                AnimatedVisibility(
                    visible = !exploring,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Text(
                        "Cancel",
                        Modifier.padding(start = 10.dp).clip(searchFieldShape).clickable(role = Role.Button, onClick = ::cancel)
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        style = searchTextStyle.copy(color = ZyvorOnSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }
        when {
            exploring -> {
                item(key = "trending") {
                    SearchTrendingBlock(
                        recent = trendingBase,
                        onSubmit = ::submit,
                        onClear = { saveHistory(emptyList()); engineHistory.clear(); trendingBase = emptyList() },
                    )
                }
                item(key = "categories") {
                    SearchCategoryGrid(
                        expanded = categoriesExpanded,
                        onToggleAll = { categoriesExpanded = !categoriesExpanded },
                        onSelect = { genreName = it.name },
                    )
                }
                if (trendingBase.isEmpty() && history.isNotEmpty()) {
                    item(key = "recent-header") {
                        ZyvorSectionHeader("Recent Searches", actionLabel = "Clear", onAction = { saveHistory(emptyList()) })
                    }
                    items(history, key = { "recent:$it" }) { title ->
                        TitleSuggestionRow(
                            SearchSuggestion(title, true),
                            term = "",
                            onSelect = { submit(title) },
                            onEdit = { edit(title) },
                            onRemove = { saveHistory(history.filterNot { item -> item == title }) },
                            showDivider = false,
                        )
                    }
                }
            }
            editing && term.isEmpty() -> {
                item(key = "recent") {
                    RecentTitleSearches(
                        history,
                        onClear = { saveHistory(emptyList()) },
                        onSubmit = ::submit,
                        onEdit = ::edit,
                        onDelete = { title -> saveHistory(history.filterNot { it == title }) },
                    )
                }
            }
            editing -> items(suggestions, key = { it.title.lowercase() }) { item ->
                TitleSuggestionRow(
                    item, term,
                    onSelect = { submit(item.title) },
                    onEdit = { edit(item.title) },
                    showDivider = item != suggestions.last(),
                )
            }
            else -> {
                val providers = manager.repository.installedProviders().filterNot { it.disabled }
                val source = provider.takeIf { selected ->
                    selected == "all" || selected == "cinemeta" || providers.any { it.value == selected }
                } ?: "all"
                item(key = "results-controls") {
                    Column {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SearchProviderPicker(source, providers) { provider = it }
                            Spacer(Modifier.weight(1f))
                            Text(
                                if (filters.isEmpty) "Filters" else "Filters · on",
                                Modifier.clip(CircleShape).background(PremiumGlass)
                                    .border(.6.dp, PremiumHairline, CircleShape)
                                    .pressAction { filterSheet = true }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                style = searchTextStyle.copy(fontSize = 12.5.sp),
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            listOf("All" to null, "Movies" to "movie", "TV Shows" to "series").forEach { (label, type) ->
                                val selected = if (type == null) filters.types.isEmpty() else filters.types == setOf(type)
                                Text(
                                    label,
                                    Modifier.padding(horizontal = 3.dp).clip(CircleShape)
                                        .background(if (selected) ZyvorOnSurface else PremiumGlass)
                                        .border(.6.dp, if (selected) Color.Transparent else PremiumHairline, CircleShape)
                                        .pressAction {
                                            filters = if (type == null) filters.copy(types = emptySet())
                                            else filters.copy(types = setOf(type))
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    color = if (selected) (if (isZyvorLightMode) Color.White else Color.Black) else ZyvorOnSurface,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                item(key = "matches") {
                    Box(Modifier.heightIn(min = 420.dp)) {
                        SearchMatches(
                            query,
                            manager,
                            providers = providers.filter { source == "all" || (source != "cinemeta" && it.value == source) },
                            includeCatalog = source == "all" || source == "cinemeta",
                            onProviderSelect = onProviderSelect,
                            onMovieSelect = onSelectMovie,
                            showTopResult = true,
                            filters = filters,
                        )
                    }
                }
            }
        }
    }
    if (filterSheet) SearchFilterSheet(
        filters = filters,
        onApply = { filters = it; filterSheet = false },
        onDismiss = { filterSheet = false },
    )
}

/* ------------------------------------------------------------------ */
/* Reference chrome                                                    */
/* ------------------------------------------------------------------ */

@Composable
private fun SearchHeader(
    exploring: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onVoice: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchCircleButton(R.drawable.provider_back, "Back", onBack)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                "Search",
                color = ZyvorOnSurface,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            )
        }
        SearchCircleButton(R.drawable.search_mic, "Voice search", onVoice)
        Spacer(Modifier.width(6.dp))
        SearchCircleButton(R.drawable.zyvor_icon, "Provider sources", onOpenSettings, round = false)
    }
}

@Composable
private fun SearchCircleButton(icon: Int, label: String, onClick: () -> Unit, round: Boolean = true) {
    IconButton(
        onClick,
        modifier = Modifier.size(42.dp).clip(CircleShape)
            .background(PremiumGlass).border(.7.dp, PremiumHairline, CircleShape),
    ) {
        Icon(
            painterResource(icon), label, Modifier.size(if (round) 18.dp else 22.dp),
            tint = if (round) ZyvorOnSurface else Color.Unspecified,
        )
    }
}

private fun searchInput(value: String) = TextFieldValue(value, selection = TextRange(value.length))

@Composable
private fun TitleSearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    requester: FocusRequester,
    onActivate: () -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onVoiceSearch: () -> Unit,
    modifier: Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Row(
        modifier.heightIn(min = 48.dp).clip(searchFieldShape).background(PremiumGlass)
            .border(.8.dp, if (value.text.isNotEmpty()) ZyvorOnSurface.copy(alpha = .28f) else PremiumHairline, searchFieldShape)
            .clickable(indication = null, interactionSource = null) {
                onActivate()
                requester.requestFocus()
                keyboard?.show()
            }.padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.provider_search), null, Modifier.size(19.dp), tint = SearchSecondary)
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = searchTextStyle.copy(fontSize = 15.5.sp),
            cursorBrush = SolidColor(SearchAccent),
            modifier = Modifier.weight(1f).focusRequester(requester).onFocusChanged { if (it.isFocused) onActivate() }
                .onPreviewKeyEvent { event ->
                    if (event.key != Key.Enter && event.key != Key.NumPadEnter) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyUp) onSubmit()
                    true
                },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            decorationBox = { input ->
                Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.text.isEmpty()) Text(
                        "Search movies, series...",
                        style = searchTextStyle.copy(color = SearchSecondary, fontSize = 15.5.sp, letterSpacing = (-0.2).sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    input()
                }
            },
        )
        if (value.text.isEmpty()) {
            SearchIconButton(R.drawable.search_mic, "Voice search", onVoiceSearch)
        } else {
            SearchIconButton(R.drawable.provider_close, "Clear search", onClear)
        }
    }
}

/* ------------------------------------------------------------------ */
/* Trending + categories                                               */
/* ------------------------------------------------------------------ */

@Composable
private fun SearchTrendingBlock(recent: List<String>, onSubmit: (String) -> Unit, onClear: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Trending Searches",
                Modifier.weight(1f),
                color = ZyvorOnSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
            )
            if (recent.isNotEmpty()) Text(
                "Clear History",
                Modifier.clip(searchFieldShape).clickable(role = Role.Button, onClick = onClear)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                style = searchTextStyle.copy(color = ZyvorMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            )
        }
        val terms = (recent + SearchHistoryStore.trending).distinctBy { it.lowercase() }.take(12)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            items(terms) { term ->
                Row(
                    Modifier.clip(CircleShape).background(PremiumGlass)
                        .border(.7.dp, PremiumHairline, CircleShape)
                        .pressAction { onSubmit(term) }
                        .padding(start = 11.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(if (term in recent) R.drawable.ic_settings_history else R.drawable.provider_search),
                        null, Modifier.size(14.dp), tint = ZyvorMuted,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(term, color = ZyvorOnSurface, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SearchCategoryGrid(expanded: Boolean, onToggleAll: () -> Unit, onSelect: (SearchGenre) -> Unit) {
    val visible = if (expanded) SearchGenre.entries else searchHeroGenres
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        ZyvorSectionHeader(
            "Explore Categories",
            actionLabel = if (expanded) "Show less" else "See All",
            onAction = onToggleAll,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().heightIn(max = if (expanded) 1400.dp else 420.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
            userScrollEnabled = expanded,
        ) {
            items(visible, key = { it.name }) { genre ->
                PremiumCategoryTile(genre.title, genre.artwork, onClick = { onSelect(genre) })
            }
        }
    }
}

@Composable
private fun RecentTitleSearches(
    history: List<String>,
    onClear: () -> Unit,
    onSubmit: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Column {
        ZyvorSectionHeader("Recent Searches", actionLabel = if (history.isEmpty()) null else "Clear", onAction = onClear)
        if (history.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp), contentAlignment = Alignment.Center) {
                Text("Search movies and TV shows", style = searchTextStyle.copy(color = ZyvorMuted, fontSize = 14.sp))
            }
        }
        history.forEach { title ->
            TitleSuggestionRow(
                SearchSuggestion(title, true),
                term = "",
                onSelect = { onSubmit(title) },
                onEdit = { onEdit(title) },
                onRemove = { onDelete(title) },
                showDivider = false,
            )
        }
    }
}

@Composable
private fun TitleSuggestionRow(
    item: SearchSuggestion,
    term: String,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    showDivider: Boolean,
    onRemove: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(start = 6.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(PremiumGlassRaised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (item.fromHistory) R.drawable.ic_settings_history else R.drawable.provider_search),
                null,
                Modifier.size(16.dp),
                tint = ZyvorMuted,
            )
        }
        Spacer(Modifier.width(12.dp))
        val onSurface = ZyvorOnSurface
        val text = remember(item.title, term, onSurface) {
            buildAnnotatedString {
                append(item.title)
                val index = if (term.isBlank()) -1 else item.title.indexOf(term, ignoreCase = true)
                if (index >= 0) {
                    addStyle(SpanStyle(color = onSurface.copy(alpha = 0.76f)), 0, length)
                    addStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.SemiBold), index, index + term.length)
                }
            }
        }
        Text(text, Modifier.weight(1f), style = searchTextStyle.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        SearchIconButton(R.drawable.provider_back, "Fill search with ${item.title}", onEdit, rotation = 45f)
        if (onRemove != null) SearchIconButton(R.drawable.provider_close, "Remove ${item.title} from history", onRemove)
    }
    if (showDivider) HorizontalDivider(Modifier.padding(start = 58.dp, end = 20.dp), 0.5.dp, PremiumHairline)
}

@Composable
private fun SearchIconButton(icon: Int, label: String, onClick: () -> Unit, rotation: Float = 0f) {
    IconButton(onClick, Modifier.size(36.dp)) {
        Icon(painterResource(icon), label, Modifier.size(18.dp).rotate(rotation), tint = ZyvorMuted)
    }
}

@Composable
private fun SearchProviderPicker(selected: String, providers: List<ProviderExtension>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val options = listOf("all" to "All sources", "cinemeta" to "Cinemeta") +
        providers.map { it.value to it.displayName.ifBlank { it.value } }
    Box {
        Row(
            Modifier.clip(CircleShape).background(PremiumGlass).border(.7.dp, PremiumHairline, CircleShape)
                .pressAction { open = true }
                .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(options.firstOrNull { it.first == selected }?.second ?: "All sources", color = ZyvorOnSurface, fontSize = 12.5.sp)
            Icon(painterResource(R.drawable.expand_more), "Choose search provider", Modifier.padding(start = 4.dp).size(16.dp), tint = ZyvorMuted)
        }
        ZyvorMenu(open, { open = false }) {
            options.forEach { (id, title) ->
                DropdownMenuItem(text = { Text(title) }, onClick = { onSelect(id); open = false })
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SearchFilterSheet(
    filters: SearchFilters,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(filters) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(18.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(.6.dp, PremiumHairline, RoundedCornerShape(20.dp))
                .padding(18.dp),
        ) {
            Text("Search filters", style = MaterialTheme.typography.titleLarge, color = ZyvorOnSurface)
            Spacer(Modifier.height(12.dp))
            Text("Genres", style = searchTextStyle.copy(color = ZyvorMuted, fontSize = 12.sp))
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                com.akhilpal.zyvor.SearchVocabulary.genres.take(12).forEach { genre ->
                    FilterPill(genre, selected = genre in draft.genres) { draft = draft.toggleGenre(genre) }
                }
            }
            Text("Language", style = searchTextStyle.copy(color = ZyvorMuted, fontSize = 12.sp))
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Hindi", "English", "Tamil", "Telugu", "Korean", "Japanese").forEach { language ->
                    FilterPill(language, selected = language in draft.languages) { draft = draft.toggleLanguage(language) }
                }
            }
            Text("Release year", style = searchTextStyle.copy(color = ZyvorMuted, fontSize = 12.sp))
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("2020s" to (2020 to 2029), "2010s" to (2010 to 2019), "90s" to (1990 to 1999)).forEach { (label, range) ->
                    val selected = draft.yearFrom == range.first && draft.yearTo == range.second
                    FilterPill(label, selected = selected) {
                        draft = if (selected) draft.copy(yearFrom = null, yearTo = null)
                        else draft.copy(yearFrom = range.first, yearTo = range.second)
                    }
                }
            }
            Text("Sort by", style = searchTextStyle.copy(color = ZyvorMuted, fontSize = 12.sp))
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SearchSort.entries.forEach { sort ->
                    FilterPill(sort.label, selected = draft.sort == sort) { draft = draft.copy(sort = sort) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { onApply(SearchFilters()) }, modifier = Modifier.weight(1f)) {
                    Text("Reset", color = ZyvorMuted)
                }
                Button(onClick = { onApply(draft) }, modifier = Modifier.weight(1f)) {
                    Text("Apply")
                }
            }
        }
    }
}
