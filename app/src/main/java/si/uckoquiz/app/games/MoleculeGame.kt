package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Sestavi molekulo (game id "sestavi_molekulo") - kemija SŠ: Kemijske vezi.
 * Podana je formula (npr. H₂O). Igralec doda atome; vsak ima toliko črtic (prostih vezi),
 * kolikor vezi naredi: H 1, O 2, N 3, C 4. Poteg od atoma do atoma poveže po eno črtico
 * obeh atomov v vez; ponoven poteg med istima atomoma naredi dvojno, nato trojno vez.
 * Dotik vezi jo zmanjša za eno, dotik atoma ga odstrani. Pravilno je, ko so atomi taki,
 * kot jih zahteva formula, nobena črtica ni več prosta in je molekula povezana v celoto.
 *
 * Vsebina (config v JSON lekcije):
 *   "molecules": "H2|HCl|O2|H2O|NH3|CH4|CO2|..."  formule iz elementov v VALENCE, 2 do 8 atomov
 *   "seconds":   neobvezen čas igre v sekundah (privzeto 420)
 */
@Composable
fun MoleculeGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { parseMolecules(task.config).ifEmpty { DEFAULT_MOLECULES } }
    val palette = remember(task.id) { paletteFor(rounds) }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 420 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var checked by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še sestavlja
    var molecule by remember(task.id, round) { mutableStateOf(Molecule()) }
    val target = rounds[round.coerceAtMost(rounds.lastIndex)]
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && checked == null,
    ) { session.endNow() }

    if (session.isOver && checked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val answered = checked != null

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Sestavi molekulo",
            session = session,
            color = color,
            secondsLeft = secondsLeft,
            onClose = { onFinish(session.result()) },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .background(GameColors.Surface)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                task.prompt.ifBlank { "Dodaj atome in povleci od atoma do atoma, da povežeš črtici v vez." },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Molekula ${round + 1} od ${rounds.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Text(subscriptDigits(target.formula), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Spacer(Modifier.height(4.dp))
            MoleculeBoard(
                molecule = molecule,
                enabled = !answered,
                onChange = { molecule = it },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(1f),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                palette.forEach { symbol ->
                    Button(
                        onClick = { molecule.add(symbol)?.let { molecule = it } },
                        enabled = !answered && molecule.atoms.size < MAX_MOLECULE_ATOMS,
                        colors = ButtonDefaults.buttonColors(containerColor = atomColor(symbol), contentColor = atomTextColor(symbol)),
                        shape = RoundedCornerShape(50),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier.size(52.dp),
                    ) { Text(symbol, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }
                OutlinedButton(
                    onClick = { molecule = Molecule() },
                    enabled = !answered && molecule.atoms.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                ) { Text("Počisti") }
            }
            if (!answered) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val right = molecule.problems(target.counts).isEmpty()
                        checked = right
                        if (right) session.onCorrect() else session.onWrong()
                    },
                    enabled = molecule.atoms.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("PREVERI", fontWeight = FontWeight.Bold) }
            }
        }

        val right = checked
        if (right != null) {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(if (right) "Pravilno" else "Napačno", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                if (!right) molecule.problems(target.counts).forEach { Text("• $it", color = dark) }
                Text(explainMolecule(target), color = dark)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        checked = null
                        if (!session.isOver) round++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (right) GameColors.Correct else GameColors.Wrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("NAPREJ", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Atomi na mestih SLOTS, vezi kot črne črte (dvojna in trojna vzporedno), proste črtice kot kratke črte iz atoma. */
@Composable
private fun MoleculeBoard(molecule: Molecule, enabled: Boolean, onChange: (Molecule) -> Unit, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    var dragFrom by remember { mutableStateOf<Int?>(null) }
    var dragAt by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier
            .clipToBounds()
            .background(Color.White, RoundedCornerShape(18.dp))
            .pointerInput(molecule, enabled) {
                if (!enabled) return@pointerInput
                val hitAtom = 34.dp.toPx()
                val hitBond = 20.dp.toPx()
                detectTapGestures { p ->
                    val atom = molecule.atomAt(p.x / size.width, p.y / size.height, hitAtom / size.width)
                    val bond = molecule.bondAt(p.x / size.width, p.y / size.height, hitBond / size.width)
                    when {
                        bond != null -> onChange(molecule.unbond(bond.first, bond.second))
                        atom != null -> onChange(molecule.remove(atom))
                    }
                }
            }
            .pointerInput(molecule, enabled) {
                if (!enabled) return@pointerInput
                val hitAtom = 34.dp.toPx()
                detectDragGestures(
                    onDragStart = { p ->
                        dragFrom = molecule.atomAt(p.x / size.width, p.y / size.height, hitAtom / size.width)
                        dragAt = p
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragAt += amount
                    },
                    onDragEnd = {
                        val from = dragFrom
                        val to = molecule.atomAt(dragAt.x / size.width, dragAt.y / size.height, hitAtom / size.width)
                        if (from != null && to != null) molecule.connect(from, to)?.let(onChange)
                        dragFrom = null
                    },
                    onDragCancel = { dragFrom = null },
                )
            },
    ) {
        val r = 24.dp.toPx()
        val line = 3.dp.toPx()
        fun center(a: PlacedAtom) = SLOTS[a.slot].let { (x, y) -> Offset(x * size.width, y * size.height) }

        if (molecule.atoms.isEmpty()) {
            val t = measurer.measure("Dodaj atome s spodnjimi gumbi.", TextStyle(fontSize = 14.sp, color = Color.Gray))
            drawText(t, topLeft = Offset((size.width - t.size.width) / 2f, (size.height - t.size.height) / 2f))
        }

        // vezi: 1, 2 ali 3 vzporedne črte
        molecule.bonds.forEach { (pair, order) ->
            val a = center(molecule.atom(pair.first))
            val b = center(molecule.atom(pair.second))
            val d = b - a
            val len = d.getDistance().coerceAtLeast(1f)
            val n = Offset(-d.y / len, d.x / len) * (7.dp.toPx())
            for (k in 0 until order) {
                val shift = n * (k - (order - 1) / 2f)
                drawLine(Color.Black, a + shift, b + shift, line)
            }
        }

        // poteg: črtkana črta od atoma do prsta
        dragFrom?.let { id ->
            molecule.atoms.firstOrNull { it.id == id }?.let { a ->
                drawLine(Color.Gray, center(a), dragAt, line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
            }
        }

        molecule.atoms.forEach { a ->
            val c = center(a)
            // proste črtice: v smereh, ki so najdlje od obstoječih vezi
            freeStubAngles(molecule, a, ::center).forEach { angle ->
                val dir = Offset(cos(angle), sin(angle))
                drawLine(Color.Black, c + dir * r, c + dir * (r + 14.dp.toPx()), line)
            }
            drawCircle(atomColor(a.symbol), r, c)
            drawCircle(Color(0xFF424242), r, c, style = Stroke(1.5.dp.toPx()))
            val t = measurer.measure(a.symbol, TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = atomTextColor(a.symbol)))
            drawText(t, topLeft = c - Offset(t.size.width / 2f, t.size.height / 2f))
        }
    }
}

/** Smeri prostih črtic: enakomerno okoli atoma, izbrane tiste, ki so najdlje od vezi. */
private fun freeStubAngles(molecule: Molecule, atom: PlacedAtom, center: (PlacedAtom) -> Offset): List<Float> {
    val free = molecule.free(atom.id)
    if (free <= 0) return emptyList()
    val c = center(atom)
    val bondAngles = molecule.neighbours(atom.id).map { other ->
        val d = center(molecule.atom(other)) - c
        atan2(d.y, d.x)
    }
    val valence = VALENCE[atom.symbol] ?: 1
    val candidates = (0 until maxOf(valence, 4)).map { (-PI / 2 + it * 2 * PI / maxOf(valence, 4)).toFloat() }
    fun gap(a: Float) = bondAngles.minOfOrNull { b -> abs(((a - b + 3 * PI) % (2 * PI) - PI).toFloat()) } ?: PI.toFloat()
    return candidates.sortedByDescending { gap(it) }.take(free)
}

private fun atomColor(symbol: String) = when (symbol) {
    "H" -> Color(0xFFF5F5F5)
    "O" -> Color(0xFFE53935)
    "N" -> Color(0xFF3F51B5)
    "C" -> Color(0xFF424242)
    "Cl" -> Color(0xFF43A047)
    "F" -> Color(0xFF9CCC65)
    "S" -> Color(0xFFFDD835)
    "Br" -> Color(0xFF8D3B2B)
    else -> Color(0xFFBDBDBD)
}

private fun atomTextColor(symbol: String) = if (symbol in setOf("H", "S", "F")) Color.Black else Color.White

// ---------- Logika (brez Compose, da se jo da testirati) ----------

/** Koliko vezi naredi atom (toliko črtic ima). */
val VALENCE: Map<String, Int> = linkedMapOf("C" to 4, "N" to 3, "O" to 2, "S" to 2, "H" to 1, "F" to 1, "Cl" to 1, "Br" to 1)

const val MAX_MOLECULE_ATOMS = 8

/** Mesta atomov na plošči (deleži širine in višine): najprej sredina, nato levo, desno, gor, dol, nato koti. */
val SLOTS: List<Pair<Float, Float>> = listOf(
    0.5f to 0.5f, 0.2f to 0.5f, 0.8f to 0.5f, 0.5f to 0.2f, 0.5f to 0.8f,
    0.2f to 0.2f, 0.8f to 0.2f, 0.2f to 0.8f, 0.8f to 0.8f,
)

data class MoleculeTarget(val formula: String, val counts: Map<String, Int>)

data class PlacedAtom(val id: Int, val symbol: String, val slot: Int)

/** Stanje na plošči. Vezi so shranjene po paru id-jev (manjši prvi) z redom 1 do 3. */
data class Molecule(
    val atoms: List<PlacedAtom> = emptyList(),
    val bonds: Map<Pair<Int, Int>, Int> = emptyMap(),
    val nextId: Int = 0,
) {
    fun atom(id: Int) = atoms.first { it.id == id }

    fun used(id: Int) = bonds.entries.sumOf { (k, v) -> if (k.first == id || k.second == id) v else 0 }

    fun free(id: Int) = (VALENCE[atom(id).symbol] ?: 0) - used(id)

    fun neighbours(id: Int): List<Int> = bonds.keys.mapNotNull { (a, b) -> if (a == id) b else if (b == id) a else null }

    fun add(symbol: String): Molecule? {
        if (atoms.size >= MAX_MOLECULE_ATOMS || symbol !in VALENCE) return null
        val slot = SLOTS.indices.firstOrNull { s -> atoms.none { it.slot == s } } ?: return null
        return copy(atoms = atoms + PlacedAtom(nextId, symbol, slot), nextId = nextId + 1)
    }

    fun remove(id: Int) = copy(atoms = atoms.filter { it.id != id }, bonds = bonds.filterKeys { it.first != id && it.second != id })

    /** Poveže po eno prosto črtico obeh atomov; null, če ni prostih črtic ali je vez že trojna. */
    fun connect(a: Int, b: Int): Molecule? {
        if (a == b || free(a) <= 0 || free(b) <= 0) return null
        val key = pairKey(a, b)
        val order = bonds[key] ?: 0
        if (order >= 3) return null
        return copy(bonds = bonds + (key to order + 1))
    }

    fun unbond(a: Int, b: Int): Molecule {
        val key = pairKey(a, b)
        val order = bonds[key] ?: return this
        return copy(bonds = if (order > 1) bonds + (key to order - 1) else bonds - key)
    }

    fun isConnected(): Boolean {
        if (atoms.isEmpty()) return false
        val seen = mutableSetOf(atoms.first().id)
        val queue = ArrayDeque(seen)
        while (queue.isNotEmpty()) neighbours(queue.removeFirst()).forEach { if (seen.add(it)) queue.add(it) }
        return seen.size == atoms.size
    }

    /** Kaj še ni prav; prazen seznam pomeni pravilno molekulo. */
    fun problems(target: Map<String, Int>): List<String> {
        val have = atoms.groupingBy { it.symbol }.eachCount()
        val out = mutableListOf<String>()
        (target.keys + have.keys).distinct().forEach { s ->
            val diff = (target[s] ?: 0) - (have[s] ?: 0)
            if (diff > 0) out += "Manjka še $diff × $s"
            if (diff < 0) out += "${-diff} × $s je preveč"
        }
        atoms.groupBy { it.symbol }.forEach { (s, list) ->
            val open = list.sumOf { free(it.id) }
            if (open > 0) out += "$s: še ${freeLines(open)}"
        }
        if (atoms.size > 1 && !isConnected()) out += "Atomi niso povezani v eno molekulo"
        return out
    }

    /** Atom pod točko (deleži plošče), če je dovolj blizu. */
    fun atomAt(x: Float, y: Float, radius: Float): Int? = atoms
        .map { it.id to SLOTS[it.slot].let { (sx, sy) -> hypot(sx - x, sy - y) } }
        .filter { it.second <= radius }
        .minByOrNull { it.second }?.first

    /** Vez, katere sredina je blizu točke. */
    fun bondAt(x: Float, y: Float, radius: Float): Pair<Int, Int>? = bonds.keys
        .map { k ->
            val (ax, ay) = SLOTS[atom(k.first).slot]
            val (bx, by) = SLOTS[atom(k.second).slot]
            k to hypot((ax + bx) / 2 - x, (ay + by) / 2 - y)
        }
        .filter { it.second <= radius }
        .minByOrNull { it.second }?.first
}

private fun pairKey(a: Int, b: Int) = if (a < b) a to b else b to a

/** "1 prosta črtica", "2 prosti črtici", "3 proste črtice", "5 prostih črtic" */
fun freeLines(n: Int) = when (n % 100) {
    1 -> "$n prosta črtica"
    2 -> "$n prosti črtici"
    3, 4 -> "$n proste črtice"
    else -> "$n prostih črtic"
}

private val ATOM_TOKEN = Regex("""([A-Z][a-z]?)(\d*)""")

/** "H2O" -> {H=2, O=1}; null, če je v formuli neznan element ali nekaj drugega. */
fun parseMoleculeFormula(formula: String): Map<String, Int>? {
    val text = formula.trim()
    if (text.isEmpty()) return null
    val counts = linkedMapOf<String, Int>()
    var i = 0
    while (i < text.length) {
        val m = ATOM_TOKEN.find(text, i)?.takeIf { it.range.first == i } ?: return null
        val symbol = m.groupValues[1]
        if (symbol !in VALENCE) return null
        val n = m.groupValues[2].ifEmpty { "1" }.toInt()
        if (n < 1) return null
        counts[symbol] = (counts[symbol] ?: 0) + n
        i = m.range.last + 1
    }
    return counts
}

/**
 * Ena možna zgradba molekule (vezi med atomi, red 1 do 3), ali null, če je ni.
 * Atomi so razvrščeni od največje vezavnosti navzdol; iskanje z vračanjem zapre atom,
 * ko so obdelani vsi njegovi pari, zato ostane hitro za največ 8 atomov.
 */
fun solveMolecule(counts: Map<String, Int>): Pair<List<String>, Map<Pair<Int, Int>, Int>>? {
    val atoms = counts.flatMap { (s, n) -> List(n) { s } }.sortedByDescending { VALENCE[it] ?: 0 }
    val n = atoms.size
    if (n < 2 || n > MAX_MOLECULE_ATOMS || atoms.any { it !in VALENCE }) return null
    val free = IntArray(n) { VALENCE.getValue(atoms[it]) }
    val pairs = (0 until n).flatMap { i -> (i + 1 until n).map { j -> i to j } }
    val bonds = mutableMapOf<Pair<Int, Int>, Int>()

    fun connected(): Boolean {
        val seen = mutableSetOf(0)
        val queue = ArrayDeque(listOf(0))
        while (queue.isNotEmpty()) {
            val a = queue.removeFirst()
            bonds.keys.forEach { (x, y) ->
                val o = if (x == a) y else if (y == a) x else null
                if (o != null && seen.add(o)) queue.add(o)
            }
        }
        return seen.size == n
    }

    fun go(p: Int): Boolean {
        if (p == pairs.size) return free.all { it == 0 } && connected()
        val (i, j) = pairs[p]
        // ko je to zadnji par za atom i, mora biti i zapolnjen
        val lastForI = j == n - 1
        for (order in minOf(3, free[i], free[j]) downTo 0) {
            if (lastForI && free[i] - order != 0) continue
            free[i] -= order; free[j] -= order
            if (order > 0) bonds[i to j] = order
            if (go(p + 1)) return true
            bonds.remove(i to j)
            free[i] += order; free[j] += order
        }
        return false
    }
    return if (go(0)) atoms to bonds.toMap() else null
}

fun parseMolecule(text: String): MoleculeTarget? {
    val formula = text.trim()
    val counts = parseMoleculeFormula(formula) ?: return null
    solveMolecule(counts) ?: return null
    return MoleculeTarget(formula, counts)
}

fun parseMolecules(config: Map<String, String>): List<MoleculeTarget> =
    config["molecules"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseMolecule(it) }

/** Gumbi za atome: vsi elementi iz formul igre, v vrstnem redu VALENCE. */
fun paletteFor(rounds: List<MoleculeTarget>): List<String> {
    val used = rounds.flatMap { it.counts.keys }.toSet()
    return VALENCE.keys.filter { it in used }
}

/** "Na primer: 2 × O–H. Črtic: O 2, H 1." */
fun explainMolecule(target: MoleculeTarget): String {
    val (atoms, bonds) = solveMolecule(target.counts) ?: return ""
    val marks = mapOf(1 to "–", 2 to "=", 3 to "≡")
    val parts = bonds.entries
        .map { (k, order) -> listOf(atoms[k.first], atoms[k.second]).joinToString(marks.getValue(order)) }
        .groupingBy { it }.eachCount()
        .map { (bond, count) -> if (count > 1) "$count × $bond" else bond }
    val valences = target.counts.keys.joinToString(", ") { "$it ${VALENCE[it]}" }
    return "Na primer: ${parts.joinToString(", ")}. Vsak atom ima toliko vezi, kolikor ima črtic: $valences."
}

internal val DEFAULT_MOLECULES: List<MoleculeTarget> = listOf("H2", "H2O", "CO2", "NH3").mapNotNull { parseMolecule(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun MoleculeGamePreview() {
    MaterialTheme {
        Surface {
            MoleculeGame(task = Task(id = "nar_vezi_molekula_t1", type = "game", game = "sestavi_molekulo"), onFinish = {})
        }
    }
}
