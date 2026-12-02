package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.random.Random

/**
 * Lovilec grafov (game id "graf_funkcije").
 * A linear function is drawn on a coordinate system and the player picks its equation.
 * The wrong options are the usual mistakes: the slope in the other direction, the
 * intercept on the other side, and k and n swapped.
 *
 * Content (in the lesson JSON):
 *   "config.lines": "2,1|-1,3|1,-2"   pairs k,n for y = kx + n, both from -5 to 5, k not 0
 */
@Composable
fun GraphGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val lines = remember(task.id) { parseLines(task.config).ifEmpty { DEFAULT_LINES } }
    val session = rememberGameSession(total = lines.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var picked by remember(task.id) { mutableStateOf<String?>(null) }

    if (session.isOver && picked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val line = lines[round.coerceAtMost(lines.lastIndex)]
    val question = remember(task.id, round) { lineQuestion(line) }

    Column(Modifier.fillMaxSize()) {
        GameHud(title = "Lovilec grafov", session = session, color = color, onClose = { onFinish(session.result()) })
        Box(
            Modifier
                .fillMaxWidth()
                .background(GameColors.Surface)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(task.prompt.ifBlank { "Katera enačba spada h grafu?" }, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Graf ${round + 1} / ${lines.size}", color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            GraphDrawing(line = line, color = color, modifier = Modifier.fillMaxWidth().height(260.dp))
        }

        val p = picked
        if (p == null) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { option ->
                            Button(
                                onClick = {
                                    if (option == question.answer) session.onCorrect() else session.onWrong()
                                    picked = option
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = color),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                            ) { Text(option, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                        }
                    }
                }
            }
        } else {
            val right = p == question.answer
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(if (right) "Odlično!" else "Skoraj!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = dark)
                Text("${question.answer}: graf seka os y pri ${line.n}, na korak v desno se spremeni za ${line.k}.", color = dark)
                Spacer(Modifier.height(12.dp))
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

/** Draws the grid from -GRAPH_RANGE to GRAPH_RANGE and the line; the Canvas clips what sticks out. */
@Composable
private fun GraphDrawing(line: Line, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color(0xFFFFF6EC), RoundedCornerShape(18.dp))) {
        val r = GRAPH_RANGE
        val step = size.minDimension / (2f * r)
        val center = Offset(size.width / 2f, size.height / 2f)
        fun point(x: Int, y: Int) = Offset(center.x + x * step, center.y - y * step)

        for (i in -r..r) {
            val axis = i == 0
            val grid = if (axis) Color(0xFF1F2933) else Color(0x22000000)
            val width = if (axis) 4f else 2f
            drawLine(grid, point(i, -r), point(i, r), strokeWidth = width)
            drawLine(grid, point(-r, i), point(r, i), strokeWidth = width)
        }
        drawLine(
            color,
            point(-r, line.k * -r + line.n),
            point(r, line.k * r + line.n),
            strokeWidth = 7f,
            cap = StrokeCap.Round,
        )
        drawCircle(color, radius = 9f, center = point(0, line.n))
    }
}

/** y = kx + n. */
internal data class Line(val k: Int, val n: Int)

internal data class LineQuestion(val answer: String, val options: List<String>)

/** The grid goes from -5 to 5 in both directions. */
internal const val GRAPH_RANGE = 5

/** "y = 2x + 1", "y = -x", "y = x - 3": written the way it is in the textbook. */
internal fun lineLabel(line: Line): String {
    val slope = when (line.k) {
        1 -> "x"
        -1 -> "-x"
        else -> "${line.k}x"
    }
    val intercept = when {
        line.n > 0 -> " + ${line.n}"
        line.n < 0 -> " - ${-line.n}"
        else -> ""
    }
    return "y = $slope$intercept"
}

/** One round: the right answer plus three typical mistakes, all different, in random order. */
internal fun lineQuestion(line: Line, random: Random = Random): LineQuestion {
    val mistakes = listOf(
        Line(-line.k, line.n),      // slope in the other direction
        Line(line.k, -line.n),      // intercept on the other side
        Line(line.n, line.k),       // k and n swapped
        Line(line.k, line.n + 1),
        Line(line.k + 1, line.n),
        Line(line.k, line.n - 1),
    )
    val options = (listOf(line) + mistakes.filter { it != line && it.k != 0 })
        .map(::lineLabel)
        .distinct()
        .take(4)
        .shuffled(random)
    return LineQuestion(answer = lineLabel(line), options = options)
}

/** Lines outside the grid, or with k = 0, are skipped: a flat line is not worth a graph. */
internal fun parseLines(config: Map<String, String>): List<Line> =
    config["lines"].orEmpty().split("|").mapNotNull { part ->
        val numbers = part.split(",").mapNotNull { it.trim().toIntOrNull() }
        numbers.takeIf { it.size == 2 }?.let { Line(it[0], it[1]) }
    }.filter { it.k != 0 && it.k in -GRAPH_RANGE..GRAPH_RANGE && it.n in -GRAPH_RANGE..GRAPH_RANGE }

private val DEFAULT_LINES = listOf(Line(1, 0), Line(2, 1), Line(-1, 2), Line(1, -3), Line(-2, 0), Line(3, 1))

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun GraphPreview() {
    MaterialTheme {
        Surface {
            GraphGame(task = Task(id = "mat_funkcije_igra_t1", type = "game", game = "graf_funkcije"), onFinish = {})
        }
    }
}
