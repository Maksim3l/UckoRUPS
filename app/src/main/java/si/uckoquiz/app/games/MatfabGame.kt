package si.uckoquiz.app.games

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.domain.Task
import si.uckoquiz.app.games.matfab.MatfabActivity
import si.uckoquiz.app.games.matfab.MatfabOutcome
import si.uckoquiz.app.games.matfab.RunMatfabLevel
import si.uckoquiz.app.ui.components.GradientButton
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.theme.UckoOrange

/**
 * A lesson game played in Matfab: task.config["level"] is a Matfab level id (e.g. "bit_01").
 * Učko only starts the level and reads back how far the player got; the level itself is Matfab's.
 * Pred odhodom zaslon pove, kaj se bo zgodilo (odpre se Matfab, dostaviš številke, vrneš se z zvezdicami).
 */
@Composable
fun MatfabGame(task: Task, onFinish: (GameResult) -> Unit) {
    val gradient = GameColors.gradientForTaskId(task.id)
    val levelId = task.config["level"].orEmpty()
    val bundled = MatfabActivity.isBundled(LocalContext.current)
    val session = rememberGameSession(total = 1, maxLives = 1)
    var outcome by remember(task.id) { mutableStateOf<MatfabOutcome?>(null) }

    val launcher = rememberLauncherForActivityResult(RunMatfabLevel()) { outcome = it }

    val played = outcome?.takeIf { it.refused == null }
    if (played != null) {
        val result = remember(played) { matfabResult(played) }
        GameEnd(
            result = result,
            onContinue = { onFinish(result) },
            title = matfabEndTitle(played),
            detail = matfabEndDetail(played),
            colors = gradient,
        )
        return
    }

    val close = LocalGameExit.current ?: { onFinish(session.result()) }
    val problem = matfabProblem(bundled, outcome?.refused, levelId)
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Zapri", onClick = close),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Zapri", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(4.dp))
            Text("Matfab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            MatfabHero(task.prompt.ifBlank { "Reši stopnjo v Matfabu." }, gradient)
            Spacer(Modifier.height(20.dp))
            Text(
                "KAKO POTEKA",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MatfabStep(1, "Odpre se Matfab", "Stopnja se naloži v tovarni, kot samostojna igra.", gradient)
                MatfabStep(2, "Dostavi zahtevane številke", "Vsaka dostavljena številka šteje, tudi če stopnjo zapustiš prej.", gradient)
                MatfabStep(3, "Vrni se v Chadka", "Ko stopnjo rešiš ali zapreš, dobiš zvezdice za to nalogo.", gradient)
            }
            if (problem != null) {
                Spacer(Modifier.height(14.dp))
                Notice(Icons.Rounded.ErrorOutline, GameColors.Wrong, problem)
            } else if (outcome?.refused == MatfabOutcome.NO_ANSWER) {
                Spacer(Modifier.height(14.dp))
                Notice(Icons.Rounded.Info, UckoOrange, "Matfab se je zaprl brez rezultata. Poskusi znova.")
            }
            Spacer(Modifier.height(16.dp))
        }
        GradientButton(
            text = if (outcome?.refused == MatfabOutcome.NO_ANSWER) "Odpri znova" else "Odpri v Matfabu",
            onClick = { launcher.launch(levelId) },
            colors = gradient,
            icon = UckoIconType.PLAY,
            enabled = problem == null,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }
}

/** Glava: tovarna na prelivu predmeta in naloga, ki jo stopnja zahteva. */
@Composable
private fun MatfabHero(prompt: String, gradient: List<Color>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradient))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * 0.34f, center = Offset(size.width * 0.96f, 0f))
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.width * 0.22f, center = Offset(0f, size.height))
            }
            .padding(20.dp),
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Factory, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "STOPNJA V TOVARNI",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(4.dp))
        Text(prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun MatfabStep(number: Int, title: String, text: String, gradient: List<Color>) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Korak $number: $title. $text" },
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Notice(icon: ImageVector, tone: Color, text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(lerp(MaterialTheme.colorScheme.surface, tone, 0.12f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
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

/** Zakaj stopnje ni mogoče odpreti; null, ko jo je mogoče. */
fun matfabProblem(bundled: Boolean, refused: String?, levelId: String): String? = when {
    !bundled -> "Matfab ni vgrajen v to različico aplikacije."
    refused == "level_not_found" -> "Matfab nima stopnje '$levelId'."
    refused == "api_version" -> "Vgrajeni Matfab ne ustreza tej različici aplikacije."
    else -> null
}

fun matfabEndTitle(outcome: MatfabOutcome): String = if (outcome.completed) "Stopnja rešena" else "Stopnja zapuščena"

/** Koliko zahtevanih številk je bilo dostavljenih; brez zahtev ni kaj povedati. */
fun matfabEndDetail(outcome: MatfabOutcome): String? = when {
    outcome.required <= 0 -> null
    outcome.completed -> "Dostavljene vse številke (${outcome.required})"
    else -> "Dostavljeno ${outcome.delivered.coerceIn(0, outcome.required)} od ${outcome.required} številk"
}
