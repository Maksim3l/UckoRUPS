package si.uckoquiz.app.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import si.uckoquiz.app.domain.ExamAttempt
import si.uckoquiz.app.domain.PlanStatus
import si.uckoquiz.app.domain.StudyPlan
import si.uckoquiz.app.domain.SubjectPlan
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.subjectColor

/**
 * Izpitni načrt na Domov. Brez datuma pove, čemu služi, in ponudi gumb za izbiro datuma. Z datumom pokaže,
 * kaj narediti danes, in gumb, ki to odpre: naslednjo lekcijo ali poskusni test, ko so lekcije opravljene.
 */
@Composable
fun PlanCard(
    plan: SubjectPlan,
    remaining: Int,
    color: Color,
    onSetDate: (LocalDate?) -> Unit,
    onStartLesson: () -> Unit,
    onStartExam: () -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val now = StudyPlan.forToday(plan, today, remaining)
    val hasDate = now.status != PlanStatus.NO_DATE && now.status != PlanStatus.PAST
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                StudyPlan.title(now) + if (hasDate) " (${StudyPlan.dateText(plan.examDate!!)})" else "",
                modifier = Modifier.weight(1f),
                fontWeight = if (hasDate) FontWeight.Normal else FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (hasDate) {
                Text(
                    "Spremeni",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Spremeni datum izpita") { picking = true }
                        .padding(8.dp),
                )
            }
        }
        Text(
            StudyPlan.advice(now),
            style = if (hasDate) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (hasDate) FontWeight.Bold else FontWeight.Normal,
            color = if (hasDate) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (now.goal > 0) {
            LinearProgressIndicator(
                progress = { now.done.toFloat() / now.goal },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Detail("Danes ${now.done} od ${now.goal} · do izpita skupaj še ${StudyPlan.lessonsText(now.remaining)}")
        }
        if (plan.attempts.isNotEmpty()) Detail("Ocene poskusnih testov: ${StudyPlan.gradesText(plan.attempts)}")
        when (now.status) {
            PlanStatus.NO_DATE, PlanStatus.PAST -> PlanButton("Izberi datum izpita", color) { picking = true }
            PlanStatus.STUDY -> PlanButton("Začni lekcijo", color, onStartLesson)
            PlanStatus.ALL_DONE -> PlanButton("Reši poskusni test", color, onStartExam)
            PlanStatus.DAY_DONE, PlanStatus.EXAM_TODAY -> Unit
        }
    }
    if (picking) {
        ExamDateDialog(
            current = plan.examDate,
            today = today,
            remaining = remaining,
            onPick = {
                picking = false
                onSetDate(it)
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun Detail(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun PlanButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

/** Koledar za datum izpita; pretekli dnevi niso na voljo. DatePicker dneve šteje v UTC. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamDateDialog(
    current: LocalDate?,
    today: LocalDate,
    remaining: Int,
    onPick: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    val firstDay = today.toUtcMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current?.takeIf { it >= today }?.toUtcMillis(),
        yearRange = today.year..today.year + 2,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= firstDay
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onPick(it.toUtcDate()) } },
                enabled = state.selectedDateMillis != null,
            ) { Text("Shrani") }
        },
        dismissButton = {
            if (current != null) TextButton(onClick = { onPick(null) }) { Text("Odstrani") }
            TextButton(onClick = onDismiss) { Text("Prekliči") }
        },
    ) {
        DatePicker(
            state = state,
            title = { Text("Kdaj imaš izpit?", Modifier.padding(start = 24.dp, top = 16.dp)) },
            // Namesto velikega datuma: kaj izbrani dan pomeni za učenje.
            headline = {
                val picked = state.selectedDateMillis?.toUtcDate()
                Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)) {
                    Text(
                        picked?.let { StudyPlan.dateText(it) } ?: "Izberi dan v koledarju",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        picked?.let { StudyPlan.preview(it, today, remaining) } ?: "Lekcije razdelimo na dni do izpita.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            showModeToggle = false,
        )
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun PlanCardPreview() {
    val today = LocalDate.now()
    UckoQuizTheme {
        Column {
            PlanCard(SubjectPlan(), remaining = 5, color = subjectColor("dis"), onSetDate = {}, onStartLesson = {}, onStartExam = {})
            PlanCard(
                SubjectPlan(
                    examDate = today.plusDays(10),
                    attempts = listOf(ExamAttempt(today, 6, 55), ExamAttempt(today, 7, 68)),
                ),
                remaining = 12,
                color = subjectColor("elektro"),
                onSetDate = {},
                onStartLesson = {},
                onStartExam = {},
            )
        }
    }
}
