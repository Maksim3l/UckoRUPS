package si.uckoquiz.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveRulesTest {

    private fun task(id: String, type: String = "choice") = Task(id = id, type = type)

    private fun lesson(id: String, vararg tasks: Task) =
        Lesson(id = id, subjectId = "mat", tasks = tasks.toList())

    private fun done(at: Long, vararg mistakes: String) =
        LessonProgress(stars = 2, mistakes = mistakes.toList(), completedAt = at)

    @Test
    fun repeatTakesOnlyTheTasksTheStudentGotWrong() {
        val lessons = listOf(lesson("l1", task("l1_t1"), task("l1_t2"), task("l1_t3")))
        val session = AdaptiveRules.repeatSession("mat", lessons, mapOf("l1" to done(1, "l1_t1", "l1_t3")))

        assertEquals(listOf("l1_t1", "l1_t3"), session!!.lesson.tasks.map { it.id })
        assertEquals(AdaptiveRules.REPEAT_LESSON_ID, session.lesson.id)
        assertEquals(mapOf("l1_t1" to "l1", "l1_t3" to "l1"), session.lessonByTask)
    }

    @Test
    fun nothingToRepeatGivesNoLesson() {
        val lessons = listOf(lesson("l1", task("l1_t1")))
        assertNull(AdaptiveRules.repeatSession("mat", lessons, emptyMap()))
        assertNull(AdaptiveRules.repeatSession("mat", lessons, mapOf("l1" to done(1))))
    }

    @Test
    fun mistakesFromTheNewestLessonComeFirst() {
        val lessons = listOf(
            lesson("old", task("old_t1")),
            lesson("new", task("new_t1")),
        )
        val progress = mapOf("old" to done(100, "old_t1"), "new" to done(900, "new_t1"))

        val session = AdaptiveRules.repeatSession("mat", lessons, progress)

        assertEquals(listOf("new_t1", "old_t1"), session!!.lesson.tasks.map { it.id })
    }

    @Test
    fun taskThatIsNoLongerInTheContentIsDropped() {
        // "l1_t9" je ostal zapisan med napakami, iz vsebine pa je bil medtem odstranjen.
        val lessons = listOf(lesson("l1", task("l1_t1")))
        val session = AdaptiveRules.repeatSession("mat", lessons, mapOf("l1" to done(1, "l1_t1", "l1_t9")))

        assertEquals(listOf("l1_t1"), session!!.lesson.tasks.map { it.id })
    }

    @Test
    fun miniGamesAreLeftOutOfTheRepeat() {
        val lessons = listOf(lesson("l1", task("l1_t1", type = "game"), task("l1_t2")))
        val session = AdaptiveRules.repeatSession("mat", lessons, mapOf("l1" to done(1, "l1_t1", "l1_t2")))

        assertEquals(listOf("l1_t2"), session!!.lesson.tasks.map { it.id })
    }

    @Test
    fun theRepeatStaysShort() {
        val tasks = (1..20).map { task("l1_t$it") }
        val lessons = listOf(lesson("l1", *tasks.toTypedArray()))
        val progress = mapOf("l1" to done(1, *tasks.map { it.id }.toTypedArray()))

        val session = AdaptiveRules.repeatSession("mat", lessons, progress)

        assertEquals(AdaptiveRules.MAX_TASKS, session!!.lesson.tasks.size)
        assertTrue(AdaptiveRules.MAX_TASKS < tasks.size)
    }

    @Test
    fun solvedTasksLeaveTheMistakesButMissedOnesStay() {
        val old = listOf("t1", "t2", "t3")
        // t1 in t2 sta bila v ponovitvi, t2 je bil spet zgrešen; t3 ponovitev ni zajela.
        assertEquals(
            listOf("t2", "t3"),
            AdaptiveRules.remainingMistakes(old, shown = setOf("t1", "t2"), missedAgain = setOf("t2")),
        )
        assertEquals(old, AdaptiveRules.remainingMistakes(old, shown = emptySet(), missedAgain = emptySet()))
        assertEquals(
            emptyList<String>(),
            AdaptiveRules.remainingMistakes(old, shown = old.toSet(), missedAgain = emptySet()),
        )
    }
}
