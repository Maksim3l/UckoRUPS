package si.uckoquiz.app.games

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prereži vrv (prerezi_vrv). */
class RopeCutTest {

    /** Teče simulacijo v korakih po 1/60 s, prereže ob času cutAt (ali nikoli) in vrne izid. */
    private fun play(layout: RopeLayout, cutAt: Double?): RopeOutcome {
        var s = RopeScene.start(layout)
        while (s.outcome == null && s.time < 60) {
            if (cutAt != null && s.ball == null && s.time >= cutAt) s = s.cut(layout)
            s = s.advance(layout, 1.0 / 60)
        }
        return s.outcome!!
    }

    /** Trenutek, ko je voziček točno cutDistance pred kroglo. */
    private fun rightMoment(layout: RopeLayout) = (layout.ballX - cutDistance(layout.h, layout.v) - layout.cartStart) / layout.v

    @Test
    fun handWrittenFallMatchesTheFormula() {
        listOf(5.0, 20.0, 45.0, 80.0).forEach { h ->
            var f = Fall(h, 0.0, 0.0)
            while (f.y > 0) f = f.step(1.0 / 240)
            assertEquals("h = $h", fallTime(h), f.t, 0.01)
            assertEquals("v = g·t", G * fallTime(h), -f.vy, 0.05)
        }
        assertEquals(2.0, fallTime(20.0), 1e-9)
        assertEquals(8.0, cutDistance(20.0, 4.0), 1e-9)
    }

    @Test
    fun cuttingAtTheRightMomentCatchesTheBall() {
        listOf(Drop(20.0, 4.0), Drop(5.0, 3.0), Drop(45.0, 2.0), Drop(11.25, 4.0)).forEach { drop ->
            val layout = RopeLayout.of(drop, lead = 4.0)
            assertEquals(drop.toString(), RopeOutcome.Caught, play(layout, rightMoment(layout)))
        }
    }

    @Test
    fun cuttingTooEarlyOrTooLateMisses() {
        val layout = RopeLayout.of(Drop(20.0, 4.0), lead = 4.0)
        val early = play(layout, rightMoment(layout) - 0.6)
        val late = play(layout, rightMoment(layout) + 0.6)
        assertTrue(early is RopeOutcome.Missed && early.offset > 0)  // pade pred voziček
        assertTrue(late is RopeOutcome.Missed && late.offset < 0)    // pade za voziček
        assertEquals(RopeOutcome.Late, play(layout, null))
    }

    @Test
    fun standingCartIsUnderTheBall() {
        val layout = RopeLayout.of(Drop(20.0, 0.0), lead = 5.0)
        assertEquals(RopeOutcome.Caught, play(layout, 3.0))
    }

    @Test
    fun dropsParseWithCommaAndStayInRange() {
        assertEquals(Drop(11.25, 4.0), parseDrop("11,25;4"))
        assertEquals(Drop(20.0, 1.5), parseDrop("20; 1.5"))
        assertNull(parseDrop("0,5;3"))  // prenizko
        assertNull(parseDrop("20;13"))  // prehitro
        assertNull(parseDrop("20"))
        assertEquals(2, parseDrops(mapOf("drops" to "20;0|bla|5;3")).size)
    }

    @Test
    fun explanationAndNumbersUseDecimalComma() {
        assertEquals("2,5", slNum(2.50))
        assertEquals("20", slNum(20.0))
        assertEquals(
            "Padec traja t = √(2h / g) = √(2 · 20 / 10) = 2 s. Voziček v tem času prevozi v · t = 4 · 2 = 8 m, " +
                "zato vrv prerežemo, ko je voziček 8 m pred kroglo.",
            explainDrop(Drop(20.0, 4.0)),
        )
    }

    @Test
    fun swipeAcrossTheRopeCuts() {
        val top = Offset(100f, 0f)
        val bottom = Offset(100f, 200f)
        assertTrue(segmentsCross(Offset(80f, 50f), Offset(120f, 60f), top, bottom))
        assertFalse(segmentsCross(Offset(80f, 50f), Offset(95f, 60f), top, bottom))
        assertFalse(segmentsCross(Offset(80f, 250f), Offset(120f, 260f), top, bottom))
    }
}
