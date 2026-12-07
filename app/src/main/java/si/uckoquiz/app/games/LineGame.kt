package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.math.abs

/**
 * Nastavi premico (game id "nastavi_premico") - matematika SŠ: Linearna funkcija.
 * V koordinatnem sistemu je narisan graf linearne funkcije (črtkano). Igralec z gumbi nastavi
 * smerni koeficient k in začetno vrednost n, da se njegova premica y = kx + n pokrije z narisano,
 * nato pritisne PREVERI. Tako vadi branje k (za koliko gre y gor, ko gre x za 1 desno) in n z grafa.
 *
 * Vsebina (config v JSON lekcije):
 *   "lines":   "2;1|-1/2;3|0;-2|..."  k;n  (k iz seznama SLOPES, n celo število od −5 do 5)
 *   "seconds": neobvezen čas igre v sekundah (privzeto 240)
 */
@Composable
fun LineGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val targets = remember(task.id) { orderLineTargets(parseLineTargets(task.config).ifEmpty { DEFAULT_LINE_TARGETS }) }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(20, 900) ?: 240 }

    val session = rememberGameSession(total = targets.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var checked by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še nastavlja
    val target = targets[round.coerceAtMost(targets.lastIndex)]
    val start = remember(task.id, round) { startGuess(target) }
    var kIndex by remember(task.id, round) { mutableIntStateOf(SLOPES.indexOf(start.k)) }
    var n by remember(task.id, round) { mutableIntStateOf(start.n) }
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && checked == null,
    ) { session.endNow() }

    if (session.isOver && checked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val guess = LineTarget(SLOPES[kIndex], n)
    val answered = checked != null

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Nastavi premico",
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
                task.prompt.ifBlank { "Nastavi k in n, da se tvoja premica pokrije s črtkano." },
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
                "Graf ${round + 1} od ${targets.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            LinePlot(
                target = target,
                guess = guess,
                color = color,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(1f),
            )
            Spacer(Modifier.height(8.dp))
            Text(guess.equation(), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Spacer(Modifier.height(8.dp))
            Stepper(
                label = "k",
                value = SLOPES[kIndex].text(),
                color = color,
                enabled = !answered,
                canDown = kIndex > 0,
                canUp = kIndex < SLOPES.lastIndex,
                onDown = { kIndex-- },
                onUp = { kIndex++ },
            )
            Stepper(
                label = "n",
                value = signedText(n),
                color = color,
                enabled = !answered,
                canDown = n > -MAX_INTERCEPT,
                canUp = n < MAX_INTERCEPT,
                onDown = { n-- },
                onUp = { n++ },
            )
            if (!answered) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val right = guess == target
                        checked = right
                        if (right) session.onCorrect() else session.onWrong()
                    },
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
                Text(if (right) "Pravilno" else "Napačno: ${target.equation()}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(explainLine(target), color = dark)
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

@Composable
private fun Stepper(
    label: String,
    value: String,
    color: Color,
    enabled: Boolean,
    canDown: Boolean,
    canUp: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text("$label =", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
        Button(
            onClick = onDown,
            enabled = enabled && canDown,
            colors = ButtonDefaults.buttonColors(containerColor = color),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(width = 64.dp, height = 44.dp),
        ) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(72.dp))
        Button(
            onClick = onUp,
            enabled = enabled && canUp,
            colors = ButtonDefaults.buttonColors(containerColor = color),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(width = 64.dp, height = 44.dp),
        ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

/** Mreža od −R do R, ciljna premica črtkano s pikami v mrežnih točkah, igralčeva polno v barvi predmeta. */
@Composable
private fun LinePlot(target: LineTarget, guess: LineTarget, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.clipToBounds()) {
        val r = PLOT_RANGE.toFloat()
        fun px(x: Float) = (x + r) / (2 * r) * size.width
        fun py(y: Float) = (r - y) / (2 * r) * size.height
        fun pt(x: Float, y: Float) = Offset(px(x), py(y))

        drawRect(Color.White)
        for (i in -PLOT_RANGE..PLOT_RANGE) {
            val c = Color(0xFFE0E0E0)
            drawLine(c, pt(i.toFloat(), -r), pt(i.toFloat(), r), 1.dp.toPx())
            drawLine(c, pt(-r, i.toFloat()), pt(r, i.toFloat()), 1.dp.toPx())
        }
        drawLine(Color.DarkGray, pt(-r, 0f), pt(r, 0f), 2.dp.toPx())
        drawLine(Color.DarkGray, pt(0f, -r), pt(0f, r), 2.dp.toPx())

        fun line(l: LineTarget, c: Color, width: Float, dashed: Boolean) {
            val k = l.k.value
            drawLine(
                c, pt(-r, (k * -r + l.n).toFloat()), pt(r, (k * r + l.n).toFloat()), width,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(22f, 14f)) else null,
            )
        }
        line(target, Color(0xFF616161), 4.dp.toPx(), dashed = true)
        latticePoints(target).forEach { (x, y) -> drawCircle(Color(0xFF616161), 5.dp.toPx(), pt(x.toFloat(), y.toFloat())) }
        line(guess, color, 3.dp.toPx(), dashed = false)

        // oznake na oseh nazadnje, na belem ozadju, da jih premici ne prekrijeta
        val style = TextStyle(fontSize = 11.sp, color = Color.Gray)
        fun label(text: String, topLeft: Offset) {
            val t = measurer.measure(text, style)
            drawRect(Color.White, topLeft, androidx.compose.ui.geometry.Size(t.size.width.toFloat(), t.size.height.toFloat()))
            drawText(t, topLeft = topLeft)
        }
        for (i in -PLOT_RANGE + 1 until PLOT_RANGE) {
            if (i == 0 || i % 2 != 0) continue
            val w = measurer.measure(signedText(i), style).size
            label(signedText(i), pt(i.toFloat(), 0f) + Offset(-w.width / 2f, 3.dp.toPx()))
            label(signedText(i), pt(0f, i.toFloat()) + Offset(-w.width - 4.dp.toPx(), -w.height / 2f))
        }
    }
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

/** Smerni koeficient kot okrajšan ulomek num/den (den > 0). */
data class Slope(val num: Int, val den: Int) {
    val value: Double get() = num.toDouble() / den

    /** "2", "−1", "½", "−³⁄₂" */
    fun text(): String {
        val sign = if (num < 0) "−" else ""
        val a = abs(num)
        return sign + if (den == 1) "$a" else FRACTIONS["$a/$den"] ?: "$a/$den"
    }

    companion object {
        fun of(num: Int, den: Int): Slope {
            require(den != 0)
            val g = gcd(abs(num), abs(den)).coerceAtLeast(1)
            val s = if (den < 0) -1 else 1
            return Slope(s * num / g, s * den / g)
        }

        private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    }
}

/** Linearna funkcija y = kx + n. */
data class LineTarget(val k: Slope, val n: Int) {
    /** "y = 2x + 1", "y = −x", "y = 3", "y = ½x − 2" */
    fun equation(): String {
        val kx = when {
            k.num == 0 -> ""
            k == Slope(1, 1) -> "x"
            k == Slope(-1, 1) -> "−x"
            else -> "${k.text()}x"
        }
        if (kx.isEmpty()) return "y = ${signedText(n)}"
        return when {
            n > 0 -> "y = $kx + $n"
            n < 0 -> "y = $kx − ${-n}"
            else -> "y = $kx"
        }
    }
}

private val FRACTIONS = mapOf("1/2" to "½", "1/3" to "⅓", "2/3" to "⅔", "3/2" to "³⁄₂")

/** Koeficienti, ki jih igralec lahko nastavi (po vrsti, od najmanjšega do največjega). */
val SLOPES: List<Slope> = listOf(
    -3 to 1, -2 to 1, -3 to 2, -1 to 1, -2 to 3, -1 to 2, -1 to 3, 0 to 1,
    1 to 3, 1 to 2, 2 to 3, 1 to 1, 3 to 2, 2 to 1, 3 to 1,
).map { (a, b) -> Slope.of(a, b) }

const val MAX_INTERCEPT = 5
const val PLOT_RANGE = 6

fun parseSlope(text: String): Slope? {
    val t = text.trim().replace('−', '-')
    val parts = t.split("/")
    val num = parts[0].trim().toIntOrNull() ?: return null
    val den = if (parts.size == 2) parts[1].trim().toIntOrNull() ?: return null else if (parts.size == 1) 1 else return null
    if (den == 0) return null
    return Slope.of(num, den)
}

/** "−1/2;3" -> y = −½x + 3; null, če k ni v SLOPES ali je n izven obsega. */
fun parseLineTarget(text: String): LineTarget? {
    val bits = text.split(";")
    if (bits.size != 2) return null
    val k = parseSlope(bits[0])?.takeIf { it in SLOPES } ?: return null
    val n = bits[1].trim().replace('−', '-').toIntOrNull()?.takeIf { abs(it) <= MAX_INTERCEPT } ?: return null
    return LineTarget(k, n)
}

fun parseLineTargets(config: Map<String, String>): List<LineTarget> =
    config["lines"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseLineTarget(it) }

/** Najprej celi k, nato ulomki; znotraj skupine premešano. */
fun orderLineTargets(targets: List<LineTarget>): List<LineTarget> {
    val (whole, fractions) = targets.partition { it.k.den == 1 }
    return whole.shuffled() + fractions.shuffled()
}

/** Začetna premica igralca: y = x, razen če je to že rešitev. */
fun startGuess(target: LineTarget): LineTarget {
    val first = LineTarget(Slope(1, 1), 0)
    return if (first == target) LineTarget(Slope(0, 1), 0) else first
}

/** Mrežne točke na premici znotraj vidnega dela (za lažje branje k). */
fun latticePoints(line: LineTarget): List<Pair<Int, Int>> =
    (-PLOT_RANGE..PLOT_RANGE).mapNotNull { x ->
        val top = line.k.num * x
        if (top % line.k.den != 0) return@mapNotNull null
        val y = top / line.k.den + line.n
        if (abs(y) > PLOT_RANGE) null else x to y
    }

fun explainLine(line: LineTarget): String {
    val start = "Premica seka os y v točki (0, ${signedText(line.n)}), zato je n = ${signedText(line.n)}. "
    val k = line.k
    if (k.num == 0) return start + "Premica je vodoravna (y se ne spreminja), zato je k = 0."
    val step = if (k.den == 1) "za 1" else "za ${k.den}"
    val change = if (k.num > 0) "naraste za ${k.num}" else "pade za ${-k.num}"
    return start + "Ko se x poveča $step, y $change, zato je k = ${k.text()}."
}

internal fun signedText(n: Int): String = if (n < 0) "−${-n}" else "$n"

internal val DEFAULT_LINE_TARGETS = listOf("2;1", "-1;3", "0;-2", "1/2;-1").mapNotNull { parseLineTarget(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun LineGamePreview() {
    MaterialTheme {
        Surface {
            LineGame(task = Task(id = "mat_linearna_funkcija_igra_t1", type = "game", game = "nastavi_premico"), onFinish = {})
        }
    }
}
