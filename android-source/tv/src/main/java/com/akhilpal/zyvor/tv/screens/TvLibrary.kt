package com.akhilpal.zyvor.tv.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.tv.Movie
import com.akhilpal.zyvor.tv.NativeDownloadRecord
import com.akhilpal.zyvor.tv.NativeDownloadRepository
import com.akhilpal.zyvor.tv.NativeDownloadStatus
import com.akhilpal.zyvor.tv.Source
import com.akhilpal.zyvor.tv.data.TvHistoryStore
import com.akhilpal.zyvor.tv.data.TvPlayRequest
import com.akhilpal.zyvor.tv.data.TvProgressEntry
import com.akhilpal.zyvor.tv.data.TvProgressStore
import com.akhilpal.zyvor.tv.data.TvStreamOption
import com.akhilpal.zyvor.tv.data.TvWatchlistStore
import com.akhilpal.zyvor.tv.percent
import com.akhilpal.zyvor.tv.progressFraction
import com.akhilpal.zyvor.tv.statusText
import java.io.File

@Composable
internal fun TvWatchlistScreen(store: TvWatchlistStore, onOpen: (Movie) -> Unit) {
    var items by remember { mutableStateOf(store.all()) }
    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Text("Watchlist", style = TvText.title)
        Text("${items.size} saved title(s) on this TV", style = TvText.meta)
        Spacer(Modifier.height(18.dp))
        if (items.isEmpty()) {
            TvMessage("Your watchlist is empty", "Press + Watchlist on any title to save it here.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(186.dp),
                contentPadding = PaddingValues(bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                items(items, key = { it.id }) { movie ->
                    Column {
                        TvPosterCard(movie, { onOpen(movie) }, width = 180.dp)
                        TvActionButton("Remove") { items = store.remove(movie) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvContinueWatchingScreen(progressStore: TvProgressStore, onOpen: (Movie) -> Unit) {
    var entries by remember { mutableStateOf(progressStore.all()) }
    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Text("Continue Watching", style = TvText.title)
        Text("Resume points stored on this device", style = TvText.meta)
        Spacer(Modifier.height(18.dp))
        if (entries.isEmpty()) {
            TvMessage("Nothing in progress", "Start a title and it will appear here.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(entries, key = { it.movie.id }) { entry ->
                    ProgressRow(
                        entry = entry,
                        onOpen = { onOpen(entry.movie) },
                        onRemove = {
                            progressStore.remove(entry.movie)
                            entries = progressStore.all()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressRow(entry: TvProgressEntry, onOpen: () -> Unit, onRemove: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    TvFocusCard(onClick = onOpen, shape = shape, focusedScale = 1.005f) { focused ->
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (focused) TvColors.Glass else TvColors.Smoke.copy(alpha = 0.75f), shape)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(entry.movie.title, style = TvText.label.copy(fontSize = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${(entry.fraction * 100).toInt()}% watched", style = TvText.tiny)
                Spacer(Modifier.height(8.dp))
                TvProgressBar(entry.fraction, Modifier.width(420.dp), height = 5.dp)
            }
            TvActionButton("Resume", primary = true, onClick = onOpen)
            Spacer(Modifier.width(10.dp))
            TvActionButton("Remove") { onRemove() }
        }
    }
}

@Composable
internal fun TvHistoryScreen(store: TvHistoryStore, onOpen: (Movie) -> Unit) {
    var items by remember { mutableStateOf(store.all()) }
    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("History", style = TvText.title)
                Text("${items.size} recently opened title(s)", style = TvText.meta)
            }
            if (items.isNotEmpty()) {
                TvActionButton("Clear history") { items = store.clear() }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (items.isEmpty()) {
            TvMessage("No history yet", "Titles you open will be listed here.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items, key = { it.movie.id + it.watchedAt }) { entry ->
                    val shape = RoundedCornerShape(12.dp)
                    TvFocusCard(onClick = { onOpen(entry.movie) }, shape = shape, focusedScale = 1.005f) { focused ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(if (focused) TvColors.Glass else TvColors.Smoke.copy(alpha = 0.7f), shape)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.movie.title, style = TvText.label.copy(fontSize = 18.sp), maxLines = 1)
                                Text(
                                    listOfNotNull(
                                        entry.movie.type.replaceFirstChar { it.uppercase() },
                                        entry.movie.year.take(4).takeIf { it.isNotBlank() },
                                    ).joinToString(" · "),
                                    style = TvText.tiny,
                                )
                            }
                            Text("▶", style = TvText.label)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvDownloadsScreen(repository: NativeDownloadRepository, onPlay: (TvPlayRequest) -> Unit) {
    val context = LocalContext.current
    val records by remember(repository) { repository.observe() }.collectAsState(initial = repository.list())
    var note by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Text("Downloads", style = TvText.title)
        Text("Queued HTTP and HLS transfers · stored on this device", style = TvText.meta)
        if (note != null) {
            Spacer(Modifier.height(8.dp))
            Text(note ?: "", style = TvText.tiny, color = TvColors.Silver)
        }
        Spacer(Modifier.height(18.dp))
        if (records.isEmpty()) {
            TvMessage(
                "No downloads yet",
                "Open a title, choose a direct HTTP/HLS source, then press Download on its details page.",
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(records, key = { it.id }) { record ->
                    DownloadRow(
                        record = record,
                        onPlay = {
                            val file = File(record.localPath)
                            if (!file.isFile) {
                                note = "The downloaded file is missing on disk."
                            } else {
                                onPlay(
                                    TvPlayRequest(
                                        title = record.title,
                                        artwork = record.artwork,
                                        options = listOf(
                                            TvStreamOption(
                                                provider = null,
                                                label = "Downloaded file",
                                                source = Source(
                                                    label = record.title,
                                                    url = Uri.fromFile(file).toString(),
                                                ),
                                            ),
                                        ),
                                    ),
                                )
                            }
                        },
                        onPause = { repository.pause(record.id) },
                        onResume = { repository.resume(record.id) },
                        onRemove = { repository.remove(record.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    record: NativeDownloadRecord,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRemove: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(TvColors.Smoke.copy(alpha = 0.78f), shape)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(record.title, style = TvText.label.copy(fontSize = 18.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(record.statusText, style = TvText.tiny)
            }
            if (record.status == NativeDownloadStatus.COMPLETED) {
                TvActionButton("Play", primary = true, onClick = onPlay)
                Spacer(Modifier.width(8.dp))
            }
            if (record.status == NativeDownloadStatus.DOWNLOADING || record.status == NativeDownloadStatus.QUEUED) {
                TvActionButton("Pause", onClick = onPause)
                Spacer(Modifier.width(8.dp))
            }
            if (record.status == NativeDownloadStatus.PAUSED || record.status == NativeDownloadStatus.FAILED) {
                TvActionButton("Resume", primary = true, onClick = onResume)
                Spacer(Modifier.width(8.dp))
            }
            TvActionButton("Remove") { onRemove() }
        }
        val fraction = record.progressFraction
        if (fraction != null && record.status != NativeDownloadStatus.COMPLETED) {
            Spacer(Modifier.height(10.dp))
            TvProgressBar(fraction, height = 5.dp)
            Text("${record.percent ?: 0}%", style = TvText.tiny)
        }
    }
}
