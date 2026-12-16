package si.uckoquiz.app.ui.sample

import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.DragItem
import si.uckoquiz.app.domain.Explanation
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.LessonProgress
import si.uckoquiz.app.domain.MatchPair
import si.uckoquiz.app.domain.Subject
import si.uckoquiz.app.domain.Task

/**
 * Vzorčna vsebina za predoglede in teste: isti predmet in poglavje kot content/.
 */
object SampleContent {
    val subjects = listOf(
        Subject(id = "bit", name = "Bitna matematika", order = 1, color = "#3A4BC8", icon = "memory"),
    )

    val chapters = listOf(
        Chapter(id = "bit_logicna_vrata", subjectId = "bit", order = 1, title = "Logična vrata IN, ALI, NE", highSchool = true),
    )

    /** Prva lekcija (enaka kot content/bit/bit_logicna_vrata_01.json): osnove bitov, pred vsemi vrati. */
    private val vrata01 = Lesson(
        id = "bit_logicna_vrata_01", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 1, title = "Biti",
        explanation = Explanation(
            title = "Bit",
            steps = listOf(
                "Bit je najmanjši kos podatka v računalniku. Ima lahko samo dve vrednosti: 0 ali 1.",
                "0 pogosto beremo kot 'ne drži' ali 'izklopljeno', 1 pa kot 'drži' ali 'vklopljeno'.",
                "Več bitov skupaj da več kombinacij: dva bita imata štiri (00, 01, 10 in 11), osem bitov pa je en bajt.",
                "Logična vrata iz bitov naredijo nov bit. Vrata IN, NE in ALI so naslednje tri lekcije, ki jih lahko rešuješ v poljubnem vrstnem redu.",
            ),
        ),
        tasks = listOf(
            Task(
                id = "bit_logicna_vrata_01_t1",
                type = "choice",
                prompt = "Koliko različnih vrednosti ima en bit?",
                answers = listOf("2", "10", "1"),
                correct = listOf(0),
                explanation = "Bit je lahko samo 0 ali 1, torej ima dve vrednosti.",
            ),
            Task(
                id = "bit_logicna_vrata_01_t2",
                type = "choice",
                prompt = "Kaj običajno pomeni bit 1?",
                answers = listOf("Drži, vklopljeno", "Ne drži, izklopljeno", "Napako"),
                correct = listOf(0),
                explanation = "1 beremo kot 'drži' ali 'vklopljeno', 0 kot 'ne drži' ali 'izklopljeno'.",
            ),
            Task(
                id = "bit_logicna_vrata_01_t3",
                type = "choice",
                prompt = "Koliko različnih kombinacij dobimo z dvema bitoma?",
                answers = listOf("2", "3", "4"),
                correct = listOf(2),
                explanation = "00, 01, 10 in 11: vsak bit ima dve vrednosti, 2 × 2 = 4.",
            ),
            Task(
                id = "bit_logicna_vrata_01_t4",
                type = "choice",
                prompt = "Koliko bitov je v enem bajtu?",
                answers = listOf("8", "2", "10"),
                correct = listOf(0),
                explanation = "Bajt je skupina osmih bitov.",
            ),
            Task(
                id = "bit_logicna_vrata_01_t5",
                type = "match",
                prompt = "Poveži dva bita z opisom stikal.",
                pairs = listOf(MatchPair("00", "Obe stikali izklopljeni"), MatchPair("11", "Obe stikali vklopljeni"), MatchPair("10", "Samo prvo stikalo vklopljeno"), MatchPair("01", "Samo drugo stikalo vklopljeno")),
                explanation = "Vsak bit opisuje eno stikalo: 1 je vklopljeno, 0 izklopljeno.",
                difficulty = 2,
            ),
            Task(
                id = "bit_logicna_vrata_01_t6",
                type = "drag",
                prompt = "Kaj je en bit in kaj ni?",
                categories = listOf("Je bit", "Ni bit"),
                items = listOf(DragItem("0", "Je bit"), DragItem("1", "Je bit"), DragItem("2", "Ni bit"), DragItem("10", "Ni bit"), DragItem("0,5", "Ni bit"), DragItem("−1", "Ni bit")),
                explanation = "En bit je samo 0 ali 1. 10 sta že dva bita, 2, 0,5 in −1 pa niso biti.",
                difficulty = 2,
            ),
        ),
    )

    /** Mini igra poglavja (content/bit/bit_logicna_vrata_igra.json): stopnja bit_01 v Matfabu. */
    private val vrataIgra = Lesson(
        id = "bit_logicna_vrata_igra", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 5, title = "Tovarna bitov",
        requires = listOf("bit_logicna_vrata_02", "bit_logicna_vrata_ne", "bit_logicna_vrata_03"),
        tasks = listOf(
            Task(
                id = "bit_logicna_vrata_igra_t1", type = "game", game = "matfab",
                prompt = "Zgradi tovarno, ki z vrati NE, IN in ALI ladji dostavi ničle in enice.",
                config = mapOf("level" to "bit_01"),
            ),
        ),
    )

    // Za bitmi so vrata IN, NE in ALI vzporedna: odprejo se hkrati in jih rešuješ v poljubnem vrstnem redu.
    private val poBitih = listOf("bit_logicna_vrata_01")

    val lessons: List<Lesson> = listOf(
        vrata01,
        Lesson(id = "bit_logicna_vrata_02", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 2, title = "Vrata IN", requires = poBitih),
        Lesson(id = "bit_logicna_vrata_ne", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 3, title = "Vrata NE", requires = poBitih),
        Lesson(id = "bit_logicna_vrata_03", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 4, title = "Vrata ALI", requires = poBitih),
        vrataIgra,
    )

    // Napredek za prikaz: nekaj opravljenih lekcij, da se vidijo vsa stanja krogcev
    val demoProgress = mapOf(
        "bit_logicna_vrata_01" to LessonProgress(stars = 3),
    )

    // ZAČASNO za lokalno testiranje: vse lekcije imajo 3 zvezdice, zato je vsa pot odklenjena.
    val unlockAllProgress: Map<String, LessonProgress> = lessons.associate { it.id to LessonProgress(stars = 3) }
}

/**
 * ContentRepository z vzorčno vsebino v pomnilniku. Ko bo vsebina v Firestoru (UQ-20),
 * ga v UckoApp zamenjamo s FirestoreContentRepository(). saveResult si napredek zapomni do zaprtja aplikacije.
 */
class SampleContentRepository(
    initialProgress: Map<String, LessonProgress> = SampleContent.demoProgress,
) : ContentRepository {
    private val progress = initialProgress.toMutableMap()

    override suspend fun getSubjects(): List<Subject> = SampleContent.subjects

    override suspend fun getChapters(subjectId: String): List<Chapter> =
        SampleContent.chapters.filter { it.subjectId == subjectId }.sortedBy { it.order }

    override suspend fun getLessons(chapterId: String): List<Lesson> =
        SampleContent.lessons.filter { it.chapterId == chapterId }.sortedBy { it.order }

    override suspend fun getLesson(lessonId: String): Lesson =
        SampleContent.lessons.first { it.id == lessonId }

    override suspend fun getProgress(): Map<String, LessonProgress> = progress.toMap()

    override suspend fun saveResult(lessonId: String, stars: Int, xp: Int, mistakes: List<String>, perfect: Boolean) {
        val old = progress[lessonId] ?: LessonProgress()
        progress[lessonId] = old.copy(
            stars = maxOf(old.stars, stars),
            attempts = old.attempts + 1,
            mistakes = mistakes,
            completedAt = System.currentTimeMillis(),
            perfect = old.perfect || perfect,
        )
    }

    override suspend fun saveMistakes(lessonId: String, mistakes: List<String>) {
        val old = progress[lessonId] ?: return
        progress[lessonId] = old.copy(mistakes = mistakes)
    }
}
