package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TruthTableGameTest {

    /** Stolpec izhodov tabele kot niz ničel in enic, od vrstice 00.. navzdol. */
    private fun column(text: String): String {
        val expr = parseBoolExpr(text) ?: error("'$text' se ne razbere")
        return truthTableOf(text, expr).rows.joinToString("") { if (it.output) "1" else "0" }
    }

    @Test
    fun basicGatesMatchTheirTruthTables() {
        assertEquals("10", column("NE A"))
        assertEquals("0001", column("A IN B"))
        assertEquals("0111", column("A ALI B"))
        assertEquals("0110", column("A XOR B"))
        assertEquals("1101", column("A -> B"))
        assertEquals("1001", column("A <-> B"))
    }

    @Test
    fun deMorganHoldsAsTheSameColumn() {
        assertEquals(column("NE (A IN B)"), column("NE A ALI NE B"))
        assertEquals(column("NE (A ALI B)"), column("NE A IN NE B"))
    }

    @Test
    fun allNotationsForOneOperatorAgree() {
        assertEquals(column("A IN B"), column("A ∧ B"))
        assertEquals(column("A IN B"), column("A & B"))
        assertEquals(column("A ALI B"), column("A ∨ B"))
        assertEquals(column("NE A"), column("¬A"))
        assertEquals(column("NE A"), column("!A"))
        assertEquals(column("NE A"), column("A'"))
        assertEquals(column("A -> B"), column("A → B"))
        assertEquals(column("A <-> B"), column("A ↔ B"))
    }

    @Test
    fun rowsRunFromAllZerosToAllOnesWithTheFirstVariableHighest() {
        val table = truthTableOf("A IN B", parseBoolExpr("A IN B")!!)
        assertEquals(listOf('A', 'B'), table.variables)
        assertEquals(
            listOf(
                listOf(false, false),
                listOf(false, true),
                listOf(true, false),
                listOf(true, true),
            ),
            table.rows.map { it.inputs },
        )
    }

    @Test
    fun threeVariablesGiveEightRows() {
        val table = truthTableOf("(A IN NE B) ALI C", parseBoolExpr("(A IN NE B) ALI C")!!)
        assertEquals(listOf('A', 'B', 'C'), table.variables)
        assertEquals(8, table.rows.size)
        assertEquals("01011101", table.rows.joinToString("") { if (it.output) "1" else "0" })
    }

    @Test
    fun notBindsTighterThanAndWhichBindsTighterThanOr() {
        // NE A IN B je (NE A) IN B, ne NE (A IN B).
        assertEquals("0100", column("NE A IN B"))
        // A ALI B IN C je A ALI (B IN C).
        assertEquals("00011111", column("A ALI B IN C"))
    }

    @Test
    fun impliesIsRightAssociative() {
        // A -> (B -> C) je resnicna povsod razen pri A = 1, B = 1, C = 0.
        assertEquals("11111101", column("A -> B -> C"))
    }

    @Test
    fun parenthesesChangeTheResult() {
        assertEquals(column("NE (A IN B)"), "1110")
        assertEquals(column("(NE A) IN B"), "0100")
    }

    @Test
    fun brokenExpressionsDoNotParse() {
        assertNull(parseBoolExpr("A IN"))
        assertNull(parseBoolExpr("IN B"))
        assertNull(parseBoolExpr("(A IN B"))
        assertNull(parseBoolExpr("A IN B)"))
        assertNull(parseBoolExpr("A $ B"))
        assertNull(parseBoolExpr("Z IN B"))
        assertNull(parseBoolExpr(""))
        assertNull(parseBoolExpr("   "))
    }

    @Test
    fun parsesRoundsAndSkipsTheBrokenOnes() {
        val rounds = parseTruthRounds(mapOf("expressions" to "A IN B| NE A |A IN|A ALI B"))
        assertEquals(listOf("A IN B", "NE A", "A ALI B"), rounds.map { it.label })
        assertEquals(4, rounds[0].rows.size)
        assertEquals(2, rounds[1].rows.size)
    }

    @Test
    fun missingExpressionsFallBackToTheDefaultRounds() {
        assertEquals(emptyList<TruthRound>(), parseTruthRounds(emptyMap()))
        assertTrue(DEFAULT_TRUTH_ROUNDS.size >= 4)
        assertTrue(DEFAULT_TRUTH_ROUNDS.all { it.variables.size in 1..3 })
    }

    @Test
    fun aTableIsRightOnlyWhenEveryRowIsRight() {
        val round = truthTableOf("A IN B", parseBoolExpr("A IN B")!!)
        assertTrue(truthTableIsCorrect(round, listOf(false, false, false, true)))
        assertFalse(truthTableIsCorrect(round, listOf(false, false, true, true)))
        // Nedotaknjena celica je napaka, ne prazna vrednost.
        assertFalse(truthTableIsCorrect(round, listOf(false, false, false, null)))
        // Tabela druge dolzine ni primerljiva.
        assertFalse(truthTableIsCorrect(round, listOf(false, false)))
    }

    @Test
    fun wordOperatorsAreNotReadAsVariables() {
        // "ALI" se ne sme prebrati kot spremenljivka A, "A" pa mora ostati spremenljivka.
        assertEquals(listOf('A', 'B'), parseBoolExpr("A ALI B")!!.variables())
        assertEquals(listOf('A'), parseBoolExpr("NE A")!!.variables())
        assertNotNull(parseBoolExpr("a in b"))
        assertEquals(column("A IN B"), column("a in b"))
    }
}
