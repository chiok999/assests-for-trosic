package com.agon.app.replay.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Direct port of `src/engine/math.ts` from the BitChord Replay 2026 reference.
 * Absolute time only: the same choreography runs forward, backward or to a still.
 */
const val TAU: Float = (2.0 * Math.PI).toFloat()
const val PIf: Float = Math.PI.toFloat()

fun clamp(n: Float, min: Float = 0f, max: Float = 1f): Float = if (n < min) min else if (n > max) max else n

fun mix(x: Float, y: Float, f: Float): Float = x + (y - x) * f

fun frac(v: Float): Float = v - floor(v)

fun seg(t: Float, start: Float, end: Float): Float = clamp((t - start) / (end - start))

fun ease(x: Float): Float {
    val a = clamp(x)
    return a * a * (3f - 2f * a)
}

fun step(t: Float, a: Float, b: Float): Float = ease(seg(t, a, b))

fun outQuart(x: Float): Float = 1f - (1f - clamp(x)).pow(4)

fun inside(x: Float): Float = clamp(x).pow(3)

/** Analytic spring, identical to the reference `elastic()`. */
fun elastic(t: Float, w: Float = 15f, z: Float = 0.76f): Float {
    if (t <= 0f) return 0f
    if (z >= 1f) return 1f - exp(-t * w) * (1f + w * t)
    val d = w * sqrt(1f - z * z)
    return 1f - exp(-z * w * t) * (cos(d * t) + ((z * w) / d) * sin(d * t))
}

/** Seeded mulberry32, same stream as the reference so layouts match frame for frame. */
fun rng(seed: Int): () -> Float {
    var a = seed
    return {
        a = a + 0x6d2b79f5
        var b = (a xor (a ushr 15)) * (a or 1)
        b = ((b + ((b xor (b ushr 7)) * (61 or b))) xor b)
        (((b xor (b ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0).toFloat()
    }
}

fun wave(t: Float): Float = exp(-frac(t * 2f) * 6f)

/** Mix two packed ARGB colours, ignoring alpha exactly like the reference hex blend. */
fun blend(a: Int, b: Int, p: Float): Int {
    val f = clamp(p)
    val r = mix(((a shr 16) and 255).toFloat(), ((b shr 16) and 255).toFloat(), f)
    val g = mix(((a shr 8) and 255).toFloat(), ((b shr 8) and 255).toFloat(), f)
    val bl = mix((a and 255).toFloat(), (b and 255).toFloat(), f)
    return (0xFF shl 24) or (r.toInt() shl 16) or (g.toInt() shl 8) or bl.toInt()
}

fun hypot(x: Float, y: Float): Float = sqrt(x * x + y * y)

fun absf(x: Float): Float = abs(x)

private val colourCache = HashMap<String, Int>(128)

/** CSS colour strings from the reference (#rgb, #rgba, #rrggbb, #rrggbbaa, rgba()). */
fun hex(value: String): Int = colourCache.getOrPut(value) { parseColour(value) }

private fun parseColour(value: String): Int {
    val s = value.trim()
    if (s.startsWith("rgba(") || s.startsWith("rgb(")) {
        val body = s.substringAfter('(').substringBefore(')')
        val parts = body.split(',').map { it.trim() }
        val r = parts[0].toFloat().toInt()
        val g = parts[1].toFloat().toInt()
        val b = parts[2].toFloat().toInt()
        val a = if (parts.size > 3) (parts[3].toFloat() * 255f).toInt() else 255
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    val body = s.removePrefix("#")
    return when (body.length) {
        3 -> {
            val r = body[0].digitToInt(16) * 17
            val g = body[1].digitToInt(16) * 17
            val b = body[2].digitToInt(16) * 17
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        4 -> {
            val r = body[0].digitToInt(16) * 17
            val g = body[1].digitToInt(16) * 17
            val b = body[2].digitToInt(16) * 17
            val a = body[3].digitToInt(16) * 17
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        6 -> (0xFF shl 24) or body.toInt(16)
        8 -> {
            val rgb = body.substring(0, 6).toInt(16)
            val a = body.substring(6, 8).toInt(16)
            (a shl 24) or rgb
        }
        else -> 0xFF000000.toInt()
    }
}

/** Packed ARGB from components, with a float alpha, matching CSS `rgba()`. */
fun rgba(r: Int, g: Int, b: Int, a: Float): Int =
    ((clamp(a) * 255f).toInt() shl 24) or ((r and 255) shl 16) or ((g and 255) shl 8) or (b and 255)
