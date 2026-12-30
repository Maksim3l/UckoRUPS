package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task

/**
 * Pretvori osnove (game id "pretvori_osnove") - Bitna matematika: zapis števil.
 *
 * Vsaka runda pokaže število v eni osnovi in zahteva isto število v drugi. Igralec ga sestavi
 * s tipkovnico, na kateri so prižgane samo števke ciljne osnove, tako da v šestnajstiškem lahko
 * vtipka A do F, v dvojiškem pa res samo 0 in 1.
 *
 * Vsebina (config v JSON lekcije):
 *   "rounds":  "1011:2:10|255:10:16|FF:16:2"   vrednost : iz osnove : v osnovo
 *   "seconds": neobvezen čas igre v sekundah (privzeto 240)
 *
 * Dovoljene osnove so 2, 8, 10 in 16, torej tiste, ki se pojavijo pri predmetu.
 */
@Composable
fun BaseConvertGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) {
        parseBaseRounds(task.config).ifEmpty { DEFAULT_BASE_ROUNDS }.shuffled()
    }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 240 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    val current = rounds[round.coerceAtMost(rounds.lastIndex)]
    var typed by remember(task.id, round) { mutableStateOf("") }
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
    val wasRight = checked && typed.equals(expected, ignoreCase = true)

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Pretvori osnove",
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
                task.prompt.ifBlank { "Zapiši isto število v drugi osnovi." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))

            // Dano število in iskano: 1011 (2) = ? (16)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(color.copy(alpha = 0.12f))
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(baseLabel(current.from), style = MaterialTheme.typography.labelMedium, color = color)
                Text(current.value.uppercase(), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = color)
                Spacer(Modifier.height(10.dp))
                Text("↓", fontSize = 20.sp, color = color.copy(alpha = 0.7f))
                Spacer(Modifier.height(10.dp))
                Text(baseLabel(current.to), style = MaterialTheme.typography.labelMedium, color = color)
                Text(
                    typed.ifEmpty { "?" },
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        !checked -> MaterialTheme.colorScheme.onSurface
                        wasRight -> GameColors.Correct
                        else -> GameColors.Wrong
                    },
                )
            }

            if (checked && !wasRight) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Pravilno: $expected",
                    color = GameColors.Correct,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
            Spacer(Modifier.height(16.dp))

            if (!checked) {
                DigitPad(
                    digits = digitsOfBase(current.to),
                    color = color,
                    onDigit = { if (typed.length < 16) typed += it },
                    onBackspace = { typed = typed.dropLast(1) },
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Button(
            onClick = {
                if (!checked) {
                    checked = true
                    if (typed.equals(expected, ignoreCase = true)) session.onCorrect() else session.onWrong()
                } else if (round >= rounds.lastIndex) {
                    onFinish(session.result())
                } else {
                    round++
                }
            },
            enabled = checked || typed.isNotEmpty(),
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

/** Tipkovnica z danimi števkami in brisalko; uporablja jo tudi igra Izračunaj krog. */
@Composable
internal fun DigitPad(digits: String, color: Color, onDigit: (Char) -> Unit, onBackspace: () -> Unit) {
    val keys = digits.toList()
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keys.chunked(4).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { digit ->
                    DigitKey(digit.toString(), color, Modifier.weight(1f)) { onDigit(digit) }
                }
                // Zadnjo vrstico dopolni s praznimi mesti, da tipke ostanejo enako široke.
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        DigitKey("⌫", color, Modifier.fillMaxWidth(), onClick = onBackspace)
    }
}

@Composable
private fun DigitKey(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .aspectRatio(if (label == "⌫") 6f else 1.6f)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (label == "⌫") "Briši" else "Števka $label" },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

/* ---------------------------------------------------------------------------------------------
 * Logika: osnove, pretvorba in razbor rund. Brez Compose, da se da testirati.
 * ------------------------------------------------------------------------------------------- */

/** Osnove, ki jih igra sprejme. */
val BASES = listOf(2, 8, 10, 16)

private const val ALL_DIGITS = "0123456789ABCDEF"

/** Števke, ki v tej osnovi obstajajo: dvojiška 01, šestnajstiška 0 do F. */
fun digitsOfBase(base: Int): String = ALL_DIGITS.take(base)

/** Ime osnove, kot se pokaže nad številom. */
fun baseLabel(base: Int): String = when (base) {
    2 -> "dvojiško (2)"
    8 -> "osmiško (8)"
    10 -> "desetiško (10)"
    16 -> "šestnajstiško (16)"
    else -> "osnova $base"
}

/** Vrednost zapisa v dani osnovi; null, kadar zapis vsebuje števko, ki je v tej osnovi ni. */
fun valueInBase(text: String, base: Int): Long? {
    val clean = text.trim().uppercase()
    if (clean.isEmpty() || base !in BASES) return null
    val allowed = digitsOfBase(base)
    var total = 0L
    for (c in clean) {
        val digit = allowed.indexOf(c)
        if (digit < 0) return null
        total = total * base + digit
        if (total > MAX_VALUE) return null
    }
    return total
}

/** Zapis vrednosti v dani osnovi, z velikimi črkami. */
fun toBase(value: Long, base: Int): String {
    if (base !in BASES) return ""
    if (value == 0L) return "0"
    val out = StringBuilder()
    var left = value
    while (left > 0) {
        out.append(ALL_DIGITS[(left % base).toInt()])
        left /= base
    }
    return out.reverse().toString()
}

/** Največja vrednost, ki jo runda sme imeti: nad tem postane naloga tipkanje, ne računanje. */
const val MAX_VALUE = 65535L

/** Ena runda: dano število, njegova osnova in iskana osnova. */
data class BaseRound(val value: String, val from: Int, val to: Int)

/** Pravilni odgovor te runde. */
fun BaseRound.answer(): String = valueInBase(value, from)?.let { toBase(it, to) }.orEmpty()

/**
 * Runde iz configa. Runda, ki ima neznano osnovo, isto osnovo na obeh straneh ali zapis,
 * ki v svoji osnovi ni veljaven, se izpusti; ContentValidationTest jo ujame prej.
 */
fun parseBaseRounds(config: Map<String, String>): List<BaseRound> =
    config["rounds"].orEmpty()
        .split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { part ->
            val bits = part.split(":").map { it.trim() }
            if (bits.size != 3) return@mapNotNull null
            val from = bits[1].toIntOrNull() ?: return@mapNotNull null
            val to = bits[2].toIntOrNull() ?: return@mapNotNull null
            if (from !in BASES || to !in BASES || from == to) return@mapNotNull null
            if (valueInBase(bits[0], from) == null) return@mapNotNull null
            BaseRound(value = bits[0].uppercase(), from = from, to = to)
        }

/** Rezerva, kadar lekcija ne pove rund: pretvorbe, ki pokrijejo vse štiri osnove. */
val DEFAULT_BASE_ROUNDS: List<BaseRound> = listOf(
    BaseRound("1011", 2, 10),
    BaseRound("13", 10, 2),
    BaseRound("255", 10, 16),
    BaseRound("FF", 16, 2),
    BaseRound("64", 8, 10),
    BaseRound("1010", 2, 16),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BaseConvertGamePreview() {
    MaterialTheme {
        Surface(Modifier.fillMaxWidth()) {
            BaseConvertGame(
                task = Task(
                    id = "bit_zapis_stevil_igra_t1",
                    type = "game",
                    game = "pretvori_osnove",
                    prompt = "Zapiši isto število v drugi osnovi.",
                    config = mapOf("rounds" to "1011:2:10|255:10:16|FF:16:2"),
                ),
                onFinish = {},
            )
        }
    }
}
