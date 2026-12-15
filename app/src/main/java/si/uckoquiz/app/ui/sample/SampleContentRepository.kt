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

    /** Prva lekcija (enaka kot content/bit/bit_logicna_vrata_01.json). */
    private val vrata01 = Lesson(
        id = "bit_logicna_vrata_01", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 1, title = "Biti in vrata NE",
        explanation = Explanation(
            title = "Bit in vrata NE",
            steps = listOf(
                "Bit je najmanjši kos podatka v računalniku. Ima lahko samo dve vrednosti: 0 ali 1.",
                "0 pogosto beremo kot 'ne drži' ali 'izklopljeno', 1 pa kot 'drži' ali 'vklopljeno'.",
                "Logična vrata iz enega ali dveh bitov naredijo nov bit. Najpreprostejša so vrata NE (angl. NOT).",
                "Vrata NE bit obrnejo: NE 0 = 1 in NE 1 = 0.",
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
                prompt = "Koliko je NE 1?",
                answers = listOf("0", "1", "2"),
                correct = listOf(0),
                explanation = "Vrata NE obrnejo bit: iz 1 naredijo 0.",
            ),
            Task(
                id = "bit_logicna_vrata_01_t3",
                type = "choice",
                prompt = "Koliko je NE 0?",
                answers = listOf("0", "1"),
                correct = listOf(1),
                explanation = "Vrata NE obrnejo bit: iz 0 naredijo 1.",
            ),
            Task(
                id = "bit_logicna_vrata_01_t4",
                type = "choice",
                prompt = "Koliko je NE (NE 1)?",
                answers = listOf("0", "1"),
                correct = listOf(1),
                explanation = "NE 1 = 0, nato NE 0 = 1. Dvakrat obrnjen bit je spet enak začetnemu.",
                difficulty = 2,
            ),
            Task(
                id = "bit_logicna_vrata_01_t5",
                type = "match",
                prompt = "Poveži izraz z rezultatom.",
                pairs = listOf(MatchPair("NE 0", "1"), MatchPair("NE 1", "0"), MatchPair("NE (NE 0)", "0"), MatchPair("NE (NE 1)", "1")),
                explanation = "Vrata NE vsakič obrnejo bit; dvojni NE vrne začetni bit.",
                difficulty = 2,
            ),
            Task(
                id = "bit_logicna_vrata_01_t6",
                type = "drag",
                prompt = "Kaj je bit in kaj ni?",
                categories = listOf("Je bit", "Ni bit"),
                items = listOf(DragItem("0", "Je bit"), DragItem("1", "Je bit"), DragItem("2", "Ni bit"), DragItem("10", "Ni bit"), DragItem("NE 0", "Je bit"), DragItem("−1", "Ni bit")),
                explanation = "Bit je samo 0 ali 1. Tudi NE 0 je bit, ker je njegov rezultat 1.",
                difficulty = 2,
            ),
        ),
    )

    /** Mini igra poglavja (content/bit/bit_logicna_vrata_igra.json): stopnja bit_01 v Matfabu. */
    private val vrataIgra = Lesson(
        id = "bit_logicna_vrata_igra", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 4, title = "Tovarna bitov",
        tasks = listOf(
            Task(
                id = "bit_logicna_vrata_igra_t1", type = "game", game = "matfab",
                prompt = "Zgradi tovarno, ki z vrati NE, IN in ALI ladji dostavi ničle in enice.",
                config = mapOf("level" to "bit_01"),
            ),
        ),
    )

    val lessons: List<Lesson> = listOf(
        vrata01,
        Lesson(id = "bit_logicna_vrata_02", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 2, title = "Vrata IN"),
        Lesson(id = "bit_logicna_vrata_03", subjectId = "bit", chapterId = "bit_logicna_vrata", order = 3, title = "Vrata ALI"),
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
