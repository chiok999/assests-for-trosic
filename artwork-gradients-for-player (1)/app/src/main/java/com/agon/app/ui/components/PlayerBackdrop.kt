package com.agon.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.agon.app.data.Artwork
import com.agon.app.data.ArtworkKey
import com.agon.app.data.LyricSettings
import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.graphics.AmllBackgroundView
import com.agon.app.graphics.AmllColorUtilities
import com.agon.app.viewmodel.PlayerSession
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private val fallback by lazy { requireNotNull(PaletteLibrary.find("amll_isolation_default")).colors }
private val playerRenderSettings = LyricSettings()
private val coverFade = tween<Color>(1200, easing = Easing { t -> (0.5 - 0.5 * cos(PI * t)).toFloat() })

internal data class PlayerArt(
    val bitmap: Bitmap? = null,
    val palette: PaletteColors = fallback,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

private fun Artwork.toPlayerArt() = PlayerArt(bitmap, colors ?: fallback, failed = bitmap == null)

/** Keep the last *displayed* palette, not the next track's provisional/lyric palette.
 * Image and colors have one cancellation boundary, including when A → B → A is very fast. */
@Composable
internal fun rememberPlayerArt(session: PlayerSession, key: ArtworkKey?, attempt: Int = 0): PlayerArt {
    val source = session.source
    // Intentionally not keyed by song: a skip must not reset either the image or the gradient.
    var shown by remember(session) {
        mutableStateOf(key?.let(source.artwork::cached)?.toPlayerArt() ?: PlayerArt())
    }
    LaunchedEffect(session, key, attempt) {
        if (key == null) return@LaunchedEffect // Library preferences haven't arrived yet.
        fun isCurrent() = session.library.value.keyFor(source.uiState.value.currentTrack) == key
        if (key.model == null) {
            if (isCurrent()) shown = PlayerArt()
            return@LaunchedEffect
        }
        val slow = launch(Dispatchers.Main.immediate) {
            if (attempt == 0) delay(400)
            // Never keep another song's cover indefinitely, or flash the fallback on a cache miss.
            if (isCurrent()) shown = shown.copy(bitmap = null, loading = true, failed = false)
        }
        // Share the normal cover decode. Overrides and explicit retries are Player-only:
        // neither can change the album or the selected palette on the Lyrics page.
        val loaded = if (key.cover != null && attempt == 0) {
            source.artwork.cached(key) ?: source.awaitAlbum(key)
        } else {
            source.artwork.resolve(key, fallback)
        }
        slow.cancel()
        ensureActive()
        if (isCurrent() && loaded.key == key) shown = loaded.toPlayerArt()
    }
    return shown
}

/** Only mounted by PlayerScreen. Never receives LocalLyricUiColors or the user's lyric settings. */
@Composable
internal fun PlayerBackdrop(palette: PaletteColors, playing: Boolean, modifier: Modifier = Modifier) {
    val accent = remember(palette) { Color(AmllColorUtilities.mostChromatic(palette)) }
    val contrast = remember(palette) {
        // Saturated greens can have high linear luminance even after the reference luma clamp.
        // Dim only unusually bright palettes, retaining the extractor's exact stop colors.
        val peak = palette.toIntList().maxOf(AmllColorUtilities::relativeLuminance)
        Color.Black.copy(alpha = ((peak - .36f) * 1.25f).coerceIn(0f, .2f))
    }
    val veil by animateColorAsState(contrast, coverFade, label = "Cover contrast")
    val glow by animateColorAsState(accent, coverFade, label = "Cover glow")
    val shade by animateColorAsState(Color(palette.c2), coverFade, label = "Cover depth")
    val mid by animateColorAsState(Color(palette.c0), coverFade, label = "Midtone")
    val light by animateColorAsState(Color(palette.c1), coverFade, label = "Highlight")
    Box(modifier.fillMaxSize()) {
        // Underpaint before the GL surface is ready, including after a window is restored.
        // A SurfaceView clears through this layer when it is rendering normally.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(mid, shade)))
            drawRect(Brush.radialGradient(
                listOf(light.copy(alpha = .84f), light.copy(alpha = 0f)),
                center = Offset(size.width * 1.1f, size.height * .24f),
                radius = size.maxDimension * .72f,
            ))
        }
        // One continuous Isolation surface. A stable composition key keeps the noise field in
        // place during skips. The renderer retargets from its live, interpolated OkLab values.
        AmllBackgroundView(
            palette = palette,
            compositionKey = "player-isolation",
            settings = playerRenderSettings,
            hasLyric = false,
            isPlaying = playing,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.radialGradient(
                0f to glow.copy(alpha = .36f),
                .5f to glow.copy(alpha = .18f),
                1f to glow.copy(alpha = 0f),
                center = Offset(size.width * .88f, size.height * .30f),
                radius = size.maxDimension * .74f,
            ))
            drawRect(Brush.verticalGradient(
                0f to Color.Black.copy(alpha = .40f),
                .10f to Color.Black.copy(alpha = .36f),
                .24f to Color.Transparent,
                .40f to Color.Transparent,
                .55f to Color.Black.copy(alpha = .38f),
                .84f to Color.Black.copy(alpha = .48f),
                1f to Color.Black.copy(alpha = .54f),
            ))
            if (size.width > size.height) {
                drawRect(Brush.horizontalGradient(
                    .30f to Color.Transparent, .55f to Color.Black.copy(alpha = .36f),
                ))
            }
            drawRect(Brush.verticalGradient(
                .52f to shade.copy(alpha = 0f),
                1f to shade.copy(alpha = .32f),
            ))
            if (veil.alpha > 0f) drawRect(veil)
        }
        DitherScrim()
    }
}
