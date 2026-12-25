package com.agon.app.replay.engine

import android.graphics.Path
import com.agon.app.replay.data.Replay
import com.agon.app.replay.data.count
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Port of `src/engine/scenes/opening.ts`. */

// The title is a live record sleeve, not a curtain on top of the film.
private fun titleSleeve(p: Frame, t: Float) {
    val c = p.c
    val w = p.w
    val h = p.h
    val time = t + p.idle
    val exit = inside(seg(t, 0.86f, 1.55f))
    // Re-compose the entire sleeve for square and phone displays. The title
    // and the photograph have separate anchors, so the face stays unobscured.
    val ratio = w / h
    val compact = ratio < 1.08f
    val square = step(ratio, 0.59f, 1.033f)
    val head = if (compact) mix(min(w * 1.07f, h * 0.601f), h * 0.745f, square)
    else min(w * 0.812f, max(1.124f * h, min(w * 0.562f, h * 1.238f)))
    val x = if (compact) mix(w * 0.53f - head * 0.5f, w * 0.343f, square)
    else max(w * 0.443f, w * 0.77f - head * 0.49f)
    val y = if (compact) max(h - head * 0.943f, h * 0.44f)
    else max(h * 0.044f - max(0f, head - h * 1.165f) * 0.32f, h - head * 0.958f)
    val drift = sin(time * 1.08f)
    val nod = 0.011f * drift + 0.04f * sin(t * TAU * 2f) * exp(-t * 1.5f)
    val impact = 1f + 0.031f * sin(min(1f, t / 0.63f) * PIf)
    val copyW = if (compact) w * mix(0.824f, 0.65f, square) else min(w * 0.446f, h * 1.095f)
    val copyX = if (compact) w * mix(0.088f, 0.067f, square) else w * 0.071f
    val copyY = h * (if (compact) 0.259f else 0.497f)
    val textH = if (compact) min(h * 0.349f, w * 0.682f)
    else min(h * 0.6f, copyW * 0.717f + max(0f, 1.62f - ratio) * h * 0.09f)
    val left = copyX + copyW * 0.5f
    val photoExit = exit * head * 1.13f
    // Halftone patch and loose paper-white loops behind the cut-out.
    p.at(x + photoExit, y, nod, head / 1000f, head / 1000f) {
        c.save()
        val clip = Path()
        clip.addCircle(791f, 585f, 523f, Path.Direction.CW)
        c.clipPath(clip)
        for (j in 0 until 62) {
            for (i in 0 until 38) {
                val xx = 630f + i * 13f
                val yy = 135f + j * 13f
                val r = clamp((xx + yy - 1020f) / 645f) * 4.1f
                if (r > 1f) p.circle(xx, yy, r, hex("#20180875"))
            }
        }
        c.restore()
        p.burst(519f, 500f, 488f, hex("#ffe36c"), 0.015f * sin(time * 0.55f), 17, 0.72f)
        val line = ArrayList<FloatArray>(150)
        for (i in 0 until 150) {
            val a = (TAU * i) / 137f + 0.16f
            line.add(
                floatArrayOf(
                    536f + 507f * cos(a) - 69f * sin(a),
                    479f + 420f * sin(a) + 6f * sin(a * 3f),
                ),
            )
        }
        p.stroke(line, 11f, WHITE, 1f, 230)
        p.image("listener", 0f, 0f, 1000f)
        // Little hand-inked sound rays are pinned to the ear cup.
        p.marks(623f, 292f, (88f + 5f * sin(time * 3f)) * (1f + 0.06f * p.beat), WHITE, 0.96f + 0.035f * drift)
        p.star(802f, 520f, 58f + 3f * drift, WHITE, 0.1f + 0.07f * drift)
        p.star(857f, 456f, 24f, WHITE, -0.05f)
        val loops = ArrayList<FloatArray>(210)
        for (i in 0 until 210) {
            val a = i / 209f
            val u = a * TAU * 1.85f
            val bend = 0.035f * sin(time * 1.1f)
            loops.add(
                floatArrayOf(
                    625f + a * 540f - 94f * sin(u),
                    797f - 410f * a + 101f * cos(u + bend) + 17f * drift,
                ),
            )
        }
        p.stroke(loops, 12f, GOLD, 1f, 22)
    }
    p.at(left - exit * w * 0.75f, copyY + exit * h * 0.19f, -0.038f - 0.13f * exit, impact, impact) {
        val a = -copyW / 2f
        val b = -textH * 0.5f
        val upper = b - textH * 0.112f
        val tagSize = clamp(copyW * (if (ratio < 0.76f) 0.041f else 0.034f), 20f, 38f)
        val tagX = if (ratio > 0.73f) a + copyW * 0.019f else -tagSize * 6.63f
        p.waveBars(tagX, upper, tagSize * 2.08f, tagSize * 1.49f, INK, 14, time)
        p.label(
            "YOUR YEAR IN MUSIC",
            tagX + tagSize * 2.52f,
            upper + tagSize * 0.025f,
            tagSize * 0.89f,
            INK,
            Align.LEFT,
            Face.NORMAL,
            0.122f,
        )
        val punch = sin(PIf * seg(t, 0.06f, 0.43f)) * 0.042f
        p.camera(0f, b + textH * 0.26f, 1f + punch, 0f) {
            p.fit("Replay", a, b, copyW, textH * 0.467f, INK, Face.BOLD, Align.LEFT, true, -0.02f)
        }
        val yearX = a + copyW * 0.049f
        val yearTop = b + textH * 0.518f
        p.camera(0f, b + textH * 0.73f, 1f + 0.068f * sin(seg(t, 0.39f, 0.81f) * PIf), -0.012f) {
            p.fit(Replay.stats.year, yearX, yearTop, copyW * 0.866f, textH * 0.434f, INK, Face.BOLD, Align.LEFT, true, -0.034f)
            val lineY = yearTop + textH * 0.493f
            val length = copyW * 0.9f
            val pts = ArrayList<FloatArray>(115)
            for (i in 0 until 115) {
                val f = i / 114f
                pts.add(
                    floatArrayOf(
                        yearX - copyW * 0.026f + f * length,
                        lineY + textH * (0.089f - 0.045f * f - 0.077f * sin(2.55f * f)),
                    ),
                )
            }
            p.stroke(pts, textH * 0.041f, WHITE, 1f, 11)
            p.underline(yearX + length * 0.14f, lineY + textH * 0.081f, length * 0.69f, WHITE, 1f, textH * 0.019f)
        }
        p.star(a + copyW * 0.96f, b - textH * 0.028f, textH * (0.099f + 0.007f * drift), INK, 0.18f + 0.06f * drift, 0.86f)
        p.star(a + copyW * 1.021f, b - textH * 0.107f, textH * 0.042f, INK, 0.2f)
    }
    if (!compact) {
        val starX = w * mix(0.521f, 0.544f, step(ratio, 1.42f, 1.94f))
        val sparkY = h * mix(0.737f, 0.69f, step(ratio, 1.16f, 1.88f))
        p.star(starX - exit * w * 0.59f, sparkY, h * (0.051f + 0.004f * drift), INK, -0.17f)
        p.star(starX + w * 0.022f - exit * w * 0.52f, sparkY - h * 0.074f, h * 0.023f, INK, -0.12f)
        p.marks(w * 0.058f - exit * w * 0.8f, h * 0.662f, h * 0.065f, WHITE, -1.87f + 0.08f * drift)
    } else {
        val starX = w * mix(0.108f, 0.22f, square)
        val starY = h * mix(0.526f, 0.681f, step(ratio, 0.62f, 0.95f))
        p.star(starX - exit * w * 0.45f, starY, w * 0.058f, INK, -0.1f)
        p.star(starX - w * 0.064f - exit * w * 0.45f, starY + h * 0.043f, w * 0.023f, INK)
    }
}

// Unlike the original y-up projection, rows are sampled in screen order. The
// first pair is also explicitly ABOVE the second on a portrait (20 over 26).
private val DIGIT_MAP: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("11111", "00001", "00001", "11111", "10000", "10000", "11111"),
    '3' to listOf("11111", "00001", "00001", "01110", "00001", "00001", "11111"),
    '4' to listOf("10001", "10001", "10001", "11111", "00001", "00001", "00001"),
    '5' to listOf("11111", "10000", "10000", "11111", "00001", "00001", "11111"),
    '6' to listOf("01111", "10000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00001", "11110"),
)

private class MosaicTile(
    val digit: Int,
    val r: Int,
    val col: Int,
    val theta: Float,
    val z: Float,
    val phase: Float,
    val spin: Float,
)

private val tiles: List<MosaicTile> by lazy {
    val rand = rng(2026)
    val out = ArrayList<MosaicTile>()
    Replay.stats.year.forEachIndexed { digit, char ->
        val rows = DIGIT_MAP[char] ?: DIGIT_MAP['0']!!
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { col, v ->
                if (v == '1') {
                    out.add(MosaicTile(digit, r, col, rand() * TAU, rand(), rand(), rand() * 3f - 1.5f))
                }
            }
        }
    }
    out
}

fun opening(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val stats = Replay.stats
    p.wash(hex("#ffbf06"), hex("#ffda32"), 0.43f + 0.09f * sin((u + p.idle) * 0.6f), 0.27f, 1f)
    if (u < 1.56f) titleSleeve(p, u)
    if (u < 0.86f) return
    val wideTile = min(h * 0.081f, w * 0.036f)
    val size = if (wide) wideTile else min(w * 0.076f, h * 0.046f)
    val gx = (w - (if (wide) 23.5f else 11.25f) * size) / 2f
    val gy = h * 0.503f - (if (wide) 3.5f else 7.65f) * size
    val pivotX = if (wide) w * 0.777f else w * 0.5f
    val pivotY = if (wide) h * 0.43f else h * 0.64f
    val open = step(u, 0.86f, 1.58f)
    val tilesIn = step(u, 1.55f, 2.47f)
    val wordWidth = if (wide) size * 23.5f else size * 11.25f
    if (open > 0.8f) {
        val top = gy * 0.485f
        val bot = h - gy * 0.48f
        p.rise(
            "Every day you pressed play",
            w * 0.5f,
            top - h * 0.037f,
            min(w * 0.87f, wordWidth),
            min(h * 0.071f, w * 0.056f),
            INK,
            u - 1.77f,
            Face.HEADLINE,
            Align.CENTER,
        )
        val a = elastic(u - 2.12f)
        p.alpha(a) {
            val days = (stats.days * outQuart(seg(u, 2.24f, 3.55f))).roundToInt()
            p.label(
                "$days / ${stats.daysInYear} days",
                w * 0.5f,
                bot + 26f * (1f - a),
                min(w * 0.055f, h * 0.055f),
                INK,
                Align.CENTER,
                Face.HEADLINE,
            )
            val gap = min(w * 0.206f, h * 0.21f)
            for (side in intArrayOf(-1, 1)) {
                p.waveBars(w * 0.5f + (if (side < 0) -gap - 118f else gap), bot, 118f, 53f, INK, 21)
            }
        }
    }
    for (k in tiles.indices) {
        val q = tiles[k]
        val targetX = gx + ((if (wide) q.digit else q.digit % 2) * 6.25f + q.col + 0.5f) * size
        val targetY = gy + ((if (wide) 0f else (q.digit / 2) * 8.3f) + q.r + 0.5f) * size
        val a = q.theta + u * 1.68f
        val burst = outQuart(seg(u, 0.86f + q.phase * 0.31f, 1.78f))
        if (burst == 0f) continue
        val flyX = mix(pivotX, w * 0.5f, open) + cos(a) * w * (0.19f + 0.32f * q.z) * burst
        val flyY = mix(pivotY, h * 0.5f, open) + sin(a) * h * (0.18f + 0.27f * q.z) * burst
        val local = u - (1.32f + q.digit * 0.159f + q.phase * 0.21f)
        val lock = elastic(local, 10.3f, 0.79f)
        val jolt = sin(12f * local) * exp(-5f * local) * clamp(local * 3f) * 0.07f
        val waveK = step(u, 3.2f, 3.8f) *
            exp(-((u - 3.57f - (targetX / w) * 0.85f) / 0.146f) * ((u - 3.57f - (targetX / w) * 0.85f) / 0.146f))
        val x = mix(flyX, targetX, lock)
        val y = mix(flyY, targetY, lock) - waveK * size * 0.135f
        val scale = (0.97f + jolt + 0.065f * waveK) * burst * mix(0.6f + q.z, 1f, lock)
        val pitch = cos((1f - lock) * q.spin * 4f)
        p.at(x, y, (1f - lock) * (q.spin + u) + waveK * 0.035f, scale, scale) {
            val side = size * 0.998f
            p.rect(-side * 0.5f, -side * 0.49f, side, side * 1.038f, INK, size * 0.025f)
            p.sleeve(p.cover(k + q.digit + q.col), 0f, 0f, side * 0.895f, 0f, pitch)
            p.rect(
                -side * 0.46f, -side * 0.46f, side * 0.92f, side * 0.92f,
                rgba(9, 8, 7, 0.27f * tilesIn),
            )
            p.glint(
                -side / 2f, -side / 2f, side, side,
                seg(u, 2.6f + (targetX / w) * 0.59f, 2.89f + (targetX / w) * 0.59f),
            )
        }
    }
    val rip = seg(u, 3.53f, 4.32f)
    if (rip > 0f && rip < 1f) {
        p.alpha(0.6f * (1f - rip)) {
            p.oval(
                w * 0.5f, h - gy * 0.48f,
                144f + outQuart(rip) * 165f, 35f + rip * 73f, -0.07f, WHITE, 7f * (1f - rip),
            )
        }
    }
}

fun minutes(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val t = p.t
    val beat = p.beat
    val stats = Replay.stats
    val cx = w / 2f
    val cy = h * 0.49f
    val r = min(w * (if (wide) 0.26f else 0.414f), h * (if (wide) 0.407f else 0.287f))
    p.wash(hex("#0c0a09"), hex("#30251c"), 0.5f + 0.1f * sin(t), 0.53f, 0.78f)
    for (j in 0 until 16) {
        p.oval(
            cx, cy, r * (1.1f + j * 0.035f), r * (1.1f + j * 0.035f), 0f,
            if (j % 4 != 0) hex("#fff5d910") else hex("#ffce2142"), 1.6f,
        )
    }
    val ringIn = outQuart(seg(u, -0.22f, 1.46f))
    val number = stats.minutes * (1f - Math.pow((1f - seg(u, 0.15f, 3.45f)).toDouble(), 2.4).toFloat())
    p.camera(cx, cy, 1.19f - 0.19f * ringIn + 0.009f * beat, 0f) {
        for (ring in 0 until 2) {
            val outer = ring == 0
            val n = if (outer) 56 else 40
            val radius0 = r * (if (outer) 1f else 0.788f)
            for (i in 0 until n) {
                val arc = (i.toFloat() / n) * TAU
                val a = arc + (if (outer) 1f else -1f) * (0.3f * u + (1f - ringIn) * 0.83f) - PIf * 0.5f
                val lock = elastic(u - (i.toFloat() / n) * 0.77f - ring * 0.26f + 0.14f, 9f, 0.76f)
                val fall = step(
                    u,
                    (if (outer) 1.67f else 0.53f) + (i.toFloat() / n) * 1.14f,
                    (if (outer) 2.1f else 0.96f) + (i.toFloat() / n) * 1.14f,
                )
                val radius = radius0 *
                    (0.76f + 0.24f * lock + 0.055f * fall + 0.02f * sin((i.toFloat() / n) * TAU * 3f - u * 3f))
                val x = cx + cos(a) * radius
                val y = cy + sin(a) * radius * (0.91f + 0.09f * ringIn)
                val s = r * (if (outer) 0.181f else 0.174f) * (0.64f + 0.36f * lock)
                p.sleeve(
                    p.cover(i + ring * 3), x, y, s,
                    a + 1.57f + fall * 0.54f + (1f - lock) * 1.4f,
                    0.43f + 0.57f * fall, true,
                )
                if (absf(sin(a)) < 0.022f) p.star(x, y, 14f, WHITE)
            }
        }
        p.fit(count(number), cx, cy - r * 0.221f, r * 1.3f, r * 0.31f, GOLD, Face.BOLD, Align.CENTER)
        p.rise("minutes", cx, cy + r * 0.101f, r * 0.92f, r * 0.205f, WHITE, u - 0.36f, Face.SERIF, Align.CENTER)
        p.waveBars(cx - r * 0.255f, cy - r * 0.37f, r * 0.51f, r * 0.143f, GOLD, 27)
        p.underline(cx - r * 0.32f, cy + r * 0.372f, r * 0.66f, GOLD, seg(u, 3.23f, 3.65f), 6f)
    }
    if (!wide) {
        p.rise(stats.minutesHeadline, cx, h * 0.081f, w * 0.82f, 74f, WHITE, u + 0.15f, Face.HEADLINE, Align.CENTER)
        p.rise(
            "${stats.minutesFooterShort} ${stats.minutesFooterTail}",
            cx, h * 0.847f, w * 0.85f, 73f, GOLD, u - 2.63f, Face.HEADLINE, Align.CENTER,
        )
    } else {
        val width = min(cx - r * 1.12f, w * 0.23f)
        val x = max(width * 0.18f, 25f)
        val words = stats.minutesHeadline.split(" ")
        val lines = listOf(
            words.take(2).joinToString(" "),
            words.drop(2).joinToString(" "),
        )
        val rowH = min(70f, width * 0.202f)
        for (i in lines.indices) {
            p.rise(lines[i], x, h * 0.166f + i * rowH, width * 0.92f, 62f, WHITE, u - 0.06f - i * 0.16f, Face.HEADLINE)
        }
        p.rise(stats.minutesFooterShort, w - x, h * 0.807f - rowH * 1.18f, width * 0.99f, 70f, GOLD, u - 2.74f, Face.HEADLINE, Align.RIGHT)
        p.rise(stats.minutesFooterTail, w - x, h * 0.814f, width * 0.98f, 54f, PAPER, u - 2.98f, Face.MEDIUM, Align.RIGHT)
        p.star(w - x * 1.55f, h * 0.19f, 48f + beat * 7f, GOLD, t * 0.3f)
        p.star(x * 1.6f, h * 0.778f, 42f + beat * 8f, WHITE, -t * 0.22f)
    }
}
