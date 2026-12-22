package com.agon.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Looper
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import com.agon.app.data.ArtworkKey
import com.agon.app.data.ArtworkRepository
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.SampleTracks
import com.agon.app.graphics.AmllColorUtilities
import com.agon.app.viewmodel.LyricsViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

/** Native Skia exercises real image decoders and the reference Bitmap scaling and sampling. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtworkPipelineTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val tracks get() = SampleTracks.tracks
    private val fallback get() = checkNotNull(PaletteLibrary.find("amll_isolation_default")).colors

    // Let the Android main looper process Coil and ViewModel callbacks while a worker awaits them.
    private fun <T> load(block: suspend () -> T): T = runBlocking {
        withTimeout(15_000L) {
            val result = async(Dispatchers.Default) { block() }
            while (!result.isCompleted) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(5L)
            }
            result.await()
        }
    }

    @Test
    fun builtInCoversMatchTheReferenceAndSurviveBitmapEviction() {
        val repo = ArtworkRepository(app)
        for (track in tracks) {
            val key = ArtworkKey.of(track)
            val decoded = load { repo.resolve(key, track.fallbackPalette) }
            val original = BitmapFactory.decodeResource(app.resources, checkNotNull(track.coverResId))
            val expected = AmllColorUtilities.extractDominantPalette(original, track.fallbackPalette)
            original.recycle()
            assertEquals(expected, decoded.colors)
            assertNotEquals(track.fallbackPalette, decoded.colors)
            assertFalse(checkNotNull(decoded.bitmap).isRecycled)
            assertSame(decoded.bitmap, repo.cached(key)?.bitmap)
            SingletonImageLoader.get(app).memoryCache?.remove(key.imageKey)
            assertNull(repo.cached(key))
            assertSame(decoded.colors, load { repo.resolve(key, track.fallbackPalette) }.colors)
        }
    }

    @Test
    fun missingCorruptAndTransparentImagesAreNotCachedAsSuccesses() {
        val repo = ArtworkRepository(app)
        val track = tracks.first()
        val missing = ArtworkKey.of(track, "")
        assertNull(load { repo.resolve(missing, fallback) }.colors)

        val file = File(app.cacheDir, "cover.png")
        val key = ArtworkKey.of(track, file.toUri().toString())
        file.writeText("Not an image")
        assertNull(load { repo.resolve(key, fallback) }.bitmap)
        assertNull(repo.cached(key))
        writeSolidImage(file, Color.TRANSPARENT)
        assertNull(load { repo.resolve(key, fallback) }.colors)
        assertNull(repo.cached(key))
        writeSolidImage(file, Color.WHITE)
        val recovered = load { repo.resolve(key, fallback) }
        assertNotNull(recovered.bitmap)
        // White is scaled to the reference's 0.62 maximum luma, not used verbatim.
        assertEquals(Color.rgb(158, 158, 158), checkNotNull(recovered.colors).c1)
    }

    @Test
    fun aNewImageOnTheSameSongDoesNotReuseTheOldPalette() {
        val repo = ArtworkRepository(app)
        val keys = listOf(Color.RED, Color.BLUE).mapIndexed { index, color ->
            val file = File(app.cacheDir, "new-$index.png")
            writeSolidImage(file, color)
            ArtworkKey.of(tracks.first(), file.toUri().toString())
        }
        val red = load { repo.resolve(keys.first(), fallback) }
        val blue = load { repo.resolve(keys.last(), fallback) }
        assertEquals(Color.RED, AmllColorUtilities.mostChromatic(checkNotNull(red.colors)))
        assertEquals(Color.BLUE, AmllColorUtilities.mostChromatic(checkNotNull(blue.colors)))
        assertSame(red.colors, repo.cached(keys.first())?.colors)
    }

    @Test
    fun rapidSkipsPublishOnlyTheActiveAlbumAndIgnoreLyricPresets() {
        val vm = LyricsViewModel(app)
        try {
            repeat(25) { vm.nextTrack() }
            val selected = vm.uiState.value.currentTrack
            val key = ArtworkKey.of(selected)
            val album = load { vm.awaitAlbum(key) }
            assertEquals(key, album.key)
            assertNotNull(album.colors)
            assertEquals(album.colors, vm.uiState.value.extractedPalette)
            val fixed = checkNotNull(PaletteLibrary.find("true_black"))
            vm.updateSettings(vm.uiState.value.settings.copy(selectedPalettePresetId = fixed.id))
            assertEquals(fixed.colors, vm.uiState.value.activePalette)
            assertNotEquals(fixed.colors, album.colors)
            val overrideKey = ArtworkKey(selected.id, cover = tracks.last().coverResId)
            val alternate = load { vm.artwork.resolve(overrideKey, fallback) }
            assertTrue(alternate.colors != null && alternate.colors != album.colors)
            assertEquals(fixed.colors, vm.uiState.value.activePalette)
            assertEquals(album.colors, vm.uiState.value.extractedPalette)
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    private fun writeSolidImage(file: File, color: Int) {
        val image = Bitmap.createBitmap(112, 80, Bitmap.Config.ARGB_8888)
        image.eraseColor(color)
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }
}
