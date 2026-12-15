package si.uckoquiz.app.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.uckoquiz.app.ui.components.UckoButton
import si.uckoquiz.app.ui.components.UckoIcon
import si.uckoquiz.app.ui.components.UckoIconType
import si.uckoquiz.app.ui.components.mascotEnabled
import si.uckoquiz.app.R

/** 1 to 3 stars from the share of correct answers (same rule for every game). */
fun starsFor(result: GameResult): Int {
    if (result.total == 0) return 0
    val share = result.correct.toFloat() / result.total
    return when {
        share >= 0.9f -> 3
        share >= 0.6f -> 2
        share > 0f -> 1
        else -> 0
    }
}

/**
 * End screen shared by every game (frame G0 in Figma). Nadaljuj hands the result back.
 * Enak slog kot zaslon rezultata lekcije: natančnost v ospredju, narisane zvezdice, nevtralne barve.
 */
@Composable
fun GameEnd(result: GameResult, onContinue: () -> Unit) {
    val stars = starsFor(result)
    val percent = if (result.total == 0) 0 else result.correct * 100 / result.total
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (mascotEnabled()) {
            Image(
                painter = painterResource(if (stars >= 2) R.drawable.ucko_happy else R.drawable.ucko_sad),
                contentDescription = if (stars >= 2) "Chadko je vesel" else "Chadko je žalosten",
                modifier = Modifier.size(120.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
        Text(
            "IGRA KONČANA",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (stars >= 2) GameColors.Correct else GameColors.Wrong,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        Text("$percent %", fontSize = 44.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "${result.correct} od ${result.total} pravilnih, čas ${formatTime(result.seconds)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "$stars od 3 zvezdic" }) {
            repeat(3) { i ->
                UckoIcon(
                    UckoIconType.STAR,
                    Modifier.padding(horizontal = 3.dp).size(32.dp),
                    color = if (i < stars) GameColors.Gold else MaterialTheme.colorScheme.outline,
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        UckoButton(text = "Nadaljuj", onClick = onContinue)
    }
}
