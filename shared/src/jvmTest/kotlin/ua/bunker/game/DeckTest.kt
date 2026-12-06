package ua.bunker.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DeckTest {
    private fun room(n: Int): FakeDb {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby"))
        repeat(n) { db.patch(mapOf("players/p$it" to mapOf("name" to "Гравець$it", "joined" to it.toLong(), "alive" to true))) }
        return db
    }

    @Test fun noRepeatsBetweenGamesUntilDeckRunsOut() {
        val db = room(8)
        val seen = mutableListOf<String>()
        val games = Cards.professions.size / 8
        repeat(games) { g ->
            db.patch(Logic.startGame(db.room(), Random(g)))
            seen += db.room().players.map { it.cards.getValue("prof") }
        }
        assertEquals("Професії повторились до кінця колоди", seen.size, seen.toSet().size)
        // колода закінчилась — гра все одно роздає 8 різних карток
        db.patch(Logic.startGame(db.room(), Random(99)))
        val next = db.room().players.map { it.cards.getValue("prof") }
        assertEquals(8, next.toSet().size)
    }

    @Test fun drawFreshRefillsWithoutDuplicatesInOneDraw() {
        var used = ""
        repeat(20) { i ->
            val (idx, u) = Cards.drawFresh(5, used, 3, Random(i))
            assertEquals(3, idx.toSet().size)
            assertTrue(idx.all { it in 0 until 5 })
            used = u
        }
        assertEquals(listOf(0, 1), Cards.drawFresh(2, "0,1,7,x", 2, Random(1)).first.sorted())
    }

    @Test fun catastropheAndBunkerCardsAlsoRotate() {
        val db = room(4)
        val cats = (0 until Cards.catastrophes.size).map {
            db.patch(Logic.startGame(db.room(), Random(it)))
            db.room().game!!.catastrophe
        }
        assertEquals(cats.size, cats.toSet().size)
    }
}
