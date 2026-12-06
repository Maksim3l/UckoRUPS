package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Pretvori enote (game id "pretvori_enote") - fizika SŠ: Gibanje.
 * Pokaže se količina (npr. 72 km/h) in ciljna enota (m/s). Igralec izbere pravilno vrednost
 * izmed štirih; napačne ponudbe so tipične napake (obratni faktor, ×10, ÷10). Ura teče ves čas.
 *
 * Vsebina (config v JSON lekcije):
 *   "conversions": "72 km/h -> m/s|2,5 kg -> g|..."  vrednost enota -> ciljna enota (iz tabele UNITS)
 *   "seconds":     neobvezen čas igre v sekundah (privzeto 120)
 */
@Composable
fun UnitConverterGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { parseConversions(task.config).ifEmpty { DEFAULT_CONVERSIONS }.shuffled() }
    val options = remember(task.id) { rounds.map { it.options().shuffled() } }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(20, 900) ?: 120 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var picked by remember(task.id) { mutableStateOf<String?>(null) } // null = še izbira
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && picked == null,
    ) { session.endNow() }

    if (session.isOver && picked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val i = round.coerceAtMost(rounds.lastIndex)
    val conv = rounds[i]
    val correct = conv.answerText()
    val answered = picked != null

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Pretvori enote",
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
                task.prompt.ifBlank { "Izberi pravilno pretvorjeno vrednost." },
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
                "Naloga ${round + 1} od ${rounds.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "${formatDecimal(conv.value)} ${conv.from.symbol}",
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text("= ? ${conv.to.symbol}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(Modifier.height(32.dp))

            options[i].forEach { option ->
                val bg = when {
                    !answered -> color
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
                    enabled = !answered,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(vertical = 5.dp),
                ) { Text("$option ${conv.to.symbol}", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }
        }

        val choice = picked
        if (choice != null) {
            val right = choice == correct
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(if (right) "Pravilno!" else "Ne čisto.", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(conv.explain(), color = dark)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        picked = null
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

// ---------- Logika (brez Compose, da se jo da testirati) ----------

/** Enota: simbol, količina (da ne pretvarjamo kg v m) in faktor do osnovne enote SI. */
data class PhysUnit(val symbol: String, val quantity: String, val toSi: Double)

val UNITS: Map<String, PhysUnit> = listOf(
    PhysUnit("m/s", "hitrost", 1.0), PhysUnit("km/h", "hitrost", 1 / 3.6),
    PhysUnit("m", "dolžina", 1.0), PhysUnit("km", "dolžina", 1000.0), PhysUnit("dm", "dolžina", 0.1),
    PhysUnit("cm", "dolžina", 0.01), PhysUnit("mm", "dolžina", 0.001),
    PhysUnit("s", "čas", 1.0), PhysUnit("min", "čas", 60.0), PhysUnit("h", "čas", 3600.0),
    PhysUnit("kg", "masa", 1.0), PhysUnit("g", "masa", 0.001), PhysUnit("t", "masa", 1000.0),
    PhysUnit("N", "sila", 1.0), PhysUnit("kN", "sila", 1000.0),
    PhysUnit("Pa", "tlak", 1.0), PhysUnit("kPa", "tlak", 1000.0), PhysUnit("bar", "tlak", 100_000.0),
    PhysUnit("m³", "prostornina", 1.0), PhysUnit("dm³", "prostornina", 0.001), PhysUnit("L", "prostornina", 0.001),
    PhysUnit("cm³", "prostornina", 1e-6),
    PhysUnit("kg/m³", "gostota", 1.0), PhysUnit("g/cm³", "gostota", 1000.0),
    PhysUnit("J", "energija", 1.0), PhysUnit("kJ", "energija", 1000.0),
    PhysUnit("W", "moč", 1.0), PhysUnit("kW", "moč", 1000.0),
).associateBy { it.symbol }

data class Conversion(val value: Double, val from: PhysUnit, val to: PhysUnit) {
    val factor: Double get() = from.toSi / to.toSi
    val answer: Double get() = value * factor

    fun answerText(): String = formatDecimal(answer)

    /** Pravilna vrednost in tri tipične napake (obratni faktor, desetkrat preveč, desetkrat premalo). */
    fun options(): List<String> {
        val correct = answerText()
        val wrong = listOf(value / factor, answer * 10, answer / 10, answer * 100, answer / 100, answer * 2)
            .map { formatDecimal(it) }
            .filter { it != correct }
            .distinct()
            .take(3)
        return listOf(correct) + wrong
    }

    fun explain(): String {
        val f = factor
        val step = if (f >= 1) "pomnožimo z ${formatDecimal(f)}" else "delimo z ${formatDecimal(1 / f)}"
        return "1 ${from.symbol} = ${formatDecimal(f)} ${to.symbol}, zato $step: " +
            "${formatDecimal(value)} ${from.symbol} = ${answerText()} ${to.symbol}."
    }
}

/** "72 km/h -> m/s" -> pretvorba; vrne null pri neznani enoti ali različnih količinah. */
fun parseConversion(text: String): Conversion? {
    val sides = text.split("->", "→").map { it.trim() }
    if (sides.size != 2) return null
    val left = sides[0].split(" ", limit = 2).map { it.trim() }
    if (left.size != 2) return null
    val value = left[0].replace(',', '.').toDoubleOrNull() ?: return null
    val from = UNITS[left[1]] ?: return null
    val to = UNITS[sides[1]] ?: return null
    if (from.quantity != to.quantity || from == to || value <= 0) return null
    return Conversion(value, from, to)
}

fun parseConversions(config: Map<String, String>): List<Conversion> =
    config["conversions"].orEmpty().split("|").mapNotNull { parseConversion(it) }

/** Do 4 zanesljive števke, decimalna vejica, brez odvečnih ničel: 20, 2,5, 0,0025, 3 600 000 → "3600000". */
fun formatDecimal(x: Double): String {
    if (x == 0.0) return "0"
    val digits = (3 - floor(log10(abs(x))).toInt()).coerceAtLeast(0).coerceAtMost(8)
    val scale = 10.0.pow(digits)
    val rounded = (x * scale).roundToLong() / scale
    val text = if (rounded == rounded.roundToLong().toDouble()) rounded.roundToLong().toString()
    else "%.${digits}f".format(java.util.Locale.ROOT, rounded).trimEnd('0').trimEnd('.')
    return text.replace('.', ',')
}

internal val DEFAULT_CONVERSIONS = listOf("72 km/h -> m/s", "2,5 kg -> g", "1500 m -> km", "2 h -> min")
    .mapNotNull { parseConversion(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun UnitConverterPreview() {
    MaterialTheme {
        Surface {
            UnitConverterGame(task = Task(id = "fiz_gibanje_igra_t1", type = "game", game = "pretvori_enote"), onFinish = {})
        }
    }
}
