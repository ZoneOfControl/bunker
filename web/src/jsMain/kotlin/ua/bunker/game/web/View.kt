package ua.bunker.game.web

import ua.bunker.game.*
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLTemplateElement
import org.w3c.dom.Node
import ua.bunker.game.CATEGORIES
import ua.bunker.game.Game
import ua.bunker.game.Logic
import ua.bunker.game.Look
import ua.bunker.game.Need
import ua.bunker.game.Player
import ua.bunker.game.Room
import ua.bunker.game.SpecialArgs
import ua.bunker.game.Specials
import ua.bunker.game.Texts
import ua.bunker.game.baseKey
import ua.bunker.game.bunkerText
import ua.bunker.game.Style
import ua.bunker.game.categoryLabel
import ua.bunker.game.specialBanners

fun esc(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    .replace("\"", "&quot;").replace("'", "&#39;")
private fun multi(s: String) = esc(s).replace("\n", "<br>")
private fun avatar(p: Player, size: Int, all: Boolean = false) =
    AvatarSvg.svg(p.look, p.cards, if (all) p.cards.keys else p.revealed, size, all || p.alive)

/** Малює весь інтерфейс у #app і обробляє натискання. */
object View {
    private var last = ""
    private var wakeLock: dynamic = null

    fun render() {
        val app = document.getElementById("app") ?: return
        val html = screen() + dialog() + banner() + connectionBanner() + errorBox()
        if (html == last) return
        last = html
        // Оновлюємо лише змінене: кнопки під пальцем не зникають, фокус у полях лишається
        val tpl = document.createElement("template") as HTMLTemplateElement
        tpl.innerHTML = html
        morphChildren(app, tpl.content)
        if (layoutHands()) render()
        tickTimer()
        keepAwake()
    }

    /** Мінімально змінює [old], щоб він став як [new] (простий аналог morphdom). */
    private fun morphChildren(old: Node, new: Node) {
        val o = old.childNodes; val n = new.childNodes
        var i = 0
        while (i < n.length) {
            val nn = n.item(i)!!
            val oo = o.item(i)
            when {
                oo == null -> old.appendChild(nn.cloneNode(true))
                oo.nodeType != nn.nodeType || oo.nodeName != nn.nodeName -> old.replaceChild(nn.cloneNode(true), oo)
                nn.nodeType == Node.TEXT_NODE -> if (oo.nodeValue != nn.nodeValue) oo.nodeValue = nn.nodeValue
                nn is Element && oo is Element -> {
                    if (oo.tagName == "svg") { if (oo.outerHTML != nn.outerHTML) old.replaceChild(nn.cloneNode(true), oo) }
                    else {
                        val na = nn.attributes; val oa = oo.attributes
                        for (j in oa.length - 1 downTo 0) { val a = oa.item(j)!!; if (!nn.hasAttribute(a.name)) oo.removeAttribute(a.name) }
                        for (j in 0 until na.length) { val a = na.item(j)!!; if (oo.getAttribute(a.name) != a.value) oo.setAttribute(a.name, a.value) }
                        if (oo is HTMLInputElement && oo.value != (nn as HTMLInputElement).getAttribute("value").orEmpty() && document.activeElement != oo)
                            oo.value = nn.getAttribute("value").orEmpty()
                        morphChildren(oo, nn)
                    }
                }
                else -> if (oo.nodeValue != nn.nodeValue) oo.nodeValue = nn.nodeValue
            }
            i++
        }
        while (o.length > n.length) old.removeChild(o.item(o.length - 1)!!)
    }

    /** Розкривний розділ, що пам'ятає, чи його відкрили. */
    private val openState = mutableMapOf<String, Boolean>()
    private fun details(id: String, defaultOpen: Boolean, summary: String, body: String) =
        "<details class='card' id='$id'${if (openState[id] ?: defaultOpen) " open" else ""}><summary>$summary</summary>$body</details>"

    /** Смужка вгорі: «Немає зв'язку, перепідключаюсь…», а потім коротко «Зв'язок відновлено». */
    private fun connectionBanner(): String = when {
        App.room == null -> ""
        App.offline -> "<div class='conn-banner bad-bg'>${tr("No connection, reconnecting…", "Немає зв'язку, перепідключаюсь…", "Нет связи, переподключаюсь…", "Keine Verbindung, verbinde neu…", "Sin conexión, reconectando…", "Nessuna connessione, mi ricollego…", "Sem conexão, reconectando…")}</div>"
        App.reconnected -> "<div class='conn-banner good-bg'>${tr("Connection restored", "Зв'язок відновлено", "Связь восстановлена", "Verbindung wiederhergestellt", "Conexión restablecida", "Connessione ripristinata", "Conexão restabelecida")}</div>"
        else -> ""
    }

    private fun screen(): String {
        val r = App.room
        return when {
            App.code == null -> home()
            r == null -> "<div class='narrow center-screen'><div class='spinner'></div><p>${if (App.offline) "${tr("No connection, trying again…", "Немає з'єднання, пробую ще…", "Нет соединения, пробую ещё…", "Keine Verbindung, versuche es erneut…", "Sin conexión, reintentando…", "Nessuna connessione, riprovo…", "Sem conexão, tentando de novo…")}" else "${tr("Loading the room…", "Завантаження кімнати…", "Загрузка комнаты…", "Raum wird geladen…", "Cargando la sala…", "Caricamento della stanza…", "Carregando a sala…")}"}</p>" +
                "<button class='text' data-a='leave'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button></div>"
            r.status == "lobby" -> lobby(r)
            r.status == "end" -> end(r)
            else -> game(r)
        }
    }

    // ---------------- Головна ----------------
    private fun home(): String = buildString {
        append("<div class='narrow'>")
        append("<div class='top-gear'>${gear()}</div>")
        append("<div class='logo-plate'><img class='logo-img' src='logo.png' alt='${esc(appName)}'></div><div class='hazard'></div><p class='sub'>${tr("Convince the others the shelter needs you", "Переконай інших, що саме ти потрібен в укритті", "Убеди других, что именно ты нужен в убежище", "Überzeuge die anderen, dass der Schutzraum dich braucht", "Convence a los demás de que el refugio te necesita", "Convinci gli altri che il rifugio ha bisogno di te", "Convença os outros de que o abrigo precisa de você")}</p>")
        append("<label class='field'><span>${tr("Your name", "Твоє ім'я", "Твоё имя", "Dein Name", "Tu nombre", "Il tuo nome", "Seu nome")}</span><input id='name' maxlength='20' autocomplete='nickname' value='${esc(App.name)}'></label>")
        append("<div class='row look-row' data-a='look'>${AvatarSvg.svg(App.look, emptyMap(), emptySet(), 64)}" +
            "<div class='grow'><b>${tr("Your character", "Твій персонаж", "Твой персонаж", "Deine Figur", "Tu personaje", "Il tuo personaggio", "Seu personagem")}</b><div class='hint'>${tr("Revealed cards add details to it during the game", "Відкриті картки домальовують його під час гри", "Открытые карты дорисовывают его во время игры", "Aufgedeckte Karten zeichnen ihn im Spiel weiter", "Las cartas reveladas lo van completando durante la partida", "Le carte scoperte lo completano durante la partita", "As cartas reveladas completam o desenho durante o jogo")}</div></div><button class='text'>${tr("Change", "Змінити", "Изменить", "Ändern", "Cambiar", "Cambia", "Mudar")}</button></div>")
        append("<button class='primary big' data-a='create-open'${dis()}>${tr("＋ Create a room", "＋ Створити кімнату", "＋ Создать комнату", "＋ Raum erstellen", "＋ Crear sala", "＋ Crea una stanza", "＋ Criar sala")}</button>")
        append("<hr>")
        append("<label class='field'><span>${tr("Room code", "Код кімнати", "Код комнаты", "Raumcode", "Código de la sala", "Codice stanza", "Código da sala")}</span><input id='code' inputmode='numeric' pattern='[0-9]*' maxlength='6' value='${esc(App.joinCode)}'></label>")
        append("<button class='outline big' data-a='join'${dis()}>${tr("Join", "Увійти", "Войти", "Beitreten", "Entrar", "Entra", "Entrar")}</button>")
        if (!isStandalone() && isIos()) append("<div class='card tip'>${tr("📲 To play like in an app: tap «Share» ⬆️ → «Add to Home Screen».", "📲 Щоб грати як у застосунку: натисни «Поділитися» ⬆️ → «На екран «Додому»».", "📲 Чтобы играть как в приложении: нажми «Поделиться» ⬆️ → «На экран «Домой»».", "📲 Um wie in einer App zu spielen: tippe auf „Teilen“ ⬆️ → „Zum Home-Bildschirm“.", "📲 Para jugar como en una app: pulsa «Compartir» ⬆️ → «Añadir a pantalla de inicio».", "📲 Per giocare come in un'app: tocca «Condividi» ⬆️ → «Aggiungi alla schermata Home».", "📲 Para jogar como num app: toque em «Compartilhar» ⬆️ → «Adicionar à Tela de Início».")}</div>")
        append("<p class='version'>${tr("Web version ${WebBuild.VERSION_NAME}", "Веб-версія ${WebBuild.VERSION_NAME}", "Веб-версия ${WebBuild.VERSION_NAME}", "Webversion ${WebBuild.VERSION_NAME}", "Versión web ${WebBuild.VERSION_NAME}", "Versione web ${WebBuild.VERSION_NAME}", "Versão web ${WebBuild.VERSION_NAME}")}</p>")
        append("</div>")
    }

    private fun gear() = "<button class='icon gear' data-a='settings' title='${tr("Settings", "Налаштування", "Настройки", "Einstellungen", "Ajustes", "Impostazioni", "Configurações")}' aria-label='${tr("Settings", "Налаштування", "Настройки", "Einstellungen", "Ajustes", "Impostazioni", "Configurações")}'>⚙︎</button>"

    private fun rules() = "<div class='card clickable' data-a='rules'><b>${tr("How to play", "Як грати", "Как играть", "So wird gespielt", "Cómo se juega", "Come si gioca", "Como jogar")} ${if (App.rulesOpen) "▲" else "▼"}</b>" +
        (if (App.rulesOpen) "<p class='small'>${multi(Texts.RULES)}</p>" else "") + "</div>"

    // ---------------- Лобі ----------------
    private fun lobby(r: Room): String = buildString {
        val isHost = r.host == App.myId
        append("<div class='narrow center'>")
        append("<div class='top-gear'>${gear()}</div>")
        if (r.title.isNotBlank()) {
            append("<p class='hint caps'>${tr("Room", "Кімната", "Комната", "Raum", "Sala", "Stanza", "Sala")}</p><h2 class='room-name'>${esc(r.title)}</h2><div class='code'>${r.code}</div>")
        } else append("<p class='hint caps'>${tr("Room code", "Код кімнати", "Код комнаты", "Raumcode", "Código de la sala", "Codice stanza", "Código da sala")}</p><div class='code big'>${r.code}</div>")
        append("<button class='outline' data-a='invite'>${tr("📤 Invite friends", "📤 Запросити друзів", "📤 Пригласить друзей", "📤 Freunde einladen", "📤 Invitar a amigos", "📤 Invita gli amici", "📤 Convidar amigos")}</button>")
        append("<p class='hint'>${tr("Phobias:", "Фобії:", "Фобии:", "Phobien:", "Fobias:", "Fobie:", "Fobias:")} ${if (r.phobias) "${tr("yes", "так", "да", "ja", "sí", "sì", "sim")}" else "${tr("no", "ні", "нет", "nein", "no", "no", "não")}"} ${tr("· Special conditions:", "· Особливі умови:", "· Особые условия:", "· Sonderbedingungen:", "· Condiciones especiales:", "· Condizioni speciali:", "· Condições especiais:")} ${if (r.specials) "${tr("yes", "так", "да", "ja", "sí", "sì", "sim")}" else "${tr("no", "ні", "нет", "nein", "no", "no", "não")}"}</p>")
        append("<h3 class='sec'>${tr("Players: ${r.players.size}", "Гравці: ${r.players.size}", "Игроки: ${r.players.size}", "Spieler: ${r.players.size}", "Jugadores: ${r.players.size}", "Giocatori: ${r.players.size}", "Jogadores: ${r.players.size}")}</h3><div class='list'>")
        r.players.forEach { p ->
            val mine = p.id == App.myId
            append("<div class='card row${if (mine) " clickable" else ""}'${if (mine) " data-a='look'" else ""}>")
            append(AvatarSvg.svg(if (mine) App.look else p.look, emptyMap(), emptySet(), 48))
            append("<div class='grow'>${esc(p.name)}${if (mine) " ${tr("(you)", "(ти)", "(ты)", "(du)", "(tú)", "(tu)", "(você)")}" else ""}</div>")
            if (!mine && App.isAway(p)) append("<span class='bad' title='offline'>📵</span>")
            if (mine) append("<span class='hint'>${tr("change look", "змінити вигляд", "изменить вид", "Aussehen ändern", "cambiar aspecto", "cambia aspetto", "mudar visual")}</span>")
            if (p.id == r.host) append("<span class='star'>★</span>")
            append("</div>")
        }
        append("</div>")
        if (isHost) {
            append("<button class='primary big' data-a='start'${if (App.busy || r.players.size < Logic.MIN_PLAYERS) " disabled" else ""}>${tr("Start the game", "Почати гру", "Начать игру", "Spiel starten", "Empezar la partida", "Inizia la partita", "Começar o jogo")}</button>")
            append("<p class='hint'>${if (Logic.twoCharacters(r.players.size)) "${tr("There are ${r.players.size} of you — everyone will play two characters", "Вас ${r.players.size} — кожен гратиме двома персонажами", "Вас ${r.players.size} — каждый будет играть двумя персонажами", "Ihr seid ${r.players.size} — jeder spielt zwei Figuren", "Sois ${r.players.size}: cada uno llevará dos personajes", "Siete in ${r.players.size}: ognuno giocherà con due personaggi", "São ${r.players.size} — cada um vai jogar com dois personagens")}" else "${tr("4–16 players. With two or three, everyone plays two characters", "4–16 гравців. Удвох чи втрьох кожен грає двома персонажами", "4–16 игроков. Вдвоём или втроём каждый играет двумя персонажами", "4–16 Spieler. Zu zweit oder zu dritt spielt jeder zwei Figuren", "4–16 jugadores. Con dos o tres, cada uno lleva dos personajes", "4–16 giocatori. In due o in tre ognuno gioca con due personaggi", "4–16 jogadores. Em dois ou três, cada um joga com dois personagens")}"}</p>")
        } else append("<p class='hint'>${tr("Waiting for the room creator to start the game…", "Чекаємо, поки творець кімнати почне гру…", "Ждём, пока создатель комнаты начнёт игру…", "Warten, bis der Raumersteller das Spiel startet…", "Esperando a que el creador de la sala empiece la partida…", "In attesa che il creatore della stanza avvii la partita…", "Esperando o criador da sala começar o jogo…")}</p>")
        append("<div class='row center-row'><button class='text' data-a='leave'>${tr("Leave the room", "Вийти з кімнати", "Выйти из комнаты", "Raum verlassen", "Salir de la sala", "Esci dalla stanza", "Sair da sala")}</button>")
        if (isHost) append("<button class='text bad' data-a='close-room'>${tr("Close the room", "Закрити кімнату", "Закрыть комнату", "Raum schließen", "Cerrar la sala", "Chiudi la stanza", "Fechar a sala")}</button>")
        append("</div><p class='version'>${tr("Web version ${WebBuild.VERSION_NAME}", "Веб-версія ${WebBuild.VERSION_NAME}", "Веб-версия ${WebBuild.VERSION_NAME}", "Webversion ${WebBuild.VERSION_NAME}", "Versión web ${WebBuild.VERSION_NAME}", "Versione web ${WebBuild.VERSION_NAME}", "Versão web ${WebBuild.VERSION_NAME}")}</p></div>")
    }

    // ---------------- Гра ----------------
    /** Широкий екран: три колонки, рука завжди розгорнута. */
    private fun wide() = window.innerWidth >= 1000

    // Рука (карусель моїх закритих карток): сама розгортається, коли час відкривати, і згортається після відкриття
    private var handOpen = false
    private var handAuto = false
    private var handChar: String? = null
    private var needSeen: String? = null
    private val handPage = mutableMapOf<String, Int>()
    private val handScrollTo = mutableMapOf<String, Int>()
    private val handAllowedSeen = mutableMapOf<String, String>()
    private const val SPECIAL = "__special"

    private fun game(r: Room): String {
        val g = r.game ?: return ""
        if (App.classicLayout) return classicGame(r, g)
        val myChars = r.charsOf(App.myId)
        val need = if (g.phase == "reveal") myChars.filter { Logic.mustReveal(it, g) } else emptyList()
        val needKey = if (need.isEmpty()) null else "${g.round}:" + need.joinToString { it.id }
        if (needKey != needSeen) {
            needSeen = needKey
            if (needKey != null) { handOpen = true; handAuto = true; handChar = need.first().id }
            else if (handAuto) { handOpen = false; handAuto = false }
        }
        fun titleOf(c: Player) = (if (myChars.size > 1) "${tr("Character «${c.name}»", "Персонаж «${c.name}»", "Персонаж «${c.name}»", "Figur „${c.name}“", "Personaje «${c.name}»", "Personaggio «${c.name}»", "Personagem «${c.name}»")}" else "${tr("My cards", "Мої картки", "Мои карты", "Meine Karten", "Mis cartas", "Le mie carte", "Minhas cartas")}") + if (!c.alive) " ${tr("(exiled)", "(вигнанець)", "(изгнанник)", "(verbannt)", "(desterrado)", "(esiliato)", "(exilado)")}" else ""
        val head = "<header class='g-head row'><h2 class='round'>${tr("Round ${g.round}/${Logic.ROUNDS}", "Раунд ${g.round}/${Logic.ROUNDS}", "Раунд ${g.round}/${Logic.ROUNDS}", "Runde ${g.round}/${Logic.ROUNDS}", "Ronda ${g.round}/${Logic.ROUNDS}", "Round ${g.round}/${Logic.ROUNDS}", "Rodada ${g.round}/${Logic.ROUNDS}")}</h2>" +
            "<div class='grow meta'>${tr("Places ${g.seats} · In play ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}", "Місць ${g.seats} · У грі ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}", "Мест ${g.seats} · В игре ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}", "Plätze ${g.seats} · Im Spiel ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}", "Plazas ${g.seats} · En juego ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}", "Posti ${g.seats} · In gioco ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}", "Vagas ${g.seats} · No jogo ${r.alive.size}/${g.total} · ${Logic.goalTitle(g.goal)} · ${r.code}")}</div>" +
            (if (App.offline) "<span class='bad'>⚠︎</span>" else "") +
            "<button class='icon' data-a='sound' title='${tr("Sound", "Звук", "Звук", "Ton", "Sonido", "Suono", "Som")}'>${if (App.soundOn) "🔊" else "🔇"}</button>" + gear() +
            "<button class='icon' data-a='exit' title='${tr("Leave the game", "Вийти з гри", "Выйти из игры", "Spiel verlassen", "Salir de la partida", "Esci dalla partita", "Sair do jogo")}'>🚪</button></header>"
        val log = details("d-log", false, "${tr("📜 Game log", "📜 Хід гри", "📜 Ход игры", "📜 Spielverlauf", "📜 Desarrollo de la partida", "📜 Andamento della partita", "📜 Andamento do jogo")}", "<p class='small'>" + r.logLines().asReversed().joinToString("<br>") { esc(it) } + "</p>")
        return buildString {
            if (wide()) {
                append("<div class='game wide'>$head")
                append("<div class='g-col'>${tiles(r, g, myChars)}$log</div>")
                append("<div class='g-col'>${phase(r, g)}${catastrophe(g)}${bunkerBoard(g, owners(r), all = false)}</div>")
                append("<div class='g-col'>")
                myChars.forEach { append(hand(it, g, titleOf(it), collapsible = false, switcher = "")) }
                append("</div></div>")
            } else {
                append("<div class='game'>$head${phase(r, g)}${tiles(r, g, myChars)}")
                myChars.forEach { append(strip(it, g, titleOf(it))) }
                append(worldRow(g))
                append(log)
                append("</div>")
                val hc = myChars.firstOrNull { it.id == handChar } ?: myChars.firstOrNull()
                if (handOpen && hc != null) {
                    val sw = if (myChars.size > 1) "<div class='fchips'>" + myChars.joinToString("") {
                        "<button class='fchip${if (it.id == hc.id) " on" else ""}' data-a='hand-char:${it.id}'>${esc(it.name)}</button>"
                    } + "</div>" else ""
                    append("<div class='hand-dim' data-a='hand-close'></div><div class='hand-sheet'>${hand(hc, g, titleOf(hc), collapsible = true, switcher = sw)}</div>")
                }
            }
        }
    }

    // ---------------- Класичний екран гри (як до 1.15) ----------------
    private fun classicGame(r: Room, g: Game): String = buildString {
        val myChars = r.charsOf(App.myId)
        handOpen = false; handAuto = false
        append("<div class='game classic'>")
        append("<header class='g-head row'><div class='grow'><h2 class='round'>${tr("Round ${g.round} / ${Logic.ROUNDS}", "Раунд ${g.round} / ${Logic.ROUNDS}", "Раунд ${g.round} / ${Logic.ROUNDS}", "Runde ${g.round} / ${Logic.ROUNDS}", "Ronda ${g.round} / ${Logic.ROUNDS}", "Round ${g.round} / ${Logic.ROUNDS}", "Rodada ${g.round} / ${Logic.ROUNDS}")}</h2>")
        append("<div class='hint'>${tr("Places: ${g.seats} · In play: ${r.alive.size} of ${g.total} · Goal: ${Logic.goalTitle(g.goal)}", "Місць: ${g.seats} · У грі: ${r.alive.size} з ${g.total} · Ціль: ${Logic.goalTitle(g.goal)}", "Мест: ${g.seats} · В игре: ${r.alive.size} из ${g.total} · Цель: ${Logic.goalTitle(g.goal)}", "Plätze: ${g.seats} · Im Spiel: ${r.alive.size} von ${g.total} · Ziel: ${Logic.goalTitle(g.goal)}", "Plazas: ${g.seats} · En juego: ${r.alive.size} de ${g.total} · Objetivo: ${Logic.goalTitle(g.goal)}", "Posti: ${g.seats} · In gioco: ${r.alive.size} di ${g.total} · Obiettivo: ${Logic.goalTitle(g.goal)}", "Vagas: ${g.seats} · No jogo: ${r.alive.size} de ${g.total} · Objetivo: ${Logic.goalTitle(g.goal)}")}</div>")
        append("<div class='hint small'>${esc(r.title.ifBlank { tr("Room", "Кімната", "Комната", "Raum", "Sala", "Stanza", "Sala") })} · ${r.code}</div></div>")
        if (App.offline) append("<span class='bad'>⚠︎</span>")
        append("<button class='icon' data-a='sound' title='${tr("Sound", "Звук", "Звук", "Ton", "Sonido", "Suono", "Som")}'>${if (App.soundOn) "🔊" else "🔇"}</button>")
        append(gear())
        append("<button class='icon' data-a='exit' title='${tr("Leave the game", "Вийти з гри", "Выйти из игры", "Spiel verlassen", "Salir de la partida", "Esci dalla partita", "Sair do jogo")}'>🚪</button></header>")

        append("<section class='g-phase'>${phase(r, g)}</section>")
        append("<section class='g-info'>")
        append(catastrophe(g))
        append(bunkerBoard(g, owners(r), all = false))
        append("</section>")

        append("<section class='g-me'>")
        myChars.forEach { c ->
            append("<div class='row me-head'>${avatar(c, 64)}<div><h3 class='sec'>${if (myChars.size > 1) "${tr("Character «${esc(c.name)}»", "Персонаж «${esc(c.name)}»", "Персонаж «${esc(c.name)}»", "Figur „${esc(c.name)}“", "Personaje «${esc(c.name)}»", "Personaggio «${esc(c.name)}»", "Personagem «${esc(c.name)}»")}" else "${tr("My cards", "Мої картки", "Мои карты", "Meine Karten", "Mis cartas", "Le mie carte", "Minhas cartas")}"}${if (!c.alive) " ${tr("(exiled)", "(вигнанець)", "(изгнанник)", "(verbannt)", "(desterrado)", "(esiliato)", "(exilado)")}" else ""}</h3>")
            append("<div class='hint'>${tr("This is how others see them", "Так його бачать інші", "Так его видят другие", "So sehen ihn die anderen", "Así lo ven los demás", "Così lo vedono gli altri", "É assim que os outros o veem")}</div></div></div>")
            append(classicMyCards(c, g))
        }
        append("</section>")

        append("<section class='g-players'><h3 class='sec'>${tr("Players", "Гравці", "Игроки", "Spieler", "Jugadores", "Giocatori", "Jogadores")}</h3><div class='players'>")
        r.players.forEach { append(classicPlayerCard(it, r, g, myChars)) }
        append("</div></section>")

        append("<section class='g-log'>")
        append(details("d-log", false, "${tr("📜 Game log", "📜 Хід гри", "📜 Ход игры", "📜 Spielverlauf", "📜 Desarrollo de la partida", "📜 Andamento della partita", "📜 Andamento do jogo")}", "<p class='small'>" + r.logLines().asReversed().joinToString("<br>") { esc(it) } + "</p>"))
        append("</section>")
        append("</div>")
    }

    /** Усі мої картки сіткою; ті, що можна відкрити, — з кнопкою «Відкрити» (завжди питає підтвердження). */
    private fun classicMyCards(me: Player, g: Game): String = buildString {
        val allowed = if (g.phase == "reveal" && me.alive) Logic.allowedToReveal(me, g) else emptyList()
        append("<div class='cards'>")
        me.shownCards().forEach { (key, _, value) ->
            val open = key in me.revealed
            append("<div class='cardcell'>")
            append(gameCard(baseKey(key), value, tag = if (open) "${tr("revealed", "відкрито", "открыто", "aufgedeckt", "revelada", "scoperta", "revelada")}" else "${tr("only you", "тільки ти", "только ты", "nur du", "solo tú", "solo tu", "só você")}", tagIcon = if (open) "eye" else "lock"))
            if (key in allowed) append("<button class='primary' data-a='reveal:${me.id}:$key'>${tr("Reveal", "Відкрити", "Открыть", "Aufdecken", "Revelar", "Scopri", "Revelar")}</button>")
            append("</div>")
        }
        append("</div>")
        Specials.card(me.special)?.let { sc ->
            val body = "<p>${esc(sc.text)}</p>" + if (!me.specialUsed)
                "<button class='primary' data-a='special:${me.id}'>${tr("Play", "Зіграти", "Сыграть", "Spielen", "Jugar", "Gioca", "Jogar")}</button><div class='hint small'>${tr("Any time, even after exile", "Можна будь-коли, навіть після вигнання", "Можно когда угодно, даже после изгнания", "Jederzeit, sogar nach der Verbannung", "Cuando quieras, incluso tras el destierro", "In qualsiasi momento, anche dopo l'esilio", "A qualquer momento, até depois do exílio")}</div>" else ""
            append(wideCard("special", "${tr("Special conditions ·", "Особливі умови ·", "Особые условия ·", "Sonderbedingungen ·", "Condiciones especiales ·", "Condizioni speciali ·", "Condições especiais ·")} " + if (me.specialUsed) "${tr("played", "зіграно", "сыграно", "gespielt", "jugada", "giocata", "jogada")}" else "${tr("only you", "тільки ти", "только ты", "nur du", "solo tú", "solo tu", "só você")}", sc.title, body))
        }
    }

    private fun classicPlayerCard(p: Player, r: Room, g: Game, myChars: List<Player>): String = buildString {
        val status = if (App.isAway(p)) "<span class='bad'>${tr("📵 offline", "📵 без зв'язку", "📵 без связи", "📵 offline", "📵 sin conexión", "📵 offline", "📵 sem conexão")}</span>" else playerStatus(p, g)
        val canVote = canVoteOn(p, g, myChars)
        append("<div class='card row player${if (!p.alive) " out" else ""}${if (p.owner == App.myId) " mine" else ""}'>${avatar(p, 84)}<div class='grow'>")
        append("<div class='row'><b class='pname grow${if (!p.alive) " bad" else ""}'>${esc(p.name)}${if (p.owner == App.myId) " ${tr("(you)", "(ти)", "(ты)", "(du)", "(tú)", "(tu)", "(você)")}" else ""}</b><span class='hint small'>$status</span></div>")
        val shown = p.shownCards().filter { it.first in p.revealed }
        if (shown.isEmpty()) append("<div class='hint small'>${tr("Hasn't revealed anything yet", "Ще нічого не відкрив", "Ещё ничего не открыл", "Hat noch nichts aufgedeckt", "Aún no ha revelado nada", "Non ha ancora scoperto nulla", "Ainda não revelou nada")}</div>")
        shown.forEach { (key, label, value) -> append(chip(baseKey(key), label, value)) }
        if (p.specialUsed) Specials.card(p.special)?.let { append("<div class='small purple'>${tr("🃏 Played «${esc(it.title)}»", "🃏 Зіграв «${esc(it.title)}»", "🃏 Сыграл «${esc(it.title)}»", "🃏 Hat „${esc(it.title)}“ gespielt", "🃏 Jugó «${esc(it.title)}»", "🃏 Ha giocato «${esc(it.title)}»", "🃏 Jogou «${esc(it.title)}»")}</div>") }
        if (canVote) append("<button class='outline bad-border' data-a='vote:${p.id}'>${if (votedOn(p, g, r)) "${tr("Your vote ✓", "Твій голос ✓", "Твой голос ✓", "Deine Stimme ✓", "Tu voto ✓", "Il tuo voto ✓", "Seu voto ✓")}" else "${tr("Against", "Проти", "Против", "Dagegen", "En contra", "Contro", "Contra")}"}</button>")
        append("</div></div>")
    }

    private fun owners(r: Room) = r.players.associate { it.id to it.name + if (it.alive) "" else "${tr(", took it into exile", ", забрав у вигнання", ", забрал в изгнание", ", mit in die Verbannung genommen", ", se la llevó al destierro", ", portata in esilio", ", levou para o exílio")}" }

    private fun phase(r: Room, g: Game): String = buildString {
        val (title, hint, waiting) = Texts.phase(r, g)
        val me = r.player(App.myId)
        val myChars = r.charsOf(App.myId)
        append("<div class='card phase'><div class='hazard'></div><div class='phase-in'><h2 class='orange caps'>${esc(title)}</h2><p>${esc(hint)}</p>")
        specialBanners(r, g).forEach { append("<p class='purple'>${esc(it)}</p>") }
        append(timer(g))
        if (g.phase == "result" && g.tally.isNotEmpty()) {
            g.tally.entries.sortedByDescending { it.value }.forEach { (id, n) -> append("<div class='small'>${esc(r.player(id)?.name ?: "?")}: ${Logic.votesText(n)}</div>") }
        }
        if (g.phase == "vote") myChars.mapNotNull { g.votes[it.id] }.distinct().forEach {
            append("<p class='orange'>${tr("Your vote: against", "Твій голос: проти", "Твой голос: против", "Deine Stimme: gegen", "Tu voto: contra", "Il tuo voto: contro", "Seu voto: contra")} ${esc(r.player(it)?.name ?: "?")}</p>")
        }
        if (waiting.isNotEmpty()) append("<p class='hint small'>${tr("Waiting for: ${esc(waiting.joinToString { it.name })}", "Чекаємо: ${esc(waiting.joinToString { it.name })}", "Ждём: ${esc(waiting.joinToString { it.name })}", "Warten auf: ${esc(waiting.joinToString { it.name })}", "Esperando a: ${esc(waiting.joinToString { it.name })}", "In attesa di: ${esc(waiting.joinToString { it.name })}", "Esperando: ${esc(waiting.joinToString { it.name })}")}</p>")
        if ((g.phase == "discuss" || g.phase == "result") && me != null) {
            val done = me.id in g.ready
            append("<button class='primary wide' data-a='ready'${if (done || App.busy) " disabled" else ""}>${if (done) "${tr("You're ready ✓", "Ти готовий ✓", "Ты готов ✓", "Du bist bereit ✓", "Estás listo ✓", "Sei pronto ✓", "Você está pronto ✓")}" else if (g.phase == "result") "${tr("Next", "Далі", "Дальше", "Weiter", "Siguiente", "Avanti", "Próximo")}" else "${tr("Ready", "Готовий", "Готов", "Bereit", "Listo", "Pronto", "Pronto")}"}</button>")
        }
        if (r.host == App.myId && waiting.isNotEmpty()) append("<button class='text' data-a='skip'>${tr("Don't wait (host)", "Не чекати (ведучий)", "Не ждать (ведущий)", "Nicht warten (Leiter)", "No esperar (anfitrión)", "Non aspettare (conduttore)", "Não esperar (anfitrião)")}</button>")
        append("</div></div>")
    }

    private fun timer(g: Game): String {
        val end = g.timerAt + g.timerSecs * 1000L
        if (g.timerSecs > 0 && App.now() < end) {
            return "<div class='timer row' data-end='$end' data-secs='${g.timerSecs}'><span class='grow'>⏱ ${esc(timerName(g.timerLabel))}</span>" +
                "<b class='timer-left'></b><button class='text' data-a='timer-stop'>${tr("Stop", "Стоп", "Стоп", "Stopp", "Parar", "Stop", "Parar")}</button></div><div class='bar'><div class='bar-fill'></div></div>"
        }
        val (secs, label) = when {
            g.phase == "reveal" -> 30 to "speech"
            g.phase == "vote" && g.revote -> 60 to "defense"
            g.phase == "discuss" -> 60 to "discuss"
            else -> return ""
        }
        return "<button class='outline' data-a='timer:$secs:$label'>⏱ ${timerName(label)} ${if (secs < 60) tr("$secs s", "$secs с", "$secs с", "$secs s", "$secs s", "$secs s", "$secs s") else tr("${secs / 60} min", "${secs / 60} хв", "${secs / 60} мин", "${secs / 60} Min.", "${secs / 60} min", "${secs / 60} min", "${secs / 60} min")}</button>"
    }

    /** Оновлює відлік таймера без перемальовування всього екрана. */
    fun tickTimer() {
        val el = document.querySelector(".timer") as? HTMLElement ?: return
        val end = el.getAttribute("data-end")!!.toLong(); val secs = el.getAttribute("data-secs")!!.toInt()
        val left = ((end - App.now()) / 1000).coerceAtLeast(0)
        val t = document.querySelector(".timer-left") as? HTMLElement
        t?.textContent = "${left / 60}:${(left % 60).toString().padStart(2, '0')}"
        t?.className = "timer-left" + if (left <= 5) " bad" else ""
        (document.querySelector(".bar-fill") as? HTMLElement)?.style?.width = "${((end - App.now()).coerceAtLeast(0) * 100.0 / (secs * 1000)).coerceIn(0.0, 100.0)}%"
        if (left <= 0) { last = ""; render() }
    }

    /** Ігрова картка як у коробці: рамка категорії, жовта шапка, чорне поле з іконкою, жовта плашка зі значенням. */
    private fun gameCard(cat: String, value: String, title: String = Style.header(cat), tag: String? = null, tagIcon: String? = null, dim: Boolean = false, note: String? = null) =
        "<div class='gcard${if (dim) " dim" else ""}' style='--frame:${css(Style.frame(cat))}'><div class='gc-in'>" +
            "<div class='gc-head${if (title.length > 10) " long" else ""}'>${esc(title)}</div>" +
            "<div class='gc-mid'><div class='gc-ic'>${icon(cat)}</div>" +
            (if (tag != null) "<div class='gc-tag'>${if (tagIcon != null) icon(tagIcon, "ic-s") else ""} ${esc(tag)}</div>" else "") +
            (if (note != null) "<div class='gc-note${if (dim) " red" else ""}'>${esc(note)}</div>" else "") +
            "</div><div class='gc-val' style='--vs:${(Style.valueScale(value) * 100)}'>${esc(value)}</div></div></div>"

    private fun cardBack(caption: String?) =
        "<div class='gback'><img src='card_back.png' alt=''>${if (caption != null) "<span>${esc(caption)}</span>" else ""}</div>"

    /** Широка картка: катастрофа й особливі умови. */
    private fun wideCard(cat: String, header: String, title: String, body: String) =
        "<div class='wcard ${cat}' style='--frame:${css(Style.frame(cat))}'><div class='wc-in'><div class='wc-head'>${icon(cat, "ic-h")}<span>${esc(header)}</span></div>" +
            "<div class='wc-body'><div class='wc-title'>${esc(title)}</div>$body</div></div></div>"

    private fun catastrophe(g: Game): String {
        val open = openState["d-cat"] ?: (g.round == 1)
        return "<div class='clickable' data-a='toggle:d-cat'>" + wideCard("catastrophe", "${tr("Catastrophe", "Катастрофа", "Катастрофа", "Katastrophe", "Catástrofe", "Catastrofe", "Catástrofe")}", g.catastropheTitle,
            if (open) "<p>${esc(g.catastropheDescription)}</p>" else "<p class='hint small'>${tr("Tap to read", "Натисни, щоб прочитати", "Нажми, чтобы прочитать", "Zum Lesen tippen", "Toca para leer", "Tocca per leggere", "Toque para ler")}</p>") + "</div>"
    }

    private fun bunkerBoard(g: Game, owners: Map<String, String>, all: Boolean) = buildString {
        append("<div class='card bunker'><h3 class='orange caps'>${icon("bunker", "ic-h")} ${tr("Shelter", "Укриття", "Убежище", "Schutzraum", "Refugio", "Rifugio", "Abrigo")}</h3>")
        g.bunker.forEach { append("<div class='small'>• ${esc(Code.show(it))}</div>") }
        if (g.bunkerCards.isNotEmpty()) {
            val open = if (all) g.bunkerCards.size else g.round.coerceAtMost(g.bunkerCards.size)
            append("<div class='cards mini'>")
            g.bunkerCards.forEachIndexed { i, c ->
                if (i >= open) append(cardBack("${tr("Round ${i + 1}", "${i + 1}-й раунд", "${i + 1}-й раунд", "Runde ${i + 1}", "Ronda ${i + 1}", "Round ${i + 1}", "Rodada ${i + 1}")}")) else append(bunkerCard("c$i", c, g, owners))
            }
            g.bunkerExtra.entries.sortedBy { it.key }.forEach { (k, c) -> append(bunkerCard(k, c, g, owners)) }
            append("</div>")
        }
        append("</div>")
    }

    private fun bunkerCard(key: String, c: String, g: Game, owners: Map<String, String>): String {
        val removed = key in g.bunkerRemoved
        val note = when {
            removed -> "${tr("removed", "вилучено", "убрана", "entfernt", "eliminada", "eliminata", "retirada")}"
            g.bunkerOwner[key] != null -> owners[g.bunkerOwner[key]] ?: "?"
            else -> null
        }
        return gameCard("bunker", Code.show(c), title = "${tr("Shelter", "Укриття", "Убежище", "Schutzraum", "Refugio", "Rifugio", "Abrigo")}", dim = removed, note = note)
    }

    /** Відкрита картка гравця в компактному вигляді. */
    private fun chip(cat: String, label: String, value: String, dim: Boolean = false) =
        "<div class='chip${if (dim) " dim" else ""}' style='--frame:${css(Style.frame(cat))}'><b>${esc(label)}</b><span>${esc(value)}</span></div>"

    private fun css(c: Long) = "#" + (c and 0xFFFFFF).toString(16).padStart(6, '0')

    /** Статус гравця одним рядком (плитки й досьє). */
    private fun playerStatus(p: Player, g: Game) = when {
        !p.alive -> "${tr("exiled", "вигнанець", "изгнанник", "verbannt", "desterrado", "esiliato", "exilado")}"
        g.phase == "vote" && p.id in g.votes -> "${tr("✓ voted", "✓ проголосував", "✓ проголосовал", "✓ abgestimmt", "✓ ha votado", "✓ ha votato", "✓ votou")}"
        g.phase == "reveal" && Logic.mustReveal(p, g) -> "${tr("revealing…", "відкриває…", "открывает…", "deckt auf…", "revelando…", "sta scoprendo…", "revelando…")}"
        g.phase == "reveal" -> "${tr("✓ revealed", "✓ відкрив", "✓ открыл", "✓ aufgedeckt", "✓ ha revelado", "✓ ha scoperto", "✓ revelou")}"
        (g.phase == "discuss" || g.phase == "result") && p.id in g.ready -> "${tr("✓ ready", "✓ готовий", "✓ готов", "✓ bereit", "✓ listo", "✓ pronto", "✓ pronto")}"
        else -> ""
    }

    private fun canVoteOn(p: Player, g: Game, myChars: List<Player>) =
        g.phase == "vote" && p.id in g.candidates && p.alive && myChars.any { it.id != p.id }

    private fun votedOn(p: Player, g: Game, r: Room) = g.votes.any { (v, t) -> t == p.id && r.player(v)?.owner == App.myId }

    /** Гравці — невеликі плитки; натиск відкриває досьє, у голосуванні — кнопка «Проти». */
    private fun tiles(r: Room, g: Game, myChars: List<Player>) = buildString {
        append("<section class='g-players'><h3 class='sec'>${tr("Players", "Гравці", "Игроки", "Spieler", "Jugadores", "Giocatori", "Jogadores")}</h3><div class='tiles'>")
        r.players.forEach { p ->
            val mine = p.owner == App.myId
            val voted = votedOn(p, g, r)
            append("<div class='tile clickable${if (!p.alive) " out" else ""}${if (mine) " mine" else ""}${if (voted) " voted" else ""}' data-a='dossier:${p.id}'>")
            append(avatar(p, 56))
            append("<b class='tname${if (!p.alive) " bad" else ""}'>${esc(p.name)}${if (mine) " ${tr("(you)", "(ти)", "(ты)", "(du)", "(tú)", "(tu)", "(você)")}" else ""}</b>")
            if (App.isAway(p)) append("<span class='tstat bad'>${tr("📵 offline", "📵 без зв'язку", "📵 без связи", "📵 offline", "📵 sin conexión", "📵 offline", "📵 sem conexão")}</span>")
            else append("<span class='tstat'>${esc(playerStatus(p, g).ifEmpty { "${tr("${p.revealed.size} open", "${p.revealed.size} відкр.", "${p.revealed.size} откр.", "${p.revealed.size} offen", "${p.revealed.size} rev.", "${p.revealed.size} scop.", "${p.revealed.size} rev.")}" })}</span>")
            if (canVoteOn(p, g, myChars)) append("<button class='tvote${if (voted) " on" else ""}' data-a='vote:${p.id}'>${if (voted) "${tr("Your vote ✓", "Твій голос ✓", "Твой голос ✓", "Deine Stimme ✓", "Tu voto ✓", "Il tuo voto ✓", "Seu voto ✓")}" else "${tr("Against", "Проти", "Против", "Dagegen", "En contra", "Contro", "Contra")}"}</button>")
            append("</div>")
        }
        append("</div></section>")
    }

    /** Досьє гравця: велика аватарка, відкриті картки, зіграна умова, голосування. */
    private fun dossier(p: Player, r: Room): String {
        val g = r.game ?: return ""
        val body = buildString {
            append("<div class='center'>${avatar(p, 150)}</div>")
            append("<div class='dname${if (!p.alive) " bad" else ""}'>${esc(p.name)}${if (p.owner == App.myId) " ${tr("(you)", "(ти)", "(ты)", "(du)", "(tú)", "(tu)", "(você)")}" else ""}</div>")
            playerStatus(p, g).takeIf { it.isNotEmpty() }?.let { append("<div class='hint small center'>${esc(it)}</div>") }
            val cards = p.shownCards()
            val shown = cards.filter { it.first in p.revealed }
            append("<div class='dcards'>")
            if (shown.isEmpty()) append("<div class='hint small'>${tr("Hasn't revealed anything yet", "Ще нічого не відкрив", "Ещё ничего не открыл", "Hat noch nichts aufgedeckt", "Aún no ha revelado nada", "Non ha ancora scoperto nulla", "Ainda não revelou nada")}</div>")
            shown.forEach { (k, label, v) -> append(chip(baseKey(k), label, v)) }
            val hidden = cards.size - shown.size
            if (hidden > 0) append("<div class='hint small'>${tr("Still hidden: $hidden", "Закрито ще: $hidden", "Закрыто ещё: $hidden", "Noch verdeckt: $hidden", "Aún ocultas: $hidden", "Ancora coperte: $hidden", "Ainda ocultas: $hidden")}</div>")
            if (p.specialUsed) Specials.card(p.special)?.let { append("<div class='small purple'>${tr("🃏 Played «${esc(it.title)}»", "🃏 Зіграв «${esc(it.title)}»", "🃏 Сыграл «${esc(it.title)}»", "🃏 Hat „${esc(it.title)}“ gespielt", "🃏 Jugó «${esc(it.title)}»", "🃏 Ha giocato «${esc(it.title)}»", "🃏 Jogou «${esc(it.title)}»")}</div>") }
            append("</div>")
            if (canVoteOn(p, g, r.charsOf(App.myId)))
                append("<button class='outline bad-border wide' data-a='vote:${p.id}'>${if (votedOn(p, g, r)) "${tr("Your vote ✓", "Твій голос ✓", "Твой голос ✓", "Deine Stimme ✓", "Tu voto ✓", "Il tuo voto ✓", "Seu voto ✓")}" else "${tr("Vote against", "Голосувати проти", "Голосовать против", "Dagegen stimmen", "Votar en contra", "Vota contro", "Votar contra")}"}</button>")
        }
        return "<div class='overlay' data-a='close-bg'><div class='modal dossier${if (!p.alive) " out" else ""}'><div class='hazard'></div>" +
            "<div class='row'><h3 class='glitch grow'>${tr("Dossier", "Досьє", "Досье", "Akte", "Expediente", "Dossier", "Dossiê")}</h3><button class='icon' data-a='close' title='${tr("Close", "Закрити", "Закрыть", "Schließen", "Cerrar", "Chiudi", "Fechar")}'>✕</button></div>" +
            "<div class='modal-body'>$body</div></div></div>"
    }

    /** Компактний рядок «Мої картки»: відкриті — маленькими картками, закриті — стопкою (тап розгортає руку). */
    private fun strip(c: Player, g: Game, title: String) = buildString {
        val cards = c.shownCards()
        val opened = cards.filter { it.first in c.revealed }
        val closed = cards.count { it.first !in c.revealed } + if (Specials.card(c.special) != null && !c.specialUsed) 1 else 0
        val urgent = g.phase == "reveal" && Logic.mustReveal(c, g)
        append("<div class='card strip${if (urgent) " urgent" else ""}'><div class='row'>${avatar(c, 40)}<h3 class='sec grow'>${esc(title)}</h3></div>")
        append("<div class='row strip-row'><div class='mini-row grow'>")
        if (opened.isEmpty()) append("<span class='hint small empty'>${tr("Nothing revealed yet", "Ще нічого не відкрито", "Ещё ничего не открыто", "Noch nichts aufgedeckt", "Aún no hay nada revelado", "Ancora niente di scoperto", "Nada revelado ainda")}</span>")
        opened.forEach { (k, _, v) -> append(gameCard(baseKey(k), v)) }
        append("</div>")
        if (closed > 0) {
            append("<div class='stack clickable${if (urgent) " urgent" else ""}' data-a='hand-open:${c.id}'><div class='stack-cards'>")
            for (i in minOf(closed, 3) - 1 downTo 0) append("<img src='card_back.png' alt='' class='sb sb$i'>")
            append("<span class='stack-n'>$closed</span></div><span class='stack-l'>${if (urgent) "${tr("Reveal!", "Відкрити!", "Открыть!", "Aufdecken!", "¡Revelar!", "Scopri!", "Revelar!")}" else "${tr("Hidden", "Закриті", "Закрытые", "Verdeckt", "Ocultas", "Coperte", "Ocultas")}"}</span></div>")
        }
        append("</div>")
        if (c.specialUsed) Specials.card(c.special)?.let { append("<div class='small purple'>${tr("🃏 Played «${esc(it.title)}»", "🃏 Зіграно «${esc(it.title)}»", "🃏 Сыграно «${esc(it.title)}»", "🃏 Gespielt: „${esc(it.title)}“", "🃏 Jugada «${esc(it.title)}»", "🃏 Giocata «${esc(it.title)}»", "🃏 Jogada «${esc(it.title)}»")}</div>") }
        append("</div>")
    }

    /** Рука: карусель моїх закритих карток. Свайп центральної картки вгору — відкрити її (або зіграти особливу умову). */
    private fun hand(c: Player, g: Game, title: String, collapsible: Boolean, switcher: String) = buildString {
        val allowed = if (g.phase == "reveal" && c.alive) Logic.allowedToReveal(c, g) else emptyList()
        val cards = c.shownCards()
        val opened = cards.filter { it.first in c.revealed }
        val special = Specials.card(c.special)?.takeIf { !c.specialUsed }
        val pages = cards.filter { it.first !in c.revealed }.map { it.first to it.third } +
            listOfNotNull(special?.let { SPECIAL to it.title })
        var page = (handPage[c.id] ?: 0).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        // Коли час відкривати — одразу показати першу дозволену картку
        val allowedStr = allowed.joinToString()
        if (handAllowedSeen[c.id] != allowedStr) {
            handAllowedSeen[c.id] = allowedStr
            val first = pages.indexOfFirst { it.first in allowed }
            if (first >= 0 && pages.getOrNull(page)?.first !in allowed) { page = first; handScrollTo[c.id] = first }
        }
        handPage[c.id] = page

        append("<div class='card hand'><div class='hazard'></div><div class='hand-in'>")
        append("<div class='row'><h3 class='sec grow'>${esc(title)}</h3>")
        if (collapsible) append("<button class='tri' data-a='hand-close' title='${tr("Collapse", "Згорнути", "Свернуть", "Einklappen", "Contraer", "Comprimi", "Recolher")}'></button>")
        append("</div>$switcher<div class='mini-row small-cards'>")
        opened.forEach { (k, _, v) -> append(gameCard(baseKey(k), v)) }
        append("</div>")
        if (pages.isEmpty()) { append("<p class='hint center hand-empty'>${tr("All cards are already revealed", "Усі картки вже відкриті", "Все карты уже открыты", "Alle Karten sind schon aufgedeckt", "Todas las cartas ya están reveladas", "Tutte le carte sono già scoperte", "Todas as cartas já foram reveladas")}</p></div></div>"); return@buildString }
        append("<div class='hand-track' data-c='${c.id}'>")
        pages.forEachIndexed { i, (key, value) ->
            val isSp = key == SPECIAL
            val can = i == page && (isSp || key in allowed)
            val act = if (isSp) "special:${c.id}" else "reveal-now:${c.id}:$key"
            append("<div class='hc${if (i == page) " cur" else ""}${if (can) " can" else ""}' data-a='hand-page:${c.id}:$i' data-swipe='$act'><div class='hc-drag'><div class='hc-bob'>")
            if (isSp && special != null) append(specialCard(special.title, special.text))
            else append(gameCard(baseKey(key), value, tag = if (key in allowed) "${tr("can reveal", "можна відкрити", "можно открыть", "aufdeckbar", "se puede revelar", "puoi scoprirla", "pode revelar")}" else "${tr("only you", "тільки ти", "только ты", "nur du", "solo tú", "solo tu", "só você")}", tagIcon = if (key in allowed) "lock-open" else "lock"))
            append("</div></div></div>")
        }
        append("</div>")
        val cur = pages.getOrNull(page)?.first ?: ""
        val hint = when {
            cur == SPECIAL -> "${tr("↑ Swipe up to play. Any time, even after exile", "↑ Свайпни вгору, щоб зіграти. Можна будь-коли, навіть після вигнання", "↑ Свайпни вверх, чтобы сыграть. Можно когда угодно, даже после изгнания", "↑ Nach oben wischen zum Spielen. Jederzeit, sogar nach der Verbannung", "↑ Desliza hacia arriba para jugar. Cuando quieras, incluso tras el destierro", "↑ Scorri in alto per giocare. In qualsiasi momento, anche dopo l'esilio", "↑ Deslize para cima para jogar. A qualquer momento, até depois do exílio")}"
            cur in allowed -> "${tr("↑ Swipe the card up to reveal it", "↑ Свайпни картку вгору, щоб відкрити", "↑ Свайпни карту вверх, чтобы открыть", "↑ Karte nach oben wischen zum Aufdecken", "↑ Desliza la carta hacia arriba para revelarla", "↑ Scorri la carta in alto per scoprirla", "↑ Deslize a carta para cima para revelar")}"
            allowed.isNotEmpty() -> "${tr("You can reveal now:", "Зараз можна відкрити:", "Сейчас можно открыть:", "Jetzt aufdeckbar:", "Ahora puedes revelar:", "Ora puoi scoprire:", "Agora você pode revelar:")} " + allowed.joinToString { categoryLabel(baseKey(it)).lowercase() }
            else -> "${tr("Scroll to browse", "Гортай, щоб переглянути", "Листай, чтобы посмотреть", "Blättern zum Ansehen", "Desliza para ver", "Scorri per guardare", "Deslize para ver")}"
        }
        append("<p class='hand-hint${if (cur == SPECIAL || cur in allowed) " orange" else ""}'>${esc(hint)}</p><div class='dots'>")
        pages.forEachIndexed { i, (k, _) ->
            append("<span class='dot${if (i == page) " on" else ""}${if (k == SPECIAL) " sp" else ""}' data-a='hand-page:${c.id}:$i'></span>")
        }
        append("</div></div></div>")
    }

    /** Особлива умова в руці — різко інша: червона рамка, що світиться, смуги, штамп «засекречено». */
    private fun specialCard(title: String, text: String) =
        "<div class='spcard'><div class='sp-head'>${icon("special", "ic-s")} ${tr("Special condition", "Особлива умова", "Особое условие", "Sonderbedingung", "Condición especial", "Condizione speciale", "Condição especial")}</div>" +
            "<div class='sp-title'>${esc(title)}</div><div class='sp-text'>${esc(text)}</div><div class='sp-stamp'>${tr("Classified", "Засекречено", "Секретно", "Geheim", "Clasificado", "Riservato", "Confidencial")}</div></div>"

    /** Дві невеликі плашки «Катастрофа» і «Укриття»; тап — повний текст у вікні. */
    private fun worldRow(g: Game): String {
        val open = g.round.coerceAtMost(g.bunkerCards.size) + g.bunkerExtra.size
        fun chip(cat: String, label: String, value: String, w: String) =
            "<div class='wchip clickable' style='--frame:${css(Style.frame(cat))}' data-a='world:$w'>${icon(cat, "ic-h")}" +
                "<div class='grow'><b>${esc(label)}</b><span>${esc(value)}</span></div><span class='orange'>▾</span></div>"
        return "<div class='world'>" + chip("catastrophe", "${tr("Catastrophe", "Катастрофа", "Катастрофа", "Katastrophe", "Catástrofe", "Catastrofe", "Catástrofe")}", g.catastropheTitle, "c") +
            chip("bunker", "${tr("Shelter", "Укриття", "Убежище", "Schutzraum", "Refugio", "Rifugio", "Abrigo")}", "${tr("Cards: $open of ${g.bunkerCards.size + g.bunkerExtra.size}", "Картки: $open з ${g.bunkerCards.size + g.bunkerExtra.size}", "Карты: $open из ${g.bunkerCards.size + g.bunkerExtra.size}", "Karten: $open von ${g.bunkerCards.size + g.bunkerExtra.size}", "Cartas: $open de ${g.bunkerCards.size + g.bunkerExtra.size}", "Carte: $open di ${g.bunkerCards.size + g.bunkerExtra.size}", "Cartas: $open de ${g.bunkerCards.size + g.bunkerExtra.size}")}", "b") + "</div>"
    }

    /** Розставляє картки каруселі (масштаб бокових) і визначає поточну. true — поточна змінилась. */
    private fun layoutHands(): Boolean {
        var changed = false
        val tracks = document.querySelectorAll(".hand-track")
        for (ti in 0 until tracks.length) {
            val t = tracks.item(ti) as HTMLElement
            val cid = t.getAttribute("data-c") ?: continue
            val items = t.querySelectorAll(".hc")
            if (items.length == 0) continue
            val first = items.item(0) as HTMLElement
            val step = (if (items.length > 1) (items.item(1) as HTMLElement).offsetLeft - first.offsetLeft else first.offsetWidth + 10).coerceAtLeast(1)
            val target = handScrollTo.remove(cid)
            if (target != null) { val o: dynamic = js("({})"); o.left = target * step; o.behavior = "smooth"; t.asDynamic().scrollTo(o) }
            else if (t.asDynamic().__init != true) t.scrollLeft = ((handPage[cid] ?: 0) * step).toDouble()
            t.asDynamic().__init = true
            val pos = t.scrollLeft / step
            for (i in 0 until items.length) {
                val el = items.item(i) as HTMLElement
                val off = kotlin.math.abs(pos - i).coerceIn(0.0, 1.0)
                el.style.transform = "scale(${1 - 0.18 * off})"
                el.style.opacity = "${1 - 0.45 * off}"
            }
            val cur = kotlin.math.round(pos).toInt().coerceIn(0, items.length - 1)
            if (target == null && cur != handPage[cid]) { handPage[cid] = cur; changed = true }
        }
        drag?.let { d -> d.el.style.transform = "translateY(${d.dy}px)" }
        return changed
    }

    // Свайп угору по центральній картці
    private class Drag(val el: HTMLElement, val action: String, val x: Double, val y: Double) { var dy = 0.0; var moved = false }
    private var drag: Drag? = null
    private var swallowClick = false

    private fun installSwipe() {
        document.addEventListener("pointerdown", { e ->
            val ev = e.asDynamic()
            val hc = (e.target as? Element)?.closest(".hc.can") as? HTMLElement ?: return@addEventListener
            val el = hc.querySelector(".hc-drag") as? HTMLElement ?: return@addEventListener
            drag = Drag(el, hc.getAttribute("data-swipe") ?: return@addEventListener, ev.clientX as Double, ev.clientY as Double)
            runCatching { hc.asDynamic().setPointerCapture(ev.pointerId) }
        })
        document.addEventListener("pointermove", { e ->
            val d = drag ?: return@addEventListener
            val ev = e.asDynamic()
            val dy = ((ev.clientY as Double) - d.y).coerceIn(-240.0, 0.0)
            if (!d.moved && kotlin.math.abs(dy) < 6) return@addEventListener
            d.moved = true; d.dy = dy
            d.el.classList.add("dragging")
            d.el.style.transition = "none"
            d.el.style.transform = "translateY(${dy}px)"
            d.el.style.opacity = "${1 - (-dy / 320).coerceIn(0.0, 0.7)}"
        })
        val end = { fire: Boolean ->
            drag?.let { d ->
                drag = null
                if (d.moved) swallowClick = true
                d.el.style.transition = "transform .2s, opacity .2s"
                if (fire && d.dy < -80) {
                    d.el.style.transform = "translateY(-420px)"; d.el.style.opacity = "0"
                    window.setTimeout({ handle(d.action) }, 200)
                } else {
                    d.el.style.transform = ""; d.el.style.opacity = ""
                    window.setTimeout({ d.el.classList.remove("dragging") }, 200)
                }
            }
        }
        document.addEventListener("pointerup", { end(true) })
        document.addEventListener("pointercancel", { end(false) })
        // гортання каруселі: масштаб бокових карток і поточна картка
        var raf = false
        document.addEventListener("scroll", { e ->
            if ((e.target as? Element)?.classList?.contains("hand-track") != true || raf) return@addEventListener
            raf = true
            window.requestAnimationFrame { raf = false; if (layoutHands()) render() }
        }, js("({capture: true})"))
        window.addEventListener("resize", { last = ""; render() })
    }

    // ---------------- Кінець ----------------
    private fun end(r: Room): String = buildString {
        val g = r.game
        val isHost = r.host == App.myId
        append("<div class='narrow'><h1 class='orange caps'>${tr("Game over", "Гра завершена", "Игра окончена", "Spiel vorbei", "Fin de la partida", "Partita finita", "Fim de jogo")}</h1>")
        if (g != null) {
            append("<p class='hint'>${esc(g.catastropheTitle)} · ${g.seats} ${Logic.placesWord(g.seats)}</p>")
            val (win, text) = Texts.goal(g, r.alive)
            append("<div class='card ${if (win) "win" else "lose"}'><div class='hazard'></div><div class='phase-in'><b class='caps'>${tr("Goal: ${Logic.goalTitle(g.goal)}", "Ціль: ${Logic.goalTitle(g.goal)}", "Цель: ${Logic.goalTitle(g.goal)}", "Ziel: ${Logic.goalTitle(g.goal)}", "Objetivo: ${Logic.goalTitle(g.goal)}", "Obiettivo: ${Logic.goalTitle(g.goal)}", "Objetivo: ${Logic.goalTitle(g.goal)}")}</b><p>${multi(text)}</p></div></div>")
        }
        append("<h3 class='sec good'>${tr("Made it into the shelter", "Потрапили в укриття", "Попали в убежище", "Im Schutzraum", "Entraron en el refugio", "Entrati nel rifugio", "Entraram no abrigo")}</h3>")
        r.alive.forEach { append(fullPlayer(it)) }
        append("<p class='hint small'>${tr("Those in the shelter take turns commenting on the cards revealed in the final.", "Ті, хто в укритті, по черзі коментують свої картки, які відкрились у фіналі.", "Те, кто в убежище, по очереди комментируют свои карты, открывшиеся в финале.", "Wer im Schutzraum ist, kommentiert nacheinander seine im Finale aufgedeckten Karten.", "Los que están en el refugio comentan por turnos sus cartas reveladas en la final.", "Chi è nel rifugio commenta a turno le proprie carte scoperte nella finale.", "Quem está no abrigo comenta, um de cada vez, as cartas reveladas na final.")}</p>")
        val out = r.players.filter { !it.alive }
        if (out.isNotEmpty()) { append("<h3 class='sec bad'>${tr("Left on the surface", "Залишились на поверхні", "Остались на поверхности", "An der Oberfläche geblieben", "Se quedaron en la superficie", "Rimasti in superficie", "Ficaram na superfície")}</h3>"); out.forEach { append(fullPlayer(it)) } }
        if (g != null) append(bunkerBoard(g, r.players.associate { it.id to it.name }, all = true))
        if (isHost) append("<button class='primary big' data-a='newgame'>${tr("New game in this room", "Нова гра в цій кімнаті", "Новая игра в этой комнате", "Neues Spiel in diesem Raum", "Nueva partida en esta sala", "Nuova partita in questa stanza", "Novo jogo nesta sala")}</button>")
        append("<button class='outline big' data-a='leave'>${tr("Leave", "Вийти", "Выйти", "Verlassen", "Salir", "Esci", "Sair")}</button>")
        if (isHost) append("<button class='text bad' data-a='close-room'>${tr("Close the room", "Закрити кімнату", "Закрыть комнату", "Raum schließen", "Cerrar la sala", "Chiudi la stanza", "Fechar a sala")}</button>")
        append("</div>")
    }

    private fun fullPlayer(p: Player) = buildString {
        append("<div class='card row'>${avatar(p, 84, all = true)}<div class='grow'><b class='pname'>${esc(p.name)}${if (p.owner == App.myId) " ${tr("(you)", "(ти)", "(ты)", "(du)", "(tú)", "(tu)", "(você)")}" else ""}</b>")
        p.shownCards().forEach { (k, label, v) -> append(chip(baseKey(k), label, v, dim = k !in p.revealed)) }
        Specials.card(p.special)?.let { append("<div class='small purple'>${tr("Special conditions: ${esc(it.title)}", "Особливі умови: ${esc(it.title)}", "Особые условия: ${esc(it.title)}", "Sonderbedingungen: ${esc(it.title)}", "Condiciones especiales: ${esc(it.title)}", "Condizioni speciali: ${esc(it.title)}", "Condições especiais: ${esc(it.title)}")}${if (p.specialUsed) " ${tr("(played)", "(зіграно)", "(сыграно)", "(gespielt)", "(jugada)", "(giocata)", "(jogada)")}" else " ${tr("(not played)", "(не зіграно)", "(не сыграно)", "(nicht gespielt)", "(sin jugar)", "(non giocata)", "(não jogada)")}"}</div>") }
        append("</div></div>")
    }

    // ---------------- Вікна ----------------
    private fun modal(title: String, body: String, buttons: String) =
        "<div class='overlay' data-a='close-bg'><div class='modal'><h3>$title</h3><div class='modal-body'>$body</div><div class='modal-buttons'>$buttons</div></div></div>"

    private fun pick(label: String, selected: Boolean, action: String) =
        "<div class='pick${if (selected) " on" else ""}' data-a='$action'><span class='radio'></span>${esc(label)}</div>"

    private fun dialog(): String {
        val r = App.room
        return when (val d = App.dialog) {
            null -> ""
            is Dialog.EditLook -> {
                fun sw(kind: String, colors: List<Long>, sel: Int) = "<div class='label'>${mapOf("skin" to "${tr("Skin", "Шкіра", "Кожа", "Haut", "Piel", "Pelle", "Pele")}", "hair" to "${tr("Hair", "Волосся", "Волосы", "Haare", "Pelo", "Capelli", "Cabelo")}", "shirt" to "${tr("Clothes", "Одяг", "Одежда", "Kleidung", "Ropa", "Vestiti", "Roupa")}")[kind]}</div><div class='swatches'>" +
                    colors.mapIndexed { i, c -> "<span class='sw${if (i == sel) " on" else ""}' style='background:#${(c and 0xFFFFFF).toString(16).padStart(6, '0')}' data-a='$kind:$i'></span>" }.joinToString("") + "</div>"
                modal("${tr("Your character", "Твій персонаж", "Твой персонаж", "Deine Figur", "Tu personaje", "Il tuo personaggio", "Seu personagem")}",
                    "<div class='center'>${AvatarSvg.svg(d.look, emptyMap(), emptySet(), 120)}</div>" +
                        sw("skin", Look.SKIN_ARGB, d.look.skin) + sw("hair", Look.HAIR_ARGB, d.look.hair) + sw("shirt", Look.SHIRT_ARGB, d.look.shirt) +
                        "<div class='label'>${tr("Face", "Обличчя", "Лицо", "Gesicht", "Cara", "Viso", "Rosto")}</div><div class='swatches'>" +
                        Look.FACES.indices.joinToString("") { i -> "<span class='face${if (i == d.look.face) " on" else ""}' data-a='face:$i'>${AvatarSvg.svg(d.look.copy(face = i), emptyMap(), emptySet(), 44)}</span>" } +
                        "</div><button class='text' data-a='look-random'>${tr("🎲 Random", "🎲 Випадково", "🎲 Случайно", "🎲 Zufällig", "🎲 Al azar", "🎲 A caso", "🎲 Aleatório")}</button>",
                    "<button class='text' data-a='close'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button><button class='text orange' data-a='look-ok'>${tr("Done", "Готово", "Готово", "Fertig", "Listo", "Fatto", "Pronto")}</button>")
            }
            is Dialog.Create -> modal("${tr("New room", "Нова кімната", "Новая комната", "Neuer Raum", "Nueva sala", "Nuova stanza", "Nova sala")}",
                toggle("${tr("Phobias", "Фобії", "Фобии", "Phobien", "Fobias", "Fobie", "Fobias")}", "${tr("A seventh character card. It's not in the rulebook", "Сьома картка персонажа. В інструкції її немає", "Седьмая карта персонажа. В инструкции её нет", "Eine siebte Figurenkarte. In der Anleitung gibt es sie nicht", "Una séptima carta de personaje. No está en el reglamento", "Una settima carta personaggio. Nel regolamento non c'è", "Uma sétima carta de personagem. Não está no manual")}", d.phobias, "opt-phobia") +
                    toggle("${tr("Special conditions", "Особливі умови", "Особые условия", "Sonderbedingungen", "Condiciones especiales", "Condizioni speciali", "Condições especiais")}", "${tr("Everyone gets a secret card with a special effect", "Кожен отримує таємну картку з особливим ефектом", "Каждый получает тайную карту с особым эффектом", "Jeder bekommt eine geheime Karte mit besonderem Effekt", "Cada uno recibe una carta secreta con un efecto especial", "Ognuno riceve una carta segreta con un effetto speciale", "Cada um recebe uma carta secreta com um efeito especial")}", d.specials, "opt-special"),
                "<button class='text' data-a='close'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button><button class='primary' data-a='create-ok'>${tr("Create", "Створити", "Создать", "Erstellen", "Crear", "Crea", "Criar")}</button>")
            is Dialog.Reveal -> {
                val c = r?.player(d.charId) ?: return ""
                val two = (r.charsOf(App.myId).size > 1)
                modal("${tr("Reveal «${esc(categoryLabel(baseKey(d.key)))}»?", "Відкрити «${esc(categoryLabel(baseKey(d.key)))}»?", "Открыть «${esc(categoryLabel(baseKey(d.key)))}»?", "„${esc(categoryLabel(baseKey(d.key)))}“ aufdecken?", "¿Revelar «${esc(categoryLabel(baseKey(d.key)))}»?", "Scoprire «${esc(categoryLabel(baseKey(d.key)))}»?", "Revelar «${esc(categoryLabel(baseKey(d.key)))}»?")}", "<p>${esc((if (two) "${c.name}: " else "") + c.cardText(d.key))}</p>",
                    "<button class='text' data-a='close'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button><button class='primary' data-a='reveal-ok'>${tr("Reveal", "Відкрити", "Открыть", "Aufdecken", "Revelar", "Scopri", "Revelar")}</button>")
            }
            is Dialog.Vote -> {
                val p = r?.player(d.targetId) ?: return ""
                val two = (r.charsOf(App.myId).size > 1)
                modal("${tr("Vote against ${esc(p.name)}?", "Голосувати проти ${esc(p.name)}?", "Голосовать против ${esc(p.name)}?", "Gegen ${esc(p.name)} stimmen?", "¿Votar contra ${esc(p.name)}?", "Votare contro ${esc(p.name)}?", "Votar contra ${esc(p.name)}?")}",
                    "<p>${esc((if (two) "${tr("Both your characters will vote (except ${p.name} themselves).", "Проголосують обидва твої персонажі (крім самого ${p.name}).", "Проголосуют оба твоих персонажа (кроме самого ${p.name}).", "Beide deiner Figuren stimmen ab (außer ${p.name} selbst).", "Votarán tus dos personajes (salvo el propio ${p.name}).", "Voteranno entrambi i tuoi personaggi (tranne ${p.name} stesso).", "Seus dois personagens vão votar (exceto o próprio ${p.name}).")} " else "") + "${tr("You can change your vote until everyone has voted.", "Голос можна змінити, поки не проголосували всі.", "Голос можно изменить, пока не проголосовали все.", "Du kannst deine Stimme ändern, bis alle abgestimmt haben.", "Puedes cambiar el voto hasta que todos hayan votado.", "Puoi cambiare il voto finché non hanno votato tutti.", "Dá para mudar o voto até todos votarem.")}")}</p>",
                    "<button class='text' data-a='close'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button><button class='primary' data-a='vote-ok'>${tr("Vote", "Голосувати", "Голосовать", "Abstimmen", "Votar", "Vota", "Votar")}</button>")
            }
            is Dialog.Special -> special(d, r ?: return "")
            is Dialog.Dossier -> dossier(r?.player(d.playerId) ?: return "", r)
            is Dialog.World -> {
                val g = r?.game ?: return ""
                val inner = if (d.which == "c") wideCard("catastrophe", "${tr("Catastrophe", "Катастрофа", "Катастрофа", "Katastrophe", "Catástrofe", "Catastrofe", "Catástrofe")}", g.catastropheTitle, "<p>${esc(g.catastropheDescription)}</p>")
                else bunkerBoard(g, owners(r), all = false)
                "<div class='overlay' data-a='close-bg'><div class='world-pop' data-a='close'>$inner</div></div>"
            }
            Dialog.Exit -> {
                val isHost = r?.host == App.myId
                modal("${tr("Leave the game?", "Вийти з гри?", "Выйти из игры?", "Spiel verlassen?", "¿Salir de la partida?", "Uscire dalla partita?", "Sair do jogo?")}", "<p>${if (isHost) "${tr("You created the room — the game will stop without you. You can come back with the same code.", "Ти творець кімнати — без тебе гра зупиниться. Повернутися можна за тим самим кодом.", "Ты создатель комнаты — без тебя игра остановится. Вернуться можно по тому же коду.", "Du hast den Raum erstellt — ohne dich stoppt das Spiel. Mit demselben Code kannst du zurückkommen.", "Eres el creador de la sala: sin ti la partida se detiene. Puedes volver con el mismo código.", "Hai creato la stanza: senza di te la partita si ferma. Puoi tornare con lo stesso codice.", "Você criou a sala — sem você o jogo para. Dá para voltar com o mesmo código.")}" else "${tr("You can come back with the same room code.", "Повернутися можна за тим самим кодом кімнати.", "Вернуться можно по тому же коду комнаты.", "Mit demselben Raumcode kannst du zurückkommen.", "Puedes volver con el mismo código de sala.", "Puoi tornare con lo stesso codice stanza.", "Dá para voltar com o mesmo código da sala.")}"}</p>",
                    "<button class='text' data-a='close'>${tr("Stay", "Залишитися", "Остаться", "Bleiben", "Quedarse", "Resta", "Ficar")}</button>" + (if (isHost) "<button class='text bad' data-a='close-room'>${tr("Close the room", "Закрити кімнату", "Закрыть комнату", "Raum schließen", "Cerrar la sala", "Chiudi la stanza", "Fechar a sala")}</button>" else "") +
                        "<button class='text' data-a='leave'>${tr("Leave", "Вийти", "Выйти", "Verlassen", "Salir", "Esci", "Sair")}</button>")
            }
            Dialog.Settings -> settings()
            Dialog.CloseRoom -> modal("${tr("Close the room?", "Закрити кімнату?", "Закрыть комнату?", "Raum schließen?", "¿Cerrar la sala?", "Chiudere la stanza?", "Fechar a sala?")}", "<p>${tr("The room will be deleted for all players. This can't be undone.", "Кімнату буде видалено для всіх гравців. Це не можна скасувати.", "Комната будет удалена для всех игроков. Это нельзя отменить.", "Der Raum wird für alle Spieler gelöscht. Das lässt sich nicht rückgängig machen.", "La sala se borrará para todos los jugadores. No se puede deshacer.", "La stanza verrà eliminata per tutti i giocatori. Non si può annullare.", "A sala será apagada para todos os jogadores. Isso não pode ser desfeito.")}</p>",
                "<button class='text' data-a='close'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button><button class='text bad' data-a='close-room-ok'>${tr("Close", "Закрити", "Закрыть", "Schließen", "Cerrar", "Chiudi", "Fechar")}</button>")
        }
    }

    private fun settings(): String {
        val nav = window.navigator.asDynamic()
        val body = buildString {
            append("<h4 class='set-sec'>${tr("Language", "Мова", "Язык", "Sprache", "Idioma", "Lingua", "Idioma")}" + (if (I18n.lang != Lang.EN) " · Language" else "") + "</h4><div class='lang-list'>")
            val sys = Lang.system(App.browserLang)
            (listOf("" to "${tr("System language (${sys.native})", "Як у системі (${sys.native})", "Как в системе (${sys.native})", "Systemsprache (${sys.native})", "Idioma del sistema (${sys.native})", "Lingua del sistema (${sys.native})", "Idioma do sistema (${sys.native})")}") + Lang.entries.map { it.code to it.native }).forEach { (code, label) ->
                append("<button class='lang${if (App.langCode == code) " on" else ""}' data-a='set-lang:$code'>${esc(label)}</button>")
            }
            append("</div>")
            append("<h4 class='set-sec'>${tr("Sound and vibration", "Звук і вібрація", "Звук и вибрация", "Ton und Vibration", "Sonido y vibración", "Suono e vibrazione", "Som e vibração")}</h4>")
            append(toggle("${tr("Sound", "Звук", "Звук", "Ton", "Sonido", "Suono", "Som")}", "${tr("Signals for your turn, votes, exiles and the end of the timer", "Сигнали на твій хід, голосування, вигнання й кінець таймера", "Сигналы на твой ход, голосование, изгнание и конец таймера", "Signale für deinen Zug, Abstimmungen, Verbannungen und das Ende des Timers", "Avisos de tu turno, votaciones, destierros y fin del temporizador", "Segnali per il tuo turno, le votazioni, gli esili e la fine del timer", "Sinais para sua vez, votações, exílios e fim do cronômetro")}", App.soundOn, "sound"))
            if (App.canVibrate) append(toggle("${tr("Vibration", "Вібрація", "Вибрация", "Vibration", "Vibración", "Vibrazione", "Vibração")}", "${tr("The same events — a short phone vibration", "Ті самі події — коротка вібрація телефона", "Те же события — короткая вибрация телефона", "Dieselben Ereignisse — kurzes Vibrieren des Handys", "Los mismos eventos: una vibración corta del móvil", "Gli stessi eventi: una breve vibrazione del telefono", "Os mesmos eventos — uma vibração curta do celular")}", App.vibrateOn, "set-vibrate"))
            append("<h4 class='set-sec'>${tr("Screen", "Екран", "Экран", "Bildschirm", "Pantalla", "Schermo", "Tela")}</h4>")
            if (nav.wakeLock != null) append(toggle("${tr("Keep the screen on", "Не гасити екран", "Не гасить экран", "Bildschirm anlassen", "Mantener la pantalla encendida", "Tieni lo schermo acceso", "Manter a tela ligada")}", "${tr("While you're in a room or a game, the screen stays on", "Поки ти в кімнаті чи в грі, екран не вимикається", "Пока ты в комнате или в игре, экран не выключается", "Solange du in einem Raum oder Spiel bist, bleibt der Bildschirm an", "Mientras estés en una sala o partida, la pantalla no se apaga", "Finché sei in una stanza o in partita, lo schermo resta acceso", "Enquanto você estiver numa sala ou jogo, a tela não desliga")}", App.keepAwake, "set-awake"))
            append(toggle("${tr("Classic game screen", "Класичний екран гри", "Классический экран игры", "Klassischer Spielbildschirm", "Pantalla de juego clásica", "Schermata di gioco classica", "Tela de jogo clássica")}", "${tr("The old look: all your cards and the players as big blocks one under another, cards are revealed with a button. Off — a compact screen with a carousel", "Старий вигляд: усі твої картки й гравці великими блоками один під одним, картка відкривається кнопкою. Вимкнено — компактний екран з каруселлю", "Старый вид: все твои карты и игроки большими блоками друг под другом, карта открывается кнопкой. Выключено — компактный экран с каруселью", "Das alte Aussehen: alle deine Karten und Spieler als große Blöcke untereinander, Karten werden per Knopf aufgedeckt. Aus — kompakter Bildschirm mit Karussell", "El aspecto antiguo: todas tus cartas y jugadores en bloques grandes uno debajo de otro, las cartas se revelan con un botón. Desactivado: pantalla compacta con carrusel", "L'aspetto vecchio: tutte le tue carte e i giocatori in grandi blocchi uno sotto l'altro, le carte si scoprono con un pulsante. Disattivato: schermata compatta con carosello", "O visual antigo: todas as suas cartas e jogadores em blocos grandes um embaixo do outro, as cartas são reveladas com um botão. Desligado — tela compacta com carrossel")}", App.classicLayout, "set-classic"))
            append("<b>${tr("Text size", "Розмір тексту", "Размер текста", "Textgröße", "Tamaño del texto", "Dimensione del testo", "Tamanho do texto")}</b><div class='scale-row'>")
            listOf("${tr("Normal", "Звичайний", "Обычный", "Normal", "Normal", "Normale", "Normal")}", "${tr("Larger", "Більший", "Больше", "Größer", "Mayor", "Più grande", "Maior")}", "${tr("Large", "Великий", "Крупный", "Groß", "Grande", "Grande", "Grande")}").zip(App.textScales).forEach { (label, k) ->
                append("<button class='scale${if (App.textScale == k) " on" else ""}' data-a='set-text:$k'>" +
                    "<span style='font-size:${(18 * k).asDynamic().toFixed(1)}px'>${tr("Aa", "Аа", "Аа", "Aa", "Aa", "Aa", "Aa")}</span><small>$label</small></button>")
            }
            append("</div>")
            append("<h4 class='set-sec'>${tr("Protection from accidental actions", "Захист від випадкових дій", "Защита от случайных действий", "Schutz vor versehentlichen Aktionen", "Protección contra acciones accidentales", "Protezione dalle azioni accidentali", "Proteção contra ações acidentais")}</h4>")
            append(toggle("${tr("Confirm revealing a card", "Підтверджувати відкриття картки", "Подтверждать открытие карты", "Aufdecken einer Karte bestätigen", "Confirmar al revelar una carta", "Conferma prima di scoprire una carta", "Confirmar ao revelar uma carta")}", "${tr("After a swipe up it will first ask «Reveal?»", "Після свайпу вгору спершу спитає «Відкрити?»", "После свайпа вверх сначала спросит «Открыть?»", "Nach dem Wischen nach oben wird zuerst „Aufdecken?“ gefragt", "Tras deslizar hacia arriba, primero preguntará «¿Revelar?»", "Dopo lo scorrimento in alto chiederà prima «Scoprire?»", "Depois de deslizar para cima, vai perguntar «Revelar?»")}", App.askReveal, "set-ask-reveal"))
            append(toggle("${tr("Confirm your vote", "Підтверджувати голос", "Подтверждать голос", "Stimme bestätigen", "Confirmar el voto", "Conferma il voto", "Confirmar o voto")}", "${tr("Before voting against a player it will ask «Vote?»", "Перед голосом проти гравця спитає «Голосувати?»", "Перед голосом против игрока спросит «Голосовать?»", "Vor einer Stimme gegen einen Spieler wird „Abstimmen?“ gefragt", "Antes de votar contra un jugador preguntará «¿Votar?»", "Prima di votare contro un giocatore chiederà «Votare?»", "Antes de votar contra um jogador vai perguntar «Votar?»")}", App.askVote, "set-ask-vote"))
            append("<h4 class='set-sec'>${tr("Feedback", "Відгук", "Отзыв", "Feedback", "Opinión", "Feedback", "Feedback")}</h4>")
            if (App.fbSent) {
                append("<p class='good'><b>${tr("Thanks! Your feedback has been sent.", "Дякуємо! Відгук надіслано.", "Спасибо! Отзыв отправлен.", "Danke! Dein Feedback wurde gesendet.", "¡Gracias! Tu opinión se ha enviado.", "Grazie! Il tuo feedback è stato inviato.", "Obrigado! Seu feedback foi enviado.")}</b></p>")
                append("<button class='text' data-a='fb-again'>${tr("Write more", "Написати ще", "Написать ещё", "Noch etwas schreiben", "Escribir más", "Scrivi ancora", "Escrever mais")}</button>")
            } else {
                append("<p class='hint small'>${tr("Found a bug or have an idea? Write to the developer. The app version and your device type are attached automatically.", "Знайшов помилку чи маєш ідею? Напиши розробнику. Версія гри й тип пристрою додадуться самі.", "Нашёл ошибку или есть идея? Напиши разработчику. Версия игры и тип устройства добавятся сами.", "Einen Fehler gefunden oder eine Idee? Schreib dem Entwickler. App-Version und Gerätetyp werden automatisch angehängt.", "¿Has encontrado un error o tienes una idea? Escribe al desarrollador. La versión y el tipo de dispositivo se añaden solos.", "Hai trovato un errore o hai un'idea? Scrivi allo sviluppatore. Versione e tipo di dispositivo si aggiungono da soli.", "Achou um erro ou tem uma ideia? Escreva para o desenvolvedor. A versão e o tipo de aparelho são enviados automaticamente.")}</p>")
                append("<label class='field'><span>${tr("Your feedback", "Твій відгук", "Твой отзыв", "Dein Feedback", "Tu opinión", "Il tuo feedback", "Seu feedback")}</span><textarea id='fb-text' rows='4' maxlength='${Feedback.MAX_TEXT}'>${esc(App.fbText)}</textarea></label>")
                append("<label class='field'><span>${tr("Contact for a reply (optional)", "Контакт для відповіді (необов'язково)", "Контакт для ответа (необязательно)", "Kontakt für eine Antwort (optional)", "Contacto para responder (opcional)", "Contatto per la risposta (facoltativo)", "Contato para resposta (opcional)")}</span><input id='fb-contact' maxlength='${Feedback.MAX_CONTACT}' value='${esc(App.fbContact).replace("'", "&#39;")}' placeholder='@telegram, e-mail'></label>")
                append("<button class='primary' data-a='fb-send'${if (App.fbText.isBlank() || App.busy) " disabled" else ""}>${tr("Send", "Надіслати", "Отправить", "Senden", "Enviar", "Invia", "Enviar")}</button>")
            }
            append("<h4 class='set-sec'>${tr("Server", "Сервер", "Сервер", "Server", "Servidor", "Server", "Servidor")}</h4>")
            append("<label class='field'><span>${tr("Server address (Firebase)", "Адреса сервера (Firebase)", "Адрес сервера (Firebase)", "Serveradresse (Firebase)", "Dirección del servidor (Firebase)", "Indirizzo del server (Firebase)", "Endereço do servidor (Firebase)")}</span><input id='server' value='${esc(App.server)}' placeholder='https://….firebaseio.com'></label>")
            append("<p class='hint small'>${tr("All players must enter the same address.", "Усі гравці мають вказати однакову адресу.", "Все игроки должны указать одинаковый адрес.", "Alle Spieler müssen dieselbe Adresse eingeben.", "Todos los jugadores deben poner la misma dirección.", "Tutti i giocatori devono inserire lo stesso indirizzo.", "Todos os jogadores devem informar o mesmo endereço.")}</p>")
            append(rules())
            append("<p class='version'>${tr("Web version ${WebBuild.VERSION_NAME}", "Веб-версія ${WebBuild.VERSION_NAME}", "Веб-версия ${WebBuild.VERSION_NAME}", "Webversion ${WebBuild.VERSION_NAME}", "Versión web ${WebBuild.VERSION_NAME}", "Versione web ${WebBuild.VERSION_NAME}", "Versão web ${WebBuild.VERSION_NAME}")}</p>")
        }
        return modal("${tr("Settings", "Налаштування", "Настройки", "Einstellungen", "Ajustes", "Impostazioni", "Configurações")}", body, "<button class='text orange' data-a='close'>${tr("Done", "Готово", "Готово", "Fertig", "Listo", "Fatto", "Pronto")}</button>")
    }

    private fun toggle(title: String, hint: String, on: Boolean, action: String) =
        "<div class='row toggle-row clickable' data-a='$action'><div class='grow'><b>$title</b><div class='hint small'>$hint</div></div><span class='switch${if (on) " on" else ""}'></span></div>"

    private fun special(d: Dialog.Special, r: Room): String {
        val g = r.game ?: return ""
        val me = r.player(d.charId) ?: return ""
        val own = Specials.card(me.special) ?: return ""
        val c = Specials.effective(own.id, g)
        val body = StringBuilder("<p>${esc(own.text)}</p>")
        var ready = false
        if (c == null) body.append("<p class='bad'>${tr("Nobody has played a card yet — nothing to repeat.", "Ще ніхто не зіграв картку — нема що повторювати.", "Ещё никто не сыграл карту — нечего повторять.", "Noch hat niemand eine Karte gespielt — nichts zu wiederholen.", "Nadie ha jugado aún una carta: no hay nada que repetir.", "Nessuno ha ancora giocato una carta: niente da ripetere.", "Ninguém jogou uma carta ainda — não há o que repetir.")}</p>")
        else {
            if (own.id == "same_again") body.append("<p class='purple small'>${tr("Will repeat: «${esc(c.title)}» — ${esc(c.text)}", "Повториться: «${esc(c.title)}» — ${esc(c.text)}", "Повторится: «${esc(c.title)}» — ${esc(c.text)}", "Wird wiederholt: „${esc(c.title)}“ — ${esc(c.text)}", "Se repetirá: «${esc(c.title)}» — ${esc(c.text)}", "Si ripeterà: «${esc(c.title)}» — ${esc(c.text)}", "Vai repetir: «${esc(c.title)}» — ${esc(c.text)}")}</p>")
            when (c.need) {
                Need.TARGET, Need.TARGET_KEEP, Need.TARGET_PART -> {
                    val ts = Specials.targets(c.id, me, r)
                    if (c.need == Need.TARGET_KEEP) {
                        body.append("<b>${tr("Which fact card do you keep?", "Яку картку фактів залишити собі?", "Какую карту фактов оставить себе?", "Welche Faktenkarte behältst du?", "¿Qué carta de hechos te quedas?", "Quale carta fatto tieni?", "Com qual carta de fato você fica?")}</b>")
                        d.drawn.forEachIndexed { i, f -> body.append(pick(Code.show(f), d.keep == i, "sp-keep:$i")) }
                        body.append("<b>${tr("Who gets the other one?", "Кому віддати іншу?", "Кому отдать другую?", "Wer bekommt die andere?", "¿A quién le das la otra?", "A chi dai l'altra?", "Para quem dar a outra?")}</b>")
                    } else body.append("<b>${tr("Choose a player:", "Обери гравця:", "Выбери игрока:", "Wähle einen Spieler:", "Elige a un jugador:", "Scegli un giocatore:", "Escolha um jogador:")}</b>")
                    if (ts.isEmpty()) body.append("<p class='hint'>${tr("There's nobody to choose right now.", "Зараз немає кого обрати.", "Сейчас некого выбрать.", "Gerade gibt es niemanden zur Auswahl.", "Ahora no hay a quién elegir.", "Al momento non c'è nessuno da scegliere.", "Agora não há ninguém para escolher.")}</p>")
                    ts.forEach { t ->
                        val cat = when (c.id) {
                            "elixir", "mistake", "swap_bio" -> "bio"; "pills", "expired_pills", "swap_health" -> "health"
                            "fake_diploma" -> "prof"; "need_more", "swap_bag_all" -> "bag"; "swap_fact" -> "fact"; else -> null
                        }
                        val extra = cat?.let { k -> t.openKeys(k).joinToString { t.cardText(it) }.ifEmpty { null }?.let { " — $it" } } ?: ""
                        body.append(pick(t.name + (if (!t.alive) " ${tr("(exiled)", "(вигнанець)", "(изгнанник)", "(verbannt)", "(desterrado)", "(esiliato)", "(exilado)")}" else "") + extra, d.target == t.id, "sp-target:${t.id}"))
                    }
                    if (c.need == Need.TARGET_PART) {
                        body.append("<b>${tr("What do you take?", "Що взяти?", "Что взять?", "Was nimmst du?", "¿Qué tomas?", "Cosa prendi?", "O que pegar?")}</b>").append(pick("${tr("Age", "Вік", "Возраст", "Alter", "Edad", "Età", "Idade")}", d.part == "age", "sp-part:age")).append(pick("${tr("Sex", "Стать", "Пол", "Geschlecht", "Sexo", "Sesso", "Sexo")}", d.part == "gender", "sp-part:gender"))
                    }
                    ready = d.target != null
                }
                Need.CATEGORY -> {
                    body.append("<b>${tr("Which card type does everyone reveal?", "Який тип карток відкривають усі?", "Какой тип карт открывают все?", "Welchen Kartentyp decken alle auf?", "¿Qué tipo de carta revelan todos?", "Quale tipo di carta scoprono tutti?", "Que tipo de carta todos revelam?")}</b>")
                    CATEGORIES.filter { (k, _) -> r.players.any { k in it.cards } }.forEach { (k, l) -> body.append(pick(l, d.cat == k, "sp-cat:$k")) }
                    ready = d.cat != null
                }
                Need.BUNKER -> {
                    body.append("<b>${tr("Choose a revealed shelter card:", "Обери відкриту картку укриття:", "Выбери открытую карту убежища:", "Wähle eine aufgedeckte Schutzraumkarte:", "Elige una carta de refugio revelada:", "Scegli una carta rifugio scoperta:", "Escolha uma carta de abrigo revelada:")}</b>")
                    val list = Specials.openBunker(g).filter { c.id != "first_found" || it.first !in g.bunkerOwner }
                    if (list.isEmpty()) body.append("<p class='hint'>${tr("No revealed shelter cards.", "Немає відкритих карток укриття.", "Нет открытых карт убежища.", "Keine aufgedeckten Schutzraumkarten.", "No hay cartas de refugio reveladas.", "Nessuna carta rifugio scoperta.", "Nenhuma carta de abrigo revelada.")}</p>")
                    list.forEach { (k, t) -> body.append(pick(Code.show(t), d.bunker == k, "sp-bunker:$k")) }
                    ready = d.bunker != null
                }
                Need.NONE -> { body.append("<b>${tr("Play it now?", "Зіграти зараз?", "Сыграть сейчас?", "Jetzt spielen?", "¿Jugarla ahora?", "Giocarla ora?", "Jogar agora?")}</b>"); ready = true }
            }
        }
        return modal("🃏 ${esc(own.title)}", body.toString(),
            "<button class='text' data-a='close'>${tr("Cancel", "Скасувати", "Отмена", "Abbrechen", "Cancelar", "Annulla", "Cancelar")}</button><button class='primary' data-a='sp-ok'${if (ready && !App.busy) "" else " disabled"}>${tr("Play", "Зіграти", "Сыграть", "Spielen", "Jugar", "Gioca", "Jogar")}</button>")
    }

    private fun banner(): String {
        val p = App.exiled ?: return ""
        return "<div class='exile' data-a='banner'><div class='center'><div class='exile-icon'>☢</div>${avatar(p, 160, all = true)}" +
            "<h2>${esc(p.name)}</h2><div class='exile-title'>${tr("EXILED", "ВИГНАНЕЦЬ", "ИЗГНАННИК", "VERBANNT", "DESTERRADO", "ESILIATO", "EXILADO")}</div><p class='hint'>${tr("stays on the surface", "залишається на поверхні", "остаётся на поверхности", "bleibt an der Oberfläche", "se queda en la superficie", "resta in superficie", "fica na superfície")}</p></div></div>"
    }

    private fun errorBox(): String = App.error?.let {
        "<div class='overlay' data-a='err'><div class='modal'><p>${multi(it)}</p><div class='modal-buttons'><button class='text orange' data-a='err'>OK</button></div></div></div>"
    } ?: ""

    private fun dis() = if (App.busy) " disabled" else ""
    private fun isIos() = js("/iPad|iPhone|iPod/.test(navigator.userAgent)") as Boolean
    private fun isStandalone() = js("window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true") as Boolean

    /** Не давати iPhone гасити екран під час гри. */
    private fun keepAwake() {
        val inRoom = App.room != null && App.keepAwake
        val nav = window.navigator.asDynamic()
        if (inRoom && wakeLock == null && nav.wakeLock != null && document.asDynamic().visibilityState == "visible") {
            wakeLock = 1
            nav.wakeLock.request("screen").then({ l: dynamic -> wakeLock = l; l.addEventListener("release", { wakeLock = null }) }, { _: dynamic -> wakeLock = null })
        }
        if (!inRoom && wakeLock != null && wakeLock != 1) { wakeLock.release(); wakeLock = null }
    }

    // ---------------- Натискання ----------------
    fun handle(action: String) {
        WebSound.unlock()
        val parts = action.split(":")
        val d = App.dialog
        when (parts[0]) {
            "close" -> App.dialog = null
            "err" -> App.error = null
            "banner" -> App.exiled = null
            "rules" -> App.rulesOpen = !App.rulesOpen
            "look" -> App.dialog = Dialog.EditLook(App.look)
            "skin", "hair", "shirt", "face" -> (d as? Dialog.EditLook)?.let {
                val i = parts[1].toInt()
                it.look = when (parts[0]) { "skin" -> it.look.copy(skin = i); "hair" -> it.look.copy(hair = i); "shirt" -> it.look.copy(shirt = i); else -> it.look.copy(face = i) }
            }
            "look-random" -> (d as? Dialog.EditLook)?.let { it.look = Look.random() }
            "look-ok" -> (d as? Dialog.EditLook)?.let { App.dialog = null; App.updateLook(it.look) }
            "create-open" -> App.dialog = Dialog.Create()
            "opt-phobia" -> (d as? Dialog.Create)?.let { it.phobias = !it.phobias }
            "opt-special" -> (d as? Dialog.Create)?.let { it.specials = !it.specials }
            "create-ok" -> (d as? Dialog.Create)?.let { App.dialog = null; App.create(it.phobias, it.specials) }
            "join" -> App.join()
            "invite" -> App.invite()
            "start" -> App.startGame()
            "leave" -> App.leave()
            "close-room" -> App.dialog = Dialog.CloseRoom
            "close-room-ok" -> { App.dialog = null; App.closeRoom() }
            "exit" -> App.dialog = Dialog.Exit
            "sound" -> App.toggleSound()
            "settings" -> App.dialog = Dialog.Settings
            "set-vibrate" -> App.toggleVibrate()
            "set-awake" -> App.toggleKeepAwake()
            "set-classic" -> { App.toggleClassicLayout(); last = "" }
            "set-text" -> App.updateTextScale(parts[1].toDouble())
            "set-lang" -> App.updateLang(parts.getOrElse(1) { "" })
            "fb-send" -> App.sendFeedback()
            "fb-again" -> App.fbSent = false
            "set-ask-reveal" -> App.toggleAskReveal()
            "set-ask-vote" -> App.toggleAskVote()
            "reveal" -> App.dialog = Dialog.Reveal(parts[1], parts[2])
            "reveal-now" -> if (App.askReveal) App.dialog = Dialog.Reveal(parts[1], parts[2]) else App.reveal(parts[1], parts[2])
            "hand-open" -> { handOpen = true; handAuto = false; handChar = parts[1] }
            "hand-close" -> { handOpen = false; handAuto = false }
            "hand-char" -> handChar = parts[1]
            "hand-page" -> parts[2].toInt().let { handPage[parts[1]] = it; handScrollTo[parts[1]] = it }
            "dossier" -> App.dialog = Dialog.Dossier(parts[1])
            "world" -> App.dialog = Dialog.World(parts[1])
            "reveal-ok" -> (d as? Dialog.Reveal)?.let { App.dialog = null; App.reveal(it.charId, it.key) }
            "vote" -> if (App.askVote) App.dialog = Dialog.Vote(parts[1]) else App.vote(parts[1])
            "vote-ok" -> (d as? Dialog.Vote)?.let { App.dialog = null; App.vote(it.targetId) }
            "special" -> App.room?.let { App.dialog = Dialog.Special(parts[1], Specials.drawFacts(it)) }
            "sp-target" -> (d as? Dialog.Special)?.target = parts[1]
            "sp-cat" -> (d as? Dialog.Special)?.cat = parts[1]
            "sp-bunker" -> (d as? Dialog.Special)?.bunker = parts[1]
            "sp-keep" -> (d as? Dialog.Special)?.keep = parts[1].toInt()
            "sp-part" -> (d as? Dialog.Special)?.part = parts[1]
            "sp-ok" -> (d as? Dialog.Special)?.let { App.dialog = null; App.playSpecial(it.charId, SpecialArgs(it.target, it.cat, it.bunker, it.keep, it.part, it.drawn)) }
            "ready" -> App.ready()
            "skip" -> App.skip()
            "timer" -> App.startTimer(parts[1].toInt(), parts[2])
            "timer-stop" -> App.stopTimer()
            "newgame" -> App.newGameSameRoom()
            "toggle" -> openState[parts[1]] = !(openState[parts[1]] ?: (App.room?.game?.round == 1))
        }
        render()
    }

    fun install() {
        installSwipe()
        document.addEventListener("click", { e ->
            if (swallowClick) { swallowClick = false; return@addEventListener }
            val el = (e.target as? Element)?.closest("[data-a]") ?: return@addEventListener
            if ((el as? HTMLElement)?.hasAttribute("disabled") == true) return@addEventListener
            val a = el.getAttribute("data-a")!!
            // тло вікна закриває його лише при натисканні саме на тло
            if (a == "close-bg") { if (e.target == el) handle("close"); return@addEventListener }
            handle(a)
        })
        document.addEventListener("input", { e ->
            (e.target as? org.w3c.dom.HTMLTextAreaElement)?.takeIf { it.id == "fb-text" }?.let { App.fbText = it.value.take(Feedback.MAX_TEXT); render(); return@addEventListener }
            val el = e.target as? HTMLInputElement ?: return@addEventListener
            when (el.id) {
                "name" -> App.updateName(el.value)
                "code" -> App.joinCode = el.value.filter { it.isDigit() }
                "server" -> App.updateServer(el.value)
                "fb-contact" -> App.fbContact = el.value.take(Feedback.MAX_CONTACT)
            }
        })
        document.addEventListener("keydown", { e ->
            if (e.asDynamic().key == "Enter" && (e.target as? HTMLInputElement)?.id == "code") handle("join")
            if (e.asDynamic().key == "Escape") { if (App.dialog != null) handle("close") else if (handOpen) handle("hand-close") }
        })
        document.addEventListener("visibilitychange", { wakeLock = null; render() })
        // запам'ятати, які розділи відкриті
        document.addEventListener("toggle", { e ->
            val el = e.target as? HTMLElement ?: return@addEventListener
            if (el.tagName.equals("details", true) && el.id.isNotEmpty()) openState[el.id] = el.hasAttribute("open")
        }, js("({capture: true})"))
        window.setInterval({ tickTimer() }, 250)
    }
}

fun main() {
    View.install()
    App.start()
}
