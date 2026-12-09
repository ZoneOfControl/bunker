package ua.bunker.game

import org.junit.Assert.*
import org.junit.Test

class ReviewPromptTest {
    private val day = 24L * 60 * 60 * 1000

    @Test fun notAfterFirstGame() = assertFalse(ReviewPrompt.shouldAsk(1, null, 100 * day))
    @Test fun afterSecondGame() = assertTrue(ReviewPrompt.shouldAsk(2, null, 100 * day))
    @Test fun notTwiceInAMonth() = assertFalse(ReviewPrompt.shouldAsk(5, 90 * day, 100 * day))
    @Test fun againAfterAMonth() = assertTrue(ReviewPrompt.shouldAsk(5, 60 * day, 100 * day))
}
