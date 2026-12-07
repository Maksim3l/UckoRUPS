package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Nariši premico (game id "narisi_premico") - matematika SŠ: Linearna funkcija.
 * Obratno od "nastavi_premico": podana je premica, igralec jo nariše tako, da v koordinatnem
 * sistemu tapne dve točki (pripneta se na mrežo). Pravilna je katerakoli dvojica točk na premici.
 * Najprej pridejo enačbe y = kx + n (cel k, nato ulomki), nato premice, podane z ničlo x₀ in
 * začetno vrednostjo n. Ponoven dotik točke jo odstrani, tretja točka zamenja najstarejšo.
 *
 * Vsebina (config v JSON lekcije):
 *   "lines":   "2;1|-1/2;3|..."  k;n kot pri nastavi_premico
 *   "zeros":   "4;2|-3;-3|..."   x₀;n  (x₀ od −6 do 6, n od −5 do 5, oba različna od 0)
 *   "seconds": neobvezen čas igre v sekundah (privzeto 300)
 */
@Composable
fun DrawLineGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { parseDrawRounds(task.config).ifEmpty { DEFAULT_DRAW_ROUNDS } }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(20, 900) ?: 300 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var checked by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še riše
    var points by remember(task.id, round) { mutableStateOf<List<GridPoint>>(emptyList()) }
    val current = rounds[round.coerceAtMost(rounds.lastIndex)]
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
            title = "Nariši premico",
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
                task.prompt.ifBlank { "Tapni dve točki, skozi kateri gre premica." },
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
                "Premica ${round + 1} od ${rounds.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Text(current.title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = color, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            DrawPlot(
                points = points,
                answer = if (answered) current.line else null,
                color = color,
                enabled = !answered,
                onTap = { points = tapPoint(points, it) },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(1f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when (points.size) {
                    0 -> "Tapni prvo točko."
                    1 -> "Točka ${points[0].text()}. Tapni še drugo."
                    else -> "Točki ${points[0].text()} in ${points[1].text()}"
                },
                color = Color.Gray,
            )
            if (!answered) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val right = isDrawnLine(current.line, points)
                        checked = right
                        if (right) session.onCorrect() else session.onWrong()
                    },
                    enabled = points.size == 2,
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
                Text(if (right) "Pravilno" else "Napačno: pravilna premica je črtkana", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(current.explanation, color = dark)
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

/** Mreža od −R do R; igralčeve točke in premica skozi njih v barvi predmeta, po preverjanju še pravilna premica črtkano. */
@Composable
private fun DrawPlot(
    points: List<GridPoint>,
    answer: GridLine?,
    color: Color,
    enabled: Boolean,
    onTap: (GridPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier
            .clipToBounds()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onTap(snapToGrid(offset.x / size.width, offset.y / size.height))
                }
            },
    ) {
        val r = PLOT_RANGE.toFloat()
        fun pt(x: Float, y: Float) = Offset((x + r) / (2 * r) * size.width, (r - y) / (2 * r) * size.height)

        drawRect(Color.White)
        for (i in -PLOT_RANGE..PLOT_RANGE) {
            val c = Color(0xFFE0E0E0)
            drawLine(c, pt(i.toFloat(), -r), pt(i.toFloat(), r), 1.dp.toPx())
            drawLine(c, pt(-r, i.toFloat()), pt(r, i.toFloat()), 1.dp.toPx())
        }
        drawLine(Color.DarkGray, pt(-r, 0f), pt(r, 0f), 2.dp.toPx())
        drawLine(Color.DarkGray, pt(0f, -r), pt(0f, r), 2.dp.toPx())

        if (answer != null) {
            drawLine(
                Color(0xFF616161), pt(-r, answer.yAt(-r.toDouble()).toFloat()), pt(r, answer.yAt(r.toDouble()).toFloat()),
                4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f)),
            )
        }
        if (points.size == 2) {
            val (a, b) = points
            // premica skozi točki, podaljšana čez cel graf
            val dx = (b.x - a.x).toFloat()
            val dy = (b.y - a.y).toFloat()
            val t = 4 * r / maxOf(abs(dx), abs(dy))
            drawLine(color, pt(a.x - dx * t, a.y - dy * t), pt(a.x + dx * t, a.y + dy * t), 3.dp.toPx())
        }
        points.forEach { drawCircle(color, 7.dp.toPx(), pt(it.x.toFloat(), it.y.toFloat())) }

        val style = TextStyle(fontSize = 11.sp, color = Color.Gray)
        for (i in -PLOT_RANGE + 1 until PLOT_RANGE) {
            if (i == 0 || i % 2 != 0) continue
            val t = measurer.measure(signedText(i), style)
            drawText(t, topLeft = pt(i.toFloat(), 0f) + Offset(-t.size.width / 2f, 3.dp.toPx()))
            drawText(t, topLeft = pt(0f, i.toFloat()) + Offset(-t.size.width - 4.dp.toPx(), -t.size.height / 2f))
        }
    }
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

data class GridPoint(val x: Int, val y: Int) {
    fun text() = "(${signedText(x)}, ${signedText(y)})"
}

/** Premica a·x + b·y = c s celimi koeficienti (b ≠ 0, navpičnih premic v igri ni). */
data class GridLine(val a: Int, val b: Int, val c: Int) {
    fun contains(p: GridPoint) = a * p.x + b * p.y == c
    fun yAt(x: Double) = (c - a * x) / b
}

/** Ena naloga: naslov nad grafom, premica in razlaga po preverjanju. */
data class DrawRound(val title: String, val line: GridLine, val explanation: String)

/** y = (num/den)·x + n  ->  num·x − den·y = −n·den */
fun LineTarget.toGridLine() = GridLine(k.num, -k.den, -n * k.den)

fun equationRound(target: LineTarget): DrawRound {
    val k = target.k
    val second = GridPoint(k.den, target.n + k.num)
    val how = if (k.num == 0) {
        "Premica je vodoravna, zato je druga točka npr. ${second.text()}."
    } else {
        "Od tam gre ${if (k.den == 1) "1" else "${k.den}"} v desno in ${abs(k.num)} ${if (k.num > 0) "gor" else "dol"}: točka ${second.text()}."
    }
    return DrawRound(
        title = target.equation(),
        line = target.toGridLine(),
        explanation = "Začetna vrednost n = ${signedText(target.n)} da točko ${GridPoint(0, target.n).text()}. $how",
    )
}

/** Premica skozi (x₀, 0) in (0, n):  n·x + x₀·y = n·x₀ */
fun zeroRound(x0: Int, n: Int): DrawRound = DrawRound(
    title = "ničla x₀ = ${signedText(x0)}, n = ${signedText(n)}",
    line = GridLine(n, x0, n * x0),
    explanation = "Ničla je točka ${GridPoint(x0, 0).text()} na osi x, začetna vrednost pa točka ${GridPoint(0, n).text()} na osi y. Premica gre skozi obe.",
)

/** "4;2" -> premica z ničlo 4 in začetno vrednostjo 2; null, če je izven grafa ali je kateri 0. */
fun parseZeroRound(text: String): DrawRound? {
    val bits = text.split(";").map { it.trim().replace('−', '-').toIntOrNull() }
    if (bits.size != 2 || bits.any { it == null }) return null
    val (x0, n) = bits.map { it!! }
    if (x0 == 0 || n == 0 || abs(x0) > PLOT_RANGE || abs(n) > MAX_INTERCEPT) return null
    return zeroRound(x0, n)
}

/** Vsak k iz SLOPES z n od −5 do 5 ima v grafu vsaj dve mrežni točki, zato je vsaka veljavna enačba narisljiva. */
fun parseDrawEquation(text: String): DrawRound? = parseLineTarget(text)?.let { equationRound(it) }

/** Najprej enačbe (cel k, nato ulomki), nato premice, podane z ničlo. */
fun parseDrawRounds(config: Map<String, String>): List<DrawRound> {
    val equations = orderLineTargets(
        config["lines"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseLineTarget(it) },
    ).map { equationRound(it) }
    val zeros = config["zeros"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseZeroRound(it) }.shuffled()
    return equations + zeros
}

/** Dotik v deležih širine in višine grafa (0..1) -> najbližja mrežna točka. */
fun snapToGrid(fx: Float, fy: Float): GridPoint {
    val r = PLOT_RANGE
    val x = (fx * 2 * r - r).roundToInt().coerceIn(-r, r)
    val y = (r - fy * 2 * r).roundToInt().coerceIn(-r, r)
    return GridPoint(x, y)
}

/** Dotik obstoječe točke jo odstrani; tretja točka zamenja najstarejšo. */
fun tapPoint(points: List<GridPoint>, p: GridPoint): List<GridPoint> = when {
    p in points -> points - p
    points.size < 2 -> points + p
    else -> listOf(points[1], p)
}

fun isDrawnLine(line: GridLine, points: List<GridPoint>): Boolean =
    points.size == 2 && points[0] != points[1] && points.all { line.contains(it) }

internal val DEFAULT_DRAW_ROUNDS: List<DrawRound> =
    listOf("2;1", "-1;3", "1/2;-2").mapNotNull { parseDrawEquation(it) } + listOfNotNull(parseZeroRound("4;2"))

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun DrawLineGamePreview() {
    MaterialTheme {
        Surface {
            DrawLineGame(task = Task(id = "mat_linearna_funkcija_risi_t1", type = "game", game = "narisi_premico"), onFinish = {})
        }
    }
}
