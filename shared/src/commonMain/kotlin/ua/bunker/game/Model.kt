package ua.bunker.game

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
    /** Чи вже зіграна картка «Особливі умови». */
    val specialUsed: Boolean = false,
    /** Хто голосував за вигнання цього персонажа. */
    val exiledBy: Set<String> = emptySet(),
) {
    val isHuman get() = owner == id
    val special: String? get() = cards[SPECIAL]

    /** Ключі відкритих карток категорії [cat] (основна та додаткові «fact_2»). */
    fun openKeys(cat: String) = cards.keys.filter { baseKey(it) == cat && it in revealed }.sorted()
    fun closedKeys(cat: String) = cards.keys.filter { baseKey(it) == cat && it !in revealed }.sorted()

    /** Усі картки персонажа для показу: (ключ, назва категорії, текст поточною мовою) у порядку категорій. */
    fun shownCards(): List<Triple<String, String, String>> =
        cards.filterKeys { it != SPECIAL }.entries
            .sortedWith(compareBy({ CATEGORY_KEYS.indexOf(baseKey(it.key)) }, { it.key }))
            .map { Triple(it.key, categoryLabel(baseKey(it.key)), Code.show(it.value)) }

    /** Текст картки [key] поточною мовою. */
    fun cardText(key: String): String = Code.show(cards[key])
    fun hidden(): List<String> = CATEGORY_KEYS.filter { it in cards && it !in revealed }
}

const val SPECIAL = "special"
/** «fact_2» → «fact» (у ключах Firebase не можна «#»). */
fun baseKey(key: String) = key.substringBefore('_')

/** Модифікатор від зіграної картки. [vote] = -1 — діє весь раунд. */
data class Mod(val type: String, val who: String, val target: String, val round: Int, val vote: Int)

data class Game(
    val catastrophe: String,
    val catastropheText: String,
    val bunker: List<String>,
    /** 5 карток укриття: щораунду відкривається наступна. */
    val bunkerCards: List<String>,
    val seats: Int,
    /** Скільки персонажів почало гру (за цим числом — таблиця раундів). */
    val total: Int,
    /** Ціль: rescue — Порятунок, revival — Відродження (8+ персонажів). */
    val goal: String,
    /** Скільки голосувань уже пройшло в поточному раунді. */
    val voteNo: Int,
    val banned: Map<String, String> = emptyMap(),
    val lastVotes: Map<String, String> = emptyMap(),
    val lastCandidates: Set<String> = emptySet(),
    val undoOut: String? = null,
    val undoRevealed: Set<String> = emptySet(),
    val forcedCat: String? = null,
    val forcedRound: Int = 0,
    val silenceRound: Int = 0,
    val lastSpecial: String? = null,
    /** Додаткові картки укриття (від «Дослідили місцевість»), ключі x0, x1… */
    val bunkerExtra: Map<String, String> = emptyMap(),
    /** Вилучені картки укриття (c0…, x0…). */
    val bunkerRemoved: Set<String> = emptySet(),
    /** Хто привласнив картку укриття (ключ → id персонажа). */
    val bunkerOwner: Map<String, String> = emptyMap(),
    val miracle: String? = null,
    /** Додаткові голоси проти персонажа в наступному голосуванні («Чорна мітка»). */
    val extra: Map<String, Int> = emptyMap(),
    val mods: List<Mod> = emptyList(),
    /** Спільний таймер: старт (мс), тривалість (с), підпис. */
    val timerAt: Long = 0,
    val timerSecs: Int = 0,
    val timerLabel: String = "",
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
    /** Назва кімнати: код «~room:3:7» (див. [RoomNames]) або текст зі старих версій. */
    val name: String,
    val host: String,
    /** Налаштування кімнати: чи грати з фобіями та особливими умовами. */
    val phobias: Boolean = true,
    val specials: Boolean = true,
    /** Які картки вже були в цій кімнаті: колода → індекси через кому. */
    val used: Map<String, String> = emptyMap(),
    val status: String, // lobby | game | end
    val players: List<Player>,
    val game: Game?,
    /** Коли пристрій кожного гравця востаннє відзначився (час сервера), див. [Presence]. */
    val seen: Map<String, Long> = emptyMap(),
    /** Платні розширення, з якими грає кімната (id з [Packs]). Обирає той, хто створив кімнату. */
    val packs: List<String> = emptyList(),
) {
    fun player(id: String?) = players.firstOrNull { it.id == id }
    /** Назва кімнати поточною мовою. */
    val title: String get() = Code.show(name)
    val alive get() = players.filter { it.alive }
    val humans get() = players.filter { it.isHuman }
    fun charsOf(owner: String?) = players.filter { it.owner == owner }
}

// ---------- JSON ----------

private fun JsonObject?.keysList(): List<String> = this?.keys?.toList() ?: emptyList()

private fun JsonObject?.trueKeys(): Set<String> =
    keysList().filter { this!!.optBoolean(it, false) }.toSet()

private fun JsonObject?.strMap(): Map<String, String> =
    keysList().associateWith { this!!.optString(it) }

fun parseRoom(code: String, o: JsonObject): Room {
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
            specialUsed = p.optBoolean("specialUsed", false),
            exiledBy = p.optJSONObject("exiledBy").trueKeys(),
        )
    }.sortedWith(compareBy({ it.joined }, { it.id }))

    val g = o.optJSONObject("game")
    val game = g?.let {
        val logObj = it.optJSONObject("log")
        val tallyObj = it.optJSONObject("tally")
        fun list(key: String): List<String> = when (val b = it[key]) {
            is JsonArray -> b.map { (it as? JsonPrimitive)?.content ?: it.toString() }
            is JsonObject -> b.keysList().sorted().map { k -> b.optString(k) }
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
            banned = it.optJSONObject("banned").strMap(),
            lastVotes = it.optJSONObject("lastVotes").strMap(),
            lastCandidates = it.optJSONObject("lastCandidates").trueKeys(),
            undoOut = it.optJSONObject("undo")?.optString("out", "")?.ifEmpty { null },
            undoRevealed = it.optJSONObject("undo")?.optJSONObject("revealed").trueKeys(),
            forcedCat = it.optJSONObject("forced")?.optString("cat", "")?.ifEmpty { null },
            forcedRound = it.optJSONObject("forced")?.optInt("round", 0) ?: 0,
            silenceRound = it.optInt("silence", 0),
            lastSpecial = it.optString("lastSpecial", "").ifEmpty { null },
            bunkerExtra = it.optJSONObject("bunkerExtra").strMap(),
            bunkerRemoved = it.optJSONObject("bunkerRemoved").trueKeys(),
            bunkerOwner = it.optJSONObject("bunkerOwner").strMap(),
            miracle = it.optString("miracle", "").ifEmpty { null },
            extra = it.optJSONObject("extra").let { e -> e.keysList().associateWith { k -> e!!.optInt(k) } },
            timerAt = it.optJSONObject("timer")?.optLong("at", 0) ?: 0,
            timerSecs = it.optJSONObject("timer")?.optInt("secs", 0) ?: 0,
            timerLabel = it.optJSONObject("timer")?.optString("label", "") ?: "",
            mods = it.optJSONObject("mods").let { m -> m.keysList().sorted().mapNotNull { k ->
                m!!.optJSONObject(k)?.let { x -> Mod(x.optString("type"), x.optString("who"), x.optString("target"), x.optInt("round"), x.optInt("vote", -1)) }
            } },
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
    val opts = o.optJSONObject("opts")
    return Room(code, o.optString("name", ""), o.optString("host"),
        opts?.optBoolean("phobia", true) ?: true, opts?.optBoolean("special", true) ?: true,
        o.optJSONObject("used").strMap(), o.optString("status", "lobby"), players, game,
        o.optJSONObject("seen").let { s -> s.keysList().associateWith { k -> s!!.optLong(k) } },
        Packs.parse(opts?.optString("packs", "")))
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

    /** Місць в укритті: половина персонажів (2 для 4–5, 3 для 6–7 …). */
    fun seatsFor(total: Int) = maxOf(1, total / 2)

    /** Для 2–3 гравців кожен грає двома персонажами (як у грі на 4 або 6). */
    fun twoCharacters(humans: Int) = humans in 2..3

    fun startGame(room: Room, rnd: Random = Random.Default): Map<String, Any?> {
        val p = mutableMapOf<String, Any?>()
        val humans = room.humans
        // прибрати других персонажів з минулої гри
        room.players.filter { !it.isHuman }.forEach { p["players/${it.id}"] = null }
        val chars = mutableListOf<String>()
        val second = mutableMapOf<String, Map<String, Any?>>()
        humans.forEach { h ->
            chars += h.id
            if (twoCharacters(humans.size)) {
                val id2 = "${h.id}-2"
                chars += id2
                second[id2] = mapOf(
                    "name" to "${h.name} · 2", "owner" to h.id, "joined" to h.joined,
                    "look" to Look.random(rnd).encode(),
                )
            }
        }
        val total = chars.size
        val seats = seatsFor(total)
        val goal = if (total >= 8) "revival" else "rescue"
        val used = room.used
        val newUsed = mutableMapOf<String, String>()
        val (catIdx, catUsed) = Cards.drawFresh(Cards.catastrophes.size, used["cat"], 1, rnd)
        newUsed["cat"] = catUsed
        val cat = Code.card("cat", catIdx[0])
        val area = (rnd.nextInt(3, 21) * 10)
        val bunker = listOf(
            Code.area(area),
            Code.card("stay", rnd.nextInt(Cards.stayDurations.size)),
            Code.card("food", rnd.nextInt(Cards.foodSupplies.size)),
        )
        val (bIdx, bUsed) = Cards.drawFresh(Cards.bunkerFeatures.size, used["bunker"], BUNKER_CARDS, rnd)
        newUsed["bunker"] = bUsed
        val bunkerCards = bIdx.map { Code.card("bf", it) }
        val dealt = Cards.deal(chars, rnd, used, room.phobias, Packs.extra(room.packs))
        // фобії та особливі умови, вимкнені в кімнаті, не «згоряють» у колоді
        newUsed += dealt.used.filterKeys { (it != "phobia" || room.phobias) && (it != SPECIAL || room.specials) }
        newUsed.forEach { (k, v) -> p["used/$k"] = v }
        val deal = dealt.cards.mapValues { (_, c) ->
            c.filterKeys { (it != "phobia" || room.phobias) && (it != SPECIAL || room.specials) }
        }
        p["status"] = "game"
        p["game"] = mapOf(
            "catastrophe" to cat,
            "catastropheText" to cat,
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
                "e0000" to LogText.entry("start", cat, seats, total, if (twoCharacters(humans.size)) 1 else 0, goal),
                "e0001" to LogText.entry("round", 1, bunkerCards[0]),
            ),
        )
        // Firebase не приймає в одному PATCH шлях і його нащадка, тож другого персонажа пишемо цілим об'єктом
        second.forEach { (id, base) ->
            p["players/$id"] = base + mapOf("cards" to deal[id], "alive" to true, "revealedRound" to 0)
        }
        for (id in chars.filter { it !in second }) {
            p["players/$id/cards"] = deal[id]
            p["players/$id/alive"] = true
            p["players/$id/revealed"] = null
            p["players/$id/revealedRound"] = 0
        }
        return p
    }

    fun goalTitle(goal: String) = if (goal == "revival")
        tr("Revival", "Відродження", "Возрождение", "Wiedergeburt", "Renacimiento", "Rinascita", "Renascimento")
    else tr("Rescue", "Порятунок", "Спасение", "Rettung", "Salvación", "Salvezza", "Salvação")

    fun placesWord(n: Int) = plural(n, "place" to "places", Triple("місце", "місця", "місць"), Triple("место", "места", "мест"),
        "Platz" to "Plätze", "plaza" to "plazas", "posto" to "posti", "vaga" to "vagas")
    fun charsWord(n: Int) = plural(n, "character" to "characters", Triple("персонажа", "персонажі", "персонажів"), Triple("персонажа", "персонажа", "персонажей"),
        "Figur" to "Figuren", "personaje" to "personajes", "personaggio" to "personaggi", "personagem" to "personagens")

    /** «3 голоси» поточною мовою. */
    fun votesText(n: Int) = "$n " + plural(n, "vote" to "votes", Triple("голос", "голоси", "голосів"), Triple("голос", "голоса", "голосов"),
        "Stimme" to "Stimmen", "voto" to "votos", "voto" to "voti", "voto" to "votos")

    /** Чи персонаж має що відкрити в цьому раунді. Вигнанці не відкривають. */
    fun mustReveal(p: Player, g: Game): Boolean =
        p.alive && p.revealedRound < g.round && allowedToReveal(p, g).isNotEmpty()

    /** Які картки дозволено відкрити: у 1-му раунді — тільки професію. */
    fun allowedToReveal(p: Player, g: Game): List<String> {
        if (!p.alive || p.revealedRound >= g.round || g.round > ROUNDS) return emptyList()
        val hidden = p.hidden()
        if (g.round == 1 && "prof" in hidden) return listOf("prof")
        // «Влучний запит»: до кінця раунду відкривають обрану категорію, якщо вона ще закрита
        val forced = g.forcedCat
        if (forced != null && g.forcedRound == g.round && forced in hidden) return listOf(forced)
        return hidden
    }

    private fun modActive(m: Mod, g: Game) = m.round == g.round && (m.vote == -1 || m.vote == g.voteNo)

    /** Проти кого цей персонаж може голосувати зараз. */
    fun allowedTargets(voter: Player, room: Room): Set<String> {
        val g = room.game ?: return emptySet()
        val noFriends = g.mods.filter { it.type == "friend" && it.who == voter.id && modActive(it, g) }.map { it.target }.toSet()
        return g.candidates.filter { c ->
            c != voter.id && room.player(c)?.alive == true && g.banned[voter.id] != c && c !in noFriends
        }.toSet()
    }

    /** Підрахунок голосів з урахуванням особливих умов. */
    fun count(room: Room, g: Game, votes: Map<String, String>, cands: Set<String>): Map<String, Int> {
        val active = g.mods.filter { modActive(it, g) }
        val ignored = active.filter { it.type == "ignore" }.map { it.who }.toSet()
        val loud = active.filter { it.type == "loud" }.map { it.who }.toSet()
        val doubled = active.filter { it.type == "mul" }.map { it.target }.toSet()
        val counts = cands.associateWith { 0 }.toMutableMap()
        votes.forEach { (v, t) -> if (v !in ignored && t in counts) counts[t] = counts[t]!! + if (v in loud) 2 else 1 }
        for (t in cands) {
            if (t in doubled) counts[t] = counts[t]!! * 2
            counts[t] = counts[t]!! + (g.extra[t] ?: 0)
        }
        // «Перевести стрілки»: голоси проти того, хто зіграв, переходять на ціль
        active.filter { it.type == "redirect" && it.who in counts && it.target in counts }.forEach { m ->
            counts[m.target] = counts[m.target]!! + counts[m.who]!!
            counts[m.who] = 0
        }
        // «Недоторканність»
        active.filter { it.type == "immune" && it.who in counts }.forEach { counts[it.who] = 0 }
        return counts
    }

    /** Ціль досягнута? Порятунок — хтось в укритті; Відродження — ще й пара або «непорочне зачаття». */
    fun goalReached(g: Game, survivors: List<Player>): Boolean =
        survivors.isNotEmpty() && (g.goal != "revival" || hasCouple(survivors) || survivors.any { it.id == g.miracle })

    /** Скільки ще голосувань лишилось у поточному раунді. */
    fun votesLeft(room: Room, g: Game): Int =
        if (room.alive.size <= g.seats) 0 else maxOf(0, votesInRound(g.round, g.total) - g.voteNo)

    /** Хто ще не проголосував: голосують усі персонажі, включно з вигнанцями. */
    fun waitingVoters(room: Room, g: Game): List<Player> =
        room.players.filter { v -> g.votes[v.id] !in allowedTargets(v, room) && allowedTargets(v, room).isNotEmpty() }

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
        fun log(s: String) { p[pad4("game/log/e", logN++)] = s }
        fun startVote() {
            p["game/phase"] = "vote"
            p["game/votes"] = null
            p["game/tally"] = null
            p["game/revote"] = false
            p["game/lastOut"] = null
            p["game/candidates"] = alive.associate { it.id to true }
            p["game/banned"] = null
            val n = votesInRound(g.round, g.total)
            log(LogText.entry("vote", g.round, g.voteNo + 1, n))
        }
        fun endOfRound() {
            p["game/ready"] = null
            if (g.round >= ROUNDS) {
                finish(room, p); log(LogText.entry("end", alive.joinToString(",") { it.id }))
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
            log(LogText.entry("round", next, g.bunkerCards.getOrElse(next - 1) { "" }))
        }
        /** [how]: «votes» (з [max] голосами) або «lot» — жереб. */
        fun exile(out: String, how: String, max: Int, valid: Map<String, String>, cands: Set<String>) {
            val pl = room.player(out)
            p["players/$out/alive"] = false
            // вигнанець одразу відкриває всі свої картки (крім «Особливих умов»)
            pl?.cards?.keys?.filter { it != SPECIAL }?.forEach { k -> p["players/$out/revealed/$k"] = true }
            p["players/$out/exiledBy"] = valid.filterValues { it == out }.keys.associateWith { true }.ifEmpty { null }
            // для «Плану Б»: що повернути, якщо вигнання скасують
            p["game/undo"] = mapOf("out" to out, "revealed" to (pl?.revealed ?: emptySet()).associateWith { true })
            p["game/lastCandidates"] = cands.associateWith { true }
            p["game/lastOut"] = out
            p["game/phase"] = "result"
            p["game/ready"] = null
            p["game/voteNo"] = g.voteNo + 1
            log(LogText.entry("exile", out, how, max))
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
                val valid = g.votes.filter { (v, t) -> room.player(v)?.let { t in allowedTargets(it, room) } == true }
                if (!force && waitingVoters(room, g).isNotEmpty()) return null
                val counts = count(room, g, valid, cands)
                p["game/lastVotes"] = valid.ifEmpty { null }
                p["game/extra"] = null
                val max = counts.values.maxOrNull() ?: 0
                val leaders = counts.filter { it.value == max }.keys
                p["game/tally"] = counts.filter { it.value > 0 }
                when {
                    cands.isEmpty() -> endOfRound()
                    leaders.size == 1 -> exile(leaders.first(), "votes", max, valid, cands)
                    !g.revote -> {
                        p["game/candidates"] = leaders.associateWith { true }
                        p["game/votes"] = null
                        p["game/revote"] = true
                        log(LogText.entry("tie", leaders.joinToString(",")))
                    }
                    else -> exile(leaders.random(rnd), "lot", max, valid, cands)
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
                    log(LogText.entry("second", g.round))
                } else endOfRound()
            }
            else -> return null
        }
        return p
    }

    /** Фінал: усі відкривають решту карток. */
    private fun finish(room: Room, p: MutableMap<String, Any?>) {
        p["status"] = "end"
        room.players.forEach { pl -> pl.cards.keys.filter { it != SPECIAL }.forEach { k -> p["players/${pl.id}/revealed/$k"] = true } }
    }

    /** Для цілі «Відродження»: чи є серед тих, хто в укритті, чоловік і жінка. */
    fun hasCouple(survivors: List<Player>): Boolean {
        val bios = survivors.flatMap { s -> s.cards.filterKeys { baseKey(it) == "bio" }.values.mapNotNull { Bio.parse(it) } }
        return bios.any { it.male } && bios.any { !it.male }
    }
}
