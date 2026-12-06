package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pretvori enote (pretvori_enote) in Rezultanta sil (rezultanta_sil). */
class PhysicsGamesTest {

    private fun conv(text: String) = parseConversion(text)!!
    private fun forces(text: String) = parseForceSet(text)!!

    @Test
    fun convertsCommonUnits() {
        assertEquals("20", conv("72 km/h -> m/s").answerText())
        assertEquals("54", conv("15 m/s -> km/h").answerText())
        assertEquals("2500", conv("2,5 kg -> g").answerText())
        assertEquals("0,45", conv("450 mm -> m").answerText())
        assertEquals("90", conv("1,5 h -> min").answerText())
        assertEquals("0,0035", conv("3,5 L -> m³").answerText())
        assertEquals("200", conv("2 bar -> kPa").answerText())
        assertEquals("1", conv("1000 kg/m³ -> g/cm³").answerText())
    }

    @Test
    fun brokenConversionsAreSkipped() {
        assertNull(parseConversion("5 kg -> m"))      // različni količini
        assertNull(parseConversion("5 xy -> m"))      // neznana enota
        assertNull(parseConversion("5 m -> m"))       // ista enota
        assertNull(parseConversion("km -> m"))        // manjka vrednost
        assertEquals(2, parseConversions(mapOf("conversions" to "1 km -> m|bla|2 h -> min")).size)
    }

    @Test
    fun conversionOptionsAreDistinctAndContainAnswer() {
        listOf("72 km/h -> m/s", "2,5 kg -> g", "1 m³ -> L", "90 s -> min", "1,2 kPa -> Pa").forEach {
            val c = conv(it)
            val options = c.options()
            assertEquals(4, options.size)
            assertEquals(4, options.toSet().size)
            assertEquals(c.answerText(), options.first())
        }
    }

    @Test
    fun numbersUseDecimalComma() {
        assertEquals("2,5", formatDecimal(2.5))
        assertEquals("3600000", formatDecimal(3_600_000.0))
        assertEquals("0,0025", formatDecimal(0.0025))
        assertEquals("0,2778", formatDecimal(1 / 3.6))
    }

    @Test
    fun forcesOnOneLine() {
        assertEquals("20 N, desno", resultantLabel(forces("30:D,10:L")))
        assertEquals("30 N, dol", resultantLabel(forces("20:G,50:S")))
        assertEquals("0 N (ravnovesje)", resultantLabel(forces("25:D,25:L")))
    }

    @Test
    fun perpendicularForcesUsePythagoras() {
        assertEquals("50 N, desno in gor", resultantLabel(forces("40:D,30:G")))
        assertEquals("100 N, levo in dol", resultantLabel(forces("60:L,80:S")))
        assertEquals("13 N, levo in gor", resultantLabel(forces("12:L,5:G")))
    }

    @Test
    fun forceSetsNeedWholeResultant() {
        assertNull(parseForceSet("10:D,10:G"))        // √200 ni celo število
        assertNull(parseForceSet("10:D"))             // samo ena sila
        assertNull(parseForceSet("10:X,5:L"))         // neznana smer
        assertNotNull(parseForceSet("3:D,4:G"))
    }

    @Test
    fun forceOptionsAreDistinctAndContainAnswer() {
        listOf("30:D,10:L", "20:G,50:S", "25:D,25:L", "40:D,30:G", "10:D,20:D,15:L", "50:G,20:D,50:S").forEach {
            val f = forces(it)
            val options = forceOptions(f)
            assertEquals(it, 4, options.size)
            assertEquals(it, 4, options.toSet().size)
            assertEquals(resultantLabel(f), options.first())
        }
    }

    @Test
    fun lineProblemsComeBeforePythagoras() {
        val sets = listOf("40:D,30:G", "30:D,10:L", "12:L,5:G", "20:G,50:S").map { forces(it) }
        val ordered = orderForceSets(sets)
        assertTrue(ordered.take(2).all { s -> resultant(s).let { it.first == 0 || it.second == 0 } })
        assertTrue(ordered.drop(2).all { s -> resultant(s).let { it.first != 0 && it.second != 0 } })
    }

    @Test
    fun defaultsAreValid() {
        assertEquals(4, DEFAULT_CONVERSIONS.size)
        assertEquals(4, DEFAULT_FORCE_SETS.size)
    }
}
