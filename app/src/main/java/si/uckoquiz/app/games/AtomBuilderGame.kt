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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import si.uckoquiz.app.domain.Task
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.random.Random
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Sestavi atom (game id "sestavi_atom") - naravoslovje SŠ: Zgradba atoma in periodni sistem.
 * Pokaže se zapis delca (npr. ²³Na⁺). Igralec z gumbi + / − doda protone, nevtrone in elektrone,
 * model atoma (jedro + elektronske lupine) se sproti riše. PREVERI primerja število delcev s ciljem.
 * Težavnost raste: najprej nevtralni atomi, nato ioni. NAMIG pokaže vrstno število Z,
 * a pravilen odgovor potem prinese manj točk. Gumb + / − se ob držanju ponavlja.
 *
 * Vsebina (config v JSON lekcije):
 *   "targets": "Na:23:1|O:16:-2|C:14:0|..."  simbol : masno število : naboj (0 = nevtralen atom)
 *              simboli so elementi od H do Ca (vrstno število 1–20)
 *   "seconds": neobvezen čas igre v sekundah (privzeto 240)
 */
@Composable
fun AtomBuilderGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val targets = remember(task.id) { orderByDifficulty(parseAtomTargets(task.config).ifEmpty { DEFAULT_ATOM_TARGETS }) }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 240 }

    val session = rememberGameSession(total = targets.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var protons by remember(task.id) { mutableIntStateOf(0) }
    var neutrons by remember(task.id) { mutableIntStateOf(0) }
    var electrons by remember(task.id) { mutableIntStateOf(0) }
    var guessedRight by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = še sestavlja
    var hintUsed by remember(task.id) { mutableStateOf(false) }
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && guessedRight == null,
    ) { session.endNow() }

    if (session.isOver && guessedRight == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    val target = targets[round.coerceAtMost(targets.lastIndex)]
    val built = Particles(protons, neutrons, electrons)
    val answered = guessedRight != null

    fun check() {
        if (answered) return
        val ok = built == target.particles()
        if (ok) session.onCorrect(pointsFor(hintUsed)) else session.onWrong()
        guessedRight = ok
    }

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Sestavi atom",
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
                task.prompt.ifBlank { "Sestavi delec s pravim številom protonov, nevtronov in elektronov." },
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
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Sestavi:", color = Color.Gray)
                    Text(target.notation(), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = color)
                    Text(target.description(), fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "Delec ${round + 1} od ${targets.size}",
                        color = color,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (hintUsed || answered) {
                        // Po namigu (ali po odgovoru) je Z viden kot v periodnem sistemu.
                        Text(
                            "Z = ${target.element.number}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .background(Color(0xFFFFF3C4), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    } else {
                        OutlinedButton(onClick = { hintUsed = true }) {
                            Text("💡 Namig (Z)", fontWeight = FontWeight.Bold)
                        }
                        Text("pravilno: $HINT_POINTS namesto $FULL_POINTS točk", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }

            AtomModel(
                particles = built,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )

            BuiltSummary(built)
            Spacer(Modifier.height(8.dp))

            // Po odgovoru se gumbi skrijejo, da ima model atoma ob razlagi več prostora.
            if (!answered) {
                ParticleCounter("Protoni p⁺", protons, MAX_PROTONS, PROTON) { protons = it }
                ParticleCounter("Nevtroni n⁰", neutrons, MAX_NEUTRONS, NEUTRON) { neutrons = it }
                ParticleCounter("Elektroni e⁻", electrons, MAX_ELECTRONS, ELECTRON) { electrons = it }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { check() },
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("PREVERI", fontWeight = FontWeight.Bold) }
            }
        }

        val right = guessedRight
        if (right != null) {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            val goal = target.particles()
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
            ) {
                Text(
                    if (right) "Pravilno!" else "Ne čisto.",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = dark,
                )
                Text(
                    "${target.notation()}: ${goal.protons} p⁺, ${goal.neutrons} n⁰, ${goal.electrons} e⁻",
                    fontWeight = FontWeight.Bold,
                    color = dark,
                )
                Text(target.explain(), color = dark)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        guessedRight = null
                        hintUsed = false
                        protons = 0
                        neutrons = 0
                        electrons = 0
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

/** Bohrov model: jedro s protoni in nevtroni, okoli njega lupine z elektroni (2, 8, 8, ...). */
@Composable
private fun AtomModel(particles: Particles, modifier: Modifier = Modifier) {
    val shells = shellsFor(particles.electrons)
    Canvas(
        modifier.semantics {
            contentDescription = "Model atoma: ${particles.protons} protonov, ${particles.neutrons} nevtronov, " +
                "${particles.electrons} elektronov, lupine ${shells.joinToString(", ")}"
        }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = min(size.width, size.height) / 2f - 8f
        val nucleusRadius = maxRadius * 0.28f
        val ringCount = maxOf(shells.size, 1)
        val ringStep = (maxRadius - nucleusRadius) / ringCount

        // Lupine in elektroni na njih.
        shells.forEachIndexed { i, count ->
            val r = nucleusRadius + ringStep * (i + 1)
            drawCircle(Color(0xFFB0BEC5), radius = r, center = center, style = Stroke(width = 2f))
            repeat(count) { k ->
                val angle = 2 * PI * k / count - PI / 2
                drawCircle(
                    ELECTRON,
                    radius = 7f,
                    center = Offset(center.x + r * cos(angle).toFloat(), center.y + r * sin(angle).toFloat()),
                )
            }
        }

        // Jedro: protoni in nevtroni premešani v spirali, da je videti kot kepa.
        val nucleons = particles.protons + particles.neutrons
        if (nucleons == 0) {
            drawCircle(Color(0xFFE0E0E0), radius = nucleusRadius * 0.4f, center = center, style = Stroke(width = 2f))
        } else {
            val dot = (nucleusRadius / sqrt(nucleons.toFloat()) * 0.9f).coerceIn(3f, 14f)
            nucleusLayout(particles.protons, particles.neutrons).forEachIndexed { i, isProton ->
                val dist = if (nucleons == 1) 0f else nucleusRadius * sqrt((i + 0.5f) / nucleons)
                val angle = i * GOLDEN_ANGLE
                drawCircle(
                    if (isProton) PROTON else NEUTRON,
                    radius = dot,
                    center = Offset(center.x + dist * cos(angle).toFloat(), center.y + dist * sin(angle).toFloat()),
                )
            }
        }
    }
}

@Composable
private fun BuiltSummary(built: Particles) {
    val element = elementByNumber(built.protons)
    Row(
        Modifier
            .fillMaxWidth()
            .background(GameColors.Surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(element?.let { "${it.symbol} · ${it.name}" } ?: "ni elementa", fontWeight = FontWeight.Bold)
        Text("A = ${built.massNumber}")
        Text("naboj ${chargeLabel(built.charge)}")
    }
}

@Composable
private fun ParticleCounter(label: String, value: Int, max: Int, dotColor: Color, onChange: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
        HoldCounterButton("−", "$label manj", enabled = value > 0) { onChange((value - 1).coerceAtLeast(0)) }
        Text(
            "$value",
            Modifier
                .width(44.dp)
                .border(2.dp, dotColor, RoundedCornerShape(8.dp))
                .padding(vertical = 4.dp),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        HoldCounterButton("+", "$label več", enabled = value < max) { onChange((value + 1).coerceAtMost(max)) }
    }
}

/** Okrogel gumb: tap doda 1, ob držanju po kratkem premoru šteje hitro naprej. */
@Composable
internal fun HoldCounterButton(label: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val scope = rememberCoroutineScope()
    val click by rememberUpdatedState(onClick)
    val isEnabled by rememberUpdatedState(enabled)
    Box(
        Modifier
            .padding(horizontal = 6.dp)
            .size(44.dp)
            .clip(CircleShape)
            .background(if (enabled) Color(0xFF546E7A) else Color(0xFFE6E1E1))
            .semantics {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    if (!isEnabled) return@detectTapGestures
                    val repeat = scope.launch {
                        click()
                        delay(HOLD_START_MS)
                        while (isActive && isEnabled) {
                            click()
                            delay(HOLD_REPEAT_MS)
                        }
                    }
                    tryAwaitRelease()
                    repeat.cancel()
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (enabled) Color.White else Color(0xFFB0A8A8))
    }
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

data class Element(val number: Int, val symbol: String, val name: String)

data class Particles(val protons: Int, val neutrons: Int, val electrons: Int) {
    val massNumber: Int get() = protons + neutrons
    val charge: Int get() = protons - electrons
}

/** En cilj igre: element (po simbolu), masno število in naboj. */
data class AtomTarget(val symbol: String, val massNumber: Int, val charge: Int) {
    val element: Element get() = elementBySymbol(symbol) ?: error("Neznan element $symbol")

    fun particles(): Particles {
        val z = element.number
        return Particles(protons = z, neutrons = massNumber - z, electrons = z - charge)
    }

    /** Npr. ²³Na⁺ ali ¹⁶O²⁻. */
    fun notation(): String = superscript(massNumber.toString()) + symbol + chargeSuperscript(charge)

    fun description(): String = when {
        charge == 0 -> "atom (${element.name})"
        charge > 0 -> "kation (${element.name})"
        else -> "anion (${element.name})"
    }

    fun explain(): String {
        val p = particles()
        val base = "Vrstno število ${element.symbol} je ${p.protons}, torej ima ${p.protons} p⁺. " +
            "Nevtronov je A − Z = $massNumber − ${p.protons} = ${p.neutrons}."
        val e = when {
            charge == 0 -> " Atom je nevtralen, zato ima enako e⁻ kot p⁺: ${p.electrons} e⁻."
            charge > 0 -> " Naboj $charge+ pomeni, da je oddal $charge e⁻: ${p.protons} − $charge = ${p.electrons}."
            else -> " Naboj ${-charge}− pomeni, da je sprejel ${-charge} e⁻: ${p.protons} + ${-charge} = ${p.electrons}."
        }
        return base + e
    }
}

/** Elementi 1–20 (do kalcija), dovolj za lupinski model 2, 8, 8, 2. */
val ELEMENTS: List<Element> = listOf(
    Element(1, "H", "vodik"), Element(2, "He", "helij"), Element(3, "Li", "litij"), Element(4, "Be", "berilij"),
    Element(5, "B", "bor"), Element(6, "C", "ogljik"), Element(7, "N", "dušik"), Element(8, "O", "kisik"),
    Element(9, "F", "fluor"), Element(10, "Ne", "neon"), Element(11, "Na", "natrij"), Element(12, "Mg", "magnezij"),
    Element(13, "Al", "aluminij"), Element(14, "Si", "silicij"), Element(15, "P", "fosfor"), Element(16, "S", "žveplo"),
    Element(17, "Cl", "klor"), Element(18, "Ar", "argon"), Element(19, "K", "kalij"), Element(20, "Ca", "kalcij"),
)

fun elementBySymbol(symbol: String): Element? = ELEMENTS.firstOrNull { it.symbol == symbol.trim() }
fun elementByNumber(z: Int): Element? = ELEMENTS.firstOrNull { it.number == z }

/** Razporeditev elektronov po lupinah za prvih 20 elementov: 2, 8, 8, ostalo v 4. lupino. */
fun shellsFor(electrons: Int): List<Int> {
    val caps = listOf(2, 8, 8, Int.MAX_VALUE)
    val shells = mutableListOf<Int>()
    var left = electrons.coerceAtLeast(0)
    for (cap in caps) {
        if (left == 0) break
        val n = min(left, cap)
        shells += n
        left -= n
    }
    return shells
}

/**
 * "Na:23:1|O:16:-2" -> seznam ciljev. Napačni deli (neznan simbol, A < Z, negativno št. elektronov,
 * preveč delcev za igro) se izpustijo, da igra vedno deluje.
 */
fun parseAtomTargets(config: Map<String, String>): List<AtomTarget> =
    config["targets"].orEmpty().split("|").mapNotNull { part ->
        val bits = part.split(":").map { it.trim() }
        if (bits.size != 3) return@mapNotNull null
        val element = elementBySymbol(bits[0]) ?: return@mapNotNull null
        val mass = bits[1].toIntOrNull() ?: return@mapNotNull null
        val charge = bits[2].removePrefix("+").toIntOrNull() ?: return@mapNotNull null
        val target = AtomTarget(element.symbol, mass, charge)
        val p = target.particles()
        if (p.neutrons < 0 || p.neutrons > MAX_NEUTRONS || p.electrons < 0 || p.electrons > MAX_ELECTRONS) null else target
    }

fun chargeLabel(charge: Int): String = when {
    charge == 0 -> "0"
    charge > 0 -> "$charge+"
    else -> "${-charge}−"
}

internal fun chargeSuperscript(charge: Int): String = when {
    charge == 0 -> ""
    charge == 1 -> "⁺"
    charge == -1 -> "⁻"
    charge > 0 -> superscript(charge.toString()) + "⁺"
    else -> superscript((-charge).toString()) + "⁻"
}

internal fun superscript(digits: String): String = digits.map { SUPERSCRIPT_DIGITS.getOrNull(it - '0') ?: it }.joinToString("")

/** Števke v formuli zapiše kot indekse: "Al2(SO4)3" -> "Al₂(SO₄)₃". */
internal fun subscriptDigits(formula: String): String =
    formula.map { if (it in '0'..'9') SUBSCRIPT_DIGITS[it - '0'] else it }.joinToString("")

/** Najprej nevtralni atomi, nato ioni; znotraj vsake skupine premešano. */
fun orderByDifficulty(targets: List<AtomTarget>, random: Random = Random.Default): List<AtomTarget> {
    val (atoms, ions) = targets.partition { it.charge == 0 }
    return atoms.shuffled(random) + ions.shuffled(random)
}

/** Točke za pravilen odgovor: z namigom manj, da se še vedno splača poskusiti brez njega. */
fun pointsFor(hintUsed: Boolean): Int = if (hintUsed) HINT_POINTS else FULL_POINTS

/** Protoni in nevtroni izmenično, da se v jedru lepo premešajo. */
internal fun nucleusLayout(protons: Int, neutrons: Int): List<Boolean> {
    val out = mutableListOf<Boolean>()
    var p = protons
    var n = neutrons
    while (p > 0 || n > 0) {
        if (p > 0) { out += true; p-- }
        if (n > 0) { out += false; n-- }
    }
    return out
}

private const val SUPERSCRIPT_DIGITS = "⁰¹²³⁴⁵⁶⁷⁸⁹"
private const val SUBSCRIPT_DIGITS = "₀₁₂₃₄₅₆₇₈₉"
private const val GOLDEN_ANGLE = 2.39996323
const val FULL_POINTS = 10
const val HINT_POINTS = 5
private const val HOLD_START_MS = 400L
private const val HOLD_REPEAT_MS = 90L
const val MAX_PROTONS = 20
const val MAX_NEUTRONS = 30
const val MAX_ELECTRONS = 20

private val PROTON = Color(0xFFE53935)
private val NEUTRON = Color(0xFF90A4AE)
private val ELECTRON = Color(0xFF1E88E5)

/** Uporabi se, če naloga nima config.targets, da igra vedno deluje. */
internal val DEFAULT_ATOM_TARGETS = listOf(
    AtomTarget("He", 4, 0),
    AtomTarget("C", 12, 0),
    AtomTarget("Na", 23, 1),
    AtomTarget("O", 16, -2),
    AtomTarget("Cl", 37, 0),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AtomBuilderPreview() {
    MaterialTheme {
        Surface {
            AtomBuilderGame(
                task = Task(id = "nar_atom_igra_t1", type = "game", game = "sestavi_atom"),
                onFinish = {},
            )
        }
    }
}
