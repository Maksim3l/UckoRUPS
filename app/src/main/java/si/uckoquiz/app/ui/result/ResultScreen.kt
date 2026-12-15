package si.uckoquiz.app.ui.result

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import si.uckoquiz.app.R
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.ui.components.UckoButton
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.components.mascotEnabled
import si.uckoquiz.app.ui.lesson.LessonOutcome
import si.uckoquiz.app.ui.lesson.correctAnswerText
import si.uckoquiz.app.ui.theme.CorrectTone
import si.uckoquiz.app.ui.theme.UckoGold
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed

/* pravila prikaza (brez Androida, testirana) */

/** Natančnost v odstotkih: delež pravilnih prvih odgovorov (lekcija brez nalog = 100 %). */
fun accuracyPercent(outcome: LessonOutcome): Int =
    if (outcome.total == 0) 100 else outcome.correct * 100 / outcome.total

/** Čas kot m:ss (npr. 222 s = "3:42"). */
fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}

/** Naslov zaslona: stvaren, brez vzklikov (srednješolci). */
fun resultTitle(outcome: LessonOutcome): String = when {
    !outcome.passed -> "Zmanjkalo je srčkov"
    outcome.boss -> "Boss premagan"
    else -> "Lekcija končana"
}

/** Kratko sporočilo: kaj rezultat pomeni za napredek (namesto splošne pohvale). */
fun resultMessage(outcome: LessonOutcome): String = when {
    !outcome.passed -> "Lekcijo lahko ponoviš. Spodaj so naloge, ki jih je treba še utrditi."
    outcome.stars == 3 -> "Vse naloge pravilno v prvem poskusu."
    outcome.unlocksNextChapter -> "Naslednja lekcija je odklenjena."
    else -> "Za odklep naslednjega poglavja potrebuješ vsaj 2 zvezdici."
}

/** Ena naloga v pregledu napak: vprašanje, pravilni odgovor in razlaga iz vsebine. */
data class ReviewItem(val prompt: String, val answer: String, val explanation: String)

/**
 * Pregled napak: naloge, ki so bile v prvem poskusu napačne, v vrstnem redu lekcije.
 * Mini igra nima enega pravilnega odgovora, zato je odgovor prazen.
 */
fun reviewItems(lesson: Lesson, mistakes: List<String>): List<ReviewItem> {
    val wrong = mistakes.toSet()
    return lesson.tasks
        .filter { it.id in wrong }
        .map { task ->
            ReviewItem(
                prompt = task.prompt.ifBlank { "Mini igra" },
                answer = if (task.type == "game") "" else correctAnswerText(task),
                explanation = task.explanation,
            )
        }
}

/* zaslon */

/**
 * Zaslon rezultata, prilagojen za srednješolce: v ospredju je natančnost in pregled napak
 * (kaj je treba še utrditi), zvezdice in XP so manjši. Maskota se pokaže samo, če je vklopljena v nastavitvah.
 */
@Composable
fun ResultScreen(
    outcome: LessonOutcome,
    streak: Int,
    onContinue: () -> Unit,
    onRetry: () -> Unit,
    review: List<ReviewItem> = emptyList(),
) {
    BackHandler(onBack = onContinue)
    // Zmaga nad bossom ima svoj zaslon (Figma 15b); poraz je enak kot pri navadni lekciji.
    if (outcome.boss && outcome.passed) {
        BossWinScreen(outcome, onContinue)
        return
    }
    val accent = if (outcome.passed) CorrectTone else UckoRed
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                if (mascotEnabled()) {
                    Image(
                        painter = painterResource(if (outcome.passed) R.drawable.ucko_dance else R.drawable.ucko_sad),
                        contentDescription = if (outcome.passed) "Chadko pleše" else "Chadko je žalosten",
                        modifier = Modifier.size(120.dp).align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    resultTitle(outcome).uppercase(),
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${accuracyPercent(outcome)} %",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.weight(1f))
                    StarsRow(outcome.stars)
                }
                Text(
                    "${outcome.correct} od ${outcome.total} pravilno v prvem poskusu",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("XP", "+${outcome.xp}", Modifier.weight(1f))
                    StatBox("Čas", formatDuration(outcome.seconds), Modifier.weight(1f))
                    StatBox("Niz", if (streak == 1) "1 dan" else "$streak dni", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    resultMessage(outcome),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (review.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Preglej napake (${review.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(10.dp))
                    review.forEach { item ->
                        ReviewCard(item)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(12.dp))
            if (outcome.passed) {
                UckoButton(text = "Nadaljuj", onClick = onContinue)
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = "Ponovi lekcijo", onClick = onRetry)
            } else {
                UckoButton(text = "Poskusi znova", onClick = onRetry)
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = "Nazaj", onClick = onContinue)
            }
        }
    }
}

/** Kartica v pregledu napak: vprašanje, pravilni odgovor (zeleno) in razlaga. */
@Composable
internal fun ReviewCard(item: ReviewItem) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .height(IntrinsicSize.Min)
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(UckoRed))
        Column(Modifier.padding(14.dp)) {
            Text(item.prompt, style = MaterialTheme.typography.titleMedium)
            if (item.answer.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Pravilno: ${item.answer}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CorrectTone,
                )
            }
            if (item.explanation.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    item.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Tri manjše zvezdice; pridobljene se pojavijo ena za drugo. */
@Composable
private fun StarsRow(stars: Int) {
    val inPreview = LocalInspectionMode.current
    var shown by remember(stars) { mutableIntStateOf(if (inPreview) stars else 0) }
    LaunchedEffect(stars) {
        while (shown < stars) {
            delay(250)
            shown++
        }
    }
    Row(
        modifier = Modifier
            .padding(bottom = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$stars od 3 zvezdic" },
    ) {
        repeat(3) { i ->
            val filled = i < shown
            val scale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.9f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                label = "star$i",
            )
            UckoIcon(
                UckoIconType.STAR,
                Modifier.padding(horizontal = 2.dp).size(26.dp).scale(scale),
                color = if (filled) UckoGold else MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/** Nevtralna kartica s statistiko: oznaka zgoraj, vrednost spodaj. */
@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$label: $value" },
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Sekundarni gumb z obrobo (Ponovi, Nazaj). */
@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ResultPassedPreview() {
    UckoQuizTheme {
        ResultScreen(
            outcome = LessonOutcome(correct = 4, total = 5, mistakes = listOf("t3"), seconds = 222, heartsLeft = 4, stars = 2, xp = 18),
            streak = 4,
            onContinue = {},
            onRetry = {},
            review = listOf(
                ReviewItem(
                    prompt = "Kaj je negacija izjave \"Vsa števila so soda\"?",
                    answer = "Obstaja število, ki ni sodo.",
                    explanation = "Negacija univerzalne izjave je eksistenčna izjava z negirano lastnostjo.",
                ),
            ),
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ResultFailedPreview() {
    UckoQuizTheme(darkTheme = true) {
        ResultScreen(
            outcome = LessonOutcome(correct = 1, total = 5, mistakes = emptyList(), seconds = 95, heartsLeft = 0),
            streak = 4,
            onContinue = {},
            onRetry = {},
        )
    }
}
