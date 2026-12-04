package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AtomBuilderTest {

    @Test
    fun neutralAtomHasAsManyElectronsAsProtons() {
        assertEquals(Particles(protons = 6, neutrons = 6, electrons = 6), AtomTarget("C", 12, 0).particles())
        assertEquals(Particles(protons = 17, neutrons = 20, electrons = 17), AtomTarget("Cl", 37, 0).particles())
    }

    @Test
    fun ionsGainOrLoseElectrons() {
        assertEquals(Particles(protons = 11, neutrons = 12, electrons = 10), AtomTarget("Na", 23, 1).particles())
        assertEquals(Particles(protons = 8, neutrons = 8, electrons = 10), AtomTarget("O", 16, -2).particles())
        assertEquals(Particles(protons = 13, neutrons = 14, electrons = 10), AtomTarget("Al", 27, 3).particles())
    }

    @Test
    fun builtParticlesGiveMassNumberAndCharge() {
        val mg = Particles(protons = 12, neutrons = 12, electrons = 10)
        assertEquals(24, mg.massNumber)
        assertEquals(2, mg.charge)
        assertEquals("2+", chargeLabel(mg.charge))
        assertEquals("1−", chargeLabel(-1))
        assertEquals("0", chargeLabel(0))
    }

    @Test
    fun notationUsesSuperscripts() {
        assertEquals("²³Na⁺", AtomTarget("Na", 23, 1).notation())
        assertEquals("¹⁶O²⁻", AtomTarget("O", 16, -2).notation())
        assertEquals("¹⁴C", AtomTarget("C", 14, 0).notation())
        assertEquals("⁴⁰Ca²⁺", AtomTarget("Ca", 40, 2).notation())
    }

    @Test
    fun shellsFillTwoEightEight() {
        assertEquals(emptyList<Int>(), shellsFor(0))
        assertEquals(listOf(1), shellsFor(1))
        assertEquals(listOf(2, 6), shellsFor(8))
        assertEquals(listOf(2, 8, 1), shellsFor(11))
        assertEquals(listOf(2, 8, 7), shellsFor(17))
        assertEquals(listOf(2, 8, 8, 2), shellsFor(20))
    }

    @Test
    fun elementsAreLookedUpBothWays() {
        assertEquals("natrij", elementBySymbol("Na")?.name)
        assertEquals("Cl", elementByNumber(17)?.symbol)
        assertNull(elementByNumber(0))
        assertNull(elementBySymbol("Fe")) // samo elementi 1–20
        assertEquals(20, ELEMENTS.size)
        assertEquals((1..20).toList(), ELEMENTS.map { it.number })
    }

    @Test
    fun parsesTargets() {
        val targets = parseAtomTargets(mapOf("targets" to "Na:23:1| O : 16 : -2 |C:14:+0"))
        assertEquals(
            listOf(AtomTarget("Na", 23, 1), AtomTarget("O", 16, -2), AtomTarget("C", 14, 0)),
            targets,
        )
    }

    @Test
    fun brokenTargetsAreSkipped() {
        val targets = parseAtomTargets(
            mapOf("targets" to "Xx:10:0|Na:5:0|Na:23|H:1:2|Na:abc:0|He:4:0")
        )
        // neznan simbol, A < Z, manjka naboj, negativno elektronov, A ni število -> ostane samo He
        assertEquals(listOf(AtomTarget("He", 4, 0)), targets)
        assertEquals(emptyList<AtomTarget>(), parseAtomTargets(emptyMap()))
    }

    @Test
    fun defaultTargetsAreValid() {
        DEFAULT_ATOM_TARGETS.forEach { t ->
            val p = t.particles()
            assert(p.neutrons >= 0 && p.electrons in 0..MAX_ELECTRONS) { "Napačen privzeti cilj $t" }
        }
    }

    @Test
    fun neutralAtomsComeBeforeIons() {
        val targets = listOf(
            AtomTarget("Na", 23, 1), AtomTarget("He", 4, 0), AtomTarget("O", 16, -2),
            AtomTarget("C", 12, 0), AtomTarget("Li", 7, 0), AtomTarget("Mg", 24, 2),
        )
        repeat(20) { seed ->
            val ordered = orderByDifficulty(targets, kotlin.random.Random(seed))
            assertEquals(targets.toSet(), ordered.toSet())
            assertEquals(listOf(0, 0, 0), ordered.take(3).map { it.charge })
            assert(ordered.drop(3).none { it.charge == 0 }) { "Ion pred atomom: $ordered" }
        }
    }

    @Test
    fun hintGivesFewerPoints() {
        assertEquals(10, pointsFor(hintUsed = false))
        assertEquals(5, pointsFor(hintUsed = true))
    }

    @Test
    fun nucleusMixesProtonsAndNeutrons() {
        assertEquals(listOf(true, false, true, false, true), nucleusLayout(3, 2))
        assertEquals(listOf(true), nucleusLayout(1, 0))
        assertEquals(5, nucleusLayout(2, 3).size)
        assertEquals(2, nucleusLayout(2, 3).count { it })
    }
}
