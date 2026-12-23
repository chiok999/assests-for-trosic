package com.agon.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.player.recordings
import com.agon.app.ui.theme.PlayerUiColors
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Formats milliseconds as m:ss without allocating a formatter per frame. */
internal fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

/** Pure helper: maps a 0..1 drag position to a target timestamp, clamped to the track. */
internal fun seekTargetMs(progress: Float, durationMs: Long): Long =
    if (durationMs <= 0L) 0L else (progress.coerceIn(0f, 1f) * durationMs).toLong().coerceIn(0L, durationMs)

/** Loads the waveform level bytes for a track. Returns null when the track has no waveform. */
@Composable
internal fun rememberWaveform(trackId: String): ByteArray? {
    val resources = LocalResources.current
    var waveform by remember(trackId) { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(trackId, resources) {
        val id = recordings[trackId]?.waveform ?: return@LaunchedEffect
        waveform = withContext(Dispatchers.IO) {
            runCatching { resources.openRawResource(id).use { it.readBytes() } }.getOrNull()
        }?.takeIf { it.isNotEmpty() }
    }
    return waveform
}

/**
 * Accessible waveform seek bar.
 *
 * - The whole 60dp-tall surface is the touch target; pressing anywhere starts a seek and the
 *   target timestamp is shown in a bubble above the thumb while dragging.
 * - Seeking only commits on release, so a stray touch never jumps playback.
 * - Elapsed bars are drawn in full strength, remaining bars dimmed, with the thumb at the
 *   boundary. Tracks without a waveform fall back to a clean line track.
 * - TalkBack gets position/duration as state, announces the target while dragging, supports
 *   setProgress and offers 10-second forward/back custom actions.
 * - Unknown durations disable seeking and say so instead of pretending to seek.
 */
@Composable
internal fun WaveformSeekBar(
    trackId: String,
    title: String,
    elapsedMs: Long,
    durationMs: Long,
    waveform: ByteArray?,
    colors: PlayerUiColors,
    haptics: PlayerHaptics,
    onSeek: (Long) -> Unit,
    onScrub: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val durationKnown = durationMs > 0L
    var dragProgress by remember(trackId) { mutableStateOf<Float?>(null) }
    val actualProgress = if (durationKnown) (elapsedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val progress = dragProgress ?: actualProgress
    val dragging = dragProgress != null
    val shownMs = if (durationKnown) seekTargetMs(progress, durationMs) else 0L
    val view = LocalView.current
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnScrub by rememberUpdatedState(onScrub)
    var boxWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val bubbleWidthPx = with(density) { 64.dp.toPx() }

    // Announce the target position and duration to TalkBack once per second while dragging.
    val announceSecond = if (dragging && durationKnown) shownMs / 1000L else null
    LaunchedEffect(announceSecond) {
        if (announceSecond != null) {
            announce(view, "${formatTime(shownMs)} of ${formatTime(durationMs)}")
        }
    }

    Column(modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .onSizeChanged { boxWidth = it.width }
                .pointerInput(trackId, durationKnown) {
                    if (!durationKnown) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val width = size.width.coerceAtLeast(1)
                        var p = (down.position.x / width).coerceIn(0f, 1f)
                        dragProgress = p
                        haptics.tick()
                        currentOnScrub(seekTargetMs(p, durationMs))
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            p = (change.position.x / width).coerceIn(0f, 1f)
                            if (p != dragProgress) {
                                dragProgress = p
                                currentOnScrub(seekTargetMs(p, durationMs))
                            }
                            change.consume()
                        }
                        dragProgress = null
                        currentOnScrub(null)
                        currentOnSeek(seekTargetMs(p, durationMs))
                    }
                }
                .semantics {
                    contentDescription = "Seek within $title"
                    if (durationKnown) {
                        stateDescription = "${formatTime(shownMs)} of ${formatTime(durationMs)}"
                        progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                        setProgress { target ->
                            onSeek(seekTargetMs(target, durationMs))
                            true
                        }
                        customActions = listOf(
                            CustomAccessibilityAction("Forward 10 seconds") {
                                onSeek((shownMs + 10_000L).coerceAtMost(durationMs))
                                true
                            },
                            CustomAccessibilityAction("Back 10 seconds") {
                                onSeek((shownMs - 10_000L).coerceAtLeast(0L))
                                true
                            },
                        )
                    } else {
                        stateDescription = "Duration unknown, seeking unavailable"
                    }
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 22.dp, bottom = 10.dp),
            ) {
                val w = size.width
                val h = size.height
                val cy = h / 2f
                val playedX = w * progress
                val elapsedColor = colors.primary
                val remainingColor = if (colors.inactive.alpha > 0.8f) {
                    colors.primary.copy(alpha = 0.52f)
                } else {
                    colors.primary.copy(alpha = 0.36f)
                }
                val samples = waveform
                if (samples == null || samples.isEmpty()) {
                    // No waveform for this track: a clean line track still shows elapsed vs remaining.
                    val stroke = 4.dp.toPx()
                    drawLine(remainingColor, Offset(0f, cy), Offset(w, cy), stroke, StrokeCap.Round)
                    drawLine(elapsedColor, Offset(0f, cy), Offset(playedX, cy), stroke, StrokeCap.Round)
                } else {
                    val step = w / samples.size
                    val stroke = (step * 0.56f).coerceAtMost(3.dp.toPx()).coerceAtLeast(1.dp.toPx())
                    samples.forEachIndexed { i, sample ->
                        val x = (i + 0.5f) * step
                        val level = ((sample.toInt() and 0xFF) / 100f).coerceIn(0f, 1f)
                        val half = (h - stroke) * (0.08f + 0.92f * level) * 0.5f
                        val tint = if (x <= playedX) elapsedColor else remainingColor
                        drawLine(tint, Offset(x, cy - half), Offset(x, cy + half), stroke, StrokeCap.Round)
                    }
                }
                if (durationKnown) {
                    val radius = if (dragging) 8.dp.toPx() else 6.dp.toPx()
                    val tx = playedX.coerceIn(radius, (w - radius).coerceAtLeast(radius))
                    drawCircle(Color.Black.copy(alpha = 0.40f), radius + 2.dp.toPx(), Offset(tx, cy))
                    drawCircle(elapsedColor, radius, Offset(tx, cy))
                }
            }
            if (dragging && durationKnown) {
                val maxOffset = (boxWidth - bubbleWidthPx).coerceAtLeast(0f)
                val x = (progress * maxOffset).roundToInt()
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.sheet,
                    contentColor = colors.sheetContent,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset(x, 0) }
                        .widthIn(min = 64.dp),
                ) {
                    Text(
                        text = formatTime(shownMs),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimeLabel(if (durationKnown) formatTime(shownMs) else "--:--", colors)
            if (durationKnown) {
                TimeLabel("-${formatTime((durationMs - shownMs).coerceAtLeast(0L))}", colors)
            } else {
                Text(
                    text = "Duration unknown",
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = colors.secondary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun TimeLabel(text: String, colors: PlayerUiColors) {
    Text(
        text = text,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        color = colors.secondary,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp,
    )
}
