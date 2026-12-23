package com.agon.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.agon.app.data.Library
import com.agon.app.data.LyricTrack
import com.agon.app.ui.components.PlayerHaptics
import com.agon.app.ui.components.formatTime
import com.agon.app.ui.theme.PlayerUiColors
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession

/**
 * The Player queue. The current track is unmistakable (accent container, border, "Now playing"
 * label and a level meter), rows show artwork / title / artist, selection gives haptic + spoken
 * feedback, and each row can be moved or removed from the queue. The [listState] is hoisted in
 * PlayerScreen so the scroll position survives closing and reopening the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QueueSheet(
    session: PlayerSession,
    playback: Playback,
    library: Library,
    colors: PlayerUiColors,
    haptics: PlayerHaptics,
    announce: (String) -> Unit,
    listState: LazyListState,
    animateLevels: Boolean,
    onDismiss: () -> Unit,
) {
    val queue = session.queue.tracks(playback.tracks)
    val removedCount = session.queue.removed.size
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheet,
        contentColor = colors.sheetContent,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Queue", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colors.sheetContent)
                    Text(
                        text = buildString {
                            append(if (session.queue.shuffleEnabled) "Shuffled · " else "")
                            append(if (queue.size == 1) "1 track" else "${queue.size} tracks")
                            if (removedCount > 0) append(" · $removedCount removed")
                        },
                        color = colors.sheetMuted,
                        fontSize = 14.sp,
                    )
                }
                if (removedCount > 0) {
                    TextButton(
                        onClick = {
                            session.restoreQueue()
                            haptics.confirm()
                            announce("Removed tracks restored")
                        },
                    ) {
                        Text("Restore", color = colors.sheetAccent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (queue.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(44.dp), tint = colors.sheetMuted)
                    Spacer(Modifier.height(12.dp))
                    Text("Queue is empty", color = colors.sheetContent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (removedCount > 0) "Restore removed tracks to bring them back." else "Choose a track from your library.",
                        color = colors.sheetMuted,
                        fontSize = 14.sp,
                    )
                }
                Spacer(Modifier.height(24.dp))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(queue, key = { _, item -> item.id }) { index, item ->
                        QueueRow(
                            item = item,
                            index = index,
                            lastIndex = queue.lastIndex,
                            isCurrent = item.id == playback.track.id,
                            playing = playback.playing,
                            animateLevels = animateLevels,
                            library = library,
                            colors = colors,
                            onSelect = {
                                val wasCurrent = item.id == playback.track.id
                                session.selectTrack(item)
                                haptics.confirm()
                                announce(if (wasCurrent) "Already playing ${item.title}" else "Playing ${item.title} by ${item.artist}")
                                onDismiss()
                            },
                            onMove = { delta ->
                                if (session.moveInQueue(item, delta)) {
                                    haptics.confirm()
                                    announce("Moved ${item.title} ${if (delta < 0) "up" else "down"}")
                                }
                            },
                            onRemove = {
                                val wasCurrent = item.id == playback.track.id
                                session.removeFromQueue(item)
                                haptics.confirm()
                                val next = session.source.uiState.value.currentTrack
                                announce(
                                    if (wasCurrent) "Removed ${item.title}. Now playing ${next.title}"
                                    else "Removed ${item.title} from queue",
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    item: LyricTrack,
    index: Int,
    lastIndex: Int,
    isCurrent: Boolean,
    playing: Boolean,
    animateLevels: Boolean,
    library: Library,
    colors: PlayerUiColors,
    onSelect: () -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isCurrent) colors.containerStrong else Color.Transparent)
            .then(if (isCurrent) Modifier.border(1.dp, colors.borderStrong, shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = "Play ${item.title}", onClick = onSelect)
            .semantics {
                selected = isCurrent
                if (isCurrent) stateDescription = "Now playing"
            }
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(11.dp)).background(colors.container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Album, contentDescription = null, tint = colors.sheetMuted)
                val model = library.keyFor(item).model
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (isCurrent) {
                Box(
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(11.dp)).background(Color.Black.copy(alpha = 0.52f)),
                    contentAlignment = Alignment.Center,
                ) {
                    LevelsIcon(playing, animate = animateLevels, modifier = Modifier.size(22.dp), color = Color.White)
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = item.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = colors.sheetContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isCurrent) "Now playing · ${item.artist}" else item.artist,
                color = if (isCurrent) colors.sheetAccent else colors.sheetMuted,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(formatTime(item.durationMs), color = colors.sheetMuted, fontSize = 13.sp)
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Queue options for ${item.title}", tint = colors.sheetMuted)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Move up") },
                    enabled = index > 0,
                    onClick = {
                        menuOpen = false
                        onMove(-1)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Move down") },
                    enabled = index < lastIndex,
                    onClick = {
                        menuOpen = false
                        onMove(1)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Remove from queue") },
                    onClick = {
                        menuOpen = false
                        onRemove()
                    },
                )
            }
        }
    }
}
