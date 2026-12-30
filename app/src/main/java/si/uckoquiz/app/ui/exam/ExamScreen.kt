package si.uckoquiz.app.ui.exam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.ExamAttempt
import si.uckoquiz.app.domain.StudyPlan
import si.uckoquiz.app.ui.components.UckoButton
import si.uckoquiz.app.ui.lesson.ChoiceTask
import si.uckoquiz.app.ui.lesson.DragTask
import si.uckoquiz.app.ui.lesson.MatchTask
import si.uckoquiz.app.ui.lesson.TaskAnswer
import si.uckoquiz.app.ui.lesson.TaskHeader
import si.uckoquiz.app.ui.lesson.correctAnswerText
import si.uckoquiz.app.ui.lesson.isAnswerComplete
import si.uckoquiz.app.ui.lesson.taskLabel
import si.uckoquiz.app.ui.plan.StudyPlanStore
import si.uckoquiz.app.ui.result.ReviewCard
import si.uckoquiz.app.ui.result.ReviewItem
import si.uckoquiz.app.ui.result.formatDuration
import si.uckoquiz.app.ui.theme.CorrectTone
import si.uckoquiz.app.ui.theme.UckoGold
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed
import si.uckoquiz.app.ui.theme.subjectColor

/** Naloži vse naloge predmeta in vodi test: uvod, reševanje, rezultat. Ocena oddanega testa gre v izpitni načrt. */
@Composable
fun ExamRoute(subjectId: String, repository: ContentRepository, planStore: StudyPlanStore? = null, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val data by produceState<Pair<String, List<ExamQuestion>>?>(null, subjectId) {
        value = runCatching {
            val name = repository.getSubjects().firstOrNull { it.id == subjectId }?.name.orEmpty()
            val chapters = repository.getChapters(subjectId)
            name to examPool(chapters, chapters.associate { it.id to repository.getLessons(it.id) })
        }.getOrDefault("" to emptyList())
    }
    var attempts by remember(subjectId) { mutableStateOf(planStore?.load(subjectId)?.attempts.orEmpty()) }
    val color = subjectColor(subjectId)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val loaded = data
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = color) }
        } else {
            ExamFlow(
                subjectName = loaded.first,
                pool = loaded.second,
                color = color,
                attempts = attempts,
                onGraded = { report ->
                    planStore?.addAttempt(subjectId, ExamAttempt(LocalDate.now(), report.grade, report.percent))
                        ?.let { attempts = it.attempts }
                },
                onClose = onClose,
            )
        }
    }
}

@Composable
private fun ExamFlow(
    subjectName: String,
    pool: List<ExamQuestion>,
    color: Color,
    attempts: List<ExamAttempt>,
    onGraded: (ExamReport) -> Unit,
    onClose: () -> Unit,
) {
    // Vsak nov test dobi nov ključ, zato se vprašanja ponovno izberejo.
    var attempt by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<ExamReport?>(null) }
    val questions = remember(attempt) { buildExam(pool) }

    val done = report
    when {
        done != null -> ExamResultScreen(
            subjectName = subjectName,
            report = done,
            attempts = attempts,
            color = color,
            onAgain = {
                report = null
                attempt++
                started = true
            },
            onClose = onClose,
        )
        !started -> ExamIntro(subjectName, questions.size, pool.map { it.chapterTitle }.distinct(), color,
            onStart = { started = true }, onClose = onClose)
        else -> ExamRunning(questions, color, key = attempt, onClose = onClose, onSubmit = {
            report = it
            onGraded(it)
        })
    }
}

/** Uvod: kaj test vsebuje, koliko časa je in kako se ocenjuje. */
@Composable
private fun ExamIntro(
    subjectName: String,
    count: Int,
    chapters: List<String>,
    color: Color,
    onStart: () -> Unit,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("PRIPRAVA NA TEST", color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(subjectName, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(16.dp))
            if (count == 0) {
                Text("Za ta predmet še ni nalog, iz katerih bi sestavili test.", style = MaterialTheme.typography.bodyLarge)
            } else {
                InfoRow("Vprašanj", "$count iz vseh poglavij")
                InfoRow("Čas", "${examSeconds(count) / 60} min")
                InfoRow("Pomoč", "brez namigov in brez sprotnih rešitev")
                Spacer(Modifier.height(16.dp))
                Text("Poglavja", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                chapters.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(16.dp))
                Text("Ocenjevanje", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GRADE_SCALE.forEach { (grade, range) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(grade, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = gradeColor(grade.toInt()))
                            Text(range, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Rezultat se ne šteje v napredek na učni poti. To je vaja pred kolokvijem ali izpitom. Ocena se shrani v izpitni načrt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (count > 0) {
            UckoButton(text = "Začni test", onClick = onStart)
            Spacer(Modifier.height(8.dp))
        }
        SecondaryButton("Nazaj", onClose)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, modifier = Modifier.width(90.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

/** Reševanje: eno vprašanje naenkrat, ura teče, rešitve se pokažejo šele na koncu. */
@Composable
private fun ExamRunning(
    questions: List<ExamQuestion>,
    color: Color,
    key: Int,
    onClose: () -> Unit,
    onSubmit: (ExamReport) -> Unit,
) {
    val total = remember(key) { examSeconds(questions.size) }
    var index by remember(key) { mutableIntStateOf(0) }
    var left by remember(key) { mutableIntStateOf(total) }
    val answers = remember(key) { mutableStateMapOf<Int, TaskAnswer>() }
    fun submit() = onSubmit(gradeExam(questions, answers.toMap(), total - left))

    LaunchedEffect(key) {
        while (left > 0) {
            delay(1000)
            left--
        }
        submit()
    }

    val question = questions[index]
    val task = question.task
    val answer = answers[index] ?: TaskAnswer.None
    val last = index == questions.lastIndex

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "✕",
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .padding(6.dp)
                    .semantics { contentDescription = "Prekini test" },
            )
            Spacer(Modifier.width(10.dp))
            LinearProgressIndicator(
                progress = { index.toFloat() / questions.size },
                modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50)),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                formatDuration(left),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (left <= 60) UckoRed else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { contentDescription = "Preostali čas ${formatDuration(left)}" },
            )
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                "Vprašanje ${index + 1} od ${questions.size} · ${question.chapterTitle}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            TaskHeader(taskLabel(task), task.prompt, color)
            Spacer(Modifier.height(24.dp))
            val onAnswer: (TaskAnswer) -> Unit = { answers[index] = it }
            when (task.type) {
                "match" -> MatchTask(task, answer as? TaskAnswer.Match ?: TaskAnswer.Match(emptyMap()), false, color, onAnswer)
                "drag" -> DragTask(task, answer as? TaskAnswer.Drag ?: TaskAnswer.Drag(emptyMap()), false, color, onAnswer)
                else -> ChoiceTask(task, answer as? TaskAnswer.Choice ?: TaskAnswer.Choice(emptySet()), null, color, onAnswer)
            }
        }

        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            UckoButton(
                text = if (last) "Oddaj test" else "Naprej",
                enabled = isAnswerComplete(task, answer),
                onClick = { if (last) submit() else index++ },
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(if (last) "Oddaj brez odgovora" else "Preskoči") {
                answers.remove(index)
                if (last) submit() else index++
            }
        }
    }
}

/** Rezultat: ocena, odstotek, uspeh po poglavjih, kaj ponoviti in pregled napak. */
@Composable
private fun ExamResultScreen(
    subjectName: String,
    report: ExamReport,
    attempts: List<ExamAttempt>,
    color: Color,
    onAgain: () -> Unit,
    onClose: () -> Unit,
) {
    val tone = gradeColor(report.grade)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                "PRIPRAVA NA TEST · ${subjectName.uppercase()}",
                color = color,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(tone.copy(alpha = 0.15f))
                        .border(3.dp, tone, CircleShape)
                        .semantics { contentDescription = "Ocena ${report.grade}, ${gradeName(report.grade)}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${report.grade}", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = tone)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(gradeName(report.grade).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text(
                        "${report.percent} % · ${report.correct} od ${report.total} pravilno",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Čas: ${formatDuration(report.seconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (attempts.size > 1) {
                Spacer(Modifier.height(16.dp))
                Text("Tvoje ocene: ${StudyPlan.gradesText(attempts)}", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(Modifier.height(24.dp))
            Text("Po poglavjih", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            report.chapters.forEach { ChapterBar(it, color) }

            report.weakest?.let {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Pred testom ponovi poglavje »${it.chapterTitle}«.",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (report.mistakes.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("Preglej napake (${report.mistakes.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                report.mistakes.forEach { q ->
                    ReviewCard(ReviewItem(q.task.prompt, correctAnswerText(q.task), q.task.explanation))
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        UckoButton(text = "Nov test", onClick = onAgain)
        Spacer(Modifier.height(8.dp))
        SecondaryButton("Nazaj", onClose)
    }
}

@Composable
private fun ChapterBar(score: ChapterScore, color: Color) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(score.chapterTitle, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text("${score.correct}/${score.total}", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { score.percent / 100f },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

/** Barva ocene: 5 rdeča, 6 oranžna, 7 zlata, 8–10 zelena. */
private fun gradeColor(grade: Int): Color = when {
    grade <= 5 -> UckoRed
    grade == 6 -> UckoOrange
    grade == 7 -> UckoGold
    else -> CorrectTone
}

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
private fun ExamResultPreview() {
    UckoQuizTheme {
        Surface {
            ExamResultScreen(
                subjectName = "Fizika",
                report = ExamReport(
                    correct = 12, total = 15, seconds = 534,
                    chapters = listOf(ChapterScore("Gibanje", 5, 5), ChapterScore("Sile in Newtonovi zakoni", 3, 5), ChapterScore("Tlak in vzgon", 4, 5)),
                    mistakes = emptyList(),
                ),
                attempts = listOf(ExamAttempt(LocalDate.now(), 7, 66), ExamAttempt(LocalDate.now(), 9, 80)),
                color = subjectColor("fiz"),
                onAgain = {},
                onClose = {},
            )
        }
    }
}
