package com.akhilpal.zyvor.tv.screens

import android.net.Uri
import androidx.annotation.OptIn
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.akhilpal.zyvor.tv.NativeProviderManager
import com.akhilpal.zyvor.tv.data.TvPlayRequest
import com.akhilpal.zyvor.tv.data.TvPrefs
import com.akhilpal.zyvor.tv.data.TvStreamOption
import com.akhilpal.zyvor.tv.data.streamsForEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private fun formatTime(millis: Long): String {
    if (millis <= 0L) return "00:00"
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@OptIn(UnstableApi::class)
@Composable
internal fun TvPlayerScreen(
    request: TvPlayRequest,
    prefs: TvPrefs,
    manager: NativeProviderManager,
    onBack: () -> Unit,
    onProgress: (com.akhilpal.zyvor.tv.Movie, Long, Long) -> Unit,
    onEnterPictureInPicture: () -> Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var options by remember(request) { mutableStateOf(request.options) }
    var optionIndex by remember(request) { mutableStateOf(0) }
    var episodeIndex by remember(request) { mutableStateOf(request.episodeIndex) }
    var title by remember(request) { mutableStateOf(request.title) }
    var controlsVisible by remember { mutableStateOf(true) }
    var trackPanel by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var speed by remember(request) { mutableStateOf(prefs.defaultSpeed) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val rootFocus = remember { FocusRequester() }
    val controlsFocus = remember { FocusRequester() }

    val option: TvStreamOption? = options.getOrNull(optionIndex)

    val player = remember(option?.source?.url) {
        val source = option?.source ?: return@remember null
        val httpFactory = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(source.headers)
            .setAllowCrossProtocolRedirects(true)
        val builder = ExoPlayer.Builder(context).setMediaSourceFactory(
            DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory)),
        )
        builder.build().apply {
            val uri = Uri.parse(source.url)
            val itemBuilder = MediaItem.Builder().setUri(uri)
            val isHls = source.type.equals("hls", true) || source.type.equals("m3u8", true) ||
                uri.lastPathSegment.orEmpty().substringBefore('?').endsWith(".m3u8", true)
            if (isHls) itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            if (source.subtitles.isNotEmpty()) {
                itemBuilder.setSubtitleConfigurations(
                    source.subtitles.map { track ->
                        MediaItem.SubtitleConfiguration.Builder(Uri.parse(track.url))
                            .setMimeType(track.mimeType.ifBlank { MimeTypes.TEXT_VTT })
                            .setLanguage(track.language)
                            .setLabel(track.title)
                            .build()
                    },
                )
            }
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            volume = 1f
            setMediaItem(itemBuilder.build(), request.startPositionMs.coerceAtLeast(0L))
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player) {
        if (player == null) return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    duration = player.duration.coerceAtLeast(0L)
                    applyPreferences(player, prefs)
                }
                if (playbackState == Player.STATE_ENDED) {
                    val next = request.episodes.getOrNull(episodeIndex + 1)
                    if (prefs.autoplayNext && next != null) {
                        playEpisode(next.title, next, request, manager, scope) { newOptions, newTitle, newIndex ->
                            options = newOptions
                            optionIndex = 0
                            episodeIndex = newIndex
                            title = newTitle
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = error.localizedMessage ?: "This stream could not be played."
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            val media = request.movie
            if (media != null && player.duration > 0) onProgress(media, player.currentPosition, player.duration)
            player.release()
        }
    }

    // Position/duration polling, plus a periodic checkpoint so a crash loses no more than 5 s.
    LaunchedEffect(player) {
        if (player == null) return@LaunchedEffect
        var checkpoint = 0
        while (true) {
            position = player.currentPosition
            duration = player.duration.coerceAtLeast(0L)
            playing = player.isPlaying
            checkpoint++
            if (checkpoint % 10 == 0) {
                val media = request.movie
                if (media != null && duration > 0) onProgress(media, position, duration)
            }
            delay(500)
        }
    }

    LaunchedEffect(player, speed) {
        player?.setPlaybackParameters(PlaybackParameters(speed))
    }

    LaunchedEffect(player, option?.source?.url) { errorMessage = null }

    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player?.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(6000)
            controlsVisible = false
        }
    }

    LaunchedEffect(controlsVisible, trackPanel) {
        if (controlsVisible && trackPanel == null) {
            runCatching { controlsFocus.requestFocus() }
        } else if (!controlsVisible) {
            runCatching { rootFocus.requestFocus() }
        }
    }

    fun seekBy(deltaMs: Long) {
        val current = player ?: return
        val target = (current.currentPosition + deltaMs).coerceIn(0L, current.duration.coerceAtLeast(0L))
        current.seekTo(target)
        position = target
        controlsVisible = true
    }

    fun togglePlayback() {
        val current = player ?: return
        if (current.isPlaying) current.pause() else current.play()
        controlsVisible = true
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyUp) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        if (!controlsVisible) { togglePlayback(); true } else false
                    }

                    Key.DirectionLeft -> {
                        if (!controlsVisible) { seekBy(-prefs.seekStepSeconds * 1000L); true } else false
                    }

                    Key.DirectionRight -> {
                        if (!controlsVisible) { seekBy(prefs.seekStepSeconds * 1000L); true } else false
                    }

                    Key.DirectionUp, Key.DirectionDown -> {
                        if (!controlsVisible) { controlsVisible = true; true } else false
                    }

                    Key.MediaPlayPause -> { togglePlayback(); true }
                    Key.MediaFastForward -> { seekBy(30_000L); true }
                    Key.MediaRewind -> { seekBy(-30_000L); true }
                    Key.Menu -> { trackPanel = "audio"; true }
                    else -> false
                }
            },
    ) {
        if (player != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        setBackgroundColor(android.graphics.Color.BLACK)
                        keepScreenOn = true
                    }
                },
                update = { view ->
                    view.player = player
                    view.subtitleView?.apply {
                        setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, prefs.subtitleSizeSp)
                        setBottomPaddingFraction(0.06f)
                        setStyle(
                            androidx.media3.ui.CaptionStyleCompat(
                                android.graphics.Color.argb((prefs.subtitleOpacity.coerceIn(0f, 1f) * 255).toInt(), 255, 255, 255),
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                                androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                null,
                            ),
                        )
                    }
                },
                onRelease = { it.player = null },
            )
        }

        if (!playing && player != null && errorMessage == null && !controlsVisible) {
            Box(Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                TvGlyph(TvGlyphKind.Play, tint = TvColors.Pearl.copy(alpha = 0.85f), size = 74.dp)
            }
        }

        if (controlsVisible) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color.Black.copy(alpha = 0.72f),
                            1f to Color.Black.copy(alpha = 0.95f),
                        ),
                    )
                    .padding(start = 56.dp, end = 56.dp, top = 90.dp, bottom = 28.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = TvText.section.copy(fontSize = 26.sp))
                        Text(
                            listOfNotNull(
                                option?.provider?.displayName,
                                option?.label,
                                request.episodes.getOrNull(episodeIndex)?.title,
                            ).joinToString(" · "),
                            style = TvText.tiny,
                        )
                    }
                    Text("${formatTime(position)} / ${formatTime(duration)}", style = TvText.meta)
                }
                Spacer(Modifier.height(10.dp))
                TvProgressBar(
                    fraction = if (duration > 0) position.toFloat() / duration else 0f,
                    height = 6.dp,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton(if (playing) "⏸ Pause" else "▶ Play", primary = true) {
                        togglePlayback()
                    }
                    TvActionButton("⏪ ${prefs.seekStepSeconds}s") { seekBy(-prefs.seekStepSeconds * 1000L) }
                    TvActionButton("${prefs.seekStepSeconds}s ⏩") { seekBy(prefs.seekStepSeconds * 1000L) }
                    TvActionButton("Audio") { trackPanel = "audio" }
                    TvActionButton("Subtitles") { trackPanel = "text" }
                    TvActionButton("Speed ${speedLabel(speed)}") {
                        speed = nextSpeed(speed)
                    }
                    if (options.size > 1) {
                        TvActionButton("Sources") { trackPanel = "sources" }
                    }
                    if (request.episodes.getOrNull(episodeIndex + 1) != null) {
                        TvActionButton("Next episode") {
                            val next = request.episodes[episodeIndex + 1]
                            playEpisode(next.title, next, request, manager, scope) { newOptions, newTitle, newIndex ->
                                options = newOptions
                                optionIndex = 0
                                episodeIndex = newIndex
                                title = newTitle
                            }
                        }
                    }
                    if (prefs.pictureInPicture) {
                        TvActionButton("PiP") { onEnterPictureInPicture() }
                    }
                    TvActionButton("Close") { onBack() }
                }
            }
        }

        if (errorMessage != null) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.86f), RoundedCornerShape(18.dp))
                    .padding(36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("This source could not be played", style = TvText.title)
                Spacer(Modifier.height(10.dp))
                Text(errorMessage ?: "", style = TvText.body, color = TvColors.Muted)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (options.size > 1) {
                        TvActionButton("Try another source", primary = true) {
                            optionIndex = (optionIndex + 1) % options.size
                            errorMessage = null
                        }
                    }
                    TvActionButton("Back", onClick = onBack)
                }
            }
        }

        val panel = trackPanel
        if (panel != null && player != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .padding(horizontal = 160.dp, vertical = 70.dp),
            ) {
                Column {
                    Text(
                        when (panel) {
                            "audio" -> "Audio track"
                            "text" -> "Subtitles"
                            else -> "Playback source"
                        },
                        style = TvText.title,
                    )
                    Spacer(Modifier.height(18.dp))
                    when (panel) {
                        "sources" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(options) { index, source ->
                                TvActionButton(
                                    "${source.label}${if (index == optionIndex) "  ✓" else ""}",
                                    primary = index == optionIndex,
                                ) {
                                    optionIndex = index
                                    trackPanel = null
                                }
                            }
                        }

                        else -> {
                            val type = if (panel == "audio") C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
                            val groups = player.currentTracks.groups.filter { it.type == type }
                            if (groups.isEmpty()) {
                                Text("This stream has no ${if (panel == "audio") "separate audio" else "subtitle"} tracks.", style = TvText.body, color = TvColors.Muted)
                            }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (panel == "text") {
                                    item {
                                        TvActionButton("Off", primary = !prefs.subtitlesEnabled) {
                                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                                            prefs.subtitlesEnabled = false
                                            trackPanel = null
                                        }
                                    }
                                }
                                items(groups.size) { groupIndex ->
                                    val group = groups[groupIndex]
                                    TvActionButton(
                                        group.mediaTrackGroup.getFormat(0).label
                                            ?: group.mediaTrackGroup.getFormat(0).language
                                            ?: "Track ${groupIndex + 1}",
                                    ) {
                                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                            .setTrackTypeDisabled(type, false)
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                                            .build()
                                        if (panel == "text") prefs.subtitlesEnabled = true
                                        trackPanel = null
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    TvActionButton("Back") { trackPanel = null }
                }
            }
        }
    }
}

private fun speedLabel(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}x" else "${speed}x"

private fun nextSpeed(speed: Float): Float = when (speed) {
    0.75f -> 1f
    1f -> 1.25f
    1.25f -> 1.5f
    1.5f -> 2f
    else -> 0.75f
}

@OptIn(UnstableApi::class)
private fun applyPreferences(player: ExoPlayer, prefs: TvPrefs) {
    runCatching {
        val builder = player.trackSelectionParameters.buildUpon()
        if (!prefs.subtitlesEnabled) builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        player.trackSelectionParameters = builder.build()
        player.setPlaybackParameters(PlaybackParameters(prefs.defaultSpeed))
    }
}

private fun playEpisode(
    label: String,
    episode: com.akhilpal.zyvor.tv.data.TvEpisodeRef,
    request: TvPlayRequest,
    manager: NativeProviderManager,
    scope: kotlinx.coroutines.CoroutineScope,
    onReady: (List<TvStreamOption>, String, Int) -> Unit,
) {
    scope.launch {
        val streams = withContext(Dispatchers.IO) { streamsForEpisode(manager, episode) }
        if (streams.isNotEmpty()) {
            onReady(
                streams,
                label,
                request.episodes.indexOfFirst { it.link == episode.link },
            )
        }
    }
}
