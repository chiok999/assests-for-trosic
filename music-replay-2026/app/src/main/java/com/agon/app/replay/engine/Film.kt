package com.agon.app.replay.engine

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.agon.app.replay.data.Replay
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Port of `src/engine/film.ts` — camera, transitions, travelling glint and texture. */
object Film {

    private val renderers: List<(Frame, Float) -> Unit> = listOf(
        ::opening,
        ::minutes,
        ::biggestDay,
        ::skyClock,
        ::genres,
        ::artists,
        ::mara,
        ::mystery,
        ::glass,
        ::songs,
        ::months,
        ::totals,
        ::finale,
    )

    private val WIDE_PATH = arrayOf(
        floatArrayOf(0.388f, 0.5f), floatArrayOf(0.19f, 0.781f), floatArrayOf(0.746f, 0.289f),
        floatArrayOf(0.69f, 0.16f), floatArrayOf(0.41f, 0.383f), floatArrayOf(0.86f, 0.255f),
        floatArrayOf(0.508f, 0.407f), floatArrayOf(0.795f, 0.209f), floatArrayOf(0.904f, 0.523f),
        floatArrayOf(0.308f, 0.569f), floatArrayOf(0.802f, 0.71f), floatArrayOf(0.864f, 0.126f),
        floatArrayOf(0.38f, 0.345f),
    )

    private val TALL_PATH = arrayOf(
        floatArrayOf(0.684f, 0.32f), floatArrayOf(0.833f, 0.369f), floatArrayOf(0.51f, 0.534f),
        floatArrayOf(0.498f, 0.37f), floatArrayOf(0.186f, 0.279f), floatArrayOf(0.796f, 0.224f),
        floatArrayOf(0.781f, 0.589f), floatArrayOf(0.735f, 0.384f), floatArrayOf(0.801f, 0.684f),
        floatArrayOf(0.185f, 0.448f), floatArrayOf(0.818f, 0.778f), floatArrayOf(0.844f, 0.144f),
        floatArrayOf(0.78f, 0.159f),
    )

    private val HANDOFF = floatArrayOf(
        0.61f, 0.57f, 0.55f, 0.58f, 0.52f, 0.34f, 0.6f, 0.25f, 0.62f, 0.47f, 0.55f, 0.59f,
    )

    // A glint runs along a fresh arc at each handoff. The trail is sampled from
    // the path, not from the previous frame, so it also works in reverse.
    private fun passGlint(p: Frame, index: Int, progress: Float) {
        if (progress <= 0f || progress >= 1f) return
        val w = p.w
        val h = p.h
        val points = if (p.wide) WIDE_PATH else TALL_PATH
        val x = points[index][0]
        val y = points[index][1]
        val dx = points[index + 1][0]
        val dy = points[index + 1][1]
        val track = { v: Float ->
            val a = clamp(v)
            val f = ease(a)
            val d = sin(PIf * f) * (if (index % 2 != 0) -1f else 1f)
            floatArrayOf(w * (mix(x, dx, f) + 0.114f * d), h * (mix(y, dy, f) - 0.236f * d))
        }
        val pos = track(progress)
        val size = sin(progress * PIf).coerceAtLeast(0f).pow(0.75f)
        val trail = (0 until 32).map { i -> track(progress - (31 - i) * 0.006f) }
        p.alpha(size) {
            p.stroke(trail, 8f * size, WHITE)
            p.star(pos[0], pos[1], 46f * size, GOLD, progress * 2.2f, 0.91f)
            p.star(pos[0], pos[1], 33f * size, WHITE, progress * 2.2f, 0.91f)
        }
    }

    // One lens transform, shared by image, type and background. Aim at the next
    // contact point rather than applying a series of unconnected element zooms.
    private fun shoot(p: Frame, index: Int, u: Float) {
        if (index == 0 || index == 12 || index == 7 || index == 8) {
            renderers[index](p, u)
            return
        }
        val drift = step(u, -0.35f, 4.65f)
        val pull = index == 3 || index == 5 || index == 10
        val amount = if (index == 1 || index == 4 || index == 9) 0.023f else 0.046f
        val zoom = 1f + amount * (if (pull) 1f - drift else drift)
        val x = p.w * (if (p.wide) (if (index % 2 != 0) 0.62f else 0.39f) else 0.5f)
        val y = p.h * (if (index == 10) 0.71f else 0.5f)
        p.camera(x, y, zoom, 0f) { renderers[index](p, u) }
    }

    // Each outgoing object is a matte for the next shot. All transforms, masks,
    // texture and shared vinyl positions derive from one clock, including on seek.
    private fun transfer(p: Frame, index: Int, f: Float, draw: () -> Unit) {
        val w = p.w
        val h = p.h
        val c = p.c
        val wide = p.wide
        val q = ease(f)
        val r = hypot(w, h)
        c.save()
        when {
            index == 0 || index == 8 -> {
                val cx = w * (if (index == 0) (if (wide) 0.382f else 0.69f) else 0.79f)
                val cy = h * (if (index == 0) (if (wide) 0.5f else 0.242f) else 0.45f)
                val outer = r * q * 1.11f
                if (outer < r * 1.02f) p.disc(cx, cy, outer, f * 2.75f, GOLD)
                val hole = outer * q
                val path = Path()
                path.addCircle(cx, cy, max(hole, 0.001f), Path.Direction.CW)
                c.clipPath(path)
            }

            index == 1 || index == 9 -> {
                val n = if (index == 1) 19 else 9
                val path = Path()
                for (i in 0 until n) {
                    val a = ease(f * 1.64f - (0.5f + 0.5f * sin(i * 0.573f + 2f)) * 0.64f)
                    val bh = a * h
                    val left = (w * i) / n
                    val top = if (index == 1) h - bh else 0f
                    path.addRect(left, top, left + w / n + 0.6f, top + bh, Path.Direction.CW)
                }
                c.clipPath(path)
            }

            index == 2 || index == 10 -> {
                val cx = w * (if (wide && index == 2) 0.71f else 0.5f)
                val cy = h * (if (index == 2) 0.38f else 0.5f)
                val rr = r * q
                if (index == 2) {
                    p.circle(cx, cy, rr * 1.12f, GOLD)
                } else {
                    for (i in 0 until 14) {
                        val angle = (TAU * i) / 14f + q * 2.6f
                        p.sleeve(p.cover(i), cx + cos(angle) * rr, cy + sin(angle) * rr, rr * 0.5f, angle)
                    }
                }
                val path = Path()
                path.addCircle(cx, cy, max(rr, 0.001f), Path.Direction.CW)
                c.clipPath(path)
            }

            index == 3 || index == 6 -> {
                val x = w * (if (wide) 0.69f else 0.5f)
                val y = h * (if (wide) 0.45f else 0.528f)
                p.burst(x, y, r * q * 1.35f, if (index == 3) WHITE else GOLD, 1.6f * q, 18, 0.71f)
                val inner = p.burstPath(x, y, r * q * 1.18f, 1.6f * q, 18, 0.74f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.color = hex("#151412")
                c.drawPath(inner, paint)
                c.clipPath(inner)
            }

            index == 5 -> {
                val rnd = rng(399)
                val off = w * (1.25f - q * 1.57f)
                val path = Path()
                path.moveTo(w, 0f)
                path.lineTo(w, h)
                for (j in 55 downTo 0) {
                    path.lineTo(off + (rnd() - 0.5f) * 18f - (j / 55f) * w * 0.21f, (h * j) / 55f)
                }
                path.close()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.style = Paint.Style.STROKE
                paint.color = WHITE
                paint.strokeWidth = 18f
                c.drawPath(path, paint)
                c.clipPath(path)
            }

            else -> {
                val x = w * (if (index == 7) (if (wide) 0.665f else 0.491f) else 0.5f)
                val y = h * 0.5f
                val k = q * r * 1.25f
                val spin = (1f - q) * (if (index == 4) 0.83f else -0.56f)
                c.translate(x, y)
                c.rotate(spin * 180f / PIf)
                val dw = k * (0.32f + 0.68f * q)
                p.rect(-dw - 10f, -k - 10f, 2f * dw + 20f, 2f * k + 20f, WHITE)
                c.clipRect(-dw, -k, dw, k)
                c.rotate(-spin * 180f / PIf)
                c.translate(-x, -y)
            }
        }
        draw()
        c.restore()
    }

    /**
     * Renders one frame of the replay into [canvas], sized [pxW] x [pxH] device pixels.
     * The short edge is always 900 engine units, exactly as in the reference.
     */
    fun paint(
        canvas: Canvas,
        art: Art,
        time: Float,
        idle: Float = 0f,
        still: Boolean = false,
        pxW: Float,
        pxH: Float,
    ) {
        val stats = Replay.stats
        val t = clamp(time, 0f, stats.duration)
        if (pxW <= 0f || pxH <= 0f) return
        val ratio = pxW / pxH
        val wide = ratio >= 1.19f
        val w = if (wide) 900f * ratio else 900f
        val h = if (wide) 900f else 900f / ratio
        val saved = canvas.save()
        canvas.scale(pxW / w, pxH / h)
        val frame = Frame(canvas, art, w, h, t, idle, still)
        val i = stats.chapterIndex(t)
        val ch = stats.chapters[i]
        val next = stats.chapters.getOrNull(i + 1)
        shoot(frame, i, t - ch.t)
        if (i > 0) passGlint(frame, i - 1, seg(t, ch.t - 0.59f, ch.t + 0.216f))
        if (next != null) {
            val duration = HANDOFF[min(i, HANDOFF.size - 1)]
            val progress = seg(t, next.t - duration, next.t)
            if (progress > 0f) {
                transfer(frame, i, progress) {
                    // A short pre-roll lets the new subject start moving while the old one
                    // is still carrying the camera through the transition.
                    val incoming = t - next.t
                    shoot(frame, i + 1, if (i == 11) incoming * 0.22f else incoming)
                }
            }
            passGlint(frame, i, seg(t, next.t - 0.59f, next.t + 0.216f))
        }
        frame.texture(if (i == 0) 0.094f else if (i == 1 || i == 11) 0.052f else 0.074f)
        canvas.restoreToCount(saved)
    }
}
