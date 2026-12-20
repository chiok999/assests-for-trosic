// SPDX-License-Identifier: AGPL-3.0-only
// Added/modified 2026-12-20; see NOTICE.md and LICENSE.
package com.app.lyrics

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/** Each restart resets dt, so returning from the background cannot advance a spring by minutes. */
internal suspend fun Lifecycle.renderFrames(onFrame: (Double) -> Unit) {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        var previous = 0L
        while (true) withFrameNanos { now ->
            val dt = if (previous == 0L) 0.0 else ((now - previous) / 1_000_000_000.0).coerceIn(0.0, 0.1)
            previous = now
            onFrame(dt)
        }
    }
}

@Composable
fun rememberPlaybackPosition(snapshot: PlaybackSnapshot): State<Long> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state = remember { mutableLongStateOf(PlaybackClock.position(snapshot, SystemClock.elapsedRealtime())) }
    LaunchedEffect(snapshot, lifecycle) {
        state.longValue = PlaybackClock.position(snapshot, SystemClock.elapsedRealtime())
        if (snapshot.playing && !snapshot.buffering && snapshot.speed > 0.0) lifecycle.renderFrames {
            state.longValue = PlaybackClock.position(snapshot, SystemClock.elapsedRealtime())
        }
    }
    return state
}
