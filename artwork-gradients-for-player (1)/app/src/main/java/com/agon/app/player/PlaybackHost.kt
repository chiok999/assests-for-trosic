package com.agon.app.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.widget.Toast
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.agon.app.R
import com.agon.app.viewmodel.LyricsViewModel
import com.agon.app.viewmodel.Playback
import com.agon.app.viewmodel.PlayerSession
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** The demo recordings follow the original word-timing clock, including taps on lyric lines. */
internal data class Recording(@param:RawRes val audio: Int, @param:RawRes val waveform: Int)
internal val recordings = mapOf(
    "neon_rain" to Recording(R.raw.neon_rain, R.raw.neon_rain_levels),
    "midnight_glass" to Recording(R.raw.midnight_glass, R.raw.midnight_glass_levels),
    "ember_horizon" to Recording(R.raw.ember_horizon, R.raw.ember_horizon_levels),
    "pacific_drift" to Recording(R.raw.pacific_drift, R.raw.pacific_drift_levels),
)

@Composable
internal fun PlaybackHost(session: PlayerSession, playback: Playback, lyricsVisible: Boolean) {
    val vm = session.source
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current.applicationContext

    // The original LyricsScreen supplies its own frame clock, so never tick behind it.
    LaunchedEffect(playback.track.id, playback.playing, lyricsVisible, owner) {
        if (!playback.playing || lyricsVisible) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = withFrameMillis { it }
            while (true) {
                withFrameMillis { now ->
                    val elapsed = (now - last).coerceIn(0, 100)
                    last = now
                    val state = vm.uiState.value
                    if (state.currentTrack.id == playback.track.id && state.isPlaying) {
                        if (state.currentTimeMs + elapsed >= state.currentTrack.durationMs) {
                            session.skip(1, automatic = true)
                        } else vm.advancePlayback(elapsed)
                    }
                }
            }
        }
    }

    LaunchedEffect(owner, vm) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.uiState.map { it.currentTrack.id }.distinctUntilChanged().collectLatest { id ->
                val recording = recordings[id] ?: return@collectLatest // Imported lyrics have no audio.
                try {
                    playAlong(context, vm, id, recording.audio)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: IOException) {
                    Toast.makeText(context, "Recording unavailable", Toast.LENGTH_SHORT).show()
                } catch (_: IllegalStateException) {
                    Toast.makeText(context, "Playback unavailable", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private suspend fun playAlong(context: Context, vm: LyricsViewModel, id: String, @RawRes resource: Int) {
    val audio = MediaPlayer()
    val manager = context.getSystemService(AudioManager::class.java)
    val focus = AudioManager.OnAudioFocusChangeListener { change ->
        val state = vm.uiState.value
        if (change < 0 && state.currentTrack.id == id && state.isPlaying) vm.togglePlayPause()
    }
    try {
        audio.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        withContext(Dispatchers.IO) {
            context.resources.openRawResourceFd(resource).use {
                audio.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            audio.prepare()
        }
        audio.isLooping = true
        var previous = -1L
        var active = false
        vm.uiState.collect { state ->
            if (state.currentTrack.id != id) return@collect
            val time = state.currentTimeMs
            // Follow discontinuities only. Normal display frames must not seek the decoder.
            if (previous == -1L || time < previous || time - previous > 100 || active != state.isPlaying) {
                if (Build.VERSION.SDK_INT >= 26) audio.seekTo(time, MediaPlayer.SEEK_CLOSEST)
                else audio.seekTo(time.toInt())
            }
            previous = time
            if (state.isPlaying != active) {
                if (state.isPlaying) {
                    val granted = manager.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
                    active = granted == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                    if (active) audio.start() else vm.togglePlayPause()
                } else {
                    active = false
                    audio.pause()
                    manager.abandonAudioFocus(focus)
                }
            }
        }
    } finally {
        manager.abandonAudioFocus(focus)
        audio.release()
    }
}
