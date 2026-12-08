package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nariši premico (narisi_premico). */
class DrawLineTest {

    private fun p(x: Int, y: Int) = GridPoint(x, y)

    @Test
    fun anyTwoPointsOnTheLineAreRight() {
        val line = parseDrawEquation("-1/2;3")!!.line // y = −½x + 3
        assertTrue(isDrawnLine(line, listOf(p(0, 3), p(2, 2))))
        assertTrue(isDrawnLine(line, listOf(p(6, 0), p(-4, 5))))
        assertFalse(isDrawnLine(line, listOf(p(0, 3), p(1, 2))))  // k = −1 namesto −½
        assertFalse(isDrawnLine(line, listOf(p(0, 3), p(0, 3))))  // ena točka
        assertFalse(isDrawnLine(line, listOf(p(0, 3))))
    }

    @Test
    fun zeroRoundGoesThroughBothAxisPoints() {
        val line = parseZeroRound("4;−2")!!.line
        assertTrue(isDrawnLine(line, listOf(p(4, 0), p(0, -2))))
        assertTrue(isDrawnLine(line, listOf(p(-2, -3), p(6, 1))))
        assertNull(parseZeroRound("0;2"))  // ničla v izhodišču ne določi premice
        assertNull(parseZeroRound("7;2"))  // izven grafa
        assertNull(parseZeroRound("4"))
    }

    @Test
    fun explanationPointIsOnTheLine() {
        listOf("2;1", "-3;4", "0;-2", "2/3;1", "-3/2;3").forEach { text ->
            val round = parseDrawEquation(text)!!
            val second = Regex("""\((\S+), (\S+)\)\.$""").find(round.explanation)!!.destructured
            val point = p(second.component1().replace('−', '-').toInt(), second.component2().replace('−', '-').toInt())
            assertTrue(text, round.line.contains(point))
        }
    }

    @Test
    fun everyAllowedLineHasTwoGridPointsAndBadOnesAreSkipped() {
        SLOPES.forEach { k ->
            (-MAX_INTERCEPT..MAX_INTERCEPT).forEach { n -> assertTrue("$k $n", latticePoints(LineTarget(k, n)).size >= 2) }
        }
        assertNull(parseDrawEquation("5;1"))  // k ni v SLOPES
        assertEquals(2, parseDrawRounds(mapOf("lines" to "2;1|bla", "zeros" to "4;2|0;1")).size)
    }

    @Test
    fun equationsComeBeforeZeroRounds() {
        val rounds = parseDrawRounds(mapOf("lines" to "1/2;1|2;1", "zeros" to "4;2"))
        assertEquals(listOf("y = 2x + 1", "y = ½x + 1", "ničla x₀ = 4, n = 2"), rounds.map { it.title })
    }

    @Test
    fun tapsSnapAddRemoveAndReplace() {
        assertEquals(p(0, 0), snapToGrid(0.5f, 0.5f))
        assertEquals(p(-6, 6), snapToGrid(0f, 0f))
        assertEquals(p(1, -2), snapToGrid(0.5f + 1.1f / 12, 0.5f + 1.9f / 12))
        var pts = tapPoint(emptyList(), p(0, 1))
        pts = tapPoint(pts, p(2, 3))
        assertEquals(listOf(p(0, 1), p(2, 3)), pts)
        assertEquals(listOf(p(2, 3), p(4, 5)), tapPoint(pts, p(4, 5)))
        assertEquals(listOf(p(2, 3)), tapPoint(pts, p(0, 1)))
    }
}
