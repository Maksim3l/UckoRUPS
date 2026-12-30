package si.uckoquiz.app.ui.plan

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate
import si.uckoquiz.app.domain.ExamAttempt
import si.uckoquiz.app.domain.StudyPlan
import si.uckoquiz.app.domain.SubjectPlan

/**
 * Izpitni načrti na telefonu (SharedPreferences), za vsakega uporabnika (uid) v svoji datoteki.
 * V oblaku jih ni, zato po menjavi telefona datume izpitov nastaviš znova.
 */
class StudyPlanStore(context: Context, uid: String) {
    private val prefs = context.applicationContext.getSharedPreferences("ucko_plan_$uid", Context.MODE_PRIVATE)

    fun load(subjectId: String): SubjectPlan = SubjectPlan(
        examDate = StudyPlan.parseDay(text(subjectId, EXAM)),
        attempts = StudyPlan.decodeAttempts(text(subjectId, ATTEMPTS)),
        day = StudyPlan.parseDay(text(subjectId, DAY)),
        dayRemaining = prefs.getInt(key(subjectId, REMAINING), 0),
    )

    fun startDay(subjectId: String, today: LocalDate, remaining: Int): SubjectPlan =
        update(subjectId) { StudyPlan.startDay(it, today, remaining) }

    fun setExamDate(subjectId: String, date: LocalDate?): SubjectPlan = update(subjectId) { it.copy(examDate = date) }

    fun addAttempt(subjectId: String, attempt: ExamAttempt): SubjectPlan =
        update(subjectId) { StudyPlan.addAttempt(it, attempt) }

    private fun update(subjectId: String, change: (SubjectPlan) -> SubjectPlan): SubjectPlan {
        val old = load(subjectId)
        val new = change(old)
        if (new != old) prefs.edit {
            putString(key(subjectId, EXAM), new.examDate?.toString().orEmpty())
            putString(key(subjectId, ATTEMPTS), StudyPlan.encodeAttempts(new.attempts))
            putString(key(subjectId, DAY), new.day?.toString().orEmpty())
            putInt(key(subjectId, REMAINING), new.dayRemaining)
        }
        return new
    }

    private fun text(subjectId: String, field: String): String = prefs.getString(key(subjectId, field), "").orEmpty()
    private fun key(subjectId: String, field: String): String = "$subjectId.$field"

    private companion object {
        const val EXAM = "exam_date"
        const val ATTEMPTS = "attempts"
        const val DAY = "day"
        const val REMAINING = "day_remaining"
    }
}
