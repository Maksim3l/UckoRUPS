package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import kotlin.random.Random

/**
 * Sestavi spojino (game id "sestavi_spojino") - kemija SŠ: Kemijske vezi.
 * Podana sta kation in anion (npr. Al³⁺ in SO₄²⁻). Igralec nastavi, koliko vsakega potrebuje,
 * da je spojina nevtralna; sproti vidi vsoto nabojev in formulo. Pravilno je samo najmanjše razmerje.
 * Najprej pridejo spojine z enoatomnimi ioni, nato tiste z večatomnimi.
 *
 * Vsebina (config v JSON lekcije):
 *   "pairs":   "Na:Cl|Al:O|Ca:OH|..."  kation : anion (oznake iz tabele IONS spodaj)
 *   "seconds": neobvezen čas igre v sekundah (privzeto 240)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IonicCompoundGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { orderCompounds(parseIonPairs(task.config).ifEmpty { DEFAULT_ION_PAIRS }) }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 240 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var cations by remember(task.id) { mutableIntStateOf(1) }
    var anions by remember(task.id) { mutableIntStateOf(1) }
    var guessedRight by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še sestavlja
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && guessedRight == null,
    ) { session.endNow() }

    if (session.isOver && guessedRight == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val pair = rounds[round.coerceAtMost(rounds.lastIndex)]
    val answered = guessedRight != null
    val total = cations * pair.cation.charge + anions * pair.anion.charge

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Sestavi spojino",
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
                task.prompt.ifBlank { "Koliko kationov in anionov potrebuješ, da je spojina nevtralna?" },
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
                "Spojina ${round + 1} od ${rounds.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IonBadge(pair.cation, CATION_COLOR, big = true)
                Text("  +  ", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                IonBadge(pair.anion, ANION_COLOR, big = true)
            }
            Spacer(Modifier.height(12.dp))

            // Vsi izbrani ioni kot žetoni, na sredini polja.
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(GameColors.Surface, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(cations) { IonBadge(pair.cation, CATION_COLOR) }
                    repeat(anions) { IonBadge(pair.anion, ANION_COLOR) }
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, if (total == 0) GameColors.Correct else Color(0xFFB0BEC5), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "$cations·(${signed(pair.cation.charge)}) + $anions·(${signed(pair.anion.charge)}) = ${signed(total)}",
                    fontWeight = FontWeight.Bold,
                )
                Text(compoundFormula(pair, cations, anions), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
            }
            Spacer(Modifier.height(8.dp))

            if (!answered) {
                IonCounter("Kationi ${pair.cation.display()}", cations) { cations = it }
                IonCounter("Anioni ${pair.anion.display()}", anions) { anions = it }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val ok = isCorrectCompound(pair, cations, anions)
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
                if (!right && total == 0) {
                    Text("Naboj je 0, a razmerje ni najmanjše – okrajšaj ga.", color = dark, fontWeight = FontWeight.Bold)
                }
                Text(explainCompound(pair), color = dark)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        guessedRight = null
                        cations = 1
                        anions = 1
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

@Composable
private fun IonBadge(ion: Ion, tint: Color, big: Boolean = false) {
    Text(
        ion.display(),
        fontSize = if (big) 30.sp else 24.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White,
        modifier = Modifier
            .background(tint, RoundedCornerShape(if (big) 14.dp else 10.dp))
            .padding(horizontal = if (big) 14.dp else 12.dp, vertical = if (big) 6.dp else 6.dp),
    )
}

@Composable
private fun IonCounter(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
        HoldCounterButton("−", "$label manj", enabled = value > 1) { onChange((value - 1).coerceAtLeast(1)) }
        Text(
            "$value",
            Modifier.width(44.dp),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        HoldCounterButton("+", "$label več", enabled = value < MAX_IONS) { onChange((value + 1).coerceAtMost(MAX_IONS)) }
    }
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

/** formula brez naboja (npr. "SO4"), naboj, ime v spojini (pridevnik za katione, samostalnik za anione). */
data class Ion(val code: String, val formula: String, val charge: Int, val name: String) {
    val polyatomic: Boolean get() = formula.count { it.isUpperCase() } > 1
    fun display(): String = subscriptDigits(formula) + chargeSuperscript(charge)
}

data class IonPair(val cation: Ion, val anion: Ion)

val IONS: Map<String, Ion> = listOf(
    Ion("Li", "Li", 1, "litijev"), Ion("Na", "Na", 1, "natrijev"), Ion("K", "K", 1, "kalijev"),
    Ion("NH4", "NH4", 1, "amonijev"), Ion("Mg", "Mg", 2, "magnezijev"), Ion("Ca", "Ca", 2, "kalcijev"),
    Ion("Ba", "Ba", 2, "barijev"), Ion("Cu", "Cu", 2, "bakrov(II)"), Ion("Fe2", "Fe", 2, "železov(II)"),
    Ion("Fe3", "Fe", 3, "železov(III)"), Ion("Al", "Al", 3, "aluminijev"),
    Ion("F", "F", -1, "fluorid"), Ion("Cl", "Cl", -1, "klorid"), Ion("Br", "Br", -1, "bromid"),
    Ion("I", "I", -1, "jodid"), Ion("O", "O", -2, "oksid"), Ion("S", "S", -2, "sulfid"),
    Ion("OH", "OH", -1, "hidroksid"), Ion("NO3", "NO3", -1, "nitrat"), Ion("SO4", "SO4", -2, "sulfat"),
    Ion("CO3", "CO3", -2, "karbonat"), Ion("PO4", "PO4", -3, "fosfat"),
).associateBy { it.code }

/** "Na:Cl|Al:SO4" -> pari. Neznane oznake in napačen vrstni red (anion:kation) se izpustijo. */
fun parseIonPairs(config: Map<String, String>): List<IonPair> =
    config["pairs"].orEmpty().split("|").mapNotNull { part ->
        val bits = part.split(":").map { it.trim() }
        if (bits.size != 2) return@mapNotNull null
        val cation = IONS[bits[0]] ?: return@mapNotNull null
        val anion = IONS[bits[1]] ?: return@mapNotNull null
        if (cation.charge <= 0 || anion.charge >= 0) null else IonPair(cation, anion)
    }

/** Najmanjše razmerje kationov in anionov, pri katerem je naboj 0 (npr. Al³⁺ + SO₄²⁻ -> 2 : 3). */
fun simplestRatio(pair: IonPair): Pair<Int, Int> {
    val c = pair.cation.charge
    val a = abs(pair.anion.charge)
    val g = gcd(c, a)
    return (a / g) to (c / g)
}

fun isCorrectCompound(pair: IonPair, cations: Int, anions: Int): Boolean = simplestRatio(pair) == (cations to anions)

/** Formula iz števila ionov; večatomne ione z indeksom > 1 da v oklepaj: Al₂(SO₄)₃. */
fun compoundFormula(pair: IonPair, cations: Int, anions: Int): String {
    fun part(ion: Ion, n: Int): String = when {
        n == 1 -> ion.formula
        ion.polyatomic -> "(${ion.formula})$n"
        else -> "${ion.formula}$n"
    }
    return subscriptDigits(part(pair.cation, cations) + part(pair.anion, anions))
}

fun compoundName(pair: IonPair): String = "${pair.cation.name} ${pair.anion.name}"

fun explainCompound(pair: IonPair): String {
    val (c, a) = simplestRatio(pair)
    val sum = c * pair.cation.charge
    return "${pair.cation.display()} in ${pair.anion.display()}: $c · (${signed(pair.cation.charge)}) = ${signed(sum)} " +
        "in $a · (${signed(pair.anion.charge)}) = ${signed(-sum)}. " +
        "Formula: ${compoundFormula(pair, c, a)} – ${compoundName(pair)}."
}

/** Najprej spojine z enoatomnimi ioni, nato z večatomnimi; znotraj skupine premešano. */
fun orderCompounds(pairs: List<IonPair>, random: Random = Random.Default): List<IonPair> {
    val (simple, poly) = pairs.partition { !it.cation.polyatomic && !it.anion.polyatomic }
    return simple.shuffled(random) + poly.shuffled(random)
}

private fun signed(n: Int): String = when {
    n > 0 -> "+$n"
    n < 0 -> "−${-n}"
    else -> "0"
}

private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

const val MAX_IONS = 6
private val CATION_COLOR = Color(0xFFE53935)
private val ANION_COLOR = Color(0xFF1E88E5)

/** Uporabi se, če naloga nima config.pairs, da igra vedno deluje. */
internal val DEFAULT_ION_PAIRS = parseIonPairs(mapOf("pairs" to "Na:Cl|Mg:Cl|Al:O|Ca:OH|Al:SO4"))

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun IonicCompoundPreview() {
    MaterialTheme {
        Surface {
            IonicCompoundGame(
                task = Task(id = "nar_vezi_igra_t1", type = "game", game = "sestavi_spojino"),
                onFinish = {},
            )
        }
    }
}
