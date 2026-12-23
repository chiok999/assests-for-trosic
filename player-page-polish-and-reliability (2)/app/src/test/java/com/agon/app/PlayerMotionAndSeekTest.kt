package com.agon.app

import com.agon.app.graphics.BackdropMotion
import com.agon.app.ui.components.formatTime
import com.agon.app.ui.components.seekTargetMs
import com.agon.app.ui.theme.playerUiColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests for backdrop motion policy, high-contrast chrome and seek helpers. */
class PlayerMotionAndSeekTest {

    @Test
    fun backdropAnimatesOnlyWhilePlayingVisibleAndAllowed() {
        assertTrue(BackdropMotion.shouldAnimate(playing = true, visible = true, staticBackground = false, reducedMotion = false))
        assertFalse("paused", BackdropMotion.shouldAnimate(playing = false, visible = true, staticBackground = false, reducedMotion = false))
        assertFalse("not visible", BackdropMotion.shouldAnimate(playing = true, visible = false, staticBackground = false, reducedMotion = false))
        assertFalse("static option", BackdropMotion.shouldAnimate(playing = true, visible = true, staticBackground = true, reducedMotion = false))
        assertFalse("reduced motion", BackdropMotion.shouldAnimate(playing = true, visible = true, staticBackground = false, reducedMotion = true))
        assertFalse("static + reduced", BackdropMotion.shouldAnimate(playing = true, visible = true, staticBackground = true, reducedMotion = true))
    }

    @Test
    fun reducedMotionIsDetectedFromAZeroAnimatorScale() {
        assertTrue(BackdropMotion.isReducedMotion(0f))
        assertFalse(BackdropMotion.isReducedMotion(0.5f))
        assertFalse(BackdropMotion.isReducedMotion(1f))
    }

    @Test
    fun seekTargetClampsToTheTrackAndHandlesUnknownDuration() {
        assertEquals(0L, seekTargetMs(0f, 60_000L))
        assertEquals(30_000L, seekTargetMs(0.5f, 60_000L))
        assertEquals(60_000L, seekTargetMs(1f, 60_000L))
        assertEquals(60_000L, seekTargetMs(1.7f, 60_000L))
        assertEquals(0L, seekTargetMs(-0.4f, 60_000L))
        assertEquals(0L, seekTargetMs(0.5f, 0L))
        assertEquals(0L, seekTargetMs(0.5f, -1L))
    }

    @Test
    fun timeFormattingHandlesMinutesAndNegativeValues() {
        assertEquals("0:00", formatTime(0L))
        assertEquals("0:07", formatTime(7_400L))
        assertEquals("1:00", formatTime(60_000L))
        assertEquals("1:14", formatTime(74_999L))
        assertEquals("0:00", formatTime(-500L))
    }

    @Test
    fun highContrastChromeRaisesTextBorderAndContainerContrast() {
        val normal = playerUiColors(highContrast = false)
        val high = playerUiColors(highContrast = true)
        assertTrue("secondary text is more opaque", high.secondary.alpha > normal.secondary.alpha)
        assertTrue("inactive controls are more opaque", high.inactive.alpha > normal.inactive.alpha)
        assertTrue("borders are stronger", high.border.alpha > normal.border.alpha)
        assertTrue("active borders are stronger", high.borderStrong.alpha > normal.borderStrong.alpha)
        assertTrue("scrim is darker", high.scrim.alpha > normal.scrim.alpha)
        assertTrue("primary text is fully opaque", high.primary.alpha == 1f && normal.primary.alpha == 1f)
        assertTrue("high contrast containers sit on black instead of white", high.container.red < 0.1f && normal.container.red > 0.9f)
        assertTrue("high contrast secondary text clears 4.5:1 over the scrim", contrastOver(high.secondary.alpha, high.scrim.alpha) >= 4.5f)
        assertTrue("normal secondary text clears 4.5:1 over the scrim", contrastOver(normal.secondary.alpha, normal.scrim.alpha) >= 4.5f)
    }

    /** White text at [textAlpha] over black at [scrimAlpha] composited on a mid-bright background. */
    private fun contrastOver(textAlpha: Float, scrimAlpha: Float): Float {
        // Worst case: the brightest allowed palette corner (relative luminance 0.26).
        val background = 0.26f * (1f - scrimAlpha)
        val text = textAlpha + background * (1f - textAlpha)
        return (text + 0.05f) / (background + 0.05f)
    }
}
