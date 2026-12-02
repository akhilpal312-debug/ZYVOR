package com.akhilpal.zyvor.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.akhilpal.zyvor.R
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean

/**
 * ZYVOR launch screen: the supplied cinematic intro (res/raw/splash_intro.mp4)
 * played once, fullscreen, letterboxed on pure black, muted, with no player
 * controls. Playback ends or fails -> the app continues to Home. A static ZYVOR
 * mark is shown only if the video cannot be decoded.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun ZyvorSplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Idempotent: end-of-stream, error fallback and the safety timeout can all fire.
    val finished = remember { AtomicBoolean(false) }
    val finishOnce = { if (finished.compareAndSet(false, true)) onSplashFinished() }

    var failed by remember { mutableStateOf(false) }
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            // The intro carries an audio track; startup sound is never played.
            volume = 0f
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    LaunchedEffect(exoPlayer) {
        try {
            exoPlayer.setMediaItem(MediaItem.fromUri("android.resource://${context.packageName}/${R.raw.splash_intro}"))
            exoPlayer.prepare()
            exoPlayer.play()
        } catch (_: Throwable) {
            failed = true
        }
    }

    // Hard safety net so a stuck or unusually slow decode never blocks the app.
    LaunchedEffect(Unit) {
        delay(STARTUP_TIMEOUT_MS)
        finishOnce()
    }

    // Failure -> static mark, then continue into the app.
    LaunchedEffect(failed) {
        if (failed) {
            delay(FALLBACK_HOLD_MS)
            finishOnce()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) finishOnce()
            }

            override fun onPlayerError(error: PlaybackException) {
                failed = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Backgrounding the app pauses the intro; returning resumes it where it left off.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                Lifecycle.Event.ON_START -> {
                    if (!finished.get() && exoPlayer.playbackState != Player.STATE_ENDED) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        if (failed) {
            Image(
                painter = painterResource(R.drawable.zyvor_icon),
                contentDescription = "ZYVOR",
                modifier = Modifier.size(132.dp),
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        setBackgroundColor(android.graphics.Color.BLACK)
                        player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Intro runs 10.1s; anything past this is treated as a failed startup. */
private const val STARTUP_TIMEOUT_MS = 15_000L
private const val FALLBACK_HOLD_MS = 1_200L
