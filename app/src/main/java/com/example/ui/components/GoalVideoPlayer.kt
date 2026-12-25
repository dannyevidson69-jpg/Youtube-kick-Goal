package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.theme.GoalCardElevated
import com.example.ui.theme.GoalEmeraldPrimary
import com.example.ui.theme.GoalObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

enum class VideoScaleMode {
    FIT,
    ZOOM
}

@OptIn(UnstableApi::class)
@Composable
fun GoalVideoPlayer(
    videoUrl: String,
    thumbnailUrl: String = "",
    contentId: String = "",
    category: String = "",
    fallbackGradientIndex: Int = 0,
    isPlaying: Boolean = true,
    isActive: Boolean = true,
    isMuted: Boolean = false,
    isLooping: Boolean = false,
    scaleMode: VideoScaleMode = VideoScaleMode.FIT,
    seekRequest: Pair<Int, Long>? = null,
    onPositionChanged: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlaybackError: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current

    if (isInPreview || videoUrl.isBlank()) {
        Box(modifier = modifier.background(GoalObsidian)) {
            VideoThumbnailBackdrop(
                gradientIndex = fallbackGradientIndex,
                thumbnailUrl = thumbnailUrl,
                contentId = contentId,
                category = category,
                showPlayIcon = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    var retryToken by remember { mutableIntStateOf(0) }
    var hasRenderedFirstFrame by remember(videoUrl, retryToken) { mutableStateOf(false) }
    var isBuffering by remember(videoUrl, retryToken) { mutableStateOf(true) }
    var errorMessage by remember(videoUrl, retryToken) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    // Listen to player events
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                isBuffering = false
                errorMessage = null
                onPlaybackError(null)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    onPlaybackError(null)
                    val dur = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
                    onPositionChanged(exoPlayer.currentPosition.coerceAtLeast(0L), dur)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                val msg = error.localizedMessage ?: "Unable to play this video."
                errorMessage = msg
                onPlaybackError(msg)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load or reload media item
    LaunchedEffect(videoUrl, retryToken) {
        errorMessage = null
        isBuffering = true
        hasRenderedFirstFrame = false
        val uri = Uri.parse(videoUrl)
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exoPlayer.volume = if (isMuted) 0f else 1f
        exoPlayer.playWhenReady = isPlaying && isActive
        exoPlayer.prepare()
    }

    // Sync looping, volume, play state
    LaunchedEffect(isLooping) {
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }
    LaunchedEffect(isPlaying, isActive) {
        exoPlayer.playWhenReady = isPlaying && isActive
        if (!isPlaying || !isActive) {
            exoPlayer.pause()
        } else if (errorMessage == null && exoPlayer.playbackState == Player.STATE_IDLE) {
            exoPlayer.prepare()
        }
    }

    // Apply seek requests from Compose scrubber
    LaunchedEffect(seekRequest) {
        seekRequest?.let { (_, targetMs) ->
            exoPlayer.seekTo(targetMs.coerceAtLeast(0L))
        }
    }

    // Lifecycle awareness
    val latestShouldPlay by rememberUpdatedState(isPlaying && isActive)
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (latestShouldPlay) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Periodic progress updates
    LaunchedEffect(exoPlayer, isActive, isPlaying, videoUrl) {
        while (isActive) {
            val dur = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            onPositionChanged(pos, dur)
            delay(250)
        }
    }

    val resizeMode = when (scaleMode) {
        VideoScaleMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoScaleMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    Box(modifier = modifier.background(GoalObsidian)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.resizeMode = resizeMode
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                if (view.resizeMode != resizeMode) {
                    view.resizeMode = resizeMode
                }
                view.keepScreenOn = isPlaying && isActive
            },
            modifier = Modifier.fillMaxSize()
        )

        // Poster backdrop visible until first decoded frame renders
        AnimatedVisibility(
            visible = !hasRenderedFirstFrame && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            VideoThumbnailBackdrop(
                gradientIndex = fallbackGradientIndex,
                thumbnailUrl = thumbnailUrl.ifBlank { videoUrl },
                contentId = contentId,
                category = category,
                showPlayIcon = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Buffering spinner
        if (isBuffering && errorMessage == null && isActive) {
            CircularProgressIndicator(
                color = GoalEmeraldPrimary,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .testTag("video_buffering_indicator")
            )
        }

        // Error overlay with retry
        errorMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GoalObsidian.copy(alpha = 0.85f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Playback error",
                        tint = GoalEmeraldPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Video couldn't load",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = msg,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { retryToken++ },
                        colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("video_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = GoalObsidian,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", color = GoalObsidian, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
