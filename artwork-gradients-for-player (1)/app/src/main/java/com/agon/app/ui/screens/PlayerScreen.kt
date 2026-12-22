package com.agon.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.LyricTrack
import com.agon.app.player.recordings
import com.agon.app.ui.components.PlayerArt
import com.agon.app.ui.components.PlayerBackdrop
import com.agon.app.ui.components.paletteCorners
import com.agon.app.ui.components.rememberPlayerArt
import com.agon.app.viewmodel.LyricsViewModel
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession
import com.agon.app.viewmodel.Repeat
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Panel { Actions, Queue }
private val white = Color.White
internal val likedColor = Color(0xFFFF729B)

@Composable
internal fun PlayerScreen(
    session: PlayerSession,
    playback: Playback,
    openLyrics: () -> Unit,
    openLibrary: () -> Unit,
) {
    val library by session.library.collectAsStateWithLifecycle()
    val track = playback.track
    val key = if (library.loaded) library.keyFor(track) else null
    var attempt by remember(key) { mutableIntStateOf(0) }
    val art = rememberPlayerArt(session, key, attempt)
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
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
            if (id == key?.trackId && uri.toString() == key.uri && art.failed) {
                attempt++
            } else {
                session.changeArtwork(id, uri.toString())
            }
        }
    }
    val options = { panel = Panel.Actions }
    val queue = { panel = Panel.Queue }
    val liked = track.id in library.favorites

    Box(Modifier.fillMaxSize()) {
        PlayerBackdrop(art.palette, playback.playing)
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            val landscape = maxWidth > maxHeight * 1.16f && maxWidth >= 570.dp
            val compact = maxHeight < 708.dp || landscape
            val width = minOf(maxWidth, 516.dp)
            val side = (width * .082f).coerceIn(21.dp, 42.dp)
            val controlsHeight = if (compact) 68.dp else 76.dp
            val extraForText = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f) * 138f
            val headerTop = if (compact) 4.dp else 9.dp
            val contentWidth = width - side * 2
            if (!landscape) {
                val reserve = (if (compact) 367.dp else 405.dp) + extraForText.dp
                val artSize = minOf(contentWidth, (maxHeight - reserve).coerceAtLeast(172.dp))
                val pageHeight = maxOf(maxHeight, reserve + artSize)
                Column(
                    Modifier.width(width).verticalScroll(rememberScrollState()).height(pageHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(headerTop))
                    PlayerHeader(playback, openLibrary, options, Modifier.padding(horizontal = side - 5.dp))
                    Spacer(Modifier.height(12.dp))
                    Spacer(Modifier.weight(1.05f))
                    LargeArtwork(art, track, session, options, Modifier.size(artSize))
                    Spacer(Modifier.height(if (compact) 18.dp else 22.dp))
                    Spacer(Modifier.weight(.78f))
                    SongInfo(track, liked, compact, { session.favorite(track) }, Modifier.width(contentWidth))
                    Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
                    Spacer(Modifier.weight(.32f))
                    SongProgress(session.source, track, Modifier.width(contentWidth))
                    Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                    Spacer(Modifier.weight(.55f))
                    Transport(session, playback.playing, controlsHeight, Modifier.padding(horizontal = side - 11.dp))
                    Spacer(Modifier.height(if (compact) 15.dp else 20.dp))
                    Spacer(Modifier.weight(1f))
                    PlayerActions(openLyrics, queue, Modifier.width(contentWidth))
                    Spacer(Modifier.height(if (compact) 12.dp else 16.dp))
                    Spacer(Modifier.weight(.45f))
                }
            } else {
                val contentHeight = maxOf(280.dp + extraForText.dp, maxHeight - 48.dp)
                Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
                    PlayerHeader(playback, openLibrary, options, Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth().height(contentHeight),
                        horizontalArrangement = Arrangement.spacedBy(30.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(.9f).padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
                            LargeArtwork(art, track, session, options, Modifier.aspectRatio(1f))
                        }
                        Column(Modifier.weight(1.1f).fillMaxHeight().padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            SongInfo(track, liked, true, { session.favorite(track) }, Modifier.fillMaxWidth())
                            SongProgress(session.source, track, Modifier.fillMaxWidth())
                            Transport(session, playback.playing, 60.dp, Modifier.fillMaxWidth())
                            PlayerActions(openLyrics, queue, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }

    when (panel) {
        Panel.Queue -> QueueSheet(session, playback, library) { panel = null }
        Panel.Actions -> ArtworkSheet(
            track, library, art.failed,
            retry = {
                panel = null
                attempt++
            },
            pick = {
                panel = null
                pickingFor = track.id
                try {
                    chooseCover.launch(arrayOf("image/*"))
                } catch (_: ActivityNotFoundException) {
                    pickingFor = null
                    Toast.makeText(context, "No image picker available", Toast.LENGTH_SHORT).show()
                }
            },
            change = { uri ->
                session.changeArtwork(track.id, uri)
                panel = null
            },
            dismiss = { panel = null },
        )
        null -> Unit
    }
}

@Composable
private fun PlayerHeader(playback: Playback, collapse: () -> Unit, options: () -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        HeaderAction(Icons.Rounded.ExpandMore, "Minimize to library", collapse)
        Column(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LevelsIcon(playback.playing, Modifier.size(14.dp), white.copy(alpha = .88f))
                Text("NOW PLAYING", fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 1.7.sp,
                    fontWeight = FontWeight.Bold, color = white.copy(alpha = .84f), maxLines = 1)
            }
            Spacer(Modifier.height(3.dp))
            Text(playback.track.album, color = white, fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-.1).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HeaderAction(Icons.Rounded.MoreHoriz, "Track and artwork options", options)
    }
}

@Composable
private fun HeaderAction(icon: ImageVector, description: String, action: () -> Unit) {
    IconButton(action, Modifier.size(48.dp)) {
        Box(Modifier.size(41.dp).background(white.copy(alpha = .115f), CircleShape)
            .border(.7.dp, white.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(26.dp), tint = white)
        }
    }
}

@Composable
internal fun LevelsIcon(playing: Boolean, modifier: Modifier, color: Color) {
    val levels = remember { listOf(.52f, 1f, .65f, .83f) }
    if (!playing) {
        Canvas(modifier) {
            levels.forEachIndexed { i, v ->
                val x = size.width * (i + .5f) / 4f
                val h = size.height * v * .33f
                drawLine(color, Offset(x, center.y - h), Offset(x, center.y + h), size.width * .135f, StrokeCap.Round)
            }
        }
    } else {
        val animation = rememberInfiniteTransition(label = "Equalizer")
        val heights = levels.mapIndexed { index, level ->
            animation.animateFloat(.20f, .64f + level * .25f,
                infiniteRepeatable(tween(305 + intArrayOf(96, -59, 26, 145)[index], easing = EaseInOutSine), RepeatMode.Reverse),
                label = "Level $index")
        }
        Canvas(modifier) {
            heights.forEachIndexed { i, v ->
                val x = size.width * (i + .5f) / 4f
                val h = size.height * v.value * .5f
                drawLine(color, Offset(x, center.y - h), Offset(x, center.y + h), size.width * .135f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun LargeArtwork(
    art: PlayerArt,
    track: LyricTrack,
    session: PlayerSession,
    options: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(6)
    var drag by remember { mutableFloatStateOf(0f) }
    val offset by animateFloatAsState(drag * .17f, label = "Cover swipe")
    Box(
        modifier.graphicsLayer { translationX = offset }
            .shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape).background(Color(0xFF191824))
            .pointerInput(session) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragCancel = { drag = 0f },
                    onHorizontalDrag = { change, d ->
                        change.consume()
                        drag = (drag + d).coerceIn(-size.width.toFloat(), size.width.toFloat())
                    },
                    onDragEnd = {
                        if (abs(drag) > size.width * .16f) session.skip(if (drag < 0) 1 else -1)
                        drag = 0f
                    },
                )
            }
            .clickable(onClickLabel = "Artwork options", onClick = options)
            .semantics { contentDescription = "${track.title} cover" },
    ) {
        AnimatedContent(
            targetState = art,
            transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(130, delayMillis = 210)) },
            label = "Album artwork",
        ) { target ->
            if (target.bitmap != null) {
                Image(target.bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().paletteCorners(target.palette), contentAlignment = Alignment.Center) {
                    if (target.loading) {
                        CircularProgressIndicator(Modifier.size(34.dp), color = white, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Album, if (target.failed) "Cover unavailable" else "No artwork",
                            modifier = Modifier.fillMaxSize(.46f), tint = white.copy(alpha = .24f))
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().border(.8.dp, white.copy(alpha = .17f), shape))
    }
}

@Composable
private fun SongInfo(track: LyricTrack, liked: Boolean, compact: Boolean, favorite: () -> Unit, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(track.title, fontSize = if (compact) 27.sp else 31.sp,
                lineHeight = if (compact) 33.sp else 37.sp, fontWeight = FontWeight.Bold,
                color = white, letterSpacing = (-.75).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(track.artist, fontSize = if (compact) 17.sp else 18.sp, lineHeight = 23.sp,
                letterSpacing = .05.sp, fontWeight = FontWeight.Medium, color = white.copy(alpha = .84f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FavoriteButton(liked, favorite)
    }
}

@Composable
internal fun FavoriteButton(liked: Boolean, onClick: () -> Unit, size: Dp = 30.dp, base: Color = white) {
    val scale = remember { Animatable(1f) }
    val color by animateColorAsState(if (liked) likedColor else base, tween(180), label = "Favorite color")
    LaunchedEffect(liked) {
        if (liked) scale.animateTo(1.16f, tween(100))
        scale.animateTo(1f, tween(135))
    }
    IconButton(onClick, Modifier.size(48.dp)) {
        Icon(if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            if (liked) "Remove from favorites" else "Add to favorites",
            Modifier.size(size).graphicsLayer { scaleX = scale.value; scaleY = scale.value }, tint = color)
    }
}

internal fun trackTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongProgress(source: LyricsViewModel, track: LyricTrack, modifier: Modifier) {
    val state by source.uiState.collectAsStateWithLifecycle()
    var seeking by remember(track.id) { mutableStateOf<Float?>(null) }
    val duration = track.durationMs.coerceAtLeast(1L)
    val elapsed = if (state.currentTrack.id == track.id) state.currentTimeMs else 0L
    val progress = seeking ?: (elapsed.toFloat() / duration).coerceIn(0f, 1f)
    val interaction = remember(track.id) { MutableInteractionSource() }
    val dragging by interaction.collectIsDraggedAsState()
    val height by animateDpAsState(if (dragging) 41.dp else 34.dp, label = "Waveform height")
    val resources = LocalResources.current
    var waveform by remember(track.id) { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(track.id, resources) {
        val id = recordings[track.id]?.waveform ?: return@LaunchedEffect
        waveform = withContext(Dispatchers.IO) { resources.openRawResource(id).use { it.readBytes() } }
    }
    Column(modifier) {
        Slider(
            value = progress,
            onValueChange = { seeking = it },
            onValueChangeFinished = {
                val target = seeking
                if (source.uiState.value.currentTrack.id == track.id && target != null) {
                    source.seekTo((target * duration).toLong())
                }
                seeking = null
            },
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = "Seek in track" },
            thumb = {
                Box(Modifier.width(if (dragging) 5.dp else 3.dp).height(height + 6.dp)
                    .background(white, CircleShape))
            },
            track = {
                val samples = waveform
                Canvas(Modifier.fillMaxWidth().height(height)) {
                    if (samples == null) {
                        drawLine(white.copy(.30f), Offset(0f, center.y), Offset(size.width, center.y), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(white, Offset(0f, center.y), Offset(size.width * progress, center.y), 4.dp.toPx(), StrokeCap.Round)
                    } else {
                        val step = size.width / samples.size
                        val stroke = (step * .57f).coerceAtMost(3.dp.toPx())
                        samples.forEachIndexed { i, sample ->
                            val x = (i + .5f) * step
                            val half = (size.height - stroke) * (.07f + .93f * sample / 100f) * .5f
                            val tint = if (x <= size.width * progress) white else white.copy(alpha = .39f)
                            drawLine(tint, Offset(x, center.y - half), Offset(x, center.y + half), stroke, StrokeCap.Round)
                        }
                    }
                }
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimeLabel(seeking?.let { (it * duration).toLong() } ?: elapsed)
            TimeLabel(duration)
        }
    }
}

@Composable
private fun TimeLabel(time: Long) {
    val label = remember(time / 1000) { trackTime(time) }
    Text(label, fontSize = 13.sp, lineHeight = 17.sp, color = white.copy(alpha = .82f),
        fontWeight = FontWeight.Medium, letterSpacing = .15.sp)
}

@Composable
private fun Transport(session: PlayerSession, playing: Boolean, buttonSize: Dp, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().height(buttonSize),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeButton(Icons.Rounded.Shuffle, "Shuffle", if (session.shuffled) "On" else "Off", session.shuffled, session::shuffle)
        IconButton(onClick = { session.skip(-1) }, Modifier.size(49.dp)) {
            Icon(Icons.Rounded.SkipPrevious, "Previous track", Modifier.size(43.dp), tint = white)
        }
        Surface(
            onClick = session::togglePlaying,
            shape = CircleShape,
            color = white,
            contentColor = Color(0xFF171421),
            modifier = Modifier.size(buttonSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing) "Pause" else "Play", Modifier.size(buttonSize * .59f))
            }
        }
        IconButton(onClick = { session.skip(1) }, Modifier.size(49.dp)) {
            Icon(Icons.Rounded.SkipNext, "Next track", Modifier.size(43.dp), tint = white)
        }
        ModeButton(if (session.repeat == Repeat.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            "Repeat", session.repeat.name, session.repeat != Repeat.Off, session::cycleRepeat)
    }
}

@Composable
private fun ModeButton(icon: ImageVector, label: String, state: String, active: Boolean, action: () -> Unit) {
    val tint by animateColorAsState(white.copy(alpha = if (active) 1f else .74f), label = label)
    IconButton(action, Modifier.size(48.dp).semantics { stateDescription = state }) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(25.dp), tint = tint)
            if (active) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                .size(4.dp).background(white, CircleShape))
        }
    }
}

@Composable
private fun PlayerActions(lyrics: () -> Unit, queue: () -> Unit, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        ActionPill(Icons.Outlined.Lyrics, "Lyrics", lyrics, Modifier.weight(1f))
        ActionPill(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", queue, Modifier.weight(1f))
    }
}

@Composable
private fun ActionPill(icon: ImageVector, label: String, action: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = action,
        modifier = modifier.height(48.dp),
        shape = CircleShape,
        color = white.copy(alpha = .105f),
        contentColor = white,
        border = BorderStroke(.8.dp, white.copy(alpha = .15f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(9.dp))
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, maxLines = 1)
        }
    }
}
