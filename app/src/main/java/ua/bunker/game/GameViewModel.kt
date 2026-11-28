package ua.bunker.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("bunker", Context.MODE_PRIVATE)

    val myId: String = prefs.getString("id", null) ?: UUID.randomUUID().toString().take(12).also {
        prefs.edit().putString("id", it).apply()
    }
    var name by mutableStateOf(prefs.getString("name", "") ?: "")
        private set
    var look by mutableStateOf(
        prefs.getString("look", null)?.let { Look.decode(it) }
            ?: Look.random().also { prefs.edit().putString("look", it.encode()).apply() }
    )
        private set
    var server by mutableStateOf(prefs.getString("server", null) ?: BuildConfig.DEFAULT_SERVER)
        private set
    val serverBaked = BuildConfig.DEFAULT_SERVER.isNotBlank()

    var room by mutableStateOf<Room?>(null)
        private set
    var code by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var offline by mutableStateOf(false)
        private set

    // ---- автооновлення ----
    var update by mutableStateOf<UpdateInfo?>(null)
        private set
    var updateProgress by mutableStateOf<Float?>(null)
        private set
    private var updateFile: java.io.File? = null
    private var updateDismissed = false

    fun checkUpdate() {
        if (update != null || updateDismissed) return
        viewModelScope.launch { try { update = Updater.check() } catch (_: Exception) { } }
    }

    fun dismissUpdate() { updateDismissed = true; update = null }

    fun installUpdate() {
        val info = update ?: return
        if (updateProgress != null && updateFile == null) return
        viewModelScope.launch {
            try {
                val f = updateFile ?: Updater.download(getApplication(), info) { p -> updateProgress = p }
                    .also { updateFile = it }
                updateProgress = 1f
                if (!Updater.install(getApplication(), f)) {
                    error = "Дозволь «Бункеру» встановлювати додатки (перемикач у налаштуваннях), повернись і натисни «Оновити» ще раз."
                }
            } catch (e: Exception) {
                updateProgress = null
                error = e.message ?: "Не вдалося завантажити оновлення"
            }
        }
    }

    private var poll: Job? = null
    private var lastAdvanceKey: String? = null

    init {
        checkUpdate()
        val saved = prefs.getString("room", null)
        if (saved != null && server.isNotBlank()) {
            code = saved
            startPolling()
        }
    }

    private fun repo() = Repo(server)

    fun updateName(v: String) { name = v.take(20); prefs.edit().putString("name", name).apply() }
    /** Зміна зовнішності: зберігається на телефоні й одразу видна іншим у кімнаті. */
    fun updateLook(l: Look) {
        look = l
        prefs.edit().putString("look", l.encode()).apply()
        val c = code ?: return
        launchBusy { repo().patchRoom(c, mapOf("players/$myId/look" to l.encode())) }
    }

    fun updateServer(v: String) { server = v.trim(); prefs.edit().putString("server", server).apply() }

    private fun checkInput(): Boolean {
        if (name.isBlank()) { error = "Введи своє ім'я"; return false }
        if (server.isBlank()) { error = "Вкажи адресу сервера (Firebase) у налаштуваннях"; return false }
        return true
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            try { block() } catch (e: Exception) { error = e.message ?: "Немає з'єднання з сервером" }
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
            enter(c)
        }
    }

    fun join(input: String) {
        if (!checkInput()) return
        val c = input.trim()
        if (c.isEmpty()) { error = "Введи код кімнати"; return }
        launchBusy {
            val r = repo()
            val existing = r.getRoom(c) ?: throw Exception("Кімнату $c не знайдено")
            val already = existing.player(myId)
            when {
                already != null -> r.patchRoom(c, mapOf("players/$myId/name" to name.trim(), "players/$myId/look" to look.encode()))
                existing.status != "lobby" -> throw Exception("Гра в цій кімнаті вже почалась")
                existing.players.size >= 16 -> throw Exception("Кімната заповнена (макс. 16)")
                else -> r.patchRoom(c, mapOf("players/$myId" to me()))
            }
            enter(c)
        }
    }

    private suspend fun enter(c: String) {
        code = c
        prefs.edit().putString("room", c).apply()
        room = repo().getRoom(c)
        startPolling()
    }

    fun leave() {
        val c = code
        val rm = room
        stopPolling()
        code = null; room = null
        prefs.edit().remove("room").apply()
        if (c != null && rm != null && rm.status == "lobby") {
            viewModelScope.launch {
                try {
                    val others = rm.players.filter { it.id != myId }
                    if (others.isEmpty()) repo().deleteRoom(c)
                    else {
                        val patch = mutableMapOf<String, Any?>("players/$myId" to null)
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
            prefs.edit().remove("room").apply()
        }
    }

    private fun stopPolling() { poll?.cancel(); poll = null }

    private fun startPolling() {
        stopPolling()
        poll = viewModelScope.launch {
            while (isActive) {
                val c = code ?: break
                try {
                    val r = repo().getRoom(c)
                    offline = false
                    if (r == null) {
                        error = "Кімнату закрито"
                        code = null; room = null
                        prefs.edit().remove("room").apply()
                        break
                    }
                    room = r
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
        if (r.humans.size < Logic.MIN_PLAYERS) { error = "Потрібно щонайменше ${Logic.MIN_PLAYERS} гравці"; return@act null }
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
