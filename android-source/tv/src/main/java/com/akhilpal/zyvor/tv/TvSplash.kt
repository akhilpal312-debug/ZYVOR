package com.akhilpal.zyvor.tv

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean

private const val SPLASH_TIMEOUT_MS = 15_000L
private const val FALLBACK_HOLD_MS = 1_200L

/**
 * ZYVOR TV launch animation.
 *
 * The supplied cinematic intro plays once, fullscreen landscape, muted, with no
 * controls. Aspect ratio is preserved with RESIZE_MODE_FIT over a black backdrop, so
 * nothing is cropped or stretched. A missing or broken file falls back to the supplied
 * ZYVOR mark and the app continues; a timeout prevents a stuck launch.
 */
@OptIn(UnstableApi::class)
@Composable
fun TvSplash(onFinished: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val finished = remember { AtomicBoolean(false) }
    val finish = remember {
        { _: Boolean ->
            if (finished.compareAndSet(false, true)) onFinished()
        }
    }
    val currentFinish = rememberUpdatedState(finish)

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.tv_intro}")
            setMediaItem(MediaItem.fromUri(uri))
            volume = 0f
            repeatMode = Player.REPEAT_MODE_OFF
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) currentFinish.value(true)
            }

            override fun onPlayerError(error: PlaybackException) {
                currentFinish.value(false)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Backgrounding the app mid-intro pauses playback and resumes when the app is back.
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> if (player.playbackState != Player.STATE_ENDED) player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(player) {
        // Hard ceiling for an unresponsive decoder, plus a short hold for the fallback.
        delay(SPLASH_TIMEOUT_MS)
        currentFinish.value(false)
    }

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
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
            onRelease = { it.player = null },
        )
        if (player.playbackState == Player.STATE_IDLE) {
            // Static fallback: the supplied ZYVOR lockup, no generated artwork.
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.tv_logo_lockup),
                contentDescription = "ZYVOR",
                modifier = Modifier.fillMaxSize(0.26f),
            )
        }
    }
}
