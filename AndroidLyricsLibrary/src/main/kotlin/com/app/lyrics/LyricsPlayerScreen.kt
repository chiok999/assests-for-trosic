// SPDX-License-Identifier: AGPL-3.0-only
// Modified 2026-12-20; see NOTICE.md and LICENSE.
// Added 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Rendering only: your media player owns audio, queue, play state and seek acknowledgements. */
@Composable
fun LyricsPlayerScreen(
    title: String,
    artist: String,
    lines: List<LyricLine>,
    playback: PlaybackSnapshot,
    albumArt: Bitmap?,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    style: LyricsStyle = LyricsStyle(),
) {
    val position by rememberPlaybackPosition(playback)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    // A new seek/track invalidates a stale drag; caller should bump discontinuityId.
    LaunchedEffect(playback.discontinuityId) { dragFraction = null }
    val knownDuration = playback.durationMs > 0 && playback.durationMs != Long.MAX_VALUE
    val progress = if (knownDuration) (position.toDouble() / playback.durationMs).toFloat().coerceIn(0f, 1f) else 0f
    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(modifier.fillMaxSize()) {
            FluidBackground(albumArt, Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (albumArt != null && !albumArt.isRecycled) {
                        Image(albumArt.asImageBitmap(), "Album artwork", Modifier.size(56.dp), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(14.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = onClose) { Text("Close") }
                }
                AppleLyricsView(lines, playback, albumArt, onSeek,
                    Modifier.fillMaxWidth().weight(1f), style.copy(drawBackground = false))
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
                    if (knownDuration) {
                        Slider(value = dragFraction ?: progress,
                            onValueChange = { dragFraction = it },
                            onValueChangeFinished = {
                                dragFraction?.let { onSeek((it.toDouble() * playback.durationMs).toLong().coerceIn(0, playback.durationMs)) }
                                dragFraction = null
                            })
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatPlayerTime(if (dragFraction != null) (dragFraction!!.toDouble() * playback.durationMs).toLong() else position))
                            Text(formatPlayerTime(playback.durationMs))
                        }
                    } else Text(formatPlayerTime(position))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onPrevious) { Text("Previous") }
                        FilledTonalButton(onClick = onPlayPause) { Text(if (playback.playing) "Pause" else "Play") }
                        TextButton(onClick = onNext) { Text("Next") }
                    }
                }
            }
        }
    }
}

internal fun formatPlayerTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
