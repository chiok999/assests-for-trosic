package com.agon.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.annotation.DrawableRes
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.decode.BitmapFactoryDecoder
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.size.Precision
import coil3.size.Scale
import com.agon.app.graphics.AmllColorUtilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** A song can get a different picture without changing its id. Empty override means no art. */
internal data class ArtworkKey(
    val trackId: String,
    @param:DrawableRes val cover: Int? = null,
    val uri: String? = null,
) {
    val model: Any? get() = uri ?: cover

    // Distinguish the software cover from hardware thumbnails of the same image.
    val imageKey: MemoryCache.Key get() = MemoryCache.Key("album:1024:${uri ?: "res:$cover"}")

    companion object {
        fun of(track: LyricTrack, override: String? = null): ArtworkKey = when {
            override == null -> ArtworkKey(track.id, cover = track.coverResId)
            override.isBlank() -> ArtworkKey(track.id)
            else -> ArtworkKey(track.id, uri = override)
        }
    }
}

/** Publish the image and its colors atomically. Null colors are not a cached failure. */
internal data class Artwork(val key: ArtworkKey, val bitmap: Bitmap?, val colors: PaletteColors?)

internal class ArtworkRepository(private val context: Context) {
    // Coil owns the bitmaps. Only the four small ARGB stops are retained per artwork here.
    private val palettes = LruCache<ArtworkKey, PaletteColors>(64)
    private val loader by lazy { SingletonImageLoader.get(context) }
    // Use the same BitmapFactory path as the reference, including for non-seekable documents.
    private val decoder = BitmapFactoryDecoder.Factory()

    /** Synchronous memory look-up only, so re-entering Player needs no placeholder frame. */
    fun cached(key: ArtworkKey): Artwork? {
        val colors = palettes.get(key) ?: return null
        val value = loader.memoryCache?.get(key.imageKey) ?: return null
        val bitmap = (value.image as? BitmapImage)?.bitmap ?: return null
        return if (bitmap.isRecycled) null else Artwork(key, bitmap, colors)
    }

    suspend fun resolve(key: ArtworkKey, fallback: PaletteColors): Artwork {
        val unavailable = Artwork(key, null, null)
        val data = key.model ?: return unavailable
        cached(key)?.let { return it }
        return try {
            withTimeoutOrNull(8_000L) {
                withContext(Dispatchers.Default) {
                    val request = ImageRequest.Builder(context)
                        .data(data)
                        .memoryCacheKey(key.imageKey)
                        .decoderFactory(decoder)
                        .size(1024, 1024)
                        .precision(Precision.INEXACT)
                        .scale(Scale.FIT)
                        .allowHardware(false)
                        .allowRgb565(false)
                        .build()
                    val result = loader.execute(request) as? SuccessResult
                    val image = (result?.image as? BitmapImage)?.bitmap ?: return@withContext unavailable
                    ensureActive()
                    val colors = palettes.get(key) ?: extractVisibleSquare(image, fallback).also {
                        ensureActive()
                        // The reference returns the fallback object itself for a fully transparent
                        // image (fewer than four opaque samples). Don't cache or show a blank cover.
                        if (it === fallback) {
                            loader.memoryCache?.remove(key.imageKey)
                            return@withContext unavailable
                        }
                        palettes.put(key, it)
                    }
                    Artwork(key, image, colors)
                }
            } ?: unavailable
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Missing resources, stale document permissions, invalid bitmaps and network errors.
            unavailable
        } catch (_: OutOfMemoryError) {
            // Some image providers report implausible dimensions or supply a huge embedded bitmap.
            unavailable
        }
    }

    private fun extractVisibleSquare(bitmap: Bitmap, fallback: PaletteColors): PaletteColors {
        // Match ContentScale.Crop, including portraits from the document picker. Never recycle
        // the original: Coil or the outgoing cover transition can still be displaying it.
        val side = minOf(bitmap.width, bitmap.height)
        val square = if (bitmap.width == bitmap.height) bitmap else Bitmap.createBitmap(
            bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side,
        )
        return try {
            AmllColorUtilities.extractDominantPalette(square, fallback)
        } finally {
            if (square !== bitmap) square.recycle()
        }
    }
}
