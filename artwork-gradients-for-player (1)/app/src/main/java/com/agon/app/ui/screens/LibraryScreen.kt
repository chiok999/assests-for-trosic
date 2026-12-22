package com.agon.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.agon.app.data.LyricTrack
import com.agon.app.viewmodel.Library
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession

private val lightPanels = lightColorScheme(
    background = Color(0xFFF5F4F7), onBackground = Color(0xFF17141E),
    surface = Color.White, onSurface = Color(0xFF18161D),
    surfaceVariant = Color(0xFFEBE9EE), onSurfaceVariant = Color(0xFF686372),
    primary = Color(0xFFC12F55),
)

@Composable
private fun PanelTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) MaterialTheme.colorScheme else lightPanels
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
internal fun LibraryScreen(session: PlayerSession, playback: Playback, openPlayer: () -> Unit) {
    val library by session.library.collectAsStateWithLifecycle()
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    PanelTheme {
        val colors = MaterialTheme.colorScheme
        val tracks = playback.tracks.filter { !favoritesOnly || it.id in library.favorites }
        Column(Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Your music", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 30.sp,
                    letterSpacing = (-.8).sp, color = colors.onBackground)
                IconButton(openPlayer) { Icon(Icons.Rounded.ExpandLess, "Open player", tint = colors.onBackground) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("All tracks", "Favorites").forEachIndexed { i, text ->
                    val active = favoritesOnly == (i == 1)
                    Surface(onClick = { favoritesOnly = i == 1 }, shape = CircleShape,
                        color = if (active) colors.onBackground else colors.surfaceVariant,
                        contentColor = if (active) colors.background else colors.onSurfaceVariant,
                        modifier = Modifier.semantics { selected = active }) {
                        Text(text, Modifier.padding(horizontal = 17.dp, vertical = 10.dp),
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            if (!library.loaded || tracks.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    if (!library.loaded) CircularProgressIndicator() else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.FavoriteBorder, null, Modifier.size(40.dp), tint = colors.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            Text("No favorites yet", color = colors.onBackground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Tap a heart to save a track here.", color = colors.onSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    items(tracks, key = { it.id }) { item ->
                        TrackRow(item, library, playback, onClick = {
                            if (item.id != playback.track.id) session.source.selectTrack(item)
                            openPlayer()
                        }) {
                            FavoriteButton(item.id in library.favorites, { session.favorite(item) },
                                size = 23.dp, base = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            Surface(onClick = openPlayer, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                color = colors.surfaceVariant, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Thumbnail(playback.track, library, 48.dp)
                    TrackLabel(playback.track, Modifier.weight(1f).padding(horizontal = 12.dp))
                    IconButton(session::togglePlaying) {
                        Icon(if (playback.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (playback.playing) "Pause" else "Play", Modifier.size(30.dp), tint = colors.onSurface)
                    }
                    IconButton({ session.skip(1) }) {
                        Icon(Icons.Rounded.SkipNext, "Next track", Modifier.size(30.dp), tint = colors.onSurface)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSheet(dismiss: () -> Unit, content: @Composable () -> Unit) {
    PanelTheme {
        ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(bottom = 28.dp)) { content() }
        }
    }
}

@Composable
internal fun QueueSheet(session: PlayerSession, playback: Playback, library: Library, dismiss: () -> Unit) {
    val queue = session.queue(playback.tracks)
    PlayerSheet(dismiss) {
        Text("Queue", fontSize = 26.sp, letterSpacing = (-.5).sp, fontWeight = FontWeight.Bold)
        Text(if (session.shuffled) "Shuffled · ${queue.size} tracks" else "${queue.size} tracks",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))
        queue.forEach { item ->
            TrackRow(item, library, playback, onClick = {
                if (item.id != playback.track.id) session.source.selectTrack(item)
                dismiss()
            }) {
                Text(trackTime(item.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun ArtworkSheet(
    track: LyricTrack,
    library: Library,
    failed: Boolean,
    retry: () -> Unit,
    pick: () -> Unit,
    change: (String?) -> Unit,
    dismiss: () -> Unit,
) {
    PlayerSheet(dismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Thumbnail(track, library, 66.dp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(track.title, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(track.artist, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${track.album} · ${trackTime(track.durationMs)}", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .11f))
        Text("Player artwork", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Text(if (failed) "Couldn’t load the cover. Using the default colors." else "The player colors follow the cover automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        if (failed) SheetAction(Icons.Outlined.Refresh, "Retry artwork", retry)
        SheetAction(Icons.Outlined.AddPhotoAlternate, "Choose an image", pick)
        if (library.keyFor(track).model != null) {
            SheetAction(Icons.Outlined.HideImage, "Remove artwork") { change("") }
        }
        if (track.id in library.overrides && (track.coverResId != null || library.overrides[track.id] != "")) {
            SheetAction(Icons.Outlined.Restore, "Restore original artwork") { change(null) }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(23.dp))
        Spacer(Modifier.width(16.dp))
        Text(text, fontWeight = FontWeight.Medium, fontSize = 16.sp)
    }
}

@Composable
private fun TrackRow(
    track: LyricTrack,
    library: Library,
    playback: Playback,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val current = track.id == playback.track.id
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
        .semantics { selected = current }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            Thumbnail(track, library, 56.dp)
            if (current) {
                Box(Modifier.size(56.dp).background(Color.Black.copy(.48f), RoundedCornerShape(11.dp)))
                LevelsIcon(playback.playing, Modifier.size(23.dp), Color.White)
            }
        }
        TrackLabel(track, Modifier.weight(1f).padding(horizontal = 14.dp))
        trailing()
    }
}

@Composable
private fun TrackLabel(track: LyricTrack, modifier: Modifier) {
    Column(modifier) {
        Text(track.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text(track.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Thumbnail(track: LyricTrack, library: Library, size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Album, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        AsyncImage(library.keyFor(track).model, contentDescription = null, modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop)
    }
}
