package ua.bunker.game

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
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
            // Запит оцінки в Google Play після дограної партії (лише у версії з Play)
            LaunchedEffect(vm.askReview) {
                if (!vm.askReview) return@LaunchedEffect
                delay(2500) // спершу гравець бачить результат партії
                vm.reviewShown()
                runCatching {
                    val manager = ReviewManagerFactory.create(this@MainActivity)
                    manager.requestReviewFlow().addOnCompleteListener { task ->
                        if (task.isSuccessful) manager.launchReviewFlow(this@MainActivity, task.result)
                    }
                }
            }
        }
    }
}

/** Системна кнопка «Назад» на Android. */
@Composable
fun PlatformBack(enabled: Boolean = true, onBack: () -> Unit) = BackHandler(enabled, onBack)

/** Дія «вийти із застосунку». */
@Composable
fun rememberAppExit(): () -> Unit {
    val activity = LocalContext.current as? Activity
    return { activity?.finish() }
}
