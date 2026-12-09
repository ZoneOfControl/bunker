package ua.bunker.game

import org.junit.Assert.*
import org.junit.Test

class PresenceTest {
    private fun player(id: String, joined: Long) = Player(id, id, joined, true, emptyMap(), emptySet(), 0)
    private fun room(host: String, seen: Map<String, Long>) =
        Room("1", "", host, status = "game", players = listOf(player("a", 1), player("b", 2), player("c", 3)), game = null, seen = seen)

    @Test fun seenIsParsed() {
        val r = parseRoom("1", parseJsonObject("""{"host":"a","seen":{"a":1700000000000,"b":5}}"""))
        assertEquals(mapOf("a" to 1700000000000L, "b" to 5L), r.seen)
    }

    @Test fun silentPlayerBecomesAway() {
        val pr = Presence()
        var t = 0L
        var beat = 100L
        // a відзначається, b замовк
        while (t <= 40_000) { pr.observe(mapOf("a" to beat, "b" to 7), t); if (t % 10_000 == 0L) beat++; t += 1_200 }
        assertFalse(pr.isAway("a", t))
        assertTrue(pr.isAway("b", t))
        // старі версії без позначок — завжди «на зв'язку»
        assertFalse(pr.isAway("c", t))
    }

    @Test fun ownGapDoesNotMarkOthersAway() {
        val pr = Presence()
        pr.observe(mapOf("a" to 1, "b" to 1), 0)
        pr.observe(mapOf("a" to 1, "b" to 1), 1_200)
        // ми самі 2 хвилини були без зв'язку
        pr.observe(mapOf("a" to 1, "b" to 1), 121_200)
        assertFalse(pr.isAway("a", 122_400))
        assertFalse(pr.isAway("b", 122_400))
    }

    @Test fun nextOnlinePlayerTakesHost() {
        val pr = Presence()
        var t = 0L
        while (t <= 50_000) { pr.observe(mapOf("a" to 1, "b" to t / 10_000, "c" to t / 10_000), t); t += 1_200 }
        val r = room("a", mapOf("a" to 1, "b" to 5, "c" to 5))
        assertTrue(pr.shouldTakeHost(r, "b", t))
        assertFalse(pr.shouldTakeHost(r, "c", t))
    }

    @Test fun hostOfOldVersionIsNeverReplaced() {
        val pr = Presence()
        var t = 0L
        while (t <= 60_000) { pr.observe(mapOf("b" to t / 10_000), t); t += 1_200 }
        assertFalse(pr.shouldTakeHost(room("a", mapOf("b" to 6)), "b", t))
    }

    @Test fun hostIsKeptWhileAlive() {
        val pr = Presence()
        var t = 0L
        while (t <= 60_000) { pr.observe(mapOf("a" to t / 10_000, "b" to t / 10_000), t); t += 1_200 }
        assertFalse(pr.shouldTakeHost(room("a", mapOf("a" to 6, "b" to 6)), "b", t))
    }
}
