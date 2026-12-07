package ua.bunker.game

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SpecialsTest {
    /** 6 гравців, раунд 3, у всіх відкриті професія, біологія, здоров'я, багаж, факт; у p0 картка [card]. */
    private fun setup(card: String, phase: String = "discuss"): FakeDb {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby"))
        repeat(6) { db.patch(mapOf("players/p$it" to mapOf("name" to "Г$it", "joined" to it.toLong(), "alive" to true))) }
        db.patch(Logic.startGame(db.room(), Random(3)))
        db.patch(mapOf("game/round" to 3, "game/phase" to phase, "players/p0/cards/special" to card))
        db.room().players.forEach { p ->
            listOf("prof", "bio", "health", "bag", "fact").forEach { db.patch(mapOf("players/${p.id}/revealed/$it" to true)) }
        }
        return db
    }

    private fun play(db: FakeDb, args: SpecialArgs = SpecialArgs(), who: String = "p0"): SpecialResult {
        val r = Specials.play(db.room(), who, args, Random(5))
        r.patch?.let { db.patch(it) }
        return r
    }

    private fun ok(db: FakeDb, args: SpecialArgs = SpecialArgs()) {
        val res = play(db, args)
        assertNull(res.error, res.error)
        val r = db.room()
        assertTrue(r.player("p0")!!.specialUsed)
        assertTrue(isCardLog(r.game!!.log.last()))
    }

    @Test fun everyCardIsDealtAndUnique() {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby"))
        repeat(16) { db.patch(mapOf("players/p$it" to mapOf("name" to "Г$it", "joined" to it.toLong(), "alive" to true))) }
        db.patch(Logic.startGame(db.room(), Random(1)))
        val sp = db.room().players.map { it.special }
        assertEquals(16, sp.toSet().size)
        assertTrue(sp.all { Specials.card(it) != null })
        assertEquals(50, Specials.deck.size)
    }

    @Test fun cannotPlayTwice() {
        val db = setup("loud"); ok(db)
        assertNotNull(play(db).error)
    }

    @Test fun pills() {
        val db = setup("pills"); val before = db.room().player("p1")!!.cards["health"]
        assertNotNull(before); ok(db, SpecialArgs(target = "p1"))
        assertNull(db.room().player("p1")!!.cards["health"])
    }

    @Test fun expiredPills() {
        val db = setup("expired_pills"); ok(db, SpecialArgs(target = "p1"))
        val p1 = db.room().player("p1")!!
        assertNull(p1.cards["health"]); assertEquals(2, p1.openKeys("fact").size)
    }

    @Test fun moreDetails() {
        val db = setup("more_details"); val drawn = Specials.drawFacts(db.room(), Random(1))
        ok(db, SpecialArgs(target = "p2", keep = 1, drawn = drawn))
        assertEquals(drawn[1], db.room().player("p0")!!.cards["fact_2"])
        assertEquals(drawn[0], db.room().player("p2")!!.cards["fact_2"])
        assertTrue("fact_2" in db.room().player("p2")!!.revealed)
    }

    @Test fun otherProfAndFakeDiploma() {
        var db = setup("other_prof"); ok(db)
        assertTrue(db.room().player("p0")!!.openKeys("prof").size == 2)
        db = setup("fake_diploma"); val old = db.room().player("p1")!!.cards["prof"]
        ok(db, SpecialArgs(target = "p1")); assertNotEquals(old, db.room().player("p1")!!.cards["prof"])
    }

    @Test fun needMoreAndSwapBags() {
        var db = setup("need_more"); val bag = db.room().player("p1")!!.cards["bag"]
        ok(db, SpecialArgs(target = "p1"))
        assertNull(db.room().player("p1")!!.cards["bag"]); assertEquals(bag, db.room().player("p0")!!.cards["bag_2"])
        db = setup("swap_bag_all"); val a = db.room().player("p0")!!.cards["bag"]; val b = db.room().player("p1")!!.cards["bag"]
        ok(db, SpecialArgs(target = "p1"))
        assertEquals(b, db.room().player("p0")!!.cards["bag"]); assertEquals(a, db.room().player("p1")!!.cards["bag"])
    }

    @Test fun swaps() {
        for ((card, cat) in listOf("swap_bio" to "bio", "swap_fact" to "fact", "swap_health" to "health")) {
            val db = setup(card); val a = db.room().player("p0")!!.cards[cat]; val b = db.room().player("p3")!!.cards[cat]
            ok(db, SpecialArgs(target = "p3"))
            assertEquals(b, db.room().player("p0")!!.cards[cat]); assertEquals(a, db.room().player("p3")!!.cards[cat])
        }
    }

    @Test fun honest() {
        for (cat in listOf("fact", "bag", "hobby", "health", "bio")) {
            val db = setup("honest_$cat")
            if (cat == "hobby") db.room().players.forEach { db.patch(mapOf("players/${it.id}/revealed/hobby" to true)) }
            val before = db.room().players.mapNotNull { it.cards[cat] }.sorted()
            ok(db)
            assertEquals(before, db.room().players.mapNotNull { it.cards[cat] }.sorted())
        }
    }

    @Test fun exiledKeepTheirCardsInHonest() {
        val db = setup("honest_bag"); db.patch(mapOf("players/p5/alive" to false))
        val b5 = db.room().player("p5")!!.cards["bag"]; ok(db)
        assertEquals(b5, db.room().player("p5")!!.cards["bag"])
    }

    @Test fun elixirAndMistake() {
        var db = setup("elixir"); db.patch(mapOf("players/p1/cards/bio" to "Жінка, 21 рік", "players/p0/cards/bio" to "Чоловік, 70 років, безплідний"))
        ok(db, SpecialArgs(target = "p1")); assertEquals("Чоловік, 21 рік, безплідний", Code.uk(db.room().player("p0")!!.cards["bio"]))
        db = setup("mistake"); db.patch(mapOf("players/p1/cards/bio" to "Жінка, 21 рік", "players/p0/cards/bio" to "Чоловік, 70 років, безплідний"))
        ok(db, SpecialArgs(target = "p1", part = "gender")); assertEquals("Жінка, 70 років, безплідна", Code.uk(db.room().player("p0")!!.cards["bio"]))
    }

    @Test fun bunkerCards() {
        var db = setup("first_found"); ok(db, SpecialArgs(bunker = "c1"))
        assertEquals("p0", db.room().game!!.bunkerOwner["c1"])
        db = setup("explored")
        assertNotNull(play(db, SpecialArgs(bunker = "c4")).error) // ще закрита
        ok(db, SpecialArgs(bunker = "c0"))
        val g = db.room().game!!
        assertTrue("c0" in g.bunkerRemoved); assertEquals(2, g.bunkerExtra.size)
        assertEquals(4, Specials.openBunker(g).size)
    }

    @Test fun preciseRequestForcesCategory() {
        val db = setup("precise", phase = "reveal"); ok(db, SpecialArgs(cat = "phobia"))
        val r = db.room(); assertEquals(listOf("phobia"), Logic.allowedToReveal(r.player("p2")!!, r.game!!))
    }

    @Test fun silence() { val db = setup("silence"); ok(db); assertEquals(3, db.room().game!!.silenceRound) }

    /** Голосування: p1..p5 проти p1 і p2. Повертає вигнанця. */
    private fun voteAndResolve(db: FakeDb, votes: Map<String, String>, force: Boolean = true): String? {
        if (db.room().game!!.phase != "vote") {
            db.room().humans.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
            db.patch(Logic.advance(db.room(), true, Random(1))!!)
        }
        assertEquals("vote", db.room().game!!.phase)
        db.patch(votes.mapKeys { "game/votes/${it.key}" })
        db.patch(Logic.advance(db.room(), force, Random(1))!!)
        return db.room().game!!.lastOut
    }

    @Test fun loudDoublesMyVote() {
        val db = setup("loud"); ok(db)
        // p0 (×2) проти p1; p2,p3 проти p4; решта проти p5 → p1:2, p4:2... додамо ще p5->p1
        assertEquals("p1", voteAndResolve(db, mapOf("p0" to "p1", "p5" to "p1", "p2" to "p4", "p3" to "p4", "p1" to "p2", "p4" to "p2")))
    }

    @Test fun discriminationIgnoresTarget() {
        val db = setup("discrimination"); ok(db, SpecialArgs(target = "p5"))
        assertEquals("p4", voteAndResolve(db, mapOf("p0" to "p4", "p1" to "p4", "p5" to "p1", "p2" to "p1", "p3" to "p4", "p4" to "p2")))
    }

    @Test fun kompromat() {
        val db = setup("kompromat"); ok(db, SpecialArgs(target = "p3"))
        // p3: 2 голоси ×2 = 4; p2: 3 голоси; голос p0 не рахується
        assertEquals("p3", voteAndResolve(db, mapOf("p1" to "p3", "p2" to "p3", "p0" to "p2", "p4" to "p2", "p5" to "p2", "p3" to "p2")))
    }

    @Test fun friendsCannotVoteAgainstMe() {
        val db = setup("friends"); ok(db, SpecialArgs(target = "p1"))
        db.room().humans.forEach { db.patch(mapOf("game/ready/${it.id}" to true)) }
        db.patch(Logic.advance(db.room(), true, Random(1))!!)
        val r = db.room()
        assertFalse("p0" in Logic.allowedTargets(r.player("p1")!!, r))
    }

    @Test fun blackMarkAndRevenge() {
        var db = setup("black_mark")
        voteAndResolve(db, mapOf("p1" to "p0", "p2" to "p0", "p0" to "p3", "p3" to "p0", "p4" to "p5", "p5" to "p4"))
        // p0 вигнаний трьома: p1,p2,p3
        assertFalse(db.room().player("p0")!!.alive)
        ok(db)
        assertEquals(mapOf("p1" to 1, "p2" to 1, "p3" to 1), db.room().game!!.extra)
        db = setup("revenge", phase = "vote")
        db.patch(mapOf("game/candidates" to db.room().players.associate { it.id to true }, "game/votes/p1" to "p0", "game/votes/p2" to "p0"))
        ok(db)
        assertEquals(3, db.room().player("p0")!!.openKeys("bag").size)
        assertTrue(db.room().player("p1")!!.openKeys("bag").isEmpty())
    }

    @Test fun sexLastOnlyForExileToVoter() {
        val db = setup("sex_last")
        assertNotNull(play(db, SpecialArgs(target = "p1")).error)
        voteAndResolve(db, mapOf("p1" to "p0", "p2" to "p0", "p0" to "p3", "p3" to "p0", "p4" to "p5", "p5" to "p4"))
        assertNotNull(play(db, SpecialArgs(target = "p5")).error) // p5 не голосував проти
        val h = db.room().player("p0")!!.cards["health"]
        ok(db, SpecialArgs(target = "p1"))
        assertEquals(h, db.room().player("p1")!!.cards["health_2"])
    }

    @Test fun planBUndoesExile() {
        val db = setup("plan_b")
        voteAndResolve(db, mapOf("p1" to "p2", "p0" to "p2", "p2" to "p3", "p3" to "p2", "p4" to "p2", "p5" to "p2"))
        assertFalse(db.room().player("p2")!!.alive)
        ok(db)
        val r = db.room(); val g = r.game!!
        assertTrue(r.player("p2")!!.alive); assertEquals("vote", g.phase); assertEquals(0, g.voteNo)
        assertEquals(5, r.player("p2")!!.revealed.size) // відкриті до вигнання
        assertFalse("p2" in Logic.allowedTargets(r.player("p1")!!, r)) // треба обрати іншого
        assertEquals("p3", voteAndResolve(db, mapOf("p1" to "p3", "p0" to "p3", "p2" to "p3", "p3" to "p4", "p4" to "p3", "p5" to "p3")))
    }

    @Test fun immaculateWinsRevival() {
        val db = setup("immaculate"); ok(db, SpecialArgs(target = "p4"))
        val r = db.room()
        assertTrue("вагітн" in Code.uk(r.player("p4")!!.cards["bio"]))
        val g = r.game!!.copy(goal = "revival")
        assertTrue(Logic.goalReached(g, listOf(r.player("p4")!!)))
    }

    @Test fun sameAgainRepeatsLast() {
        val db = setup("same_again")
        assertNotNull(play(db).error) // ще нічого не зіграно
        db.patch(mapOf("players/p1/cards/special" to "pills"))
        assertNull(Specials.play(db.room(), "p1", SpecialArgs(target = "p2")).also { it.patch?.let(db::patch) }.error)
        ok(db, SpecialArgs(target = "p3"))
        assertNull(db.room().player("p3")!!.cards["health"])
        assertTrue(db.room().logLines().last().contains("повторює"))
    }

    @Test fun patchKeysAreValidForFirebase() {
        for (c in Specials.deck) {
            val db = setup(c.id)
            val res = Specials.play(db.room(), "p0", SpecialArgs(target = "p1", cat = "phobia", bunker = "c0", part = "age"), Random(2))
            res.patch?.keys?.forEach { k -> assertFalse("$k", k.contains(Regex("[.#$\\[\\]]"))) }
        }
    }

    @Test fun roomOptionsDisablePhobiaAndSpecial() {
        val db = FakeDb()
        db.patch(mapOf("host" to "p0", "status" to "lobby", "opts" to mapOf("phobia" to false, "special" to false)))
        repeat(4) { db.patch(mapOf("players/p$it" to mapOf("name" to "Г$it", "joined" to it.toLong(), "alive" to true))) }
        assertFalse(db.room().phobias); assertFalse(db.room().specials)
        db.patch(Logic.startGame(db.room(), Random(1)))
        val p = db.room().players[0]
        assertEquals(setOf("prof", "bio", "health", "hobby", "bag", "fact"), p.cards.keys)
        assertNull(p.special)
        assertNotNull(Specials.play(db.room(), "p0", SpecialArgs()).error)
    }
}
