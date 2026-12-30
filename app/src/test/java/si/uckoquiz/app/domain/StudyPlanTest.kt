package si.uckoquiz.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyPlanTest {

    private val today = LocalDate.of(2027, 1, 5)
    private fun plan(daysToExam: Long) = SubjectPlan(examDate = today.plusDays(daysToExam))

    @Test
    fun lessonsAreSpreadOverTheDaysBeforeTheExam() {
        assertEquals(PlanToday(PlanStatus.STUDY, 10, 1, 5, goal = 1), StudyPlan.forToday(plan(10), today, 5))
        assertEquals(PlanToday(PlanStatus.STUDY, 5, 2, 9, goal = 2), StudyPlan.forToday(plan(5), today, 9))
        assertEquals(PlanToday(PlanStatus.STUDY, 1, 7, 7, goal = 7), StudyPlan.forToday(plan(1), today, 7))
    }

    @Test
    fun followingThePlanFinishesBeforeTheExam() {
        for (lessons in 0..30) for (days in 1L..20L) {
            val exam = today.plusDays(days)
            var remaining = lessons
            var day = today
            while (day < exam) {
                remaining -= StudyPlan.forToday(SubjectPlan(examDate = exam), day, remaining).today
                day = day.plusDays(1)
            }
            assertEquals("$lessons lessons in $days days", 0, remaining)
        }
    }

    @Test
    fun theDailyGoalDoesNotGrowWhileLessonsAreBeingDone() {
        val started = StudyPlan.startDay(plan(5), today, 9) // cilj 2 na dan
        assertEquals(1, StudyPlan.forToday(started, today, 8).today)
        assertEquals(1, StudyPlan.forToday(started, today, 8).done)
        assertEquals("Danes naredi še 1 lekcijo", StudyPlan.advice(StudyPlan.forToday(started, today, 8)))
        assertEquals(PlanToday(PlanStatus.DAY_DONE, 5, 0, 7, goal = 2), StudyPlan.forToday(started, today, 7))
        assertEquals(PlanStatus.DAY_DONE, StudyPlan.forToday(started, today, 4).status)
    }

    @Test
    fun aSkippedDayRaisesTheGoal() {
        val started = StudyPlan.startDay(plan(4), today, 8)
        assertEquals(2, StudyPlan.forToday(started, today, 8).today)
        assertEquals(4, StudyPlan.forToday(started, today.plusDays(2), 8).today)
    }

    @Test
    fun theStartOfTheDayIsRememberedOnce() {
        val started = StudyPlan.startDay(plan(5), today, 9)
        assertEquals(started, StudyPlan.startDay(started, today, 7))
        assertEquals(7, StudyPlan.startDay(started, today.plusDays(1), 7).dayRemaining)
        // V vsebino so prišle nove lekcije.
        assertEquals(12, StudyPlan.startDay(started, today, 12).dayRemaining)
    }

    @Test
    fun specialDaysHaveTheirOwnStatus() {
        assertEquals(PlanStatus.NO_DATE, StudyPlan.forToday(SubjectPlan(), today, 5).status)
        assertEquals(PlanStatus.PAST, StudyPlan.forToday(plan(-1), today, 5).status)
        assertEquals(PlanStatus.EXAM_TODAY, StudyPlan.forToday(plan(0), today, 5).status)
        assertEquals(PlanStatus.ALL_DONE, StudyPlan.forToday(plan(3), today, 0).status)
    }

    @Test
    fun attemptsSurviveSavingAndBrokenOnesAreSkipped() {
        val attempts = listOf(ExamAttempt(today, 6, 55), ExamAttempt(today.plusDays(1), 9, 86))
        val text = StudyPlan.encodeAttempts(attempts)
        assertEquals(attempts, StudyPlan.decodeAttempts(text))
        assertEquals(attempts, StudyPlan.decodeAttempts("nekaj|$text|2027-01-05;x;1|2027-01-05;7"))
        assertEquals(emptyList<ExamAttempt>(), StudyPlan.decodeAttempts(""))
    }

    @Test
    fun onlyTheLastAttemptsAreKept() {
        val full = (1..MAX_ATTEMPTS + 3).fold(SubjectPlan()) { p, i -> StudyPlan.addAttempt(p, ExamAttempt(today, 5, i)) }
        assertEquals(MAX_ATTEMPTS, full.attempts.size)
        assertEquals(MAX_ATTEMPTS + 3, full.attempts.last().percent)
        assertEquals("6 → 7", StudyPlan.gradesText(listOf(ExamAttempt(today, 6, 50), ExamAttempt(today, 7, 60))))
    }

    @Test
    fun textsFollowSlovenianGrammar() {
        assertEquals(
            listOf("1 lekcija", "2 lekciji", "3 lekcije", "4 lekcije", "5 lekcij", "11 lekcij", "101 lekcija"),
            listOf(1, 2, 3, 4, 5, 11, 101).map(StudyPlan::lessonsText),
        )
        assertEquals("Izpit je jutri", StudyPlan.title(StudyPlan.forToday(plan(1), today, 5)))
        assertEquals("Izpit čez 10 dni", StudyPlan.title(StudyPlan.forToday(plan(10), today, 5)))
        assertEquals("Danes naredi 1 lekcijo", StudyPlan.advice(StudyPlan.forToday(plan(10), today, 5)))
        assertEquals("Danes naredi 2 lekciji", StudyPlan.advice(StudyPlan.forToday(plan(5), today, 9)))
        assertEquals("5. 1. 2027", StudyPlan.dateText(today))
    }

    @Test
    fun theCalendarPreviewMatchesThePlan() {
        assertEquals("Načrt: 1 lekcija na dan", StudyPlan.preview(today.plusDays(10), today, 5))
        assertEquals("Načrt: 2 lekciji na dan", StudyPlan.preview(today.plusDays(5), today, 9))
        assertEquals("Izpit je danes", StudyPlan.preview(today, today, 5))
        assertEquals("Vse lekcije so že opravljene", StudyPlan.preview(today.plusDays(3), today, 0))
    }
}
