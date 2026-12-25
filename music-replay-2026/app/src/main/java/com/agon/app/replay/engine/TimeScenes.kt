package com.agon.app.replay.engine

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.agon.app.replay.data.Replay
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Port of `src/engine/scenes/time.ts`. */

private class Tower(val x: Int, val z: Int, val seed: Float, val tone: Int)

private val timeRand = rng(1408)

private val towers: List<Tower> = (0 until 121).map { i ->
    Tower(i % 11 - 5, i / 11 - 5, timeRand(), (timeRand() * 5f).toInt())
}.filter { it.x * it.x + it.z * it.z <= 37 }

private val skyStars: List<FloatArray> = (0 until 82).map { floatArrayOf(timeRand(), timeRand(), timeRand()) }

fun biggestDay(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val c = p.c
    val beat = p.beat
    val stats = Replay.stats
    val x = if (wide) w * 0.061f else w * 0.076f
    val cx = if (wide) w * 0.745f else w * 0.5f
    val cy = if (wide) h * 0.697f else h * 0.807f
    val cam = step(u, -0.34f, 2.62f)
    val unit = min(if (wide) w * 0.043f else w * 0.091f, h * (if (wide) 0.113f else 0.059f))
    p.wash(hex("#2228ce"), hex("#546afe"), 0.72f + 0.115f * sin(u), 0.55f, 1f)
    for (s in skyStars) {
        p.circle(s[0] * w, ((s[1] * h - u * (10f + 9f * s[2]) + h) % h + h) % h, s[2] * 2.1f, hex("#fff9"))
    }
    // Depth-sort the 11 x 11 vinyl skyline, then crane toward the high point.
    val theta = 0.35f + cam * 0.51f + u * 0.046f
    val ca = cos(theta)
    val sa = sin(theta)
    val items = towers.map { b ->
        Triple(b, b.x * ca - b.z * sa, b.x * sa + b.z * ca)
    }.sortedBy { it.third }
    val cols = intArrayOf(hex("#9678ff"), hex("#758aff"), hex("#6758ee"), hex("#5951fd"), hex("#a081ee"))
    val iso = 0.405f - 0.084f * cam
    val peakHeight = min(if (wide) 458f else h * 0.259f, unit * 6.9f) * elastic(u - 1.22f, 8f, 0.73f)
    val height = peakHeight * (1f + 0.03f * beat)
    val zoom = 0.84f + 0.16f * cam
    val topY = cy - zoom * height
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    p.camera(cx, cy, zoom, 0f) {
        for ((b, px, pz) in items) {
            val peak = b.x == 0 && b.z == 0
            val progress = elastic(u - 0.064f * hypot(b.x.toFloat(), b.z.toFloat()) - b.seed * 0.22f + 0.48f, 10f, 0.67f)
            val bh = if (peak) height
            else unit * (0.29f + 1.3f * b.seed + 0.125f * sin(u * 5f + b.z + b.x) + 0.16f * beat) * progress
            val sSize = unit * 0.413f
            val tx = cx + unit * px
            val ty = cy + unit * pz * iso
            val col = if (peak) hex("#fff2ca") else cols[b.tone]
            val corners = arrayOf(
                intArrayOf(-1, -1), intArrayOf(1, -1), intArrayOf(1, 1), intArrayOf(-1, 1),
            ).map { (dx, dz) ->
                floatArrayOf(
                    tx + sSize * (dx * ca - dz * sa),
                    ty + sSize * (dx * sa + dz * ca) * iso,
                )
            }
            for (f in 1 until 3) {
                val a = corners[f]
                val d = corners[(f + 1) % 4]
                val path = Path()
                path.moveTo(a[0], a[1])
                path.lineTo(d[0], d[1])
                path.lineTo(d[0], d[1] - bh)
                path.lineTo(a[0], a[1] - bh)
                path.close()
                paint.color = if (peak) (if (f == 1) hex("#ffc42f") else hex("#ffe680"))
                else blend(col, hex("#16128d"), if (f == 1) 0.69f else 0.28f)
                paint.style = Paint.Style.FILL
                c.drawPath(path, paint)
                if (peak) {
                    var j = 18f
                    while (j < bh) {
                        p.line(a[0], a[1] - j, d[0], d[1] - j, hex("#12134739"), 2f)
                        j += 18f
                    }
                }
            }
            val top = Path()
            corners.forEachIndexed { i, pt -> if (i == 0) top.moveTo(pt[0], pt[1] - bh) else top.lineTo(pt[0], pt[1] - bh) }
            top.close()
            paint.color = col
            paint.style = Paint.Style.FILL
            c.drawPath(top, paint)
        }
    }
    if (u > 1.42f) {
        val k = elastic(u - 1.42f)
        p.star(cx, topY - 14f, 37f * k, GOLD, 0.6f * u)
        p.oval(cx, topY, 91f * k, 32f * k, -0.17f, WHITE, 4f, -u, TAU - u - 0.74f)
        p.star(cx + 88f, topY - 34f, k * 16f, WHITE, -u)
    }
    val start = if (wide) h * 0.21f else h * 0.065f
    val ww = if (wide) w * 0.401f else w * 0.838f
    p.rise("Your biggest day", x, start, ww, if (wide) 65f else h * 0.049f, WHITE, u + 0.12f, Face.HEADLINE)
    val dateTop = start + (if (wide) 94f else h * 0.073f)
    val dateH = min(ww * 0.258f, h * (if (wide) 0.196f else 0.123f))
    p.rise(stats.biggestDay, x, dateTop, ww, dateH, GOLD, u - 0.35f, Face.BOLD, Align.LEFT, true)
    val bottom = dateTop + dateH + (if (wide) 68f else h * 0.052f)
    p.underline(x + 7f, dateTop + dateH + 17f, ww * 0.86f, WHITE, seg(u, 0.92f, 1.49f), 11f)
    p.rise(
        "${(stats.biggestDayMinutes * outQuart(seg(u, 1.07f, 2.68f))).roundToInt()} minutes",
        x, bottom, ww * 0.947f, if (wide) 84f else h * 0.065f, WHITE, u - 0.93f, Face.HEADLINE,
    )
    p.rise(
        "Daily average: ${stats.dailyAverageMinutes} minutes",
        x, bottom + min(if (wide) 111f else h * 0.088f, ww * 0.203f),
        ww * 0.94f, if (wide) 39f else h * 0.032f, hex("#f5f2ff"), u - 1.75f, Face.MEDIUM,
    )
}

fun skyClock(p: Frame, u: Float) {
    val c = p.c
    val w = p.w
    val h = p.h
    val wide = p.wide
    val t = p.t
    val beat = p.beat
    val stats = Replay.stats
    val hours = stats.hourHistogram
    val q = seg(u, 0.08f, 3.89f)
    val hour = (stats.peakHour * (0.5f - 0.5f * cos(PIf * q))).roundToInt()
    val warm = step(q, 0.06f, 0.36f) * (1f - step(q, 0.62f, 0.93f))
    val glow = step(q, 0.31f, 0.51f) * (1f - step(q, 0.63f, 0.8f))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(
        0f, 0f, 0f, h,
        intArrayOf(
            blend(blend(hex("#151447"), hex("#e86151"), warm), hex("#1a52eb"), glow),
            blend(blend(hex("#383189"), hex("#ff9474"), warm), hex("#7f9cf5"), glow),
            blend(hex("#da678e"), hex("#ffe486"), warm),
            hex("#f8af5b"),
        ),
        floatArrayOf(0f, 0.57f, 0.91f, 1f),
        Shader.TileMode.CLAMP,
    )
    c.drawRect(0f, 0f, w, h, paint)
    paint.shader = null
    for (s in skyStars) {
        p.alpha((1f - warm) * (0.59f + 0.38f * sin(t * 3f + s[2] * 12f))) {
            p.star(s[0] * w, s[1] * h * 0.86f, s[2] * 5.3f + 1f, WHITE)
        }
    }
    val cx = if (wide) w * 0.71f else w * 0.5f
    val cy = if (wide) h * 0.484f else h * 0.628f
    val r = min(if (wide) w * 0.205f else w * 0.397f, h * (if (wide) 0.37f else 0.261f))
    val sunAngle = TAU * q * 0.77f + PIf * 0.67f
    val sx = cx + r * 1.19f * cos(sunAngle)
    val sy = cy + r * 1.19f * sin(sunAngle)
    p.circle(sx, sy, r * 0.25f, GOLD)
    p.oval(sx, sy, r * 0.31f, r * 0.31f, 0f, hex("#ffdf8b9e"), 3f)
    if (q > 0.73f) p.circle(sx + r * 0.102f, sy - r * 0.077f, r * 0.232f, hex("#211d59"))
    val hills = intArrayOf(hex("#3d3382"), hex("#272359"), hex("#12132f"))
    for (j in 0 until 3) {
        val path = Path()
        path.moveTo(0f, h)
        var i = 0f
        while (i <= w + 12f) {
            val a = (i / w) * TAU + u * (0.17f + j * 0.053f)
            path.lineTo(
                i,
                h * (0.863f + 0.049f * j) + h * (0.042f * sin(a * 1.4f + j * 5f) + 0.016f * cos(3f * a + j)),
            )
            i += 12f
        }
        path.lineTo(w, h)
        path.close()
        paint.color = hills[j]
        c.drawPath(path, paint)
    }
    p.alpha(warm) {
        paint.shader = LinearGradient(
            0f, 0f, if (wide) w * 0.63f else 0f, if (wide) 0f else h * 0.46f,
            intArrayOf(hex("#0c114c95"), hex("#0c114c00")), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
        )
        paint.alpha = (clamp(warm) * 255f).toInt()
        c.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        paint.alpha = 255
    }
    val intro = elastic(u + 0.22f, 7f, 0.87f)
    p.camera(cx, cy, 0.7f + 0.3f * intro, 0f) {
        p.disc(cx, cy, r * 0.86f, t * 0.27f, GOLD)
        p.oval(cx, cy, r * 0.938f, r * 0.938f, 0f, hex("#fff9e980"), 2f)
        for (i in 0 until 96) {
            val a = (i / 96f) * TAU - PIf / 2f
            val sc = if (i % 4 != 0) 1f else 0.98f
            val inner = r * sc * 0.933f
            val outer = r * (if (i % 4 != 0) 0.953f else 0.982f)
            p.line(
                cx + cos(a) * inner, cy + sin(a) * inner,
                cx + cos(a) * outer, cy + sin(a) * outer,
                WHITE, if (i % 4 != 0) 1.4f else 3.7f,
            )
        }
        for (i in 0 until 24) {
            val a = ((i + 0.5f) / 24f) * TAU - PIf / 2f
            val lit = hour == i
            val segments = (hours[i] * 0.38f * clamp((u + 0.17f) * 2f) + 2f * beat).toInt()
            p.at(cx, cy, a, 1f, 1f) {
                for (j in 0 until segments) {
                    p.rect(
                        r * (0.997f + j * 0.024f), -r * 0.05f, r * 0.019f, r * 0.1f,
                        if (lit) GOLD else if (i <= hour) hex("#fff9e9") else hex("#ffffff60"),
                    )
                }
            }
        }
        p.circle(cx, cy, r * 0.64f, hex("#161520"))
        val hand = ((hour + 0.5f) / 24f) * TAU - PIf / 2f
        p.circle(cx + r * 0.884f * cos(hand), cy + r * 0.884f * sin(hand), r * 0.042f, GOLD)
        p.label(
            "${((hour + 11) % 12) + 1} ${if (hour < 12) "AM" else "PM"}",
            cx, cy, r * 0.39f, GOLD, Align.CENTER, Face.BOLD, -0.032f, r * 1.08f,
        )
        if (hour == stats.peakHour) p.label("PEAK HOUR", cx, cy + r * 0.305f, r * 0.084f, WHITE, Align.CENTER, Face.MONO, 0.085f)
        else p.waveBars(cx - r * 0.28f, cy + r * 0.304f, r * 0.56f, r * 0.112f, WHITE, 26)
    }
    val x = if (wide) w * 0.074f else w * 0.5f
    val y = if (wide) h * 0.277f else h * 0.079f
    val width = if (wide) w * 0.376f else w * 0.793f
    val pivot = if (wide) Align.LEFT else Align.CENTER
    val s = step(u, 3.03f, 3.62f)
    if (s < 1f) {
        p.alpha(1f - s) {
            p.rise("Follow", x, y - s * 50f, width, if (wide) 160f else h * 0.109f, WHITE, u + 0.12f, Face.BOLD, pivot)
            p.rise(
                "the sun", x, y + (if (wide) 172f else h * 0.12f) - s * 58f, width,
                if (wide) 168f else h * 0.118f, GOLD, u - 0.04f, Face.SERIF, pivot,
            )
        }
    }
    p.rise("You\u2019re a", x, y, width, if (wide) 129f else h * 0.09f, WHITE, u - 3.34f, Face.HEADLINE, pivot)
    p.rise(
        "night owl", x, y + (if (wide) 153f else h * 0.105f), width,
        if (wide) 205f else h * 0.13f, GOLD, u - 3.47f, Face.SERIF, pivot,
    )
    p.star(if (wide) w * 0.39f else w * 0.86f, y - h * 0.045f, 32f + 8f * beat, WHITE, t * 0.38f)
}

private fun tint(i: Int) = i * 2.37f

// Facets are projected from the visible hemisphere, not a static ball texture.
private fun ball(p: Frame, x: Float, y: Float, r: Float, tone: Int, index: Int, u: Float) {
    val c = p.c
    if (r < 1f) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = RadialGradient(
        x, y, r,
        intArrayOf(blend(tone, hex("#ffffff"), 0.85f), tone, blend(tone, hex("#12021f"), 0.6f)),
        floatArrayOf(0f, 0.39f, 1f),
        Shader.TileMode.CLAMP,
    )
    c.save()
    val clip = Path()
    clip.addCircle(x, y, r, Path.Direction.CW)
    c.drawCircle(x, y, r, paint)
    paint.shader = null
    c.clipPath(clip)
    val lat = if (r >= 170f) 11 else 8
    val lon = lat * 2
    val edges = Path()
    val quad = Path()
    for (i in 0 until lat) {
        val phi = (i.toFloat() / lat - 0.5f) * PIf
        val b = ((i + 1f) / lat - 0.5f) * PIf
        for (j in 0 until lon) {
            val a = (j * TAU) / lon + u * 0.76f + index
            val k = a + TAU / lon
            if (cos((a + k) * 0.5f) < -0.1f) continue
            val light = sin(a * 3f + i * 0.47f + tint(index) + u) * 0.15f + 0.12f * cos(i * 22f + j * 41f)
            val base = max(0f, cos(a - 2f * phi + u * 0.88f) * sin(i * 33f + j * 9f))
            val sparkle = base.pow(8)
            val leftS = sin(a)
            val rightS = sin(k)
            val top = y + r * sin(phi)
            val bottom = y + r * sin(b)
            val dx = r * cos(phi)
            val dx2 = r * cos(b)
            val x0 = x + dx * leftS
            val x1 = x + dx * rightS
            val x2 = x + dx2 * rightS
            val x3 = x + dx2 * leftS
            quad.reset()
            quad.moveTo(x0, top)
            quad.lineTo(x1, top)
            quad.lineTo(x2, bottom)
            quad.lineTo(x3, bottom)
            quad.close()
            paint.color = if (light > 0f) rgba(255, 255, 255, clamp(light + sparkle * 0.87f))
            else rgba(21, 3, 23, -light)
            paint.style = Paint.Style.FILL
            c.drawPath(quad, paint)
            edges.moveTo(x0, top)
            edges.lineTo(x1, top)
            edges.lineTo(x2, bottom)
        }
    }
    paint.style = Paint.Style.STROKE
    paint.color = hex("#1008125e")
    paint.strokeWidth = r * 0.008f
    c.drawPath(edges, paint)
    c.restore()
}

fun genres(p: Frame, u: Float) {
    val w = p.w
    val h = p.h
    val wide = p.wide
    val c = p.c
    val list = Replay.stats.genres
    p.wash(hex("#f9a2c5"), hex("#ffe7df"), 0.38f + 0.13f * sin(u), 0.45f)
    val points = if (wide) arrayOf(
        floatArrayOf(0.5f, 0.54f, 0.137f),
        floatArrayOf(0.765f, 0.624f, 0.115f),
        floatArrayOf(0.225f, 0.654f, 0.104f),
        floatArrayOf(0.916f, 0.327f, 0.074f),
        floatArrayOf(0.084f, 0.358f, 0.069f),
    ) else arrayOf(
        floatArrayOf(0.32f, 0.375f, 0.237f),
        floatArrayOf(0.708f, 0.574f, 0.202f),
        floatArrayOf(0.251f, 0.711f, 0.17f),
        floatArrayOf(0.794f, 0.303f, 0.137f),
        floatArrayOf(0.641f, 0.847f, 0.146f),
    )
    val titleTop = h * 0.068f
    val titleHeight = min(h * (if (wide) 0.109f else 0.081f), w * 0.115f)
    val titleWidth = min(if (wide) w * 0.58f else w * 0.85f, titleHeight * 7.75f)
    val delays = floatArrayOf(0f, 0.29f, 0.52f, 0.77f, 1.02f)
    list.forEachIndexed { i, item ->
        if (i >= points.size) return@forEachIndexed
        val a = points[i][0]
        val b = points[i][1]
        val s = points[i][2]
        val local = u + 0.507f - delays[min(i, delays.size - 1)]
        val k = elastic(local, 7.5f, 0.69f)
        val r = s * min(w, h * (if (wide) 1.96f else 0.622f))
        val sway = exp(-max(0f, local) * 2f) * sin(local * 5f) * 0.6f
        val x = w * a + r * (0.05f * sin(u * 2f + i * 3f) + sway * (if (i % 2 != 0) -1f else 1f))
        val y = mix(-r, b * h, k) + r * 0.036f * cos(u * 3f + i)
        if (local <= 0f) return@forEachIndexed
        c.save()
        val mask = Path()
        mask.fillType = Path.FillType.EVEN_ODD
        mask.addRect(0f, 0f, w, h, Path.Direction.CW)
        mask.addRect(
            w * 0.5f - titleWidth * 0.52f, titleTop - 12f,
            w * 0.5f - titleWidth * 0.52f + titleWidth * 1.04f, titleTop - 12f + titleHeight + 24f,
            Path.Direction.CW,
        )
        c.clipPath(mask)
        p.line(w * a, -1f, x, y, INK, 2f)
        c.restore()
        p.rect(x - r * 0.087f, y - r * 1.057f, r * 0.174f, r * 0.12f, INK)
        ball(p, x, y, r, hex(item.color), i, u)
        val size = max(20f, r * 0.286f)
        p.at(x, y, -0.09f + 0.035f * (i % 3), 1f, 1f) {
            p.rect(-0.9f * r, -size * 0.78f, r * 1.8f, size * 1.15f, INK)
            p.label(item.name, 0f, -size * 0.2f, size, WHITE, Align.CENTER, Face.HEADLINE, -0.023f, r * 1.68f)
            p.rect(-r * 0.47f, size * 0.36f, r * 0.94f, size * 1.15f, WHITE)
            p.label(
                "${(item.pct * outQuart(seg(local, 0.43f, 2.12f))).roundToInt()}%",
                0f, size * 0.95f, size * 1.03f, INK, Align.CENTER, Face.BOLD,
            )
        }
        p.star(
            x - r * 0.633f, y - r * 0.659f,
            r * (0.15f + 0.125f * sin(i * 5f + u * 2.67f).pow(4)), WHITE, 0.18f * u,
        )
        p.star(x + r * 0.82f, y + r * 0.32f, r * 0.128f, WHITE, -0.22f * u)
    }
    p.rise("You have a type", w * 0.5f, titleTop, titleWidth, titleHeight, INK, u - 0.76f, Face.BOLD, Align.CENTER)
}
