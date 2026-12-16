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

    @Test
    fun endScreenSaysHowManyNumbersWereDelivered() {
        val left = MatfabOutcome(completed = false, delivered = 4, required = 6, seconds = 80)
        assertEquals("Stopnja zapuščena", matfabEndTitle(left))
        assertEquals("Dostavljeno 4 od 6 številk", matfabEndDetail(left))
        val done = MatfabOutcome(completed = true, delivered = 6, required = 6, seconds = 95)
        assertEquals("Stopnja rešena", matfabEndTitle(done))
        assertEquals("Dostavljene vse številke (6)", matfabEndDetail(done))
        assertEquals(null, matfabEndDetail(MatfabOutcome(completed = false, delivered = 0, required = 0, seconds = 0)))
    }

    @Test
    fun launchScreenNamesWhyALevelCannotOpen() {
        assertEquals("Matfab ni vgrajen v to različico aplikacije.", matfabProblem(bundled = false, refused = null, levelId = "bit_01"))
        assertEquals("Matfab nima stopnje 'bit_99'.", matfabProblem(bundled = true, refused = "level_not_found", levelId = "bit_99"))
        assertEquals(null, matfabProblem(bundled = true, refused = MatfabOutcome.NO_ANSWER, levelId = "bit_01"))
        assertEquals(null, matfabProblem(bundled = true, refused = null, levelId = "bit_01"))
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
