package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Rezultanta sil (game id "rezultanta_sil") - fizika SŠ: Sile in Newtonovi zakoni.
 * Na klado deluje več sil (puščice v štirih smereh). Igralec izbere velikost in smer rezultante
 * izmed štirih ponudb; napačne so tipične napake (sešteje vse velikosti, pozabi na smer ...).
 *
 * Vsebina (config v JSON lekcije):
 *   "forces":  "30:D,10:L|40:D,30:G|..."  sila v N : smer (D desno, L levo, G gor, S dol), ločeno z vejico
 *   "seconds": neobvezen čas igre v sekundah (privzeto 150)
 */
@Composable
fun ForceGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { orderForceSets(parseForceSets(task.config).ifEmpty { DEFAULT_FORCE_SETS }) }
    val options = remember(task.id) { rounds.map { forceOptions(it).shuffled() } }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(20, 900) ?: 150 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var picked by remember(task.id) { mutableStateOf<String?>(null) }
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
    val forces = rounds[i]
    val correct = resultantLabel(forces)
    val answered = picked != null

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Rezultanta sil",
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
                task.prompt.ifBlank { "Kolikšna je rezultanta sil in kam kaže?" },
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
                "Naloga ${round + 1} od ${rounds.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            ForceDiagram(
                forces = forces,
                color = color,
                showResultant = answered,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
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
                        .heightIn(min = 52.dp)
                        .padding(vertical = 3.dp),
                ) { Text(option, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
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
                Text(explainResultant(forces), color = dark)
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

/** Klada na sredini, sile kot puščice (dolžina sorazmerna velikosti); po odgovoru še rezultanta. */
@Composable
private fun ForceDiagram(forces: List<Force>, color: Color, showResultant: Boolean, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val box = minOf(size.width, size.height) * 0.16f
        val maxLen = minOf(size.width, size.height) / 2 - box / 2 - 8.dp.toPx()
        val biggest = forces.maxOf { it.newtons }.coerceAtLeast(1)
        val unit = maxLen / biggest

        drawRect(
            Color(0xFF8D6E63),
            topLeft = Offset(c.x - box / 2, c.y - box / 2),
            size = androidx.compose.ui.geometry.Size(box, box),
        )
        forces.forEach { f ->
            val start = c + f.direction.unit * (box / 2)
            val end = start + f.direction.unit * (f.newtons * unit * 0.85f)
            drawArrow(start, end, color, 5.dp.toPx())
            val label = measurer.measure("${f.newtons} N", TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray))
            val side = Offset(f.direction.unit.y, -f.direction.unit.x) * 16.dp.toPx()
            val mid = (start + end) / 2f + side
            drawText(label, topLeft = mid - Offset(label.size.width / 2f, label.size.height / 2f))
        }
        if (showResultant) {
            val (x, y) = resultant(forces)
            if (x != 0 || y != 0) {
                val dir = Offset(x.toFloat(), -y.toFloat())
                drawArrow(c, c + dir * unit * 0.85f, GameColors.Correct, 7.dp.toPx(), dashed = true)
            }
        }
    }
}

private fun DrawScope.drawArrow(start: Offset, end: Offset, color: Color, width: Float, dashed: Boolean = false) {
    val d = end - start
    val len = d.getDistance()
    if (len < 1f) return
    val u = d / len
    val head = (width * 3.5f).coerceAtMost(len)
    val base = end - u * head
    val n = Offset(-u.y, u.x) * (head * 0.6f)
    if (dashed) {
        drawLine(color, start, base, width, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
    } else {
        drawLine(color, start, base, width)
    }
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(end.x, end.y)
        lineTo(base.x + n.x, base.y + n.y)
        lineTo(base.x - n.x, base.y - n.y)
        close()
    }
    drawPath(path, color)
    if (dashed) drawPath(path, color, style = Stroke(width / 2))
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

enum class ForceDir(val code: String, val dx: Int, val dy: Int, val word: String) {
    DESNO("D", 1, 0, "desno"),
    LEVO("L", -1, 0, "levo"),
    GOR("G", 0, 1, "gor"),
    DOL("S", 0, -1, "dol");

    /** Smer na zaslonu (y gre navzdol). */
    val unit: Offset get() = Offset(dx.toFloat(), -dy.toFloat())
}

data class Force(val newtons: Int, val direction: ForceDir)

/** "30:D,10:L" -> sile; null, če je kaj narobe. */
fun parseForceSet(text: String): List<Force>? {
    val forces = text.split(",").map { part ->
        val bits = part.split(":").map { it.trim() }
        if (bits.size != 2) return null
        val n = bits[0].toIntOrNull()?.takeIf { it in 1..MAX_FORCE } ?: return null
        val dir = ForceDir.entries.firstOrNull { it.code.equals(bits[1], ignoreCase = true) } ?: return null
        Force(n, dir)
    }
    return forces.takeIf { it.size in 2..MAX_FORCES && resultantIsWhole(it) }
}

fun parseForceSets(config: Map<String, String>): List<List<Force>> =
    config["forces"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseForceSet(it) }

/** Vsota komponent (x desno, y gor) v N. */
fun resultant(forces: List<Force>): Pair<Int, Int> =
    forces.sumOf { it.newtons * it.direction.dx } to forces.sumOf { it.newtons * it.direction.dy }

fun resultantMagnitude(forces: List<Force>): Double = resultant(forces).let { (x, y) -> hypot(x.toDouble(), y.toDouble()) }

/** Igra uporablja le naloge s celoštevilsko rezultanto (npr. 3-4-5), da so ponudbe jasne. */
fun resultantIsWhole(forces: List<Force>): Boolean = resultantMagnitude(forces).let { abs(it - it.roundToInt()) < 1e-9 }

/** Smer rezultante z besedo: "desno", "gor", "desno in gor", ali null, če je 0 N. */
fun resultantDirection(forces: List<Force>): String? {
    val (x, y) = resultant(forces)
    val h = when { x > 0 -> "desno"; x < 0 -> "levo"; else -> null }
    val v = when { y > 0 -> "gor"; y < 0 -> "dol"; else -> null }
    return listOfNotNull(h, v).joinToString(" in ").ifEmpty { null }
}

fun resultantLabel(forces: List<Force>): String {
    val f = resultantMagnitude(forces).roundToInt()
    val dir = resultantDirection(forces) ?: return "0 N (ravnovesje)"
    return "$f N, $dir"
}

/** Pravilen odgovor + tipične napake: seštete velikosti, nasprotna smer, razlika namesto Pitagore. */
fun forceOptions(forces: List<Force>): List<String> {
    val correct = resultantLabel(forces)
    val (x, y) = resultant(forces)
    val mag = resultantMagnitude(forces).roundToInt()
    val sum = forces.sumOf { it.newtons }
    val dir = resultantDirection(forces)
    val opposite = resultantDirection(forces.map { it.copy(direction = opposite(it.direction)) })
    if (dir == null) {
        // ravnovesje: napačne so "seštej vse" in "vzemi le eno silo"
        val wrong = forces.flatMap { listOf("$sum N, ${it.direction.word}", "${it.newtons} N, ${it.direction.word}") }
        return listOf(correct) + wrong.distinct().take(3)
    }
    val candidates = buildList {
        add("$sum N, $dir")
        if (opposite != null) add("$mag N, $opposite")
        if (x != 0 && y != 0) add("${abs(x) + abs(y)} N, $dir")
        add("0 N (ravnovesje)")
        if (opposite != null) add("$sum N, $opposite")
        add("${mag * 2} N, $dir")
    }
    return listOf(correct) + candidates.filter { it != correct }.distinct().take(3)
}

private fun opposite(d: ForceDir): ForceDir = when (d) {
    ForceDir.DESNO -> ForceDir.LEVO
    ForceDir.LEVO -> ForceDir.DESNO
    ForceDir.GOR -> ForceDir.DOL
    ForceDir.DOL -> ForceDir.GOR
}

fun explainResultant(forces: List<Force>): String {
    val (x, y) = resultant(forces)
    val mag = resultantMagnitude(forces).roundToInt()
    return when {
        x == 0 && y == 0 -> "Sile se izničijo: rezultanta je 0 N, zato telo miruje ali se giblje enakomerno (1. Newtonov zakon)."
        x == 0 || y == 0 -> "Sile na isti premici seštejemo z upoštevanjem smeri: rezultanta je $mag N, ${resultantDirection(forces)}."
        else -> "Vodoravno: ${abs(x)} N, navpično: ${abs(y)} N. Ker sta pravokotni, uporabimo Pitagorov izrek: " +
            "√(${abs(x)}² + ${abs(y)}²) = $mag N."
    }
}

/** Najprej sile na isti premici, nato pravokotne (Pitagora). */
fun orderForceSets(sets: List<List<Force>>): List<List<Force>> {
    val (line, perpendicular) = sets.partition { s -> resultant(s).let { it.first == 0 || it.second == 0 } }
    return line.shuffled() + perpendicular.shuffled()
}

const val MAX_FORCE = 200
const val MAX_FORCES = 4

internal val DEFAULT_FORCE_SETS = listOf("30:D,10:L", "20:G,20:S", "40:D,30:G", "50:L,10:D,20:G,20:S")
    .mapNotNull { parseForceSet(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun ForceGamePreview() {
    MaterialTheme {
        Surface {
            ForceGame(task = Task(id = "fiz_sile_igra_t1", type = "game", game = "rezultanta_sil"), onFinish = {})
        }
    }
}
