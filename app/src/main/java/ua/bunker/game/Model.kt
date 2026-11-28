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
    /** Хто керує персонажем. У грі на 2–3 гравців у кожного по два персонажі. */
    val owner: String = id,
) {
    val isHuman get() = owner == id
    fun hidden(): List<String> = CATEGORIES.map { it.first }.filter { it in cards && it !in revealed }
}

data class Game(
    val catastrophe: String,
    val catastropheText: String,
    val bunker: List<String>,
    /** 5 карток бункера: щораунду відкривається наступна. */
    val bunkerCards: List<String>,
    val seats: Int,
    /** Скільки персонажів почало гру (за цим числом — таблиця раундів). */
    val total: Int,
    /** Ціль: rescue — Порятунок, revival — Відродження (8+ персонажів). */
    val goal: String,
    /** Скільки голосувань уже пройшло в поточному раунді. */
    val voteNo: Int,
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
    val humans get() = players.filter { it.isHuman }
    fun charsOf(owner: String?) = players.filter { it.owner == owner }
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
            owner = p.optString("owner", "").ifEmpty { id },
        )
    }.sortedWith(compareBy({ it.joined }, { it.id }))

    val g = o.optJSONObject("game")
    val game = g?.let {
        val logObj = it.optJSONObject("log")
        val tallyObj = it.optJSONObject("tally")
        fun list(key: String): List<String> = when (val b = it.opt(key)) {
            is JSONArray -> (0 until b.length()).map { i -> b.optString(i) }
            is JSONObject -> b.keysList().sorted().map { k -> b.optString(k) }
            else -> emptyList()
        }
        Game(
            catastrophe = it.optString("catastrophe"),
            catastropheText = it.optString("catastropheText"),
            bunker = list("bunker"),
            bunkerCards = list("bunkerCards"),
            seats = it.optInt("seats", 1),
            total = it.optInt("total", players.size),
            goal = it.optString("goal", "rescue"),
            voteNo = it.optInt("voteNo", 0),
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
    const val MAX_PLAYERS = 16
    const val ROUNDS = 5
    const val BUNKER_CARDS = 5

    /**
     * Таблиця раундів з інструкції: скільки голосувань у раундах 2–5
     * (у 1-му раунді голосування немає) для 4…16 персонажів.
     */
    private val VOTES = mapOf(
        4 to listOf(0, 0, 1, 1), 5 to listOf(0, 1, 1, 1), 6 to listOf(0, 1, 1, 1),
        7 to listOf(1, 1, 1, 1), 8 to listOf(1, 1, 1, 1), 9 to listOf(1, 1, 1, 2),
        10 to listOf(1, 1, 1, 2), 11 to listOf(1, 1, 2, 2), 12 to listOf(1, 1, 2, 2),
        13 to listOf(1, 2, 2, 2), 14 to listOf(1, 2, 2, 2), 15 to listOf(2, 2, 2, 2),
        16 to listOf(2, 2, 2, 2),
    )

    fun votesInRound(round: Int, total: Int): Int =
        if (round < 2 || round > ROUNDS) 0 else VOTES[total.coerceIn(4, 16)]!![round - 2]

    /** Місць у бункері: половина персонажів (2 для 4–5, 3 для 6–7 …). */
    fun seatsFor(total: Int) = maxOf(1, total / 2)

    /** Для 2–3 гравців кожен грає двома персонажами (як у грі на 4 або 6). */
    fun twoCharacters(humans: Int) = humans in 2..3

    fun startGame(room: Room, rnd: Random = Random.Default): Map<String, Any?> {
        val p = mutableMapOf<String, Any?>()
        val humans = room.humans
        // прибрати других персонажів з минулої гри
        room.players.filter { !it.isHuman }.forEach { p["players/${it.id}"] = null }
        val chars = mutableListOf<String>()
        humans.forEach { h ->
            chars += h.id
            if (twoCharacters(humans.size)) {
                val id2 = "${h.id}-2"
                chars += id2
                p["players/$id2"] = mapOf(
                    "name" to "${h.name} · 2", "owner" to h.id, "joined" to h.joined,
                    "look" to Look.random(rnd).encode(),
                )
            }
        }
        val total = chars.size
        val seats = seatsFor(total)
        val goal = if (total >= 8) "revival" else "rescue"
        val cat = Cards.catastrophes.random(rnd)
        val area = (rnd.nextInt(3, 21) * 10)
        val bunker = listOf(
            "Площа: $area м²",
            "Перебувати в бункері: ${Cards.stayDurations.random(rnd)}",
            "Запас їжі: ${Cards.foodSupplies.random(rnd)}",
        )
        val bunkerCards = Cards.bunkerFeatures.shuffled(rnd).take(BUNKER_CARDS)
        val deal = Cards.deal(chars, rnd)
        p["status"] = "game"
        p["game"] = mapOf(
            "catastrophe" to cat.title,
            "catastropheText" to cat.text,
            "bunker" to bunker.mapIndexed { i, s -> "b$i" to s }.toMap(),
            "bunkerCards" to bunkerCards.mapIndexed { i, s -> "c$i" to s }.toMap(),
            "seats" to seats,
            "total" to total,
            "goal" to goal,
            "voteNo" to 0,
            "round" to 1,
            "phase" to "reveal",
            "revote" to false,
            "log" to mapOf(
                "e0000" to "Гра почалась: ${cat.title}. У бункері $seats ${placesWord(seats)} на $total ${charsWord(total)}." +
                    (if (twoCharacters(humans.size)) " Кожен грає двома персонажами." else "") +
                    " Ціль: ${goalTitle(goal)}.",
                "e0001" to "Раунд 1. Картка бункера: ${bunkerCards[0]}",
            ),
        )
        for (id in chars) {
            p["players/$id/cards"] = deal[id]
            p["players/$id/alive"] = true
            p["players/$id/revealed"] = null
            p["players/$id/revealedRound"] = 0
        }
        return p
    }

    fun goalTitle(goal: String) = if (goal == "revival") "Відродження" else "Порятунок"

    fun placesWord(n: Int) = plural(n, "місце", "місця", "місць")
    fun charsWord(n: Int) = plural(n, "персонажа", "персонажі", "персонажів")
    fun votesWord(n: Int) = plural(n, "голос", "голоси", "голосів")

    private fun plural(n: Int, one: String, few: String, many: String): String {
        val m100 = n % 100; val m10 = n % 10
        return when {
            m100 in 11..14 -> many
            m10 == 1 -> one
            m10 in 2..4 -> few
            else -> many
        }
    }

    /** Чи персонаж має що відкрити в цьому раунді. Вигнанці не відкривають. */
    fun mustReveal(p: Player, g: Game): Boolean =
        p.alive && p.revealedRound < g.round && allowedToReveal(p, g).isNotEmpty()

    /** Які картки дозволено відкрити: у 1-му раунді — тільки професію. */
    fun allowedToReveal(p: Player, g: Game): List<String> {
        if (!p.alive || p.revealedRound >= g.round || g.round > ROUNDS) return emptyList()
        val hidden = p.hidden()
        return if (g.round == 1 && "prof" in hidden) listOf("prof") else hidden
    }

    /** Скільки ще голосувань лишилось у поточному раунді. */
    fun votesLeft(room: Room, g: Game): Int =
        if (room.alive.size <= g.seats) 0 else maxOf(0, votesInRound(g.round, g.total) - g.voteNo)

    /** Хто ще не проголосував: голосують усі персонажі, включно з вигнанцями. */
    fun waitingVoters(room: Room, g: Game): List<Player> =
        room.players.filter { v -> v.id !in g.votes && g.candidates.any { it != v.id && room.player(it)?.alive == true } }

    /** Хто ще не натиснув «Готовий»: це роблять люди, не персонажі. */
    fun waitingReady(room: Room, g: Game): List<Player> = room.humans.filter { it.id !in g.ready }

    /**
     * Обчислює наступний крок гри (виконує пристрій ведучого кімнати).
     * Повертає PATCH для кімнати або null, якщо ще чекаємо гравців.
     * [force] — ведучий натиснув «Не чекати».
     */
    fun advance(room: Room, force: Boolean = false, rnd: Random = Random.Default): Map<String, Any?>? {
        val g = room.game ?: return null
        if (room.status != "game") return null
        val alive = room.alive
        val p = mutableMapOf<String, Any?>()
        var logN = g.log.size
        fun log(s: String) { p["game/log/e%04d".format(logN++)] = s }
        fun name(id: String) = room.player(id)?.name ?: "?"
        fun startVote() {
            p["game/phase"] = "vote"
            p["game/votes"] = null
            p["game/tally"] = null
            p["game/revote"] = false
            p["game/lastOut"] = null
            p["game/candidates"] = alive.associate { it.id to true }
            val n = votesInRound(g.round, g.total)
            log("Раунд ${g.round}: голосування" + if (n > 1) " ${g.voteNo + 1} з $n" else "")
        }
        fun endOfRound() {
            p["game/ready"] = null
            if (g.round >= ROUNDS) {
                finish(room, p); log("Гра завершена! У бункері: ${alive.joinToString { it.name }}")
                return
            }
            val next = g.round + 1
            p["game/round"] = next
            p["game/phase"] = "reveal"
            p["game/voteNo"] = 0
            p["game/votes"] = null
            p["game/tally"] = null
            p["game/lastOut"] = null
            p["game/revote"] = false
            log("Раунд $next. Картка бункера: ${g.bunkerCards.getOrElse(next - 1) { "—" }}")
        }
        fun exile(out: String, how: String) {
            val pl = room.player(out)
            p["players/$out/alive"] = false
            // вигнанець одразу відкриває всі свої картки
            pl?.cards?.keys?.forEach { k -> p["players/$out/revealed/$k"] = true }
            p["game/lastOut"] = out
            p["game/phase"] = "result"
            p["game/ready"] = null
            p["game/voteNo"] = g.voteNo + 1
            log("${name(out)} стає вигнанцем ($how)")
        }

        when (g.phase) {
            "reveal" -> {
                if (!force && alive.any { mustReveal(it, g) }) return null
                p["game/phase"] = "discuss"
                p["game/ready"] = null
            }
            "discuss" -> {
                if (!force && waitingReady(room, g).isNotEmpty()) return null
                p["game/ready"] = null
                if (votesLeft(room, g) > 0) startVote() else endOfRound()
            }
            "vote" -> {
                val cands = g.candidates.filter { c -> alive.any { it.id == c } }.toSet()
                val valid = g.votes.filter { (v, t) -> room.player(v) != null && t in cands && t != v }
                val waiting = room.players.filter { voter -> voter.id !in valid && cands.any { it != voter.id } }
                if (!force && waiting.isNotEmpty()) return null
                val counts = cands.associateWith { c -> valid.values.count { it == c } }
                val max = counts.values.maxOrNull() ?: 0
                val leaders = counts.filter { it.value == max }.keys
                p["game/tally"] = counts.filter { it.value > 0 }
                when {
                    cands.isEmpty() -> endOfRound()
                    leaders.size == 1 -> exile(leaders.first(), "$max ${votesWord(max)}")
                    !g.revote -> {
                        p["game/candidates"] = leaders.associateWith { true }
                        p["game/votes"] = null
                        p["game/revote"] = true
                        log("Нічия: ${leaders.joinToString { name(it) }}. Хвилина на захист і переголосування")
                    }
                    else -> exile(leaders.random(rnd), "знову нічия — вирішив жереб")
                }
            }
            "result" -> {
                if (!force && waitingReady(room, g).isNotEmpty()) return null
                p["game/ready"] = null
                if (votesLeft(room, g) > 0) {
                    p["game/phase"] = "discuss"
                    p["game/votes"] = null
                    p["game/tally"] = null
                    p["game/revote"] = false
                    log("Раунд ${g.round}: друге голосування — спершу обговорення")
                } else endOfRound()
            }
            else -> return null
        }
        return p
    }

    /** Фінал: усі відкривають решту карток. */
    private fun finish(room: Room, p: MutableMap<String, Any?>) {
        p["status"] = "end"
        room.players.forEach { pl -> pl.cards.keys.forEach { k -> p["players/${pl.id}/revealed/$k"] = true } }
    }

    /** Для цілі «Відродження»: чи є серед тих, хто в бункері, чоловік і жінка. */
    fun hasCouple(survivors: List<Player>): Boolean {
        val bios = survivors.mapNotNull { Bio.parse(it.cards["bio"]) }
        return bios.any { it.male } && bios.any { !it.male }
    }
}
