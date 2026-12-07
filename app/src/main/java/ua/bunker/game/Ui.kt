package ua.bunker.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.sp

val Orange = Color(Style.YELLOW)
val Bad = Color(Style.BAD)
val Good = Color(Style.GOOD)

/** Увесь інтерфейс гри. Однаковий на Android і Mac. */
@Composable
fun BunkerApp(vm: GameViewModel) {
    ShelterTheme {
        val density = androidx.compose.ui.platform.LocalDensity.current
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, density.fontScale * vm.textScale),
        ) {
        Surface(Modifier.fillMaxSize().concrete(), color = Color.Transparent, contentColor = Pal.Text) {
            Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                val room = vm.room
                // На широкому екрані меню й лобі — акуратною колонкою по центру
                @Composable
                fun Narrow(content: @Composable () -> Unit) =
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 600.dp)) { content() } }
                when {
                    vm.code == null -> Narrow { HomeScreen(vm) }
                    room == null -> Narrow { Loading(vm) }
                    room.status == "lobby" -> Narrow { LobbyScreen(vm, room) }
                    room.status == "end" -> Narrow { EndScreen(vm, room) }
                    else -> GameScreen(vm, room)
                }
                if (room != null) GameEvents(vm, room)
                ExileBanner(vm)
                if (vm.settingsOpen) SettingsScreen(vm)
                val upd = vm.update
                if (upd != null && (room?.status != "game" || vm.settingsOpen)) {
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

/** Кнопка-шестерня, що відкриває налаштування. */
@Composable
fun SettingsButton(vm: GameViewModel, size: Dp = 44.dp) {
    IconButton({ vm.settingsOpen = true }, Modifier.size(size)) {
        Icon(Icons.Default.Settings, "Налаштування", Modifier.size(size * 0.55f))
    }
}

// ---------------- Налаштування ----------------

@Composable
fun SettingsScreen(vm: GameViewModel) {
    PlatformBack { vm.settingsOpen = false }
    Box(
        Modifier.fillMaxSize().concrete()
            // поглинаємо дотики, щоб не натиснути щось у грі під налаштуваннями
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "НАЛАШТУВАННЯ", Modifier.weight(1f), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold,
                    fontSize = 26.sp, letterSpacing = 1.sp, color = Orange,
                )
                IconButton({ vm.settingsOpen = false }) { Icon(Icons.Default.Close, "Закрити") }
            }
            HazardStripes(Modifier.fillMaxWidth().height(8.dp))

            @Composable
            fun Opt(title: String, hint: String, on: Boolean, toggle: () -> Unit) {
                Row(Modifier.fillMaxWidth().clickable { toggle() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(title, fontWeight = FontWeight.Bold)
                        Text(hint, color = Pal.Muted, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                    Switch(on, { toggle() })
                }
            }
            @Composable
            fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
                SectionTitle(title, Modifier.padding(top = 20.dp, bottom = 6.dp))
                Panel(Modifier.fillMaxWidth()) { Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { content() } }
            }

            Section("Звук і вібрація") {
                Opt("Звук", "Сигнали на твій хід, голосування, вигнання й кінець таймера", vm.soundOn) { vm.toggleSound() }
                if (vm.pf.canVibrate) Opt("Вібрація", "Ті самі події — коротка вібрація телефона", vm.vibrateOn) { vm.toggleVibrate() }
            }
            Section("Екран") {
                Opt("Не гасити екран", "Поки ти в кімнаті чи в грі, екран не вимикається", vm.keepAwake) { vm.toggleKeepAwake() }
                Opt(
                    "Класичний екран гри",
                    "Вигляд як у версії 1.10: картки списком, усе одне під одним, картка відкривається кнопкою. Вимкнено — компактний екран з каруселлю",
                    vm.classicLayout,
                ) { vm.toggleClassicLayout() }
                Text("Розмір тексту", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Звичайний", "Більший", "Великий").zip(TEXT_SCALES).forEach { (label, k) ->
                        val sel = vm.textScale == k
                        Box(
                            Modifier.weight(1f).clip(chamfer(8.dp))
                                .background(if (sel) Orange else Pal.PanelHi)
                                .clickable { vm.updateTextScale(k) }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // «Аа» показуємо одразу в цьому розмірі
                                Text("Аа", fontSize = (18 * k / vm.textScale).sp, fontWeight = FontWeight.Bold, color = if (sel) Pal.Ink else Pal.Text)
                                Text(label, fontSize = (12 / vm.textScale).sp, color = if (sel) Pal.Ink else Pal.Muted)
                            }
                        }
                    }
                }
            }
            Section("Захист від випадкових дій") {
                Opt("Підтверджувати відкриття картки", "Після свайпу вгору спершу спитає «Відкрити?»", vm.askReveal) { vm.toggleAskReveal() }
                Opt("Підтверджувати голос", "Перед голосом проти гравця спитає «Голосувати?»", vm.askVote) { vm.toggleAskVote() }
            }
            Section("Сервер") {
                OutlinedTextField(
                    value = vm.server, onValueChange = vm::updateServer,
                    label = { Text("Адреса Firebase Realtime Database") },
                    placeholder = { Text("https://….firebasedatabase.app") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
                Text(
                    "Усі гравці мають вказати однакову адресу. Як її отримати — дивись інструкцію до додатка.",
                    color = Pal.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            val latest = vm.latest
            if (latest != null) {
                GButton({ vm.showUpdate() }, Modifier.fillMaxWidth()) { Text("Оновити до версії ${latest.versionName}") }
            } else {
                GOutlinedButton({ vm.checkUpdateNow() }, Modifier.fillMaxWidth(), enabled = vm.manualCheck != "Перевіряю…") {
                    Text("Перевірити оновлення")
                }
            }
            vm.manualCheck?.let { Text(it, color = Pal.Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center) }
            Spacer(Modifier.height(20.dp))
            RulesCard()
            Text(
                "Версія ${vm.pf.versionName}", color = Pal.Muted, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp), textAlign = TextAlign.Center,
            )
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
                    Text("Завантаження… ${(p * 100).toInt()}%", fontSize = 12.sp, color = Pal.Muted)
                }
            }
        },
        confirmButton = {
            GButton({ vm.installUpdate() }, enabled = p == null || p >= 1f) {
                Text(if (p != null && p >= 1f) "Встановити" else vm.pf.updateLabel)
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
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        ShelterLogo(Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        HazardStripes(Modifier.fillMaxWidth().height(10.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            "ПЕРЕКОНАЙ ІНШИХ, ЩО САМЕ ТИ ПОТРІБЕН В УКРИТТІ", color = Pal.Band, fontFamily = LocalFonts.current.display,
            fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = vm.name, onValueChange = vm::updateName,
            label = { Text("Твоє ім'я") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        MyLookRow(vm)
        Spacer(Modifier.height(16.dp))
        var newRoom by remember { mutableStateOf(false) }
        if (newRoom) CreateRoomDialog(onDismiss = { newRoom = false }) { ph, sp -> newRoom = false; vm.create(ph, sp) }
        GButton({ newRoom = true }, Modifier.fillMaxWidth().height(52.dp), enabled = !vm.busy) {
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
        GOutlinedButton({ vm.join(joinCode) }, Modifier.fillMaxWidth().height(52.dp), enabled = !vm.busy) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, null); Spacer(Modifier.width(8.dp)); Text("Увійти", fontSize = 16.sp)
        }
        if (vm.busy) { Spacer(Modifier.height(16.dp)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
        Spacer(Modifier.height(24.dp))
    }
    Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { SettingsButton(vm) }
    }
}

@Composable
fun RulesCard() {
    var open by remember { mutableStateOf(false) }
    Panel(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.padding(16.dp)) {
            Text("ЯК ГРАТИ ${if (open) "▲" else "▼"}", fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Pal.Yellow)
            if (open) {
                Spacer(Modifier.height(8.dp))
                Text(
                    Texts.RULES,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

// ---------------- Лобі ----------------

/** Код кімнати на «штукатурці» червоним трафаретом. */
@Composable
fun CodePlate(code: String, size: androidx.compose.ui.unit.TextUnit) {
    Box(Modifier.padding(top = 6.dp).background(Pal.Plaster, chamfer(8.dp)).padding(horizontal = 18.dp, vertical = 2.dp)) {
        Text(code, fontSize = size, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Pal.Red, letterSpacing = 6.sp)
    }
}

@Composable
fun LobbyScreen(vm: GameViewModel, room: Room) {
    val isHost = room.host == vm.myId
    var confirmClose by remember { mutableStateOf(false) }
    if (confirmClose) CloseRoomDialog(vm) { confirmClose = false }
    PlatformBack { vm.leave() }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (room.name.isNotBlank()) {
            Text("КІМНАТА", color = Pal.Muted, fontFamily = LocalFonts.current.display, letterSpacing = 2.sp)
            Text(room.name.uppercase(), fontSize = 30.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Orange, textAlign = TextAlign.Center)
            CodePlate(room.code, 30.sp)
        } else {
            Text("КОД КІМНАТИ", color = Pal.Muted, fontFamily = LocalFonts.current.display, letterSpacing = 2.sp)
            CodePlate(room.code, 52.sp)
        }
        Spacer(Modifier.height(10.dp))
        GOutlinedButton({
            val title = if (room.name.isNotBlank()) " у кімнату «${room.name}»" else ""
            val text = "Заходь грати в «Укриття №17»$title! Код кімнати: ${room.code}" +
                if (!vm.serverBaked) "\nСервер: ${Repo.normalizeServer(vm.server)}" else ""
            vm.pf.share(text)?.let { vm.error = it }
        }) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text("Запросити друзів") }
        Spacer(Modifier.height(16.dp))
        Text(
            "Фобії: " + (if (room.phobias) "так" else "ні") + " · Особливі умови: " + (if (room.specials) "так" else "ні"),
            color = Pal.Muted, fontSize = 12.sp,
        )
        SectionTitle("Гравці: ${room.players.size}", Modifier.fillMaxWidth().padding(top = 8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            items(room.players, key = { it.id }) { p ->
                val mine = p.id == vm.myId
                var editLook by remember { mutableStateOf(false) }
                if (editLook) LookDialog(vm.look, onPick = vm::updateLook) { editLook = false }
                Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp).then(if (mine) Modifier.clickable { editLook = true } else Modifier), border = if (mine) Pal.Yellow.copy(alpha = 0.6f) else Pal.Line) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(if (mine) vm.look else p.look, emptyMap(), emptySet(), 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(p.name + if (mine) " (ти)" else "", Modifier.weight(1f))
                        if (mine) Text("змінити вигляд", color = Pal.Muted, fontSize = 12.sp)
                        if (p.id == room.host) Icon(Icons.Default.Star, null, tint = Orange)
                    }
                }
            }
        }
        if (isHost) {
            GButton({ vm.startGame() }, Modifier.fillMaxWidth().height(52.dp),
                enabled = !vm.busy && room.players.size >= Logic.MIN_PLAYERS) {
                Text("Почати гру", fontSize = 16.sp)
            }
            Text(
                if (Logic.twoCharacters(room.players.size)) "Вас ${room.players.size} — кожен гратиме двома персонажами"
                else "4–16 гравців. Удвох чи втрьох кожен грає двома персонажами",
                color = Pal.Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
            )
        } else {
            Text("Чекаємо, поки творець кімнати почне гру…", color = Pal.Muted, textAlign = TextAlign.Center)
        }
        Row {
            TextButton({ vm.leave() }) { Text("Вийти з кімнати") }
            if (isHost) TextButton({ confirmClose = true }) { Text("Закрити кімнату", color = Bad) }
        }
        Text("Версія ${vm.pf.versionName}", color = Pal.Muted, fontSize = 11.sp)
    }
    Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { SettingsButton(vm) }
    }
}

// ---------------- Гра ----------------

@Composable
fun GameScreen(vm: GameViewModel, room: Room) {
    val g = room.game ?: return
    val me = room.player(vm.myId)
    val myChars = room.charsOf(vm.myId)
    val isHost = room.host == vm.myId
    var playing by remember { mutableStateOf<Player?>(null) }
    playing?.let { c -> room.player(c.id)?.let { SpecialDialog(vm, room, it) { playing = null } } }
    var confirmVote by remember { mutableStateOf<Player?>(null) }
    fun askVote(p: Player) { if (vm.askVote) confirmVote = p else vm.vote(p.id) }
    // Відкриття картки свайпом: одразу або після підтвердження (налаштування)
    var confirmReveal by remember { mutableStateOf<Pair<Player, String>?>(null) }
    fun reveal(c: Player, key: String) { if (vm.askReveal) confirmReveal = c to key else vm.reveal(c.id, key) }
    var confirmExit by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }
    if (confirmClose) CloseRoomDialog(vm) { confirmClose = false }

    val classic = vm.classicLayout
    val header: @Composable () -> Unit = if (classic) { {
        // Класична шапка (як у 1.10)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Раунд ${g.round} з ${Logic.ROUNDS}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Місць: ${g.seats} · У грі: ${room.alive.size} з ${g.total} · Ціль: ${Logic.goalTitle(g.goal)}", color = Pal.Muted, fontSize = 13.sp)
                Text("${room.name.ifBlank { "Кімната" }} · ${room.code}", color = Pal.Muted, fontSize = 12.sp)
            }
            if (vm.offline) Icon(Icons.Default.CloudOff, null, tint = Bad)
            IconButton({ vm.toggleSound() }) {
                Icon(if (vm.soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, "Звук")
            }
            SettingsButton(vm)
            IconButton({ confirmExit = true }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) }
        }
    } } else { {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("РАУНД ${g.round}/${Logic.ROUNDS}", fontSize = 20.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Orange, letterSpacing = 1.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                "Місць ${g.seats} · У грі ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}",
                color = Pal.Muted, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, modifier = Modifier.weight(1f),
            )
            if (vm.offline) Icon(Icons.Default.CloudOff, null, tint = Bad, modifier = Modifier.size(20.dp))
            IconButton({ vm.toggleSound() }, Modifier.size(36.dp)) {
                Icon(if (vm.soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, "Звук", Modifier.size(20.dp))
            }
            SettingsButton(vm, 36.dp)
            IconButton({ confirmExit = true }, Modifier.size(36.dp)) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(20.dp)) }
        }
    } }
    val catastrophe: @Composable () -> Unit = { CatastropheCard(g) }
    val bunker: @Composable () -> Unit = {
        BunkerBoard(g, owners = room.players.associate { it.id to it.name + if (it.alive) "" else ", забрав у вигнання" })
    }
    fun titleOf(c: Player) = if (myChars.size > 1) "Персонаж «${c.name}»" else "Мої картки"
    fun canVoteOn(p: Player) = g.phase == "vote" && p.id in g.candidates && p.alive && myChars.any { it.id != p.id }
    fun votedOn(p: Player) = g.votes.any { (v, t) -> t == p.id && room.player(v)?.owner == vm.myId }
    var dossier by remember { mutableStateOf<String?>(null) }
    dossier?.let { id ->
        room.player(id)?.let { p ->
            PlayerDossier(p, g, vm.myId, canVoteOn(p), votedOn(p), onVote = { dossier = null; askVote(p) }) { dossier = null }
        }
    }
    val tiles: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Гравці")
            CardGrid(room.players, minWidth = 100.dp, gap = 8.dp) { p, w ->
                Box(Modifier.width(w)) {
                    PlayerTile(p, g, vm.myId, canVoteOn(p), votedOn(p), onOpen = { dossier = p.id }) { askVote(p) }
                }
            }
        }
    }

    // Рука (карусель моїх карток): сама розгортається, коли час відкривати, і згортається після відкриття
    val needReveal = myChars.filter { g.phase == "reveal" && Logic.mustReveal(it, g) }
    val needKey = if (needReveal.isEmpty()) null else "${g.round}:" + needReveal.joinToString { it.id }
    var handOpen by remember { mutableStateOf(false) }
    var handAuto by remember { mutableStateOf(false) }
    var handChar by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(needKey, classic) {
        if (needKey != null && !classic) { handOpen = true; handAuto = true; handChar = needReveal.first().id }
        else if (handAuto) { handOpen = false; handAuto = false }
    }
    PlatformBack { if (handOpen && !classic) handOpen = false else confirmExit = true }
    val handFor = myChars.firstOrNull { it.id == handChar } ?: myChars.firstOrNull()
    val switcherUi: @Composable () -> Unit = {
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            myChars.forEach { c ->
                FilterChip(c.id == handFor?.id, { handChar = c.id }, label = { Text(c.name) })
            }
        }
    }
    val switcher = if (myChars.size > 1) switcherUi else null
    val hand: @Composable (Player, (() -> Unit)?, (@Composable () -> Unit)?) -> Unit = { c, collapse, sw ->
        // Своя карусель для кожного персонажа: інакше після перемикання вона шукає картки за старою кількістю й падає
        key(c.id) { MyHand(c, g, titleOf(c), onReveal = { reveal(c, it) }, onPlay = { playing = c }, onCollapse = collapse, switcher = sw) }
    }
    val gap = Arrangement.spacedBy(10.dp)

    if (classic) {
        ClassicGameBody(
            vm, room, g, me, isHost, header,
            catastrophe = { ClassicInfoCard("☢ ${g.catastrophe}", g.catastropheText, startOpen = g.round == 1) },
            bunker = {
                ClassicInfoCard("🏠 Укриття", bunkerText(g, owners = room.players.associate { it.id to it.name + if (it.alive) "" else ", забрав у вигнання" }), startOpen = true)
            },
            myHeader = { c -> ClassicMyHeader(c, titleOf(c)) },
            myCards = { c -> ClassicMyCards(c, g, onPlay = { playing = c }) { confirmReveal = c to it } }, // як раніше: кнопка «Відкрити» завжди питає
            playerCard = { p -> ClassicPlayerCard(p, g, vm.myId, canVoteOn(p), votedOn(p)) { askVote(p) } },
        )
    } else BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 1000.dp) {
            // Широкий екран (Mac на весь екран): гравці | хід гри | мої картки
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                header()
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Колонка руки не гортається: картка зменшується, щоб усе влазило по висоті,
                    // і свайп двома пальцями не плутається з прокруткою
                    val handColumn: @Composable (Player, (@Composable () -> Unit)?) -> Unit = { c, sw ->
                        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                            val opened = c.revealed.isNotEmpty()
                            val chrome = ((if (opened) 290 else 210) + (if (sw != null) 50 else 0)).dp // заголовок, відкриті, підказка, крапки, відступи
                            val card = ((maxHeight - chrome) / 1.36f).coerceIn(90.dp, 230.dp)
                            key(c.id) { MyHand(c, g, titleOf(c), onReveal = { reveal(c, it) }, onPlay = { playing = c }, onCollapse = null, switcher = sw, maxCard = card) }
                        }
                    }
                    if (myChars.size == 2) {
                        // Двоє персонажів: руки по краях, усе інше посередині (гортається лише центр)
                        handColumn(myChars[0], null)
                        LazyColumn(Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = gap) {
                            item { tiles() }
                            item { PhaseCard(vm, room, g, me, isHost) }
                            item { catastrophe() }
                            item { bunker() }
                            item { LogCard(g.log) }
                        }
                        handColumn(myChars[1], null)
                    } else {
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                            item { tiles() }
                            item { LogCard(g.log) }
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                            item { PhaseCard(vm, room, g, me, isHost) }
                            item { catastrophe() }
                            item { bunker() }
                        }
                        handFor?.let { handColumn(it, switcher) } // 3+ персонажів — перемикач
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = gap) {
                item { header() }
                item { PhaseCard(vm, room, g, me, isHost) }
                item { tiles() }
                myChars.forEach { c ->
                    item(key = "strip-" + c.id) { MyStrip(c, g, titleOf(c)) { handChar = c.id; handOpen = true; handAuto = false } }
                }
                item { CompactWorldRow(g) { bunker() } }
                item { LogCard(g.log) }
            }
            // Затемнення + рука знизу
            androidx.compose.animation.AnimatedVisibility(
                handOpen && handFor != null, Modifier.fillMaxSize(),
                enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(),
            ) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null,
                ) { handOpen = false })
            }
            androidx.compose.animation.AnimatedVisibility(
                handOpen && handFor != null, Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                enter = androidx.compose.animation.slideInVertically { it }, exit = androidx.compose.animation.slideOutVertically { it },
            ) {
                Box(Modifier.padding(8.dp)) { handFor?.let { hand(it, { handOpen = false; handAuto = false }, switcher) } }
            }
        }
    }

    confirmReveal?.let { (c, key) ->
        AlertDialog(
            onDismissRequest = { confirmReveal = null },
            title = { Text("Відкрити «${categoryLabel(baseKey(key))}»?") },
            text = { Text((if (myChars.size > 1) "${c.name}: " else "") + (c.cards[key] ?: "")) },
            confirmButton = { GButton({ vm.reveal(c.id, key); confirmReveal = null }) { Text("Відкрити") } },
            dismissButton = { TextButton({ confirmReveal = null }) { Text("Скасувати") } },
        )
    }
    confirmVote?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmVote = null },
            title = { Text("Голосувати проти ${p.name}?") },
            text = { Text((if (myChars.size > 1) "Проголосують обидва твої персонажі (крім самого ${p.name}). " else "") + "Голос можна змінити, поки не проголосували всі.") },
            confirmButton = { GButton({ vm.vote(p.id); confirmVote = null }) { Text("Голосувати") } },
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
fun PhaseCard(vm: GameViewModel, room: Room, g: Game, me: Player?, isHost: Boolean, big: Boolean = false) {
    val myChars = room.charsOf(vm.myId)
    val (title, hint, waitingFor) = Texts.phase(room, g)
    Panel(border = Orange, stripes = true) {
        Column((if (big) Modifier.padding(16.dp) else Modifier.padding(horizontal = 12.dp, vertical = 8.dp)).fillMaxWidth()) {
            Text(title.uppercase(), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = if (big) 22.sp else 17.sp, color = Orange, letterSpacing = 0.5.sp)
            if (big) { Spacer(Modifier.height(4.dp)); Text(hint) } else Text(hint, fontSize = 13.sp, lineHeight = 17.sp)
            specialBanners(room, g).forEach { Text(it, color = Pal.Band, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp)) }
            TimerRow(vm, g, big)
            if (g.phase == "result" && g.tally.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                g.tally.entries.sortedByDescending { it.value }.forEach { (id, n) ->
                    Text("${room.player(id)?.name}: $n ${Logic.votesWord(n)}", fontSize = 13.sp)
                }
            }
            if (g.phase == "vote") {
                myChars.mapNotNull { c -> g.votes[c.id] }.distinct().forEach {
                    Text("Твій голос: проти ${room.player(it)?.name}", color = Orange, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (waitingFor.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Чекаємо: ${waitingFor.joinToString { it.name }}", color = Pal.Muted, fontSize = 12.sp)
            }
            if ((g.phase == "discuss" || g.phase == "result") && me != null) {
                Spacer(Modifier.height(6.dp))
                val done = me.id in g.ready
                GButton({ vm.ready() }, enabled = !done && !vm.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    Text(if (done) "Ти готовий ✓" else if (g.phase == "result") "Далі" else "Готовий")
                }
            }
            if (isHost && waitingFor.isNotEmpty()) {
                TextButton({ vm.skip() }, enabled = !vm.busy, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp), modifier = Modifier.heightIn(min = 30.dp)) { Text("Не чекати (ведучий)", fontSize = 13.sp) }
            }
        }
    }
}

@Composable
fun InfoCard(title: String, text: String, startOpen: Boolean) {
    var open by remember { mutableStateOf(startOpen) }
    Panel(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.padding(14.dp)) {
            Row {
                Text(title.uppercase(), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Text(if (open) "▲" else "▼", color = Orange)
            }
            if (open) { Spacer(Modifier.height(6.dp)); Text(text, fontSize = 14.sp) }
        }
    }
}

/** Розкладає картки рядами: стільки в рядку, скільки влізе (не менше двох). */
@Composable
fun <T> CardGrid(items: List<T>, minWidth: Dp, gap: Dp = 10.dp, item: @Composable (T, Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = ((maxWidth + gap) / (minWidth + gap)).toInt().coerceAtLeast(2)
        val w = (maxWidth - gap * (cols - 1)) / cols
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            items.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Top) {
                    row.forEach { item(it, w) }
                }
            }
        }
    }
}

/** Катастрофа — широка червона картка. */
@Composable
fun CatastropheCard(g: Game) {
    var open by remember { mutableStateOf(g.round == 1) }
    WideCard("catastrophe", g.catastrophe, Modifier.clickable { open = !open }) {
        if (open) { Spacer(Modifier.height(4.dp)); Text(g.catastropheText, fontSize = 14.sp, color = Pal.Text) }
        else Text("Натисни, щоб прочитати", fontSize = 12.sp, color = Pal.Muted)
    }
}

/** Укриття: умови й картки укриття (закриті — сорочкою догори). */
@Composable
fun BunkerBoard(g: Game, owners: Map<String, String>, all: Boolean = false) {
    Panel(border = Pal.frame("bunker")) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, null, tint = Orange, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("УКРИТТЯ", fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Orange)
            }
            Spacer(Modifier.height(6.dp))
            g.bunker.forEach { Text("• $it", fontSize = 14.sp) }
            if (g.bunkerCards.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
                val keyed = g.bunkerCards.mapIndexed { i, c -> Triple("c$i", c, i < open) } +
                    g.bunkerExtra.entries.sortedBy { it.key }.map { Triple(it.key, it.value, true) }
                CardGrid(keyed, minWidth = 92.dp, gap = 8.dp) { (key, c, shown), w ->
                    val i = key.removePrefix("c").toIntOrNull()
                    if (!shown) CardBack(w, caption = "${(i ?: 0) + 1}-й раунд")
                    else Box {
                        GameCard("bunker", c, w, title = "Укриття", dim = key in g.bunkerRemoved)
                        val note = when {
                            key in g.bunkerRemoved -> "вилучено"
                            g.bunkerOwner[key] != null -> owners[g.bunkerOwner[key]] ?: "?"
                            else -> null
                        }
                        if (note != null) Text(
                            note, Modifier.align(Alignment.Center).background(if (key in g.bunkerRemoved) Pal.Red else Pal.Ink, chamfer(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            color = Pal.Text, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** Відкрита картка іншого гравця в компактному вигляді: кольорова мітка категорії + значення. */
@Composable
fun CardChip(cat: String, label: String, value: String, dim: Boolean = false) {
    Row(Modifier.padding(vertical = 2.dp).alpha(if (dim) 0.45f else 1f).clip(chamfer(6.dp)).background(Pal.Ink).border(1.dp, Pal.frame(cat), chamfer(6.dp)), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label.uppercase(), Modifier.background(Pal.frame(cat)).padding(horizontal = 6.dp, vertical = 3.dp),
            color = Color.White, fontSize = 11.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.SemiBold,
        )
        Text(value, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 14.sp, color = Pal.Text)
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
    PlatformBack { vm.leave() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("ГРА ЗАВЕРШЕНА", fontSize = 32.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Orange)
            g?.let { Text("${it.catastrophe} · ${it.seats} ${Logic.placesWord(it.seats)}", color = Pal.Muted) }
        }
        g?.let { game -> item { GoalCard(game, room.alive) } }
        item { SectionTitle("Потрапили в укриття", color = Good) }
        items(room.alive, key = { "a" + it.id }) { FullPlayer(it, vm.myId) }
        item { Text("Ті, хто в укритті, по черзі коментують свої картки, які відкрились у фіналі.", color = Pal.Muted, fontSize = 13.sp) }
        val out = room.players.filter { !it.alive }
        if (out.isNotEmpty()) {
            item { SectionTitle("Залишились на поверхні", color = Bad) }
            items(out, key = { "o" + it.id }) { FullPlayer(it, vm.myId) }
        }
        item {
            g?.let { BunkerBoard(it, all = true, owners = room.players.associate { p -> p.id to p.name + if (p.alive) "" else ", забрав у вигнання" }) }
        }
        item {
            if (room.host == vm.myId) GButton({ vm.newGameSameRoom() }, Modifier.fillMaxWidth()) { Text("Нова гра в цій кімнаті") }
            GOutlinedButton({ vm.leave() }, Modifier.fillMaxWidth()) { Text("Вийти") }
            if (room.host == vm.myId) TextButton({ confirmClose = true }, Modifier.fillMaxWidth()) { Text("Закрити кімнату", color = Bad) }
        }
    }
}

@Composable
fun FullPlayer(p: Player, myId: String) {
    Panel {
        Row(Modifier.padding(12.dp).fillMaxWidth()) {
        Avatar(p.look, p.cards, p.cards.keys, 84.dp, true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name + if (p.owner == myId) " (ти)" else "", fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            p.shownCards().forEach { (k, label, v) -> CardChip(baseKey(k), label, v, dim = k !in p.revealed) }
            Specials.card(p.special)?.let {
                Text("Особливі умови: ${it.title}" + if (p.specialUsed) " (зіграно)" else " (не зіграно)", fontSize = 13.sp, color = Pal.Band)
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
            Text("Відкриті картки домальовують його під час гри", color = Pal.Muted, fontSize = 12.sp)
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
                Text("Обличчя", color = Pal.Muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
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
    Text(title, color = Pal.Muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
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


@Composable
fun GoalCard(g: Game, survivors: List<Player>) {
    val (win, text) = Texts.goal(g, survivors)
    Panel(color = if (win) Color(0xFF1A2A17) else Color(0xFF2A1714), border = if (win) Good else Bad, stripes = true) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Text("ЦІЛЬ: ${Logic.goalTitle(g.goal).uppercase()}", fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (win) Good else Bad)
            Text(
                text,
                fontSize = 14.sp,
            )
        }
    }
}

// ---------------- Особливі умови ----------------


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
                if (own.id == "same_again") Text("Повториться: «${c.title}» — ${c.text}", fontSize = 13.sp, color = Pal.Band)
                Spacer(Modifier.height(8.dp))
                when (c.need) {
                    Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART -> {
                        val ts = Specials.targets(c.id, me, room)
                        if (c.need == Need.TARGET_KEEP) {
                            Text("Яку картку фактів залишити собі?", fontWeight = FontWeight.Bold)
                            drawn.forEachIndexed { i, f -> Pick(f, keep == i) { keep = i } }
                            Text("Кому віддати іншу?", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                        } else Text("Обери гравця:", fontWeight = FontWeight.Bold)
                        if (ts.isEmpty()) Text("Зараз немає кого обрати.", color = Pal.Muted)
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
                        Text("Обери відкриту картку укриття:", fontWeight = FontWeight.Bold)
                        val list = Specials.openBunker(g).filter { c.id != "first_found" || it.first !in g.bunkerOwner }
                        if (list.isEmpty()) Text("Немає відкритих карток укриття.", color = Pal.Muted)
                        list.forEach { (k, t) -> Pick(t, bunker == k) { bunker = k } }
                    }
                    Need.NONE -> Text("Зіграти зараз?", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            GButton({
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
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(hint, color = Pal.Muted, fontSize = 12.sp) }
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
        confirmButton = { GButton({ onCreate(phobias, specials) }) { Text("Створити") } },
        dismissButton = { TextButton(onDismiss) { Text("Скасувати") } },
    )
}

// ---------------- Таймер, звуки, банер вигнання ----------------

/** Поточний час, що оновлюється кожні 200 мс, поки [active]. */
@Composable
fun rememberNow(active: Boolean): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(active) {
        while (active) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(200) }
        now = System.currentTimeMillis()
    }
    return now
}

@Composable
fun TimerRow(vm: GameViewModel, g: Game, big: Boolean = false) {
    val end = g.timerAt + g.timerSecs * 1000L
    val running = g.timerSecs > 0 && System.currentTimeMillis() < end
    val now = rememberNow(running)
    val left = ((end - now) / 1000).coerceAtLeast(0)
    Spacer(Modifier.height(if (big) 8.dp else 4.dp))
    if (g.timerSecs > 0 && now < end) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⏱ ${g.timerLabel}", fontSize = if (big) 16.sp else 13.sp, modifier = Modifier.weight(1f))
            Text("%d:%02d".format(left / 60, left % 60), fontSize = if (big) 28.sp else 20.sp, fontWeight = FontWeight.Black,
                color = if (left <= 5) Bad else Orange)
            TextButton({ vm.stopTimer() }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.heightIn(min = 30.dp)) { Text("Стоп", fontSize = 13.sp) }
        }
        LinearProgressIndicator(progress = { (end - now).toFloat() / (g.timerSecs * 1000f) }, modifier = Modifier.fillMaxWidth())
    } else {
        val (secs, label) = when {
            g.phase == "reveal" -> 30 to "Виступ"
            g.phase == "vote" && g.revote -> 60 to "Захист"
            g.phase == "discuss" -> 60 to "Обговорення"
            else -> return
        }
        GOutlinedButton({ vm.startTimer(secs, label) }, Modifier.heightIn(min = 32.dp), enabled = !vm.busy, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
            Text("⏱ $label ${if (secs < 60) "$secs с" else "${secs / 60} хв"}")
        }
    }
}

/** Звуки на події гри: твоя черга, голосування, особлива умова, вигнання, кінець таймера. */
@Composable
fun GameEvents(vm: GameViewModel, room: Room) {
    val g = room.game ?: return
    val mine = room.charsOf(vm.myId)
    val myTurn = g.phase == "reveal" && mine.any { Logic.mustReveal(it, g) }
    val lastLog = g.log.lastOrNull().orEmpty()
    var seen by remember(room.code) { mutableStateOf<List<Any?>?>(null) }
    val now = listOf(g.round, g.phase, g.revote, myTurn, g.log.size, g.lastOut)
    LaunchedEffect(now) {
        val prev = seen
        seen = now
        if (prev == null) return@LaunchedEffect // перший показ — без звуків
        when {
            g.lastOut != null && g.lastOut != prev[5] -> {
                vm.sound(Sound.EXILE)
                room.player(g.lastOut)?.let { vm.exiled = it }
            }
            lastLog.startsWith("🃏") && g.log.size != prev[4] -> vm.sound(Sound.CARD)
            g.phase == "vote" && (prev[1] != "vote" || g.revote != prev[2]) -> vm.sound(Sound.VOTE)
            myTurn && prev[3] != true -> vm.sound(Sound.TURN)
        }
    }
    // сигнал, коли спільний таймер добіг кінця
    val end = g.timerAt + g.timerSecs * 1000L
    LaunchedEffect(g.timerAt, g.timerSecs) {
        val wait = end - System.currentTimeMillis()
        if (g.timerSecs > 0 && wait > 0) { kotlinx.coroutines.delay(wait); vm.sound(Sound.TIMER) }
    }
}

@Composable
fun ExileBanner(vm: GameViewModel) {
    val p = vm.exiled
    LaunchedEffect(p) { if (p != null) { kotlinx.coroutines.delay(3500); vm.exiled = null } }
    androidx.compose.animation.AnimatedVisibility(
        visible = p != null,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 1.4f),
        exit = androidx.compose.animation.fadeOut(),
    ) {
        val shown = remember(p) { p } ?: return@AnimatedVisibility
        Box(
            Modifier.fillMaxSize().background(Color(0xE6120000)).clickable { vm.exiled = null },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("☢", fontSize = 64.sp, color = Bad)
                Avatar(shown.look, shown.cards, shown.cards.keys, 160.dp, true)
                Spacer(Modifier.height(12.dp))
                Text(shown.name, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("ВИГНАНЕЦЬ", fontSize = 44.sp, fontWeight = FontWeight.Black, color = Bad, letterSpacing = 6.sp)
                Text("залишається на поверхні", color = Pal.Muted)
            }
        }
    }
}

// ---------------- Класичний екран гри (як у 1.10) ----------------

/** Старе компонування: блоки один під одним; на широкому екрані — гравці | хід гри | мої картки. */
@Composable
fun ClassicGameBody(
    vm: GameViewModel, room: Room, g: Game, me: Player?, isHost: Boolean,
    header: @Composable () -> Unit,
    catastrophe: @Composable () -> Unit,
    bunker: @Composable () -> Unit,
    myHeader: @Composable (Player) -> Unit,
    myCards: @Composable (Player) -> Unit,
    playerCard: @Composable (Player) -> Unit,
) {
    val myChars = room.charsOf(vm.myId)
    val gap = Arrangement.spacedBy(10.dp)
    val playersTitle: @Composable () -> Unit = { Text("Гравці", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
    val log: @Composable () -> Unit = {
        if (g.log.isNotEmpty()) ClassicInfoCard("📜 Хід гри", g.log.reversed().joinToString("\n"), startOpen = false)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 1000.dp) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                header()
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    LazyVerticalGrid(
                        GridCells.Adaptive(320.dp), Modifier.weight(1.5f).fillMaxHeight(),
                        verticalArrangement = gap, horizontalArrangement = gap,
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) { playersTitle() }
                        gridItems(room.players, key = { it.id }) { playerCard(it) }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                        item { ClassicPhaseCard(vm, room, g, me, isHost) }
                        item { catastrophe() }
                        item { bunker() }
                        item { log() }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                        myChars.forEach { c ->
                            item(key = "my-" + c.id) { myHeader(c) }
                            item(key = "cards-" + c.id) { myCards(c) }
                        }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = gap) {
                item { header() }
                item { ClassicPhaseCard(vm, room, g, me, isHost) }
                item { catastrophe() }
                item { bunker() }
                myChars.forEach { c ->
                    item(key = "my-" + c.id) { myHeader(c) }
                    item(key = "cards-" + c.id) { myCards(c) }
                }
                item { playersTitle() }
                items(room.players, key = { it.id }) { playerCard(it) }
                item { log() }
            }
        }
    }
}

/** Проста картка, що розгортається по натиску (катастрофа, укриття, хід гри). */
@Composable
fun ClassicInfoCard(title: String, text: String, startOpen: Boolean) {
    var open by remember { mutableStateOf(startOpen) }
    Card(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.padding(14.dp)) {
            Row { Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text(if (open) "▲" else "▼") }
            if (open) { Spacer(Modifier.height(6.dp)); Text(text, fontSize = 14.sp) }
        }
    }
}

@Composable
fun ClassicPhaseCard(vm: GameViewModel, room: Room, g: Game, me: Player?, isHost: Boolean) {
    val myChars = room.charsOf(vm.myId)
    val (title, hint, waitingFor) = Texts.phase(room, g)
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2A10)), border = BorderStroke(1.dp, Orange)) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Orange)
            Spacer(Modifier.height(4.dp))
            Text(hint)
            specialBanners(room, g).forEach { Text(it, color = Color(0xFFB39DDB), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp)) }
            TimerRow(vm, g, big = true)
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
                Text("Чекаємо: ${waitingFor.joinToString { it.name }}", color = Pal.Muted, fontSize = 13.sp)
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
fun ClassicMyHeader(c: Player, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Avatar(c.look, c.cards, c.revealed, 64.dp, c.alive)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title + if (!c.alive) " (вигнанець)" else "", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Так його бачать інші", color = Pal.Muted, fontSize = 12.sp)
        }
    }
}

/** Мої картки списком «категорія · значення»; ті, що можна відкрити зараз, — з кнопкою «Відкрити». */
@Composable
fun ClassicMyCards(me: Player, g: Game, onPlay: () -> Unit, onReveal: (String) -> Unit) {
    val allowed = if (g.phase == "reveal" && me.alive) Logic.allowedToReveal(me, g) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        me.shownCards().forEach { (key, label, value) ->
            val open = key in me.revealed
            Card(colors = CardDefaults.cardColors(containerColor = if (open) Color(0xFF263238) else MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label + if (open) " · відкрито" else " · приховано", color = if (open) Good else Pal.Muted, fontSize = 12.sp)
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
                        Text("Можна будь-коли, навіть після вигнання", color = Pal.Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/** Гравець: аватар, відкриті картки рядками «категорія: значення», статус і кнопка «Проти». */
@Composable
fun ClassicPlayerCard(p: Player, g: Game, myId: String, canVote: Boolean, voted: Boolean, onVote: () -> Unit) {
    val status = when {
        g.phase == "vote" && p.id in g.votes -> "✓ проголосував"
        !p.alive -> "вигнанець"
        g.phase == "reveal" && Logic.mustReveal(p, g) -> "відкриває…"
        g.phase == "reveal" -> "✓ відкрив"
        (g.phase == "discuss" || g.phase == "result") && p.id in g.ready -> "✓ готовий"
        else -> ""
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (p.alive) MaterialTheme.colorScheme.surface else Color(0xFF2A1A1A)),
        border = if (p.owner == myId) BorderStroke(1.dp, Pal.Muted) else null,
    ) {
        Row(Modifier.padding(12.dp).fillMaxWidth()) {
            Avatar(p.look, p.cards, p.revealed, 84.dp, p.alive)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        p.name + if (p.owner == myId) " (ти)" else "",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = if (p.alive) Pal.Text else Bad, modifier = Modifier.weight(1f),
                    )
                    Text(status, color = if (p.alive) Pal.Muted else Bad, fontSize = 12.sp)
                }
                val shown = p.shownCards().filter { it.first in p.revealed }
                if (shown.isEmpty()) Text("Ще нічого не відкрив", color = Pal.Muted, fontSize = 13.sp)
                shown.forEach { (_, label, value) -> Text("$label: $value", fontSize = 14.sp) }
                if (p.specialUsed) Specials.card(p.special)?.let {
                    Text("🃏 Зіграв «${it.title}»", fontSize = 13.sp, color = Color(0xFFB39DDB))
                }
                if (canVote) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onVote, border = BorderStroke(1.dp, Bad)) {
                        Text(if (voted) "Твій голос ✓" else "Проти", color = Bad)
                    }
                }
            }
        }
    }
}
