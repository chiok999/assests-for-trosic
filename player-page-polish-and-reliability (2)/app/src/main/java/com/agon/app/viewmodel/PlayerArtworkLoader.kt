package com.agon.app.viewmodel

import android.graphics.Bitmap
import com.agon.app.data.ArtworkKey
import com.agon.app.data.ArtworkResult
import com.agon.app.data.PaletteColors
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.UnavailableReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the Player is currently showing.
 *
 * - [palette] is always a renderable palette: the last stable palette while a new cover is loading,
 *   the default palette when the current cover is unavailable.
 * - [bitmap] is null while loading or after a failure, which is what shows the palette-backed
 *   placeholder.
 */
internal data class PlayerArt(
    val key: ArtworkKey? = null,
    val bitmap: Bitmap? = null,
    val palette: PaletteColors = PaletteLibrary.defaultColors,
    val loading: Boolean = false,
    val failure: UnavailableReason? = null,
) {
    val failed: Boolean get() = failure != null
    val hasArtwork: Boolean get() = bitmap != null && failure == null
}

/**
 * Serialises artwork requests for the Player and guards every publication with the request key.
 *
 * - A new request cancels the previous one and bumps a generation token; results that arrive for
 *   an older token or key are dropped, so a late response can never overwrite the current artwork
 *   or its palette.
 * - Until a slow request settles, the last stable artwork and palette stay on screen; after
 *   [slowDelayMs] the artwork clears to the palette-backed placeholder with a loading indicator,
 *   still backed by the held palette, so the background never flashes or borrows wrong colours.
 * - Unavailable results publish the default palette and an explicit failure reason.
 */
internal class PlayerArtworkLoader(
    private val scope: CoroutineScope,
    private val cached: (ArtworkKey) -> ArtworkResult.Available?,
    private val resolve: suspend (ArtworkKey, PaletteColors, Int) -> ArtworkResult,
    private val defaultPalette: PaletteColors = PaletteLibrary.defaultColors,
    private val slowDelayMs: Long = DEFAULT_SLOW_DELAY_MS,
) {
    private val _state = MutableStateFlow(PlayerArt())
    val state: StateFlow<PlayerArt> = _state.asStateFlow()

    private var generation = 0L
    private var currentKey: ArtworkKey? = null
    private var currentAttempt = 0
    private var job: Job? = null

    /** Requests artwork for [key]. [attempt] > 0 is an explicit retry and skips the slow grace period. */
    fun show(key: ArtworkKey?, attempt: Int = 0) {
        if (key == currentKey && attempt == currentAttempt) {
            if (job?.isActive == true) return
            if (_state.value.key == key) return
        }
        job?.cancel()
        val token = ++generation
        currentKey = key
        currentAttempt = attempt
        if (key == null) return // Library preferences have not arrived yet; keep what is shown.
        if (key.model == null) {
            _state.value = PlayerArt(key = key, palette = defaultPalette, failure = UnavailableReason.NoArtwork)
            return
        }
        val hit = cached(key)
        if (hit != null) {
            _state.value = PlayerArt(key = key, bitmap = hit.bitmap, palette = hit.palette)
            return
        }
        job = scope.launch {
            if (attempt == 0) {
                delay(slowDelayMs)
                if (token != generation) return@launch
            }
            // Hold the last stable palette; only the artwork clears while the new cover loads.
            _state.update { it.copy(key = key, bitmap = null, loading = true, failure = null) }
            val result = resolve(key, defaultPalette, attempt)
            if (token != generation || currentKey != key) return@launch // Stale result: drop it.
            _state.value = when (result) {
                is ArtworkResult.Available ->
                    if (result.key == key) {
                        PlayerArt(key = key, bitmap = result.bitmap, palette = result.palette)
                    } else {
                        PlayerArt(key = key, palette = defaultPalette, failure = UnavailableReason.DecodeFailed)
                    }
                is ArtworkResult.Unavailable ->
                    PlayerArt(key = key, palette = defaultPalette, failure = result.reason)
            }
        }
    }

    /** Retries the current key immediately, replacing the failure placeholder with a spinner. */
    fun retry() {
        val key = currentKey ?: return
        show(key, currentAttempt + 1)
    }

    /** Drops any in-flight result; used when the Player is torn down. */
    fun cancel() {
        generation++
        job?.cancel()
        job = null
    }

    companion object {
        /** Grace period before the old artwork is replaced by the loading placeholder. */
        const val DEFAULT_SLOW_DELAY_MS = 400L
    }
}
