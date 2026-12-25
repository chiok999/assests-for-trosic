package com.agon.app.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.agon.app.R
import com.agon.app.replay.CardExporter
import com.agon.app.replay.ReplayController
import com.agon.app.replay.data.Replay
import com.agon.app.replay.data.clock
import com.agon.app.replay.data.pad
import com.agon.app.replay.engine.Art
import com.agon.app.replay.engine.Film
import androidx.compose.ui.text.font.Font
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val INK = Color(0xFF10100F)
private val PANEL = Color(0xFF191817)
private val PAPER = Color(0xFFF6EFDD)
private val GOLD = Color(0xFFFFCE21)
private val MUTEDTEXT = Color(0xFF9A948A)

private val Tight = FontFamily(Font(R.font.inter_tight_extrabold, FontWeight.ExtraBold))
private val Mono = FontFamily(Font(R.font.space_mono_bold, FontWeight.Bold))
private val Sans = FontFamily(Font(R.font.dm_sans_semibold, FontWeight.SemiBold))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplayScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val controller = remember { ReplayController(context) }
    val stats = Replay.stats

    var fullscreen by remember { mutableStateOf(false) }
    var chromeVisible by remember { mutableStateOf(true) }
    var activity by remember { mutableIntStateOf(0) }
    var showScenes by remember { mutableStateOf(false) }
    var showSaveMenu by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }

    fun notify(message: String) {
        toast = message
    }

    LaunchedEffect(toast) {
        if (toast.isNotEmpty()) {
            delay(2200)
            toast = ""
        }
    }

    // Artwork, fonts and the baked envelope load once.
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.Default) { Art.load(context) }
        controller.attachArt(loaded)
        if (loaded.hasSoundtrack.not()) {
            notify("Audio unavailable. Playing silently.")
        }
    }

    DisposableEffect(Unit) {
        onDispose { controller.release() }
    }

    // One clock: playback advances time, the idle cover drifts the title sleeve.
    LaunchedEffect(controller.playing, controller.cover, controller.art) {
        if (controller.art == null) return@LaunchedEffect
        var last = 0L
        while (isActive && (controller.playing || controller.cover)) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) controller.tick(((now - last) / 1_000_000_000.0).toFloat())
                last = now
            }
        }
    }

    // Controls fade away during fullscreen playback and return on any touch.
    LaunchedEffect(fullscreen, controller.playing, activity) {
        chromeVisible = true
        if (fullscreen && controller.playing && !showScenes) {
            delay(2400)
            chromeVisible = false
        }
    }

    LaunchedEffect(fullscreen) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val insets = WindowCompat.getInsetsController(window, view)
        insets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) insets.hide(WindowInsetsCompat.Type.systemBars())
        else insets.show(WindowInsetsCompat.Type.systemBars())
    }

    BackHandler(enabled = fullscreen) { fullscreen = false }

    fun saveStill(kind: CardExporter.Kind) {
        val art = controller.art ?: return
        if (saving) return
        saving = true
        scope.launch {
            val time = controller.time
            val chapter = controller.chapter
            val result = withContext(Dispatchers.Default) {
                val bitmap = if (kind == CardExporter.Kind.FRAME) {
                    CardExporter.render(art, time, 1080, 1920)
                } else {
                    CardExporter.render(art, CardExporter.heroTime(kind, chapter, time), 1080, 1920)
                }
                val name = CardExporter.fileName(kind, chapter, time)
                val folder = CardExporter.save(context, bitmap, name)
                bitmap.recycle()
                folder
            }
            saving = false
            notify(
                when {
                    result == null -> "Download failed. Please try again."
                    kind == CardExporter.Kind.FRAME -> "Frame saved to $result"
                    kind == CardExporter.Kind.POSTER || chapter == 12 -> "Poster saved to $result"
                    else -> "Card saved to $result"
                },
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(INK),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (fullscreen) Modifier else Modifier.systemBarsPadding()),
        ) {
            AnimatedVisibility(
                visible = chromeVisible && !fullscreen,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
            ) {
                TopChrome(
                    ready = controller.art != null,
                    chapter = controller.chapter,
                    saving = saving,
                    menuOpen = showSaveMenu,
                    onScenes = {
                        controller.pause()
                        showScenes = true
                    },
                    onSave = { saveStill(CardExporter.Kind.CARD) },
                    onMenu = { showSaveMenu = it },
                    onSaveFrame = { saveStill(CardExporter.Kind.FRAME) },
                    onSavePoster = { saveStill(CardExporter.Kind.POSTER) },
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = if (fullscreen) 0.dp else 10.dp)
                    .clip(RoundedCornerShape(if (fullscreen) 0.dp else 20.dp))
                    .background(Color.Black),
            ) {
                FilmCanvas(
                    controller = controller,
                    onTap = {
                        activity++
                        controller.toggle()
                    },
                    onScrub = { fraction ->
                        activity++
                        controller.seek(fraction * controller.duration)
                    },
                )
                if (controller.art == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = GOLD, strokeWidth = 3.dp)
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Loading your ${stats.year} replay",
                            color = PAPER,
                            fontSize = 13.sp,
                            fontFamily = Mono,
                        )
                    }
                }
                if (toast.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xE6101010))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Check, null, tint = GOLD, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(toast, color = PAPER, fontSize = 12.sp, fontFamily = Sans)
                    }
                }
                if (fullscreen && chromeVisible) {
                    Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                        Dock(
                            controller = controller,
                            fullscreen = true,
                            onToggleFullscreen = { fullscreen = false },
                            onScenes = {
                                controller.pause()
                                showScenes = true
                            },
                            onActivity = { activity++ },
                        )
                    }
                }
            }

            if (!fullscreen) {
                AnimatedVisibility(
                    visible = chromeVisible,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it },
                ) {
                    Dock(
                        controller = controller,
                        fullscreen = false,
                        onToggleFullscreen = { fullscreen = true },
                        onScenes = {
                            controller.pause()
                            showScenes = true
                        },
                        onActivity = { activity++ },
                    )
                }
            }
        }
    }

    if (showScenes) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showScenes = false },
            sheetState = sheetState,
            containerColor = PANEL,
            dragHandle = null,
        ) {
            ScenePicker(
                art = controller.art,
                active = controller.chapter,
                onChoose = { index ->
                    showScenes = false
                    controller.jump(index)
                },
                onClose = { showScenes = false },
            )
        }
    }
}

@Composable
private fun FilmCanvas(
    controller: ReplayController,
    onTap: () -> Unit,
    onScrub: (Float) -> Unit,
) {
    val art = controller.art
    var width by remember { mutableFloatStateOf(1f) }
    var resume by remember { mutableStateOf(false) }
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        resume = controller.playing
                        controller.pause()
                    },
                    onDragEnd = { if (resume && !controller.ended) controller.play() },
                    onDragCancel = { if (resume && !controller.ended) controller.play() },
                    onHorizontalDrag = { change, _ ->
                        onScrub((change.position.x / width).coerceIn(0f, 1f))
                    },
                )
            },
    ) {
        val loaded = art ?: return@Canvas
        val t = controller.time
        val idle = controller.idle
        drawIntoCanvas { canvas ->
            Film.paint(canvas.nativeCanvas, loaded, t, idle, false, size.width, size.height)
        }
    }
}

@Composable
private fun TopChrome(
    ready: Boolean,
    chapter: Int,
    saving: Boolean,
    menuOpen: Boolean,
    onScenes: () -> Unit,
    onSave: () -> Unit,
    onMenu: (Boolean) -> Unit,
    onSaveFrame: () -> Unit,
    onSavePoster: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(22.dp, 20.dp)) {
            val bars = floatArrayOf(0.34f, 0.62f, 1f, 0.52f, 0.24f)
            val gap = size.width / 5f
            bars.forEachIndexed { i, v ->
                val h = size.height * v
                drawRoundRect(
                    color = GOLD,
                    topLeft = Offset(gap * i + gap * 0.18f, (size.height - h) / 2f),
                    size = Size(gap * 0.52f, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(gap * 0.26f),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            Replay.stats.brand,
            color = PAPER,
            fontFamily = Tight,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
        )
        Spacer(Modifier.weight(1f))
        PillButton(
            label = "Scenes",
            icon = { Icon(Icons.Default.GridView, null, modifier = Modifier.size(15.dp)) },
            enabled = ready,
            onClick = onScenes,
            background = Color(0xFF232120),
            content = PAPER,
        )
        Spacer(Modifier.width(8.dp))
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PillButton(
                    label = if (chapter == 12) "Save poster" else "Save card",
                    icon = {
                        if (saving) {
                            CircularProgressIndicator(
                                color = INK,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp),
                            )
                        } else {
                            Icon(Icons.Default.ArrowDownward, null, modifier = Modifier.size(15.dp))
                        }
                    },
                    enabled = ready && !saving,
                    onClick = onSave,
                    background = GOLD,
                    content = INK,
                    shape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp),
                )
                Box(
                    modifier = Modifier
                        .padding(start = 1.dp)
                        .clip(RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp))
                        .background(GOLD)
                        .size(34.dp, 34.dp)
                        .pointerInput(ready) {
                            detectTapGestures { if (ready) onMenu(!menuOpen) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "More download options",
                        tint = INK,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { onMenu(false) },
                containerColor = PANEL,
            ) {
                DropdownMenuItem(
                    text = {
                        Column {
                            Text("Current frame", color = PAPER, fontFamily = Sans, fontSize = 14.sp)
                            Text("PNG · 1080 × 1920", color = MUTEDTEXT, fontFamily = Mono, fontSize = 10.sp)
                        }
                    },
                    leadingIcon = { Icon(Icons.Default.Image, null, tint = PAPER) },
                    onClick = {
                        onMenu(false)
                        onSaveFrame()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Column {
                            Text("Final poster", color = PAPER, fontFamily = Sans, fontSize = 14.sp)
                            Text("PNG · 1080 × 1920", color = MUTEDTEXT, fontFamily = Mono, fontSize = 10.sp)
                        }
                    },
                    leadingIcon = { Icon(Icons.Default.ArrowDownward, null, tint = PAPER) },
                    onClick = {
                        onMenu(false)
                        onSavePoster()
                    },
                )
            }
        }
    }
}

@Composable
private fun PillButton(
    label: String,
    icon: @Composable () -> Unit,
    enabled: Boolean,
    onClick: () -> Unit,
    background: Color,
    content: Color,
    shape: RoundedCornerShape = RoundedCornerShape(50),
) {
    val alpha by animateFloatAsState(if (enabled) 1f else 0.45f, label = "pill")
    Row(
        modifier = Modifier
            .clip(shape)
            .background(background.copy(alpha = background.alpha * alpha))
            .height(34.dp)
            .pointerInput(enabled) { detectTapGestures { if (enabled) onClick() } }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides content.copy(alpha = alpha),
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                color = content.copy(alpha = alpha),
                fontSize = 13.sp,
                fontFamily = Sans,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun Dock(
    controller: ReplayController,
    fullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onScenes: () -> Unit,
    onActivity: () -> Unit,
) {
    val stats = Replay.stats
    val chapter = stats.chapters[controller.chapter]
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fullscreen) Modifier.background(Color(0xCC0C0B0A)) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                clock(controller.time),
                color = PAPER,
                fontFamily = Mono,
                fontSize = 11.sp,
            )
            Spacer(Modifier.width(10.dp))
            SeekRail(controller, Modifier.weight(1f), onActivity)
            Spacer(Modifier.width(10.dp))
            Text(
                clock(stats.duration),
                color = MUTEDTEXT,
                fontFamily = Mono,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(Unit) { detectTapGestures { onScenes() } },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            pad(controller.chapter + 1),
                            color = GOLD,
                            fontFamily = Mono,
                            fontSize = 12.sp,
                        )
                        Text(
                            " / ${stats.chapters.size}",
                            color = MUTEDTEXT,
                            fontFamily = Mono,
                            fontSize = 10.sp,
                        )
                    }
                    Text(
                        chapter.name,
                        color = PAPER,
                        fontFamily = Tight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Default.SkipPrevious, "Previous scene") {
                    onActivity()
                    controller.jump(controller.chapter - 1)
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(GOLD)
                        .pointerInput(Unit) {
                            detectTapGestures {
                                onActivity()
                                controller.toggle()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when {
                            controller.ended -> Icons.Default.Replay
                            controller.playing -> Icons.Default.Pause
                            else -> Icons.Default.PlayArrow
                        },
                        contentDescription = if (controller.playing) "Pause" else "Play",
                        tint = INK,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconBtn(Icons.Default.SkipNext, "Next scene") {
                    onActivity()
                    controller.jump(controller.chapter + 1)
                }
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(Icons.Default.Replay, "Restart", 19.dp) {
                    onActivity()
                    controller.restart()
                }
                IconBtn(
                    if (controller.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    if (controller.muted) "Unmute" else "Mute",
                    20.dp,
                ) {
                    onActivity()
                    controller.setMuted(!controller.muted)
                }
                IconBtn(
                    if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    "Fullscreen",
                    21.dp,
                ) {
                    onActivity()
                    onToggleFullscreen()
                }
            }
        }
        if (!fullscreen) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("VOL", color = MUTEDTEXT, fontFamily = Mono, fontSize = 9.sp)
                Spacer(Modifier.width(8.dp))
                Slider(
                    value = if (controller.muted) 0f else controller.volume,
                    onValueChange = {
                        onActivity()
                        controller.updateVolume(it)
                    },
                    modifier = Modifier
                        .width(130.dp)
                        .height(20.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = GOLD,
                        activeTrackColor = GOLD,
                        inactiveTrackColor = Color(0xFF3A3734),
                    ),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (controller.silent) "SILENT · SOUNDTRACK ASSET MISSING" else Replay.stats.edition,
                    color = MUTEDTEXT,
                    fontFamily = Mono,
                    fontSize = 8.sp,
                )
            }
        }
    }
}

@Composable
private fun IconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    size: androidx.compose.ui.unit.Dp = 22.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .pointerInput(Unit) { detectTapGestures { onClick() } },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = PAPER, modifier = Modifier.size(size))
    }
}

@Composable
private fun SeekRail(
    controller: ReplayController,
    modifier: Modifier = Modifier,
    onActivity: () -> Unit,
) {
    val stats = Replay.stats
    var width by remember { mutableFloatStateOf(1f) }
    var resume by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(26.dp)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onActivity()
                    controller.seek((offset.x / width).coerceIn(0f, 1f) * stats.duration)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onActivity()
                        resume = controller.playing
                        controller.pause()
                        controller.seek((offset.x / width).coerceIn(0f, 1f) * stats.duration)
                    },
                    onDragEnd = { if (resume && !controller.ended) controller.play() },
                    onDragCancel = { if (resume && !controller.ended) controller.play() },
                    onHorizontalDrag = { change, _ ->
                        controller.seek((change.position.x / width).coerceIn(0f, 1f) * stats.duration)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val h = 5f
            drawRoundRect(
                color = Color(0xFF34312E),
                topLeft = Offset(0f, cy - h / 2f),
                size = Size(size.width, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2f),
            )
            val progress = (controller.time / stats.duration).coerceIn(0f, 1f)
            drawRoundRect(
                color = GOLD,
                topLeft = Offset(0f, cy - h / 2f),
                size = Size(size.width * progress, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2f),
            )
            stats.chapters.drop(1).forEach { chapter ->
                val x = size.width * (chapter.t / stats.duration)
                drawRect(
                    color = Color(0xCC0C0B0A),
                    topLeft = Offset(x - 1f, cy - h / 2f),
                    size = Size(2f, h),
                )
            }
            drawCircle(color = GOLD, radius = 8f, center = Offset(size.width * progress, cy))
            drawCircle(
                color = INK,
                radius = 8f,
                center = Offset(size.width * progress, cy),
                style = Stroke(width = 3f),
            )
        }
    }
}

@Composable
private fun ScenePicker(
    art: Art?,
    active: Int,
    onChoose: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val stats = Replay.stats
    val thumbs = remember { mutableStateMapOf<Int, ImageBitmap>() }
    LaunchedEffect(art) {
        val loaded = art ?: return@LaunchedEffect
        stats.chapters.forEachIndexed { i, chapter ->
            val bitmap = withContext(Dispatchers.Default) {
                CardExporter.render(loaded, if (i == 0) 0f else chapter.hero, 240, 427)
            }
            thumbs[i] = bitmap.asImageBitmap()
        }
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Scenes",
                color = PAPER,
                fontFamily = Tight,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "${stats.chapters.size}",
                color = GOLD,
                fontFamily = Mono,
                fontSize = 12.sp,
            )
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Default.KeyboardArrowDown, "Close scenes", 24.dp) { onClose() }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(stats.chapters.size) { i ->
                val chapter = stats.chapters[i]
                Column(
                    modifier = Modifier.pointerInput(i) { detectTapGestures { onChoose(i) } },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0A09))
                            .then(
                                if (i == active) Modifier.border(2.dp, GOLD, RoundedCornerShape(10.dp))
                                else Modifier,
                            ),
                    ) {
                        thumbs[i]?.let {
                            androidx.compose.foundation.Image(
                                bitmap = it,
                                contentDescription = chapter.description,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Text(
                            clock(chapter.t),
                            color = PAPER,
                            fontFamily = Mono,
                            fontSize = 9.sp,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xCC0C0B0A))
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pad(i + 1),
                            color = GOLD,
                            fontFamily = Mono,
                            fontSize = 9.sp,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            chapter.name,
                            color = PAPER,
                            fontFamily = Sans,
                            fontSize = 11.sp,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
