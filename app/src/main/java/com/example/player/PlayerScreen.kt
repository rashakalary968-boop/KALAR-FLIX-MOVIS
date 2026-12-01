package com.example.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.model.AdItem
import com.example.domain.UiState
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.PrimaryCinemaButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GlassElevatedSurface
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.utils.DateUtils
import kotlinx.coroutines.delay

private enum class PlayerDialogType {
    NONE,
    SPEED,
    QUALITY,
    SUBTITLE,
    AUDIO
}

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playerPrefs by viewModel.playerPrefs.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    var isFullscreen by remember { mutableStateOf(false) }

    // Manage screen wake-lock and orientation/system bars safely
    DisposableEffect(isFullscreen, activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (activity != null && window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (activity != null && window != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        when (val s = state) {
            is UiState.Loading -> CinemaLoadingView()
            is UiState.Error -> CinemaErrorView(
                message = s.message,
                isNoInternet = s.isNoInternet,
                onRetry = { viewModel.loadPlaybackTarget() }
            )
            is UiState.Success -> {
                val bundle = s.data
                if (bundle.videoUrl.isNullOrBlank()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CinemaErrorView(
                            message = strings.noVideoUrlError,
                            onRetry = { viewModel.loadPlaybackTarget() }
                        )
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .safeDrawingPadding()
                                .padding(12.dp)
                                .align(Alignment.TopStart)
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.cancel,
                                tint = PureWhite
                            )
                        }
                    }
                } else {
                    ActiveMedia3PlayerContent(
                        bundle = bundle,
                        playerPrefs = playerPrefs,
                        isFullscreen = isFullscreen,
                        onToggleFullscreen = { isFullscreen = !isFullscreen },
                        onSaveProgress = { pos, dur ->
                            viewModel.saveProgress(bundle.currentEpisode?.id, pos, dur)
                        },
                        onPlayEpisode = { nextEpId ->
                            viewModel.loadPlaybackTarget(nextEpId)
                        },
                        onTrackAdImpression = { ad -> viewModel.trackAdImpression(ad) },
                        onTrackAdClick = { ad -> viewModel.trackAdClick(ad) },
                        onBack = onBack
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ActiveMedia3PlayerContent(
    bundle: PlayerPlaybackBundle,
    playerPrefs: com.example.data.local.PlayerPreferences,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onSaveProgress: (Long, Long) -> Unit,
    onPlayEpisode: (String) -> Unit,
    onTrackAdImpression: (AdItem) -> Unit,
    onTrackAdClick: (AdItem) -> Unit,
    onBack: () -> Unit
) {
    val defaultSpeed = playerPrefs.playbackSpeed
    val autoPlayNext = playerPrefs.autoPlayNext
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showingPreRollAd by remember(bundle.preRollAd?.id, bundle.videoUrl) {
        mutableStateOf(bundle.preRollAd != null)
    }

    if (showingPreRollAd && bundle.preRollAd != null) {
        PreRollAdOverlay(
            ad = bundle.preRollAd,
            onImpression = { onTrackAdImpression(bundle.preRollAd) },
            onClickAd = { onTrackAdClick(bundle.preRollAd) },
            onFinishedOrSkipped = { showingPreRollAd = false },
            onBack = onBack
        )
        return
    }

    val trackSelector = remember(playerPrefs.defaultQuality, playerPrefs.defaultSubtitle, playerPrefs.defaultAudioLanguage) {
        DefaultTrackSelector(context).apply {
            val builder = buildUponParameters()
            when (playerPrefs.defaultQuality) {
                "4K" -> builder.setMaxVideoSize(3840, 2160)
                "1080p" -> builder.setMaxVideoSize(1920, 1080)
                "720p" -> builder.setMaxVideoSize(1280, 720)
                "480p" -> builder.setMaxVideoSize(854, 480)
                else -> builder.clearVideoSizeConstraints()
            }
            when (playerPrefs.defaultSubtitle) {
                "کوژاوە", "إيقاف", "Off" -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                "کوردی" -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setPreferredTextLanguage("ku")
                "العربية" -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setPreferredTextLanguage("ar")
                "English" -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setPreferredTextLanguage("en")
            }
            when (playerPrefs.defaultAudioLanguage) {
                "کوردی" -> builder.setPreferredAudioLanguage("ku")
                "عەرەبی" -> builder.setPreferredAudioLanguage("ar")
                "ئینگلیزی" -> builder.setPreferredAudioLanguage("en")
            }
            setParameters(builder)
        }
    }
    val exoPlayer = remember(bundle.videoUrl) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(bundle.videoUrl!!))
                playbackParameters = PlaybackParameters(defaultSpeed)
                if (bundle.initialPositionMs > 0L) {
                    seekTo(bundle.initialPositionMs)
                }
                prepare()
                playWhenReady = true
            }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember(bundle.videoUrl) { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(bundle.initialPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var currentSpeed by remember { mutableFloatStateOf(defaultSpeed) }
    var activeDialog by remember { mutableStateOf(PlayerDialogType.NONE) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var showNextEpisodeCountdown by remember(bundle.videoUrl) { mutableStateOf(false) }
    var nextCountdownSec by remember(bundle.videoUrl) { mutableIntStateOf(5) }
    var selectedQualityLabel by remember(playerPrefs.defaultQuality) { mutableStateOf(playerPrefs.defaultQuality) }

    // Observe ExoPlayer callbacks
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    playbackError = null
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSaveProgress(exoPlayer.duration.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
                    if (autoPlayNext && bundle.nextEpisode != null) {
                        showNextEpisodeCountdown = true
                        nextCountdownSec = 5
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.localizedMessage ?: strings.playbackErrorTitle
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    if (dur > 0L) onSaveProgress(pos, dur)
                    exoPlayer.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (dur > 0L) onSaveProgress(pos, dur)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic position polling & progress saving
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val d = exoPlayer.duration.coerceAtLeast(0L)
            if (d > 0L) durationMs = d
            if (tick % 5 == 0 && d > 0L && exoPlayer.isPlaying) {
                onSaveProgress(currentPosMs, d)
            }
            tick++
            delay(1000)
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying, activeDialog) {
        if (controlsVisible && isPlaying && activeDialog == PlayerDialogType.NONE) {
            delay(4000)
            controlsVisible = false
        }
    }

    // Next episode countdown
    LaunchedEffect(showNextEpisodeCountdown) {
        if (showNextEpisodeCountdown && bundle.nextEpisode != null) {
            while (nextCountdownSec > 0 && showNextEpisodeCountdown) {
                delay(1000)
                nextCountdownSec--
            }
            if (showNextEpisodeCountdown) {
                showNextEpisodeCountdown = false
                onPlayEpisode(bundle.nextEpisode.id)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                controlsVisible = !controlsVisible
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player != exoPlayer) view.player = exoPlayer
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = LuxuryGold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            )
        }

        // Playback Error Overlay
        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.88f))
            ) {
                CinemaErrorView(
                    message = playbackError ?: strings.playbackErrorTitle,
                    onRetry = {
                        playbackError = null
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .safeDrawingPadding()
                        .padding(12.dp)
                        .align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.cancel,
                        tint = PureWhite
                    )
                }
            }
        }

        // Auto-play Next Episode Overlay
        if (showNextEpisodeCountdown && bundle.nextEpisode != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .safeDrawingPadding()
                    .padding(24.dp),
                shape = RoundedCornerShape(18.dp),
                color = GlassElevatedSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${strings.nextEpisodeIn} $nextCountdownSec...",
                        style = MaterialTheme.typography.labelLarge,
                        color = LuxuryGold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "E${bundle.nextEpisode.episodeNumber}: ${bundle.nextEpisode.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryGlassButton(
                            text = strings.cancel,
                            onClick = { showNextEpisodeCountdown = false },
                            modifier = Modifier.height(40.dp)
                        )
                        PrimaryCinemaButton(
                            text = strings.playNextEpisode,
                            icon = Icons.Default.SkipNext,
                            onClick = {
                                showNextEpisodeCountdown = false
                                onPlayEpisode(bundle.nextEpisode.id)
                            },
                            modifier = Modifier.height(40.dp)
                        )
                    }
                }
            }
        }

        // Custom Cinematic Player Controls
        AnimatedVisibility(
            visible = controlsVisible && playbackError == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.78f),
                                Color.Transparent,
                                ObsidianBlack.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.cancel,
                                tint = PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = bundle.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { activeDialog = PlayerDialogType.QUALITY }) {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = strings.quality,
                                tint = LuxuryGold
                            )
                        }
                        IconButton(onClick = { activeDialog = PlayerDialogType.SUBTITLE }) {
                            Icon(
                                imageVector = Icons.Default.ClosedCaption,
                                contentDescription = strings.subtitleTrack,
                                tint = PureWhite
                            )
                        }
                        IconButton(onClick = { activeDialog = PlayerDialogType.AUDIO }) {
                            Icon(
                                imageVector = Icons.Default.Audiotrack,
                                contentDescription = strings.audioTrack,
                                tint = PureWhite
                            )
                        }
                        IconButton(onClick = { activeDialog = PlayerDialogType.SPEED }) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = strings.speedLabel,
                                tint = PureWhite
                            )
                        }
                    }
                }

                // Center Play / Pause & 10s Skips
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPosMs = target
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(GlassDarkSurface.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "-10s",
                            tint = PureWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(CinemaRed)
                            .testTag("player_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = strings.playMovie,
                            tint = PureWhite,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val maxDur = exoPlayer.duration.coerceAtLeast(0L)
                            val target = (exoPlayer.currentPosition + 10_000L).let {
                                if (maxDur > 0L) it.coerceAtMost(maxDur) else it
                            }
                            exoPlayer.seekTo(target)
                            currentPosMs = target
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(GlassDarkSurface.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "+10s",
                            tint = PureWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Bottom Timeline & Fullscreen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { fraction ->
                            val newPos = (fraction * safeDuration).toLong()
                            currentPosMs = newPos
                            exoPlayer.seekTo(newPos)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = LuxuryGold,
                            activeTrackColor = CinemaRed,
                            inactiveTrackColor = PureWhite.copy(alpha = 0.28f)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${DateUtils.formatDurationMs(currentPosMs)} / ${DateUtils.formatDurationMs(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${currentSpeed}x • $selectedQualityLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = LuxuryGold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (bundle.nextEpisode != null) {
                                IconButton(onClick = { onPlayEpisode(bundle.nextEpisode.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = strings.playNextEpisode,
                                        tint = PureWhite
                                    )
                                }
                            }
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.testTag("player_fullscreen_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = PureWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs for Speed, Quality, Subtitle, Audio
    when (activeDialog) {
        PlayerDialogType.SPEED -> {
            val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            TrackSelectionDialog(
                title = strings.speedLabel,
                options = speeds.map { "${it}x" to (it == currentSpeed) },
                onSelect = { idx ->
                    val chosen = speeds[idx]
                    currentSpeed = chosen
                    exoPlayer.playbackParameters = PlaybackParameters(chosen)
                    activeDialog = PlayerDialogType.NONE
                },
                onDismiss = { activeDialog = PlayerDialogType.NONE }
            )
        }
        PlayerDialogType.QUALITY -> {
            val videoHeights = extractVideoQualities(currentTracks)
            val labels = listOf("Auto") + videoHeights.map { "${it.second}p" }
            TrackSelectionDialog(
                title = strings.quality,
                options = labels.map { it to (it == selectedQualityLabel) },
                onSelect = { idx ->
                    selectedQualityLabel = labels[idx]
                    val builder = trackSelector.buildUponParameters()
                    if (idx == 0) {
                        builder.clearVideoSizeConstraints()
                    } else {
                        val height = videoHeights[idx - 1].second
                        builder.setMaxVideoSize(Int.MAX_VALUE, height)
                    }
                    trackSelector.setParameters(builder)
                    activeDialog = PlayerDialogType.NONE
                },
                onDismiss = { activeDialog = PlayerDialogType.NONE }
            )
        }
        PlayerDialogType.SUBTITLE -> {
            val textGroups = extractTrackOptions(currentTracks, C.TRACK_TYPE_TEXT)
            val labels = listOf(strings.offLabel) + textGroups.map { it.label }
            TrackSelectionDialog(
                title = strings.subtitleTrack,
                options = labels.mapIndexed { i, label ->
                    val selected = if (i == 0) textGroups.none { it.isSelected } else textGroups[i - 1].isSelected
                    label to selected
                },
                onSelect = { idx ->
                    val builder = trackSelector.buildUponParameters()
                    if (idx == 0) {
                        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    } else {
                        val chosen = textGroups[idx - 1]
                        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        builder.setOverrideForType(TrackSelectionOverride(chosen.group.mediaTrackGroup, chosen.trackIndex))
                    }
                    trackSelector.setParameters(builder)
                    activeDialog = PlayerDialogType.NONE
                },
                onDismiss = { activeDialog = PlayerDialogType.NONE }
            )
        }
        PlayerDialogType.AUDIO -> {
            val audioGroups = extractTrackOptions(currentTracks, C.TRACK_TYPE_AUDIO)
            val options = if (audioGroups.isEmpty()) {
                bundle.movie.audioLanguages.orEmpty().map { it to true }
            } else {
                audioGroups.map { it.label to it.isSelected }
            }
            if (options.isNotEmpty()) {
                TrackSelectionDialog(
                    title = strings.audioTrack,
                    options = options,
                    onSelect = { idx ->
                        if (idx < audioGroups.size) {
                            val chosen = audioGroups[idx]
                            val builder = trackSelector.buildUponParameters()
                            builder.setOverrideForType(TrackSelectionOverride(chosen.group.mediaTrackGroup, chosen.trackIndex))
                            trackSelector.setParameters(builder)
                        }
                        activeDialog = PlayerDialogType.NONE
                    },
                    onDismiss = { activeDialog = PlayerDialogType.NONE }
                )
            } else {
                activeDialog = PlayerDialogType.NONE
            }
        }
        PlayerDialogType.NONE -> Unit
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PreRollAdOverlay(
    ad: AdItem,
    onImpression: () -> Unit,
    onClickAd: () -> Unit,
    onFinishedOrSkipped: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val skipAfter = (ad.skipAfterSeconds ?: 5).coerceAtLeast(1)
    var remainingSec by remember(ad.id) { mutableIntStateOf(skipAfter) }

    LaunchedEffect(ad.id) {
        onImpression()
        while (remainingSec > 0) {
            delay(1000)
            remainingSec--
        }
    }

    val adVideoUrl = ad.videoUrl?.takeIf { it.isNotBlank() }
    val adPlayer = remember(adVideoUrl) {
        if (adVideoUrl != null) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(adVideoUrl))
                prepare()
                playWhenReady = true
            }
        } else {
            null
        }
    }

    DisposableEffect(adPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    onFinishedOrSkipped()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onFinishedOrSkipped()
            }
        }
        adPlayer?.addListener(listener)
        onDispose {
            adPlayer?.removeListener(listener)
            adPlayer?.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .safeDrawingPadding()
    ) {
        if (adPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = adPlayer
                        useController = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (!ad.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ad.imageUrl,
                contentDescription = ad.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.cancel,
                    tint = PureWhite
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianBlack.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f))
            ) {
                Text(
                    text = ad.advertiserName?.takeIf { it.isNotBlank() } ?: strings.sponsoredAd,
                    style = MaterialTheme.typography.labelMedium,
                    color = LuxuryGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom Row: Visit Ad + Skip Countdown
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!ad.targetUrl.isNullOrBlank()) {
                SecondaryGlassButton(
                    text = ad.title,
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = {
                        onClickAd()
                        val target = ad.targetUrl.trim()
                        if (target.startsWith("https://") || target.startsWith("http://")) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                            } catch (_: Exception) {
                            }
                        }
                    },
                    highlighted = true,
                    modifier = Modifier.weight(1f, fill = false)
                )
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            if (remainingSec > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlassElevatedSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${strings.skipAdIn} $remainingSec",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                PrimaryCinemaButton(
                    text = strings.skipAd,
                    icon = Icons.Default.SkipNext,
                    onClick = onFinishedOrSkipped,
                    testTag = "skip_ad_button"
                )
            }
        }
    }
}

@Composable
private fun TrackSelectionDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassElevatedSurface,
        titleContentColor = PureWhite,
        textContentColor = PureWhite,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEachIndexed { index, (label, selected) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(index) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(index) },
                            colors = RadioButtonDefaults.colors(selectedColor = LuxuryGold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, color = PureWhite)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = strings.cancel, color = MutedGray)
            }
        }
    )
}

private data class TrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean
)

private fun extractTrackOptions(tracks: Tracks, trackType: Int): List<TrackOption> {
    val result = mutableListOf<TrackOption>()
    tracks.groups.filter { it.type == trackType }.forEachIndexed { gIdx, group ->
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val label = format.label
                ?: format.language?.uppercase()
                ?: "Track ${gIdx + 1}.${i + 1}"
            result.add(
                TrackOption(
                    group = group,
                    trackIndex = i,
                    label = label,
                    isSelected = group.isTrackSelected(i)
                )
            )
        }
    }
    return result
}

private fun extractVideoQualities(tracks: Tracks): List<Pair<Int, Int>> {
    val heights = mutableSetOf<Int>()
    tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }.forEach { group ->
        for (i in 0 until group.length) {
            val h = group.getTrackFormat(i).height
            if (h > 0) heights.add(h)
        }
    }
    return heights.sortedDescending().mapIndexed { index, h -> index to h }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
