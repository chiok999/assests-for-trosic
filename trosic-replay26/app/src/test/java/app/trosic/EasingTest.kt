package app.trosic

import app.trosic.engine.easeBack
import app.trosic.engine.easeIn
import app.trosic.engine.easeInOut
import app.trosic.engine.easeOut
import app.trosic.engine.luminance
import app.trosic.engine.prog
import app.trosic.engine.rgb
import app.trosic.engine.rnd
import app.trosic.engine.shade
import app.trosic.engine.smooth
import app.trosic.engine.spring
import org.junit.Assert.assertEquals
import org.junit.Test

class EasingTest {
    private fun eq(expected: Double, actual: Double) = assertEquals(expected, actual, 1e-9)

    @Test fun curves() {
        eq(.5, smooth(.5))
        eq(.15625, smooth(.25))
        eq(.125, easeIn(.5))
        eq(.875, easeOut(.5))
        eq(.0625, easeInOut(.25))
        eq(.9375, easeInOut(.75))
        eq(1.0875, easeBack(.5))          // 1 + 2.7·(−0.125) + 1.7·0.25
        eq(0.0, easeBack(0.0))
        eq(1.0, easeBack(1.0))
        eq(1.0, spring(1.0))
        eq(0.0, spring(0.0))
    }

    @Test fun inputsAreClamped() {
        eq(0.0, prog(1.0, 2.0, 1.0))
        eq(1.0, prog(9.0, 2.0, 1.0))
        eq(1.0, smooth(4.0))
        eq(0.0, easeIn(-1.0))
    }

    @Test fun coloursAndNoise() {
        eq(1.0, luminance(rgb("#ffffff")))
        eq(.5, shade(rgb("#000000"), .5).r)
        eq(rnd(7, 3), rnd(7, 3))
    }
}
