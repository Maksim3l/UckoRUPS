package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task

/**
 * Izračunaj krog (game id "izracunaj_krog") - Elektrotehnika: Ohmov zakon, vezave uporov in moč.
 *
 * Vsaka runda nariše električni krog z enim do tremi upori, vezanimi zaporedno ali vzporedno.
 * Igralec izračuna iskano količino in jo vtipka; po preverjanju se pokaže pot do rezultata.
 *
 * Vsebina (config v JSON lekcije):
 *   "rounds":  "Z:4,6:20V:I|V:10,15:-:R"   vezava : upori v ohmih : vir : iskana količina
 *              vezava Z (zaporedna) ali V (vzporedna); vir je napetost (20V), tok (2A) ali - (ni dan);
 *              iščemo R (skupni upor), I (tok), U (napetost) ali P (moč)
 *   "seconds": neobvezen čas igre v sekundah (privzeto 300)
 *
 * Vsi rezultati so cela števila, da igra preverja razumevanje vezja in ne zaokroževanja.
 */
@Composable
fun CircuitGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { parseCircuitRounds(task.config).ifEmpty { DEFAULT_CIRCUIT_ROUNDS } }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 300 }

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
    val right = typed.toIntOrNull() == expected

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Izračunaj krog",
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
                task.prompt.ifBlank { "Izračunaj iskano količino v krogu." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            CircuitDiagram(current, color)
            Spacer(Modifier.height(12.dp))
            Text(current.find.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${current.find.symbol} = ${typed.ifEmpty { "?" }} ${current.find.unit}",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    !checked -> color
                    right -> GameColors.Correct
                    else -> GameColors.Wrong
                },
            )
            Spacer(Modifier.height(12.dp))

            if (checked) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                ) {
                    Text(
                        if (right) "Pravilno" else "Pravilno je $expected ${current.find.unit}",
                        color = if (right) GameColors.Correct else GameColors.Wrong,
                        fontWeight = FontWeight.Bold,
                    )
                    current.solution().forEach {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            } else {
                DigitPad(
                    digits = "1234567890",
                    color = color,
                    onDigit = { if (typed.length < MAX_ANSWER.toString().length) typed += it },
                    onBackspace = { typed = typed.dropLast(1) },
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Button(
            onClick = {
                if (!checked) {
                    checked = true
                    if (right) session.onCorrect() else session.onWrong()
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

/** Shema kroga: vir na levi, upori (pravokotniki z vrednostjo) na zgornji žici ali v vzporednih vejah. */
@Composable
private fun CircuitDiagram(round: CircuitRound, color: Color) {
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(paper)
            .semantics { contentDescription = round.describe() },
    ) {
        val wire = 2.dp.toPx()
        val left = 48.dp.toPx()
        val right = size.width - 40.dp.toPx()
        val top = 52.dp.toPx()
        val bottom = size.height - 28.dp.toPx()
        val middle = (top + bottom) / 2
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(ink, Offset(x1, y1), Offset(x2, y2), strokeWidth = wire)

        // Vir: daljša črta je pozitivni pol. Brez vira sta tam odprti sponki.
        val gap = 6.dp.toPx()
        line(left, top, left, middle - gap)
        line(left, middle + gap, left, bottom)
        if (round.hasSource) {
            line(left - 16.dp.toPx(), middle - gap, left + 16.dp.toPx(), middle - gap)
            line(left - 8.dp.toPx(), middle + gap, left + 8.dp.toPx(), middle + gap)
        } else {
            drawCircle(ink, 4.dp.toPx(), Offset(left, middle - gap))
            drawCircle(ink, 4.dp.toPx(), Offset(left, middle + gap))
        }
        round.voltageLabel()?.let { label(measurer, it, Offset(left + 48.dp.toPx(), middle), color) }

        line(left, top, right, top)
        line(left, bottom, right, bottom)
        when (round.layout) {
            CircuitLayout.SERIES -> {
                line(right, top, right, bottom)
                round.resistors.forEachIndexed { i, ohms ->
                    val x = left + (right - left) * (i + 1) / (round.resistors.size + 1)
                    resistor(measurer, ohms, Offset(x, top), ink, paper)
                }
            }
            CircuitLayout.PARALLEL -> {
                val first = left + (right - left) * 0.45f
                val step = if (round.resistors.size > 1) (right - first) / (round.resistors.size - 1) else 0f
                round.resistors.forEachIndexed { i, ohms ->
                    val x = first + step * i
                    line(x, top, x, bottom)
                    resistor(measurer, ohms, Offset(x, middle), ink, paper)
                }
            }
        }
        // Smer toka: puščica na zgornji žici tik za virom, napis nad njo.
        round.currentLabel()?.let {
            val x = left + 14.dp.toPx()
            val arrow = 5.dp.toPx()
            drawLine(color, Offset(x - arrow, top - arrow), Offset(x, top), strokeWidth = wire)
            drawLine(color, Offset(x - arrow, top + arrow), Offset(x, top), strokeWidth = wire)
            label(measurer, it, Offset(left + 10.dp.toPx(), top - 28.dp.toPx()), color)
        }
    }
}

private fun DrawScope.resistor(measurer: TextMeasurer, ohms: Int, center: Offset, ink: Color, paper: Color) {
    val box = Size(58.dp.toPx(), 30.dp.toPx())
    val corner = Offset(center.x - box.width / 2, center.y - box.height / 2)
    val radius = CornerRadius(3.dp.toPx())
    drawRoundRect(paper, corner, box, radius)
    drawRoundRect(ink, corner, box, radius, style = Stroke(2.dp.toPx()))
    label(measurer, "$ohms Ω", center, ink)
}

private fun DrawScope.label(measurer: TextMeasurer, text: String, center: Offset, color: Color) {
    val layout = measurer.measure(text, TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/* ---------------------------------------------------------------------------------------------
 * Logika: vezave, količine in razbor rund. Brez Compose, da se da testirati.
 * ------------------------------------------------------------------------------------------- */

enum class CircuitLayout(val code: String, val label: String) {
    SERIES("Z", "zaporedno"),
    PARALLEL("V", "vzporedno"),
}

/** Količina, ki jo runda išče. */
enum class Quantity(val symbol: String, val unit: String, val question: String) {
    RESISTANCE("R", "Ω", "Kolikšen je skupni upor?"),
    CURRENT("I", "A", "Kolikšen tok teče iz vira?"),
    VOLTAGE("U", "V", "Kolikšna je napetost vira?"),
    POWER("P", "W", "Kolikšna je moč v krogu?"),
}

const val MAX_RESISTORS = 3
const val MAX_OHMS = 999

/** Največji odgovor, ki ga runda sme imeti (štiri števke na tipkovnici). */
const val MAX_ANSWER = 9999

/** En krog. Podana je največ ena od količin [volts] in [amps]; [find] je iskana. */
data class CircuitRound(
    val layout: CircuitLayout,
    val resistors: List<Int>,
    val volts: Int? = null,
    val amps: Int? = null,
    val find: Quantity,
) {
    val hasSource: Boolean get() = volts != null || amps != null
}

/** Skupni upor; null, kadar pri vzporedni vezavi ni celo število. */
fun CircuitRound.totalResistance(): Int? = when (layout) {
    CircuitLayout.SERIES -> resistors.sum()
    CircuitLayout.PARALLEL -> {
        // 1/R = 1/R1 + 1/R2 + ..., na skupnem imenovalcu, da računamo s celimi števili.
        val product = resistors.fold(1L) { acc, r -> acc * r }
        val sum = resistors.sumOf { product / it }
        if (product % sum == 0L) (product / sum).toInt() else null
    }
}

/** Pravilni odgovor; null, kadar podatkov ni dovolj ali rezultat ni celo število od 1 do [MAX_ANSWER]. */
fun CircuitRound.answer(): Int? {
    val r = totalResistance()?.toLong() ?: return null
    val u = volts?.toLong()
    val i = amps?.toLong()
    val value = when (find) {
        Quantity.RESISTANCE -> r
        Quantity.CURRENT -> u?.wholeDiv(r)
        Quantity.VOLTAGE -> i?.let { it * r }
        Quantity.POWER -> if (u != null) (u * u).wholeDiv(r) else i?.let { it * it * r }
    }
    return value?.takeIf { it in 1..MAX_ANSWER }?.toInt()
}

private fun Long.wholeDiv(other: Long): Long? = if (this % other == 0L) this / other else null

/** Pot do rezultata, vrstica za vrstico: najprej skupni upor, nato iskana količina. */
fun CircuitRound.solution(): List<String> {
    val r = totalResistance() ?: return emptyList()
    val result = answer() ?: return emptyList()
    val total = when {
        resistors.size == 1 -> null
        layout == CircuitLayout.SERIES -> "R = ${resistors.joinToString(" + ")} = $r Ω"
        resistors.size == 2 -> resistors.let { (a, b) -> "R = ($a · $b) : ($a + $b) = $r Ω" }
        else -> "1/R = ${resistors.joinToString(" + ") { "1/$it" }}, zato R = $r Ω"
    }
    val last = when (find) {
        Quantity.RESISTANCE -> null
        Quantity.CURRENT -> "I = U : R = $volts : $r = $result A"
        Quantity.VOLTAGE -> "U = R · I = $r · $amps = $result V"
        Quantity.POWER ->
            if (volts != null) "P = U² : R = $volts² : $r = $result W" else "P = I² · R = $amps² · $r = $result W"
    }
    return listOfNotNull(total, last)
}

/** Napis ob viru: dana napetost ali "U = ?", kadar jo iščemo. */
fun CircuitRound.voltageLabel(): String? = when {
    volts != null -> "$volts V"
    find == Quantity.VOLTAGE -> "U = ?"
    else -> null
}

/** Napis ob puščici toka: dani tok ali "I = ?", kadar ga iščemo. */
fun CircuitRound.currentLabel(): String? = when {
    amps != null -> "$amps A"
    find == Quantity.CURRENT -> "I = ?"
    else -> null
}

/** Opis sheme za bralnik zaslona. */
fun CircuitRound.describe(): String {
    val values = resistors.joinToString(", ") { "$it Ω" }
    val parts = if (resistors.size == 1) "Krog z uporom $values" else "Krog z upori $values, vezanimi ${layout.label}"
    val given = volts?.let { ", napetost vira $it V" } ?: amps?.let { ", tok $it A" }.orEmpty()
    return parts + given
}

/**
 * Ena runda, npr. "Z:4,6:20V:I". Null, kadar zapis ni veljaven, podatkov ni dovolj, rezultat ni celo
 * število ali naloga sprašuje po skupnem uporu enega samega upora.
 */
fun parseCircuitRound(text: String): CircuitRound? {
    val bits = text.split(":").map { it.trim() }
    if (bits.size != 4) return null
    val layout = CircuitLayout.entries.firstOrNull { it.code == bits[0].uppercase() } ?: return null
    val resistors = bits[1].split(",").map { it.trim().toIntOrNull()?.takeIf { r -> r in 1..MAX_OHMS } ?: return null }
    if (resistors.size > MAX_RESISTORS) return null
    if (layout == CircuitLayout.PARALLEL && resistors.size < 2) return null
    val find = Quantity.entries.firstOrNull { it.symbol == bits[3].uppercase() } ?: return null
    if (find == Quantity.RESISTANCE && resistors.size < 2) return null

    val source = bits[2].uppercase()
    val amount = source.dropLast(1).toIntOrNull()?.takeIf { it > 0 }
    val round = when {
        source == "-" -> CircuitRound(layout, resistors, find = find)
        amount == null -> return null
        source.endsWith("V") -> CircuitRound(layout, resistors, volts = amount, find = find)
        source.endsWith("A") -> CircuitRound(layout, resistors, amps = amount, find = find)
        else -> return null
    }
    return round.takeIf { it.answer() != null }
}

/** Runde iz configa; neveljavne se izpustijo, ContentValidationTest jih ujame prej. */
fun parseCircuitRounds(config: Map<String, String>): List<CircuitRound> =
    config["rounds"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseCircuitRound(it) }

/** Rezerva, kadar lekcija ne pove rund: vse štiri količine in obe vezavi. */
val DEFAULT_CIRCUIT_ROUNDS: List<CircuitRound> = listOf(
    CircuitRound(CircuitLayout.SERIES, listOf(5), volts = 10, find = Quantity.CURRENT),
    CircuitRound(CircuitLayout.SERIES, listOf(4, 6), find = Quantity.RESISTANCE),
    CircuitRound(CircuitLayout.PARALLEL, listOf(6, 3), find = Quantity.RESISTANCE),
    CircuitRound(CircuitLayout.PARALLEL, listOf(10, 15), amps = 2, find = Quantity.VOLTAGE),
    CircuitRound(CircuitLayout.SERIES, listOf(2, 8), volts = 20, find = Quantity.POWER),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun CircuitGamePreview() {
    MaterialTheme {
        Surface(Modifier.fillMaxWidth()) {
            CircuitGame(
                task = Task(
                    id = "elektro_vezave_uporov_02_t5",
                    type = "game",
                    game = "izracunaj_krog",
                    config = mapOf("rounds" to "V:10,15:12V:I|Z:4,6:20V:I|V:6,3:-:R"),
                ),
                onFinish = {},
            )
        }
    }
}
