package ua.bunker.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

/** Mac: свайп двома пальцями вгору по тачпаду (прокрутка) відкриває картку. */
@OptIn(ExperimentalTestApi::class)
class TrackpadSwipe {
    @get:Rule val rule = createComposeRule()
    private var count = 0

    private fun setUp(enabled: Boolean = true) {
        rule.mainClock.autoAdvance = false
        rule.setContent { SwipeUp(enabled, onSwiped = { count++ }) { Box(Modifier.size(200.dp).testTag("card")) } }
        rule.mainClock.advanceTimeBy(100)
    }

    /** Серія дрібних подій прокрутки, як від тачпада. */
    private fun scrollSeries(n: Int, delta: Float) = repeat(n) {
        rule.onNodeWithTag("card").performMouseInput { scroll(delta, ScrollWheel.Vertical) }
        rule.mainClock.advanceTimeBy(16)
    }

    /** Даємо пройти паузі й анімації кадр за кадром. */
    private fun settle() = repeat(60) { rule.mainClock.advanceTimeBy(16) }

    @Test fun longSwipeOpens() {
        setUp()
        scrollSeries(20, 1.5f) // ~300dp угору (поріг 160dp)
        settle()
        assertEquals(1, count)
    }

    @Test fun shortSwipeReturns() {
        setUp()
        scrollSeries(3, 1f) // ~30dp — замало
        settle()
        assertEquals(0, count)
    }

    @Test fun halfwayThenBackReturns() {
        setUp()
        scrollSeries(10, 1.5f) // ~150dp — раніше вже відкрилося б
        scrollSeries(10, -1.5f) // передумав — опускаємо
        settle()
        assertEquals(0, count)
    }

    @Test fun downDoesNothing() {
        setUp()
        scrollSeries(10, -1.5f)
        settle()
        assertEquals(0, count)
    }

    @Test fun inertiaTailDoesNotOpenTwice() {
        setUp()
        scrollSeries(20, 1.5f)
        rule.mainClock.advanceTimeBy(160) // свайп спрацював
        scrollSeries(40, 1.5f)            // хвіст інерції без пауз
        settle()
        assertEquals(1, count)
    }

    @Test fun disabledIgnores() {
        setUp(enabled = false)
        scrollSeries(10, 1.5f)
        settle()
        assertEquals(0, count)
    }
}
