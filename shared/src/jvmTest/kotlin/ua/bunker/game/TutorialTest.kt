package ua.bunker.game

import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorialTest {
    @AfterTest fun reset() { I18n.lang = Lang.UK }

    private fun room(phase: String, round: Int = 1, edit: (Player) -> Player = { it }): Room {
        val ids = listOf("a", "b", "c", "d")
        val cards = Cards.deal(ids, Random(1)).cards
        val players = ids.mapIndexed { i, id -> edit(Player(id, id, i.toLong(), true, cards[id]!!, emptySet(), 0)) }
        val g = Game(
            catastrophe = "", catastropheText = "", bunker = emptyList(), bunkerCards = emptyList(), seats = 2, total = 4, goal = "rescue",
            voteNo = 0, round = round, phase = phase, votes = emptyMap(), ready = emptySet(), candidates = emptySet(), revote = false,
            tally = emptyMap(), lastOut = null, log = emptyList(),
        )
        return Room("1", "", "a", status = "game", players = players, game = g)
    }

    @Test fun onlyNewcomersSeeTheTutorial() {
        assertEquals(Tutorial.SHOW, Tutorial.initial(null, null))
        assertEquals(Tutorial.DONE, Tutorial.initial(null, "Олег"))
        // ввів ім'я, але навчання ще не закрив — покажемо знову
        assertEquals(Tutorial.SHOW, Tutorial.initial(Tutorial.SHOW, "Олег"))
        assertEquals(Tutorial.DONE, Tutorial.initial(Tutorial.DONE, null))
    }

    @Test fun tipsFollowThePhase() {
        assertEquals(Tips.LOBBY, Tips.current(room("reveal").copy(status = "lobby"), "a", emptySet()))
        assertEquals(Tips.REVEAL, Tips.current(room("reveal"), "a", emptySet()))
        assertEquals(Tips.DISCUSS, Tips.current(room("discuss"), "a", emptySet()))
        assertEquals(Tips.VOTE, Tips.current(room("vote", 2), "a", emptySet()))
        assertNull(Tips.current(room("result", 2), "a", emptySet()))
        assertNull(Tips.current(room("vote", 2).copy(status = "end"), "a", emptySet()))
        assertNull(Tips.current(room("vote", 2), "stranger", emptySet()))
    }

    @Test fun seenTipsDoNotComeBack() {
        assertNull(Tips.current(room("vote", 2), "a", setOf(Tips.VOTE)))
        assertNull(Tips.current(room("reveal") { it.copy(revealedRound = 1) }, "a", emptySet()))
    }

    @Test fun specialTipWaitsForSecondRoundAndUnplayedCard() {
        val seen = setOf(Tips.DISCUSS)
        assertNull(Tips.current(room("discuss", 1), "a", seen))
        assertEquals(Tips.SPECIAL_CARD, Tips.current(room("discuss", 2), "a", seen))
        assertNull(Tips.current(room("discuss", 2) { it.copy(specialUsed = true) }, "a", seen))
    }

    @Test fun exileTipComesFirst() {
        val r = room("vote", 2) { if (it.id == "a") it.copy(alive = false) else it }
        assertEquals(Tips.EXILED, Tips.current(r, "a", emptySet()))
        assertEquals(Tips.VOTE, Tips.current(r, "a", setOf(Tips.EXILED)))
        assertEquals(Tips.VOTE, Tips.current(r, "b", emptySet()))
    }

    @Test fun everyTextIsTranslated() {
        fun all(): List<String> = Tutorial.Step.entries.flatMap { s ->
            listOfNotNull(Tutorial.title(s), Tutorial.text(s), Tutorial.task(s, false), Tutorial.task(s, true))
        } + listOf(Tips.LOBBY, Tips.REVEAL, Tips.DISCUSS, Tips.VOTE, Tips.SPECIAL_CARD, Tips.EXILED).flatMap { listOf(Tips.text(it), Tips.text(it, true)) }
        val byLang = Lang.entries.associateWith { I18n.lang = it; all() }
        byLang.forEach { (l, t) -> assertTrue(t.all { it.isNotBlank() }, l.code) }
        for (i in byLang[Lang.UK]!!.indices) {
            val variants = byLang.values.map { it[i] }
            assertEquals(variants.size, variants.toSet().size, "однаковий текст у різних мовах: $variants")
        }
    }
}
