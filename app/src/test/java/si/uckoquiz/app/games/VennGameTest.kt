package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Test

class VennGameTest {

    @Test
    fun relationIsComputedFromElements() {
        assertEquals(SetRelation.A_IN_B, relationOf(setOf("1", "2"), setOf("1", "2", "3")))
        assertEquals(SetRelation.B_IN_A, relationOf(setOf("1", "2", "3", "4"), setOf("2", "4")))
        assertEquals(SetRelation.EQUAL, relationOf(setOf("x", "y"), setOf("y", "x")))
        assertEquals(SetRelation.INTERSECT, relationOf(setOf("a", "b", "c"), setOf("c", "d")))
        assertEquals(SetRelation.DISJOINT, relationOf(setOf("2", "4"), setOf("1", "3")))
    }

    @Test
    fun parsesShadeAndRelationRounds() {
        val rounds = parseVennRounds(
            mapOf(
                "shade" to "A ∩ B:ab|A':b,o",
                "relations" to "1, 2;1, 2, 3",
            )
        )
        assertEquals(
            listOf(
                VennRound.Shade("A ∩ B", setOf(VennRegion.BOTH)),
                VennRound.Shade("A'", setOf(VennRegion.ONLY_B, VennRegion.OUTSIDE)),
                VennRound.Relation(listOf("1", "2"), listOf("1", "2", "3")),
            ),
            rounds,
        )
    }

    @Test
    fun brokenRoundsAreSkipped() {
        val rounds = parseVennRounds(
            mapOf(
                "shade" to "A ∩ B|:ab|A ∪ B:a,x",
                "relations" to "1, 2|;1",
            )
        )
        assertEquals(emptyList<VennRound>(), rounds)
    }

    @Test
    fun placementPutsElementsInRightRegions() {
        val placement = VennRound.Relation(listOf("a", "b", "c"), listOf("c", "d")).placement()
        assertEquals(listOf("a", "b"), placement[VennRegion.ONLY_A])
        assertEquals(listOf("c"), placement[VennRegion.BOTH])
        assertEquals(listOf("d"), placement[VennRegion.ONLY_B])
    }

    @Test
    fun tapFindsTheRegion() {
        val g = VennGeometry(400f, 230f)
        assertEquals(VennRegion.BOTH, g.regionAt(200f, g.cy))
        assertEquals(VennRegion.ONLY_A, g.regionAt(g.cxA - g.r * 0.5f, g.cy))
        assertEquals(VennRegion.ONLY_B, g.regionAt(g.cxB + g.r * 0.5f, g.cy))
        assertEquals(VennRegion.OUTSIDE, g.regionAt(5f, 5f))
    }
}
