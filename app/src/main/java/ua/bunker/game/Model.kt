package ua.bunker.game

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

data class Player(
    val id: String,
    val name: String,
    val joined: Long,
    val alive: Boolean,
    val cards: Map<String, String>,
    val revealed: Set<String>,
    val revealedRound: Int,
    val look: Look = Look(),
) {
    fun hidden(): List<String> = CATEGORIES.map { it.first }.filter { it in cards && it !in revealed }
}

data class Game(
    val catastrophe: String,
    val catastropheText: String,
    val bunker: List<String>,
    val seats: Int,
    val round: Int,
    val phase: String, // reveal | discuss | vote | result
    val votes: Map<String, String>,
    val ready: Set<String>,
    val candidates: Set<String>,
    val revote: Boolean,
    val tally: Map<String, Int>,
    val lastOut: String?,
    val log: List<String>,
)

data class Room(
    val code: String,
    val name: String,
    val host: String,
    val status: String, // lobby | game | end
    val players: List<Player>,
    val game: Game?,
) {
    fun player(id: String?) = players.firstOrNull { it.id == id }
    val alive get() = players.filter { it.alive }
}

// ---------- JSON ----------

private fun JSONObject?.keysList(): List<String> = this?.keys()?.asSequence()?.toList() ?: emptyList()

private fun JSONObject?.trueKeys(): Set<String> =
    keysList().filter { this!!.optBoolean(it, false) }.toSet()

private fun JSONObject?.strMap(): Map<String, String> =
    keysList().associateWith { this!!.optString(it) }

fun parseRoom(code: String, o: JSONObject): Room {
    val pl = o.optJSONObject("players")
    val players = pl.keysList().mapNotNull { id ->
        val p = pl!!.optJSONObject(id) ?: return@mapNotNull null
        Player(
            id = id,
            name = p.optString("name", "?"),
            joined = p.optLong("joined", 0),
            alive = p.optBoolean("alive", true),
            cards = p.optJSONObject("cards").strMap(),
            revealed = p.optJSONObject("revealed").trueKeys(),
            revealedRound = p.optInt("revealedRound", 0),
            look = Look.decode(p.optString("look", "")),
        )
    }.sortedWith(compareBy({ it.joined }, { it.id }))

    val g = o.optJSONObject("game")
    val game = g?.let {
        val logObj = it.optJSONObject("log")
        val tallyObj = it.optJSONObject("tally")
        val bunkerArr: List<String> = when (val b = it.opt("bunker")) {
            is JSONArray -> (0 until b.length()).map { i -> b.optString(i) }
            is JSONObject -> b.keysList().sorted().map { k -> b.optString(k) }
            else -> emptyList()
        }
        Game(
            catastrophe = it.optString("catastrophe"),
            catastropheText = it.optString("catastropheText"),
            bunker = bunkerArr,
            seats = it.optInt("seats", 1),
            round = it.optInt("round", 1),
            phase = it.optString("phase", "reveal"),
            votes = it.optJSONObject("votes").strMap(),
            ready = it.optJSONObject("ready").trueKeys(),
            candidates = it.optJSONObject("candidates").trueKeys(),
            revote = it.optBoolean("revote", false),
            tally = tallyObj.keysList().associateWith { k -> tallyObj!!.optInt(k) },
            lastOut = it.optString("lastOut", "").ifEmpty { null },
            log = logObj.keysList().sorted().map { k -> logObj!!.optString(k) },
        )
    }
    return Room(code, o.optString("name", ""), o.optString("host"), o.optString("status", "lobby"), players, game)
}

/** Перетворює Kotlin-значення (Map/List/примітиви/null) на JSON для Firebase. */
fun toJson(v: Any?): Any = when (v) {
    null -> JSONObject.NULL
    is Map<*, *> -> JSONObject().also { o -> v.forEach { (k, x) -> o.put(k.toString(), toJson(x)) } }
    is List<*> -> JSONArray().also { a -> v.forEach { a.put(toJson(it)) } }
    else -> v
}

// ---------- Логіка автоведучого ----------

object Logic {
    const val MIN_PLAYERS = 2

    fun startGame(room: Room, rnd: Random = Random.Default): Map<String, Any?> {
        val ids = room.players.map { it.id }
        val cat = Cards.catastrophes.random(rnd)
        val seats = maxOf(1, ids.size / 2)
        val features = Cards.bunkerFeatures.shuffled(rnd).take(3)
        val area = (rnd.nextInt(3, 21) * 10)
        val bunker = listOf(
            "Площа: $area м²",
            "Перебувати в бункері: ${Cards.stayDurations.random(rnd)}",
            "Запас їжі: ${Cards.foodSupplies.random(rnd)}",
        ) + features
        val deal = Cards.deal(ids, rnd)
        val p = mutableMapOf<String, Any?>()
        p["status"] = "game"
        p["game"] = mapOf(
            "catastrophe" to cat.title,
            "catastropheText" to cat.text,
            "bunker" to bunker.mapIndexed { i, s -> "b$i" to s }.toMap(),
            "seats" to seats,
            "round" to 1,
            "phase" to "reveal",
            "revote" to false,
            "log" to mapOf("e0000" to "Гра почалась: ${cat.title}. У бункері $seats ${placesWord(seats)} на ${ids.size} гравців."),
        )
        for (id in ids) {
            p["players/$id/cards"] = deal[id]
            p["players/$id/alive"] = true
            p["players/$id/revealed"] = null
            p["players/$id/revealedRound"] = 0
        }
        return p
    }

    fun placesWord(n: Int): String {
        val m100 = n % 100; val m10 = n % 10
        return when {
            m100 in 11..14 -> "місць"
            m10 == 1 -> "місце"
            m10 in 2..4 -> "місця"
            else -> "місць"
        }
    }

    /** Чи гравець має що відкрити в цьому раунді. */
    fun mustReveal(p: Player, g: Game): Boolean =
        p.alive && p.revealedRound < g.round && allowedToReveal(p, g).isNotEmpty()

    /** Які картки дозволено відкрити: у 1-му раунді — тільки професію. */
    fun allowedToReveal(p: Player, g: Game): List<String> {
        if (p.revealedRound >= g.round) return emptyList()
        val hidden = p.hidden()
        return if (g.round == 1 && "prof" in hidden) listOf("prof") else hidden
    }

    fun voteOptions(voter: Player, room: Room): List<Player> {
        val g = room.game ?: return emptyList()
        return room.alive.filter { it.id in g.candidates && it.id != voter.id }
    }

    /**
     * Обчислює наступний крок гри (виконує пристрій ведучого кімнати).
     * Повертає PATCH для кімнати або null, якщо ще чекаємо гравців.
     * [force] — ведучий натиснув «Пропустити очікування».
     */
    fun advance(room: Room, force: Boolean = false): Map<String, Any?>? {
        val g = room.game ?: return null
        if (room.status != "game") return null
        val alive = room.alive
        val p = mutableMapOf<String, Any?>()
        var logN = g.log.size
        fun log(s: String) { p["game/log/e%04d".format(logN++)] = s }
        fun name(id: String) = room.player(id)?.name ?: "?"
        fun newRound() {
            p["game/round"] = g.round + 1
            p["game/phase"] = "reveal"
            p["game/ready"] = null
            p["game/votes"] = null
            p["game/tally"] = null
            p["game/lastOut"] = null
            p["game/revote"] = false
            log("Раунд ${g.round + 1}: відкриваємо картки")
        }

        when (g.phase) {
            "reveal" -> {
                if (!force && alive.any { mustReveal(it, g) }) return null
                p["game/phase"] = "discuss"
                p["game/ready"] = null
            }
            "discuss" -> {
                if (!force && !alive.all { it.id in g.ready }) return null
                p["game/ready"] = null
                if (g.round == 1) newRound() else {
                    p["game/phase"] = "vote"
                    p["game/votes"] = null
                    p["game/tally"] = null
                    p["game/revote"] = false
                    p["game/candidates"] = alive.associate { it.id to true }
                    log("Раунд ${g.round}: голосування")
                }
            }
            "vote" -> {
                val cands = g.candidates.filter { c -> alive.any { it.id == c } }.toSet()
                val valid = g.votes.filter { (v, t) -> alive.any { it.id == v } && t in cands && t != v }
                val waiting = alive.filter { voter -> voter.id !in valid && cands.any { it != voter.id } }
                if (!force && waiting.isNotEmpty()) return null
                val counts = cands.associateWith { c -> valid.values.count { it == c } }
                val max = counts.values.maxOrNull() ?: 0
                val leaders = counts.filter { it.value == max && max > 0 }.keys
                p["game/tally"] = counts.filter { it.value > 0 }
                when {
                    leaders.size == 1 -> {
                        val out = leaders.first()
                        p["players/$out/alive"] = false
                        p["game/lastOut"] = out
                        p["game/phase"] = "result"
                        p["game/ready"] = null
                        log("${name(out)} не потрапляє в бункер ($max ${votesWord(max)})")
                    }
                    leaders.size > 1 && !g.revote -> {
                        p["game/candidates"] = leaders.associateWith { true }
                        p["game/votes"] = null
                        p["game/revote"] = true
                        log("Нічия: ${leaders.joinToString { name(it) }}. Переголосування")
                    }
                    else -> {
                        p["game/lastOut"] = null
                        p["game/phase"] = "result"
                        p["game/ready"] = null
                        log("Ніхто не вигнаний у раунді ${g.round}")
                    }
                }
            }
            "result" -> {
                if (!force && !alive.all { it.id in g.ready }) return null
                if (alive.size <= g.seats) {
                    p["status"] = "end"
                    log("Гра завершена! У бункері: ${alive.joinToString { it.name }}")
                } else newRound()
            }
            else -> return null
        }
        return p
    }

    fun votesWord(n: Int): String {
        val m100 = n % 100; val m10 = n % 10
        return when {
            m100 in 11..14 -> "голосів"
            m10 == 1 -> "голос"
            m10 in 2..4 -> "голоси"
            else -> "голосів"
        }
    }
}
