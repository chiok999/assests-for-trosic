package com.agon.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agon.app.data.Artwork
import com.agon.app.data.ArtworkKey
import com.agon.app.data.ArtworkRepository
import com.agon.app.data.LyricGroup
import com.agon.app.data.LyricLine
import com.agon.app.data.LyricParser
import com.agon.app.data.LyricSettings
import com.agon.app.data.LyricTrack
import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.SampleTracks
import com.agon.app.data.SettingsStore
import com.agon.app.graphics.AmllColorUtilities
import kotlinx.coroutines.Job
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
    val settings: LyricSettings = LyricSettings(),
    val currentTimeMs: Long = 0L,
    val isPlaying: Boolean = true,
    val importStatusMessage: String? = null,
)

class LyricsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val initialTrack = SampleTracks.tracks.first()
    internal val artwork = ArtworkRepository(application)
    private val album = MutableStateFlow<Artwork?>(null)
    private var extraction: Job? = null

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
        viewModelScope.launch {
            val saved = settingsStore.settingsFlow.first()
            _uiState.update { state ->
                state.copy(
                    settings = saved,
                    activePalette = resolveActivePalette(saved, state.extractedPalette),
                )
            }
        }
    }

    fun selectTrack(track: LyricTrack) {
        _uiState.update { state ->
            state.copy(
                currentTrack = track,
                lyricGroups = buildLyricGroups(track.lines),
                currentTimeMs = 0L,
                isPlaying = true,
                extractedPalette = track.fallbackPalette,
                activePalette = resolveActivePalette(state.settings, track.fallbackPalette),
            )
        }
        extractTrackPalette(track)
    }

    fun nextTrack() {
        val state = _uiState.value
        val idx = state.tracks.indexOfFirst { it.id == state.currentTrack.id }
        val next = state.tracks[(idx + 1) % state.tracks.size]
        selectTrack(next)
    }

    fun previousTrack() {
        val state = _uiState.value
        if (state.currentTimeMs > 3000L) {
            seekTo(0L)
            return
        }
        val idx = state.tracks.indexOfFirst { it.id == state.currentTrack.id }
        val prev = state.tracks[(idx - 1 + state.tracks.size) % state.tracks.size]
        selectTrack(prev)
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun seekTo(timeMs: Long) {
        _uiState.update { state ->
            state.copy(currentTimeMs = timeMs.coerceIn(0L, state.currentTrack.durationMs))
        }
    }

    fun advancePlayback(deltaMs: Long) {
        _uiState.update { state ->
            if (!state.isPlaying) return@update state
            val next = state.currentTimeMs + deltaMs
            if (next >= state.currentTrack.durationMs) {
                state.copy(currentTimeMs = 0L)
            } else {
                state.copy(currentTimeMs = next)
            }
        }
    }

    fun updateSettings(newSettings: LyricSettings) {
        _uiState.update { state ->
            state.copy(
                settings = newSettings,
                activePalette = resolveActivePalette(newSettings, state.extractedPalette),
            )
        }
        viewModelScope.launch {
            settingsStore.save(newSettings)
        }
    }

    fun importLyricsText(rawText: String, sourceLabel: String) {
        val parsed = LyricParser.parse(rawText)
        if (parsed.lines.isEmpty()) {
            _uiState.update { it.copy(importStatusMessage = "No valid lyric lines found.") }
            return
        }

        val lastEnd = parsed.lines.maxOf { it.endTime }
        val customTrack = LyricTrack(
            id = "custom_${System.currentTimeMillis()}",
            title = parsed.title ?: "Custom Lyrics",
            artist = parsed.artist ?: "$sourceLabel · ${parsed.formatLabel}",
            album = parsed.album ?: "Imported",
            durationMs = maxOf(10_000L, lastEnd + 3_000L),
            creditLine = "Imported as ${parsed.formatLabel} · ${parsed.lines.size} lines",
            coverResId = null,
            fallbackPalette = _uiState.value.activePalette,
            lines = parsed.lines,
            isCustom = true,
        )

        _uiState.update { state ->
            state.copy(
                tracks = listOf(customTrack) + state.tracks.filterNot { it.isCustom },
                currentTrack = customTrack,
                lyricGroups = buildLyricGroups(customTrack.lines),
                currentTimeMs = 0L,
                isPlaying = true,
                importStatusMessage = "Loaded ${parsed.lines.size} lines (${parsed.formatLabel}).",
            )
        }
        extractTrackPalette(customTrack)
    }

    fun clearImportStatus() {
        _uiState.update { it.copy(importStatusMessage = null) }
    }

    // Raw cover results are shared without ever reading or writing the other page's preset.
    internal suspend fun awaitAlbum(key: ArtworkKey): Artwork =
        album.filterNotNull().first { it.key == key }

    private fun extractTrackPalette(track: LyricTrack) {
        extraction?.cancel()
        album.value = null
        val coverRes = track.coverResId ?: return
        extraction = viewModelScope.launch {
            val result = artwork.resolve(ArtworkKey.of(track), track.fallbackPalette)
            ensureActive()
            val current = _uiState.value.currentTrack
            if (current.id != track.id || current.coverResId != coverRes) return@launch
            album.value = result
            val extracted = result.colors ?: track.fallbackPalette
            _uiState.update { state ->
                if (state.currentTrack.id != track.id) return@update state
                state.copy(
                    extractedPalette = extracted,
                    activePalette = resolveActivePalette(state.settings, extracted),
                )
            }
        }
    }

    /**
     * Picks the palette the background should show: the cover-extracted colours for "album",
     * otherwise a built-in or user-made gradient, then applies brightness / saturation tuning.
     */
    private fun resolveActivePalette(settings: LyricSettings, extracted: PaletteColors): PaletteColors {
        val id = settings.selectedPalettePresetId
        val base = if (id == PaletteLibrary.ALBUM_ID) {
            extracted
        } else {
            PaletteLibrary.resolve(id, settings.customPalettes)?.colors ?: extracted
        }
        return AmllColorUtilities.adjustPalette(base, settings.paletteBrightness, settings.paletteSaturation)
    }

    /**
     * Groups main lines with their paired background vocal line,
     * mirroring AMLL LyricLineGroupBase grouping rules.
     */
    private fun buildLyricGroups(lines: List<LyricLine>): List<LyricGroup> {
        val sorted = lines.sortedBy { it.startTime }
        val result = mutableListOf<LyricGroup>()
        var i = 0
        while (i < sorted.size) {
            val line = sorted[i]
            if (line.isBG) {
                // Attach standalone BG line to previous group if possible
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
}
