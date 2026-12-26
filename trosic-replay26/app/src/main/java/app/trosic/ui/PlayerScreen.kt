package app.trosic.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import app.trosic.audio.SoundtrackEffect
import app.trosic.data.ReplayData
import app.trosic.player.FilmView
import app.trosic.player.Haptic
import app.trosic.player.PlayerClock
import app.trosic.player.between
import app.trosic.player.hapticCues
import app.trosic.scenes.Timeline

// Trosic shell measurements.
private val SIDE = 22.dp
private val TOP = 102.dp          // 96.dp chrome + 6.dp
private val BOTTOM = 72.dp        // gesture reserve; the end actions sit here

/** The story player: the film on a uniformly scaled 1080 x 1920 canvas, plus its controls. */
@Composable
fun PlayerScreen(data: ReplayData) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { Settings(context.applicationContext) }
    val clock = rememberSaveable(saver = Saver({ it.position }, { PlayerClock(it) })) { PlayerClock() }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val cues = remember(data) { hapticCues(data) }

    LifecycleStartEffect(clock) {
        clock.visible = true
        onStopOrDispose {
            clock.visible = false
            clock.held = false
        }
    }
    SideEffect {
        clock.covered = settingsOpen
        view.keepScreenOn = clock.running
    }
    if (settings.sound) SoundtrackEffect(clock)

    fun feel(haptic: Haptic?) {
        if (haptic == null || !settings.haptics) return
        view.performHapticFeedback(
            when (haptic) {
                Haptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
                Haptic.TAP -> HapticFeedbackConstants.CONTEXT_CLICK
                Haptic.SLAM -> HapticFeedbackConstants.LONG_PRESS
            },
        )
    }

    // Frames are only requested while the film is playing: paused, ended or hidden costs nothing.
    LaunchedEffect(clock, clock.running) {
        if (!clock.running) return@LaunchedEffect
        var last = 0L
        while (clock.running) {
            withFrameNanos { now ->
                val delta = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                val before = clock.position
                // A long gap means the app was away: resume exactly where it stopped.
                clock.advance(if (delta > .25) 0.0 else delta)
                if (clock.position > before) feel(cues.between(before, clock.position))
            }
        }
    }
    // A jump by tapping is a scene change too.
    LaunchedEffect(clock.seeks) { if (clock.seeks > 0) feel(Haptic.TAP) }

    BackHandler(enabled = settingsOpen) { settingsOpen = false }

    Box(Modifier.fillMaxSize().background(Color(0xFF0E0D14))) {
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(start = SIDE, end = SIDE, top = TOP, bottom = BOTTOM),
            contentAlignment = Alignment.Center,
        ) {
            val scale = minOf(maxWidth / 1080.dp, maxHeight / 1920.dp)
            Box(
                Modifier
                    .size(1080.dp * scale, 1920.dp * scale)
                    .clip(RoundedCornerShape(16.dp))
                    .pointerInput(clock) {
                        detectTapGestures(
                            onPress = {
                                clock.held = true
                                tryAwaitRelease()
                                clock.held = false
                            },
                            onLongPress = {},          // a hold only pauses, it never navigates
                            onTap = {
                                if (clock.interrupted) clock.interrupted = false
                                else if (it.x < size.width * .3f) clock.previous()
                                else clock.next()
                            },
                        )
                    }
                    .semantics {
                        contentDescription = "${data.brand} ${data.title}, ${Timeline.SCENES[clock.sceneIndex].title}"
                    },
            ) {
                AndroidView(
                    factory = { FilmView(it, data, clock) { failed = true } },
                    modifier = Modifier.fillMaxSize(),
                    update = { it.reducedMotion = settings.reduceMotion },
                )
                if (failed) {
                    BasicText(
                        "This device can't draw the recap (OpenGL ES 3.0 is required).",
                        Modifier.align(Alignment.Center).padding(32.dp),
                        style = TextStyle(color = Color.White, fontSize = 16.sp),
                    )
                }
            }
        }
        GearButton({ settingsOpen = true }, Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = 12.dp))
        SceneProgress(clock, Modifier.padding(start = SIDE, end = SIDE, top = 68.dp))
        if (clock.ended) {
            EndActions(data, clock, settings.reduceMotion,
                Modifier.align(Alignment.BottomCenter).height(BOTTOM))
        }
        if (settingsOpen) SettingsPanel(settings) { settingsOpen = false }
    }
}
