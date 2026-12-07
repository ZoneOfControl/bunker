package ua.bunker.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import org.junit.Rule
import kotlin.random.Random
import kotlin.test.Test

/**
 * Свайп угору в руці не повинен валити застосунок.
 * Тести *Live потребують підмінного сервера: python3 desktop/src/test/tools/mockfb.py /tmp
 */
class SwipeCrash {
    @get:Rule val rule = createComposeRule()

    private class FakePlatform : Platform {
        val m = mutableMapOf("name" to "Олег", "id" to "p0")
        override val versionCode = 999
        override val versionName = "test"
        override val defaultServer = "http://127.0.0.1:8765/db"
        override val updateKey = "dmg"
        override val updateLabel = "Завантажити"
        override fun load(key: String) = m[key]
        override fun save(key: String, value: String?) { if (value == null) m.remove(key) else m[key] = value }
        override fun share(text: String) = null
        override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit) = null
    }

    private val root = JSONObject()
    private fun patch(p: Map<String, Any?>) {
        val body = JSONObject(toJson(p).toString())
        for (k in body.keys()) {
            val parts = k.split("/"); var o = root
            for (seg in parts.dropLast(1)) o = o.optJSONObject(seg) ?: JSONObject().also { n -> o.put(seg, n) }
            val v = body.get(k)
            if (v == JSONObject.NULL) o.remove(parts.last()) else o.put(parts.last(), JSONObject(JSONObject().put("x", v).toString()).get("x"))
        }
    }
    private fun r() = parseRoom("48213", parseJsonObject(root.toString()))

    @Test fun swipeReveal() {
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to "Тест", "opts" to mapOf("phobia" to true, "special" to true)))
        listOf("Олег", "Марта", "Тарас", "Іра", "Богдан").forEachIndexed { i, n ->
            patch(mapOf("players/p$i" to mapOf("name" to n, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        println("PHASE " + r().game?.phase + " round " + r().game?.round)
        val vm = GameViewModel(FakePlatform(), CoroutineScope(Dispatchers.Unconfined))
        var room by mutableStateOf(r())
        rule.setContent { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(430f), androidx.compose.ui.unit.Dp(900f)))) { GameScreen(vm, room) } } }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        println(rule.onRoot().printToString(maxDepth = 60).lines().filter { "Text" in it }.joinToString("\n"))
        rule.onAllNodesWithText("можна відкрити", substring = true).onFirst().performTouchInput { swipeUp(startY = bottom - 5f, endY = top - 300f, durationMillis = 300) }
        rule.mainClock.advanceTimeBy(1000)
        // Сервер підтвердив відкриття
        patch(mapOf("players/p0/revealed/prof" to true, "players/p0/revealedRound" to 1))
        room = r()
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        println("OK after reveal")
    }

    /** Як у справжньому застосунку: сервер, опитування, справжнє відкриття картки. */
    @Test fun swipeRevealLive() {
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to "Тест", "opts" to mapOf("phobia" to true, "special" to true)))
        listOf("Олег", "Марта", "Тарас", "Іра", "Богдан").forEachIndexed { i, n ->
            patch(mapOf("players/p$i" to mapOf("name" to n, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        val c = java.net.URI("http://127.0.0.1:8765/db/rooms/48213.json").toURL().openConnection() as java.net.HttpURLConnection
        c.requestMethod = "PUT"; c.doOutput = true; c.outputStream.write(root.toString().toByteArray()); c.inputStream.readBytes()
        val vm = GameViewModel(FakePlatform(), CoroutineScope(Dispatchers.Unconfined))
        rule.setContent { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(430f), androidx.compose.ui.unit.Dp(900f)))) { BunkerApp(vm) } } }
        vm.join("48213")
        repeat(30) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        println("ROOM " + vm.room?.game?.phase + " err=" + vm.error)
        rule.onAllNodesWithText("можна відкрити", substring = true).onFirst().performTouchInput { swipeUp(startY = bottom - 5f, endY = top - 300f, durationMillis = 300) }
        repeat(60) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        println("REVEALED " + vm.room?.player("p0")?.revealed + " err=" + vm.error)
        rule.waitForIdle()
    }

    @Test fun swipeSpecialLive() {
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to "Тест", "opts" to mapOf("phobia" to true, "special" to true)))
        listOf("Олег", "Марта", "Тарас", "Іра", "Богдан").forEachIndexed { i, n ->
            patch(mapOf("players/p$i" to mapOf("name" to n, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        val c = java.net.URI("http://127.0.0.1:8765/db/rooms/48213.json").toURL().openConnection() as java.net.HttpURLConnection
        c.requestMethod = "PUT"; c.doOutput = true; c.outputStream.write(root.toString().toByteArray()); c.inputStream.readBytes()
        val vm = GameViewModel(FakePlatform(), CoroutineScope(Dispatchers.Unconfined))
        rule.setContent { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(430f), androidx.compose.ui.unit.Dp(900f)))) { BunkerApp(vm) } } }
        vm.join("48213")
        repeat(30) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        repeat(9) {
            rule.onAllNodesWithText("ПРОФЕСІЯ", substring = true).onFirst() // існує
            rule.onAllNodes(hasText("Свайпни", substring = true) or hasText("Гортай", substring = true) or hasText("Зараз можна", substring = true)).onFirst().performTouchInput { swipe(start = Offset(centerX + 150f, top - 200f), end = Offset(centerX - 150f, top - 200f), durationMillis = 200) }
            repeat(10) { rule.mainClock.advanceTimeBy(100) }
        }
        println(rule.onRoot().printToString(maxDepth = 60).lines().filter { "Text" in it }.takeLast(8).joinToString("\n"))
        rule.onAllNodesWithText("ЗАСЕКРЕЧЕНО").onFirst().performTouchInput { swipeUp(startY = bottom - 5f, endY = top - 300f, durationMillis = 300) }
        repeat(30) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        rule.onAllNodesWithText("Зіграти", substring = true).onFirst().assertExists()
        println("SPECIAL OK")
    }

    /** Два персонажі, 2-й раунд: після свайпу рука перемикається на другого персонажа. */
    @Test fun swipeRound2TwoChars() {
        patch(mapOf("host" to "p0", "status" to "lobby", "name" to "Тест", "opts" to mapOf("phobia" to true, "special" to true)))
        listOf("Олег", "Марта").forEachIndexed { i, n ->
            patch(mapOf("players/p$i" to mapOf("name" to n, "joined" to i.toLong(), "alive" to true, "look" to Look.random(Random(i)).encode())))
        }
        patch(Logic.startGame(r(), Random(4)))
        r().players.forEach { p -> patch(mapOf("players/${p.id}/revealed/prof" to true, "players/${p.id}/revealedRound" to 1)) }
        patch(mapOf("game/round" to 2, "game/phase" to "reveal"))
        println("CHARS " + r().charsOf("p0").map { it.id })
        val c = java.net.URI("http://127.0.0.1:8765/db/rooms/48213.json").toURL().openConnection() as java.net.HttpURLConnection
        c.requestMethod = "PUT"; c.doOutput = true; c.outputStream.write(root.toString().toByteArray()); c.inputStream.readBytes()
        val vm = GameViewModel(FakePlatform(), CoroutineScope(Dispatchers.Unconfined))
        rule.setContent { ShelterTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(430f), androidx.compose.ui.unit.Dp(900f)))) { BunkerApp(vm) } } }
        vm.join("48213")
        repeat(30) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        rule.onAllNodesWithText("можна відкрити", substring = true).onFirst().performTouchInput { swipeUp(startY = bottom - 5f, endY = top - 300f, durationMillis = 300) }
        repeat(60) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        println("AFTER1 " + vm.room?.charsOf("p0")?.map { it.revealed })
        rule.onAllNodesWithText("можна відкрити", substring = true).onFirst().performTouchInput { swipeUp(startY = bottom - 5f, endY = top - 300f, durationMillis = 300) }
        repeat(60) { Thread.sleep(100); rule.mainClock.advanceTimeBy(100) }
        println("AFTER2 " + vm.room?.charsOf("p0")?.map { it.revealed })
    }
}
