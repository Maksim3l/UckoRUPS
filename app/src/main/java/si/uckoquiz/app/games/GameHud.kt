package si.uckoquiz.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.ui.theme.CorrectTone
import si.uckoquiz.app.ui.theme.LockedGrey
import si.uckoquiz.app.ui.theme.UckoGold
import si.uckoquiz.app.ui.theme.UckoGreen
import si.uckoquiz.app.ui.theme.UckoOrange
import si.uckoquiz.app.ui.theme.UckoInk
import si.uckoquiz.app.ui.theme.UckoRed
import si.uckoquiz.app.ui.theme.UckoRose
import si.uckoquiz.app.ui.theme.subjectColor
import si.uckoquiz.app.ui.theme.subjectGradient

/** Colours used by the games: the same palette as the app theme (ui/theme/Color.kt). */
object GameColors {
    val Mat = UckoOrange
    val Nar = UckoGreen
    val Fiz = UckoRose
    val Bit = UckoInk
    val Correct = CorrectTone
    val Wrong = UckoRed
    val Gold = UckoGold
    val Locked = LockedGrey
    val Surface = Color(0xFFF2F2F2)

    /** Picks the subject colour from a task id like "mat_ulomki_01_t4". */
    fun forTaskId(taskId: String): Color = when (taskId.substringBefore('_')) {
        "nar" -> Nar
        "fiz" -> Fiz
        "bit" -> Bit
        "elektro" -> subjectColor("elektro")
        else -> Mat
    }

    /** Preliv predmeta za zaslone igre (glava, gumb); predmet brez preliva dobi svojo barvo, temnejšo na koncu. */
    fun gradientForTaskId(taskId: String): List<Color> {
        val gradient = subjectGradient(taskId.substringBefore('_'))
        if (gradient.first() != gradient.last()) return gradient
        val color = forTaskId(taskId)
        return listOf(color, lerp(color, Color.Black, 0.25f))
    }
}

/**
 * Kadar igra teče znotraj lekcije, LessonScreen sem da svoj "zapri lekcijo".
 * X v vrstici igre takrat zapre lekcijo (kot X v vrstici lekcije, ki je pri igri skrita),
 * namesto da bi igro zaključil z delnim rezultatom.
 */
val LocalGameExit = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Top bar shared by every game: close button, game name, hearts, score and an optional timer.
 * Pass secondsLeft = null for games without a timer.
 */
@Composable
fun GameHud(
    title: String,
    session: GameSession,
    color: Color,
    secondsLeft: Int? = null,
    onClose: (() -> Unit)? = null,
) {
    val close = LocalGameExit.current ?: onClose
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (close != null) {
                TextButton(onClick = close) {
                    Text("✕", color = Color.White, fontSize = 20.sp)
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "♥".repeat(session.lives) + "♡".repeat((session.maxLives - session.lives).coerceAtLeast(0)),
                color = Color.White,
                fontSize = 18.sp,
            )
            Spacer(Modifier.width(12.dp))
            val combo = if (session.comboMultiplier() > 1) "  x${session.comboMultiplier()}" else ""
            Text("${session.score}$combo", color = Color.White, fontWeight = FontWeight.Bold)
            if (secondsLeft != null) {
                Spacer(Modifier.width(12.dp))
                Text(formatTime(secondsLeft), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

fun formatTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
