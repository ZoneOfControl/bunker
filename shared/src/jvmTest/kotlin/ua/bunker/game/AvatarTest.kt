package ua.bunker.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AvatarTest {
    @Test fun everyCardHasItsOwnPicture() {
        val missing = Cards.professions.filter { it !in AvatarItems.professions } +
            Cards.hobbies.filter { it !in AvatarItems.hobbies } +
            Cards.baggage.filter { it !in AvatarItems.baggage } +
            Cards.facts.filter { it !in AvatarItems.facts } +
            Cards.phobias.filter { AvatarItems.phobiaBase(it) !in AvatarItems.phobias } +
            Cards.health.filter { AvatarItems.healthBase(it) !in AvatarItems.health }
        assertTrue("Немає картинки для: $missing", missing.isEmpty())
    }

    @Test fun lookSurvivesRoundTripAndBadInput() {
        val l = Look(3, 5, 2, 4)
        assertEquals(l, Look.decode(l.encode()))
        assertEquals(Look(), Look.decode(null))
        assertEquals(Look(Look.SKIN_ARGB.size - 1, 0, 0, 0), Look.decode("99,x"))
    }

    @Test fun bioIsParsed() {
        assertEquals(Bio(true, 34, false, sterile = true), Bio.parse("Чоловік, 34 роки, безплідний"))
        assertEquals(Bio(false, 25, true), Bio.parse("Жінка, 25 років, вагітна"))
        val rnd = Random(1)
        repeat(50) { assertTrue(Bio.parse(Cards.bio(rnd))!!.age in 18..80) }
    }

    @Test fun roomNameIsTwoWords() {
        repeat(20) { assertEquals(2, Code.uk(RoomNames.random()).split(" ").size) }
    }
}
