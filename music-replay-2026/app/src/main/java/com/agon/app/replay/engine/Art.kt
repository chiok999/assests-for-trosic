package com.agon.app.replay.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.agon.app.R
import com.agon.app.replay.data.Replay
import kotlin.math.round

/**
 * Artwork, fonts and the baked loudness envelope.
 *
 * MISSING SOURCE ASSETS: the reference repository ships `src/engine/assets.ts` but its
 * `src/assets/art` webp images, `src/assets/replay26.mp3` and `src/assets/spectrum.bin` files are
 * not present in the published tree, so the imagery here is a like-for-like replacement drawn
 * to the same keys, sizes and palette, the record is generated procedurally exactly as the
 * reference does, and `assets/spectrum.bin` is a regenerated 24-band / 30 Hz envelope for a
 * 120 BPM score. Drop the originals in to restore the authored assets.
 */
class Art private constructor(
    private val images: Map<String, Bitmap>,
    private val spectrum: ByteArray,
    val faces: Map<Face, Typeface>,
    val hasSoundtrack: Boolean,
) {
    fun bitmap(id: String): Bitmap? = images[id]

    /** 24 logarithmic bands at 30 samples/sec. Baked, so seeks stay in sync. */
    fun amplitude(t: Float, band: Float): Float {
        if (spectrum.isEmpty()) return 0f
        val frames = spectrum.size / 24
        if (frames < 2) return 0f
        val pt = clamp(t * 30f, 0f, frames - 1.0001f)
        val n = pt.toInt()
        val i = n * 24 + clamp(round(band), 0f, 23f).toInt()
        if (i + 24 >= spectrum.size) return (spectrum[i].toInt() and 255) / 255f
        return mix(
            (spectrum[i].toInt() and 255).toFloat(),
            (spectrum[i + 24].toInt() and 255).toFloat(),
            pt - n,
        ) / 255f
    }

    fun release() {
        images.values.forEach { if (!it.isRecycled) it.recycle() }
    }

    companion object {
        private val DRAWABLES = mapOf(
            "listener" to R.drawable.listener,
            "mara" to R.drawable.artist_mara,
            "kofi" to R.drawable.artist_kofi,
            "ferries" to R.drawable.artist_ferries,
            "aya" to R.drawable.artist_aya,
            "juno" to R.drawable.artist_juno,
            "glass" to R.drawable.cover_glass,
            "neon" to R.drawable.cover_neon,
            "monsoon" to R.drawable.cover_monsoon,
            "ember" to R.drawable.cover_ember,
            "velvet" to R.drawable.cover_velvet,
            "orbit" to R.drawable.cover_orbit,
        )

        fun load(context: Context): Art {
            val out = HashMap<String, Bitmap>()
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            for ((key, id) in DRAWABLES) {
                val bmp = BitmapFactory.decodeResource(context.resources, id, options) ?: continue
                out[key] = bmp
                if (key in Replay.stats.covers) out["$key-small"] = Bitmap.createScaledBitmap(bmp, 104, 104, true)
            }
            out["record"] = makeRecord(600)
            out["grain"] = makeGrain(360)

            val spectrum = runCatching {
                context.assets.open("spectrum.bin").use { it.readBytes() }
            }.getOrDefault(ByteArray(0))

            val faces = mapOf(
                Face.BOLD to font(context, R.font.inter_tight_black),
                Face.HEADLINE to font(context, R.font.inter_tight_extrabold),
                Face.BLACK to font(context, R.font.archivo_black),
                Face.SERIF to font(context, R.font.instrument_serif_italic),
                Face.MEDIUM to font(context, R.font.dm_sans_semibold),
                Face.NORMAL to font(context, R.font.dm_sans_extrabold),
                Face.MONO to font(context, R.font.space_mono_bold),
            )
            val soundtrack = runCatching { context.assets.open("replay26.mp3").use { it.close() }; true }
                .getOrDefault(false)
            return Art(out, spectrum, faces, soundtrack)
        }

        private fun font(context: Context, id: Int): Typeface =
            ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT_BOLD

        /** Lit record with an etched runout and individually cut grooves (assets.ts). */
        private fun makeRecord(size: Int): Bitmap {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val k = size / 1080f
            c.translate(size / 2f, size / 2f)
            val stops = intArrayOf(
                hex("#121212"), hex("#2b2a2b"), hex("#111112"), hex("#09090a"), hex("#111113"),
                hex("#484549"), hex("#111113"), hex("#080809"), hex("#121212"), hex("#272628"),
                hex("#111112"), hex("#080809"), hex("#101012"), hex("#414044"), hex("#161617"),
                hex("#080809"), hex("#121212"),
            )
            val positions = FloatArray(stops.size) { it / (stops.size - 1f) }
            val shine = SweepGradient(0f, 0f, stops, positions)
            shine.setLocalMatrix(Matrix().apply { setRotate((-0.77f * 180f / PIf), 0f, 0f) })
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = shine }
            c.drawCircle(0f, 0f, 538f * k, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            val r = rng(26)
            var i = 196f
            while (i < 535f) {
                val dark = i % 72f < 3f
                paint.color = if (dark) hex("#050505") else argb(0.32f + r() * 0.52f, 0, 0, 0)
                paint.strokeWidth = (if (dark) 4f else 1.4f) * k
                c.drawCircle(0f, 0f, i * k, paint)
                paint.strokeWidth = 0.9f * k
                paint.color = argb(0.035f + r() * 0.115f, 255, 249, 227)
                c.drawCircle(0f, 0f, (i + 1.35f) * k, paint)
                i += 2.6f
            }
            paint.color = hex("#878582")
            paint.strokeWidth = 2f * k
            for (ring in intArrayOf(186, 191, 524, 536)) c.drawCircle(0f, 0f, ring * k, paint)
            return bmp
        }

        private fun argb(a: Float, r: Int, g: Int, b: Int): Int =
            ((clamp(a) * 255f).toInt() shl 24) or (r shl 16) or (g shl 8) or b

        /** Paper grain tile, standing in for the reference `grain.webp`. */
        private fun makeGrain(size: Int): Bitmap {
            val pixels = IntArray(size * size)
            val r = rng(26)
            for (i in pixels.indices) {
                val v = r()
                pixels[i] = if (v < 0.5f) {
                    (((0.5f - v) * 1.6f * 255f).toInt().coerceIn(0, 255) shl 24)
                } else {
                    (((v - 0.5f) * 1.5f * 255f).toInt().coerceIn(0, 255) shl 24) or 0xFFFCEB
                }
            }
            return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        }

        internal val SRC = Rect()
        internal val DST = RectF()
    }
}
