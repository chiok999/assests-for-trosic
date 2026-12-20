// SPDX-License-Identifier: AGPL-3.0-only
package com.app.lyrics

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.palette.graphics.Palette
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
internal fun FluidBackground(albumArt: Bitmap?, modifier: Modifier = Modifier) {
    val defaults = remember { listOf(Color(0xFF25283F), Color(0xFF493A57), Color(0xFF354B55), Color(0xFF6A4251)) }
    var previous by remember { mutableStateOf(defaults) }
    var colors by remember { mutableStateOf(defaults) }
    var blend by remember { mutableFloatStateOf(1f) }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(albumArt) {
        val bitmap = albumArt
        if (bitmap == null || bitmap.isRecycled) {
            previous = colors
            colors = defaults
            blend = 0f
        } else {
            // Palette's callback is asynchronous; ignore results from a superseded cover.
            val result = kotlinx.coroutines.suspendCancellableCoroutine<List<Color>> { continuation ->
                Palette.from(bitmap).maximumColorCount(8).resizeBitmapArea(4096).generate { palette ->
                    val swatches = palette?.swatches?.sortedByDescending { it.population }.orEmpty()
                    val extracted = if (swatches.isEmpty()) defaults else List(4) { Color(swatches[it % swatches.size].rgb) }
                    if (continuation.isActive) continuation.resumeWith(Result.success(extracted))
                }
            }
            previous = colors
            colors = result
            blend = 0f
        }
    }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    time += dt
                    blend = (blend + dt).coerceAtMost(1f)
                }
                last = now
            }
        }
    }
    Canvas(modifier) {
        drawRect(Color(0xFF111218))
        val clock = time
        val maxSize = max(size.width, size.height)
        // Canvas blobs substitute for upstream WebGL mesh/texture distortion, not a pixel-identical port.
        repeat(4) { index ->
            val center = when (index) {
                0 -> Offset(size.width / 2f, size.height / 2f)
                1 -> Offset(size.width / 2.5f, size.height / 2.5f)
                2 -> Offset(size.width / 2f + size.width / 4f * cos(clock * 0.045f),
                    size.height / 2f + size.width / 4f * sin(clock * 0.045f))
                else -> Offset(size.width * 0.525f + size.width * 0.15f * cos(clock * 0.27f),
                    size.height * 0.525f + size.height * 0.15f * sin(clock * 0.27f))
            }
            val radius = maxSize * listOf(0.7071f, 0.4f, 0.25f, 0.125f)[index]
            val color = lerp(previous[index], colors[index], blend)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0f)),
                center, radius.coerceAtLeast(1f)), radius, center)
        }
        drawRect(Color.Black.copy(alpha = 0.4f))
    }
}
