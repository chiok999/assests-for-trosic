package com.agon.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.agon.app.data.BackgroundRendererMode
import com.agon.app.data.PaletteColors
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Static previews of a palette and of each gradient style, drawn with plain Compose brushes.
 * They are approximations of the live shaders (cheap enough to show dozens at once), laid out
 * the same way the shaders use the palette: c0 top-left, c1 top-right, c2 bottom-left, c3 bottom-right.
 */

private fun PaletteColors.asColors(): List<Color> = listOf(Color(c0), Color(c1), Color(c2), Color(c3))

private fun average(colors: List<Color>): Color = Color(
    red = colors.map { it.red }.average().toFloat(),
    green = colors.map { it.green }.average().toFloat(),
    blue = colors.map { it.blue }.average().toFloat(),
)

/** Four soft corner glows over the average color: reads like the 4-corner OkLab blend. */
private fun DrawScope.drawCorners(colors: List<Color>) {
    drawRect(average(colors))
    val radius = hypot(size.width, size.height) * 0.82f
    val corners = listOf(
        Offset(0f, 0f),
        Offset(size.width, 0f),
        Offset(0f, size.height),
        Offset(size.width, size.height),
    )
    corners.forEachIndexed { i, corner ->
        drawRect(
            Brush.radialGradient(
                0f to colors[i],
                0.35f to colors[i].copy(alpha = 0.85f),
                1f to colors[i].copy(alpha = 0f),
                center = corner,
                radius = radius,
            ),
        )
    }
}

private fun DrawScope.drawBlob(color: Color, cx: Float, cy: Float, radiusFraction: Float, alpha: Float = 1f) {
    val center = Offset(size.width * cx, size.height * cy)
    val radius = maxOf(size.width, size.height) * radiusFraction
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            0.55f to color.copy(alpha = alpha * 0.7f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** A horizontal sine edge at [level] (0 = top), closed down to the bottom of the canvas. */
private fun DrawScope.waveBelow(level: Float, amplitude: Float, cycles: Float, phase: Float): Path {
    val path = Path()
    val steps = 24
    path.moveTo(0f, size.height)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val y = size.height * (level + amplitude * sin(t * cycles * 2f * PI.toFloat() + phase))
        path.lineTo(size.width * t, y)
    }
    path.lineTo(size.width, size.height)
    path.close()
    return path
}

private fun DrawScope.drawStyle(mode: BackgroundRendererMode, colors: List<Color>) {
    val sorted = colors.sortedByDescending { it.luminance() }
    val deep = lerp(sorted[3], Color.Black, 0.38f)
    when (mode) {
        BackgroundRendererMode.ISOLATION -> drawCorners(colors)

        BackgroundRendererMode.TITANIUM -> {
            drawCorners(colors)
            drawRect(Color.Black.copy(alpha = 0.42f))
            // Light crest sweeping across the sand
            val crest = Path()
            val steps = 24
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val y = size.height * (0.52f - 0.24f * sin(t * 2.6f + 0.4f))
                if (i == 0) crest.moveTo(0f, y) else crest.lineTo(size.width * t, y)
            }
            drawPath(
                crest,
                Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.1f)),
                ),
                style = Stroke(width = size.height * 0.05f),
            )
        }

        BackgroundRendererMode.MESH -> {
            drawRect(average(colors))
            drawBlob(colors[0], 0.22f, 0.26f, 0.62f)
            drawBlob(colors[1], 0.80f, 0.22f, 0.58f)
            drawBlob(colors[2], 0.26f, 0.82f, 0.60f)
            drawBlob(colors[3], 0.78f, 0.76f, 0.62f)
            drawRect(
                Brush.radialGradient(
                    0.45f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.45f),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = hypot(size.width, size.height) * 0.6f,
                ),
            )
        }

        BackgroundRendererMode.LINEAR -> drawRect(
            Brush.linearGradient(
                listOf(colors[0], colors[1], colors[3], colors[2]),
                start = Offset(size.width * 0.15f, 0f),
                end = Offset(size.width * 0.85f, size.height),
            ),
        )

        BackgroundRendererMode.HALO -> drawRect(
            Brush.radialGradient(
                sorted,
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = maxOf(size.width, size.height) * 0.72f,
            ),
        )

        BackgroundRendererMode.PRISM -> {
            drawRect(
                Brush.sweepGradient(
                    listOf(colors[0], colors[1], colors[3], colors[2], colors[0]),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                ),
            )
            drawBlob(average(colors), 0.5f, 0.5f, 0.28f)
        }

        BackgroundRendererMode.AURORA -> {
            drawRect(deep)
            val bands = listOf(sorted[2] to 0.70f, sorted[1] to 0.50f, sorted[0] to 0.30f)
            bands.forEachIndexed { i, (color, level) ->
                val path = waveBelow(level, 0.07f, 1.1f, i * 1.9f)
                drawPath(
                    path,
                    Brush.verticalGradient(
                        0f to color.copy(alpha = 0f),
                        1f to color.copy(alpha = 0.9f),
                        startY = size.height * (level - 0.42f),
                        endY = size.height * (level + 0.04f),
                    ),
                )
                // Curtains only glow upward from their lower edge: repaint the sky below it
                drawPath(waveBelow(level + 0.09f, 0.07f, 1.1f, i * 1.9f), deep.copy(alpha = 0.92f))
            }
        }

        BackgroundRendererMode.SILK -> drawRect(
            Brush.linearGradient(
                listOf(colors[2], colors[0], colors[3], colors[1], colors[3], colors[0], colors[2]),
                start = Offset(0f, size.height),
                end = Offset(size.width, 0f),
            ),
        )

        BackgroundRendererMode.LIQUID -> {
            drawRect(colors[0])
            drawBlob(colors[1], 0.75f, 0.20f, 0.45f)
            drawBlob(colors[2], 0.20f, 0.60f, 0.42f)
            drawBlob(colors[3], 0.62f, 0.85f, 0.46f)
            drawBlob(colors[1], 0.05f, 0.05f, 0.30f, alpha = 0.8f)
            drawBlob(colors[0], 0.48f, 0.48f, 0.22f, alpha = 0.9f)
        }

        BackgroundRendererMode.ORBS -> {
            drawRect(deep)
            val orbs = listOf(
                Triple(0.24f, 0.34f, 0.26f),
                Triple(0.70f, 0.24f, 0.20f),
                Triple(0.56f, 0.72f, 0.30f),
                Triple(0.14f, 0.82f, 0.16f),
                Triple(0.90f, 0.66f, 0.17f),
            )
            orbs.forEachIndexed { i, (cx, cy, r) ->
                val color = lerp(sorted[i % 4], Color.White, 0.12f)
                val center = Offset(size.width * cx, size.height * cy)
                val radius = size.height * r
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to color.copy(alpha = 0.62f),
                        0.78f to color.copy(alpha = 0.55f),
                        1f to color.copy(alpha = 0f),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
        }

        BackgroundRendererMode.NEBULA -> {
            drawRect(lerp(sorted[3], Color.Black, 0.5f))
            drawBlob(sorted[2], 0.25f, 0.70f, 0.50f, alpha = 0.8f)
            drawBlob(sorted[1], 0.72f, 0.35f, 0.46f, alpha = 0.75f)
            drawBlob(sorted[0], 0.50f, 0.52f, 0.26f, alpha = 0.7f)
            val stars = listOf(
                0.12f to 0.20f, 0.33f to 0.12f, 0.58f to 0.18f, 0.86f to 0.14f, 0.92f to 0.55f,
                0.08f to 0.52f, 0.44f to 0.86f, 0.78f to 0.84f, 0.20f to 0.90f,
            )
            stars.forEach { (x, y) ->
                drawCircle(
                    Color.White.copy(alpha = 0.75f),
                    radius = size.height * 0.014f,
                    center = Offset(size.width * x, size.height * y),
                )
            }
        }

        BackgroundRendererMode.TIDES -> {
            drawRect(colors[0])
            drawPath(waveBelow(0.28f, 0.05f, 1.0f, 0.4f), colors[1])
            drawPath(waveBelow(0.52f, 0.05f, 1.3f, 2.2f), colors[3])
            drawPath(waveBelow(0.76f, 0.04f, 0.9f, 4.0f), colors[2])
        }
    }
}

/** 4-corner preview of a palette. Clip it with whatever shape the caller needs. */
fun Modifier.paletteCorners(palette: PaletteColors): Modifier = drawWithCache {
    val colors = palette.asColors()
    onDrawBehind { drawCorners(colors) }
}

/** Preview of how [mode] lays out [palette]. Clip it: some styles draw past their bounds. */
@Composable
fun GradientStyleThumbnail(
    mode: BackgroundRendererMode,
    palette: PaletteColors,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.drawWithCache {
            val colors = palette.asColors()
            onDrawBehind { drawStyle(mode, colors) }
        },
    )
}
