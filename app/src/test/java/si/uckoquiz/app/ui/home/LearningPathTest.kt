package si.uckoquiz.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.LessonProgress
import si.uckoquiz.app.domain.Task
import si.uckoquiz.app.ui.home.NodeState.CURRENT
import si.uckoquiz.app.ui.home.NodeState.DONE
import si.uckoquiz.app.ui.home.NodeState.LOCKED

class LearningPathTest {
    private val chapters = listOf(Chapter(id = "c2", order = 2), Chapter(id = "c1", order = 1))
    private val lessons = mapOf(
        "c1" to listOf(
            Lesson(id = "b", order = 2, tasks = listOf(Task(type = "game"))),
            Lesson(id = "a", order = 1),
        ),
        "c2" to listOf(Lesson(id = "c", order = 1, boss = true)),
    )

    private fun states(stars: Map<String, Int>): List<NodeState> =
        buildPath(chapters, lessons, stars.mapValues { LessonProgress(stars = it.value) })
            .flatMap { section -> section.nodes.map { it.state } }

    @Test
    fun onlyFirstLessonIsOpenWithoutProgress() {
        assertEquals(listOf(CURRENT, LOCKED, LOCKED), states(emptyMap()))
    }

    @Test
    fun oneStarUnlocksNextLesson() {
        assertEquals(listOf(DONE, CURRENT, LOCKED), states(mapOf("a" to 1)))
    }

    @Test
    fun nextChapterNeedsTwoStars() {
        assertEquals(listOf(DONE, DONE, LOCKED), states(mapOf("a" to 3, "b" to 1)))
        assertEquals(listOf(DONE, DONE, CURRENT), states(mapOf("a" to 3, "b" to 2)))
    }

    @Test
    fun onlyPerfectDoneLessonIsGold() {
        val progress = mapOf(
            "a" to LessonProgress(stars = 3, perfect = true),
            "b" to LessonProgress(stars = 2, perfect = false),
        )
        val nodes = buildPath(chapters, lessons, progress).flatMap { it.nodes }
        assertEquals(listOf(true, false, false), nodes.map { it.perfect })
    }

    @Test
    fun kindsAndOrderAreCorrect() {
        val nodes = buildPath(chapters, lessons, emptyMap()).flatMap { it.nodes }
        assertEquals(listOf("a", "b", "c"), nodes.map { it.lessonId })
        assertEquals(listOf(NodeKind.LESSON, NodeKind.GAME, NodeKind.BOSS), nodes.map { it.kind })
    }

    @Test
    fun devUnlockAllOpensEveryLesson() {
        val nodes = buildPath(chapters, lessons, mapOf("a" to LessonProgress(stars = 2)), unlockAll = true).flatMap { it.nodes }
        assertEquals(listOf(DONE, CURRENT, CURRENT), nodes.map { it.state })
    }

    // Tehnološko drevo: osnova, tri vzporedne lekcije v poljubnem vrstnem redu, nato igra po vseh treh.
    private val treeChapters = listOf(Chapter(id = "t", order = 1))
    private val treeLessons = mapOf(
        "t" to listOf(
            Lesson(id = "biti", order = 1),
            Lesson(id = "in", order = 2, requires = listOf("biti")),
            Lesson(id = "ali", order = 3, requires = listOf("biti")),
            Lesson(id = "ne", order = 4, requires = listOf("biti")),
            Lesson(id = "igra", order = 5, requires = listOf("in", "ali", "ne"), tasks = listOf(Task(type = "game"))),
        ),
    )

    private fun treeStates(stars: Map<String, Int>): List<NodeState> =
        buildPath(treeChapters, treeLessons, stars.mapValues { LessonProgress(stars = it.value) })
            .flatMap { section -> section.nodes.map { it.state } }

    @Test
    fun parallelLessonsOpenTogetherAfterTheirRequirement() {
        assertEquals(listOf(CURRENT, LOCKED, LOCKED, LOCKED, LOCKED), treeStates(emptyMap()))
        assertEquals(listOf(DONE, CURRENT, CURRENT, CURRENT, LOCKED), treeStates(mapOf("biti" to 1)))
    }

    @Test
    fun parallelLessonsCanBeDoneInAnyOrder() {
        assertEquals(listOf(DONE, CURRENT, CURRENT, DONE, LOCKED), treeStates(mapOf("biti" to 2, "ne" to 1)))
    }

    @Test
    fun lessonWithSeveralRequirementsWaitsForAll() {
        assertEquals(listOf(DONE, DONE, DONE, CURRENT, LOCKED), treeStates(mapOf("biti" to 3, "in" to 1, "ali" to 2)))
        assertEquals(CURRENT, treeStates(mapOf("biti" to 3, "in" to 1, "ali" to 2, "ne" to 1)).last())
    }

    @Test
    fun nodesListWhatTheyRequire() {
        val nodes = buildPath(treeChapters, treeLessons, emptyMap()).flatMap { it.nodes }
        assertEquals(emptyList<String>(), nodes.first().requires)
        assertEquals(listOf("in", "ali", "ne"), nodes.last().requires)
        // Brez seznama zahtev lekcija zahteva prejšnjo po vrsti, prva v poglavju zadnjo iz prejšnjega poglavja.
        val sequential = buildPath(chapters, lessons, emptyMap()).flatMap { it.nodes }
        assertEquals(listOf(emptyList(), listOf("a"), listOf("b")), sequential.map { it.requires })
    }

    @Test
    fun unknownRequirementIsIgnored() {
        val broken = mapOf("t" to listOf(Lesson(id = "x", order = 1, requires = listOf("missing"))))
        assertEquals(CURRENT, buildPath(treeChapters, broken, emptyMap()).single().nodes.single().state)
    }
}
