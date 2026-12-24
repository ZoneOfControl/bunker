package ua.bunker.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.EncodedImageFormat
import org.junit.Rule
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Навчання новачка й підказки в грі. Знімки — у desktop/build/tutorial. */
class TutorialFlow {
    @get:Rule val rule = createComposeRule()

    private class FakePlatform(vararg saved: Pair<String, String>) : Platform {
        val m = mutableMapOf("id" to "p0", "lang" to "uk", *saved)
        override val versionCode = 999
        override val versionName = "test"
        override val defaultServer = "https://example.firebaseio.com"
        override val updateKey = "apk"
        override val updateLabel = ""
        override val selfUpdate = false
        override val hasBack = true
        override fun load(key: String) = m[key]
        override fun save(key: String, value: String?) { if (value == null) m.remove(key) else m[key] = value }
        override fun share(text: String) = null
        override suspend fun install(info: UpdateInfo, progress: (Float) -> Unit) = null
    }

    private fun vm(pf: Platform) = GameViewModel(pf, CoroutineScope(Dispatchers.Unconfined))

    private fun room(phase: String, round: Int = 1): Room {
        val ids = listOf("p0", "p1", "p2", "p3", "p4")
        val names = listOf("Олег", "Марта", "Тарас", "Іра", "Богдан")
        val dealt = Cards.deal(ids, Random(4)).cards
        val open = if (round == 1 && phase == "reveal") emptySet() else setOf("prof")
        val players = ids.mapIndexed { i, id -> Player(id, names[i], i.toLong(), true, dealt[id]!!, open, if (phase == "reveal") round - 1 else round, Look.random(Random(i))) }
        val g = Game(
            catastrophe = Code.card("cat", 0), catastropheText = "", bunker = emptyList(), bunkerCards = emptyList(), seats = 2, total = 5, goal = "rescue",
            voteNo = 0, round = round, phase = phase, votes = emptyMap(), ready = emptySet(), candidates = ids.toSet(), revote = false,
            tally = emptyMap(), lastOut = null, log = emptyList(),
        )
        return Room("48213", "", "p0", status = "game", players = players, game = g)
    }

    @Test fun newcomerGoesThroughTheTutorial() {
        val pf = FakePlatform()
        val vm = vm(pf)
        assertTrue(vm.tutorialOpen && vm.tipsOn)
        rule.setContent { Box(Modifier.requiredSize(400.dp, 760.dp)) { BunkerApp(vm) } }
        rule.mainClock.autoAdvance = false // картка в навчанні весь час погойдується
        val dir = File("build/tutorial").apply { mkdirs() }
        var n = 0
        fun step() {
            rule.mainClock.advanceTimeBy(600)
            val png = org.jetbrains.skia.Image.makeFromBitmap(rule.onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
            File(dir, "step_${n++}.png").writeBytes(png.bytes)
        }
        step()
        rule.onNodeWithText("Далі").performClick(); step()
        rule.onNodeWithText("48213").assertExists()
        rule.onNodeWithText("Далі").performClick(); step()
        rule.onNodeWithText("тільки ти", substring = true).performTouchInput { swipeUp(startY = centerY, endY = centerY - 200f, durationMillis = 300) }
        step(); step()
        rule.onNodeWithText("Готово! Тепер цю картку бачать усі").assertExists()
        rule.onNodeWithText("Далі").performClick(); step()
        rule.onAllNodesWithText("ПРОТИ").onFirst().performClick(); step()
        rule.onNodeWithText("Твій голос ✓").assertExists()
        rule.onNodeWithText("Далі").performClick(); step()
        rule.onNodeWithText("До гри").performClick(); step()
        assertFalse(vm.tutorialOpen)
        rule.onNodeWithText("Створити кімнату").assertExists()
        // після перезапуску навчання вже не з'являється, а підказки лишаються
        vm(pf).let { assertFalse(it.tutorialOpen); assertTrue(it.tipsOn) }
    }

    @Test fun tutorialCanBeSkipped() {
        val pf = FakePlatform()
        val vm = vm(pf)
        rule.setContent { BunkerApp(vm) }
        rule.onNodeWithText("Пропустити").performClick()
        assertFalse(vm.tutorialOpen)
        assertEquals(Tutorial.DONE, pf.m[Tutorial.KEY])
    }

    @Test fun oldPlayersAreNotBothered() {
        val vm = vm(FakePlatform("name" to "Олег"))
        assertFalse(vm.tutorialOpen || vm.tipsOn)
        assertTrue(vm.askExit)
    }

    @Test fun tipsHideAndComeBack() {
        val pf = FakePlatform()
        val vm = vm(pf)
        val r = room("vote", 2)
        assertEquals(Tips.VOTE, vm.tipFor(r))
        vm.tipSeen(Tips.VOTE)
        assertEquals(null, vm.tipFor(r))
        assertEquals(null, vm(pf).tipFor(r)) // пам'ятаємо після перезапуску
        vm.toggleTips(); vm.toggleTips()
        assertEquals(Tips.VOTE, vm.tipFor(r))
    }

    @Test fun shots() {
        val dir = File("build/tutorial").apply { mkdirs() }
        fun shot(name: String, w: Int = 400, h: Int = 800, content: @androidx.compose.runtime.Composable () -> Unit) {
            val sc = ImageComposeScene(w, h, Density(1f), content = content)
            sc.render(0); sc.render(500_000_000L)
            File(dir, "$name.png").writeBytes(sc.render(1_500_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            sc.close()
        }
        for (l in listOf("uk", "de")) shot("start_$l") { BunkerApp(vm(FakePlatform("lang" to l))) }
        val vm = vm(FakePlatform("tutorial" to "done", "tips" to "on"))
        shot("home") { BunkerApp(vm) }
        fun game(n: String, r: Room, h: Int = 800) = shot(n, h = h) { ShelterTheme { Box(Modifier.concrete()) { GameScreen(vm, r) } } }
        game("tip_reveal", room("reveal"))
        game("tip_reveal_small", room("reveal"), 640)
        game("tip_discuss", room("discuss"))
        game("tip_vote", room("vote", 2))
        shot("tip_wide", 1280, 800) { ShelterTheme { Box(Modifier.concrete()) { GameScreen(vm, room("reveal")) } } }
        shot("tip_lobby") { ShelterTheme { Box(Modifier.concrete()) { LobbyScreen(vm, room("reveal").copy(status = "lobby")) } } }
        vm.settingsOpen = true
        shot("settings", h = 2600) { BunkerApp(vm) }
    }
}
