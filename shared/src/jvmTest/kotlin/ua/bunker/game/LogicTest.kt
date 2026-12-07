package ua.bunker.game

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assert.assertFalse
import org.junit.Test
import kotlin.random.Random

/** Мінімальна імітація Firebase: застосовує multi-path PATCH до JSON-дерева. */
class FakeDb {
    var root = JSONObject()
    fun patch(p: Map<String, Any?>) {
        // як і Firebase: не можна писати шлях і його нащадка в одному запиті
        val keys = p.keys
        for (k in keys) for (o in keys) assertFalse("PATCH з перекриттям: $k і $o", o != k && o.startsWith("$k/"))
        val body = JSONObject(toJson(p).toString())
        for (k in body.keys()) {
            val parts = k.split("/")
            var o = root
            for (seg in parts.dropLast(1)) {
                o = o.optJSONObject(seg) ?: JSONObject().also { n -> o.put(seg, n) }
            }
            val v = body.get(k)
            if (v == JSONObject.NULL) o.remove(parts.last()) else o.put(parts.last(), JSONObject(JSONObject().put("x", v).toString()).get("x"))
        }
    }
    fun room() = parseRoom("12345", parseJsonObject(root.toString()))
}

class LogicTest {
    private fun setup(n: Int, seed: Int = 1): FakeDb {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby"))
        repeat(n) { db.patch(mapOf("players/p$it" to mapOf("name" to "Гравець$it", "joined" to it.toLong(), "alive" to true))) }
        db.patch(Logic.startGame(db.room(), Random(seed)))
        return db
    }
    private fun tick(db: FakeDb, force: Boolean = false): Boolean {
        val p = Logic.advance(db.room(), force, Random(7)) ?: return false
        db.patch(p); return true
    }

    /** Грає партію до кінця: усі персонажі (і вигнанці) голосують проти першого живого кандидата. */
    private fun playToEnd(db: FakeDb): List<Int> {
        val exiledInRound = MutableList(Logic.ROUNDS + 1) { 0 }
        var guard = 0
        while (db.room().status == "game" && guard++ < 500) {
            val r = db.room(); val g = r.game!!
            when (g.phase) {
                "reveal" -> r.alive.forEach { p ->
                    Logic.allowedToReveal(p, g).firstOrNull()?.let { k ->
                        db.patch(mapOf("players/${p.id}/revealed/$k" to true, "players/${p.id}/revealedRound" to g.round)) }
                }
                "discuss", "result" -> r.humans.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
                "vote" -> {
                    val c = g.candidates.sorted()
                    r.players.forEach { db.patch(mapOf("game/votes/${it.id}" to if (it.id == c[0]) c[1] else c[0])) }
                }
            }
            val before = r.alive.size
            tick(db)
            val after = db.room()
            exiledInRound[g.round] += before - after.alive.size
        }
        return exiledInRound
    }

    @Test fun roundTableMatchesBooklet() {
        val exiles = mapOf(4 to 2, 5 to 3, 6 to 3, 7 to 4, 8 to 4, 9 to 5, 10 to 5, 11 to 6, 12 to 6, 13 to 7, 14 to 7, 15 to 8, 16 to 8)
        for ((n, e) in exiles) {
            assertEquals("вигнанців для $n", e, (1..5).sumOf { Logic.votesInRound(it, n) })
            assertEquals("місць для $n", n - e, Logic.seatsFor(n))
        }
        assertEquals(0, Logic.votesInRound(1, 16))
    }

    @Test fun fullGamesForEveryPlayerCount() {
        for (n in 2..16) {
            val db = setup(n)
            val start = db.room()
            val total = if (n <= 3) n * 2 else n
            assertEquals("персонажів для $n", total, start.players.size)
            assertEquals(total, start.game!!.total)
            assertEquals(if (total >= 8) "revival" else "rescue", start.game!!.goal)
            assertEquals(8, start.players[0].cards.size) // 7 карток + особливі умови
            val perRound = playToEnd(db)
            val r = db.room()
            assertEquals("end", r.status)
            assertEquals("раунд у кінці для $n", 5, r.game!!.round)
            assertEquals("в укритті для $n", Logic.seatsFor(total), r.alive.size)
            for (round in 1..5) assertEquals("вигнано в раунді $round для $n", Logic.votesInRound(round, total), perRound[round])
            // у фіналі всі картки відкриті
            assertTrue(r.players.all { it.revealed.size == it.cards.size - 1 && SPECIAL !in it.revealed })
        }
    }

    @Test fun twoPlayersGetTwoCharactersEach() {
        val r = setup(2).room()
        assertEquals(listOf("p0", "p0-2", "p1", "p1-2"), r.players.map { it.id }.sorted())
        assertEquals("p0", r.player("p0-2")!!.owner)
        assertEquals(2, r.humans.size)
        assertEquals(2, r.game!!.seats)
        assertEquals(4, r.players.map { it.cards["prof"] }.toSet().size)
    }

    @Test fun exileRevealsAllAndStillVotes() {
        val db = setup(7)
        db.patch(mapOf("game/round" to 2, "game/phase" to "discuss"))
        db.room().humans.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
        assertTrue(tick(db)); assertEquals("vote", db.room().game!!.phase)
        db.room().players.forEach { db.patch(mapOf("game/votes/${it.id}" to if (it.id == "p3") "p4" else "p3")) }
        assertTrue(tick(db))
        var r = db.room()
        assertFalse(r.player("p3")!!.alive)
        assertEquals(7, r.player("p3")!!.revealed.size); assertFalse(SPECIAL in r.player("p3")!!.revealed)
        // наступне голосування: чекаємо й на вигнанця p3
        db.patch(mapOf("game/round" to 3, "game/phase" to "discuss", "game/voteNo" to 0))
        r.humans.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
        assertTrue(tick(db))
        r = db.room()
        assertFalse("p3" in r.game!!.candidates)
        assertTrue(r.player("p3")!! in Logic.waitingVoters(r, r.game!!))
        // вигнанець не відкриває карток
        assertFalse(Logic.mustReveal(r.player("p3")!!, r.game!!.copy(round = 4, phase = "reveal")))
    }

    @Test fun tieThenRevoteThenLot() {
        val db = setup(5)
        db.patch(mapOf("game/round" to 3, "game/phase" to "discuss"))
        db.room().humans.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
        assertTrue(tick(db)); assertEquals("vote", db.room().game!!.phase)
        val tie = mapOf("p0" to "p2", "p1" to "p2", "p2" to "p0", "p3" to "p0", "p4" to "p1")
        db.patch(tie.mapKeys { "game/votes/${it.key}" })
        assertTrue(tick(db))
        val g = db.room().game!!
        assertTrue(g.revote); assertEquals(setOf("p0", "p2"), g.candidates)
        // знову 2:2, p4 не голосує (ведучий натискає «Не чекати»)
        db.patch(mapOf("game/votes/p0" to "p2", "game/votes/p1" to "p2", "game/votes/p2" to "p0", "game/votes/p3" to "p0"))
        assertFalse(tick(db))
        assertTrue(tick(db, force = true))
        val r = db.room()
        assertEquals("result", r.game!!.phase)
        assertNotNull(r.game!!.lastOut)
        assertTrue(r.game!!.lastOut in setOf("p0", "p2"))
        assertTrue(r.logLines().last().contains("жереб"))
    }

    @Test fun hostSkip() {
        val db = setup(3)
        assertFalse(tick(db))
        assertTrue(tick(db, force = true))
        assertEquals("discuss", db.room().game!!.phase)
    }

    @Test fun ukrainianWords() {
        assertEquals("рік", Cards.years(21)); assertEquals("років", Cards.years(11)); assertEquals("роки", Cards.years(34))
        assertEquals("місця", Logic.placesWord(3)); assertEquals("місць", Logic.placesWord(5))
        assertEquals("персонажі", Logic.charsWord(4)); assertEquals("персонажів", Logic.charsWord(6))
    }

    @Test fun couple() {
        fun pl(bio: String) = Player("x", "x", 0, true, mapOf("bio" to bio), emptySet(), 0)
        assertTrue(Logic.hasCouple(listOf(pl("Чоловік, 30 років"), pl("Жінка, 25 років"))))
        assertFalse(Logic.hasCouple(listOf(pl("Чоловік, 30 років"), pl("Чоловік, 25 років"))))
    }
}
