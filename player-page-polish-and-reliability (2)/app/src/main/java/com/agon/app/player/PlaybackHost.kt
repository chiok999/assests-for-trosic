package com.agon.app.player

import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.agon.app.R
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession

/** Waveform level bytes (0..100 per column) for the built-in demo tracks. */
internal data class Recording(@param:RawRes val waveform: Int)

internal val recordings: Map<String, Recording> = mapOf(
    "neon_rain" to Recording(R.raw.neon_rain_levels),
    "midnight_glass" to Recording(R.raw.midnight_glass_levels),
    "ember_horizon" to Recording(R.raw.ember_horizon_levels),
    "pacific_drift" to Recording(R.raw.pacific_drift_levels),
)

/**
 * Advances the shared transport clock while the Player (or Library / Settings) is on screen.
 * The Lyrics page runs its own frame clock, so this host stays idle while lyrics are visible.
 * Ticking stops as soon as the app leaves the STARTED lifecycle state.
 */
@Composable
internal fun PlaybackHost(session: PlayerSession, playback: Playback, lyricsVisible: Boolean) {
    val vm = session.source
    val owner = LocalLifecycleOwner.current

    LaunchedEffect(playback.track.id, playback.playing, lyricsVisible, owner) {
        if (!playback.playing || lyricsVisible) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = withFrameMillis { it }
            while (true) {
                withFrameMillis { now ->
                    val elapsed = (now - last).coerceIn(0L, 100L)
                    last = now
                    val state = vm.uiState.value
                    if (state.currentTrack.id == playback.track.id && state.isPlaying) {
                        val duration = state.currentTrack.durationMs
                        if (duration > 0L && state.currentTimeMs + elapsed >= duration) {
                            session.skip(1, automatic = true)
                        } else {
                            vm.advancePlayback(elapsed)
                        }
                    }
                }
            }
        }
    }
}
