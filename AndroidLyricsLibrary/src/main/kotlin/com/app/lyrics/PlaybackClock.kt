// SPDX-License-Identifier: AGPL-3.0-only
// Added/modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

/** Sample atomically from your player, using elapsedRealtime() for the timestamp. */
data class PlaybackSnapshot(
    val positionMs: Long,
    val sampledAtRealtimeMs: Long,
    val playing: Boolean,
    val speed: Double = 1.0,
    val durationMs: Long = Long.MAX_VALUE,
    val discontinuityId: Long = 0L,
    val buffering: Boolean = false,
) {
    init {
        require(positionMs >= 0 && sampledAtRealtimeMs >= 0 && durationMs >= 0)
        require(speed.isFinite() && speed >= 0.0)
    }
}
object PlaybackClock {
    fun position(snapshot: PlaybackSnapshot, realtimeMs: Long): Long {
        val elapsed = if (snapshot.playing && !snapshot.buffering) (realtimeMs - snapshot.sampledAtRealtimeMs).coerceAtLeast(0L) else 0L
        return (snapshot.positionMs.toDouble() + elapsed.toDouble() * snapshot.speed)
            .coerceIn(0.0, snapshot.durationMs.toDouble()).toLong()
    }
}
