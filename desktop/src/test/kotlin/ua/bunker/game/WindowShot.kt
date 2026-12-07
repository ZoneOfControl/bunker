package ua.bunker.game

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import org.json.JSONObject
import java.io.File
import kotlin.random.Random
import kotlin.test.Test

/** Знімки вікна Mac-версії (без екрана). Файли — у desktop/build/shots. */
private fun Int.androidx_dp() = androidx.compose.ui.unit.Dp(this.toFloat())

class WindowShot {
    private class FakePlatform : Platform {
        val m = mutableMapOf("name" to "Олег", "id" to "p0")
        override val versionCode = 999
        override val versionName = DesktopBuild.VERSION_NAME
        override val defaultServer = "https://example.firebaseio.com"
        override val updateKey = "dmg"
        override val updateLabel = "Завантажити"
        override fun load(key: String) = m[key]
        override fun save(key: String, value: String?) { if (value == null) m.remove(key) else m[key] = value }
        override fun share(text: String) = null
        override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit) = null
    }

    private fun shot(name: String, w: Int = 460, h: Int = 880, content: @androidx.compose.runtime.Composable () -> Unit) {
        val scene = ImageComposeScene(w * 2, h * 2, Density(2f), content = content)
        val img = scene.render()
        File("build/shots").mkdirs()
        File("build/shots/$name.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }

    private fun room(): Room {
        val root = JSONObject()
        fun patch(p: Map<String, Any?>) {
            val body = JSONObject(toJson(p).toString())
            for (k in body.keys()) {
                val parts = k.split("/"); var o = root
                for (seg in parts.dropLast(1)) o = o.optJSONObject(seg) ?: JSONObject().also { n -> o.put(seg, n) }
                val v = body.get(k)
                if (v == JSONObject.NULL) o.remove(parts.last()) else o.put(parts.last(), JSONObject(JSONObject().put("x", v).toString()).get("x"))
            }
        }
        fun r() = parseRoom("48213", parseJsonObject(root.toString()))
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to "Радіоактивні Вареники"))
        listOf("Олег", "Марта", "Тарас", "Іра", "Богдан").forEachIndexed { i, n ->
            patch(mapOf("players/p$i" to mapOf("name" to n, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        patch(mapOf("game/round" to 2, "game/phase" to "reveal"))
        r().players.forEach { p -> listOf("prof", "bio").forEach { patch(mapOf("players/${p.id}/revealed/$it" to true)) } }
        patch(mapOf("players/p2/revealed/bag" to true, "players/p2/revealedRound" to 2,
            "game/timer" to mapOf("at" to System.currentTimeMillis(), "secs" to 30, "label" to "Виступ")))
        return r()
    }

    @Test fun shots() {
        val vm = GameViewModel(FakePlatform(), CoroutineScope(Dispatchers.Unconfined))
        shot("home") { BunkerApp(vm) }
        val r = room()
        shot("game", 460, 2200) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r) } } }
        run {
            // Телефон: рука сама розгортається, бо час відкривати картку
            val sc = ImageComposeScene(460 * 2, 900 * 2, Density(2f)) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r) } } }
            sc.render(0); sc.render(500_000_000L)
            File("build/shots/game_hand.png").writeBytes(sc.render(1_500_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            sc.close()
        }
        shot("special", 300, 360) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { SpecialHandCard(Specials.deck[1], 230.androidx_dp()) } } }
        shot("wide", 1440, 900) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r) } } }
        shot("end", 460, 1400) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { EndScreen(vm, r) } } }
        // Двоє персонажів на Mac: руки по краях, нічого не гортається (вікно MacBook Air і маленьке)
        val r2 = r.copy(players = r.players.map { if (it.id == "p1") it.copy(owner = "p0", name = "Олег · 2") else it })
        shot("wide_two", 1190, 760) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r2) } } }
        shot("wide_two_small", 1100, 620) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r2) } } }
        vm.exiled = r.player("p3")
        val scene = ImageComposeScene(1440, 900, Density(1f)) { BunkerApp(vm) }
        scene.render(0); scene.render(2_000_000_000L)
        File("build/shots/banner.png").writeBytes(scene.render(2_100_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }
}
