package ua.bunker.game

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

val Orange = Color(0xFFFF9800)
val Bad = Color(0xFFE57373)
val Good = Color(0xFF81C784)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Orange, onPrimary = Color.Black,
                    secondary = Color(0xFFFFCC80),
                    background = Color(0xFF121212), surface = Color(0xFF1E1E1E),
                    surfaceVariant = Color(0xFF2A2A2A),
                )
            ) {
                val vm: GameViewModel = viewModel()
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                        val room = vm.room
                        when {
                            vm.code == null -> HomeScreen(vm)
                            room == null -> Loading(vm)
                            room.status == "lobby" -> LobbyScreen(vm, room)
                            room.status == "end" -> EndScreen(vm, room)
                            else -> GameScreen(vm, room)
                        }
                        val upd = vm.update
                        if (upd != null && room?.status != "game") {
                            UpdateDialog(vm, upd)
                        }
                        vm.error?.let { msg ->
                            AlertDialog(
                                onDismissRequest = { vm.error = null },
                                confirmButton = { TextButton({ vm.error = null }) { Text("OK") } },
                                text = { Text(msg) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateDialog(vm: GameViewModel, info: UpdateInfo) {
    val p = vm.updateProgress
    AlertDialog(
        onDismissRequest = { if (p == null) vm.dismissUpdate() },
        title = { Text("Нова версія ${info.versionName}") },
        text = {
            Column {
                if (info.notes.isNotBlank()) Text(info.notes)
                if (p != null && p < 1f) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                    Text("Завантаження… ${(p * 100).toInt()}%", fontSize = 12.sp, color = Color.Gray)
                }
            }
        },
        confirmButton = {
            Button({ vm.installUpdate() }, enabled = p == null || p >= 1f) {
                Text(if (p != null && p >= 1f) "Встановити" else "Оновити")
            }
        },
        dismissButton = { if (p == null) TextButton({ vm.dismissUpdate() }) { Text("Пізніше") } },
    )
}

@Composable
fun CloseRoomDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Закрити кімнату?") },
        text = { Text("Кімнату буде видалено для всіх гравців. Це не можна скасувати.") },
        confirmButton = { TextButton({ onDismiss(); vm.closeRoom() }) { Text("Закрити", color = Bad) } },
        dismissButton = { TextButton(onDismiss) { Text("Скасувати") } },
    )
}

@Composable
fun Loading(vm: GameViewModel) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(if (vm.offline) "Немає з'єднання, пробую ще…" else "Завантаження кімнати…")
        Spacer(Modifier.height(16.dp))
        TextButton({ vm.leave() }) { Text("Скасувати") }
    }
}

// ---------------- Головний екран ----------------

@Composable
fun HomeScreen(vm: GameViewModel) {
    var joinCode by remember { mutableStateOf("") }
    var showServer by remember { mutableStateOf(vm.server.isBlank()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Icon(Icons.Default.Warning, null, tint = Orange, modifier = Modifier.size(64.dp))
        Text("БУНКЕР", fontSize = 44.sp, fontWeight = FontWeight.Black, color = Orange)
        Text("Онлайн-гра на виживання", color = Color.Gray)
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = vm.name, onValueChange = vm::updateName,
            label = { Text("Твоє ім'я") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        MyLookRow(vm)
        Spacer(Modifier.height(16.dp))
        var newRoom by remember { mutableStateOf(false) }
        if (newRoom) CreateRoomDialog(onDismiss = { newRoom = false }) { ph, sp -> newRoom = false; vm.create(ph, sp) }
        Button({ newRoom = true }, Modifier.fillMaxWidth().height(52.dp), enabled = !vm.busy) {
            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Створити кімнату", fontSize = 16.sp)
        }
        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = joinCode, onValueChange = { joinCode = it.filter(Char::isDigit).take(5) },
            label = { Text("Код кімнати") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton({ vm.join(joinCode) }, Modifier.fillMaxWidth().height(52.dp), enabled = !vm.busy) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, null); Spacer(Modifier.width(8.dp)); Text("Увійти", fontSize = 16.sp)
        }
        if (vm.busy) { Spacer(Modifier.height(16.dp)); LinearProgressIndicator(Modifier.fillMaxWidth()) }

        Spacer(Modifier.height(32.dp))
        TextButton({ showServer = !showServer }) {
            Icon(Icons.Default.Settings, null); Spacer(Modifier.width(6.dp)); Text("Сервер")
        }
        if (showServer) {
            OutlinedTextField(
                value = vm.server, onValueChange = vm::updateServer,
                label = { Text("Адреса Firebase Realtime Database") },
                placeholder = { Text("https://….firebasedatabase.app") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Усі гравці мають вказати однакову адресу. Як її отримати — дивись інструкцію до додатка.",
                color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        RulesCard()
    }
}

@Composable
fun RulesCard() {
    var open by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.padding(16.dp)) {
            Text("Як грати ${if (open) "▲" else "▼"}", fontWeight = FontWeight.Bold)
            if (open) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Сталася катастрофа. Місць у бункері вдвічі менше, ніж персонажів. Гра триває 5 раундів.\n\n" +
                        "• Кожен отримує таємні картки: професія, біологія, здоров'я, хобі, багаж, факт і (якщо увімкнено) фобія.\n" +
                        "• Особливі умови (якщо увімкнено): таємна картка з ефектом, яку можна зіграти будь-коли, навіть після вигнання.\n" +
                        "• На початку раунду відкривається нова картка бункера (усього 5).\n" +
                        "• Щораунду кожен відкриває одну картку (у 1-му — професію) і переконує інших, що він потрібен у бункері.\n" +
                        "• З 2-го раунду — 0–2 голосування за раунд (за таблицею з інструкції). Нічия — хвилина на захист і переголосування між лідерами, знову нічия — жереб.\n" +
                        "• Вигнанець одразу відкриває всі картки, але далі голосує разом з усіма.\n" +
                        "• Після 5 раундів ті, хто лишився, потрапляють у бункер. Ціль «Порятунок» (до 7 персонажів): потрапити в бункер. " +
                        "«Відродження» (8+): серед тих, хто в бункері, має бути пара, що продовжить рід.\n" +
                        "• Удвох чи втрьох кожен грає двома персонажами.\n\n" +
                        "Спілкуйтеся голосом у Discord/Telegram — додаток веде гру сам.",
                    fontSize = 14.sp,
                )
            }
        }
    }
}

// ---------------- Лобі ----------------

@Composable
fun LobbyScreen(vm: GameViewModel, room: Room) {
    val ctx = LocalContext.current
    val isHost = room.host == vm.myId
    var confirmClose by remember { mutableStateOf(false) }
    if (confirmClose) CloseRoomDialog(vm) { confirmClose = false }
    BackHandler { vm.leave() }
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (room.name.isNotBlank()) {
            Text("Кімната", color = Color.Gray)
            Text(room.name, fontSize = 30.sp, fontWeight = FontWeight.Black, color = Orange, textAlign = TextAlign.Center)
            Text("Код: ${room.code}", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        } else {
            Text("Код кімнати", color = Color.Gray)
            Text(room.code, fontSize = 56.sp, fontWeight = FontWeight.Black, color = Orange, letterSpacing = 6.sp)
        }
        OutlinedButton({
            val title = if (room.name.isNotBlank()) " у кімнату «${room.name}»" else ""
            val text = "Заходь грати в «Бункер»$title! Код кімнати: ${room.code}" +
                if (!vm.serverBaked) "\nСервер: ${Repo.normalizeServer(vm.server)}" else ""
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
            }, "Запросити"))
        }) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text("Запросити друзів") }
        Spacer(Modifier.height(16.dp))
        Text(
            "Фобії: " + (if (room.phobias) "так" else "ні") + " · Особливі умови: " + (if (room.specials) "так" else "ні"),
            color = Color.Gray, fontSize = 12.sp,
        )
        Text("Гравці: ${room.players.size}", fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            items(room.players, key = { it.id }) { p ->
                val mine = p.id == vm.myId
                var editLook by remember { mutableStateOf(false) }
                if (editLook) LookDialog(vm.look, onPick = vm::updateLook) { editLook = false }
                Card(Modifier.fillMaxWidth().padding(vertical = 3.dp).then(if (mine) Modifier.clickable { editLook = true } else Modifier)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(if (mine) vm.look else p.look, emptyMap(), emptySet(), 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(p.name + if (mine) " (ти)" else "", Modifier.weight(1f))
                        if (mine) Text("змінити вигляд", color = Color.Gray, fontSize = 12.sp)
                        if (p.id == room.host) Icon(Icons.Default.Star, null, tint = Orange)
                    }
                }
            }
        }
        if (isHost) {
            Button({ vm.startGame() }, Modifier.fillMaxWidth().height(52.dp),
                enabled = !vm.busy && room.players.size >= Logic.MIN_PLAYERS) {
                Text("Почати гру", fontSize = 16.sp)
            }
            Text(
                if (Logic.twoCharacters(room.players.size)) "Вас ${room.players.size} — кожен гратиме двома персонажами"
                else "4–16 гравців. Удвох чи втрьох кожен грає двома персонажами",
                color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center,
            )
        } else {
            Text("Чекаємо, поки творець кімнати почне гру…", color = Color.Gray, textAlign = TextAlign.Center)
        }
        Row {
            TextButton({ vm.leave() }) { Text("Вийти з кімнати") }
            if (isHost) TextButton({ confirmClose = true }) { Text("Закрити кімнату", color = Bad) }
        }
        Text("Версія ${BuildConfig.VERSION_NAME}", color = Color.Gray, fontSize = 11.sp)
    }
}

// ---------------- Гра ----------------

@Composable
fun GameScreen(vm: GameViewModel, room: Room) {
    val g = room.game ?: return
    val me = room.player(vm.myId)
    val myChars = room.charsOf(vm.myId)
    val isHost = room.host == vm.myId
    var confirmReveal by remember { mutableStateOf<Pair<Player, String>?>(null) }
    var playing by remember { mutableStateOf<Player?>(null) }
    playing?.let { c -> room.player(c.id)?.let { SpecialDialog(vm, room, it) { playing = null } } }
    var confirmVote by remember { mutableStateOf<Player?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }
    if (confirmClose) CloseRoomDialog(vm) { confirmClose = false }
    BackHandler { confirmExit = true }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Раунд ${g.round} з ${Logic.ROUNDS}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Місць: ${g.seats} · У грі: ${room.alive.size} з ${g.total} · Ціль: ${Logic.goalTitle(g.goal)}", color = Color.Gray, fontSize = 13.sp)
                    Text("${room.name.ifBlank { "Кімната" }} · ${room.code}", color = Color.Gray, fontSize = 12.sp)
                }
                if (vm.offline) Icon(Icons.Default.CloudOff, null, tint = Bad)
                IconButton({ confirmExit = true }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) }
            }
        }
        item { PhaseCard(vm, room, g, me, isHost) }
        item { InfoCard("☢ ${g.catastrophe}", g.catastropheText, startOpen = g.round == 1) }
        item { InfoCard("🏠 Бункер", bunkerText(g, owners = room.players.associate { it.id to it.name + if (it.alive) "" else ", забрав у вигнання" }), startOpen = true) }

        myChars.forEach { c ->
            item(key = "my-" + c.id) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c.look, c.cards, c.revealed, 64.dp, c.alive)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        val who = if (myChars.size > 1) "Персонаж «${c.name}»" else "Мої картки"
                        Text(who + if (!c.alive) " (вигнанець)" else "", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Так його бачать інші", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
            item(key = "cards-" + c.id) { MyCards(c, g, onPlay = { playing = c }) { confirmReveal = c to it } }
        }

        item { Text("Гравці", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        items(room.players, key = { it.id }) { p ->
            PlayerCard(p, room, g, vm.myId, canVote = g.phase == "vote" &&
                p.id in g.candidates && p.alive && myChars.any { it.id != p.id }) { confirmVote = p }
        }
        item { LogCard(g.log) }
    }

    confirmReveal?.let { (c, key) ->
        AlertDialog(
            onDismissRequest = { confirmReveal = null },
            title = { Text("Відкрити «${categoryLabel(baseKey(key))}»?") },
            text = { Text((if (myChars.size > 1) "${c.name}: " else "") + (c.cards[key] ?: "")) },
            confirmButton = { Button({ vm.reveal(c.id, key); confirmReveal = null }) { Text("Відкрити") } },
            dismissButton = { TextButton({ confirmReveal = null }) { Text("Скасувати") } },
        )
    }
    confirmVote?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmVote = null },
            title = { Text("Голосувати проти ${p.name}?") },
            text = { Text((if (myChars.size > 1) "Проголосують обидва твої персонажі (крім самого ${p.name}). " else "") + "Голос можна змінити, поки не проголосували всі.") },
            confirmButton = { Button({ vm.vote(p.id); confirmVote = null }) { Text("Голосувати") } },
            dismissButton = { TextButton({ confirmVote = null }) { Text("Скасувати") } },
        )
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Вийти з гри?") },
            text = { Text(if (isHost) "Ти творець кімнати — без тебе гра зупиниться. Повернутися можна за тим самим кодом." else "Повернутися можна за тим самим кодом кімнати.") },
            confirmButton = {
                Row {
                    if (isHost) TextButton({ confirmExit = false; confirmClose = true }) { Text("Закрити кімнату", color = Bad) }
                    TextButton({ confirmExit = false; vm.leave() }) { Text("Вийти") }
                }
            },
            dismissButton = { TextButton({ confirmExit = false }) { Text("Залишитися") } },
        )
    }
}

@Composable
fun PhaseCard(vm: GameViewModel, room: Room, g: Game, me: Player?, isHost: Boolean) {
    val alive = room.alive
    val myChars = room.charsOf(vm.myId)
    val left = Logic.votesLeft(room, g)
    val (title, hint, waitingFor) = when (g.phase) {
        "reveal" -> Triple(
            "Відкриття карток",
            (if (g.round == 1) "У 1-му раунді всі відкривають професію. Розкажи, чому ти потрібен у бункері (≈30 с)."
            else "Відкрий одну картку на вибір і поясни, чому ти потрібен у бункері (≈30 с).") +
                if (alive.size < room.players.size) " Вигнанці карток не відкривають." else "",
            alive.filter { Logic.mustReveal(it, g) },
        )
        "discuss" -> Triple(
            "Обговорення",
            when {
                left > 0 -> "Загальне обговорення (≈1 хв): пропонуйте кандидатів на вигнання. Потім голосування" +
                    (if (left > 1) " — у цьому раунді їх $left." else ".")
                g.round >= Logic.ROUNDS -> "Це останній раунд. Після обговорення — фінал."
                else -> "У цьому раунді голосування немає. Коли всі готові — наступний раунд."
            },
            Logic.waitingReady(room, g),
        )
        "vote" -> Triple(
            if (g.revote) "Переголосування" else "Голосування",
            (if (g.revote) "Нічия! Голосуйте ще раз лише між: ${g.candidates.mapNotNull { room.player(it)?.name }.joinToString()}. Якщо знову нічия — вирішить жереб."
            else "Обери, кого вигнати (кнопка біля гравця).") + " Голосують усі, вигнанці теж.",
            Logic.waitingVoters(room, g),
        )
        "result" -> Triple(
            "Результат",
            (g.lastOut?.let { "${room.player(it)?.name} стає вигнанцем і відкриває всі картки." } ?: "Цього разу ніхто не вигнаний.") +
                if (left > 0) " Далі — ще одне голосування." else "",
            Logic.waitingReady(room, g),
        )
        else -> Triple("", "", emptyList())
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2A10)), border = BorderStroke(1.dp, Orange)) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Orange)
            Spacer(Modifier.height(4.dp))
            Text(hint)
            specialBanners(room, g).forEach { Text(it, color = Color(0xFFB39DDB), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp)) }
            if (g.phase == "result" && g.tally.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                g.tally.entries.sortedByDescending { it.value }.forEach { (id, n) ->
                    Text("${room.player(id)?.name}: $n ${Logic.votesWord(n)}", fontSize = 14.sp)
                }
            }
            if (g.phase == "vote") {
                myChars.mapNotNull { c -> g.votes[c.id] }.distinct().forEach {
                    Text("Твій голос: проти ${room.player(it)?.name}", color = Orange, modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (waitingFor.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Чекаємо: ${waitingFor.joinToString { it.name }}", color = Color.Gray, fontSize = 13.sp)
            }
            if ((g.phase == "discuss" || g.phase == "result") && me != null) {
                Spacer(Modifier.height(10.dp))
                val done = me.id in g.ready
                Button({ vm.ready() }, enabled = !done && !vm.busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (done) "Ти готовий ✓" else if (g.phase == "result") "Далі" else "Готовий")
                }
            }
            if (isHost && waitingFor.isNotEmpty()) {
                TextButton({ vm.skip() }, enabled = !vm.busy) { Text("Не чекати (ведучий)") }
            }
        }
    }
}

@Composable
fun InfoCard(title: String, text: String, startOpen: Boolean) {
    var open by remember { mutableStateOf(startOpen) }
    Card(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.padding(14.dp)) {
            Row { Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text(if (open) "▲" else "▼") }
            if (open) { Spacer(Modifier.height(6.dp)); Text(text, fontSize = 14.sp) }
        }
    }
}

@Composable
fun MyCards(me: Player, g: Game, onPlay: () -> Unit, onReveal: (String) -> Unit) {
    val allowed = if (g.phase == "reveal" && me.alive) Logic.allowedToReveal(me, g) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        me.shownCards().forEach { (key, label, value) ->
            val open = key in me.revealed
            Card(
                colors = CardDefaults.cardColors(containerColor = if (open) Color(0xFF263238) else MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label + if (open) " · відкрито" else " · приховано", color = if (open) Good else Color.Gray, fontSize = 12.sp)
                        Text(value, fontSize = 16.sp)
                    }
                    if (key in allowed) {
                        Button({ onReveal(key) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Відкрити") }
                    }
                }
            }
        }
        Specials.card(me.special)?.let { sc ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2140)), border = BorderStroke(1.dp, Color(0xFF9575CD))) {
                Column(Modifier.padding(12.dp).fillMaxWidth()) {
                    Text("Особливі умови · " + if (me.specialUsed) "зіграно" else "тільки ти бачиш", color = Color(0xFFB39DDB), fontSize = 12.sp)
                    Text(sc.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(sc.text, fontSize = 14.sp)
                    if (!me.specialUsed) {
                        Spacer(Modifier.height(6.dp))
                        Button(onPlay) { Text("Зіграти") }
                        Text("Можна будь-коли, навіть після вигнання", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerCard(p: Player, room: Room, g: Game, myId: String, canVote: Boolean, onVote: () -> Unit) {
    val status = when {
        g.phase == "vote" && p.id in g.votes -> "✓ проголосував"
        !p.alive -> "вигнанець"
        g.phase == "reveal" && Logic.mustReveal(p, g) -> "відкриває…"
        g.phase == "reveal" -> "✓ відкрив"
        (g.phase == "discuss" || g.phase == "result") && p.id in g.ready -> "✓ готовий"
        g.phase == "vote" && p.id in g.votes -> "✓ проголосував"
        else -> ""
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (p.alive) MaterialTheme.colorScheme.surface else Color(0xFF2A1A1A)),
        border = if (p.owner == myId) BorderStroke(1.dp, Color.Gray) else null,
    ) {
        Row(Modifier.padding(12.dp).fillMaxWidth()) {
        Avatar(p.look, p.cards, p.revealed, 84.dp, p.alive)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    p.name + if (p.owner == myId) " (ти)" else "",
                    fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    color = if (p.alive) Color.White else Bad, modifier = Modifier.weight(1f),
                )
                Text(status, color = if (p.alive) Color.Gray else Bad, fontSize = 12.sp)
            }
            val shown = p.shownCards().filter { it.first in p.revealed }
            if (shown.isEmpty()) Text("Ще нічого не відкрив", color = Color.Gray, fontSize = 13.sp)
            shown.forEach { (_, label, value) -> Text("$label: $value", fontSize = 14.sp) }
            if (p.specialUsed) Specials.card(p.special)?.let {
                Text("🃏 Зіграв «${it.title}»", fontSize = 13.sp, color = Color(0xFFB39DDB))
            }
            if (canVote) {
                Spacer(Modifier.height(6.dp))
                val mine = g.votes.any { (v, t) -> t == p.id && room.player(v)?.owner == myId }
                OutlinedButton(onVote, border = BorderStroke(1.dp, Bad)) {
                    Text(if (mine) "Твій голос ✓" else "Проти", color = Bad)
                }
            }
        }
        }
    }
}

@Composable
fun LogCard(log: List<String>) {
    if (log.isEmpty()) return
    InfoCard("📜 Хід гри", log.reversed().joinToString("\n"), startOpen = false)
}

// ---------------- Кінець ----------------

@Composable
fun EndScreen(vm: GameViewModel, room: Room) {
    val g = room.game
    var confirmClose by remember { mutableStateOf(false) }
    if (confirmClose) CloseRoomDialog(vm) { confirmClose = false }
    BackHandler { vm.leave() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Гра завершена", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Orange)
            g?.let { Text("${it.catastrophe} · ${it.seats} ${Logic.placesWord(it.seats)}", color = Color.Gray) }
        }
        g?.let { game -> item { GoalCard(game, room.alive) } }
        item { Text("Потрапили в бункер", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Good) }
        items(room.alive, key = { "a" + it.id }) { FullPlayer(it, vm.myId) }
        item { Text("Ті, хто в бункері, по черзі коментують свої картки, які відкрились у фіналі.", color = Color.Gray, fontSize = 13.sp) }
        val out = room.players.filter { !it.alive }
        if (out.isNotEmpty()) {
            item { Text("Залишились на поверхні", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Bad) }
            items(out, key = { "o" + it.id }) { FullPlayer(it, vm.myId) }
        }
        item {
            g?.let { InfoCard("🏠 Бункер", bunkerText(it, all = true, owners = room.players.associate { p -> p.id to p.name + if (p.alive) "" else ", забрав у вигнання" }), startOpen = false) }
        }
        item {
            if (room.host == vm.myId) Button({ vm.newGameSameRoom() }, Modifier.fillMaxWidth()) { Text("Нова гра в цій кімнаті") }
            OutlinedButton({ vm.leave() }, Modifier.fillMaxWidth()) { Text("Вийти") }
            if (room.host == vm.myId) TextButton({ confirmClose = true }, Modifier.fillMaxWidth()) { Text("Закрити кімнату", color = Bad) }
        }
    }
}

@Composable
fun FullPlayer(p: Player, myId: String) {
    Card {
        Row(Modifier.padding(12.dp).fillMaxWidth()) {
        Avatar(p.look, p.cards, p.cards.keys, 84.dp, true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name + if (p.owner == myId) " (ти)" else "", fontWeight = FontWeight.Bold)
            p.shownCards().forEach { (k, label, v) ->
                Text("$label: $v", fontSize = 14.sp, color = if (k in p.revealed) Color.White else Color.Gray)
            }
            Specials.card(p.special)?.let {
                Text("Особливі умови: ${it.title}" + if (p.specialUsed) " (зіграно)" else " (не зіграно)", fontSize = 13.sp, color = Color(0xFFB39DDB))
            }
        }
        }
    }
}

// ---------------- Аватар: вибір зовнішності ----------------

@Composable
fun MyLookRow(vm: GameViewModel) {
    var edit by remember { mutableStateOf(false) }
    if (edit) LookDialog(vm.look, onPick = vm::updateLook) { edit = false }
    Row(Modifier.fillMaxWidth().clickable { edit = true }, verticalAlignment = Alignment.CenterVertically) {
        AvatarPreview(vm.look, 64.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Твій персонаж", fontWeight = FontWeight.Bold)
            Text("Відкриті картки домальовують його під час гри", color = Color.Gray, fontSize = 12.sp)
        }
        TextButton({ edit = true }) { Text("Змінити") }
    }
}

@Composable
fun LookDialog(start: Look, onPick: (Look) -> Unit, onDismiss: () -> Unit) {
    var l by remember { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Твій персонаж") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarPreview(l, 120.dp)
                Spacer(Modifier.height(8.dp))
                Swatches("Шкіра", Look.SKINS, l.skin) { l = l.copy(skin = it) }
                Swatches("Волосся", Look.HAIRS, l.hair) { l = l.copy(hair = it) }
                Swatches("Одяг", Look.SHIRTS, l.shirt) { l = l.copy(shirt = it) }
                Text("Обличчя", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Look.FACES.indices.forEach { i ->
                        Box(Modifier.clickable { l = l.copy(face = i) }) {
                            AvatarPreview(l.copy(face = i), 44.dp)
                            if (i == l.face) Box(Modifier.size(44.dp).border(2.dp, Orange, CircleShape))
                        }
                    }
                }
                TextButton({ l = Look.random() }) { Text("🎲 Випадково") }
            }
        },
        confirmButton = { TextButton({ onPick(l); onDismiss() }) { Text("Готово") } },
        dismissButton = { TextButton(onDismiss) { Text("Скасувати") } },
    )
}

@Composable
private fun Swatches(title: String, colors: List<Color>, selected: Int, onSelect: (Int) -> Unit) {
    Text(title, color = Color.Gray, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colors.forEachIndexed { i, c ->
            Box(
                Modifier.size(26.dp).background(c, CircleShape)
                    .border(if (i == selected) 3.dp else 1.dp, if (i == selected) Orange else Color.DarkGray, CircleShape)
                    .clickable { onSelect(i) }
            )
        }
    }
}

// ---------------- Бункер і фінал ----------------

/** Опис бункера: базові умови + відкриті картки бункера (по одній за раунд). */
fun bunkerText(g: Game, all: Boolean = false, owners: Map<String, String> = emptyMap()): String = buildString {
    g.bunker.forEach { append("• ").append(it).append('\n') }
    if (g.bunkerCards.isNotEmpty()) {
        val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
        append("\nКартки бункера:\n")
        fun line(key: String, c: String) = when {
            key in g.bunkerRemoved -> "• ❌ $c (вилучено)"
            g.bunkerOwner[key] != null -> "• $c (привласнив ${owners[g.bunkerOwner[key]] ?: "?"})"
            else -> "• $c"
        }
        g.bunkerCards.forEachIndexed { i, c -> append(if (i < open) line("c$i", c) else "• 🔒 відкриється в ${i + 1}-му раунді").append('\n') }
        g.bunkerExtra.entries.sortedBy { it.key }.forEach { (k, c) -> append(line(k, c)).append('\n') }
    }
}.trimEnd()

@Composable
fun GoalCard(g: Game, survivors: List<Player>) {
    val revival = g.goal == "revival"
    val couple = Logic.hasCouple(survivors)
    val miracle = survivors.firstOrNull { it.id == g.miracle }
    val win = Logic.goalReached(g, survivors)
    Card(colors = CardDefaults.cardColors(containerColor = if (win) Color(0xFF1B3A20) else Color(0xFF3A1B1B))) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Text("Ціль: ${Logic.goalTitle(g.goal)}", fontWeight = FontWeight.Bold, color = if (win) Good else Bad)
            Text(
                when {
                    !revival -> "Усі, хто потрапив у бункер, перемогли!"
                    miracle != null -> "${miracle.name} вагітний завдяки «Непорочному зачаттю» — рід продовжиться. Перемога!"
                    couple -> "У бункері є чоловік і жінка — рід можна продовжити. Перемога!" +
                        "\nЯкщо вік, безплідність чи інше викликає сумнів — вирішіть обговоренням, голосуванням або монеткою."
                    else -> "У бункері немає пари різної статі — рід не продовжиться. Поразка."
                },
                fontSize = 14.sp,
            )
        }
    }
}

// ---------------- Особливі умови ----------------

/** Що зараз діє від зіграних карток. */
fun specialBanners(room: Room, g: Game): List<String> {
    fun n(id: String) = room.player(id)?.name ?: "?"
    val out = mutableListOf<String>()
    if (g.silenceRound == g.round && g.phase in setOf("reveal", "discuss")) out += "🤫 Мовчання: до голосування лише жести й пантоміма"
    if (g.forcedRound == g.round && g.forcedCat != null) out += "🎯 Влучний запит: відкривайте «${categoryLabel(g.forcedCat)}», якщо вона ще закрита"
    g.mods.filter { it.round == g.round && (it.vote == -1 || it.vote == g.voteNo) }.forEach { m ->
        out += when (m.type) {
            "mul" -> "📁 Компромат: голоси проти ${n(m.target)} ×2"
            "ignore" -> "🚫 Голос ${n(m.who)} не враховується"
            "loud" -> "📢 Голос ${n(m.who)} рахується як два"
            "friend" -> "🤝 ${n(m.who)} не голосує проти ${n(m.target)}"
            else -> return@forEach
        }
    }
    g.extra.forEach { (id, k) -> out += "⚫ Чорна мітка: ${n(id)} отримує +$k у голосуванні" }
    if (g.banned.isNotEmpty() && g.phase == "vote") out += "🔁 План Б: кожен обирає іншого кандидата, ніж минулого разу"
    return out
}

@Composable
fun SpecialDialog(vm: GameViewModel, room: Room, me: Player, onDismiss: () -> Unit) {
    val g = room.game ?: return
    val own = Specials.card(me.special) ?: return
    val c = Specials.effective(own.id, g)
    var target by remember { mutableStateOf<String?>(null) }
    var cat by remember { mutableStateOf<String?>(null) }
    var bunker by remember { mutableStateOf<String?>(null) }
    var keep by remember { mutableStateOf(0) }
    var part by remember { mutableStateOf("age") }
    val drawn = remember { Specials.drawFacts(room) }

    @Composable
    fun Pick(label: String, selected: Boolean, onClick: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected, onClick); Text(label, fontSize = 14.sp)
        }
    }

    val ready = when (c?.need) {
        null -> false
        Need.NONE -> true
        Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART -> target != null
        Need.CATEGORY -> cat != null
        Need.BUNKER -> bunker != null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🃏 ${own.title}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(own.text, fontSize = 14.sp)
                if (c == null) { Text("Ще ніхто не зіграв картку — нема що повторювати.", color = Bad); return@Column }
                if (own.id == "same_again") Text("Повториться: «${c.title}» — ${c.text}", fontSize = 13.sp, color = Color(0xFFB39DDB))
                Spacer(Modifier.height(8.dp))
                when (c.need) {
                    Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART -> {
                        val ts = Specials.targets(c.id, me, room)
                        if (c.need == Need.TARGET_KEEP) {
                            Text("Яку картку фактів залишити собі?", fontWeight = FontWeight.Bold)
                            drawn.forEachIndexed { i, f -> Pick(f, keep == i) { keep = i } }
                            Text("Кому віддати іншу?", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                        } else Text("Обери гравця:", fontWeight = FontWeight.Bold)
                        if (ts.isEmpty()) Text("Зараз немає кого обрати.", color = Color.Gray)
                        ts.forEach { t ->
                            val extra = when (c.id) {
                                "elixir", "mistake", "swap_bio" -> t.openKeys("bio").firstOrNull()?.let { " — ${t.cards[it]}" }
                                "pills", "expired_pills", "swap_health" -> t.openKeys("health").firstOrNull()?.let { " — ${t.cards[it]}" }
                                "fake_diploma" -> t.openKeys("prof").firstOrNull()?.let { " — ${t.cards[it]}" }
                                "need_more", "swap_bag_all" -> t.openKeys("bag").joinToString { t.cards[it]!! }.ifEmpty { null }?.let { " — $it" }
                                "swap_fact" -> t.openKeys("fact").firstOrNull()?.let { " — ${t.cards[it]}" }
                                else -> null
                            } ?: ""
                            Pick(t.name + (if (!t.alive) " (вигнанець)" else "") + extra, target == t.id) { target = t.id }
                        }
                        if (c.need == Need.TARGET_PART) {
                            Text("Що взяти?", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                            Pick("Вік", part == "age") { part = "age" }
                            Pick("Стать", part == "gender") { part = "gender" }
                        }
                    }
                    Need.CATEGORY -> {
                        Text("Який тип карток відкривають усі?", fontWeight = FontWeight.Bold)
                        CATEGORIES.filter { (k, _) -> room.players.any { k in it.cards } }.forEach { (k, l) -> Pick(l, cat == k) { cat = k } }
                    }
                    Need.BUNKER -> {
                        Text("Обери відкриту картку бункера:", fontWeight = FontWeight.Bold)
                        val list = Specials.openBunker(g).filter { c.id != "first_found" || it.first !in g.bunkerOwner }
                        if (list.isEmpty()) Text("Немає відкритих карток бункера.", color = Color.Gray)
                        list.forEach { (k, t) -> Pick(t, bunker == k) { bunker = k } }
                    }
                    Need.NONE -> Text("Зіграти зараз?", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button({
                vm.playSpecial(me.id, SpecialArgs(target, cat, bunker, keep, part, drawn)); onDismiss()
            }, enabled = ready && !vm.busy) { Text("Зіграти") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Скасувати") } },
    )
}

@Composable
fun CreateRoomDialog(onDismiss: () -> Unit, onCreate: (phobias: Boolean, specials: Boolean) -> Unit) {
    var phobias by remember { mutableStateOf(true) }
    var specials by remember { mutableStateOf(true) }
    @Composable
    fun Opt(title: String, hint: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(hint, color = Color.Gray, fontSize = 12.sp) }
            Switch(on, set)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Нова кімната") },
        text = {
            Column {
                Opt("Фобії", "Сьома картка персонажа. В інструкції її немає", phobias) { phobias = it }
                Opt("Особливі умови", "Кожен отримує таємну картку з особливим ефектом", specials) { specials = it }
            }
        },
        confirmButton = { Button({ onCreate(phobias, specials) }) { Text("Створити") } },
        dismissButton = { TextButton(onDismiss) { Text("Скасувати") } },
    )
}
