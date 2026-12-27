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
 * Resničnostna tabela (game id "resnicnostna_tabela") - Bitna matematika: logična vrata,
 * in naprej diskretna matematika: implikacija, ekvivalenca, De Morganova zakona.
 *
 * Vsaka runda pokaže en logični izraz in prazno tabelo. Igralec s tapom nastavi izhodni bit
 * v vsaki vrstici, nato pritisne Preveri. Tabela se ovrednoti kot celota: prav je, ko so prave
 * vse vrstice, sicer se pokaže pravilni stolpec, da igralec vidi, katero vrstico je zgrešil.
 *
 * Vsebina (config v JSON lekcije):
 *   "expressions": "A IN B|NE A ALI B|A -> B"   izrazi, ločeni z |
 *   "seconds":     neobvezen čas igre v sekundah (privzeto 240)
 *
 * Zapis izrazov (vse oblike so enakovredne):
 *   negacija:    NE A   ¬A   !A   ~A   A'
 *   konjunkcija: A IN B    A ∧ B    A & B
 *   disjunkcija: A ALI B   A ∨ B    A | B
 *   ekskluzivni: A XOR B   A ⊕ B    A ^ B
 *   implikacija: A -> B    A → B    A => B
 *   ekvivalenca: A <-> B   A ↔ B    A <=> B
 * Spremenljivke so A, B in C, torej največ 8 vrstic, kar gre še na telefon.
 */
@Composable
fun TruthTableGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) {
        parseTruthRounds(task.config).ifEmpty { DEFAULT_TRUTH_ROUNDS }.shuffled()
    }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 240 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    val current = rounds[round.coerceAtMost(rounds.lastIndex)]
    var filled by remember(task.id, round) { mutableStateOf(List<Boolean?>(current.rows.size) { null }) }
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

    val allFilled = filled.none { it == null }
    val wasRight = checked && truthTableIsCorrect(current, filled)

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Resničnostna tabela",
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
            Spacer(Modifier.height(8.dp))
            Text(
                task.prompt.ifBlank { "Izpolni stolpec izraza." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            // Izraz te runde, v zapisu, kot je napisan v lekciji.
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(color.copy(alpha = 0.12f))
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(current.label, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = color)
            }
            Spacer(Modifier.height(16.dp))

            TruthTable(
                round = current,
                filled = filled,
                checked = checked,
                color = color,
                onToggle = { index ->
                    if (!checked) {
                        filled = filled.toMutableList().also { it[index] = it[index] != true }
                    }
                },
            )

            if (checked) {
                Spacer(Modifier.height(16.dp))
                Text(
                    if (wasRight) "Tabela je pravilna." else "Pravilni stolpec je ob tvojem.",
                    color = if (wasRight) GameColors.Correct else GameColors.Wrong,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Button(
            onClick = {
                if (!checked) {
                    checked = true
                    if (truthTableIsCorrect(current, filled)) session.onCorrect() else session.onWrong()
                } else if (round >= rounds.lastIndex) {
                    onFinish(session.result())
                } else {
                    round++
                    checked = false
                }
            },
            enabled = checked || allFilled,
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

/** Tabela: glava s spremenljivkami in izrazom, pod njo ena vrstica na kombinacijo vhodov. */
@Composable
private fun TruthTable(
    round: TruthRound,
    filled: List<Boolean?>,
    checked: Boolean,
    color: Color,
    onToggle: (Int) -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outline
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, outline, RoundedCornerShape(14.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(color.copy(alpha = 0.18f))
                .padding(vertical = 10.dp),
        ) {
            round.variables.forEach { name ->
                HeaderCell(name.toString(), Modifier.weight(1f))
            }
            HeaderCell(round.label, Modifier.weight(1.6f))
            // Stolpec s pravim odgovorom je nekoliko sirsi, da se beseda izpise v eni vrstici.
            if (checked) HeaderCell("pravilno", Modifier.weight(1.2f))
        }
        round.rows.forEachIndexed { index, row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        if (index % 2 == 0) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.inputs.forEach { value ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            if (value) "1" else "0",
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Box(Modifier.weight(1.6f), contentAlignment = Alignment.Center) {
                    OutputCell(
                        value = filled.getOrNull(index),
                        state = when {
                            !checked -> CellState.OPEN
                            filled.getOrNull(index) == row.output -> CellState.RIGHT
                            else -> CellState.WRONG
                        },
                        color = color,
                        rowNumber = index + 1,
                        onClick = { onToggle(index) },
                    )
                }
                if (checked) {
                    // Ista teza kot glava tega stolpca, sicer se stolpca razideta.
                    Box(Modifier.weight(1.2f), contentAlignment = Alignment.Center) {
                        Text(
                            if (row.output) "1" else "0",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = GameColors.Correct,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

private enum class CellState { OPEN, RIGHT, WRONG }

/** Tapni, da preklopiš bit. Prazna celica je "?", dokler je igralec ne nastavi. */
@Composable
private fun OutputCell(
    value: Boolean?,
    state: CellState,
    color: Color,
    rowNumber: Int,
    onClick: () -> Unit,
) {
    val tone = when (state) {
        CellState.OPEN -> color
        CellState.RIGHT -> GameColors.Correct
        CellState.WRONG -> GameColors.Wrong
    }
    val label = when (value) {
        null -> "?"
        true -> "1"
        false -> "0"
    }
    Box(
        Modifier
            .width(64.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (value == null) Color.Transparent else tone.copy(alpha = 0.18f))
            .border(1.5.dp, tone.copy(alpha = if (value == null) 0.5f else 1f), RoundedCornerShape(10.dp))
            .clickable(enabled = state == CellState.OPEN, onClick = onClick)
            .semantics { contentDescription = "Vrstica $rowNumber, izhod $label" },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = tone)
    }
}

/* ---------------------------------------------------------------------------------------------
 * Logika: razbor izrazov, vrednotenje in sestava tabele. Brez Compose, da se da testirati.
 * ------------------------------------------------------------------------------------------- */

/** Dvočlenski operatorji; negacija je enočlenska in ima svoj vozel. */
enum class BoolOp { AND, OR, XOR, IMPLIES, IFF }

/** Drevo logičnega izraza. */
sealed interface BoolExpr {
    data class Var(val name: Char) : BoolExpr
    data class Not(val inner: BoolExpr) : BoolExpr
    data class Bin(val op: BoolOp, val left: BoolExpr, val right: BoolExpr) : BoolExpr
}

/** Spremenljivke v izrazu, po abecedi, da je vrstni red stolpcev vedno enak. */
fun BoolExpr.variables(): List<Char> = when (this) {
    is BoolExpr.Var -> listOf(name)
    is BoolExpr.Not -> inner.variables()
    is BoolExpr.Bin -> (left.variables() + right.variables())
}.distinct().sorted()

fun BoolExpr.eval(values: Map<Char, Boolean>): Boolean = when (this) {
    is BoolExpr.Var -> values[name] == true
    is BoolExpr.Not -> !inner.eval(values)
    is BoolExpr.Bin -> {
        val a = left.eval(values)
        val b = right.eval(values)
        when (op) {
            BoolOp.AND -> a && b
            BoolOp.OR -> a || b
            BoolOp.XOR -> a != b
            BoolOp.IMPLIES -> !a || b
            BoolOp.IFF -> a == b
        }
    }
}

/** Ena vrstica tabele: vhodi po vrsti spremenljivk in pravi izhod. */
data class TruthRow(val inputs: List<Boolean>, val output: Boolean)

/** Ena runda: izraz, kot je zapisan v lekciji, njegove spremenljivke in cela tabela. */
data class TruthRound(val label: String, val variables: List<Char>, val rows: List<TruthRow>)

/** Je igralčev stolpec enak pravemu? Nedotaknjena celica šteje kot napaka. */
fun truthTableIsCorrect(round: TruthRound, filled: List<Boolean?>): Boolean =
    round.rows.size == filled.size && round.rows.indices.all { filled[it] == round.rows[it].output }

/**
 * Tabela izraza: vrstice tečejo od samih ničel do samih enic, prva spremenljivka je najtežji bit
 * (A B: 00, 01, 10, 11), tako kot v zapiskih s predavanj.
 */
fun truthTableOf(label: String, expr: BoolExpr): TruthRound {
    val variables = expr.variables()
    val rows = (0 until (1 shl variables.size)).map { mask ->
        val inputs = variables.indices.map { i ->
            (mask shr (variables.size - 1 - i)) and 1 == 1
        }
        TruthRow(inputs = inputs, output = expr.eval(variables.zip(inputs).toMap()))
    }
    return TruthRound(label = label.trim(), variables = variables, rows = rows)
}

/**
 * Runde iz configa. Izraz, ki se ne razbere ali nima 1 do 3 spremenljivk, se tiho izpusti,
 * da ena tipkarska napaka v lekciji ne podre cele igre; ContentValidationTest jo ujame prej.
 */
fun parseTruthRounds(config: Map<String, String>): List<TruthRound> =
    config["expressions"].orEmpty()
        .split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { text ->
            parseBoolExpr(text)?.let { expr ->
                truthTableOf(text, expr).takeIf { it.variables.size in 1..3 }
            }
        }

/**
 * Rezerva, kadar lekcija ne pove izrazov: osnovna vrata, ki jih uči poglavje.
 * Lazy, ker razbor potrebuje WORD_OPERATORS, ta pa je deklariran nižje v datoteki.
 */
val DEFAULT_TRUTH_ROUNDS: List<TruthRound> by lazy {
    listOf("NE A", "A IN B", "A ALI B", "NE (A IN B)", "NE A ALI NE B", "A XOR B")
        .mapNotNull { text -> parseBoolExpr(text)?.let { truthTableOf(text, it) } }
}

/* --- razbor ------------------------------------------------------------------------------- */

private sealed interface Token {
    data class Variable(val name: Char) : Token
    data class Operator(val op: BoolOp) : Token
    data object Not : Token
    data object PostfixNot : Token
    data object Open : Token
    data object Close : Token
}

/** Besedni operatorji; preverjeni pred spremenljivkami, da se ALI ne prebere kot A. */
private val WORD_OPERATORS = mapOf(
    "NE" to Token.Not,
    "IN" to Token.Operator(BoolOp.AND),
    "ALI" to Token.Operator(BoolOp.OR),
    "XOR" to Token.Operator(BoolOp.XOR),
)

private fun tokenize(text: String): List<Token>? {
    val source = text.uppercase()
    val tokens = mutableListOf<Token>()
    var i = 0
    while (i < source.length) {
        val c = source[i]
        when {
            c.isWhitespace() -> i++
            source.startsWith("<->", i) || source.startsWith("<=>", i) -> {
                tokens += Token.Operator(BoolOp.IFF); i += 3
            }
            source.startsWith("->", i) || source.startsWith("=>", i) -> {
                tokens += Token.Operator(BoolOp.IMPLIES); i += 2
            }
            c == '↔' || c == '⇔' -> { tokens += Token.Operator(BoolOp.IFF); i++ }
            c == '→' || c == '⇒' -> { tokens += Token.Operator(BoolOp.IMPLIES); i++ }
            c == '∧' || c == '&' -> { tokens += Token.Operator(BoolOp.AND); i++ }
            c == '∨' || c == '|' -> { tokens += Token.Operator(BoolOp.OR); i++ }
            c == '⊕' || c == '^' -> { tokens += Token.Operator(BoolOp.XOR); i++ }
            c == '¬' || c == '!' || c == '~' -> { tokens += Token.Not; i++ }
            c == '\'' -> { tokens += Token.PostfixNot; i++ }
            c == '(' -> { tokens += Token.Open; i++ }
            c == ')' -> { tokens += Token.Close; i++ }
            c in 'A'..'Z' -> {
                // Najprej besedni operator, da se ALI ne prebere kot spremenljivka A, sicer spremenljivka.
                val word = source.substring(i).takeWhile { it in 'A'..'Z' }
                val operator = WORD_OPERATORS.entries.firstOrNull { word.startsWith(it.key) }
                when {
                    operator != null -> { tokens += operator.value; i += operator.key.length }
                    c in 'A'..'C' -> { tokens += Token.Variable(c); i++ }
                    else -> return null
                }
            }
            else -> return null
        }
    }
    return tokens.takeIf { it.isNotEmpty() }
}

private class Parser(private val tokens: List<Token>) {
    private var at = 0
    private fun peek(): Token? = tokens.getOrNull(at)
    private fun take(): Token? = tokens.getOrNull(at)?.also { at++ }

    fun parse(): BoolExpr? {
        val expr = iff() ?: return null
        return if (at == tokens.size) expr else null
    }

    // Prednost, od najšibkejše: <-> , -> , ALI / XOR , IN , NE , spremenljivka.
    private fun iff(): BoolExpr? = binary(setOf(BoolOp.IFF)) { implies() }

    private fun implies(): BoolExpr? {
        val left = or() ?: return null
        val next = peek()
        if (next is Token.Operator && next.op == BoolOp.IMPLIES) {
            take()
            // Implikacija je desno asociativna: A -> B -> C je A -> (B -> C).
            val right = implies() ?: return null
            return BoolExpr.Bin(BoolOp.IMPLIES, left, right)
        }
        return left
    }

    private fun or(): BoolExpr? = binary(setOf(BoolOp.OR, BoolOp.XOR)) { and() }

    private fun and(): BoolExpr? = binary(setOf(BoolOp.AND)) { unary() }

    private fun binary(ops: Set<BoolOp>, next: () -> BoolExpr?): BoolExpr? {
        var left = next() ?: return null
        while (true) {
            val token = peek()
            if (token is Token.Operator && token.op in ops) {
                take()
                val right = next() ?: return null
                left = BoolExpr.Bin(token.op, left, right)
            } else {
                return left
            }
        }
    }

    private fun unary(): BoolExpr? {
        if (peek() is Token.Not) {
            take()
            return unary()?.let { BoolExpr.Not(it) }
        }
        return postfix()
    }

    private fun postfix(): BoolExpr? {
        var expr = atom() ?: return null
        while (peek() is Token.PostfixNot) {
            take()
            expr = BoolExpr.Not(expr)
        }
        return expr
    }

    private fun atom(): BoolExpr? = when (val token = take()) {
        is Token.Variable -> BoolExpr.Var(token.name)
        is Token.Open -> iff()?.takeIf { take() is Token.Close }
        else -> null
    }
}

/** Razbere izraz; null, kadar zapis ni veljaven. */
fun parseBoolExpr(text: String): BoolExpr? = tokenize(text)?.let { Parser(it).parse() }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TruthTableGamePreview() {
    MaterialTheme {
        Surface(Modifier.fillMaxWidth()) {
            TruthTableGame(
                task = Task(
                    id = "bit_logicna_vrata_tabela_t1",
                    type = "game",
                    game = "resnicnostna_tabela",
                    prompt = "Izpolni stolpec izraza.",
                    config = mapOf("expressions" to "NE (A IN B)|A ALI NE B|A -> B"),
                ),
                onFinish = {},
            )
        }
    }
}
