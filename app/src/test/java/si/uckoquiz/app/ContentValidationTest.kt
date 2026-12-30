package si.uckoquiz.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.fail
import org.junit.Test
import si.uckoquiz.app.games.BASES
import si.uckoquiz.app.games.BYTE_BITS
import si.uckoquiz.app.games.BYTE_MAX
import si.uckoquiz.app.games.MAX_EXPONENT
import si.uckoquiz.app.games.MAX_MODULUS
import si.uckoquiz.app.games.MAX_VALUE
import si.uckoquiz.app.games.MOD_OPERATORS
import si.uckoquiz.app.games.parseBitRound
import si.uckoquiz.app.games.parseModRound
import si.uckoquiz.app.games.parseBoolExpr
import si.uckoquiz.app.games.parseCircuitRound
import si.uckoquiz.app.games.parseConversion
import si.uckoquiz.app.games.parseDrawEquation
import si.uckoquiz.app.games.parseDrop
import si.uckoquiz.app.games.parseEquation
import si.uckoquiz.app.games.parseForceSet
import si.uckoquiz.app.games.parseIonPairs
import si.uckoquiz.app.games.parseLinearEquation
import si.uckoquiz.app.games.parseLineTarget
import si.uckoquiz.app.games.parseMolecule
import si.uckoquiz.app.games.parseZeroRound
import si.uckoquiz.app.games.solveEquation
import si.uckoquiz.app.games.valueInBase
import si.uckoquiz.app.games.variables
import java.io.File
import si.uckoquiz.app.games.canReach

/**
 * UQ-14: checks every JSON file in content/ before it is uploaded to Firestore.
 * Errors fail the test. Warnings are only printed (see the test report).
 */
class ContentValidationTest {

    private val knownGames = setOf(
        "plava_potone", "laboratorij",
        "deljivost_stroj", "koti_vrste", "obseg_ploscina",
        "hitro_razvrsti", "boss_fight", "detektor_izjav", "vennov_diagram", "sestavi_atom",
        "sestavi_spojino", "uravnotezi_enacbo", "pretvori_enote", "rezultanta_sil",
        "resi_enacbo", "nastavi_premico", "narisi_premico", "graf_funkcije",
        "doseci_cilj", "delez_lika", "sestavi_molekulo", "prerezi_vrv", "matfab",
        "resnicnostna_tabela", "pretvori_osnove", "bitne_operacije", "modularno_kolo",
        "izracunaj_krog",
    )
    private val taskTypes = setOf("choice", "match", "drag", "game")

    // The Matfab checkout the build exports (app/build.gradle.kts passes it); null when it is not there.
    private val matfabLevels: Set<String>? = System.getProperty("matfab.dir")
        ?.let { File(it, "data/levels").listFiles { f -> f.name.endsWith(".tres") } }
        ?.map { it.name.removeSuffix(".tres") }
        ?.toSet()

    private fun contentDir(): File =
        listOf(File("../content"), File("content")).firstOrNull { it.isDirectory }
            ?: error("content/ folder not found. Working dir: ${File(".").absolutePath}")

    private fun readArray(file: File) = JSONArray(file.readText(Charsets.UTF_8))
    private fun readObject(file: File) = JSONObject(file.readText(Charsets.UTF_8))
    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
    private fun JSONArray.ints(): List<Int> = (0 until length()).map { getInt(it) }
    private fun JSONObject.array(key: String): JSONArray = optJSONArray(key) ?: JSONArray()
    private fun JSONObject.config(): Map<String, String> {
        val c = optJSONObject("config") ?: return emptyMap()
        return c.keys().asSequence().associateWith { c.getString(it) }
    }
    private fun parts(text: String): Int = text.split("|").size

    @Test
    fun contentIsValid() {
        val dir = contentDir()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val subjects = readArray(File(dir, "subjects.json")).objects()
        val subjectIds = subjects.map { it.getString("id") }.toSet()
        val colorRegex = Regex("#[0-9A-Fa-f]{6}")
        subjects.forEach { s ->
            if (!colorRegex.matches(s.getString("color"))) errors += "subjects.json: ${s.getString("id")} has an invalid color"
        }

        val chapters = readArray(File(dir, "chapters.json")).objects()
        val chapterSubject = chapters.associate { it.getString("id") to it.getString("subjectId") }
        if (chapterSubject.size != chapters.size) errors += "chapters.json: duplicate chapter id"
        chapters.forEach { c ->
            if (c.getString("subjectId") !in subjectIds) errors += "chapters.json: ${c.getString("id")} has an unknown subjectId"
        }

        val lessonIds = mutableSetOf<String>()
        val taskIds = mutableSetOf<String>()
        val orders = mutableSetOf<Pair<String, Int>>()
        val lessonsPerChapter = mutableMapOf<String, Int>()
        val lessonSubject = mutableMapOf<String, String>()
        val requiresOf = mutableMapOf<String, List<String>>()
        val pathRank = mutableMapOf<String, Int>() // mesto na poti: poglavje, nato lekcija
        val chapterOrder = chapters.associate { it.getString("id") to it.optInt("order", 0) }

        val folders = dir.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name }.orEmpty()
        for (folder in folders) {
            val files = folder.listFiles()?.filter { it.name.endsWith(".json") }?.sortedBy { it.name }.orEmpty()
            for (file in files) {
                val lesson = try {
                    readObject(file)
                } catch (e: Exception) {
                    errors += "${folder.name}/${file.name}: not valid JSON (${e.message})"
                    continue
                }
                val lid = lesson.optString("id")
                fun err(msg: String) { errors += "$lid: $msg" }

                if (lid != file.nameWithoutExtension) err("id does not match the file name '${file.name}'")
                if (!lessonIds.add(lid)) err("duplicate lesson id")
                val subjectId = lesson.optString("subjectId")
                if (subjectId != folder.name) err("subjectId '$subjectId' does not match folder '${folder.name}'")
                if (subjectId !in subjectIds) err("unknown subjectId '$subjectId'")
                val chapterId = lesson.optString("chapterId")
                val chapterOwner = chapterSubject[chapterId]
                if (chapterOwner == null) err("unknown chapterId '$chapterId'")
                else if (chapterOwner != subjectId) err("chapter '$chapterId' belongs to another subject")
                val order = lesson.optInt("order", 0)
                if (order < 1) err("order must be 1 or more")
                if (!orders.add(chapterId to order)) err("another lesson in chapter '$chapterId' already has order $order")
                lessonsPerChapter[chapterId] = (lessonsPerChapter[chapterId] ?: 0) + 1
                if (lesson.optString("title").isBlank()) err("blank title")
                lessonSubject[lid] = subjectId
                pathRank[lid] = (chapterOrder[chapterId] ?: 0) * 10_000 + order
                if (lesson.has("requires")) requiresOf[lid] = lesson.getJSONArray("requires").strings()

                val tasks = lesson.array("tasks").objects()
                if (tasks.isEmpty()) err("no tasks")
                val boss = lesson.optBoolean("boss", false)
                val onlyGames = tasks.isNotEmpty() && tasks.all { it.optString("type") == "game" }
                val steps = lesson.optJSONObject("explanation")?.array("steps")?.length() ?: 0
                if (!boss && !onlyGames && steps == 0) err("a normal lesson needs explanation steps")
                tasks.forEach { checkTask(lid, it, taskIds, errors, warnings) }
            }
        }

        chapters.forEach { c ->
            if ((lessonsPerChapter[c.getString("id")] ?: 0) == 0) warnings += "chapter ${c.getString("id")} has no lessons"
        }

        // requires: prejšnje lekcije istega predmeta. Zahteva naprej po poti bi lekcijo zaklenila za vedno.
        requiresOf.forEach { (lid, required) ->
            required.forEach { other ->
                when {
                    other == lid -> errors += "$lid: requires itself"
                    other !in lessonSubject -> errors += "$lid: requires unknown lesson '$other'"
                    lessonSubject[other] != lessonSubject[lid] -> errors += "$lid: requires '$other' from another subject"
                    pathRank.getValue(other) >= pathRank.getValue(lid) -> errors += "$lid: requires '$other', which comes later on the path"
                }
            }
        }
        warnings.forEach { println("WARNING: $it") }
        if (errors.isNotEmpty()) {
            fail("Found ${errors.size} problem(s) in content/:\n" + errors.joinToString("\n") { " - $it" })
        }
    }

    private fun checkTask(
        lid: String,
        t: JSONObject,
        taskIds: MutableSet<String>,
        errors: MutableList<String>,
        warnings: MutableList<String>,
    ) {
        val tid = t.optString("id")
        fun err(msg: String) { errors += "$lid / $tid: $msg" }
        fun warn(msg: String) { warnings += "$lid / $tid: $msg" }

        if (!taskIds.add(tid)) err("duplicate task id")
        if (!tid.startsWith(lid + "_t")) warn("task id should start with ${lid}_t")
        val type = t.optString("type")
        if (type !in taskTypes) {
            err("unknown type '$type'")
            return
        }
        if (type != "game" && t.optString("prompt").isBlank()) err("blank prompt")

        when (type) {
            "choice" -> {
                val answers = t.array("answers").strings()
                val correct = t.array("correct").ints()
                if (answers.size < 2) err("needs at least 2 answers")
                if (correct.isEmpty() || correct.any { it < 0 || it >= answers.size }) err("'correct' is empty or points outside 'answers'")
                if (answers.toSet().size != answers.size) err("duplicate answers")
            }
            "match" -> {
                val pairs = t.array("pairs").objects()
                if (pairs.size < 2) err("needs at least 2 pairs")
                // The same word twice on one side (we = are, they = are) is fine: the app compares the text.
            }
            "drag" -> {
                val cats = t.array("categories").strings()
                val items = t.array("items").objects()
                if (cats.size < 2 || items.size < 2) err("needs at least 2 categories and 2 items")
                if (items.any { it.getString("category") !in cats }) err("an item has a category that is not in 'categories'")
                if (cats.any { c -> items.none { it.getString("category") == c } }) warn("a category has no items")
            }
            "game" -> {
                val game = t.optString("game")
                val cfg = t.config()
                if (game !in knownGames) {
                    err("unknown game id '$game'")
                    return
                }
                when (game) {
                    // A level id is the file name of a level in Matfab's data/levels/.
                    "matfab" -> {
                        val level = cfg["level"]
                        when {
                            level.isNullOrBlank() -> err("config.level must name a Matfab level id")
                            matfabLevels == null -> warn("Matfab not found, level '$level' not checked")
                            level !in matfabLevels -> err("Matfab has no level '$level' (data/levels/$level.tres)")
                        }
                    }
                    // Izrazi se preverijo z istim razborom, ki ga uporablja igra, da lekcija ne more
                    // ponuditi izraza, ki ga igra tiho izpusti.
                    "resnicnostna_tabela" -> {
                        val expressions = cfg["expressions"]?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                        if (expressions.size < 3) err("needs at least 3 expressions in config.expressions")
                        expressions.forEachIndexed { i, text ->
                            val expr = parseBoolExpr(text)
                            val variables = expr?.variables()
                            when {
                                expr == null -> err("expression ${i + 1} '$text' does not parse")
                                variables!!.size !in 1..3 -> err("expression ${i + 1} '$text' uses ${variables.size} variables (only A, B, C)")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    // Runde se preverijo z isto pretvorbo, ki jo uporablja igra.
                    "pretvori_osnove" -> {
                        val rounds = cfg["rounds"]?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                        if (rounds.size < 3) err("needs at least 3 rounds in config.rounds")
                        rounds.forEachIndexed { i, part ->
                            val bits = part.split(":").map { it.trim() }
                            val from = bits.getOrNull(1)?.toIntOrNull()
                            val to = bits.getOrNull(2)?.toIntOrNull()
                            when {
                                bits.size != 3 -> err("round ${i + 1} must look like '1011:2:10'")
                                from !in BASES || to !in BASES -> err("round ${i + 1}: base must be 2, 8, 10 or 16")
                                from == to -> err("round ${i + 1}: converting ${bits[0]} to the same base is not a task")
                                valueInBase(bits[0], from!!) == null ->
                                    err("round ${i + 1}: '${bits[0]}' is not a number in base $from (or is over $MAX_VALUE)")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    // Runde se preverijo z istim razborom, ki ga uporablja igra.
                    "bitne_operacije" -> {
                        val rounds = cfg["rounds"]?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                        if (rounds.size < 3) err("needs at least 3 rounds in config.rounds")
                        rounds.forEachIndexed { i, part ->
                            if (parseBitRound(part) == null) {
                                err("round ${i + 1} '$part' is not valid: use 'IN:12:10', 'NE:5' or '<<:3:2', bytes 0..$BYTE_MAX, shifts 0..${BYTE_BITS - 1}")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    // Runde se preverijo z istim razborom, ki ga uporablja igra.
                    "modularno_kolo" -> {
                        val rounds = cfg["rounds"]?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                        if (rounds.size < 3) err("needs at least 3 rounds in config.rounds")
                        rounds.forEachIndexed { i, part ->
                            if (parseModRound(part) == null) {
                                err("round ${i + 1} '$part' is not valid: use '17+9:12', operators ${MOD_OPERATORS.joinToString("")}, modulus 2..$MAX_MODULUS, exponent 0..$MAX_EXPONENT")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    // Runde se preverijo z istim razborom in izračunom, ki ju uporablja igra.
                    "izracunaj_krog" -> {
                        val rounds = cfg["rounds"]?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                        if (rounds.size < 3) err("needs at least 3 rounds in config.rounds")
                        rounds.forEachIndexed { i, part ->
                            if (parseCircuitRound(part) == null) {
                                err("round ${i + 1} '$part' is not valid: use 'Z:4,6:20V:I' (Z/V : 1 to 3 resistors : 20V, 2A or - : R/I/U/P) with a whole-number answer")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "plava_potone" -> {
                        val items = t.array("items").objects()
                        if (items.size < 2) err("needs at least 2 items")
                        if (items.any { it.getString("category").trim().lowercase() !in setOf("plava", "potone") }) {
                            err("item category must be 'plava' or 'potone'")
                        }
                        cfg["why"]?.let { if (parts(it) != items.size) err("config.why has ${parts(it)} parts but there are ${items.size} items") }
                    }
                    "detektor_izjav" -> {
                        val items = t.array("items").objects()
                        val verdicts = setOf("resnicna", "neresnicna", "ni_izjava")
                        if (items.size < 4) err("needs at least 4 items")
                        if (items.any { it.getString("category").trim().lowercase() !in verdicts }) {
                            err("item category must be 'resnicna', 'neresnicna' or 'ni_izjava'")
                        }
                        cfg["why"]?.let { if (parts(it) != items.size) err("config.why has ${parts(it)} parts but there are ${items.size} items") }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "vennov_diagram" -> {
                        val regionCodes = setOf("a", "ab", "b", "o")
                        val shade = cfg["shade"]?.split("|").orEmpty()
                        val relations = cfg["relations"]?.split("|").orEmpty()
                        if (shade.size + relations.size < 3) err("needs at least 3 rounds in config.shade and config.relations")
                        shade.forEachIndexed { i, part ->
                            val expression = part.substringBeforeLast(":", "").trim()
                            val codes = part.substringAfterLast(":", "").split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                            if (expression.isEmpty()) err("shade round ${i + 1} must look like 'A ∩ B:ab'")
                            if (codes.isEmpty() || codes.any { it !in regionCodes }) err("shade round ${i + 1}: regions must be a, ab, b or o")
                        }
                        relations.forEachIndexed { i, part ->
                            val sets = part.split(";").map { s -> s.split(",").map { it.trim() }.filter { it.isNotEmpty() } }
                            if (sets.size != 2 || sets.any { it.isEmpty() }) err("relations round ${i + 1} must look like '1, 2;1, 2, 3'")
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "sestavi_atom" -> {
                        val symbols = setOf(
                            "H", "He", "Li", "Be", "B", "C", "N", "O", "F", "Ne",
                            "Na", "Mg", "Al", "Si", "P", "S", "Cl", "Ar", "K", "Ca",
                        )
                        val targets = cfg["targets"]?.split("|").orEmpty()
                        if (targets.size < 3) err("needs at least 3 rounds in config.targets")
                        targets.forEachIndexed { i, part ->
                            val bits = part.split(":").map { it.trim() }
                            val z = symbols.indexOf(bits.getOrNull(0)) + 1
                            val mass = bits.getOrNull(1)?.toIntOrNull()
                            val charge = bits.getOrNull(2)?.removePrefix("+")?.toIntOrNull()
                            if (bits.size != 3 || mass == null || charge == null) err("target ${i + 1} must look like 'Na:23:1'")
                            else if (z == 0) err("target ${i + 1}: unknown symbol '${bits[0]}' (only H to Ca)")
                            else if (mass < z || mass - z > 30) err("target ${i + 1}: mass number gives ${mass - z} neutrons")
                            else if (z - charge !in 0..20) err("target ${i + 1}: charge gives ${z - charge} electrons")
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "sestavi_spojino" -> {
                        val pairs = cfg["pairs"]?.split("|").orEmpty()
                        if (pairs.size < 3) err("needs at least 3 rounds in config.pairs")
                        pairs.forEachIndexed { i, part ->
                            if (parseIonPairs(mapOf("pairs" to part)).isEmpty()) {
                                err("pair ${i + 1} '$part' must be cation:anion with known ion codes, e.g. 'Al:SO4'")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "uravnotezi_enacbo" -> {
                        val equations = cfg["equations"]?.split("|").orEmpty()
                        if (equations.size < 3) err("needs at least 3 rounds in config.equations")
                        equations.forEachIndexed { i, text ->
                            val eq = parseEquation(text)
                            if (eq == null) err("equation ${i + 1} '$text' must look like 'H2 + O2 -> H2O' with the same elements on both sides")
                            else if (eq.species.size > 5) err("equation ${i + 1} has more than 5 substances")
                            else if (solveEquation(eq) == null) err("equation ${i + 1} '$text' cannot be balanced with coefficients 1 to 9")
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "pretvori_enote" -> {
                        val conversions = cfg["conversions"]?.split("|").orEmpty()
                        if (conversions.size < 3) err("needs at least 3 rounds in config.conversions")
                        conversions.forEachIndexed { i, text ->
                            if (parseConversion(text) == null) {
                                err("conversion ${i + 1} '$text' must look like '72 km/h -> m/s' with known units of the same quantity")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "resi_enacbo" -> {
                        val equations = cfg["equations"]?.split("|").orEmpty()
                        if (equations.size < 3) err("needs at least 3 rounds in config.equations")
                        equations.forEachIndexed { i, text ->
                            if (parseLinearEquation(text) == null) {
                                err("equation ${i + 1} '$text' must be linear like '5x − 3 = 2x + 9' with x on the left, a whole-number solution and at most 3 steps")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "nastavi_premico" -> {
                        val lines = cfg["lines"]?.split("|").orEmpty()
                        if (lines.size < 3) err("needs at least 3 rounds in config.lines")
                        lines.forEachIndexed { i, text ->
                            if (parseLineTarget(text) == null) {
                                err("line ${i + 1} '$text' must look like '-1/2;3' (k from SLOPES, n a whole number from -5 to 5)")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "prerezi_vrv" -> {
                        val drops = cfg["drops"]?.split("|").orEmpty()
                        if (drops.size < 3) err("needs at least 3 rounds in config.drops")
                        drops.forEachIndexed { i, text ->
                            if (parseDrop(text) == null) err("drop ${i + 1} '$text' must look like '20;4' (h from 1 to 80 m, v from 0 to 12 m/s)")
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "sestavi_molekulo" -> {
                        val molecules = cfg["molecules"]?.split("|").orEmpty()
                        if (molecules.size < 3) err("needs at least 3 rounds in config.molecules")
                        molecules.forEachIndexed { i, text ->
                            if (parseMolecule(text) == null) {
                                err("molecule ${i + 1} '$text' must be a formula like 'H2O' from C, N, O, S, H, F, Cl, Br with 2 to 8 atoms that can be built with covalent bonds")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "narisi_premico" -> {
                        val lines = cfg["lines"]?.split("|").orEmpty().filter { it.isNotBlank() }
                        val zeros = cfg["zeros"]?.split("|").orEmpty().filter { it.isNotBlank() }
                        if (lines.size + zeros.size < 3) err("needs at least 3 rounds in config.lines and config.zeros together")
                        lines.forEachIndexed { i, text ->
                            if (parseDrawEquation(text) == null) {
                                err("line ${i + 1} '$text' must look like '-1/2;3' (k from SLOPES, n a whole number from -5 to 5)")
                            }
                        }
                        zeros.forEachIndexed { i, text ->
                            if (parseZeroRound(text) == null) err("zero ${i + 1} '$text' must look like '4;2' (x0 from -6 to 6, n from -5 to 5, neither 0)")
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "rezultanta_sil" -> {
                        val sets = cfg["forces"]?.split("|").orEmpty()
                        if (sets.size < 3) err("needs at least 3 rounds in config.forces")
                        sets.forEachIndexed { i, text ->
                            if (parseForceSet(text) == null) {
                                err("force set ${i + 1} '$text' must look like '30:D,10:L' (2 to 4 forces, D/L/G/S) with a whole-number resultant")
                            }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "laboratorij" -> {
                        val mixtures = cfg["mixtures"]
                        val steps = cfg["steps"]
                        if (mixtures != null || steps != null) {
                            if (mixtures == null || steps == null) {
                                err("config.mixtures and config.steps must both exist")
                            } else {
                                if (parts(mixtures) != parts(steps)) err("config.mixtures and config.steps need the same number of parts")
                                cfg["why"]?.let { if (parts(it) != parts(mixtures)) err("config.why needs one part per mixture") }
                            }
                        }
                    }
                    "doseci_cilj" -> {
                        val puzzles = cfg["puzzles"]
                        if (puzzles == null) warn("no config.puzzles: the game falls back to its default puzzles")
                        else puzzles.split("|").forEach { part ->
                            val sides = part.split(":")
                            val target = sides.getOrNull(0)?.trim()?.toIntOrNull()
                            val numbers = sides.getOrNull(1)?.split(",")?.mapNotNull { it.trim().toIntOrNull() }.orEmpty()
                            if (sides.size != 2 || target == null) err("config.puzzles part '$part' is not target:numbers")
                            else if (numbers.size !in 2..5) err("config.puzzles part '$part' needs 2 to 5 numbers")
                            else if (!canReach(numbers, target)) err("config.puzzles part '$part' cannot be solved")
                        }
                    }
                    "delez_lika" -> {
                        val shapes = cfg["shapes"]
                        if (shapes == null) warn("no config.shapes: the game falls back to its default shapes")
                        else shapes.split("|").forEach { part ->
                            val sides = part.split(":")
                            val grid = sides.getOrNull(0)?.split("x", "×")?.mapNotNull { it.trim().toIntOrNull() }.orEmpty()
                            val filled = sides.getOrNull(1)?.trim()?.toIntOrNull()
                            if (grid.size != 2 || filled == null) err("config.shapes part '$part' is not rowsxcols:filled")
                            else {
                                val total = grid[0] * grid[1]
                                if (grid.any { it !in 2..10 }) err("config.shapes part '$part' has a side outside 2..10")
                                else if (filled !in 1 until total) err("config.shapes part '$part' must colour 1 to ${total - 1} cells")
                                else if (filled * 100 % total != 0 || filled * 100 / total % 5 != 0) {
                                    err("config.shapes part '$part' is not a whole step of 5 %, the slider cannot hit it")
                                }
                            }
                        }
                    }
                    "graf_funkcije" -> {
                        val lines = cfg["lines"]
                        if (lines == null) warn("no config.lines: the game falls back to its default graphs")
                        else lines.split("|").forEach { part ->
                            val numbers = part.split(",").mapNotNull { it.trim().toIntOrNull() }
                            if (numbers.size != 2) err("config.lines part '$part' is not k,n")
                            else if (numbers[0] == 0) err("config.lines part '$part' has k = 0, that is not a slanted line")
                            else if (numbers.any { it !in -5..5 }) err("config.lines part '$part' is outside the -5..5 grid")
                        }
                    }
                    "boss_fight" -> {
                        val questions = cfg["questions"]?.split("|")
                        val options = cfg["options"]?.split("|")
                        val correct = cfg["correct"]?.split("|")
                        if (questions == null || options == null || correct == null) {
                            err("needs config.questions, config.options and config.correct")
                        } else {
                            if (options.size != questions.size || correct.size != questions.size) {
                                err("config.questions, options and correct need the same number of parts")
                            }
                            questions.indices.forEach { i ->
                                val opts = options.getOrNull(i)?.split(";")?.map { it.trim() }.orEmpty()
                                val c = correct.getOrNull(i)?.trim()?.toIntOrNull()
                                if (opts.size < 2) err("question ${i + 1} needs at least 2 options")
                                if (opts.toSet().size != opts.size) err("question ${i + 1} has duplicate options")
                                if (c == null || c !in opts.indices) err("question ${i + 1}: correct index is missing or outside the options")
                            }
                            cfg["why"]?.let { if (parts(it) != questions.size) err("config.why needs one part per question") }
                        }
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "hitro_razvrsti" -> {
                        val cats = t.array("categories").strings()
                        val items = t.array("items").objects()
                        if (cats.size != 2) err("needs exactly 2 categories")
                        if (items.size < 4) err("needs at least 4 items")
                        if (items.any { it.getString("category") !in cats }) err("an item has a category that is not in 'categories'")
                        cfg["seconds"]?.let { if (it.toIntOrNull() == null) err("config.seconds must be a whole number") }
                    }
                    "deljivost_stroj" -> {
                        val nums = cfg["numbers"]?.split("|")?.map { it.trim().toIntOrNull() }
                        if (nums.isNullOrEmpty()) err("needs config.numbers")
                        else if (nums.any { it == null || it !in 1..1_000_000 }) err("config.numbers must be whole numbers from 1 to 1 000 000")
                    }
                    "koti_vrste" -> {
                        val angles = cfg["angles"]?.split("|")?.map { it.trim().toIntOrNull() }
                        if (angles.isNullOrEmpty()) err("needs config.angles")
                        else if (angles.any { it == null || it !in 1..180 }) err("config.angles must be whole degrees from 1 to 180")
                        else if (angles.any { it != 90 && it in 85..95 }) warn("angles close to 90° are hard to tell apart on screen")
                    }
                    "obseg_ploscina" -> {
                        val rects = cfg["rects"]?.split("|")?.map { p -> p.lowercase().split("x").map { it.trim().toIntOrNull() } }
                        if (rects.isNullOrEmpty()) err("needs config.rects")
                        else rects.forEach { s ->
                            val a = s.getOrNull(0)
                            val b = s.getOrNull(1)
                            if (s.size != 2 || a == null || b == null || a !in 1..10 || b !in 1..10) err("config.rects must look like 5x3, sides 1 to 10")
                            else if (a * b == 2 * a + 2 * b) err("${a}x$b has the same obseg and ploščina, which is confusing")
                        }
                    }
                }
            }
        }
    }
}
