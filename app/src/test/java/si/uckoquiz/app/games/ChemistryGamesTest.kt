package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Sestavi spojino (sestavi_spojino) in Uravnoteži enačbo (uravnotezi_enacbo). */
class ChemistryGamesTest {

    private fun pair(text: String) = parseIonPairs(mapOf("pairs" to text)).single()

    @Test
    fun simplestRatioCancelsCharges() {
        assertEquals(1 to 1, simplestRatio(pair("Na:Cl")))
        assertEquals(1 to 2, simplestRatio(pair("Mg:Cl")))
        assertEquals(2 to 3, simplestRatio(pair("Al:O")))
        assertEquals(2 to 3, simplestRatio(pair("Al:SO4")))
        assertEquals(1 to 1, simplestRatio(pair("Ca:O")))
        assertEquals(3 to 2, simplestRatio(pair("Ca:PO4")))
    }

    @Test
    fun onlyTheSmallestNeutralRatioIsCorrect() {
        val mgo = pair("Mg:O")
        assertTrue(isCorrectCompound(mgo, 1, 1))
        assertFalse(isCorrectCompound(mgo, 2, 2)) // nevtralno, a ne okrajšano
        assertFalse(isCorrectCompound(mgo, 1, 2))
    }

    @Test
    fun formulasUseSubscriptsAndBrackets() {
        assertEquals("NaCl", compoundFormula(pair("Na:Cl"), 1, 1))
        assertEquals("MgCl₂", compoundFormula(pair("Mg:Cl"), 1, 2))
        assertEquals("Al₂O₃", compoundFormula(pair("Al:O"), 2, 3))
        assertEquals("Ca(OH)₂", compoundFormula(pair("Ca:OH"), 1, 2))
        assertEquals("(NH₄)₂SO₄", compoundFormula(pair("NH4:SO4"), 2, 1))
        assertEquals("Al₂(SO₄)₃", compoundFormula(pair("Al:SO4"), 2, 3))
    }

    @Test
    fun ionsHaveNamesAndCharges() {
        assertEquals("SO₄²⁻", IONS.getValue("SO4").display())
        assertEquals("NH₄⁺", IONS.getValue("NH4").display())
        assertEquals("Fe³⁺", IONS.getValue("Fe3").display())
        assertEquals("aluminijev sulfat", compoundName(pair("Al:SO4")))
        assertTrue(IONS.getValue("OH").polyatomic)
        assertFalse(IONS.getValue("Cl").polyatomic)
    }

    @Test
    fun brokenPairsAreSkipped() {
        // neznan ion, anion:kation, kation:kation, manjka del
        assertEquals(emptyList<IonPair>(), parseIonPairs(mapOf("pairs" to "Xx:Cl|Cl:Na|Na:K|Na")))
        assertEquals(2, parseIonPairs(mapOf("pairs" to "Na:Cl| Ca : OH ")).size)
    }

    @Test
    fun simpleCompoundsComeFirst() {
        val pairs = parseIonPairs(mapOf("pairs" to "Ca:OH|Na:Cl|Al:SO4|Mg:O|NH4:Cl|Al:O"))
        repeat(10) { seed ->
            val ordered = orderCompounds(pairs, Random(seed))
            assertEquals(pairs.toSet(), ordered.toSet())
            assertTrue(ordered.take(3).none { it.cation.polyatomic || it.anion.polyatomic })
            assertTrue(ordered.drop(3).all { it.cation.polyatomic || it.anion.polyatomic })
        }
    }

    @Test
    fun parsesFormulasWithBrackets() {
        assertEquals(mapOf("H" to 2, "O" to 1), parseFormula("H2O"))
        assertEquals(mapOf("Ca" to 1, "O" to 2, "H" to 2), parseFormula("Ca(OH)2"))
        assertEquals(mapOf("Al" to 2, "S" to 3, "O" to 12), parseFormula("Al2(SO4)3"))
        assertEquals(mapOf("C" to 3, "H" to 8), parseFormula("C3H8"))
        assertNull(parseFormula(""))
        assertNull(parseFormula("h2o"))
        assertNull(parseFormula("Ca(OH2"))
    }

    @Test
    fun parsesEquations() {
        val eq = parseEquation("CH4 + O2 -> CO2 + H2O")!!
        assertEquals(listOf("CH4", "O2"), eq.reactants)
        assertEquals(listOf("CO2", "H2O"), eq.products)
        assertNull(parseEquation("H2 + O2"))              // ni puščice
        assertNull(parseEquation("H2 + O2 -> NaCl"))      // različni elementi
        assertEquals("2 H₂ + O₂ → 2 H₂O", parseEquation("H2 + O2 -> H2O")!!.display(listOf(2, 1, 2)).replace(' ', ' '))
    }

    @Test
    fun solverFindsSmallestCoefficients() {
        assertEquals(listOf(2, 1, 2), solveEquation(parseEquation("H2 + O2 -> H2O")!!))
        assertEquals(listOf(1, 3, 2), solveEquation(parseEquation("N2 + H2 -> NH3")!!))
        assertEquals(listOf(4, 3, 2), solveEquation(parseEquation("Al + O2 -> Al2O3")!!))
        assertEquals(listOf(1, 5, 3, 4), solveEquation(parseEquation("C3H8 + O2 -> CO2 + H2O")!!))
        assertEquals(listOf(1, 2, 1, 2), solveEquation(parseEquation("Ca(OH)2 + HCl -> CaCl2 + H2O")!!))
    }

    @Test
    fun balancedButNotReducedIsWrong() {
        val eq = parseEquation("H2 + O2 -> H2O")!!
        assertTrue(isSolved(eq, listOf(2, 1, 2)))
        assertTrue(isBalanced(eq, listOf(4, 2, 4)))
        assertFalse(isSolved(eq, listOf(4, 2, 4)))
        assertFalse(isBalanced(eq, listOf(1, 1, 1)))
    }

    @Test
    fun atomCountsPerSide() {
        val eq = parseEquation("CH4 + O2 -> CO2 + H2O")!!
        val counts = elementBalance(eq, listOf(1, 2, 1, 2)).toMap()
        assertEquals(1 to 1, counts["C"])
        assertEquals(4 to 4, counts["H"])
        assertEquals(4 to 4, counts["O"])
    }

    @Test
    fun defaultsAreValid() {
        assertEquals(5, DEFAULT_ION_PAIRS.size)
        assertEquals(3, DEFAULT_EQUATIONS.size)
        DEFAULT_EQUATIONS.forEach { assertTrue(solveEquation(it) != null) }
    }
}
