package com.agon.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.player.PlaybackHost
import com.agon.app.ui.screens.LibraryScreen
import com.agon.app.ui.screens.LyricsScreen
import com.agon.app.ui.screens.PlayerScreen
import com.agon.app.ui.screens.SettingsScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.viewmodel.LyricsViewModel
import com.agon.app.viewmodel.PlayerSession

class MainActivity : ComponentActivity() {
    private val viewModel: LyricsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            AgonAppTheme(darkTheme = true, dynamicColor = false) {
                MainApp(viewModel)
            }
        }
    }
}

private enum class Page { Player, Lyrics, Library, Settings }

@Composable
private fun MainApp(viewModel: LyricsViewModel) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val session = remember(viewModel) { PlayerSession(context, viewModel, scope) }
    val playback by session.playback.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.Player) }

    BackHandler(enabled = page != Page.Player) { page = Page.Player }
    PlaybackHost(session, playback, lyricsVisible = page == Page.Lyrics)

    // Only one full-screen page is mounted at a time, so the Player backdrop animation stops as
    // soon as the Player is not visible.
    when (page) {
        Page.Player -> PlayerScreen(
            session = session,
            playback = playback,
            openLyrics = { page = Page.Lyrics },
            openLibrary = { page = Page.Library },
            openSettings = { page = Page.Settings },
        )
        Page.Lyrics -> LyricsScreen(
            viewModel = viewModel,
            onClose = { page = Page.Player },
        )
        Page.Library -> LibraryScreen(
            session = session,
            playback = playback,
            openPlayer = { page = Page.Player },
            openSettings = { page = Page.Settings },
        )
        Page.Settings -> SettingsScreen(
            session = session,
            onBack = { page = Page.Player },
        )
    }
}
