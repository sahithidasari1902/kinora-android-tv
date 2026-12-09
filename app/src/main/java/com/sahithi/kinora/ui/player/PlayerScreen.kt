package com.sahithi.kinora.ui.player

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.sahithi.kinora.data.remote.TmdbClient
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.sahithi.kinora.BuildConfig
import com.sahithi.kinora.data.repo.LibraryRepository
import com.sahithi.kinora.data.repo.PlaybackRequest
import com.sahithi.kinora.ui.components.ErrorBox
import com.sahithi.kinora.ui.components.KinoraButton
import com.sahithi.kinora.ui.components.LoadingBox
import com.sahithi.kinora.ui.components.services
import com.sahithi.kinora.ui.theme.KinoraColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.media3.common.MediaItem as ExoMediaItem

/**
 * Native playback with Media3 ExoPlayer (no WebView).
 * TMDB does not provide video files, so every title plays the reference MP4 from samplelib.com,
 * while progress is still saved per profile and per title/episode.
 */
@Composable
fun PlayerScreen(onBack: () -> Unit) {
    val locator = services()
    val request = locator.pendingPlayback
    if (request == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var savedPosition by remember { mutableLongStateOf(-1L) }
    var startAt by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(request) {
        savedPosition = locator.library.savedPosition(request)
        if (savedPosition < 5_000) startAt = 0L // nothing worth resuming
    }

    BackHandler { onBack() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val start = startAt
        when {
            start != null -> VideoPlayer(request, start, locator.library, locator.appScope, onBack)
            savedPosition < 0 -> LoadingBox(Modifier.align(Alignment.Center))
            else -> ResumePrompt(
                request = request,
                positionMs = savedPosition,
                onResume = { startAt = savedPosition },
                onStartOver = { startAt = 0L },
            )
        }
    }
}

@Composable
private fun ResumePrompt(request: PlaybackRequest, positionMs: Long, onResume: () -> Unit, onStartOver: () -> Unit) {
    val focus = remember { FocusRequester() }
    Column(
        Modifier.fillMaxSize().background(KinoraColors.Background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(request.title, style = MaterialTheme.typography.headlineLarge, color = KinoraColors.TextPrimary)
        request.subtitle?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = KinoraColors.TextSecondary) }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KinoraButton("Resume from ${formatTime(positionMs)}", onResume, Modifier.focusRequester(focus), Icons.Filled.PlayArrow, selected = true)
            KinoraButton("Start over", onStartOver, icon = Icons.Filled.Replay)
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(
    request: PlaybackRequest,
    startPositionMs: Long,
    library: LibraryRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var error by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }

    val player = remember {
        ExoPlayer.Builder(context)
            // Video is downloaded through the same safe-DNS HTTP client as TMDB.
            .setMediaSourceFactory(DefaultMediaSourceFactory(OkHttpDataSource.Factory(TmdbClient.sharedHttp)))
            .build().apply {
            setMediaItem(ExoMediaItem.fromUri(BuildConfig.SAMPLE_VIDEO_URL))
            prepare()
            if (startPositionMs > 0) seekTo(startPositionMs)
            playWhenReady = true
        }
    }

    fun saveProgress() {
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
        val position = player.currentPosition
        appScope.launch { library.saveProgress(request, position, duration) }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                error = "Playback failed (${e.errorCodeName}). Check the internet connection and try again."
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) saveProgress()
            }
        }
        player.addListener(listener)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> { saveProgress(); player.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            saveProgress()
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    // Save progress every 5 seconds while playing, so Continue Watching survives crashes or power-off.
    LaunchedEffect(player) {
        while (true) {
            delay(5_000)
            if (player.isPlaying) saveProgress()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    this.player = player
                    useController = true
                    controllerShowTimeoutMs = 4_000
                    controllerAutoShow = true
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    setShowSubtitleButton(true)
                    // Rewind / fast-forward buttons (10s / 10s); the settings button includes audio-track selection.
                    setShowRewindButton(true)
                    setShowFastForwardButton(true)
                    keepScreenOn = true
                    setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { v ->
                        controlsVisible = v == android.view.View.VISIBLE
                    })
                    isFocusable = true
                    isFocusableInTouchMode = true
                    requestFocus()
                }
            },
        )

        if (controlsVisible && error == null) {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                    .padding(horizontal = 48.dp, vertical = 28.dp)
            ) {
                Text(request.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                request.subtitle?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = KinoraColors.TextSecondary) }
            }
        }

        error?.let { msg ->
            Box(Modifier.fillMaxSize().background(KinoraColors.Background.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ErrorBox(msg, autoFocus = true, onRetry = {
                        error = null
                        player.prepare()
                        player.play()
                    })
                    KinoraButton("Back", onBack)
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
