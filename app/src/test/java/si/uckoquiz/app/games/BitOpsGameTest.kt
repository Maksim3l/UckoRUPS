package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BitOpsGameTest {

    @Test
    fun bitsAreEightLongAndStartWithTheHeaviest() {
        assertEquals(BYTE_BITS, bitsOf(0).size)
        assertEquals("00000000", bitsOf(0).joinToString("") { if (it) "1" else "0" })
        assertEquals("00001100", bitsOf(12).joinToString("") { if (it) "1" else "0" })
        assertEquals("11111111", bitsOf(255).joinToString("") { if (it) "1" else "0" })
        assertEquals("10000000", bitsOf(128).joinToString("") { if (it) "1" else "0" })
    }

    @Test
    fun bitsAndValueAreInverse() {
        for (value in 0..BYTE_MAX) {
            assertEquals(value, valueOfBits(bitsOf(value)))
        }
    }

    @Test
    fun eachOperationComputesTheRightByte() {
        assertEquals(8, BitRound(BitOp.AND, 12, 10).result())   // 1100 & 1010 = 1000
        assertEquals(14, BitRound(BitOp.OR, 12, 10).result())   // 1100 | 1010 = 1110
        assertEquals(6, BitRound(BitOp.XOR, 12, 10).result())   // 1100 ^ 1010 = 0110
        assertEquals(250, BitRound(BitOp.NOT, 5).result())      // ~00000101 = 11111010
        assertEquals(12, BitRound(BitOp.SHL, 3, 2).result())    // 00000011 << 2 = 00001100
        assertEquals(25, BitRound(BitOp.SHR, 200, 3).result())  // 11001000 >> 3 = 00011001
    }

    @Test
    fun resultsNeverLeaveTheByte() {
        // Kar pri zamiku v levo pade cez rob, se izgubi.
        assertEquals(0, BitRound(BitOp.SHL, 128, 1).result())
        assertEquals(128, BitRound(BitOp.SHL, 192, 1).result()) // 11000000 << 1 = 10000000
        assertEquals(254, BitRound(BitOp.SHL, 255, 1).result())
        for (value in 0..BYTE_MAX) {
            for (places in 0 until BYTE_BITS) {
                assertTrue(BitRound(BitOp.SHL, value, places).result() in 0..BYTE_MAX)
                assertTrue(BitRound(BitOp.SHR, value, places).result() in 0..BYTE_MAX)
            }
            assertTrue(BitRound(BitOp.NOT, value).result() in 0..BYTE_MAX)
        }
    }

    @Test
    fun notIsItsOwnInverse() {
        for (value in 0..BYTE_MAX) {
            val once = BitRound(BitOp.NOT, value).result()
            assertEquals(value, BitRound(BitOp.NOT, once).result())
        }
    }

    @Test
    fun xorWithItselfIsZeroAndWithOnesIsNot() {
        for (value in 0..BYTE_MAX) {
            assertEquals(0, BitRound(BitOp.XOR, value, value).result())
            assertEquals(BitRound(BitOp.NOT, value).result(), BitRound(BitOp.XOR, value, 255).result())
        }
    }

    @Test
    fun shiftingByZeroChangesNothing() {
        for (value in 0..BYTE_MAX) {
            assertEquals(value, BitRound(BitOp.SHL, value, 0).result())
            assertEquals(value, BitRound(BitOp.SHR, value, 0).result())
        }
    }

    @Test
    fun everyWrittenFormOfAnOperatorIsAccepted() {
        assertEquals(BitRound(BitOp.AND, 12, 10), parseBitRound("IN:12:10"))
        assertEquals(BitRound(BitOp.AND, 12, 10), parseBitRound("and:12:10"))
        assertEquals(BitRound(BitOp.AND, 12, 10), parseBitRound("&:12:10"))
        assertEquals(BitRound(BitOp.OR, 12, 10), parseBitRound("ALI:12:10"))
        assertEquals(BitRound(BitOp.XOR, 1, 2), parseBitRound("^:1:2"))
        assertEquals(BitRound(BitOp.NOT, 5), parseBitRound("NE:5"))
        assertEquals(BitRound(BitOp.NOT, 5), parseBitRound("~:5"))
        assertEquals(BitRound(BitOp.SHL, 3, 2), parseBitRound("<<:3:2"))
        assertEquals(BitRound(BitOp.SHR, 200, 3), parseBitRound("SHR:200:3"))
    }

    @Test
    fun brokenRoundsAreRefused() {
        assertNull(parseBitRound("MOD:12:10"))        // neznana operacija
        assertNull(parseBitRound("IN:300:10"))        // operand izven bajta
        assertNull(parseBitRound("IN:12:300"))        // drugi operand izven bajta
        assertNull(parseBitRound("IN:-1:10"))         // negativen operand
        assertNull(parseBitRound("IN:12"))            // IN potrebuje dva operanda
        assertNull(parseBitRound("NE:5:3"))           // NE jih ima preveč
        assertNull(parseBitRound("<<:3:8"))           // zamik za 8 mest nima smisla
        assertNull(parseBitRound("<<:3"))             // zamik potrebuje stevilo mest
        assertNull(parseBitRound("IN:dvanajst:10"))
        assertNull(parseBitRound(""))
    }

    @Test
    fun parsesRoundsAndSkipsTheBrokenOnes() {
        val rounds = parseBitRounds(mapOf("rounds" to "IN:12:10|MOD:1:2|NE:5|<<:3:9|>>:200:3"))
        assertEquals(
            listOf(
                BitRound(BitOp.AND, 12, 10),
                BitRound(BitOp.NOT, 5),
                BitRound(BitOp.SHR, 200, 3),
            ),
            rounds,
        )
    }

    @Test
    fun theLabelShowsHowManyPlacesAShiftMoves() {
        assertEquals("IN", BitRound(BitOp.AND, 1, 2).operationLabel())
        assertEquals("NE", BitRound(BitOp.NOT, 1).operationLabel())
        assertEquals("<< 2", BitRound(BitOp.SHL, 3, 2).operationLabel())
        assertEquals(">> 3", BitRound(BitOp.SHR, 200, 3).operationLabel())
    }

    @Test
    fun onlyTwoByteOperationsShowASecondByte() {
        assertTrue(BitOp.AND.hasSecondByte)
        assertTrue(BitOp.OR.hasSecondByte)
        assertTrue(BitOp.XOR.hasSecondByte)
        assertTrue(!BitOp.NOT.hasSecondByte)
        assertTrue(!BitOp.SHL.hasSecondByte)
        assertTrue(!BitOp.SHR.hasSecondByte)
    }

    @Test
    fun missingRoundsFallBackToTheDefaults() {
        assertEquals(emptyList<BitRound>(), parseBitRounds(emptyMap()))
        // Privzete runde pokrijejo vse operacije.
        assertEquals(BitOp.entries.toSet(), DEFAULT_BIT_ROUNDS.map { it.op }.toSet())
        assertTrue(DEFAULT_BIT_ROUNDS.all { it.result() in 0..BYTE_MAX })
    }
}
