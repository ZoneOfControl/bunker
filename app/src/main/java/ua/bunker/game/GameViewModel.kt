package ua.bunker.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

/** Стан і дії гри. Спільний для Android і Mac; різниця — у [pf]. */
class GameViewModel(val pf: Platform, private val viewModelScope: CoroutineScope) {
    val myId: String = pf.load("id") ?: UUID.randomUUID().toString().take(12).also { pf.save("id", it) }
    var name by mutableStateOf(pf.load("name") ?: "")
        private set
    var look by mutableStateOf(
        pf.load("look")?.let { Look.decode(it) }
            ?: Look.random().also { pf.save("look", it.encode()) }
    )
        private set
    var server by mutableStateOf(pf.load("server") ?: pf.defaultServer)
        private set
    val serverBaked = pf.defaultServer.isNotBlank()

    var room by mutableStateOf<Room?>(null)
        private set
    var code by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var offline by mutableStateOf(false)
        private set
    /** Щойно відновився зв'язок — коротко показуємо «Зв'язок відновлено». */
    var reconnected by mutableStateOf(false)
        private set

    // ---- хто на зв'язку ----
    private val presence = Presence()
    private var lastBeat = 0L
    /** Змінюється з кожним читанням кімнати, щоб перемальовувати позначки «без зв'язку». */
    private var presenceTick by mutableStateOf(0L)

    /** Пристрій власника персонажа [p] давно не виходив на зв'язок. */
    fun isAway(p: Player): Boolean {
        val now = presenceTick
        return p.owner != myId && presence.isAway(p.owner, now)
    }

    // ---- автооновлення ----
    var update by mutableStateOf<UpdateInfo?>(null)
        private set
    var updateProgress by mutableStateOf<Float?>(null)
        private set
    private var updateDismissed = false

    fun checkUpdate() {
        if (!pf.selfUpdate || update != null || updateDismissed) return
        viewModelScope.launch { try { update = UpdateCheck.check(pf) } catch (_: Exception) { } }
    }

    fun dismissUpdate() { updateDismissed = true; update = null }

    fun installUpdate() {
        val info = update ?: return
        if (updateProgress != null && updateProgress!! < 1f) return
        viewModelScope.launch {
            try {
                updateProgress = 0f
                pf.install(info) { p -> updateProgress = p }?.let { error = it }
                updateProgress = null
                dismissUpdate()
            } catch (e: Exception) {
                updateProgress = null
                error = e.message ?: tr("Couldn't download the update", "Не вдалося завантажити оновлення", "Не удалось загрузить обновление", "Update konnte nicht geladen werden", "No se pudo descargar la actualización", "Impossibile scaricare l'aggiornamento", "Não foi possível baixar a atualização")
            }
        }
    }

    // ---- запит оцінки в Google Play ----
    /** true — пора показати системне вікно оцінки (його показує MainActivity). */
    var askReview by mutableStateOf(false)
        private set
    private var reviewLastStatus: String? = null

    /** Кімната перейшла з гри у фінал: рахуємо догравану партію і, можливо, просимо оцінку. */
    private fun onStatus(status: String) {
        val prev = reviewLastStatus
        reviewLastStatus = status
        if (prev != "game" || status != "end") return
        val finished = (pf.load(ReviewPrompt.KEY_FINISHED)?.toIntOrNull() ?: 0) + 1
        pf.save(ReviewPrompt.KEY_FINISHED, finished.toString())
        val now = System.currentTimeMillis()
        if (pf.playReview && ReviewPrompt.shouldAsk(finished, pf.load(ReviewPrompt.KEY_ASKED)?.toLongOrNull(), now)) {
            pf.save(ReviewPrompt.KEY_ASKED, now.toString())
            askReview = true
        }
    }
    fun reviewShown() { askReview = false }

    private var poll: Job? = null
    private var lastAdvanceKey: String? = null
    /** Попередній статус кімнати — щоб помітити початок і кінець партії для аналітики. */
    private var lastStatus: String? = null

    /** Аналітика переходів: lobby → game («почав партію»), game → end («дограв»). */
    private fun trackStatus(r: Room) {
        val prev = lastStatus
        lastStatus = r.status
        if (prev == null || prev == r.status) return
        val players = r.humans.size
        when (r.status) {
            "game" -> pf.track("game_start", mapOf("players" to players, "host" to (r.host == myId).toString()))
            "end" -> pf.track("game_finish", mapOf("players" to players))
        }
    }

    init {
        checkUpdate()
        val saved = pf.load("room")
        if (saved != null && server.isNotBlank()) {
            code = saved
            startPolling()
        }
    }

    private fun repo() = Repo(server)

    fun updateName(v: String) { name = v.take(20); pf.save("name", name) }
    /** Зміна зовнішності: зберігається на телефоні й одразу видна іншим у кімнаті. */
    fun updateLook(l: Look) {
        look = l
        pf.save("look", l.encode())
        val c = code ?: return
        launchBusy { repo().patchRoom(c, mapOf("players/$myId/look" to l.encode())) }
    }

    fun updateServer(v: String) { server = v.trim(); pf.save("server", server) }

    private fun checkInput(): Boolean {
        if (name.isBlank()) { error = tr("Enter your name", "Введи своє ім'я", "Введи своё имя", "Gib deinen Namen ein", "Escribe tu nombre", "Inserisci il tuo nome", "Digite seu nome"); return false }
        if (server.isBlank()) { error = tr("Enter the server (Firebase) address in settings", "Вкажи адресу сервера (Firebase) у налаштуваннях", "Укажи адрес сервера (Firebase) в настройках", "Gib die Serveradresse (Firebase) in den Einstellungen ein", "Indica la dirección del servidor (Firebase) en los ajustes", "Inserisci l'indirizzo del server (Firebase) nelle impostazioni", "Informe o endereço do servidor (Firebase) nas configurações"); settingsOpen = true; return false }
        return true
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            try { block() } catch (e: Exception) { error = e.message ?: tr("No connection to the server", "Немає з'єднання з сервером", "Нет соединения с сервером", "Keine Verbindung zum Server", "No hay conexión con el servidor", "Nessuna connessione al server", "Sem conexão com o servidor") }
            finally { busy = false }
        }
    }

    private fun me(joined: Long = System.currentTimeMillis()) =
        mapOf("name" to name.trim(), "joined" to joined, "alive" to true, "look" to look.encode())

    fun create(phobias: Boolean = true, specials: Boolean = true) {
        if (!checkInput()) return
        launchBusy {
            val r = repo()
            var c: String
            do { c = Random.nextInt(10000, 100000).toString() } while (r.getRoom(c) != null)
            r.putRoom(c, mapOf(
                "host" to myId,
                "name" to RoomNames.random(),
                "opts" to mapOf("phobia" to phobias, "special" to specials),
                "status" to "lobby",
                "created" to System.currentTimeMillis(),
                "players" to mapOf(myId to me()),
            ))
            pf.track("room_create", mapOf("phobias" to phobias.toString(), "specials" to specials.toString()))
            enter(c)
        }
    }

    fun join(input: String) {
        if (!checkInput()) return
        val c = input.trim()
        if (c.isEmpty()) { error = tr("Enter the room code", "Введи код кімнати", "Введи код комнаты", "Gib den Raumcode ein", "Escribe el código de la sala", "Inserisci il codice della stanza", "Digite o código da sala"); return }
        launchBusy {
            val r = repo()
            val existing = r.getRoom(c) ?: throw Exception(tr("Room $c not found", "Кімнату $c не знайдено", "Комната $c не найдена", "Raum $c nicht gefunden", "No se encontró la sala $c", "Stanza $c non trovata", "Sala $c não encontrada"))
            val already = existing.player(myId)
            when {
                already != null -> r.patchRoom(c, mapOf("players/$myId/name" to name.trim(), "players/$myId/look" to look.encode()))
                existing.status != "lobby" -> throw Exception(tr("The game in this room has already started", "Гра в цій кімнаті вже почалась", "Игра в этой комнате уже началась", "Das Spiel in diesem Raum hat schon begonnen", "La partida en esta sala ya ha empezado", "La partita in questa stanza è già iniziata", "O jogo nesta sala já começou"))
                existing.players.size >= 16 -> throw Exception(tr("The room is full (max 16)", "Кімната заповнена (макс. 16)", "Комната заполнена (макс. 16)", "Der Raum ist voll (max. 16)", "La sala está llena (máx. 16)", "La stanza è piena (max 16)", "A sala está cheia (máx. 16)"))
                else -> r.patchRoom(c, mapOf("players/$myId" to me()))
            }
            pf.track("room_join", mapOf("rejoin" to (already != null).toString()))
            enter(c)
        }
    }

    private suspend fun enter(c: String) {
        lastStatus = null
        code = c
        pf.save("room", c)
        room = repo().getRoom(c)
        startPolling()
    }

    fun leave() {
        val c = code
        val rm = room
        stopPolling()
        // «Вийшов»: на якому етапі гравець покинув кімнату (lobby | game | end)
        if (rm != null) pf.track("room_leave", mapOf("stage" to rm.status, "players" to rm.humans.size))
        lastStatus = null
        code = null; room = null
        pf.save("room", null)
        if (c != null && rm != null && rm.status == "lobby") {
            viewModelScope.launch {
                try {
                    val others = rm.players.filter { it.id != myId }
                    if (others.isEmpty()) repo().deleteRoom(c)
                    else {
                        val patch = mutableMapOf<String, Any?>("players/$myId" to null, "seen/$myId" to null)
                        if (rm.host == myId) patch["host"] = others.first().id
                        repo().patchRoom(c, patch)
                    }
                } catch (_: Exception) { }
            }
        }
    }

    /** Власник видаляє кімнату — у всіх інших гравців вона зникне. */
    fun closeRoom() {
        val c = code ?: return
        if (room?.host != myId) return
        launchBusy {
            stopPolling()
            try { repo().deleteRoom(c) } catch (e: Exception) { startPolling(); throw e }
            code = null; room = null
            pf.save("room", null)
        }
    }

    private fun stopPolling() { poll?.cancel(); poll = null; presence.reset(); lastBeat = 0L; offline = false; reconnected = false; reviewLastStatus = null }

    private fun startPolling() {
        stopPolling()
        poll = viewModelScope.launch {
            while (isActive) {
                val c = code ?: break
                try {
                    var r = repo().getRoom(c)
                    if (offline) {
                        offline = false
                        reconnected = true
                        viewModelScope.launch { delay(3000); reconnected = false }
                    }
                    if (r == null) {
                        error = tr("The room was closed", "Кімнату закрито", "Комната закрыта", "Der Raum wurde geschlossen", "La sala se ha cerrado", "La stanza è stata chiusa", "A sala foi fechada")
                        code = null; room = null
                        pf.save("room", null)
                        break
                    }
                    val now = System.currentTimeMillis()
                    presence.observe(r.seen, now)
                    presenceTick = now
                    if (now - lastBeat >= Presence.BEAT_MS) {
                        repo().patchRoom(c, mapOf("seen/$myId" to Presence.SERVER_TIME))
                        lastBeat = now
                    }
                    // Ведучий давно без зв'язку — підхоплюємо гру, щоб вона не зависла
                    if (presence.shouldTakeHost(r, myId, now)) {
                        repo().patchRoom(c, mapOf("host" to myId))
                        r = r.copy(host = myId)
                    }
                    room = r
                    trackStatus(r)
                    onStatus(r.status)
                    if (r.host == myId) hostTick(r, force = false)
                } catch (e: Exception) {
                    offline = true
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
        if (!force && key == lastAdvanceKey) return // не відправляти той самий перехід двічі
        repo().patchRoom(r.code, patch)
        lastAdvanceKey = key
        room = repo().getRoom(r.code) ?: room
    }

    private fun act(patch: () -> Map<String, Any?>?) {
        val c = code ?: return
        launchBusy {
            val p = patch() ?: return@launchBusy
            repo().patchRoom(c, p)
            room = repo().getRoom(c) ?: room
            room?.let { if (it.host == myId) hostTick(it, false) }
        }
    }

    fun startGame() = act {
        val r = room ?: return@act null
        if (r.humans.size < Logic.MIN_PLAYERS) { error = tr("At least ${Logic.MIN_PLAYERS} players are needed", "Потрібно щонайменше ${Logic.MIN_PLAYERS} гравці", "Нужно минимум ${Logic.MIN_PLAYERS} игрока", "Es werden mindestens ${Logic.MIN_PLAYERS} Spieler gebraucht", "Se necesitan al menos ${Logic.MIN_PLAYERS} jugadores", "Servono almeno ${Logic.MIN_PLAYERS} giocatori", "São necessários pelo menos ${Logic.MIN_PLAYERS} jogadores"); return@act null }
        Logic.startGame(r)
    }

    /** Відкрити картку одного зі своїх персонажів. */
    fun reveal(charId: String, key: String) = act {
        val r = room ?: return@act null
        val g = r.game ?: return@act null
        val p = r.player(charId)?.takeIf { it.owner == myId } ?: return@act null
        if (g.phase != "reveal" || key !in Logic.allowedToReveal(p, g)) return@act null
        mapOf("players/$charId/revealed/$key" to true, "players/$charId/revealedRound" to g.round)
    }

    /** Кого щойно вигнали — для банера на весь екран. */
    var exiled by mutableStateOf<Player?>(null)

    // ---- налаштування (зберігаються на пристрої) ----
    var settingsOpen by mutableStateOf(false)

    var soundOn by mutableStateOf(pf.load("sound") != "off")
        private set
    fun toggleSound() { soundOn = !soundOn; pf.save("sound", if (soundOn) null else "off") }

    /** Вібрація на свій хід, голосування, вигнання й кінець таймера. */
    var vibrateOn by mutableStateOf(pf.load("vibrate") != "off")
        private set
    fun toggleVibrate() { vibrateOn = !vibrateOn; pf.save("vibrate", if (vibrateOn) null else "off"); if (vibrateOn) runCatching { pf.vibrate(Sound.TURN) } }

    /** Не гасити екран, поки гравець у кімнаті. */
    var keepAwake by mutableStateOf(pf.load("awake") != "off")
        private set
    fun toggleKeepAwake() { keepAwake = !keepAwake; pf.save("awake", if (keepAwake) null else "off") }

    /** Мова гри: "" — як у системі (якщо такої мови в грі немає — українська). */
    var langCode by mutableStateOf(pf.load(I18n.PREF_KEY) ?: "")
        private set
    val systemLang: String get() = java.util.Locale.getDefault().language
    val lang: Lang get() = Lang.resolve(langCode, systemLang)
    fun updateLang(code: String) { langCode = code; pf.save(I18n.PREF_KEY, code.ifEmpty { null }); I18n.lang = lang }

    /** Множник розміру тексту: 1 — звичайний. */
    var textScale by mutableStateOf(pf.load("textScale")?.toFloatOrNull()?.takeIf { it in TEXT_SCALES } ?: 1f)
        private set
    fun updateTextScale(v: Float) { textScale = v; pf.save("textScale", if (v == 1f) null else v.toString()) }

    /** Класичний (старий, до 1.15) вигляд ігрового екрана: великі блоки один під одним, без каруселі. */
    var classicLayout by mutableStateOf(pf.load("classic") == "on")
        private set
    fun toggleClassicLayout() { classicLayout = !classicLayout; pf.save("classic", if (classicLayout) "on" else null) }

    /** Питати «Відкрити?» після свайпу картки (за замовчуванням — відкривається одразу). */
    var askReveal by mutableStateOf(pf.load("askReveal") == "on")
        private set
    fun toggleAskReveal() { askReveal = !askReveal; pf.save("askReveal", if (askReveal) "on" else null) }

    /** Питати підтвердження перед голосом проти гравця. */
    var askVote by mutableStateOf(pf.load("askVote") != "off")
        private set
    fun toggleAskVote() { askVote = !askVote; pf.save("askVote", if (askVote) null else "off") }

    /** Питати «Вийти?», коли «Назад» закриває застосунок. */
    var askExit by mutableStateOf(pf.load("askExit") != "off")
        private set
    fun toggleAskExit() { askExit = !askExit; pf.save("askExit", if (askExit) null else "off") }

    // ---- навчання й підказки ----
    /** Навчання: саме відкривається при першому запуску, далі — з головного екрана чи налаштувань. */
    var tutorialOpen by mutableStateOf(false)
        private set
    fun openTutorial() { tutorialOpen = true }
    fun closeTutorial() { tutorialOpen = false; pf.save(Tutorial.KEY, Tutorial.DONE) }

    /** Підказки під час гри: у новачків увімкнені, у давніх гравців — ні. */
    var tipsOn by mutableStateOf(false)
        private set
    private var tipsSeen by mutableStateOf(pf.load(Tips.KEY_SEEN).orEmpty().split(",").filter { it.isNotEmpty() }.toSet())
    /** Увімкнув знову — усі підказки покажуться спочатку. */
    fun toggleTips() {
        tipsOn = !tipsOn
        pf.save(Tips.KEY_ON, if (tipsOn) "on" else "off")
        if (tipsOn) { tipsSeen = emptySet(); pf.save(Tips.KEY_SEEN, null) }
    }
    fun tipSeen(id: String) { tipsSeen = tipsSeen + id; pf.save(Tips.KEY_SEEN, tipsSeen.joinToString(",")) }
    fun tipFor(r: Room): String? = if (tipsOn) Tips.current(r, myId, tipsSeen) else null

    init {
        val tutorial = Tutorial.initial(pf.load(Tutorial.KEY), pf.load("name"))
        val tips = pf.load(Tips.KEY_ON) ?: if (tutorial == Tutorial.SHOW) "on" else "off"
        pf.save(Tutorial.KEY, tutorial)
        pf.save(Tips.KEY_ON, tips)
        tutorialOpen = tutorial == Tutorial.SHOW
        tipsOn = tips == "on"
    }

    // ---- відгук ----
    var feedbackSent by mutableStateOf(false)
        private set

    /** Надіслати відгук у Firebase. Версія, платформа й мова додаються самі. */
    fun sendFeedback(text: String, contact: String) {
        if (text.isBlank()) return
        if (server.isBlank()) { error = tr("Enter the server (Firebase) address in settings", "Вкажи адресу сервера (Firebase) у налаштуваннях", "Укажи адрес сервера (Firebase) в настройках", "Gib die Serveradresse (Firebase) in den Einstellungen ein", "Indica la dirección del servidor (Firebase) en los ajustes", "Inserisci l'indirizzo del server (Firebase) nelle impostazioni", "Informe o endereço do servidor (Firebase) nas configurações"); return }
        launchBusy {
            repo().postFeedback(Feedback.entry(text, contact, name, pf.versionName, pf.updateKey, lang.code))
            feedbackSent = true
        }
    }
    fun feedbackAgain() { feedbackSent = false }

    fun sound(s: Sound) {
        if (soundOn) runCatching { pf.sound(s) }
        if (vibrateOn) runCatching { pf.vibrate(s) }
    }

    /** Спільний таймер, який бачать усі (30 с на виступ, 1 хв на обговорення чи захист). */
    fun startTimer(secs: Int, label: String) = act {
        mapOf("game/timer" to mapOf("at" to System.currentTimeMillis(), "secs" to secs, "label" to label))
    }
    fun stopTimer() = act { mapOf("game/timer" to null) }

    /** Зіграти картку «Особливі умови» свого персонажа. */
    fun playSpecial(charId: String, args: SpecialArgs) = act {
        val r = room ?: return@act null
        if (r.player(charId)?.owner != myId) return@act null
        val res = Specials.play(r, charId, args)
        if (res.error != null) error = res.error
        res.patch
    }

    fun ready() = act { mapOf("game/ready/$myId" to true) }

    /** Голос проти [target] від усіх моїх персонажів (крім самого [target]). Вигнанці теж голосують. */
    fun vote(target: String) = act {
        val r = room ?: return@act null
        val g = r.game ?: return@act null
        if (g.phase != "vote" || target !in g.candidates) return@act null
        r.charsOf(myId).filter { it.id != target }.associate { "game/votes/${it.id}" to target }.ifEmpty { null }
    }

    fun skip() {
        val r = room ?: return
        if (r.host != myId) return
        launchBusy { hostTick(r, force = true) }
    }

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
}

/** Розміри тексту в налаштуваннях: звичайний, більший, великий. */
val TEXT_SCALES = listOf(1f, 1.15f, 1.3f)
