package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ModularGameTest {

    @Test
    fun theClockWrapsAround() {
        assertEquals(2, ModRound(17, '+', 9, 12).answer())   // 26 mod 12
        assertEquals(0, ModRound(6, '+', 6, 12).answer())
        assertEquals(11, ModRound(23, '+', 0, 12).answer())
    }

    @Test
    fun negativeResultsComeBackInsideTheRange() {
        assertEquals(2, ModRound(3, '-', 8, 7).answer())     // -5 mod 7
        assertEquals(0, ModRound(7, '-', 7, 7).answer())
        assertEquals(6, ModRound(0, '-', 1, 7).answer())
        // Vsak odgovor mora biti v 0 do modul-1, tudi pri velikih negativnih vrednostih.
        for (left in -50L..50L) {
            val answer = ModRound(left, '-', 99, 12).answer()
            assertTrue("odgovor $answer ni v 0..11", answer in 0..11)
        }
    }

    @Test
    fun multiplicationUsesTheSameRemainder() {
        assertEquals(11, ModRound(7, '*', 5, 12).answer())   // 35 mod 12
        assertEquals(0, ModRound(4, '*', 3, 12).answer())
        assertEquals(6, ModRound(100, '*', 3, 7).answer())   // 300 = 42·7 + 6
    }

    @Test
    fun powersAreComputedWithoutOverflow() {
        assertEquals(1, ModRound(2, '^', 10, 11).answer())   // 1024 mod 11
        assertEquals(1, ModRound(2, '^', 0, 7).answer())
        assertEquals(2, ModRound(2, '^', 1, 7).answer())
        // 2^64 bi v Long pretekel, po modulu pa mora dati pravi ostanek.
        assertEquals(modPow(2, 64, 13), ModRound(2, '^', 64, 13).answer())
        assertTrue(ModRound(9999, '^', 64, 23).answer() in 0..22)
    }

    @Test
    fun modPowMatchesRepeatedMultiplicationOnSmallCases() {
        for (base in 0L..12L) {
            for (exponent in 0L..8L) {
                for (modulus in 2..13) {
                    var expected = 1L
                    repeat(exponent.toInt()) { expected = expected * base % modulus }
                    assertEquals(
                        "$base^$exponent mod $modulus",
                        expected.toInt(),
                        modPow(base, exponent, modulus),
                    )
                }
            }
        }
    }

    @Test
    fun modPowHandlesTheEdgeModuli() {
        assertEquals(0, modPow(5, 3, 1))
        assertEquals(0, modPow(5, 3, 0))
        assertEquals(0, modPow(5, 3, -4))
    }

    @Test
    fun negativeBasesArePulledIntoTheRangeFirst() {
        assertEquals(modPow(2, 3, 7), modPow(-5, 3, 7))  // -5 je 2 po modulu 7
    }

    @Test
    fun parsesEveryOperator() {
        assertEquals(ModRound(17, '+', 9, 12), parseModRound("17+9:12"))
        assertEquals(ModRound(3, '-', 8, 7), parseModRound("3-8:7"))
        assertEquals(ModRound(7, '*', 5, 12), parseModRound("7*5:12"))
        assertEquals(ModRound(2, '^', 10, 11), parseModRound("2^10:11"))
    }

    @Test
    fun spacesInTheExpressionAreIgnored() {
        assertEquals(ModRound(17, '+', 9, 12), parseModRound("17 + 9:12"))
        assertEquals(ModRound(17, '+', 9, 12), parseModRound("  17+9 : 12 "))
    }

    @Test
    fun aLeadingMinusIsASignNotAnOperator() {
        assertEquals(ModRound(-5, '+', 3, 7), parseModRound("-5+3:7"))
        assertEquals(5, parseModRound("-5+3:7")!!.answer())  // -2 mod 7
    }

    @Test
    fun brokenRoundsAreRefused() {
        assertNull(parseModRound("17+9"))          // manjka modul
        assertNull(parseModRound("17+9:1"))        // modul 1 ni naloga
        assertNull(parseModRound("17+9:0"))
        assertNull(parseModRound("17+9:99"))       // modul nad MAX_MODULUS
        assertNull(parseModRound("17/9:12"))       // deljenje ni podprto
        assertNull(parseModRound("17:12"))         // ni operatorja
        assertNull(parseModRound("+9:12"))         // ni levega operanda
        assertNull(parseModRound("17+:12"))        // ni desnega operanda
        assertNull(parseModRound("2^100:11"))      // eksponent nad MAX_EXPONENT
        assertNull(parseModRound("2^-3:11"))       // negativen eksponent
        assertNull(parseModRound("99999+1:12"))    // operand izven obsega
        assertNull(parseModRound(""))
    }

    @Test
    fun parsesRoundsAndSkipsTheBrokenOnes() {
        val rounds = parseModRounds(mapOf("rounds" to "17+9:12|17/9:12|3-8:7|2^100:11|7*5:12"))
        assertEquals(
            listOf(
                ModRound(17, '+', 9, 12),
                ModRound(3, '-', 8, 7),
                ModRound(7, '*', 5, 12),
            ),
            rounds,
        )
    }

    @Test
    fun missingRoundsFallBackToTheDefaults() {
        assertEquals(emptyList<ModRound>(), parseModRounds(emptyMap()))
        assertTrue(DEFAULT_MOD_ROUNDS.size >= 4)
        assertTrue(DEFAULT_MOD_ROUNDS.all { it.answer() in 0 until it.modulus })
        assertTrue(DEFAULT_MOD_ROUNDS.all { it.modulus in 2..MAX_MODULUS })
    }

    @Test
    fun theLabelNamesTheModulus() {
        assertEquals("17 + 9  (mod 12)", ModRound(17, '+', 9, 12).label())
        assertTrue(ModRound(2, '^', 10, 11).workingOut().contains("11"))
        assertTrue(ModRound(17, '+', 9, 12).workingOut().contains("26"))
    }

    @Test
    fun zeroSitsAtTheTopOfTheDialAndSpotsAreEvenlySpread() {
        val radius = 100f
        val (x0, y0) = dialPoint(0, 12, radius)
        assertTrue("mesto 0 ni na vrhu", abs(x0) < 0.01f && abs(y0 + radius) < 0.01f)
        // Mesto 3 od 12 je na desni, mesto 6 spodaj.
        val (x3, y3) = dialPoint(3, 12, radius)
        assertTrue(abs(x3 - radius) < 0.01f && abs(y3) < 0.01f)
        val (x6, y6) = dialPoint(6, 12, radius)
        assertTrue(abs(x6) < 0.01f && abs(y6 - radius) < 0.01f)
        // Vsa mesta ležijo na krogu s tem polmerom.
        for (index in 0 until 12) {
            val (x, y) = dialPoint(index, 12, radius)
            assertEquals(radius.toDouble(), kotlin.math.hypot(x.toDouble(), y.toDouble()), 0.01)
        }
    }

    @Test
    fun aDialWithNoSpotsDoesNotCrash() {
        assertEquals(0f to 0f, dialPoint(0, 0, 100f))
    }
}
