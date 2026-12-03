package si.uckoquiz.app.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.DragItem
import si.uckoquiz.app.domain.Task

/**
 * Detektor izjav (game id "detektor_izjav") - matematika SŠ: Logika in množice.
 * Na kartici je poved. Igralec odloči: je resnična izjava, neresnična izjava ali sploh ni izjava
 * (vprašanje, ukaz, poved s spremenljivko). Ura teče, dokler ni odgovora; med razlago stoji.
 *
 * Vsebina (v JSON lekcije):
 *   "items": [{ "text": "5 je praštevilo.", "category": "resnicna" }, ...]
 *            category je "resnicna" | "neresnicna" | "ni_izjava"
 *   "config.why":     neobvezne razlage, ločene z |, v istem vrstnem redu kot items
 *   "config.seconds": neobvezen čas igre v sekundah (privzeto 90)
 */
@Composable
fun StatementDetectorGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val cards = remember(task.id) {
        task.items.filter { it.category.trim().lowercase() in VERDICTS }
            .ifEmpty { DEFAULT_STATEMENTS }
            .shuffled()
    }
    val reasons = remember(task.id) {
        // Razlage sledijo vrstnemu redu v JSON, zato jih iščemo po besedilu povedi, ne po krogu.
        val list = task.config["why"]?.split("|")?.map { it.trim() } ?: emptyList()
        task.items.mapIndexedNotNull { i, item -> list.getOrNull(i)?.let { item.text to it } }.toMap()
    }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(20, 600) ?: 90 }

    val session = rememberGameSession(total = cards.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var guessedRight by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še ugiba
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && guessedRight == null,
    ) { session.endNow() }

    if (session.isOver && guessedRight == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val card = cards[round.coerceAtMost(cards.lastIndex)]
    val verdict = card.category.trim().lowercase()
    val answered = guessedRight != null

    // Žig se ob odgovoru "udari" na kartico.
    val stampScale by animateFloatAsState(
        targetValue = if (answered) 1f else 2.2f,
        animationSpec = tween(durationMillis = if (answered) 250 else 0),
        label = "stampScale",
    )

    fun judge(saysVerdict: String) {
        if (answered) return
        val ok = saysVerdict == verdict
        if (ok) session.onCorrect() else session.onWrong()
        guessedRight = ok
    }

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Detektor izjav",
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
                task.prompt.ifBlank { "Je poved resnična izjava, neresnična izjava ali sploh ni izjava?" },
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
                "Poved ${round + 1} od ${cards.size}",
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End),
            )
            Spacer(Modifier.height(16.dp))

            // Kartica s povedjo; po odgovoru dobi žig s pravilno oznako.
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp)
                    .background(Color.White, RoundedCornerShape(20.dp))
                    .border(3.dp, color, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "„${card.text}“",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (answered) {
                    val stampColor = verdictColor(verdict)
                    Text(
                        verdictLabel(verdict),
                        color = stampColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .scale(stampScale)
                            .rotate(-12f)
                            .border(3.dp, stampColor, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                VerdictButton("RESNIČNA", STMT_TRUE, !answered, Modifier.weight(1f)) { judge(STMT_TRUE) }
                VerdictButton("NERESNIČNA", STMT_FALSE, !answered, Modifier.weight(1f)) { judge(STMT_FALSE) }
            }
            Spacer(Modifier.height(12.dp))
            VerdictButton("NI IZJAVA", STMT_NONE, !answered, Modifier.fillMaxWidth()) { judge(STMT_NONE) }
        }

        val right = guessedRight
        if (right != null) {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(
                    (if (right) "Pravilno! " else "Ne čisto. ") + verdictSentence(verdict),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = dark,
                )
                Text(reasons[card.text] ?: defaultStatementReason(verdict), color = dark)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        guessedRight = null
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
private fun VerdictButton(label: String, verdict: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = verdictColor(verdict)),
        modifier = modifier.height(56.dp),
    ) { Text(label, fontWeight = FontWeight.Bold) }
}

private const val STMT_TRUE = "resnicna"
private const val STMT_FALSE = "neresnicna"
private const val STMT_NONE = "ni_izjava"
private val VERDICTS = setOf(STMT_TRUE, STMT_FALSE, STMT_NONE)

private fun verdictColor(verdict: String): Color = when (verdict) {
    STMT_TRUE -> GameColors.Correct
    STMT_FALSE -> GameColors.Wrong
    else -> Color(0xFF8E7CC3)
}

private fun verdictLabel(verdict: String): String = when (verdict) {
    STMT_TRUE -> "RESNIČNA"
    STMT_FALSE -> "NERESNIČNA"
    else -> "NI IZJAVA"
}

private fun verdictSentence(verdict: String): String = when (verdict) {
    STMT_TRUE -> "To je resnična izjava."
    STMT_FALSE -> "To je neresnična izjava."
    else -> "To ni izjava."
}

internal fun defaultStatementReason(verdict: String): String = when (verdict) {
    STMT_TRUE -> "Poved ima določeno logično vrednost in ta je resnična."
    STMT_FALSE -> "Poved ima določeno logično vrednost, a je neresnična."
    else -> "Vprašanja, ukazi in povedi s spremenljivko nimajo določene logične vrednosti."
}

/** Uporabi se, če naloga nima items, da igra vedno deluje. */
internal val DEFAULT_STATEMENTS = listOf(
    DragItem("7 je praštevilo.", STMT_TRUE),
    DragItem("2 + 2 = 5", STMT_FALSE),
    DragItem("Koliko je 3 · 4?", STMT_NONE),
    DragItem("Kvadrat ima 4 enake stranice.", STMT_TRUE),
    DragItem("x − 1 = 4", STMT_NONE),
    DragItem("Vsa praštevila so liha.", STMT_FALSE),
    DragItem("Reši enačbo!", STMT_NONE),
    DragItem("0 je sodo število.", STMT_TRUE),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun StatementDetectorPreview() {
    MaterialTheme {
        Surface {
            StatementDetectorGame(
                task = Task(id = "mat_logika_mnozice_igra_t1", type = "game", game = "detektor_izjav"),
                onFinish = {},
            )
        }
    }
}
