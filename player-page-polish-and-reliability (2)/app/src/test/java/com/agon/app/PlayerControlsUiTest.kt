package com.agon.app

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.agon.app.data.PaletteLibrary
import com.agon.app.data.SampleTracks
import com.agon.app.data.UnavailableReason
import com.agon.app.ui.components.PlayerArtwork
import com.agon.app.ui.components.TransportControls
import com.agon.app.ui.components.WaveformSeekBar
import com.agon.app.ui.components.rememberPlayerHaptics
import com.agon.app.ui.theme.playerUiColors
import com.agon.app.viewmodel.PlayerArt
import com.agon.app.viewmodel.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Compose UI tests for the Player's accessible controls: TalkBack state on the waveform seek bar
 * and transport, drag-to-seek committing on release, and the artwork placeholder states.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerControlsUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val waveform = ByteArray(48) { index -> (10 + (index * 7) % 90).toByte() }

    @Test
    fun seekBarAnnouncesPositionDurationAndOffersAccessibilityActions() {
        var seeked: Long? = null
        rule.setContent {
            WaveformSeekBar(
                trackId = "neon_rain",
                title = "Neon Rain",
                elapsedMs = 12_000L,
                durationMs = 68_000L,
                waveform = null,
                colors = playerUiColors(false),
                haptics = rememberPlayerHaptics(true),
                onSeek = { seeked = it },
                onScrub = {},
            )
        }
        val node = rule.onNodeWithContentDescription("Seek within Neon Rain")
        node.assertExists()
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0:12 of 1:08"))
        node.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))

        node.performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        rule.runOnIdle { assertEquals(34_000L, seeked) }

        val actions = node.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val labels = actions.map { it.label }
        assertTrue("forward action", "Forward 10 seconds" in labels)
        assertTrue("back action", "Back 10 seconds" in labels)
        rule.runOnUiThread { actions.first { it.label == "Forward 10 seconds" }.action() }
        rule.runOnIdle { assertEquals(22_000L, seeked) }
        rule.runOnUiThread { actions.first { it.label == "Back 10 seconds" }.action() }
        rule.runOnIdle { assertEquals(2_000L, seeked) }
    }

    @Test
    fun seekBarWithUnknownDurationDisablesSeekingGracefully() {
        rule.setContent {
            WaveformSeekBar(
                trackId = "live",
                title = "Live Stream",
                elapsedMs = 0L,
                durationMs = 0L,
                waveform = null,
                colors = playerUiColors(false),
                haptics = rememberPlayerHaptics(true),
                onSeek = {},
                onScrub = {},
            )
        }
        val node = rule.onNodeWithContentDescription("Seek within Live Stream")
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Duration unknown, seeking unavailable"))
        node.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        rule.onAllNodesWithText("Duration unknown").assertCountEquals(1)
        rule.onAllNodesWithText("--:--").assertCountEquals(1)
    }

    @Test
    fun draggingShowsTheTargetTimestampAndOnlyCommitsOnRelease() {
        var committed: Long? = null
        var scrubbing: Long? = null
        var scrubEvents = 0
        rule.setContent {
            WaveformSeekBar(
                trackId = "neon_rain",
                title = "Neon Rain",
                elapsedMs = 0L,
                durationMs = 68_000L,
                waveform = waveform,
                colors = playerUiColors(false),
                haptics = rememberPlayerHaptics(true),
                onSeek = { committed = it },
                onScrub = {
                    scrubbing = it
                    scrubEvents++
                },
            )
        }
        val node = rule.onNodeWithContentDescription("Seek within Neon Rain")
        node.performTouchInput {
            down(Offset(width * 0.25f, centerY))
            moveTo(Offset(width * 0.5f, centerY))
            moveTo(Offset(width * 0.75f, centerY))
        }
        rule.runOnIdle {
            assertNull("seeking must not commit before release", committed)
            assertNotNull("scrubbing target is reported while dragging", scrubbing)
            assertTrue("target near 0:51, was $scrubbing", scrubbing!! in 50_500L..51_500L)
            assertTrue("scrub callbacks were delivered", scrubEvents >= 3)
        }
        // The target timestamp is shown both in the bubble and in the elapsed label.
        rule.onAllNodesWithText("0:51").assertCountEquals(2)

        node.performTouchInput { up() }
        rule.runOnIdle {
            assertNotNull("release commits the seek", committed)
            assertTrue("committed near 0:51, was $committed", committed!! in 50_500L..51_500L)
            assertNull("scrubbing ends on release", scrubbing)
        }
    }

    @Test
    fun transportExposesPlayPauseShuffleRepeatAndDisabledSkipStates() {
        var playing by mutableStateOf(true)
        var preparing by mutableStateOf(false)
        rule.setContent {
            Column {
                TransportControls(
                    playing = playing,
                    preparing = preparing,
                    shuffled = true,
                    repeat = Repeat.One,
                    canSkip = false,
                    colors = playerUiColors(false),
                    onPlayPause = {},
                    onPrevious = {},
                    onNext = {},
                    onShuffle = {},
                    onRepeat = {},
                )
            }
        }
        rule.onNodeWithContentDescription("Pause")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Playing"))
        rule.onNodeWithContentDescription("Shuffle")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "On"))
        rule.onNodeWithContentDescription("Repeat")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "One"))
        rule.onNodeWithContentDescription("Previous track").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Next track").assertIsNotEnabled()

        // Preparing shows a loading state on the focal Play/Pause control.
        rule.runOnIdle { preparing = true }
        rule.onNodeWithContentDescription("Pause")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Preparing playback"))

        // Paused swaps to Play and reports Paused.
        rule.runOnIdle {
            preparing = false
            playing = false
        }
        rule.onNodeWithContentDescription("Play")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Paused"))
    }

    @Test
    fun transportEnablesSkipWhenTheQueueHasMoreThanOneTrack() {
        rule.setContent {
            TransportControls(
                playing = false,
                preparing = false,
                shuffled = false,
                repeat = Repeat.Off,
                canSkip = true,
                colors = playerUiColors(true),
                onPlayPause = {},
                onPrevious = {},
                onNext = {},
                onShuffle = {},
                onRepeat = {},
            )
        }
        rule.onNodeWithContentDescription("Previous track").assertIsEnabled()
        rule.onNodeWithContentDescription("Next track").assertIsEnabled()
        rule.onNodeWithContentDescription("Shuffle")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Off"))
        rule.onNodeWithContentDescription("Repeat")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Off"))
    }

    @Test
    fun artworkPlaceholderDescribesLoadingUnavailableAndReadyStates() {
        val track = SampleTracks.tracks.first()
        var art by mutableStateOf(PlayerArt(key = null, loading = true))
        var opened = 0
        rule.setContent {
            PlayerArtwork(
                art = art,
                track = track,
                colors = playerUiColors(false),
                haptics = rememberPlayerHaptics(true),
                onOpenOptions = { opened++ },
                onSkip = {},
                swipeEnabled = true,
                modifier = Modifier.size(200.dp),
            )
        }
        rule.onNodeWithContentDescription("Loading artwork for Neon Rain").assertExists().performClick()
        rule.runOnIdle { assertEquals(1, opened) }

        rule.runOnIdle {
            art = PlayerArt(key = null, palette = PaletteLibrary.defaultColors, failure = UnavailableReason.Transparent)
        }
        rule.onNodeWithContentDescription("Artwork unavailable for Neon Rain").assertExists()

        rule.runOnIdle {
            art = PlayerArt(
                key = null,
                bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888),
                palette = PaletteLibrary.defaultColors,
            )
        }
        rule.onNodeWithContentDescription("Neon Rain cover").assertExists()
    }
}
