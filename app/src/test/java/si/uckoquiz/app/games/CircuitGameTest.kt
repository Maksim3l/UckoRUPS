package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitGameTest {

    private fun round(text: String): CircuitRound = parseCircuitRound(text) ?: error("'$text' does not parse")

    @Test
    fun seriesResistorsAddUp() {
        assertEquals(10, round("Z:4,6:-:R").totalResistance())
        assertEquals(12, round("Z:2,4,6:-:R").totalResistance())
        assertEquals(5, round("Z:5:10V:I").totalResistance())
    }

    @Test
    fun parallelResistorsAreSmallerThanTheSmallest() {
        assertEquals(6, round("V:10,15:-:R").totalResistance())
        assertEquals(2, round("V:6,3:-:R").totalResistance())
        assertEquals(1, round("V:2,3,6:-:R").totalResistance())
        assertEquals(333, round("V:999,999,999:-:R").totalResistance())
    }

    @Test
    fun ohmsLawGivesCurrentAndVoltage() {
        assertEquals(2, round("Z:4,6:20V:I").answer())
        assertEquals(2, round("V:10,15:12V:I").answer())
        assertEquals(20, round("Z:4,6:2A:U").answer())
    }

    @Test
    fun powerComesFromVoltageOrFromCurrent() {
        assertEquals(20, round("Z:5:10V:P").answer())
        assertEquals(20, round("Z:5:2A:P").answer())
        // Tok 10/4 = 2,5 A ni celo število, moč pa je.
        assertEquals(25, round("Z:4:10V:P").answer())
    }

    @Test
    fun roundsWithoutAWholeAnswerAreRefused() {
        assertNull(parseCircuitRound("V:4,6:-:R"))    // 2,4 Ω
        assertNull(parseCircuitRound("Z:4,6:15V:I"))  // 1,5 A
        assertNull(parseCircuitRound("Z:3:10V:P"))    // 33,3 W
        assertNull(parseCircuitRound("Z:999:99A:U"))  // več kot štiri števke
    }

    @Test
    fun roundsWithMissingDataAreRefused() {
        assertNull(parseCircuitRound("Z:5:-:I"))
        assertNull(parseCircuitRound("Z:5:2A:I"))
        assertNull(parseCircuitRound("Z:5:10V:U"))
        assertNull(parseCircuitRound("Z:5:-:P"))
        assertNull(parseCircuitRound("Z:5:-:R"))      // en sam upor ni naloga
        assertNull(parseCircuitRound("V:5:10V:I"))    // vzporedno potrebuje dva
    }

    @Test
    fun brokenTextIsRefused() {
        listOf("", "Z", "Z:4,6:20V", "X:4,6:20V:I", "Z:4,a:20V:I", "Z:0,6:-:R", "Z:4,6:20:I", "Z:4,6:V:I",
            "Z:4,6:-5V:I", "Z:4,6:20V:Q", "Z:1,2,3,4:-:R", "Z:1000,2:-:R").forEach {
            assertNull("'$it' must not parse", parseCircuitRound(it))
        }
    }

    @Test
    fun parsingSkipsBrokenRoundsAndIgnoresCase() {
        val rounds = parseCircuitRounds(mapOf("rounds" to " z:4,6:20v:i | nekaj | V:6,3:-:R "))
        assertEquals(listOf(round("Z:4,6:20V:I"), round("V:6,3:-:R")), rounds)
        assertEquals(emptyList<CircuitRound>(), parseCircuitRounds(emptyMap()))
    }

    @Test
    fun theSolutionShowsEveryStep() {
        assertEquals(listOf("R = 4 + 6 = 10 Ω", "I = U : R = 20 : 10 = 2 A"), round("Z:4,6:20V:I").solution())
        assertEquals(listOf("R = (10 · 15) : (10 + 15) = 6 Ω"), round("V:10,15:-:R").solution())
        assertEquals(listOf("1/R = 1/2 + 1/3 + 1/6, zato R = 1 Ω"), round("V:2,3,6:-:R").solution())
        assertEquals(listOf("U = R · I = 5 · 2 = 10 V"), round("Z:5:2A:U").solution())
        assertEquals(listOf("P = U² : R = 10² : 5 = 20 W"), round("Z:5:10V:P").solution())
        assertEquals(listOf("P = I² · R = 2² · 5 = 20 W"), round("Z:5:2A:P").solution())
    }

    @Test
    fun theDiagramNeverGivesTheAnswerAway() {
        assertEquals("I = ?", round("Z:5:10V:I").currentLabel())
        assertEquals("10 V", round("Z:5:10V:I").voltageLabel())
        assertEquals("U = ?", round("Z:5:2A:U").voltageLabel())
        assertEquals("2 A", round("Z:5:2A:U").currentLabel())
        assertNull(round("V:6,3:-:R").voltageLabel())
        assertNull(round("V:6,3:-:R").currentLabel())
        assertEquals("Krog z upori 6 Ω, 3 Ω, vezanimi vzporedno", round("V:6,3:-:R").describe())
    }

    @Test
    fun theDefaultsAskForEveryQuantityInBothLayouts() {
        DEFAULT_CIRCUIT_ROUNDS.forEach { assertNotNull(it.toString(), it.answer()) }
        assertEquals(Quantity.entries.toSet(), DEFAULT_CIRCUIT_ROUNDS.map { it.find }.toSet())
        assertTrue(CircuitLayout.entries.all { layout -> DEFAULT_CIRCUIT_ROUNDS.any { it.layout == layout } })
    }
}
