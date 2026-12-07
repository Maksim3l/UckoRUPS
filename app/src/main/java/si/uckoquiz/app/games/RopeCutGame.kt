package si.uckoquiz.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Prereži vrv (game id "prerezi_vrv") - fizika SŠ: Gibanje, prosti pad.
 * Krogla visi na vrvi na višini h nad vozičkom, voziček pelje s hitrostjo v. Igralec s potegom
 * čez vrv (ali dotikom vrvi) vrv prereže; krogla prosto pade (g = 10 m/s²) in mora pristati v vozičku.
 * Fizika je napisana na roke: krogla se premika po korakih (polimplicitni Euler), voziček enakomerno.
 * Merilo na tleh kaže razdaljo do mesta pod kroglo, med padcem se sproti izpisujejo t, v in preostala višina.
 * Pravilno je prerezati, ko je voziček v · t pred kroglo, kjer je t = √(2h / g).
 *
 * Vsebina (config v JSON lekcije):
 *   "drops":   "20;0|5;3|20;4|11,25;4|..."  h;v  (h v metrih od 1 do 80, v v m/s od 0 do 12), vrstni red ostane
 *   "seconds": neobvezen čas igre v sekundah (privzeto 300)
 */
@Composable
fun RopeCutGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val drops = remember(task.id) { parseDrops(task.config).ifEmpty { DEFAULT_DROPS } }
    val totalSeconds = remember(task.id) { task.config["seconds"]?.toIntOrNull()?.coerceIn(30, 900) ?: 300 }

    val session = rememberGameSession(total = drops.size)
    var round by remember(task.id) { mutableIntStateOf(0) }
    var checked by remember(task.id) { mutableStateOf<Boolean?>(null) } // null = round še teče
    val drop = drops[round.coerceAtMost(drops.lastIndex)]
    val layout = remember(task.id, round) { RopeLayout.of(drop, lead = Random.nextDouble(3.0, 6.0)) }
    var scene by remember(task.id, round) { mutableStateOf(RopeScene.start(layout)) }
    val secondsLeft = rememberCountdown(
        seconds = totalSeconds,
        running = !session.isOver && checked == null,
    ) { session.endNow() }

    // zanka simulacije: vsako sličico premakne svet za pretečeni čas, v majhnih korakih
    LaunchedEffect(task.id, round) {
        var last = withFrameNanos { it }
        while (scene.outcome == null) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1e9).coerceAtMost(0.05)
                last = now
                scene = scene.advance(layout, dt)
            }
        }
        val caught = scene.outcome is RopeOutcome.Caught
        checked = caught
        if (caught) session.onCorrect() else session.onWrong()
    }

    if (session.isOver && checked == null) {
        val result = remember { session.result() }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    Column(Modifier.fillMaxSize()) {
        GameHud(
            title = "Prereži vrv",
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
                task.prompt.ifBlank { "Prereži vrv ob pravem času, da krogla pade v voziček." },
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("h = ${slNum(drop.h)} m   v = ${slNum(drop.v)} m/s   g = ${G.roundToInt()} m/s²", fontWeight = FontWeight.Bold)
                Text("${round + 1} / ${drops.size}", color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            val ball = scene.ball
            Text(
                if (ball == null) "Povleci čez vrv, da jo prerežeš."
                else "t = ${slNum(ball.t, 2)} s   v = ${slNum(-ball.vy, 1)} m/s   še ${slNum(max(ball.y, 0.0), 1)} m",
                color = Color.Gray,
            )
            Spacer(Modifier.height(4.dp))
            RopeSceneCanvas(
                layout = layout,
                scene = scene,
                color = color,
                onCut = { if (scene.ball == null && scene.outcome == null) scene = scene.cut(layout) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }

        val right = checked
        val outcome = scene.outcome
        if (right != null && outcome != null) {
            val dark = if (right) Color(0xFF3B8A00) else Color(0xFFC62828)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (right) Color(0xFFD7FFB8) else Color(0xFFFFDFE0))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(outcomeTitle(outcome), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = dark)
                Text(explainDrop(drop), color = dark)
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

/** Nariše svet v enotnem merilu (metri -> piksli), da se razdalje na merilu ujemajo z višino. */
@Composable
private fun RopeSceneCanvas(layout: RopeLayout, scene: RopeScene, color: Color, onCut: () -> Unit, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()

    Canvas(
        modifier
            .clipToBounds()
            .background(Color(0xFFF4F8FC))
            .pointerInput(layout) {
                // Prst sledimo od dotika naprej (brez praga za poteg), da hiter poteg čez tanko vrv ne uide.
                // Vsak premik je odsek; če seka vrv, jo prereže. Kratek dotik blizu vrvi jo tudi prereže.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val view = SceneView.of(layout, size.width.toFloat(), size.height.toFloat(), BALL_RADIUS_DP.dp.toPx())
                    val top = view.ropeTop()
                    val bottom = view.ropeBottom()
                    var last = down.position
                    var moved = 0f
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        val now = change.position
                        if (segmentsCross(last, now, top, bottom)) onCut()
                        moved += (now - last).getDistance()
                        last = now
                        if (!change.pressed) break
                    }
                    if (moved < viewConfiguration.touchSlop && abs(last.x - top.x) < 18.dp.toPx() && last.y in top.y..bottom.y) onCut()
                }
            },
    ) {
        val view = SceneView.of(layout, size.width, size.height, BALL_RADIUS_DP.dp.toPx())
        val ground = view.y(0.0)
        val label = TextStyle(fontSize = 10.sp, color = Color.Gray)

        // tla in merilo: razdalja do mesta pod kroglo, vsak meter črtica, oznaka na 2 ali 5 m
        drawRect(Color(0xFFD7CCC8), Offset(0f, ground + CART_HEIGHT_DP.dp.toPx()), Size(size.width, size.height))
        val every = if (layout.width > 30) 5 else 2
        var d = 0
        while (layout.ballX - d >= 0) {
            val x = view.x(layout.ballX - d)
            val tall = d % every == 0
            drawLine(Color.Gray, Offset(x, size.height - 22.dp.toPx()), Offset(x, size.height - (if (tall) 14 else 18).dp.toPx()), 1.dp.toPx())
            if (tall) {
                val t = measurer.measure(if (d == 0) "0" else "$d m", label)
                drawText(t, topLeft = Offset(x - t.size.width / 2f, size.height - 13.dp.toPx()))
            }
            d++
        }

        // nosilec in vrv
        val top = view.ropeTop()
        drawLine(Color(0xFF5D4037), Offset(top.x - 30.dp.toPx(), top.y), Offset(top.x + 30.dp.toPx(), top.y), 6.dp.toPx())
        if (scene.ball == null) {
            drawLine(Color(0xFF8D6E63), top, view.ropeBottom(), 2.5.dp.toPx())
        } else {
            // prerezana vrv: zgornji košček ostane
            drawLine(Color(0xFF8D6E63), top, top + Offset(0f, 14.dp.toPx()), 2.5.dp.toPx())
        }

        // črtkana navpičnica pod kroglo
        drawLine(Color(0x33000000), Offset(top.x, view.ropeBottom().y), Offset(top.x, ground), 1.dp.toPx())

        // voziček
        val cartLeft = view.x(scene.cartX - CART_HALF)
        val cartRight = view.x(scene.cartX + CART_HALF)
        val cartH = CART_HEIGHT_DP.dp.toPx()
        drawRoundRect(color, Offset(cartLeft, ground), Size(cartRight - cartLeft, cartH), CornerRadius(4.dp.toPx()))
        drawRect(Color(0xFFF4F8FC), Offset(cartLeft + 3.dp.toPx(), ground), Size(cartRight - cartLeft - 6.dp.toPx(), cartH / 2))
        val wheel = 4.dp.toPx()
        drawCircle(Color.DarkGray, wheel, Offset(cartLeft + 8.dp.toPx(), ground + cartH))
        drawCircle(Color.DarkGray, wheel, Offset(cartRight - 8.dp.toPx(), ground + cartH))

        // krogla
        val ballY = scene.ball?.y ?: layout.h
        drawCircle(Color(0xFF37474F), BALL_RADIUS_DP.dp.toPx(), Offset(view.x(layout.ballX), view.y(max(ballY, 0.0)) - BALL_RADIUS_DP.dp.toPx()))
    }
}

/** Preslikava iz metrov v piksle; enako merilo v obeh smereh. */
private class SceneView(val scale: Float, val left: Float, val groundY: Float, val ballPx: Float, val layout: RopeLayout) {
    fun x(m: Double) = left + (m * scale).toFloat()
    fun y(m: Double) = groundY - (m * scale).toFloat()
    fun ropeTop() = Offset(x(layout.ballX), y(layout.h + ROPE_LENGTH))
    fun ropeBottom() = Offset(x(layout.ballX), y(layout.h) - 2 * ballPx)

    companion object {
        fun of(layout: RopeLayout, w: Float, h: Float, ballPx: Float): SceneView {
            val bottomSpace = 40f
            val topSpace = 24f
            val scale = min(w / layout.width.toFloat(), (h - bottomSpace - topSpace) / (layout.h + ROPE_LENGTH).toFloat())
            val left = (w - layout.width.toFloat() * scale) / 2f
            return SceneView(scale, left, h - bottomSpace, ballPx, layout)
        }
    }
}

private const val BALL_RADIUS_DP = 9
private const val CART_HEIGHT_DP = 14

private fun outcomeTitle(outcome: RopeOutcome) = when (outcome) {
    RopeOutcome.Caught -> "Zadetek"
    RopeOutcome.Late -> "Prepozno: voziček je odpeljal"
    is RopeOutcome.Missed -> if (outcome.offset > 0) "Prezgodaj: krogla je padla ${slNum(outcome.offset, 1)} m pred voziček"
    else "Prepozno: krogla je padla ${slNum(-outcome.offset, 1)} m za voziček"
}

// ---------- Logika (brez Compose, da se jo da testirati) ----------

const val G = 10.0

/** Polovica širine vozička v metrih: krogla se ujame, če pade največ toliko od sredine vozička. */
const val CART_HALF = 1.2

/** Dolžina vrvi nad kroglo v metrih (samo za risanje). */
const val ROPE_LENGTH = 2.0

private const val STEP = 1.0 / 240

data class Drop(val h: Double, val v: Double)

/** Postavitev kroga: voziček začne na x = 0 (levo), krogla visi pri ballX, svet je širok width metrov. */
data class RopeLayout(val h: Double, val v: Double, val ballX: Double, val cartStart: Double, val width: Double) {
    companion object {
        /** Pri v = 0 voziček stoji pod kroglo; sicer je pred pravim trenutkom še `lead` metrov vožnje. */
        fun of(drop: Drop, lead: Double): RopeLayout {
            if (drop.v == 0.0) {
                val ballX = 4.0
                return RopeLayout(drop.h, 0.0, ballX, ballX, ballX + 4)
            }
            val ballX = CART_HALF + lead + cutDistance(drop.h, drop.v)
            return RopeLayout(drop.h, drop.v, ballX, -CART_HALF, ballX + 4)
        }
    }
}

/** Krogla med padcem: višina nad robom vozička, hitrost (navzgor pozitivna), čas od reza. */
data class Fall(val y: Double, val vy: Double, val t: Double) {
    /** En korak polimplicitnega Eulerja: najprej hitrost, nato lega. */
    fun step(dt: Double): Fall {
        val v = vy - G * dt
        return Fall(y + v * dt, v, t + dt)
    }
}

sealed interface RopeOutcome {
    data object Caught : RopeOutcome
    data object Late : RopeOutcome

    /** offset > 0: krogla je padla pred voziček (prezgodaj), < 0: za voziček (prepozno). */
    data class Missed(val offset: Double) : RopeOutcome
}

data class RopeScene(val time: Double, val cartX: Double, val ball: Fall?, val outcome: RopeOutcome?) {
    /** Prereže vrv: krogla začne padati iz mirovanja z višine h. */
    fun cut(layout: RopeLayout) = if (ball != null) this else copy(ball = Fall(layout.h, 0.0, 0.0))

    /** Premakne svet za dt sekund v korakih STEP; ustavi se, ko krogla pade do roba vozička ali voziček odpelje. */
    fun advance(layout: RopeLayout, dt: Double): RopeScene {
        if (outcome != null) return this
        var s = this
        var left = dt
        while (left > 1e-9 && s.outcome == null) {
            val h = min(STEP, left)
            left -= h
            val cartX = s.cartX + layout.v * h
            val ball = s.ball?.step(h)
            s = s.copy(time = s.time + h, cartX = cartX, ball = ball)
            if (ball != null && ball.y <= 0) {
                val offset = layout.ballX - cartX
                s = s.copy(outcome = if (abs(offset) <= CART_HALF) RopeOutcome.Caught else RopeOutcome.Missed(offset))
            } else if (ball == null && cartX - CART_HALF > layout.width) {
                s = s.copy(outcome = RopeOutcome.Late)
            }
        }
        return s
    }

    companion object {
        fun start(layout: RopeLayout) = RopeScene(0.0, layout.cartStart, null, null)
    }
}

/** Čas padca iz mirovanja: h = ½ g t²  ->  t = √(2h / g). */
fun fallTime(h: Double) = sqrt(2 * h / G)

/** Koliko pred kroglo mora biti voziček, ko prerežemo vrv. */
fun cutDistance(h: Double, v: Double) = v * fallTime(h)

/** "20;4" -> h = 20 m, v = 4 m/s; decimalna vejica ali pika. */
fun parseDrop(text: String): Drop? {
    val bits = text.split(";").map { it.trim().replace(',', '.').toDoubleOrNull() }
    if (bits.size != 2 || bits.any { it == null }) return null
    val (h, v) = bits.map { it!! }
    if (h < 1 || h > 80 || v < 0 || v > 12) return null
    return Drop(h, v)
}

fun parseDrops(config: Map<String, String>): List<Drop> =
    config["drops"].orEmpty().split("|").filter { it.isNotBlank() }.mapNotNull { parseDrop(it) }

fun explainDrop(drop: Drop): String {
    val t = fallTime(drop.h)
    val start = "Padec traja t = √(2h / g) = √(2 · ${slNum(drop.h)} / ${G.roundToInt()}) = ${slNum(t, 2)} s."
    if (drop.v == 0.0) return "$start Voziček stoji pod kroglo, zato jo ujame ne glede na to, kdaj prerežeš."
    return "$start Voziček v tem času prevozi v · t = ${slNum(drop.v)} · ${slNum(t, 2)} = ${slNum(drop.v * t, 1)} m, " +
        "zato vrv prerežemo, ko je voziček ${slNum(drop.v * t, 1)} m pred kroglo."
}

/** Število s slovensko decimalno vejico, brez odvečnih ničel: 2.50 -> "2,5", 20.0 -> "20". */
fun slNum(x: Double, decimals: Int = 2): String {
    var s = "%.${decimals}f".format(java.util.Locale.ROOT, x)
    if (s.contains('.')) s = s.trimEnd('0').trimEnd('.')
    if (s == "-0") s = "0"
    return s.replace('.', ',')
}

/** Ali se odseka ab in cd sekata (za poteg čez vrv). */
fun segmentsCross(a: Offset, b: Offset, c: Offset, d: Offset): Boolean {
    fun cross(o: Offset, p: Offset, q: Offset) = (p.x - o.x) * (q.y - o.y) - (p.y - o.y) * (q.x - o.x)
    val d1 = cross(c, d, a)
    val d2 = cross(c, d, b)
    val d3 = cross(a, b, c)
    val d4 = cross(a, b, d)
    return d1 * d2 <= 0 && d3 * d4 <= 0 && !(d1 == 0f && d2 == 0f)
}

internal val DEFAULT_DROPS = listOf("20;0", "5;3", "20;4", "45;2").mapNotNull { parseDrop(it) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun RopeCutGamePreview() {
    MaterialTheme {
        Surface {
            RopeCutGame(task = Task(id = "fiz_gibanje_vrv_t1", type = "game", game = "prerezi_vrv"), onFinish = {})
        }
    }
}
