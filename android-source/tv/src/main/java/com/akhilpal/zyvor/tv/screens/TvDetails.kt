package com.akhilpal.zyvor.tv.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akhilpal.zyvor.tv.Movie
import com.akhilpal.zyvor.tv.NativeDownloadRepository
import com.akhilpal.zyvor.tv.NativeProviderManager
import com.akhilpal.zyvor.tv.ProviderExtension
import com.akhilpal.zyvor.tv.data.TvEpisodeRef
import com.akhilpal.zyvor.tv.data.TvHistoryStore
import com.akhilpal.zyvor.tv.data.TvLookupResult
import com.akhilpal.zyvor.tv.data.TvNotificationStore
import com.akhilpal.zyvor.tv.data.TvPlayRequest
import com.akhilpal.zyvor.tv.data.TvPrefs
import com.akhilpal.zyvor.tv.data.TvProgressStore
import com.akhilpal.zyvor.tv.data.TvProviderTitle
import com.akhilpal.zyvor.tv.data.TvSeason
import com.akhilpal.zyvor.tv.data.TvStreamOption
import com.akhilpal.zyvor.tv.data.TvWatchlistStore
import com.akhilpal.zyvor.tv.data.loadEpisodes
import com.akhilpal.zyvor.tv.data.lookupProviderTitles
import com.akhilpal.zyvor.tv.data.streamsForEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun TvDetailsScreen(
    movie: Movie,
    prefs: TvPrefs,
    manager: NativeProviderManager,
    providers: List<ProviderExtension>,
    providersReady: Boolean,
    providerError: String?,
    autoPlay: Boolean,
    watchlistStore: TvWatchlistStore,
    historyStore: TvHistoryStore,
    progressStore: TvProgressStore,
    notificationStore: TvNotificationStore,
    downloadRepository: NativeDownloadRepository,
    onBack: () -> Unit,
    onSeasons: (TvProviderTitle) -> Unit,
    onPlay: (TvPlayRequest) -> Unit,
) {
    var lookup by remember(movie.id) { mutableStateOf<TvLookupResult?>(null) }
    var loading by remember(movie.id) { mutableStateOf(false) }
    var lookupError by remember(movie.id) { mutableStateOf<String?>(null) }
    var reload by remember(movie.id) { mutableStateOf(0) }
    var saved by remember(movie.id) { mutableStateOf(watchlistStore.contains(movie.id)) }
    var autoStarted by remember(movie.id) { mutableStateOf(false) }
    var downloadNote by remember(movie.id) { mutableStateOf<String?>(null) }
    val resume = remember(movie.id) { progressStore.get(movie) }
    val enabledProviders = remember(providers) { providers.filterNot { it.disabled } }

    LaunchedEffect(movie.id) { historyStore.record(movie) }

    LaunchedEffect(reload, providersReady, enabledProviders) {
        if (!providersReady) return@LaunchedEffect
        if (enabledProviders.isEmpty()) return@LaunchedEffect
        loading = true
        lookupError = null
        val outcome = withContext(Dispatchers.IO) {
            runCatching { lookupProviderTitles(manager, enabledProviders, movie.title) }
        }
        outcome
            .onSuccess { lookup = it }
            .onFailure { lookupError = it.localizedMessage ?: "Providers could not be reached." }
        loading = false
    }

    fun startPosition(): Long =
        if (prefs.resumePlayback) resume?.positionMs?.takeIf { it > 5_000 } ?: 0L else 0L

    fun play(options: List<TvStreamOption>, episodes: List<TvEpisodeRef> = emptyList(), index: Int = -1) {
        val first = options.firstOrNull() ?: return
        onPlay(
            TvPlayRequest(
                title = if (index >= 0) episodes.getOrNull(index)?.title ?: movie.title else movie.title,
                artwork = movie.backdrop.ifBlank { movie.poster },
                options = options,
                movie = movie,
                episodes = episodes,
                episodeIndex = index,
                startPositionMs = startPosition(),
                preferredAudio = prefs.preferredAudio,
                subtitlesEnabled = prefs.subtitlesEnabled,
                subtitleLanguage = prefs.subtitleLanguage,
            ),
        )
        historyStore.record(movie)
    }

    LaunchedEffect(lookup, autoPlay) {
        if (!autoPlay || autoStarted) return@LaunchedEffect
        val first = lookup?.titles?.firstOrNull { it.streams.isNotEmpty() } ?: return@LaunchedEffect
        autoStarted = true
        play(first.streams)
    }

    Box(Modifier.fillMaxSize().background(TvColors.Midnight)) {
        AsyncImage(
            model = movie.backdrop.ifBlank { movie.poster },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(430.dp),
        )
        Box(
            Modifier.fillMaxWidth().height(520.dp).background(
                Brush.verticalGradient(
                    0f to TvColors.Midnight.copy(alpha = 0.35f),
                    0.55f to TvColors.Midnight.copy(alpha = 0.85f),
                    1f to TvColors.Midnight,
                ),
            ),
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 280.dp, end = 60.dp, top = 90.dp, bottom = 48.dp),
        ) {
            item("head") {
                Column(Modifier.widthIn(max = 900.dp)) {
                    Text(movie.title, style = TvText.display, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        (listOfNotNull(movie.year.take(4).takeIf { it.isNotBlank() }) +
                            movie.genres.take(3) +
                            listOfNotNull(movie.rating.takeIf { it.isNotBlank() && it != "—" }?.let { "★ $it" }) +
                            listOfNotNull(movie.type.replaceFirstChar { it.uppercase() }))
                            .joinToString("  ·  "),
                        style = TvText.meta.copy(fontSize = 17.sp, color = TvColors.Silver),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        movie.overview.ifBlank { "No synopsis was supplied for this title." },
                        style = TvText.body,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val playable = lookup?.titles?.firstOrNull { it.streams.isNotEmpty() }
                        TvActionButton(
                            if (resume != null && prefs.resumePlayback) "▶  Resume" else "▶  Play",
                            primary = true,
                        ) {
                            if (playable != null) play(playable.streams) else reload++
                        }
                        TvActionButton(if (saved) "✓ In Watchlist" else "+ Watchlist") {
                            saved = watchlistStore.toggle(movie).any { it.id == movie.id }
                        }
                        TvActionButton("Download") {
                            val option = lookup?.titles?.firstOrNull { it.streams.isNotEmpty() }?.streams?.firstOrNull()
                            if (option == null) {
                                downloadNote = "No downloadable HTTP/HLS source was found yet."
                            } else {
                                runCatching { downloadRepository.enqueue(movie.title, option.source, movie.poster) }
                                    .onSuccess {
                                        downloadNote = "Download queued — see Downloads."
                                        notificationStore.add("Download queued", movie.title)
                                    }
                                    .onFailure { downloadNote = it.localizedMessage ?: "Could not queue this download." }
                            }
                        }
                        if (resume != null) {
                            TvActionButton("Remove progress") {
                                progressStore.remove(movie)
                                downloadNote = "Resume point cleared."
                            }
                        }
                    }
                    if (downloadNote != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(downloadNote ?: "", style = TvText.tiny, color = TvColors.Silver)
                    }
                }
            }

            item("sources-title") {
                Spacer(Modifier.height(34.dp))
                TvSectionHeader("Sources", if (loading) "Checking your providers…" else null)
            }

            item("sources") {
                when {
                    !providersReady -> Text("Starting the provider engine…", style = TvText.body, color = TvColors.Muted)
                    enabledProviders.isEmpty() -> TvMessage(
                        "No providers installed",
                        "Open Providers from the side rail to install a source, then return to this title.",
                    )

                    loading && lookup == null -> TvLoading("Asking ${enabledProviders.size} provider(s)…")
                    lookup == null -> Column {
                        Text(lookupError ?: providerError ?: "No provider responded.", style = TvText.body, color = TvColors.Muted)
                        Spacer(Modifier.height(12.dp))
                        TvActionButton("Try again", primary = true) { reload++ }
                    }

                    else -> {
                        val result = lookup!!
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (result.titles.isEmpty()) {
                                Text(
                                    "No provider returned a source for \"${movie.title}\".",
                                    style = TvText.body,
                                    color = TvColors.Muted,
                                )
                            }
                            result.titles.forEach { entry ->
                                ProviderTitleCard(
                                    entry = entry,
                                    onPlay = { option -> play(listOf(option)) },
                                    onPlayAll = { play(entry.streams) },
                                    onSeasons = { onSeasons(entry) },
                                )
                            }
                            if (result.errors.isNotEmpty()) {
                                Text("Provider diagnostics", style = TvText.section.copy(fontSize = 18.sp))
                                result.errors.forEach { Text("• $it", style = TvText.tiny) }
                            }
                            if (result.skippedTorrents > 0) {
                                Text(
                                    "${result.skippedTorrents} torrent source(s) skipped — ZYVOR TV plays direct HTTP/HLS streams.",
                                    style = TvText.tiny,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            TvActionButton("Refresh sources") { reload++ }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderTitleCard(
    entry: TvProviderTitle,
    onPlay: (TvStreamOption) -> Unit,
    onPlayAll: () -> Unit,
    onSeasons: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(TvColors.Smoke.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.provider.displayName, style = TvText.label.copy(fontSize = 19.sp))
                Text(
                    listOfNotNull(
                        entry.type.replaceFirstChar { it.uppercase() },
                        "${entry.streams.size} stream(s)",
                        entry.seasons.size.takeIf { it > 0 }?.let { "$it season(s)" },
                    ).joinToString(" · "),
                    style = TvText.tiny,
                )
            }
            if (entry.seasons.isNotEmpty()) {
                TvActionButton("Seasons", primary = true, onClick = onSeasons)
                Spacer(Modifier.width(10.dp))
            }
            if (entry.streams.isNotEmpty()) {
                TvActionButton("Play", primary = entry.seasons.isEmpty(), onClick = onPlayAll)
            }
        }
        if (entry.streams.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(entry.streams) { index, option ->
                    TvChip(
                        option.label.ifBlank { "Source ${index + 1}" },
                        selected = false,
                        onClick = { onPlay(option) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun TvSeasonsScreen(
    entry: TvProviderTitle,
    manager: NativeProviderManager,
    onBack: () -> Unit,
    onSeason: (TvSeason) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 60.dp, top = 34.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvActionButton("← Back", onClick = onBack)
            Spacer(Modifier.width(18.dp))
            Column {
                Text(entry.title, style = TvText.title)
                Text("${entry.provider.displayName} · ${entry.seasons.size} season(s)", style = TvText.meta)
            }
        }
        Spacer(Modifier.height(24.dp))
        if (entry.seasons.isEmpty()) {
            TvMessage("No seasons", "This provider published no seasons for this title.", "Back", onBack)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                items(entry.seasons, key = { it.link }) { season ->
                    SeasonCard(season = season, onClick = { onSeason(season) })
                }
            }
        }
    }
}

@Composable
private fun SeasonCard(season: TvSeason, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    TvFocusCard(onClick = onClick, shape = shape) { focused ->
        Column(
            Modifier
                .width(260.dp)
                .background(if (focused) TvColors.Glass else TvColors.Smoke, shape)
                .padding(22.dp),
        ) {
            Text(season.title, style = TvText.section.copy(fontSize = 20.sp), maxLines = 2)
            Spacer(Modifier.height(8.dp))
            Text("Open episodes", style = TvText.tiny)
        }
    }
}

@Composable
internal fun TvEpisodesScreen(
    entry: TvProviderTitle,
    season: TvSeason,
    movie: Movie,
    manager: NativeProviderManager,
    prefs: TvPrefs,
    onBack: () -> Unit,
    onPlay: (TvPlayRequest) -> Unit,
) {
    var episodes by remember(season.link) { mutableStateOf<List<TvEpisodeRef>>(emptyList()) }
    var loading by remember(season.link) { mutableStateOf(true) }
    var error by remember(season.link) { mutableStateOf<String?>(null) }
    var starting by remember(season.link) { mutableStateOf<String?>(null) }
    var reload by remember(season.link) { mutableStateOf(0) }

    LaunchedEffect(season.link, reload) {
        loading = true
        error = null
        val outcome = withContext(Dispatchers.IO) {
            runCatching { loadEpisodes(manager, entry.provider, season.link) }
        }
        outcome
            .onSuccess { episodes = it }
            .onFailure { error = it.localizedMessage ?: "Episodes could not be loaded." }
        loading = false
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun start(index: Int) {
        val episode = episodes.getOrNull(index) ?: return
        starting = episode.link
        scope.launch {
            val options = withContext(Dispatchers.IO) { streamsForEpisode(manager, episode) }
            starting = null
            if (options.isEmpty()) {
                error = "No playable stream for ${episode.title}."
            } else {
                onPlay(
                    TvPlayRequest(
                        title = episode.title,
                        artwork = movie.backdrop.ifBlank { movie.poster },
                        options = options,
                        movie = movie,
                        episodes = episodes,
                        episodeIndex = index,
                        preferredAudio = prefs.preferredAudio,
                        subtitlesEnabled = prefs.subtitlesEnabled,
                        subtitleLanguage = prefs.subtitleLanguage,
                    ),
                )
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 60.dp, top = 34.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvActionButton("← Back", onClick = onBack)
            Spacer(Modifier.width(18.dp))
            Column {
                Text(movie.title, style = TvText.title)
                Text("${season.title} · ${entry.provider.displayName}", style = TvText.meta)
            }
        }
        Spacer(Modifier.height(20.dp))
        when {
            loading -> TvLoading("Loading episodes…")
            episodes.isEmpty() -> TvMessage(
                "No episodes",
                error ?: "This season published no episodes.",
                actionLabel = "Retry",
                onAction = { reload++ },
            )

            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(episodes, key = { _, item -> item.link }) { index, episode ->
                    EpisodeRow(
                        index = index + 1,
                        episode = episode,
                        starting = starting == episode.link,
                        onClick = { start(index) },
                    )
                }
            }
        }
        if (error != null && episodes.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(error ?: "", style = TvText.tiny, color = TvColors.Danger)
        }
    }
}

@Composable
private fun EpisodeRow(index: Int, episode: TvEpisodeRef, starting: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    TvFocusCard(onClick = onClick, shape = shape, focusedScale = 1.01f) { focused ->
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (focused) TvColors.Glass else TvColors.Smoke.copy(alpha = 0.7f), shape)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$index".padStart(2, '0'), style = TvText.section.copy(fontSize = 18.sp, color = TvColors.Muted))
            Spacer(Modifier.width(18.dp))
            Text(episode.title, style = TvText.label.copy(fontSize = 18.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(if (starting) "Resolving…" else "▶ Play", style = TvText.tiny, color = TvColors.Silver)
        }
    }
}
