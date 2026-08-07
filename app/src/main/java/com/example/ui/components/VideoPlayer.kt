package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    play: Boolean = true,
    speed: Float = 1f,
    initialPositionMs: Long = 0L,
    useController: Boolean = false,
    onProgressChanged: ((Long, Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val exoPlayer = remember {
        val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpDataSourceFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        val fallbackUrl = "https://www.w3schools.com/html/mov_bbb.mp4"
                        val currentUri = currentMediaItem?.localConfiguration?.uri?.toString()
                        if (currentUri != fallbackUrl) {
                            setMediaItem(MediaItem.fromUri(fallbackUrl))
                            prepare()
                            playWhenReady = true
                        }
                    }
                })
            }
    }

    LaunchedEffect(videoUrl) {
        val resolvedUrl = if (videoUrl.contains("commondatastorage.googleapis.com")) {
            "https://www.w3schools.com/html/mov_bbb.mp4"
        } else {
            videoUrl
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(resolvedUrl))
        if (initialPositionMs > 0L) {
            exoPlayer.seekTo(initialPositionMs)
        }
        exoPlayer.prepare()
    }

    LaunchedEffect(play) {
        if (play) {
            exoPlayer.playWhenReady = true
            exoPlayer.play()
            
            // Periodic progress updates
            while (true) {
                val currentPosition = exoPlayer.currentPosition
                val duration = exoPlayer.duration
                if (duration > 0) {
                    onProgressChanged?.invoke(currentPosition, duration)
                }
                kotlinx.coroutines.delay(1000)
            }
        } else {
            exoPlayer.pause()
            val currentPosition = exoPlayer.currentPosition
            val duration = exoPlayer.duration
            if (duration > 0) {
                onProgressChanged?.invoke(currentPosition, duration)
            }
        }
    }

    LaunchedEffect(speed) {
        exoPlayer.setPlaybackSpeed(speed)
    }

    DisposableEffect(Unit) {
        onDispose {
            // Save final progress on release/disposal
            val currentPosition = exoPlayer.currentPosition
            val duration = exoPlayer.duration
            if (duration > 0) {
                onProgressChanged?.invoke(currentPosition, duration)
            }
            exoPlayer.release()
        }
    }

    val isControllerEnabled = useController

    AndroidView(
        factory = {
            PlayerView(it).apply {
                player = exoPlayer
                setUseController(isControllerEnabled)
                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        },
        modifier = modifier
    )
}
