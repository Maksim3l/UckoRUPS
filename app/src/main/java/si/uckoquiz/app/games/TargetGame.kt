package si.uckoquiz.app.games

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

/**
 * Doseči cilj (game id "doseci_cilj").
 * The player picks a number, an operation and a second number; the result takes the place
 * of both. When a single number is left, it has to be the target. Division has to come out
 * whole, so every puzzle can be solved without fractions.
 *
 * Content (in the lesson JSON):
 *   "config.puzzles": "24:4,6,2,3|12:5,1,3,2"   target:numbers, 2 to 5 numbers each
 */
@Composable
fun TargetGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val puzzles = remember(task.id) { parsePuzzles(task.config).ifEmpty { DEFAULT_PUZZLES } }
    val session = rememberGameSession(total = puzzles.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var scored by remember(task.id) { mutableStateOf(false) }

    if (session.isOver && !scored) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val puzzle = puzzles[round.coerceAtMost(puzzles.lastIndex)]
    var numbers by remember(task.id, round) { mutableStateOf(puzzle.numbers) }
    var first by remember(task.id, round) { mutableStateOf<Int?>(null) }
    var operation by remember(task.id, round) { mutableStateOf<Op?>(null) }

    val done = numbers.size == 1
    val right = done && numbers[0] == puzzle.target

    Column(Modifier.fillMaxSize()) {
        GameHud(title = "Doseči cilj", session = session, color = color, onClose = { onFinish(session.result()) })
        Box(
            Modifier
                .fillMaxWidth()
                .background(GameColors.Surface)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(task.prompt.ifBlank { "Uporabi vsa števila in doseži cilj." }, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Naloga ${round + 1} / ${puzzles.size}", color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("CILJ", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("${puzzle.target}", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(Modifier.height(20.dp))

            numbers.chunked(4).forEachIndexed { rowIndex, rowNumbers ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowNumbers.forEachIndexed { columnIndex, value ->
                        val index = rowIndex * 4 + columnIndex
                        val chosen = first == index
                        Button(
                            onClick = {
                                val a = first
                                val op = operation
                                when {
                                    // second number: join it with the first one
                                    a != null && op != null && a != index -> {
                                        val result = combine(numbers[a], numbers[index], op)
                                        if (result != null) {
                                            val left = numbers.filterIndexed { i, _ -> i != a && i != index } + result
                                            numbers = left
                                            // The round ends with the last number: it either is the target or it is not.
                                            if (left.size == 1) {
                                                if (left[0] == puzzle.target) session.onCorrect() else session.onWrong()
                                                scored = true
                                            }
                                        }
                                        first = null
                                        operation = null
                                    }
                                    else -> {
                                        first = if (chosen) null else index
                                        operation = null
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (chosen) GameColors.Gold else color),
                            modifier = Modifier.weight(1f).height(60.dp),
                        ) { Text("$value", fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Op.entries.forEach { op ->
                    OutlinedButton(
                        onClick = { if (first != null) operation = op },
                        modifier = Modifier.height(56.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (operation == op) GameColors.Gold else Color.Transparent,
                        ),
                    ) { Text(op.label, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        if (!done) {
            Column(Modifier.padding(16.dp)) {
                OutlinedButton(
                    onClick = {
                        numbers = puzzle.numbers
                        first = null
                        operation = null
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("ZAČNI ZNOVA", fontWeight = FontWeight.Bold) }
            }
        } else {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(if (right) "Odlično!" else "Skoraj!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(
                    if (right) "${numbers[0]} je točno cilj." else "Prišel si do ${numbers[0]}, cilj pa je bil ${puzzle.target}.",
                    color = dark,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        scored = false
                        if (!session.isOver) round++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (right) GameColors.Correct else GameColors.Wrong),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("NAPREJ", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

internal enum class Op(val label: String) {
    PLUS("+"), MINUS("−"), TIMES("×"), DIV("÷")
}

internal data class Puzzle(val target: Int, val numbers: List<Int>)

/** The result of one step, or null when the step is not allowed (division that is not whole). */
internal fun combine(a: Int, b: Int, op: Op): Int? = when (op) {
    Op.PLUS -> a + b
    Op.MINUS -> a - b
    Op.TIMES -> a * b
    Op.DIV -> if (b != 0 && a % b == 0) a / b else null
}

/** True when the numbers can be joined down to [target] using every one of them. */
internal fun canReach(numbers: List<Int>, target: Int): Boolean {
    if (numbers.size == 1) return numbers[0] == target
    for (i in numbers.indices) {
        for (j in numbers.indices) {
            if (i == j) continue
            val rest = numbers.filterIndexed { k, _ -> k != i && k != j }
            for (op in Op.entries) {
                val value = combine(numbers[i], numbers[j], op) ?: continue
                if (canReach(rest + value, target)) return true
            }
        }
    }
    return false
}

internal fun parsePuzzles(config: Map<String, String>): List<Puzzle> =
    config["puzzles"].orEmpty().split("|").mapNotNull { part ->
        val sides = part.split(":")
        if (sides.size != 2) return@mapNotNull null
        val target = sides[0].trim().toIntOrNull() ?: return@mapNotNull null
        val numbers = sides[1].split(",").mapNotNull { it.trim().toIntOrNull() }
        if (numbers.size in 2..5) Puzzle(target, numbers) else null
    }

private val DEFAULT_PUZZLES = listOf(
    Puzzle(24, listOf(4, 6, 2, 3)),
    Puzzle(12, listOf(5, 1, 3, 2)),
    Puzzle(18, listOf(9, 3, 2, 4)),
    Puzzle(30, listOf(5, 6, 2, 1)),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TargetPreview() {
    MaterialTheme {
        Surface {
            TargetGame(task = Task(id = "mat_izrazi_igra_t1", type = "game", game = "doseci_cilj"), onFinish = {})
        }
    }
}
