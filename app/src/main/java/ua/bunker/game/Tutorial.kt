package ua.bunker.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------- Навчання для нових гравців ----------------

/** Покрокове навчання поверх головного екрана. Тексти — у спільному [Tutorial]. */
@Composable
fun TutorialScreen(vm: GameViewModel) {
    val steps = Tutorial.Step.entries
    var at by rememberSaveable { mutableStateOf(0) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var votedFor by rememberSaveable { mutableStateOf<String?>(null) }
    val step = steps[at]
    PlatformBack { if (at > 0) at-- else vm.closeTutorial() }
    Box(
        Modifier.fillMaxSize().concrete()
            // поглинаємо дотики, щоб не натиснути щось під навчанням
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (at == 0) LanguagePicker(vm)
                Spacer(Modifier.weight(1f))
                TextButton({ vm.closeTutorial() }) { Text(tr("Skip", "Пропустити", "Пропустить", "Überspringen", "Saltar", "Salta", "Pular")) }
            }
            HazardStripes(Modifier.fillMaxWidth().height(8.dp))
            key(step) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    // По центру, а якщо не влазить (малий екран, великий текст) — гортається
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        when (step) {
                            Tutorial.Step.GOAL -> ShelterLogo(Modifier.fillMaxWidth())
                            Tutorial.Step.ROOM -> CodePlate("48213", 44.sp)
                            Tutorial.Step.CARDS -> RevealDemo(revealed) { revealed = true }
                            Tutorial.Step.VOTE -> VoteDemo(votedFor) { votedFor = it }
                            Tutorial.Step.FINAL -> Specials.card("loud")?.let { SpecialHandCard(it, 150.dp) }
                        }
                        val done = if (step == Tutorial.Step.CARDS) revealed else votedFor != null
                        Tutorial.task(step, done)?.let {
                            Text(it, color = if (done) Good else Orange, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            Tutorial.title(step).uppercase(), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold,
                            fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = 1.sp, color = Orange, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(Tutorial.text(step), textAlign = TextAlign.Center)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
                steps.indices.forEach { i ->
                    Box(Modifier.padding(horizontal = 4.dp).size(if (i == at) 10.dp else 7.dp).clip(CircleShape).background(if (i == at) Orange else Pal.Line))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (at > 0) GOutlinedButton({ at-- }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text(tr("Back", "Назад", "Назад", "Zurück", "Atrás", "Indietro", "Voltar")) }
                GButton({ if (at < steps.lastIndex) at++ else vm.closeTutorial() }, Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(if (at < steps.lastIndex) tr("Next", "Далі", "Дальше", "Weiter", "Siguiente", "Avanti", "Próximo") else tr("Let's play", "До гри", "К игре", "Los geht's", "¡A jugar!", "Si gioca", "Vamos jogar"))
                }
            }
        }
    }
}

/** Мова на першому кроці: якщо мови телефона в грі немає, новачок інакше не прочитає навчання. */
@Composable
private fun LanguagePicker(vm: GameViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }) {
            Icon(Icons.Default.Language, "Language", Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)); Text(vm.lang.native)
        }
        DropdownMenu(open, { open = false }) {
            Lang.entries.filter { it != Lang.ELF }.forEach { l -> DropdownMenuItem({ Text(l.native) }, { open = false; vm.updateLang(l.code) }) }
        }
    }
}

/** Проба: свайп угору відкриває картку, як у справжній грі. */
@Composable
private fun RevealDemo(revealed: Boolean, onReveal: () -> Unit) {
    SwipeUp(!revealed, onReveal) {
        GameCard(
            "prof", Code.show(Code.card("prof", 0)), 160.dp,
            tag = if (revealed) tr("everyone sees it", "бачать усі", "видят все", "alle sehen sie", "la ven todos", "la vedono tutti", "todos veem") else tr("only you", "тільки ти", "только ты", "nur du", "solo tú", "solo tu", "só você"),
            tagIcon = if (revealed) Icons.Default.LockOpen else Icons.Default.Lock,
        )
    }
}

/** Проба: кнопка «Проти» на плитці гравця, як у справжній грі. */
@Composable
private fun VoteDemo(votedFor: String?, onVote: (String) -> Unit) {
    val names = listOf(tr("Emma", "Марта", "Марта", "Anna", "Lucía", "Giulia", "Ana"), tr("Jack", "Тарас", "Тарас", "Felix", "Hugo", "Luca", "Lucas"))
    val players = remember(names) {
        names.mapIndexed { i, n ->
            val cards = mapOf("prof" to Code.card("prof", i * 5 + 1), "hobby" to Code.card("hobby", i + 1))
            Player("demo$i", n, 0, true, cards, cards.keys, 1, Look.random(kotlin.random.Random(i + 3)))
        }
    }
    val game = remember {
        Game(
            catastrophe = "", catastropheText = "", bunker = emptyList(), bunkerCards = emptyList(), seats = 2, total = 4, goal = "rescue",
            voteNo = 0, round = 2, phase = "vote", votes = emptyMap(), ready = emptySet(), candidates = emptySet(), revote = false,
            tally = emptyMap(), lastOut = null, log = emptyList(),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        players.forEach { p ->
            Box(Modifier.width(130.dp)) { PlayerTile(p, game, "", canVote = true, voted = votedFor == p.id, onOpen = {}, onVote = { onVote(p.id) }) }
        }
    }
}

// ---------------- Підказки під час гри ----------------

/** Підказка до поточного моменту гри: «Зрозуміло» ховає її назавжди, друга кнопка вимикає всі. */
@Composable
fun TipCard(vm: GameViewModel, id: String, modifier: Modifier = Modifier) {
    Panel(modifier.fillMaxWidth(), border = Pal.Band, color = Pal.PanelHi) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp)) {
            Row {
                Icon(Icons.Default.Lightbulb, null, tint = Pal.Band, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(Tips.text(id, vm.classicLayout), fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton({ vm.toggleTips() }) { Text(tr("Turn off tips", "Вимкнути підказки", "Выключить подсказки", "Tipps ausschalten", "Quitar consejos", "Disattiva suggerimenti", "Desligar dicas"), color = Pal.Muted, fontSize = 13.sp) }
                TextButton({ vm.tipSeen(id) }) { Text(tr("Got it", "Зрозуміло", "Понятно", "Verstanden", "Entendido", "Ho capito", "Entendi"), fontSize = 13.sp) }
            }
        }
    }
}

// ---------------- Вихід із застосунку ----------------

/**
 * «Назад» там, де далі лише вихід (головний екран, завантаження кімнати): спершу питаємо.
 * Вимикається в налаштуваннях — тоді працює звичайний системний вихід.
 */
@Composable
fun ExitGuard(vm: GameViewModel) {
    var asking by remember { mutableStateOf(false) }
    val exit = rememberAppExit()
    PlatformBack(enabled = vm.askExit) { asking = true }
    if (!asking) return
    AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(tr("Exit the app?", "Вийти із застосунку?", "Выйти из приложения?", "App beenden?", "¿Salir de la aplicación?", "Uscire dall'app?", "Sair do aplicativo?")) },
        text = { Text(tr("You can turn this question off in the settings.", "Це запитання можна вимкнути в налаштуваннях.", "Этот вопрос можно отключить в настройках.", "Diese Frage kannst du in den Einstellungen ausschalten.", "Puedes desactivar esta pregunta en los ajustes.", "Puoi disattivare questa domanda nelle impostazioni.", "Você pode desativar esta pergunta nas configurações."), color = Pal.Muted) },
        confirmButton = { TextButton({ asking = false; exit() }) { Text(tr("Exit", "Вийти", "Выйти", "Beenden", "Salir", "Esci", "Sair")) } },
        dismissButton = { TextButton({ asking = false }) { Text(tr("Stay", "Залишитися", "Остаться", "Bleiben", "Quedarse", "Resta", "Ficar")) } },
    )
}
