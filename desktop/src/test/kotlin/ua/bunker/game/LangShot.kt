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

class LangShot {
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
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to RoomNames.random(Random(2))))
        listOf("Олег", "Марта", "Тарас", "Іра", "Богдан").forEachIndexed { i, n ->
            patch(mapOf("players/p$i" to mapOf("name" to n, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        patch(mapOf("game/round" to 2, "game/phase" to "reveal"))
        r().players.forEach { p -> listOf("prof", "bio").forEach { patch(mapOf("players/${p.id}/revealed/$it" to true)) } }
        patch(mapOf("players/p2/revealed/bag" to true, "players/p2/revealedRound" to 2,
            "game/timer" to mapOf("at" to System.currentTimeMillis(), "secs" to 30, "label" to "speech")))
        return r()
    }

    @Test fun shots() {
        val r = room()
        for (l in listOf(Lang.EN, Lang.DE, Lang.ES, Lang.ELF, Lang.UK)) {
            val pf = FakePlatform(); pf.save(I18n.PREF_KEY, l.code)
            val vm = GameViewModel(pf, CoroutineScope(Dispatchers.Unconfined))
            I18n.lang = l
            shot("lang_${l.code}_game", 460, 2400) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r) } } }
            vm.settingsOpen = true
            shot("lang_${l.code}_settings", 460, 1000) { BunkerApp(vm) }
            vm.settingsOpen = false
            shot("lang_${l.code}_wide", 1440, 900) { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.concrete()) { GameScreen(vm, r) } } }
        }
        I18n.lang = Lang.UK
    }
}
