package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modularno kolo (game id "modularno_kolo") - Diskretna matematika: računanje po modulu.
 *
 * Runda pokaže izraz, na primer 17 + 9 (mod 12), pod njim pa kolo z mesti od 0 do n-1.
 * Igralec tapne mesto, ki je pravi ostanek. Kolo je tu zato, da se vidi, da se števila ovijejo:
 * ura je modul 12, dnevi v tednu modul 7.
 *
 * Vsebina (config v JSON lekcije):
 *   "rounds":  "17+9:12|7*5:12|3-8:7|2^10:11"   izraz : modul
 *   "seconds": neobvezen čas igre v sekundah (privzeto 300)
 *
 * Operacije so +, -, * in ^ (potenca). Odgovor je vedno v 0 do n-1, tudi kadar je vmesni
 * rezultat negativen: 3 - 8 (mod 7) je 2, ne -5.
 */
@Composable
fun ModularGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) {
        parseModRounds(task.config).ifEmpty { DEFAULT_MOD_ROUNDS }.shuffled()
    }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 300 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    val current = rounds[round.coerceAtMost(rounds.lastIndex)]
    var picked by remember(task.id, round) { mutableStateOf<Int?>(null) }
    var checked by remember(task.id, round) { mutableStateOf(false) }

    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && !checked,
    ) { session.endNow() }

    if (session.isOver && !checked) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val expected = current.answer()
    val wasRight = checked && picked == expected

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Modularno kolo",
            session = session,
            color = color,
            secondsLeft = secondsLeft,
            onClose = { onFinish(session.result()) },
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Naloga ${round + 1} od ${rounds.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                task.prompt.ifBlank { "Tapni ostanek na kolesu." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(color.copy(alpha = 0.12f))
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(current.label(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            }
            Spacer(Modifier.height(20.dp))

            ModDial(
                count = current.modulus,
                picked = picked,
                correct = if (checked) expected else null,
                color = color,
                onPick = { if (!checked) picked = it },
            )

            if (checked) {
                Spacer(Modifier.height(16.dp))
                Text(
                    if (wasRight) "Pravilno." else "Pravilni ostanek je $expected.",
                    color = if (wasRight) GameColors.Correct else GameColors.Wrong,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    current.workingOut(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Button(
            onClick = {
                if (!checked) {
                    checked = true
                    if (picked == expected) session.onCorrect() else session.onWrong()
                } else if (round >= rounds.lastIndex) {
                    onFinish(session.result())
                } else {
                    round++
                }
            },
            enabled = checked || picked != null,
            colors = ButtonDefaults.buttonColors(containerColor = color),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .height(52.dp),
        ) {
            Text(if (!checked) "Preveri" else if (round >= rounds.lastIndex) "Končaj" else "Naprej")
        }
    }
}

/** Kolo z mesti 0 do count-1; 0 je na vrhu, naprej pa v smeri urinega kazalca. */
@Composable
private fun ModDial(
    count: Int,
    picked: Int?,
    correct: Int?,
    color: Color,
    onPick: (Int) -> Unit,
) {
    val box = DIAL_BOX_DP
    Box(Modifier.size(box.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = color.copy(alpha = 0.5f),
                radius = size.minDimension / 2 * DIAL_RADIUS_SHARE,
                style = Stroke(width = 2f),
            )
        }
        (0 until count).forEach { index ->
            val point = dialPoint(index, count, DIAL_RADIUS_SHARE * box / 2)
            val isPicked = picked == index
            val isCorrect = correct == index
            // Obroba nedotaknjenega mesta je zadrzana, stevka pa polna: pri 0.55 se je v temnem
            // nacinu stopila z ozadjem in kolo je bilo komaj vidno.
            val tone = when {
                isCorrect -> GameColors.Correct
                isPicked && correct != null -> GameColors.Wrong
                isPicked -> color
                else -> color.copy(alpha = 0.6f)
            }
            val label = when {
                isCorrect -> GameColors.Correct
                isPicked && correct != null -> GameColors.Wrong
                else -> color
            }
            Box(
                Modifier
                    .offset(x = point.first.dp, y = point.second.dp)
                    .size(DIAL_SPOT_DP.dp)
                    .clip(CircleShape)
                    .background(if (isPicked || isCorrect) tone.copy(alpha = 0.25f) else Color.Transparent)
                    .border(if (isPicked || isCorrect) 2.dp else 1.dp, tone, CircleShape)
                    .clickable(enabled = correct == null) { onPick(index) }
                    .semantics { contentDescription = "Ostanek $index" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    index.toString(),
                    fontSize = if (count > 16) 11.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = label,
                )
            }
        }
    }
}

/* ---------------------------------------------------------------------------------------------
 * Logika: modul, potenciranje in razbor rund. Brez Compose, da se da testirati.
 * ------------------------------------------------------------------------------------------- */

/** Velikost kolesa v dp in delež polmera, da gredo mesta znotraj okvira. */
const val DIAL_BOX_DP = 280f
const val DIAL_RADIUS_SHARE = 0.80f
const val DIAL_SPOT_DP = 38f

/** Največji modul, ki ga kolo še pokaže berljivo. */
const val MAX_MODULUS = 24

/** Največji eksponent; nad tem naloga ni več računanje na pamet. */
const val MAX_EXPONENT = 64L

/** Operacije, ki jih igra pozna. */
val MOD_OPERATORS = listOf('+', '-', '*', '^')

/** Ena runda: levi operand, operacija, desni operand in modul. */
data class ModRound(val left: Long, val op: Char, val right: Long, val modulus: Int)

/** Izraz, kot se pokaže igralcu. */
fun ModRound.label(): String = "$left $op $right  (mod $modulus)"

/** Kratka razlaga po odgovoru: vmesni rezultat in njegov ostanek. */
fun ModRound.workingOut(): String = when (op) {
    '^' -> "$left^$right po modulu $modulus da ${answer()}"
    else -> "$left $op $right = ${plainValue()}, ostanek pri deljenju z $modulus je ${answer()}"
}

/** Vrednost pred modulom; pri potenci je lahko ogromna, zato je tam ne kažemo. */
fun ModRound.plainValue(): Long = when (op) {
    '+' -> left + right
    '-' -> left - right
    '*' -> left * right
    else -> 0L
}

/**
 * Ostanek v 0 do modulus-1, tudi pri negativnem vmesnem rezultatu:
 * 3 - 8 (mod 7) je 2, ker je -5 + 7 = 2.
 */
fun ModRound.answer(): Int = when (op) {
    '^' -> modPow(left, right, modulus)
    else -> Math.floorMod(plainValue(), modulus.toLong()).toInt()
}

/** Potenciranje po modulu s kvadriranjem, da vmes nič ne preteče. */
fun modPow(base: Long, exponent: Long, modulus: Int): Int {
    if (modulus <= 0) return 0
    if (modulus == 1) return 0
    var result = 1L
    var b = Math.floorMod(base, modulus.toLong())
    var e = exponent
    while (e > 0) {
        if (e and 1L == 1L) result = result * b % modulus
        b = b * b % modulus
        e = e shr 1
    }
    return result.toInt()
}

/**
 * Runde iz configa. Runda z neznano operacijo, modulom izven 2 do [MAX_MODULUS] ali
 * previsokim eksponentom se izpusti; ContentValidationTest jo ujame prej.
 */
fun parseModRounds(config: Map<String, String>): List<ModRound> =
    config["rounds"].orEmpty()
        .split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { parseModRound(it) }

/** Ena runda iz zapisa "17+9:12"; null, kadar zapis ni veljaven. */
fun parseModRound(text: String): ModRound? {
    val bits = text.split(":").map { it.trim() }
    if (bits.size != 2) return null
    val modulus = bits[1].toIntOrNull() ?: return null
    if (modulus < 2 || modulus > MAX_MODULUS) return null

    val expression = bits[0].replace(" ", "")
    // Operator iščemo šele za prvim znakom, da se minus na začetku bere kot predznak.
    val at = (1 until expression.length).firstOrNull { expression[it] in MOD_OPERATORS } ?: return null
    val op = expression[at]
    val left = expression.substring(0, at).toLongOrNull() ?: return null
    val right = expression.substring(at + 1).toLongOrNull() ?: return null

    if (left !in -9999..9999 || right !in -9999..9999) return null
    if (op == '^' && (right < 0 || right > MAX_EXPONENT)) return null
    return ModRound(left = left, op = op, right = right, modulus = modulus)
}

/** Točka mesta na kolesu, kot odmik od središča v dp. Mesto 0 je na vrhu. */
fun dialPoint(index: Int, count: Int, radius: Float): Pair<Float, Float> {
    if (count <= 0) return 0f to 0f
    val angle = -Math.PI / 2 + 2 * Math.PI * index / count
    return (radius * cos(angle)).toFloat() to (radius * sin(angle)).toFloat()
}

/** Rezerva, kadar lekcija ne pove rund: ura, teden in nekaj potenc. */
val DEFAULT_MOD_ROUNDS: List<ModRound> = listOf(
    ModRound(17, '+', 9, 12),
    ModRound(3, '-', 8, 7),
    ModRound(7, '*', 5, 12),
    ModRound(2, '^', 10, 11),
    ModRound(25, '+', 25, 24),
    ModRound(100, '*', 3, 7),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun ModularGamePreview() {
    MaterialTheme {
        Surface(Modifier.fillMaxWidth()) {
            ModularGame(
                task = Task(
                    id = "dis_modul_igra_t1",
                    type = "game",
                    game = "modularno_kolo",
                    prompt = "Tapni ostanek na kolesu.",
                    config = mapOf("rounds" to "17+9:12|3-8:7|2^10:11"),
                ),
                onFinish = {},
            )
        }
    }
}
