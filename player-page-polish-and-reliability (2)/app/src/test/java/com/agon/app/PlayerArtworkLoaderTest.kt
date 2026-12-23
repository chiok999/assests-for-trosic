package com.agon.app

import android.graphics.Bitmap
import android.graphics.Color
import com.agon.app.data.ArtworkKey
import com.agon.app.data.ArtworkResult
import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.UnavailableReason
import com.agon.app.viewmodel.PlayerArt
import com.agon.app.viewmodel.PlayerArtworkLoader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tests the Player's artwork state machine: stale-result guarding, holding the last stable
 * palette while loading, explicit unavailable results, retries, rapid skipping and returning to
 * a previous track. The resolver is controlled by gates so late responses can be delivered on
 * demand, and late responses deliberately ignore cancellation to exercise the key/token guard.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerArtworkLoaderTest {

    private class FakeArtworkSource {
        val calls = mutableListOf<Pair<ArtworkKey, Int>>()
        val gates = mutableMapOf<ArtworkKey, CompletableDeferred<ArtworkResult>>()
        val immediate = mutableMapOf<ArtworkKey, ArtworkResult>()

        suspend fun resolve(key: ArtworkKey, fallback: PaletteColors, attempt: Int): ArtworkResult {
            calls += key to attempt
            // Late responses ignore cancellation, like a provider that finishes its read anyway.
            gates[key]?.let { gate -> return withContext(NonCancellable) { gate.await() } }
            return immediate[key] ?: ArtworkResult.Unavailable(key, UnavailableReason.DecodeFailed)
        }
    }

    private fun palette(seed: Int): PaletteColors = PaletteColors(
        c0 = Color.rgb(seed, seed / 2, 40),
        c1 = Color.rgb(seed / 2, seed, 60),
        c2 = Color.rgb(20, seed / 3, seed),
        c3 = Color.rgb(seed / 3, 30, seed / 2),
    )

    private fun bitmap(color: Int): Bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    private fun withLoader(block: suspend (FakeArtworkSource, PlayerArtworkLoader) -> Unit) = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val source = FakeArtworkSource()
        val loader = PlayerArtworkLoader(
            scope = scope,
            cached = { null },
            resolve = source::resolve,
            defaultPalette = PaletteLibrary.defaultColors,
            slowDelayMs = 15L,
        )
        try {
            withTimeout(10_000L) { block(source, loader) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun lateResultForSkippedTrackNeverOverwritesCurrentArtworkOrPalette() = withLoader { source, loader ->
        val keyA = ArtworkKey("a", cover = 1)
        val keyB = ArtworkKey("b", cover = 2)
        val keyC = ArtworkKey("c", cover = 3)
        val paletteA = palette(200)
        val paletteB = palette(90)
        val paletteC = palette(240)
        val bitmapA = bitmap(Color.RED)
        val bitmapB = bitmap(Color.GREEN)
        val bitmapC = bitmap(Color.BLUE)
        source.immediate[keyA] = ArtworkResult.Available(keyA, bitmapA, paletteA)
        source.immediate[keyC] = ArtworkResult.Available(keyC, bitmapC, paletteC)
        val gateB = CompletableDeferred<ArtworkResult>()
        source.gates[keyB] = gateB

        // Track A is showing.
        loader.show(keyA)
        val shownA = loader.state.first { it.key == keyA && it.hasArtwork }
        assertEquals(paletteA, shownA.palette)

        // Skip to B: the response is delayed. The placeholder is backed by A's palette.
        loader.show(keyB)
        val loadingB = loader.state.first { it.key == keyB && it.loading }
        assertNull(loadingB.bitmap)
        assertEquals("the last stable palette is held while loading", paletteA, loadingB.palette)

        // Skip again to C before B answers.
        loader.show(keyC)
        val shownC = loader.state.first { it.key == keyC && it.hasArtwork }
        assertEquals(paletteC, shownC.palette)
        assertSame(bitmapC, shownC.bitmap)

        // B's late response finally arrives: it must not overwrite C's artwork or palette.
        gateB.complete(ArtworkResult.Available(keyB, bitmapB, paletteB))
        delay(200)
        val settled = loader.state.value
        assertEquals(keyC, settled.key)
        assertSame(bitmapC, settled.bitmap)
        assertEquals(paletteC, settled.palette)
        assertFalse(settled.loading)
        assertNull(settled.failure)
        assertNotEquals(paletteB, settled.palette)
    }

    @Test
    fun slowLoadShowsPaletteBackedPlaceholderThenPublishesNewArtwork() = withLoader { source, loader ->
        val keyA = ArtworkKey("a", cover = 1)
        val keyB = ArtworkKey("b", cover = 2)
        val paletteA = palette(200)
        val paletteB = palette(120)
        source.immediate[keyA] = ArtworkResult.Available(keyA, bitmap(Color.RED), paletteA)
        val gateB = CompletableDeferred<ArtworkResult>()
        source.gates[keyB] = gateB

        loader.show(keyA)
        loader.state.first { it.key == keyA && it.hasArtwork }

        loader.show(keyB)
        val loading = loader.state.first { it.key == keyB && it.loading }
        assertNull("artwork clears while fetching", loading.bitmap)
        assertEquals("background keeps the last stable palette", paletteA, loading.palette)

        val bitmapB = bitmap(Color.BLUE)
        gateB.complete(ArtworkResult.Available(keyB, bitmapB, paletteB))
        val loaded = loader.state.first { it.key == keyB && it.hasArtwork }
        assertSame(bitmapB, loaded.bitmap)
        assertEquals(paletteB, loaded.palette)
    }

    @Test
    fun missingArtworkPublishesDefaultPaletteAndExplicitFailure() = withLoader { _, loader ->
        val key = ArtworkKey("no-art", cover = null)
        loader.show(key)
        val state = loader.state.value
        assertEquals(key, state.key)
        assertNull(state.bitmap)
        assertEquals(PaletteLibrary.defaultColors, state.palette)
        assertEquals(UnavailableReason.NoArtwork, state.failure)
        assertTrue(state.failed)
        assertFalse(state.loading)
    }

    @Test
    fun unavailableResultsFallBackToTheDefaultPalette() = withLoader { source, loader ->
        val key = ArtworkKey("transparent", cover = 9)
        source.immediate[key] = ArtworkResult.Unavailable(key, UnavailableReason.Transparent)
        loader.show(key)
        val state = loader.state.first { it.key == key && it.failed }
        assertEquals(UnavailableReason.Transparent, state.failure)
        assertEquals(PaletteLibrary.defaultColors, state.palette)
        assertNull(state.bitmap)
    }

    @Test
    fun rapidSkippingPublishesOnlyTheLastTrack() = withLoader { source, loader ->
        val keys = (1..24).map { ArtworkKey("track-$it", cover = it) }
        keys.forEachIndexed { index, key ->
            source.immediate[key] = ArtworkResult.Available(key, bitmap(Color.rgb(index * 9, 40, 200 - index * 5)), palette(30 + index * 8))
        }
        keys.forEach { loader.show(it) }
        val last = keys.last()
        val settled = loader.state.first { it.key == last && it.hasArtwork }
        assertEquals(palette(30 + 23 * 8), settled.palette)
        delay(150)
        assertEquals(last, loader.state.value.key)
        assertEquals(palette(30 + 23 * 8), loader.state.value.palette)
    }

    @Test
    fun returningToAPreviousTrackUsesCachedArtworkWithoutWaiting() = withLoader { source, _ ->
        val keyA = ArtworkKey("a", cover = 1)
        val keyB = ArtworkKey("b", cover = 2)
        val paletteA = palette(200)
        val bitmapA = bitmap(Color.RED)
        val cached = mapOf(keyA to ArtworkResult.Available(keyA, bitmapA, paletteA))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val cachingLoader = PlayerArtworkLoader(
            scope = scope,
            cached = { cached[it] },
            resolve = source::resolve,
            defaultPalette = PaletteLibrary.defaultColors,
            slowDelayMs = 15L,
        )
        try {
            source.gates[keyB] = CompletableDeferred()
            cachingLoader.show(keyA)
            assertEquals(keyA, cachingLoader.state.value.key)
            assertSame(bitmapA, cachingLoader.state.value.bitmap)
            assertTrue("cached artwork must not be re-resolved", source.calls.none { it.first == keyA })

            cachingLoader.show(keyB)
            cachingLoader.state.first { it.key == keyB && it.loading }

            // Back to A: published synchronously from the cache, with no placeholder frame.
            cachingLoader.show(keyA)
            assertEquals(keyA, cachingLoader.state.value.key)
            assertSame(bitmapA, cachingLoader.state.value.bitmap)
            assertEquals(paletteA, cachingLoader.state.value.palette)
            assertFalse(cachingLoader.state.value.loading)
            assertTrue(source.calls.none { it.first == keyA })
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun repeatedArtworkChangesForTheSameTrackOnlyPublishTheLatest() = withLoader { source, loader ->
        val trackId = "same-song"
        val keys = listOf(
            ArtworkKey(trackId, uri = "content://covers/one"),
            ArtworkKey(trackId, uri = "content://covers/two"),
            ArtworkKey(trackId, uri = "content://covers/three"),
        )
        val gates = keys.map { key ->
            CompletableDeferred<ArtworkResult>().also { source.gates[key] = it }
        }
        keys.forEach { loader.show(it) }
        loader.state.first { it.key == keys.last() && it.loading }

        // Earlier responses arrive late and must be dropped.
        gates[0].complete(ArtworkResult.Available(keys[0], bitmap(Color.RED), palette(60)))
        gates[1].complete(ArtworkResult.Available(keys[1], bitmap(Color.GREEN), palette(120)))
        delay(150)
        assertEquals(keys.last(), loader.state.value.key)
        assertTrue(loader.state.value.loading)
        assertNull(loader.state.value.bitmap)

        val lastBitmap = bitmap(Color.BLUE)
        gates[2].complete(ArtworkResult.Available(keys[2], lastBitmap, palette(240)))
        val settled = loader.state.first { it.key == keys.last() && it.hasArtwork }
        assertSame(lastBitmap, settled.bitmap)
        assertEquals(palette(240), settled.palette)
    }

    @Test
    fun retryAfterFailureSkipsTheGracePeriodAndReloads() = withLoader { source, loader ->
        val key = ArtworkKey("flaky", cover = 4)
        source.immediate[key] = ArtworkResult.Unavailable(key, UnavailableReason.Timeout)
        loader.show(key)
        val failed = loader.state.first { it.key == key && it.failed }
        assertEquals(UnavailableReason.Timeout, failed.failure)
        assertEquals(PaletteLibrary.defaultColors, failed.palette)

        val bitmap = bitmap(Color.MAGENTA)
        source.immediate[key] = ArtworkResult.Available(key, bitmap, palette(180))
        loader.retry()
        val recovered = loader.state.first { it.key == key && it.hasArtwork }
        assertSame(bitmap, recovered.bitmap)
        assertEquals(palette(180), recovered.palette)
        assertEquals(listOf(key to 0, key to 1), source.calls)
    }

    @Test
    fun defaultPlayerArtUsesTheDefaultPalette() {
        val art = PlayerArt()
        assertEquals(PaletteLibrary.defaultColors, art.palette)
        assertNull(art.bitmap)
        assertFalse(art.loading)
        assertFalse(art.failed)
        assertFalse(art.hasArtwork)
    }
}
