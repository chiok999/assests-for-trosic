package com.agon.app.replay

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.agon.app.replay.data.Replay
import com.agon.app.replay.engine.Art
import com.agon.app.replay.engine.clamp

/**
 * Playback clock and transport, mirroring `src/engine/engine.ts`.
 *
 * The clock is absolute time in seconds; every scene is a pure function of it, so seeking,
 * scrubbing backwards and rendering stills all produce identical choreography.
 *
 * INTEGRATION POINT (audio): the reference plays `src/assets/replay26.mp3` and reads its
 * baked envelope from `spectrum.bin`. The mp3 is absent from the published source tree, so
 * if `app/src/main/assets/replay26.mp3` is present it is used as the soundtrack and the
 * mute / volume controls drive it; otherwise playback runs silently off the frame clock and
 * the beat response comes from the regenerated envelope only.
 */
class ReplayController(context: Context) {

    val stats = Replay.stats
    val duration = stats.duration

    var art by mutableStateOf<Art?>(null)
    var time by mutableFloatStateOf(0f)
        private set
    var playing by mutableStateOf(false)
        private set
    var idle by mutableFloatStateOf(0f)
        private set

    /** Slow drift animation shown before the viewer first interacts, as in the reference. */
    var cover by mutableStateOf(true)
        private set

    var volume by mutableFloatStateOf(0.75f)
        private set
    var mutedValue by mutableStateOf(false)
        private set

    val muted: Boolean get() = mutedValue || volume == 0f
    val ended: Boolean get() = time >= duration - 0.001f
    val chapter: Int get() = stats.chapterIndex(time)

    private var player: MediaPlayer? = null
    private val appContext = context.applicationContext
    var silent = true
        private set

    fun attachArt(loaded: Art) {
        art = loaded
        if (loaded.hasSoundtrack) openSoundtrack()
    }

    private fun openSoundtrack() {
        runCatching {
            val afd = appContext.assets.openFd("replay26.mp3")
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            mp.prepare()
            mp.setVolume(volume, volume)
            player = mp
            silent = false
        }
    }

    /** Advances the film by [dt] seconds, or drifts the idle cover when paused. */
    fun tick(dt: Float) {
        if (playing) {
            val next = time + dt
            if (next >= duration) {
                time = duration
                pause()
            } else {
                time = next
            }
        } else if (cover) {
            idle += dt
        }
    }

    fun play() {
        if (playing) return
        if (time >= duration - 0.01f) seek(0f)
        cover = false
        playing = true
        player?.let {
            runCatching {
                it.seekTo((time * 1000).toInt())
                it.start()
            }
        }
    }

    fun pause() {
        playing = false
        cover = false
        player?.let { runCatching { if (it.isPlaying) it.pause() } }
    }

    fun toggle() = if (playing) pause() else play()

    fun seek(position: Float) {
        cover = false
        time = clamp(position, 0f, duration)
        if (time >= duration) playing = false
        player?.let { runCatching { it.seekTo((time * 1000).toInt()) } }
    }

    fun jump(index: Int) {
        val i = if (index >= stats.chapters.size) 0 else index.coerceAtLeast(0)
        seek(stats.chapters[i].t)
        play()
    }

    fun restart() {
        seek(0f)
        play()
    }

    fun updateVolume(value: Float) {
        volume = clamp(value)
        mutedValue = value == 0f
        applyVolume()
    }

    fun setMuted(value: Boolean) {
        if (!value && volume == 0f) volume = 0.75f
        mutedValue = value
        applyVolume()
    }

    private fun applyVolume() {
        val v = if (muted) 0f else volume
        player?.let { runCatching { it.setVolume(v, v) } }
    }

    fun release() {
        player?.let { runCatching { it.release() } }
        player = null
    }
}
