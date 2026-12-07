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


private fun Int.androidx_dp2() = androidx.compose.ui.unit.Dp(this.toFloat())

class DeviceShot {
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

    @Test fun devices() {
        val r = room()
        val sizes = listOf(
            "phone_360x780" to (360 to 780),
            "fold_cover_344x882" to (344 to 882),
            "flip_open_412x1004" to (412 to 1004),
            "flip_cover_300x300" to (300 to 300),
            "phone_land_915x412" to (915 to 412),
            "fold_inner_840x750" to (840 to 750),
            "fold_inner_land_750x840" to (750 to 840),
            "tab_portrait_800x1280" to (800 to 1280),
            "tab_land_1280x800" to (1280 to 800),
            "ipad_portrait_820x1180" to (820 to 1180),
            "ipad_land_1180x820" to (1180 to 820),
            "ipadmini_744x1133" to (744 to 1133),
            "split_640x800" to (640 to 800),
        )
        File("build/devshots").mkdirs()
        for (classic in listOf(false, true)) {
            val vm = GameViewModel(FakePlatform().also { if (classic) it.m["classic"] = "on" }, CoroutineScope(Dispatchers.Unconfined))
            for ((name, wh) in sizes) {
                val (w, h) = wh
                val sc = ImageComposeScene(w * 2, h * 2, Density(2f)) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r) } } }
                val pre = if (classic) "classic_" else ""
                File("build/devshots/${pre}${name}_a.png").writeBytes(sc.render(0).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                sc.render(500_000_000L)
                File("build/devshots/${pre}${name}_b.png").writeBytes(sc.render(1_500_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                sc.close()
            }
        }
    }
}
