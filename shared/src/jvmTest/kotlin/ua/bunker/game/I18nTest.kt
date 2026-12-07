package ua.bunker.game

import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class I18nTest {
    @AfterTest fun reset() { I18n.lang = Lang.UK }

    @Test fun everyLanguageHasTheWholeDeckInTheSameOrder() {
        val uk = DeckText.UK
        for (lang in Lang.entries) {
            val d = DeckText.of(lang)
            val name = lang.code
            assertEquals(uk.catastrophes.size, d.catastrophes.size, "$name catastrophes")
            assertEquals(uk.bunkerFeatures.size, d.bunkerFeatures.size, "$name bunkerFeatures")
            assertEquals(uk.stayDurations.size, d.stayDurations.size, "$name stay")
            assertEquals(uk.foodSupplies.size, d.foodSupplies.size, "$name food")
            assertEquals(uk.professions.size, d.professions.size, "$name professions")
            assertEquals(uk.health.size, d.health.size, "$name health")
            assertEquals(uk.severities.size, d.severities.size, "$name severities")
            assertEquals(uk.hobbies.size, d.hobbies.size, "$name hobbies")
            assertEquals(uk.phobias.size, d.phobias.size, "$name phobias")
            assertEquals(uk.baggage.size, d.baggage.size, "$name baggage")
            assertEquals(uk.facts.size, d.facts.size, "$name facts")
            assertEquals(uk.roomAdjectives.size, d.roomAdjectives.size, "$name roomAdjectives")
            assertEquals(uk.roomNouns.size, d.roomNouns.size, "$name roomNouns")
            assertEquals(uk.specials.keys, d.specials.keys, "$name specials")
            // дублікати («Ідеально здоровий», «Немає фобій») стоять на тих самих місцях
            for (i in uk.health.indices) if (uk.health[i] == uk.health[0]) assertEquals(d.health[0], d.health[i], "$name health $i")
            for (i in uk.phobias.indices) if (uk.phobias[i] == "Немає фобій") assertEquals(d.phobias[23], d.phobias[i], "$name phobia $i")
            // фобії однакового вигляду «Назва (страх …)» — перевірка, що списки не з'їхали
            for (i in uk.phobias.indices) assertEquals("(" in uk.phobias[i], "(" in d.phobias[i], "$name phobia $i: ${d.phobias[i]}")
        }
    }

    @Test fun dealtCardsAreCodesShownInEveryLanguage() {
        val dealt = Cards.deal(listOf("a", "b", "c", "d"), Random(1))
        val a = dealt.cards["a"]!!
        for ((k, v) in a) if (k != SPECIAL) assertTrue(Code.isCode(v), "$k = $v")
        for (lang in Lang.entries) {
            I18n.lang = lang
            for ((k, v) in a) if (k != SPECIAL) {
                val t = Code.show(v)
                assertFalse(t.startsWith("~"), "${lang.code} $k: $t")
            }
        }
    }

    @Test fun bioCodeRoundTripAndTexts() {
        val b = Bio(male = false, age = 27, pregnant = true, sterile = false)
        assertEquals(b, Bio.parse(Code.bio(b)))
        assertEquals("Жінка, 27 років, вагітна", Code.showIn(Code.bio(b), Lang.UK))
        assertEquals("Woman, 27 years old, pregnant", Code.showIn(Code.bio(b), Lang.EN))
        assertEquals("Мужчина, 21 год, бесплодный", Code.showIn(Code.bio(Bio(true, 21, sterile = true)), Lang.RU))
        // старий текст теж читається
        assertEquals(Bio(true, 34, false, true), Bio.parse("Чоловік, 34 роки, безплідний"))
    }

    @Test fun oldTextStaysAsIs() {
        I18n.lang = Lang.EN
        assertEquals("Хірург", Code.show("Хірург"))
        assertEquals("Гра почалась", LogText.render("Гра почалась", null))
    }

    @Test fun roomNameAndLanguagesResolve() {
        val code = Code.room(0, 0)
        assertEquals("Веселі Їжаки", Code.showIn(code, Lang.UK))
        assertEquals("Merry Hedgehogs", Code.showIn(code, Lang.EN))
        assertEquals("Erizos Alegres", Code.showIn(code, Lang.ES))
        assertEquals(Lang.UK, Lang.resolve("", "fr"))
        assertEquals(Lang.DE, Lang.resolve("", "de-AT"))
        assertEquals(Lang.EN, Lang.resolve("en", "uk"))
    }

    @Test fun avatarStillWorksWithCodes() {
        val surgeon = Code.card("prof", 0)
        assertEquals(AvatarItems.hat("Хірург"), AvatarItems.hat(surgeon))
        assertEquals(AvatarItems.health("Астма (легка форма)"), AvatarItems.health(Code.health(3, 0)))
    }
}

class TengwarTest {
    @Test fun writesElvish() {
        val t = Tengwar.write("Shelter")
        kotlin.test.assertTrue(t.all { it in ''..'' }, t)
        I18n.lang = Lang.ELF
        kotlin.test.assertTrue(Code.show(Code.card("prof", 0)).first() in ''..'')
        I18n.lang = Lang.UK
    }
}
