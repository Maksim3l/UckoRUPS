package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import kotlin.math.hypot
import kotlin.math.min

/**
 * Vennov diagram (game id "vennov_diagram") - matematika SŠ: Logika in množice.
 * Dve vrsti rund, premešani:
 *  - POBARVAJ: pokaže se izraz (npr. A ∩ B'), igralec s tapom pobarva prava območja diagrama.
 *  - ODNOS: podani sta množici A in B, igralec izbere njun odnos (A = B, A ⊂ B, B ⊂ A, se sekata, disjunktni).
 *    Po odgovoru se elementi narišejo v diagram, da se vidi, zakaj.
 *
 * Vsebina (config v JSON lekcije):
 *   "shade":     "A ∩ B:ab|A':b,o|..."  izraz : območja (a = samo A, ab = presek, b = samo B, o = zunaj)
 *   "relations": "1, 2;1, 2, 3|..."     elementi A ; elementi B (odgovor se izračuna sam)
 *   "seconds":   neobvezen čas igre v sekundah (privzeto 180)
 */
@Composable
fun VennGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val rounds = remember(task.id) { parseVennRounds(task.config).ifEmpty { DEFAULT_VENN_ROUNDS }.shuffled() }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 180 }

    val session = rememberGameSession(total = rounds.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var shaded by remember(task.id) { mutableStateOf(emptySet<VennRegion>()) }
    var guessedRight by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še odgovarja
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && guessedRight == null,
    ) { session.endNow() }

    if (session.isOver && guessedRight == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val current = rounds[round.coerceAtMost(rounds.lastIndex)]
    val answered = guessedRight != null

    fun judge(ok: Boolean) {
        if (ok) session.onCorrect() else session.onWrong()
        guessedRight = ok
    }

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Vennov diagram",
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

            when (current) {
                is VennRound.Shade -> {
                    Text("Pobarvaj območje", style = MaterialTheme.typography.titleMedium)
                    Text(current.expression, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = color)
                    Spacer(Modifier.height(12.dp))
                    VennDiagram(
                        shaded = shaded,
                        color = color,
                        correct = if (answered) current.regions else null,
                        onTap = if (answered) null else { region ->
                            shaded = if (region in shaded) shaded - region else shaded + region
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Tapni območje, da ga pobarvaš ali odbarvaš.", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    if (!answered) {
                        Button(
                            onClick = { judge(shaded == current.regions) },
                            enabled = shaded.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = color),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) { Text("PREVERI", fontWeight = FontWeight.Bold) }
                    }
                }

                is VennRound.Relation -> {
                    Text("V kakšnem odnosu sta množici?", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    SetCard("A", current.a, color)
                    Spacer(Modifier.height(8.dp))
                    SetCard("B", current.b, color)
                    Spacer(Modifier.height(16.dp))
                    if (answered) {
                        VennDiagram(shaded = emptySet(), color = color, elements = current.placement())
                    } else {
                        RELATION_ROWS.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                row.forEach { relation ->
                                    Button(
                                        onClick = { judge(relation == current.answer) },
                                        colors = ButtonDefaults.buttonColors(containerColor = color),
                                        modifier = Modifier.weight(1f).height(52.dp),
                                    ) { Text(relation.label, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }

        val right = guessedRight
        if (right != null) {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            val explanation = when (current) {
                is VennRound.Shade -> "Pravilna območja: " + VennRegion.entries.filter { it in current.regions }.joinToString(", ") { it.label } + "."
                is VennRound.Relation -> (if (right) "" else "Pravilno je ${current.answer.label}. ") + relationReason(current)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(if (right) "Pravilno!" else "Ne čisto.", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(explanation, color = dark)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        guessedRight = null
                        shaded = emptySet()
                        if (!session.isOver) round++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (right) GameColors.Correct else GameColors.Wrong),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("NAPREJ", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun SetCard(name: String, elements: List<String>, color: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(14.dp))
            .border(2.dp, color, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text("$name = {${elements.joinToString(", ")}}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Nariše univerzalno množico U in kroga A, B.
 * [shaded] so območja, ki jih je pobarval igralec; [correct] (po preverjanju) pokaže prava območja zeleno,
 * napačno pobarvana pa rdeče. [elements] izpiše elemente v območja (runda ODNOS).
 */
@Composable
private fun VennDiagram(
    shaded: Set<VennRegion>,
    color: Color,
    correct: Set<VennRegion>? = null,
    elements: Map<VennRegion, List<String>> = emptyMap(),
    onTap: ((VennRegion) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val tapModifier = if (onTap != null) {
        Modifier.pointerInput(onTap) {
            detectTapGestures { p ->
                val g = VennGeometry(size.width.toFloat(), size.height.toFloat())
                onTap(g.regionAt(p.x, p.y))
            }
        }
    } else Modifier

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(230.dp)
            .background(Color.White, RoundedCornerShape(12.dp))
            .semantics { contentDescription = "Vennov diagram z množicama A in B" }
            .then(tapModifier),
    ) {
        val g = VennGeometry(size.width, size.height)
        val circleA = Path().apply { addOval(Rect(Offset(g.cxA, g.cy), g.r)) }
        val circleB = Path().apply { addOval(Rect(Offset(g.cxB, g.cy), g.r)) }
        val universe = Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) }
        fun regionPath(region: VennRegion): Path = when (region) {
            VennRegion.ONLY_A -> Path.combine(PathOperation.Difference, circleA, circleB)
            VennRegion.BOTH -> Path.combine(PathOperation.Intersect, circleA, circleB)
            VennRegion.ONLY_B -> Path.combine(PathOperation.Difference, circleB, circleA)
            VennRegion.OUTSIDE -> Path.combine(PathOperation.Difference, universe, Path.combine(PathOperation.Union, circleA, circleB))
        }

        VennRegion.entries.forEach { region ->
            val fill = when {
                correct == null -> if (region in shaded) color.copy(alpha = 0.55f) else null
                region in correct -> GameColors.Correct.copy(alpha = 0.55f)
                region in shaded -> GameColors.Wrong.copy(alpha = 0.55f)
                else -> null
            }
            if (fill != null) drawPath(regionPath(region), fill)
        }

        val line = Color(0xFF444444)
        drawPath(universe, line, style = Stroke(width = 3.dp.toPx()))
        drawPath(circleA, line, style = Stroke(width = 3.dp.toPx()))
        drawPath(circleB, line, style = Stroke(width = 3.dp.toPx()))

        val labelStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = line)
        drawText(measurer, "U", topLeft = Offset(8.dp.toPx(), 4.dp.toPx()), style = labelStyle)
        drawText(measurer, "A", topLeft = Offset(g.cxA - g.r * 0.85f, g.cy - g.r * 1.0f), style = labelStyle)
        drawText(measurer, "B", topLeft = Offset(g.cxB + g.r * 0.65f, g.cy - g.r * 1.0f), style = labelStyle)

        // Elementi v območjih (runda ODNOS)
        val elementStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.Center)
        elements.forEach { (region, items) ->
            if (items.isEmpty()) return@forEach
            val maxWidth = if (region == VennRegion.OUTSIDE) size.width * 0.45f else g.r * 0.75f
            val layout = measurer.measure(items.joinToString(", "), elementStyle, constraints = Constraints(maxWidth = maxWidth.toInt()))
            val (x, y) = when (region) {
                VennRegion.ONLY_A -> g.cxA - g.r * 0.45f to g.cy
                VennRegion.BOTH -> (g.cxA + g.cxB) / 2 to g.cy
                VennRegion.ONLY_B -> g.cxB + g.r * 0.45f to g.cy
                VennRegion.OUTSIDE -> size.width - layout.size.width / 2f - 10.dp.toPx() to size.height - layout.size.height / 2f - 6.dp.toPx()
            }
            drawText(layout, topLeft = Offset(x - layout.size.width / 2f, y - layout.size.height / 2f))
        }
    }
}

/** Položaj krogov v diagramu širine [w] in višine [h]; ločeno od risanja, da se da preveriti s testom. */
internal class VennGeometry(w: Float, h: Float) {
    val r = min(w * 0.25f, h * 0.36f)
    val cy = h * 0.47f
    val cxA = w / 2 - r * 0.6f
    val cxB = w / 2 + r * 0.6f

    fun regionAt(x: Float, y: Float): VennRegion {
        val inA = hypot(x - cxA, y - cy) <= r
        val inB = hypot(x - cxB, y - cy) <= r
        return when {
            inA && inB -> VennRegion.BOTH
            inA -> VennRegion.ONLY_A
            inB -> VennRegion.ONLY_B
            else -> VennRegion.OUTSIDE
        }
    }
}

/** Štiri območja diagrama z dvema množicama; [code] je oznaka v JSON. */
enum class VennRegion(val code: String, val label: String) {
    ONLY_A("a", "samo v A"),
    BOTH("ab", "v A in v B"),
    ONLY_B("b", "samo v B"),
    OUTSIDE("o", "zunaj A in B");

    companion object {
        fun fromCode(code: String): VennRegion? = entries.firstOrNull { it.code == code.trim().lowercase() }
    }
}

enum class SetRelation(val label: String) {
    A_IN_B("A ⊂ B"),
    B_IN_A("B ⊂ A"),
    EQUAL("A = B"),
    INTERSECT("Se sekata"),
    DISJOINT("Disjunktni"),
}

private val RELATION_ROWS = listOf(
    listOf(SetRelation.A_IN_B, SetRelation.B_IN_A),
    listOf(SetRelation.EQUAL),
    listOf(SetRelation.INTERSECT, SetRelation.DISJOINT),
)

sealed interface VennRound {
    data class Shade(val expression: String, val regions: Set<VennRegion>) : VennRound

    data class Relation(val a: List<String>, val b: List<String>) : VennRound {
        val answer: SetRelation get() = relationOf(a.toSet(), b.toSet())

        /** Kateri elementi padejo v katero območje (za izris po odgovoru). */
        fun placement(): Map<VennRegion, List<String>> {
            val setB = b.toSet()
            val setA = a.toSet()
            return mapOf(
                VennRegion.ONLY_A to a.filter { it !in setB },
                VennRegion.BOTH to a.filter { it in setB },
                VennRegion.ONLY_B to b.filter { it !in setA },
            )
        }
    }
}

/** Odnos med množicama; enaki množici štejeta kot A = B (ne kot podmnožica). */
internal fun relationOf(a: Set<String>, b: Set<String>): SetRelation = when {
    a == b -> SetRelation.EQUAL
    b.containsAll(a) -> SetRelation.A_IN_B
    a.containsAll(b) -> SetRelation.B_IN_A
    a.any { it in b } -> SetRelation.INTERSECT
    else -> SetRelation.DISJOINT
}

private fun relationReason(r: VennRound.Relation): String {
    val common = r.a.filter { it in r.b.toSet() }
    return when (r.answer) {
        SetRelation.EQUAL -> "Množici imata natanko iste elemente."
        SetRelation.A_IN_B -> "Vsak element A je tudi v B, B pa ima še druge elemente."
        SetRelation.B_IN_A -> "Vsak element B je tudi v A, A pa ima še druge elemente."
        SetRelation.INTERSECT -> "Skupni elementi so {${common.joinToString(", ")}}, a nobena množica ni podmnožica druge."
        SetRelation.DISJOINT -> "Nimata nobenega skupnega elementa: A ∩ B = ∅."
    }
}

/** Prebere runde iz task.config. Pokvarjene runde (brez izraza, neznano območje, prazna množica) izpusti. */
internal fun parseVennRounds(config: Map<String, String>): List<VennRound> {
    val shade = config["shade"]?.split("|").orEmpty().mapNotNull { part ->
        val expression = part.substringBeforeLast(":", "").trim()
        val codes = part.substringAfterLast(":", "").split(",").filter { it.isNotBlank() }
        val regions = codes.mapNotNull { VennRegion.fromCode(it) }.toSet()
        if (expression.isEmpty() || regions.isEmpty() || regions.size != codes.size) null
        else VennRound.Shade(expression, regions)
    }
    val relations = config["relations"]?.split("|").orEmpty().mapNotNull { part ->
        val sets = part.split(";").map { s -> s.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
        if (sets.size != 2 || sets.any { it.isEmpty() }) null else VennRound.Relation(sets[0], sets[1])
    }
    return shade + relations
}

/** Uporabi se, če naloga nima config, da igra vedno deluje. */
internal val DEFAULT_VENN_ROUNDS: List<VennRound> = listOf(
    VennRound.Shade("A ∩ B", setOf(VennRegion.BOTH)),
    VennRound.Shade("A ∪ B", setOf(VennRegion.ONLY_A, VennRegion.BOTH, VennRegion.ONLY_B)),
    VennRound.Shade("A \\ B", setOf(VennRegion.ONLY_A)),
    VennRound.Relation(listOf("1", "2"), listOf("1", "2", "3")),
    VennRound.Relation(listOf("2", "4"), listOf("1", "3")),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun VennGamePreview() {
    MaterialTheme {
        Surface {
            VennGame(task = Task(id = "mat_logika_mnozice_venn_t1", type = "game", game = "vennov_diagram"), onFinish = {})
        }
    }
}
