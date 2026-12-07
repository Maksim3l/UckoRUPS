package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.math.abs

/**
 * Reši enačbo (game id "resi_enacbo") - matematika SŠ: Algebrski izrazi in enačbe.
 * Pokaže se linearna enačba (npr. 5x − 3 = 2x + 9). Igralec v vsakem koraku izbere, kaj naredi
 * na obeh straneh enačbe (/ − 2x, / + 3, / : 3 ...), dokler ne ostane x = rešitev.
 * Vsak korak je eno vprašanje; napačne ponudbe so koraki, ki enačbo ohranijo, a te ne
 * pripeljejo bližje rešitvi (napačen predznak, deljenje namesto odštevanja ...).
 *
 * Vsebina (config v JSON lekcije):
 *   "equations": "3x + 5 = 20|5x − 3 = 2x + 9|..."  linearne enačbe s celoštevilsko rešitvijo
 *   "seconds":   neobvezen čas igre v sekundah (privzeto 240)
 */
@Composable
fun EquationSolverGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val equations = remember(task.id) { orderEquations(parseLinearEquations(task.config).ifEmpty { DEFAULT_LINEAR_EQUATIONS }) }
    val totalSteps = remember(task.id) { equations.sumOf { solveSteps(it).size } }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(20, 900) ?: 240 }

    val session = rememberGameSession(total = totalSteps)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var current by remember(task.id) { mutableStateOf(equations.first()) }
    var history by remember(task.id) { mutableStateOf(listOf<Pair<LinearEquation, SolveStep>>()) }
    var picked by remember(task.id) { mutableStateOf<SolveStep?>(null) }
    val options = remember(task.id, round, history.size) { stepOptions(current).shuffled() }
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && picked == null,
    ) { session.endNow() }

    if (session.isOver && picked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val correct = nextStep(current)

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Reši enačbo",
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
                task.prompt.ifBlank { "Kaj narediš na obeh straneh enačbe?" },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Enačba ${round + 1} od ${equations.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Spacer(Modifier.height(12.dp))
            // Dosedanji koraki v šolskem zapisu: enačba / operacija
            history.forEach { (eq, step) ->
                EquationLine(eq.text(), "/ ${step.label()}", Color.Gray, 20)
            }
            EquationLine(current.text(), null, Color.Unspecified, 30)
            Spacer(Modifier.weight(1f))

            if (correct != null) {
                options.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { option ->
                            val bg = when {
                                picked == null -> color
                                option == correct -> GameColors.Correct
                                option == picked -> GameColors.Wrong
                                else -> Color(0xFFCFD8DC)
                            }
                            Button(
                                onClick = {
                                    if (picked == null) {
                                        picked = option
                                        if (option == correct) session.onCorrect() else session.onWrong()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = bg, disabledContainerColor = bg, disabledContentColor = Color.White),
                                enabled = picked == null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 60.dp)
                                    .padding(vertical = 5.dp),
                            ) { Text("/ ${option.label()}", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        val choice = picked
        if (choice != null && correct != null) {
            val right = choice == correct
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            val after = correct.applyTo(current)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(if (right) "Pravilno" else "Napačno", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                val prefix = if (right) "" else "Pravilen korak je / ${correct.label()}. "
                val solved = if (nextStep(after) == null) " Rešitev: ${after.text()}." else ""
                Text(prefix + correct.explain() + solved, color = dark)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        picked = null
                        if (nextStep(after) == null) {
                            // enačba rešena: naslednja
                            if (round < equations.lastIndex) {
                                round++
                                current = equations[round]
                                history = emptyList()
                            }
                        } else {
                            history = history + (current to correct)
                            current = after
                        }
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

@Composable
private fun EquationLine(equation: String, step: String?, color: Color, size: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(equation, fontSize = size.sp, fontWeight = FontWeight.Bold, color = color)
        if (step != null) {
            Text("   $step", fontSize = (size - 2).sp, color = color)
        }
    }
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

/** Linearna enačba a·x + b = c·x + d s celimi koeficienti. */
data class LinearEquation(val a: Int, val b: Int, val c: Int, val d: Int) {
    /** Celoštevilska rešitev ali null (ni rešitve, neskončno rešitev ali rešitev ni celo število). */
    fun solution(): Int? {
        val k = a - c
        if (k == 0 || (d - b) % k != 0) return null
        return (d - b) / k
    }

    fun text(): String = "${sideText(a, b)} = ${sideText(c, d)}"
}

enum class StepKind { SUB_X, SUB, DIV, MUL }

/** Korak, ki ga naredimo na obeh straneh: odštej value·x, odštej value, deli z value, pomnoži z value. */
data class SolveStep(val kind: StepKind, val value: Int) {
    fun applyTo(eq: LinearEquation): LinearEquation = when (kind) {
        StepKind.SUB_X -> eq.copy(a = eq.a - value, c = eq.c - value)
        StepKind.SUB -> eq.copy(b = eq.b - value, d = eq.d - value)
        StepKind.DIV -> eq.copy(a = eq.a / value, b = eq.b / value, c = eq.c / value, d = eq.d / value)
        StepKind.MUL -> eq.copy(a = eq.a * value, b = eq.b * value, c = eq.c * value, d = eq.d * value)
    }

    /** "− 2x", "+ 5", ": 3", ": (−2)", "· 4" */
    fun label(): String = when (kind) {
        StepKind.SUB_X -> (if (value > 0) "− " else "+ ") + xTerm(abs(value))
        StepKind.SUB -> (if (value > 0) "− " else "+ ") + abs(value)
        StepKind.DIV -> ": " + signedInParens(value)
        StepKind.MUL -> "· " + signedInParens(value)
    }

    fun explain(): String = when (kind) {
        StepKind.SUB_X -> "Člene z x zberemo na levi: na obeh straneh ${verb(value)} ${xTerm(abs(value))}."
        StepKind.SUB -> "Število prenesemo na desno: na obeh straneh ${verb(value)} ${abs(value)}."
        StepKind.DIV -> "Obe strani delimo s koeficientom pred x, to je ${signedInParens(value)}."
        StepKind.MUL -> "Obe strani pomnožimo s ${signedInParens(value)}."
    }

    private fun verb(v: Int) = if (v > 0) "odštejemo" else "prištejemo"
}

/** Naslednji korak po šolskem vrstnem redu: x-i na levo, števila na desno, deli s koeficientom. null = rešeno. */
fun nextStep(eq: LinearEquation): SolveStep? = when {
    eq.c != 0 -> SolveStep(StepKind.SUB_X, eq.c)
    eq.b != 0 -> SolveStep(StepKind.SUB, eq.b)
    eq.a != 1 && eq.a != 0 -> SolveStep(StepKind.DIV, eq.a)
    else -> null
}

/** Vsi koraki od enačbe do x = rešitev. */
fun solveSteps(eq: LinearEquation): List<SolveStep> {
    val steps = mutableListOf<SolveStep>()
    var e = eq
    while (true) {
        val s = nextStep(e) ?: break
        steps += s
        e = s.applyTo(e)
        if (steps.size > 6) break // varovalka, ne bi se smelo zgoditi
    }
    return steps
}

/**
 * Pravilen korak in tri napačne. Napačne ne smejo biti drug smiseln korak
 * (npr. odštej konstanto namesto x-a, ko bi tudi to pomagalo), zato jih izločimo.
 */
fun stepOptions(eq: LinearEquation): List<SolveStep> {
    val correct = nextStep(eq) ?: return emptyList()
    val v = correct.value
    val alsoUseful = buildSet {
        if (eq.c != 0) add(SolveStep(StepKind.SUB_X, eq.c))
        if (eq.a != 0) add(SolveStep(StepKind.SUB_X, eq.a))
        if (eq.b != 0) add(SolveStep(StepKind.SUB, eq.b))
        if (eq.d != 0) add(SolveStep(StepKind.SUB, eq.d))
        // deljenje s skupnim faktorjem vseh koeficientov je tudi smiselno
        for (f in 2..maxOf(2, abs(eq.a) + abs(eq.c))) {
            if (listOf(eq.a, eq.b, eq.c, eq.d).all { it % f == 0 }) {
                add(SolveStep(StepKind.DIV, f)); add(SolveStep(StepKind.DIV, -f))
            }
        }
        if (eq.b == 0 && eq.c == 0 && eq.a != 0) add(SolveStep(StepKind.DIV, eq.a))
        if (eq.a == -1) add(SolveStep(StepKind.MUL, -1))
    }
    val candidates = when (correct.kind) {
        StepKind.SUB_X -> listOf(
            SolveStep(StepKind.SUB_X, -v), SolveStep(StepKind.SUB, v), SolveStep(StepKind.DIV, v),
            SolveStep(StepKind.MUL, v), SolveStep(StepKind.SUB_X, 2 * v), SolveStep(StepKind.SUB, -v),
        )
        StepKind.SUB -> listOf(
            SolveStep(StepKind.SUB, -v), SolveStep(StepKind.DIV, v), SolveStep(StepKind.SUB_X, v),
            SolveStep(StepKind.MUL, v), SolveStep(StepKind.SUB, 2 * v), SolveStep(StepKind.SUB_X, -v),
        )
        else -> listOf(
            SolveStep(StepKind.MUL, v), SolveStep(StepKind.DIV, -v), SolveStep(StepKind.SUB, v),
            SolveStep(StepKind.SUB, -v), SolveStep(StepKind.MUL, -v), SolveStep(StepKind.DIV, 2 * v),
        )
    }
    val wrong = candidates
        .filter { it != correct && it !in alsoUseful && it.value != 0 }
        .filter { abs(it.value) != 1 || it.kind == StepKind.SUB_X || it.kind == StepKind.SUB } // · 1, : 1 nista koraka
        .distinctBy { it.label() }
        .take(3)
    return listOf(correct) + wrong
}

/** "5x − 3 = 2x + 9" -> enačba; null, če ni linearna, nima celoštevilske rešitve ali je prezahtevna. */
fun parseLinearEquation(text: String): LinearEquation? {
    val sides = text.replace('−', '-').replace(" ", "").split("=")
    if (sides.size != 2) return null
    val (a, b) = parseLinearSide(sides[0]) ?: return null
    val (c, d) = parseLinearSide(sides[1]) ?: return null
    val eq = LinearEquation(a, b, c, d)
    if (eq.solution() == null || a == 0) return null
    if (listOf(a, b, c, d).any { abs(it) > MAX_COEFFICIENT }) return null
    val steps = solveSteps(eq)
    if (steps.isEmpty() || steps.size > 3) return null
    return eq
}

/** "5x-3" -> (5, -3); vsak člen je "kx" ali celo število. */
private fun parseLinearSide(side: String): Pair<Int, Int>? {
    if (side.isEmpty()) return null
    var x = 0
    var n = 0
    val terms = Regex("[+-]?[^+-]+").findAll(side).map { it.value }.toList()
    if (terms.joinToString("") != side) return null
    for (t in terms) {
        if (t.endsWith("x")) {
            x += when (val k = t.dropLast(1)) {
                "", "+" -> 1
                "-" -> -1
                else -> k.toIntOrNull() ?: return null
            }
        } else {
            n += t.toIntOrNull() ?: return null
        }
    }
    return x to n
}

fun parseLinearEquations(config: Map<String, String>): List<LinearEquation> =
    config["equations"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseLinearEquation(it) }

/** Najprej krajše enačbe (manj korakov), znotraj iste dolžine premešano. */
fun orderEquations(equations: List<LinearEquation>): List<LinearEquation> =
    equations.groupBy { solveSteps(it).size }.toSortedMap().values.flatMap { it.shuffled() }

/** "3x + 5", "−x", "7", "0" - s pravim minusom. */
internal fun sideText(x: Int, n: Int): String {
    if (x == 0) return signed(n)
    val xPart = (if (x < 0) "−" else "") + xTerm(abs(x))
    return when {
        n > 0 -> "$xPart + $n"
        n < 0 -> "$xPart − ${-n}"
        else -> xPart
    }
}

private fun xTerm(k: Int): String = if (k == 1) "x" else "${k}x"
private fun signed(n: Int): String = if (n < 0) "−${-n}" else "$n"
private fun signedInParens(n: Int): String = if (n < 0) "(−${-n})" else "$n"

const val MAX_COEFFICIENT = 99

internal val DEFAULT_LINEAR_EQUATIONS = listOf("x + 7 = 12", "3x = 21", "2x + 5 = 17", "5x − 3 = 2x + 9")
    .mapNotNull { parseLinearEquation(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun EquationSolverPreview() {
    MaterialTheme {
        Surface {
            EquationSolverGame(task = Task(id = "mat_izrazi_enacbe_igra_t1", type = "game", game = "resi_enacbo"), onFinish = {})
        }
    }
}
