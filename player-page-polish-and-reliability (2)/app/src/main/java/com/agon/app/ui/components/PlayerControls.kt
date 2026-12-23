package com.agon.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agon.app.ui.theme.PlayerUiColors
import com.agon.app.viewmodel.Repeat

/**
 * A circular player control with pressed, disabled and loading feedback plus full semantics.
 * Pressing scales the control and deepens its container; disabled controls dim and stop
 * responding; loading replaces the icon with a spinner.
 */
@Composable
internal fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    colors: PlayerUiColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    stateDescription: String? = null,
    onClickLabel: String? = null,
    iconSize: Dp = 26.dp,
    buttonSize: Dp = 48.dp,
    active: Boolean = false,
    tint: Color = colors.primary,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.90f else 1f, tween(90), label = "Press scale")
    val background by animateColorAsState(
        when {
            !enabled -> Color.Transparent
            pressed -> colors.containerStrong
            active -> colors.containerStrong
            else -> Color.Transparent
        },
        tween(140),
        label = "Button background",
    )
    val borderColor by animateColorAsState(
        if (active && enabled) colors.borderStrong else Color.Transparent,
        tween(140),
        label = "Button border",
    )
    val iconTint = if (enabled) tint else colors.inactive.copy(alpha = colors.inactive.alpha * 0.55f)

    Box(
        modifier = modifier
            .size(buttonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(background)
            .then(if (borderColor.alpha > 0f) Modifier.border(1.dp, borderColor, CircleShape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                if (stateDescription != null) this.stateDescription = stateDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(iconSize), color = iconTint, strokeWidth = 2.dp)
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = iconTint)
        }
    }
}

/**
 * Shuffle / Repeat toggle. The active state is unmistakable: a filled tonal circle, a bright
 * border, a full-strength icon, a dot indicator and a state description for TalkBack.
 */
@Composable
internal fun ModeButton(
    icon: ImageVector,
    label: String,
    state: String,
    active: Boolean,
    colors: PlayerUiColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(48.dp), contentAlignment = Alignment.Center) {
        PlayerIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            colors = colors,
            active = active,
            stateDescription = state,
            iconSize = 24.dp,
            tint = if (active) colors.primary else colors.inactive,
        )
        if (active) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(5.dp)
                    .background(colors.primary, CircleShape),
            )
        }
    }
}

/** Play/Pause is the visual focal point: the largest, brightest control on the page. */
@Composable
private fun PlayPauseButton(
    playing: Boolean,
    preparing: Boolean,
    colors: PlayerUiColors,
    onClick: () -> Unit,
    size: Dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(90), label = "Play scale")
    val loading = preparing && playing
    val iconColor = Color(0xFF171421)

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .background(colors.primary)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = iconColor),
                role = Role.Button,
                onClickLabel = if (playing) "Pause playback" else "Start playback",
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (playing) "Pause" else "Play"
                stateDescription = when {
                    loading -> "Preparing playback"
                    playing -> "Playing"
                    else -> "Paused"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(size * 0.42f), color = iconColor, strokeWidth = 2.5.dp)
        } else {
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(size * 0.58f),
                tint = iconColor,
            )
        }
    }
}

/** Shuffle, Previous, Play/Pause, Next, Repeat — evenly spaced with Play/Pause in the middle. */
@Composable
internal fun TransportControls(
    playing: Boolean,
    preparing: Boolean,
    shuffled: Boolean,
    repeat: Repeat,
    canSkip: Boolean,
    colors: PlayerUiColors,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val playSize = if (compact) 64.dp else 74.dp
    val skipState = if (canSkip) null else "Only one track in the queue"
    Row(
        modifier = modifier.fillMaxWidth().height(playSize + 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeButton(
            icon = Icons.Rounded.Shuffle,
            label = "Shuffle",
            state = if (shuffled) "On" else "Off",
            active = shuffled,
            colors = colors,
            onClick = onShuffle,
        )
        PlayerIconButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "Previous track",
            onClick = onPrevious,
            colors = colors,
            enabled = canSkip,
            stateDescription = skipState,
            iconSize = 40.dp,
            buttonSize = 52.dp,
        )
        PlayPauseButton(playing, preparing, colors, onPlayPause, playSize)
        PlayerIconButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            onClick = onNext,
            colors = colors,
            enabled = canSkip,
            stateDescription = skipState,
            iconSize = 40.dp,
            buttonSize = 52.dp,
        )
        ModeButton(
            icon = if (repeat == Repeat.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            label = "Repeat",
            state = when (repeat) {
                Repeat.Off -> "Off"
                Repeat.All -> "All"
                Repeat.One -> "One"
            },
            active = repeat != Repeat.Off,
            colors = colors,
            onClick = onRepeat,
        )
    }
}
