package com.agon.app.replay

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.agon.app.replay.data.Replay
import com.agon.app.replay.data.pad
import com.agon.app.replay.engine.Art
import com.agon.app.replay.engine.Film
import java.io.File
import java.io.FileOutputStream

/** Still export, matching the reference “Save card / Current frame / Final poster” menu. */
object CardExporter {

    enum class Kind { CARD, FRAME, POSTER }

    fun render(art: Art, time: Float, width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Film.paint(Canvas(bmp), art, time, 0f, true, width.toFloat(), height.toFloat())
        return bmp
    }

    fun fileName(kind: Kind, chapter: Int, time: Float): String {
        val key = when (kind) {
            Kind.FRAME -> "frame-${Math.round(time * 1000)}"
            Kind.POSTER -> "poster"
            Kind.CARD -> if (chapter == 12) "poster" else "card-${pad(chapter + 1)}"
        }
        return "bitchord-replay-${Replay.stats.year}-$key.png"
    }

    /** The hero frame the reference captures for each chapter. */
    fun heroTime(kind: Kind, chapter: Int, time: Float): Float {
        val chapters = Replay.stats.chapters
        val i = if (kind == Kind.POSTER) chapters.lastIndex else chapter
        var t = chapters[i].hero
        if (i == 0 && time < 1.3f) t = 0f
        if (i == 5) t = 26.5f + minOf(3, ((time - 26.5f) / 1.5f).toInt()) * 1.5f + 0.97f
        return t
    }

    fun save(context: Context, bitmap: Bitmap, name: String): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BitChord")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return null
            context.contentResolver.openOutputStream(uri)?.use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            } ?: return null
            "Pictures/BitChord"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "BitChord")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, name)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.parent
        }
    }
}
