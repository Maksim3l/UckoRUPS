package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseConvertGameTest {

    @Test
    fun readsNumbersInEveryAllowedBase() {
        assertEquals(11L, valueInBase("1011", 2))
        assertEquals(52L, valueInBase("64", 8))
        assertEquals(255L, valueInBase("255", 10))
        assertEquals(255L, valueInBase("FF", 16))
        assertEquals(0L, valueInBase("0", 2))
    }

    @Test
    fun writesNumbersInEveryAllowedBase() {
        assertEquals("1011", toBase(11, 2))
        assertEquals("64", toBase(52, 8))
        assertEquals("255", toBase(255, 10))
        assertEquals("FF", toBase(255, 16))
        assertEquals("0", toBase(0, 16))
    }

    @Test
    fun readingAndWritingAreInverse() {
        for (base in BASES) {
            for (value in listOf(0L, 1L, 7L, 42L, 255L, 1000L, MAX_VALUE)) {
                assertEquals(value, valueInBase(toBase(value, base), base))
            }
        }
    }

    @Test
    fun digitsAreLimitedToTheBase() {
        assertEquals("01", digitsOfBase(2))
        assertEquals("01234567", digitsOfBase(8))
        assertEquals("0123456789", digitsOfBase(10))
        assertEquals("0123456789ABCDEF", digitsOfBase(16))
    }

    @Test
    fun aDigitOutsideTheBaseIsNotANumber() {
        assertNull(valueInBase("2", 2))
        assertNull(valueInBase("8", 8))
        assertNull(valueInBase("A", 10))
        assertNull(valueInBase("G", 16))
        assertNull(valueInBase("", 2))
        assertNull(valueInBase("  ", 10))
    }

    @Test
    fun anUnknownBaseIsRefused() {
        assertNull(valueInBase("11", 3))
        assertNull(valueInBase("11", 0))
        assertEquals("", toBase(11, 3))
    }

    @Test
    fun valuesOverTheLimitAreRefused() {
        assertEquals(MAX_VALUE, valueInBase("FFFF", 16))
        assertNull(valueInBase("10000", 16))
        assertNull(valueInBase("99999999999999999999", 10))
    }

    @Test
    fun lowercaseInputIsAccepted() {
        assertEquals(255L, valueInBase("ff", 16))
        assertEquals(valueInBase("FF", 16), valueInBase("ff", 16))
    }

    @Test
    fun theAnswerIsTheSameNumberInTheOtherBase() {
        assertEquals("11", BaseRound("1011", 2, 10).answer())
        assertEquals("1101", BaseRound("13", 10, 2).answer())
        assertEquals("FF", BaseRound("255", 10, 16).answer())
        assertEquals("11111111", BaseRound("FF", 16, 2).answer())
        assertEquals("A", BaseRound("1010", 2, 16).answer())
    }

    @Test
    fun parsesRoundsAndSkipsTheBrokenOnes() {
        val rounds = parseBaseRounds(
            mapOf(
                "rounds" to "1011:2:10|2:2:10|FF:16:2|11:3:10|7:10:10|255:10:16|nekaj",
            )
        )
        assertEquals(
            listOf(
                BaseRound("1011", 2, 10),   // v redu
                BaseRound("FF", 16, 2),     // v redu
                BaseRound("255", 10, 16),   // v redu
            ),
            rounds,
        )
        // Izpuščeni: "2" ni dvojiško število, osnova 3 ni dovoljena,
        // 10 v 10 ni naloga, "nekaj" nima treh delov.
    }

    @Test
    fun parsedRoundsAreStoredInUppercase() {
        assertEquals(listOf(BaseRound("FF", 16, 2)), parseBaseRounds(mapOf("rounds" to "ff:16:2")))
    }

    @Test
    fun missingRoundsFallBackToTheDefaults() {
        assertEquals(emptyList<BaseRound>(), parseBaseRounds(emptyMap()))
        assertTrue(DEFAULT_BASE_ROUNDS.size >= 4)
        // Vsaka privzeta runda mora imeti izračunljiv odgovor in različni osnovi.
        assertTrue(DEFAULT_BASE_ROUNDS.all { it.answer().isNotEmpty() && it.from != it.to })
        assertTrue(DEFAULT_BASE_ROUNDS.all { it.from in BASES && it.to in BASES })
    }

    @Test
    fun everyBaseHasALabel() {
        assertTrue(BASES.all { baseLabel(it).contains(it.toString()) })
    }
}
