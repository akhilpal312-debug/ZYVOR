package com.akhilpal.zyvor.tv.screens

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.tv.BuildConfig
import com.akhilpal.zyvor.tv.NativeProviderManager
import com.akhilpal.zyvor.tv.NativeProviderRepository
import com.akhilpal.zyvor.tv.ProviderExtension
import com.akhilpal.zyvor.tv.ProviderHealth
import com.akhilpal.zyvor.tv.ProviderHealthStore
import com.akhilpal.zyvor.tv.data.TvHistoryStore
import com.akhilpal.zyvor.tv.data.TvNotificationStore
import com.akhilpal.zyvor.tv.data.TvPrefs
import com.akhilpal.zyvor.tv.data.TvProgressStore
import com.akhilpal.zyvor.tv.data.TvWatchlistStore
import com.akhilpal.zyvor.tv.data.providerKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun TvScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            TvActionButton("← Back", onClick = onBack)
            Spacer(Modifier.width(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = TvText.title)
            if (subtitle != null) Text(subtitle, style = TvText.meta)
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String, detail: String? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    TvFocusCard(onClick = onClick, shape = shape, focusedScale = 1.005f) { focused ->
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (focused) TvColors.Glass else TvColors.Smoke.copy(alpha = 0.72f), shape)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = TvText.label.copy(fontSize = 18.sp))
                if (detail != null) Text(detail, style = TvText.tiny)
            }
            Text(value, style = TvText.body.copy(fontSize = 17.sp), color = TvColors.Silver)
        }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, detail: String? = null, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    TvFocusCard(onClick = onToggle, shape = shape, focusedScale = 1.005f) { focused ->
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (focused) TvColors.Glass else TvColors.Smoke.copy(alpha = 0.72f), shape)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = TvText.label.copy(fontSize = 18.sp))
                if (detail != null) Text(detail, style = TvText.tiny)
            }
            Box(
                Modifier
                    .width(64.dp)
                    .height(32.dp)
                    .background(if (checked) TvColors.Platinum else TvColors.GlassEdge, RoundedCornerShape(50)),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .width(24.dp)
                        .height(24.dp)
                        .background(if (checked) TvColors.Midnight else TvColors.Silver, RoundedCornerShape(50)),
                )
            }
        }
    }
}

/* ---------------------------------------------------------------------------------------
 * Provider Manager: installed providers, diagnostics, sources
 * ------------------------------------------------------------------------------------- */

@Composable
internal fun TvProvidersScreen(
    prefs: TvPrefs,
    repository: NativeProviderRepository,
    manager: NativeProviderManager,
    healthStore: ProviderHealthStore,
    installed: List<ProviderExtension>,
    ready: Boolean,
    error: String?,
    disabledKeys: Set<String>,
    onToggleProvider: (ProviderExtension, Boolean) -> Unit,
    onInstalledChanged: (List<ProviderExtension>) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var health by remember { mutableStateOf(healthStore.all()) }
    var available by remember { mutableStateOf<List<ProviderExtension>>(emptyList()) }
    var sources by remember { mutableStateOf(repository.sources()) }
    var loadingAvailable by remember { mutableStateOf(false) }
    var availableError by remember { mutableStateOf<String?>(null) }
    var busyProvider by remember { mutableStateOf<String?>(null) }
    var diagnosticMessage by remember { mutableStateOf<String?>(null) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }

    fun refreshInstalled() {
        onInstalledChanged(repository.installedProviders())
        sources = repository.sources()
    }

    LaunchedEffect(Unit) {
        loadingAvailable = true
        val outcome = withContext(Dispatchers.IO) { runCatching { repository.providers() } }
        outcome
            .onSuccess { available = it }
            .onFailure { availableError = it.localizedMessage ?: "The provider source could not be reached." }
        loadingAvailable = false
    }

    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        TvScreenHeader(
            "Provider Manager",
            "${installed.size} installed · ${sources.size} source(s) · remote-first diagnostics",
            onBack,
        )
        if (!ready) {
            TvLoading("Starting the provider engine…")
            return@Column
        }
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error, style = TvText.tiny, color = TvColors.Danger)
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item("installed-title") { TvSectionHeader("Installed providers") }
            items(installed, key = { providerKey(it) }) { provider ->
                val key = providerKey(provider)
                val record: ProviderHealth? = health[key]
                val enabled = !disabledKeys.contains(key) && !provider.disabled
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(TvColors.Smoke.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                        .padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(provider.displayName, style = TvText.label.copy(fontSize = 19.sp))
                            Text(
                                listOfNotNull(
                                    "v${provider.version}",
                                    provider.type,
                                    provider.source.author,
                                    if (enabled) "enabled" else "disabled",
                                ).joinToString(" · "),
                                style = TvText.tiny,
                            )
                            Text(
                                when {
                                    record == null -> "Not tested yet"
                                    record.ok -> "Healthy · ${record.message}"
                                    else -> "Failed · ${record.error.ifBlank { record.message }}"
                                },
                                style = TvText.tiny,
                                color = when {
                                    record == null -> TvColors.Muted
                                    record.ok -> TvColors.Good
                                    else -> TvColors.Danger
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (busyProvider == key && diagnosticMessage != null) {
                                Text(diagnosticMessage ?: "", style = TvText.tiny, color = TvColors.Silver)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvActionButton(if (enabled) "Disable" else "Enable") {
                                onToggleProvider(provider, !enabled)
                            }
                            TvActionButton(if (busyProvider == key) "Testing…" else "Test", primary = true) {
                                if (busyProvider != null) return@TvActionButton
                                busyProvider = key
                                diagnosticMessage = "Starting…"
                                scope.launch {
                                    val outcome = withContext(Dispatchers.IO) {
                                        runCatching {
                                            manager.testProvider(provider) { progress ->
                                                mainHandler.post { diagnosticMessage = progress }
                                            }
                                        }
                                    }
                                    val now = System.currentTimeMillis()
                                    outcome
                                        .onSuccess {
                                            health = healthStore.put(key, ProviderHealth(true, it, "", now, "catalog, posts, meta, streams"))
                                            diagnosticMessage = it
                                        }
                                        .onFailure {
                                            val message = it.localizedMessage ?: "Provider test failed."
                                            health = healthStore.put(key, ProviderHealth(false, "Test failed", message, now, ""))
                                            diagnosticMessage = message
                                        }
                                    busyProvider = null
                                }
                            }
                            TvActionButton("Remove") {
                                scope.launch {
                                    withContext(Dispatchers.IO) { runCatching { repository.remove(provider) } }
                                    refreshInstalled()
                                }
                            }
                        }
                    }
                }
            }

            item("available-title") { TvSectionHeader("Available from your sources", if (loadingAvailable) "Fetching manifest…" else null) }
            if (availableError != null) {
                item("available-error") {
                    Text(availableError ?: "", style = TvText.tiny, color = TvColors.Danger)
                }
            }
            items(available.filterNot { candidate -> installed.any { it.value == candidate.value && it.source.author == candidate.source.author } }, key = { "avail-${providerKey(it)}" }) { provider ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(TvColors.Smoke.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(provider.displayName, style = TvText.label.copy(fontSize = 18.sp))
                        Text("v${provider.version} · ${provider.source.author}", style = TvText.tiny)
                    }
                    TvActionButton("Install", primary = true) {
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { repository.installProvider(provider) } }
                            refreshInstalled()
                        }
                    }
                }
            }

            item("sources-title") { TvSectionHeader("Sources") }
            item("sources-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton("Add source", primary = true) { showSourceDialog = true }
                    TvActionButton(if (showDiagnostics) "Hide diagnostics" else "Show diagnostics") {
                        showDiagnostics = !showDiagnostics
                    }
                }
            }
            items(sources, key = { it.author }) { source ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(TvColors.Smoke.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(source.author, style = TvText.label.copy(fontSize = 18.sp))
                        Text(source.url, style = TvText.tiny, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TvActionButton(if (source.isDefault) "Default ✓" else "Make default") {
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { repository.setDefaultSource(source.author) } }
                            refreshInstalled()
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    TvActionButton("Remove") {
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { repository.removeSource(source.author) } }
                            refreshInstalled()
                        }
                    }
                }
            }
            if (showDiagnostics) {
                item("diagnostics") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(TvColors.Coal, RoundedCornerShape(14.dp))
                            .padding(18.dp),
                    ) {
                        Text("Provider diagnostics", style = TvText.section.copy(fontSize = 18.sp))
                        Spacer(Modifier.height(8.dp))
                        Text(healthStore.exportJson(), style = TvText.tiny, maxLines = 30, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showSourceDialog) {
        TvTextEntry(
            title = "Add a provider source",
            initial = "Zenda-Cross",
            hint = "GitHub author or raw.githubusercontent.com URL",
            onCancel = { showSourceDialog = false },
        ) { value ->
            showSourceDialog = false
            scope.launch {
                withContext(Dispatchers.IO) {
                    runCatching { repository.addSource(value, makeDefault = false) }
                }
                refreshInstalled()
            }
        }
    }
}

/* ---------------------------------------------------------------------------------------
 * Notifications / Profile
 * ------------------------------------------------------------------------------------- */

@Composable
internal fun TvNotificationsScreen(store: TvNotificationStore, onBack: () -> Unit) {
    var items by remember { mutableStateOf(store.all()) }
    val formatter = remember { SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()) }
    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvScreenHeader("Notifications", "${items.size} message(s)", onBack)
            if (items.isNotEmpty()) {
                Spacer(Modifier.width(14.dp))
                TvActionButton("Clear all") { items = store.clear() }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (items.isEmpty()) {
            TvMessage("No notifications", "Download and provider events appear here.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items) { notice ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(TvColors.Smoke.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                            .padding(18.dp),
                    ) {
                        Text(notice.title, style = TvText.label.copy(fontSize = 18.sp))
                        Text(notice.detail, style = TvText.body.copy(fontSize = 16.sp), color = TvColors.Silver)
                        Spacer(Modifier.height(6.dp))
                        Text(formatter.format(Date(notice.at)), style = TvText.tiny)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvProfileScreen(
    prefs: TvPrefs,
    watchlistStore: TvWatchlistStore,
    historyStore: TvHistoryStore,
    progressStore: TvProgressStore,
    onBack: () -> Unit,
) {
    var name by remember { mutableStateOf(prefs.profileName) }
    var avatar by remember { mutableStateOf(prefs.avatarIndex) }
    var editing by remember { mutableStateOf(false) }
    val avatars = listOf("A", "Z", "★", "◆")
    val watchlist = remember { watchlistStore.all() }
    val history = remember { historyStore.all() }
    val progress = remember { progressStore.all() }

    Column(Modifier.fillMaxSize().padding(start = 280.dp, end = 48.dp, top = 30.dp)) {
        TvScreenHeader("Profile", "Local profile for this TV", onBack)
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(110.dp)
                    .height(110.dp)
                    .background(TvColors.Glass, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Text(avatars[avatar % avatars.size], style = TvText.display.copy(fontSize = 40.sp))
            }
            Spacer(Modifier.width(26.dp))
            Column {
                Text(name, style = TvText.title.copy(fontSize = 28.sp))
                Text("ZYVOR TV · local profile, no account required", style = TvText.meta)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton("Change name", primary = true) { editing = true }
                    TvActionButton("Change avatar") {
                        avatar = (avatar + 1) % avatars.size
                        prefs.avatarIndex = avatar
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Watchlist", "${watchlist.size}")
            StatCard("History", "${history.size}")
            StatCard("In progress", "${progress.size}")
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "ZYVOR TV keeps your library on this device. Nothing is uploaded, and the mobile app has its own separate data.",
            style = TvText.body,
            color = TvColors.Muted,
            modifier = Modifier.widthIn(max = 900.dp),
        )
    }

    if (editing) {
        TvTextEntry("Profile name", name, onCancel = { editing = false }) { value ->
            editing = false
            if (value.isNotBlank()) {
                name = value
                prefs.profileName = value
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Column(
        Modifier
            .width(190.dp)
            .background(TvColors.Smoke.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(18.dp),
    ) {
        Text(value, style = TvText.title.copy(fontSize = 30.sp))
        Text(label, style = TvText.tiny)
    }
}

/* ---------------------------------------------------------------------------------------
 * Settings
 * ------------------------------------------------------------------------------------- */

@Composable
internal fun TvSettingsScreen(prefs: TvPrefs, onNavigate: (com.akhilpal.zyvor.tv.TvRoute) -> Unit, onBack: () -> Unit) {
    var splash by remember { mutableStateOf(prefs.splashEnabled) }
    var continueWatching by remember { mutableStateOf(prefs.showContinueWatching) }
    var notifications by remember { mutableStateOf(prefs.notificationsEnabled) }
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 280.dp, end = 48.dp, top = 30.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TvScreenHeader("Settings", "ZYVOR TV · ${BuildConfig.VERSION_NAME}", onBack)
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(max = 900.dp)) {
            SettingToggle("Startup animation", splash, "Play the cinematic intro once per launch") {
                splash = !splash
                prefs.splashEnabled = splash
            }
            SettingToggle("Continue Watching", continueWatching, "Show resumable titles on Home") {
                continueWatching = !continueWatching
                prefs.showContinueWatching = continueWatching
            }
            SettingToggle("Notifications", notifications, "Download and provider messages") {
                notifications = !notifications
                prefs.notificationsEnabled = notifications
            }
            SettingRow("Playback settings", "Open", "Seek step, speed, autoplay, PiP") {
                onNavigate(com.akhilpal.zyvor.tv.TvRoute.PlaybackSettings)
            }
            SettingRow("Subtitle settings", "Open", "Language, size, opacity") {
                onNavigate(com.akhilpal.zyvor.tv.TvRoute.SubtitleSettings)
            }
            SettingRow("Provider Manager", "Open", "Install, test and diagnose providers") {
                onNavigate(com.akhilpal.zyvor.tv.TvRoute.Providers)
            }
            SettingRow("Profile", "Open", "Local TV profile") {
                onNavigate(com.akhilpal.zyvor.tv.TvRoute.Profile)
            }
            SettingRow("Notifications", "Open", "Message history") {
                onNavigate(com.akhilpal.zyvor.tv.TvRoute.Notifications)
            }
            SettingRow("About ZYVOR TV", "Open", "Version, credits, update guide") {
                onNavigate(com.akhilpal.zyvor.tv.TvRoute.About)
            }
        }
    }
}

@Composable
internal fun TvPlaybackSettingsScreen(prefs: TvPrefs, onBack: () -> Unit) {
    var autoplay by remember { mutableStateOf(prefs.autoplayNext) }
    var resume by remember { mutableStateOf(prefs.resumePlayback) }
    var pip by remember { mutableStateOf(prefs.pictureInPicture) }
    var seek by remember { mutableStateOf(prefs.seekStepSeconds) }
    var speed by remember { mutableStateOf(prefs.defaultSpeed) }
    var audio by remember { mutableStateOf(prefs.preferredAudio) }
    val audioOptions = listOf("Auto", "Hindi", "English", "Tamil", "Telugu", "Korean", "Japanese")

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 280.dp, end = 48.dp, top = 30.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TvScreenHeader("Playback settings", "Remote-first playback behaviour", onBack)
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(max = 900.dp)) {
            SettingToggle("Autoplay next episode", autoplay, "Start the next episode when one ends") {
                autoplay = !autoplay
                prefs.autoplayNext = autoplay
            }
            SettingToggle("Resume playback", resume, "Continue from the saved position") {
                resume = !resume
                prefs.resumePlayback = resume
            }
            SettingToggle("Picture-in-Picture", pip, "Where the device supports PiP") {
                pip = !pip
                prefs.pictureInPicture = pip
            }
            SettingRow("Seek step", "${seek}s", "Left/Right on the remote") {
                seek = when (seek) {
                    5 -> 10
                    10 -> 30
                    else -> 5
                }
                prefs.seekStepSeconds = seek
            }
            SettingRow("Default speed", if (speed == speed.toInt().toFloat()) "${speed.toInt()}x" else "${speed}x", "Applied to new playback") {
                speed = when (speed) {
                    0.75f -> 1f
                    1f -> 1.25f
                    1.25f -> 1.5f
                    1.5f -> 2f
                    else -> 0.75f
                }
                prefs.defaultSpeed = speed
            }
            SettingRow("Preferred audio", audio, "Selects a matching audio track when available") {
                audio = audioOptions[(audioOptions.indexOf(audio).coerceAtLeast(0) + 1) % audioOptions.size]
                prefs.preferredAudio = audio
            }
        }
    }
}

@Composable
internal fun TvSubtitleSettingsScreen(prefs: TvPrefs, onBack: () -> Unit) {
    var enabled by remember { mutableStateOf(prefs.subtitlesEnabled) }
    var language by remember { mutableStateOf(prefs.subtitleLanguage) }
    var size by remember { mutableStateOf(prefs.subtitleSizeSp) }
    var opacity by remember { mutableStateOf(prefs.subtitleOpacity) }
    val languages = listOf("Auto", "English", "Hindi", "Tamil", "Telugu", "Off")

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 280.dp, end = 48.dp, top = 30.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TvScreenHeader("Subtitle settings", "Text tracks supplied by the stream", onBack)
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(max = 900.dp)) {
            SettingToggle("Subtitles", enabled, "Turn text tracks on for new playback") {
                enabled = !enabled
                prefs.subtitlesEnabled = enabled
            }
            SettingRow("Preferred language", language, "Picks a matching track when the stream has one") {
                language = languages[(languages.indexOf(language).coerceAtLeast(0) + 1) % languages.size]
                prefs.subtitleLanguage = language
            }
            SettingRow("Text size", "${size.toInt()} sp", "D-pad centre to increase, long press not needed") {
                size = if (size >= 34f) 16f else size + 2f
                prefs.subtitleSizeSp = size
            }
            SettingRow("Text opacity", "${(opacity * 100).toInt()}%", "Cycle 40% → 100%") {
                opacity = if (opacity >= 0.95f) 0.4f else (opacity + 0.2f).coerceAtMost(1f)
                prefs.subtitleOpacity = opacity
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(TvColors.Coal, RoundedCornerShape(14.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Subtitle preview · ZYVOR TV",
                    style = TvText.body.copy(fontSize = size.sp),
                    color = Color.White.copy(alpha = opacity),
                )
            }
        }
    }
}

@Composable
internal fun TvAboutScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 280.dp, end = 48.dp, top = 30.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TvScreenHeader("About ZYVOR TV", "Cinema Without Limits.", onBack)
        Spacer(Modifier.height(20.dp))
        Text("ZYVOR TV", style = TvText.display.copy(fontSize = 44.sp))
        Text(
            "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · ${BuildConfig.APPLICATION_ID}",
            style = TvText.meta,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "An independent Android TV edition of ZYVOR, built for the 10-foot screen. " +
                "The mobile app (com.akhilpal.zyvor) is a separate installation with its own data, " +
                "versioning and update lifecycle. Installing or updating this TV app never replaces it.",
            style = TvText.body,
            modifier = Modifier.widthIn(max = 980.dp),
        )
        Spacer(Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.widthIn(max = 980.dp)) {
            AboutBlock("Developer", "Akhil Pal · github.com/akhilpal312-debug")
            AboutBlock("Design", "Midnight black, smoky grey, pearl white and platinum silver, with frosted glass surfaces.")
            AboutBlock(
                "Metadata",
                "Title, artwork and synopsis metadata are supplied by the public Cinemeta catalog. " +
                    "Playback sources come from provider extensions installed by the user; each provider " +
                    "keeps its own author, version and licence.",
            )
            AboutBlock(
                "Updates",
                "Install a newer ZYVOR-TV.apk over this one to update in place. The package ID stays " +
                    "com.akhilpal.zyvor.tv and the signing identity stays the same, so settings, " +
                    "watchlist and downloads are preserved. The mobile APK is updated separately.",
            )
            AboutBlock(
                "Signing",
                "Release builds are signed with the ZYVOR release keystore. Keep keystore.properties " +
                    "and the .jks file backed up privately: losing them means future TV builds can no " +
                    "longer update in place.",
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun AboutBlock(title: String, body: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(TvColors.Smoke.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(18.dp),
    ) {
        Text(title, style = TvText.label.copy(fontSize = 17.sp))
        Spacer(Modifier.height(4.dp))
        Text(body, style = TvText.body.copy(fontSize = 16.sp), color = TvColors.Muted)
    }
}

/* ---------------------------------------------------------------------------------------
 * On-screen text entry (no touch keyboard on a TV)
 * ------------------------------------------------------------------------------------- */

@Composable
private fun TvTextEntry(
    title: String,
    initial: String,
    hint: String? = null,
    onCancel: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.9f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .background(TvColors.Coal, RoundedCornerShape(18.dp))
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = TvText.section)
            if (hint != null) Text(hint, style = TvText.tiny)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .widthIn(min = 720.dp)
                    .background(TvColors.Midnight, RoundedCornerShape(10.dp))
                    .padding(14.dp),
            ) {
                Text(text.ifBlank { " " }, style = TvText.body.copy(fontSize = 20.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(12.dp))
            val rows = listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm", "._-/:@")
            rows.forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { character ->
                        TvDialogKey(
                            label = character.toString(),
                            modifier = if (rowIndex == 0 && character == '1') Modifier.focusRequester(focus) else Modifier,
                        ) { text += character }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvDialogKey("Space", width = 150.dp) { text += " " }
                TvDialogKey("⌫", width = 80.dp) { text = text.dropLast(1) }
                TvDialogKey("Clear", width = 100.dp) { text = "" }
                TvDialogKey("Cancel", width = 110.dp, onClick = onCancel)
                TvDialogKey("Save", width = 110.dp, primary = true) { onSubmit(text.trim()) }
            }
        }
    }
}

@Composable
private fun TvDialogKey(
    label: String,
    width: androidx.compose.ui.unit.Dp = 56.dp,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(9.dp)
    TvFocusCard(onClick = onClick, shape = shape, modifier = modifier.width(width), focusedScale = 1.06f) { focused ->
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    when {
                        primary -> if (focused) TvColors.Platinum else TvColors.Pearl
                        focused -> TvColors.Platinum
                        else -> TvColors.Glass
                    },
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = TvText.label.copy(fontSize = 16.sp),
                color = if (primary || focused) TvColors.Midnight else TvColors.Pearl,
                maxLines = 1,
            )
        }
    }
}
