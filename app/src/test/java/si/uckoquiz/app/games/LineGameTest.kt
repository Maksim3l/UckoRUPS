package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nastavi premico (nastavi_premico). */
class LineGameTest {

    private fun line(text: String) = parseLineTarget(text)!!

    @Test
    fun parsesLines() {
        assertEquals(LineTarget(Slope(2, 1), 1), line("2;1"))
        assertEquals(LineTarget(Slope(-1, 2), 3), line("−1/2;3"))
        assertEquals(LineTarget(Slope(-1, 2), 3), line("2/-4;3"))   // okrajša in popravi predznak
        assertEquals(LineTarget(Slope(0, 1), -2), line("0;-2"))
    }

    @Test
    fun brokenLinesAreSkipped() {
        assertNull(parseLineTarget("5;1"))     // k ni med ponujenimi
        assertNull(parseLineTarget("1;9"))     // n izven obsega
        assertNull(parseLineTarget("1/0;1"))
        assertNull(parseLineTarget("2"))
        assertEquals(2, parseLineTargets(mapOf("lines" to "1;1|bla|-2;0")).size)
    }

    @Test
    fun equationsAreWrittenLikeInSchool() {
        assertEquals("y = 2x + 1", line("2;1").equation())
        assertEquals("y = −x", line("-1;0").equation())
        assertEquals("y = x − 4", line("1;-4").equation())
        assertEquals("y = −3", line("0;-3").equation())
        assertEquals("y = ½x − 2", line("1/2;-2").equation())
        assertEquals("y = −³⁄₂x + 5", line("-3/2;5").equation())
    }

    @Test
    fun slopesAreSortedAndReachableWithTheStepper() {
        assertEquals(SLOPES.sortedBy { it.value }, SLOPES)
        assertEquals(SLOPES.size, SLOPES.toSet().size)
        assertTrue(Slope(1, 1) in SLOPES && Slope(0, 1) in SLOPES)
    }

    @Test
    fun startGuessIsNeverTheAnswer() {
        listOf("1;0", "0;0", "2;1").forEach { assertTrue(startGuess(line(it)) != line(it)) }
    }

    @Test
    fun latticePointsLieOnTheLine() {
        assertEquals(listOf(-4 to -1, -2 to 0, 0 to 1, 2 to 2, 4 to 3, 6 to 4, -6 to -2).sortedBy { it.first }, latticePoints(line("1/2;1")))
        latticePoints(line("-3;2")).forEach { (x, y) -> assertEquals(-3 * x + 2, y) }
    }

    @Test
    fun explanationReadsSlopeFromTheGraph() {
        assertTrue(explainLine(line("-2/3;1")).contains("Ko se x poveča za 3, y pade za 2"))
        assertTrue(explainLine(line("0;4")).contains("vodoravna"))
        assertTrue(orderLineTargets(listOf(line("1/2;0"), line("2;0"))).first().k.den == 1)
    }
}
