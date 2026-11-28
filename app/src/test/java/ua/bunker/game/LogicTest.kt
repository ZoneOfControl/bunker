package ua.bunker.game

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Мінімальна імітація Firebase: застосовує multi-path PATCH до JSON-дерева. */
class FakeDb {
    var root = JSONObject()
    fun patch(p: Map<String, Any?>) {
        val body = toJson(p) as JSONObject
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
    fun room() = parseRoom("12345", JSONObject(root.toString()))
}

class LogicTest {
    private fun setup(n: Int): FakeDb {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby"))
        repeat(n) { db.patch(mapOf("players/p$it" to mapOf("name" to "Гравець$it", "joined" to it.toLong(), "alive" to true))) }
        db.patch(Logic.startGame(db.room(), Random(1)))
        return db
    }
    private fun tick(db: FakeDb, force: Boolean = false): Boolean {
        val p = Logic.advance(db.room(), force) ?: return false
        db.patch(p); return true
    }

    @Test fun fullGame() {
        val db = setup(6)
        var r = db.room()
        assertEquals("game", r.status)
        assertEquals(3, r.game!!.seats)
        assertEquals(7, r.players[0].cards.size)
        assertEquals(6, r.players.map { it.cards["prof"] }.toSet().size) // унікальні професії
        // раунд 1: можна відкрити тільки професію
        assertEquals(listOf("prof"), Logic.allowedToReveal(r.players[0], r.game!!))
        assertFalse(tick(db))
        var guard = 0
        while (db.room().status == "game" && guard++ < 200) {
            r = db.room(); val g = r.game!!
            when (g.phase) {
                "reveal" -> r.alive.forEach { p ->
                    Logic.allowedToReveal(p, g).firstOrNull()?.let { k ->
                        db.patch(mapOf("players/${p.id}/revealed/$k" to true, "players/${p.id}/revealedRound" to g.round)) }
                }
                "discuss", "result" -> r.alive.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
                "vote" -> {
                    // усі голосують проти першого кандидата (крім нього самого)
                    val target = g.candidates.sorted().first()
                    val alt = g.candidates.sorted()[1]
                    r.alive.forEach { db.patch(mapOf("game/votes/${it.id}" to if (it.id == target) alt else target)) }
                }
            }
            tick(db)
        }
        r = db.room()
        assertEquals("end", r.status)
        assertEquals(3, r.alive.size)
        assertTrue(r.game!!.log.last().startsWith("Гра завершена"))
        println(r.game!!.log.joinToString("\n"))
    }

    @Test fun tieThenRevoteThenNobody() {
        val db = setup(4)
        db.patch(mapOf("game/round" to 2, "game/phase" to "discuss"))
        db.room().alive.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
        assertTrue(tick(db)); assertEquals("vote", db.room().game!!.phase)
        // p0,p1 -> проти p2 ; p2,p3 -> проти p0  => нічия
        db.patch(mapOf("game/votes/p0" to "p2", "game/votes/p1" to "p2", "game/votes/p2" to "p0", "game/votes/p3" to "p0"))
        assertTrue(tick(db))
        var g = db.room().game!!
        assertTrue(g.revote); assertEquals(setOf("p0", "p2"), g.candidates); assertEquals("vote", g.phase)
        db.patch(mapOf("game/votes/p0" to "p2", "game/votes/p1" to "p2", "game/votes/p2" to "p0", "game/votes/p3" to "p0"))
        assertTrue(tick(db))
        g = db.room().game!!
        assertEquals("result", g.phase); assertNull(g.lastOut); assertEquals(4, db.room().alive.size)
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
    }
}
