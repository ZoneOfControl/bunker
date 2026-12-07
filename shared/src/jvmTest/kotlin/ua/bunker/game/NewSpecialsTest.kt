package ua.bunker.game

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Нові картки «Особливі умови». */
class NewSpecialsTest {
    private fun setup(card: String, phase: String = "discuss", reveal: List<String> = listOf("prof", "bio", "health", "bag", "phobia")): FakeDb {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby"))
        repeat(6) { db.patch(mapOf("players/p$it" to mapOf("name" to "Г$it", "joined" to it.toLong(), "alive" to true))) }
        db.patch(Logic.startGame(db.room(), Random(3)))
        db.patch(mapOf("game/round" to 3, "game/phase" to phase, "players/p0/cards/special" to card))
        db.room().players.forEach { p -> reveal.forEach { db.patch(mapOf("players/${p.id}/revealed/$it" to true)) } }
        return db
    }

    private fun ok(db: FakeDb, args: SpecialArgs = SpecialArgs()) {
        val res = Specials.play(db.room(), "p0", args, Random(5))
        assertNull(res.error, res.error)
        db.patch(res.patch!!)
        assertTrue(db.room().player("p0")!!.specialUsed)
    }

    private fun p(db: FakeDb, id: String) = db.room().player(id)!!

    @Test fun allNewCardsHaveTitlesAndUniqueIds() {
        assertEquals(Specials.deck.size, Specials.deck.map { it.id }.toSet().size)
        assertTrue(Specials.deck.all { it.title.isNotBlank() && it.text.isNotBlank() })
    }

    @Test fun phobiaCardsNotDealtWhenPhobiasOff() {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby", "opts" to mapOf("phobia" to false)))
        repeat(16) { db.patch(mapOf("players/p$it" to mapOf("name" to "Г$it", "joined" to it.toLong(), "alive" to true))) }
        repeat(6) { g ->
            db.patch(Logic.startGame(db.room(), Random(g)))
            assertTrue(db.room().players.none { it.special in Specials.phobiaCards })
        }
    }

    @Test fun therapyAndSpreadPanic() {
        var db = setup("therapy"); ok(db, SpecialArgs(target = "p0"))
        assertTrue(p(db, "p0").openKeys("phobia").isEmpty())
        db = setup("spread_panic"); val ph = p(db, "p0").cards["phobia"]
        ok(db, SpecialArgs(target = "p2"))
        assertNull(p(db, "p0").cards["phobia"]); assertEquals(ph, p(db, "p2").cards["phobia_2"])
    }

    @Test fun stashAndHobby() {
        var db = setup("hidden_stash"); ok(db); assertEquals(3, p(db, "p0").openKeys("bag").size)
        db = setup("second_hobby"); ok(db); assertEquals(1, p(db, "p0").openKeys("hobby").size)
    }

    @Test fun medicalCheckInterrogationConfession() {
        var db = setup("medical_check", reveal = listOf("prof"))
        ok(db, SpecialArgs(target = "p1")); assertEquals(listOf("health"), p(db, "p1").openKeys("health"))
        db = setup("interrogation", reveal = listOf("prof"))
        ok(db, SpecialArgs(target = "p1")); assertEquals(listOf("fact"), p(db, "p1").openKeys("fact"))
        db = setup("confession", reveal = listOf("prof"))
        ok(db); assertTrue(db.room().alive.all { it.openKeys("fact").isNotEmpty() })
        assertNotNull(Specials.play(setup("confession", reveal = listOf("fact")).room(), "p0", SpecialArgs()).error)
    }

    @Test fun amnesia() {
        val db = setup("amnesia", reveal = listOf("fact")); ok(db, SpecialArgs(target = "p3"))
        assertNull(p(db, "p3").cards["fact"])
    }

    @Test fun immunityAndRedirect() {
        var db = setup("immunity", phase = "vote"); ok(db)
        var r = db.room(); var g = r.game!!
        val cands = r.alive.map { it.id }.toSet()
        var c = Logic.count(r, g, mapOf("p1" to "p0", "p2" to "p0", "p3" to "p1"), cands)
        assertEquals(0, c["p0"]); assertEquals(1, c["p1"])

        db = setup("redirect", phase = "vote")
        db.patch(mapOf("game/candidates" to cands.associateWith { true }))
        ok(db, SpecialArgs(target = "p4"))
        r = db.room(); g = r.game!!
        c = Logic.count(r, g, mapOf("p1" to "p0", "p2" to "p0", "p3" to "p4"), cands)
        assertEquals(0, c["p0"]); assertEquals(3, c["p4"])
    }

    @Test fun slander() {
        val db = setup("slander"); ok(db, SpecialArgs(target = "p2"))
        assertEquals(1, db.room().game!!.extra["p2"])
    }

    @Test fun ageCards() {
        var db = setup("rejuvenation")
        val before = Bio.parse(p(db, "p0").cards["bio"])!!.age
        ok(db); assertEquals(maxOf(18, before - 20), Bio.parse(p(db, "p0").cards["bio"])!!.age)
        db = setup("old_age")
        val b1 = Bio.parse(p(db, "p1").cards["bio"])!!.age
        ok(db, SpecialArgs(target = "p1")); assertEquals(minOf(99, b1 + 30), Bio.parse(p(db, "p1").cards["bio"])!!.age)
    }

    @Test fun fertility() {
        val db = setup("fertility")
        db.patch(mapOf("players/p1/cards/bio" to "Жінка, 30 років, безплідна"))
        ok(db, SpecialArgs(target = "p1")); assertEquals("Жінка, 30 років", Code.uk(p(db, "p1").cards["bio"]))
    }

    @Test fun healAndContagion() {
        var db = setup("heal", reveal = listOf("prof")); ok(db)
        assertEquals("Ідеально здоровий", Code.uk(p(db, "p0").cards["health"])); assertTrue("health" in p(db, "p0").revealed)
        db = setup("contagion"); db.patch(mapOf("players/p0/cards/health" to "Астма (важка форма)"))
        ok(db, SpecialArgs(target = "p1")); assertEquals("Астма (важка форма)", p(db, "p1").cards["health"])
    }

    @Test fun scoutingAndSabotage() {
        var db = setup("scouting"); ok(db); assertEquals(1, db.room().game!!.bunkerExtra.size)
        db = setup("sabotage"); ok(db, SpecialArgs(bunker = "c0"))
        assertTrue("c0" in db.room().game!!.bunkerRemoved)
    }

    @Test fun swapProf() {
        val db = setup("swap_prof"); val a = p(db, "p0").cards["prof"]; val b = p(db, "p1").cards["prof"]
        ok(db, SpecialArgs(target = "p1"))
        assertEquals(b, p(db, "p0").cards["prof"]); assertEquals(a, p(db, "p1").cards["prof"])
    }
}
