package com.agon.app

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.agon.app.replay.engine.Art
import com.agon.app.replay.engine.Film
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Renders the twelve scene handoffs so each matte can be compared with the reference. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class TransitionRenderTest {
    private val times = listOf(
        4.70f, 4.95f, 9.90f, 15.45f, 20.95f, 26.35f, 32.30f, 37.75f, 42.70f, 48.45f,
        54.25f, 60.45f, 65.25f, 65.45f,
    )

    @Test
    fun rendersTransitions() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val art = Art.load(context)
        val out = File("build/replay-frames")
        out.mkdirs()
        for (t in times) {
            val bmp = Bitmap.createBitmap(540, 960, Bitmap.Config.ARGB_8888)
            Film.paint(android.graphics.Canvas(bmp), art, t, 0f, true, 540f, 960f)
            FileOutputStream(File(out, String.format("x%06.2f.png", t))).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bmp.recycle()
        }
    }
}
