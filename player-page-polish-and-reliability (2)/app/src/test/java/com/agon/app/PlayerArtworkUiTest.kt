package com.agon.app

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.intercept.Interceptor
import coil3.request.ImageResult
import com.agon.app.data.PaletteLibrary
import com.agon.app.ui.components.rememberPlayerArt
import com.agon.app.viewmodel.LyricsViewModel
import com.agon.app.viewmodel.PlayerArt
import com.agon.app.viewmodel.PlayerSession
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

/**
 * End-to-end artwork test through the real Player effect: a delayed cover response for a skipped
 * track, a timeout followed by a retry, and the guarantee that the late response never overwrites
 * the current artwork or palette. No network or GPU is required.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerArtworkUiTest {

    private fun until(message: String, ready: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!ready() && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
            Thread.sleep(4) // allow the real background decoder to run
        }
        assertTrue(message, ready())
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun slowSkippedResponseIsIgnoredAndTimeoutCanBeRetried() {
        val app = RuntimeEnvironment.getApplication()
        val delayed = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val returned = CompletableDeferred<Unit>()
        val stalled = CompletableDeferred<Unit>()
        val loader = ImageLoader.Builder(app).components {
            add(object : Interceptor {
                override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
                    when (chain.request.data) {
                        R.drawable.cover_midnight_glass -> {
                            val result = chain.proceed()
                            delayed.complete(Unit)
                            // Simulate a provider that ignores cancellation until its read completes.
                            withContext(NonCancellable) { release.await() }
                            returned.complete(Unit)
                            return result
                        }
                        R.drawable.cover_pacific_drift -> if (stalled.complete(Unit)) awaitCancellation()
                    }
                    return chain.proceed()
                }
            })
        }.build()
        val original = SingletonImageLoader.get(app)
        SingletonImageLoader.setUnsafe(loader)
        ShadowChoreographer.setPaused(true)
        val host = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = host.get()
            val vm = ViewModelProvider(activity)[LyricsViewModel::class.java]
            val session = PlayerSession(app, vm, activity.lifecycleScope)
            val displayed = mutableListOf<PlayerArt>()
            var retry: () -> Unit = { error("No active player") }
            activity.setContent {
                val library by session.library.collectAsStateWithLifecycle()
                val playback by session.playback.collectAsStateWithLifecycle()
                val key = if (library.loaded) library.keyFor(playback.track) else null
                var attempt by remember(key) { mutableIntStateOf(0) }
                val art = rememberPlayerArt(session, key, attempt)
                SideEffect {
                    retry = { attempt++ }
                    if (displayed.lastOrNull() != art) displayed.add(art)
                }
            }

            // 1. First cover loads normally.
            until("First cover") { displayed.lastOrNull()?.hasArtwork == true }
            val first = displayed.last().palette
            assertNotEquals(PaletteLibrary.defaultColors, first)

            // 2. Skip to Midnight Glass, whose response is delayed.
            vm.nextTrack()
            until("Slow cover") { delayed.isCompleted && displayed.last().loading }
            assertEquals("the last stable palette is held while loading", first, displayed.last().palette)
            assertFalse(displayed.last().hasArtwork)
            val start = displayed.size

            // 3. Skip again before the delayed response arrives.
            vm.nextTrack()
            until("Third cover") { displayed.last().hasArtwork && displayed.last().palette != first }
            val third = displayed.last().palette
            assertEquals("ember_horizon", displayed.last().key?.trackId)
            assertEquals(third, vm.uiState.value.extractedPalette)

            // 4. The late response finally arrives: it must be dropped.
            release.complete(Unit)
            until("Late result") { returned.isCompleted }
            shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS)
            val afterStart = displayed.drop(start)
            assertEquals("the late result must not overwrite the current palette", third, displayed.last().palette)
            assertEquals("ember_horizon", displayed.last().key?.trackId)
            assertTrue(displayed.last().hasArtwork)
            assertTrue(
                "only the held palette and the new palette may be shown",
                afterStart.all { it.palette == first || it.palette == third },
            )
            assertTrue(
                "no artwork from the skipped track may be published",
                afterStart.none { it.hasArtwork && it.key?.trackId == "midnight_glass" },
            )
            assertEquals("the shared album palette is not overwritten either", third, vm.uiState.value.extractedPalette)

            // 5. Skip to a cover that never answers: the request times out to the default palette.
            vm.nextTrack()
            until("Fourth request") { stalled.isCompleted }
            shadowOf(Looper.getMainLooper()).idleFor(8_100, TimeUnit.MILLISECONDS)
            until("Default after timeout") { displayed.last().failed }
            assertEquals(PaletteLibrary.defaultColors, displayed.last().palette)
            assertFalse(displayed.last().hasArtwork)

            // 6. Retry recovers the real cover.
            retry()
            until("Cover after retry") { displayed.last().hasArtwork }
            assertNotEquals(PaletteLibrary.defaultColors, displayed.last().palette)
            assertEquals("pacific_drift", displayed.last().key?.trackId)
        } finally {
            release.complete(Unit)
            host.pause().stop().destroy()
            SingletonImageLoader.setUnsafe(original)
            loader.shutdown()
            ShadowChoreographer.setPaused(false)
        }
    }
}
