package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sestavi molekulo (sestavi_molekulo). */
class MoleculeTest {

    private fun build(vararg symbols: String): Molecule =
        symbols.fold(Molecule()) { m, s -> m.add(s)!! }

    @Test
    fun waterIsOxygenWithTwoHydrogens() {
        var m = build("O", "H", "H") // id 0 = O, 1 in 2 = H
        val water = mapOf("H" to 2, "O" to 1)
        assertEquals(listOf("O: še 2 prosti črtici", "H: še 2 prosti črtici", "Atomi niso povezani v eno molekulo"), m.problems(water))
        m = m.connect(0, 1)!!.connect(0, 2)!!
        assertTrue(m.problems(water).isEmpty())
        assertNull(m.connect(0, 1))  // O nima več prostih črtic
    }

    @Test
    fun repeatedConnectMakesDoubleAndTripleBonds() {
        var n2 = build("N", "N")
        repeat(3) { n2 = n2.connect(0, 1)!! }
        assertEquals(3, n2.bonds[0 to 1])
        assertTrue(n2.problems(mapOf("N" to 2)).isEmpty())
        assertNull(n2.connect(0, 1))
        assertEquals(2, n2.unbond(1, 0).bonds[0 to 1])
    }

    @Test
    fun wrongAtomsAreReported() {
        val m = build("O", "H").connect(0, 1)!!
        assertEquals(listOf("Manjka še 1 × H", "O: še 1 prosta črtica"), m.problems(mapOf("H" to 2, "O" to 1)))
        val extra = build("H", "H", "O").connect(0, 1)!!  // H–H in odvečen O
        assertEquals(
            listOf("1 × O je preveč", "O: še 2 prosti črtici", "Atomi niso povezani v eno molekulo"),
            extra.problems(mapOf("H" to 2)),
        )
    }

    @Test
    fun removingAnAtomDropsItsBondsAndFreesItsSlot() {
        val m = build("C", "H").connect(0, 1)!!.remove(0)
        assertTrue(m.bonds.isEmpty())
        assertEquals(0, m.add("O")!!.atoms.last().slot)
    }

    @Test
    fun formulasParseAndOnlyBuildableOnesAreKept() {
        assertEquals(mapOf("C" to 2, "H" to 4), parseMoleculeFormula("C2H4"))
        assertEquals(mapOf("C" to 1, "H" to 4, "O" to 1), parseMoleculeFormula("CH3OH"))
        assertEquals(mapOf("H" to 1, "Cl" to 1), parseMoleculeFormula("HCl"))
        assertNull(parseMoleculeFormula("NaCl"))  // ni v VALENCE (ionska spojina)
        assertNull(parseMoleculeFormula("h2o"))
        assertNull(parseMolecule("HO"))   // liho število črtic
        assertNull(parseMolecule("O"))    // en atom
        assertNull(parseMolecule("C3H8O2")) // več kot 8 atomov
        listOf("H2", "HCl", "O2", "N2", "H2O", "NH3", "CH4", "CO2", "HCN", "C2H4", "C2H2", "CH2O", "CH3OH").forEach {
            assertNotNull(it, parseMolecule(it))
        }
    }

    @Test
    fun explanationShowsOneValidStructure() {
        assertEquals("Na primer: 2 × O–H. Vsak atom ima toliko vezi, kolikor ima črtic: H 1, O 2.", explainMolecule(parseMolecule("H2O")!!))
        assertEquals("Na primer: 2 × C=O. Vsak atom ima toliko vezi, kolikor ima črtic: C 4, O 2.", explainMolecule(parseMolecule("CO2")!!))
        assertTrue(explainMolecule(parseMolecule("N2")!!).startsWith("Na primer: N≡N."))
    }

    @Test
    fun paletteHasEveryElementOnceInValenceOrder() {
        val rounds = parseMolecules(mapOf("molecules" to "H2O|CH4|HCl|bla"))
        assertEquals(3, rounds.size)
        assertEquals(listOf("C", "O", "H", "Cl"), paletteFor(rounds))
    }
}
