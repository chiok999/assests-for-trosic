package com.agon.app

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.agon.app.ui.components.rememberPlayerHaptics
import com.agon.app.ui.screens.QueueSheet
import com.agon.app.ui.theme.playerUiColors
import com.agon.app.viewmodel.LyricsViewModel
import com.agon.app.viewmodel.PlayerSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Compose UI test for the Player queue sheet: the current track is marked as selected, rows show
 * title/artist, selection gives feedback, rows can be reordered and removed, and the scroll
 * position is preserved when the sheet is closed and reopened.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h360dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QueueSheetUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun queueMarksCurrentTrackSupportsReorderRemoveAndKeepsScrollPosition() {
        val app = RuntimeEnvironment.getApplication()
        val vm = LyricsViewModel(app)
        lateinit var session: PlayerSession
        lateinit var listState: LazyListState
        lateinit var scope: CoroutineScope
        var sessionReady by mutableStateOf(false)
        var sheetShown by mutableStateOf(true)
        var dismissed = 0
        var announced = mutableListOf<String>()

        rule.setContent {
            val coroutineScope = rememberCoroutineScope()
            scope = coroutineScope
            val created = remember { PlayerSession(app, vm, coroutineScope) }
            session = created
            sessionReady = true
            val playback by created.playback.collectAsStateWithLifecycle()
            val library by created.library.collectAsStateWithLifecycle()
            val state = rememberLazyListState()
            listState = state
            if (library.loaded && sheetShown) {
                QueueSheet(
                    session = created,
                    playback = playback,
                    library = library,
                    colors = playerUiColors(false),
                    haptics = rememberPlayerHaptics(true),
                    announce = { announced += it },
                    listState = state,
                    animateLevels = false,
                    onDismiss = {
                        dismissed++
                        sheetShown = false
                    },
                )
            }
        }

        rule.waitUntil(timeoutMillis = 5_000L) { sessionReady && session.library.value.loaded }
        rule.waitForIdle()

        // The current track is selected and labelled, and every row shows its artist.
        rule.onNodeWithText("Queue").assertIsDisplayed()
        rule.onNodeWithText("Now playing · Lumen & Kiro").assertIsDisplayed()
        rule.onNodeWithText("Midnight Glass").assertIsDisplayed()
        rule.onNodeWithText("Aoi Takahashi").assertIsDisplayed()
        rule.onNodeWithText("5 tracks").assertIsDisplayed()

        // Scroll the queue, then close and reopen the sheet: the scroll position is kept.
        rule.runOnIdle { scope.launch { listState.scrollToItem(4) } }
        rule.waitForIdle()
        val scrolledIndex = listState.firstVisibleItemIndex
        assertTrue("list should have scrolled, was $scrolledIndex", scrolledIndex > 0)
        rule.onNodeWithText("Paper Lanterns").assertIsDisplayed()

        rule.runOnIdle { sheetShown = false }
        rule.waitForIdle()
        rule.runOnIdle { sheetShown = true }
        rule.waitForIdle()
        assertEquals("scroll position survives closing the sheet", scrolledIndex, listState.firstVisibleItemIndex)
        rule.onNodeWithText("Paper Lanterns").assertIsDisplayed()

        rule.runOnIdle { scope.launch { listState.scrollToItem(0) } }
        rule.waitForIdle()

        // Reorder: move Midnight Glass up.
        rule.onNodeWithContentDescription("Queue options for Midnight Glass").performClick()
        rule.onNodeWithText("Move up").performClick()
        rule.waitForIdle()
        assertEquals(listOf("midnight_glass", "neon_rain"), session.queue.tracks(vm.uiState.value.tracks).take(2).map { it.id })
        assertTrue(announced.any { it == "Moved Midnight Glass up" })

        // Remove a track from the queue.
        rule.onNodeWithContentDescription("Queue options for Pacific Drift").performClick()
        rule.onNodeWithText("Remove from queue").performClick()
        rule.waitForIdle()
        assertTrue("pacific_drift" in session.queue.removed)
        rule.onNodeWithText("Pacific Drift").assertDoesNotExist()
        rule.onNodeWithText("Restore").assertIsDisplayed()

        // Selecting a row switches the track, announces it and dismisses the sheet.
        rule.onNodeWithText("Paper Lanterns").performClick()
        rule.waitForIdle()
        assertEquals("paper_lanterns", vm.uiState.value.currentTrack.id)
        assertTrue(announced.any { it == "Playing Paper Lanterns by Miro Hale" })
        assertEquals(1, dismissed)
    }
}
