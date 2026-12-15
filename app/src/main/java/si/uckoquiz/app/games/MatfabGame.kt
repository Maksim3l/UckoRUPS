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
import androidx.compose.runtime.saveable.rememberSaveable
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
import si.uckoquiz.app.games.matfab.RunMatfabLevel

/**
 * A lesson game played in Matfab: task.config["level"] is a Matfab level id (e.g. "bit_01").
 * Učko only starts the level and reads back whether it was completed; the level itself is Matfab's.
 */
@Composable
fun MatfabGame(task: Task, onFinish: (GameResult) -> Unit) {
    val color = GameColors.forTaskId(task.id)
    val levelId = task.config["level"].orEmpty()
    val bundled = MatfabActivity.isBundled(LocalContext.current)
    val session = rememberGameSession(total = 1, maxLives = 1)
    var seconds by rememberSaveable(task.id) { mutableStateOf(0) }
    var missingLevel by remember(task.id) { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(RunMatfabLevel()) { outcome ->
        missingLevel = !outcome.levelFound
        if (outcome.levelFound) {
            seconds = outcome.seconds
            if (outcome.completed) session.onCorrect() else session.onWrong()
        }
    }

    if (session.isOver) {
        val result = remember { session.result().copy(seconds = seconds) }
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
            when {
                !bundled -> Text(
                    "Matfab ni vgrajen v to različico aplikacije.",
                    color = GameColors.Wrong,
                    textAlign = TextAlign.Center,
                )
                missingLevel -> Text(
                    "Matfab nima stopnje '$levelId'.",
                    color = GameColors.Wrong,
                    textAlign = TextAlign.Center,
                )
                else -> Button(
                    onClick = { launcher.launch(levelId) },
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text("Odpri v Matfabu", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
