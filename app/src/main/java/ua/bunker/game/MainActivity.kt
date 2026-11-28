package ua.bunker.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val holder: AndroidGame = viewModel()
            BunkerApp(holder.vm)
        }
    }
}

/** Системна кнопка «Назад» на Android. */
@Composable
fun PlatformBack(onBack: () -> Unit) = BackHandler(onBack = onBack)
