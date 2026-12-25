package com.agon.app.replay.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.agon.app.replay.data.Replay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

val INK = hex("#10100f")
val WHITE = hex("#fff9e9")
val GOLD = hex("#ffce21")
val PAPER = hex("#f6efdd")

enum class Face(val kern: Float) {
    BOLD(-0.032f),
    BLACK(-0.05f),
    SERIF(-0.023f),
    HEADLINE(-0.028f),
    MEDIUM(-0.021f),
    NORMAL(-0.022f),
    MONO(0.065f),
}

enum class Align { LEFT, CENTER, RIGHT }

/**
 * Port of `src/engine/draw.ts`. All dimensions use the same short-edge unit (900).
 * Positive y ALWAYS means down for type, mosaic bitmaps and projected sleeve positions.
 */
class Frame(
    val c: Canvas,
    val art: Art,
    val w: Float,
    val h: Float,
    val t: Float,
    val idle: Float = 0f,
    val still: Boolean = false,
) {
    val wide: Boolean = w / h >= 1.19f
    val beat: Float = 0.7f * wave(t) + 0.3f * art.amplitude(t, 0f)

    private var ga = 1f
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val type = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = true }
    private val img = Paint(Paint.FILTER_BITMAP_FLAG).apply { isAntiAlias = true }
    private val bounds = Rect()
    private val box = RectF()
    private val src = Rect()

    private fun shade(color: Int): Int =
        if (ga >= 0.999f) color
        else {
            val a = (((color ushr 24) and 255) * clamp(ga)).toInt().coerceIn(0, 255)
            (a shl 24) or (color and 0x00FFFFFF)
        }

    // region transforms
    inline fun at(x: Float, y: Float, rotation: Float, sx: Float, sy: Float, draw: () -> Unit) {
        if (abs(sx * sy) < 0.00001f) return
        c.save()
        c.translate(x, y)
        if (rotation != 0f) c.rotate(rotation * 180f / PIf)
        c.scale(sx, sy)
        draw()
        c.restore()
    }

    inline fun alpha(a: Float, draw: () -> Unit) {
        if (a <= 0f) return
        val prev = globalAlpha
        globalAlpha = prev * clamp(a)
        draw()
        globalAlpha = prev
    }

    var globalAlpha: Float
        get() = ga
        set(value) {
            ga = value
        }

    inline fun camera(x: Float, y: Float, zoom: Float, rot: Float, draw: () -> Unit) {
        at(x, y, rot, zoom, zoom) {
            c.translate(-x, -y)
            draw()
        }
    }
    // endregion

    // region primitives
    fun rect(x: Float, y: Float, rw: Float, rh: Float, color: Int, r: Float = 0f) {
        val left = if (rw < 0) x + rw else x
        val top = if (rh < 0) y + rh else y
        val right = left + abs(rw)
        val bottom = top + abs(rh)
        fill.color = shade(color)
        if (r > 0f) c.drawRoundRect(left, top, right, bottom, r, r, fill)
        else c.drawRect(left, top, right, bottom, fill)
    }

    fun circle(x: Float, y: Float, r: Float, color: Int) {
        if (r <= 0f) return
        fill.color = shade(color)
        c.drawCircle(x, y, r, fill)
    }

    fun oval(
        x: Float,
        y: Float,
        rx: Float,
        ry: Float,
        r: Float,
        color: Int,
        lw: Float = 2f,
        start: Float = 0f,
        end: Float = TAU,
    ) {
        if (min(rx, ry) <= 0f) return
        line.color = shade(color)
        line.strokeWidth = lw
        c.save()
        if (r != 0f) c.rotate(r * 180f / PIf, x, y)
        box.set(x - rx, y - ry, x + rx, y + ry)
        val sweep = (end - start) * 180f / PIf
        c.drawArc(box, start * 180f / PIf, sweep, false, line)
        c.restore()
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, stroke: Int, width: Float = 2f) {
        line.color = shade(stroke)
        line.strokeWidth = width
        c.drawLine(x1, y1, x2, y2, line)
    }

    fun wash(base: Int, light: Int? = null, x: Float = 0.47f, y: Float = 0.39f, r: Float = 0.87f) {
        if (light == null) {
            rect(0f, 0f, w, h, base)
            return
        }
        fill.shader = RadialGradient(
            x * w, y * h, max(w, h) * r,
            intArrayOf(shade(light), shade(base)), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
        )
        fill.color = shade(base)
        c.drawRect(0f, 0f, w, h, fill)
        fill.shader = null
    }
    // endregion

    // region type
    fun font(face: Face, size: Float, spacing: Float? = null) {
        type.typeface = art.faces[face]
        type.textSize = size
        type.letterSpacing = spacing ?: face.kern
    }

    fun label(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        align: Align = Align.LEFT,
        face: Face = Face.NORMAL,
        space: Float? = null,
        maxWidth: Float? = null,
    ) {
        if (size <= 0f) return
        font(face, size, space)
        type.color = shade(color)
        type.textAlign = when (align) {
            Align.LEFT -> Paint.Align.LEFT
            Align.CENTER -> Paint.Align.CENTER
            Align.RIGHT -> Paint.Align.RIGHT
        }
        type.textScaleX = 1f
        if (maxWidth != null) {
            val measured = type.measureText(text)
            if (measured > maxWidth && measured > 0f) type.textScaleX = maxWidth / measured
        }
        val baseline = y - (type.descent() + type.ascent()) / 2f
        c.drawText(text, x, baseline, type)
        type.textScaleX = 1f
    }

    /** Optical bounding boxes, not em boxes, keep type locked to the printed art. */
    fun fit(
        text: String,
        x: Float,
        y: Float,
        bw: Float,
        bh: Float,
        color: Int,
        face: Face = Face.BOLD,
        align: Align = Align.LEFT,
        stretch: Boolean = false,
        spacing: Float? = null,
    ) {
        if (bw < 0.5f || bh < 0.5f || text.isEmpty()) return
        font(face, 212f, spacing)
        type.textAlign = Paint.Align.LEFT
        type.textScaleX = 1f
        type.color = shade(color)
        type.getTextBounds(text, 0, text.length, bounds)
        val width = (bounds.right - bounds.left).toFloat()
        val height = (bounds.bottom - bounds.top).toFloat()
        if (width <= 0f || height <= 0f) return
        val sx = if (stretch) bw / width else min(bw / width, bh / height)
        val sy = if (stretch) bh / height else sx
        val left = when (align) {
            Align.CENTER -> x - width * sx / 2f
            Align.RIGHT -> x - width * sx
            Align.LEFT -> x
        }
        at(left, y, 0f, sx, sy) {
            c.drawText(text, -bounds.left.toFloat(), -bounds.top.toFloat(), type)
        }
    }

    fun rise(
        text: String,
        x: Float,
        y: Float,
        bw: Float,
        bh: Float,
        color: Int,
        t: Float,
        face: Face = Face.BOLD,
        align: Align = Align.LEFT,
        stretch: Boolean = false,
    ) {
        if (t <= 0f) return
        val k = elastic(t, 12f, 0.88f)
        val sx = when (align) {
            Align.CENTER -> x - bw / 2f
            Align.RIGHT -> x - bw
            Align.LEFT -> x
        }
        c.save()
        c.clipRect(sx - 20f, y - bh * 0.13f, sx - 20f + bw + 40f, y - bh * 0.13f + bh * 1.23f)
        val dy = (1f - k) * bh * 1.25f
        if (t < 0.27f && !still) {
            alpha(0.12f * clamp(1f - t / 0.27f)) {
                fit(text, x, y + dy * 1.45f, bw, bh, color, face, align, stretch)
            }
        }
        fit(text, x, y + dy, bw, bh, color, face, align, stretch)
        c.restore()
    }
    // endregion

    // region art
    fun image(id: String, x: Float, y: Float, iw: Float, ih: Float = iw) {
        val bmp = (if (iw < 99f) art.bitmap("$id-small") else null) ?: art.bitmap(id) ?: return
        src.set(0, 0, bmp.width, bmp.height)
        box.set(x, y, x + iw, y + ih)
        img.alpha = (clamp(ga) * 255f).toInt()
        c.drawBitmap(bmp, src, box, img)
        img.alpha = 255
    }

    fun sleeve(
        id: String,
        x: Float,
        y: Float,
        size: Float,
        angle: Float = 0f,
        pitch: Float = 1f,
        shadow: Boolean = false,
    ) {
        if (size <= 0.25f || abs(pitch) < 0.001f) return
        at(x, y, angle, max(0.025f, abs(pitch)), 1f) {
            if (shadow) rect(-size * 0.48f, -size * 0.465f, size, size, hex("#10090754"))
            image(id, -size / 2f, -size / 2f, size)
            line.color = shade(hex("#ffffff3d"))
            line.strokeWidth = max(1f, size * 0.005f)
            c.drawRect(-size * 0.495f, -size * 0.495f, -size * 0.495f + size * 0.99f, -size * 0.495f + size * 0.99f, line)
        }
    }

    fun cover(i: Int): String = Replay.stats.cover(i)

    fun disc(x: Float, y: Float, r: Float, angle: Float, labelColor: Int = GOLD, key: String? = null) {
        if (r <= 0f) return
        at(x, y, angle, r / 200f, r / 200f) {
            image("record", -200f, -200f, 400f)
            circle(0f, 0f, 71f, labelColor)
            if (key != null) {
                c.save()
                val p = Path()
                p.addCircle(0f, 0f, 70f, Path.Direction.CW)
                c.clipPath(p)
                image(key, -71f, -71f, 142f)
                c.restore()
            } else {
                label(Replay.stats.brand, 0f, -34f, 19f, INK, Align.CENTER, Face.BOLD)
                label(Replay.stats.edition, 0f, 34f, 10.5f, INK, Align.CENTER, Face.MONO)
            }
            oval(0f, 0f, 65f, 65f, 0f, hex("#1113"), 1.6f)
            circle(0f, 0f, 9f, INK)
            circle(0f, 0f, 4.2f, PAPER)
        }
    }

    fun star(x: Float, y: Float, size: Float, color: Int, angle: Float = 0f, slim: Float = 0.78f) {
        if (size <= 0f) return
        at(x, y, angle, size * slim, size) {
            val p = Path()
            p.moveTo(0f, -1f)
            p.cubicTo(0.14f, -0.25f, 0.25f, -0.12f, 1f, 0f)
            p.cubicTo(0.25f, 0.12f, 0.14f, 0.25f, 0f, 1f)
            p.cubicTo(-0.14f, 0.25f, -0.25f, 0.12f, -1f, 0f)
            p.cubicTo(-0.25f, -0.12f, -0.14f, -0.25f, 0f, -1f)
            p.close()
            fill.color = shade(color)
            c.drawPath(p, fill)
        }
    }

    fun burstPath(x: Float, y: Float, r: Float, turn: Float = 0f, n: Int = 18, depth: Float = 0.76f): Path {
        val p = Path()
        for (i in 0 until n * 2) {
            val a = turn + (i * PIf) / n
            val rad = (if (i % 2 == 0) 1f else depth) * r
            val px = x + cos(a) * rad
            val py = y + sin(a) * rad
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        return p
    }

    fun burst(x: Float, y: Float, r: Float, color: Int, turn: Float = 0f, n: Int = 18, depth: Float = 0.76f) {
        if (r <= 0f) return
        fill.color = shade(color)
        c.drawPath(burstPath(x, y, r, turn, n, depth), fill)
    }

    /** The moving edge of a paint pen; pressure and a tiny repeatable deviation per sample. */
    fun stroke(points: List<FloatArray>, width: Float, color: Int, progress: Float = 1f, seed: Int = 718) {
        val rnd = rng(seed)
        val n = min((progress * points.size).toInt(), points.size)
        if (n < 2) return
        val l = ArrayList<FloatArray>(n)
        val r = ArrayList<FloatArray>(n)
        for (i in 0 until n) {
            val pt = points[i]
            val a = points[max(0, i - 1)]
            val b = points[min(points.size - 1, i + 1)]
            val dx = b[0] - a[0]
            val dy = b[1] - a[1]
            val d = hypot(dx, dy).let { if (it == 0f) 1f else it }
            val f = i.toFloat() / n
            val sine = sin(PIf * f)
            val shaped = if (sine <= 0f) 0f else Math.pow(sine.toDouble(), 0.46).toFloat()
            val v = width * (0.23f + 0.72f * shaped) * (0.87f + 0.21f * rnd()) * 0.52f
            val jitter = (rnd() - 0.5f) * width * 0.14f
            l.add(floatArrayOf(pt[0] + ((v + jitter) * dy) / d, pt[1] - ((v + jitter) * dx) / d))
            r.add(floatArrayOf(pt[0] + ((-v + jitter) * dy) / d, pt[1] - ((-v + jitter) * dx) / d))
        }
        val path = Path()
        path.moveTo(l[0][0], l[0][1])
        for (i in 1 until n) path.lineTo(l[i][0], l[i][1])
        for (i in n - 1 downTo 0) path.lineTo(r[i][0], r[i][1])
        path.close()
        fill.color = shade(color)
        c.drawPath(path, fill)
    }

    fun underline(x: Float, y: Float, uw: Float, color: Int, p: Float = 1f, lw: Float = 13f) {
        val pts = ArrayList<FloatArray>(105)
        for (i in 0 until 105) {
            val q = i / 104f
            pts.add(floatArrayOf(x + uw * q, y + uw * (0.04f * (1f - q) - 0.053f * sin(q * 2.7f))))
        }
        stroke(pts, lw, color, p)
    }

    fun marks(x: Float, y: Float, r: Float, color: Int, rotation: Float = 0f) {
        at(x, y, rotation, r, r) {
            fill.color = shade(color)
            for (i in 0 until 3) {
                at(0f, 0f, (i - 1) * 0.6f, 1f, if (i == 1) 1f else 0.82f) {
                    val p = Path()
                    p.moveTo(0f, -0.4f)
                    p.quadTo(-0.06f, -0.53f, -0.085f, -1.13f)
                    p.quadTo(0.02f, -1.24f, 0.105f, -1.14f)
                    p.quadTo(0.094f, -0.78f, 0f, -0.4f)
                    p.close()
                    c.drawPath(p, fill)
                }
            }
        }
    }

    /** A fixed layer above the camera, as on the Bang Motion stage rig. */
    fun texture(strength: Float = 0.115f) {
        val grain = art.bitmap("grain") ?: return
        val tile = 647f
        img.alpha = (clamp(strength) * 255f).toInt()
        src.set(0, 0, grain.width, grain.height)
        var x = 0f
        while (x < w) {
            var y = 0f
            while (y < h) {
                box.set(x, y, x + tile, y + tile)
                c.drawBitmap(grain, src, box, img)
                y += tile
            }
            x += tile
        }
        img.alpha = 255
    }

    fun glint(x: Float, y: Float, gw: Float, gh: Float, progress: Float) {
        if (progress <= 0f || progress >= 1f) return
        c.save()
        c.clipRect(x, y, x + gw, y + gh)
        val a = x + mix(-0.5f, 1.25f, progress) * gw
        fill.shader = LinearGradient(
            a, y, a + gw * 0.19f, y + gh * 0.075f,
            intArrayOf(hex("#ffffff00"), shade(hex("#ffffff63")), hex("#ffffff00")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(x, y, x + gw, y + gh, fill)
        fill.shader = null
        c.restore()
    }

    fun waveBars(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int,
        count: Int = 68,
        t: Float = this.t,
    ) {
        val rand = rng(354)
        val s = width / count
        for (i in 0 until count) {
            val level = art.amplitude(t, abs((2f * i) / count - 1f) * 23f)
            val heightScale = 0.13f + 0.52f * rand() + 0.09f * sin(i * 0.65f + t * 3f)
            val bh = height *
                (heightScale * (0.5f + 0.36f * sin(i / 5f + t * 5f) * sin(i / 5f + t * 5f)) + 0.51f * level) *
                (0.88f + 0.12f * beat)
            rect(x + s * i, y - bh * 0.5f, s * 0.58f, bh, color)
        }
    }
    // endregion

    fun clipPath(path: Path) = c.clipPath(path)
}
