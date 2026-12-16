package si.uckoquiz.app.ui.exam

import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.Task
import si.uckoquiz.app.ui.lesson.TaskAnswer
import si.uckoquiz.app.ui.lesson.isAnswerCorrect
import kotlin.random.Random

/*
 * Priprava na test: mešana vprašanja iz vseh poglavij predmeta, na čas, brez sprotnih rešitev,
 * na koncu ocena od 1 do 5 in pregled po poglavjih. Pravila so tukaj (brez Androida, testirana).
 */

/** Vrste nalog, ki pridejo v test (mini igre in poslušanje ne). */
val EXAM_TASK_TYPES = setOf("choice", "match", "drag")

const val EXAM_SIZE = 15
const val SECONDS_PER_QUESTION = 60

/** Eno vprašanje testa in poglavje, iz katerega je. */
data class ExamQuestion(val task: Task, val chapterId: String, val chapterTitle: String, val chapterOrder: Int = 0)

/** Vse naloge predmeta, primerne za test: iz navadnih lekcij (ne boss), samo vrste iz [EXAM_TASK_TYPES]. */
fun examPool(chapters: List<Chapter>, lessons: Map<String, List<Lesson>>): List<ExamQuestion> =
    chapters.sortedBy { it.order }.flatMap { chapter ->
        lessons[chapter.id].orEmpty()
            .filter { !it.boss }
            .flatMap { it.tasks }
            .filter { it.type in EXAM_TASK_TYPES && isUsable(it) }
            .map { ExamQuestion(it, chapter.id, chapter.title, chapter.order) }
    }

private fun isUsable(task: Task): Boolean = when (task.type) {
    "choice" -> task.answers.size >= 2 && task.correct.isNotEmpty() && task.correct.all { it in task.answers.indices }
    "match" -> task.pairs.size >= 2
    "drag" -> task.items.isNotEmpty() && task.categories.isNotEmpty()
    else -> false
}

/**
 * Izbere [size] vprašanj enakomerno iz vseh poglavij (po vrsti: eno iz vsakega poglavja, nato spet),
 * nato jih premeša. Pri izbirnih nalogah premeša tudi odgovore (v vsebini je pravilni vedno prvi).
 */
fun buildExam(pool: List<ExamQuestion>, size: Int = EXAM_SIZE, random: Random = Random.Default): List<ExamQuestion> {
    val byChapter = pool.groupBy { it.chapterId }.values.map { it.shuffled(random).toMutableList() }
    val picked = mutableListOf<ExamQuestion>()
    while (picked.size < size && byChapter.any { it.isNotEmpty() }) {
        byChapter.forEach { if (it.isNotEmpty() && picked.size < size) picked += it.removeAt(0) }
    }
    return picked.shuffled(random).map { it.copy(task = shuffleAnswers(it.task, random)) }
}

/** Premeša odgovore izbirne naloge in ustrezno popravi indekse pravilnih. */
fun shuffleAnswers(task: Task, random: Random = Random.Default): Task {
    if (task.type != "choice" || task.answers.size < 2) return task
    val order = task.answers.indices.shuffled(random)
    return task.copy(
        answers = order.map { task.answers[it] },
        correct = task.correct.map { order.indexOf(it) }.sorted(),
    )
}

/** Čas za test: minuta na vprašanje. */
fun examSeconds(questions: Int): Int = questions * SECONDS_PER_QUESTION

/** Ocena po lestvici na fakulteti: pod 50 % nezadostno (5), nato od 6 do 10 na vsakih 10 %. */
fun gradeFor(percent: Int): Int = when {
    percent >= 90 -> 10
    percent >= 80 -> 9
    percent >= 70 -> 8
    percent >= 60 -> 7
    percent >= 50 -> 6
    else -> 5
}

fun gradeName(grade: Int): String = when (grade) {
    10 -> "odlično"
    9, 8 -> "prav dobro"
    7 -> "dobro"
    6 -> "zadostno"
    else -> "nezadostno"
}

/** Meje ocen za prikaz pred začetkom testa. */
val GRADE_SCALE = listOf(
    "10" to "90–100 %", "9" to "80–89 %", "8" to "70–79 %", "7" to "60–69 %", "6" to "50–59 %", "5" to "0–49 %",
)

/** Rezultat po poglavju. */
data class ChapterScore(val chapterTitle: String, val correct: Int, val total: Int) {
    val percent: Int get() = if (total == 0) 0 else correct * 100 / total
}

data class ExamReport(
    val correct: Int,
    val total: Int,
    val seconds: Int,
    val chapters: List<ChapterScore>,
    val mistakes: List<ExamQuestion>,
) {
    val percent: Int get() = if (total == 0) 0 else correct * 100 / total
    val grade: Int get() = gradeFor(percent)

    /** Poglavje z najnižjim deležem (ki ni 100 %), da učenec ve, kaj naj ponovi. */
    val weakest: ChapterScore? get() = chapters.filter { it.correct < it.total }.minByOrNull { it.percent }
}

/** Oceni test. Neodgovorjena vprašanja (zmanjkalo je časa) štejejo kot napačna. */
fun gradeExam(questions: List<ExamQuestion>, answers: Map<Int, TaskAnswer>, seconds: Int): ExamReport {
    val ok = questions.indices.map { i -> answers[i]?.let { isAnswerCorrect(questions[i].task, it) } ?: false }
    // poglavja v vrstnem redu predmeta, ne v (premešanem) vrstnem redu vprašanj
    val chapters = questions.indices.sortedBy { questions[it].chapterOrder }.groupBy { questions[it].chapterId }.map { (_, idx) ->
        ChapterScore(questions[idx.first()].chapterTitle, idx.count { ok[it] }, idx.size)
    }
    return ExamReport(
        correct = ok.count { it },
        total = questions.size,
        seconds = seconds,
        chapters = chapters,
        mistakes = questions.filterIndexed { i, _ -> !ok[i] },
    )
}
