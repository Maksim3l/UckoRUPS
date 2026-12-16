package si.uckoquiz.app.ui.result

import org.junit.Assert.assertEquals
import org.junit.Test
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.Task
import si.uckoquiz.app.ui.lesson.LessonOutcome

class ResultLogicTest {
    private fun outcome(correct: Int, total: Int, hearts: Int = 3, stars: Int = 0, boss: Boolean = false) =
        LessonOutcome(correct = correct, total = total, mistakes = emptyList(), seconds = 0, heartsLeft = hearts, stars = stars, boss = boss)

    @Test
    fun accuracyIsShareOfCorrectAnswers() {
        assertEquals(80, accuracyPercent(outcome(4, 5)))
        assertEquals(100, accuracyPercent(outcome(0, 0)))
    }

    @Test
    fun durationIsMinutesAndSeconds() {
        assertEquals("3:42", formatDuration(222))
        assertEquals("0:05", formatDuration(5))
        assertEquals("0:00", formatDuration(-3))
    }

    @Test
    fun titleDependsOnResult() {
        assertEquals("Lekcija končana", resultTitle(outcome(4, 5, stars = 2)))
        assertEquals("Zmanjkalo je srčkov", resultTitle(outcome(1, 5, hearts = 0)))
        assertEquals("Boss premagan", resultTitle(outcome(5, 5, stars = 3, boss = true)))
    }

    @Test
    fun oneStarExplainsTheUnlockRule() {
        assertEquals(
            "Za odklep naslednjega poglavja potrebuješ vsaj 2 zvezdici.",
            resultMessage(outcome(2, 5, stars = 1)),
        )
    }

    @Test
    fun reviewListsWrongTasksInLessonOrder() {
        val lesson = Lesson(
            id = "l",
            tasks = listOf(
                Task(id = "t1", prompt = "A", answers = listOf("x", "y"), correct = listOf(1), explanation = "Ker y."),
                Task(id = "t2", prompt = "B", answers = listOf("x"), correct = listOf(0)),
                Task(id = "t3", type = "game", game = "plava_potone"),
            ),
        )
        val items = reviewItems(lesson, mistakes = listOf("t3", "t1"))
        assertEquals(listOf("A", "Mini igra"), items.map { it.prompt })
        assertEquals("y", items[0].answer)
        assertEquals("Ker y.", items[0].explanation)
        assertEquals("", items[1].answer)
    }

    @Test
    fun noMistakesMeansEmptyReview() {
        val lesson = Lesson(id = "l", tasks = listOf(Task(id = "t1")))
        assertEquals(emptyList<ReviewItem>(), reviewItems(lesson, emptyList()))
    }

    @Test
    fun levelBarFillsFromBeforeToAfter() {
        val p = levelProgress(xpBefore = 100, gained = 25)
        assertEquals(1, p.levelBefore)
        assertEquals(1, p.levelAfter)
        assertEquals(0.4f, p.fractionBefore, 0.001f)
        assertEquals(0.5f, p.fractionAfter, 0.001f)
        assertEquals(125, p.xpIntoLevel)
        assertEquals(125, p.xpToNext)
        assertEquals(false, p.leveledUp)
    }

    @Test
    fun crossingTheLevelLineIsANewLevel() {
        val p = levelProgress(xpBefore = 240, gained = 30)
        assertEquals(1, p.levelBefore)
        assertEquals(2, p.levelAfter)
        assertEquals(true, p.leveledUp)
        assertEquals(20, p.xpIntoLevel)
    }

    @Test
    fun noXpLeavesTheBarWhereItWas() {
        val p = levelProgress(xpBefore = 60, gained = 0)
        assertEquals(p.fractionBefore, p.fractionAfter, 0.0f)
        assertEquals(false, p.leveledUp)
    }
}
