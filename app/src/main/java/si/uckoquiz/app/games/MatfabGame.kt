package si.uckoquiz.app.games

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import si.uckoquiz.app.games.matfab.MatfabActivity
import si.uckoquiz.app.games.matfab.MatfabOutcome
import si.uckoquiz.app.games.matfab.RunMatfabLevel

/**
 * A lesson game played in Matfab: task.config["level"] is a Matfab level id (e.g. "bit_01").
 * Učko only starts the level and reads back how far the player got; the level itself is Matfab's.
 */
@Composable
fun MatfabGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val levelId = task.config["level"].orEmpty()
    val bundled = MatfabActivity.isBundled(LocalContext.current)
    val session = rememberGameSession(total = 1, maxLives = 1)
    var outcome by remember(task.id) { mutableStateOf<MatfabOutcome?>(null) }

    val launcher = rememberLauncherForActivityResult(RunMatfabLevel()) { outcome = it }

    val played = outcome?.takeIf { it.refused == null }
    if (played != null) {
        val result = remember(played) { matfabResult(played) }
        GameEnd(result = result, onContinue = { onFinish(result) })
        return
    }

    Column(Modifier.fillMaxSize()) {
        GameHud(title = "Matfab", session = session, color = color, onClose = { onFinish(session.result()) })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(task.prompt.ifBlank { "Reši stopnjo v Matfabu." }, fontSize = 20.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            val problem = when {
                !bundled -> "Matfab ni vgrajen v to različico aplikacije."
                else -> when (outcome?.refused) {
                    "level_not_found" -> "Matfab nima stopnje '$levelId'."
                    "api_version" -> "Vgrajeni Matfab ne ustreza tej različici aplikacije."
                    else -> null
                }
            }
            if (problem != null) {
                Text(problem, color = GameColors.Wrong, textAlign = TextAlign.Center)
                return@Column
            }
            if (outcome?.refused == MatfabOutcome.NO_ANSWER) {
                Text("Matfab se je zaprl brez rezultata.", color = GameColors.Wrong, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
            }
            Button(
                onClick = { launcher.launch(levelId) },
                colors = ButtonDefaults.buttonColors(containerColor = color),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Odpri v Matfabu", fontWeight = FontWeight.Bold) }
        }
    }
}

/**
 * Goal numbers delivered out of those the level asks for, so leaving part way still earns stars.
 * A completed level counts every number; a run that reported no goals counts as one number not delivered.
 */
fun matfabResult(outcome: MatfabOutcome): GameResult {
    val total = outcome.required.coerceAtLeast(1)
    val correct = if (outcome.completed) total else outcome.delivered.coerceIn(0, total)
    return GameResult(correct = correct, total = total, seconds = outcome.seconds)
}
