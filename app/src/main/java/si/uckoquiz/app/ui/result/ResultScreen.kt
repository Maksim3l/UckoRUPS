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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import si.uckoquiz.app.ui.components.GradientButton
import si.uckoquiz.app.ui.profile.XP_PER_LEVEL
import si.uckoquiz.app.ui.profile.levelFor
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.subjectGradient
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

/** Naslov zaslona: stvaren, brez vzklikov (študenti). */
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

/** Kje na traku ravni je učenec pred lekcijo in po njej (raven je 250 XP, kot na profilu). */
data class LevelProgress(
    val levelBefore: Int,
    val levelAfter: Int,
    val fractionBefore: Float,
    val fractionAfter: Float,
    /** XP v trenutni ravni po lekciji. */
    val xpIntoLevel: Int,
) {
    val leveledUp: Boolean get() = levelAfter > levelBefore
    val xpToNext: Int get() = XP_PER_LEVEL - xpIntoLevel
}

fun levelProgress(xpBefore: Int, gained: Int): LevelProgress {
    val before = xpBefore.coerceAtLeast(0)
    val after = before + gained.coerceAtLeast(0)
    return LevelProgress(
        levelBefore = levelFor(before),
        levelAfter = levelFor(after),
        fractionBefore = (before % XP_PER_LEVEL) / XP_PER_LEVEL.toFloat(),
        fractionAfter = (after % XP_PER_LEVEL) / XP_PER_LEVEL.toFloat(),
        xpIntoLevel = after % XP_PER_LEVEL,
    )
}

/* zaslon */

// Poraz nima barve predmeta: rdeč preliv pove, da je lekcijo treba ponoviti.
private val FailGradient = listOf(Color(0xFFB91C1C), Color(0xFFE11D48))
private val CardShape = RoundedCornerShape(20.dp)
private val XpText = Color(0xFFD99A00)

/**
 * Zaslon rezultata: glava v prelivu predmeta z zvezdicami in natančnostjo, pod njo raven,
 * ki se napolni s pridobljenim XP, številke lekcije, kaj rezultat pomeni in pregled napak.
 * Maskota se pokaže samo, če je vklopljena v nastavitvah.
 */
@Composable
fun ResultScreen(
    outcome: LessonOutcome,
    streak: Int,
    onContinue: () -> Unit,
    onRetry: () -> Unit,
    review: List<ReviewItem> = emptyList(),
    xpBefore: Int = 0,
    gradient: List<Color> = subjectGradient("bit"),
    lessonTitle: String = "",
) {
    BackHandler(onBack = onContinue)
    // Zmaga nad bossom ima svoj zaslon (Figma 15b); poraz je enak kot pri navadni lekciji.
    if (outcome.boss && outcome.passed) {
        BossWinScreen(outcome, onContinue)
        return
    }
    val heroColors = if (outcome.passed) gradient else FailGradient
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
                ResultHero(outcome, heroColors, lessonTitle)
                Spacer(Modifier.height(14.dp))
                LevelCard(levelProgress(xpBefore, outcome.xp), outcome.xp, gradient)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(Icons.Rounded.Bolt, UckoGold, "+${outcome.xp}", "XP", Modifier.weight(1f))
                    StatTile(Icons.Rounded.Timer, gradient.first(), formatDuration(outcome.seconds), "Čas", Modifier.weight(1f))
                    StatTile(
                        Icons.Rounded.LocalFireDepartment,
                        UckoOrange,
                        if (streak == 1) "1 dan" else "$streak dni",
                        "Niz",
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
                InfoCard(outcome, gradient.first())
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
                GradientButton(text = "Nadaljuj", onClick = onContinue, colors = heroColors)
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = "Ponovi lekcijo", onClick = onRetry)
            } else {
                GradientButton(text = "Poskusi znova", onClick = onRetry, colors = heroColors)
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = "Nazaj", onClick = onContinue)
            }
        }
    }
}

/** Glava: kaj se je zgodilo, ime lekcije, zvezdice in natančnost na prelivu. */
@Composable
private fun ResultHero(outcome: LessonOutcome, colors: List<Color>, lessonTitle: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * 0.34f, center = Offset(size.width * 0.96f, 0f))
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.width * 0.22f, center = Offset(0f, size.height))
            }
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (mascotEnabled()) {
            Image(
                painter = painterResource(if (outcome.passed) R.drawable.ucko_dance else R.drawable.ucko_sad),
                contentDescription = if (outcome.passed) "Chadko pleše" else "Chadko je žalosten",
                modifier = Modifier.size(96.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            resultTitle(outcome).uppercase(),
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.semantics { heading() },
        )
        if (lessonTitle.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                lessonTitle,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(16.dp))
        StarsRow(outcome.stars)
        Spacer(Modifier.height(10.dp))
        Text("${accuracyPercent(outcome)} %", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(
            "${outcome.correct} od ${outcome.total} pravilno v prvem poskusu",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

/**
 * Raven učenca: krogec s številko ravni, pridobljeni XP in trak, ki se napolni od stanja pred lekcijo
 * do stanja po njej. Če lekcija prinese novo raven, se trak napolni do konca in začne znova.
 */
@Composable
private fun LevelCard(progress: LevelProgress, gained: Int, gradient: List<Color>) {
    val inPreview = LocalInspectionMode.current
    val fill = remember(progress) { Animatable(if (inPreview) progress.fractionAfter else progress.fractionBefore) }
    var level by remember(progress) { mutableIntStateOf(if (inPreview) progress.levelAfter else progress.levelBefore) }
    LaunchedEffect(progress) {
        if (inPreview) return@LaunchedEffect
        delay(700) // po zvezdicah
        if (progress.leveledUp) {
            fill.animateTo(1f, tween(600))
            level = progress.levelAfter
            fill.snapTo(0f)
        }
        fill.animateTo(progress.fractionAfter, tween(700))
    }
    val newLevel = progress.leveledUp && level == progress.levelAfter
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Raven ${progress.levelAfter}, +$gained XP, do ravni ${progress.levelAfter + 1} še ${progress.xpToNext} XP"
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center,
            ) {
                Text("$level", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Raven $level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (newLevel) "Nova raven!" else "do ravni ${progress.levelAfter + 1} še ${progress.xpToNext} XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (newLevel) UckoGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (newLevel) FontWeight.Bold else FontWeight.Normal,
                )
            }
            if (gained > 0) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(UckoGold.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UckoIcon(UckoIconType.BOLT, Modifier.size(16.dp), color = UckoGold)
                    Spacer(Modifier.width(4.dp))
                    Text("+$gained XP", color = XpText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fill.value.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(gradient))
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${progress.xpIntoLevel} / $XP_PER_LEVEL XP",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Kaj rezultat pomeni za napredek, z ikono, ki se ujema s sporočilom. */
@Composable
private fun InfoCard(outcome: LessonOutcome, accent: Color) {
    val (icon, tone) = when {
        !outcome.passed -> Icons.Rounded.Replay to UckoRed
        outcome.stars == 3 -> Icons.Rounded.Verified to UckoGold
        outcome.unlocksNextChapter -> Icons.Rounded.LockOpen to CorrectTone
        else -> Icons.Rounded.Info to accent
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(lerp(MaterialTheme.colorScheme.surface, tone, 0.12f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(tone), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(resultMessage(outcome), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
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

/** Tri zvezdice na glavi, srednja večja in višje; pridobljene se pojavijo ena za drugo. */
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
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$stars od 3 zvezdic" },
    ) {
        repeat(3) { i ->
            val filled = i < shown
            val scale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.85f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "star$i",
            )
            val middle = i == 1
            UckoIcon(
                UckoIconType.STAR,
                Modifier
                    .padding(horizontal = 4.dp)
                    .padding(bottom = if (middle) 10.dp else 0.dp)
                    .size(if (middle) 56.dp else 44.dp)
                    .scale(scale),
                color = if (filled) UckoGold else Color.White.copy(alpha = 0.3f),
            )
        }
    }
}

/** Kartica s številko: ikona v barvnem krogcu, vrednost in oznaka. */
@Composable
private fun StatTile(icon: ImageVector, tint: Color, value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 14.dp, horizontal = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$label: $value" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Sekundarni gumb z obrobo (Ponovi, Nazaj). */
@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp),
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
            xpBefore = 120,
            lessonTitle = "Vrata IN",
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
            lessonTitle = "Vrata ALI",
            onContinue = {},
            onRetry = {},
        )
    }
}
