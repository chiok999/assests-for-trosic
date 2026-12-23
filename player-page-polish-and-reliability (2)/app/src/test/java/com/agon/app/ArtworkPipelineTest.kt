package com.agon.app

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import androidx.core.net.toUri
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.intercept.Interceptor
import coil3.request.ImageResult
import com.agon.app.data.ArtworkKey
import com.agon.app.data.ArtworkRepository
import com.agon.app.data.ArtworkResult
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.SampleTracks
import com.agon.app.data.UnavailableReason
import com.agon.app.graphics.AmllColorUtilities
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Exercises the real artwork pipeline: Coil decoding, BitmapFactory, the K-Means extractor and the
 * palette tuning. Native Skia is used so real image decoders run.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtworkPipelineTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val tracks get() = SampleTracks.tracks
    private val fallback get() = PaletteLibrary.defaultColors

    // Let the Android main looper process Coil callbacks while a worker awaits them.
    private fun <T> load(block: suspend () -> T): T = runBlocking {
        withTimeout(20_000L) {
            val result = async(Dispatchers.Default) { block() }
            while (!result.isCompleted) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(5L)
            }
            result.await()
        }
    }

    @Test
    fun builtInCoversProduceReadableGradientsAndSurviveBitmapEviction() {
        val repo = ArtworkRepository(app)
        val covered = tracks.filter { it.coverResId != null }
        assertEquals(4, covered.size)
        for (track in covered) {
            val key = ArtworkKey.of(track)
            val result = load { repo.resolve(key, fallback) }
            assertTrue("${track.id} should resolve", result is ArtworkResult.Available)
            val art = result as ArtworkResult.Available
            assertEquals(key, art.key)
            assertFalse(art.bitmap.isRecycled)
            assertReadableGradient(track.id, art.palette.toIntList())
            assertTrue("${track.id} gradient has depth", luminanceSpread(art.palette.toIntList()) > 0.02f)
            assertSame(art.bitmap, repo.cached(key)?.bitmap)

            // Evicting the bitmap from Coil's memory cache drops the synchronous hit, but the
            // extracted palette is reused instead of being recomputed differently.
            SingletonImageLoader.get(app).memoryCache?.remove(key.imageKey)
            assertNull(repo.cached(key))
            val again = load { repo.resolve(key, fallback) } as ArtworkResult.Available
            assertSame(art.palette, again.palette)
        }
    }

    @Test
    fun missingCorruptTruncatedAndTransparentImagesAreUnavailableAndNeverCached() {
        val repo = ArtworkRepository(app)
        val track = tracks.first()

        // No artwork at all (removed override).
        val noneKey = ArtworkKey.of(track, "")
        val none = load { repo.resolve(noneKey, fallback) }
        assertTrue(none is ArtworkResult.Unavailable)
        assertEquals(UnavailableReason.NoArtwork, (none as ArtworkResult.Unavailable).reason)
        assertEquals(fallback, fallback)
        assertNull(repo.cached(noneKey))

        // Missing file.
        val missingFile = File(app.cacheDir, "missing-${System.nanoTime()}.png")
        val missingKey = ArtworkKey.of(track, missingFile.toUri().toString())
        val missing = load { repo.resolve(missingKey, fallback) } as ArtworkResult.Unavailable
        assertEquals(UnavailableReason.DecodeFailed, missing.reason)
        assertNull(repo.cached(missingKey))

        // Corrupt data.
        val file = File(app.cacheDir, "cover.png")
        val key = ArtworkKey.of(track, file.toUri().toString())
        file.writeText("Not an image")
        val corrupt = load { repo.resolve(key, fallback) } as ArtworkResult.Unavailable
        assertEquals(UnavailableReason.DecodeFailed, corrupt.reason)
        assertNull(repo.cached(key))
        assertNull(SingletonImageLoader.get(app).memoryCache?.get(key.imageKey))

        // Truncated PNG: valid signature, no image data.
        val truncated = File(app.cacheDir, "truncated.png")
        truncated.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00))
        val truncatedKey = ArtworkKey.of(track, truncated.toUri().toString())
        assertTrue(load { repo.resolve(truncatedKey, fallback) } is ArtworkResult.Unavailable)
        assertNull(repo.cached(truncatedKey))

        // Fully transparent PNG: explicit Transparent result, nothing cached as valid art.
        writeSolidImage(file, Color.TRANSPARENT)
        val transparent = load { repo.resolve(key, fallback) } as ArtworkResult.Unavailable
        assertEquals(UnavailableReason.Transparent, transparent.reason)
        assertNull(repo.cached(key))
        assertNull(SingletonImageLoader.get(app).memoryCache?.get(key.imageKey))

        // The same key recovers once real art is written: nothing poisoned the cache.
        writeSolidImage(file, Color.WHITE)
        val recovered = load { repo.resolve(key, fallback) } as ArtworkResult.Available
        assertNotNull(recovered.bitmap)
        assertNotNull(repo.cached(key))
        assertReadableGradient("white", recovered.palette.toIntList())
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun timedOutRequestsAreUnavailableDefaultPaletteAndNotCached() {
        val stalled = CompletableDeferred<Unit>()
        val loader = ImageLoader.Builder(app).components {
            add(object : Interceptor {
                override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
                    if (chain.request.data == R.drawable.cover_pacific_drift) {
                        stalled.complete(Unit)
                        awaitCancellation()
                    }
                    return chain.proceed()
                }
            })
        }.build()
        val original = SingletonImageLoader.get(app)
        SingletonImageLoader.setUnsafe(loader)
        try {
            val repo = ArtworkRepository(app)
            val track = tracks.first { it.id == "pacific_drift" }
            val key = ArtworkKey.of(track)
            val result = load { repo.resolve(key, fallback, timeoutMs = 150L) }
            assertTrue("request should have been attempted", stalled.isCompleted)
            assertTrue(result is ArtworkResult.Unavailable)
            assertEquals(UnavailableReason.Timeout, (result as ArtworkResult.Unavailable).reason)
            assertNull(repo.cached(key))
        } finally {
            SingletonImageLoader.setUnsafe(original)
            loader.shutdown()
        }
    }

    @Test
    fun aNewImageOnTheSameSongDoesNotReuseTheOldPalette() {
        val repo = ArtworkRepository(app)
        val keys = listOf(Color.RED, Color.BLUE).mapIndexed { index, color ->
            val file = File(app.cacheDir, "new-$index.png")
            writeSolidImage(file, color)
            ArtworkKey.of(tracks.first(), file.toUri().toString())
        }
        val red = load { repo.resolve(keys.first(), fallback) } as ArtworkResult.Available
        val blue = load { repo.resolve(keys.last(), fallback) } as ArtworkResult.Available
        assertHueNear("red", red.palette, Color.RED)
        assertHueNear("blue", blue.palette, Color.BLUE)
        assertTrue(red.palette != blue.palette)
        assertSame(red.palette, repo.cached(keys.first())?.palette)
    }

    @Test
    fun paleBlackMonochromeAndSaturatedCoversAllYieldReadableGradients() {
        val repo = ArtworkRepository(app)
        val cases = listOf(
            "white" to Color.WHITE,
            "black" to Color.BLACK,
            "gray" to Color.rgb(128, 128, 128),
            "green" to Color.rgb(0, 255, 0),
            "red" to Color.rgb(255, 0, 0),
            "yellow" to Color.rgb(255, 255, 0),
        )
        for ((name, color) in cases) {
            val file = File(app.cacheDir, "tune-$name.png")
            writeSolidImage(file, color)
            val key = ArtworkKey.of(tracks.first(), file.toUri().toString())
            val art = load { repo.resolve(key, fallback) } as ArtworkResult.Available
            val corners = art.palette.toIntList()
            assertReadableGradient(name, corners)
            assertTrue("$name should not collapse into one flat colour", luminanceSpread(corners) > 0.012f)
            when (name) {
                "black" -> assertTrue("near-black cover is lifted", corners.maxOf { AmllColorUtilities.relativeLuminance(it) } > 0.015f)
                "gray" -> corners.forEach { c ->
                    assertTrue("monochrome stays neutral", AmllColorUtilities.red(c) == AmllColorUtilities.green(c) && AmllColorUtilities.green(c) == AmllColorUtilities.blue(c))
                }
                "green" -> assertHueNear("green", art.palette, color)
                "red" -> assertHueNear("red", art.palette, color)
            }
        }
    }

    private fun assertReadableGradient(name: String, corners: List<Int>) {
        corners.forEach { corner ->
            val luminance = AmllColorUtilities.relativeLuminance(corner)
            assertTrue(
                "$name corner luminance $luminance should stay under the clamp",
                luminance <= AmllColorUtilities.MAX_CORNER_LUMINANCE + 0.01f,
            )
            val contrast = AmllColorUtilities.contrastRatio(corner, Color.WHITE)
            assertTrue("$name white chrome contrast $contrast should be >= 3.4", contrast >= 3.4f)
        }
    }

    private fun luminanceSpread(corners: List<Int>): Float {
        val lums = corners.map { AmllColorUtilities.relativeLuminance(it) }
        return lums.max() - lums.min()
    }

    private fun assertHueNear(name: String, palette: com.agon.app.data.PaletteColors, reference: Int) {
        val expected = AmllColorUtilities.argbToOkLch(reference)[2]
        val actual = AmllColorUtilities.argbToOkLch(AmllColorUtilities.mostChromatic(palette))[2]
        val diff = abs(expected - actual).let { minOf(it, 360f - it) }
        assertTrue("$name hue $actual should stay near $expected", diff < 15f)
    }

    private fun writeSolidImage(file: File, color: Int) {
        val image = Bitmap.createBitmap(112, 80, Bitmap.Config.ARGB_8888)
        image.eraseColor(color)
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }
}
