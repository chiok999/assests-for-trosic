package com.agon.app.replay.engine

import com.agon.app.replay.data.Replay
import com.agon.app.replay.data.count
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/** Port of `src/engine/scenes/finale.ts`. */

fun months(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val stats = Replay.stats
    p.wash(hex("#620c28"), hex("#bd1548"), 0.42f + 0.12f * sin(u), 0.46f)
    val cols = if (wide) 6 else 3
    val rows = 12 / cols
    val active = clamp(floor((u + 0.04f) / 0.5f), 0f, 11f).toInt()
    val gridWidth = min(w * 0.895f, h * (if (wide) 1.96f else 0.8f))
    val dx = gridWidth / cols
    val dy = h * (if (wide) 0.374f else 0.197f)
    val side = min(dx * 0.83f, dy * 0.691f)
    val end = step(u, 4.92f, 5.42f)
    val focusX = w * 0.5f + sin(1.4f * u) * w * 0.06f * (1f - end)
    p.rise(
        "On repeat", w * 0.5f, h * 0.054f, w * 0.64f, h * (if (wide) 0.096f else 0.069f),
        WHITE, u + 0.12f, Face.HEADLINE, Align.CENTER,
    )
    p.underline(w * 0.42f, h * (if (wide) 0.17f else 0.131f), w * 0.17f, GOLD, seg(u, 0.01f, 0.47f), 8f)
    val base = h * (if (wide) 0.6f else 0.567f) - (dy * (rows - 1)) / 2f - dy * 0.063f
    val gridX = (w - gridWidth) * 0.5f + dx / 2f
    p.camera(focusX, h / 2f, 1.028f - 0.028f * end + 0.34f * (1f - outQuart(seg(u, -0.16f, 0.82f))), 0f) {
        for (i in 0 until 12) {
            val col = i % cols
            val row = i / cols
            val x = gridX + dx * col
            val y = base + row * dy
            val song = stats.songs[stats.onRepeat[i]]
            val arrive = seg(u, i * 0.5f - 0.36f, i * 0.5f + 0.11f)
            val e = elastic(arrive * 0.63f, 9f, 0.85f)
            val a = (i - active) * 0.615f + u * 0.25f
            val highlight = step(u, i * 0.5f - 0.11f, i * 0.5f + 0.03f) *
                (1f - step(u, i * 0.5f + 0.29f, i * 0.5f + 0.49f)) * (1f - end)
            val turn = (1f - arrive) * 0.5f + highlight * 0.053f
            val size = side * (0.78f + e * 0.22f + highlight * 0.052f)
            if (arrive == 0f) {
                p.oval(x, y, side * 0.368f, side * 0.368f, 0f, hex("#ffffff34"), 2f)
                p.oval(x, y, side * 0.428f, side * 0.428f, 0f, hex("#ffffff20"), 2f)
                p.label(stats.months[i], x, y, side * 0.21f, hex("#ffffff98"), Align.CENTER, Face.MONO)
                continue
            }
            p.at(x + (1f - e) * cos(a) * side, y + (1f - e) * sin(a) * side, turn, 1f, 1f) {
                if (highlight > 0f) p.burst(0f, 0f, size * (0.527f + 0.093f * highlight), GOLD, u * 0.71f, 16, 0.8f)
                p.sleeve(song.cover, 0f, 0f, size, 0f, cos((1f - arrive) * 1.55f), true)
                p.rect(
                    -size * 0.518f, -size * 0.492f, size * 0.417f, size * 0.192f,
                    if (highlight > 0.08f) GOLD else WHITE,
                )
                p.label(stats.months[i], -size * 0.303f, -size * 0.395f, size * 0.133f, INK, Align.CENTER, Face.MONO, 0.025f)
            }
            p.alpha(e) {
                p.label(
                    song.title, x, y + side * 0.681f, min(dx * 0.154f, side * 0.19f),
                    if (highlight > 0.25f) GOLD else WHITE, Align.CENTER, Face.HEADLINE, -0.027f, dx * 0.951f,
                )
            }
        }
    }
}

private val finaleRand = rng(202613)
internal val drift: List<FloatArray> = (0 until 50).map {
    floatArrayOf(finaleRand(), finaleRand(), finaleRand())
}

fun totals(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val beat = p.beat
    val stats = Replay.stats
    p.wash(hex("#060607"), hex("#242026"), 0.4f + 0.13f * sin(u), 0.44f)
    for (i in drift.indices) {
        val a = drift[i][0]
        val r = drift[i][1]
        val z = drift[i][2]
        val theta = TAU * a + u * (0.17f + 0.16f * z)
        val rad = 0.521f + 0.13f * r + 0.035f * cos(2f * u + a)
        val x = w * 0.5f + w * rad * cos(theta)
        val y = h * 0.5f + h * rad * sin(theta)
        val s = (25f + z * 113f) * (1f + 0.04f * beat)
        p.alpha(0.42f + 0.58f * r) {
            p.sleeve(p.cover(i), x, y, s, theta + u * z, 0.55f + 0.45f * sin(u + z * 4f))
        }
    }
    val zoom = 1f + (1f - outQuart(seg(u, 0.1f, 2.64f))) * 0.16f
    val colors = intArrayOf(GOLD, WHITE, hex("#ff653c"))
    p.camera(w * 0.5f, h * 0.5f, zoom, 0f) {
        stats.totals.forEachIndexed { i, stat ->
            val start = i * 0.8f - 0.325f
            val k = elastic(u - start + 0.06f, 10f, 0.81f)
            if (k <= 0f) return@forEachIndexed
            val y = h * (0.182f + i * 0.233f)
            val color = colors[i % colors.size]
            val value = stat.value * outQuart(seg(u, start, start + 1.69f))
            p.at(w * 0.5f, y + (1f - k) * 76f, 0f, k, k) {
                if (wide) {
                    p.fit(count(value), -w * 0.037f, 0f, w * 0.354f, h * 0.162f, color, Face.BOLD, Align.RIGHT)
                    val lines = if (stat.label == "days you pressed play") listOf("days you", "pressed play") else listOf(stat.label)
                    lines.forEachIndexed { n, lineText ->
                        p.label(
                            lineText, 0f,
                            (if (lines.size == 1) 0.084f else 0.04f + n * 0.081f) * h,
                            h * 0.082f, WHITE, Align.LEFT, Face.HEADLINE, -0.047f, w * 0.399f,
                        )
                    }
                } else {
                    p.fit(count(value), 0f, 0f, w * 0.765f, h * 0.115f, color, Face.BOLD, Align.CENTER)
                    p.label(
                        stat.label, 0f, h * 0.16f, min(h * 0.046f, w * 0.073f), WHITE,
                        Align.CENTER, Face.HEADLINE, -0.047f, w * 0.812f,
                    )
                }
            }
        }
    }
    p.star(w * 0.843f, h * 0.142f, 46f * elastic(u - 0.56f), GOLD, u * 0.4f)
    p.star(w * 0.116f, h * 0.733f, 52f * elastic(u - 1.6f), hex("#ff6233"), -u * 0.36f)
}

private fun list(
    p: Frame,
    x: Float,
    y: Float,
    width: Float,
    s: Float,
    heading: String,
    items: List<String>,
    u: Float,
) {
    p.label(heading, x, y, s * 0.754f, hex("#625b50"), Align.LEFT, Face.MONO, 0.053f)
    items.forEachIndexed { i, item ->
        val a = elastic(u - 0.74f - i * 0.081f, 12f, 0.81f)
        val top = y + (i + 1) * s * 1.34f
        p.alpha(a) {
            p.label("${i + 1}", x, top, s * 0.9f, hex("#db3921"), Align.LEFT, Face.BOLD)
            p.label(item, x + s * 0.955f, top + (1f - a) * s, s, INK, Align.LEFT, Face.HEADLINE, -0.032f, width - s)
        }
    }
}

private fun details(p: Frame, x: Float, y: Float, w: Float, size: Float, u: Float, rows: Boolean) {
    val stats = Replay.stats
    val data = listOf(
        "Top genre" to stats.topGenre,
        "Peak hour" to stats.peakHourLabel,
        "Biggest day" to stats.biggestDay,
        "Top album" to stats.topAlbum,
    )
    data.forEachIndexed { i, (labelText, value) ->
        val col = if (rows) i % 2 else i
        val row = if (rows) i / 2 else 0
        val px = x + (col * w) / (if (rows) 2 else 4)
        val py = y + row * size * 3.22f
        val a = elastic(u - 1.34f - i * 0.08f)
        p.alpha(a) {
            p.label(labelText, px, py, size * 0.729f, hex("#665c51"), Align.LEFT, Face.MEDIUM)
            p.label(
                value, px, py + size * 1.158f + (1f - a) * 14f, size, INK,
                Align.LEFT, Face.HEADLINE, -0.048f, w * (if (rows) 0.455f else 0.238f),
            )
        }
    }
}

private fun tape(p: Frame, w: Float, h: Float, u: Float) {
    val stats = Replay.stats
    val cam = elastic(u + 0.18f, 7.4f, 0.91f)
    val s = min(w, h)
    val f = clamp(1f - u * 0.83f)
    p.at(w / 2f, h / 2f + s * 0.54f * (1f - cam), -0.085f * f, cam, cam) {
        val sw = w * 0.929f
        val sh = h * 0.924f
        p.rect(-sw * 0.5f + 9f, -sh * 0.5f + 13f, sw, sh, hex("#000a"), 4f)
        p.rect(-sw * 0.5f, -sh * 0.5f, sw, sh, PAPER, 4f)
        p.c.translate(-sw * 0.5f, -sh * 0.5f)
        val left = sw * 0.057f
        val minutesText = count(stats.minutes * outQuart(seg(u, 0.34f, 1.82f)))
        val artistNames = stats.artists.map { it.name }
        val songTitles = stats.songs.map { it.title }
        if (p.wide) {
            val a = sw * 0.464f
            val ww = sw - a - left
            val fs = min(sh * 0.054f, ww * 0.05f)
            p.rise("My ${stats.year}", left, sh * 0.1f, sw * 0.335f, sh * 0.154f, INK, u + 0.12f, Face.BOLD)
            p.rise("in sound", left, sh * 0.277f, sw * 0.301f, sh * 0.161f, hex("#ef4228"), u - 0.07f, Face.SERIF)
            p.fit(minutesText, left, sh * 0.53f, sw * 0.345f, sh * 0.139f, INK, Face.BOLD)
            p.label("minutes listened", left, sh * 0.739f, sh * 0.055f, INK, Align.LEFT, Face.HEADLINE)
            p.waveBars(left, sh * 0.854f, sw * 0.313f, sh * 0.094f, hex("#eb4525"), 62)
            p.line(sw * 0.423f, sh * 0.103f, sw * 0.423f, sh * 0.9f, hex("#332d2466"), 2f)
            list(p, a, sh * 0.124f, ww * 0.5f, fs, "TOP ARTISTS", artistNames, u)
            list(p, a + ww * 0.545f, sh * 0.124f, ww * 0.445f, fs, "TOP SONGS", songTitles, u)
            p.line(a, sh * 0.55f, sw - left, sh * 0.55f, INK, 2f)
            details(p, a, sh * 0.641f, ww, min(ww * 0.05f, sh * 0.049f), u, false)
            p.label(stats.brand, a, sh * 0.863f, sh * 0.051f, INK, Align.LEFT, Face.BOLD)
            p.label(stats.edition, sw - left, sh * 0.86f, sh * 0.03f, INK, Align.RIGHT, Face.MONO)
            p.star(sw * 0.384f, sh * 0.324f, min(43f, sw * 0.024f) * elastic(u - 0.1f), GOLD, u * 0.49f)
        } else {
            val fs = min(sw * 0.044f, sh * 0.03f)
            val half = sw * 0.45f
            p.rise("My ${stats.year}", left, sh * 0.054f, sw * 0.588f, sh * 0.095f, INK, u + 0.02f, Face.BOLD)
            p.rise("in sound", left, sh * 0.151f, sw * 0.52f, sh * 0.085f, hex("#eb4228"), u - 0.07f, Face.SERIF)
            p.disc(sw * 0.812f, sh * 0.15f, min(sw * 0.131f, sh * 0.105f), u * 0.86f, GOLD, stats.topSong.cover)
            p.line(left, sh * 0.263f, sw - left, sh * 0.263f, INK, 3f)
            p.fit(minutesText, left, sh * 0.29f, sw * 0.6f, sh * 0.083f, INK, Face.BOLD)
            p.label("minutes", sw - left, sh * 0.348f, sw * 0.047f, INK, Align.RIGHT, Face.HEADLINE)
            list(p, left, sh * 0.428f, half * 0.98f, fs, "TOP ARTISTS", artistNames, u)
            list(p, left + half * 1.03f, sh * 0.428f, half * 0.934f, fs, "TOP SONGS", songTitles, u)
            p.line(left, sh * 0.645f, sw - left, sh * 0.645f, hex("#453d3166"), 2f)
            details(p, left, sh * 0.681f, sw * 0.915f, min(sw * 0.05f, sh * 0.031f), u, true)
            p.waveBars(left, sh * 0.871f, sw - left * 2f, sh * 0.065f, hex("#eb4525"), 78)
            p.label(stats.brand, left, sh * 0.94f, sw * 0.048f, INK, Align.LEFT, Face.BOLD)
            p.label(stats.edition, sw - left, sh * 0.94f, sw * 0.031f, INK, Align.RIGHT, Face.MONO)
        }
        p.glint(0f, 0f, sw, sh, seg(u, 1.9f, 2.77f))
    }
}

fun finale(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val stats = Replay.stats
    p.wash(INK)
    val s = min(w, h) * 0.123f
    var n = 0
    var i = 0f
    while (i <= w + s) {
        var j = 0f
        while (j <= h + s) {
            if (!(i > s && j > s && i < w - s && j < h - s)) {
                val k = elastic(u + 0.24f - (i / w + j / h) * 0.12f, 8f, 0.86f)
                val key = stats.covers[n % stats.covers.size]
                p.sleeve(key, i + s * 0.035f * sin(u + i), j, s * k * 1.035f, (1f - k) * 1.9f)
                n++
            }
            j += s
        }
        i += s
    }
    tape(p, w, h, u)
    if (u < 3.24f) {
        val confetti = intArrayOf(GOLD, hex("#ff4f2e"), hex("#334df9"), hex("#2fc8a0"))
        for (d in drift) {
            val a = d[0]
            val b = d[1]
            val x = d[2]
            val dt = u - 0.27f - a * 0.4f
            if (dt < 0f) continue
            val xx = w * (0.5f + (a - 0.5f) * dt * 1.8f)
            val yy = h * (0.525f - (b + 0.32f) * dt * 1.45f + dt * dt * 0.7f)
            p.at(xx, yy, x * dt * 10f, 1f, 1f) {
                p.rect(-8f, -4f, 16f, 10f * cos(11f * dt), confetti[(x * 4f).toInt().coerceIn(0, 3)])
            }
        }
    }
}
