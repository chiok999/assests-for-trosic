package com.agon.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.LyricTrack
import com.agon.app.graphics.AmllColorUtilities
import com.agon.app.graphics.BackdropMotion
import com.agon.app.ui.components.PlayerArtwork
import com.agon.app.ui.components.PlayerBackdrop
import com.agon.app.ui.components.PlayerHaptics
import com.agon.app.ui.components.PlayerIconButton
import com.agon.app.ui.components.TransportControls
import com.agon.app.ui.components.WaveformSeekBar
import com.agon.app.ui.components.rememberAnnouncer
import com.agon.app.ui.components.rememberIsResumed
import com.agon.app.ui.components.rememberPlayerArt
import com.agon.app.ui.components.rememberPlayerHaptics
import com.agon.app.ui.components.rememberReducedMotion
import com.agon.app.ui.components.rememberWaveform
import com.agon.app.ui.theme.PlayerUiColors
import com.agon.app.ui.theme.playerUiColors
import com.agon.app.viewmodel.LyricsViewModel
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession
import com.agon.app.viewmodel.Repeat

private enum class Panel { Actions, Queue }

/**
 * The Player page. Owns the artwork/palette presentation, waveform seeking, transport and the
 * artwork + queue sheets; playback state itself lives in [PlayerSession] / [LyricsViewModel].
 */
@Composable
internal fun PlayerScreen(
    session: PlayerSession,
    playback: Playback,
    openLyrics: () -> Unit,
    openLibrary: () -> Unit,
    openSettings: () -> Unit,
    visible: Boolean = true,
) {
    val library by session.library.collectAsStateWithLifecycle()
    val settings by session.settings.collectAsStateWithLifecycle()
    val track = playback.track
    val key = if (library.loaded) library.keyFor(track) else null
    var attempt by remember(key) { mutableIntStateOf(0) }
    val art = rememberPlayerArt(session, key, attempt)
    val colors = remember(settings.highContrast) { playerUiColors(settings.highContrast) }
    val haptics = rememberPlayerHaptics(settings.haptics)
    val announce = rememberAnnouncer()
    val reducedMotion = rememberReducedMotion()
    val resumed = rememberIsResumed()
    val animateBackdrop = BackdropMotion.shouldAnimate(
        playing = playback.playing,
        visible = visible && resumed,
        staticBackground = settings.staticBackground,
        reducedMotion = reducedMotion,
    )
    val palette = remember(art.palette, settings.highContrast) {
        if (settings.highContrast) AmllColorUtilities.highContrastPalette(art.palette) else art.palette
    }
    val queue = session.queue.tracks(playback.tracks)
    val liked = track.id in library.favorites
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    // Hoisted so the queue keeps its scroll position across opening and closing the sheet.
    val queueListState = rememberLazyListState()
    var seeking by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var pickingFor by rememberSaveable { mutableStateOf<String?>(null) }

    val chooseCover = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = pickingFor
        pickingFor = null
        if (uri != null && id != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some providers only grant this session access. The loader handles revoked URIs.
            }
            session.changeArtwork(id, uri.toString())
            haptics.confirm()
            announce("New artwork selected")
        }
    }

    val onPlayPause: () -> Unit = {
        haptics.confirm()
        session.togglePlaying()
        announce(if (session.source.uiState.value.isPlaying) "Playing" else "Paused")
    }
    val onSkip: (Int) -> Unit = { direction ->
        val before = session.source.uiState.value.currentTrack.id
        session.skip(direction)
        val after = session.source.uiState.value.currentTrack
        haptics.confirm()
        announce(if (after.id != before) "${after.title} by ${after.artist}" else "${after.title}")
    }
    val onShuffle: () -> Unit = {
        val on = session.toggleShuffle()
        haptics.confirm()
        announce(if (on) "Shuffle on" else "Shuffle off")
    }
    val onRepeat: () -> Unit = {
        val repeat = session.cycleRepeat()
        haptics.confirm()
        announce(
            when (repeat) {
                Repeat.Off -> "Repeat off"
                Repeat.All -> "Repeat all"
                Repeat.One -> "Repeat one"
            },
        )
    }
    val onFavorite: () -> Unit = {
        val next = !liked
        session.favorite(track, next)
        haptics.confirm()
        announce(if (next) "Added ${track.title} to favorites" else "Removed ${track.title} from favorites")
    }

    Box(Modifier.fillMaxSize()) {
        PlayerBackdrop(
            palette = palette,
            animate = animateBackdrop,
            highContrast = settings.highContrast,
        )
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            val landscape = maxWidth > maxHeight * 1.16f && maxWidth >= 570.dp
            val compact = maxHeight < 708.dp || landscape
            val width = minOf(maxWidth, 516.dp)
            val side = (width * 0.082f).coerceIn(21.dp, 42.dp)
            val contentWidth = width - side * 2
            val extraForText = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f) * 200f
            val headerTop = if (compact) 4.dp else 9.dp

            if (!landscape) {
                val reserve = (if (compact) 396.dp else 440.dp) + extraForText.dp
                val artSize = minOf(contentWidth, (maxHeight - reserve).coerceAtLeast(172.dp))
                val pageHeight = maxOf(maxHeight, reserve + artSize)
                Column(
                    modifier = Modifier
                        .width(width)
                        .verticalScroll(rememberScrollState())
                        .height(pageHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(headerTop))
                    PlayerHeader(
                        playback = playback,
                        colors = colors,
                        animateLevels = animateBackdrop,
                        collapse = openLibrary,
                        options = { panel = Panel.Actions },
                        modifier = Modifier.padding(horizontal = side - 5.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Spacer(Modifier.weight(1.0f))
                    PlayerArtwork(
                        art = art,
                        track = track,
                        colors = colors,
                        haptics = haptics,
                        onOpenOptions = { panel = Panel.Actions },
                        onSkip = onSkip,
                        swipeEnabled = !seeking && queue.size > 1,
                        modifier = Modifier.size(artSize),
                    )
                    Spacer(Modifier.height(if (compact) 16.dp else 20.dp))
                    Spacer(Modifier.weight(0.7f))
                    SongInfo(track, liked, compact, colors, onFavorite, Modifier.width(contentWidth))
                    Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
                    Spacer(Modifier.weight(0.25f))
                    SongProgress(
                        source = session.source,
                        track = track,
                        colors = colors,
                        haptics = haptics,
                        onSeekingChange = { seeking = it },
                        modifier = Modifier.width(contentWidth),
                    )
                    Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                    Spacer(Modifier.weight(0.45f))
                    TransportControls(
                        playing = playback.playing,
                        preparing = playback.preparing,
                        shuffled = session.queue.shuffleEnabled,
                        repeat = session.queue.repeat,
                        canSkip = queue.size > 1,
                        colors = colors,
                        onPlayPause = onPlayPause,
                        onPrevious = { onSkip(-1) },
                        onNext = { onSkip(1) },
                        onShuffle = onShuffle,
                        onRepeat = onRepeat,
                        compact = compact,
                        modifier = Modifier.padding(horizontal = side - 11.dp),
                    )
                    Spacer(Modifier.height(if (compact) 12.dp else 18.dp))
                    Spacer(Modifier.weight(0.8f))
                    PlayerActions(
                        lyrics = openLyrics,
                        queue = { panel = Panel.Queue },
                        queueCount = queue.size,
                        colors = colors,
                        modifier = Modifier.width(contentWidth),
                    )
                    Spacer(Modifier.height(if (compact) 12.dp else 16.dp))
                    Spacer(Modifier.weight(0.4f))
                }
            } else {
                val contentHeight = maxOf(300.dp + extraForText.dp, maxHeight - 48.dp)
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
                ) {
                    PlayerHeader(
                        playback = playback,
                        colors = colors,
                        animateLevels = animateBackdrop,
                        collapse = openLibrary,
                        options = { panel = Panel.Actions },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                            .align(Alignment.CenterHorizontally)
                            .height(contentHeight),
                        horizontalArrangement = Arrangement.spacedBy(30.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(0.9f).padding(bottom = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            PlayerArtwork(
                                art = art,
                                track = track,
                                colors = colors,
                                haptics = haptics,
                                onOpenOptions = { panel = Panel.Actions },
                                onSkip = onSkip,
                                swipeEnabled = !seeking && queue.size > 1,
                                modifier = Modifier.aspectRatio(1f),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1.1f).fillMaxHeight().padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            SongInfo(track, liked, true, colors, onFavorite, Modifier.fillMaxWidth())
                            SongProgress(
                                source = session.source,
                                track = track,
                                colors = colors,
                                haptics = haptics,
                                onSeekingChange = { seeking = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TransportControls(
                                playing = playback.playing,
                                preparing = playback.preparing,
                                shuffled = session.queue.shuffleEnabled,
                                repeat = session.queue.repeat,
                                canSkip = queue.size > 1,
                                colors = colors,
                                onPlayPause = onPlayPause,
                                onPrevious = { onSkip(-1) },
                                onNext = { onSkip(1) },
                                onShuffle = onShuffle,
                                onRepeat = onRepeat,
                                compact = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            PlayerActions(
                                lyrics = openLyrics,
                                queue = { panel = Panel.Queue },
                                queueCount = queue.size,
                                colors = colors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    when (panel) {
        Panel.Queue -> QueueSheet(
            session = session,
            playback = playback,
            library = library,
            colors = colors,
            haptics = haptics,
            announce = announce,
            listState = queueListState,
            animateLevels = playback.playing && !reducedMotion,
            onDismiss = { panel = null },
        )
        Panel.Actions -> ArtworkSheet(
            track = track,
            library = library,
            art = art,
            colors = colors,
            haptics = haptics,
            announce = announce,
            onRetry = { attempt++ },
            onPick = {
                panel = null
                pickingFor = track.id
                try {
                    chooseCover.launch(arrayOf("image/*"))
                } catch (_: ActivityNotFoundException) {
                    pickingFor = null
                    Toast.makeText(context, "No image picker available", Toast.LENGTH_SHORT).show()
                }
            },
            onChange = { uri ->
                session.changeArtwork(track.id, uri)
                panel = null
                haptics.confirm()
                announce(if (uri == null) "Original artwork restored" else "Artwork removed")
            },
            onOpenSettings = {
                panel = null
                openSettings()
            },
            onDismiss = { panel = null },
        )
        null -> Unit
    }
}

@Composable
private fun PlayerHeader(
    playback: Playback,
    colors: PlayerUiColors,
    animateLevels: Boolean,
    collapse: () -> Unit,
    options: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        HeaderAction(Icons.Rounded.ExpandMore, "Minimize to library", colors, collapse)
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LevelsIcon(playback.playing, animateLevels, Modifier.size(14.dp), colors.secondary)
                Text(
                    text = "NOW PLAYING",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    letterSpacing = 1.7.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = playback.track.album,
                color = colors.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.1).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HeaderAction(Icons.Rounded.MoreHoriz, "Track and artwork options", colors, options)
    }
}

@Composable
private fun HeaderAction(icon: ImageVector, description: String, colors: PlayerUiColors, action: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(90), label = "Header press")
    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                role = Role.Button,
                onClick = action,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(if (pressed) colors.containerStrong else colors.container, CircleShape)
                .border(1.dp, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = colors.primary)
        }
    }
}

/** Small four-bar level meter. Animates only while the backdrop is allowed to animate. */
@Composable
internal fun LevelsIcon(playing: Boolean, animate: Boolean, modifier: Modifier, color: Color) {
    val levels = remember { listOf(0.52f, 1f, 0.65f, 0.83f) }
    if (!playing || !animate) {
        Canvas(modifier) {
            levels.forEachIndexed { i, v ->
                val x = size.width * (i + 0.5f) / 4f
                val h = size.height * v * 0.33f
                drawLine(color, Offset(x, center.y - h), Offset(x, center.y + h), size.width * 0.135f, StrokeCap.Round)
            }
        }
    } else {
        val animation = rememberInfiniteTransition(label = "Equalizer")
        val heights = levels.mapIndexed { index, level ->
            animation.animateFloat(
                initialValue = 0.20f,
                targetValue = 0.64f + level * 0.25f,
                animationSpec = infiniteRepeatable(
                    tween(305 + intArrayOf(96, -59, 26, 145)[index], easing = EaseInOutSine),
                    RepeatMode.Reverse,
                ),
                label = "Level $index",
            )
        }
        Canvas(modifier) {
            heights.forEachIndexed { i, v ->
                val x = size.width * (i + 0.5f) / 4f
                val h = size.height * v.value * 0.5f
                drawLine(color, Offset(x, center.y - h), Offset(x, center.y + h), size.width * 0.135f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun SongInfo(
    track: LyricTrack,
    liked: Boolean,
    compact: Boolean,
    colors: PlayerUiColors,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = track.title,
                fontSize = if (compact) 26.sp else 30.sp,
                lineHeight = if (compact) 32.sp else 36.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                letterSpacing = (-0.7).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = track.artist,
                fontSize = if (compact) 16.sp else 17.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.05.sp,
                fontWeight = FontWeight.Medium,
                color = colors.secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FavoriteButton(liked, colors, onFavorite)
    }
}

@Composable
internal fun FavoriteButton(
    liked: Boolean,
    colors: PlayerUiColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(1f) }
    val tint by animateColorAsState(if (liked) colors.liked else colors.primary, tween(180), label = "Favorite color")
    LaunchedEffect(liked) {
        if (liked) scale.animateTo(1.16f, tween(100))
        scale.animateTo(1f, tween(135))
    }
    PlayerIconButton(
        icon = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = if (liked) "Remove from favorites" else "Add to favorites",
        onClick = onClick,
        colors = colors,
        stateDescription = if (liked) "In favorites" else "Not in favorites",
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        iconSize = 26.dp,
        tint = tint,
    )
}

@Composable
private fun SongProgress(
    source: LyricsViewModel,
    track: LyricTrack,
    colors: PlayerUiColors,
    haptics: PlayerHaptics,
    onSeekingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by source.uiState.collectAsStateWithLifecycle()
    val elapsed = if (state.currentTrack.id == track.id) state.currentTimeMs else 0L
    val waveform = rememberWaveform(track.id)
    WaveformSeekBar(
        trackId = track.id,
        title = track.title,
        elapsedMs = elapsed,
        durationMs = track.durationMs,
        waveform = waveform,
        colors = colors,
        haptics = haptics,
        onSeek = { target ->
            if (source.uiState.value.currentTrack.id == track.id) source.seekTo(target)
            haptics.confirm()
        },
        onScrub = { onSeekingChange(it != null) },
        modifier = modifier,
    )
}

@Composable
private fun PlayerActions(
    lyrics: () -> Unit,
    queue: () -> Unit,
    queueCount: Int,
    colors: PlayerUiColors,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionPill(Icons.Outlined.Lyrics, "Lyrics", colors, lyrics, Modifier.weight(1f))
        ActionPill(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", colors, queue, Modifier.weight(1f), badge = queueCount)
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    colors: PlayerUiColors,
    action: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Int? = null,
) {
    Surface(
        onClick = action,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.primary,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.containerStrong)
                        .padding(horizontal = 7.dp, vertical = 1.dp),
                ) {
                    Text(badge.toString(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                }
            }
        }
    }
}
