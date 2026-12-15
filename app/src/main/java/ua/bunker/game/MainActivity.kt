package ua.bunker.game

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
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    /** Магазин розширень (лише у збірці для Google Play). */
    private val store: PlayStore? get() = ViewModelProvider(this)[AndroidGame::class.java].vm.pf.store as? PlayStore

    override fun onResume() {
        super.onResume()
        // Вікно оплати відкривається над цим екраном; покупки перечитуються щоразу, коли гравець повертається
        store?.let { it.activity = WeakReference(this); it.start() }
    }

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
fun PlatformBack(onBack: () -> Unit) = BackHandler(onBack = onBack)
