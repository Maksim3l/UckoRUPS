package si.uckoquiz.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/*
 * Izpitni načrt: študent predmetu nastavi datum izpita, načrt pa preostale lekcije razporedi po dneh
 * do izpita in hrani ocene poskusnih testov. Pravila so tukaj (brez Androida, testirana).
 */

/** Ocena enega oddanega poskusnega testa. */
data class ExamAttempt(val date: LocalDate, val grade: Int, val percent: Int)

/**
 * Načrt enega predmeta. [day] in [dayRemaining] povesta, koliko lekcij je manjkalo na začetku dneva:
 * dnevni cilj se zato med dnem ne spreminja, ko študent lekcije opravlja.
 */
data class SubjectPlan(
    val examDate: LocalDate? = null,
    val attempts: List<ExamAttempt> = emptyList(),
    val day: LocalDate? = null,
    val dayRemaining: Int = 0,
)

/** Koliko testov se hrani; starejši izpadejo. */
const val MAX_ATTEMPTS = 10

enum class PlanStatus { NO_DATE, PAST, EXAM_TODAY, ALL_DONE, DAY_DONE, STUDY }

/** Kaj načrt pokaže danes. [goal] je današnji cilj, [today] pa, koliko lekcij od njega še manjka. */
data class PlanToday(
    val status: PlanStatus,
    val daysLeft: Int = 0,
    val today: Int = 0,
    val remaining: Int = 0,
    val goal: Int = 0,
) {
    val done: Int get() = goal - today
}

object StudyPlan {

    /** Ob prvem branju v dnevu si zapomni, koliko lekcij manjka. Nove lekcije v vsebini cilj povečajo. */
    fun startDay(plan: SubjectPlan, today: LocalDate, remaining: Int): SubjectPlan =
        if (plan.day == today && remaining <= plan.dayRemaining) plan
        else plan.copy(day = today, dayRemaining = remaining)

    /**
     * Preostale lekcije se enakomerno razdelijo na dni pred izpitom (dan izpita ne šteje), navzgor
     * zaokroženo. Izpuščen dan zato sam od sebe poveča cilj naslednjih dni.
     */
    fun forToday(plan: SubjectPlan, today: LocalDate, remaining: Int): PlanToday {
        val exam = plan.examDate ?: return PlanToday(PlanStatus.NO_DATE, remaining = remaining)
        val days = ChronoUnit.DAYS.between(today, exam).toInt()
        if (days < 0) return PlanToday(PlanStatus.PAST, remaining = remaining)
        if (days == 0) return PlanToday(PlanStatus.EXAM_TODAY, remaining = remaining)
        if (remaining == 0) return PlanToday(PlanStatus.ALL_DONE, daysLeft = days)

        val atStart = startDay(plan, today, remaining).dayRemaining
        val goal = perDay(atStart, days)
        val left = (goal - (atStart - remaining)).coerceAtLeast(0)
        val status = if (left == 0) PlanStatus.DAY_DONE else PlanStatus.STUDY
        return PlanToday(status, daysLeft = days, today = left, remaining = remaining, goal = goal)
    }

    /** Lekcij na dan, navzgor zaokroženo, da se do izpita vse izide. */
    private fun perDay(lessons: Int, days: Int): Int = (lessons + days - 1) / days

    fun addAttempt(plan: SubjectPlan, attempt: ExamAttempt): SubjectPlan =
        plan.copy(attempts = (plan.attempts + attempt).takeLast(MAX_ATTEMPTS))

    /** "2026-12-30;7;72|2027-01-04;9;85" za shranjevanje na telefonu. */
    fun encodeAttempts(attempts: List<ExamAttempt>): String =
        attempts.joinToString("|") { "${it.date};${it.grade};${it.percent}" }

    /** Pokvarjen zapis izpade, ostali ostanejo. */
    fun decodeAttempts(text: String): List<ExamAttempt> = text.split("|").mapNotNull { part ->
        val bits = part.split(";")
        val date = parseDay(bits[0]) ?: return@mapNotNull null
        val grade = bits.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        val percent = bits.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
        ExamAttempt(date, grade, percent)
    }

    fun parseDay(text: String): LocalDate? = runCatching { LocalDate.parse(text) }.getOrNull()

    /** "1 lekcija", "2 lekciji", "3 lekcije", "5 lekcij"; [accusative] da tožilnik ("naredi 1 lekcijo"). */
    fun lessonsText(count: Int, accusative: Boolean = false): String = "$count " + when (count % 100) {
        1 -> if (accusative) "lekcijo" else "lekcija"
        2 -> "lekciji"
        3, 4 -> "lekcije"
        else -> "lekcij"
    }

    /** "2. 1. 2027" */
    fun dateText(date: LocalDate): String = "${date.dayOfMonth}. ${date.monthValue}. ${date.year}"

    /** Kdaj je izpit; pri [PlanStatus.NO_DATE] ime funkcije. */
    fun title(plan: PlanToday): String = when (plan.status) {
        PlanStatus.NO_DATE -> "Izpitni načrt"
        PlanStatus.PAST -> "Izpit je mimo"
        PlanStatus.EXAM_TODAY -> "Izpit je danes"
        else -> if (plan.daysLeft == 1) "Izpit je jutri" else "Izpit čez ${plan.daysLeft} dni"
    }

    /** Glavno sporočilo: kaj naj študent naredi zdaj. */
    fun advice(plan: PlanToday): String = when (plan.status) {
        PlanStatus.NO_DATE -> "Povej, kdaj imaš izpit, in vsak dan ti pokažemo, koliko lekcij te čaka."
        PlanStatus.PAST -> "Imaš nov rok? Izberi datum in dobiš nov načrt."
        PlanStatus.EXAM_TODAY -> "Srečno!"
        PlanStatus.ALL_DONE -> "Vse lekcije so opravljene. Preveri se s poskusnim testom."
        PlanStatus.DAY_DONE -> "Današnji cilj je dosežen!"
        PlanStatus.STUDY -> "Danes naredi " + (if (plan.done > 0) "še " else "") + lessonsText(plan.today, accusative = true)
    }

    /** V koledarju, še preden študent datum shrani: koliko dela na dan pomeni izbrani dan. */
    fun preview(exam: LocalDate, today: LocalDate, remaining: Int): String {
        val days = ChronoUnit.DAYS.between(today, exam).toInt()
        return when {
            days <= 0 -> "Izpit je danes"
            remaining == 0 -> "Vse lekcije so že opravljene"
            else -> "Načrt: ${lessonsText(perDay(remaining, days))} na dan"
        }
    }

    /** "6 → 7 → 9": zadnjih nekaj ocen, najnovejša zadnja. */
    fun gradesText(attempts: List<ExamAttempt>, last: Int = 5): String =
        attempts.takeLast(last).joinToString(" → ") { it.grade.toString() }
}
