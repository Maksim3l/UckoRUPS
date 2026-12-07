package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathGamesTest {

    // ---- Deljivostni stroj ----

    @Test
    fun divisorsFollowTheRules() {
        assertEquals(setOf(2, 3, 5, 10), divisorsOf(120))
        assertEquals(setOf(3, 5, 9), divisorsOf(135))
        assertEquals(setOf(2, 3, 5, 9, 10), divisorsOf(3600))
        assertEquals(emptySet<Int>(), divisorsOf(457))
    }

    @Test
    fun bigNumbersAreWrittenWithSpaces() {
        assertEquals("1 000 000", formatNumber(1_000_000))
        assertEquals("4 518", formatNumber(4518))
        assertEquals("74", formatNumber(74))
    }

    @Test
    fun divisibilityNumbersOutsideRangeAreSkipped() {
        assertEquals(listOf(5, 1_000_000), parseDivisibilityNumbers(mapOf("numbers" to "5|0|abc|1000000|1000001")))
    }

    // ---- Lovilec kotov ----

    @Test
    fun angleKinds() {
        assertEquals(AngleKind.OSTRI, angleKind(89))
        assertEquals(AngleKind.PRAVI, angleKind(90))
        assertEquals(AngleKind.TOPI, angleKind(91))
        assertEquals(AngleKind.TOPI, angleKind(179))
        assertEquals(AngleKind.IZTEGNJENI, angleKind(180))
    }

    @Test
    fun anglesOutsideRangeAreSkipped() {
        assertEquals(listOf(35, 180), parseAngles(mapOf("angles" to "35|0|181|180")))
    }

    // ---- Gradbenik ----

    @Test
    fun rectangleQuestionHasRightAnswerAndFourDifferentOptions() {
        repeat(20) { seed ->
            val perimeter = rectQuestion(5, 3, askArea = false, random = Random(seed))
            assertEquals(16, perimeter.answer)
            assertEquals(4, perimeter.options.toSet().size)
            assertTrue(perimeter.answer in perimeter.options)
            assertTrue(15 in perimeter.options) // the area is the typical mistake

            val area = rectQuestion(5, 3, askArea = true, random = Random(seed))
            assertEquals(15, area.answer)
            assertEquals(4, area.options.toSet().size)
        }
    }

    @Test
    fun parsesRectangles() {
        assertEquals(listOf(5 to 3, 10 to 1), parseRects(mapOf("rects" to "5x3|11x2|10×1|x")))
    }

    // ---- Lovilec grafov ----

    @Test
    fun lineLabelsAreWrittenLikeInTheTextbook() {
        assertEquals("y = 2x + 1", lineLabel(Line(2, 1)))
        assertEquals("y = x", lineLabel(Line(1, 0)))
        assertEquals("y = -x - 3", lineLabel(Line(-1, -3)))
        assertEquals("y = 4x", lineLabel(Line(4, 0)))
    }

    @Test
    fun lineQuestionHasRightAnswerAndFourDifferentOptions() {
        val lines = listOf(Line(1, 0), Line(-1, 0), Line(2, 1), Line(-3, -5), Line(1, 1))
        for (line in lines) {
            repeat(20) { seed ->
                val q = lineQuestion(line, Random(seed))
                assertEquals(lineLabel(line), q.answer)
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.toSet().size)
                assertTrue(q.answer in q.options)
            }
        }
    }

    @Test
    fun flatAndOversizedLinesAreSkipped() {
        assertEquals(
            listOf(Line(2, 1), Line(-1, 3)),
            parseLines(mapOf("lines" to "2,1|0,4|-1,3|6,0|1,9|x|3")),
        )
    }

    // ---- Doseči cilj ----

    @Test
    fun divisionOnlyCountsWhenItComesOutWhole() {
        assertEquals(3, combine(12, 4, Op.DIV))
        assertNull(combine(12, 5, Op.DIV))
        assertNull(combine(12, 0, Op.DIV))
        assertEquals(-2, combine(3, 5, Op.MINUS))
    }

    @Test
    fun everyPuzzleInTheGameCanBeSolved() {
        assertTrue(canReach(listOf(4, 6, 2, 3), 24))
        assertTrue(canReach(listOf(5, 1, 3, 2), 12))
        assertFalse(canReach(listOf(1, 1, 1, 1), 24))
    }

    @Test
    fun puzzlesWithTooFewNumbersAreSkipped() {
        assertEquals(
            listOf(Puzzle(24, listOf(4, 6, 2, 3))),
            parsePuzzles(mapOf("puzzles" to "24:4,6,2,3|12:5|x:1,2|30")),
        )
    }

    // ---- Koliko je zapolnjeno? ----

    @Test
    fun shareIsShownAsFractionDecimalAndPercent() {
        val shape = Shape(4, 5, 7)
        assertEquals(35, percentOf(shape))
        assertEquals("7/20", fractionLabel(shape))
        assertEquals("0,35", decimalLabel(shape))
        assertEquals("3/5", fractionLabel(Shape(5, 5, 15)))
    }

    @Test
    fun shapesTheSliderCannotHitAreSkipped() {
        assertEquals(
            listOf(Shape(4, 5, 7)),
            parseShapes(mapOf("shapes" to "4x5:7|5x5:11|4x5:0|1x5:1|4x5")),
        )
    }

    @Test
    fun theRightNumberOfCellsIsColoured() {
        val shape = Shape(4, 5, 7)
        val cells = filledCells(shape, Random(1))
        assertEquals(7, cells.size)
        assertTrue(cells.all { it in 0 until 20 })
        assertEquals(cells, filledCells(shape, Random(1)))
    }
}
