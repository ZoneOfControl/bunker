package ua.bunker.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PacksTest {
    private fun room(n: Int, packs: String?): FakeDb {
        val db = FakeDb()
        val opts = mutableMapOf<String, Any?>("phobia" to true, "special" to true)
        if (packs != null) opts["packs"] = packs
        db.patch(mapOf("host" to "p0", "status" to "lobby", "opts" to opts))
        repeat(n) { db.patch(mapOf("players/p$it" to mapOf("name" to "Гравець$it", "joined" to it.toLong(), "alive" to true))) }
        return db
    }

    @Test fun packIdsAndCodesAreSane() {
        assertEquals(Packs.all.size, Packs.all.map { it.id }.toSet().size)
        assertEquals(Packs.all.size, Packs.all.map { it.productId }.toSet().size)
        Packs.all.forEach { p ->
            assertTrue(p.id.matches(Regex("[a-z0-9]+")))
            assertTrue(Packs.PACK_CATEGORIES.containsAll(p.cards.keys))
        }
        assertEquals(listOf("ext1"), Packs.parse("ext1, nope,ext1"))
        assertEquals(emptyList<String>(), Packs.parse(null))
    }

    @Test fun packCardsShowInEveryLanguage() {
        val c = Packs.code("ext1", "prof", 0)
        assertEquals("~prof:ext1.0", c)
        assertEquals("prof", Code.kind(c))
        assertEquals(Packs.EXT1.cards.getValue("prof")[0].uk, Code.showIn(c, Lang.UK))
        assertEquals(Packs.EXT1.cards.getValue("prof")[0].en, Code.showIn(c, Lang.DE)) // немає перекладу — англійською
        assertFalse(Code.showIn(c, Lang.ELF).startsWith("~"))
        assertNull(Packs.text("~prof:3", Lang.UK))
        assertNull(Packs.text("~prof:zzz.0", Lang.UK))
        // базові картки не змінились
        assertEquals(Cards.professions[3], Code.showIn("~prof:3", Lang.UK))
    }

    @Test fun roomWithoutPacksNeverGetsPackCards() {
        val db = room(8, null)
        repeat(30) { g ->
            db.patch(Logic.startGame(db.room(), Random(g)))
            db.room().players.flatMap { it.cards.values }.forEach { assertNull(Packs.text(it, Lang.UK)) }
        }
    }

    @Test fun roomWithPackDealsPackCardsAndStillNoRepeats() {
        val db = room(8, "ext1")
        assertEquals(listOf("ext1"), db.room().packs)
        val profs = mutableListOf<String>()
        val total = Cards.professions.size + Packs.EXT1.cards.getValue("prof").size
        repeat(total / 8) { g ->
            db.patch(Logic.startGame(db.room(), Random(g)))
            profs += db.room().players.map { it.cards.getValue("prof") }
        }
        assertEquals(profs.size, profs.toSet().size)
        // за майже всю колоду картки розширення обов'язково трапляються
        assertTrue(profs.any { Packs.text(it, Lang.UK) != null })
    }

    @Test fun specialsDrawFromPacksToo() {
        val db = room(4, "ext1")
        db.patch(Logic.startGame(db.room(), Random(1)))
        val pool = Specials.unused(db.room(), "prof")
        assertTrue(Packs.EXT1.cards.getValue("prof").indices.all { Packs.code("ext1", "prof", it) in pool })
    }
}
