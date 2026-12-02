package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.random.Random

/**
 * Koliko je zapolnjeno? (game id "delez_lika").
 * Part of a grid is coloured in. The player drags the slider to the share in percent,
 * in steps of 5. After the answer the same share is shown as a fraction, a decimal
 * number and a percentage, because that is where the mistakes usually are.
 *
 * Content (in the lesson JSON):
 *   "config.shapes": "4x5:7|5x4:9"   rows x columns : coloured cells; the share must
 *                                    land on a step of 5 %, or the slider cannot hit it
 */
@Composable
fun PercentGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val shapes = remember(task.id) { parseShapes(task.config).ifEmpty { DEFAULT_SHAPES } }
    val session = rememberGameSession(total = shapes.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var picked by remember(task.id) { mutableStateOf<Int?>(null) }

    if (session.isOver && picked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val shape = shapes[round.coerceAtMost(shapes.lastIndex)]
    val cells = remember(task.id, round) { filledCells(shape, Random(round)) }
    var guess by remember(task.id, round) { mutableFloatStateOf(50f) }

    Column(Modifier.fillMaxSize()) {
        GameHud(title = "Koliko je zapolnjeno?", session = session, color = color, onClose = { onFinish(session.result()) })
        Box(
            Modifier
                .fillMaxWidth()
                .background(GameColors.Surface)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(task.prompt.ifBlank { "Koliko odstotkov lika je pobarvanih?" }, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Lik ${round + 1} / ${shapes.size}", color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            GridDrawing(shape = shape, cells = cells, color = color, modifier = Modifier.fillMaxWidth().height(240.dp))
            Spacer(Modifier.height(16.dp))
            Text("${guess.toInt()} %", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = color)
            Slider(
                value = guess,
                onValueChange = { if (picked == null) guess = it },
                valueRange = 0f..100f,
                steps = PERCENT_STEPS,
                colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val p = picked
        if (p == null) {
            Column(Modifier.padding(16.dp)) {
                Button(
                    onClick = {
                        val answer = guess.toInt()
                        if (answer == percentOf(shape)) session.onCorrect() else session.onWrong()
                        picked = answer
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("POTRDI", fontWeight = FontWeight.Bold) }
            }
        } else {
            val right = p == percentOf(shape)
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(if (right) "Odlično!" else "Skoraj!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(
                    "${shape.filled} od ${shape.rows * shape.cols} kvadratkov: " +
                        "${fractionLabel(shape)} = ${decimalLabel(shape)} = ${percentOf(shape)} %",
                    color = dark,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        picked = null
                        if (!session.isOver) round++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (right) GameColors.Correct else GameColors.Wrong),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("NAPREJ", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Draws the grid and colours the cells from [cells]. */
@Composable
private fun GridDrawing(shape: Shape, cells: Set<Int>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color(0xFFFFF6EC), RoundedCornerShape(18.dp))) {
        val cell = minOf(size.width / shape.cols, size.height / shape.rows) * 0.9f
        val left = (size.width - cell * shape.cols) / 2f
        val top = (size.height - cell * shape.rows) / 2f
        for (i in 0 until shape.rows * shape.cols) {
            val corner = Offset(left + (i % shape.cols) * cell, top + (i / shape.cols) * cell)
            val square = Size(cell, cell)
            if (i in cells) drawRect(color, corner, square)
            drawRect(Color(0xFF1F2933), corner, square, style = Stroke(width = 3f))
        }
    }
}

/** A grid of [rows] x [cols] cells with [filled] of them coloured in. */
internal data class Shape(val rows: Int, val cols: Int, val filled: Int)

/** The slider moves in steps of 5 %, so 21 positions and 19 of them in between. */
internal const val PERCENT_STEPS = 19

internal fun percentOf(shape: Shape): Int = shape.filled * 100 / (shape.rows * shape.cols)

/** The share as a reduced fraction, for example "7/20". */
internal fun fractionLabel(shape: Shape): String {
    val total = shape.rows * shape.cols
    val divisor = gcd(shape.filled, total)
    return "${shape.filled / divisor}/${total / divisor}"
}

/** The share as a decimal number with a comma, the way it is written in Slovenian. */
internal fun decimalLabel(shape: Shape): String = "0,%02d".format(percentOf(shape))

/** Scattered cells, so the player has to count; the same every time for one round. */
internal fun filledCells(shape: Shape, random: Random): Set<Int> =
    (0 until shape.rows * shape.cols).shuffled(random).take(shape.filled).toSet()

/** Shapes whose share does not land on a step of 5 % are skipped: the slider could not hit them. */
internal fun parseShapes(config: Map<String, String>): List<Shape> =
    config["shapes"].orEmpty().split("|").mapNotNull { part ->
        val sides = part.split(":")
        if (sides.size != 2) return@mapNotNull null
        val grid = sides[0].split("x", "×").mapNotNull { it.trim().toIntOrNull() }
        val filled = sides[1].trim().toIntOrNull()
        if (grid.size == 2 && filled != null) Shape(grid[0], grid[1], filled) else null
    }.filter {
        it.rows in 2..10 && it.cols in 2..10 &&
            it.filled in 1 until it.rows * it.cols &&
            percentOf(it) * (it.rows * it.cols) == it.filled * 100 && percentOf(it) % 5 == 0
    }

private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

private val DEFAULT_SHAPES = listOf(
    Shape(4, 5, 7), Shape(5, 4, 9), Shape(2, 10, 3), Shape(5, 5, 15), Shape(4, 5, 13), Shape(2, 5, 7),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun PercentPreview() {
    MaterialTheme {
        Surface {
            PercentGame(task = Task(id = "mat_odstotki_igra_t1", type = "game", game = "delez_lika"), onFinish = {})
        }
    }
}
