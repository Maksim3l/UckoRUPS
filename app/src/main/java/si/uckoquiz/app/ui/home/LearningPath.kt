package si.uckoquiz.app.ui.home

import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.LessonProgress

enum class NodeKind { LESSON, GAME, BOSS }

enum class NodeState { LOCKED, CURRENT, DONE }

data class PathNode(
    val lessonId: String,
    val title: String,
    val kind: NodeKind,
    val state: NodeState,
    val stars: Int,
    /** Opravljeno brez napake: zlat krogec. Z napakami: barva predmeta. */
    val perfect: Boolean = false,
    /** Lekcije, ki morajo biti opravljene pred to; drevo med njimi riše povezave. */
    val requires: List<String> = emptyList(),
)

// Eno poglavje na poti- naslov poglavja in njegovi krogci
data class PathSection(val chapter: Chapter, val nodes: List<PathNode>)

// za prvata lekcija od novoto poglavje mora posledniot krogec od prethodnoto poglavje da ima vsaj 2 zvezdici
const val STARS_TO_UNLOCK_CHAPTER = 2

/** Zvezdice, ki jih potrebuje zahtevana lekcija: 1 v istem poglavju, 2 za prehod v novo poglavje. */
fun starsNeeded(sameChapter: Boolean): Int = if (sameChapter) 1 else STARS_TO_UNLOCK_CHAPTER

fun Lesson.isGame(): Boolean = tasks.isNotEmpty() && tasks.all { it.type == "game" }

/**
 * Iz poglavij, lekcij in napredka sestavi učno pot.
 * Pravila: lekcija se odklene, ko imajo vse lekcije iz njenega seznama [Lesson.requires] dovolj zvezdic
 * (1 v istem poglavju, 2 v prejšnjem poglavju). Lekcija brez seznama zahteva prejšnjo lekcijo po vrsti,
 * prva lekcija poglavja pa zadnjo lekcijo prejšnjega poglavja. Prva lekcija predmeta je odprta.
 * [unlockAll] (razvijalski način) odklene vse lekcije ne glede na napredek.
 */
fun buildPath(
    chapters: List<Chapter>,
    lessonsByChapter: Map<String, List<Lesson>>,
    progress: Map<String, LessonProgress>,
    unlockAll: Boolean = false,
): List<PathSection> {
    val sortedChapters = chapters.sortedBy { it.order }
    val sortedLessons = sortedChapters.associate { it.id to lessonsByChapter[it.id].orEmpty().sortedBy { lesson -> lesson.order } }
    val chapterOf = sortedLessons.flatMap { (chapterId, lessons) -> lessons.map { it.id to chapterId } }.toMap()
    fun starsOf(lessonId: String) = progress[lessonId]?.stars ?: 0

    var previousLast: String? = null // zadnja lekcija prejšnjega poglavja
    return sortedChapters.map { chapter ->
        val lessons = sortedLessons.getValue(chapter.id)
        val nodes = lessons.mapIndexed { index, lesson ->
            // Neznane lekcije se izpustijo, da napaka v vsebini poti ne zaklene za vedno.
            val requires = (lesson.requires ?: listOfNotNull(if (index == 0) previousLast else lessons[index - 1].id))
                .filter { it in chapterOf && it != lesson.id }
            val unlocked = unlockAll || requires.all { starsOf(it) >= starsNeeded(chapterOf[it] == chapter.id) }
            val stars = starsOf(lesson.id)
            PathNode(
                lessonId = lesson.id,
                title = lesson.title,
                kind = when {
                    lesson.boss -> NodeKind.BOSS
                    lesson.isGame() -> NodeKind.GAME
                    else -> NodeKind.LESSON
                },
                state = when {
                    stars > 0 -> NodeState.DONE
                    unlocked -> NodeState.CURRENT
                    else -> NodeState.LOCKED
                },
                stars = stars.coerceIn(0, 3),
                perfect = stars > 0 && progress[lesson.id]?.perfect == true,
                requires = requires,
            )
        }
        if (lessons.isNotEmpty()) previousLast = lessons.last().id
        PathSection(chapter, nodes)
    }
}
