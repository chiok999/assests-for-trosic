package com.agon.app.viewmodel

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agon.app.data.ArtworkKey
import com.agon.app.data.LyricTrack
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.playerStore by preferencesDataStore("player_library")
private val favoriteIds = stringSetPreferencesKey("favorites")
private const val ART_PREFIX = "art:"

internal data class Library(
    val favorites: Set<String> = emptySet(),
    val overrides: Map<String, String> = emptyMap(),
    val loaded: Boolean = true,
) {
    fun keyFor(track: LyricTrack) = ArtworkKey.of(track, overrides[track.id])
}

internal data class Playback(val track: LyricTrack, val tracks: List<LyricTrack>, val playing: Boolean)
private fun LyricsUiState.transport() = Playback(currentTrack, tracks, isPlaying)
internal enum class Repeat { Off, All, One }

/** Player controls use the same transport as Lyrics. The library has an independent store;
 * no Player preference, override or effect is ever written to LyricSettings. */
internal class PlayerSession(
    private val context: Context,
    val source: LyricsViewModel,
    private val scope: CoroutineScope,
) {
    // Frame ticks should only recompose the seek control, not the cover or shader.
    val playback = source.uiState.map { it.transport() }.distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, source.uiState.value.transport())

    val library = context.playerStore.data.map { prefs ->
        val overrides = prefs.asMap().mapNotNull { (key, value) ->
            if (key.name.startsWith(ART_PREFIX) && value is String) {
                key.name.removePrefix(ART_PREFIX) to value
            } else null
        }.toMap()
        Library(prefs[favoriteIds].orEmpty(), overrides)
    }.catch { error ->
        if (error !is IOException) throw error
        emit(Library())
    }.stateIn(scope, SharingStarted.Eagerly, Library(loaded = false))

    var repeat by mutableStateOf(Repeat.Off)
        private set
    private var order by mutableStateOf<List<String>?>(null)
    val shuffled: Boolean get() = order != null

    fun queue(tracks: List<LyricTrack>): List<LyricTrack> {
        val current = order ?: return tracks
        return tracks.sortedBy { current.indexOf(it.id) }
    }

    fun shuffle() {
        val state = source.uiState.value
        val others = state.tracks.map { it.id }.filterNot { it == state.currentTrack.id }
        order = if (shuffled) null else listOf(state.currentTrack.id) + others.shuffled()
    }

    fun cycleRepeat() {
        repeat = Repeat.entries[(repeat.ordinal + 1) % Repeat.entries.size]
    }

    fun togglePlaying() {
        val state = source.uiState.value
        if (!state.isPlaying && state.currentTimeMs >= state.currentTrack.durationMs) source.seekTo(0)
        source.togglePlayPause()
    }

    fun skip(direction: Int, automatic: Boolean = false) {
        // Read the latest state, not a captured recomposition, when taps arrive in a burst.
        val state = source.uiState.value
        val tracks = queue(state.tracks)
        if (tracks.isEmpty()) return
        val index = tracks.indexOfFirst { it.id == state.currentTrack.id }
        when {
            automatic && repeat == Repeat.One -> source.seekTo(0)
            automatic && repeat == Repeat.Off && index == tracks.lastIndex -> {
                if (state.isPlaying) source.togglePlayPause()
                source.seekTo(state.currentTrack.durationMs)
            }
            else -> source.selectTrack(tracks[(index + direction + tracks.size) % tracks.size])
        }
    }

    fun favorite(track: LyricTrack) = save {
        context.playerStore.edit { prefs ->
            val ids = prefs[favoriteIds].orEmpty()
            prefs[favoriteIds] = if (track.id in ids) ids - track.id else ids + track.id
        }
    }

    fun changeArtwork(id: String, uri: String?) = save {
        context.playerStore.edit { prefs ->
            val key = stringPreferencesKey(ART_PREFIX + id)
            if (uri == null) prefs.remove(key) else prefs[key] = uri
        }
    }

    private fun save(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (_: IOException) {
                Toast.makeText(context, "Couldn’t save this change", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
