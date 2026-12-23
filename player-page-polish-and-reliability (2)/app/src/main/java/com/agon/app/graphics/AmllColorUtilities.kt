package com.agon.app.graphics

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.agon.app.data.PaletteColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * OkLab / OkLCH colour maths (ported from AMLL's color-utilities) plus dominant 4-colour K-Means
 * palette extraction for album covers.
 *
 * The colour maths deliberately avoids android.graphics.Color so it can be unit tested on the JVM.
 * Extracted palettes are tuned so that white player chrome keeps at least ~3.5:1 contrast on every
 * corner (5.5:1 in high contrast) and so that pale, near-black, monochrome and highly saturated
 * covers still produce a gradient with visible depth instead of collapsing into one flat colour.
 */
object AmllColorUtilities {

    // ---------------------------------------------------------------------------------
    // Bit helpers (opaque ARGB)
    // ---------------------------------------------------------------------------------

    fun red(argb: Int): Int = (argb shr 16) and 0xFF
    fun green(argb: Int): Int = (argb shr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF
    fun alpha(argb: Int): Int = (argb ushr 24) and 0xFF

    fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    fun channelToLinear(value: Float): Float =
        if (value <= 0.04045f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)

    fun linearToChannel(value: Float): Float {
        val v = value.coerceIn(0f, 1f)
        return if (v <= 0.0031308f) 12.92f * v else 1.055f * v.pow(1f / 2.4f) - 0.055f
    }

    // ---------------------------------------------------------------------------------
    // sRGB <-> OkLab / OkLCH
    // ---------------------------------------------------------------------------------

    /** Converts normalized sRGB [0..1] to OkLab [L, a, b]. */
    fun srgbToOkLab(r: Float, g: Float, b: Float): FloatArray {
        val lr = channelToLinear(r.coerceIn(0f, 1f))
        val lg = channelToLinear(g.coerceIn(0f, 1f))
        val lb = channelToLinear(b.coerceIn(0f, 1f))

        val l = cbrt(0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb).toFloat()
        val m = cbrt(0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb).toFloat()
        val s = cbrt(0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb).toFloat()

        return floatArrayOf(
            0.2104542553f * l + 0.793617785f * m - 0.0040720468f * s,
            1.9779984951f * l - 2.428592205f * m + 0.4505937099f * s,
            0.0259040371f * l + 0.7827717662f * m - 0.808675766f * s,
        )
    }

    fun argbToOkLab(argb: Int): FloatArray =
        srgbToOkLab(red(argb) / 255f, green(argb) / 255f, blue(argb) / 255f)

    private fun okLabToLinear(l: Float, a: Float, b: Float): FloatArray {
        val lRoot = l + 0.3963377774f * a + 0.2158037573f * b
        val mRoot = l - 0.1055613458f * a - 0.0638541728f * b
        val sRoot = l - 0.0894841775f * a - 1.2914855480f * b
        val ll = lRoot * lRoot * lRoot
        val mm = mRoot * mRoot * mRoot
        val ss = sRoot * sRoot * sRoot
        return floatArrayOf(
            4.0767416621f * ll - 3.3077115913f * mm + 0.2309699292f * ss,
            -1.2684380046f * ll + 2.6097574011f * mm - 0.3413193965f * ss,
            -0.0041960863f * ll - 0.7034186147f * mm + 1.7076147010f * ss,
        )
    }

    private fun inGamut(rgb: FloatArray): Boolean {
        val eps = 0.0005f
        return rgb[0] >= -eps && rgb[0] <= 1f + eps &&
            rgb[1] >= -eps && rgb[1] <= 1f + eps &&
            rgb[2] >= -eps && rgb[2] <= 1f + eps
    }

    /**
     * OkLab -> opaque ARGB. Out-of-gamut colours keep their lightness and hue and give up just
     * enough chroma to fit sRGB, so tuning a palette never shifts its hue.
     */
    fun okLabToArgb(l: Float, a: Float, b: Float): Int {
        val lightness = l.coerceIn(0f, 1f)
        var rgb = okLabToLinear(lightness, a, b)
        if (!inGamut(rgb)) {
            var lo = 0f
            var hi = 1f
            repeat(14) {
                val mid = (lo + hi) * 0.5f
                if (inGamut(okLabToLinear(lightness, a * mid, b * mid))) lo = mid else hi = mid
            }
            rgb = okLabToLinear(lightness, a * lo, b * lo)
        }
        return rgb(
            (linearToChannel(rgb[0]) * 255f).roundToInt(),
            (linearToChannel(rgb[1]) * 255f).roundToInt(),
            (linearToChannel(rgb[2]) * 255f).roundToInt(),
        )
    }

    /** OkLCH (lightness 0..1, chroma, hue in degrees) -> opaque ARGB. */
    fun okLchToArgb(l: Float, c: Float, hueDegrees: Float): Int {
        val h = hueDegrees * (PI / 180.0)
        return okLabToArgb(l, (c * cos(h)).toFloat(), (c * sin(h)).toFloat())
    }

    /** ARGB -> OkLCH as [lightness, chroma, hue in degrees 0..360]. */
    fun argbToOkLch(argb: Int): FloatArray {
        val lab = argbToOkLab(argb)
        val chroma = sqrt(lab[1] * lab[1] + lab[2] * lab[2])
        var hue = (atan2(lab[2].toDouble(), lab[1].toDouble()) * 180.0 / PI).toFloat()
        if (hue < 0f) hue += 360f
        return floatArrayOf(lab[0], chroma, hue)
    }

    // ---------------------------------------------------------------------------------
    // Contrast helpers
    // ---------------------------------------------------------------------------------

    /** WCAG relative luminance (0 = black, 1 = white). */
    fun relativeLuminance(argb: Int): Float =
        0.2126f * channelToLinear(red(argb) / 255f) +
            0.7152f * channelToLinear(green(argb) / 255f) +
            0.0722f * channelToLinear(blue(argb) / 255f)

    /** WCAG contrast ratio between two opaque colours (1..21). */
    fun contrastRatio(first: Int, second: Int): Float {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    fun meanLuminance(colors: PaletteColors): Float =
        colors.toIntList().map { relativeLuminance(it) }.average().toFloat()

    /** The palette corner with the strongest chroma: the natural source for derived UI tints. */
    fun mostChromatic(colors: PaletteColors): Int =
        colors.toIntList().maxBy { argbToOkLch(it)[1] }

    /**
     * Scales a colour down in linear light until its WCAG relative luminance is at most [maxY].
     * Unlike a luma clamp this also tames saturated greens, whose linear luminance stays high even
     * when their 0..255 luma looks moderate.
     */
    fun clampLuminance(argb: Int, maxY: Float): Int {
        val r = channelToLinear(red(argb) / 255f)
        val g = channelToLinear(green(argb) / 255f)
        val b = channelToLinear(blue(argb) / 255f)
        val y = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if (y <= maxY || y <= 1e-6f) return argb
        val factor = maxY / y
        return rgb(
            (linearToChannel(r * factor) * 255f).roundToInt(),
            (linearToChannel(g * factor) * 255f).roundToInt(),
            (linearToChannel(b * factor) * 255f).roundToInt(),
        )
    }

    // ---------------------------------------------------------------------------------
    // Palette tuning
    // ---------------------------------------------------------------------------------

    /** Highest relative luminance a normal player palette corner may reach (white text >= 3.5:1). */
    const val MAX_CORNER_LUMINANCE = 0.26f

    /** Highest relative luminance a high-contrast palette corner may reach (white text >= 5.5:1). */
    const val HIGH_CONTRAST_CORNER_LUMINANCE = 0.14f

    /**
     * Turns four raw cluster colours into a tuned 4-corner palette.
     *
     * - Pale covers: lightness is capped and the corners are spread downward from the highlight.
     * - Nearly black covers: lightness is lifted so the highlight is visible and the gradient has depth.
     * - Monochrome covers: stay neutral (no invented hue) but keep the same minimum spread.
     * - Highly saturated covers: chroma is capped and every corner is clamped by relative luminance.
     */
    fun tunePalette(raw: IntArray, highContrast: Boolean = false): PaletteColors {
        require(raw.size == 4) { "A palette has exactly four corners" }
        val maxL = if (highContrast) 0.50f else 0.62f
        val minHighlight = if (highContrast) 0.26f else 0.30f
        val minDeep = if (highContrast) 0.05f else 0.06f
        val minSpread = if (highContrast) 0.22f else 0.24f
        val maxChroma = if (highContrast) 0.11f else 0.16f
        val maxY = if (highContrast) HIGH_CONTRAST_CORNER_LUMINANCE else MAX_CORNER_LUMINANCE

        val lch = raw.map { argbToOkLch(it) }.sortedBy { it[0] }
        val n = lch.size
        val lightness = FloatArray(n) { lch[it][0].coerceIn(minDeep, maxL) }

        // Nearly black covers: lift the whole set so the highlight is actually visible.
        val peak = lightness.max()
        if (peak < minHighlight) {
            val shift = minHighlight - peak
            for (i in 0 until n) lightness[i] = (lightness[i] + shift).coerceAtMost(maxL)
        }

        // Pale / monochrome / low-contrast covers: stretch the ordering across a minimum band.
        val lo = lightness.min()
        val hi = lightness.max()
        if (hi - lo < 0.02f) {
            val targetLo = (hi - minSpread).coerceAtLeast(minDeep)
            for (i in 0 until n) lightness[i] = targetLo + (hi - targetLo) * i / (n - 1)
        } else if (hi - lo < minSpread) {
            val targetLo = (hi - minSpread).coerceAtLeast(minDeep)
            val span = hi - lo
            for (i in 0 until n) lightness[i] = targetLo + (lightness[i] - lo) / span * (hi - targetLo)
        }

        val tuned = IntArray(n) { i ->
            val chroma = lch[i][1].coerceAtMost(maxChroma)
            clampLuminance(okLchToArgb(lightness[i], chroma, lch[i][2]), maxY)
        }
        // Brightest highlight sits diagonally across from the deepest tone for depth.
        return PaletteColors(c0 = tuned[1], c1 = tuned[3], c2 = tuned[0], c3 = tuned[2])
    }

    /**
     * High-contrast variant of any palette (extracted or preset): every corner is dimmed and
     * desaturated just enough to keep white chrome above 5.5:1 while preserving corner ordering.
     */
    fun highContrastPalette(colors: PaletteColors): PaletteColors {
        fun adjust(argb: Int): Int {
            val lch = argbToOkLch(argb)
            val l = (lch[0] * 0.80f).coerceIn(0.04f, 0.48f)
            val c = lch[1].coerceAtMost(0.10f)
            return clampLuminance(okLchToArgb(l, c, lch[2]), HIGH_CONTRAST_CORNER_LUMINANCE)
        }
        return PaletteColors(adjust(colors.c0), adjust(colors.c1), adjust(colors.c2), adjust(colors.c3))
    }

    // ---------------------------------------------------------------------------------
    // Dominant 4-colour extraction
    // ---------------------------------------------------------------------------------

    /**
     * Dominant 4-colour K-Means extraction in OkLab space.
     *
     * Returns `null` when the bitmap has fewer than four opaque samples (a fully transparent or
     * effectively empty image), so callers can report an explicit "unavailable" result instead of
     * caching a blank palette as valid artwork.
     */
    fun extractDominantPalette(bitmap: Bitmap): PaletteColors? {
        if (bitmap.width <= 0 || bitmap.height <= 0 || bitmap.isRecycled) return null
        val scaled = bitmap.scale(48, 48, true)
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        if (scaled !== bitmap) scaled.recycle()

        val samples = ArrayList<FloatArray>(pixels.size / 2)
        val rgbSamples = ArrayList<Int>(pixels.size / 2)
        for (i in pixels.indices step 2) {
            val p = pixels[i]
            if (alpha(p) < 128) continue
            samples.add(argbToOkLab(p))
            rgbSamples.add(p)
        }
        if (samples.size < 4) return null

        val k = 4
        val rng = Random(pixels.fold(17) { acc, v -> acc * 31 + (v and 0x00FFFFFF) })

        // Deterministic K-Means++ seeding in OkLab for high colour diversity.
        val centroids = Array(k) { FloatArray(3) }
        val firstIdx = rng.nextInt(samples.size)
        samples[firstIdx].copyInto(centroids[0])

        val minDists = FloatArray(samples.size)
        for (c in 1 until k) {
            var total = 0f
            for (i in samples.indices) {
                var best = Float.MAX_VALUE
                for (prev in 0 until c) {
                    val d = distSq(samples[i], centroids[prev])
                    if (d < best) best = d
                }
                minDists[i] = best
                total += best
            }
            if (total <= 1e-6f) {
                samples[rng.nextInt(samples.size)].copyInto(centroids[c])
            } else {
                var target = rng.nextFloat() * total
                var chosen = samples.lastIndex
                for (i in samples.indices) {
                    target -= minDists[i]
                    if (target <= 0f) {
                        chosen = i
                        break
                    }
                }
                samples[chosen].copyInto(centroids[c])
            }
        }

        val sums = Array(k) { FloatArray(3) }
        val counts = IntArray(k)
        val rgbSums = Array(k) { LongArray(3) }

        repeat(12) {
            for (c in 0 until k) {
                sums[c].fill(0f)
                counts[c] = 0
                rgbSums[c].fill(0L)
            }
            for (i in samples.indices) {
                val s = samples[i]
                var bestIdx = 0
                var bestDist = distSq(s, centroids[0])
                for (c in 1 until k) {
                    val d = distSq(s, centroids[c])
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = c
                    }
                }
                sums[bestIdx][0] += s[0]
                sums[bestIdx][1] += s[1]
                sums[bestIdx][2] += s[2]
                counts[bestIdx]++
                val px = rgbSamples[i]
                rgbSums[bestIdx][0] += red(px)
                rgbSums[bestIdx][1] += green(px)
                rgbSums[bestIdx][2] += blue(px)
            }
            for (c in 0 until k) {
                if (counts[c] > 0) {
                    centroids[c][0] = sums[c][0] / counts[c]
                    centroids[c][1] = sums[c][1] / counts[c]
                    centroids[c][2] = sums[c][2] / counts[c]
                }
            }
        }

        val mean = IntArray(3) { ch ->
            var sum = 0L
            for (p in rgbSamples) sum += when (ch) {
                0 -> red(p)
                1 -> green(p)
                else -> blue(p)
            }
            (sum / rgbSamples.size).toInt()
        }
        val raw = IntArray(k) { c ->
            if (counts[c] > 0) {
                rgb(
                    (rgbSums[c][0].toFloat() / counts[c]).roundToInt(),
                    (rgbSums[c][1].toFloat() / counts[c]).roundToInt(),
                    (rgbSums[c][2].toFloat() / counts[c]).roundToInt(),
                )
            } else {
                rgb(mean[0], mean[1], mean[2])
            }
        }
        return tunePalette(raw)
    }

    private fun distSq(a: FloatArray, b: FloatArray): Float {
        val dx = a[0] - b[0]
        val dy = a[1] - b[1]
        val dz = a[2] - b[2]
        return dx * dx + dy * dy + dz * dz
    }
}
