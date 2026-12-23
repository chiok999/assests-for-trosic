package com.agon.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.agon.app.data.LyricTrack
import kotlin.random.Random

internal enum class Repeat { Off, All, One }

/**
 * Player-side queue ordering. The canonical track list stays in [LyricsViewModel] so the Lyrics
 * page is unaffected; shuffle, manual reordering and removal only change the order the Player
 * walks through that list. Every boundary wraps predictably, and removing the current track
 * returns the track that should play next.
 */
internal class QueueController {

    /** Explicit order of visible track ids, or null for the natural album order. */
    var order by mutableStateOf<List<String>?>(null)
        private set
    var shuffleEnabled by mutableStateOf(false)
        private set
    var repeat by mutableStateOf(Repeat.Off)
        private set
    var removed by mutableStateOf<Set<String>>(emptySet())
        private set

    /** The Player queue: ordered, without removed tracks, with newly added tracks appended. */
    fun tracks(all: List<LyricTrack>): List<LyricTrack> {
        val explicit = order
        val base = if (explicit == null) {
            all
        } else {
            val index = explicit.withIndex().associate { it.value to it.index }
            all.filter { it.id in index }.sortedBy { index.getValue(it.id) } + all.filter { it.id !in index }
        }
        return base.filterNot { it.id in removed }
    }

    fun toggleShuffle(all: List<LyricTrack>, currentId: String, random: Random = Random.Default) {
        if (shuffleEnabled) {
            shuffleEnabled = false
            order = null
            return
        }
        shuffleEnabled = true
        val visible = tracks(all).map { it.id }
        val others = visible.filterNot { it == currentId }.shuffled(random)
        val hidden = all.map { it.id }.filter { it !in visible && it !in removed }
        order = listOf(currentId) + others + hidden
    }

    fun cycleRepeat(): Repeat {
        repeat = Repeat.entries[(repeat.ordinal + 1) % Repeat.entries.size]
        return repeat
    }

    /** Next track in the queue, wrapping from the last track back to the first. */
    fun next(tracks: List<LyricTrack>, currentId: String): LyricTrack? {
        if (tracks.isEmpty()) return null
        val index = tracks.indexOfFirst { it.id == currentId }
        return if (index < 0) tracks.first() else tracks[(index + 1) % tracks.size]
    }

    /** Previous track in the queue, wrapping from the first track back to the last. */
    fun previous(tracks: List<LyricTrack>, currentId: String): LyricTrack? {
        if (tracks.isEmpty()) return null
        val index = tracks.indexOfFirst { it.id == currentId }
        return if (index < 0) tracks.last() else tracks[(index - 1 + tracks.size) % tracks.size]
    }

    /** Moves [id] by [delta] places inside the visible queue. Returns false at the boundaries. */
    fun move(all: List<LyricTrack>, id: String, delta: Int): Boolean {
        val visible = tracks(all).map { it.id }.toMutableList()
        val from = visible.indexOf(id)
        if (from < 0) return false
        val to = (from + delta).coerceIn(0, visible.lastIndex)
        if (to == from) return false
        visible.removeAt(from)
        visible.add(to, id)
        order = visible
        return true
    }

    /**
     * Removes [id] from the queue. When the removed track is the current one, returns the track
     * that should become current (the one that took its place, or the new first track).
     */
    fun remove(all: List<LyricTrack>, id: String, currentId: String): LyricTrack? {
        val before = tracks(all)
        removed = removed + id
        if (id != currentId) return null
        val after = tracks(all)
        if (after.isEmpty()) return null
        val index = before.indexOfFirst { it.id == id }
        return after.getOrNull(index.coerceIn(0, after.lastIndex)) ?: after.first()
    }

    fun restoreRemoved() {
        removed = emptySet()
    }
}
