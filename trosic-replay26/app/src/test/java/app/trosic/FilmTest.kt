package app.trosic

import app.trosic.data.DemoReplayRepository
import app.trosic.data.replayYearShown
import app.trosic.engine.SceneContext
import app.trosic.engine.odometerRoll
import app.trosic.engine.odometerSettleTime
import app.trosic.player.Haptic
import app.trosic.player.PlayerClock
import app.trosic.player.between
import app.trosic.player.hapticCues
import app.trosic.scenes.Timeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FilmTest {
    private val data = DemoReplayRepository().load()

    @Test fun twelveScenesInOrderAddUpTo72Seconds() {
        val durations = Timeline.SCENES.indices.map { Timeline.end(it) - Timeline.SCENES[it].start }
        val expected = listOf(6.0, 6.35, 6.45, 6.95, 6.2, 6.05, 3.75, 6.9, 5.1, 6.5, 3.75, 8.0)
        assertEquals(12, durations.size)
        expected.zip(durations).forEach { (want, got) -> assertEquals(want, got, 1e-9) }
        assertEquals(72.0, durations.sum(), 1e-9)
        assertEquals((1..12).toList(), Timeline.SCENES.map { it.id.take(2).toInt() })
    }

    @Test fun wipesAreOnTheEightMappedCutsOnly() {
        assertEquals(listOf(12.35, 18.8, 25.75, 31.95, 41.75, 48.65, 53.75, 64.0), Timeline.WIPES.map { it.cut })
        assertEquals(listOf(true, false, true, false, true, false, true, false), Timeline.WIPES.map { it.bars })
        assertEquals(10, Timeline.SCENES.drop(1).count { it.cut })
    }

    @Test fun everyInstantBuildsAndReducedMotionRemovesPunch() {
        for (reduced in listOf(false, true)) {
            val context = SceneContext(data, reduced)
            var t = 0.0
            while (t <= 72.0) {
                val frame = Timeline.frame(t, context)
                assertTrue("tiles at $t", frame.tiles.all { it.p.x.isFinite() && it.s.x.isFinite() && it.r.y.isFinite() })
                if (reduced) assertEquals(0.0, frame.look.punch, 0.0)
                t += 1.0 / 30
            }
        }
    }

    @Test fun textureLayersResolve() {
        val textures = SceneContext(data).textures
        assertEquals(22, textures.names.size)
        data.artists.forEach { assertTrue(textures.artist(it.key) >= 0) }
        data.songs.forEach { assertTrue(textures.cover(it.coverKey) >= 0) }
    }

    @Test fun derivedDemoValues() {
        assertEquals(132, data.dailyAverage)
        assertEquals("33½", data.daysNonStopLabel)
        assertEquals("11 PM", data.peakHourLabel)
        assertEquals("14 August", data.biggestDay.label)
    }

    @Test fun odometerDigitsSettleLeftToRight() {
        assertEquals(1.7, odometerSettleTime(5, 6, 1.7), 1e-9)
        assertTrue(odometerSettleTime(0, 6, 1.7) < odometerSettleTime(1, 6, 1.7))
        assertEquals(7.0 + 4, odometerRoll(0.0, 0, 6, 1.7, 4), 1e-9)
        assertEquals(4.0, odometerRoll(9.0, 0, 6, 1.7, 4), 1e-9)
    }

    private fun clock() = PlayerClock().apply { visible = true; ready = true }

    @Test fun holdingFreezesTheClock() {
        val clock = clock()
        clock.advance(1.0)
        clock.held = true
        clock.advance(5.0)
        assertEquals(1.0, clock.position, 1e-9)
    }

    @Test fun leftTapRestartsThenGoesBack() {
        val clock = clock()
        clock.jumpTo(3)
        clock.advance(2.0)
        clock.previous()
        assertEquals(3, clock.sceneIndex)
        assertEquals(0.0, clock.tLocal, 1e-9)
        clock.previous()
        assertEquals(2, clock.sceneIndex)
    }

    @Test fun filmEndsAndReplays() {
        val clock = clock()
        clock.jumpTo(11)
        clock.next()
        assertTrue(clock.ended)
        assertEquals(1f, clock.sceneProgress)
        clock.replay()
        assertEquals(0.0, clock.position, 0.0)
    }

    @Test fun hapticCuesFireOnceAndPreferTheStrongest() {
        val cues = hapticCues(data)
        assertEquals(Haptic.SLAM, cues.between(53.7, 53.76))
        assertNull(cues.between(1.0, 2.0))
    }

    @Test fun replayIsGatedToDecember() {
        assertEquals(2026, replayYearShown(LocalDate.of(2026, 12, 1)))
        assertNull(replayYearShown(LocalDate.of(2026, 11, 30)))
    }
}
