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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** A song can get a different picture without changing its id. Blank override means "no art". */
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

/** Explicit outcome of an artwork request. Unavailable results are never cached as valid art. */
internal sealed interface ArtworkResult {
    val key: ArtworkKey

    data class Available(
        override val key: ArtworkKey,
        val bitmap: Bitmap,
        val palette: PaletteColors,
    ) : ArtworkResult

    data class Unavailable(
        override val key: ArtworkKey,
        val reason: UnavailableReason,
    ) : ArtworkResult
}

internal enum class UnavailableReason {
    /** The track has no artwork at all (removed or never had a cover). */
    NoArtwork,

    /** The provider did not answer within the request timeout. */
    Timeout,

    /** Missing resource, revoked document permission, corrupt data or a non-bitmap image. */
    DecodeFailed,

    /** The image decoded but has fewer than four opaque samples (fully transparent). */
    Transparent,

    /** The provider reported implausible dimensions or a huge embedded bitmap. */
    OutOfMemory,
}

/**
 * Loads artwork through Coil and extracts its 4-corner palette on a background dispatcher.
 *
 * Coil owns the bitmaps; only the four small ARGB stops are retained per artwork here. A palette is
 * stored only for artwork that actually decoded and had visible pixels, so transparent, corrupt,
 * missing and timed-out images always resolve to an explicit [ArtworkResult.Unavailable] and never
 * poison the cache for a later retry.
 */
internal class ArtworkRepository(private val context: Context) {

    private val palettes = LruCache<ArtworkKey, PaletteColors>(64)
    private val loader by lazy { SingletonImageLoader.get(context) }

    // Use the same BitmapFactory path as the reference, including for non-seekable documents.
    private val decoder = BitmapFactoryDecoder.Factory()

    /** Synchronous memory look-up only, so re-entering Player needs no placeholder frame. */
    fun cached(key: ArtworkKey): ArtworkResult.Available? {
        val colors = palettes.get(key) ?: return null
        val value = loader.memoryCache?.get(key.imageKey) ?: return null
        val bitmap = (value.image as? BitmapImage)?.bitmap ?: return null
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        return ArtworkResult.Available(key, bitmap, colors)
    }

    suspend fun resolve(
        key: ArtworkKey,
        fallback: PaletteColors,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    ): ArtworkResult {
        val data = key.model ?: return ArtworkResult.Unavailable(key, UnavailableReason.NoArtwork)
        cached(key)?.let { return it }
        return try {
            withTimeoutOrNull(timeoutMs) {
                withContext(Dispatchers.Default) { decode(key, data, fallback) }
            } ?: ArtworkResult.Unavailable(key, UnavailableReason.Timeout)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: OutOfMemoryError) {
            // Some image providers report implausible dimensions or supply a huge embedded bitmap.
            ArtworkResult.Unavailable(key, UnavailableReason.OutOfMemory)
        } catch (_: Exception) {
            // Missing resources, stale document permissions, invalid bitmaps and network errors.
            ArtworkResult.Unavailable(key, UnavailableReason.DecodeFailed)
        }
    }

    private suspend fun decode(key: ArtworkKey, data: Any, fallback: PaletteColors): ArtworkResult {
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
        val result = loader.execute(request)
        val image = (result as? SuccessResult)?.image as? BitmapImage
        val bitmap = image?.bitmap
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return ArtworkResult.Unavailable(key, UnavailableReason.DecodeFailed)
        }
        currentCoroutineContext().ensureActive()
        palettes.get(key)?.let { return ArtworkResult.Available(key, bitmap, it) }
        val colors = extractVisibleSquare(bitmap)
        currentCoroutineContext().ensureActive()
        if (colors == null) {
            // Fully transparent (fewer than four opaque samples). Never keep or cache it as valid.
            loader.memoryCache?.remove(key.imageKey)
            return ArtworkResult.Unavailable(key, UnavailableReason.Transparent)
        }
        palettes.put(key, colors)
        return ArtworkResult.Available(key, bitmap, colors)
    }

    private fun extractVisibleSquare(bitmap: Bitmap): PaletteColors? {
        // Match ContentScale.Crop, including portraits from the document picker. Never recycle
        // the original: Coil or the outgoing cover transition can still be displaying it.
        val side = minOf(bitmap.width, bitmap.height)
        val square = if (bitmap.width == bitmap.height) bitmap else Bitmap.createBitmap(
            bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side,
        )
        return try {
            AmllColorUtilities.extractDominantPalette(square)
        } finally {
            if (square !== bitmap) square.recycle()
        }
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 8_000L
    }
}
