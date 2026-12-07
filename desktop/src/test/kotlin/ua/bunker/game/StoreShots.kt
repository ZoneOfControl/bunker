package ua.bunker.game

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import org.json.JSONObject
import java.io.File
import kotlin.random.Random
import kotlin.test.Test

/**
 * Скриншоти для Google Play: 1080×1920, усіма мовами гри.
 * gradle :desktop:test --tests ua.bunker.game.StoreShots → desktop/build/store/<мова>/
 */
class StoreShots {
    private class FakePlatform(name: String) : Platform {
        val m = mutableMapOf("name" to name, "id" to "p0")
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

    private fun room(n: List<String>): Room {
        val root = JSONObject()
        fun patch(p: Map<String, Any?>) {
            val body = JSONObject(toJson(p).toString())
            for (k in body.keys()) {
                val parts = k.split("/"); var o = root
                for (seg in parts.dropLast(1)) o = o.optJSONObject(seg) ?: JSONObject().also { x -> o.put(seg, x) }
                val v = body.get(k)
                if (v == JSONObject.NULL) o.remove(parts.last()) else o.put(parts.last(), JSONObject(JSONObject().put("x", v).toString()).get("x"))
            }
        }
        fun r() = parseRoom("48213", parseJsonObject(root.toString()))
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to "Радіоактивні Вареники"))
        n.forEachIndexed { i, s ->
            patch(mapOf("players/p$i" to mapOf("name" to s, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i + 3)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        patch(mapOf("game/round" to 2, "game/phase" to "reveal"))
        r().players.forEach { p -> listOf("prof", "bio").forEach { patch(mapOf("players/${p.id}/revealed/$it" to true)) } }
        patch(mapOf("players/p2/revealed/bag" to true, "players/p2/revealed/hobby" to true, "players/p2/revealedRound" to 2,
            "game/timer" to mapOf("at" to System.currentTimeMillis(), "secs" to 30, "label" to "")))
        return r()
    }

    private fun save(dir: File, name: String, scene: ImageComposeScene, nanos: Long = 0) {
        scene.render(0); scene.render(nanos / 2)
        File(dir, "$name.png").writeBytes(scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }

    @Test fun shots() {
        val w = 540 * 2; val h = 960 * 2; val d = Density(2f)
        for ((code, n) in names) {
            val vm = GameViewModel(FakePlatform(n[0]), CoroutineScope(Dispatchers.Unconfined))
            vm.updateLang(code)
            val dir = File("build/store/$code").apply { mkdirs() }
            val r = room(n)
            save(dir, "1_home", ImageComposeScene(w, h, d) { BunkerApp(vm) })
            save(dir, "2_reveal", ImageComposeScene(w, h, d) { ShelterTheme { Box(Modifier.concrete()) { GameScreen(vm, r) } } }, 1_500_000_000L)
            val p = r.player("p2")!!
            save(dir, "3_dossier", ImageComposeScene(w, h, d) {
                ShelterTheme { Box(Modifier.concrete()) { GameScreen(vm, r); PlayerDossier(p, r.game!!, vm.myId, false, false, {}, {}) } }
            }, 1_500_000_000L)
            save(dir, "4_end", ImageComposeScene(w, h, d) { ShelterTheme { Box(Modifier.concrete()) { EndScreen(vm, r) } } })
        }
    }
}
