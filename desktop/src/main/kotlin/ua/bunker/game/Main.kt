package ua.bunker.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.net.URI
import java.util.prefs.Preferences

/** Mac: налаштування в системних Preferences, запрошення — у буфер обміну, оновлення — через браузер. */
class DesktopPlatform : Platform {
    private val prefs = Preferences.userRoot().node("ua/bunker/game")

    override val versionCode = DesktopBuild.VERSION_CODE
    override val versionName = DesktopBuild.VERSION_NAME
    override val defaultServer = DesktopBuild.DEFAULT_SERVER
    override val updateKey = "dmg"
    override val updateLabel = tr("Download", "Завантажити", "Скачать", "Herunterladen", "Descargar", "Scarica", "Baixar")

    override fun load(key: String): String? = prefs.get(key, null)
    override fun save(key: String, value: String?) {
        if (value == null) prefs.remove(key) else prefs.put(key, value)
        runCatching { prefs.flush() }
    }

    override fun share(text: String): String {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        return tr("Invitation copied. Paste it into your friends' chat (⌘V).", "Запрошення скопійовано. Встав його в чат друзям (⌘V).", "Приглашение скопировано. Вставь его в чат друзьям (⌘V).", "Einladung kopiert. Füge sie in den Chat mit deinen Freunden ein (⌘V).", "Invitación copiada. Pégala en el chat de tus amigos (⌘V).", "Invito copiato. Incollalo nella chat con gli amici (⌘V).", "Convite copiado. Cole no chat dos seus amigos (⌘V).")
    }

    override fun sound(s: Sound) {
        // ноти: частота (Гц) і тривалість (мс)
        val notes = when (s) {
            Sound.TURN -> listOf(880 to 90, 1320 to 120)
            Sound.VOTE -> listOf(523 to 120, 659 to 120, 784 to 180)
            Sound.CARD -> listOf(1047 to 70, 1319 to 70, 1568 to 140)
            Sound.EXILE -> listOf(392 to 220, 311 to 220, 233 to 420)
            Sound.TIMER -> listOf(988 to 150, 0 to 80, 988 to 150, 0 to 80, 988 to 300)
        }
        Thread { runCatching { Synth.play(notes) } }.apply { isDaemon = true }.start()
    }

    override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit): String? = withContext(Dispatchers.IO) {
        progress(1f)
        runCatching { Desktop.getDesktop().browse(URI(info.url)) }
            .fold({ tr("The new version is downloading. Open the file and drag the app into «Applications», replacing the old one.", "Завантажується нова версія. Відкрий файл і перетягни застосунок у «Програми», замінивши старий.", "Загружается новая версия. Открой файл и перетащи приложение в «Программы», заменив старое.", "Die neue Version wird geladen. Öffne die Datei und ziehe die App in „Programme“, um die alte zu ersetzen.", "Se está descargando la nueva versión. Abre el archivo y arrastra la app a «Aplicaciones», sustituyendo la antigua.", "La nuova versione si sta scaricando. Apri il file e trascina l'app in «Applicazioni», sostituendo la vecchia.", "A nova versão está sendo baixada. Abra o arquivo e arraste o app para «Aplicativos», substituindo o antigo.") },
                { tr("Couldn't open the browser. Download it manually: ${info.url}", "Не вдалося відкрити браузер. Завантаж вручну: ${info.url}", "Не удалось открыть браузер. Скачай вручную: ${info.url}", "Browser konnte nicht geöffnet werden. Lade es manuell herunter: ${info.url}", "No se pudo abrir el navegador. Descárgalo a mano: ${info.url}", "Impossibile aprire il browser. Scaricalo a mano: ${info.url}", "Não foi possível abrir o navegador. Baixe manualmente: ${info.url}") })
    }
}

/** Простий синтезатор коротких сигналів. */
object Synth {
    private const val RATE = 44100f
    fun play(notes: List<Pair<Int, Int>>) {
        val fmt = javax.sound.sampled.AudioFormat(RATE, 16, 1, true, false)
        val line = javax.sound.sampled.AudioSystem.getSourceDataLine(fmt)
        line.open(fmt); line.start()
        for ((hz, ms) in notes) {
            val n = (RATE * ms / 1000).toInt()
            val buf = ByteArray(n * 2)
            for (i in 0 until n) {
                val env = minOf(1f, i / 300f, (n - i) / 600f) // м'який початок і кінець
                val v = if (hz == 0) 0.0 else Math.sin(2 * Math.PI * hz * i / RATE) * 0.25 * env
                val x = (v * Short.MAX_VALUE).toInt()
                buf[2 * i] = x.toByte(); buf[2 * i + 1] = (x shr 8).toByte()
            }
            line.write(buf, 0, buf.size)
        }
        line.drain(); line.close()
    }
}

/** На Mac немає системної кнопки «Назад». */
@Composable
fun PlatformBack(enabled: Boolean = true, onBack: () -> Unit) = Unit

/** Вікно на Mac закривають системними кнопками. */
@Composable
fun rememberAppExit(): () -> Unit = {}

/** Шрифти й картинки на Mac (на Android — у AndroidRes.kt). */
@Composable
fun appFonts(): AppFonts = remember {
    fun f(n: String, w: FontWeight = FontWeight.Normal) = androidx.compose.ui.text.platform.Font("fonts/$n.ttf", w)
    // ельфійська: усе тенгваром (латиниця й цифри беруться із системного шрифту)
    if (I18n.lang == Lang.ELF) FontFamily(f("tengwar")).let { return@remember AppFonts(it, it, it) }
    AppFonts(
        display = FontFamily(f("oswald_semibold", FontWeight.SemiBold), f("oswald_bold", FontWeight.Bold)),
        body = FontFamily(f("rubik_regular"), f("rubik_medium", FontWeight.Medium), f("rubik_bold", FontWeight.Bold)),
        glitch = FontFamily(f("rubik_glitch")),
    )
}

@Suppress("DEPRECATION")
@Composable
fun brandImage(name: String): Painter = painterResource("$name.png")

/**
 * До версії 1.13 застосунок лежав у «Програмах» як Bunker.app, тепер — «Укриття №17.app».
 * Після оновлення в «Програмах» лишаються обидві копії, тож стару (той самий bundleID) кладемо в Кошик.
 * Налаштування не губляться: вони в Preferences, а не в самому .app.
 */
fun removeOldCopy() = runCatching {
    val launcher = System.getProperty("jpackage.app-path") ?: return@runCatching // …/X.app/Contents/MacOS/Ukryttia-17
    val me = File(launcher).parentFile?.parentFile?.parentFile ?: return@runCatching
    if (!me.name.endsWith(".app") || me.name == "Bunker.app") return@runCatching
    val old = File(me.parentFile, "Bunker.app")
    val plist = File(old, "Contents/Info.plist")
    if (!plist.isFile || "<string>ua.bunker.game</string>" !in plist.readText()) return@runCatching
    val d = Desktop.getDesktop()
    if (d.isSupported(Desktop.Action.MOVE_TO_TRASH)) d.moveToTrash(old)
}

fun main() {
    Thread { removeOldCopy() }.apply { isDaemon = true }.start()
    app()
}

private fun app() = application {
    val pf = remember { DesktopPlatform() }
    val vm = remember { GameViewModel(pf, CoroutineScope(SupervisorJob() + Dispatchers.Main)) }
    // Одразу на весь екран (вибір запам'ятовується)
    val state = rememberWindowState(
        size = DpSize(1280.dp, 820.dp),
        placement = if (pf.load("fullscreen") != "off") WindowPlacement.Fullscreen else WindowPlacement.Floating,
    )
    fun setFull(on: Boolean) {
        state.placement = if (on) WindowPlacement.Fullscreen else WindowPlacement.Floating
        pf.save("fullscreen", if (on) null else "off")
    }
    val full = state.placement == WindowPlacement.Fullscreen
    Window(
        onCloseRequest = ::exitApplication,
        title = appName,
        icon = painterResource("icon.png"),
        state = state,
        onPreviewKeyEvent = { e ->
            if (e.type == KeyEventType.KeyDown && e.key == Key.Escape && full) { setFull(false); true } else false
        },
    ) {
        // меню теж перемальовується при зміні мови
        I18n.lang = vm.lang
        MenuBar {
            Menu(tr("View", "Вигляд", "Вид", "Darstellung", "Visualización", "Vista", "Visualizar")) {
                Item(if (full) tr("Exit full screen", "Вийти з повного екрана", "Выйти из полноэкранного режима", "Vollbild beenden", "Salir de pantalla completa", "Esci da schermo intero", "Sair da tela cheia") else tr("Full screen", "На весь екран", "На весь экран", "Vollbild", "Pantalla completa", "Schermo intero", "Tela cheia"), shortcut = KeyShortcut(Key.F, meta = true)) { setFull(!full) }
            }
            Menu(tr("Game", "Гра", "Игра", "Spiel", "Partida", "Partita", "Jogo")) {
                Item(tr("Settings…", "Налаштування…", "Настройки…", "Einstellungen…", "Ajustes…", "Impostazioni…", "Configurações…"), shortcut = KeyShortcut(Key.Comma, meta = true)) { vm.settingsOpen = true }
                Item(if (vm.soundOn) tr("Mute sound", "Вимкнути звук", "Выключить звук", "Ton aus", "Silenciar", "Disattiva audio", "Desligar som") else tr("Unmute sound", "Увімкнути звук", "Включить звук", "Ton an", "Activar sonido", "Attiva audio", "Ligar som"), shortcut = KeyShortcut(Key.M, meta = true)) { vm.toggleSound() }
            }
        }
        BunkerApp(vm)
        // «Не гасити екран»: поки гравець у кімнаті, macOS не вимикає дисплей (caffeinate)
        val awake = vm.keepAwake && vm.code != null
        DisposableEffect(awake) {
            val p = if (awake) runCatching {
                ProcessBuilder("caffeinate", "-d", "-w", ProcessHandle.current().pid().toString()).start()
            }.getOrNull() else null
            onDispose { p?.destroy() }
        }
    }
}
