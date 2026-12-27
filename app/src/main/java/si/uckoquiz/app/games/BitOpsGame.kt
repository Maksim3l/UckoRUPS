package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
 * Bitne operacije (game id "bitne_operacije") - Bitna matematika: operacije nad bajti.
 *
 * Runda pokaže en ali dva bajta, zapisana desetiško in po bitih, ter operacijo. Igralec s tapom
 * nastavi osem bitov rezultata. Vrata IN, ALI in NE pozna že iz prejšnjih lekcij, tu jih uporabi
 * na celem bajtu naenkrat, dodana pa sta še XOR in zamika v levo in desno.
 *
 * Vsebina (config v JSON lekcije):
 *   "rounds":  "IN:12:10|XOR:255:15|NE:5|<<:3:2|>>:200:3"   operacija : prvi bajt : drugi bajt
 *   "seconds": neobvezen čas igre v sekundah (privzeto 300)
 *
 * NE ima en sam operand, zamika pa kot drugi operand vzameta število mest (0 do 7).
 * Vrednosti so bajti, torej 0 do 255; kar pri zamiku v levo pade čez rob, se izgubi.
 */
@Composable
fun BitOpsGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) {
        parseBitRounds(task.config).ifEmpty { DEFAULT_BIT_ROUNDS }.shuffled()
    }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 300 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    val current = rounds[round.coerceAtMost(rounds.lastIndex)]
    var bits by remember(task.id, round) { mutableStateOf(List(BYTE_BITS) { false }) }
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

    val expected = current.result()
    val typedValue = valueOfBits(bits)
    val wasRight = checked && typedValue == expected

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Bitne operacije",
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
                task.prompt.ifBlank { "Nastavi bite rezultata." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))

            // Operanda in operacija, vsak bajt desetiško in po bitih.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(color.copy(alpha = 0.10f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ByteRow(label = current.a.toString(), bits = bitsOf(current.a), color = color, editable = false)
                Spacer(Modifier.height(10.dp))
                Text(
                    current.operationLabel(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
                if (current.op.hasSecondByte) {
                    Spacer(Modifier.height(10.dp))
                    ByteRow(label = current.b.toString(), bits = bitsOf(current.b), color = color, editable = false)
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(color.copy(alpha = 0.4f)),
                )
                Spacer(Modifier.height(14.dp))
                ByteRow(
                    label = if (checked || typedValue > 0) typedValue.toString() else "?",
                    bits = bits,
                    color = when {
                        !checked -> color
                        wasRight -> GameColors.Correct
                        else -> GameColors.Wrong
                    },
                    editable = !checked,
                    onToggle = { index ->
                        bits = bits.toMutableList().also { it[index] = !it[index] }
                    },
                )
            }

            if (checked && !wasRight) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Pravilno: $expected  (${bitsOf(expected).joinToString("") { if (it) "1" else "0" }})",
                    color = GameColors.Correct,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Button(
            onClick = {
                if (!checked) {
                    checked = true
                    if (typedValue == expected) session.onCorrect() else session.onWrong()
                } else if (round >= rounds.lastIndex) {
                    onFinish(session.result())
                } else {
                    round++
                }
            },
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

/** En bajt: desetiška vrednost levo, osem bitov desno, od najtežjega proti najlažjemu. */
@Composable
private fun ByteRow(
    label: String,
    bits: List<Boolean>,
    color: Color,
    editable: Boolean,
    onToggle: (Int) -> Unit = {},
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(52.dp), contentAlignment = Alignment.CenterEnd) {
            Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(Modifier.width(10.dp))
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            bits.forEachIndexed { index, on ->
                BitCell(
                    on = on,
                    color = color,
                    editable = editable,
                    index = index,
                    modifier = Modifier.weight(1f),
                ) { onToggle(index) }
            }
        }
    }
}

@Composable
private fun BitCell(
    on: Boolean,
    color: Color,
    editable: Boolean,
    index: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val weight = 1 shl (BYTE_BITS - 1 - index)
    Box(
        modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) color.copy(alpha = 0.30f) else Color.Transparent)
            .border(1.dp, color.copy(alpha = if (editable) 0.6f else 0.35f), RoundedCornerShape(8.dp))
            .clickable(enabled = editable, onClick = onClick)
            .semantics { contentDescription = "Bit z utežjo $weight, ${if (on) "ena" else "nič"}" },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (on) "1" else "0", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

/* ---------------------------------------------------------------------------------------------
 * Logika: biti bajta, operacije in razbor rund. Brez Compose, da se da testirati.
 * ------------------------------------------------------------------------------------------- */

/** Širina bajta; igra dela samo z osmimi biti, ker jih toliko gre v vrsto na telefonu. */
const val BYTE_BITS = 8

/** Največja vrednost bajta. */
const val BYTE_MAX = 255

/** Bitne operacije, ki jih igra pozna. */
enum class BitOp(val label: String, val hasSecondByte: Boolean) {
    AND("IN", true),
    OR("ALI", true),
    XOR("XOR", true),
    NOT("NE", false),
    SHL("<<", false),
    SHR(">>", false),
}

/** Zapisi, ki jih sprejmemo v lekciji; isti operator ima lahko več imen. */
private val BIT_OP_NAMES: Map<String, BitOp> = mapOf(
    "IN" to BitOp.AND, "AND" to BitOp.AND, "&" to BitOp.AND,
    "ALI" to BitOp.OR, "OR" to BitOp.OR, "|" to BitOp.OR,
    "XOR" to BitOp.XOR, "^" to BitOp.XOR,
    "NE" to BitOp.NOT, "NOT" to BitOp.NOT, "~" to BitOp.NOT,
    "<<" to BitOp.SHL, "SHL" to BitOp.SHL,
    ">>" to BitOp.SHR, "SHR" to BitOp.SHR,
)

/** Biti vrednosti, od najtežjega proti najlažjemu, vedno osem. */
fun bitsOf(value: Int): List<Boolean> =
    (BYTE_BITS - 1 downTo 0).map { (value shr it) and 1 == 1 }

/** Vrednost iz bitov, od najtežjega proti najlažjemu. */
fun valueOfBits(bits: List<Boolean>): Int =
    bits.fold(0) { total, on -> (total shl 1) or if (on) 1 else 0 }

/** Ena runda: operacija in en ali dva operanda. Pri zamikih je [b] število mest. */
data class BitRound(val op: BitOp, val a: Int, val b: Int = 0)

/** Kako se operacija pokaže nad drugim operandom. */
fun BitRound.operationLabel(): String = when (op) {
    BitOp.NOT -> "NE"
    BitOp.SHL -> "<< $b"
    BitOp.SHR -> ">> $b"
    else -> op.label
}

/** Rezultat runde, vedno obrezan na bajt. */
fun BitRound.result(): Int = when (op) {
    BitOp.AND -> a and b
    BitOp.OR -> a or b
    BitOp.XOR -> a xor b
    BitOp.NOT -> a.inv() and BYTE_MAX
    BitOp.SHL -> (a shl b) and BYTE_MAX
    BitOp.SHR -> (a and BYTE_MAX) shr b
} and BYTE_MAX

/**
 * Runde iz configa. Runda z neznano operacijo, operandom izven bajta ali zamikom izven 0 do 7
 * se izpusti; ContentValidationTest jo ujame prej.
 */
fun parseBitRounds(config: Map<String, String>): List<BitRound> =
    config["rounds"].orEmpty()
        .split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { parseBitRound(it) }

/** Ena runda iz zapisa "IN:12:10"; null, kadar zapis ni veljaven. */
fun parseBitRound(text: String): BitRound? {
    val bits = text.split(":").map { it.trim() }
    val op = BIT_OP_NAMES[bits.getOrNull(0)?.uppercase()] ?: return null
    val a = bits.getOrNull(1)?.toIntOrNull() ?: return null
    if (a !in 0..BYTE_MAX) return null
    return when {
        op == BitOp.NOT -> if (bits.size == 2) BitRound(op, a) else null
        op == BitOp.SHL || op == BitOp.SHR -> {
            val places = bits.getOrNull(2)?.toIntOrNull() ?: return null
            if (bits.size == 3 && places in 0 until BYTE_BITS) BitRound(op, a, places) else null
        }
        else -> {
            val b = bits.getOrNull(2)?.toIntOrNull() ?: return null
            if (bits.size == 3 && b in 0..BYTE_MAX) BitRound(op, a, b) else null
        }
    }
}

/** Rezerva, kadar lekcija ne pove rund: po ena runda na operacijo. */
val DEFAULT_BIT_ROUNDS: List<BitRound> = listOf(
    BitRound(BitOp.AND, 12, 10),
    BitRound(BitOp.OR, 12, 10),
    BitRound(BitOp.XOR, 255, 15),
    BitRound(BitOp.NOT, 5),
    BitRound(BitOp.SHL, 3, 2),
    BitRound(BitOp.SHR, 200, 3),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BitOpsGamePreview() {
    MaterialTheme {
        Surface(Modifier.fillMaxWidth()) {
            BitOpsGame(
                task = Task(
                    id = "bit_bitne_operacije_igra_t1",
                    type = "game",
                    game = "bitne_operacije",
                    prompt = "Nastavi bite rezultata.",
                    config = mapOf("rounds" to "IN:12:10|XOR:255:15|NE:5"),
                ),
                onFinish = {},
            )
        }
    }
}
