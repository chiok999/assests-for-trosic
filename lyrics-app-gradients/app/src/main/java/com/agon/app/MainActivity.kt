package com.agon.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.agon.app.ui.screens.LyricsScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.viewmodel.LyricsViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LyricsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AgonAppTheme(darkTheme = true, dynamicColor = false) {
                LyricsScreen(viewModel = viewModel)
            }
        }
    }
}
