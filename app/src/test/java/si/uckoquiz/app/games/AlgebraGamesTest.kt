package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reši enačbo (resi_enacbo). */
class AlgebraGamesTest {

    private fun eq(text: String) = parseLinearEquation(text)!!

    @Test
    fun parsesLinearEquations() {
        assertEquals(LinearEquation(3, 5, 0, 20), eq("3x + 5 = 20"))
        assertEquals(LinearEquation(5, -3, 2, 9), eq("5x − 3 = 2x + 9"))
        assertEquals(LinearEquation(-1, 4, 0, 1), eq("-x+4=1"))
    }

    @Test
    fun brokenOrUnsuitableEquationsAreSkipped() {
        assertNull(parseLinearEquation("3x + 5"))           // ni enačaja
        assertNull(parseLinearEquation("2x = 2x + 1"))      // ni rešitve
        assertNull(parseLinearEquation("2x + 1 = 6"))       // rešitev ni celo število
        assertNull(parseLinearEquation("x² + 1 = 5"))       // ni linearna
        assertNull(parseLinearEquation("x = 7"))            // že rešena
        assertEquals(2, parseLinearEquations(mapOf("equations" to "3x = 12|bla|x + 1 = 4")).size)
    }

    @Test
    fun stepsFollowTheSchoolOrderAndReachTheSolution() {
        listOf("3x + 5 = 20", "5x − 3 = 2x + 9", "2x + 7 = 5x − 8", "4 − x = 9", "−3x = 12", "x − 6 = 2").forEach { text ->
            val start = eq(text)
            var e = start
            solveSteps(start).forEach { e = it.applyTo(e) }
            assertEquals(text, LinearEquation(1, 0, 0, start.solution()!!), e)
        }
        assertEquals(
            listOf(SolveStep(StepKind.SUB_X, 2), SolveStep(StepKind.SUB, -3), SolveStep(StepKind.DIV, 3)),
            solveSteps(eq("5x − 3 = 2x + 9")),
        )
    }

    @Test
    fun optionsAreFourDistinctAndOnlyOneIsUseful() {
        listOf("3x + 5 = 20", "5x − 3 = 2x + 9", "2x + 7 = 5x − 8", "4 − x = 9", "−3x = 12", "x − 6 = 2", "6x + 4 = 2x + 16").forEach { text ->
            var e = eq(text)
            while (true) {
                val correct = nextStep(e) ?: break
                val options = stepOptions(e)
                assertEquals("$text at ${e.text()}", 4, options.size)
                assertEquals(4, options.map { it.label() }.toSet().size)
                assertEquals(correct, options.first())
                // nobena napačna ponudba ne reši enačbe hitreje ali enako hitro kot pravilna
                options.drop(1).forEach { wrong ->
                    val after = wrong.applyTo(e)
                    assertTrue("${wrong.label()} on ${e.text()}", solveSteps(after).size >= solveSteps(e).size || after.solution() != e.solution())
                }
                e = correct.applyTo(e)
            }
        }
    }

    @Test
    fun labelsUseProperMinusAndParentheses() {
        assertEquals("− 2x", SolveStep(StepKind.SUB_X, 2).label())
        assertEquals("+ x", SolveStep(StepKind.SUB_X, -1).label())
        assertEquals("+ 3", SolveStep(StepKind.SUB, -3).label())
        assertEquals(": (−3)", SolveStep(StepKind.DIV, -3).label())
        assertEquals("5x − 3 = 2x + 9", eq("5x-3=2x+9").text())
        assertEquals("−x + 4 = 1", eq("-x+4=1").text())
    }

    @Test
    fun shorterEquationsComeFirst() {
        val ordered = orderEquations(listOf(eq("5x − 3 = 2x + 9"), eq("3x = 12"), eq("2x + 1 = 7")))
        assertEquals(listOf(1, 2, 3), ordered.map { solveSteps(it).size })
        assertNotNull(DEFAULT_LINEAR_EQUATIONS.takeIf { it.size == 4 })
    }
}
