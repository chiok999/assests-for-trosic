package com.agon.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.agon.app.data.Library
import com.agon.app.data.LyricTrack
import com.agon.app.data.UnavailableReason
import com.agon.app.ui.components.PlayerHaptics
import com.agon.app.ui.components.formatTime
import com.agon.app.ui.theme.PlayerUiColors
import com.agon.app.viewmodel.PlayerArt

/**
 * Track and artwork options. Every action is a clearly labelled row; removal and restoration ask
 * for confirmation first so they cannot be triggered by a stray tap, and retry is only offered
 * when the artwork actually failed (showing a spinner while the retry is in flight).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArtworkSheet(
    track: LyricTrack,
    library: Library,
    art: PlayerArt,
    colors: PlayerUiColors,
    haptics: PlayerHaptics,
    announce: (String) -> Unit,
    onRetry: () -> Unit,
    onPick: () -> Unit,
    onChange: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val key = library.keyFor(track)
    val hasOverride = track.id in library.overrides
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheet,
        contentColor = colors.sheetContent,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(colors.container),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = colors.sheetMuted)
                    val model = key.model
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(track.title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colors.sheetContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, fontSize = 15.sp, color = colors.sheetMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.album} · ${formatTime(track.durationMs)}", fontSize = 13.sp, color = colors.sheetMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 18.dp), color = colors.sheetContent.copy(alpha = 0.12f))
            Text("Player artwork", fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = colors.sheetContent)
            Text(
                text = when {
                    art.loading -> "Loading the cover…"
                    art.failed -> when (art.failure) {
                        UnavailableReason.Timeout -> "The cover timed out. Using the default colors."
                        UnavailableReason.Transparent -> "The cover is fully transparent. Using the default colors."
                        UnavailableReason.NoArtwork -> "This track has no artwork. Using the default colors."
                        else -> "Couldn't load the cover. Using the default colors."
                    }
                    else -> "The player colors follow the cover automatically."
                },
                color = colors.sheetMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
            if (art.failed) {
                SheetAction(
                    icon = Icons.Outlined.Refresh,
                    text = if (art.loading) "Retrying artwork…" else "Retry artwork",
                    colors = colors,
                    enabled = !art.loading,
                    loading = art.loading,
                    onClick = {
                        haptics.confirm()
                        announce("Retrying artwork")
                        onRetry()
                    },
                )
            }
            SheetAction(
                icon = Icons.Outlined.AddPhotoAlternate,
                text = "Choose an image",
                colors = colors,
                onClick = {
                    haptics.confirm()
                    onPick()
                },
            )
            if (key.model != null) {
                SheetAction(
                    icon = Icons.Outlined.HideImage,
                    text = "Remove artwork",
                    colors = colors,
                    onClick = { confirm = ConfirmAction.Remove },
                )
            }
            if (hasOverride && (track.coverResId != null || library.overrides[track.id] != "")) {
                SheetAction(
                    icon = Icons.Outlined.Restore,
                    text = "Restore original artwork",
                    colors = colors,
                    onClick = { confirm = ConfirmAction.Restore },
                )
            }
            SheetAction(
                icon = Icons.Outlined.Tune,
                text = "Player settings",
                colors = colors,
                onClick = {
                    haptics.confirm()
                    onOpenSettings()
                },
            )
        }
    }

    when (confirm) {
        ConfirmAction.Remove -> ConfirmDialog(
            title = "Remove artwork?",
            message = "${track.title} will use the default colors until you choose another image or restore the original.",
            confirmLabel = "Remove",
            colors = colors,
            onConfirm = {
                confirm = null
                onChange("")
            },
            onDismiss = { confirm = null },
        )
        ConfirmAction.Restore -> ConfirmDialog(
            title = "Restore original artwork?",
            message = "The custom image for ${track.title} will be replaced by its original cover.",
            confirmLabel = "Restore",
            colors = colors,
            onConfirm = {
                confirm = null
                onChange(null)
            },
            onDismiss = { confirm = null },
        )
        null -> Unit
    }
}

private enum class ConfirmAction { Remove, Restore }

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    colors: PlayerUiColors,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.sheet,
        titleContentColor = colors.sheetContent,
        textContentColor = colors.sheetMuted,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = colors.sheetAccent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.sheetMuted) }
        },
    )
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    text: String,
    colors: PlayerUiColors,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (loading) stateDescription = "Loading" }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = colors.sheetContent, strokeWidth = 2.dp)
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(23.dp), tint = if (enabled) colors.sheetContent else colors.sheetMuted)
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = text,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            color = if (enabled) colors.sheetContent else colors.sheetMuted,
        )
    }
}
