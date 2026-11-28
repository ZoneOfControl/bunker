package ua.bunker.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.net.URI
import java.util.prefs.Preferences

/** Mac: налаштування в системних Preferences, запрошення — у буфер обміну, оновлення — через браузер. */
class DesktopPlatform : Platform {
    private val prefs = Preferences.userRoot().node("ua/bunker/game")

    override val versionCode = DesktopBuild.VERSION_CODE
    override val versionName = DesktopBuild.VERSION_NAME
    override val defaultServer = DesktopBuild.DEFAULT_SERVER
    override val updateKey = "dmg"
    override val updateLabel = "Завантажити"

    override fun load(key: String): String? = prefs.get(key, null)
    override fun save(key: String, value: String?) {
        if (value == null) prefs.remove(key) else prefs.put(key, value)
        runCatching { prefs.flush() }
    }

    override fun share(text: String): String {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        return "Запрошення скопійовано. Встав його в чат друзям (⌘V)."
    }

    override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit): String? = withContext(Dispatchers.IO) {
        progress(1f)
        runCatching { Desktop.getDesktop().browse(URI(info.url)) }
            .fold({ "Завантажується нова версія. Відкрий файл і перетягни «Бункер» у «Програми», замінивши старий." },
                { "Не вдалося відкрити браузер. Завантаж вручну: ${info.url}" })
    }
}

/** На Mac немає системної кнопки «Назад». */
@Composable
fun PlatformBack(onBack: () -> Unit) = Unit

fun main() = application {
    val vm = remember { GameViewModel(DesktopPlatform(), CoroutineScope(SupervisorJob() + Dispatchers.Main)) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Бункер",
        icon = painterResource("icon.png"),
        state = rememberWindowState(size = DpSize(460.dp, 880.dp)),
    ) {
        BunkerApp(vm)
    }
}
