package ua.bunker.game.web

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
    var soundOn = load("sound") != "off"
    var exiled: Player? = null
    var dialog: Dialog? = null

    private var poll: Job? = null
    private var lastAdvanceKey: String? = null
    private var seen: List<Any?>? = null
    private var timerKey: String? = null

    private fun repo() = WebRepo(server)
    fun changed() = View.render()

    fun start() {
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
        if (name.isBlank()) { error = "Введи своє ім'я"; changed(); return false }
        if (server.isBlank()) { error = "Вкажи адресу сервера в налаштуваннях"; dialog = Dialog.Settings; changed(); return false }
        return true
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true; changed()
            try { block() } catch (e: Throwable) { error = e.message ?: "Немає з'єднання з сервером" }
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
        if (c.isEmpty()) { error = "Введи код кімнати"; changed(); return }
        launchBusy {
            val r = repo()
            val existing = r.getRoom(c) ?: throw Exception("Кімнату $c не знайдено")
            when {
                existing.player(myId) != null -> r.patchRoom(c, mapOf("players/$myId/name" to name.trim(), "players/$myId/look" to look.encode()))
                existing.status != "lobby" -> throw Exception("Гра в цій кімнаті вже почалась")
                existing.players.size >= 16 -> throw Exception("Кімната заповнена (макс. 16)")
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
                    val patch = mutableMapOf<String, Any?>("players/$myId" to null)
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
    private fun stopPolling() { poll?.cancel(); poll = null }

    private suspend fun refresh(c: String): Room? {
        val text = repo().getRaw(c)
        offline = false
        if (text == null) {
            error = "Кімнату закрито"; code = null; room = null; raw = null; save("room", null); stopPolling(); changed()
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
                    val r = refresh(c) ?: break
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
        if (r.humans.size < Logic.MIN_PLAYERS) { error = "Потрібно щонайменше ${Logic.MIN_PLAYERS} гравці"; return@act null }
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
            g.log.lastOrNull().orEmpty().startsWith("🃏") && g.log.size != prev[4] -> sound(Sound.CARD)
            g.phase == "vote" && (prev[1] != "vote" || g.revote != prev[2]) -> sound(Sound.VOTE)
            myTurn && prev[3] != true -> sound(Sound.TURN)
        }
    }

    // ---------- запрошення ----------
    fun invite() {
        val r = room ?: return
        val link = window.location.origin + window.location.pathname + "?room=" + r.code
        val title = if (r.name.isNotBlank()) " у кімнату «${r.name}»" else ""
        val text = "Заходь грати в «Укриття №17»$title! Код кімнати: ${r.code}\n$link"
        val nav = window.navigator.asDynamic()
        if (nav.share != null) {
            val data: dynamic = js("({})")
            data.text = text
            nav.share(data).catch { _: dynamic -> }
        } else {
            nav.clipboard?.writeText(text)
            error = "Запрошення скопійовано — встав його в чат друзям."
            changed()
        }
    }
}
