package com.agon.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agon.app.data.ArtworkKey
import com.agon.app.data.ArtworkRepository
import com.agon.app.data.ArtworkResult
import com.agon.app.data.LyricGroup
import com.agon.app.data.LyricLine
import com.agon.app.data.LyricTrack
import com.agon.app.data.PaletteColors
import com.agon.app.data.SampleTracks
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LyricsUiState(
    val tracks: List<LyricTrack> = SampleTracks.tracks,
    val currentTrack: LyricTrack = SampleTracks.tracks.first(),
    val lyricGroups: List<LyricGroup> = emptyList(),
    val extractedPalette: PaletteColors = SampleTracks.tracks.first().fallbackPalette,
    val activePalette: PaletteColors = SampleTracks.tracks.first().fallbackPalette,
    val currentTimeMs: Long = 0L,
    val isPlaying: Boolean = true,
    val preparing: Boolean = false,
)

/**
 * Shared transport and lyrics state. The Player and the Lyrics page both read this state, but only
 * the Player owns its own preferences, artwork overrides, queue order and effects.
 */
class LyricsViewModel(application: Application) : AndroidViewModel(application) {

    private val initialTrack = SampleTracks.tracks.first()
    internal val artwork = ArtworkRepository(application)
    private val album = MutableStateFlow<ArtworkResult?>(null)
    private var extraction: Job? = null
    private var preparing: Job? = null

    private val _uiState = MutableStateFlow(
        LyricsUiState(
            currentTrack = initialTrack,
            lyricGroups = buildLyricGroups(initialTrack.lines),
            extractedPalette = initialTrack.fallbackPalette,
            activePalette = initialTrack.fallbackPalette,
        ),
    )
    val uiState: StateFlow<LyricsUiState> = _uiState.asStateFlow()

    init {
        extractTrackPalette(initialTrack)
    }

    fun selectTrack(track: LyricTrack) {
        _uiState.update { state ->
            state.copy(
                currentTrack = track,
                lyricGroups = buildLyricGroups(track.lines),
                currentTimeMs = 0L,
                isPlaying = true,
                preparing = true,
                extractedPalette = track.fallbackPalette,
                activePalette = track.fallbackPalette,
            )
        }
        extractTrackPalette(track)
        preparing?.cancel()
        preparing = viewModelScope.launch {
            delay(PREPARE_MS)
            _uiState.update { state ->
                if (state.currentTrack.id == track.id) state.copy(preparing = false) else state
            }
        }
    }

    fun nextTrack() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        val index = state.tracks.indexOfFirst { it.id == state.currentTrack.id }
        selectTrack(state.tracks[(index + 1 + state.tracks.size) % state.tracks.size])
    }

    fun previousTrack() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        if (state.currentTimeMs > 3000L) {
            seekTo(0L)
            return
        }
        val index = state.tracks.indexOfFirst { it.id == state.currentTrack.id }
        selectTrack(state.tracks[(index - 1 + state.tracks.size) % state.tracks.size])
    }

    fun togglePlayPause() {
        preparing?.cancel()
        _uiState.update { it.copy(isPlaying = !it.isPlaying, preparing = false) }
    }

    fun seekTo(timeMs: Long) {
        _uiState.update { state ->
            state.copy(currentTimeMs = timeMs.coerceIn(0L, state.currentTrack.durationMs.coerceAtLeast(0L)))
        }
    }

    fun advancePlayback(deltaMs: Long) {
        _uiState.update { state ->
            if (!state.isPlaying) return@update state
            val duration = state.currentTrack.durationMs
            if (duration <= 0L) return@update state
            val next = state.currentTimeMs + deltaMs
            // The Player host auto-advances (respecting Repeat) before the end is reached; the
            // Lyrics page runs its own clock and loops the track at the end.
            state.copy(currentTimeMs = if (next >= duration) 0L else next)
        }
    }

    /**
     * Raw cover results are shared with the Player without ever reading or writing the other
     * page's preset. Suspends until the extraction for [key] has settled.
     */
    internal suspend fun awaitAlbum(key: ArtworkKey): ArtworkResult =
        album.filterNotNull().first { it.key == key }

    private fun extractTrackPalette(track: LyricTrack) {
        extraction?.cancel()
        album.value = null
        val coverRes = track.coverResId ?: return
        extraction = viewModelScope.launch {
            val result = artwork.resolve(ArtworkKey.of(track), track.fallbackPalette)
            ensureActive()
            // Stale guard: publish only if the same track (and cover) is still selected.
            val current = _uiState.value.currentTrack
            if (current.id != track.id || current.coverResId != coverRes) return@launch
            album.value = result
            val extracted = (result as? ArtworkResult.Available)?.palette ?: track.fallbackPalette
            _uiState.update { state ->
                if (state.currentTrack.id != track.id) return@update state
                state.copy(extractedPalette = extracted, activePalette = extracted)
            }
        }
    }

    /** Groups main lines with their paired background vocal line. */
    private fun buildLyricGroups(lines: List<LyricLine>): List<LyricGroup> {
        val sorted = lines.sortedBy { it.startTime }
        val result = mutableListOf<LyricGroup>()
        var i = 0
        while (i < sorted.size) {
            val line = sorted[i]
            if (line.isBG) {
                if (result.isNotEmpty() && result.last().bgLine == null) {
                    val prev = result.removeAt(result.lastIndex)
                    result.add(prev.copy(bgLine = line))
                } else {
                    result.add(LyricGroup(result.size, line.copy(isBG = false)))
                }
                i++
                continue
            }
            val next = sorted.getOrNull(i + 1)
            if (next != null && next.isBG) {
                result.add(LyricGroup(result.size, line, next))
                i += 2
            } else {
                result.add(LyricGroup(result.size, line))
                i++
            }
        }
        return result
    }

    companion object {
        /** How long the transport shows its preparing state after a new track starts. */
        const val PREPARE_MS = 420L
    }
}
