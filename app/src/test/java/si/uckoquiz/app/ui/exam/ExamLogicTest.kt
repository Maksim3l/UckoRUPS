package si.uckoquiz.app.ui.exam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.MatchPair
import si.uckoquiz.app.domain.Task
import si.uckoquiz.app.ui.lesson.TaskAnswer
import kotlin.random.Random

class ExamLogicTest {

    private fun choice(id: String) = Task(id = id, type = "choice", prompt = id, answers = listOf("prav", "narobe", "tudi narobe"), correct = listOf(0))

    private val chapters = listOf(
        Chapter(id = "a", order = 1, title = "Gibanje"),
        Chapter(id = "b", order = 2, title = "Sile"),
    )
    private val lessons = mapOf(
        "a" to listOf(
            Lesson(id = "a1", tasks = (1..10).map { choice("a1_t$it") }),
            Lesson(id = "a_igra", tasks = listOf(Task(id = "a_igra_t1", type = "game", game = "pretvori_enote"))),
            Lesson(id = "a_boss", boss = true, tasks = listOf(choice("a_boss_t1"))),
        ),
        "b" to listOf(
            Lesson(id = "b1", tasks = (1..3).map { choice("b1_t$it") } +
                Task(id = "b1_m", type = "match", pairs = listOf(MatchPair("F", "N"), MatchPair("m", "kg")))),
        ),
    )

    @Test
    fun poolSkipsGamesAndBosses() {
        val pool = examPool(chapters, lessons)
        assertEquals(14, pool.size)
        assertTrue(pool.none { it.task.type == "game" || it.task.id.startsWith("a_boss") })
        assertEquals("Sile", pool.first { it.task.id == "b1_m" }.chapterTitle)
    }

    @Test
    fun examTakesFromEveryChapter() {
        val pool = examPool(chapters, lessons)
        repeat(20) { seed ->
            val exam = buildExam(pool, size = 8, random = Random(seed))
            assertEquals(8, exam.size)
            assertEquals(8, exam.map { it.task.id }.toSet().size)
            // poglavje b ima samo 4 naloge, a vse pridejo v test, ker se poglavja izmenjujejo
            assertEquals(4, exam.count { it.chapterId == "b" })
        }
        assertEquals(14, buildExam(pool, size = 50).size)
    }

    @Test
    fun shuffledAnswersKeepTheCorrectOne() {
        val task = choice("x")
        repeat(20) { seed ->
            val shuffled = shuffleAnswers(task, Random(seed))
            assertEquals(task.answers.toSet(), shuffled.answers.toSet())
            assertEquals("prav", shuffled.answers[shuffled.correct.single()])
        }
    }

    @Test
    fun gradesFollowTheScale() {
        assertEquals(5, gradeFor(0))
        assertEquals(5, gradeFor(49))
        assertEquals(6, gradeFor(50))
        assertEquals(6, gradeFor(59))
        assertEquals(7, gradeFor(60))
        assertEquals(8, gradeFor(70))
        assertEquals(9, gradeFor(89))
        assertEquals(10, gradeFor(90))
        assertEquals(10, gradeFor(100))
        assertEquals("nezadostno", gradeName(5))
        assertEquals("prav dobro", gradeName(8))
        assertEquals("odlično", gradeName(10))
    }

    @Test
    fun gradingCountsUnansweredAsWrong() {
        val questions = listOf(
            ExamQuestion(choice("1"), "a", "Gibanje"),
            ExamQuestion(choice("2"), "a", "Gibanje"),
            ExamQuestion(choice("3"), "b", "Sile"),
            ExamQuestion(choice("4"), "b", "Sile"),
        )
        val report = gradeExam(
            questions,
            mapOf(0 to TaskAnswer.Choice(setOf(0)), 1 to TaskAnswer.Choice(setOf(0)), 2 to TaskAnswer.Choice(setOf(1))),
            seconds = 100,
        )
        assertEquals(2, report.correct)
        assertEquals(50, report.percent)
        assertEquals(6, report.grade)
        assertEquals(listOf("3", "4"), report.mistakes.map { it.task.id })
        assertEquals("Sile", report.weakest?.chapterTitle)
        assertEquals(listOf(ChapterScore("Gibanje", 2, 2), ChapterScore("Sile", 0, 2)), report.chapters)
    }

    @Test
    fun chaptersAreListedInSubjectOrder() {
        val questions = listOf(
            ExamQuestion(choice("1"), "b", "Sile", 2),
            ExamQuestion(choice("2"), "a", "Gibanje", 1),
            ExamQuestion(choice("3"), "b", "Sile", 2),
        )
        assertEquals(listOf("Gibanje", "Sile"), gradeExam(questions, emptyMap(), 0).chapters.map { it.chapterTitle })
    }

    @Test
    fun allCorrectHasNoWeakestChapter() {
        val questions = listOf(ExamQuestion(choice("1"), "a", "Gibanje"))
        val report = gradeExam(questions, mapOf(0 to TaskAnswer.Choice(setOf(0))), seconds = 10)
        assertEquals(10, report.grade)
        assertNull(report.weakest)
    }
}
