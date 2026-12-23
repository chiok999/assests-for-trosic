package com.agon.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.LyricGroup
import com.agon.app.viewmodel.LyricsViewModel
import java.util.Locale

/**
 * Full-screen lyrics page. It owns its own layout, gradient background, colors and frame clock,
 * and reads only the shared [LyricsViewModel] transport state.
 */
@Composable
fun LyricsScreen(
    viewModel: LyricsViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = uiState.activePalette
    val listState = rememberLazyListState()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }

    // The Lyrics page runs its own playback clock while it is on screen.
    LaunchedEffect(uiState.isPlaying, uiState.currentTrack.id) {
        if (!uiState.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val deltaMs = ((now - lastNanos) / 1_000_000L).coerceIn(0L, 100L)
                lastNanos = now
                if (!isScrubbing) viewModel.advancePlayback(deltaMs)
            }
        }
    }

    val currentIndex = uiState.lyricGroups.indexOfLast { it.startTime <= uiState.currentTimeMs }
        .coerceAtLeast(0)
    LaunchedEffect(currentIndex, uiState.currentTrack.id) {
        if (uiState.lyricGroups.isNotEmpty()) {
            listState.animateScrollToItem(currentIndex.coerceIn(0, uiState.lyricGroups.lastIndex))
        }
    }

    Box(modifier.fillMaxSize().background(Color(palette.c2))) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(palette.c0), Color(palette.c2))))
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(palette.c1), Color(palette.c1).copy(alpha = 0f)),
                    center = Offset(size.width * 0.9f, size.height * 0.12f),
                    radius = size.maxDimension * 0.85f,
                ),
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(palette.c3), Color(palette.c3).copy(alpha = 0f)),
                    center = Offset(size.width * 0.1f, size.height * 0.95f),
                    radius = size.maxDimension * 0.8f,
                ),
            )
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.42f),
                    0.3f to Color.Black.copy(alpha = 0.16f),
                    0.7f to Color.Black.copy(alpha = 0.24f),
                    1f to Color.Black.copy(alpha = 0.62f),
                ),
            )
        }

        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.ExpandMore, contentDescription = "Minimize lyrics", tint = Color.White)
                }
                Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Text(
                        text = uiState.currentTrack.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = uiState.currentTrack.artist,
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "LYRICS",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                itemsIndexed(uiState.lyricGroups, key = { index, _ -> index }) { index, group ->
                    LyricGroupView(group = group, active = index == currentIndex, passed = index < currentIndex)
                }
            }

            val duration = uiState.currentTrack.durationMs.coerceAtLeast(1L)
            val progress = if (isScrubbing) scrubProgress else (uiState.currentTimeMs.toFloat() / duration).coerceIn(0f, 1f)
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 14.dp)) {
                Slider(
                    value = progress,
                    onValueChange = {
                        isScrubbing = true
                        scrubProgress = it
                    },
                    onValueChangeFinished = {
                        viewModel.seekTo((scrubProgress * duration).toLong())
                        isScrubbing = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier.height(24.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(lyricsTime((progress * duration).toLong()), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    Text("-${lyricsTime((duration - (progress * duration).toLong()).coerceAtLeast(0L))}", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.previousTrack() }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = Color.White.copy(alpha = 0.86f), modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.size(18.dp))
                    IconButton(
                        onClick = { viewModel.togglePlayPause() },
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)),
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.size(18.dp))
                    IconButton(onClick = { viewModel.nextTrack() }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = Color.White.copy(alpha = 0.86f), modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricGroupView(group: LyricGroup, active: Boolean, passed: Boolean) {
    val line = group.mainLine
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = line.fullText,
            color = when {
                active -> Color.White
                passed -> Color.White.copy(alpha = 0.38f)
                else -> Color.White.copy(alpha = 0.72f)
            },
            fontSize = if (active) 26.sp else 22.sp,
            lineHeight = if (active) 34.sp else 30.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
        if (line.translatedLyric.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = line.translatedLyric,
                color = Color.White.copy(alpha = if (active) 0.82f else 0.5f),
                fontSize = 16.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
        }
        if (line.romanLyric.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = line.romanLyric,
                color = Color.White.copy(alpha = if (active) 0.7f else 0.42f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
        }
        val bg = group.bgLine
        if (bg != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = bg.fullText,
                color = Color.White.copy(alpha = if (active) 0.62f else 0.34f),
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}

private fun lyricsTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}
