package ua.bunker.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val holder: AndroidGame = viewModel()
            val vm = holder.vm
            BunkerApp(vm)
            // «Не гасити екран» — поки гравець у кімнаті
            val view = LocalView.current
            val awake = vm.keepAwake && vm.code != null
            DisposableEffect(awake) {
                view.keepScreenOn = awake
                onDispose { view.keepScreenOn = false }
            }
        }
    }
}

/** Системна кнопка «Назад» на Android. */
@Composable
fun PlatformBack(onBack: () -> Unit) = BackHandler(onBack = onBack)
