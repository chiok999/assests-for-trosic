package com.agon.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.agon.app.data.Library
import com.agon.app.data.LyricTrack
import com.agon.app.ui.components.rememberAnnouncer
import com.agon.app.ui.components.rememberPlayerHaptics
import com.agon.app.ui.components.rememberReducedMotion
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession

/** Track library: all tracks or favourites, with a mini player at the bottom. */
@Composable
internal fun LibraryScreen(
    session: PlayerSession,
    playback: Playback,
    openPlayer: () -> Unit,
    openSettings: () -> Unit,
) {
    val library by session.library.collectAsStateWithLifecycle()
    val settings by session.settings.collectAsStateWithLifecycle()
    val haptics = rememberPlayerHaptics(settings.haptics)
    val announce = rememberAnnouncer()
    val reducedMotion = rememberReducedMotion()
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val tracks = playback.tracks.filter { !favoritesOnly || it.id in library.favorites }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Your music",
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                letterSpacing = (-0.8).sp,
                color = colors.onBackground,
            )
            IconButton(onClick = openSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Player settings", tint = colors.onBackground)
            }
            IconButton(onClick = openPlayer) {
                Icon(Icons.Rounded.ExpandLess, contentDescription = "Open player", tint = colors.onBackground)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("All tracks", "Favorites").forEachIndexed { i, text ->
                val active = favoritesOnly == (i == 1)
                Surface(
                    onClick = { favoritesOnly = i == 1 },
                    shape = CircleShape,
                    color = if (active) colors.onBackground else colors.surfaceVariant,
                    contentColor = if (active) colors.background else colors.onSurfaceVariant,
                    modifier = Modifier.semantics { selected = active },
                ) {
                    Text(
                        text = text,
                        modifier = Modifier.padding(horizontal = 17.dp, vertical = 10.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (!library.loaded || tracks.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                if (!library.loaded) {
                    CircularProgressIndicator(color = colors.primary)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(40.dp), tint = colors.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Text("No favorites yet", color = colors.onBackground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Tap a heart to save a track here.", color = colors.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(tracks, key = { it.id }) { item ->
                    LibraryTrackRow(
                        track = item,
                        library = library,
                        playback = playback,
                        animateLevels = playback.playing && !reducedMotion,
                        onClick = {
                            val wasCurrent = item.id == playback.track.id
                            if (!wasCurrent) session.selectTrack(item)
                            haptics.confirm()
                            announce(if (wasCurrent) "Opening ${item.title}" else "Playing ${item.title} by ${item.artist}")
                            openPlayer()
                        },
                        onFavorite = {
                            val next = item.id !in library.favorites
                            session.favorite(item, next)
                            haptics.confirm()
                            announce(if (next) "Added ${item.title} to favorites" else "Removed ${item.title} from favorites")
                        },
                    )
                }
            }
        }
        Surface(
            onClick = openPlayer,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            color = colors.surfaceVariant,
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LibraryThumbnail(playback.track, library, 48.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = playback.track.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = playback.track.artist,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = {
                        haptics.confirm()
                        session.togglePlaying()
                    },
                ) {
                    Icon(
                        imageVector = if (playback.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.playing) "Pause" else "Play",
                        modifier = Modifier.size(30.dp),
                        tint = colors.onSurface,
                    )
                }
                IconButton(
                    onClick = {
                        haptics.confirm()
                        session.skip(1)
                        announce("Playing ${session.source.uiState.value.currentTrack.title}")
                    },
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(30.dp), tint = colors.onSurface)
                }
            }
        }
    }
}

@Composable
private fun LibraryTrackRow(
    track: LyricTrack,
    library: Library,
    playback: Playback,
    animateLevels: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val current = track.id == playback.track.id
    val liked = track.id in library.favorites
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClickLabel = "Play ${track.title}", onClick = onClick)
            .semantics { selected = current }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            LibraryThumbnail(track, library, 56.dp)
            if (current) {
                Box(
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(11.dp)).background(Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center,
                ) {
                    LevelsIcon(playback.playing, animate = animateLevels, modifier = Modifier.size(23.dp), color = Color.White)
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                text = track.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (current) "Now playing · ${track.artist}" else track.artist,
                color = if (current) colors.primary else colors.onSurfaceVariant,
                fontSize = 14.sp,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onFavorite, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (liked) "Remove ${track.title} from favorites" else "Add ${track.title} to favorites",
                modifier = Modifier.size(23.dp),
                tint = if (liked) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LibraryThumbnail(track: LyricTrack, library: Library, size: Dp) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(11.dp)).background(colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Album, contentDescription = null, tint = colors.onSurfaceVariant)
        val model = library.keyFor(track).model
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
