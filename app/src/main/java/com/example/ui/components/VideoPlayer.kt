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
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    LaunchedEffect(videoUrl) {
        exoPlayer.setMediaItem(MediaItem.fromUri(videoUrl))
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
