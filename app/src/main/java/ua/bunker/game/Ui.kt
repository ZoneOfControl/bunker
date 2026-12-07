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
    // мова: усі тексти читають I18n.lang, тож при зміні мови перемальовуємо все
    val lang = vm.lang
    I18n.lang = lang
    key(lang) {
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
}

/** Кнопка-шестерня, що відкриває налаштування. */
@Composable
fun SettingsButton(vm: GameViewModel, size: Dp = 44.dp) {
    IconButton({ vm.settingsOpen = true }, Modifier.size(size)) {
        Icon(Icons.Default.Settings, tr("Settings", "Налаштування", "Настройки", "Einstellungen", "Ajustes", "Impostazioni", "Configurações"), Modifier.size(size * 0.55f))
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
                    tr("SETTINGS", "НАЛАШТУВАННЯ", "НАСТРОЙКИ", "EINSTELLUNGEN", "AJUSTES", "IMPOSTAZIONI", "CONFIGURAÇÕES"), Modifier.weight(1f), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold,
                    fontSize = 26.sp, letterSpacing = 1.sp, color = Orange,
                )
                IconButton({ vm.settingsOpen = false }) { Icon(Icons.Default.Close, tr("Close", "Закрити", "Закрыть", "Schließen", "Cerrar", "Chiudi", "Fechar")) }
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

            Section(tr("Language", "Мова", "Язык", "Sprache", "Idioma", "Lingua", "Idioma") + if (vm.lang != Lang.EN) " · Language" else "") {
                val sys = Lang.system(vm.systemLang)
                (listOf("" to tr("System language", "Як у системі", "Как в системе", "Systemsprache", "Idioma del sistema", "Lingua del sistema", "Idioma do sistema") + " (${sys.native})") + Lang.entries.map { it.code to it.native }).forEach { (code, label) ->
                    val sel = vm.langCode == code
                    Row(
                        Modifier.fillMaxWidth().clip(chamfer(8.dp)).background(if (sel) Orange else Color.Transparent)
                            .clickable { vm.updateLang(code) }.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, Modifier.weight(1f), fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) Pal.Ink else Pal.Text)
                        if (sel) Text("✓", fontWeight = FontWeight.Bold, color = Pal.Ink)
                    }
                }
            }
            Section(tr("Sound and vibration", "Звук і вібрація", "Звук и вибрация", "Ton und Vibration", "Sonido y vibración", "Suono e vibrazione", "Som e vibração")) {
                Opt(tr("Sound", "Звук", "Звук", "Ton", "Sonido", "Suono", "Som"), tr("Signals for your turn, votes, exiles and the end of the timer", "Сигнали на твій хід, голосування, вигнання й кінець таймера", "Сигналы на твой ход, голосование, изгнание и конец таймера", "Signale für deinen Zug, Abstimmungen, Verbannungen und das Ende des Timers", "Avisos de tu turno, votaciones, destierros y fin del temporizador", "Segnali per il tuo turno, le votazioni, gli esili e la fine del timer", "Sinais para sua vez, votações, exílios e fim do cronômetro"), vm.soundOn) { vm.toggleSound() }
                if (vm.pf.canVibrate) Opt(tr("Vibration", "Вібрація", "Вибрация", "Vibration", "Vibración", "Vibrazione", "Vibração"), tr("The same events — a short phone vibration", "Ті самі події — коротка вібрація телефона", "Те же события — короткая вибрация телефона", "Dieselben Ereignisse — kurzes Vibrieren des Handys", "Los mismos eventos: una vibración corta del móvil", "Gli stessi eventi: una breve vibrazione del telefono", "Os mesmos eventos — uma vibração curta do celular"), vm.vibrateOn) { vm.toggleVibrate() }
            }
            Section(tr("Screen", "Екран", "Экран", "Bildschirm", "Pantalla", "Schermo", "Tela")) {
                Opt(tr("Keep the screen on", "Не гасити екран", "Не гасить экран", "Bildschirm anlassen", "Mantener la pantalla encendida", "Tieni lo schermo acceso", "Manter a tela ligada"), tr("While you're in a room or a game, the screen stays on", "Поки ти в кімнаті чи в грі, екран не вимикається", "Пока ты в комнате или в игре, экран не выключается", "Solange du in einem Raum oder Spiel bist, bleibt der Bildschirm an", "Mientras estés en una sala o partida, la pantalla no se apaga", "Finché sei in una stanza o in partita, lo schermo resta acceso", "Enquanto você estiver numa sala ou jogo, a tela não desliga"), vm.keepAwake) { vm.toggleKeepAwake() }
                Opt(
                    tr("Classic game screen", "Класичний екран гри", "Классический экран игры", "Klassischer Spielbildschirm", "Pantalla de juego clásica", "Schermata di gioco classica", "Tela de jogo clássica"),
                    tr("Looks like version 1.10: cards in a list, everything one under another, a card is revealed with a button. Off — a compact screen with a carousel", "Вигляд як у версії 1.10: картки списком, усе одне під одним, картка відкривається кнопкою. Вимкнено — компактний екран з каруселлю", "Вид как в версии 1.10: карты списком, всё друг под другом, карта открывается кнопкой. Выключено — компактный экран с каруселью", "Wie in Version 1.10: Karten als Liste, alles untereinander, Karten werden per Knopf aufgedeckt. Aus — kompakter Bildschirm mit Karussell", "Como en la versión 1.10: cartas en lista, todo uno debajo de otro, las cartas se revelan con un botón. Desactivado: pantalla compacta con carrusel", "Come nella versione 1.10: carte in elenco, tutto uno sotto l'altro, le carte si scoprono con un pulsante. Disattivato: schermata compatta con carosello", "Como na versão 1.10: cartas em lista, tudo um embaixo do outro, as cartas são reveladas com um botão. Desligado — tela compacta com carrossel"),
                    vm.classicLayout,
                ) { vm.toggleClassicLayout() }
                Text(tr("Text size", "Розмір тексту", "Размер текста", "Textgröße", "Tamaño del texto", "Dimensione del testo", "Tamanho do texto"), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(tr("Normal", "Звичайний", "Обычный", "Normal", "Normal", "Normale", "Normal"), tr("Larger", "Більший", "Больше", "Größer", "Mayor", "Più grande", "Maior"), tr("Large", "Великий", "Крупный", "Groß", "Grande", "Grande", "Grande")).zip(TEXT_SCALES).forEach { (label, k) ->
                        val sel = vm.textScale == k
                        Box(
                            Modifier.weight(1f).clip(chamfer(8.dp))
                                .background(if (sel) Orange else Pal.PanelHi)
                                .clickable { vm.updateTextScale(k) }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // «Аа» показуємо одразу в цьому розмірі
                                Text(tr("Aa", "Аа", "Аа", "Aa", "Aa", "Aa", "Aa"), fontSize = (18 * k / vm.textScale).sp, fontWeight = FontWeight.Bold, color = if (sel) Pal.Ink else Pal.Text)
                                Text(label, fontSize = (12 / vm.textScale).sp, color = if (sel) Pal.Ink else Pal.Muted)
                            }
                        }
                    }
                }
            }
            Section(tr("Protection from accidental actions", "Захист від випадкових дій", "Защита от случайных действий", "Schutz vor versehentlichen Aktionen", "Protección contra acciones accidentales", "Protezione dalle azioni accidentali", "Proteção contra ações acidentais")) {
                Opt(tr("Confirm revealing a card", "Підтверджувати відкриття картки", "Подтверждать открытие карты", "Aufdecken einer Karte bestätigen", "Confirmar al revelar una carta", "Conferma prima di scoprire una carta", "Confirmar ao revelar uma carta"), tr("After a swipe up it will first ask «Reveal?»", "Після свайпу вгору спершу спитає «Відкрити?»", "После свайпа вверх сначала спросит «Открыть?»", "Nach dem Wischen nach oben wird zuerst „Aufdecken?“ gefragt", "Tras deslizar hacia arriba, primero preguntará «¿Revelar?»", "Dopo lo scorrimento in alto chiederà prima «Scoprire?»", "Depois de deslizar para cima, vai perguntar «Revelar?»"), vm.askReveal) { vm.toggleAskReveal() }
                Opt(tr("Confirm your vote", "Підтверджувати голос", "Подтверждать голос", "Stimme bestätigen", "Confirmar el voto", "Conferma il voto", "Confirmar o voto"), tr("Before voting against a player it will ask «Vote?»", "Перед голосом проти гравця спитає «Голосувати?»", "Перед голосом против игрока спросит «Голосовать?»", "Vor einer Stimme gegen einen Spieler wird „Abstimmen?“ gefragt", "Antes de votar contra un jugador preguntará «¿Votar?»", "Prima di votare contro un giocatore chiederà «Votare?»", "Antes de votar contra um jogador vai perguntar «Votar?»"), vm.askVote) { vm.toggleAskVote() }
            }
            Section(tr("Server", "Сервер", "Сервер", "Server", "Servidor", "Server", "Servidor")) {
                OutlinedTextField(
                    value = vm.server, onValueChange = vm::updateServer,
                    label = { Text(tr("Firebase Realtime Database address", "Адреса Firebase Realtime Database", "Адрес Firebase Realtime Database", "Adresse der Firebase Realtime Database", "Dirección de Firebase Realtime Database", "Indirizzo di Firebase Realtime Database", "Endereço do Firebase Realtime Database")) },
                    placeholder = { Text("https://….firebasedatabase.app") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
                Text(
                    tr("All players must enter the same address. See the app instructions for how to get it.", "Усі гравці мають вказати однакову адресу. Як її отримати — дивись інструкцію до додатка.", "Все игроки должны указать одинаковый адрес. Как его получить — смотри инструкцию к приложению.", "Alle Spieler müssen dieselbe Adresse eingeben. Wie man sie bekommt, steht in der Anleitung zur App.", "Todos los jugadores deben poner la misma dirección. Cómo obtenerla: mira las instrucciones de la app.", "Tutti i giocatori devono inserire lo stesso indirizzo. Come ottenerlo: vedi le istruzioni dell'app.", "Todos os jogadores devem informar o mesmo endereço. Como obtê-lo: veja as instruções do app."),
                    color = Pal.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            val latest = vm.latest
            if (latest != null) {
                GButton({ vm.showUpdate() }, Modifier.fillMaxWidth()) { Text(tr("Update to version ${latest.versionName}", "Оновити до версії ${latest.versionName}", "Обновить до версии ${latest.versionName}", "Auf Version ${latest.versionName} aktualisieren", "Actualizar a la versión ${latest.versionName}", "Aggiorna alla versione ${latest.versionName}", "Atualizar para a versão ${latest.versionName}")) }
            } else {
                GOutlinedButton({ vm.checkUpdateNow() }, Modifier.fillMaxWidth(), enabled = !vm.checking) {
                    Text(tr("Check for updates", "Перевірити оновлення", "Проверить обновления", "Nach Updates suchen", "Buscar actualizaciones", "Cerca aggiornamenti", "Verificar atualizações"))
                }
            }
            vm.manualCheck?.let { Text(it, color = Pal.Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center) }
            Spacer(Modifier.height(20.dp))
            RulesCard()
            Text(
                tr("Version ${vm.pf.versionName}", "Версія ${vm.pf.versionName}", "Версия ${vm.pf.versionName}", "Version ${vm.pf.versionName}", "Versión ${vm.pf.versionName}", "Versione ${vm.pf.versionName}", "Versão ${vm.pf.versionName}"), color = Pal.Muted, fontSize = 12.sp,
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
        title = { Text(tr("New version ${info.versionName}", "Нова версія ${info.versionName}", "Новая версия ${info.versionName}", "Neue Version ${info.versionName}", "Nueva versión ${info.versionName}", "Nuova versione ${info.versionName}", "Nova versão ${info.versionName}")) },
        text = {
            Column {
                if (info.notes.isNotBlank()) Text(info.notes)
                if (p != null && p < 1f) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                    Text(tr("Downloading… ${(p * 100).toInt()}%", "Завантаження… ${(p * 100).toInt()}%", "Загрузка… ${(p * 100).toInt()}%", "Wird geladen… ${(p * 100).toInt()}%", "Descargando… ${(p * 100).toInt()}%", "Download… ${(p * 100).toInt()}%", "Baixando… ${(p * 100).toInt()}%"), fontSize = 12.sp, color = Pal.Muted)
                }
            }
        },
        confirmButton = {
            GButton({ vm.installUpdate() }, enabled = p == null || p >= 1f) {
                Text(if (p != null && p >= 1f) tr("Install", "Встановити", "Установить", "Installieren", "Instalar", "Installa", "Instalar") else vm.pf.updateLabel)
            }
        },
        dismissButton = { if (p == null) TextButton({ vm.dismissUpdate() }) { Text(tr("Later", "Пізніше", "Позже", "Später", "Más tarde", "Più tardi", "Depois")) } },
    )
}

@Composable
fun CloseRoomDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Close the room?", "Закрити кімнату?", "Закрыть комнату?", "Raum schließen?", "¿Cerrar la sala?", "Chiudere la stanza?", "Fechar a sala?")) },
        text = { Text(tr("The room will be deleted for all players. This can't be undone.", "Кімнату буде видалено для всіх гравців. Це не можна скасувати.", "Комната будет удалена для всех игроков. Это нельзя отменить.", "Der Raum wird für alle Spieler gelöscht. Das lässt sich nicht rückgängig machen.", "La sala se borrará para todos los jugadores. No se puede deshacer.", "La stanza verrà eliminata per tutti i giocatori. Non si può annullare.", "A sala será apagada para todos os jogadores. Isso não pode ser desfeito.")) },
        confirmButton = { TextButton({ onDismiss(); vm.closeRoom() }) { Text(tr("Close", "Закрити", "Закрыть", "Schließen", "Cerrar", "Chiudi", "Fechar"), color = Bad) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) } },
    )
}

@Composable
fun Loading(vm: GameViewModel) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(if (vm.offline) tr("No connection, trying again…", "Немає з'єднання, пробую ще…", "Нет соединения, пробую ещё…", "Keine Verbindung, versuche es erneut…", "Sin conexión, reintentando…", "Nessuna connessione, riprovo…", "Sem conexão, tentando de novo…") else tr("Loading the room…", "Завантаження кімнати…", "Загрузка комнаты…", "Raum wird geladen…", "Cargando la sala…", "Caricamento della stanza…", "Carregando a sala…"))
        Spacer(Modifier.height(16.dp))
        TextButton({ vm.leave() }) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) }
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
            tr("CONVINCE THE OTHERS THE SHELTER NEEDS YOU", "ПЕРЕКОНАЙ ІНШИХ, ЩО САМЕ ТИ ПОТРІБЕН В УКРИТТІ", "УБЕДИ ДРУГИХ, ЧТО ИМЕННО ТЫ НУЖЕН В УБЕЖИЩЕ", "ÜBERZEUGE DIE ANDEREN, DASS DER BUNKER DICH BRAUCHT", "CONVENCE A LOS DEMÁS DE QUE EL REFUGIO TE NECESITA", "CONVINCI GLI ALTRI CHE IL RIFUGIO HA BISOGNO DI TE", "CONVENÇA OS OUTROS DE QUE O ABRIGO PRECISA DE VOCÊ"), color = Pal.Band, fontFamily = LocalFonts.current.display,
            fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = vm.name, onValueChange = vm::updateName,
            label = { Text(tr("Your name", "Твоє ім'я", "Твоё имя", "Dein Name", "Tu nombre", "Il tuo nome", "Seu nome")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        MyLookRow(vm)
        Spacer(Modifier.height(16.dp))
        var newRoom by remember { mutableStateOf(false) }
        if (newRoom) CreateRoomDialog(onDismiss = { newRoom = false }) { ph, sp -> newRoom = false; vm.create(ph, sp) }
        GButton({ newRoom = true }, Modifier.fillMaxWidth().height(52.dp), enabled = !vm.busy) {
            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(tr("Create a room", "Створити кімнату", "Создать комнату", "Raum erstellen", "Crear sala", "Crea una stanza", "Criar sala"), fontSize = 16.sp)
        }
        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = joinCode, onValueChange = { joinCode = it.filter(Char::isDigit).take(5) },
            label = { Text(tr("Room code", "Код кімнати", "Код комнаты", "Raumcode", "Código de la sala", "Codice stanza", "Código da sala")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.height(12.dp))
        GOutlinedButton({ vm.join(joinCode) }, Modifier.fillMaxWidth().height(52.dp), enabled = !vm.busy) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, null); Spacer(Modifier.width(8.dp)); Text(tr("Join", "Увійти", "Войти", "Beitreten", "Entrar", "Entra", "Entrar"), fontSize = 16.sp)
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
            Text(tr("HOW TO PLAY", "ЯК ГРАТИ", "КАК ИГРАТЬ", "SO WIRD GESPIELT", "CÓMO SE JUEGA", "COME SI GIOCA", "COMO JOGAR") + (if (open) " ▲" else " ▼"), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Pal.Yellow)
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
        if (room.title.isNotBlank()) {
            Text(tr("ROOM", "КІМНАТА", "КОМНАТА", "RAUM", "SALA", "STANZA", "SALA"), color = Pal.Muted, fontFamily = LocalFonts.current.display, letterSpacing = 2.sp)
            Text(room.title.uppercase(), fontSize = 30.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Orange, textAlign = TextAlign.Center)
            CodePlate(room.code, 30.sp)
        } else {
            Text(tr("ROOM CODE", "КОД КІМНАТИ", "КОД КОМНАТЫ", "RAUMCODE", "CÓDIGO DE LA SALA", "CODICE STANZA", "CÓDIGO DA SALA"), color = Pal.Muted, fontFamily = LocalFonts.current.display, letterSpacing = 2.sp)
            CodePlate(room.code, 52.sp)
        }
        Spacer(Modifier.height(10.dp))
        GOutlinedButton({
            val text = inviteText(room) +
                if (!vm.serverBaked) "\n" + tr("Server", "Сервер", "Сервер", "Server", "Servidor", "Server", "Servidor") + ": ${Repo.normalizeServer(vm.server)}" else ""
            vm.pf.share(text)?.let { vm.error = it }
        }) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text(tr("Invite friends", "Запросити друзів", "Пригласить друзей", "Freunde einladen", "Invitar a amigos", "Invita gli amici", "Convidar amigos")) }
        Spacer(Modifier.height(16.dp))
        Text(
            tr("Phobias: ", "Фобії: ", "Фобии: ", "Phobien: ", "Fobias: ", "Fobie: ", "Fobias: ") + (if (room.phobias) tr("yes", "так", "да", "ja", "sí", "sì", "sim") else tr("no", "ні", "нет", "nein", "no", "no", "não")) + tr(" · Special conditions: ", " · Особливі умови: ", " · Особые условия: ", " · Sonderbedingungen: ", " · Condiciones especiales: ", " · Condizioni speciali: ", " · Condições especiais: ") + (if (room.specials) tr("yes", "так", "да", "ja", "sí", "sì", "sim") else tr("no", "ні", "нет", "nein", "no", "no", "não")),
            color = Pal.Muted, fontSize = 12.sp,
        )
        SectionTitle(tr("Players: ${room.players.size}", "Гравці: ${room.players.size}", "Игроки: ${room.players.size}", "Spieler: ${room.players.size}", "Jugadores: ${room.players.size}", "Giocatori: ${room.players.size}", "Jogadores: ${room.players.size}"), Modifier.fillMaxWidth().padding(top = 8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            items(room.players, key = { it.id }) { p ->
                val mine = p.id == vm.myId
                var editLook by remember { mutableStateOf(false) }
                if (editLook) LookDialog(vm.look, onPick = vm::updateLook) { editLook = false }
                Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp).then(if (mine) Modifier.clickable { editLook = true } else Modifier), border = if (mine) Pal.Yellow.copy(alpha = 0.6f) else Pal.Line) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(if (mine) vm.look else p.look, emptyMap(), emptySet(), 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(p.name + if (mine) tr(" (you)", " (ти)", " (ты)", " (du)", " (tú)", " (tu)", " (você)") else "", Modifier.weight(1f))
                        if (mine) Text(tr("change look", "змінити вигляд", "изменить вид", "Aussehen ändern", "cambiar aspecto", "cambia aspetto", "mudar visual"), color = Pal.Muted, fontSize = 12.sp)
                        if (p.id == room.host) Icon(Icons.Default.Star, null, tint = Orange)
                    }
                }
            }
        }
        if (isHost) {
            GButton({ vm.startGame() }, Modifier.fillMaxWidth().height(52.dp),
                enabled = !vm.busy && room.players.size >= Logic.MIN_PLAYERS) {
                Text(tr("Start the game", "Почати гру", "Начать игру", "Spiel starten", "Empezar la partida", "Inizia la partita", "Começar o jogo"), fontSize = 16.sp)
            }
            Text(
                if (Logic.twoCharacters(room.players.size)) tr("There are ${room.players.size} of you — everyone will play two characters", "Вас ${room.players.size} — кожен гратиме двома персонажами", "Вас ${room.players.size} — каждый будет играть двумя персонажами", "Ihr seid ${room.players.size} — jeder spielt zwei Figuren", "Sois ${room.players.size}: cada uno llevará dos personajes", "Siete in ${room.players.size}: ognuno giocherà con due personaggi", "São ${room.players.size} — cada um vai jogar com dois personagens")
                else tr("4–16 players. With two or three, everyone plays two characters", "4–16 гравців. Удвох чи втрьох кожен грає двома персонажами", "4–16 игроков. Вдвоём или втроём каждый играет двумя персонажами", "4–16 Spieler. Zu zweit oder zu dritt spielt jeder zwei Figuren", "4–16 jugadores. Con dos o tres, cada uno lleva dos personajes", "4–16 giocatori. In due o in tre ognuno gioca con due personaggi", "4–16 jogadores. Em dois ou três, cada um joga com dois personagens"),
                color = Pal.Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
            )
        } else {
            Text(tr("Waiting for the room creator to start the game…", "Чекаємо, поки творець кімнати почне гру…", "Ждём, пока создатель комнаты начнёт игру…", "Warten, bis der Raumersteller das Spiel startet…", "Esperando a que el creador de la sala empiece la partida…", "In attesa che il creatore della stanza avvii la partita…", "Esperando o criador da sala começar o jogo…"), color = Pal.Muted, textAlign = TextAlign.Center)
        }
        Row {
            TextButton({ vm.leave() }) { Text(tr("Leave the room", "Вийти з кімнати", "Выйти из комнаты", "Raum verlassen", "Salir de la sala", "Esci dalla stanza", "Sair da sala")) }
            if (isHost) TextButton({ confirmClose = true }) { Text(tr("Close the room", "Закрити кімнату", "Закрыть комнату", "Raum schließen", "Cerrar la sala", "Chiudi la stanza", "Fechar a sala"), color = Bad) }
        }
        Text(tr("Version ${vm.pf.versionName}", "Версія ${vm.pf.versionName}", "Версия ${vm.pf.versionName}", "Version ${vm.pf.versionName}", "Versión ${vm.pf.versionName}", "Versione ${vm.pf.versionName}", "Versão ${vm.pf.versionName}"), color = Pal.Muted, fontSize = 11.sp)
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
                Text(tr("Round ${g.round} of ${Logic.ROUNDS}", "Раунд ${g.round} з ${Logic.ROUNDS}", "Раунд ${g.round} из ${Logic.ROUNDS}", "Runde ${g.round} von ${Logic.ROUNDS}", "Ronda ${g.round} de ${Logic.ROUNDS}", "Round ${g.round} di ${Logic.ROUNDS}", "Rodada ${g.round} de ${Logic.ROUNDS}"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(tr("Places: ${g.seats} · In play: ${room.alive.size} of ${g.total} · Goal: ${Logic.goalTitle(g.goal)}", "Місць: ${g.seats} · У грі: ${room.alive.size} з ${g.total} · Ціль: ${Logic.goalTitle(g.goal)}", "Мест: ${g.seats} · В игре: ${room.alive.size} из ${g.total} · Цель: ${Logic.goalTitle(g.goal)}", "Plätze: ${g.seats} · Im Spiel: ${room.alive.size} von ${g.total} · Ziel: ${Logic.goalTitle(g.goal)}", "Plazas: ${g.seats} · En juego: ${room.alive.size} de ${g.total} · Objetivo: ${Logic.goalTitle(g.goal)}", "Posti: ${g.seats} · In gioco: ${room.alive.size} di ${g.total} · Obiettivo: ${Logic.goalTitle(g.goal)}", "Vagas: ${g.seats} · No jogo: ${room.alive.size} de ${g.total} · Objetivo: ${Logic.goalTitle(g.goal)}"), color = Pal.Muted, fontSize = 13.sp)
                Text(room.title.ifBlank { tr("Room", "Кімната", "Комната", "Raum", "Sala", "Stanza", "Sala") } + " · ${room.code}", color = Pal.Muted, fontSize = 12.sp)
            }
            if (vm.offline) Icon(Icons.Default.CloudOff, null, tint = Bad)
            IconButton({ vm.toggleSound() }) {
                Icon(if (vm.soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, tr("Sound", "Звук", "Звук", "Ton", "Sonido", "Suono", "Som"))
            }
            SettingsButton(vm)
            IconButton({ confirmExit = true }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) }
        }
    } } else { {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("ROUND ${g.round}/${Logic.ROUNDS}", "РАУНД ${g.round}/${Logic.ROUNDS}", "РАУНД ${g.round}/${Logic.ROUNDS}", "RUNDE ${g.round}/${Logic.ROUNDS}", "RONDA ${g.round}/${Logic.ROUNDS}", "ROUND ${g.round}/${Logic.ROUNDS}", "RODADA ${g.round}/${Logic.ROUNDS}"), fontSize = 20.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Orange, letterSpacing = 1.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                tr("Places ${g.seats} · In play ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}", "Місць ${g.seats} · У грі ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}", "Мест ${g.seats} · В игре ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}", "Plätze ${g.seats} · Im Spiel ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}", "Plazas ${g.seats} · En juego ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}", "Posti ${g.seats} · In gioco ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}", "Vagas ${g.seats} · No jogo ${room.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${room.code}"),
                color = Pal.Muted, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, modifier = Modifier.weight(1f),
            )
            if (vm.offline) Icon(Icons.Default.CloudOff, null, tint = Bad, modifier = Modifier.size(20.dp))
            IconButton({ vm.toggleSound() }, Modifier.size(36.dp)) {
                Icon(if (vm.soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, tr("Sound", "Звук", "Звук", "Ton", "Sonido", "Suono", "Som"), Modifier.size(20.dp))
            }
            SettingsButton(vm, 36.dp)
            IconButton({ confirmExit = true }, Modifier.size(36.dp)) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(20.dp)) }
        }
    } }
    val catastrophe: @Composable () -> Unit = { CatastropheCard(g) }
    val bunker: @Composable () -> Unit = {
        BunkerBoard(g, owners = room.players.associate { it.id to it.name + if (it.alive) "" else tr(", took it into exile", ", забрав у вигнання", ", забрал в изгнание", ", mit in die Verbannung genommen", ", se la llevó al destierro", ", portata in esilio", ", levou para o exílio") })
    }
    fun titleOf(c: Player) = if (myChars.size > 1) tr("Character «${c.name}»", "Персонаж «${c.name}»", "Персонаж «${c.name}»", "Figur „${c.name}“", "Personaje «${c.name}»", "Personaggio «${c.name}»", "Personagem «${c.name}»") else tr("My cards", "Мої картки", "Мои карты", "Meine Karten", "Mis cartas", "Le mie carte", "Minhas cartas")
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
            SectionTitle(tr("Players", "Гравці", "Игроки", "Spieler", "Jugadores", "Giocatori", "Jogadores"))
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
    var handInline by remember { mutableStateOf(false) } // рука завжди на екрані (планшет, Mac) — «Назад» її не ховає
    PlatformBack { if (handOpen && !classic && !handInline) handOpen = false else confirmExit = true }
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
    if (maxWidth < 320.dp || maxHeight < 320.dp) {
        // Зовнішній екран розкладачки (Flip) — гра не влазить
        TinyScreenNotice { confirmExit = true }
    } else if (classic) {
        ClassicGameBody(
            vm, room, g, me, isHost, header,
            catastrophe = { ClassicInfoCard("☢ ${g.catastropheTitle}", g.catastropheDescription, startOpen = g.round == 1) },
            bunker = {
                ClassicInfoCard(tr("🏠 Shelter", "🏠 Укриття", "🏠 Укрытие", "🏠 Unterschlupf", "🏠 Refugio", "🏠 Rifugio", "🏠 Abrigo"), bunkerText(g, owners = room.players.associate { it.id to it.name + if (it.alive) "" else tr(", took it into exile", ", забрав у вигнання", ", забрал в изгнание", ", mit in die Verbannung genommen", ", se la llevó al destierro", ", l'ha portata in esilio", ", levou para o exílio") }), startOpen = true)
            },
            myHeader = { c -> ClassicMyHeader(c, titleOf(c)) },
            myCards = { c -> ClassicMyCards(c, g, onPlay = { playing = c }) { confirmReveal = c to it } }, // як раніше: кнопка «Відкрити» завжди питає
            playerCard = { p -> ClassicPlayerCard(p, g, vm.myId, canVoteOn(p), votedOn(p)) { askVote(p) } },
        )
    } else BoxWithConstraints(Modifier.fillMaxSize()) {
        val landPhone = maxWidth > maxHeight && maxHeight < 500.dp
        if (maxWidth >= 1000.dp && !landPhone) {
            SideEffect { handInline = true }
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
                            item { LogCard(room.logLines()) }
                        }
                        handColumn(myChars[1], null)
                    } else {
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                            item { tiles() }
                            item { LogCard(room.logLines()) }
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
        } else if (maxWidth >= 700.dp && !landPhone) {
            // Середній екран (планшет вертикально, розкладений Fold): усе інше | рука завжди відкрита
            SideEffect { handInline = true }
            val tall = maxHeight >= 1000.dp // високий планшет: місця вистачає, катастрофа й укриття — повністю
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                header()
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                        item { PhaseCard(vm, room, g, me, isHost) }
                        item { tiles() }
                        if (tall) { item { catastrophe() }; item { bunker() } } else item { CompactWorldRow(g) { bunker() } }
                        item { LogCard(room.logLines()) }
                    }
                    handFor?.let { c ->
                        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                            val chrome = ((if (c.revealed.isNotEmpty()) 290 else 210) + (if (switcher != null) 50 else 0)).dp
                            val card = ((maxHeight - chrome) / 1.36f).coerceIn(90.dp, 230.dp)
                            key(c.id) { MyHand(c, g, titleOf(c), onReveal = { reveal(c, it) }, onPlay = { playing = c }, onCollapse = null, switcher = switcher, maxCard = card) }
                        }
                    }
                }
            }
        } else {
            val handH = maxHeight
            SideEffect { handInline = false }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = gap) {
                item { header() }
                item { PhaseCard(vm, room, g, me, isHost) }
                item { tiles() }
                myChars.forEach { c ->
                    item(key = "strip-" + c.id) { MyStrip(c, g, titleOf(c)) { handChar = c.id; handOpen = true; handAuto = false } }
                }
                item { CompactWorldRow(g) { bunker() } }
                item { LogCard(room.logLines()) }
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
            if (landPhone) {
                // Телефон горизонтально: рука виїжджає справа на пів екрана, ліворуч видно гру
                androidx.compose.animation.AnimatedVisibility(
                    handOpen && handFor != null, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.5f),
                    enter = androidx.compose.animation.slideInHorizontally { it }, exit = androidx.compose.animation.slideOutHorizontally { it },
                ) {
                    Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                        handFor?.let { c ->
                            val chrome = ((if (c.revealed.isNotEmpty()) 270 else 200) + (if (switcher != null) 50 else 0)).dp
                            val card = ((handH - chrome) / 1.36f).coerceIn(70.dp, 230.dp)
                            key(c.id) { MyHand(c, g, titleOf(c), onReveal = { reveal(c, it) }, onPlay = { playing = c }, onCollapse = { handOpen = false; handAuto = false }, switcher = switcher, maxCard = card) }
                        }
                    }
                }
            } else androidx.compose.animation.AnimatedVisibility(
                handOpen && handFor != null, Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                enter = androidx.compose.animation.slideInVertically { it }, exit = androidx.compose.animation.slideOutVertically { it },
            ) {
                Box(Modifier.padding(8.dp)) { handFor?.let { hand(it, { handOpen = false; handAuto = false }, switcher) } }
            }
        }
    }
    }

    confirmReveal?.let { (c, key) ->
        AlertDialog(
            onDismissRequest = { confirmReveal = null },
            title = { Text(tr("Reveal «${categoryLabel(baseKey(key))}»?", "Відкрити «${categoryLabel(baseKey(key))}»?", "Открыть «${categoryLabel(baseKey(key))}»?", "„${categoryLabel(baseKey(key))}“ aufdecken?", "¿Revelar «${categoryLabel(baseKey(key))}»?", "Scoprire «${categoryLabel(baseKey(key))}»?", "Revelar «${categoryLabel(baseKey(key))}»?")) },
            text = { Text((if (myChars.size > 1) "${c.name}: " else "") + c.cardText(key)) },
            confirmButton = { GButton({ vm.reveal(c.id, key); confirmReveal = null }) { Text(tr("Reveal", "Відкрити", "Открыть", "Aufdecken", "Revelar", "Scopri", "Revelar")) } },
            dismissButton = { TextButton({ confirmReveal = null }) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) } },
        )
    }
    confirmVote?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmVote = null },
            title = { Text(tr("Vote against ${p.name}?", "Голосувати проти ${p.name}?", "Голосовать против ${p.name}?", "Gegen ${p.name} stimmen?", "¿Votar contra ${p.name}?", "Votare contro ${p.name}?", "Votar contra ${p.name}?")) },
            text = { Text((if (myChars.size > 1) tr("Both your characters will vote (except ${p.name} themselves). ", "Проголосують обидва твої персонажі (крім самого ${p.name}). ", "Проголосуют оба твоих персонажа (кроме самого ${p.name}). ", "Beide deiner Figuren stimmen ab (außer ${p.name} selbst). ", "Votarán tus dos personajes (salvo el propio ${p.name}). ", "Voteranno entrambi i tuoi personaggi (tranne ${p.name} stesso). ", "Seus dois personagens vão votar (exceto o próprio ${p.name}). ") else "") + tr("You can change your vote until everyone has voted.", "Голос можна змінити, поки не проголосували всі.", "Голос можно изменить, пока не проголосовали все.", "Du kannst deine Stimme ändern, bis alle abgestimmt haben.", "Puedes cambiar el voto hasta que todos hayan votado.", "Puoi cambiare il voto finché non hanno votato tutti.", "Dá para mudar o voto até todos votarem.")) },
            confirmButton = { GButton({ vm.vote(p.id); confirmVote = null }) { Text(tr("Vote", "Голосувати", "Голосовать", "Abstimmen", "Votar", "Vota", "Votar")) } },
            dismissButton = { TextButton({ confirmVote = null }) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) } },
        )
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(tr("Leave the game?", "Вийти з гри?", "Выйти из игры?", "Spiel verlassen?", "¿Salir de la partida?", "Uscire dalla partita?", "Sair do jogo?")) },
            text = { Text(if (isHost) tr("You created the room — the game will stop without you. You can come back with the same code.", "Ти творець кімнати — без тебе гра зупиниться. Повернутися можна за тим самим кодом.", "Ты создатель комнаты — без тебя игра остановится. Вернуться можно по тому же коду.", "Du hast den Raum erstellt — ohne dich stoppt das Spiel. Mit demselben Code kannst du zurückkommen.", "Eres el creador de la sala: sin ti la partida se detiene. Puedes volver con el mismo código.", "Hai creato la stanza: senza di te la partita si ferma. Puoi tornare con lo stesso codice.", "Você criou a sala — sem você o jogo para. Dá para voltar com o mesmo código.") else tr("You can come back with the same room code.", "Повернутися можна за тим самим кодом кімнати.", "Вернуться можно по тому же коду комнаты.", "Mit demselben Raumcode kannst du zurückkommen.", "Puedes volver con el mismo código de sala.", "Puoi tornare con lo stesso codice stanza.", "Dá para voltar com o mesmo código da sala.")) },
            confirmButton = {
                Row {
                    if (isHost) TextButton({ confirmExit = false; confirmClose = true }) { Text(tr("Close the room", "Закрити кімнату", "Закрыть комнату", "Raum schließen", "Cerrar la sala", "Chiudi la stanza", "Fechar a sala"), color = Bad) }
                    TextButton({ confirmExit = false; vm.leave() }) { Text(tr("Leave", "Вийти", "Выйти", "Verlassen", "Salir", "Esci", "Sair")) }
                }
            },
            dismissButton = { TextButton({ confirmExit = false }) { Text(tr("Stay", "Залишитися", "Остаться", "Bleiben", "Quedarse", "Resta", "Ficar")) } },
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
                    Text("${room.player(id)?.name}: ${Logic.votesText(n)}", fontSize = 13.sp)
                }
            }
            if (g.phase == "vote") {
                myChars.mapNotNull { c -> g.votes[c.id] }.distinct().forEach {
                    Text(tr("Your vote: against ${room.player(it)?.name}", "Твій голос: проти ${room.player(it)?.name}", "Твой голос: против ${room.player(it)?.name}", "Deine Stimme: gegen ${room.player(it)?.name}", "Tu voto: contra ${room.player(it)?.name}", "Il tuo voto: contro ${room.player(it)?.name}", "Seu voto: contra ${room.player(it)?.name}"), color = Orange, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (waitingFor.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(tr("Waiting for: ${waitingFor.joinToString { it.name }}", "Чекаємо: ${waitingFor.joinToString { it.name }}", "Ждём: ${waitingFor.joinToString { it.name }}", "Warten auf: ${waitingFor.joinToString { it.name }}", "Esperando a: ${waitingFor.joinToString { it.name }}", "In attesa di: ${waitingFor.joinToString { it.name }}", "Esperando: ${waitingFor.joinToString { it.name }}"), color = Pal.Muted, fontSize = 12.sp)
            }
            if ((g.phase == "discuss" || g.phase == "result") && me != null) {
                Spacer(Modifier.height(6.dp))
                val done = me.id in g.ready
                GButton({ vm.ready() }, enabled = !done && !vm.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    Text(if (done) tr("You're ready ✓", "Ти готовий ✓", "Ты готов ✓", "Du bist bereit ✓", "Estás listo ✓", "Sei pronto ✓", "Você está pronto ✓") else if (g.phase == "result") tr("Next", "Далі", "Дальше", "Weiter", "Siguiente", "Avanti", "Próximo") else tr("Ready", "Готовий", "Готов", "Bereit", "Listo", "Pronto", "Pronto"))
                }
            }
            if (isHost && waitingFor.isNotEmpty()) {
                TextButton({ vm.skip() }, enabled = !vm.busy, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp), modifier = Modifier.heightIn(min = 30.dp)) { Text(tr("Don't wait (host)", "Не чекати (ведучий)", "Не ждать (ведущий)", "Nicht warten (Leiter)", "No esperar (anfitrión)", "Non aspettare (conduttore)", "Não esperar (anfitrião)"), fontSize = 13.sp) }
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
    WideCard("catastrophe", g.catastropheTitle, Modifier.clickable { open = !open }) {
        if (open) { Spacer(Modifier.height(4.dp)); Text(g.catastropheDescription, fontSize = 14.sp, color = Pal.Text) }
        else Text(tr("Tap to read", "Натисни, щоб прочитати", "Нажми, чтобы прочитать", "Zum Lesen tippen", "Toca para leer", "Tocca per leggere", "Toque para ler"), fontSize = 12.sp, color = Pal.Muted)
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
                Text(tr("SHELTER", "УКРИТТЯ", "УБЕЖИЩЕ", "BUNKER", "REFUGIO", "RIFUGIO", "ABRIGO"), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Orange)
            }
            Spacer(Modifier.height(6.dp))
            g.bunker.forEach { Text("• ${Code.show(it)}", fontSize = 14.sp) }
            if (g.bunkerCards.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
                val keyed = g.bunkerCards.mapIndexed { i, c -> Triple("c$i", c, i < open) } +
                    g.bunkerExtra.entries.sortedBy { it.key }.map { Triple(it.key, it.value, true) }
                CardGrid(keyed, minWidth = 92.dp, gap = 8.dp) { (key, c, shown), w ->
                    val i = key.removePrefix("c").toIntOrNull()
                    if (!shown) CardBack(w, caption = tr("Round ${(i ?: 0) + 1}", "${(i ?: 0) + 1}-й раунд", "${(i ?: 0) + 1}-й раунд", "Runde ${(i ?: 0) + 1}", "Ronda ${(i ?: 0) + 1}", "Round ${(i ?: 0) + 1}", "Rodada ${(i ?: 0) + 1}"))
                    else Box {
                        GameCard("bunker", Code.show(c), w, title = tr("Shelter", "Укриття", "Убежище", "Bunker", "Refugio", "Rifugio", "Abrigo"), dim = key in g.bunkerRemoved)
                        val note = when {
                            key in g.bunkerRemoved -> tr("removed", "вилучено", "убрана", "entfernt", "eliminada", "eliminata", "retirada")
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
    InfoCard(tr("📜 Game log", "📜 Хід гри", "📜 Ход игры", "📜 Spielverlauf", "📜 Desarrollo de la partida", "📜 Andamento della partita", "📜 Andamento do jogo"), log.reversed().joinToString("\n"), startOpen = false)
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
            Text(tr("GAME OVER", "ГРА ЗАВЕРШЕНА", "ИГРА ОКОНЧЕНА", "SPIEL VORBEI", "FIN DE LA PARTIDA", "PARTITA FINITA", "FIM DE JOGO"), fontSize = 32.sp, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, color = Orange)
            g?.let { Text("${it.catastropheTitle} · ${it.seats} ${Logic.placesWord(it.seats)}", color = Pal.Muted) }
        }
        g?.let { game -> item { GoalCard(game, room.alive) } }
        item { SectionTitle(tr("Made it into the shelter", "Потрапили в укриття", "Попали в убежище", "Im Bunker", "Entraron en el refugio", "Entrati nel rifugio", "Entraram no abrigo"), color = Good) }
        items(room.alive, key = { "a" + it.id }) { FullPlayer(it, vm.myId) }
        item { Text(tr("Those in the shelter take turns commenting on the cards revealed in the final.", "Ті, хто в укритті, по черзі коментують свої картки, які відкрились у фіналі.", "Те, кто в убежище, по очереди комментируют свои карты, открывшиеся в финале.", "Wer im Bunker ist, kommentiert nacheinander seine im Finale aufgedeckten Karten.", "Los que están en el refugio comentan por turnos sus cartas reveladas en la final.", "Chi è nel rifugio commenta a turno le proprie carte scoperte nella finale.", "Quem está no abrigo comenta, um de cada vez, as cartas reveladas na final."), color = Pal.Muted, fontSize = 13.sp) }
        val out = room.players.filter { !it.alive }
        if (out.isNotEmpty()) {
            item { SectionTitle(tr("Left on the surface", "Залишились на поверхні", "Остались на поверхности", "An der Oberfläche geblieben", "Se quedaron en la superficie", "Rimasti in superficie", "Ficaram na superfície"), color = Bad) }
            items(out, key = { "o" + it.id }) { FullPlayer(it, vm.myId) }
        }
        item {
            g?.let { BunkerBoard(it, all = true, owners = room.players.associate { p -> p.id to p.name + if (p.alive) "" else tr(", took it into exile", ", забрав у вигнання", ", забрал в изгнание", ", mit in die Verbannung genommen", ", se la llevó al destierro", ", portata in esilio", ", levou para o exílio") }) }
        }
        item {
            if (room.host == vm.myId) GButton({ vm.newGameSameRoom() }, Modifier.fillMaxWidth()) { Text(tr("New game in this room", "Нова гра в цій кімнаті", "Новая игра в этой комнате", "Neues Spiel in diesem Raum", "Nueva partida en esta sala", "Nuova partita in questa stanza", "Novo jogo nesta sala")) }
            GOutlinedButton({ vm.leave() }, Modifier.fillMaxWidth()) { Text(tr("Leave", "Вийти", "Выйти", "Verlassen", "Salir", "Esci", "Sair")) }
            if (room.host == vm.myId) TextButton({ confirmClose = true }, Modifier.fillMaxWidth()) { Text(tr("Close the room", "Закрити кімнату", "Закрыть комнату", "Raum schließen", "Cerrar la sala", "Chiudi la stanza", "Fechar a sala"), color = Bad) }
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
            Text(p.name + if (p.owner == myId) tr(" (you)", " (ти)", " (ты)", " (du)", " (tú)", " (tu)", " (você)") else "", fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            p.shownCards().forEach { (k, label, v) -> CardChip(baseKey(k), label, v, dim = k !in p.revealed) }
            Specials.card(p.special)?.let {
                Text(tr("Special conditions: ${it.title}", "Особливі умови: ${it.title}", "Особые условия: ${it.title}", "Sonderbedingungen: ${it.title}", "Condiciones especiales: ${it.title}", "Condizioni speciali: ${it.title}", "Condições especiais: ${it.title}") + if (p.specialUsed) tr(" (played)", " (зіграно)", " (сыграно)", " (gespielt)", " (jugada)", " (giocata)", " (jogada)") else tr(" (not played)", " (не зіграно)", " (не сыграно)", " (nicht gespielt)", " (sin jugar)", " (non giocata)", " (não jogada)"), fontSize = 13.sp, color = Pal.Band)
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
            Text(tr("Your character", "Твій персонаж", "Твой персонаж", "Deine Figur", "Tu personaje", "Il tuo personaggio", "Seu personagem"), fontWeight = FontWeight.Bold)
            Text(tr("Revealed cards add details to it during the game", "Відкриті картки домальовують його під час гри", "Открытые карты дорисовывают его во время игры", "Aufgedeckte Karten zeichnen ihn im Spiel weiter", "Las cartas reveladas lo van completando durante la partida", "Le carte scoperte lo completano durante la partita", "As cartas reveladas completam o desenho durante o jogo"), color = Pal.Muted, fontSize = 12.sp)
        }
        TextButton({ edit = true }) { Text(tr("Change", "Змінити", "Изменить", "Ändern", "Cambiar", "Cambia", "Mudar")) }
    }
}

@Composable
fun LookDialog(start: Look, onPick: (Look) -> Unit, onDismiss: () -> Unit) {
    var l by remember { mutableStateOf(start) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Your character", "Твій персонаж", "Твой персонаж", "Deine Figur", "Tu personaje", "Il tuo personaggio", "Seu personagem")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarPreview(l, 120.dp)
                Spacer(Modifier.height(8.dp))
                Swatches(tr("Skin", "Шкіра", "Кожа", "Haut", "Piel", "Pelle", "Pele"), Look.SKINS, l.skin) { l = l.copy(skin = it) }
                Swatches(tr("Hair", "Волосся", "Волосы", "Haare", "Pelo", "Capelli", "Cabelo"), Look.HAIRS, l.hair) { l = l.copy(hair = it) }
                Swatches(tr("Clothes", "Одяг", "Одежда", "Kleidung", "Ropa", "Vestiti", "Roupa"), Look.SHIRTS, l.shirt) { l = l.copy(shirt = it) }
                Text(tr("Face", "Обличчя", "Лицо", "Gesicht", "Cara", "Viso", "Rosto"), color = Pal.Muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Look.FACES.indices.forEach { i ->
                        Box(Modifier.clickable { l = l.copy(face = i) }) {
                            AvatarPreview(l.copy(face = i), 44.dp)
                            if (i == l.face) Box(Modifier.size(44.dp).border(2.dp, Orange, CircleShape))
                        }
                    }
                }
                TextButton({ l = Look.random() }) { Text(tr("🎲 Random", "🎲 Випадково", "🎲 Случайно", "🎲 Zufällig", "🎲 Al azar", "🎲 A caso", "🎲 Aleatório")) }
            }
        },
        confirmButton = { TextButton({ onPick(l); onDismiss() }) { Text(tr("Done", "Готово", "Готово", "Fertig", "Listo", "Fatto", "Pronto")) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) } },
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
            Text(tr("GOAL: ${Logic.goalTitle(g.goal).uppercase()}", "ЦІЛЬ: ${Logic.goalTitle(g.goal).uppercase()}", "ЦЕЛЬ: ${Logic.goalTitle(g.goal).uppercase()}", "ZIEL: ${Logic.goalTitle(g.goal).uppercase()}", "OBJETIVO: ${Logic.goalTitle(g.goal).uppercase()}", "OBIETTIVO: ${Logic.goalTitle(g.goal).uppercase()}", "OBJETIVO: ${Logic.goalTitle(g.goal).uppercase()}"), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (win) Good else Bad)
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
                if (c == null) { Text(tr("Nobody has played a card yet — nothing to repeat.", "Ще ніхто не зіграв картку — нема що повторювати.", "Ещё никто не сыграл карту — нечего повторять.", "Noch hat niemand eine Karte gespielt — nichts zu wiederholen.", "Nadie ha jugado aún una carta: no hay nada que repetir.", "Nessuno ha ancora giocato una carta: niente da ripetere.", "Ninguém jogou uma carta ainda — não há o que repetir."), color = Bad); return@Column }
                if (own.id == "same_again") Text(tr("Will repeat: «${c.title}» — ${c.text}", "Повториться: «${c.title}» — ${c.text}", "Повторится: «${c.title}» — ${c.text}", "Wird wiederholt: „${c.title}“ — ${c.text}", "Se repetirá: «${c.title}» — ${c.text}", "Si ripeterà: «${c.title}» — ${c.text}", "Vai repetir: «${c.title}» — ${c.text}"), fontSize = 13.sp, color = Pal.Band)
                Spacer(Modifier.height(8.dp))
                when (c.need) {
                    Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART -> {
                        val ts = Specials.targets(c.id, me, room)
                        if (c.need == Need.TARGET_KEEP) {
                            Text(tr("Which fact card do you keep?", "Яку картку фактів залишити собі?", "Какую карту фактов оставить себе?", "Welche Faktenkarte behältst du?", "¿Qué carta de hechos te quedas?", "Quale carta fatto tieni?", "Com qual carta de fato você fica?"), fontWeight = FontWeight.Bold)
                            drawn.forEachIndexed { i, f -> Pick(Code.show(f), keep == i) { keep = i } }
                            Text(tr("Who gets the other one?", "Кому віддати іншу?", "Кому отдать другую?", "Wer bekommt die andere?", "¿A quién le das la otra?", "A chi dai l'altra?", "Para quem dar a outra?"), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                        } else Text(tr("Choose a player:", "Обери гравця:", "Выбери игрока:", "Wähle einen Spieler:", "Elige a un jugador:", "Scegli un giocatore:", "Escolha um jogador:"), fontWeight = FontWeight.Bold)
                        if (ts.isEmpty()) Text(tr("There's nobody to choose right now.", "Зараз немає кого обрати.", "Сейчас некого выбрать.", "Gerade gibt es niemanden zur Auswahl.", "Ahora no hay a quién elegir.", "Al momento non c'è nessuno da scegliere.", "Agora não há ninguém para escolher."), color = Pal.Muted)
                        ts.forEach { t ->
                            val extra = when (c.id) {
                                "elixir", "mistake", "swap_bio" -> t.openKeys("bio").firstOrNull()?.let { " — ${t.cardText(it)}" }
                                "pills", "expired_pills", "swap_health" -> t.openKeys("health").firstOrNull()?.let { " — ${t.cardText(it)}" }
                                "fake_diploma" -> t.openKeys("prof").firstOrNull()?.let { " — ${t.cardText(it)}" }
                                "need_more", "swap_bag_all" -> t.openKeys("bag").joinToString { t.cardText(it) }.ifEmpty { null }?.let { " — $it" }
                                "swap_fact" -> t.openKeys("fact").firstOrNull()?.let { " — ${t.cardText(it)}" }
                                else -> null
                            } ?: ""
                            Pick(t.name + (if (!t.alive) tr(" (exiled)", " (вигнанець)", " (изгнанник)", " (verbannt)", " (desterrado)", " (esiliato)", " (exilado)") else "") + extra, target == t.id) { target = t.id }
                        }
                        if (c.need == Need.TARGET_PART) {
                            Text(tr("What do you take?", "Що взяти?", "Что взять?", "Was nimmst du?", "¿Qué tomas?", "Cosa prendi?", "O que pegar?"), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                            Pick(tr("Age", "Вік", "Возраст", "Alter", "Edad", "Età", "Idade"), part == "age") { part = "age" }
                            Pick(tr("Sex", "Стать", "Пол", "Geschlecht", "Sexo", "Sesso", "Sexo"), part == "gender") { part = "gender" }
                        }
                    }
                    Need.CATEGORY -> {
                        Text(tr("Which card type does everyone reveal?", "Який тип карток відкривають усі?", "Какой тип карт открывают все?", "Welchen Kartentyp decken alle auf?", "¿Qué tipo de carta revelan todos?", "Quale tipo di carta scoprono tutti?", "Que tipo de carta todos revelam?"), fontWeight = FontWeight.Bold)
                        CATEGORIES.filter { (k, _) -> room.players.any { k in it.cards } }.forEach { (k, l) -> Pick(l, cat == k) { cat = k } }
                    }
                    Need.BUNKER -> {
                        Text(tr("Choose a revealed shelter card:", "Обери відкриту картку укриття:", "Выбери открытую карту убежища:", "Wähle eine aufgedeckte Bunkerkarte:", "Elige una carta de refugio revelada:", "Scegli una carta rifugio scoperta:", "Escolha uma carta de abrigo revelada:"), fontWeight = FontWeight.Bold)
                        val list = Specials.openBunker(g).filter { c.id != "first_found" || it.first !in g.bunkerOwner }
                        if (list.isEmpty()) Text(tr("No revealed shelter cards.", "Немає відкритих карток укриття.", "Нет открытых карт убежища.", "Keine aufgedeckten Bunkerkarten.", "No hay cartas de refugio reveladas.", "Nessuna carta rifugio scoperta.", "Nenhuma carta de abrigo revelada."), color = Pal.Muted)
                        list.forEach { (k, t) -> Pick(Code.show(t), bunker == k) { bunker = k } }
                    }
                    Need.NONE -> Text(tr("Play it now?", "Зіграти зараз?", "Сыграть сейчас?", "Jetzt spielen?", "¿Jugarla ahora?", "Giocarla ora?", "Jogar agora?"), fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            GButton({
                vm.playSpecial(me.id, SpecialArgs(target, cat, bunker, keep, part, drawn)); onDismiss()
            }, enabled = ready && !vm.busy) { Text(tr("Play", "Зіграти", "Сыграть", "Spielen", "Jugar", "Gioca", "Jogar")) }
        },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) } },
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
        title = { Text(tr("New room", "Нова кімната", "Новая комната", "Neuer Raum", "Nueva sala", "Nuova stanza", "Nova sala")) },
        text = {
            Column {
                Opt(tr("Phobias", "Фобії", "Фобии", "Phobien", "Fobias", "Fobie", "Fobias"), tr("A seventh character card. It's not in the rulebook", "Сьома картка персонажа. В інструкції її немає", "Седьмая карта персонажа. В инструкции её нет", "Eine siebte Figurenkarte. In der Anleitung gibt es sie nicht", "Una séptima carta de personaje. No está en el reglamento", "Una settima carta personaggio. Nel regolamento non c'è", "Uma sétima carta de personagem. Não está no manual"), phobias) { phobias = it }
                Opt(tr("Special conditions", "Особливі умови", "Особые условия", "Sonderbedingungen", "Condiciones especiales", "Condizioni speciali", "Condições especiais"), tr("Everyone gets a secret card with a special effect", "Кожен отримує таємну картку з особливим ефектом", "Каждый получает тайную карту с особым эффектом", "Jeder bekommt eine geheime Karte mit besonderem Effekt", "Cada uno recibe una carta secreta con un efecto especial", "Ognuno riceve una carta segreta con un effetto speciale", "Cada um recebe uma carta secreta com um efeito especial"), specials) { specials = it }
            }
        },
        confirmButton = { GButton({ onCreate(phobias, specials) }) { Text(tr("Create", "Створити", "Создать", "Erstellen", "Crear", "Crea", "Criar")) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")) } },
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
            Text("⏱ " + timerName(g.timerLabel), fontSize = if (big) 16.sp else 13.sp, modifier = Modifier.weight(1f))
            Text("%d:%02d".format(left / 60, left % 60), fontSize = if (big) 28.sp else 20.sp, fontWeight = FontWeight.Black,
                color = if (left <= 5) Bad else Orange)
            TextButton({ vm.stopTimer() }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.heightIn(min = 30.dp)) { Text(tr("Stop", "Стоп", "Стоп", "Stopp", "Parar", "Stop", "Parar"), fontSize = 13.sp) }
        }
        LinearProgressIndicator(progress = { (end - now).toFloat() / (g.timerSecs * 1000f) }, modifier = Modifier.fillMaxWidth())
    } else {
        val (secs, label) = when {
            g.phase == "reveal" -> 30 to "speech"
            g.phase == "vote" && g.revote -> 60 to "defense"
            g.phase == "discuss" -> 60 to "discuss"
            else -> return
        }
        GOutlinedButton({ vm.startTimer(secs, label) }, Modifier.heightIn(min = 32.dp), enabled = !vm.busy, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
            Text("⏱ " + timerName(label) + " " + (if (secs < 60) tr("$secs s", "$secs с", "$secs с", "$secs s", "$secs s", "$secs s", "$secs s") else tr("${secs / 60} min", "${secs / 60} хв", "${secs / 60} мин", "${secs / 60} Min.", "${secs / 60} min", "${secs / 60} min", "${secs / 60} min")))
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
            isCardLog(lastLog) && g.log.size != prev[4] -> vm.sound(Sound.CARD)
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
                Text(tr("EXILED", "ВИГНАНЕЦЬ", "ИЗГНАННИК", "VERBANNT", "DESTERRADO", "ESILIATO", "EXILADO"), fontSize = 44.sp, fontWeight = FontWeight.Black, color = Bad, letterSpacing = 6.sp)
                Text(tr("stays on the surface", "залишається на поверхні", "остаётся на поверхности", "bleibt an der Oberfläche", "se queda en la superficie", "resta in superficie", "fica na superfície"), color = Pal.Muted)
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
    val playersTitle: @Composable () -> Unit = { Text(tr("Players", "Гравці", "Игроки", "Spieler", "Jugadores", "Giocatori", "Jogadores"), fontWeight = FontWeight.Bold, fontSize = 18.sp) }
    val log: @Composable () -> Unit = {
        if (g.log.isNotEmpty()) ClassicInfoCard(tr("📜 Game log", "📜 Хід гри", "📜 Ход игры", "📜 Spielverlauf", "📜 Desarrollo de la partida", "📜 Andamento della partita", "📜 Andamento do jogo"), room.logLines().reversed().joinToString("\n"), startOpen = false)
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
                    Text("${room.player(id)?.name}: ${Logic.votesText(n)}", fontSize = 14.sp)
                }
            }
            if (g.phase == "vote") {
                myChars.mapNotNull { c -> g.votes[c.id] }.distinct().forEach {
                    Text(tr("Your vote: against ${room.player(it)?.name}", "Твій голос: проти ${room.player(it)?.name}", "Твой голос: против ${room.player(it)?.name}", "Deine Stimme: gegen ${room.player(it)?.name}", "Tu voto: contra ${room.player(it)?.name}", "Il tuo voto: contro ${room.player(it)?.name}", "Seu voto: contra ${room.player(it)?.name}"), color = Orange, modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (waitingFor.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(tr("Waiting for: ${waitingFor.joinToString { it.name }}", "Чекаємо: ${waitingFor.joinToString { it.name }}", "Ждём: ${waitingFor.joinToString { it.name }}", "Warten auf: ${waitingFor.joinToString { it.name }}", "Esperando a: ${waitingFor.joinToString { it.name }}", "In attesa di: ${waitingFor.joinToString { it.name }}", "Aguardando: ${waitingFor.joinToString { it.name }}"), color = Pal.Muted, fontSize = 13.sp)
            }
            if ((g.phase == "discuss" || g.phase == "result") && me != null) {
                Spacer(Modifier.height(10.dp))
                val done = me.id in g.ready
                Button({ vm.ready() }, enabled = !done && !vm.busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (done) tr("You're ready ✓", "Ти готовий ✓", "Ты готов ✓", "Du bist bereit ✓", "Estás listo ✓", "Sei pronto ✓", "Você está pronto ✓") else if (g.phase == "result") tr("Next", "Далі", "Дальше", "Weiter", "Siguiente", "Avanti", "Próximo") else tr("Ready", "Готовий", "Готов", "Bereit", "Listo", "Pronto", "Pronto"))
                }
            }
            if (isHost && waitingFor.isNotEmpty()) {
                TextButton({ vm.skip() }, enabled = !vm.busy) { Text(tr("Don't wait (host)", "Не чекати (ведучий)", "Не ждать (ведущий)", "Nicht warten (Spielleiter)", "No esperar (anfitrión)", "Non aspettare (host)", "Não esperar (anfitrião)")) }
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
            Text(title + if (!c.alive) tr(" (exiled)", " (вигнанець)", " (изгнанник)", " (verbannt)", " (desterrado)", " (esiliato)", " (exilado)") else "", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(tr("This is how others see them", "Так його бачать інші", "Так его видят другие", "So sehen ihn die anderen", "Así lo ven los demás", "Così lo vedono gli altri", "É assim que os outros o veem"), color = Pal.Muted, fontSize = 12.sp)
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
                        Text(label + if (open) tr(" · revealed", " · відкрито", " · открыто", " · aufgedeckt", " · revelada", " · scoperta", " · revelada") else tr(" · hidden", " · приховано", " · скрыто", " · verdeckt", " · oculta", " · nascosta", " · oculta"), color = if (open) Good else Pal.Muted, fontSize = 12.sp)
                        Text(value, fontSize = 16.sp)
                    }
                    if (key in allowed) {
                        Button({ onReveal(key) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text(tr("Reveal", "Відкрити", "Открыть", "Aufdecken", "Revelar", "Scopri", "Revelar")) }
                    }
                }
            }
        }
        Specials.card(me.special)?.let { sc ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2140)), border = BorderStroke(1.dp, Color(0xFF9575CD))) {
                Column(Modifier.padding(12.dp).fillMaxWidth()) {
                    Text(tr("Special conditions · ", "Особливі умови · ", "Особые условия · ", "Sonderbedingungen · ", "Condiciones especiales · ", "Condizioni speciali · ", "Condições especiais · ") + if (me.specialUsed) tr("played", "зіграно", "сыграно", "gespielt", "jugada", "giocata", "jogada") else tr("only you see it", "тільки ти бачиш", "видишь только ты", "nur du siehst sie", "solo la ves tú", "la vedi solo tu", "só você vê"), color = Color(0xFFB39DDB), fontSize = 12.sp)
                    Text(sc.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(sc.text, fontSize = 14.sp)
                    if (!me.specialUsed) {
                        Spacer(Modifier.height(6.dp))
                        Button(onPlay) { Text(tr("Play", "Зіграти", "Сыграть", "Spielen", "Jugar", "Gioca", "Jogar")) }
                        Text(tr("Any time, even after exile", "Можна будь-коли, навіть після вигнання", "Можно когда угодно, даже после изгнания", "Jederzeit, sogar nach der Verbannung", "Cuando quieras, incluso tras el destierro", "In qualsiasi momento, anche dopo l'esilio", "A qualquer momento, mesmo após o exílio"), color = Pal.Muted, fontSize = 12.sp)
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
        g.phase == "vote" && p.id in g.votes -> tr("✓ voted", "✓ проголосував", "✓ проголосовал", "✓ abgestimmt", "✓ ha votado", "✓ ha votato", "✓ votou")
        !p.alive -> tr("exiled", "вигнанець", "изгнанник", "verbannt", "desterrado", "esiliato", "exilado")
        g.phase == "reveal" && Logic.mustReveal(p, g) -> tr("revealing…", "відкриває…", "открывает…", "deckt auf…", "revelando…", "sta scoprendo…", "revelando…")
        g.phase == "reveal" -> tr("✓ revealed", "✓ відкрив", "✓ открыл", "✓ aufgedeckt", "✓ ha revelado", "✓ ha scoperto", "✓ revelou")
        (g.phase == "discuss" || g.phase == "result") && p.id in g.ready -> tr("✓ ready", "✓ готовий", "✓ готов", "✓ bereit", "✓ listo", "✓ pronto", "✓ pronto")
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
                        p.name + if (p.owner == myId) tr(" (you)", " (ти)", " (ты)", " (du)", " (tú)", " (tu)", " (você)") else "",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = if (p.alive) Pal.Text else Bad, modifier = Modifier.weight(1f),
                    )
                    Text(status, color = if (p.alive) Pal.Muted else Bad, fontSize = 12.sp)
                }
                val shown = p.shownCards().filter { it.first in p.revealed }
                if (shown.isEmpty()) Text(tr("Hasn't revealed anything yet", "Ще нічого не відкрив", "Ещё ничего не открыл", "Hat noch nichts aufgedeckt", "Aún no ha revelado nada", "Non ha ancora scoperto nulla", "Ainda não revelou nada"), color = Pal.Muted, fontSize = 13.sp)
                shown.forEach { (_, label, value) -> Text("$label: $value", fontSize = 14.sp) }
                if (p.specialUsed) Specials.card(p.special)?.let {
                    Text(tr("🃏 Played «${it.title}»", "🃏 Зіграв «${it.title}»", "🃏 Сыграл «${it.title}»", "🃏 Hat „${it.title}“ gespielt", "🃏 Jugó «${it.title}»", "🃏 Ha giocato «${it.title}»", "🃏 Jogou «${it.title}»"), fontSize = 13.sp, color = Color(0xFFB39DDB))
                }
                if (canVote) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onVote, border = BorderStroke(1.dp, Bad)) {
                        Text(if (voted) tr("Your vote ✓", "Твій голос ✓", "Твой голос ✓", "Deine Stimme ✓", "Tu voto ✓", "Il tuo voto ✓", "Seu voto ✓") else tr("Against", "Проти", "Против", "Dagegen", "En contra", "Contro", "Contra"), color = Bad)
                    }
                }
            }
        }
    }
}

/** Замалий екран (обкладинка Flip): просимо розкрити телефон. */
@Composable
fun TinyScreenNotice(onExit: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("📱", fontSize = 36.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Open the phone to play", "Розкрий телефон, щоб грати", "Раскрой телефон, чтобы играть", "Klapp das Handy auf, um zu spielen", "Abre el teléfono para jugar", "Apri il telefono per giocare", "Abra o telefone para jogar"),
            color = Orange, fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center,
        )
        Text(
            tr("This screen is too small for the game.", "На цьому екрані гра не вміщається.", "На этом экране игра не помещается.", "Auf diesem Bildschirm hat das Spiel keinen Platz.", "El juego no cabe en esta pantalla.", "Il gioco non entra in questo schermo.", "O jogo não cabe nesta tela."),
            color = Pal.Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
        TextButton(onExit, Modifier.padding(top = 8.dp)) { Text(tr("Leave the game", "Вийти з гри", "Выйти из игры", "Spiel verlassen", "Salir de la partida", "Esci dalla partita", "Sair do jogo")) }
    }
}
