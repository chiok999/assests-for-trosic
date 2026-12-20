// SPDX-License-Identifier: AGPL-3.0-only
// Modified 2026-12-20; see NOTICE.md and LICENSE.
// Upstream revision: 4d8e0270e95c49cb061599de9d08ecf93c0147eb (2026-12-20 port).
package com.app.lyrics

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.collect
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AppleLyricsView(
    lines: List<LyricLine>,
    currentPositionMs: Long,
    albumArt: Bitmap?,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    style: LyricsStyle = LyricsStyle(),
) {
    val position = rememberUpdatedState(currentPositionMs)
    LyricsContent(lines, position, albumArt, onSeek, modifier, style)
}

/** Use this overload for low-rate player samples; the legacy Long overload stays exact. */
@Composable
fun AppleLyricsView(
    lines: List<LyricLine>,
    playback: PlaybackSnapshot,
    albumArt: Bitmap?,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    style: LyricsStyle = LyricsStyle(),
) {
    val position = rememberPlaybackPosition(playback)
    LyricsContent(lines, position, albumArt, onSeek, modifier, style, playback.discontinuityId, playback.speed, playback.playing && !playback.buffering)
}

private object LyricFling : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        var velocity = if (abs(initialVelocity) < 100f) 0f else initialVelocity
        var previous = withFrameNanos { it }
        while (abs(velocity) > 50f) {
            val now = withFrameNanos { it }
            val dt = (now - previous) / 1_000_000_000f
            previous = now
            if (dt <= 0f || dt > 0.1f) continue
            val distance = velocity * dt
            val consumed = scrollBy(distance)
            if (abs(consumed - distance) > 0.5f) return velocity
            velocity *= Math.pow(0.95, dt * 60.0).toFloat()
        }
        return 0f
    }
}

@Composable
private fun LyricsContent(
    input: List<LyricLine>, position: State<Long>, albumArt: Bitmap?, onSeek: (Long) -> Unit, modifier: Modifier,
    style: LyricsStyle, discontinuityId: Long = 0L, playbackSpeed: Double = 1.0, playing: Boolean = true,
) {
    val lines = remember(input) { input.sortedBy { it.startMs } }
    val timeline = remember(lines) { LyricTimeline(lines) }
    val focus by remember(timeline, position) { derivedStateOf { timeline.focus(position.value) } }
    val keys = remember(lines) {
        val occurrences = mutableMapOf<Pair<Long, String>, Int>()
        lines.map { line ->
            val identity = line.startMs to line.text
            val duplicate = occurrences.getOrDefault(identity, 0)
            occurrences[identity] = duplicate + 1
            "${line.startMs}:$duplicate:${line.text}"
        }
    }
    val list = rememberLazyListState()
    val heights = remember(lines) { mutableStateMapOf<Int, Int>() }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var manual by remember { mutableStateOf(false) }
    var resumeReady by remember { mutableStateOf(false) }
    var seekSerial by remember { mutableIntStateOf(0) }
    var seeking by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(discontinuityId) {
        manual = false
        resumeReady = false
        seeking = true
        seekSerial++
    }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    manual = true
                    resumeReady = false
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(list, lines) {
        snapshotFlow { list.isScrollInProgress to manual }.collectLatest { (moving, suspended) ->
            if (suspended && !moving) { delay(500); resumeReady = true }
        }
    }
    LaunchedEffect(position, lines, playbackSpeed, playing) {
        var previous: Long? = null
        var wall = SystemClock.uptimeMillis()
        snapshotFlow { position.value }.collect { now ->
            val nextWall = SystemClock.uptimeMillis()
            previous?.let { last ->
                val delta = (nextWall - wall).coerceIn(0L, 800L)
                val expectedDelta = if (playing) delta * playbackSpeed else 0.0
                if (now < last || now - last - expectedDelta > maxOf(150.0, expectedDelta * 0.5)) {
                    seeking = true
                    manual = false
                    resumeReady = false
                    seekSerial++
                }
            }
            previous = now
            wall = nextWall
        }
    }
    val gap = focus.interlude
    val insertion = gap?.let { it.anchor + 1 }
    val listFocus = if (insertion != null) insertion else focus.index
    LaunchedEffect(focus.index, gap, seekSerial, discontinuityId, viewport, lines, style) {
        if (lines.isEmpty() || viewport.height <= 0) return@LaunchedEffect
        // Upstream resumes at the next focus change after 500 ms of idle, not mid-line.
        if (manual && !resumeReady) return@LaunchedEffect
        manual = false
        resumeReady = false
        val halfHeight = if (gap != null) with(density) { 17.6.dp.roundToPx() }
            else (heights[focus.index] ?: with(density) { 64.dp.roundToPx() }) / 2
        list.scrollToItem(listFocus.coerceIn(0, lines.lastIndex + if (gap != null) 1 else 0), halfHeight)
        val measured = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == listFocus }?.size
        if (measured != null && measured / 2 != halfHeight) list.scrollToItem(listFocus, measured / 2)
        delay(500)
        seeking = false
    }
    val displayRows = remember(lines, gap) {
        buildList<Int> {
            lines.indices.forEach { index ->
                if (insertion == index) add(-1)
                add(index)
            }
        }
    }
    val parameters = LyricPhysics.position(seeking, gap != null,
        lines.getOrNull(focus.index)?.let { current -> lines.getOrNull(focus.index - 1)?.let { current.startMs - it.startMs } }, focus.ended)
    Box(modifier.fillMaxSize().onSizeChanged { viewport = it }) {
        if (style.drawBackground) FluidBackground(albumArt, Modifier.fillMaxSize())
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().nestedScroll(connection),
            contentPadding = PaddingValues(
                top = with(density) { (viewport.height * 0.35f).toDp() },
                bottom = with(density) { (viewport.height * 0.65f).toDp() },
            ),
            flingBehavior = LyricFling,
        ) {
            itemsIndexed(displayRows, key = { _, index -> if (index < 0) "interlude-${gap?.startMs}" else keys[index] }) { itemIndex, index ->
                if (index < 0 && gap != null) {
                    InterludeDots(gap, position, Modifier.padding(horizontal = style.horizontalPadding))
                } else if (index >= 0) {
                    val active = index in focus.highlighted
                    val blur = LyricPhysics.blur(index, focus, active, manual, viewport.width / density.density <= 1024f)
                    AnimatedLyricRow(
                        line = lines[index], itemIndex = itemIndex, list = list, position = position,
                        active = active, blur = blur, manual = manual, focusIndex = listFocus,
                        parameters = parameters, stagger = !seeking && !manual,
                        viewportHeight = viewport.height, style = style,
                        modifier = Modifier.onSizeChanged { heights[index] = it.height },
                        onSeek = {
                            manual = false
                            resumeReady = false
                            seeking = true
                            seekSerial++
                            onSeek(lines[index].startMs)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedLyricRow(
    line: LyricLine, itemIndex: Int, list: LazyListState, position: State<Long>, active: Boolean,
    blur: Float, manual: Boolean, focusIndex: Int, parameters: SpringParameters, stagger: Boolean,
    viewportHeight: Int, modifier: Modifier, onSeek: () -> Unit, style: LyricsStyle,
) {
    val base by remember(list, itemIndex) {
        derivedStateOf { list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex }?.offset?.toFloat() }
    }
    val ySpring = remember(line) { LyricSpring(base ?: viewportHeight * 0.75f, parameters) }
    val scaleSpring = remember(line) { LyricSpring(if (active) 100f else 97f, LyricPhysics.scale) }
    var animatedY by remember(line) { mutableFloatStateOf(ySpring.value) }
    var animatedScale by remember(line) { mutableFloatStateOf(scaleSpring.value) }
    val activation = animateFloatAsState(if (active) 1f else 0f,
        tween(if (active) 300 else 450, easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)), label = "lyric-brightness")
    val opacity = animateFloatAsState(if (active) 0.85f else 1f,
        tween(400), label = "lyric-opacity")
    val animatedBlur = animateFloatAsState(blur, tween(400), label = "lyric-blur")
    LaunchedEffect(base, parameters, manual, focusIndex, stagger) {
        val target = base ?: return@LaunchedEffect
        if (manual) ySpring.snap(target)
        else ySpring.retarget(target, parameters, if (stagger)
            LyricPhysics.stagger(itemIndex, list.firstVisibleItemIndex, focusIndex) else 0L)
    }
    LaunchedEffect(active) { scaleSpring.retarget(if (active) 100f else 97f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ySpring, scaleSpring, lifecycle) {
        lifecycle.renderFrames { dt ->
            animatedY = ySpring.step(dt)
            animatedScale = scaleSpring.step(dt)
        }
    }
    val blurModifier = if (Build.VERSION.SDK_INT >= 31)
        Modifier.blur(animatedBlur.value.dp, BlurredEdgeTreatment.Unbounded) else Modifier
    Box(modifier.fillMaxWidth().graphicsLayer {
        translationY = animatedY - (base ?: animatedY)
        scaleX = animatedScale / 100f
        scaleY = animatedScale / 100f
        transformOrigin = TransformOrigin(0f, 0.5f)
        alpha = opacity.value * if (Build.VERSION.SDK_INT < 31)
            (1f / (1f + animatedBlur.value * 0.08f)) else 1f
    }.then(blurModifier).clickable(onClick = onSeek).padding(horizontal = style.horizontalPadding, vertical = style.verticalPadding)) {
        LyricCanvas(line, position, activation, style = style)
    }
}
