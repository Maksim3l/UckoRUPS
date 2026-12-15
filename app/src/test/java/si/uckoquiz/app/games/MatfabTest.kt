package si.uckoquiz.app.games

import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import si.uckoquiz.app.games.matfab.MatfabHostPlugin
import si.uckoquiz.app.games.matfab.MatfabOutcome
import java.io.File

class MatfabTest {

    @Test
    fun leavingPartWayScoresTheGoalNumbersDelivered() {
        val result = matfabResult(MatfabOutcome(completed = false, delivered = 4, required = 6, seconds = 80))
        assertEquals(GameResult(correct = 4, total = 6, seconds = 80), result)
        assertEquals(2, starsFor(result))
    }

    @Test
    fun aCompletedLevelScoresEveryGoalNumber() {
        val result = matfabResult(MatfabOutcome(completed = true, delivered = 6, required = 6, seconds = 95))
        assertEquals(3, starsFor(result))
    }

    @Test
    fun aRunThatReportedNoGoalsScoresNothing() {
        val result = matfabResult(MatfabOutcome(completed = false, delivered = 0, required = 0, seconds = 0))
        assertEquals(GameResult(correct = 0, total = 1, seconds = 0), result)
        assertEquals(0, starsFor(result))
    }

    // The Matfab checkout comes from app/build.gradle.kts; without it there is nothing to compare against.
    @Test
    fun hostFollowsMatfabsLevelApiVersion() {
        val script = System.getProperty("matfab.dir")?.let { File(it, "game/level_api.gd") }
        assumeTrue("Matfab not found", script?.isFile == true)
        val matfabVersion = Regex("""const API_VERSION := (\d+)""").find(script!!.readText())?.groupValues?.get(1)?.toInt()
        assertEquals("LevelApi.API_VERSION in ${script.path}", matfabVersion, MatfabHostPlugin.API_VERSION)
    }
}
