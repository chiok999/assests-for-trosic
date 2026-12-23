package com.agon.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.LyricTrack
import com.agon.app.data.UnavailableReason
import com.agon.app.ui.theme.PlayerUiColors
import com.agon.app.viewmodel.PlayerArt
import kotlin.math.abs

/** Fraction of the artwork width a swipe must cross before it can skip a track. */
internal const val ARTWORK_SWIPE_THRESHOLD = 0.32f

/**
 * The large cover. Shows the decoded artwork, or a palette-backed placeholder with a loading
 * indicator while the cover is fetched, or an explicit unavailable placeholder.
 *
 * Tapping opens the artwork options. A horizontal swipe only skips once it has deliberately
 * crossed [ARTWORK_SWIPE_THRESHOLD] of the artwork width, shows a "release to skip" hint and
 * confirms with haptics; it is disabled entirely while the user is seeking.
 */
@Composable
internal fun PlayerArtwork(
    art: PlayerArt,
    track: LyricTrack,
    colors: PlayerUiColors,
    haptics: PlayerHaptics,
    onOpenOptions: () -> Unit,
    onSkip: (Int) -> Unit,
    swipeEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    var drag by remember { mutableFloatStateOf(0f) }
    var armed by remember { mutableStateOf(false) }
    val description = when {
        art.hasArtwork -> "${track.title} cover"
        art.loading -> "Loading artwork for ${track.title}"
        art.failure == UnavailableReason.NoArtwork || art.failure == null -> "No artwork for ${track.title}"
        else -> "Artwork unavailable for ${track.title}"
    }

    Box(
        modifier = modifier
            .graphicsLayer { translationX = drag * 0.16f }
            .shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Color(0xFF191824))
            .then(
                if (swipeEnabled) {
                    Modifier.pointerInput(track.id, swipeEnabled) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                drag = 0f
                                armed = false
                            },
                            onDragCancel = {
                                drag = 0f
                                armed = false
                            },
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                drag = (drag + delta).coerceIn(-size.width.toFloat(), size.width.toFloat())
                                val crossed = abs(drag) > size.width * ARTWORK_SWIPE_THRESHOLD
                                if (crossed && !armed) haptics.confirm()
                                armed = crossed
                            },
                            onDragEnd = {
                                if (armed) onSkip(if (drag < 0f) 1 else -1)
                                drag = 0f
                                armed = false
                            },
                        )
                    }
                } else {
                    Modifier
                },
            )
            .clickable(onClickLabel = "Artwork options", role = Role.Button, onClick = onOpenOptions)
            .semantics { contentDescription = description },
    ) {
        AnimatedContent(
            targetState = art,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(130, delayMillis = 210)) },
            label = "Album artwork",
        ) { target ->
            if (target.bitmap != null) {
                Image(
                    bitmap = target.bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PalettePlaceholder(target, colors)
            }
        }
        Box(Modifier.fillMaxSize().border(1.dp, colors.border, shape))
        if (armed) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(CircleShape)
                    .background(colors.scrim)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (drag < 0f) "Release to skip to next" else "Release to skip to previous",
                    color = colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}

/** Palette-backed placeholder: gradient from the current (held or default) palette + state. */
@Composable
private fun PalettePlaceholder(art: PlayerArt, colors: PlayerUiColors) {
    Box(
        modifier = Modifier.fillMaxSize().background(paletteCorners(art.palette)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (art.loading) {
                CircularProgressIndicator(Modifier.size(36.dp), color = colors.primary, strokeWidth = 2.5.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Loading artwork",
                    color = colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = colors.primary.copy(alpha = 0.55f),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (art.failure == UnavailableReason.NoArtwork || art.failure == null) "No artwork" else "Artwork unavailable",
                    color = colors.secondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}
