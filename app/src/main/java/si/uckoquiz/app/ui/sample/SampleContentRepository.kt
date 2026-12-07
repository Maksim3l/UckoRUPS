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
 * Vzorčna vsebina (poglavja in lekcije iz načrta), dokler vsa vsebina ni v Firestoru.
 * Lekcije se nimajo nalog; mini igre in boss leveli so označeni, da se pot pravilno nariše.
 */
object SampleContent {
    val subjects = listOf(
        Subject(id = "mat", name = "Matematika", order = 1, color = "#F7A04F", icon = "calculate"),
        Subject(id = "ang", name = "Angleščina", order = 2, color = "#4F8EF7", icon = "translate"),
        Subject(id = "nar", name = "Kemija", order = 3, color = "#4FBF7A", icon = "science"),
        Subject(id = "fiz", name = "Fizika", order = 4, color = "#C2477F", icon = "bolt"),
    )

    val chapters = listOf(
        Chapter(id = "mat_logika_mnozice", subjectId = "mat", order = 1, title = "Logika in množice", highSchool = true),
        Chapter(id = "mat_izrazi_enacbe", subjectId = "mat", order = 2, title = "Algebrski izrazi in enačbe", highSchool = true),
        Chapter(id = "mat_linearna_funkcija", subjectId = "mat", order = 3, title = "Linearna funkcija", highSchool = true),
        Chapter(id = "ang_family", subjectId = "ang", order = 1, title = "Hello & Family"),
        Chapter(id = "ang_school", subjectId = "ang", order = 2, title = "School & Daily Routine"),
        Chapter(id = "ang_home", subjectId = "ang", order = 3, title = "Food, Animals & Home"),
        Chapter(id = "nar_atom", subjectId = "nar", order = 1, title = "Zgradba atoma in periodni sistem", highSchool = true),
        Chapter(id = "nar_vezi", subjectId = "nar", order = 2, title = "Kemijske vezi", highSchool = true),
        Chapter(id = "nar_reakcije", subjectId = "nar", order = 3, title = "Kemijske reakcije", highSchool = true),
        Chapter(id = "fiz_gibanje", subjectId = "fiz", order = 1, title = "Gibanje", highSchool = true),
        Chapter(id = "fiz_sile", subjectId = "fiz", order = 2, title = "Sile in Newtonovi zakoni", highSchool = true),
        Chapter(id = "fiz_tlak", subjectId = "fiz", order = 3, title = "Tlak in vzgon", highSchool = true),
    )

    /** Prva srednješolska lekcija (enaka kot content/mat/mat_logika_mnozice_01.json) - Naloga 2. */
    private val logikaMnozice01 = Lesson(
        id = "mat_logika_mnozice_01", subjectId = "mat", chapterId = "mat_logika_mnozice", order = 1, title = "Izjave in logična vrednost",
        explanation = Explanation(
            title = "Kaj je izjava?",
            steps = listOf(
                "Izjava je poved, ki je lahko samo resnična ali samo neresnična – nikoli oboje in nikoli nobeno.",
                "Npr. 'Število 8 je sodo.' je izjava, in sicer resnična.",
                "Vprašanja, ukazi in povedi z neznano spremenljivko (npr. 'x > 3') niso izjave, ker nimajo določene logične vrednosti.",
            ),
        ),
        tasks = listOf(
            Task(
                id = "mat_logika_mnozice_01_t1",
                type = "choice",
                prompt = "Katera od naslednjih povedi JE izjava?",
                answers = listOf("Ali je danes ponedeljek?", "Zapri vrata!", "Število 10 je sodo."),
                correct = listOf(2),
                explanation = "Samo trditev, ki je lahko resnična ali neresnična, je izjava. Vprašanja in ukazi niso izjave.",
            ),
            Task(
                id = "mat_logika_mnozice_01_t2",
                type = "choice",
                prompt = "Kakšna je logična vrednost izjave '5 je praštevilo.'?",
                answers = listOf("Resnična", "Neresnična"),
                correct = listOf(0),
                explanation = "Število 5 je deljivo samo z 1 in s samim seboj, zato je praštevilo.",
            ),
            Task(
                id = "mat_logika_mnozice_01_t3",
                type = "choice",
                prompt = "Kakšna je logična vrednost izjave '3 + 4 = 8'?",
                answers = listOf("Resnična", "Neresnična"),
                correct = listOf(1),
                explanation = "3 + 4 = 7, ne 8, zato je izjava neresnična.",
            ),
            Task(
                id = "mat_logika_mnozice_01_t4",
                type = "drag",
                prompt = "Razvrsti povedi.",
                categories = listOf("Izjava", "Ni izjava"),
                items = listOf(
                    DragItem("Število 12 je deljivo s 3.", "Izjava"),
                    DragItem("Koliko je ura?", "Ni izjava"),
                    DragItem("Danes pridi k meni!", "Ni izjava"),
                    DragItem("Vsota kotov v trikotniku je 180°.", "Izjava"),
                    DragItem("x + 2 = 5", "Ni izjava"),
                    DragItem("Mesec februar ima 28 ali 29 dni.", "Izjava"),
                ),
                explanation = "'x + 2 = 5' ni izjava, dokler ne vemo, kaj je x – nima določene logične vrednosti.",
                difficulty = 2,
            ),
            Task(
                id = "mat_logika_mnozice_01_t5",
                type = "match",
                prompt = "Poveži izjavo z njeno logično vrednostjo.",
                pairs = listOf(
                    MatchPair("7 je sodo število.", "Neresnična"),
                    MatchPair("Kvadrat ima 4 stranice.", "Resnična"),
                    MatchPair("10 < 5", "Neresnična"),
                    MatchPair("Vsako praštevilo je liho.", "Neresnična"),
                ),
                explanation = "Število 2 je praštevilo in je sodo, zato trditev 'Vsako praštevilo je liho.' ni resnična.",
                difficulty = 2,
            ),
            Task(
                id = "mat_logika_mnozice_01_t6",
                type = "choice",
                prompt = "Katera trditev NI izjava?",
                answers = listOf("Danes je sreda.", "x > 3", "Zemlja kroži okoli Sonca."),
                correct = listOf(1),
                explanation = "'x > 3' je odvisno od vrednosti x, zato nima stalne logične vrednosti in ni izjava.",
                difficulty = 2,
            ),
        ),
    )

    /** Mini igra za SŠ poglavje (vsebina je v content/mat/mat_logika_mnozice_igra.json). */
    private val logikaMnoziceIgra = Lesson(
        id = "mat_logika_mnozice_igra", subjectId = "mat", chapterId = "mat_logika_mnozice", order = 6, title = "Detektor izjav",
        tasks = listOf(
            Task(
                id = "mat_logika_mnozice_igra_t1", type = "game", game = "detektor_izjav",
                prompt = "Je poved resnična izjava, neresnična izjava ali sploh ni izjava?",
                items = listOf(
                    DragItem("Število 2 je praštevilo.", "resnicna"),
                    DragItem("√2 je racionalno število.", "neresnicna"),
                    DragItem("Ali je 0 naravno število?", "ni_izjava"),
                    DragItem("Vsak kvadrat je pravokotnik.", "resnicna"),
                    DragItem("x² = 4", "ni_izjava"),
                    DragItem("Vsota notranjih kotov štirikotnika je 360°.", "resnicna"),
                    DragItem("Izračunaj 15 % od 80!", "ni_izjava"),
                    DragItem("Vsako sodo število je deljivo s 4.", "neresnicna"),
                    DragItem("−3 < −5", "neresnicna"),
                    DragItem("Število 1 je praštevilo.", "neresnicna"),
                    DragItem("Za vsako realno število x velja x² ≥ 0.", "resnicna"),
                    DragItem("n je liho število.", "ni_izjava"),
                ),
                config = mapOf("why" to "2 je deljivo samo z 1 in z 2 – je edino sodo praštevilo.|√2 ne moremo zapisati kot ulomek dveh celih števil, zato je iracionalno.|Vprašanje nima logične vrednosti, zato ni izjava.|Kvadrat ima 4 prave kote, zato je poseben primer pravokotnika.|Vrednost je odvisna od x (velja za x = 2 in x = −2), zato to ni izjava.|Štirikotnik razdelimo na 2 trikotnika: 2 · 180° = 360°.|Ukaz nima logične vrednosti, zato ni izjava.|Protiprimer: 6 je sodo, a ni deljivo s 4.|Na številski premici je −3 desno od −5, zato je −3 > −5.|Praštevilo ima natanko 2 delitelja, 1 pa ima samo enega.|Spremenljivka je vezana s 'za vsak', zato je to izjava – in kvadrat ni nikoli negativen.|Ne vemo, kaj je n, zato poved nima določene logične vrednosti.", "seconds" to "120"),
            ),
        ),
    )

    /** Prva SŠ lekcija kemije (enaka kot content/nar/nar_atom_01.json, skrajšana na 4 naloge). */
    private val atom01 = Lesson(
        id = "nar_atom_01", subjectId = "nar", chapterId = "nar_atom", order = 1, title = "Osnovni delci atoma",
        explanation = Explanation(
            title = "Iz česa je atom?",
            steps = listOf(
                "Atom ima jedro in elektronsko ovojnico. V jedru so protoni (p⁺) in nevtroni (n⁰), v ovojnici se gibljejo elektroni (e⁻).",
                "Proton ima naboj 1+, elektron 1−, nevtron je brez naboja. Proton in nevtron imata skoraj enako maso, elektron je približno 1840-krat lažji.",
                "Skoraj vsa masa atoma je v jedru, ki je zelo majhno. Nevtralen atom ima enako število protonov in elektronov.",
            ),
        ),
        tasks = listOf(
            Task(
                id = "nar_atom_01_t1", type = "choice", prompt = "Kateri delec ima pozitiven naboj?",
                answers = listOf("Proton", "Elektron", "Nevtron"), correct = listOf(0),
                explanation = "Proton ima naboj 1+, elektron 1−, nevtron pa je brez naboja.",
            ),
            Task(
                id = "nar_atom_01_t3", type = "match", prompt = "Poveži delec z njegovim nabojem.",
                pairs = listOf(MatchPair("proton", "1+"), MatchPair("elektron", "1−"), MatchPair("nevtron", "0")),
                explanation = "Naboj protona je nasproten naboju elektrona, nevtron pa je nevtralen – od tod tudi ime.",
                difficulty = 2,
            ),
            Task(
                id = "nar_atom_01_t4", type = "drag", prompt = "Kam spada?",
                categories = listOf("Jedro", "Elektronska ovojnica"),
                items = listOf(
                    DragItem("proton", "Jedro"), DragItem("nevtron", "Jedro"), DragItem("skoraj vsa masa atoma", "Jedro"),
                    DragItem("elektron", "Elektronska ovojnica"), DragItem("negativni naboj", "Elektronska ovojnica"),
                    DragItem("največji del prostornine atoma", "Elektronska ovojnica"),
                ),
                explanation = "Jedro je majhno in težko, ovojnica pa zavzema skoraj ves prostor atoma.",
                difficulty = 2,
            ),
            Task(
                id = "nar_atom_01_t6", type = "choice", prompt = "Nevtralen atom ima 9 protonov. Koliko elektronov ima?",
                answers = listOf("9", "10", "18"), correct = listOf(0),
                explanation = "V nevtralnem atomu se pozitivni in negativni naboji izničijo: število elektronov = število protonov.",
                difficulty = 2,
            ),
        ),
    )

    /** Mini igra SŠ kemije (vsebina je v content/nar/nar_atom_igra.json). */
    private val atomIgra = Lesson(
        id = "nar_atom_igra", subjectId = "nar", chapterId = "nar_atom", order = 6, title = "Sestavi atom",
        tasks = listOf(
            Task(
                id = "nar_atom_igra_t1", type = "game", game = "sestavi_atom",
                prompt = "Z gumbi sestavi delec: pravo število protonov, nevtronov in elektronov.",
                config = mapOf(
                    "targets" to "He:4:0|Li:7:0|C:12:0|N:14:0|O:16:-2|F:19:-1|Na:23:1|Mg:24:2|Cl:37:0|K:39:1",
                    "seconds" to "300",
                ),
            ),
        ),
    )

    /** Mini igra 2. poglavja SŠ kemije (vsebina je v content/nar/nar_vezi_igra.json). */
    private val veziIgra = Lesson(
        id = "nar_vezi_igra", subjectId = "nar", chapterId = "nar_vezi", order = 6, title = "Sestavi spojino",
        tasks = listOf(
            Task(
                id = "nar_vezi_igra_t1", type = "game", game = "sestavi_spojino",
                prompt = "Koliko kationov in anionov potrebuješ, da je spojina nevtralna?",
                config = mapOf("pairs" to "Na:Cl|K:O|Mg:Cl|Ca:O|Al:Cl|Al:O|Ca:OH|NH4:Cl|Mg:NO3|Al:SO4", "seconds" to "300"),
            ),
        ),
    )

    /** Mini igra 3. poglavja SŠ kemije (vsebina je v content/nar/nar_reakcije_igra.json). */
    private val reakcijeIgra = Lesson(
        id = "nar_reakcije_igra", subjectId = "nar", chapterId = "nar_reakcije", order = 6, title = "Uravnoteži enačbo",
        tasks = listOf(
            Task(
                id = "nar_reakcije_igra_t1", type = "game", game = "uravnotezi_enacbo",
                prompt = "Nastavi koeficiente, da bo na obeh straneh enako atomov.",
                config = mapOf(
                    "equations" to "H2 + O2 -> H2O|N2 + H2 -> NH3|Mg + O2 -> MgO|Na + Cl2 -> NaCl|H2O2 -> H2O + O2|" +
                        "Al + O2 -> Al2O3|Fe + Cl2 -> FeCl3|CH4 + O2 -> CO2 + H2O|C3H8 + O2 -> CO2 + H2O|" +
                        "Ca(OH)2 + HCl -> CaCl2 + H2O",
                    "seconds" to "420",
                ),
            ),
        ),
    )

    /** Angliska lekcija s poslušanjem (Figma 11), da se lahko preizkusi TTS. */
    private val pozdravi = Lesson(
        id = "ang_family_01", subjectId = "ang", chapterId = "ang_family", order = 1, title = "Pozdravi",
        explanation = Explanation(
            title = "Kako pozdravimo po angleško?",
            steps = listOf(
                "Hello! pomeni Živijo!",
                "Good morning! rečemo zjutraj.",
                "Goodbye! pomeni Nasvidenje!",
            ),
        ),
        tasks = listOf(
            Task(
                id = "ang_family_01_t1", type = "listen", prompt = "Kaj slišiš?", audioText = "Good morning",
                answers = listOf("Good night", "Good morning", "Goodbye"), correct = listOf(1),
                explanation = "Good morning pomeni dobro jutro.",
            ),
            Task(
                id = "ang_family_01_t2", type = "choice", prompt = "Kako rečeš Nasvidenje po angleško?",
                answers = listOf("Hello", "Goodbye", "Thank you"), correct = listOf(1),
                explanation = "Goodbye pomeni nasvidenje.",
            ),
            Task(
                id = "ang_family_01_t3", type = "listen", prompt = "Kaj slišiš?", audioText = "my brother",
                answers = listOf("my sister", "my brother", "my mother"), correct = listOf(1),
                explanation = "Brother je brat.",
            ),
        ),
    )

    val lessons: List<Lesson> = buildList {
        add(logikaMnozice01)
        add(logikaMnoziceIgra)
        addChapter("mat", "mat_izrazi_enacbe", listOf("Računanje z algebrskimi izrazi", "Kvadrat dvočlenika in razlika kvadratov", "Razstavljanje izrazov", "Linearne enačbe", "Linearne neenačbe"),
            "resi_enacbo", "Reši enačbo", boss = "Grof Neznanka")
        addChapter("mat", "mat_linearna_funkcija", listOf("Funkcija in koordinatni sistem", "Linearna funkcija y = kx + n", "Ničla in presečišča z osema", "Enačba premice", "Sistem dveh linearnih enačb"),
            "nastavi_premico", "Nastavi premico", boss = "Baron Naklon")
        addChapter("ang", "ang_family", listOf("Pozdravi", "to be", "Družina", "my / your / his / her", "Have got"),
            "sentence_builder", "Sentence Builder")
        addChapter("ang", "ang_school", listOf("Šolske potrebščine", "Ura in dnevi", "Present simple", "Moj dan", "Šolski predmeti"),
            "wordle_en", "Wordle EN")
        addChapter("ang", "ang_home", listOf("Hrana in pijača", "Živali", "Can / can't", "Moj dom", "In, on, under"),
            "spomin", "Spomin", boss = "Veliki izziv")
        addChapter("nar", "nar_atom", listOf("Osnovni delci atoma", "Vrstno in masno število, izotopi", "Elektronska ovojnica", "Periodni sistem", "Ioni"),
            "sestavi_atom", "Sestavi atom", boss = "Grof Izotop")
        addChapter("nar", "nar_vezi", listOf("Oktetno pravilo in Lewisovi simboli", "Ionska vez", "Formule ionskih spojin", "Kovalentna vez", "Elektronegativnost in polarnost"),
            "sestavi_spojino", "Sestavi spojino", boss = "Baron Vez")
        addChapter("nar", "nar_reakcije", listOf("Kemijska reakcija", "Urejanje kemijskih enačb", "Vrste reakcij", "Množina snovi – mol", "Računanje z enačbami"),
            "uravnotezi_enacbo", "Uravnoteži enačbo", boss = "Mojster Mol")
        addChapter("fiz", "fiz_gibanje", listOf("Fizikalne količine in enote", "Enakomerno gibanje", "Pospešeno gibanje", "Grafi gibanja", "Prosti pad"),
            "pretvori_enote", "Pretvori enote", boss = "Kapitan Kilometer")
        addChapter("fiz", "fiz_sile", listOf("Sila in njene lastnosti", "Rezultanta sil", "1. Newtonov zakon", "2. Newtonov zakon", "3. Newtonov zakon in trenje"),
            "rezultanta_sil", "Rezultanta sil", boss = "Baron Vztrajnost")
        addChapter("fiz", "fiz_tlak", listOf("Tlak", "Hidrostatični tlak", "Zračni tlak", "Gostota", "Vzgon in Arhimedov zakon"),
            "plava_potone", "Plava ali potone", boss = "Kraken Vzgon")
    }.map {
        when (it.id) {
            pozdravi.id -> pozdravi
            atom01.id -> atom01
            atomIgra.id -> atomIgra
            veziIgra.id -> veziIgra
            reakcijeIgra.id -> reakcijeIgra
            else -> it
        }
    }

    // Napredek za prikaz: nekaj opravljenih lekcij, da se vidijo vsa stanja krogcev
    val demoProgress = mapOf(
        "mat_logika_mnozice_01" to LessonProgress(stars = 3),
        "ang_family_01" to LessonProgress(stars = 1),
    )

    // ZAČASNO za lokalno testiranje: vse lekcije imajo 3 zvezdice, zato je vsa pot odklenjena.
    val unlockAllProgress: Map<String, LessonProgress> = lessons.associate { it.id to LessonProgress(stars = 3) }

    private fun MutableList<Lesson>.addChapter(
        subjectId: String,
        chapterId: String,
        titles: List<String>,
        gameId: String,
        gameTitle: String,
        boss: String? = null,
    ) {
        titles.forEachIndexed { i, title ->
            add(Lesson(id = "${chapterId}_${(i + 1).toString().padStart(2, '0')}", subjectId = subjectId, chapterId = chapterId,
                order = i + 1, title = title))
        }
        add(Lesson(id = "${chapterId}_igra", subjectId = subjectId, chapterId = chapterId, order = titles.size + 1,
            title = gameTitle, tasks = listOf(Task(id = "${chapterId}_igra_t1", type = "game", game = gameId))))
        if (boss != null) {
            add(Lesson(id = "${chapterId}_boss", subjectId = subjectId, chapterId = chapterId, order = titles.size + 2,
                title = boss, boss = true))
        }
    }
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
