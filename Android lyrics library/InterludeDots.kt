// SPDX-License-Identifier: AGPL-3.0-only
package com.app.lyrics

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin

private val lighting = CubicBezierEasing(0.56f, 0.01f, 0.45f, 1f)
private val enterFade = CubicBezierEasing(0.59f, 0.02f, 0.07f, 1f)
private val exitOne = CubicBezierEasing(0.14f, 0.06f, 0.25f, 1f)
private val exitTwo = CubicBezierEasing(0.29f, 0.03f, 1f, 0.38f)
private val exitFade = CubicBezierEasing(0.43f, 0.08f, 0.83f, 0.31f)
private fun fraction(value: Double) = value.toFloat().coerceIn(0f, 1f)

@Composable
internal fun InterludeDots(gap: Interlude, position: State<Long>, modifier: Modifier = Modifier) {
    Canvas(modifier.width(43.2.dp).height(35.2.dp)) {
        val hold = if (gap.anchor < 0) 0.0 else 500.0
        val body = (gap.endMs - gap.startMs).toDouble() - hold - 1000.0
        val elapsed = (position.value - gap.startMs).toDouble()
        if (body < 910.0 || elapsed < hold || position.value >= gap.endMs) return@Canvas
        val internal = elapsed - hold
        val exiting = internal >= body
        val exitTime = (internal - body).coerceAtLeast(0.0)
        val containerAlpha = enterFade.transform(fraction(internal / 180.0)) *
            if (exiting) 1f - exitFade.transform(fraction((exitTime - 750.0) / 250.0)) else 1f
        val fallback = body < 3000.0
        val period = body / maxOf(1.0, floor(body / 4000.0))
        val t = (internal % period) / period
        val angle = 4.0 * PI * t
        val s = sin(angle)
        val c = cos(angle)
        val breathe = t - 0.084 * s + 0.008 * (1.0 - c) + 0.0046 * s * (c - s)
        val zoom = when {
            exiting && exitTime < 750.0 -> 1f + exitOne.transform(fraction(exitTime / 750.0)) * 0.25f
            exiting -> 1.25f - exitTwo.transform(fraction((exitTime - 750.0) / 250.0)) * 0.85f
            fallback -> 1f
            breathe <= 0.5 -> (1.0 + breathe / 0.5 * 0.25).toFloat()
            else -> (1.25 - (breathe - 0.5) / 0.5 * 0.25).toFloat()
        }
        val segment = round((body + 750.0) / 3.0)
        val thirdDuration = body - segment * 2.0
        val thirdTarget = if (fallback) 1f else (thirdDuration / segment).toFloat()
        scale(zoom) {
            repeat(3) { index ->
                val duration = if (index == 2) thirdDuration else segment
                val target = if (index == 2) thirdTarget else 1f
                val light = when {
                    fallback -> 1f
                    exiting && index < 2 -> 1f
                    exiting -> thirdTarget + (1f - thirdTarget) * fraction(exitTime / 750.0)
                    else -> lighting.transform(fraction((internal - index * segment) / duration)) * target
                }
                val enter = fraction((internal - index * 80.0) / 750.0)
                val opacity = containerAlpha * enter * enter * (0.2f + 0.7f * light.coerceIn(0f, 1f))
                drawCircle(Color.White.copy(alpha = opacity.coerceIn(0f, 1f)), 4.8.dp.toPx(),
                    Offset(4.8.dp.toPx() + index * 15.36.dp.toPx(), size.height / 2f))
            }
        }
    }
}
