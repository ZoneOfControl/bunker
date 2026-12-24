package ua.bunker.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.json.JSONObject
import java.io.File
import kotlin.random.Random
import kotlin.test.Test

/**
 * Скриншоти для Google Play з підписами: 1080×1920, усіма мовами гри.
 * gradle :desktop:test --tests ua.bunker.game.StoreShots → desktop/build/store/<мова>/
 */
class StoreShots {
    private class FakePlatform(name: String) : Platform {
        val m = mutableMapOf("name" to name, "id" to "p0", "look" to Look.random(Random(3)).encode())
        override val versionCode = 999
        override val versionName = DesktopBuild.VERSION_NAME
        override val defaultServer = "https://example.firebaseio.com"
        override val updateKey = "dmg"
        override val updateLabel = ""
        override val selfUpdate = false
        override fun load(key: String) = m[key]
        override fun save(key: String, value: String?) { if (value == null) m.remove(key) else m[key] = value }
        override fun share(text: String) = null
        override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit) = null
    }

    private val names = mapOf(
        "uk" to listOf("Олег", "Марта", "Тарас", "Іра", "Богдан", "Соня"),
        "en" to listOf("Alex", "Emma", "Jack", "Lily", "Noah", "Mia"),
        "ru" to listOf("Олег", "Марта", "Тарас", "Ира", "Богдан", "Соня"),
        "de" to listOf("Lukas", "Anna", "Felix", "Lena", "Jonas", "Mia"),
        "es" to listOf("Pablo", "Lucía", "Hugo", "Sara", "Diego", "Marta"),
        "it" to listOf("Marco", "Giulia", "Luca", "Sofia", "Matteo", "Chiara"),
        "pt" to listOf("Pedro", "Ana", "Lucas", "Júlia", "Rafael", "Bia"),
    )

    /** Підписи над скриншотами: коротко, що відбувається на екрані. */
    private val captions = mapOf(
        "uk" to listOf("Відкривай картки й переконуй: укриттю потрібен саме ти", "Обговоріть і проголосуйте, хто залишиться зовні", "50 особливих карток змінюють хід гри", "Кожна відкрита картка домальовує персонажа", "Поділися кодом і збери від 2 до 16 гравців", "Дізнайтеся, хто потрапив в укриття"),
        "en" to listOf("Reveal cards and prove the shelter needs you", "Discuss, then vote on who stays outside", "50 special cards can turn the game around", "Every revealed card adds to the character", "Share the code and play with 2 to 16 people", "Find out who made it into the shelter"),
        "ru" to listOf("Открывай карты и убеждай: убежищу нужен именно ты", "Обсудите и проголосуйте, кто останется снаружи", "50 особых карт меняют ход игры", "Каждая открытая карта дорисовывает персонажа", "Поделись кодом и собери от 2 до 16 игроков", "Узнайте, кто попал в убежище"),
        "de" to listOf("Karten aufdecken und zeigen, dass man dich braucht", "Diskutiert und stimmt ab, wer draußen bleibt", "50 Sonderkarten können das Spiel drehen", "Jede aufgedeckte Karte ergänzt deine Figur", "Code teilen und mit 2 bis 16 Leuten spielen", "Wer hat es in den Schutzraum geschafft?"),
        "es" to listOf("Revela cartas y demuestra que el refugio te necesita", "Debatid y votad quién se queda fuera", "50 cartas especiales que cambian la partida", "Cada carta revelada completa al personaje", "Comparte el código y juega con 2 a 16 personas", "Descubre quién ha entrado en el refugio"),
        "it" to listOf("Scopri le carte e dimostra che servi al rifugio", "Discutete e votate chi resta fuori", "50 carte speciali che ribaltano la partita", "Ogni carta scoperta completa il personaggio", "Condividi il codice: si gioca da 2 a 16", "Scopri chi è entrato nel rifugio"),
        "pt" to listOf("Revele cartas e prove que o abrigo precisa de você", "Discutam e votem em quem fica de fora", "50 cartas especiais que viram o jogo", "Cada carta revelada completa o personagem", "Compartilhe o código e jogue com 2 a 16 pessoas", "Descubra quem entrou no abrigo"),
    )

    /** Кімната в пам'яті: ті самі PATCH, що й у Firebase, тож екрани — справжні стани гри. */
    private class FakeRoom(n: List<String>) {
        private val root = JSONObject()
        fun patch(p: Map<String, Any?>) {
            val body = JSONObject(toJson(p).toString())
            for (k in body.keys()) {
                val parts = k.split("/"); var o = root
                for (seg in parts.dropLast(1)) o = o.optJSONObject(seg) ?: JSONObject().also { x -> o.put(seg, x) }
                val v = body.get(k)
                if (v == JSONObject.NULL) o.remove(parts.last()) else o.put(parts.last(), JSONObject(JSONObject().put("x", v).toString()).get("x"))
            }
        }
        fun get() = parseRoom("48213", parseJsonObject(root.toString()))
        fun reveal(id: String, vararg keys: String) = keys.forEach { patch(mapOf("players/$id/revealed/$it" to true)) }
        fun timer(secs: Int) = patch(mapOf("game/timer" to mapOf("at" to System.currentTimeMillis(), "secs" to secs, "label" to "")))

        init {
            patch(mapOf("host" to "p0", "status" to "lobby", "name" to RoomNames.random(Random(SEED))))
            n.forEachIndexed { i, s ->
                patch(mapOf("players/p$i" to mapOf("name" to s, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i + 3)).encode())))
            }
        }
        /** Роздача випадкова, а біологія й здоров'я — підібрані: щоб збігалися з іменами й не показували тяжких хвороб. */
        fun start() {
            patch(Logic.startGame(get(), Random(SEED)))
            listOf("m34", "f61", "m26", "f29", "m45", "f25").forEachIndexed { i, b -> patch(mapOf("players/p$i/cards/bio" to "~bio:$b")) }
            HEALTH.forEachIndexed { i, h -> patch(mapOf("players/p$i/cards/health" to h)) }
        }

        /** Раунд 2: професії й біологія відкриті, один гравець уже показав ще дві картки. */
        fun reveal() {
            start()
            patch(mapOf("game/round" to 2, "game/phase" to "reveal", "players/p0/cards/special" to "kompromat"))
            get().players.forEach { reveal(it.id, "prof", "bio") }
            reveal("p2", "bag", "hobby")
            patch(mapOf("players/p2/revealedRound" to 2))
            timer(30)
        }

        /** Раунд 4: одного вже вигнали, триває голосування. */
        fun vote() {
            reveal()
            listOf("p0" to "hobby", "p1" to "bag", "p3" to "fact", "p4" to "bag", "p5" to "hobby").forEach { (id, k) -> reveal(id, k) }
            listOf("p0" to "bag", "p1" to "hobby", "p3" to "hobby", "p5" to "bag").forEach { (id, k) -> reveal(id, k) }
            patch(mapOf(
                "game/round" to 4, "game/phase" to "vote", "players/p4/alive" to false,
                "game/candidates" to mapOf("p0" to true, "p1" to true, "p2" to true, "p3" to true, "p5" to true),
                "game/votes" to mapOf("p0" to "p3", "p2" to "p3", "p5" to "p1"),
            ))
            timer(60)
        }

        /** Фінал: троє вигнані, троє в укритті. */
        fun end() {
            vote()
            patch(mapOf("status" to "end", "players/p3/alive" to false, "players/p1/alive" to false))
        }
    }

    private fun room(n: List<String>, stage: FakeRoom.() -> Unit) = FakeRoom(n).apply(stage).get()

    private fun raw(content: @Composable () -> Unit, act: ImageComposeScene.() -> Unit = {}): Image {
        val scene = ImageComposeScene(W, H, Density(2f)) { ShelterTheme { Surface(Modifier.fillMaxSize().concrete(), color = Color.Transparent, contentColor = Pal.Text) { content() } } }
        scene.render(0); scene.render(750_000_000L)
        scene.act()
        return scene.render(6_000_000_000L).also { scene.close() }
    }

    /** Гортає руку до останньої картки («Особливі умови») свайпами вліво. */
    private fun ImageComposeScene.swipeToLastCard() {
        var t = 1_500_000_000L
        render(t)
        repeat(5) {
            val y = 1450f
            sendPointerEvent(PointerEventType.Press, Offset(850f, y), timeMillis = t / 1_000_000, type = PointerType.Touch)
            for (i in 1..12) {
                t += 16_000_000L
                sendPointerEvent(PointerEventType.Move, Offset(850f - i * 45f, y), timeMillis = t / 1_000_000, type = PointerType.Touch)
                render(t)
            }
            sendPointerEvent(PointerEventType.Release, Offset(310f, y), timeMillis = t / 1_000_000, type = PointerType.Touch)
            repeat(40) { t += 16_000_000L; render(t) }
        }
    }

    /** Ділить підпис на два приблизно рівні рядки. */
    private fun twoLines(s: String): String {
        if (s.length <= 26) return s
        val cut = s.indices.filter { s[it] == ' ' && !(s[it - 1].isDigit()) }.minBy { maxOf(it, s.length - it - 1) }
        return s.substring(0, cut) + "\n" + s.substring(cut + 1)
    }

    /** Кладе знімок екрана під підпис і зберігає 1080×1920. */
    private fun save(dir: File, name: String, caption: String, shot: Image) {
        val scene = ImageComposeScene(W, H, Density(2f)) {
            ShelterTheme {
                Column(Modifier.fillMaxSize().concrete(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(172.dp).padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
                        Text(twoLines(caption), color = Pal.Yellow, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold,
                            fontSize = 34.sp, lineHeight = 42.sp, textAlign = TextAlign.Center)
                    }
                    Image(shot.toComposeImageBitmap(), null, Modifier.size(438.dp, 778.dp).border(2.dp, Pal.Yellow), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High)
                }
            }
        }
        val png = scene.render(0)
        // PNG без прозорості: Google Play не приймає альфа-канал у скриншотах
        val out = java.awt.image.BufferedImage(W, H, java.awt.image.BufferedImage.TYPE_INT_RGB)
        out.createGraphics().apply { drawImage(javax.imageio.ImageIO.read(png.encodeToData(EncodedImageFormat.PNG)!!.bytes.inputStream()), 0, 0, null); dispose() }
        javax.imageio.ImageIO.write(out, "png", File(dir, "$name.png"))
        scene.close()
    }

    @Test fun shots() {
        for ((code, n) in names) {
            val vm = GameViewModel(FakePlatform(n[0]), CoroutineScope(Dispatchers.Unconfined))
            vm.updateLang(code)
            I18n.lang = vm.lang
            val dir = File("build/store/$code").apply { deleteRecursively(); mkdirs() }
            val cap = captions.getValue(code)
            val reveal = room(n) { reveal() }
            save(dir, "1_reveal", cap[0], raw({ GameScreen(vm, reveal) }))
            val vote = room(n) { vote() }
            save(dir, "2_vote", cap[1], raw({ GameScreen(vm, vote) }))
            val special = room(n) { reveal() }
            save(dir, "3_special", cap[2], raw({ GameScreen(vm, special) }) { swipeToLastCard() })
            save(dir, "4_dossier", cap[3], raw({ GameScreen(vm, vote); PlayerDossier(vote.player("p2")!!, vote.game!!, vm.myId, true, false, {}, {}) }))
            val lobby = room(n) {}
            save(dir, "5_lobby", cap[4], raw({ LobbyScreen(vm, lobby) }))
            val end = room(n) { end() }
            save(dir, "6_end", cap[5], raw({ EndScreen(vm, end) }))
        }
    }

    private companion object {
        const val W = 1080
        const val H = 1920
        /** Безсоння, сколіоз, дальтонізм, алергія на горіхи, здоровий, короткозорість. */
        val HEALTH = listOf("~health:12:1", "~health:17:0", "~health:25", "~health:7:2", "~health:0", "~health:8:0")
        val SEED = System.getenv("SHOT_SEED")?.toInt() ?: 4
    }
}
