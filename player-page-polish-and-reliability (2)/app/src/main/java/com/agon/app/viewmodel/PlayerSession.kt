package com.agon.app.viewmodel

import android.content.Context
import android.widget.Toast
import com.agon.app.data.Library
import com.agon.app.data.LyricTrack
import com.agon.app.data.PlayerSettings
import com.agon.app.data.PlayerStore
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class Playback(
    val track: LyricTrack,
    val tracks: List<LyricTrack>,
    val playing: Boolean,
    val preparing: Boolean = false,
)

private fun LyricsUiState.transport() = Playback(currentTrack, tracks, isPlaying, preparing)

/**
 * The Player's own state: queue order, shuffle / repeat, artwork overrides, favourites and player
 * preferences. Playback itself is shared with the Lyrics page through [LyricsViewModel].
 */
internal class PlayerSession(
    private val context: Context,
    val source: LyricsViewModel,
    private val scope: CoroutineScope,
) {
    private val store = PlayerStore(context)
    val queue = QueueController()

    // Frame ticks should only recompose the seek control, not the cover or the backdrop.
    val playback: StateFlow<Playback> = source.uiState.map { it.transport() }.distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, source.uiState.value.transport())

    val library: StateFlow<Library> = store.library
        .stateIn(scope, SharingStarted.Eagerly, Library(loaded = false))

    val settings: StateFlow<PlayerSettings> = store.settings
        .stateIn(scope, SharingStarted.Eagerly, PlayerSettings())

    /** Artwork + palette for the Player page, guarded against stale requests. */
    val artworkLoader = PlayerArtworkLoader(
        scope = scope,
        cached = { key -> source.artwork.cached(key) },
        resolve = { key, fallback, attempt ->
            // Share the normal cover decode with the Lyrics page; overrides and explicit retries
            // are Player-only and can never change the album palette the Lyrics page uses.
            if (key.cover != null && attempt == 0) {
                source.artwork.cached(key) ?: source.awaitAlbum(key)
            } else {
                source.artwork.resolve(key, fallback)
            }
        },
    )

    fun selectTrack(track: LyricTrack) {
        if (track.id != source.uiState.value.currentTrack.id) source.selectTrack(track)
    }

    fun togglePlaying() {
        val state = source.uiState.value
        if (!state.isPlaying && state.currentTimeMs >= state.currentTrack.durationMs) source.seekTo(0L)
        source.togglePlayPause()
    }

    /** Skips in the Player queue. Manual skips always wrap; automatic advance respects Repeat. */
    fun skip(direction: Int, automatic: Boolean = false) {
        // Read the latest state, not a captured recomposition, when taps arrive in a burst.
        val state = source.uiState.value
        val tracks = queue.tracks(state.tracks)
        if (tracks.isEmpty()) return
        val index = tracks.indexOfFirst { it.id == state.currentTrack.id }
        when {
            automatic && queue.repeat == Repeat.One -> source.seekTo(0L)
            automatic && queue.repeat == Repeat.Off && index == tracks.lastIndex -> {
                if (state.isPlaying) source.togglePlayPause()
                source.seekTo(state.currentTrack.durationMs)
            }
            else -> {
                val next = if (direction >= 0) {
                    queue.next(tracks, state.currentTrack.id)
                } else {
                    queue.previous(tracks, state.currentTrack.id)
                }
                if (next != null) source.selectTrack(next)
            }
        }
    }

    fun toggleShuffle(): Boolean {
        val state = source.uiState.value
        queue.toggleShuffle(state.tracks, state.currentTrack.id)
        return queue.shuffleEnabled
    }

    fun cycleRepeat(): Repeat = queue.cycleRepeat()

    fun moveInQueue(track: LyricTrack, delta: Int): Boolean =
        queue.move(source.uiState.value.tracks, track.id, delta)

    fun removeFromQueue(track: LyricTrack) {
        val state = source.uiState.value
        val next = queue.remove(state.tracks, track.id, state.currentTrack.id)
        if (next != null) {
            source.selectTrack(next)
        } else if (track.id == state.currentTrack.id && state.isPlaying) {
            source.togglePlayPause()
        }
    }

    fun restoreQueue() = queue.restoreRemoved()

    fun favorite(track: LyricTrack, favorite: Boolean) = save {
        store.setFavorite(track.id, favorite)
    }

    fun changeArtwork(trackId: String, uri: String?) = save {
        store.setArtworkOverride(trackId, uri)
    }

    fun updateSettings(transform: (PlayerSettings) -> PlayerSettings) = save {
        store.updateSettings(transform)
    }

    private fun save(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (_: IOException) {
                Toast.makeText(context, "Couldn't save this change", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
