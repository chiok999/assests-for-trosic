package com.agon.app

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.agon.app.replay.data.Replay
import com.agon.app.replay.data.clock
import com.agon.app.replay.data.count
import com.agon.app.replay.engine.Art
import com.agon.app.replay.engine.Film
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real engine through Robolectric's native (Skia) graphics so every frame can be
 * compared against the HTML reference. Output lands in `app/build/replay-frames`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class ReplayRenderTest {

    private val times = listOf(
        0.0f, 1.0f, 2.2f, 3.55f, 5.0f, 6.2f, 8.55f, 10.2f, 11.5f, 13.55f, 15.7f, 17.5f, 20.25f,
        21.2f, 23.0f, 24.55f, 26.5f, 28.0f, 29.5f, 31.7f, 32.5f, 34.5f, 36.45f, 37.9f, 39.5f,
        41.25f, 42.9f, 44.5f, 46.85f, 48.7f, 50.5f, 52.65f, 54.5f, 57.0f, 60.0f, 60.7f, 62.5f,
        64.45f, 65.5f, 68.0f, 71.0f, 72.07f,
    )

    @Test
    fun timelineMatchesReference() {
        val stats = Replay.stats
        assertEquals(13, stats.chapters.size)
        assertEquals("2026", stats.year)
        assertEquals(72.072f, stats.duration, 0.0001f)
        val starts = listOf(0f, 5f, 10.2f, 15.7f, 21.2f, 26.5f, 32.5f, 37.9f, 42.9f, 48.7f, 54.5f, 60.7f, 65.5f)
        stats.chapters.forEachIndexed { i, chapter -> assertEquals(starts[i], chapter.t, 0.0001f) }
        assertEquals(0, stats.chapterIndex(4.999f))
        assertEquals(1, stats.chapterIndex(5f))
        assertEquals(12, stats.chapterIndex(65.5f))
        assertEquals(12, stats.chapterIndex(72.072f))
        assertEquals("48,213", count(stats.minutes))
        assertEquals("1:12", clock(stats.duration))
        assertEquals("0:05", clock(5f))
    }

    @Test
    fun rendersEveryScene() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val art = Art.load(context)
        val out = File("build/replay-frames")
        out.mkdirs()
        for (t in times) {
            val bmp = Bitmap.createBitmap(540, 960, Bitmap.Config.ARGB_8888)
            Film.paint(android.graphics.Canvas(bmp), art, t, 0f, true, 540f, 960f)
            assertTrue("frame $t is blank", !isBlank(bmp))
            FileOutputStream(File(out, String.format("t%06.2f.png", t))).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bmp.recycle()
        }
        // Landscape / tablet layout check for clipping and the `wide` variants.
        for (t in listOf(3.55f, 13.55f, 24.55f, 36.45f, 52.65f, 71.0f)) {
            val bmp = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
            Film.paint(android.graphics.Canvas(bmp), art, t, 0f, true, 1280f, 720f)
            assertTrue("wide frame $t is blank", !isBlank(bmp))
            FileOutputStream(File(out, String.format("wide-t%06.2f.png", t))).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bmp.recycle()
        }
    }

    @Test
    fun heroFramesForCardsAreInsideTheirChapter() {
        val stats = Replay.stats
        stats.chapters.forEachIndexed { i, chapter ->
            val end = stats.chapters.getOrNull(i + 1)?.t ?: stats.duration
            assertTrue("hero ${chapter.hero} outside chapter $i", chapter.hero in chapter.t..end)
        }
    }

    private fun isBlank(bmp: Bitmap): Boolean {
        val first = bmp.getPixel(0, 0)
        var same = 0
        var total = 0
        for (x in 0 until bmp.width step 17) {
            for (y in 0 until bmp.height step 17) {
                total++
                if (bmp.getPixel(x, y) == first) same++
            }
        }
        return same == total
    }
}
