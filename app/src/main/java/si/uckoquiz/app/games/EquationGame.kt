package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

/**
 * Uravnoteži enačbo (game id "uravnotezi_enacbo") - kemija SŠ: Kemijske reakcije.
 * Pokaže se neurejena enačba. Igralec z + / − nastavi koeficiente; tabela sproti šteje atome
 * na levi in desni. Pravilni so najmanjši celi koeficienti, pri katerih se vsi elementi ujemajo.
 *
 * Vsebina (config v JSON lekcije):
 *   "equations": "H2 + O2 -> H2O|CH4 + O2 -> CO2 + H2O|Ca(OH)2 + HCl -> CaCl2 + H2O|..."
 *                rešitev se izračuna sama (koeficienti do 9)
 *   "seconds":   neobvezen čas igre v sekundah (privzeto 300)
 */
@Composable
fun EquationGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val equations = remember(task.id) {
        parseEquations(task.config).ifEmpty { DEFAULT_EQUATIONS }.sortedBy { it.species.size }
    }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 300 }

    val session = rememberGameSession(total = equations.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var coefs by remember(task.id) { mutableStateOf(List(equations.first().species.size) { 1 }) }
    var guessedRight by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še ureja
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && guessedRight == null,
    ) { session.endNow() }

    if (session.isOver && guessedRight == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val eq = equations[round.coerceAtMost(equations.lastIndex)]
    val answered = guessedRight != null
    val counts = remember(eq, coefs) { elementBalance(eq, coefs) }

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Uravnoteži enačbo",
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
                task.prompt.ifBlank { "Nastavi koeficiente, da bo na obeh straneh enako atomov." },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                "Enačba ${round + 1} od ${equations.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Text(
                eq.display(coefs),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )

            eq.species.forEachIndexed { i, formula ->
                if (i == eq.reactants.size) {
                    Text("→", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(subscriptDigits(formula), Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    if (!answered) {
                        HoldCounterButton("−", "Koeficient pred $formula manj", enabled = coefs[i] > 1) {
                            coefs = coefs.toMutableList().also { it[i] = (it[i] - 1).coerceAtLeast(1) }
                        }
                    }
                    Text("${coefs[i]}", Modifier.width(40.dp), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = color)
                    if (!answered) {
                        HoldCounterButton("+", "Koeficient pred $formula več", enabled = coefs[i] < MAX_COEF) {
                            coefs = coefs.toMutableList().also { it[i] = (it[i] + 1).coerceAtMost(MAX_COEF) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // Štetje atomov: element, levo, desno.
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(GameColors.Surface, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text("atom", Modifier.weight(1f), color = Color.Gray)
                    Text("levo", Modifier.weight(1f), color = Color.Gray, textAlign = TextAlign.Center)
                    Text("desno", Modifier.weight(1f), color = Color.Gray, textAlign = TextAlign.Center)
                }
                counts.forEach { (element, lr) ->
                    val ok = lr.first == lr.second
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .border(1.dp, if (ok) GameColors.Correct else Color.Transparent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(element, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("${lr.first}", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                        Text(
                            "${lr.second}" + if (ok) "  ✓" else "",
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = if (ok) GameColors.Correct else Color.Unspecified,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (!answered) {
                Button(
                    onClick = {
                        val ok = isSolved(eq, coefs)
                        if (ok) session.onCorrect() else session.onWrong()
                        guessedRight = ok
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("PREVERI", fontWeight = FontWeight.Bold) }
            }
        }

        val right = guessedRight
        if (right != null) {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            val solution = remember(eq) { solveEquation(eq) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(
                    if (right) "Pravilno!" else "Ne čisto.",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = dark,
                )
                if (!right && isBalanced(eq, coefs)) {
                    Text("Atomi se ujemajo, a koeficienti niso najmanjši – deli jih s skupnim deliteljem.", color = dark, fontWeight = FontWeight.Bold)
                }
                if (solution != null) Text("Urejeno: ${eq.display(solution)}", color = dark, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        guessedRight = null
                        if (!session.isOver) {
                            round++
                            coefs = List(equations[round.coerceAtMost(equations.lastIndex)].species.size) { 1 }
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

// ---------- Logika (brez Compose, da se jo da testirati) ----------

data class ChemEquation(val reactants: List<String>, val products: List<String>) {
    val species: List<String> get() = reactants + products

    /** Npr. "2 H₂ + O₂ → 2 H₂O"; koeficienta 1 ne pišemo. */
    fun display(coefs: List<Int>): String {
        fun side(list: List<String>, offset: Int) = list.mapIndexed { i, f ->
            val c = coefs.getOrElse(offset + i) { 1 }
            (if (c == 1) "" else "$c ") + subscriptDigits(f)
        }.joinToString(" + ")
        return side(reactants, 0) + " → " + side(products, reactants.size)
    }
}

/** "Ca(OH)2" -> {Ca=1, O=2, H=2}. Vrne null, če formula ni veljavna. */
fun parseFormula(formula: String): Map<String, Int>? {
    var pos = 0
    val s = formula.trim()

    fun number(): Int {
        val start = pos
        while (pos < s.length && s[pos].isDigit()) pos++
        return if (pos == start) 1 else s.substring(start, pos).toInt()
    }

    fun group(): Map<String, Int>? {
        val out = mutableMapOf<String, Int>()
        while (pos < s.length && s[pos] != ')') {
            val c = s[pos]
            val part: Map<String, Int> = when {
                c == '(' -> {
                    pos++
                    val inner = group() ?: return null
                    if (pos >= s.length || s[pos] != ')') return null
                    pos++
                    val n = number()
                    inner.mapValues { it.value * n }
                }
                c.isUpperCase() -> {
                    val start = pos
                    pos++
                    while (pos < s.length && s[pos].isLowerCase()) pos++
                    mapOf(s.substring(start, pos) to number())
                }
                else -> return null
            }
            part.forEach { (k, v) -> out[k] = (out[k] ?: 0) + v }
        }
        return out
    }

    if (s.isEmpty()) return null
    val result = group() ?: return null
    return if (pos == s.length && result.isNotEmpty()) result else null
}

/** "CH4 + O2 -> CO2 + H2O" -> enačba, ali null, če kaj ni prav. */
fun parseEquation(text: String): ChemEquation? {
    val sides = text.split("->", "→")
    if (sides.size != 2) return null
    val left = sides[0].split("+").map { it.trim() }
    val right = sides[1].split("+").map { it.trim() }
    if ((left + right).any { parseFormula(it) == null }) return null
    val eq = ChemEquation(left, right)
    val leftElements = left.flatMap { parseFormula(it)!!.keys }.toSet()
    val rightElements = right.flatMap { parseFormula(it)!!.keys }.toSet()
    return if (leftElements == rightElements) eq else null
}

/** Enačbe iz config.equations; izpusti tiste, ki jih ni mogoče urediti s koeficienti do 9. */
fun parseEquations(config: Map<String, String>): List<ChemEquation> =
    config["equations"].orEmpty().split("|")
        .mapNotNull { parseEquation(it) }
        .filter { it.species.size <= MAX_SPECIES && solveEquation(it) != null }

/** Za vsak element: (atomov levo, atomov desno), v vrstnem redu pojavitve. */
fun elementBalance(eq: ChemEquation, coefs: List<Int>): List<Pair<String, Pair<Int, Int>>> {
    val left = linkedMapOf<String, Int>()
    val right = linkedMapOf<String, Int>()
    eq.species.forEachIndexed { i, f ->
        val side = if (i < eq.reactants.size) left else right
        parseFormula(f)?.forEach { (el, n) -> side[el] = (side[el] ?: 0) + n * coefs.getOrElse(i) { 1 } }
    }
    return (left.keys + right.keys).distinct().map { it to ((left[it] ?: 0) to (right[it] ?: 0)) }
}

fun isBalanced(eq: ChemEquation, coefs: List<Int>): Boolean = elementBalance(eq, coefs).all { it.second.first == it.second.second }

fun isSolved(eq: ChemEquation, coefs: List<Int>): Boolean = isBalanced(eq, coefs) && coefs.reduce(::gcdOf) == 1

/** Najmanjši koeficienti (1–9), ki uredijo enačbo, ali null. */
fun solveEquation(eq: ChemEquation): List<Int>? {
    val n = eq.species.size
    val parsed = eq.species.map { parseFormula(it) ?: return null }
    val elements = parsed.flatMap { it.keys }.distinct()
    // Vsak element: koliko atomov prinese ena enota posamezne snovi (desna stran negativno).
    val rows = elements.map { el -> IntArray(n) { i -> (parsed[i][el] ?: 0) * if (i < eq.reactants.size) 1 else -1 } }
    val coefs = IntArray(n) { 1 }
    var best: List<Int>? = null
    var bestSum = Int.MAX_VALUE
    fun search(i: Int) {
        if (i == n) {
            if (rows.all { row -> row.indices.sumOf { row[it] * coefs[it] } == 0 } && coefs.reduce(::gcdOf) == 1 && coefs.sum() < bestSum) {
                best = coefs.toList()
                bestSum = coefs.sum()
            }
            return
        }
        for (c in 1..MAX_COEF) {
            coefs[i] = c
            search(i + 1)
        }
    }
    search(0)
    return best
}

private tailrec fun gcdOf(a: Int, b: Int): Int = if (b == 0) a else gcdOf(b, a % b)

const val MAX_COEF = 9
const val MAX_SPECIES = 5

/** Uporabi se, če naloga nima config.equations, da igra vedno deluje. */
internal val DEFAULT_EQUATIONS = listOf("H2 + O2 -> H2O", "N2 + H2 -> NH3", "CH4 + O2 -> CO2 + H2O")
    .mapNotNull { parseEquation(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun EquationPreview() {
    MaterialTheme {
        Surface {
            EquationGame(
                task = Task(id = "nar_reakcije_igra_t1", type = "game", game = "uravnotezi_enacbo"),
                onFinish = {},
            )
        }
    }
}
