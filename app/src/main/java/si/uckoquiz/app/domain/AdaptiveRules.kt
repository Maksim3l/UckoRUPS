package si.uckoquiz.app.domain

/**
 * Prilagajanje nalog na podlagi napak (UQ-xx).
 *
 * Lekcija že ob vsakem zaključku shrani, katere naloge je učenec zgrešil
 * (LessonProgress.mistakes), do zdaj pa tega ni nihče prebral. Ta pravila iz teh napak
 * sestavijo ponovitveno lekcijo, ki je sestavljena samo iz nalog, ki učencu ne gredo:
 *
 * - naloge se poiščejo v trenutni vsebini, zato zbrisane ali preimenovane tiho izpadejo
 * - najprej pridejo napake iz nazadnje reševanih lekcij, ker so te še sveže
 * - mini igre so izpuščene: ponovitev naj bo kratka, igra pa je cela runda zase
 * - ko učenec nalogo končno reši, se ta umakne iz njegovih napak in se ne vrača več
 */
object AdaptiveRules {

    /** Id ponovitvene lekcije; ne obstaja v vsebini, zato se napredek zanjo ne shranjuje. */
    const val REPEAT_LESSON_ID = "ponovitev"

    /** Največ nalog v eni ponovitvi, da ostane kratka. */
    const val MAX_TASKS = 8

    /** Ponovitvena lekcija in podatek, iz katere lekcije je prišla vsaka naloga. */
    data class RepeatSession(val lesson: Lesson, val lessonByTask: Map<String, String>)

    /**
     * Sestavi ponovitev za en predmet ali vrne null, če ni česa ponavljati.
     * [lessons] so vse lekcije predmeta, [progress] pa napredek, kot ga vrne repozitorij.
     */
    fun repeatSession(
        subjectId: String,
        lessons: List<Lesson>,
        progress: Map<String, LessonProgress>,
        max: Int = MAX_TASKS,
    ): RepeatSession? {
        val picked = lessons
            .sortedByDescending { progress[it.id]?.completedAt ?: 0L }
            .flatMap { lesson -> missedTasks(lesson, progress).map { lesson.id to it } }
            .take(max)
        if (picked.isEmpty()) return null
        return RepeatSession(
            lesson = Lesson(
                id = REPEAT_LESSON_ID,
                subjectId = subjectId,
                title = "Ponovimo napake",
                tasks = picked.map { it.second },
            ),
            lessonByTask = picked.associate { (lessonId, task) -> task.id to lessonId },
        )
    }

    /** Naloge ene lekcije, ki so zapisane med napakami in še obstajajo v vsebini. */
    fun missedTasks(lesson: Lesson, progress: Map<String, LessonProgress>): List<Task> {
        val missed = progress[lesson.id]?.mistakes.orEmpty().toSet()
        return lesson.tasks.filter { it.id in missed && it.type != "game" }
    }

    /**
     * Napake lekcije po končani ponovitvi.
     * Kar je bilo v ponovitvi pokazano in rešeno, se umakne; kar je bilo spet zgrešeno, ostane,
     * prav tako naloge, ki jih ponovitev sploh ni zajela (omejitev [MAX_TASKS]).
     */
    fun remainingMistakes(old: List<String>, shown: Set<String>, missedAgain: Set<String>): List<String> =
        old.filter { it !in shown || it in missedAgain }
}
