package app.trosic

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.trosic.data.DEMO_BYPASSES_GATE
import app.trosic.data.DemoReplayRepository
import app.trosic.data.ReplayRepository
import app.trosic.data.replayYearShown
import app.trosic.ui.PlayerScreen
import java.time.LocalDate
import androidx.compose.ui.graphics.Color as ComposeColor

class MainActivity : ComponentActivity() {
    /** Swap this line to show real listening history. */
    private val repository: ReplayRepository = DemoReplayRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        val data = repository.load()
        val open = DEMO_BYPASSES_GATE || replayYearShown(LocalDate.now()) != null
        setContent {
            if (open) {
                PlayerScreen(data)
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BasicText("${data.title} opens in December.",
                        style = TextStyle(color = ComposeColor.White, fontSize = 18.sp))
                }
            }
        }
    }
}
