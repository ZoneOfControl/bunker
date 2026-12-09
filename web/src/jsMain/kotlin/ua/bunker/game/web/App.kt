package ua.bunker.game.web

import ua.bunker.game.*
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ua.bunker.game.Logic
import ua.bunker.game.Look
import ua.bunker.game.Player
import ua.bunker.game.Room
import ua.bunker.game.RoomNames
import ua.bunker.game.Sound
import ua.bunker.game.SpecialArgs
import ua.bunker.game.Specials
import ua.bunker.game.parseJsonObject
import ua.bunker.game.parseRoom
import kotlin.js.Date
import kotlin.random.Random

/** Відкрите вікно поверх екрана. */
sealed class Dialog {
    class EditLook(var look: Look) : Dialog()
    class Create(var phobias: Boolean = true, var specials: Boolean = true) : Dialog()
    class Reveal(val charId: String, val key: String) : Dialog()
    class Vote(val targetId: String) : Dialog()
    class Special(val charId: String, val drawn: List<String>) : Dialog() {
        var target: String? = null; var cat: String? = null; var bunker: String? = null; var keep = 0; var part = "age"
    }
    class Dossier(val playerId: String) : Dialog()
    class World(val which: String) : Dialog()
    object Exit : Dialog()
    object CloseRoom : Dialog()
    object Settings : Dialog()
}

/**
 * Стан і дії веб-версії. Повторює GameViewModel з Android/Mac,
 * а самі правила бере зі спільного модуля (Logic, Specials).
 */
object App {
    private val scope = MainScope()
    private val store = window.localStorage
    private fun load(k: String): String? = store.getItem("bunker.$k")
    private fun save(k: String, v: String?) { if (v == null) store.removeItem("bunker.$k") else store.setItem("bunker.$k", v) }
    fun now(): Long = Date.now().toLong()

    val myId: String = load("id") ?: (1..12).map { "abcdefghijklmnopqrstuvwxyz0123456789"[Random.nextInt(36)] }.joinToString("").also { save("id", it) }
    var name = load("name") ?: ""
    var look = load("look")?.let { Look.decode(it) } ?: Look.random().also { save("look", it.encode()) }
    var server = load("server") ?: WebBuild.DEFAULT_SERVER
    val serverBaked = WebBuild.DEFAULT_SERVER.isNotBlank()
    var joinCode = ""
    var rulesOpen = false

    var code: String? = null
    var room: Room? = null
    private var raw: String? = null
    var error: String? = null
    var busy = false
    var offline = false
    /** Щойно відновився зв'язок — коротко показуємо «Зв'язок відновлено». */
    var reconnected = false

    // ---------- хто на зв'язку ----------
    private val presence = Presence()
    private var lastBeat = 0L
    private var awayNow: Set<String> = emptySet()
    /** Пристрій власника персонажа [p] давно не виходив на зв'язок. */
    fun isAway(p: Player): Boolean = p.owner in awayNow
    var soundOn = load("sound") != "off"

    /** Мова гри: "" — як у браузері (якщо такої мови в грі немає — українська). */
    var langCode = load(I18n.PREF_KEY) ?: ""
    val browserLang: String get() = (window.navigator.language as String?) ?: ""
    fun applyLang() {
        I18n.lang = Lang.resolve(langCode, browserLang)
        document.documentElement?.setAttribute("lang", I18n.lang.code)
        document.title = appName
    }
    fun updateLang(code: String) { langCode = code; save(I18n.PREF_KEY, code.ifEmpty { null }); applyLang(); changed() }
    var exiled: Player? = null
    var dialog: Dialog? = null

    private var poll: Job? = null
    private var lastAdvanceKey: String? = null
    private var seen: List<Any?>? = null
    private var timerKey: String? = null

    private fun repo() = WebRepo(server)
    fun changed() = View.render()

    fun start() {
        applyLang()
        // кімната з посилання ?room=12345 або остання відкрита
        val fromUrl = js("new URLSearchParams(window.location.search).get('room')") as String?
        fromUrl?.let { joinCode = it }
        val saved = load("room")
        if (saved != null && server.isNotBlank() && fromUrl == null) { code = saved; startPolling() }
        applyTextScale()
        changed()
    }

    // ---------- введення ----------
    fun updateName(v: String) { name = v.take(20); save("name", name) }
    fun updateServer(v: String) { server = v.trim(); save("server", server) }
    fun updateLook(l: Look) {
        look = l; save("look", l.encode())
        val c = code ?: return
        launchBusy { repo().patchRoom(c, mapOf("players/$myId/look" to l.encode())) }
    }
    // ---------- відгук ----------
    var fbText = ""
    var fbContact = ""
    var fbSent = false
    fun sendFeedback() {
        if (fbText.isBlank()) return
        if (server.isBlank()) { error = "${tr("Enter the server (Firebase) address in settings", "Вкажи адресу сервера (Firebase) у налаштуваннях", "Укажи адрес сервера (Firebase) в настройках", "Gib die Serveradresse (Firebase) in den Einstellungen ein", "Indica la dirección del servidor (Firebase) en los ajustes", "Inserisci l'indirizzo del server (Firebase) nelle impostazioni", "Informe o endereço do servidor (Firebase) nas configurações")}"; changed(); return }
        launchBusy {
            repo().postFeedback(Feedback.entry(fbText, fbContact, name, WebBuild.VERSION_NAME, "web", I18n.lang.code))
            fbSent = true; fbText = ""; fbContact = ""
        }
    }

    fun toggleSound() { soundOn = !soundOn; save("sound", if (soundOn) null else "off"); changed() }

    // ---------- налаштування ----------
    val canVibrate = js("typeof navigator.vibrate === 'function'") as Boolean
    var vibrateOn = load("vibrate") != "off"
    fun toggleVibrate() { vibrateOn = !vibrateOn; save("vibrate", if (vibrateOn) null else "off"); if (vibrateOn) vibrate(Sound.TURN) }
    var keepAwake = load("awake") != "off"
    fun toggleKeepAwake() { keepAwake = !keepAwake; save("awake", if (keepAwake) null else "off") }
    val textScales = listOf(1.0, 1.15, 1.3)
    var textScale = load("textScale")?.toDoubleOrNull()?.takeIf { it in textScales } ?: 1.0
    fun updateTextScale(v: Double) { textScale = v; save("textScale", if (v == 1.0) null else v.toString()); applyTextScale() }
    fun applyTextScale() { document.documentElement.asDynamic().style.setProperty("--fs", textScale.toString()) }
    /** Класичний (старий, до 1.15) вигляд ігрового екрана. */
    var classicLayout = load("classic") == "on"
    fun toggleClassicLayout() { classicLayout = !classicLayout; save("classic", if (classicLayout) "on" else null) }
    var askReveal = load("askReveal") == "on"
    fun toggleAskReveal() { askReveal = !askReveal; save("askReveal", if (askReveal) "on" else null) }
    var askVote = load("askVote") != "off"
    fun toggleAskVote() { askVote = !askVote; save("askVote", if (askVote) null else "off") }

    private fun vibrate(s: Sound) {
        if (!canVibrate) return
        val pattern = when (s) {
            Sound.TURN -> arrayOf(70, 90, 70)
            Sound.VOTE -> arrayOf(150)
            Sound.EXILE -> arrayOf(250, 120, 250)
            Sound.TIMER -> arrayOf(90, 90, 90, 90, 220)
            Sound.CARD -> return
        }
        runCatching { window.navigator.asDynamic().vibrate(pattern) }
    }
    fun sound(s: Sound) {
        if (soundOn) runCatching { WebSound.play(s) }
        if (vibrateOn) vibrate(s)
    }

    private fun checkInput(): Boolean {
        if (name.isBlank()) { error = "${tr("Enter your name", "Введи своє ім'я", "Введи своё имя", "Gib deinen Namen ein", "Escribe tu nombre", "Inserisci il tuo nome", "Digite seu nome")}"; changed(); return false }
        if (server.isBlank()) { error = "${tr("Enter the server address in settings", "Вкажи адресу сервера в налаштуваннях", "Укажи адрес сервера в настройках", "Gib die Serveradresse in den Einstellungen ein", "Indica la dirección del servidor en los ajustes", "Inserisci l'indirizzo del server nelle impostazioni", "Informe o endereço do servidor nas configurações")}"; dialog = Dialog.Settings; changed(); return false }
        return true
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true; changed()
            try { block() } catch (e: Throwable) { error = e.message ?: "${tr("No connection to the server", "Немає з'єднання з сервером", "Нет соединения с сервером", "Keine Verbindung zum Server", "No hay conexión con el servidor", "Nessuna connessione al server", "Sem conexão com o servidor")}" }
            finally { busy = false; changed() }
        }
    }

    private fun me(joined: Long = now()) = mapOf("name" to name.trim(), "joined" to joined, "alive" to true, "look" to look.encode())

    // ---------- кімнати ----------
    fun create(phobias: Boolean, specials: Boolean) {
        if (!checkInput()) return
        launchBusy {
            val r = repo()
            var c: String
            do { c = Random.nextInt(10000, 100000).toString() } while (r.getRaw(c) != null)
            r.putRoom(c, mapOf(
                "host" to myId, "name" to RoomNames.random(),
                "opts" to mapOf("phobia" to phobias, "special" to specials),
                "status" to "lobby", "created" to now(), "players" to mapOf(myId to me()),
            ))
            enter(c)
        }
    }

    fun join() {
        if (!checkInput()) return
        val c = joinCode.trim()
        if (c.isEmpty()) { error = "${tr("Enter the room code", "Введи код кімнати", "Введи код комнаты", "Gib den Raumcode ein", "Escribe el código de la sala", "Inserisci il codice della stanza", "Digite o código da sala")}"; changed(); return }
        launchBusy {
            val r = repo()
            val existing = r.getRoom(c) ?: throw Exception("${tr("Room $c not found", "Кімнату $c не знайдено", "Комната $c не найдена", "Raum $c nicht gefunden", "No se encontró la sala $c", "Stanza $c non trovata", "Sala $c não encontrada")}")
            when {
                existing.player(myId) != null -> r.patchRoom(c, mapOf("players/$myId/name" to name.trim(), "players/$myId/look" to look.encode()))
                existing.status != "lobby" -> throw Exception("${tr("The game in this room has already started", "Гра в цій кімнаті вже почалась", "Игра в этой комнате уже началась", "Das Spiel in diesem Raum hat schon begonnen", "La partida en esta sala ya ha empezado", "La partita in questa stanza è già iniziata", "O jogo nesta sala já começou")}")
                existing.players.size >= 16 -> throw Exception("${tr("The room is full (max 16)", "Кімната заповнена (макс. 16)", "Комната заполнена (макс. 16)", "Der Raum ist voll (max. 16)", "La sala está llena (máx. 16)", "La stanza è piena (max 16)", "A sala está cheia (máx. 16)")}")
                else -> r.patchRoom(c, mapOf("players/$myId" to me()))
            }
            enter(c)
        }
    }

    private suspend fun enter(c: String) {
        code = c; save("room", c); seen = null
        refresh(c)
        startPolling()
    }

    fun leave() {
        val c = code; val rm = room
        stopPolling()
        code = null; room = null; raw = null; dialog = null
        save("room", null)
        changed()
        if (c != null && rm != null && rm.status == "lobby") scope.launch {
            try {
                val others = rm.players.filter { it.id != myId }
                if (others.isEmpty()) repo().deleteRoom(c)
                else {
                    val patch = mutableMapOf<String, Any?>("players/$myId" to null, "seen/$myId" to null)
                    if (rm.host == myId) patch["host"] = others.first().id
                    repo().patchRoom(c, patch)
                }
            } catch (_: Throwable) { }
        }
    }

    fun closeRoom() {
        val c = code ?: return
        if (room?.host != myId) return
        launchBusy {
            stopPolling()
            try { repo().deleteRoom(c) } catch (e: Throwable) { startPolling(); throw e }
            code = null; room = null; raw = null; save("room", null)
        }
    }

    // ---------- опитування сервера ----------
    private fun stopPolling() { poll?.cancel(); poll = null; presence.reset(); lastBeat = 0L; awayNow = emptySet(); offline = false; reconnected = false }

    private suspend fun refresh(c: String): Room? {
        val text = repo().getRaw(c)
        if (offline) {
            offline = false
            reconnected = true
            scope.launch { delay(3000); reconnected = false; changed() }
            changed()
        }
        if (text == null) {
            error = "${tr("The room was closed", "Кімнату закрито", "Комната закрыта", "Der Raum wurde geschlossen", "La sala se ha cerrado", "La stanza è stata chiusa", "A sala foi fechada")}"; code = null; room = null; raw = null; save("room", null); stopPolling(); changed()
            return null
        }
        if (text != raw) {
            raw = text
            room = parseRoom(c, parseJsonObject(text))
            // вікна відкриття/голосування з минулої фази закриваються самі
            val ph = room?.game?.phase
            when (dialog) {
                is Dialog.Vote -> if (ph != "vote") dialog = null
                is Dialog.Reveal -> if (ph != "reveal") dialog = null
                else -> Unit
            }
            events()
            changed()
        }
        return room
    }

    private fun startPolling() {
        stopPolling()
        poll = scope.launch {
            while (isActive) {
                val c = code ?: break
                try {
                    var r = refresh(c) ?: break
                    val t = now()
                    presence.observe(r.seen, t)
                    val away = r.humans.filter { it.id != myId && presence.isAway(it.id, t) }.map { it.id }.toSet()
                    if (away != awayNow) { awayNow = away; changed() }
                    if (t - lastBeat >= Presence.BEAT_MS) {
                        repo().patchRoom(c, mapOf("seen/$myId" to Presence.SERVER_TIME))
                        lastBeat = t
                    }
                    // Ведучий давно без зв'язку — підхоплюємо гру, щоб вона не зависла
                    if (presence.shouldTakeHost(r, myId, t)) {
                        repo().patchRoom(c, mapOf("host" to myId))
                        r = refresh(c) ?: break
                    }
                    if (r.host == myId) hostTick(r, false)
                } catch (e: Throwable) {
                    if (!offline) { offline = true; changed() }
                }
                delay(1200)
            }
        }
    }

    /** Пристрій ведучого просуває гру, коли всі зробили хід. */
    private suspend fun hostTick(r: Room, force: Boolean) {
        val patch = Logic.advance(r, force) ?: return
        val g = r.game
        val key = "${g?.round}/${g?.phase}/${g?.revote}/${g?.votes?.size}/${g?.voteNo}/${r.status}"
        if (!force && key == lastAdvanceKey) return
        repo().patchRoom(r.code, patch)
        lastAdvanceKey = key
        refresh(r.code)
    }

    private fun act(patch: () -> Map<String, Any?>?) {
        val c = code ?: return
        WebSound.unlock()
        launchBusy {
            val p = patch() ?: return@launchBusy
            repo().patchRoom(c, p)
            refresh(c)?.let { if (it.host == myId) hostTick(it, false) }
        }
    }

    // ---------- дії в грі ----------
    fun startGame() = act {
        val r = room ?: return@act null
        if (r.humans.size < Logic.MIN_PLAYERS) { error = "${tr("At least ${Logic.MIN_PLAYERS} players are needed", "Потрібно щонайменше ${Logic.MIN_PLAYERS} гравці", "Нужно минимум ${Logic.MIN_PLAYERS} игрока", "Es werden mindestens ${Logic.MIN_PLAYERS} Spieler gebraucht", "Se necesitan al menos ${Logic.MIN_PLAYERS} jugadores", "Servono almeno ${Logic.MIN_PLAYERS} giocatori", "São necessários pelo menos ${Logic.MIN_PLAYERS} jogadores")}"; return@act null }
        Logic.startGame(r)
    }

    fun reveal(charId: String, key: String) = act {
        val r = room ?: return@act null
        val g = r.game ?: return@act null
        val p = r.player(charId)?.takeIf { it.owner == myId } ?: return@act null
        if (g.phase != "reveal" || key !in Logic.allowedToReveal(p, g)) return@act null
        mapOf("players/$charId/revealed/$key" to true, "players/$charId/revealedRound" to g.round)
    }

    fun ready() = act { mapOf("game/ready/$myId" to true) }

    fun vote(target: String) = act {
        val r = room ?: return@act null
        val g = r.game ?: return@act null
        if (g.phase != "vote" || target !in g.candidates) return@act null
        r.charsOf(myId).filter { it.id != target }.associate { "game/votes/${it.id}" to target }.ifEmpty { null }
    }

    fun skip() { val r = room ?: return; if (r.host != myId) return; launchBusy { hostTick(r, true) } }

    fun playSpecial(charId: String, args: SpecialArgs) = act {
        val r = room ?: return@act null
        if (r.player(charId)?.owner != myId) return@act null
        val res = Specials.play(r, charId, args)
        if (res.error != null) error = res.error
        res.patch
    }

    fun startTimer(secs: Int, label: String) = act { mapOf("game/timer" to mapOf("at" to now(), "secs" to secs, "label" to label)) }
    fun stopTimer() = act { mapOf("game/timer" to null) }

    fun newGameSameRoom() = act {
        val r = room ?: return@act null
        if (r.host != myId) return@act null
        val p = mutableMapOf<String, Any?>("status" to "lobby", "game" to null)
        r.players.filter { !it.isHuman }.forEach { p["players/${it.id}"] = null }
        r.humans.forEach {
            p["players/${it.id}/cards"] = null
            p["players/${it.id}/revealed"] = null
            p["players/${it.id}/revealedRound"] = 0
            p["players/${it.id}/alive"] = true
        }
        p
    }

    // ---------- звуки й банер на події (як GameEvents у застосунку) ----------
    private fun events() {
        val r = room ?: return
        val g = r.game ?: return
        val mine = r.charsOf(myId)
        val myTurn = g.phase == "reveal" && mine.any { Logic.mustReveal(it, g) }
        val nowState = listOf(g.round, g.phase, g.revote, myTurn, g.log.size, g.lastOut)
        val prev = seen
        seen = nowState
        // таймер: сигнал у кінці
        val tk = "${g.timerAt}/${g.timerSecs}"
        if (tk != timerKey) {
            timerKey = tk
            val wait = g.timerAt + g.timerSecs * 1000L - now()
            if (g.timerSecs > 0 && wait > 0) window.setTimeout({ if (timerKey == tk) sound(Sound.TIMER) }, wait.toInt())
        }
        if (prev == null) return
        when {
            g.lastOut != null && g.lastOut != prev[5] -> {
                sound(Sound.EXILE)
                exiled = r.player(g.lastOut!!)
                window.setTimeout({ exiled = null; changed() }, 3500)
            }
            isCardLog(g.log.lastOrNull()) && g.log.size != prev[4] -> sound(Sound.CARD)
            g.phase == "vote" && (prev[1] != "vote" || g.revote != prev[2]) -> sound(Sound.VOTE)
            myTurn && prev[3] != true -> sound(Sound.TURN)
        }
    }

    // ---------- запрошення ----------
    fun invite() {
        val r = room ?: return
        val link = window.location.origin + window.location.pathname + "?room=" + r.code
        val text = inviteText(r) + "\n$link"
        val nav = window.navigator.asDynamic()
        if (nav.share != null) {
            val data: dynamic = js("({})")
            data.text = text
            nav.share(data).catch { _: dynamic -> }
        } else {
            nav.clipboard?.writeText(text)
            error = "${tr("Invitation copied — paste it into your friends' chat.", "Запрошення скопійовано — встав його в чат друзям.", "Приглашение скопировано — вставь его в чат друзьям.", "Einladung kopiert — füge sie in den Chat mit deinen Freunden ein.", "Invitación copiada: pégala en el chat de tus amigos.", "Invito copiato: incollalo nella chat con gli amici.", "Convite copiado — cole no chat dos seus amigos.")}"
            changed()
        }
    }
}
