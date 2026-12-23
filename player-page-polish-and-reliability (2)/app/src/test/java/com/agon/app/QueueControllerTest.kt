package com.agon.app

import com.agon.app.data.SampleTracks
import com.agon.app.viewmodel.QueueController
import com.agon.app.viewmodel.Repeat
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests for the Player queue: shuffle, repeat, boundaries, reordering and removal. */
class QueueControllerTest {

    private val tracks = SampleTracks.tracks
    private val ids = tracks.map { it.id }

    @Test
    fun naturalOrderIsUsedUntilShuffled() {
        val queue = QueueController()
        assertEquals(ids, queue.tracks(tracks).map { it.id })
        assertFalse(queue.shuffleEnabled)
        assertEquals(Repeat.Off, queue.repeat)
    }

    @Test
    fun shuffleKeepsTheCurrentTrackFirstAndEveryTrackOnce() {
        val queue = QueueController()
        val current = ids[2]
        queue.toggleShuffle(tracks, current, Random(42))
        val shuffled = queue.tracks(tracks).map { it.id }
        assertEquals(current, shuffled.first())
        assertEquals(ids.size, shuffled.size)
        assertEquals(ids.toSet(), shuffled.toSet())
        assertTrue(queue.shuffleEnabled)

        queue.toggleShuffle(tracks, current, Random(42))
        assertFalse(queue.shuffleEnabled)
        assertEquals(ids, queue.tracks(tracks).map { it.id })
    }

    @Test
    fun nextAndPreviousWrapPredictablyAtBothBoundaries() {
        val queue = QueueController()
        val list = queue.tracks(tracks)
        assertEquals(ids[1], queue.next(list, ids[0])?.id)
        assertEquals(ids[0], queue.next(list, ids.last())?.id)
        assertEquals(ids.last(), queue.previous(list, ids[0])?.id)
        assertEquals(ids[ids.lastIndex - 1], queue.previous(list, ids.last())?.id)
    }

    @Test
    fun nextAndPreviousHandleEmptyQueuesAndUnknownCurrentTracks() {
        val queue = QueueController()
        assertNull(queue.next(emptyList(), "missing"))
        assertNull(queue.previous(emptyList(), "missing"))
        val list = queue.tracks(tracks)
        assertEquals(ids.first(), queue.next(list, "missing")?.id)
        assertEquals(ids.last(), queue.previous(list, "missing")?.id)
    }

    @Test
    fun moveReordersAndStopsAtTheBoundaries() {
        val queue = QueueController()
        assertFalse("first track cannot move up", queue.move(tracks, ids[0], -1))
        assertFalse("last track cannot move down", queue.move(tracks, ids.last(), 1))
        assertTrue(queue.move(tracks, ids[0], 1))
        assertEquals(listOf(ids[1], ids[0], ids[2], ids[3], ids[4]), queue.tracks(tracks).map { it.id })
        assertTrue(queue.move(tracks, ids[0], -1))
        assertEquals(ids, queue.tracks(tracks).map { it.id })
    }

    @Test
    fun removingTheCurrentTrackReturnsTheTrackThatTakesItsPlace() {
        val queue = QueueController()
        val next = queue.remove(tracks, ids[1], currentId = ids[1])
        assertEquals(ids[2], next?.id)
        assertEquals(listOf(ids[0], ids[2], ids[3], ids[4]), queue.tracks(tracks).map { it.id })
        assertEquals(setOf(ids[1]), queue.removed)
    }

    @Test
    fun removingTheLastTrackInTheQueueReturnsTheNewLastTrack() {
        val queue = QueueController()
        val next = queue.remove(tracks, ids.last(), currentId = ids.last())
        assertEquals(ids[ids.lastIndex - 1], next?.id)
    }

    @Test
    fun removingANonCurrentTrackKeepsTheCurrentTrack() {
        val queue = QueueController()
        assertNull(queue.remove(tracks, ids[3], currentId = ids[0]))
        assertEquals(ids.filterNot { it == ids[3] }, queue.tracks(tracks).map { it.id })
    }

    @Test
    fun removingEveryTrackEmptiesTheQueueAndRestoreBringsThemBack() {
        val queue = QueueController()
        ids.forEach { id -> queue.remove(tracks, id, currentId = ids[0]) }
        assertTrue(queue.tracks(tracks).isEmpty())
        assertNull(queue.next(queue.tracks(tracks), ids[0]))
        queue.restoreRemoved()
        assertEquals(ids, queue.tracks(tracks).map { it.id })
    }

    @Test
    fun removedTracksAreSkippedByNextAndPrevious() {
        val queue = QueueController()
        queue.remove(tracks, ids[1], currentId = ids[0])
        val list = queue.tracks(tracks)
        assertEquals(ids[2], queue.next(list, ids[0])?.id)
        assertEquals(ids[0], queue.previous(list, ids[2])?.id)
    }

    @Test
    fun repeatCyclesOffAllOneOff() {
        val queue = QueueController()
        assertEquals(Repeat.All, queue.cycleRepeat())
        assertEquals(Repeat.One, queue.cycleRepeat())
        assertEquals(Repeat.Off, queue.cycleRepeat())
    }

    @Test
    fun movingWhileShuffledKeepsTheShuffledOrder() {
        val queue = QueueController()
        queue.toggleShuffle(tracks, ids[0], Random(7))
        val shuffled = queue.tracks(tracks).map { it.id }
        assertTrue(queue.move(tracks, shuffled[1], 1))
        val moved = queue.tracks(tracks).map { it.id }
        assertEquals(shuffled[2], moved[1])
        assertEquals(shuffled[1], moved[2])
        assertTrue(queue.shuffleEnabled)
    }
}
