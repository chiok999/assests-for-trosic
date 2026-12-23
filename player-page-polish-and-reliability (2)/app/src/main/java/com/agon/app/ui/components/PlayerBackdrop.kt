package com.agon.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.agon.app.data.ArtworkKey
import com.agon.app.data.PaletteColors
import com.agon.app.graphics.AmllColorUtilities
import com.agon.app.graphics.BackdropMotion
import com.agon.app.viewmodel.PlayerArt
import com.agon.app.viewmodel.PlayerSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val DRIFT_PERIOD_MS = 26_000

/**
 * Drives the stale-guarded artwork loader for the Player. The loader itself is owned by the
 * session, so leaving and re-entering the Player never restarts a finished request.
 */
@Composable
internal fun rememberPlayerArt(session: PlayerSession, key: ArtworkKey?, attempt: Int = 0): PlayerArt {
    val loader = session.artworkLoader
    LaunchedEffect(loader, key, attempt) { loader.show(key, attempt) }
    val state by loader.state.collectAsStateWithLifecycle()
    return state
}

/** True while the system asks apps to reduce motion (animator duration scale is zero). */
@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var reduced by remember { mutableStateOf(BackdropMotion.readReducedMotion(context)) }
    DisposableEffect(context, owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reduced = BackdropMotion.readReducedMotion(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return reduced
}

/** True while the window is resumed, so animations pause when the app goes to the background. */
@Composable
internal fun rememberIsResumed(): Boolean {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return state.isAtLeast(Lifecycle.State.RESUMED)
}

/** Four-corner palette brush used by placeholders and swatches. */
internal fun paletteCorners(palette: PaletteColors): Brush = Brush.linearGradient(
    colors = listOf(Color(palette.c0), Color(palette.c1), Color(palette.c3), Color(palette.c2)),
)

/**
 * The Player's full-bleed artwork-derived gradient.
 *
 * The four corners cross-fade between tracks (never flashing the next track's provisional palette,
 * because the caller only hands over a settled palette). The ambient drift layer is only composed
 * while [animate] is true, so nothing animates while playback is paused, the Player is hidden or
 * the app is in the background, and never when the user prefers a static background or reduced
 * motion.
 */
@Composable
internal fun PlayerBackdrop(
    palette: PaletteColors,
    animate: Boolean,
    highContrast: Boolean,
    modifier: Modifier = Modifier,
) {
    val spec = tween<Color>(900)
    val c0 by animateColorAsState(Color(palette.c0), spec, label = "Palette c0")
    val c1 by animateColorAsState(Color(palette.c1), spec, label = "Palette c1")
    val c2 by animateColorAsState(Color(palette.c2), spec, label = "Palette c2")
    val c3 by animateColorAsState(Color(palette.c3), spec, label = "Palette c3")
    val accent = remember(palette) { Color(AmllColorUtilities.mostChromatic(palette)) }
    val accentColor by animateColorAsState(accent, spec, label = "Palette accent")

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(c0, c2)))
            drawRect(
                Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = 0.88f), c1.copy(alpha = 0f)),
                    center = Offset(size.width * 1.05f, size.height * 0.16f),
                    radius = size.maxDimension * 0.80f,
                ),
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(c3.copy(alpha = 0.80f), c3.copy(alpha = 0f)),
                    center = Offset(size.width * 0.02f, size.height * 0.94f),
                    radius = size.maxDimension * 0.74f,
                ),
            )
        }
        if (animate) {
            DriftLayer(accent = accentColor, modifier = Modifier.fillMaxSize())
        }
        Canvas(Modifier.fillMaxSize()) {
            if (highContrast) {
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.66f),
                        0.45f to Color.Black.copy(alpha = 0.34f),
                        1f to Color.Black.copy(alpha = 0.74f),
                    ),
                )
            } else {
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.38f),
                        0.26f to Color.Transparent,
                        0.52f to Color.Transparent,
                        0.80f to Color.Black.copy(alpha = 0.46f),
                        1f to Color.Black.copy(alpha = 0.56f),
                    ),
                )
            }
            if (size.width > size.height) {
                drawRect(
                    Brush.horizontalGradient(
                        0.34f to Color.Transparent,
                        0.56f to Color.Black.copy(alpha = if (highContrast) 0.55f else 0.34f),
                    ),
                )
            }
        }
    }
}

/** Slow ambient light drift. Only mounted while the backdrop is allowed to animate. */
@Composable
private fun DriftLayer(accent: Color, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "Backdrop drift")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(DRIFT_PERIOD_MS, easing = LinearEasing)),
        label = "Drift phase",
    )
    Canvas(modifier) {
        val cx = size.width * (0.5f + 0.40f * cos(phase))
        val cy = size.height * (0.42f + 0.26f * sin(phase))
        drawRect(
            Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0f)),
                center = Offset(cx, cy),
                radius = size.maxDimension * 0.62f,
            ),
        )
        val cx2 = size.width * (0.5f - 0.36f * cos(phase))
        val cy2 = size.height * (0.52f + 0.28f * cos(phase * 0.8f))
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.07f), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = size.maxDimension * 0.50f,
            ),
        )
    }
}
