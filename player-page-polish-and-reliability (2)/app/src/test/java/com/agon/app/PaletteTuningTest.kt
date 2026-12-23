package com.agon.app

import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.graphics.AmllColorUtilities
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests for palette tuning, high contrast clamping and WCAG helpers. */
class PaletteTuningTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    private fun argb(r: Int, g: Int, b: Int): Int = AmllColorUtilities.rgb(r, g, b)

    private fun assertReadable(name: String, palette: PaletteColors, maxLuminance: Float, minContrast: Float) {
        palette.toIntList().forEach { corner ->
            val y = AmllColorUtilities.relativeLuminance(corner)
            assertTrue("$name luminance $y should be <= $maxLuminance", y <= maxLuminance + 0.01f)
            val contrast = AmllColorUtilities.contrastRatio(corner, white)
            assertTrue("$name contrast $contrast should be >= $minContrast", contrast >= minContrast)
        }
    }

    private fun spread(palette: PaletteColors): Float {
        val lums = palette.toIntList().map { AmllColorUtilities.relativeLuminance(it) }
        return lums.max() - lums.min()
    }

    private fun hueOf(argb: Int): Float = AmllColorUtilities.argbToOkLch(argb)[2]

    private fun hueDistance(a: Float, b: Float): Float {
        val d = abs(a - b)
        return minOf(d, 360f - d)
    }

    @Test
    fun paleCoverIsCappedAndSpreadDownwardInsteadOfWashingOut() {
        val pale = AmllColorUtilities.tunePalette(intArrayOf(white, white, white, white))
        assertReadable("pale", pale, AmllColorUtilities.MAX_CORNER_LUMINANCE, 3.4f)
        assertTrue("pale cover should still produce a gradient", spread(pale) > 0.05f)
        // Monochrome input stays neutral (no invented hue).
        pale.toIntList().forEach { c ->
            assertTrue(AmllColorUtilities.red(c) == AmllColorUtilities.green(c) && AmllColorUtilities.green(c) == AmllColorUtilities.blue(c))
        }
    }

    @Test
    fun nearBlackCoverIsLiftedIntoAVisibleGradient() {
        val dark = AmllColorUtilities.tunePalette(intArrayOf(black, black, black, black))
        assertReadable("near-black", dark, AmllColorUtilities.MAX_CORNER_LUMINANCE, 3.4f)
        assertTrue("highlight should be lifted above pure black", dark.toIntList().maxOf { AmllColorUtilities.relativeLuminance(it) } > 0.015f)
        assertTrue("near-black cover should still have depth", spread(dark) > 0.012f)
    }

    @Test
    fun monochromeCoverStaysNeutralButKeepsDepth() {
        val gray = argb(128, 128, 128)
        val mono = AmllColorUtilities.tunePalette(intArrayOf(gray, gray, gray, gray))
        assertReadable("mono", mono, AmllColorUtilities.MAX_CORNER_LUMINANCE, 3.4f)
        assertTrue(spread(mono) > 0.05f)
        mono.toIntList().forEach { c ->
            assertEquals(AmllColorUtilities.red(c), AmllColorUtilities.green(c))
            assertEquals(AmllColorUtilities.green(c), AmllColorUtilities.blue(c))
        }
    }

    @Test
    fun highlySaturatedCoversAreClampedByRelativeLuminanceAndKeepTheirHue() {
        val cases = listOf(
            "green" to argb(0, 255, 0),
            "red" to argb(255, 0, 0),
            "blue" to argb(0, 0, 255),
            "magenta" to argb(255, 0, 255),
            "cyan" to argb(0, 255, 255),
            "yellow" to argb(255, 255, 0),
        )
        for ((name, color) in cases) {
            val tuned = AmllColorUtilities.tunePalette(intArrayOf(color, color, color, color))
            assertReadable(name, tuned, AmllColorUtilities.MAX_CORNER_LUMINANCE, 3.4f)
            assertTrue("$name should keep depth", spread(tuned) > 0.012f)
            val expectedHue = hueOf(color)
            tuned.toIntList().forEach { corner ->
                val chroma = AmllColorUtilities.argbToOkLch(corner)[1]
                assertTrue("$name chroma $chroma should stay capped", chroma <= 0.17f)
                if (chroma > 0.02f) {
                    assertTrue("$name hue should be preserved", hueDistance(hueOf(corner), expectedHue) < 12f)
                }
            }
        }
    }

    @Test
    fun mixedCoverKeepsItsOrderingWhileClampingTheHighlight() {
        val raw = intArrayOf(argb(250, 240, 220), argb(200, 60, 40), argb(30, 20, 40), argb(120, 90, 160))
        val tuned = AmllColorUtilities.tunePalette(raw)
        assertReadable("mixed", tuned, AmllColorUtilities.MAX_CORNER_LUMINANCE, 3.4f)
        // The brightest corner (c1) stays brighter than the deepest (c2).
        assertTrue(AmllColorUtilities.relativeLuminance(tuned.c1) > AmllColorUtilities.relativeLuminance(tuned.c2))
        assertTrue(AmllColorUtilities.relativeLuminance(tuned.c0) > AmllColorUtilities.relativeLuminance(tuned.c2))
        assertTrue(AmllColorUtilities.relativeLuminance(tuned.c1) > AmllColorUtilities.relativeLuminance(tuned.c3))
    }

    @Test
    fun highContrastTuningIsDarkerThanNormalTuning() {
        val raw = intArrayOf(argb(240, 200, 120), argb(180, 70, 140), argb(40, 30, 60), argb(90, 130, 200))
        val normal = AmllColorUtilities.tunePalette(raw, highContrast = false)
        val high = AmllColorUtilities.tunePalette(raw, highContrast = true)
        assertReadable("normal", normal, AmllColorUtilities.MAX_CORNER_LUMINANCE, 3.4f)
        assertReadable("high", high, AmllColorUtilities.HIGH_CONTRAST_CORNER_LUMINANCE, 5.4f)
        assertTrue(AmllColorUtilities.meanLuminance(high) < AmllColorUtilities.meanLuminance(normal))
    }

    @Test
    fun highContrastPaletteClampsAnyPresetToFivePointFiveToOne() {
        PaletteLibrary.presets.forEach { preset ->
            val high = AmllColorUtilities.highContrastPalette(preset.colors)
            assertReadable("high contrast ${preset.id}", high, AmllColorUtilities.HIGH_CONTRAST_CORNER_LUMINANCE, 5.4f)
        }
        // Also holds for a bright extracted-style palette.
        val bright = PaletteColors(argb(230, 230, 230), argb(255, 255, 255), argb(200, 220, 240), argb(180, 180, 180))
        assertReadable("high contrast bright", AmllColorUtilities.highContrastPalette(bright), AmllColorUtilities.HIGH_CONTRAST_CORNER_LUMINANCE, 5.4f)
    }

    @Test
    fun contrastRatioMatchesWcagExtremes() {
        assertEquals(21f, AmllColorUtilities.contrastRatio(black, white), 0.01f)
        assertEquals(1f, AmllColorUtilities.contrastRatio(white, white), 0.001f)
        assertEquals(0f, AmllColorUtilities.relativeLuminance(black), 0.001f)
        assertEquals(1f, AmllColorUtilities.relativeLuminance(white), 0.001f)
    }
}
