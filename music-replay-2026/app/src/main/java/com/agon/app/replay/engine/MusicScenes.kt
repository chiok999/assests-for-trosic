package com.agon.app.replay.engine

import android.graphics.Path
import com.agon.app.replay.data.Replay
import com.agon.app.replay.data.count
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Port of `src/engine/scenes/music.ts`. */

private class Drop(val x: Float, val y: Float, val r: Float, val a: Float, val spd: Float)

private val musicRandom = rng(412)
private val rain: List<Drop> = (0 until 34).map {
    Drop(musicRandom(), musicRandom(), musicRandom(), musicRandom() * TAU, musicRandom())
}

private fun nameLockup(
    p: Frame,
    lines: List<String>,
    t: Float,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    fg: Int,
) {
    lines.forEachIndexed { i, line ->
        p.rise(line, x, y + i * h * 1.12f, w, h, fg, t - i * 0.09f, Face.BOLD, if (p.wide) Align.LEFT else Align.CENTER)
    }
}

/** 'The Night Ferries' becomes two balanced lines, as in the reference. */
private fun splitName(name: String): List<String> {
    val words = name.split(" ")
    if (words.size <= 2) return words
    return listOf(words.dropLast(1).joinToString(" "), words.last())
}

fun artists(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val c = p.c
    val list = Replay.stats.artists
    val turn = clamp(floor(u / 1.5f), 0f, 3f).toInt()
    val local = u - turn * 1.5f + (if (turn == 0) 0.24f * (1f - step(u, 0.34f, 1.08f)) else 0f)
    val a = list[4 - turn]
    val prev = list[min(4, 5 - turn)]
    val s = min(h * (if (wide) 0.7f else 0.426f), w * (if (wide) 0.385f else 0.7f))
    val x = if (wide) w * 0.68f else w * 0.5f
    val y = h * (if (wide) 0.502f else 0.375f)
    p.wash(hex(prev.bg))
    val sweep = outQuart(seg(local, 0f, 0.47f))
    c.save()
    val circle = Path()
    circle.addCircle(x, y, hypot(w, h) * sweep, Path.Direction.CW)
    c.clipPath(circle)
    p.wash(hex(a.bg))
    c.restore()
    p.alpha(0.075f) {
        for (i in 0 until 14) p.oval(x, y, s * (0.75f + 0.042f * i), s * (0.75f + 0.042f * i), 0f, INK, 2f)
    }
    val fg = if (a.rank == 3) WHITE else INK
    val rot = (if (turn % 2 == 0) -0.083f else 0.065f) * step(local, 0f, 0.36f) * (1f - step(local, 1.23f, 1.5f))
    val inK = elastic(local + 0.01f, 12f, 0.79f)
    val exit = inside(seg(local, 1.24f, 1.5f))
    p.disc(x + s * 0.26f, y, s * 0.485f, u * 2f, GOLD)
    p.at(x, y, rot + 0.015f * sin(u * 3f), 1f, 1f) {
        p.at(0f, 0f, -0.15f, 1f, 1f) { p.rect(-s * 0.51f, -s * 0.51f, 1.02f * s, 1.02f * s, INK) }
        val pitch = sin(PIf * 0.5f * seg(local, 0f, 0.25f)) * cos(PIf * 0.5f * exit)
        p.at(0f, 0f, 0f, max(0.012f, pitch), 1f) {
            p.rect(-s * 0.516f, -s * 0.516f, s * 1.032f, s * 1.032f, PAPER)
            p.image(a.key, -s * 0.5f, -s * 0.5f, s)
            p.glint(-s * 0.5f, -s * 0.5f, s, s, seg(local, 0.5f, 0.92f))
        }
    }
    val tx = if (wide) w * 0.066f else w * 0.5f
    val label = if (wide) Align.LEFT else Align.CENTER
    val lineWidth = if (wide) w * 0.39f else w * 0.84f
    val ty = h * (if (wide) 0.305f else 0.667f)
    val th = min(h * (if (wide) 0.149f else 0.081f), s * 0.29f)
    p.label("TOP 5 ARTISTS", tx, h * (if (wide) 0.184f else 0.068f), if (wide) 28f else 34f, fg, label, Face.MONO, 0.145f)
    p.alpha(1f - exit) {
        nameLockup(p, splitName(a.name), local + 0.1f, tx, ty, lineWidth, th, fg)
        p.rise(
            "${count(a.minutes * outQuart(seg(local, 0.04f, 0.64f)))} minutes",
            tx, ty + th * 2.66f, lineWidth, th * 0.36f, fg, local - 0.13f, Face.MEDIUM, label,
        )
    }
    val scale = elastic(local - 0.08f, 17f, 0.58f) * (1f - exit)
    p.at(x + s * 0.415f, y - s * 0.389f, 0.135f, scale, scale) {
        p.burst(0f, 0f, s * 0.201f, fg, 0.15f + u * 0.34f, 20, 0.832f)
        p.label("#${a.rank}", 0f, 0f, s * 0.134f, hex(a.bg), Align.CENTER, Face.BOLD, -0.035f)
    }
    p.marks(x - s * 0.514f, y + s * 0.329f, s * 0.164f * inK, fg, -2.15f)
}

fun mara(p: Frame, u: Float) {
    val c = p.c
    val w = p.w
    val h = p.h
    val wide = p.wide
    val stats = Replay.stats
    val top = stats.topArtist
    p.wash(hex("#ca211d"), hex("#ff5437"), 0.31f, 0.33f)
    val zoom = 1f + (1f - outQuart(seg(u, -0.2f, 1.6f))) * 0.31f + 0.041f * step(u, 1.66f, 5.14f)
    val s = if (wide) max(w * 0.575f, h) else min(w * 1.08f, h * 0.665f)
    val area = if (wide) w * 0.444f else 0f
    val bottom = if (wide) h else h * 0.565f
    val cut = rng(232)
    val points = (0 until 123).map { i ->
        val q = i / 122f
        val v = (cut() - 0.5f) * 25f
        if (wide) floatArrayOf(area + v + (1f - q) * w * 0.078f + 18f * sin(q * 13f), q * h)
        else floatArrayOf(q * w, bottom + v + sin(q * 7f) * 17f)
    }
    for (n in 0 until 2) {
        c.save()
        val path = Path()
        path.moveTo(w, 0f)
        if (wide) path.lineTo(w, h) else path.lineTo(0f, 0f)
        if (wide) for (i in points.indices.reversed()) path.lineTo(points[i][0] - (1 - n) * 11f, points[i][1])
        else for (pt in points) path.lineTo(pt[0], pt[1] + (1 - n) * 10f)
        path.close()
        c.clipPath(path)
        if (n == 0) {
            p.rect(0f, 0f, w, h, PAPER)
        } else {
            p.camera(w * (if (wide) 0.74f else 0.54f), bottom * 0.41f, zoom, 0.013f * sin(u * 0.93f)) {
                p.rect(0f, 0f, w, h, INK)
                p.image(top.key, w - s, -s * 0.045f, s)
                p.rect(0f, 0f, w, h, hex("#ff271013"))
            }
        }
        c.restore()
    }
    val x = if (wide) w * 0.068f else w * 0.071f
    val y = if (wide) h * 0.147f else h * 0.608f
    val tw = w * (if (wide) 0.355f else 0.667f)
    val th = h * (if (wide) 0.176f else 0.085f)
    val names = splitName(top.name)
    p.rise("Your top artist", x, y, tw, h * (if (wide) 0.062f else 0.035f), WHITE, u + 0.02f, Face.MEDIUM)
    p.rise(names.getOrElse(0) { top.name }, x, y + th * 0.6f, tw, th, WHITE, u - 0.135f, Face.BOLD)
    p.rise(names.getOrElse(1) { "" }, x, y + th * 1.7f, tw, th, WHITE, u - 0.285f, Face.BOLD)
    p.underline(x + 14f, y + th * 2.8f, tw * 0.76f, GOLD, seg(u, 0.52f, 1.15f), if (wide) 14f else 10f)
    p.rise(
        "${count(stats.topArtistMinutes * outQuart(seg(u, 0.52f, 2.05f)))} minutes",
        x, y + 3.18f * th, tw * 1.38f, th * 0.35f, WHITE, u - 0.65f, Face.HEADLINE,
    )
    val r = if (wide) min(h * 0.158f, w * 0.092f) else min(w * 0.17f, h * 0.112f)
    val a = elastic(u - 0.4f, 11f, 0.59f)
    p.at(w * (if (wide) 0.518f else 0.776f), h * (if (wide) 0.412f else 0.586f), -0.16f, a, a) {
        p.burst(0f, 0f, r, GOLD, u * 0.22f, 19, 0.83f)
        p.label("#1", 0f, 0f, r * 0.755f, INK, Align.CENTER, Face.BLACK)
    }
    p.star(w * 0.923f, bottom * 0.13f, 46f + 9f * p.beat, WHITE, -0.13f + u * 0.19f)
    p.star(w * 0.883f, bottom * 0.208f, 21f, WHITE, -0.14f)
    p.marks(w * 0.83f, bottom * 0.674f, s * 0.104f, GOLD, 1.64f + 0.08f * sin(u * 3f))
}

private fun mysterySleeve(p: Frame, s: Float, u: Float) {
    p.rect(-s * 0.5f, -s * 0.5f, s, s, hex("#172427"))
    val c = p.c
    c.save()
    c.clipRect(-s * 0.5f, -s * 0.5f, s * 0.5f, s * 0.5f)
    for (z in 0 until 24) {
        p.oval(0f, 0f, s * (0.11f + z * 0.033f), s * (0.23f + z * 0.033f), u * 0.74f, hex("#47dabc"), s * 0.009f)
    }
    p.burst(0f, 0f, s * 0.438f, hex("#54e1bd"), -u * 0.2f, 19, 0.85f)
    p.fit("?", 0f, -s * 0.271f, s * 0.39f, s * 0.568f, INK, Face.BOLD, Align.CENTER, true)
    p.glint(-s * 0.5f, -s * 0.5f, s, s, seg(u, 1.53f, 2.25f))
    c.restore()
}

private fun vinylPair(p: Frame, u: Float, revealed: Boolean) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val t = p.t
    val beat = p.beat
    val coverKey = Replay.stats.topSong.cover
    val s = min(if (wide) w * 0.342f else w * 0.657f, h * (if (wide) 0.658f else 0.46f))
    val x = w * (if (wide) 0.668f else 0.433f)
    val y = h * (if (wide) 0.495f else 0.644f)
    val flip = step(t, 42.42f, 43.1f)
    val turn = cos(flip * PIf)
    val floatY = sin(t * 2.1f) * s * 0.022f
    val arrive = if (revealed) 1f else elastic(u + 0.492f, 8f, 0.72f)
    val pull = if (revealed) 0.24f + 0.17f * step(u, 0.25f, 1.45f) else 0.24f * step(u, 0.735f, 1.87f)
    val rot = -0.13f + 0.055f * sin(t * 1.42f) + flip * 0.13f
    val orbit = elastic(u - 0.62f, 8f, 0.87f)
    val direction = u * 1.15f
    val rings = fun(front: Boolean) {
        if (!revealed || orbit <= 0f) return
        for (j in 0 until 3) {
            val angle = -0.39f + j * 0.283f + 0.09f * cos(direction * 0.85f + j)
            val radius = (0.847f - j * 0.041f) * s * orbit
            val ry = (0.175f + j * 0.072f) * s * orbit
            p.oval(
                x + s * 0.15f, y, radius, ry, angle,
                if (front) hex("#fffbe499") else hex("#faffefb3"),
                if (j == 0) 4.3f else 1.8f,
                if (front) 0f else PIf,
                if (front) PIf else TAU,
            )
            val a = u * (1.64f + j * 0.36f) + j * 1.82f
            if ((sin(a) > 0f) == front) {
                val xx = cos(a) * radius
                val yy = sin(a) * ry
                p.star(
                    x + s * 0.15f + cos(angle) * xx - sin(angle) * yy,
                    y + cos(angle) * yy + sin(angle) * xx,
                    s * 0.057f * (1f + beat * 0.26f), WHITE, 0.33f * a,
                )
            }
        }
    }
    rings(false)
    p.at(x, y + floatY - (1f - arrive) * s * 1.4f, rot + (1f - arrive) * 1.2f, arrive, arrive) {
        p.disc(pull * s, 0f, s * 0.493f, t * 1.83f, hex("#60efcb"), if (revealed) coverKey else null)
        p.at(0f, 0f, 0f, max(0.024f, abs(turn)), 1f) {
            p.rect(-s * 0.482f, -s * 0.471f, s, s, hex("#090a0b61"))
            if (turn < 0f) {
                p.image(coverKey, -s * 0.5f, -s * 0.5f, s)
                p.glint(-s * 0.5f, -s * 0.5f, s, s, seg(u, 0.42f, 1.28f))
            } else {
                mysterySleeve(p, s, u)
            }
        }
    }
    rings(true)
}

fun mystery(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    p.wash(hex("#032d2c"), hex("#106258"), 0.64f, 0.49f)
    for (v in rain) {
        val flight = frac(v.y + (u + 0.11f) * (0.139f + v.spd * 0.18f))
        val fall = if (flight < 0.78f) Math.pow((flight / 0.78f).toDouble(), 1.67).toFloat()
        else 1f - abs(sin((flight - 0.78f) * 29f)) * exp(-(flight - 0.78f) * 10f) * 0.205f
        val x = v.x * w
        val y = fall * (h + 72f) - 122f
        val r = 36f + v.r * 92f
        val safe = if (wide) x < w * 0.5f && y > h * 0.16f && y < h * 0.79f else y > h * 0.07f && y < h * 0.34f
        p.alpha((if (safe) 0.115f else 0.78f) * step(u, -0.3f, 0.64f) * (1f - step(flight, 0.93f, 1f))) {
            p.sleeve(p.cover(v.a.toInt()), x, y, r, v.a + u * (v.r - 0.62f) * 4f, cos(v.spd * u * 4f))
        }
    }
    val x = if (wide) w * 0.072f else w * 0.5f
    val y = h * (if (wide) 0.269f else 0.09f)
    val wid = w * (if (wide) 0.365f else 0.81f)
    val th = h * (if (wide) 0.118f else 0.066f)
    val align = if (wide) Align.LEFT else Align.CENTER
    p.rise("The song", x, y, wid, th, WHITE, u + 0.09f, Face.HEADLINE, align)
    p.rise("you wore", x, y + 1.19f * th, wid, th, WHITE, u - 0.12f, Face.HEADLINE, align)
    p.rise("out?", x, y + 2.36f * th, wid, th * 1.53f, hex("#54e1bd"), u - 0.34f, Face.SERIF, align)
    vinylPair(p, u, false)
    p.marks(w * (if (wide) 0.798f else 0.721f), h * (if (wide) 0.195f else 0.344f), 79f * (1f + p.beat * 0.1f), GOLD, 0.73f)
}

fun glass(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val song = Replay.stats.topSong
    p.wash(hex("#24bfa7"), hex("#a3fbe2"), 0.33f, 0.34f)
    for (i in 0 until 7) {
        val rr = h * (0.48f + 0.052f * i + 0.026f * sin(3f * u))
        p.oval(w * 0.782f, h * 0.501f, rr, rr, 0f, hex("#09504b20"), 2f)
    }
    val x = if (wide) w * 0.068f else w * 0.5f
    val y = h * (if (wide) 0.198f else 0.058f)
    val align = if (wide) Align.LEFT else Align.CENTER
    val tw = w * (if (wide) 0.361f else 0.833f)
    val th = h * (if (wide) 0.146f else 0.081f)
    if (wide) nameLockup(p, splitName(song.title), u + 0.1f, x, y, tw, th, INK)
    else p.rise(song.title, x, y, tw, th, INK, u + 0.11f, Face.BOLD, Align.CENTER)
    val captionY = if (wide) y + th * 2.52f else y + th * 1.37f
    p.rise(song.artist, x, captionY, tw, th * 0.426f, INK, u - 0.22f, Face.MEDIUM, align)
    val ty = if (wide) captionY + th * 0.786f else captionY + th * 0.727f
    p.rise(
        "${(song.plays * outQuart(seg(u, 0.64f, 2.85f))).roundToInt()} plays",
        x, ty, tw * 0.88f, th * 0.86f, INK, u - 0.5f, Face.SERIF, align,
    )
    p.underline(
        if (wide) x else w * 0.32f, ty + th * 0.91f, tw * (if (wide) 0.69f else 0.43f),
        WHITE, seg(u, 1.4f, 2.17f), 10f,
    )
    vinylPair(p, u, true)
}

fun songs(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val stats = Replay.stats
    p.wash(hex("#ede2c9"), hex("#fff9ed"), 0.35f, 0.3f)
    val left = if (wide) w * 0.064f else w * 0.072f
    if (wide) {
        p.rise("Your top", left, h * 0.119f, w * 0.332f, h * 0.126f, INK, u + 0.11f, Face.BOLD)
        p.rise("5 songs", left, h * 0.268f, w * 0.352f, h * 0.169f, hex("#ea432b"), u - 0.014f, Face.SERIF)
        p.disc(left + w * 0.115f, h * 1.022f, min(w * 0.271f, h * 0.55f), u * 0.832f, hex("#f94e31"), stats.topSong.cover)
        p.star(left + w * 0.227f, h * 0.581f, 86f * elastic(u - 0.21f), GOLD, u * 0.4f)
    } else {
        p.rise("Your top 5 songs", left, h * 0.061f, w * 0.855f, h * 0.073f, INK, u + 0.16f, Face.BOLD)
        p.underline(left + w * 0.36f, h * 0.137f, w * 0.459f, hex("#f64825"), seg(u, 0.18f, 0.78f), 10f)
    }
    val start = if (wide) w * 0.458f else left
    val bw = if (wide) w * 0.478f else w - 2f * left
    val row = h * (if (wide) 0.165f else 0.151f)
    val y0 = h * (if (wide) 0.09f else 0.19f)
    val s = min(row * 0.768f, bw * 0.218f)
    stats.songs.forEachIndexed { i, song ->
        val local = u - 0.175f * i - 0.02f
        val a = elastic(local, 10f, 0.79f)
        if (local <= 0f) return@forEachIndexed
        val y = y0 + row * i
        p.alpha(a) {
            p.at(start + bw * (1f - a), y + row * 0.5f, 0f, 1f, 1f) {
                val rnk = bw * 0.074f
                p.label("${i + 1}", 0f, 0f, min(row * 0.342f, bw * 0.06f), INK, Align.LEFT, Face.BOLD)
                p.sleeve(song.cover, rnk + s / 2f, 0f, s, -(1f - a) * 0.7f, 1f, true)
                val x = rnk + s + bw * 0.037f
                val tw = bw - x
                p.label(
                    song.title, x, -s * 0.277f, min(row * 0.323f, bw * 0.069f), INK,
                    Align.LEFT, Face.HEADLINE, -0.025f, tw * 0.7f,
                )
                p.label(
                    song.artist, x, s * 0.085f, min(row * 0.189f, bw * 0.039f), hex("#4c4541"),
                    Align.LEFT, Face.MEDIUM, -0.025f, tw * 0.74f,
                )
                val v = outQuart(seg(local, 0.03f, 1.68f))
                p.label(
                    "${(v * song.plays).roundToInt()}", bw, -s * 0.239f,
                    min(row * 0.294f, bw * 0.061f), INK, Align.RIGHT, Face.BOLD, -0.036f,
                )
                p.label("PLAYS", bw, s * 0.117f, min(row * 0.136f, bw * 0.026f), hex("#63594c"), Align.RIGHT, Face.MONO)
                val width = (tw * song.plays) / stats.topSongPlays
                for (k in 0 until 64) {
                    if (k / 64f > v) break
                    val b = width / 64f
                    val sine = sin(k * 1.2f + i * 4f + p.t * 4f)
                    val high = s * (0.064f + 0.071f * sine * sine)
                    p.rect(x + (width * k) / 64f, s * 0.433f - high * 0.5f, b * 0.704f, high, hex(song.color))
                }
            }
        }
    }
}
